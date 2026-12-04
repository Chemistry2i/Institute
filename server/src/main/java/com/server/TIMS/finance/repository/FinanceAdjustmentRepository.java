package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.*; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface FinanceAdjustmentRepository extends JpaRepository<FinanceAdjustment,UUID>{
 Optional<FinanceAdjustment> findByInstitutionIdAndIdempotencyKey(UUID institutionId,String key);
 Optional<FinanceAdjustment> findByIdAndInstitutionId(UUID id,UUID institutionId);
 List<FinanceAdjustment> findAllByInstitutionIdAndStatus(UUID institutionId,AdjustmentStatus status);
 List<FinanceAdjustment> findAllByInstitutionId(UUID institutionId);
 long countByInstitutionIdAndStatus(UUID institutionId,AdjustmentStatus status);
}
