package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementPurchaseOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcurementPurchaseOrderRepository extends JpaRepository<ProcurementPurchaseOrder, UUID> {
    List<ProcurementPurchaseOrder> findAllByInstitutionIdOrderByOrderedAtDesc(UUID institutionId);
    Optional<ProcurementPurchaseOrder> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<ProcurementPurchaseOrder> findByInstitutionIdAndRequisitionId(UUID institutionId, UUID requisitionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select row from ProcurementPurchaseOrder row where row.id = :id and row.institutionId = :institutionId")
    Optional<ProcurementPurchaseOrder> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
