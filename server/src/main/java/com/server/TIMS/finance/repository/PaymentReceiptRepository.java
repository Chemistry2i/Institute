package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.PaymentReceipt; import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.jpa.repository.Lock; import jakarta.persistence.LockModeType; import org.springframework.data.jpa.repository.Query; import org.springframework.data.repository.query.Param; import java.time.LocalDateTime; import java.util.*;
public interface PaymentReceiptRepository extends JpaRepository<PaymentReceipt,UUID>{
 interface MonthlyPaymentTotal {
  String getMonth();
  String getCurrency();
  java.math.BigDecimal getAmount();
  long getReceiptCount();
 }
 Optional<PaymentReceipt> findByInstitutionIdAndIdempotencyKey(UUID institutionId,String key);
 Optional<PaymentReceipt> findByInstitutionIdAndPaymentReference(UUID institutionId,String reference);
 Optional<PaymentReceipt> findByInstitutionIdAndPaymentReferenceIgnoreCase(UUID institutionId,String reference);
 Optional<PaymentReceipt> findByIdAndInstitutionId(UUID id,UUID institutionId);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select payment from PaymentReceipt payment where payment.id=:id and payment.institutionId=:institutionId")
 Optional<PaymentReceipt> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id,@Param("institutionId") UUID institutionId);
 List<PaymentReceipt> findAllByInstitutionIdAndStudentId(UUID institutionId,UUID studentId);
 List<PaymentReceipt> findAllByInstitutionIdOrderByReceivedAtDesc(UUID institutionId);
 List<PaymentReceipt> findAllByInstitutionIdAndStudentIdAndPayerAccountId(
     UUID institutionId,UUID studentId,UUID payerAccountId);
 @Query(value="SELECT DATE_FORMAT(received_at, '%Y-%m') AS month, currency AS currency, "
     +"SUM(amount) AS amount, COUNT(*) AS receiptCount FROM payment_receipts "
     +"WHERE institution_id=:institutionId AND reversed=FALSE AND received_at>=:from AND received_at<:to "
     +"GROUP BY DATE_FORMAT(received_at, '%Y-%m'), currency "
     +"ORDER BY DATE_FORMAT(received_at, '%Y-%m'), currency",nativeQuery=true)
 List<MonthlyPaymentTotal> monthlyPaymentsReceived(@Param("institutionId") UUID institutionId,
                                                    @Param("from") LocalDateTime from,
                                                    @Param("to") LocalDateTime to);
}
