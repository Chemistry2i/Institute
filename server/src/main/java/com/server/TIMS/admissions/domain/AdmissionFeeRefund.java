package com.server.TIMS.admissions.domain;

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
@Table(name = "admission_fee_refunds")
public class AdmissionFeeRefund extends InstitutionScopedEntity {
    public static final String STATUS_PENDING = "PENDING";
    public static final String STATUS_APPROVED = "APPROVED";
    public static final String STATUS_REJECTED = "REJECTED";
    public static final String STATUS_PAID_OUT = "PAID_OUT";

    @Column(name = "application_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicationId;

    @Column(name = "payment_reference", nullable = false, length = 100)
    private String paymentReference;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(nullable = false, length = 24)
    private String status = STATUS_PENDING;

    @Column(name = "requested_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;

    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;

    @Column(name = "decision_note", length = 1000)
    private String decisionNote;

    @Column(name = "payout_reference", length = 120)
    private String payoutReference;

    @Column(name = "requested_at", nullable = false, updatable = false)
    private Instant requestedAt = Instant.now();

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "paid_out_at")
    private Instant paidOutAt;

    protected AdmissionFeeRefund() {}

    public AdmissionFeeRefund(UUID applicationId, String paymentReference, BigDecimal amount,
                              String currency, String reason, UUID requestedBy) {
        this.applicationId = applicationId;
        this.paymentReference = paymentReference;
        this.amount = amount;
        this.currency = currency;
        this.reason = reason;
        this.requestedBy = requestedBy;
        this.status = STATUS_PENDING;
        this.requestedAt = Instant.now();
    }

    public void decide(boolean approved, UUID reviewerId, String note) {
        if (!STATUS_PENDING.equals(this.status)) {
            throw new IllegalArgumentException("Only pending refund requests can be decided");
        }
        if (this.requestedBy != null && this.requestedBy.equals(reviewerId)) {
            throw new IllegalArgumentException("A refund request cannot be approved or rejected by its requester");
        }
        this.status = approved ? STATUS_APPROVED : STATUS_REJECTED;
        this.reviewedBy = reviewerId;
        this.decisionNote = note;
        this.reviewedAt = Instant.now();
    }

    public void markPaidOut(String payoutReference) {
        if (!STATUS_APPROVED.equals(this.status)) {
            throw new IllegalArgumentException("Only approved refunds can be marked paid out");
        }
        this.status = STATUS_PAID_OUT;
        this.payoutReference = payoutReference;
        this.paidOutAt = Instant.now();
    }

    public UUID getApplicationId() { return applicationId; }
    public String getPaymentReference() { return paymentReference; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public UUID getRequestedBy() { return requestedBy; }
    public UUID getReviewedBy() { return reviewedBy; }
    public String getDecisionNote() { return decisionNote; }
    public String getPayoutReference() { return payoutReference; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Instant getPaidOutAt() { return paidOutAt; }
}
