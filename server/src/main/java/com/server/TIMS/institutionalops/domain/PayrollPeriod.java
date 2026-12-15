package com.server.TIMS.institutionalops.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "payroll_periods")
public class PayrollPeriod extends InstitutionScopedEntity {
    @Column(name = "period_label", nullable = false, length = 80)
    private String periodLabel;

    @Column(name = "period_start", nullable = false)
    private LocalDate periodStart;

    @Column(name = "period_end", nullable = false)
    private LocalDate periodEnd;

    @Column(name = "pay_date", nullable = false)
    private LocalDate payDate;

    @Column(nullable = false, length = 12)
    private String currency = "UGX";

    @Column(nullable = false, length = 30)
    private String status = "DRAFT";

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "payroll_run_id", length = 36)
    private UUID payrollRunId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "disbursement_reference", length = 100)
    private String disbursementReference;

    @Column(name = "disbursed_at")
    private Instant disbursedAt;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "disbursed_by", length = 36)
    private UUID disbursedBy;

    protected PayrollPeriod() {}

    public PayrollPeriod(String periodLabel, LocalDate periodStart, LocalDate periodEnd,
                         LocalDate payDate, String currency, UUID payrollRunId) {
        this.periodLabel = periodLabel;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.payDate = payDate;
        this.currency = currency == null || currency.isBlank() ? "UGX" : currency;
        this.payrollRunId = payrollRunId;
    }

    public void linkPayrollRun(UUID payrollRunId) {
        this.payrollRunId = payrollRunId;
    }

    public void changeStatus(String status) {
        this.status = status;
    }

    public String getPeriodLabel() { return periodLabel; }
    public LocalDate getPeriodStart() { return periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public LocalDate getPayDate() { return payDate; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public UUID getPayrollRunId() { return payrollRunId; }
    public Instant getCreatedAt() { return createdAt; }
    public String getDisbursementReference() { return disbursementReference; }
    public Instant getDisbursedAt() { return disbursedAt; }
    public UUID getDisbursedBy() { return disbursedBy; }

    /** Marks the approved period as disbursed (paid out to staff bank accounts). */
    public void disburse(String reference, UUID actorId) {
        if (!"APPROVED".equals(status)) {
            throw new IllegalArgumentException("Only an APPROVED payroll period can be disbursed");
        }
        this.status = "PAID";
        this.disbursementReference = reference;
        this.disbursedAt = Instant.now();
        this.disbursedBy = actorId;
    }
}
