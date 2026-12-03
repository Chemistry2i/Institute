package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementStockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProcurementStockMovementRepository extends JpaRepository<ProcurementStockMovement, UUID> {
    List<ProcurementStockMovement> findAllByInstitutionIdAndInventoryItemIdOrderByRecordedAtDesc(
        UUID institutionId, UUID inventoryItemId);
}
