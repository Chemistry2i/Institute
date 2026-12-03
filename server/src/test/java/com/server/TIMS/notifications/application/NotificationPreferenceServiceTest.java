package com.server.TIMS.notifications.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.api.NotificationPreferenceDtos;
import com.server.TIMS.notifications.domain.NotificationPreference;
import com.server.TIMS.notifications.repository.NotificationCategoryPreferenceRepository;
import com.server.TIMS.notifications.repository.NotificationPreferenceRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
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
    private final NotificationCategoryPreferenceRepository categoryPreferences =
        mock(NotificationCategoryPreferenceRepository.class);
    private final UserAccountRepository accounts = mock(UserAccountRepository.class);
    private final AuditService audit = mock(AuditService.class);
    private final NotificationPreferenceService service =
        new NotificationPreferenceService(preferences, categoryPreferences, accounts, audit);

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
    }

    @Test
    void currentDefaultsEmailToEnabledWhenNoPreferenceExists() {
        UUID institutionId = UUID.randomUUID();
        UUID accountId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        authenticate(accountId, institutionId);
        when(accounts.findByIdAndInstitutionId(accountId, institutionId)).thenReturn(Optional.of(mock(UserAccount.class)));
        when(preferences.findByInstitutionIdAndRecipientUserId(institutionId, accountId))
            .thenReturn(Optional.empty());
        when(categoryPreferences.findAllByInstitutionIdAndRecipientUserIdOrderByCategoryAsc(institutionId, accountId))
            .thenReturn(java.util.List.of());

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
        authenticate(accountId, institutionId);
        UserAccount account = mock(UserAccount.class);
        when(account.getId()).thenReturn(accountId);
        when(accounts.findByIdAndInstitutionIdForUpdate(accountId, institutionId))
            .thenReturn(Optional.of(account));
        when(preferences.findByInstitutionIdAndRecipientUserId(institutionId, accountId))
            .thenReturn(Optional.empty());
        when(preferences.save(any(NotificationPreference.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(categoryPreferences.findAllByInstitutionIdAndRecipientUserIdOrderByCategoryAsc(institutionId, accountId))
            .thenReturn(java.util.List.of());

        NotificationPreferenceDtos.Response response =
            service.update(new NotificationPreferenceDtos.UpdateRequest(false));

        assertThat(response.emailEnabled()).isFalse();
        assertThat(response.recipientUserId()).isEqualTo(accountId);
        assertThat(response.updatedAt()).isNotNull();
        verify(audit).record(accountId, "UPDATE", "NOTIFICATION_PREFERENCES", accountId.toString(),
            "Notification channel and category preferences updated");
    }

    private void authenticate(UUID accountId, UUID institutionId) {
        TenantUserDetails principal = new TenantUserDetails(accountId, institutionId,
            "user@example.test", "password", true, java.util.List.of());
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
