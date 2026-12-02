package com.server.TIMS.notifications.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.api.NotificationPreferenceDtos;
import com.server.TIMS.notifications.domain.NotificationPreference;
import com.server.TIMS.notifications.repository.NotificationPreferenceRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.student.domain.Student;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationPreferenceServiceTest {
    private final NotificationPreferenceRepository preferences = mock(NotificationPreferenceRepository.class);
    private final UserAccountRepository accounts = mock(UserAccountRepository.class);
    private final CurrentStudentProvider currentStudent = mock(CurrentStudentProvider.class);
    private final AuditService audit = mock(AuditService.class);
    private final NotificationPreferenceService service =
        new NotificationPreferenceService(preferences, accounts, currentStudent, audit);

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void currentDefaultsEmailToEnabledWhenNoPreferenceExists() {
        UUID institutionId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        Student student = mock(Student.class);
        when(student.getAccountId()).thenReturn(accountId);
        when(currentStudent.currentStudent()).thenReturn(student);
        when(preferences.findByInstitutionIdAndRecipientUserId(institutionId, accountId))
            .thenReturn(Optional.empty());

        NotificationPreferenceDtos.Response response = service.current();

        assertThat(response.emailEnabled()).isTrue();
        assertThat(response.recipientUserId()).isEqualTo(accountId);
        assertThat(response.updatedAt()).isNull();
    }

    @Test
    void updatePersistsAndAuditsTheAccountPreference() {
        UUID institutionId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        Student student = mock(Student.class);
        when(student.getAccountId()).thenReturn(accountId);
        when(currentStudent.currentStudent()).thenReturn(student);
        UserAccount account = mock(UserAccount.class);
        when(account.getId()).thenReturn(accountId);
        when(accounts.findByIdAndInstitutionIdForUpdate(accountId, institutionId))
            .thenReturn(Optional.of(account));
        when(preferences.findByInstitutionIdAndRecipientUserId(institutionId, accountId))
            .thenReturn(Optional.empty());
        when(preferences.save(any(NotificationPreference.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        NotificationPreferenceDtos.Response response =
            service.update(new NotificationPreferenceDtos.UpdateRequest(false));

        assertThat(response.emailEnabled()).isFalse();
        assertThat(response.recipientUserId()).isEqualTo(accountId);
        assertThat(response.updatedAt()).isNotNull();
        verify(audit).record(accountId, "UPDATE", "NOTIFICATION_PREFERENCES", accountId.toString(),
            "Email notification preference updated");
    }
}
