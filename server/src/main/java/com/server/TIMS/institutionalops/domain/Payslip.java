package com.server.TIMS.institutionalops.domain;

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
@Table(name = "payslips")
public class Payslip extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "payroll_item_id", nullable = false, length = 36)
    private UUID payrollItemId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "payroll_period_id", length = 36)
    private UUID payrollPeriodId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "staff_account_id", nullable = false, length = 36)
    private UUID staffAccountId;

    @Column(name = "net_pay", nullable = false, precision = 16, scale = 2)
    private BigDecimal netPay;

    @Column(nullable = false, length = 12)
    private String currency = "UGX";

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt = Instant.now();

    @Column(name = "pdf_storage_key", length = 500)
    private String pdfStorageKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Payslip() {}

    public Payslip(UUID payrollItemId, UUID payrollPeriodId, UUID staffAccountId,
                   BigDecimal netPay, String currency, String pdfStorageKey) {
        this.payrollItemId = payrollItemId;
        this.payrollPeriodId = payrollPeriodId;
        this.staffAccountId = staffAccountId;
        this.netPay = netPay;
        this.currency = currency == null || currency.isBlank() ? "UGX" : currency;
        this.pdfStorageKey = pdfStorageKey;
    }

    public UUID getPayrollItemId() { return payrollItemId; }
    public UUID getPayrollPeriodId() { return payrollPeriodId; }
    public UUID getStaffAccountId() { return staffAccountId; }
    public BigDecimal getNetPay() { return netPay; }
    public String getCurrency() { return currency; }
    public Instant getGeneratedAt() { return generatedAt; }
    public String getPdfStorageKey() { return pdfStorageKey; }
    public Instant getCreatedAt() { return createdAt; }
}
