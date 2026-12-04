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

    public void setStatus(String status) { this.status = status; }
}