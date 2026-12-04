package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementGoodsReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProcurementGoodsReceiptRepository extends JpaRepository<ProcurementGoodsReceipt, UUID> {
    List<ProcurementGoodsReceipt> findAllByInstitutionIdAndPurchaseOrderId(
        UUID institutionId, UUID purchaseOrderId);
}
