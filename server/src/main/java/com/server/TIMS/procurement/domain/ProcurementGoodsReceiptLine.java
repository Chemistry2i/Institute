package com.server.TIMS.procurement.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "procurement_goods_receipt_lines")
public class ProcurementGoodsReceiptLine extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "goods_receipt_id", nullable = false, length = 36)
    private UUID goodsReceiptId;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "purchase_order_line_id", nullable = false, length = 36)
    private UUID purchaseOrderLineId;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal quantity;

    protected ProcurementGoodsReceiptLine() {}

    public ProcurementGoodsReceiptLine(UUID goodsReceiptId, UUID purchaseOrderLineId, BigDecimal quantity) {
        this.goodsReceiptId = goodsReceiptId;
        this.purchaseOrderLineId = purchaseOrderLineId;
        this.quantity = quantity;
    }

    public UUID getGoodsReceiptId() { return goodsReceiptId; }
    public UUID getPurchaseOrderLineId() { return purchaseOrderLineId; }
    public BigDecimal getQuantity() { return quantity; }
}
