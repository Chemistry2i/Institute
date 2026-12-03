package com.server.TIMS.procurement.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "procurement_stock_movements")
public class ProcurementStockMovement extends InstitutionScopedEntity {
    public enum Type { OPENING_BALANCE, RECEIPT, ISSUE, ADJUSTMENT }

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "inventory_item_id", nullable = false, length = 36)
    private UUID inventoryItemId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Type type;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal quantityChange;

    @Column(nullable = false, length = 500)
    private String reason;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "department_id", length = 36)
    private UUID departmentId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "issued_to", length = 36)
    private UUID issuedTo;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "related_order_id", length = 36)
    private UUID relatedOrderId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "recorded_by", nullable = false, length = 36)
    private UUID recordedBy;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();

    protected ProcurementStockMovement() { }

    public ProcurementStockMovement(UUID inventoryItemId, Type type, BigDecimal quantityChange, String reason,
                                    UUID departmentId, UUID issuedTo, UUID relatedOrderId, UUID recordedBy) {
        this.inventoryItemId = inventoryItemId;
        this.type = type;
        this.quantityChange = quantityChange;
        this.reason = reason;
        this.departmentId = departmentId;
        this.issuedTo = issuedTo;
        this.relatedOrderId = relatedOrderId;
        this.recordedBy = recordedBy;
    }

    public UUID getInventoryItemId() { return inventoryItemId; }
    public Type getType() { return type; }
    public BigDecimal getQuantityChange() { return quantityChange; }
    public String getReason() { return reason; }
    public UUID getDepartmentId() { return departmentId; }
    public UUID getIssuedTo() { return issuedTo; }
    public UUID getRelatedOrderId() { return relatedOrderId; }
    public UUID getRecordedBy() { return recordedBy; }
    public Instant getRecordedAt() { return recordedAt; }
}
