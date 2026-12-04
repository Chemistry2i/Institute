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
@Table(name = "procurement_asset_handovers")
public class ProcurementAssetHandover extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "asset_id", nullable = false, length = 36)
    private UUID assetId;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "from_account_id", length = 36)
    private UUID fromAccountId;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "to_account_id", nullable = false, length = 36)
    private UUID toAccountId;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "approved_by", nullable = false, length = 36)
    private UUID approvedBy;
    @Column(name = "reason", nullable = false, length = 500)
    private String reason;
    @Column(name = "handed_over_at", nullable = false)
    private Instant handedOverAt = Instant.now();

    protected ProcurementAssetHandover() {}

    public ProcurementAssetHandover(UUID assetId, UUID fromAccountId, UUID toAccountId, UUID approvedBy, String reason) {
        this.assetId = assetId;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.approvedBy = approvedBy;
        this.reason = reason;
    }
}
