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
@Table(name = "budget_revisions")
public class BudgetRevision extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "budget_id", nullable = false, length = 36)
    private UUID budgetId;

    @Column(name = "previous_amount", nullable = false, precision = 16, scale = 2)
    private BigDecimal previousAmount;

    @Column(name = "new_amount", nullable = false, precision = 16, scale = 2)
    private BigDecimal newAmount;

    @Column(nullable = false, length = 1000)
    private String reason;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "requested_by", nullable = false, length = 36)
    private UUID requestedBy;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "approved_by", length = 36)
    private UUID approvedBy;

    @Column(nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected BudgetRevision() {}

    public BudgetRevision(UUID budgetId, BigDecimal previousAmount, BigDecimal newAmount,
                          String reason, UUID requestedBy) {
        this.budgetId = budgetId;
        this.previousAmount = previousAmount;
        this.newAmount = newAmount;
        this.reason = reason;
        this.requestedBy = requestedBy;
    }

    public void approve(UUID approverId) {
        if (!"PENDING".equals(status)) {
            throw new IllegalArgumentException("Only pending budget revisions can be decided");
        }
        this.status = "APPROVED";
        this.approvedBy = approverId;
    }

    public void reject(UUID approverId) {
        if (!"PENDING".equals(status)) {
            throw new IllegalArgumentException("Only pending budget revisions can be decided");
        }
        this.status = "REJECTED";
        this.approvedBy = approverId;
    }

    public UUID getBudgetId() { return budgetId; }
    public BigDecimal getPreviousAmount() { return previousAmount; }
    public BigDecimal getNewAmount() { return newAmount; }
    public String getReason() { return reason; }
    public UUID getRequestedBy() { return requestedBy; }
    public UUID getApprovedBy() { return approvedBy; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
