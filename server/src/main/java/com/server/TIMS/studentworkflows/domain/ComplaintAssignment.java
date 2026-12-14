package com.server.TIMS.studentworkflows.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "complaint_assignments")
public class ComplaintAssignment extends InstitutionScopedEntity {
    @Column(name = "complaint_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID complaintId;

    @Column(name = "assignee_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assignedToUserId;

    @Column(name = "assigned_department", length = 160)
    private String assignedDepartment;

    @Column(length = 40)
    private String priority;

    @Column(name = "due_at")
    private Instant dueAt;

    @Column(nullable = false, length = 30)
    private String status = "ASSIGNED";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ComplaintAssignment() {}

    public ComplaintAssignment(UUID complaintId, UUID assignedToUserId, String assignedDepartment,
                               String priority, Instant dueAt) {
        this.complaintId = complaintId;
        this.assignedToUserId = assignedToUserId;
        this.assignedDepartment = assignedDepartment;
        this.priority = priority;
        this.dueAt = dueAt;
    }

    public void updateStatus(String status) {
        if (status != null) this.status = status;
    }

    public UUID getComplaintId() { return complaintId; }
    public UUID getAssignedToUserId() { return assignedToUserId; }
    public String getAssignedDepartment() { return assignedDepartment; }
    public String getPriority() { return priority; }
    public Instant getDueAt() { return dueAt; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
