package com.server.TIMS.procurement.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.procurement.domain.ProcurementPurchaseOrder;
import com.server.TIMS.procurement.domain.ProcurementPurchaseOrderLine;
import com.server.TIMS.procurement.domain.ProcurementSupplierInvoice;
import com.server.TIMS.procurement.repository.ProcurementGoodsReceiptLineRepository;
import com.server.TIMS.procurement.repository.ProcurementGoodsReceiptRepository;
import com.server.TIMS.procurement.repository.ProcurementPurchaseOrderLineRepository;
import com.server.TIMS.procurement.repository.ProcurementPurchaseOrderRepository;
import com.server.TIMS.procurement.repository.ProcurementSupplierInvoiceRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class SupplierInvoiceService {
    private final ProcurementSupplierInvoiceRepository invoices;
    private final ProcurementPurchaseOrderRepository orders;
    private final ProcurementPurchaseOrderLineRepository orderLines;
    private final ProcurementGoodsReceiptRepository receipts;
    private final ProcurementGoodsReceiptLineRepository receiptLines;
    private final UserAccountRepository users;
    private final AuditService audit;
    private final BigDecimal amountTolerance;

    public SupplierInvoiceService(
        ProcurementSupplierInvoiceRepository invoices, ProcurementPurchaseOrderRepository orders,
        ProcurementPurchaseOrderLineRepository orderLines, ProcurementGoodsReceiptRepository receipts,
        ProcurementGoodsReceiptLineRepository receiptLines, UserAccountRepository users, AuditService audit,
        @Value("${app.procurement.invoice-match-tolerance:0.00}") BigDecimal amountTolerance
    ) {
        this.invoices = invoices;
        this.orders = orders;
        this.orderLines = orderLines;
        this.receipts = receipts;
        this.receiptLines = receiptLines;
        this.users = users;
        this.audit = audit;
        this.amountTolerance = amountTolerance.max(BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> list() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return invoices.findAllByInstitutionIdOrderBySubmittedAtDesc(institutionId).stream()
            .map(this::response).toList();
    }

    @Transactional
    public InvoiceResponse submit(InvoiceRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementPurchaseOrder order = orders.findByIdAndInstitutionId(request.purchaseOrderId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Purchase order not found"));
        String number = request.invoiceNumber().trim();
        if (invoices.existsByInstitutionIdAndSupplierIdAndInvoiceNumberIgnoreCase(
            institutionId, order.getSupplierId(), number)) {
            throw new IllegalArgumentException("Supplier invoice number is already registered");
        }
        BigDecimal amount = request.amount();
        if (amount.signum() <= 0) throw new IllegalArgumentException("Invoice amount must be positive");
        String currency = request.currency().trim().toUpperCase(Locale.ROOT);
        if (!currency.equals(order.getCurrency())) {
            throw new IllegalArgumentException("Invoice currency must match the purchase order");
        }
        ProcurementSupplierInvoice invoice = new ProcurementSupplierInvoice(
            order.getId(), order.getSupplierId(), number, amount, currency);
        invoice.assignInstitutionId(institutionId);
        invoices.save(invoice);
        audit.record(actorId(institutionId), "SUBMIT", "SUPPLIER_INVOICE", invoice.getId().toString(),
            "Supplier invoice submitted for three-way match");
        return response(invoice);
    }

    @Transactional
    public InvoiceResponse match(UUID invoiceId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementSupplierInvoice invoice = invoices.findByIdAndInstitutionId(invoiceId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Supplier invoice not found"));
        ProcurementPurchaseOrder order = orders.findByIdAndInstitutionId(invoice.getPurchaseOrderId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Purchase order not found"));
        List<ProcurementPurchaseOrderLine> lines = orderLines
            .findAllByInstitutionIdAndPurchaseOrderIdOrderByLineNumberAsc(institutionId, order.getId());
        List<com.server.TIMS.procurement.domain.ProcurementGoodsReceipt> orderReceipts =
            receipts.findAllByInstitutionIdAndPurchaseOrderId(institutionId, order.getId());
        if (lines.isEmpty() || orderReceipts.isEmpty()) {
            throw new IllegalArgumentException("A goods-received note is required before invoice matching");
        }
        BigDecimal expectedAmount = BigDecimal.ZERO;
        for (ProcurementPurchaseOrderLine line : lines) {
            BigDecimal received = receiptLines.findAllByInstitutionIdAndPurchaseOrderLineId(
                    institutionId, line.getId()).stream()
                .map(row -> row.getQuantity()).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (received.compareTo(line.getQuantity()) < 0) {
                throw new IllegalArgumentException("The invoice cannot be matched until every order line is fully received");
            }
            expectedAmount = expectedAmount.add(line.getQuantity().multiply(line.getUnitCost()));
        }
        if (invoice.getInvoiceAmount().subtract(expectedAmount).abs().compareTo(amountTolerance) > 0) {
            throw new IllegalArgumentException("Supplier invoice total does not match the purchase order and received goods");
        }
        invoice.markMatched("Matched purchase order, goods-received notes, and supplier invoice totals");
        audit.record(actorId(institutionId), "MATCH", "SUPPLIER_INVOICE", invoiceId.toString(),
            "Three-way invoice match passed");
        return response(invoice);
    }

    @Transactional
    public InvoiceResponse approveForPayment(UUID invoiceId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementSupplierInvoice invoice = invoices.findByIdAndInstitutionId(invoiceId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Supplier invoice not found"));
        invoice.approveForPayment();
        audit.record(actorId(institutionId), "APPROVE_FOR_PAYMENT", "SUPPLIER_INVOICE", invoiceId.toString(),
            "Matched supplier invoice approved for payment release");
        return response(invoice);
    }

    @Transactional
    public InvoiceResponse settle(UUID invoiceId, SettlementRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProcurementSupplierInvoice invoice = invoices.findByIdAndInstitutionId(invoiceId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Supplier invoice not found"));
        String reference = request.paymentReference().trim();
        String method = request.paymentMethod().trim().toUpperCase(Locale.ROOT);
        if (reference.isBlank() || method.isBlank()) {
            throw new IllegalArgumentException("Payment reference and method are required");
        }
        if (invoices.existsByInstitutionIdAndPaymentReferenceIgnoreCase(institutionId, reference)) {
            throw new IllegalArgumentException("Payment reference has already been used for a supplier invoice");
        }
        UUID actorId = actorId(institutionId);
        invoice.settle(reference, method,
            request.settlementNote() == null ? "" : request.settlementNote().trim(), actorId);
        audit.record(actorId, "SETTLE", "SUPPLIER_INVOICE", invoiceId.toString(),
            "Supplier invoice settlement recorded with reference " + reference);
        return response(invoice);
    }

    private UUID actorId(UUID institutionId) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) return null;
        return users.findByEmailIgnoreCaseAndInstitutionId(authentication.getName(), institutionId)
            .map(UserAccount::getId).orElse(null);
    }

    private InvoiceResponse response(ProcurementSupplierInvoice invoice) {
        return new InvoiceResponse(invoice.getId(), invoice.getPurchaseOrderId(), invoice.getSupplierId(),
            invoice.getInvoiceNumber(), invoice.getInvoiceAmount(), invoice.getCurrency(), invoice.getStatus(),
            invoice.getSubmittedAt(), invoice.getMatchedAt(), invoice.getDecisionNote(),
            invoice.getPaymentReference(), invoice.getPaymentMethod(), invoice.getSettlementNote(),
            invoice.getPaidAt(), invoice.getPaidBy());
    }

    public record InvoiceRequest(UUID purchaseOrderId, String invoiceNumber, BigDecimal amount, String currency) {}
    public record SettlementRequest(String paymentReference, String paymentMethod, String settlementNote) {}
    public record InvoiceResponse(UUID id, UUID purchaseOrderId, UUID supplierId, String invoiceNumber,
        BigDecimal amount, String currency, String status, java.time.Instant submittedAt,
        java.time.Instant matchedAt, String decisionNote, String paymentReference,
        String paymentMethod, String settlementNote, java.time.Instant paidAt, UUID paidBy) {}
}
