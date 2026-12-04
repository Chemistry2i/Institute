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
@Table(name = "configuration_baseline_requests")
public class ConfigurationBaselineRequest extends InstitutionScopedEntity {
    @Column(name = "snapshot_json", nullable = false, columnDefinition = "TEXT")
    private String snapshotJson;

    @Column(nullable = false, length = 500)
    private String reason;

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

    @Column(name = "approved_at")
    private Instant approvedAt;

    protected ConfigurationBaselineRequest() { }

    public ConfigurationBaselineRequest(String snapshotJson, String reason, UUID requestedBy) {
        this.snapshotJson = snapshotJson;
        this.reason = reason;
        this.requestedBy = requestedBy;
    }

    public String getSnapshotJson() { return snapshotJson; }
    public String getReason() { return reason; }
    public UUID getRequestedBy() { return requestedBy; }
    public Instant getRequestedAt() { return requestedAt; }
    public String getStatus() { return status; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecisionReason() { return decisionReason; }
    public Instant getApprovedAt() { return approvedAt; }

    public void decide(boolean approved, UUID actorId, String reason) {
        if (!"PENDING".equals(status)) throw new IllegalArgumentException("Baseline request is already decided");
        if (requestedBy.equals(actorId)) throw new IllegalArgumentException("A different administrator must decide this request");
        status = approved ? "APPROVED" : "REJECTED";
        decidedBy = actorId;
        decidedAt = Instant.now();
        decisionReason = reason;
        if (approved) approvedAt = decidedAt;
    }
}
