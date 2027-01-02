package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.ReconciliationImportSkip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ReconciliationImportSkipRepository extends JpaRepository<ReconciliationImportSkip, UUID> {
    List<ReconciliationImportSkip> findAllByInstitutionIdAndBatchIdOrderByRowNumberAsc(
        UUID institutionId, UUID batchId);
    List<ReconciliationImportSkip> findAllByInstitutionIdAndBatchIdInOrderByRowNumberAsc(
        UUID institutionId, List<UUID> batchIds);
}
