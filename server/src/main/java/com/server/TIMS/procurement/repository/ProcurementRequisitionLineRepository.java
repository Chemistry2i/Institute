package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementRequisitionLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProcurementRequisitionLineRepository extends JpaRepository<ProcurementRequisitionLine, UUID> {
    List<ProcurementRequisitionLine> findAllByInstitutionIdAndRequisitionIdOrderByLineNumberAsc(
        UUID institutionId, UUID requisitionId);
    void deleteAllByInstitutionIdAndRequisitionId(UUID institutionId, UUID requisitionId);
}
