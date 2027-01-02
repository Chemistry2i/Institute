package com.server.TIMS.finance.repository;
import com.server.TIMS.finance.domain.InvoiceLine; import org.springframework.data.jpa.repository.JpaRepository; import java.util.*;
public interface InvoiceLineRepository extends JpaRepository<InvoiceLine,UUID>{
    List<InvoiceLine> findAllByInstitutionIdAndInvoiceId(UUID institutionId,UUID invoiceId);
    List<InvoiceLine> findAllByInstitutionIdAndInvoiceIdIn(UUID institutionId,Collection<UUID> invoiceIds);
}
