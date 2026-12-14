package com.server.TIMS.procurement.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "supplier_payments")
public class SupplierPayment extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "supplier_invoice_id", nullable = false, length = 36)
    private UUID supplierInvoiceId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "purchase_order_id", nullable = false, length = 36)
    private UUID purchaseOrderId;

    @Column(name = "amount_paid", nullable = false, precision = 19, scale = 4)
    private BigDecimal amountPaid;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;

    @Column(name = "payment_reference", nullable = false, length = 100)
    private String paymentReference;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "paid_by", nullable = false, length = 36)
    private UUID paidBy;

    @Column(nullable = false, length = 30)
    private String status = "RECORDED";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected SupplierPayment() {}

    public SupplierPayment(UUID supplierInvoiceId, UUID purchaseOrderId, BigDecimal amountPaid,
                           String currency, LocalDate paymentDate, String paymentReference, UUID paidBy) {
        this.supplierInvoiceId = supplierInvoiceId;
        this.purchaseOrderId = purchaseOrderId;
        this.amountPaid = amountPaid;
        this.currency = currency;
        this.paymentDate = paymentDate;
        this.paymentReference = paymentReference;
        this.paidBy = paidBy;
    }

    public void markPaid() {
        if (!"RECORDED".equals(status)) {
            throw new IllegalArgumentException("Only recorded supplier payments can be marked paid");
        }
        this.status = "PAID";
    }

    public UUID getSupplierInvoiceId() { return supplierInvoiceId; }
    public UUID getPurchaseOrderId() { return purchaseOrderId; }
    public BigDecimal getAmountPaid() { return amountPaid; }
    public String getCurrency() { return currency; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public String getPaymentReference() { return paymentReference; }
    public UUID getPaidBy() { return paidBy; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
