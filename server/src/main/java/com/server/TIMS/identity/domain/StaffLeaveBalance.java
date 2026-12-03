package com.server.TIMS.identity.domain;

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
@Table(name = "staff_leave_balances", uniqueConstraints = @UniqueConstraint(
    name = "uq_staff_leave_balance", columnNames = {"institution_id", "account_id", "leave_year"}))
public class StaffLeaveBalance extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;
    @Column(name = "leave_year", nullable = false)
    private int leaveYear;
    @Column(name = "annual_allowance_days", nullable = false, precision = 6, scale = 2)
    private BigDecimal annualAllowanceDays;
    @Column(name = "carry_over_days", nullable = false, precision = 6, scale = 2)
    private BigDecimal carryOverDays;
    @Column(name = "updated_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID updatedBy;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected StaffLeaveBalance() {}

    public StaffLeaveBalance(UUID accountId, int leaveYear, BigDecimal annualAllowanceDays,
                             BigDecimal carryOverDays, UUID updatedBy) {
        this.accountId = accountId;
        this.leaveYear = leaveYear;
        this.annualAllowanceDays = annualAllowanceDays;
        this.carryOverDays = carryOverDays;
        this.updatedBy = updatedBy;
    }

    public UUID getAccountId() { return accountId; }
    public int getLeaveYear() { return leaveYear; }
    public BigDecimal getAnnualAllowanceDays() { return annualAllowanceDays; }
    public BigDecimal getCarryOverDays() { return carryOverDays; }
    public UUID getUpdatedBy() { return updatedBy; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(BigDecimal annualAllowanceDays, BigDecimal carryOverDays, UUID updatedBy) {
        this.annualAllowanceDays = annualAllowanceDays;
        this.carryOverDays = carryOverDays;
        this.updatedBy = updatedBy;
        this.updatedAt = Instant.now();
    }
}
