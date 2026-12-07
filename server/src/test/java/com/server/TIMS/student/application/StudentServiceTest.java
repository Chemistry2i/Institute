package com.server.TIMS.student.application;

import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.graduation.application.GraduationService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.api.StudentDtos;
import com.server.TIMS.student.domain.StudentDocumentStatus;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentLifecycleRequest;
import com.server.TIMS.student.domain.StudentLifecycleStatus;
import com.server.TIMS.student.domain.StudentLifecycleType;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentLifecycleRequestRepository;
import com.server.TIMS.student.repository.StudentDocumentRepository;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.repository.StudentStatusHistoryRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StudentServiceTest {
    @AfterEach
    void clearSecurityContext() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void searchesWithinInstitutionUsingDirectoryFilters() {
        UUID institutionId = UUID.randomUUID();
        UUID programmeId = UUID.randomUUID();
        UUID campusId = UUID.randomUUID();
        setActor(institutionId, UUID.randomUUID());
        var pageable = PageRequest.of(0, 25);
        StudentRepository students = mock(StudentRepository.class);
        when(students.searchFiltered(institutionId, "alex", StudentStatus.ACTIVE, programmeId, campusId, 2025, pageable))
            .thenReturn(Page.empty(pageable));
        StudentService service = service(students, mock(StudentLifecycleRequestRepository.class));

        service.search(" alex ", StudentStatus.ACTIVE, programmeId, campusId, 2025, pageable);

        verify(students).searchFiltered(institutionId, "alex", StudentStatus.ACTIVE, programmeId, campusId, 2025, pageable);
    }

    @Test
    void overviewIncludesAccountDocumentAndLifecycleBacklogs() {
        UUID institutionId = UUID.randomUUID();
        setActor(institutionId, UUID.randomUUID());
        StudentRepository students = mock(StudentRepository.class);
        StudentLifecycleRequestRepository lifecycleRequests = mock(StudentLifecycleRequestRepository.class);
        StudentDocumentRepository documents = mock(StudentDocumentRepository.class);
        when(students.countStatusesByInstitutionId(institutionId)).thenReturn(List.of());
        when(students.countByInstitutionIdAndAccountIdIsNull(institutionId)).thenReturn(3L);
        when(documents.countByInstitutionIdAndStatus(institutionId, StudentDocumentStatus.RECEIVED)).thenReturn(5L);
        when(lifecycleRequests.countByInstitutionIdAndStatus(institutionId, StudentLifecycleStatus.PENDING)).thenReturn(2L);

        StudentDtos.OverviewResponse overview = service(students, lifecycleRequests,
            mock(AcademicPeriodRepository.class), mock(UserAccountRepository.class),
            mock(AuditService.class), documents).overview();

        assertThat(overview.totalStudents()).isZero();
        assertThat(overview.unlinkedAccounts()).isEqualTo(3L);
        assertThat(overview.pendingDocumentReviews()).isEqualTo(5L);
        assertThat(overview.pendingLifecycleRequests()).isEqualTo(2L);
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

    @Test
    void linksOnlyAnActiveVerifiedSameInstitutionAccountWithMatchingEmail() {
        UUID institutionId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        setActor(institutionId, actorId);
        Student student = new Student("STU-3", "Alex", "Student", "alex@example.test", UUID.randomUUID(), 2025);
        student.assignInstitutionId(institutionId);
        UserAccount account = mock(UserAccount.class);
        when(account.getId()).thenReturn(accountId);
        when(account.getEmail()).thenReturn("alex@example.test");
        when(account.isActive()).thenReturn(true);
        when(account.isEmailVerified()).thenReturn(true);
        StudentRepository students = mock(StudentRepository.class);
        UserAccountRepository accounts = mock(UserAccountRepository.class);
        AuditService audit = mock(AuditService.class);
        when(students.findByIdAndInstitutionIdForUpdate(studentId, institutionId)).thenReturn(Optional.of(student));
        when(accounts.findByIdAndInstitutionId(accountId, institutionId)).thenReturn(Optional.of(account));
        when(accounts.findByEmailIgnoreCaseAndInstitutionId("alex@example.test", institutionId)).thenReturn(Optional.of(account));
        StudentService service = service(students, mock(StudentLifecycleRequestRepository.class),
            mock(AcademicPeriodRepository.class), accounts, audit);

        service.linkAccount(studentId, new com.server.TIMS.student.api.StudentDtos.AccountLinkRequest(accountId, "Verified against student record"));

        assertThat(student.getAccountId()).isEqualTo(accountId);
        verify(audit).record(actorId, "LINK_ACCOUNT", "STUDENT", studentId.toString(),
            "Verified account " + accountId + " linked. Reason: Verified against student record");
    }

    @Test
    void rejectsLinkingAnAccountWithDifferentEmail() {
        UUID institutionId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        setActor(institutionId, UUID.randomUUID());
        Student student = new Student("STU-4", "Alex", "Student", "alex@example.test", UUID.randomUUID(), 2025);
        UserAccount account = mock(UserAccount.class);
        when(account.getEmail()).thenReturn("other@example.test");
        when(account.isActive()).thenReturn(true);
        when(account.isEmailVerified()).thenReturn(true);
        StudentRepository students = mock(StudentRepository.class);
        UserAccountRepository accounts = mock(UserAccountRepository.class);
        when(students.findByIdAndInstitutionIdForUpdate(studentId, institutionId)).thenReturn(Optional.of(student));
        when(accounts.findByIdAndInstitutionId(accountId, institutionId)).thenReturn(Optional.of(account));
        StudentService service = service(students, mock(StudentLifecycleRequestRepository.class),
            mock(AcademicPeriodRepository.class), accounts, mock(AuditService.class));

        assertThatThrownBy(() -> service.linkAccount(studentId,
            new com.server.TIMS.student.api.StudentDtos.AccountLinkRequest(accountId, "Validated identity")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Student and account email addresses must match");
        assertThat(student.getAccountId()).isNull();
    }

    @Test
    void ownProfileIsResolvedFromTheAuthenticatedAccount() {
        UUID institutionId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        setActor(institutionId, accountId);
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(studentId);
        StudentRepository students = mock(StudentRepository.class);
        when(students.findByInstitutionIdAndAccountId(institutionId, accountId))
            .thenReturn(Optional.of(student));
        StudentService service = service(students, mock(StudentLifecycleRequestRepository.class));

        assertThat(service.ownProfile().studentId()).isEqualTo(studentId);
        verify(students).findByInstitutionIdAndAccountId(institutionId, accountId);
    }

    @Test
    void ownProfileUpdateLocksAndAuditsOnlyTheAuthenticatedStudent() {
        UUID institutionId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        setActor(institutionId, accountId);
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(studentId);
        StudentRepository students = mock(StudentRepository.class);
        when(students.findByInstitutionIdAndAccountIdForUpdate(institutionId, accountId))
            .thenReturn(Optional.of(student));
        AuditService audit = mock(AuditService.class);
        StudentService service = service(students, mock(StudentLifecycleRequestRepository.class),
            mock(AcademicPeriodRepository.class), mock(UserAccountRepository.class), audit);
        StudentDtos.ProfileRequest request = new StudentDtos.ProfileRequest(
            " 555-1234 ", null, null, null, null, null, null, null);

        service.updateOwnProfile(request);

        verify(students).findByInstitutionIdAndAccountIdForUpdate(institutionId, accountId);
        verify(student).updateProfile("555-1234", null, null, null, null, null, null, null);
        verify(audit).record(accountId, "UPDATE_PROFILE", "STUDENT", studentId.toString(),
            "Student contact profile updated");
    }

    @Test
    void ownProfileDeniesUnlinkedAccounts() {
        UUID institutionId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        setActor(institutionId, accountId);
        StudentRepository students = mock(StudentRepository.class);
        when(students.findByInstitutionIdAndAccountId(institutionId, accountId)).thenReturn(Optional.empty());
        StudentService service = service(students, mock(StudentLifecycleRequestRepository.class));

        assertThatThrownBy(service::ownProfile)
            .isInstanceOf(AccessDeniedException.class)
            .hasMessage("Authenticated account is not linked to a student record");
    }

    private StudentService service(StudentRepository students, StudentLifecycleRequestRepository requests) {
        return service(students, requests, mock(AcademicPeriodRepository.class));
    }

    private StudentService service(StudentRepository students, StudentLifecycleRequestRepository requests,
                                   AcademicPeriodRepository periods) {
        return service(students, requests, periods, mock(UserAccountRepository.class), mock(AuditService.class));
    }

    private StudentService service(StudentRepository students, StudentLifecycleRequestRepository requests,
                                   AcademicPeriodRepository periods, UserAccountRepository accounts,
                                   AuditService audit) {
        return service(students, requests, periods, accounts, audit, mock(StudentDocumentRepository.class));
    }

    private StudentService service(StudentRepository students, StudentLifecycleRequestRepository requests,
                                   AcademicPeriodRepository periods, UserAccountRepository accounts,
                                   AuditService audit, StudentDocumentRepository documents) {
        return new StudentService(students, mock(ProgrammeRepository.class), periods,
            mock(CourseRegistrationRepository.class), requests, mock(StudentStatusHistoryRepository.class),
            audit, accounts, mock(GraduationService.class),
            mock(com.server.TIMS.institution.repository.CampusRepository.class), documents);
    }

    private void setActor(UUID institutionId, UUID userId) {
        TenantContext.setInstitutionId(institutionId);
        TenantUserDetails principal = new TenantUserDetails(userId, institutionId, "actor@example.test", "password",
            true, List.of());
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
