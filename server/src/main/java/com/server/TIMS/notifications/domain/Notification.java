package com.server.TIMS.notifications.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification extends InstitutionScopedEntity {
    @Column(name = "recipient_user_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID recipientUserId;

    @Column(length = 180)
    private String recipient;

    @Column(name = "recipient_phone", length = 40)
    private String recipientPhone;

    @Column(nullable = false, length = 150)
    private String subject;

    @Column(nullable = false, length = 4000)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationCategory category = NotificationCategory.GENERAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationDeliveryStatus status = NotificationDeliveryStatus.QUEUE;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt = Instant.now();

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "read_at")
    private Instant readAt;

    @Column(name = "scheduled_at")
    private Instant scheduledAt;

    @Column(name = "template_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID templateId;

    @Column(name = "schedule_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID scheduleId;

    @Column(name = "campaign_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID campaignId;

    @Column(name = "created_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Notification() {}

    public Notification(UUID recipientUserId, String recipient, String subject, String body) {
        this(recipientUserId, recipient, null, subject, body, NotificationCategory.GENERAL, null, null, null);
    }

    public Notification(UUID recipientUserId, String recipient, String recipientPhone, String subject, String body,
                        NotificationCategory category, UUID templateId, UUID scheduleId, UUID createdBy) {
        this.recipientUserId = recipientUserId;
        this.recipient = recipient;
        this.recipientPhone = recipientPhone;
        this.subject = subject;
        this.body = body;
        this.category = category;
        this.templateId = templateId;
        this.scheduleId = scheduleId;
        this.createdBy = createdBy;
    }

    public UUID getRecipientUserId() { return recipientUserId; }
    public String getRecipient() { return recipient; }
    public String getRecipientPhone() { return recipientPhone; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
    public NotificationCategory getCategory() { return category; }
    public NotificationDeliveryStatus getStatus() { return status; }
    public int getAttemptCount() { return attemptCount; }
    public String getLastError() { return lastError; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public Instant getSentAt() { return sentAt; }
    public Instant getReadAt() { return readAt; }
    public Instant getScheduledAt() { return scheduledAt; }
    public UUID getTemplateId() { return templateId; }
    public UUID getScheduleId() { return scheduleId; }
    public UUID getCampaignId() { return campaignId; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void setScheduledAt(Instant scheduledAt) {
        this.scheduledAt = scheduledAt;
        this.nextAttemptAt = scheduledAt;
    }

    public void setCampaignId(UUID campaignId) {
        this.campaignId = campaignId;
    }

    public void markRead() {
        if (readAt == null) readAt = Instant.now();
    }

    public void markUnread() {
        readAt = null;
    }

    public void updateDeliveryState(List<NotificationDelivery> deliveries) {
        attemptCount = deliveries.stream().mapToInt(NotificationDelivery::getAttemptCount).sum();
        lastError = deliveries.stream().map(NotificationDelivery::getLastError).filter(java.util.Objects::nonNull)
            .findFirst().orElse(null);
        nextAttemptAt = deliveries.stream().map(NotificationDelivery::getNextAttemptAt)
            .filter(java.util.Objects::nonNull).min(Instant::compareTo).orElse(null);
        boolean pending = deliveries.stream().anyMatch(delivery ->
            delivery.getStatus() == NotificationChannelStatus.QUEUE
                || delivery.getStatus() == NotificationChannelStatus.PROCESSING);
        boolean failed = deliveries.stream().anyMatch(delivery ->
            delivery.getStatus() == NotificationChannelStatus.FAILED
                || delivery.getStatus() == NotificationChannelStatus.DEAD_LETTER);
        status = pending ? NotificationDeliveryStatus.QUEUE
            : failed ? NotificationDeliveryStatus.FAILED : NotificationDeliveryStatus.SENT;
        if (status == NotificationDeliveryStatus.SENT) {
            sentAt = deliveries.stream().map(NotificationDelivery::getSentAt)
                .filter(java.util.Objects::nonNull).max(Instant::compareTo).orElse(Instant.now());
        } else {
            sentAt = null;
        }
    }

    public void markFailed(String error) {
        status = NotificationDeliveryStatus.FAILED;
        lastError = error;
        attemptCount++;
        nextAttemptAt = Instant.now().plusSeconds(300);
    }

    public void markSent() {
        status = NotificationDeliveryStatus.SENT;
        attemptCount++;
        lastError = null;
        sentAt = Instant.now();
    }

    public void retry() {
        status = NotificationDeliveryStatus.QUEUE;
        lastError = null;
        nextAttemptAt = Instant.now();
    }
}
