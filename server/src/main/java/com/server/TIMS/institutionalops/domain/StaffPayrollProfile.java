package com.server.TIMS.institutionalops.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "staff_payroll_profiles", uniqueConstraints = @UniqueConstraint(
    name = "uq_staff_payroll_profile", columnNames = {"institution_id", "account_id"}))
public class StaffPayrollProfile extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "account_id", nullable = false, length = 36)
    private UUID accountId;
    @Column(name = "basic_salary", nullable = false, precision = 14, scale = 2)
    private BigDecimal basicSalary;
    @Column(name = "fixed_allowances", nullable = false, precision = 14, scale = 2)
    private BigDecimal fixedAllowances = BigDecimal.ZERO;
    @Column(name = "overtime_hourly_rate", nullable = false, precision = 14, scale = 2)
    private BigDecimal overtimeHourlyRate = BigDecimal.ZERO;
    @Column(name = "teaching_allowance", nullable = false, precision = 14, scale = 2)
    private BigDecimal teachingAllowance = BigDecimal.ZERO;
    @Column(nullable = false, length = 12)
    private String currency = "UGX";
    @Column(nullable = false)
    private boolean active = true;
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "updated_by", nullable = false, length = 36)
    private UUID updatedBy;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected StaffPayrollProfile() {}

    public StaffPayrollProfile(UUID accountId, BigDecimal basicSalary, BigDecimal fixedAllowances,
        BigDecimal overtimeHourlyRate, BigDecimal teachingAllowance, String currency, UUID updatedBy) {
        this.accountId = accountId;
        this.basicSalary = basicSalary;
        this.fixedAllowances = fixedAllowances == null ? BigDecimal.ZERO : fixedAllowances;
        this.overtimeHourlyRate = overtimeHourlyRate == null ? BigDecimal.ZERO : overtimeHourlyRate;
        this.teachingAllowance = teachingAllowance == null ? BigDecimal.ZERO : teachingAllowance;
        this.currency = currency;
        this.updatedBy = updatedBy;
    }

    public void update(BigDecimal basicSalary, BigDecimal fixedAllowances, BigDecimal overtimeHourlyRate,
        BigDecimal teachingAllowance, String currency, boolean active, UUID updatedBy) {
        this.basicSalary = basicSalary;
        this.fixedAllowances = fixedAllowances == null ? BigDecimal.ZERO : fixedAllowances;
        this.overtimeHourlyRate = overtimeHourlyRate == null ? BigDecimal.ZERO : overtimeHourlyRate;
        this.teachingAllowance = teachingAllowance == null ? BigDecimal.ZERO : teachingAllowance;
        this.currency = currency;
        this.active = active;
        this.updatedBy = updatedBy;
        this.updatedAt = Instant.now();
    }

    public UUID getAccountId() { return accountId; }
    public BigDecimal getBasicSalary() { return basicSalary; }
    public BigDecimal getFixedAllowances() { return fixedAllowances; }
    public BigDecimal getOvertimeHourlyRate() { return overtimeHourlyRate; }
    public BigDecimal getTeachingAllowance() { return teachingAllowance; }
    public String getCurrency() { return currency; }
    public boolean isActive() { return active; }
    public UUID getUpdatedBy() { return updatedBy; }
    public Instant getUpdatedAt() { return updatedAt; }
}
