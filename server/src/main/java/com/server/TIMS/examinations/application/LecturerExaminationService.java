package com.server.TIMS.examinations.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.examinations.api.ExaminationDtos;
import com.server.TIMS.examinations.domain.AssessmentComponent;
import com.server.TIMS.examinations.domain.AssessmentMark;
import com.server.TIMS.examinations.domain.AssessmentStatus;
import com.server.TIMS.examinations.domain.MarkStatus;
import com.server.TIMS.examinations.repository.AssessmentComponentRepository;
import com.server.TIMS.examinations.repository.AssessmentMarkRepository;
import com.server.TIMS.examinations.repository.CourseResultRepository;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.teaching.application.TeachingStaffAuthorization;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LecturerExaminationService {
    private final AssessmentComponentRepository components;
    private final AssessmentMarkRepository marks;
    private final CourseOfferingRepository offerings;
    private final CourseResultRepository results;
    private final StudentRepository students;
    private final CourseRegistrationRepository registrations;
    private final TeachingStaffAuthorization staffAuthorization;
    private final AuditService audit;
    private CourseUnitRepository courseUnits;
    private AcademicPeriodRepository periods;

    public LecturerExaminationService(AssessmentComponentRepository components, AssessmentMarkRepository marks,
                                      CourseOfferingRepository offerings, CourseResultRepository results,
                                      StudentRepository students,
                                      CourseRegistrationRepository registrations,
                                      TeachingStaffAuthorization staffAuthorization, AuditService audit) {
        this.components = components;
        this.marks = marks;
        this.offerings = offerings;
        this.results = results;
        this.students = students;
        this.registrations = registrations;
        this.staffAuthorization = staffAuthorization;
        this.audit = audit;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setOfferingLabelRepositories(
        CourseUnitRepository courseUnits, AcademicPeriodRepository periods) {
        this.courseUnits = courseUnits;
        this.periods = periods;
    }

    @Transactional(readOnly = true)
    public List<ExaminationDtos.LecturerOfferingResponse> offerings() {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails lecturer = currentLecturer(institutionId);
        List<CourseOffering> assignedOfferings = offerings
            .findAllByInstitutionIdAndAssignedStaffIdAndActiveTrue(institutionId, lecturer.getUserId());
        if (assignedOfferings.isEmpty()) return List.of();
        if (courseUnits == null || periods == null) {
            throw new IllegalStateException("Course offering details are not configured");
        }
        Map<UUID, CourseUnit> coursesById = new HashMap<>();
        courseUnits.findAllByInstitutionIdAndIdIn(institutionId, assignedOfferings.stream()
            .map(CourseOffering::getCourseUnitId).distinct().toList())
            .forEach(course -> coursesById.put(course.getId(), course));
        Map<UUID, AcademicPeriod> periodsById = new HashMap<>();
        periods.findAllByInstitutionIdAndIdIn(institutionId, assignedOfferings.stream()
            .map(CourseOffering::getAcademicPeriodId).distinct().toList())
            .forEach(period -> periodsById.put(period.getId(), period));
        return assignedOfferings.stream().map(offering -> {
            CourseUnit course = coursesById.get(offering.getCourseUnitId());
            AcademicPeriod period = periodsById.get(offering.getAcademicPeriodId());
            if (course == null || period == null) {
                throw new IllegalStateException("An assigned course offering has incomplete academic details");
            }
            return new ExaminationDtos.LecturerOfferingResponse(
                offering.getId(), course.getCode(), course.getTitle(), period.getAcademicYear(),
                period.getSemester().name(), offering.getCohort());
        }).toList();
    }

    @Transactional(readOnly = true)
    public ExaminationDtos.LecturerDashboardSummaryResponse dashboardSummary() {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails lecturer = currentLecturer(institutionId);
        List<UUID> offeringIds = offerings
            .findAllByInstitutionIdAndAssignedStaffIdAndActiveTrue(institutionId, lecturer.getUserId())
            .stream()
            .map(CourseOffering::getId)
            .toList();
        if (offeringIds.isEmpty()) {
            return new ExaminationDtos.LecturerDashboardSummaryResponse(0, List.of(), List.of(), List.of());
        }
        List<UUID> componentIds = components.findAllByInstitutionIdAndOfferingIdIn(institutionId, offeringIds)
            .stream()
            .map(AssessmentComponent::getId)
            .toList();
        List<ExaminationDtos.ComponentStatusCount> componentCounts = components
            .dashboardCountsByOfferings(institutionId, offeringIds).stream()
            .map(row -> new ExaminationDtos.ComponentStatusCount(row.getStatus(), row.getCount()))
            .toList();
        List<ExaminationDtos.MarkStatusCount> markCounts = componentIds.isEmpty() ? List.of() : marks
            .dashboardCountsByComponents(institutionId, componentIds).stream()
            .map(row -> new ExaminationDtos.MarkStatusCount(row.getStatus(), row.getCount()))
            .toList();
        List<ExaminationDtos.ResultStatusCount> resultCounts = results
            .dashboardCountsByOfferings(institutionId, offeringIds).stream()
            .map(row -> new ExaminationDtos.ResultStatusCount(row.getStatus(), row.getCount()))
            .toList();
        return new ExaminationDtos.LecturerDashboardSummaryResponse(
            offeringIds.size(), componentCounts, markCounts, resultCounts);
    }

    @Transactional(readOnly = true)
    public List<ExaminationDtos.ComponentResponse> components(UUID offeringId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails lecturer = currentLecturer(institutionId);
        requireAssignedOffering(offeringId, institutionId, lecturer.getUserId(), false);
        return components.findAllByInstitutionIdAndOfferingId(institutionId, offeringId)
            .stream()
            .map(component -> new ExaminationDtos.ComponentResponse(
                component.getId(), component.getOfferingId(), component.getCode(), component.getName(),
                component.getWeight(), component.getMaximumScore(), component.getStatus()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ExaminationDtos.AssignedStudentResponse> roster(UUID offeringId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails lecturer = currentLecturer(institutionId);
        CourseOffering offering = requireAssignedOffering(offeringId, institutionId, lecturer.getUserId(), false);
        List<UUID> registeredStudentIds = registrations
            .findAllByInstitutionIdAndOfferingIdAndStatus(
                institutionId, offering.getId(), RegistrationStatus.REGISTERED)
            .stream()
            .map(registration -> registration.getStudentId())
            .distinct()
            .toList();
        if (registeredStudentIds.isEmpty()) {
            return List.of();
        }
        return students.findAllByInstitutionIdAndIdInAndProgrammeId(
                institutionId, registeredStudentIds, offering.getProgrammeId())
            .stream()
            .filter(this::isEligibleStudent)
            .map(student -> new ExaminationDtos.AssignedStudentResponse(
                student.getId(), student.getStudentNumber(), student.getFirstName(), student.getLastName()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ExaminationDtos.MarkResponse> marks(UUID componentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails lecturer = currentLecturer(institutionId);
        AssessmentComponent component = component(componentId, institutionId);
        requireAssignedOffering(component.getOfferingId(), institutionId, lecturer.getUserId(), false);
        return marks.findAllByInstitutionIdAndComponentId(institutionId, componentId)
            .stream()
            .map(this::mark)
            .toList();
    }

    @Transactional
    public ExaminationDtos.MarkResponse recordMark(UUID componentId, ExaminationDtos.MarkRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails lecturer = currentLecturer(institutionId);
        AssessmentComponent component = components.findByIdAndInstitutionIdForUpdate(componentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Assessment component not found"));
        CourseOffering offering = requireAssignedOffering(
            component.getOfferingId(), institutionId, lecturer.getUserId(), true);
        requireDraftComponent(component);
        requireMarkWithinMaximum(request.score(), component.getMaximumScore());
        requireRegisteredStudent(request.studentId(), offering, institutionId);

        AssessmentMark mark = marks.findByInstitutionIdAndComponentIdAndStudentIdForUpdate(
                institutionId, componentId, request.studentId())
            .orElse(null);
        if (mark == null) {
            mark = new AssessmentMark(componentId, request.studentId(), request.score(), lecturer.getUserId());
            mark.assignInstitutionId(institutionId);
            marks.save(mark);
        } else {
            mark.setScore(request.score(), lecturer.getUserId());
        }
        audit.record(lecturer.getUserId(), "RECORD", "ASSESSMENT_MARK", mark.getId().toString(),
            "Assigned lecturer recorded a mark");
        return mark(mark);
    }

    @Transactional
    public ExaminationDtos.MarkImportResponse importMark(
        UUID componentId, ExaminationDtos.MarkRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails lecturer = currentLecturer(institutionId);
        AssessmentComponent component = components.findByIdAndInstitutionIdForUpdate(componentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Assessment component not found"));
        CourseOffering offering = requireAssignedOffering(
            component.getOfferingId(), institutionId, lecturer.getUserId(), true);
        requireDraftComponent(component);
        requireMarkWithinMaximum(request.score(), component.getMaximumScore());
        requireRegisteredStudent(request.studentId(), offering, institutionId);

        AssessmentMark existing = marks.findByInstitutionIdAndComponentIdAndStudentIdForUpdate(
            institutionId, componentId, request.studentId()).orElse(null);
        if (existing != null) {
            return new ExaminationDtos.MarkImportResponse(
                false, "A mark already exists for this student and assessment component", mark(existing));
        }
        AssessmentMark created = new AssessmentMark(
            componentId, request.studentId(), request.score(), lecturer.getUserId());
        created.assignInstitutionId(institutionId);
        marks.save(created);
        audit.record(lecturer.getUserId(), "IMPORT", "ASSESSMENT_MARK", created.getId().toString(),
            "Assessment mark imported");
        return new ExaminationDtos.MarkImportResponse(true, null, mark(created));
    }

    @Transactional
    public ExaminationDtos.MarkResponse submitMark(UUID markId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        TenantUserDetails lecturer = currentLecturer(institutionId);
        AssessmentMark initialMark = marks.findByIdAndInstitutionId(markId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Assessment mark not found"));
        AssessmentComponent component = components.findByIdAndInstitutionIdForUpdate(
                initialMark.getComponentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Assessment component not found"));
        CourseOffering offering = requireAssignedOffering(
            component.getOfferingId(), institutionId, lecturer.getUserId(), true);
        requireDraftComponent(component);
        AssessmentMark mark = marks.findByIdAndInstitutionIdForUpdate(markId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Assessment mark not found"));
        if (mark.getStatus() != MarkStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft marks can be submitted");
        }
        requireRegisteredStudent(mark.getStudentId(), offering, institutionId);
        mark.submit();
        audit.record(lecturer.getUserId(), "SUBMIT", "ASSESSMENT_MARK", markId.toString(),
            "Assigned lecturer submitted a mark");
        return mark(mark);
    }

    private TenantUserDetails currentLecturer(UUID institutionId) {
        staffAuthorization.requireCurrentStaffRole(institutionId, "LECTURER");
        return staffAuthorization.currentUser(institutionId);
    }

    private CourseOffering requireAssignedOffering(
        UUID offeringId, UUID institutionId, UUID lecturerId, boolean forUpdate) {
        CourseOffering offering = (forUpdate
                ? offerings.findByIdAndInstitutionIdForUpdate(offeringId, institutionId)
                : offerings.findByIdAndInstitutionId(offeringId, institutionId))
            .filter(CourseOffering::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active course offering not found"));
        if (!lecturerId.equals(offering.getAssignedStaffId())) {
            throw new IllegalArgumentException("Course offering is not assigned to this lecturer");
        }
        return offering;
    }

    private AssessmentComponent component(UUID componentId, UUID institutionId) {
        return components.findByIdAndInstitutionId(componentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Assessment component not found"));
    }

    private void requireDraftComponent(AssessmentComponent component) {
        if (component.getStatus() != AssessmentStatus.DRAFT) {
            throw new IllegalArgumentException("Marks can only be entered for draft assessment components");
        }
    }

    private void requireMarkWithinMaximum(BigDecimal score, BigDecimal maximumScore) {
        if (score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(maximumScore) > 0) {
            throw new IllegalArgumentException("Mark is outside the component maximum");
        }
    }

    private void requireRegisteredStudent(UUID studentId, CourseOffering offering, UUID institutionId) {
        Student student = students.findByIdAndInstitutionId(studentId, institutionId)
            .filter(this::isEligibleStudent)
            .orElseThrow(() -> new IllegalArgumentException("Eligible student not found"));
        if (!student.getProgrammeId().equals(offering.getProgrammeId())
            || !registrations.existsByInstitutionIdAndStudentIdAndOfferingIdAndStatus(
                institutionId, studentId, offering.getId(),
                RegistrationStatus.REGISTERED)) {
            throw new IllegalArgumentException("Student is not registered for this course offering");
        }
    }

    private boolean isEligibleStudent(Student student) {
        return student.getStatus() == StudentStatus.ACTIVE || student.getStatus() == StudentStatus.GRADUATING;
    }

    private ExaminationDtos.MarkResponse mark(AssessmentMark row) {
        return new ExaminationDtos.MarkResponse(
            row.getId(), row.getComponentId(), row.getStudentId(), row.getScore(), row.getStatus());
    }
}
