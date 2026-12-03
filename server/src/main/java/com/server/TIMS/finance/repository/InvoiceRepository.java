package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.Invoice; import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.jpa.repository.Lock; import jakarta.persistence.LockModeType; import org.springframework.data.jpa.repository.Query; import org.springframework.data.repository.query.Param; import java.util.*;
public interface InvoiceRepository extends JpaRepository<Invoice,UUID>{
 boolean existsByInstitutionIdAndInvoiceNumberIgnoreCase(UUID institutionId,String invoiceNumber);
 long countByInstitutionId(UUID institutionId);
 @Query(value="select count(*) from invoices i where i.institution_id=:institutionId and i.status='POSTED' and i.total_amount > coalesce((select sum(a.amount) from payment_allocations a where a.institution_id=i.institution_id and a.invoice_id=i.id),0)",nativeQuery=true)
 long countPostedWithOutstandingBalance(@Param("institutionId") UUID institutionId);
 Optional<Invoice> findByIdAndInstitutionId(UUID id,UUID institutionId);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select invoice from Invoice invoice where invoice.id=:id and invoice.institutionId=:institutionId")
 Optional<Invoice> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id,@Param("institutionId") UUID institutionId);
 Optional<Invoice> findByInstitutionIdAndInvoiceNumberIgnoreCase(UUID institutionId,String invoiceNumber);
 List<Invoice> findAllByInstitutionId(UUID institutionId);
 List<Invoice> findAllByInstitutionIdAndStudentId(UUID institutionId,UUID studentId);
}
