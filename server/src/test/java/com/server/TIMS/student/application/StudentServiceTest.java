package com.server.TIMS.student.application;

import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentLifecycleRequest;
import com.server.TIMS.student.domain.StudentLifecycleStatus;
import com.server.TIMS.student.domain.StudentLifecycleType;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentLifecycleRequestRepository;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.repository.StudentStatusHistoryRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudentServiceTest {
    @AfterEach
    void clearSecurityContext() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void reinstatementFromHoldRequiresLifecycleApproval() {
        UUID institutionId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        setActor(institutionId, UUID.randomUUID());
        Student student = new Student("STU-1", "Alex", "Student", "alex@example.test", UUID.randomUUID(), 2025);
        student.changeStatus(StudentStatus.ON_HOLD);
        StudentRepository students = mock(StudentRepository.class);
        when(students.findByIdAndInstitutionIdForUpdate(studentId, institutionId)).thenReturn(Optional.of(student));
        StudentService service = service(students, mock(StudentLifecycleRequestRepository.class));

        assertThatThrownBy(() -> service.changeStatus(studentId, StudentStatus.ACTIVE, "Return to study"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Reinstatement from a hold requires an approved lifecycle request");
        assertThat(student.getStatus()).isEqualTo(StudentStatus.ON_HOLD);
    }

    @Test
    void approvedCompletionMovesStudentToGraduatingAndRecordsHistory() {
        UUID institutionId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        UUID requesterId = UUID.randomUUID();
        setActor(institutionId, UUID.randomUUID());
        Student student = new Student("STU-2", "Sam", "Student", "sam@example.test", UUID.randomUUID(), 2024);
        StudentLifecycleRequest request = new StudentLifecycleRequest(studentId, StudentLifecycleType.COMPLETION,
            null, LocalDate.now(), "All programme requirements completed", "request-key", requesterId);
        request.assignInstitutionId(institutionId);
        StudentRepository students = mock(StudentRepository.class);
        StudentLifecycleRequestRepository requests = mock(StudentLifecycleRequestRepository.class);
        AcademicPeriodRepository periods = mock(AcademicPeriodRepository.class);
        when(requests.findByIdAndInstitutionId(requestId, institutionId)).thenReturn(Optional.of(request));
        when(requests.findByIdAndInstitutionIdForUpdate(requestId, institutionId)).thenReturn(Optional.of(request));
        when(students.findByIdAndInstitutionIdForUpdate(studentId, institutionId)).thenReturn(Optional.of(student));
        when(students.findByIdAndInstitutionId(studentId, institutionId)).thenReturn(Optional.of(student));
        when(periods.findAllByInstitutionIdAndActiveTrue(institutionId)).thenReturn(List.of());
        StudentService service = service(students, requests, periods);

        service.decideLifecycleRequest(requestId, true, "Verified");

        assertThat(student.getStatus()).isEqualTo(StudentStatus.GRADUATING);
        assertThat(request.getStatus()).isEqualTo(StudentLifecycleStatus.APPROVED);
    }

    private StudentService service(StudentRepository students, StudentLifecycleRequestRepository requests) {
        return service(students, requests, mock(AcademicPeriodRepository.class));
    }

    private StudentService service(StudentRepository students, StudentLifecycleRequestRepository requests,
                                   AcademicPeriodRepository periods) {
        return new StudentService(students, mock(ProgrammeRepository.class), periods,
            mock(CourseRegistrationRepository.class), requests, mock(StudentStatusHistoryRepository.class),
            mock(AuditService.class));
    }

    private void setActor(UUID institutionId, UUID userId) {
        TenantContext.setInstitutionId(institutionId);
        TenantUserDetails principal = new TenantUserDetails(userId, institutionId, "actor@example.test", "password",
            true, List.of());
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
