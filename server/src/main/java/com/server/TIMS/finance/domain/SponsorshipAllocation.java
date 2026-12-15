package com.server.TIMS.finance.domain;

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
@Table(name = "sponsorship_allocations")
public class SponsorshipAllocation extends InstitutionScopedEntity {
    @Column(name = "sponsorship_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID sponsorshipId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "allocated_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal allocatedAmount;

    @Column(name = "paid_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "ALLOCATED";

    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "notes", length = 1000)
    private String notes;

    @Column(name = "last_disbursement_reference", length = 100)
    private String lastDisbursementReference;

    @Column(name = "last_disbursed_at")
    private Instant lastDisbursedAt;

    @Column(name = "disbursement_count", nullable = false)
    private int disbursementCount = 0;

    protected SponsorshipAllocation() {}

    public SponsorshipAllocation(UUID sponsorshipId, UUID studentId, UUID academicPeriodId,
                                 BigDecimal allocatedAmount, UUID approvedBy, String notes) {
        this.sponsorshipId = sponsorshipId;
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.allocatedAmount = allocatedAmount;
        this.approvedBy = approvedBy;
        this.approvedAt = Instant.now();
        this.status = "APPROVED";
        this.notes = notes;
    }

    public UUID getSponsorshipId() { return sponsorshipId; }
    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public BigDecimal getAllocatedAmount() { return allocatedAmount; }
    public BigDecimal getPaidAmount() { return paidAmount; }
    public String getStatus() { return status; }
    public UUID getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }
    public String getNotes() { return notes; }

    public void recordPayment(BigDecimal amount) {
        this.paidAmount = this.paidAmount.add(amount);
        if (this.paidAmount.compareTo(this.allocatedAmount) >= 0) {
            this.status = "FULLY_PAID";
        } else if (this.paidAmount.compareTo(BigDecimal.ZERO) > 0) {
            this.status = "PARTIALLY_PAID";
        }
    }

    /**
     * Records a sponsor disbursement (funds received and applied to this allocation).
     * Total disbursed may not exceed the allocated amount.
     */
    public void recordDisbursement(BigDecimal amount, String reference) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Disbursement amount must be positive");
        }
        if (this.paidAmount.add(amount).compareTo(this.allocatedAmount) > 0) {
            throw new IllegalArgumentException("Disbursement exceeds the outstanding allocated amount");
        }
        this.paidAmount = this.paidAmount.add(amount);
        this.lastDisbursementReference = reference;
        this.lastDisbursedAt = Instant.now();
        this.disbursementCount++;
        this.status = this.paidAmount.compareTo(this.allocatedAmount) >= 0 ? "FULLY_PAID" : "PARTIALLY_PAID";
    }

    public String getLastDisbursementReference() { return lastDisbursementReference; }
    public Instant getLastDisbursedAt() { return lastDisbursedAt; }
    public int getDisbursementCount() { return disbursementCount; }

    public void setStatus(String status) { this.status = status; }
}