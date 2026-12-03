package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementPurchaseOrderLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcurementPurchaseOrderLineRepository extends JpaRepository<ProcurementPurchaseOrderLine, UUID> {
    List<ProcurementPurchaseOrderLine> findAllByInstitutionIdAndPurchaseOrderIdOrderByLineNumberAsc(
        UUID institutionId, UUID purchaseOrderId);
    Optional<ProcurementPurchaseOrderLine> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
