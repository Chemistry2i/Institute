package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.SponsorConsolidatedInvoiceLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SponsorConsolidatedInvoiceLineRepository extends JpaRepository<SponsorConsolidatedInvoiceLine, UUID> {
    List<SponsorConsolidatedInvoiceLine> findAllByInstitutionIdAndConsolidatedInvoiceId(UUID institutionId,
                                                                                        UUID invoiceId);
}
