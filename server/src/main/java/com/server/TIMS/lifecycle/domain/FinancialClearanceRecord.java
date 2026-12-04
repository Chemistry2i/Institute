package com.server.TIMS.lifecycle.domain;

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
@Table(name = "financial_clearance_records")
public class FinancialClearanceRecord extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "activity_type", nullable = false, length = 30)
    private String activityType;

    @Column(name = "total_assessed", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAssessed = BigDecimal.ZERO;

    @Column(name = "total_paid", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalPaid = BigDecimal.ZERO;

    @Column(name = "outstanding_balance", nullable = false, precision = 14, scale = 2)
    private BigDecimal outstandingBalance = BigDecimal.ZERO;

    @Column(nullable = false, length = 40)
    private String status;

    @Column(name = "evaluated_at", nullable = false)
    private Instant evaluatedAt = Instant.now();

    @Column(name = "evaluated_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID evaluatedBy;

    @Column(length = 500)
    private String notes;

    protected FinancialClearanceRecord() {}

    public FinancialClearanceRecord(UUID studentId, UUID academicPeriodId, String activityType,
                                    BigDecimal totalAssessed, BigDecimal totalPaid,
                                    BigDecimal outstandingBalance, String status,
                                    UUID evaluatedBy, String notes) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.activityType = activityType;
        this.totalAssessed = totalAssessed;
        this.totalPaid = totalPaid;
        this.outstandingBalance = outstandingBalance;
        this.status = status;
        this.evaluatedBy = evaluatedBy;
        this.notes = notes;
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getActivityType() { return activityType; }
    public BigDecimal getTotalAssessed() { return totalAssessed; }
    public BigDecimal getTotalPaid() { return totalPaid; }
    public BigDecimal getOutstandingBalance() { return outstandingBalance; }
    public String getStatus() { return status; }
    public Instant getEvaluatedAt() { return evaluatedAt; }
    public UUID getEvaluatedBy() { return evaluatedBy; }
    public String getNotes() { return notes; }
}
