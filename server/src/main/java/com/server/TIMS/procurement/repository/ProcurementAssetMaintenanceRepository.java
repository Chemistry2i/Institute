package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementAssetMaintenance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcurementAssetMaintenanceRepository extends JpaRepository<ProcurementAssetMaintenance, UUID> {
    List<ProcurementAssetMaintenance> findAllByInstitutionIdAndAssetIdOrderByDueOnDesc(
        UUID institutionId, UUID assetId);
    Optional<ProcurementAssetMaintenance> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
