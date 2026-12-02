package com.server.TIMS.registration.application;

import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.CoursePrerequisiteRepository;
import com.server.TIMS.academic.domain.CoursePrerequisite;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import com.server.TIMS.teaching.domain.CourseOffering;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.registration.api.RegistrationDtos;
import com.server.TIMS.registration.domain.CourseRegistration;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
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

    public RegistrationService(CourseRegistrationRepository registrations, StudentRepository students, CourseUnitRepository courses,
                              AcademicPeriodRepository periods, CoursePrerequisiteRepository prerequisites,
                              CourseOfferingRepository offerings, AuditService auditService) {
        this.registrations = registrations;
        this.students = students;
        this.courses = courses;
        this.periods = periods;
        this.prerequisites = prerequisites;
        this.offerings = offerings;
        this.auditService = auditService;
    }

    @Transactional
    public RegistrationDtos.Response register(RegistrationDtos.CreateRequest request) {
        var institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        if (student.getStatus() != StudentStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active students may register courses");
        }
        CourseUnit course = courses.findByIdAndInstitutionId(request.courseUnitId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course unit not found"));
        AcademicPeriod period = periods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        if (!period.isActive() || !course.isActive()) {
            throw new IllegalArgumentException("Course registration is closed for this academic period");
        }
        LocalDate today = LocalDate.now();
        if (period.getRegistrationOpensOn() != null && today.isBefore(period.getRegistrationOpensOn())) {
            throw new IllegalArgumentException("Course registration has not opened");
        }
        if (period.getRegistrationClosesOn() != null && today.isAfter(period.getRegistrationClosesOn())) {
            throw new IllegalArgumentException("Course registration window has closed");
        }
        if (!student.getProgrammeId().equals(course.getProgrammeId()) &&
            !offerings.findAllByInstitutionIdAndAcademicPeriodId(institutionId, period.getId()).stream()
                .anyMatch(offering -> offering.getProgrammeId().equals(student.getProgrammeId()) &&
                    offering.getCourseUnitId().equals(course.getId()))) {
            throw new IllegalArgumentException("Course is not eligible for the student's programme");
        }
        Set<UUID> passedCourseIds = registrations
            .findByInstitutionIdAndStudentIdAndStatus(
                institutionId, request.studentId(), RegistrationStatus.REGISTERED)
            .stream().map(CourseRegistration::getCourseUnitId).collect(Collectors.toSet());
        // Prerequisites completed in a prior/current registration are not sufficient for final academic results;
        // registering the prerequisite relation itself prevents missing prerequisite selections here.
        for (CoursePrerequisite prerequisite : prerequisites.findAllByInstitutionIdAndCourseUnitId(institutionId, course.getId())) {
            if (!passedCourseIds.contains(prerequisite.getPrerequisiteCourseId())) {
                throw new IllegalArgumentException("A course prerequisite has not been registered");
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
        if (registrations.existsByInstitutionIdAndStudentIdAndCourseUnitIdAndAcademicPeriodIdAndStatus(institutionId, request.studentId(), request.courseUnitId(), request.academicPeriodId(), RegistrationStatus.REGISTERED)) {
            throw new IllegalArgumentException("Student is already registered for this course unit");
        }
        int currentCredits = registrations.findByInstitutionIdAndStudentIdAndAcademicPeriodIdAndStatus(institutionId, request.studentId(), request.academicPeriodId(), RegistrationStatus.REGISTERED)
            .stream().mapToInt(registration -> courses.findByIdAndInstitutionId(registration.getCourseUnitId(), institutionId)
                .map(CourseUnit::getCreditUnits)
                .orElseThrow(() -> new IllegalStateException("A registered course unit is missing from this institution"))).sum();
        if (currentCredits + course.getCreditUnits() > MAX_CREDIT_LOAD) {
            throw new IllegalArgumentException("Registration exceeds the 30-credit semester limit");
        }
        CourseRegistration registration = new CourseRegistration(request.studentId(), request.courseUnitId(),
            request.academicPeriodId(), offering == null ? null : offering.getId());
        registration.assignInstitutionId(institutionId);
        registrations.save(registration);
        auditService.record(null, "REGISTER", "COURSE_REGISTRATION", registration.getId().toString(), "Course unit registered");
        return toResponse(registration);
    }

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

    @Transactional
    public RegistrationDtos.Response requestDrop(UUID registrationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CourseRegistration registration = registrations.findByIdAndInstitutionId(registrationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course registration not found"));
        registration.requestDrop();
        auditService.record(null, "REQUEST_DROP", "COURSE_REGISTRATION", registrationId.toString(), "Course drop request submitted");
        return toResponse(registration);
    }

    @Transactional
    public RegistrationDtos.Response approveDrop(UUID registrationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        CourseRegistration registration = registrations.findByIdAndInstitutionId(registrationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Course registration not found"));
        registration.approveDrop();
        auditService.record(null, "APPROVE_DROP", "COURSE_REGISTRATION", registrationId.toString(), "Course drop approved");
        return toResponse(registration);
    }

    private RegistrationDtos.Response toResponse(CourseRegistration registration) {
        return new RegistrationDtos.Response(registration.getId(), registration.getStudentId(),
            registration.getCourseUnitId(), registration.getAcademicPeriodId(), registration.getOfferingId(),
            registration.getStatus());
    }
}
