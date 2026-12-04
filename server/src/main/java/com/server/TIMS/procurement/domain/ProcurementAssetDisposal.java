package com.server.TIMS.procurement.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "procurement_asset_disposals")
public class ProcurementAssetDisposal extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "asset_id", nullable = false, length = 36)
    private UUID assetId;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "requested_by", nullable = false, length = 36)
    private UUID requestedBy;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "decided_by", length = 36)
    private UUID decidedBy;
    @Column(nullable = false, length = 500)
    private String reason;
    @Column(nullable = false, length = 20)
    private String status = "PENDING";
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "decided_at")
    private Instant decidedAt;

    protected ProcurementAssetDisposal() {}

    public ProcurementAssetDisposal(UUID assetId, UUID requestedBy, String reason) {
        this.assetId = assetId;
        this.requestedBy = requestedBy;
        this.reason = reason;
    }

    public void decide(UUID actorId, boolean approved) {
        if (!"PENDING".equals(status)) throw new IllegalStateException("Disposal request was already decided");
        if (requestedBy.equals(actorId)) throw new IllegalArgumentException("A disposal requester cannot approve their own request");
        decidedBy = actorId;
        decidedAt = Instant.now();
        status = approved ? "APPROVED" : "REJECTED";
    }

    public UUID getAssetId() { return assetId; }
    public UUID getRequestedBy() { return requestedBy; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
