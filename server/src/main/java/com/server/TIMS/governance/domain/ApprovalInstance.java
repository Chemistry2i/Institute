package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "approval_instances")
public class ApprovalInstance extends InstitutionScopedEntity {
    @Column(name = "workflow_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID workflowId;

    @Column(name = "workflow_version", nullable = false)
    private int workflowVersion = 1;

    @Column(name = "entity_type", nullable = false, length = 60)
    private String entityType;

    @Column(name = "entity_id", nullable = false, length = 80)
    private String entityId;

    @Column(name = "academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(length = 1000)
    private String summary;

    @Column(name = "requested_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;

    @Column(name = "current_step_order", nullable = false)
    private int currentStepOrder = 1;

    @Column(nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "sla_escalated_at")
    private Instant slaEscalatedAt;

    protected ApprovalInstance() {}

    public ApprovalInstance(UUID workflowId, int workflowVersion, String entityType, String entityId, UUID academicUnitId,
                            String title, String summary, UUID requestedBy) {
        this.workflowId = workflowId;
        this.workflowVersion = workflowVersion;
        this.entityType = entityType;
        this.entityId = entityId;
        this.academicUnitId = academicUnitId;
        this.title = title;
        this.summary = summary;
        this.requestedBy = requestedBy;
    }

    public UUID getWorkflowId() { return workflowId; }
    public int getWorkflowVersion() { return workflowVersion; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public UUID getRequestedBy() { return requestedBy; }
    public int getCurrentStepOrder() { return currentStepOrder; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getSlaEscalatedAt() { return slaEscalatedAt; }

    public void advanceTo(int nextStepOrder) {
        this.currentStepOrder = nextStepOrder;
        this.status = "PENDING";
        this.updatedAt = Instant.now();
        this.slaEscalatedAt = null;
    }

    public void markStatus(String status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public void markSlaEscalated(Instant escalatedAt) {
        if (slaEscalatedAt == null) {
            slaEscalatedAt = escalatedAt;
        }
    }
}
