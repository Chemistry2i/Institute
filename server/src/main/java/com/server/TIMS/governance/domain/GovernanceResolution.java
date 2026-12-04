package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "governance_resolutions")
public class GovernanceResolution extends InstitutionScopedEntity {
    @Column(name = "meeting_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID meetingId;

    @Column(name = "resolution_number", nullable = false, length = 40)
    private String resolutionNumber;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(length = 1000)
    private String description;

    @Column(name = "assigned_to_account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assignedToAccountId;

    @Column(name = "due_on")
    private LocalDate dueOn;

    @Column(nullable = false, length = 30)
    private String status = "OPEN";

    @Column(name = "completed_at")
    private Instant completedAt;

    protected GovernanceResolution() {}

    public GovernanceResolution(UUID meetingId, String resolutionNumber, String title,
                                String description, UUID assignedToAccountId, LocalDate dueOn) {
        this.meetingId = meetingId;
        this.resolutionNumber = resolutionNumber;
        this.title = title;
        this.description = description;
        this.assignedToAccountId = assignedToAccountId;
        this.dueOn = dueOn;
    }

    public UUID getMeetingId() { return meetingId; }
    public String getResolutionNumber() { return resolutionNumber; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public UUID getAssignedToAccountId() { return assignedToAccountId; }
    public LocalDate getDueOn() { return dueOn; }
    public String getStatus() { return status; }
    public Instant getCompletedAt() { return completedAt; }

    public void updateStatus(String status) {
        this.status = status;
        this.completedAt = "COMPLETED".equals(status) ? Instant.now() : null;
    }
}
