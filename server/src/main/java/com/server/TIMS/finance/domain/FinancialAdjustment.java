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
@Table(name = "financial_adjustments")
public class FinancialAdjustment extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "adjustment_type", nullable = false, length = 30)
    private String adjustmentType;

    @Column(name = "amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency = "UGX";

    @Column(name = "reason", nullable = false, length = 1000)
    private String reason;

    @Column(name = "requested_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt = Instant.now();

    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "reference_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID referenceId;

    @Column(name = "reference_type", length = 40)
    private String referenceType;

    protected FinancialAdjustment() {}

    public FinancialAdjustment(UUID studentId, UUID academicPeriodId, String adjustmentType,
                               BigDecimal amount, String currency, String reason, UUID requestedBy,
                               UUID referenceId, String referenceType) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.adjustmentType = adjustmentType;
        this.amount = amount;
        this.currency = currency;
        this.reason = reason;
        this.requestedBy = requestedBy;
        this.referenceId = referenceId;
        this.referenceType = referenceType;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getAdjustmentType() { return adjustmentType; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getReason() { return reason; }
    public UUID getRequestedBy() { return requestedBy; }
    public Instant getRequestedAt() { return requestedAt; }
    public UUID getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }
    public String getStatus() { return status; }
    public UUID getReferenceId() { return referenceId; }
    public String getReferenceType() { return referenceType; }

    public void approve(UUID actorId) {
        this.status = "APPROVED";
        this.approvedBy = actorId;
        this.approvedAt = Instant.now();
    }

    public void reject(UUID actorId, String reason) {
        this.status = "REJECTED";
        this.approvedBy = actorId;
        this.approvedAt = Instant.now();
        this.reason = reason;
    }
}