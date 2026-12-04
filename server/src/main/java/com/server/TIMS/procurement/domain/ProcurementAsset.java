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
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "procurement_assets")
public class ProcurementAsset extends InstitutionScopedEntity {
    public enum Status { IN_SERVICE, UNDER_REPAIR, DISPOSED }

    @Column(name = "asset_tag", nullable = false, length = 48)
    private String assetTag;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(name = "serial_number", length = 100)
    private String serialNumber;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "campus_id", nullable = false, length = 36)
    private UUID campusId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "department_id", nullable = false, length = 36)
    private UUID departmentId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "assigned_to", length = 36)
    private UUID assignedTo;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "inventory_item_id", length = 36)
    private UUID inventoryItemId;

    @Column(name = "acquired_on", nullable = false)
    private LocalDate acquiredOn;

    @Column(name = "acquisition_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal acquisitionCost;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 1000)
    private String notes = "";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.IN_SERVICE;

    protected ProcurementAsset() { }

    public ProcurementAsset(String assetTag, String name, String category, String serialNumber, UUID campusId,
                            UUID departmentId, UUID assignedTo, UUID inventoryItemId, LocalDate acquiredOn,
                            BigDecimal acquisitionCost, String currency, String notes) {
        this.assetTag = assetTag;
        update(name, category, serialNumber, campusId, departmentId, assignedTo, acquiredOn,
            inventoryItemId, acquisitionCost, currency, notes);
    }

    public void update(String name, String category, String serialNumber, UUID campusId, UUID departmentId,
                       UUID assignedTo, LocalDate acquiredOn, UUID inventoryItemId, BigDecimal acquisitionCost,
                       String currency, String notes) {
        if (status == Status.DISPOSED) {
            throw new IllegalArgumentException("Disposed assets cannot be edited");
        }
        this.name = name;
        this.category = category;
        this.serialNumber = serialNumber;
        this.campusId = campusId;
        this.departmentId = departmentId;
        this.assignedTo = assignedTo;
        this.inventoryItemId = inventoryItemId;
        this.acquiredOn = acquiredOn;
        this.acquisitionCost = acquisitionCost;
        this.currency = currency;
        this.notes = notes;
    }

    public void setStatus(Status status) {
        if (this.status == Status.DISPOSED && status != Status.DISPOSED) {
            throw new IllegalArgumentException("Disposed assets cannot return to service");
        }
        this.status = status;
        if (status == Status.DISPOSED) this.assignedTo = null;
    }
    public void assignCustodian(UUID accountId) {
        if (status == Status.DISPOSED) throw new IllegalArgumentException("Disposed assets cannot be reassigned");
        this.assignedTo = accountId;
    }
    public String getAssetTag() { return assetTag; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getSerialNumber() { return serialNumber; }
    public UUID getCampusId() { return campusId; }
    public UUID getDepartmentId() { return departmentId; }
    public UUID getAssignedTo() { return assignedTo; }
    public UUID getInventoryItemId() { return inventoryItemId; }
    public LocalDate getAcquiredOn() { return acquiredOn; }
    public BigDecimal getAcquisitionCost() { return acquisitionCost; }
    public String getCurrency() { return currency; }
    public String getNotes() { return notes; }
    public Status getStatus() { return status; }
}
