package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.AssetAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AssetAssignmentRepository extends JpaRepository<AssetAssignment, UUID> {
    Optional<AssetAssignment> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<AssetAssignment> findAllByInstitutionIdAndAssetIdOrderByAssignedAtDesc(UUID institutionId, UUID assetId);
    List<AssetAssignment> findAllByInstitutionIdOrderByAssignedAtDesc(UUID institutionId);
    boolean existsByInstitutionIdAndAssetIdAndStatus(UUID institutionId, UUID assetId, String status);
}
