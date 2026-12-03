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
@Table(name = "notification_schedules")
public class NotificationSchedule extends InstitutionScopedEntity {
    @Column(name = "template_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID templateId;

    @Column(name = "recipient_user_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID recipientUserId;

    @Column(name = "recipient_email", length = 180)
    private String recipientEmail;

    @Column(name = "recipient_phone", length = 40)
    private String recipientPhone;

    @Column(name = "email_enabled", nullable = false)
    private boolean emailEnabled;

    @Column(name = "sms_enabled", nullable = false)
    private boolean smsEnabled;

    @Column(name = "variables_json", nullable = false, length = 4000)
    private String variablesJson;

    @Column(name = "next_run_at", nullable = false)
    private Instant nextRunAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationScheduleFrequency frequency;

    @Column(name = "ends_at")
    private Instant endsAt;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    @Column(name = "last_run_at")
    private Instant lastRunAt;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected NotificationSchedule() {}

    public NotificationSchedule(UUID templateId, UUID recipientUserId, String recipientEmail,
                                String recipientPhone, boolean emailEnabled, boolean smsEnabled,
                                String variablesJson, Instant nextRunAt,
                                NotificationScheduleFrequency frequency, Instant endsAt, UUID createdBy) {
        this.templateId = templateId;
        this.recipientUserId = recipientUserId;
        this.recipientEmail = recipientEmail;
        this.recipientPhone = recipientPhone;
        this.emailEnabled = emailEnabled;
        this.smsEnabled = smsEnabled;
        this.variablesJson = variablesJson;
        this.nextRunAt = nextRunAt;
        this.frequency = frequency;
        this.endsAt = endsAt;
        this.createdBy = createdBy;
    }

    public UUID getTemplateId() { return templateId; }
    public UUID getRecipientUserId() { return recipientUserId; }
    public String getRecipientEmail() { return recipientEmail; }
    public String getRecipientPhone() { return recipientPhone; }
    public boolean isEmailEnabled() { return emailEnabled; }
    public boolean isSmsEnabled() { return smsEnabled; }
    public String getVariablesJson() { return variablesJson; }
    public Instant getNextRunAt() { return nextRunAt; }
    public NotificationScheduleFrequency getFrequency() { return frequency; }
    public Instant getEndsAt() { return endsAt; }
    public boolean isActive() { return active; }
    public Instant getLastRunAt() { return lastRunAt; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void advance(Instant now) {
        lastRunAt = now;
        if (frequency == NotificationScheduleFrequency.ONCE) {
            active = false;
            return;
        }
        Instant next = switch (frequency) {
            case DAILY -> nextRunAt.plusSeconds(86400);
            case WEEKLY -> nextRunAt.plusSeconds(604800);
            case MONTHLY -> nextRunAt.atZone(java.time.ZoneOffset.UTC).plusMonths(1).toInstant();
            case ONCE -> nextRunAt;
        };
        if (endsAt != null && next.isAfter(endsAt)) {
            active = false;
        } else {
            nextRunAt = next;
        }
    }

    public void cancel() {
        active = false;
    }
}
