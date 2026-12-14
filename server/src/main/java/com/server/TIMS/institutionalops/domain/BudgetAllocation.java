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
@Table(name = "budget_allocations")
public class BudgetAllocation extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "budget_id", nullable = false, length = 36)
    private UUID budgetId;

    @Column(name = "academic_year", nullable = false, length = 30)
    private String academicYear;

    @Column(name = "unit_or_department", nullable = false, length = 160)
    private String unitOrDepartment;

    @Column(name = "allocated_amount", nullable = false, precision = 16, scale = 2)
    private BigDecimal allocatedAmount;

    @Column(nullable = false, length = 12)
    private String currency = "UGX";

    @Column(nullable = false, length = 30)
    private String status = "DRAFT";

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "approved_by", length = 36)
    private UUID approvedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected BudgetAllocation() {}

    public BudgetAllocation(UUID budgetId, String academicYear, String unitOrDepartment,
                            BigDecimal allocatedAmount, String currency) {
        this.budgetId = budgetId;
        this.academicYear = academicYear;
        this.unitOrDepartment = unitOrDepartment;
        this.allocatedAmount = allocatedAmount;
        this.currency = currency == null || currency.isBlank() ? "UGX" : currency;
    }

    public void approve(UUID approverId) {
        if (!"DRAFT".equals(status)) {
            throw new IllegalArgumentException("Only draft budget allocations can be approved");
        }
        this.status = "APPROVED";
        this.approvedBy = approverId;
    }

    public UUID getBudgetId() { return budgetId; }
    public String getAcademicYear() { return academicYear; }
    public String getUnitOrDepartment() { return unitOrDepartment; }
    public BigDecimal getAllocatedAmount() { return allocatedAmount; }
    public String getCurrency() { return currency; }
    public String getStatus() { return status; }
    public UUID getApprovedBy() { return approvedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
