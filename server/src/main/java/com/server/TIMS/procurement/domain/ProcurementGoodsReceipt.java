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
@Table(name = "procurement_goods_receipts")
public class ProcurementGoodsReceipt extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "purchase_order_id", nullable = false, length = 36)
    private UUID purchaseOrderId;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "received_by", nullable = false, length = 36)
    private UUID receivedBy;
    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();
    @Column(nullable = false, length = 1000)
    private String notes = "";

    protected ProcurementGoodsReceipt() {}

    public ProcurementGoodsReceipt(UUID purchaseOrderId, UUID receivedBy) {
        this.purchaseOrderId = purchaseOrderId;
        this.receivedBy = receivedBy;
    }

    public UUID getPurchaseOrderId() { return purchaseOrderId; }
    public UUID getReceivedBy() { return receivedBy; }
    public Instant getReceivedAt() { return receivedAt; }
}
