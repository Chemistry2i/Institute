package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.ReconciliationItem; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface ReconciliationItemRepository extends JpaRepository<ReconciliationItem,UUID>{Optional<ReconciliationItem> findByInstitutionIdAndExternalReference(UUID institutionId,String reference); List<ReconciliationItem> findAllByInstitutionIdAndBatchId(UUID institutionId,UUID batchId);}
