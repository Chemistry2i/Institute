package com.server.TIMS.learning.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.learning.api.LearningDtos;
import com.server.TIMS.learning.domain.LearningAssignment;
import com.server.TIMS.learning.domain.LearningResource;
import com.server.TIMS.learning.domain.LearningSubmission;
import com.server.TIMS.learning.repository.LearningAssignmentRepository;
import com.server.TIMS.learning.repository.LearningResourceRepository;
import com.server.TIMS.learning.repository.LearningSubmissionRepository;
import com.server.TIMS.registration.domain.CourseRegistration;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class LearningService {
    private final CourseOfferingRepository offerings;
    private final CourseUnitRepository courses;
    private final AcademicPeriodRepository periods;
    private final CourseRegistrationRepository registrations;
    private final LearningResourceRepository resources;
    private final LearningAssignmentRepository assignments;
    private final LearningSubmissionRepository submissions;
    private final StudentRepository students;
    private final CurrentStudentProvider currentStudent;
    private final AuditService audit;
    private LearningExtensionsService extensions;

    public LearningService(CourseOfferingRepository offerings, CourseUnitRepository courses,
                           AcademicPeriodRepository periods, CourseRegistrationRepository registrations,
                           LearningResourceRepository resources, LearningAssignmentRepository assignments,
                           LearningSubmissionRepository submissions, StudentRepository students,
                           CurrentStudentProvider currentStudent, AuditService audit) {
        this.offerings = offerings;
        this.courses = courses;
        this.periods = periods;
        this.registrations = registrations;
        this.resources = resources;
        this.assignments = assignments;
        this.submissions = submissions;
        this.students = students;
        this.currentStudent = currentStudent;
        this.audit = audit;
    }

    @Autowired(required = false)
    public void setLearningExtensionsService(LearningExtensionsService extensions) {
        this.extensions = extensions;
    }

    @Transactional(readOnly = true)
    public List<LearningDtos.CourseSpaceResponse> courseSpaces() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return courseSpaces(visibleOfferings(institutionId), institutionId);
    }

    @Transactional(readOnly = true)
    public List<LearningDtos.ResourceResponse> resources() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<CourseOffering> courseRows = visibleOfferings(institutionId);
        if (courseRows.isEmpty()) return List.of();
        List<UUID> offeringIds = courseRows.stream().map(CourseOffering::getId).toList();
        Map<UUID, CourseOffering> offeringById = courseRows.stream()
            .collect(Collectors.toMap(CourseOffering::getId, Function.identity()));
        Map<UUID, CourseUnit> courseById = courseMap(courseRows, institutionId);
        return resources.findAllByInstitutionIdAndOfferingIdInOrderByCreatedAtDesc(institutionId, offeringIds)
            .stream().map(resource -> resourceResponse(resource, offeringById, courseById)).toList();
    }

    @Transactional
    public LearningDtos.ResourceResponse createResource(LearningDtos.ResourceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID userId = actorId();
        CourseOffering offering = editableOffering(request.offeringId(), institutionId, userId);
        if (!offering.isActive()) throw new IllegalArgumentException("Resources can only be created in an active course offering");
        LearningResource resource = new LearningResource(offering.getId(), request.title().trim(),
            request.description().trim(), httpsUrl(request.url(), "Resource URL"), request.published(), userId);
        resource.assignInstitutionId(institutionId);
        resources.save(resource);
        audit.record(userId, "CREATE", "LEARNING_RESOURCE", resource.getId().toString(),
            "Learning resource created for course offering " + offering.getId());
        return resourceResponse(resource, Map.of(offering.getId(), offering),
            Map.of(offering.getCourseUnitId(), course(institutionId, offering.getCourseUnitId())));
    }

    @Transactional
    public LearningDtos.ResourceResponse updateResource(UUID resourceId, LearningDtos.ResourceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID userId = actorId();
        LearningResource resource = resources.findByIdAndInstitutionIdForUpdate(resourceId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Learning resource not found"));
        if (!resource.getOfferingId().equals(request.offeringId())) {
            throw new IllegalArgumentException("A resource cannot be moved to another course offering");
        }
        CourseOffering offering = editableOffering(resource.getOfferingId(), institutionId, userId);
        resource.update(request.title().trim(), request.description().trim(),
            httpsUrl(request.url(), "Resource URL"),
            request.published());
        audit.record(userId, "UPDATE", "LEARNING_RESOURCE", resourceId.toString(),
            "Learning resource updated");
        return resourceResponse(resource, Map.of(offering.getId(), offering),
            Map.of(offering.getCourseUnitId(), course(institutionId, offering.getCourseUnitId())));
    }

    @Transactional(readOnly = true)
    public List<LearningDtos.AssignmentResponse> assignments() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<CourseOffering> courseRows = visibleOfferings(institutionId);
        if (courseRows.isEmpty()) return List.of();
        List<UUID> offeringIds = courseRows.stream().map(CourseOffering::getId).toList();
        Map<UUID, CourseOffering> offeringById = courseRows.stream()
            .collect(Collectors.toMap(CourseOffering::getId, Function.identity()));
        Map<UUID, CourseUnit> courseById = courseMap(courseRows, institutionId);
        return assignments.findAllByInstitutionIdAndOfferingIdInOrderByDueAtAsc(institutionId, offeringIds)
            .stream().map(assignment -> assignmentResponse(assignment, offeringById, courseById)).toList();
    }

    @Transactional
    public LearningDtos.AssignmentResponse createAssignment(LearningDtos.AssignmentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID userId = actorId();
        CourseOffering offering = editableOffering(request.offeringId(), institutionId, userId);
        if (!offering.isActive()) throw new IllegalArgumentException("Assignments can only be created in an active course offering");
        LearningAssignment assignment = new LearningAssignment(offering.getId(), request.title().trim(),
            request.instructions().trim(), request.dueAt(), request.maximumScore(), request.published(), userId);
        assignment.assignInstitutionId(institutionId);
        assignments.save(assignment);
        audit.record(userId, "CREATE", "LEARNING_ASSIGNMENT", assignment.getId().toString(),
            "Learning assignment created for course offering " + offering.getId());
        return assignmentResponse(assignment, Map.of(offering.getId(), offering),
            Map.of(offering.getCourseUnitId(), course(institutionId, offering.getCourseUnitId())));
    }

    @Transactional
    public LearningDtos.AssignmentResponse updateAssignment(UUID assignmentId,
                                                              LearningDtos.AssignmentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID userId = actorId();
        LearningAssignment assignment = assignments.findByIdAndInstitutionIdForUpdate(assignmentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Learning assignment not found"));
        if (!assignment.getOfferingId().equals(request.offeringId())) {
            throw new IllegalArgumentException("An assignment cannot be moved to another course offering");
        }
        CourseOffering offering = editableOffering(assignment.getOfferingId(), institutionId, userId);
        BigDecimal highestExistingScore = submissions.maxScoreByInstitutionIdAndAssignmentId(institutionId, assignmentId);
        if (highestExistingScore != null && request.maximumScore().compareTo(highestExistingScore) < 0) {
            throw new IllegalArgumentException("Maximum score cannot be lower than an existing grade");
        }
        if (assignment.isPublished() && !request.published()
            && submissions.countByInstitutionIdAndAssignmentId(institutionId, assignmentId) > 0) {
            throw new IllegalArgumentException("An assignment with submissions cannot be unpublished");
        }
        assignment.update(request.title().trim(), request.instructions().trim(), request.dueAt(),
            request.maximumScore(), request.published());
        audit.record(userId, "UPDATE", "LEARNING_ASSIGNMENT", assignmentId.toString(),
            "Learning assignment updated");
        return assignmentResponse(assignment, Map.of(offering.getId(), offering),
            Map.of(offering.getCourseUnitId(), course(institutionId, offering.getCourseUnitId())));
    }

    @Transactional(readOnly = true)
    public List<LearningDtos.SubmissionResponse> submissions(UUID assignmentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        LearningAssignment assignment = assignments.findByIdAndInstitutionId(assignmentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Learning assignment not found"));
        editableOffering(assignment.getOfferingId(), institutionId, actorId());
        List<LearningSubmission> rows = submissions.findAllByInstitutionIdAndAssignmentIdOrderBySubmittedAtAsc(
            institutionId, assignmentId);
        if (rows.isEmpty()) return List.of();
        Map<UUID, Student> studentById = students.findAllByInstitutionIdAndIdIn(institutionId,
                rows.stream().map(LearningSubmission::getStudentId).distinct().toList())
            .stream().collect(Collectors.toMap(Student::getId, Function.identity()));
        return rows.stream().map(row -> submissionResponse(row, studentById)).toList();
    }

    @Transactional
    public LearningDtos.SubmissionResponse gradeSubmission(UUID submissionId, LearningDtos.GradeRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID userId = actorId();
        LearningSubmission candidate = submissions.findByIdAndInstitutionId(submissionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Learning submission not found"));
        LearningAssignment assignment = assignments.findByIdAndInstitutionIdForUpdate(
                candidate.getAssignmentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Learning assignment not found"));
        LearningSubmission submission = submissions.findByIdAndInstitutionIdForUpdate(submissionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Learning submission not found"));
        editableOffering(assignment.getOfferingId(), institutionId, userId);
        if (request.score().compareTo(assignment.getMaximumScore()) > 0) {
            throw new IllegalArgumentException("Score cannot exceed the assignment maximum");
        }
        submission.grade(request.score(), request.feedback() == null ? "" : request.feedback().trim(), userId);
        if (extensions != null) extensions.syncConfiguredGradebook(assignment.getOfferingId());
        audit.record(userId, "GRADE", "LEARNING_SUBMISSION", submissionId.toString(),
            "Learning submission graded");
        Student student = students.findByIdAndInstitutionId(submission.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student record not found"));
        return submissionResponse(submission, Map.of(student.getId(), student));
    }

    @Transactional(readOnly = true)
    public List<LearningDtos.CourseSpaceResponse> studentCourseSpaces() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        List<CourseOffering> rows = registeredOfferings(student, institutionId);
        return courseSpaces(rows, institutionId);
    }

    @Transactional(readOnly = true)
    public List<LearningDtos.ResourceResponse> studentResources() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        List<CourseOffering> courseRows = registeredOfferings(student, institutionId);
        if (courseRows.isEmpty()) return List.of();
        List<UUID> offeringIds = courseRows.stream().map(CourseOffering::getId).toList();
        Map<UUID, CourseOffering> offeringById = courseRows.stream()
            .collect(Collectors.toMap(CourseOffering::getId, Function.identity()));
        Map<UUID, CourseUnit> courseById = courseMap(courseRows, institutionId);
        return resources.findAllByInstitutionIdAndOfferingIdInAndPublishedTrueOrderByCreatedAtDesc(
                institutionId, offeringIds)
            .stream().map(resource -> resourceResponse(resource, offeringById, courseById)).toList();
    }

    @Transactional(readOnly = true)
    public List<LearningDtos.StudentAssignmentResponse> studentAssignments() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        List<CourseOffering> courseRows = registeredOfferings(student, institutionId);
        if (courseRows.isEmpty()) return List.of();
        List<UUID> offeringIds = courseRows.stream().map(CourseOffering::getId).toList();
        Map<UUID, CourseOffering> offeringById = courseRows.stream()
            .collect(Collectors.toMap(CourseOffering::getId, Function.identity()));
        Map<UUID, CourseUnit> courseById = courseMap(courseRows, institutionId);
        List<LearningAssignment> rows = assignments
            .findAllByInstitutionIdAndOfferingIdInOrderByDueAtAsc(institutionId, offeringIds);
        if (rows.isEmpty()) return List.of();
        Map<UUID, LearningSubmission> submissionByAssignment = submissions
            .findAllByInstitutionIdAndAssignmentIdInAndStudentId(institutionId,
                rows.stream().map(LearningAssignment::getId).toList(), student.getId())
            .stream().collect(Collectors.toMap(LearningSubmission::getAssignmentId, Function.identity()));
        return rows.stream()
            .filter(assignment -> assignment.isPublished() || submissionByAssignment.containsKey(assignment.getId()))
            .map(assignment -> studentAssignmentResponse(assignment, offeringById,
                courseById, submissionByAssignment.get(assignment.getId()))).toList();
    }

    @Transactional
    public LearningDtos.StudentAssignmentResponse submitAssignment(UUID assignmentId,
                                                                    LearningDtos.SubmissionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = currentStudent.currentStudent();
        LearningAssignment assignment = assignments.findByIdAndInstitutionIdForUpdate(assignmentId, institutionId)
            .filter(LearningAssignment::isPublished)
            .orElseThrow(() -> new IllegalArgumentException("Published assignment not found"));
        requireRegistered(student, assignment.getOfferingId(), institutionId);
        Instant submittedAt = Instant.now();
        LearningSubmission submission = submissions.findByInstitutionIdAndAssignmentIdAndStudentId(
            institutionId, assignmentId, student.getId()).orElse(null);
        String responseUrl = request.responseUrl() == null || request.responseUrl().isBlank()
            ? null : httpsUrl(request.responseUrl(), "Submission URL");
        if (submission == null) {
            submission = new LearningSubmission(assignmentId, student.getId(), request.responseText().trim(),
                responseUrl, submittedAt, submittedAt.isAfter(assignment.getDueAt()));
            submission.assignInstitutionId(institutionId);
            submissions.save(submission);
        } else {
            submission.resubmit(request.responseText().trim(), responseUrl, submittedAt,
                submittedAt.isAfter(assignment.getDueAt()));
        }
        audit.record(student.getAccountId(), "SUBMIT", "LEARNING_ASSIGNMENT", assignmentId.toString(),
            "Assignment submission recorded");
        CourseOffering offering = offerings.findByIdAndInstitutionId(assignment.getOfferingId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course offering not found"));
        return studentAssignmentResponse(assignment, Map.of(offering.getId(), offering),
            Map.of(offering.getCourseUnitId(), course(institutionId, offering.getCourseUnitId())), submission);
    }

    private List<LearningDtos.CourseSpaceResponse> courseSpaces(List<CourseOffering> rows, UUID institutionId) {
        if (rows.isEmpty()) return List.of();
        Map<UUID, CourseUnit> courseById = courseMap(rows, institutionId);
        Map<UUID, AcademicPeriod> periodById = periods.findAllByInstitutionId(institutionId)
            .stream().collect(Collectors.toMap(AcademicPeriod::getId, Function.identity()));
        return rows.stream().map(offering -> {
            CourseUnit course = courseById.get(offering.getCourseUnitId());
            AcademicPeriod period = periodById.get(offering.getAcademicPeriodId());
            if (course == null || period == null) {
                throw new IllegalStateException("Course offering has no institution-scoped course or academic period");
            }
            return new LearningDtos.CourseSpaceResponse(offering.getId(), course.getCode(), course.getTitle(),
                period.getAcademicYear(), period.getSemester().name(), offering.getCohort(), offering.isActive(),
                registrations.countByInstitutionIdAndOfferingIdAndStatus(institutionId, offering.getId(),
                    RegistrationStatus.REGISTERED),
                resources.countByInstitutionIdAndOfferingId(institutionId, offering.getId()),
                assignments.countByInstitutionIdAndOfferingId(institutionId, offering.getId()));
        }).toList();
    }

    private List<CourseOffering> visibleOfferings(UUID institutionId) {
        return hasAuthority("learning:manage")
            ? offerings.findAllByInstitutionId(institutionId)
            : offerings.findAllByInstitutionIdAndAssignedStaffId(institutionId, actorId());
    }

    private List<CourseOffering> registeredOfferings(Student student, UUID institutionId) {
        List<UUID> offeringIds = registrations
            .findByInstitutionIdAndStudentIdAndStatus(institutionId, student.getId(), RegistrationStatus.REGISTERED)
            .stream().map(CourseRegistration::getOfferingId).filter(Objects::nonNull).distinct().toList();
        return offeringIds.isEmpty() ? List.of() : offerings.findAllByInstitutionIdAndIdIn(institutionId, offeringIds);
    }

    private void requireRegistered(Student student, UUID offeringId, UUID institutionId) {
        if (!registrations.existsByInstitutionIdAndStudentIdAndOfferingIdAndStatus(
            institutionId, student.getId(), offeringId, RegistrationStatus.REGISTERED)) {
            throw new IllegalArgumentException("An active course registration is required for this learning space");
        }
    }

    private CourseOffering editableOffering(UUID offeringId, UUID institutionId, UUID userId) {
        CourseOffering offering = offerings.findByIdAndInstitutionId(offeringId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course offering not found"));
        if (!hasAuthority("learning:manage") && !userId.equals(offering.getAssignedStaffId())) {
            throw new AccessDeniedException("Only the assigned lecturer or a learning manager can edit this course space");
        }
        return offering;
    }

    private CourseUnit course(UUID institutionId, UUID courseId) {
        return courses.findByIdAndInstitutionId(courseId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
    }

    private String httpsUrl(String value, String label) {
        URI uri;
        try {
            uri = URI.create(value.trim());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(label + " must be a valid HTTPS URL", exception);
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException(label + " must be a valid HTTPS URL without embedded credentials");
        }
        return uri.toString();
    }

    private Map<UUID, CourseUnit> courseMap(List<CourseOffering> rows, UUID institutionId) {
        return courses.findAllByInstitutionIdAndIdIn(institutionId,
                rows.stream().map(CourseOffering::getCourseUnitId).distinct().toList())
            .stream().collect(Collectors.toMap(CourseUnit::getId, Function.identity()));
    }

    private LearningDtos.ResourceResponse resourceResponse(LearningResource resource,
        Map<UUID, CourseOffering> offeringById, Map<UUID, CourseUnit> courseById) {
        CourseOffering offering = offeringById.get(resource.getOfferingId());
        CourseUnit course = offering == null ? null : courseById.get(offering.getCourseUnitId());
        if (offering == null || course == null) {
            throw new IllegalStateException("Learning resource is missing its institution-scoped course offering");
        }
        return new LearningDtos.ResourceResponse(resource.getId(), offering.getId(), course.getCode(),
            course.getTitle(), resource.getTitle(), resource.getDescription(), resource.getUrl(),
            resource.isPublished(), resource.getCreatedAt());
    }

    private LearningDtos.AssignmentResponse assignmentResponse(LearningAssignment assignment,
        Map<UUID, CourseOffering> offeringById, Map<UUID, CourseUnit> courseById) {
        CourseOffering offering = offeringById.get(assignment.getOfferingId());
        CourseUnit course = offering == null ? null : courseById.get(offering.getCourseUnitId());
        if (offering == null || course == null) {
            throw new IllegalStateException("Learning assignment is missing its institution-scoped course offering");
        }
        return new LearningDtos.AssignmentResponse(assignment.getId(), offering.getId(), course.getCode(),
            course.getTitle(), assignment.getTitle(), assignment.getInstructions(), assignment.getDueAt(),
            assignment.getMaximumScore(), assignment.isPublished(),
            submissions.countByInstitutionIdAndAssignmentId(TenantContext.requireInstitutionId(), assignment.getId()),
            submissions.countByInstitutionIdAndAssignmentIdAndGradedAtIsNotNull(
                TenantContext.requireInstitutionId(), assignment.getId()), assignment.getCreatedAt());
    }

    private LearningDtos.StudentAssignmentResponse studentAssignmentResponse(LearningAssignment assignment,
        Map<UUID, CourseOffering> offeringById, Map<UUID, CourseUnit> courseById,
        LearningSubmission submission) {
        CourseOffering offering = offeringById.get(assignment.getOfferingId());
        CourseUnit course = offering == null ? null : courseById.get(offering.getCourseUnitId());
        if (offering == null || course == null) {
            throw new IllegalStateException("Learning assignment is missing its institution-scoped course offering");
        }
        return new LearningDtos.StudentAssignmentResponse(assignment.getId(), offering.getId(), course.getCode(),
            course.getTitle(), assignment.getTitle(), assignment.getInstructions(), assignment.getDueAt(),
            assignment.getMaximumScore(), submission == null ? null : submission.getId(),
            submission == null ? null : submission.getSubmittedAt(), submission != null && submission.isLate(),
            submission == null ? null : submission.getResponseText(), submission == null ? null : submission.getResponseUrl(),
            submission == null ? null : submission.getScore(), submission == null ? null : submission.getFeedback(),
            submission == null ? null : submission.getGradedAt());
    }

    private LearningDtos.SubmissionResponse submissionResponse(LearningSubmission submission,
                                                                Map<UUID, Student> studentById) {
        Student student = studentById.get(submission.getStudentId());
        if (student == null) throw new IllegalStateException("Submission student is missing from this institution");
        return new LearningDtos.SubmissionResponse(submission.getId(), submission.getAssignmentId(),
            student.getId(), student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
            submission.getResponseText(), submission.getResponseUrl(), submission.getSubmittedAt(),
            submission.isLate(), submission.getScore(), submission.getFeedback(), submission.getGradedAt());
    }

    private UUID actorId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof TenantUserDetails tenantUser) return tenantUser.getUserId();
        throw new IllegalStateException("Authenticated tenant user is required");
    }

    private boolean hasAuthority(String authority) {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
            .anyMatch(granted -> granted.getAuthority().equals(authority));
    }
}
