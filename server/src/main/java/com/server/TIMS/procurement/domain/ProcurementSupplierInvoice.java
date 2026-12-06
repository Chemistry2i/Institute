package com.server.TIMS.procurement.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "procurement_supplier_invoices")
public class ProcurementSupplierInvoice extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "purchase_order_id", nullable = false, length = 36)
    private UUID purchaseOrderId;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "supplier_id", nullable = false, length = 36)
    private UUID supplierId;
    @Column(name = "invoice_number", nullable = false, length = 80)
    private String invoiceNumber;
    @Column(name = "invoice_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal invoiceAmount;
    @Column(nullable = false, length = 3)
    private String currency;
    @Column(nullable = false, length = 24)
    private String status = "PENDING_MATCH";
    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();
    @Column(name = "matched_at")
    private Instant matchedAt;
    @Column(name = "decision_note", nullable = false, length = 1000)
    private String decisionNote = "";
    @Column(name = "payment_reference", length = 100)
    private String paymentReference;
    @Column(name = "payment_method", length = 30)
    private String paymentMethod;
    @Column(name = "settlement_note", length = 500)
    private String settlementNote;
    @Column(name = "paid_at")
    private Instant paidAt;
    @Column(name = "paid_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID paidBy;

    protected ProcurementSupplierInvoice() {}

    public ProcurementSupplierInvoice(UUID purchaseOrderId, UUID supplierId, String invoiceNumber,
                                      BigDecimal invoiceAmount, String currency) {
        this.purchaseOrderId = purchaseOrderId;
        this.supplierId = supplierId;
        this.invoiceNumber = invoiceNumber;
        this.invoiceAmount = invoiceAmount;
        this.currency = currency;
    }

    public void markMatched(String note) {
        if (!"PENDING_MATCH".equals(status)) throw new IllegalStateException("Only pending invoices can be matched");
        status = "MATCHED";
        matchedAt = Instant.now();
        decisionNote = note;
    }

    public void approveForPayment() {
        if (!"MATCHED".equals(status)) throw new IllegalStateException("Only matched invoices can be approved for payment");
        status = "APPROVED_FOR_PAYMENT";
    }

    public void settle(String paymentReference, String paymentMethod, String settlementNote, UUID paidBy) {
        if (!"APPROVED_FOR_PAYMENT".equals(status)) {
            throw new IllegalStateException("Only invoices approved for payment can be settled");
        }
        this.paymentReference = paymentReference;
        this.paymentMethod = paymentMethod;
        this.settlementNote = settlementNote;
        this.paidBy = paidBy;
        this.paidAt = Instant.now();
        this.status = "PAID";
    }

    public UUID getPurchaseOrderId() { return purchaseOrderId; }
    public UUID getSupplierId() { return supplierId; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public BigDecimal getInvoiceAmount() { return invoiceAmount; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getMatchedAt() { return matchedAt; }
    public String getDecisionNote() { return decisionNote; }
    public String getPaymentReference() { return paymentReference; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getSettlementNote() { return settlementNote; }
    public Instant getPaidAt() { return paidAt; }
    public UUID getPaidBy() { return paidBy; }
}
