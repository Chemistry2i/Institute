package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.*; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface RefundRequestRepository extends JpaRepository<RefundRequest,UUID>{
 Optional<RefundRequest> findByInstitutionIdAndIdempotencyKey(UUID institutionId,String key);
 Optional<RefundRequest> findByIdAndInstitutionId(UUID id,UUID institutionId);
 List<RefundRequest> findAllByInstitutionIdAndStatus(UUID institutionId,RefundStatus status);
 List<RefundRequest> findAllByInstitutionId(UUID institutionId);
 long countByInstitutionIdAndStatus(UUID institutionId,RefundStatus status);
}
