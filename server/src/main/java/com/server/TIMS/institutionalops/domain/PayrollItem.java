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
@Table(name = "payroll_items")
public class PayrollItem extends InstitutionScopedEntity {
    @Column(name = "payroll_run_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID payrollRunId;

    @Column(name = "staff_name", nullable = false, length = 160)
    private String staffName;

    @Column(name = "staff_number", nullable = false, length = 60)
    private String staffNumber;

    @Column(name = "basic_salary", nullable = false, precision = 14, scale = 2)
    private BigDecimal basicSalary;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal allowances = BigDecimal.ZERO;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal deductions = BigDecimal.ZERO;

    @Column(name = "net_pay", nullable = false, precision = 14, scale = 2)
    private BigDecimal netPay;

    @Column(nullable = false, length = 30)
    private String status = "GENERATED";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected PayrollItem() {}

    public PayrollItem(UUID payrollRunId, String staffName, String staffNumber,
                       BigDecimal basicSalary, BigDecimal allowances, BigDecimal deductions) {
        this.payrollRunId = payrollRunId;
        this.staffName = staffName;
        this.staffNumber = staffNumber;
        this.basicSalary = basicSalary;
        this.allowances = allowances == null ? BigDecimal.ZERO : allowances;
        this.deductions = deductions == null ? BigDecimal.ZERO : deductions;
        this.netPay = this.basicSalary.add(this.allowances).subtract(this.deductions);
    }

    public UUID getPayrollRunId() { return payrollRunId; }
    public String getStaffName() { return staffName; }
    public String getStaffNumber() { return staffNumber; }
    public BigDecimal getBasicSalary() { return basicSalary; }
    public BigDecimal getAllowances() { return allowances; }
    public BigDecimal getDeductions() { return deductions; }
    public BigDecimal getNetPay() { return netPay; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
