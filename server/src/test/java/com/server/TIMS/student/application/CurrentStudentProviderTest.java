package com.server.TIMS.student.application;

import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.repository.StudentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CurrentStudentProviderTest {
    private final StudentRepository students = mock(StudentRepository.class);
    private final CurrentStudentProvider provider = new CurrentStudentProvider(students);

    @AfterEach
    void clearSecurityContext() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolvesOnlyTheStudentLinkedToTheAuthenticatedTenantAccount() {
        UUID institutionId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        Student student = new Student("S-100", "Ari", "Student", "ari@example.test", UUID.randomUUID(), 2025);
        setActor(institutionId, accountId);
        when(students.findByInstitutionIdAndAccountId(institutionId, accountId))
            .thenReturn(Optional.of(student));

        assertThat(provider.currentStudent()).isSameAs(student);
        verify(students).findByInstitutionIdAndAccountId(institutionId, accountId);
    }

    @Test
    void deniesAccountsWithoutALinkedStudentRecord() {
        UUID institutionId = UUID.randomUUID();
        setActor(institutionId, UUID.randomUUID());
        when(students.findByInstitutionIdAndAccountId(institutionId,
            ((TenantUserDetails) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).getUserId()))
            .thenReturn(Optional.empty());

        assertThatThrownBy(provider::currentStudent)
            .isInstanceOf(AccessDeniedException.class)
            .hasMessage("Authenticated account is not linked to a student record");
    }

    @Test
    void deniesTenantMismatchBeforeLookingUpAStudent() {
        setActor(UUID.randomUUID(), UUID.randomUUID());
        TenantContext.setInstitutionId(UUID.randomUUID());

        assertThatThrownBy(provider::currentStudent)
            .isInstanceOf(AccessDeniedException.class)
            .hasMessage("An authenticated student account is required");
        verifyNoInteractions(students);
    }

    private void setActor(UUID institutionId, UUID accountId) {
        TenantContext.setInstitutionId(institutionId);
        TenantUserDetails account = new TenantUserDetails(accountId, institutionId,
            "student@example.test", "password", true, List.of());
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(account, null, account.getAuthorities()));
    }
}
