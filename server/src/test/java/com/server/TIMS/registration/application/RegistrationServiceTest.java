package com.server.TIMS.registration.application;

import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CoursePrerequisiteRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.Semester;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.registration.api.RegistrationDtos;
import com.server.TIMS.registration.domain.CourseRegistration;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.teaching.repository.CourseOfferingRepository;
import com.server.TIMS.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegistrationServiceTest {
    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void rejectsRegistrationForUnknownStudent() {
        CourseRegistrationRepository registrations = mock(CourseRegistrationRepository.class);
        StudentRepository students = mock(StudentRepository.class);
        CourseUnitRepository courses = mock(CourseUnitRepository.class);
        AcademicPeriodRepository periods = mock(AcademicPeriodRepository.class);
        UUID studentId = UUID.randomUUID();
        UUID institutionId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        when(students.findByIdAndInstitutionId(studentId, institutionId)).thenReturn(Optional.empty());

        RegistrationService service = new RegistrationService(registrations, students, courses, periods,
            mock(CoursePrerequisiteRepository.class), mock(CourseOfferingRepository.class), mock(AuditService.class));

        try {
            assertThatThrownBy(() -> service.register(new com.server.TIMS.registration.api.RegistrationDtos.CreateRequest(studentId, UUID.randomUUID(), UUID.randomUUID())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Student not found");
        } finally {
            TenantContext.clear();
        }
    }

    @Test
    void returnsCourseAndPeriodLabelsForStudentRegistrationHistory() {
        UUID institutionId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID registrationId = UUID.randomUUID();
        UUID courseId = UUID.randomUUID();
        UUID periodId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        CourseRegistrationRepository registrations = mock(CourseRegistrationRepository.class);
        CourseUnitRepository courses = mock(CourseUnitRepository.class);
        AcademicPeriodRepository periods = mock(AcademicPeriodRepository.class);
        CourseRegistration registration = mock(CourseRegistration.class);
        CourseUnit course = mock(CourseUnit.class);
        AcademicPeriod period = mock(AcademicPeriod.class);
        when(registrations.findAllByInstitutionIdAndStudentId(institutionId, studentId))
            .thenReturn(List.of(registration));
        when(registration.getId()).thenReturn(registrationId);
        when(registration.getCourseUnitId()).thenReturn(courseId);
        when(registration.getAcademicPeriodId()).thenReturn(periodId);
        when(registration.getStatus()).thenReturn(com.server.TIMS.registration.domain.RegistrationStatus.REGISTERED);
        when(courses.findByIdAndInstitutionId(courseId, institutionId)).thenReturn(Optional.of(course));
        when(periods.findByIdAndInstitutionId(periodId, institutionId)).thenReturn(Optional.of(period));
        when(course.getCode()).thenReturn("CSC204");
        when(course.getTitle()).thenReturn("Data Structures");
        when(course.getCreditUnits()).thenReturn(4);
        when(period.getAcademicYear()).thenReturn("2026/27");
        when(period.getSemester()).thenReturn(Semester.SEMESTER_ONE);

        RegistrationService service = new RegistrationService(registrations, mock(StudentRepository.class), courses,
            periods, mock(CoursePrerequisiteRepository.class), mock(CourseOfferingRepository.class),
            mock(AuditService.class));

        List<RegistrationDtos.StudentHistoryResponse> history = service.studentRegistrationHistory(studentId);

        assertThat(history).containsExactly(new RegistrationDtos.StudentHistoryResponse(
            registrationId, "CSC204", "Data Structures", 4, "2026/27", "SEMESTER_ONE",
            com.server.TIMS.registration.domain.RegistrationStatus.REGISTERED));
    }
}
