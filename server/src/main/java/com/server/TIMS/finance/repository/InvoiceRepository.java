package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.Invoice;
import com.server.TIMS.finance.domain.InvoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface InvoiceRepository extends JpaRepository<Invoice,UUID>{
 boolean existsByInstitutionIdAndInvoiceNumberIgnoreCase(UUID institutionId,String invoiceNumber);
 long countByInstitutionId(UUID institutionId);
 @Query("select count(invoice) from Invoice invoice where invoice.institutionId=:institutionId and invoice.currency=:currency and (:academicPeriodId is null or invoice.academicPeriodId=:academicPeriodId)")
 long countByCurrencyAndPeriod(
     @Param("institutionId") UUID institutionId,@Param("currency") String currency,
     @Param("academicPeriodId") UUID academicPeriodId);
 @Query("select distinct invoice.currency from Invoice invoice where invoice.institutionId=:institutionId order by invoice.currency")
 List<String> currenciesByInstitutionId(@Param("institutionId") UUID institutionId);
 @Query("select sum(invoice.totalAmount) from Invoice invoice where invoice.institutionId=:institutionId and invoice.status=:status and invoice.currency=:currency and (:academicPeriodId is null or invoice.academicPeriodId=:academicPeriodId)")
 java.math.BigDecimal sumPostedAmountByCurrencyAndPeriod(
     @Param("institutionId") UUID institutionId,@Param("status") InvoiceStatus status,@Param("currency") String currency,
     @Param("academicPeriodId") UUID academicPeriodId);
 @Query(value="select count(*) from invoices i where i.institution_id=:institutionId and i.status='POSTED' and i.total_amount > coalesce((select sum(a.amount) from payment_allocations a where a.institution_id=i.institution_id and a.invoice_id=i.id),0)",nativeQuery=true)
 long countPostedWithOutstandingBalance(@Param("institutionId") UUID institutionId);
 Optional<Invoice> findByIdAndInstitutionId(UUID id,UUID institutionId);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select invoice from Invoice invoice where invoice.id=:id and invoice.institutionId=:institutionId")
 Optional<Invoice> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id,@Param("institutionId") UUID institutionId);
 Optional<Invoice> findByInstitutionIdAndInvoiceNumberIgnoreCase(UUID institutionId,String invoiceNumber);
  List<Invoice> findAllByInstitutionId(UUID institutionId);
  List<Invoice> findAllByInstitutionIdAndStudentIdAndAcademicPeriodId(UUID institutionId,UUID studentId,UUID academicPeriodId);
  List<Invoice> findAllByInstitutionIdOrderByPostedAtDesc(UUID institutionId);
   List<Invoice> findAllByInstitutionIdAndStudentId(UUID institutionId,UUID studentId);
   List<Invoice> findAllByInstitutionIdAndStudentIdOrderByDueOnAsc(UUID institutionId,UUID studentId);
}
