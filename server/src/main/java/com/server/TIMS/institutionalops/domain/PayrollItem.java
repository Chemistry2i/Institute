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

    @Column(name = "staff_account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID staffAccountId;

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

    @Column(name = "paye_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal payeAmount = BigDecimal.ZERO;

    @Column(name = "pension_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal pensionAmount = BigDecimal.ZERO;

    @Column(name = "health_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal healthAmount = BigDecimal.ZERO;

    @Column(name = "overtime_allowance", nullable = false, precision = 14, scale = 2)
    private BigDecimal overtimeAllowance = BigDecimal.ZERO;

    @Column(name = "teaching_allowance", nullable = false, precision = 14, scale = 2)
    private BigDecimal teachingAllowance = BigDecimal.ZERO;

    @Column(nullable = false, length = 30)
    private String status = "GENERATED";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected PayrollItem() {}

    public PayrollItem(UUID payrollRunId, String staffName, String staffNumber,
                       BigDecimal basicSalary, BigDecimal allowances, BigDecimal deductions) {
        this(payrollRunId, null, staffName, staffNumber, basicSalary, allowances, deductions,
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public PayrollItem(UUID payrollRunId, UUID staffAccountId, String staffName, String staffNumber,
                       BigDecimal basicSalary, BigDecimal allowances, BigDecimal deductions,
                       BigDecimal payeAmount, BigDecimal pensionAmount, BigDecimal healthAmount,
                       BigDecimal overtimeAllowance, BigDecimal teachingAllowance) {
        this.payrollRunId = payrollRunId;
        this.staffAccountId = staffAccountId;
        this.staffName = staffName;
        this.staffNumber = staffNumber;
        this.basicSalary = basicSalary;
        this.allowances = allowances == null ? BigDecimal.ZERO : allowances;
        this.deductions = deductions == null ? BigDecimal.ZERO : deductions;
        this.payeAmount = zero(payeAmount);
        this.pensionAmount = zero(pensionAmount);
        this.healthAmount = zero(healthAmount);
        this.overtimeAllowance = zero(overtimeAllowance);
        this.teachingAllowance = zero(teachingAllowance);
        this.netPay = this.basicSalary.add(this.allowances).subtract(this.deductions);
    }

    public UUID getPayrollRunId() { return payrollRunId; }
    public UUID getStaffAccountId() { return staffAccountId; }
    public String getStaffName() { return staffName; }
    public String getStaffNumber() { return staffNumber; }
    public BigDecimal getBasicSalary() { return basicSalary; }
    public BigDecimal getAllowances() { return allowances; }
    public BigDecimal getDeductions() { return deductions; }
    public BigDecimal getNetPay() { return netPay; }
    public BigDecimal getPayeAmount() { return payeAmount; }
    public BigDecimal getPensionAmount() { return pensionAmount; }
    public BigDecimal getHealthAmount() { return healthAmount; }
    public BigDecimal getOvertimeAllowance() { return overtimeAllowance; }
    public BigDecimal getTeachingAllowance() { return teachingAllowance; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    private static BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
