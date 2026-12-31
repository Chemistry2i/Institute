package com.server.TIMS.registration.application;

import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.CurriculumItem;
import com.server.TIMS.academic.domain.CurriculumStatus;
import com.server.TIMS.academic.domain.CurriculumVersion;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.domain.Semester;
import com.server.TIMS.academic.application.StudyYearCalculator;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CurriculumItemRepository;
import com.server.TIMS.academic.repository.CurriculumVersionRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.CoursePrerequisiteRepository;
import com.server.TIMS.academic.domain.CoursePrerequisite;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.examinations.domain.CourseResult;
import com.server.TIMS.examinations.domain.ResultStatus;
import com.server.TIMS.examinations.repository.CourseResultRepository;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.registration.api.RegistrationDtos;
import com.server.TIMS.registration.domain.CourseRegistration;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.documents.domain.CourseRegistrationSlip;
import com.server.TIMS.documents.repository.CourseRegistrationSlipRepository;
import com.server.TIMS.lifecycle.domain.StudentSemesterRegistration;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class RegistrationService {
    private static final int MAX_CREDIT_LOAD = 30;
    private final CourseRegistrationRepository registrations;
    private final StudentRepository students;
    private final CourseUnitRepository courses;
    private final AcademicPeriodRepository periods;
    private final CoursePrerequisiteRepository prerequisites;
    private final CourseOfferingRepository offerings;
    private final AuditService auditService;
    private final CourseResultRepository courseResults;
    private com.server.TIMS.lifecycle.repository.RegistrationPeriodRepository registrationPeriods;
    private com.server.TIMS.studentworkflows.repository.StudentCreditExemptionRepository creditExemptions;
    private CourseRegistrationSlipRepository slips;
    private com.server.TIMS.documents.application.QrCodeRenderingService qrCodeRenderer;
    @org.springframework.beans.factory.annotation.Value("${app.public-base-url:}")
    private String publicBaseUrl = "";
    @org.springframework.beans.factory.annotation.Value("${server.servlet.context-path:/}")
    private String contextPath = "/";

    @org.springframework.beans.factory.annotation.Autowired
    public RegistrationService(CourseRegistrationRepository registrations, StudentRepository students, CourseUnitRepository courses,
                              AcademicPeriodRepository periods, CoursePrerequisiteRepository prerequisites,
                              CourseOfferingRepository offerings, AuditService auditService,
                              CourseResultRepository courseResults) {
        this.registrations = registrations;
        this.students = students;
        this.courses = courses;
        this.periods = periods;
        this.prerequisites = prerequisites;
        this.offerings = offerings;
        this.auditService = auditService;
        this.courseResults = courseResults;
    }

    public RegistrationService(CourseRegistrationRepository registrations, StudentRepository students, CourseUnitRepository courses,
                              AcademicPeriodRepository periods, CoursePrerequisiteRepository prerequisites,
                              CourseOfferingRepository offerings, AuditService auditService) {
        this(registrations, students, courses, periods, prerequisites, offerings, auditService, null);
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setRegistrationPeriods(
            com.server.TIMS.lifecycle.repository.RegistrationPeriodRepository registrationPeriods) {
        this.registrationPeriods = registrationPeriods;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCreditExemptions(
            com.server.TIMS.studentworkflows.repository.StudentCreditExemptionRepository creditExemptions) {
        this.creditExemptions = creditExemptions;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setSlipDependencies(CourseRegistrationSlipRepository slips) {
        this.slips = slips;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setQrCodeRenderer(com.server.TIMS.documents.application.QrCodeRenderingService qrCodeRenderer) {
        this.qrCodeRenderer = qrCodeRenderer;
    }

    private com.server.TIMS.lifecycle.application.LifecycleService lifecycleService;
    private com.server.TIMS.institutionalops.repository.InstitutionalRuleRepository institutionalRules;
    private com.server.TIMS.lifecycle.repository.EnrolmentVerificationRepository enrolmentVerifications;
    private com.server.TIMS.lifecycle.repository.RegistrationRequirementRepository registrationRequirements;
    private com.server.TIMS.lifecycle.repository.StudentSemesterRegistrationRepository semesterRegistrations;
    private ProgrammeRepository programmes;
    private CurriculumVersionRepository curriculumVersions;
    private CurriculumItemRepository curriculumItems;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setLifecycleService(com.server.TIMS.lifecycle.application.LifecycleService lifecycleService) {
        this.lifecycleService = lifecycleService;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setWorkflowRules(
            com.server.TIMS.institutionalops.repository.InstitutionalRuleRepository institutionalRules,
            com.server.TIMS.lifecycle.repository.EnrolmentVerificationRepository enrolmentVerifications,
            com.server.TIMS.lifecycle.repository.RegistrationRequirementRepository registrationRequirements,
            com.server.TIMS.lifecycle.repository.StudentSemesterRegistrationRepository semesterRegistrations) {
        this.institutionalRules = institutionalRules;
        this.enrolmentVerifications = enrolmentVerifications;
        this.registrationRequirements = registrationRequirements;
        this.semesterRegistrations = semesterRegistrations;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAcademicStructureRepositories(
            ProgrammeRepository programmes,
            CurriculumVersionRepository curriculumVersions,
            CurriculumItemRepository curriculumItems) {
        this.programmes = programmes;
        this.curriculumVersions = curriculumVersions;
        this.curriculumItems = curriculumItems;
    }

    @Transactional
    public RegistrationDtos.Response register(RegistrationDtos.CreateRequest request) {
        return register(request, null, Set.of(), null);
    }

    @Transactional
    public List<RegistrationDtos.Response> registerBatch(List<RegistrationDtos.CreateRequest> requests) {
        if (requests == null || requests.isEmpty()) throw new IllegalArgumentException("At least one course is required");
        UUID studentId = requests.get(0).studentId();
        UUID periodId = requests.get(0).academicPeriodId();
        if (requests.stream().anyMatch(row -> !studentId.equals(row.studentId())
            || !periodId.equals(row.academicPeriodId()))) {
            throw new IllegalArgumentException("A registration batch must belong to one student and academic period");
        }
        Set<UUID> courseIds = requests.stream().map(RegistrationDtos.CreateRequest::courseUnitId)
            .collect(Collectors.toSet());
        if (courseIds.size() != requests.size()) throw new IllegalArgumentException("A course may only appear once in a batch");
        UUID actorId = authenticatedActorId();
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        Map<CurriculumPlacement, Set<UUID>> publishedCurriculum =
            publishedCurriculumCourses(institutionId, student.getProgrammeId());
        return requests.stream().map(row -> register(row, actorId, courseIds, publishedCurriculum)).toList();
    }

    @Transactional
    public RegistrationDtos.Response registerForStudent(UUID studentId, UUID offeringId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CourseOffering offering = offerings.findByIdAndInstitutionId(offeringId, institutionId)
            .filter(CourseOffering::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Course offering not found or inactive"));
        return register(new RegistrationDtos.CreateRequest(studentId, offering.getCourseUnitId(),
            offering.getAcademicPeriodId(), offeringId), authenticatedActorId(), Set.of(), null);
    }

    private RegistrationDtos.Response register(RegistrationDtos.CreateRequest request, UUID actorId,
                                                  Set<UUID> batchCourseIds,
                                                  Map<CurriculumPlacement, Set<UUID>> selectedCurriculum) {
        var institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        if (student.getStatus() != StudentStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active students may register courses");
        }
        var requirement = registrationRequirements == null
            ? java.util.Optional.<com.server.TIMS.lifecycle.domain.RegistrationRequirement>empty()
            : registrationRequirements.findByInstitutionIdAndAcademicPeriodId(institutionId, request.academicPeriodId());
        java.util.Optional<com.server.TIMS.lifecycle.domain.StudentSemesterRegistration> semesterRegistration =
            java.util.Optional.empty();
        if (requirement.isPresent()) {
            var registrationRule = requirement.get();
            if (registrationRule.getRegistrationDeadline() != null && !registrationRule.isLateRegistrationAllowed()
                && LocalDate.now().isAfter(registrationRule.getRegistrationDeadline())) {
                throw new IllegalArgumentException("Registration deadline has passed and late registration is not allowed");
            }
            boolean requireVerified = registrationRule.isRequireEnrolmentVerified();
            if (requireVerified) {
                if (enrolmentVerifications == null) {
                    throw new IllegalStateException("Enrolment verification is required but is not configured");
                }
                boolean verified = enrolmentVerifications
                    .findByInstitutionIdAndStudentId(institutionId, student.getId())
                    .map(v -> "VERIFIED".equals(v.getStatus())).orElse(false);
                if (!verified) {
                    throw new IllegalArgumentException("Enrolment verification must be completed before registering courses");
                }
            }
            if (semesterRegistrations == null) {
                throw new IllegalStateException("Semester registration enforcement is required but is not configured");
            }
            semesterRegistration = semesterRegistrations
                .findByInstitutionIdAndStudentIdAndAcademicPeriodId(
                    institutionId, student.getId(), request.academicPeriodId());
            if (semesterRegistration.isEmpty()) {
                throw new IllegalArgumentException("Semester registration must be completed before registering courses for this period");
            }
        }
        boolean requireFinancialClearance = requirement
            .map(com.server.TIMS.lifecycle.domain.RegistrationRequirement::isRequireFinancialClearance)
            .orElse(true);
        if (requireFinancialClearance) {
            if (lifecycleService == null) {
                throw new IllegalStateException("Financial clearance is required but is not configured");
            }
            var clearance = lifecycleService.evaluateFinancialClearance(
                student.getId(), request.academicPeriodId(), "REGISTRATION");
            if (!clearance.eligible()) {
                throw new IllegalArgumentException("Financial clearance required for registration ("
                    + clearance.status() + ": " + clearance.notes() + ")");
            }
        }
        CourseUnit course = courses.findByIdAndInstitutionId(request.courseUnitId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        AcademicPeriod period = periods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        Programme programme = requireProgramme(student.getProgrammeId(), institutionId);
        int studyYear = StudyYearCalculator.requireForPeriod(student, period, programme);
        if (semesterRegistration.isEmpty() && semesterRegistrations != null) {
            semesterRegistration = semesterRegistrations
                .findByInstitutionIdAndStudentIdAndAcademicPeriodId(
                    institutionId, student.getId(), request.academicPeriodId());
        }
        if (semesterRegistration.isPresent()
            && semesterRegistration.get().getYearOfStudy() != studyYear) {
            throw new IllegalArgumentException("Semester registration year does not match the student's programme year");
        }
        if (!period.isActive() || !course.isActive()) {
            throw new IllegalArgumentException("Course registration is closed for this academic period");
        }
        Map<CurriculumPlacement, Set<UUID>> publishedCurriculum = selectedCurriculum == null
            ? publishedCurriculumCourses(institutionId, student.getProgrammeId())
            : selectedCurriculum;
        LocalDate today = LocalDate.now();
        var configuredWindow = registrationPeriods == null ? java.util.Optional.<com.server.TIMS.lifecycle.domain.RegistrationPeriod>empty()
            : registrationPeriods.findFirstByInstitutionIdAndAcademicPeriodId(institutionId, period.getId());
        if (configuredWindow.isPresent()) {
            if (!configuredWindow.get().isOpenOn(today)) {
                throw new IllegalArgumentException("Course registration window has closed or is not active");
            }
        } else {
            if (period.getRegistrationOpensOn() != null && today.isBefore(period.getRegistrationOpensOn())) {
                throw new IllegalArgumentException("Course registration has not opened");
            }
            if (period.getRegistrationClosesOn() != null && today.isAfter(period.getRegistrationClosesOn())) {
                throw new IllegalArgumentException("Course registration window has closed");
            }
        }
        if (!student.getProgrammeId().equals(course.getProgrammeId()) &&
            !offerings.findAllByInstitutionIdAndAcademicPeriodId(institutionId, period.getId()).stream()
                .anyMatch(offering -> offering.getProgrammeId().equals(student.getProgrammeId()) &&
                    offering.getCourseUnitId().equals(course.getId()))) {
            throw new IllegalArgumentException("Course is not eligible for the student's programme");
        }
        Set<UUID> passedCourseIds = new HashSet<>();
        Set<UUID> failedCourseIds = new HashSet<>();
        if (courseResults != null) {
            for (CourseResult result : courseResults.findAllByInstitutionIdAndStudentIdAndStatus(
                institutionId, request.studentId(), ResultStatus.PUBLISHED)) {
                offerings.findByIdAndInstitutionId(result.getOfferingId(), institutionId).ifPresent(resultOffering -> {
                    if (result.isPassStatus()) passedCourseIds.add(resultOffering.getCourseUnitId());
                    else failedCourseIds.add(resultOffering.getCourseUnitId());
                });
            }
        }
        if (creditExemptions != null) {
            creditExemptions.findAllByInstitutionIdAndStudentId(institutionId, request.studentId()).stream()
                .filter(row -> row.getProgrammeId().equals(student.getProgrammeId()))
                .map(com.server.TIMS.studentworkflows.domain.StudentCreditExemption::getCourseUnitId)
                .forEach(passedCourseIds::add);
        }
        failedCourseIds.removeAll(passedCourseIds);
        if (!isCurriculumEligible(publishedCurriculum, studyYear, period.getSemester(),
                course.getId(), failedCourseIds)) {
            throw new IllegalArgumentException("Course is not in the published curriculum for Year "
                + studyYear + " " + period.getSemester().name().replace('_', ' ')
                + " and has no prior failed attempt eligible for retake");
        }
        for (CoursePrerequisite relation : prerequisites.findAllByInstitutionIdAndCourseUnitId(
            institutionId, course.getId())) {
            if ("PREREQUISITE".equals(relation.getRelationshipType())
                && !passedCourseIds.contains(relation.getPrerequisiteCourseId())) {
                throw new IllegalArgumentException("A course prerequisite has not been passed");
            }
        }
        Set<UUID> currentlyRegistered = registrations
            .findByInstitutionIdAndStudentIdAndAcademicPeriodId(institutionId, request.studentId(),
                request.academicPeriodId()).stream()
            .filter(row -> row.getStatus() == RegistrationStatus.REGISTERED)
            .map(CourseRegistration::getCourseUnitId).collect(Collectors.toSet());
        for (CoursePrerequisite relation : prerequisites.findAllByInstitutionIdAndCourseUnitId(
            institutionId, course.getId())) {
            if ("COREQUISITE".equals(relation.getRelationshipType())
                && !currentlyRegistered.contains(relation.getPrerequisiteCourseId())
                && !batchCourseIds.contains(relation.getPrerequisiteCourseId())) {
                throw new IllegalArgumentException("A required co-requisite must be registered in the same batch or period");
            }
        }
        CourseOffering offering = null;
        if (request.offeringId() != null) {
            offering = offerings.findByIdAndInstitutionId(request.offeringId(), institutionId)
                .filter(CourseOffering::isActive)
                .orElseThrow(() -> new IllegalArgumentException("Course offering not found or inactive"));
        } else {
            List<CourseOffering> eligibleOfferings = offerings
                .findAllByInstitutionIdAndAcademicPeriodId(institutionId, period.getId())
                .stream()
                .filter(CourseOffering::isActive)
                .filter(row -> row.getCourseUnitId().equals(course.getId()))
                .filter(row -> row.getProgrammeId().equals(student.getProgrammeId()))
                .toList();
            if (eligibleOfferings.size() > 1) {
                throw new IllegalArgumentException("Select a course offering because this course has multiple cohorts");
            }
            if (!eligibleOfferings.isEmpty()) {
                offering = eligibleOfferings.get(0);
            }
        }
        if (offering != null) {
            if (!offering.isActive() || !offering.getCourseUnitId().equals(course.getId()) ||
                !offering.getAcademicPeriodId().equals(period.getId()) ||
                !offering.getProgrammeId().equals(student.getProgrammeId())) {
                throw new IllegalArgumentException("Course offering is not eligible for this student");
            }
            long enrolled = registrations.countByInstitutionIdAndOfferingIdAndStatus(
                institutionId, offering.getId(), RegistrationStatus.REGISTERED)
                + registrations.countByInstitutionIdAndCourseUnitIdAndAcademicPeriodIdAndOfferingIdIsNullAndStatus(
                    institutionId, course.getId(), period.getId(), RegistrationStatus.REGISTERED);
            if (enrolled >= offering.getCapacity()) throw new IllegalArgumentException("Course offering is at capacity");
        }
        boolean alreadyRegistered = registrations.findByInstitutionIdAndStudentIdAndAcademicPeriodId(
                institutionId, request.studentId(), request.academicPeriodId()).stream()
            .anyMatch(registration -> registration.getCourseUnitId().equals(request.courseUnitId())
                && registration.getStatus() != RegistrationStatus.DROPPED);
        if (alreadyRegistered) {
            throw new IllegalArgumentException("Student is already registered for this course unit");
        }
        int currentCredits = registrations.findByInstitutionIdAndStudentIdAndAcademicPeriodIdAndStatus(institutionId, request.studentId(), request.academicPeriodId(), RegistrationStatus.REGISTERED)
            .stream().mapToInt(registration -> courses.findByIdAndInstitutionId(registration.getCourseUnitId(), institutionId)
                .map(CourseUnit::getCreditUnits)
                .orElseThrow(() -> new IllegalStateException("A registered course unit is missing from this institution"))).sum();
        int maxCredits = maxCreditsPerSemester(institutionId);
        Map<UUID, StudentSemesterRegistration> semesterRegistrationByPeriod =
            semesterRegistrations == null ? Map.of()
                : semesterRegistrations.findAllByInstitutionIdAndStudentIdOrderByRegisteredAtDesc(
                    institutionId, studentId).stream().collect(Collectors.toMap(
                        StudentSemesterRegistration::getAcademicPeriodId, registration -> registration,
                        (first, ignored) -> first));
        if (currentCredits + course.getCreditUnits() > maxCredits) {
            throw new IllegalArgumentException("Registration exceeds the " + maxCredits + "-credit semester limit");
        }
        CourseRegistration registration = new CourseRegistration(request.studentId(), request.courseUnitId(),
            request.academicPeriodId(), offering == null ? null : offering.getId());
        registration.assignInstitutionId(institutionId);
        registrations.save(registration);
        if (lifecycleService != null) {
            lifecycleService.applyLateRegistrationPenaltyForCourseRegistration(
                student.getId(), request.academicPeriodId());
        }
        issueSlip(institutionId, registration, actorId);
        auditService.record(actorId, "REGISTER", "COURSE_REGISTRATION", registration.getId().toString(), "Course unit registered");
        return toResponse(registration);
    }

    private int maxCreditsPerSemester(UUID institutionId) {
        return institutionalRules == null ? MAX_CREDIT_LOAD : institutionalRules
            .findByInstitutionId(institutionId)
            .map(com.server.TIMS.institutionalops.domain.InstitutionalRule::getMaxCreditsPerSemester)
            .orElse(MAX_CREDIT_LOAD);
    }

    @Transactional(readOnly = true)
    public List<RegistrationDtos.StudentOfferingOption> availableStudentOfferings(UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        if (student.getStatus() != StudentStatus.ACTIVE) return List.of();
        Programme programme = requireProgramme(student.getProgrammeId(), institutionId);
        Map<CurriculumPlacement, Set<UUID>> publishedCurriculum =
            publishedCurriculumCourses(institutionId, student.getProgrammeId());

        LocalDate today = LocalDate.now();
        List<CourseRegistration> studentRegistrations =
            registrations.findAllByInstitutionIdAndStudentId(institutionId, studentId);
        Set<String> existingCoursePeriods = studentRegistrations.stream()
            .filter(registration -> registration.getStatus() != RegistrationStatus.DROPPED)
            .map(registration -> registrationKey(registration.getAcademicPeriodId(), registration.getCourseUnitId()))
            .collect(Collectors.toSet());
        Set<UUID> passedCourseIds = new HashSet<>();
        Set<UUID> failedCourseIds = new HashSet<>();
        if (courseResults != null) {
            for (CourseResult result : courseResults.findAllByInstitutionIdAndStudentIdAndStatus(
                institutionId, studentId, ResultStatus.PUBLISHED)) {
                offerings.findByIdAndInstitutionId(result.getOfferingId(), institutionId).ifPresent(row -> {
                    if (result.isPassStatus()) passedCourseIds.add(row.getCourseUnitId());
                    else failedCourseIds.add(row.getCourseUnitId());
                });
            }
        }
        if (creditExemptions != null) {
            creditExemptions.findAllByInstitutionIdAndStudentId(institutionId, studentId).stream()
                .filter(row -> row.getProgrammeId().equals(student.getProgrammeId()))
                .map(com.server.TIMS.studentworkflows.domain.StudentCreditExemption::getCourseUnitId)
                .forEach(passedCourseIds::add);
        }
        failedCourseIds.removeAll(passedCourseIds);
        Map<UUID, Integer> creditsByPeriod = new HashMap<>();
        for (CourseRegistration registration : studentRegistrations) {
            if (registration.getStatus() != RegistrationStatus.REGISTERED) continue;
            CourseUnit registeredCourse = courses.findByIdAndInstitutionId(registration.getCourseUnitId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("A registered course unit is missing from this institution"));
            creditsByPeriod.merge(registration.getAcademicPeriodId(), registeredCourse.getCreditUnits(), Integer::sum);
        }
        int maxCredits = maxCreditsPerSemester(institutionId);
        Map<UUID, StudentSemesterRegistration> semesterRegistrationByPeriod =
            semesterRegistrations == null ? Map.of()
                : semesterRegistrations.findAllByInstitutionIdAndStudentIdOrderByRegisteredAtDesc(
                    institutionId, studentId).stream().collect(Collectors.toMap(
                        StudentSemesterRegistration::getAcademicPeriodId, registration -> registration,
                        (first, ignored) -> first));

        List<RegistrationDtos.StudentOfferingOption> options = new ArrayList<>();
        for (AcademicPeriod period : periods.findAllByInstitutionIdAndActiveTrue(institutionId)) {
            if (!registrationWindowOpen(institutionId, period, today)) continue;
            java.util.OptionalInt studyYear = StudyYearCalculator.forPeriod(student, period, programme);
            if (studyYear.isEmpty()) continue;
            var requirement = registrationRequirements == null
                ? java.util.Optional.<com.server.TIMS.lifecycle.domain.RegistrationRequirement>empty()
                : registrationRequirements.findByInstitutionIdAndAcademicPeriodId(institutionId, period.getId());
            if (requirement.isPresent()) {
                var rule = requirement.get();
                if (rule.getRegistrationDeadline() != null && !rule.isLateRegistrationAllowed()
                    && today.isAfter(rule.getRegistrationDeadline())) continue;
                if (rule.isRequireEnrolmentVerified()
                    && (enrolmentVerifications == null || !enrolmentVerifications
                        .findByInstitutionIdAndStudentId(institutionId, studentId)
                        .map(v -> "VERIFIED".equals(v.getStatus())).orElse(false))) continue;
            }
            StudentSemesterRegistration semesterRegistration = semesterRegistrationByPeriod.get(period.getId());
            if (requirement.isPresent() && semesterRegistration == null) continue;
            if (semesterRegistration != null && semesterRegistration.getYearOfStudy() != studyYear.getAsInt()) continue;
            if (requirement.map(com.server.TIMS.lifecycle.domain.RegistrationRequirement::isRequireFinancialClearance)
                    .orElse(true)
                && (lifecycleService == null || !lifecycleService.registrationFinanciallyEligible(studentId, period.getId()))) {
                continue;
            }
            for (CourseOffering offering : offerings.findAllByInstitutionIdAndAcademicPeriodId(institutionId, period.getId())) {
                if (!offering.isActive() || !offering.getProgrammeId().equals(student.getProgrammeId())
                    || existingCoursePeriods.contains(registrationKey(period.getId(), offering.getCourseUnitId()))
                    || !isCurriculumEligible(publishedCurriculum, studyYear.getAsInt(),
                        period.getSemester(), offering.getCourseUnitId(), failedCourseIds)) {
                    continue;
                }
                CourseUnit course = courses.findByIdAndInstitutionId(offering.getCourseUnitId(), institutionId)
                    .filter(CourseUnit::isActive).orElse(null);
                if (course == null || creditsByPeriod.getOrDefault(period.getId(), 0) + course.getCreditUnits() > maxCredits) {
                    continue;
                }
                boolean prerequisitesMet = prerequisites.findAllByInstitutionIdAndCourseUnitId(institutionId, course.getId())
                    .stream().filter(relation -> "PREREQUISITE".equals(relation.getRelationshipType()))
                    .allMatch(prerequisite -> passedCourseIds.contains(prerequisite.getPrerequisiteCourseId()));
                if (!prerequisitesMet) continue;
                long enrolled = registrations.countByInstitutionIdAndOfferingIdAndStatus(
                    institutionId, offering.getId(), RegistrationStatus.REGISTERED)
                    + registrations.countByInstitutionIdAndCourseUnitIdAndAcademicPeriodIdAndOfferingIdIsNullAndStatus(
                    institutionId, course.getId(), period.getId(), RegistrationStatus.REGISTERED);
                if (enrolled >= offering.getCapacity()) continue;
                options.add(new RegistrationDtos.StudentOfferingOption(
                    offering.getId(), course.getId(), course.getCode(), course.getTitle(), course.getCreditUnits(),
                    period.getId(), studyYear.getAsInt(), period.getAcademicYear(),
                    period.getSemester().name(), offering.getCohort()));
            }
        }
        return options.stream()
            .sorted(Comparator.comparing(RegistrationDtos.StudentOfferingOption::academicYear)
                .reversed()
                .thenComparing(RegistrationDtos.StudentOfferingOption::semester)
                .thenComparing(RegistrationDtos.StudentOfferingOption::courseCode)
                .thenComparing(option -> option.cohort() == null ? "" : option.cohort()))
            .toList();
    }

    private Programme requireProgramme(UUID programmeId, UUID institutionId) {
        if (programmes == null) {
            throw new IllegalStateException("Programme repository is unavailable");
        }
        return programmes.findByIdAndInstitutionId(programmeId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Student programme is unavailable"));
    }

    private Map<CurriculumPlacement, Set<UUID>> publishedCurriculumCourses(
            UUID institutionId, UUID programmeId) {
        if (curriculumVersions == null || curriculumItems == null) {
            throw new IllegalStateException("Curriculum repositories are unavailable");
        }
        Optional<CurriculumVersion> curriculum = curriculumVersions
            .findFirstByInstitutionIdAndProgrammeIdAndStatusOrderByLockedAtDesc(
                institutionId, programmeId, CurriculumStatus.PUBLISHED);
        CurriculumVersion published = curriculum.orElseThrow(
            () -> new IllegalArgumentException("Publish a curriculum for the student's programme before registration"));

        Map<CurriculumPlacement, Set<UUID>> coursesByPlacement = new HashMap<>();
        for (CurriculumItem item : curriculumItems.findAllByInstitutionIdAndCurriculumId(
                institutionId, published.getId())) {
            coursesByPlacement.computeIfAbsent(
                new CurriculumPlacement(item.getYearLevel(), item.getSemester()), ignored -> new HashSet<>())
                .add(item.getCourseUnitId());
        }
        return coursesByPlacement;
    }

    private boolean isCurriculumEligible(
            Map<CurriculumPlacement, Set<UUID>> curriculum,
            int studyYear, Semester semester, UUID courseUnitId, Set<UUID> failedCourseIds) {
        if (curriculum.getOrDefault(new CurriculumPlacement(studyYear, semester), Set.of())
                .contains(courseUnitId)) return true;
        return failedCourseIds.contains(courseUnitId)
            && curriculum.values().stream().anyMatch(courseIds -> courseIds.contains(courseUnitId));
    }

    private record CurriculumPlacement(int studyYear, Semester semester) {}

    @Transactional(readOnly = true)
    public java.util.List<RegistrationDtos.Response> studentRegistrations(UUID studentId, UUID academicPeriodId) {
        return registrations.findByInstitutionIdAndStudentIdAndAcademicPeriodId(
            TenantContext.requireInstitutionId(), studentId, academicPeriodId)
            .stream()
            .filter(registration -> registration.getStatus() == RegistrationStatus.REGISTERED ||
                registration.getStatus() == RegistrationStatus.PENDING_DROP)
            .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<RegistrationDtos.StudentHistoryResponse> studentRegistrationHistory(UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return registrations.findAllByInstitutionIdAndStudentId(institutionId, studentId).stream()
            .map(registration -> {
                CourseUnit course = courses.findByIdAndInstitutionId(registration.getCourseUnitId(), institutionId)
                    .orElseThrow(() -> new IllegalStateException("Registered course unit is unavailable"));
                AcademicPeriod period = periods.findByIdAndInstitutionId(registration.getAcademicPeriodId(), institutionId)
                    .orElseThrow(() -> new IllegalStateException("Registration academic period is unavailable"));
                return new RegistrationDtos.StudentHistoryResponse(registration.getId(), course.getCode(),
                    course.getTitle(), course.getCreditUnits(), period.getAcademicYear(),
                    period.getSemester().name(), registration.getStatus());
            }).toList();
    }

    @Transactional(readOnly = true)
    public RegistrationDtos.DashboardSummaryResponse dashboardSummary() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<AcademicPeriod> activePeriods = periods.findAllByInstitutionIdAndActiveTrue(institutionId);
        if (activePeriods.isEmpty()) {
            return new RegistrationDtos.DashboardSummaryResponse(0, 0, 0, 0);
        }
        List<UUID> activePeriodIds = activePeriods.stream().map(AcademicPeriod::getId).toList();
        return new RegistrationDtos.DashboardSummaryResponse(
            activePeriods.size(),
            registrations.countByInstitutionIdAndAcademicPeriodIdInAndStatus(
                institutionId, activePeriodIds, RegistrationStatus.REGISTERED),
            registrations.countByInstitutionIdAndAcademicPeriodIdInAndStatus(
                institutionId, activePeriodIds, RegistrationStatus.PENDING_ADD),
            registrations.countByInstitutionIdAndAcademicPeriodIdInAndStatus(
                institutionId, activePeriodIds, RegistrationStatus.PENDING_DROP));
    }

    @Transactional(readOnly = true)
    public List<RegistrationDtos.Response> periodRegistrations(UUID academicPeriodId, RegistrationStatus status) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<CourseRegistration> rows = status == null
            ? registrations.findAllByInstitutionIdAndAcademicPeriodId(institutionId, academicPeriodId)
            : registrations.findAllByInstitutionIdAndAcademicPeriodIdAndStatus(institutionId, academicPeriodId, status);
        return rows.stream().map(this::toResponse).toList();
    }

    @Transactional
    public RegistrationDtos.Response requestDrop(UUID registrationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CourseRegistration registration = registrations.findByIdAndInstitutionId(registrationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course registration not found"));
        return requestDrop(registration, null);
    }

    @Transactional
    public RegistrationDtos.Response requestDropForStudent(UUID registrationId, UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CourseRegistration registration = registrations.findByIdAndInstitutionId(registrationId, institutionId)
            .filter(row -> row.getStudentId().equals(studentId))
            .orElseThrow(() -> new IllegalArgumentException("Course registration not found"));
        return requestDrop(registration, authenticatedActorId());
    }

    private RegistrationDtos.Response requestDrop(CourseRegistration registration, UUID actorId) {
        UUID registrationId = registration.getId();
        registration.requestDrop();
        auditService.record(actorId, "REQUEST_DROP", "COURSE_REGISTRATION", registrationId.toString(), "Course drop request submitted");
        return toResponse(registration);
    }

    @Transactional
    public RegistrationDtos.Response approveDrop(UUID registrationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CourseRegistration registration = registrations.findByIdAndInstitutionId(registrationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course registration not found"));
        registration.approveDrop();
        issueSlip(institutionId, registration, null);
        auditService.record(null, "APPROVE_DROP", "COURSE_REGISTRATION", registrationId.toString(), "Course drop approved");
        return toResponse(registration);
    }

    @Transactional(readOnly = true)
    public List<RegistrationDtos.CourseRegistrationSlipResponse> latestSlips(UUID studentId, UUID academicPeriodId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (slips == null) throwSlipUnavailable();
        return slips.findAllByInstitutionIdAndAcademicPeriodId(institutionId, academicPeriodId).stream()
            .filter(row -> row.getStudentId().equals(studentId)
                && ("ISSUED".equals(row.getStatus()) || "REISSUED".equals(row.getStatus())))
            .map(this::toSlipResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<RegistrationDtos.CourseRegistrationSlipResponse> latestSlips(UUID studentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (slips == null) throwSlipUnavailable();
        return slips.findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(institutionId, studentId).stream()
            .filter(row -> "ISSUED".equals(row.getStatus()) || "REISSUED".equals(row.getStatus()))
            .map(this::toSlipResponse).toList();
    }

    @Transactional(readOnly = true)
    public RegistrationDtos.CourseRegistrationSlipResponse verifySlip(String verificationCode) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (verificationCode == null || verificationCode.isBlank()) {
            throw new IllegalArgumentException("Verification code is required");
        }
        if (slips == null) throwSlipUnavailable();
        return slips.findByInstitutionIdAndVerificationCode(institutionId, verificationCode.trim())
            .map(this::toSlipResponse).orElseThrow(() -> new IllegalArgumentException("Course registration slip is invalid"));
    }

    private RegistrationDtos.CourseRegistrationSlipResponse throwSlipUnavailable() {
        throw new IllegalStateException("Course registration slip storage is unavailable");
    }

    private void issueSlip(UUID institutionId, CourseRegistration registration, UUID actorId) {
        if (slips == null) return;
        CourseUnit course = courses.findByIdAndInstitutionId(registration.getCourseUnitId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Registered course unit is unavailable"));
        List<CourseRegistrationSlip> priorSlips = slips.findAllByInstitutionIdAndCourseRegistrationId(
            institutionId, registration.getId());
        int nextVersion = priorSlips.stream().mapToInt(CourseRegistrationSlip::getVersionNumber).max().orElse(0) + 1;
        priorSlips.stream().filter(row -> !"REVOKED".equals(row.getStatus()))
            .forEach(row -> row.revoke(actorId, "Superseded by registration slip version " + nextVersion));
        String suffix = UUID.randomUUID().toString().replace("-", "");
        CourseRegistrationSlip slip = new CourseRegistrationSlip(registration.getStudentId(), registration.getId(),
            "CRS-" + suffix.substring(0, 20).toUpperCase(), UUID.randomUUID().toString(),
            registration.getAcademicPeriodId(), course.getId(), course.getCode(), course.getTitle(),
            course.getCreditUnits(), actorId, nextVersion);
        if (registration.getStatus() == RegistrationStatus.DROPPED) slip.markDropped();
        slip.assignInstitutionId(institutionId);
        slips.save(slip);
        auditService.record(actorId, "ISSUE", "COURSE_REGISTRATION_SLIP", slip.getId().toString(),
            "Registration slip version " + nextVersion + " issued");
    }

    private RegistrationDtos.CourseRegistrationSlipResponse toSlipResponse(CourseRegistrationSlip slip) {
        if (qrCodeRenderer == null) {
            throw new IllegalStateException("Registration slip QR generation is unavailable");
        }
        String path = "/documents/verify/registration-slip/" + slip.getInstitutionId()
            + "/" + slip.getVerificationCode();
        String baseUrl = publicBaseUrl == null ? "" : publicBaseUrl.trim().replaceAll("/+$", "");
        String contextPrefix = contextPath == null ? "" : contextPath.trim().replaceAll("^/+|/+$", "");
        String prefix = contextPrefix.isBlank() ? "" : "/" + contextPrefix;
        String payload;
        if (baseUrl.isBlank()) {
            payload = prefix + path;
        } else if (!prefix.isBlank() && baseUrl.endsWith(prefix)) {
            payload = baseUrl + path;
        } else {
            payload = baseUrl + prefix + path;
        }
        String qrCodeDataUri = "data:image/png;base64,"
            + Base64.getEncoder().encodeToString(qrCodeRenderer.qrPng(payload, 240));
        return new RegistrationDtos.CourseRegistrationSlipResponse(slip.getId(), slip.getCourseRegistrationId(),
            slip.getStudentId(), slip.getAcademicPeriodId(), slip.getCourseUnitId(), slip.getCourseCode(),
            slip.getCourseName(), slip.getCreditUnits(), slip.getStatus(), slip.getVersionNumber(),
            slip.getDocumentNumber(), slip.getVerificationCode(), slip.getIssuedAt(),
            "ISSUED".equals(slip.getStatus()) || "REISSUED".equals(slip.getStatus()), qrCodeDataUri);
    }

    private RegistrationDtos.Response toResponse(CourseRegistration registration) {
        return new RegistrationDtos.Response(registration.getId(), registration.getStudentId(),
            registration.getCourseUnitId(), registration.getAcademicPeriodId(), registration.getOfferingId(),
            registration.getStatus());
    }

    private String registrationKey(UUID academicPeriodId, UUID courseUnitId) {
        return academicPeriodId + ":" + courseUnitId;
    }

    private boolean registrationWindowOpen(UUID institutionId, AcademicPeriod period, LocalDate today) {
        if (registrationPeriods != null) {
            var configured = registrationPeriods.findFirstByInstitutionIdAndAcademicPeriodId(
                    institutionId, period.getId());
            if (configured.isPresent()) return configured.get().isOpenOn(today);
        }
        return (period.getRegistrationOpensOn() == null || !today.isBefore(period.getRegistrationOpensOn()))
                && (period.getRegistrationClosesOn() == null || !today.isAfter(period.getRegistrationClosesOn()));
    }

    private UUID authenticatedActorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated registration actor is required");
    }
}
