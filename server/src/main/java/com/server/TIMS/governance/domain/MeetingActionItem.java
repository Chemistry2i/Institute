package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "meeting_action_items")
public class MeetingActionItem extends InstitutionScopedEntity {
    @Column(name = "meeting_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID meetingId;
    @Column(name = "resolution_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID resolutionId;
    @Column(name = "title", nullable = false, length = 300)
    private String title;
    @Column(name = "responsible_user_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID responsibleUserId;
    @Column(name = "due_date")
    private LocalDate dueDate;
    @Column(name = "status", nullable = false, length = 30)
    private String status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected MeetingActionItem() {}

    public MeetingActionItem(UUID meetingId, UUID resolutionId, String title, UUID responsibleUserId, LocalDate dueDate, String status) {
        this.meetingId = meetingId;
        this.resolutionId = resolutionId;
        this.title = title;
        this.responsibleUserId = responsibleUserId;
        this.dueDate = dueDate;
        this.status = status;
    }

    public UUID getMeetingId() { return meetingId; }
    public UUID getResolutionId() { return resolutionId; }
    public String getTitle() { return title; }
    public UUID getResponsibleUserId() { return responsibleUserId; }
    public LocalDate getDueDate() { return dueDate; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setStatus(String status) { this.status = status; }
}
