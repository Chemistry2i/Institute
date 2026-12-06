package com.server.TIMS.institutionalops.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "payroll_runs")
public class PayrollRun extends InstitutionScopedEntity {
    @Column(name = "period_label", nullable = false, length = 80)
    private String periodLabel;

    @Column(name = "pay_date", nullable = false)
    private LocalDate payDate;

    @Column(name = "total_gross", nullable = false, precision = 16, scale = 2)
    private BigDecimal totalGross = BigDecimal.ZERO;

    @Column(name = "total_deductions", nullable = false, precision = 16, scale = 2)
    private BigDecimal totalDeductions = BigDecimal.ZERO;

    @Column(name = "total_net", nullable = false, precision = 16, scale = 2)
    private BigDecimal totalNet = BigDecimal.ZERO;

    @Column(nullable = false, length = 12)
    private String currency = "UGX";

    @Column(nullable = false, length = 30)
    private String status = "DRAFT";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "payment_reference", length = 100)
    private String paymentReference;
    @Column(name = "settlement_idempotency_key", length = 100)
    private String settlementIdempotencyKey;
    @Column(name = "settlement_note", length = 500)
    private String settlementNote;
    @Column(name = "paid_at")
    private Instant paidAt;
    @Column(name = "paid_by", length = 36)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.CHAR)
    private java.util.UUID paidBy;

    protected PayrollRun() {}

    public PayrollRun(String periodLabel, LocalDate payDate, String currency) {
        this.periodLabel = periodLabel;
        this.payDate = payDate;
        this.currency = currency == null || currency.isBlank() ? "UGX" : currency;
    }

    public void addItemTotals(BigDecimal gross, BigDecimal deductions, BigDecimal net) {
        this.totalGross = this.totalGross.add(gross);
        this.totalDeductions = this.totalDeductions.add(deductions);
        this.totalNet = this.totalNet.add(net);
    }

    public void setStatus(String status) { this.status = status; }

    public void settle(String reference, String idempotencyKey, String note, java.util.UUID actorId) {
        if (!"APPROVED".equals(status)) {
            throw new IllegalStateException("Only approved payroll runs can be settled");
        }
        if (totalNet.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Payroll run must have a positive net amount before settlement");
        }
        paymentReference = reference;
        settlementIdempotencyKey = idempotencyKey;
        settlementNote = note;
        paidBy = actorId;
        paidAt = Instant.now();
        status = "PAID";
    }

    public String getPeriodLabel() { return periodLabel; }
    public LocalDate getPayDate() { return payDate; }
    public BigDecimal getTotalGross() { return totalGross; }
    public BigDecimal getTotalDeductions() { return totalDeductions; }
    public BigDecimal getTotalNet() { return totalNet; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public String getPaymentReference() { return paymentReference; }
    public String getSettlementIdempotencyKey() { return settlementIdempotencyKey; }
    public String getSettlementNote() { return settlementNote; }
    public Instant getPaidAt() { return paidAt; }
    public java.util.UUID getPaidBy() { return paidBy; }
}
