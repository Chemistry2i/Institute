package com.server.TIMS.notifications.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.api.NotificationDtos;
import com.server.TIMS.notifications.domain.NotificationPreference;
import com.server.TIMS.notifications.domain.NotificationCategory;
import com.server.TIMS.notifications.domain.NotificationChannel;
import com.server.TIMS.notifications.domain.NotificationTemplate;
import com.server.TIMS.notifications.domain.Notification;
import com.server.TIMS.notifications.domain.NotificationDelivery;
import com.server.TIMS.notifications.repository.NotificationCategoryPreferenceRepository;
import com.server.TIMS.notifications.repository.NotificationDeliveryRepository;
import com.server.TIMS.notifications.repository.NotificationPreferenceRepository;
import com.server.TIMS.notifications.repository.NotificationRepository;
import com.server.TIMS.notifications.repository.NotificationScheduleRepository;
import com.server.TIMS.notifications.repository.NotificationTemplateRepository;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class NotificationServicePreferenceTest {
    private final NotificationRepository notifications = mock(NotificationRepository.class);
    private final NotificationDeliveryRepository deliveries = mock(NotificationDeliveryRepository.class);
    private final NotificationTemplateRepository templates = mock(NotificationTemplateRepository.class);
    private final NotificationScheduleRepository schedules = mock(NotificationScheduleRepository.class);
    private final UserAccountRepository accounts = mock(UserAccountRepository.class);
    private final NotificationPreferenceRepository preferences = mock(NotificationPreferenceRepository.class);
    private final NotificationCategoryPreferenceRepository categoryPreferences =
        mock(NotificationCategoryPreferenceRepository.class);
    private final AuditService audit = mock(AuditService.class);
    private final AuditEventRepository auditEvents = mock(AuditEventRepository.class);
    private final NotificationService service =
        new NotificationService(notifications, deliveries, templates, schedules, preferences,
            categoryPreferences, accounts, auditEvents, audit);

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
        SecurityContextHolder.clearContext();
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
        when(recipient.isActive()).thenReturn(true);
        when(accounts.findByIdAndInstitutionId(recipientId, institutionId))
            .thenReturn(Optional.of(recipient));
        NotificationPreference preference = mock(NotificationPreference.class);
        when(preference.isEmailEnabled()).thenReturn(false);
        when(preferences.findByInstitutionIdAndRecipientUserId(institutionId, recipientId))
            .thenReturn(Optional.of(preference));
        when(categoryPreferences.findByInstitutionIdAndRecipientUserIdAndCategory(
            institutionId, recipientId, com.server.TIMS.notifications.domain.NotificationCategory.GENERAL))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(new NotificationDtos.CreateRequest(
            null, "student@example.test", null, java.util.List.of(
                com.server.TIMS.notifications.domain.NotificationChannel.EMAIL), java.util.Map.of(),
            null, "Subject", "Body")))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Recipient has disabled EMAIL notifications for GENERAL");

        verify(notifications, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void admissionSubmissionAcknowledgementQueuesBothChannelsForAnExternalApplicant() {
        UUID institutionId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        when(notifications.save(org.mockito.ArgumentMatchers.any(Notification.class))).thenAnswer(invocation -> {
            Notification notification = invocation.getArgument(0);
            ReflectionTestUtils.setField(notification, "id", UUID.randomUUID());
            return notification;
        });

        service.queueAdmissionSubmissionAcknowledgement(institutionId, " Applicant@example.test ",
            "+256 700 123 456", "Application received", "Your application was received.");

        var deliveryCaptor = org.mockito.ArgumentCaptor.forClass(NotificationDelivery.class);
        verify(deliveries, org.mockito.Mockito.times(2)).save(deliveryCaptor.capture());
        org.assertj.core.api.Assertions.assertThat(deliveryCaptor.getAllValues())
            .extracting(NotificationDelivery::getChannel)
            .containsExactlyInAnyOrder(NotificationChannel.EMAIL, NotificationChannel.SMS);
        verify(accounts, never()).findByEmailIgnoreCaseAndInstitutionId(
            org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void createRendersAccountVariablesAndRequiresOnlyManualTemplateValues() {
        UUID institutionId = UUID.randomUUID();
        UUID recipientId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID templateId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            new TenantUserDetails(actorId, institutionId, "staff@example.test", "", true, List.of()), null, List.of()));
        UserAccount recipient = mock(UserAccount.class);
        when(recipient.getId()).thenReturn(recipientId);
        when(recipient.getEmail()).thenReturn("student@example.test");
        when(recipient.getFirstName()).thenReturn("Sam");
        when(recipient.getLastName()).thenReturn("Student");
        when(recipient.isActive()).thenReturn(true);
        when(accounts.findByEmailIgnoreCaseAndInstitutionId("student@example.test", institutionId))
            .thenReturn(Optional.of(recipient));
        when(accounts.findByIdAndInstitutionId(recipientId, institutionId)).thenReturn(Optional.of(recipient));
        when(preferences.findByInstitutionIdAndRecipientUserId(institutionId, recipientId))
            .thenReturn(Optional.empty());
        when(categoryPreferences.findByInstitutionIdAndRecipientUserIdAndCategory(
            institutionId, recipientId, NotificationCategory.ACADEMIC)).thenReturn(Optional.empty());
        NotificationTemplate template = new NotificationTemplate("term-update", "Term update",
            NotificationCategory.ACADEMIC, "Hello {{firstName}}",
            "Your {{term}} results are available.", List.of("firstName", "term"));
        when(templates.findByIdAndInstitutionId(templateId, institutionId)).thenReturn(Optional.of(template));
        when(notifications.save(org.mockito.ArgumentMatchers.any(Notification.class))).thenAnswer(invocation -> {
            Notification notification = invocation.getArgument(0);
            ReflectionTestUtils.setField(notification, "id", UUID.randomUUID());
            return notification;
        });

        NotificationDtos.Response response = service.create(new NotificationDtos.CreateRequest(
            templateId, "student@example.test", null, List.of(NotificationChannel.EMAIL),
            Map.of("term", "Spring"), null, null, null));

        org.assertj.core.api.Assertions.assertThat(response.subject()).isEqualTo("Hello Sam");
        org.assertj.core.api.Assertions.assertThat(response.body()).isEqualTo("Your Spring results are available.");
    }
}
