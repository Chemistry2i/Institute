package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.ReconciliationBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface ReconciliationBatchRepository extends JpaRepository<ReconciliationBatch,UUID> {
    Optional<ReconciliationBatch> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<ReconciliationBatch> findByInstitutionIdAndIdempotencyKey(UUID institutionId,String key);
    java.util.List<ReconciliationBatch> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    long countByInstitutionId(UUID institutionId);
}
