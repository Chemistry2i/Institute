package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.SupplierPayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SupplierPaymentRepository extends JpaRepository<SupplierPayment, UUID> {
    List<SupplierPayment> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<SupplierPayment> findAllByInstitutionIdAndSupplierInvoiceIdOrderByCreatedAtDesc(
        UUID institutionId, UUID supplierInvoiceId);
    List<SupplierPayment> findAllByInstitutionIdAndPurchaseOrderIdOrderByCreatedAtDesc(
        UUID institutionId, UUID purchaseOrderId);
    Optional<SupplierPayment> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
