package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementSupplierInvoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcurementSupplierInvoiceRepository extends JpaRepository<ProcurementSupplierInvoice, UUID> {
    List<ProcurementSupplierInvoice> findAllByInstitutionIdOrderBySubmittedAtDesc(UUID institutionId);
    Optional<ProcurementSupplierInvoice> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndSupplierIdAndInvoiceNumberIgnoreCase(
        UUID institutionId, UUID supplierId, String invoiceNumber);
    boolean existsByInstitutionIdAndPaymentReferenceIgnoreCase(UUID institutionId, String paymentReference);
}
