package com.server.TIMS.procurement.api;

import com.server.TIMS.procurement.repository.ProcurementGoodsReceiptLineRepository;
import com.server.TIMS.procurement.repository.ProcurementGoodsReceiptRepository;
import com.server.TIMS.procurement.repository.ProcurementPurchaseOrderRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/procurement/purchase-orders")
public class ProcurementGoodsReceiptController {
    private final ProcurementPurchaseOrderRepository orders;
    private final ProcurementGoodsReceiptRepository receipts;
    private final ProcurementGoodsReceiptLineRepository lines;

    public ProcurementGoodsReceiptController(ProcurementPurchaseOrderRepository orders,
        ProcurementGoodsReceiptRepository receipts, ProcurementGoodsReceiptLineRepository lines) {
        this.orders = orders;
        this.receipts = receipts;
        this.lines = lines;
    }

    @GetMapping("/{orderId}/goods-received-notes")
    @PreAuthorize("hasAnyAuthority('procurement:read', 'finance:read')")
    public List<ReceiptResponse> receipts(@PathVariable UUID orderId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (orders.findByIdAndInstitutionId(orderId, institutionId).isEmpty()) {
            throw new IllegalArgumentException("Purchase order not found");
        }
        return receipts.findAllByInstitutionIdAndPurchaseOrderId(institutionId, orderId).stream()
            .map(receipt -> new ReceiptResponse(receipt.getId(), receipt.getPurchaseOrderId(),
                receipt.getReceivedBy(), receipt.getReceivedAt(),
                lines.findAllByInstitutionIdAndGoodsReceiptId(institutionId, receipt.getId()).stream()
                    .map(line -> new ReceiptLineResponse(line.getPurchaseOrderLineId(), line.getQuantity()))
                    .toList()))
            .toList();
    }

    public record ReceiptResponse(UUID id, UUID purchaseOrderId, UUID receivedBy, Instant receivedAt,
                                  List<ReceiptLineResponse> lines) {}
    public record ReceiptLineResponse(UUID purchaseOrderLineId, BigDecimal quantity) {}
}
