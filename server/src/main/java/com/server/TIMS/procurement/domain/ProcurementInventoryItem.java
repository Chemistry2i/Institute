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
@Table(name = "procurement_inventory_items")
public class ProcurementInventoryItem extends InstitutionScopedEntity {
    @Column(name = "item_code", nullable = false, length = 48)
    private String itemCode;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(name = "unit_of_measure", nullable = false, length = 32)
    private String unitOfMeasure;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "campus_id", nullable = false, length = 36)
    private UUID campusId;

    @Column(name = "quantity_on_hand", nullable = false, precision = 19, scale = 4)
    private BigDecimal quantityOnHand = BigDecimal.ZERO;

    @Column(name = "reorder_level", nullable = false, precision = 19, scale = 4)
    private BigDecimal reorderLevel;

    @Column(nullable = false)
    private boolean active = true;

    protected ProcurementInventoryItem() { }

    public ProcurementInventoryItem(String itemCode, String name, String category, String unitOfMeasure,
                                    UUID campusId, BigDecimal quantityOnHand, BigDecimal reorderLevel) {
        this.itemCode = itemCode;
        this.name = name;
        this.category = category;
        this.unitOfMeasure = unitOfMeasure;
        this.campusId = campusId;
        this.quantityOnHand = quantityOnHand;
        this.reorderLevel = reorderLevel;
    }

    public void update(String name, String category, String unitOfMeasure, UUID campusId,
                       BigDecimal reorderLevel, boolean active) {
        this.name = name;
        this.category = category;
        this.unitOfMeasure = unitOfMeasure;
        this.campusId = campusId;
        this.reorderLevel = reorderLevel;
        this.active = active;
    }

    public void adjustStock(BigDecimal change) {
        BigDecimal updated = quantityOnHand.add(change);
        if (updated.signum() < 0) throw new IllegalArgumentException("Stock quantity cannot become negative");
        quantityOnHand = updated;
    }

    public String getItemCode() { return itemCode; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getUnitOfMeasure() { return unitOfMeasure; }
    public UUID getCampusId() { return campusId; }
    public BigDecimal getQuantityOnHand() { return quantityOnHand; }
    public BigDecimal getReorderLevel() { return reorderLevel; }
    public boolean isActive() { return active; }
}
