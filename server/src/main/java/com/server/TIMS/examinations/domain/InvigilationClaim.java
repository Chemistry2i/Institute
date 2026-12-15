package com.server.TIMS.examinations.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Payment claim arising from an invigilation assignment:
 * SUBMITTED -> APPROVED/REJECTED -> PAID.
 */
@Entity
@Table(name = "invigilation_claims")
public class InvigilationClaim extends InstitutionScopedEntity {

    @Column(name = "claim_reference", nullable = false, length = 60)
    private String claimReference;

    @Column(name = "invigilation_assignment_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID invigilationAssignmentId;

    @Column(name = "staff_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID staffAccountId;

    @Column(name = "sessions_claimed", nullable = false)
    private int sessionsClaimed;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "UGX";

    @Column(nullable = false, length = 30)
    private String status = "SUBMITTED";

    @Column(length = 1000)
    private String notes;

    @Column(name = "submitted_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID submittedBy;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decision_note", length = 1000)
    private String decisionNote;

    @Column(name = "payment_reference", length = 100)
    private String paymentReference;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected InvigilationClaim() {}

    public InvigilationClaim(String claimReference, UUID invigilationAssignmentId, UUID staffAccountId,
                             int sessionsClaimed, BigDecimal amount, String currency, String notes, UUID submittedBy) {
        this.claimReference = claimReference;
        this.invigilationAssignmentId = invigilationAssignmentId;
        this.staffAccountId = staffAccountId;
        this.sessionsClaimed = sessionsClaimed;
        this.amount = amount;
        this.currency = currency;
        this.notes = notes;
        this.submittedBy = submittedBy;
        this.submittedAt = Instant.now();
    }

    public String getClaimReference() { return claimReference; }
    public UUID getInvigilationAssignmentId() { return invigilationAssignmentId; }
    public UUID getStaffAccountId() { return staffAccountId; }
    public int getSessionsClaimed() { return sessionsClaimed; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public String getNotes() { return notes; }
    public UUID getSubmittedBy() { return submittedBy; }
    public Instant getSubmittedAt() { return submittedAt; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecisionNote() { return decisionNote; }
    public String getPaymentReference() { return paymentReference; }
    public Instant getPaidAt() { return paidAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void decide(UUID actor, boolean approved, String note) {
        if (!"SUBMITTED".equals(status)) {
            throw new IllegalArgumentException("Only a submitted claim can be decided");
        }
        this.status = approved ? "APPROVED" : "REJECTED";
        this.decidedBy = actor;
        this.decidedAt = Instant.now();
        this.decisionNote = note;
    }

    public void markPaid(String reference) {
        if (!"APPROVED".equals(status)) {
            throw new IllegalArgumentException("Only an approved claim can be marked paid");
        }
        this.status = "PAID";
        this.paymentReference = reference;
        this.paidAt = Instant.now();
    }
}
