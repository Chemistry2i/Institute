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
@Table(name = "procurement_purchase_order_lines")
public class ProcurementPurchaseOrderLine extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "purchase_order_id", nullable = false, length = 36)
    private UUID purchaseOrderId;

    @Column(name = "line_number", nullable = false)
    private int lineNumber;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "requisition_line_id", nullable = false, length = 36)
    private UUID requisitionLineId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "inventory_item_id", length = 36)
    private UUID inventoryItemId;

    @Column(name = "item_description", nullable = false, length = 240)
    private String itemDescription;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal quantity;

    @Column(name = "unit_of_measure", nullable = false, length = 32)
    private String unitOfMeasure;

    @Column(name = "unit_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitCost;

    @Column(name = "received_quantity", nullable = false, precision = 19, scale = 4)
    private BigDecimal receivedQuantity = BigDecimal.ZERO;

    protected ProcurementPurchaseOrderLine() { }

    public ProcurementPurchaseOrderLine(UUID purchaseOrderId, int lineNumber, UUID requisitionLineId, UUID inventoryItemId,
                                        String itemDescription, BigDecimal quantity, String unitOfMeasure,
                                        BigDecimal unitCost) {
        this.purchaseOrderId = purchaseOrderId;
        this.lineNumber = lineNumber;
        this.requisitionLineId = requisitionLineId;
        this.inventoryItemId = inventoryItemId;
        this.itemDescription = itemDescription;
        this.quantity = quantity;
        this.unitOfMeasure = unitOfMeasure;
        this.unitCost = unitCost;
    }

    public void receive(BigDecimal amount) {
        if (amount.signum() <= 0 || receivedQuantity.add(amount).compareTo(quantity) > 0) {
            throw new IllegalArgumentException("Received quantity must be positive and cannot exceed the order");
        }
        receivedQuantity = receivedQuantity.add(amount);
    }

    public UUID getPurchaseOrderId() { return purchaseOrderId; }
    public int getLineNumber() { return lineNumber; }
    public UUID getRequisitionLineId() { return requisitionLineId; }
    public UUID getInventoryItemId() { return inventoryItemId; }
    public String getItemDescription() { return itemDescription; }
    public BigDecimal getQuantity() { return quantity; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public BigDecimal getUnitCost() { return unitCost; }
    public BigDecimal getReceivedQuantity() { return receivedQuantity; }
}
