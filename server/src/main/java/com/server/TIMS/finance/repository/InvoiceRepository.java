package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.Invoice; import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.jpa.repository.Lock; import jakarta.persistence.LockModeType; import org.springframework.data.jpa.repository.Query; import org.springframework.data.repository.query.Param; import java.util.*;
public interface InvoiceRepository extends JpaRepository<Invoice,UUID>{
 boolean existsByInstitutionIdAndInvoiceNumberIgnoreCase(UUID institutionId,String invoiceNumber);
 Optional<Invoice> findByIdAndInstitutionId(UUID id,UUID institutionId);
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select invoice from Invoice invoice where invoice.id=:id and invoice.institutionId=:institutionId")
 Optional<Invoice> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id,@Param("institutionId") UUID institutionId);
 Optional<Invoice> findByInstitutionIdAndInvoiceNumberIgnoreCase(UUID institutionId,String invoiceNumber);
 List<Invoice> findAllByInstitutionId(UUID institutionId);
 List<Invoice> findAllByInstitutionIdAndStudentId(UUID institutionId,UUID studentId);
}
