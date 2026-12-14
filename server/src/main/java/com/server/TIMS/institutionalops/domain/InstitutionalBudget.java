package com.server.TIMS.institutionalops.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "institutional_budgets")
public class InstitutionalBudget extends InstitutionScopedEntity {
    @Column(name = "academic_year", nullable = false, length = 30)
    private String academicYear;

    @Column(name = "unit_or_department", nullable = false, length = 160)
    private String unitOrDepartment;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(name = "allocated_amount", nullable = false, precision = 16, scale = 2)
    private BigDecimal allocatedAmount;

    @Column(name = "committed_amount", nullable = false, precision = 16, scale = 2)
    private BigDecimal committedAmount = BigDecimal.ZERO;

    @Column(name = "spent_amount", nullable = false, precision = 16, scale = 2)
    private BigDecimal spentAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 12)
    private String currency = "UGX";

    @Column(nullable = false, length = 30)
    private String status = "DRAFT";

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected InstitutionalBudget() {}

    public InstitutionalBudget(String academicYear, String unitOrDepartment, String category,
                               BigDecimal allocatedAmount, String currency, String notes) {
        this.academicYear = academicYear;
        this.unitOrDepartment = unitOrDepartment;
        this.category = category;
        this.allocatedAmount = allocatedAmount;
        this.currency = currency == null || currency.isBlank() ? "UGX" : currency;
        this.notes = notes;
    }

    public void updateStatus(String status, BigDecimal spentAmount) {
        if (status != null) this.status = status;
        if (spentAmount != null) this.spentAmount = spentAmount;
    }

    public void applyRevision(BigDecimal newAmount) {
        if (newAmount == null || newAmount.signum() < 0) {
            throw new IllegalArgumentException("Revised budget amount cannot be negative");
        }
        this.allocatedAmount = newAmount;
    }

    public BigDecimal availableAmount() {
        return allocatedAmount.subtract(committedAmount).subtract(spentAmount);
    }

    public void reserve(BigDecimal amount) {
        if (amount.signum() <= 0 || availableAmount().compareTo(amount) < 0) {
            throw new IllegalArgumentException("The budget has insufficient available balance");
        }
        committedAmount = committedAmount.add(amount);
    }

    public void settleEncumbrance(BigDecimal reservedAmount, BigDecimal actualAmount) {
        if (reservedAmount.signum() < 0 || committedAmount.compareTo(reservedAmount) < 0) {
            throw new IllegalStateException("The committed budget balance is inconsistent");
        }
        BigDecimal additional = actualAmount.subtract(reservedAmount).max(BigDecimal.ZERO);
        if (availableAmount().compareTo(additional) < 0) {
            throw new IllegalArgumentException("The purchase order exceeds the remaining budget");
        }
        committedAmount = committedAmount.subtract(reservedAmount);
        spentAmount = spentAmount.add(actualAmount);
    }

    public String getAcademicYear() { return academicYear; }
    public String getUnitOrDepartment() { return unitOrDepartment; }
    public String getCategory() { return category; }
    public BigDecimal getAllocatedAmount() { return allocatedAmount; }
    public BigDecimal getCommittedAmount() { return committedAmount; }
    public BigDecimal getSpentAmount() { return spentAmount; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
}
