package com.server.TIMS.operations.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "retention_approval_requests")
public class RetentionApprovalRequest extends InstitutionScopedEntity {
    @Column(name = "policy_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID policyId;

    @Column(name = "resource_type_snapshot", nullable = false, length = 40)
    private String resourceTypeSnapshot;

    @Column(name = "retention_days_snapshot", nullable = false)
    private int retentionDaysSnapshot;

    @Column(name = "cutoff_at", nullable = false)
    private Instant cutoffAt;

    @Column(name = "candidate_count", nullable = false)
    private long candidateCount;

    @Column(name = "request_reason", length = 500)
    private String requestReason;

    @Column(name = "requested_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt = Instant.now();

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decision_reason", length = 500)
    private String decisionReason;

    @Column(name = "executed_at")
    private Instant executedAt;

    @Column(name = "deleted_count", nullable = false)
    private long deletedCount;

    protected RetentionApprovalRequest() { }

    public RetentionApprovalRequest(UUID policyId, String resourceTypeSnapshot,
                                    int retentionDaysSnapshot, Instant cutoffAt,
                                    long candidateCount, UUID requestedBy, String requestReason) {
        this.policyId = policyId;
        this.resourceTypeSnapshot = resourceTypeSnapshot;
        this.retentionDaysSnapshot = retentionDaysSnapshot;
        this.cutoffAt = cutoffAt;
        this.candidateCount = candidateCount;
        this.requestedBy = requestedBy;
        this.requestReason = requestReason;
    }

    public UUID getPolicyId() { return policyId; }
    public String getResourceTypeSnapshot() { return resourceTypeSnapshot; }
    public int getRetentionDaysSnapshot() { return retentionDaysSnapshot; }
    public Instant getCutoffAt() { return cutoffAt; }
    public long getCandidateCount() { return candidateCount; }
    public String getRequestReason() { return requestReason; }
    public UUID getRequestedBy() { return requestedBy; }
    public Instant getRequestedAt() { return requestedAt; }
    public String getStatus() { return status; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecisionReason() { return decisionReason; }
    public Instant getExecutedAt() { return executedAt; }
    public long getDeletedCount() { return deletedCount; }

    public void decide(boolean approved, UUID actorId, String reason) {
        if (!"PENDING".equals(status)) throw new IllegalArgumentException("Retention approval request is already decided");
        if (requestedBy.equals(actorId)) throw new IllegalArgumentException("A different administrator must decide this request");
        status = approved ? "APPROVED" : "REJECTED";
        decidedBy = actorId;
        decidedAt = Instant.now();
        decisionReason = reason;
    }

    public void markExecuted(long count) {
        if (!"APPROVED".equals(status) || executedAt != null) {
            throw new IllegalStateException("Only an approved, unexecuted retention request can run");
        }
        deletedCount = count;
        executedAt = Instant.now();
        status = "EXECUTED";
    }
}
