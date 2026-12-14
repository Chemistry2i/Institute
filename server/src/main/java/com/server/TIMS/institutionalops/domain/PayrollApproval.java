package com.server.TIMS.institutionalops.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payroll_approvals")
public class PayrollApproval extends InstitutionScopedEntity {
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "payroll_period_id", nullable = false, length = 36)
    private UUID payrollPeriodId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "approver_id", nullable = false, length = 36)
    private UUID approverId;

    @Column(nullable = false, length = 30)
    private String decision;

    @Column(name = "comment", length = 1000)
    private String comment;

    @Column(name = "decided_at", nullable = false)
    private Instant decidedAt = Instant.now();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected PayrollApproval() {}

    public PayrollApproval(UUID payrollPeriodId, UUID approverId, String decision, String comment) {
        this.payrollPeriodId = payrollPeriodId;
        this.approverId = approverId;
        this.decision = decision;
        this.comment = comment;
    }

    public UUID getPayrollPeriodId() { return payrollPeriodId; }
    public UUID getApproverId() { return approverId; }
    public String getDecision() { return decision; }
    public String getComment() { return comment; }
    public Instant getDecidedAt() { return decidedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
