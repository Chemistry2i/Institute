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
@Table(name = "procurement_requisition_lines")
public class ProcurementRequisitionLine extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "requisition_id", nullable = false, length = 36)
    private UUID requisitionId;

    @Column(name = "line_number", nullable = false)
    private int lineNumber;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "inventory_item_id", length = 36)
    private UUID inventoryItemId;

    @Column(name = "item_description", nullable = false, length = 240)
    private String itemDescription;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal quantity;

    @Column(name = "unit_of_measure", nullable = false, length = 32)
    private String unitOfMeasure;

    @Column(name = "estimated_unit_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal estimatedUnitCost;

    protected ProcurementRequisitionLine() { }

    public ProcurementRequisitionLine(UUID requisitionId, int lineNumber, UUID inventoryItemId, String itemDescription,
                                      BigDecimal quantity, String unitOfMeasure, BigDecimal estimatedUnitCost) {
        this.requisitionId = requisitionId;
        this.lineNumber = lineNumber;
        this.inventoryItemId = inventoryItemId;
        this.itemDescription = itemDescription;
        this.quantity = quantity;
        this.unitOfMeasure = unitOfMeasure;
        this.estimatedUnitCost = estimatedUnitCost;
    }

    public UUID getRequisitionId() { return requisitionId; }
    public int getLineNumber() { return lineNumber; }
    public UUID getInventoryItemId() { return inventoryItemId; }
    public String getItemDescription() { return itemDescription; }
    public BigDecimal getQuantity() { return quantity; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public BigDecimal getEstimatedUnitCost() { return estimatedUnitCost; }
}
