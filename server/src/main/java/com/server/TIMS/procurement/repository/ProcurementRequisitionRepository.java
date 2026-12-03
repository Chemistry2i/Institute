package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementRequisition;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcurementRequisitionRepository extends JpaRepository<ProcurementRequisition, UUID> {
    List<ProcurementRequisition> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<ProcurementRequisition> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select row from ProcurementRequisition row where row.id = :id and row.institutionId = :institutionId")
    Optional<ProcurementRequisition> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
