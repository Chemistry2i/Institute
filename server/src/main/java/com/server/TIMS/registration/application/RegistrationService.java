package com.server.TIMS.registration.application;

import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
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

@Service
public class RegistrationService {
    private static final int MAX_CREDIT_LOAD = 30;
    private final CourseRegistrationRepository registrations;
    private final StudentRepository students;
    private final CourseUnitRepository courses;
    private final AcademicPeriodRepository periods;
    private final AuditService auditService;

    public RegistrationService(CourseRegistrationRepository registrations, StudentRepository students, CourseUnitRepository courses, AcademicPeriodRepository periods, AuditService auditService) {
        this.registrations = registrations;
        this.students = students;
        this.courses = courses;
        this.periods = periods;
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
        CourseRegistration registration = new CourseRegistration(request.studentId(), request.courseUnitId(), request.academicPeriodId());
        registration.assignInstitutionId(institutionId);
        registrations.save(registration);
        auditService.record(null, "REGISTER", "COURSE_REGISTRATION", registration.getId().toString(), "Course unit registered");
        return toResponse(registration);
    }

    @Transactional(readOnly = true)
    public java.util.List<RegistrationDtos.Response> studentRegistrations(UUID studentId, UUID academicPeriodId) {
        return registrations.findByInstitutionIdAndStudentIdAndAcademicPeriodIdAndStatus(
            TenantContext.requireInstitutionId(), studentId, academicPeriodId, RegistrationStatus.REGISTERED)
            .stream().map(this::toResponse).toList();
    }

    private RegistrationDtos.Response toResponse(CourseRegistration registration) {
        return new RegistrationDtos.Response(registration.getId(), registration.getStudentId(), registration.getCourseUnitId(), registration.getAcademicPeriodId(), registration.getStatus());
    }
}
