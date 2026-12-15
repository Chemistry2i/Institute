package com.server.TIMS.procurement.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Custody assignment of a procurement asset to a staff member (or student),
 * with return tracking. Table created in V88.
 */
@Entity
@Table(name = "asset_assignments")
public class AssetAssignment extends InstitutionScopedEntity {

    @Column(name = "asset_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assetId;

    @Column(name = "custodian_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID custodianId;

    @Column(name = "department_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID departmentId;

    @Column(name = "assigned_at", nullable = false)
    private LocalDateTime assignedAt = LocalDateTime.now();

    @Column(name = "returned_at")
    private LocalDateTime returnedAt;

    @Column(nullable = false, length = 30)
    private String status = "ASSIGNED";

    protected AssetAssignment() {}

    public AssetAssignment(UUID assetId, UUID custodianId, UUID departmentId) {
        this.assetId = assetId;
        this.custodianId = custodianId;
        this.departmentId = departmentId;
    }

    public UUID getAssetId() { return assetId; }
    public UUID getCustodianId() { return custodianId; }
    public UUID getDepartmentId() { return departmentId; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public LocalDateTime getReturnedAt() { return returnedAt; }
    public String getStatus() { return status; }

    public void returnAsset() {
        if (!"ASSIGNED".equals(status)) {
            throw new IllegalArgumentException("Only an active assignment can be returned");
        }
        this.status = "RETURNED";
        this.returnedAt = LocalDateTime.now();
    }
}
