package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementAssetDepreciation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

public interface ProcurementAssetDepreciationRepository extends JpaRepository<ProcurementAssetDepreciation, UUID> {
    Optional<ProcurementAssetDepreciation> findByInstitutionIdAndAssetIdAndCalculatedThrough(
        UUID institutionId, UUID assetId, LocalDate calculatedThrough);
}
