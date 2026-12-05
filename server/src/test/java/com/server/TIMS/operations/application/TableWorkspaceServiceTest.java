package com.server.TIMS.operations.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.assertThat;

class TableWorkspaceServiceTest {
    @AfterEach
    void clearContexts() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void workflowTransitionsFollowTableSpecificApprovalPaths() {
        assertThat(TableWorkspaceService.isTransitionAllowed(
            "financial_adjustment_requests", "PENDING", "APPROVED")).isFalse();
        assertThat(TableWorkspaceService.isTransitionAllowed(
            "financial_adjustment_requests", "PENDING", "IN_REVIEW")).isTrue();
        assertThat(TableWorkspaceService.isTransitionAllowed(
            "financial_adjustment_requests", "IN_REVIEW", "APPROVED")).isTrue();
        assertThat(TableWorkspaceService.isTransitionAllowed(
            "payroll_periods", "DRAFT", "APPROVED")).isFalse();
        assertThat(TableWorkspaceService.isTransitionAllowed(
            "meeting_attendees", "INVITED", "PRESENT")).isTrue();
    }

    @Test
    void createRejectsCallerSuppliedDecisionAttribution() {
        UUID institutionId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("admin@example.test", null, List.of()));

        UserAccount actor = mock(UserAccount.class);
        when(actor.getId()).thenReturn(actorId);
        UserAccountRepository users = mock(UserAccountRepository.class);
        when(users.findByEmailIgnoreCaseAndInstitutionId("admin@example.test", institutionId))
            .thenReturn(Optional.of(actor));
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForList(anyString(), any(Object[].class))).thenReturn(List.of(Map.of(
            "column_name", "decided_by", "data_type", "varchar", "column_type", "varchar(36)",
            "is_nullable", "YES")));

        TableWorkspaceService service = new TableWorkspaceService(jdbc, mock(AuditService.class), users);

        assertThatThrownBy(() -> service.create("course_exemptions", Set.of("course_exemptions"),
            Map.of("decided_by", UUID.randomUUID().toString())))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Field is managed by the system: decided_by");

        verify(jdbc).queryForList(anyString(), any(Object[].class));
        verifyNoMoreInteractions(jdbc);
    }

    @Test
    void searchRejectsOversizedTermsBeforeQueryingTheDatabase() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        TableWorkspaceService service = new TableWorkspaceService(
            jdbc, mock(AuditService.class), mock(UserAccountRepository.class));

        assertThatThrownBy(() -> service.search("course_exemptions",
            Set.of("course_exemptions"), "x".repeat(101), null, null, null, 0, 25))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Search text must be 100 characters or fewer");
        verifyNoInteractions(jdbc);
    }

    @Test
    void referenceSearchRejectsOversizedTermsBeforeResolvingSchema() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        TableWorkspaceService service = new TableWorkspaceService(
            jdbc, mock(AuditService.class), mock(UserAccountRepository.class));

        assertThatThrownBy(() -> service.referenceOptions("course_exemptions",
            "student_id", "x".repeat(101), Set.of("course_exemptions")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Search text must be 100 characters or fewer");
        verifyNoInteractions(jdbc);
    }
}
