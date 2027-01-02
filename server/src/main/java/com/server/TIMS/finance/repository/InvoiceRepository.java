package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.Invoice;
import com.server.TIMS.finance.domain.InvoiceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
public interface InvoiceRepository extends JpaRepository<Invoice,UUID>{
 interface CurrencyInvoiceSummary {
  String getCurrency();
  long getInvoiceCount();
  long getPostedInvoiceCount();
  long getInvoicesWithOutstandingBalance();
  BigDecimal getBilledAmount();
  BigDecimal getOutstandingAmount();
  BigDecimal getOverdueAmount();
  long getOverdueCount();
 }

 boolean existsByInstitutionIdAndInvoiceNumberIgnoreCase(UUID institutionId,String invoiceNumber);
 long countByInstitutionId(UUID institutionId);
 @Query(value="""
     select i.currency as currency,
       count(*) as invoiceCount,
       count(case when i.status = 'POSTED' then 1 end) as postedInvoiceCount,
       count(case when i.status = 'POSTED'
         and i.total_amount > coalesce(a.allocated_amount, 0) then 1 end) as invoicesWithOutstandingBalance,
       coalesce(sum(case when i.status = 'POSTED' then i.total_amount else 0 end), 0) as billedAmount,
       coalesce(sum(case when i.status = 'POSTED'
         then greatest(i.total_amount - coalesce(a.allocated_amount, 0), 0) else 0 end), 0) as outstandingAmount,
       coalesce(sum(case when i.status = 'POSTED' and i.due_on < :today
         then greatest(i.total_amount - coalesce(a.allocated_amount, 0), 0) else 0 end), 0) as overdueAmount,
       count(case when i.status = 'POSTED' and i.due_on < :today
         and i.total_amount > coalesce(a.allocated_amount, 0) then 1 end) as overdueCount
     from invoices i
     left join (
       select institution_id, invoice_id, sum(amount) as allocated_amount
       from payment_allocations
       where institution_id = :institutionId
       group by institution_id, invoice_id
     ) a on a.institution_id = i.institution_id and a.invoice_id = i.id
     where i.institution_id = :institutionId
     group by i.currency
     """, nativeQuery=true)
 List<CurrencyInvoiceSummary> summarizePostedBalancesByCurrency(
     @Param("institutionId") UUID institutionId, @Param("today") LocalDate today);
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
