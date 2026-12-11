package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_invoice_payment_attempts", uniqueConstraints = {
    @UniqueConstraint(name = "uq_student_invoice_payment_attempt_reference", columnNames = "payment_reference"),
    @UniqueConstraint(name = "uq_student_invoice_payment_attempt_transaction", columnNames = "provider_transaction_id")
})
public class StudentInvoicePaymentAttempt extends InstitutionScopedEntity {
    @Column(name = "invoice_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID invoiceId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "payment_reference", nullable = false, length = 60)
    private String paymentReference;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private StudentInvoicePaymentAttemptStatus status = StudentInvoicePaymentAttemptStatus.PENDING;

    @Column(name = "checkout_url", length = 1000)
    private String checkoutUrl;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "provider_transaction_id", length = 100)
    private String providerTransactionId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected StudentInvoicePaymentAttempt() {
    }

    public StudentInvoicePaymentAttempt(UUID invoiceId, UUID studentId, String paymentReference,
                                        BigDecimal amount, String currency, Instant expiresAt) {
        this.invoiceId = invoiceId;
        this.studentId = studentId;
        this.paymentReference = paymentReference;
        this.amount = amount;
        this.currency = currency;
        this.expiresAt = expiresAt;
    }

    public void setCheckoutUrl(String checkoutUrl) {
        this.checkoutUrl = checkoutUrl;
        this.updatedAt = Instant.now();
    }

    public void markPaid(String transactionId) {
        this.status = StudentInvoicePaymentAttemptStatus.PAID;
        this.providerTransactionId = transactionId;
        this.updatedAt = Instant.now();
    }

    public void markFailed(String transactionId) {
        this.status = StudentInvoicePaymentAttemptStatus.FAILED;
        this.providerTransactionId = transactionId;
        this.updatedAt = Instant.now();
    }

    public void markExpired() {
        this.status = StudentInvoicePaymentAttemptStatus.EXPIRED;
        this.updatedAt = Instant.now();
    }

    public boolean isCheckoutAvailable(Instant now, BigDecimal outstanding) {
        return status == StudentInvoicePaymentAttemptStatus.PENDING
            && expiresAt.isAfter(now)
            && amount.compareTo(outstanding) == 0
            && checkoutUrl != null && !checkoutUrl.isBlank();
    }

    public UUID getInvoiceId() { return invoiceId; }
    public UUID getStudentId() { return studentId; }
    public String getPaymentReference() { return paymentReference; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public StudentInvoicePaymentAttemptStatus getStatus() { return status; }
    public String getCheckoutUrl() { return checkoutUrl; }
    public Instant getExpiresAt() { return expiresAt; }
    public String getProviderTransactionId() { return providerTransactionId; }
    public Instant getCreatedAt() { return createdAt; }
}
