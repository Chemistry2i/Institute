package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.PaymentReversal;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface PaymentReversalRepository extends JpaRepository<PaymentReversal,UUID>{
 Optional<PaymentReversal> findByInstitutionIdAndIdempotencyKey(UUID institutionId,String key);
 Optional<PaymentReversal> findByInstitutionIdAndPaymentId(UUID institutionId,UUID paymentId);
 List<PaymentReversal> findAllByInstitutionIdAndPaymentIdIn(UUID institutionId,Collection<UUID> paymentIds);
}
