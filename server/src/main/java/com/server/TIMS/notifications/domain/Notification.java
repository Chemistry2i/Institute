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
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification extends InstitutionScopedEntity {
    @Column(name = "recipient_user_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID recipientUserId;

    @Column(nullable = false, length = 180)
    private String recipient;

    @Column(nullable = false, length = 150)
    private String subject;

    @Column(nullable = false, length = 4000)
    private String body;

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

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Notification() {}

    public Notification(UUID recipientUserId, String recipient, String subject, String body) {
        this.recipientUserId = recipientUserId;
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
    }

    public UUID getRecipientUserId() { return recipientUserId; }
    public String getRecipient() { return recipient; }
    public String getSubject() { return subject; }
    public String getBody() { return body; }
    public NotificationDeliveryStatus getStatus() { return status; }
    public int getAttemptCount() { return attemptCount; }
    public String getLastError() { return lastError; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public Instant getSentAt() { return sentAt; }
    public Instant getCreatedAt() { return createdAt; }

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
