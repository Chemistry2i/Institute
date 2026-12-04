package com.server.TIMS.procurement.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "procurement_asset_maintenance")
public class ProcurementAssetMaintenance extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "asset_id", nullable = false, length = 36)
    private UUID assetId;
    @Column(name = "maintenance_type", nullable = false, length = 30)
    private String maintenanceType;
    @Column(nullable = false, length = 1000)
    private String description;
    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;
    @Column(name = "completed_on")
    private LocalDate completedOn;
    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal cost = BigDecimal.ZERO;
    @Column(nullable = false, length = 20)
    private String status = "SCHEDULED";
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "created_by", nullable = false, length = 36)
    private UUID createdBy;

    protected ProcurementAssetMaintenance() {}

    public ProcurementAssetMaintenance(UUID assetId, String maintenanceType, String description,
        LocalDate dueOn, BigDecimal cost, UUID createdBy) {
        this.assetId = assetId;
        this.maintenanceType = maintenanceType;
        this.description = description;
        this.dueOn = dueOn;
        this.cost = cost == null ? BigDecimal.ZERO : cost;
        this.createdBy = createdBy;
    }

    public void complete(LocalDate date, BigDecimal actualCost) {
        if (!"SCHEDULED".equals(status)) throw new IllegalStateException("Maintenance is not open");
        if (date.isBefore(dueOn)) throw new IllegalArgumentException("Completion date cannot precede the scheduled date");
        completedOn = date;
        if (actualCost != null) {
            if (actualCost.signum() < 0) throw new IllegalArgumentException("Maintenance cost cannot be negative");
            cost = actualCost;
        }
        status = "COMPLETED";
    }

    public UUID getAssetId() { return assetId; }
    public String getMaintenanceType() { return maintenanceType; }
    public String getDescription() { return description; }
    public LocalDate getDueOn() { return dueOn; }
    public LocalDate getCompletedOn() { return completedOn; }
    public BigDecimal getCost() { return cost; }
    public String getStatus() { return status; }
}
