package com.server.TIMS.notifications.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.api.NotificationDtos;
import com.server.TIMS.notifications.domain.NotificationPreference;
import com.server.TIMS.notifications.repository.NotificationPreferenceRepository;
import com.server.TIMS.notifications.repository.NotificationRepository;
import com.server.TIMS.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServicePreferenceTest {
    private final NotificationRepository notifications = mock(NotificationRepository.class);
    private final UserAccountRepository accounts = mock(UserAccountRepository.class);
    private final NotificationPreferenceRepository preferences = mock(NotificationPreferenceRepository.class);
    private final AuditService audit = mock(AuditService.class);
    private final NotificationService service =
        new NotificationService(notifications, accounts, preferences, audit);

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void createRejectsEmailToAnInternalRecipientWhoOptedOut() {
        UUID institutionId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        UserAccount recipient = mock(UserAccount.class);
        when(recipient.getId()).thenReturn(recipientId);
        when(accounts.findByEmailIgnoreCaseAndInstitutionId("student@example.test", institutionId))
            .thenReturn(Optional.of(recipient));
        when(accounts.findByIdAndInstitutionIdForUpdate(recipientId, institutionId))
            .thenReturn(Optional.of(recipient));
        NotificationPreference preference = mock(NotificationPreference.class);
        when(preference.isEmailEnabled()).thenReturn(false);
        when(preferences.findByInstitutionIdAndRecipientUserId(institutionId, recipientId))
            .thenReturn(Optional.of(preference));

        assertThatThrownBy(() -> service.create(new NotificationDtos.CreateRequest(
            "student@example.test", "Subject", "Body")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Recipient has disabled email notifications");

        verify(notifications, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
