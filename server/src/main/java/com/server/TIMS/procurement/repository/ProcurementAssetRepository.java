package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementAsset;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcurementAssetRepository extends JpaRepository<ProcurementAsset, UUID> {
    List<ProcurementAsset> findAllByInstitutionIdOrderByAssetTagAsc(UUID institutionId);
    Optional<ProcurementAsset> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndAssetTagIgnoreCase(UUID institutionId, String assetTag);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select row from ProcurementAsset row where row.id = :id and row.institutionId = :institutionId")
    Optional<ProcurementAsset> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
