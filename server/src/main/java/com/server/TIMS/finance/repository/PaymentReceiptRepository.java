package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.PaymentReceipt; import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.jpa.repository.Lock; import jakarta.persistence.LockModeType; import org.springframework.data.jpa.repository.Query; import org.springframework.data.repository.query.Param; import java.util.*;
public interface PaymentReceiptRepository extends JpaRepository<PaymentReceipt,UUID>{
 Optional<PaymentReceipt> findByInstitutionIdAndIdempotencyKey(UUID institutionId,String key);
 Optional<PaymentReceipt> findByInstitutionIdAndPaymentReference(UUID institutionId,String reference);
 Optional<PaymentReceipt> findByIdAndInstitutionId(UUID id,UUID institutionId);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select payment from PaymentReceipt payment where payment.id=:id and payment.institutionId=:institutionId")
 Optional<PaymentReceipt> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id,@Param("institutionId") UUID institutionId);
 List<PaymentReceipt> findAllByInstitutionIdAndStudentId(UUID institutionId,UUID studentId);
 List<PaymentReceipt> findAllByInstitutionIdOrderByReceivedAtDesc(UUID institutionId);
 List<PaymentReceipt> findAllByInstitutionIdAndStudentIdAndPayerAccountId(
     UUID institutionId,UUID studentId,UUID payerAccountId);
}
