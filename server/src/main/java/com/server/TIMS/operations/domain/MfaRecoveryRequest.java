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
@Table(name = "mfa_recovery_requests")
public class MfaRecoveryRequest extends InstitutionScopedEntity {
    @Column(name = "target_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID targetAccountId;

    @Column(name = "requested_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt = Instant.now();

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decision_reason", length = 500)
    private String decisionReason;

    protected MfaRecoveryRequest() { }

    public MfaRecoveryRequest(UUID targetAccountId, UUID requestedBy, String reason) {
        this.targetAccountId = targetAccountId;
        this.requestedBy = requestedBy;
        this.reason = reason;
    }

    public UUID getTargetAccountId() { return targetAccountId; }
    public UUID getRequestedBy() { return requestedBy; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public Instant getRequestedAt() { return requestedAt; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecisionReason() { return decisionReason; }

    public void decide(boolean approved, UUID actorId, String reason) {
        if (!"PENDING".equals(status)) throw new IllegalArgumentException("MFA recovery request is already decided");
        if (requestedBy.equals(actorId)) throw new IllegalArgumentException("A different administrator must decide this request");
        status = approved ? "APPROVED" : "REJECTED";
        decidedBy = actorId;
        decidedAt = Instant.now();
        decisionReason = reason;
    }
}
