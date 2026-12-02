package com.server.TIMS.notifications.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.notifications.api.NotificationDtos;
import com.server.TIMS.notifications.domain.Notification;
import com.server.TIMS.notifications.domain.NotificationDeliveryStatus;
import com.server.TIMS.notifications.domain.NotificationPreference;
import com.server.TIMS.notifications.repository.NotificationPreferenceRepository;
import com.server.TIMS.notifications.repository.NotificationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final UserAccountRepository accounts;
    private final NotificationPreferenceRepository preferences;
    private final AuditService audit;

    public NotificationService(NotificationRepository notifications, UserAccountRepository accounts,
                               NotificationPreferenceRepository preferences, AuditService audit) {
        this.notifications = notifications;
        this.accounts = accounts;
        this.preferences = preferences;
        this.audit = audit;
    }

    @Transactional
    public NotificationDtos.Response create(NotificationDtos.CreateRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String recipient = request.recipient().trim().toLowerCase(java.util.Locale.ROOT);
        UserAccount recipientAccount = accounts.findByEmailIgnoreCaseAndInstitutionId(recipient, institutionId)
            .orElse(null);
        if (recipientAccount != null) {
            requireEmailEnabled(institutionId, recipientAccount.getId());
        }
        Notification notification = new Notification(recipientAccount == null ? null : recipientAccount.getId(), recipient,
            request.subject().trim(), request.body().trim());
        notification.assignInstitutionId(institutionId);
        notifications.save(notification);
        audit.record(actorId(), "QUEUE", "NOTIFICATION", notification.getId().toString(),
            "Notification queued for " + notification.getRecipient());
        return toResponse(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationDtos.Response> list() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return notifications.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId)
            .stream().map(this::toResponse).toList();
    }

    @Transactional
    public NotificationDtos.Response retry(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Notification notification = notifications.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        if (notification.getRecipientUserId() != null) {
            requireEmailEnabled(institutionId, notification.getRecipientUserId());
        }
        notification.retry();
        audit.record(actorId(), "RETRY", "NOTIFICATION", id.toString(), "Notification delivery retry queued");
        return toResponse(notification);
    }

    public NotificationDtos.Response toResponse(Notification notification) {
        return new NotificationDtos.Response(notification.getId(), notification.getRecipientUserId(),
            notification.getRecipient(), notification.getSubject(), notification.getBody(),
            notification.getStatus(), notification.getAttemptCount(), notification.getLastError(),
            notification.getNextAttemptAt(), notification.getSentAt(), notification.getCreatedAt());
    }

    private boolean emailEnabled(UUID institutionId, UUID recipientUserId) {
        return preferences.findByInstitutionIdAndRecipientUserId(institutionId, recipientUserId)
            .map(NotificationPreference::isEmailEnabled)
            .orElse(true);
    }

    private void requireEmailEnabled(UUID institutionId, UUID recipientUserId) {
        accounts.findByIdAndInstitutionIdForUpdate(recipientUserId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Recipient account is not available"));
        if (!emailEnabled(institutionId, recipientUserId)) {
            throw new IllegalArgumentException("Recipient has disabled email notifications");
        }
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated notification actor is required");
    }
}
