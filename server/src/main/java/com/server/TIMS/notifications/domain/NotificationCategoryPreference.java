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
@Table(name = "notification_category_preferences", uniqueConstraints = {
    @UniqueConstraint(name = "uq_notification_category_preference",
        columnNames = {"institution_id", "recipient_user_id", "category"})
})
public class NotificationCategoryPreference extends InstitutionScopedEntity {
    @Column(name = "recipient_user_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID recipientUserId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationCategory category;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled = true;

    @Column(name = "sms_enabled", nullable = false)
    private boolean smsEnabled = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected NotificationCategoryPreference() {}

    public NotificationCategoryPreference(UUID recipientUserId, NotificationCategory category,
                                          boolean emailEnabled, boolean smsEnabled) {
        this.recipientUserId = recipientUserId;
        this.category = category;
        this.emailEnabled = emailEnabled;
        this.smsEnabled = smsEnabled;
    }

    public UUID getRecipientUserId() { return recipientUserId; }
    public NotificationCategory getCategory() { return category; }
    public boolean isEmailEnabled() { return emailEnabled; }
    public boolean isSmsEnabled() { return smsEnabled; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(boolean emailEnabled, boolean smsEnabled) {
        this.emailEnabled = emailEnabled;
        this.smsEnabled = smsEnabled;
        this.updatedAt = Instant.now();
    }
}
