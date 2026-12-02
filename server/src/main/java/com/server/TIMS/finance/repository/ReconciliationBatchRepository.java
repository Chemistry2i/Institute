package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.ReconciliationBatch; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface ReconciliationBatchRepository extends JpaRepository<ReconciliationBatch,UUID>{Optional<ReconciliationBatch> findByInstitutionIdAndIdempotencyKey(UUID institutionId,String key);}
