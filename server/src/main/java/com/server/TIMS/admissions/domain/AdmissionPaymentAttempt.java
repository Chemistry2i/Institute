package com.server.TIMS.admissions.domain;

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
@Table(name = "admission_payment_attempts", uniqueConstraints = {
    @UniqueConstraint(name = "uk_admission_payment_attempt_reference", columnNames = "payment_reference"),
    @UniqueConstraint(name = "uk_admission_payment_attempt_transaction", columnNames = "provider_transaction_id")
})
public class AdmissionPaymentAttempt extends InstitutionScopedEntity {
    @Column(name = "application_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicationId;

    @Column(name = "payment_reference", nullable = false, length = 80)
    private String paymentReference;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private AdmissionPaymentAttemptStatus status = AdmissionPaymentAttemptStatus.PENDING;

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

    protected AdmissionPaymentAttempt() {
    }

    public AdmissionPaymentAttempt(UUID applicationId, String paymentReference, BigDecimal amount,
                                   String currency, Instant expiresAt) {
        this.applicationId = applicationId;
        this.paymentReference = paymentReference;
        this.amount = amount;
        this.currency = currency;
        this.expiresAt = expiresAt;
    }

    public void setCheckoutUrl(String checkoutUrl) {
        this.checkoutUrl = checkoutUrl;
        this.updatedAt = Instant.now();
    }

    public void markFailed(String transactionId) {
        this.status = AdmissionPaymentAttemptStatus.FAILED;
        this.providerTransactionId = transactionId;
        this.updatedAt = Instant.now();
    }

    public void markPaid(String transactionId) {
        this.status = AdmissionPaymentAttemptStatus.PAID;
        this.providerTransactionId = transactionId;
        this.updatedAt = Instant.now();
    }

    public void markExpired() {
        this.status = AdmissionPaymentAttemptStatus.EXPIRED;
        this.updatedAt = Instant.now();
    }

    public void markDuplicate(String transactionId) {
        this.status = AdmissionPaymentAttemptStatus.DUPLICATE;
        this.providerTransactionId = transactionId;
        this.updatedAt = Instant.now();
    }

    public boolean isCheckoutAvailable(Instant now) {
        return status == AdmissionPaymentAttemptStatus.PENDING && expiresAt.isAfter(now)
            && checkoutUrl != null && !checkoutUrl.isBlank();
    }

    public UUID getApplicationId() { return applicationId; }
    public String getPaymentReference() { return paymentReference; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public AdmissionPaymentAttemptStatus getStatus() { return status; }
    public String getCheckoutUrl() { return checkoutUrl; }
    public Instant getExpiresAt() { return expiresAt; }
    public String getProviderTransactionId() { return providerTransactionId; }
    public Instant getCreatedAt() { return createdAt; }
}
