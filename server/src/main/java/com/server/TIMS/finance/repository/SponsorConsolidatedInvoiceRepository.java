package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.SponsorConsolidatedInvoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SponsorConsolidatedInvoiceRepository extends JpaRepository<SponsorConsolidatedInvoice, UUID> {
    Optional<SponsorConsolidatedInvoice> findByInstitutionIdAndSponsorshipIdAndAcademicPeriodId(
        UUID institutionId, UUID sponsorshipId, UUID academicPeriodId);
    List<SponsorConsolidatedInvoice> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
}
