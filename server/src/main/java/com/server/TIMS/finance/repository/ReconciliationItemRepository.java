package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.ReconciliationItem;
import com.server.TIMS.finance.domain.ReconciliationItemStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReconciliationItemRepository extends JpaRepository<ReconciliationItem,UUID> {
    Optional<ReconciliationItem> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<ReconciliationItem> findByInstitutionIdAndExternalReference(UUID institutionId,String reference);
    Optional<ReconciliationItem> findByInstitutionIdAndExternalReferenceIgnoreCase(UUID institutionId,String reference);
    List<ReconciliationItem> findAllByInstitutionIdAndBatchId(UUID institutionId,UUID batchId);
    List<ReconciliationItem> findAllByInstitutionIdAndBatchIdIn(UUID institutionId,List<UUID> batchIds);
    long countByInstitutionIdAndStatus(UUID institutionId, ReconciliationItemStatus status);
}
