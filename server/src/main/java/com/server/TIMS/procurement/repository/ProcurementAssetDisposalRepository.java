package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementAssetDisposal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProcurementAssetDisposalRepository extends JpaRepository<ProcurementAssetDisposal, UUID> {
    Optional<ProcurementAssetDisposal> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
