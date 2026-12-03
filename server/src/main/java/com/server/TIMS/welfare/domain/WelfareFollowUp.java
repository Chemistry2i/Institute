package com.server.TIMS.welfare.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "welfare_follow_ups")
public class WelfareFollowUp extends InstitutionScopedEntity {
    @Column(name = "case_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID caseId;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 1200)
    private String description;

    @Column(name = "due_on")
    private LocalDate dueOn;

    @Column(name = "assigned_staff_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assignedStaffId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private WelfareFollowUpStatus status = WelfareFollowUpStatus.OPEN;

    @Column(name = "completion_note", nullable = false, length = 1200)
    private String completionNote = "";

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected WelfareFollowUp() {}

    public WelfareFollowUp(UUID caseId, String title, String description, LocalDate dueOn,
                           UUID assignedStaffId, UUID createdBy) {
        this.caseId = caseId;
        this.title = title;
        this.description = description;
        this.dueOn = dueOn;
        this.assignedStaffId = assignedStaffId;
        this.createdBy = createdBy;
    }

    public UUID getCaseId() { return caseId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDate getDueOn() { return dueOn; }
    public UUID getAssignedStaffId() { return assignedStaffId; }
    public WelfareFollowUpStatus getStatus() { return status; }
    public String getCompletionNote() { return completionNote; }
    public Instant getCompletedAt() { return completedAt; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void complete(String note) {
        if (status != WelfareFollowUpStatus.OPEN) {
            throw new IllegalArgumentException("Only open follow-ups can be completed");
        }
        status = WelfareFollowUpStatus.COMPLETED;
        completionNote = note;
        completedAt = Instant.now();
    }

    public void cancel() {
        if (status != WelfareFollowUpStatus.OPEN) {
            throw new IllegalArgumentException("Only open follow-ups can be cancelled");
        }
        status = WelfareFollowUpStatus.CANCELLED;
    }
}
