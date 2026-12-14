package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.SupplierQuotation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupplierQuotationRepository extends JpaRepository<SupplierQuotation, UUID> {
    List<SupplierQuotation> findAllByInstitutionIdOrderBySubmittedAtDesc(UUID institutionId);
    List<SupplierQuotation> findAllByInstitutionIdAndRequisitionIdOrderBySubmittedAtDesc(
        UUID institutionId, UUID requisitionId);
    List<SupplierQuotation> findAllByInstitutionIdAndSupplierIdOrderBySubmittedAtDesc(
        UUID institutionId, UUID supplierId);
    Optional<SupplierQuotation> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
