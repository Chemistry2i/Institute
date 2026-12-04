package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementGoodsReceiptLine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ProcurementGoodsReceiptLineRepository extends JpaRepository<ProcurementGoodsReceiptLine, UUID> {
    List<ProcurementGoodsReceiptLine> findAllByInstitutionIdAndPurchaseOrderLineId(
        UUID institutionId, UUID purchaseOrderLineId);
    List<ProcurementGoodsReceiptLine> findAllByInstitutionIdAndGoodsReceiptId(
        UUID institutionId, UUID goodsReceiptId);
}
