package com.server.TIMS.notifications.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_deliveries", uniqueConstraints = {
    @UniqueConstraint(name = "uq_notification_delivery_channel",
        columnNames = {"institution_id", "notification_id", "channel"})
})
public class NotificationDelivery extends InstitutionScopedEntity {
    @Column(name = "notification_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID notificationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private NotificationChannel channel;

    @Column(name = "recipient_address", nullable = false, length = 180)
    private String recipientAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationChannelStatus status = NotificationChannelStatus.QUEUE;

    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt = Instant.now();

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(name = "provider_message_id", length = 100)
    private String providerMessageId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected NotificationDelivery() {}

    public NotificationDelivery(UUID notificationId, NotificationChannel channel, String recipientAddress) {
        this.notificationId = notificationId;
        this.channel = channel;
        this.recipientAddress = recipientAddress;
    }

    public UUID getNotificationId() { return notificationId; }
    public NotificationChannel getChannel() { return channel; }
    public String getRecipientAddress() { return recipientAddress; }
    public NotificationChannelStatus getStatus() { return status; }
    public int getAttemptCount() { return attemptCount; }
    public String getLastError() { return lastError; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public Instant getSentAt() { return sentAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public String getProviderMessageId() { return providerMessageId; }
    public Instant getCreatedAt() { return createdAt; }

    public void scheduleFor(Instant scheduledAt) {
        nextAttemptAt = scheduledAt;
    }

    public void beginAttempt() {
        status = NotificationChannelStatus.PROCESSING;
        attemptCount++;
        nextAttemptAt = Instant.now().plusSeconds(600);
    }

    public void markSent(String providerMessageId) {
        status = NotificationChannelStatus.SENT;
        this.providerMessageId = providerMessageId;
        sentAt = Instant.now();
        lastError = null;
        nextAttemptAt = null;
    }

    public void markDelivered() {
        status = NotificationChannelStatus.DELIVERED;
        deliveredAt = Instant.now();
        lastError = null;
    }

    public void markFailed(String error, boolean retryable) {
        status = retryable
            ? NotificationChannelStatus.QUEUE
            : attemptCount >= 5 ? NotificationChannelStatus.DEAD_LETTER : NotificationChannelStatus.FAILED;
        lastError = error;
        nextAttemptAt = retryable ? Instant.now().plusSeconds(Math.min(3600, 60L << Math.min(attemptCount, 5))) : null;
    }

    public void retry() {
        status = NotificationChannelStatus.QUEUE;
        lastError = null;
        sentAt = null;
        deliveredAt = null;
        attemptCount = 0;
        nextAttemptAt = Instant.now();
    }
}
