package com.server.TIMS.procurement.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "procurement_requisitions")
public class ProcurementRequisition extends InstitutionScopedEntity {
    public enum Status { DRAFT, SUBMITTED, APPROVED, REJECTED, ORDERED, CANCELLED }

    @Column(name = "requisition_number", nullable = false, length = 32)
    private String requisitionNumber;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "department_id", nullable = false, length = 36)
    private UUID departmentId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "requested_by", nullable = false, length = 36)
    private UUID requestedBy;

    @Column(nullable = false, length = 1000)
    private String purpose;

    @Column(name = "needed_by", nullable = false)
    private LocalDate neededBy;

    @Column(name = "decision_note", nullable = false, length = 1200)
    private String decisionNote = "";

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "budget_id", length = 36)
    private UUID budgetId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "decided_by", length = 36)
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status = Status.DRAFT;

    protected ProcurementRequisition() { }

    public ProcurementRequisition(String requisitionNumber, UUID departmentId, UUID requestedBy,
                                  String purpose, LocalDate neededBy) {
        this.requisitionNumber = requisitionNumber;
        this.departmentId = departmentId;
        this.requestedBy = requestedBy;
        this.purpose = purpose;
        this.neededBy = neededBy;
    }

    public void update(String purpose, LocalDate neededBy) {
        if (status != Status.DRAFT) throw new IllegalArgumentException("Only draft requisitions can be edited");
        this.purpose = purpose;
        this.neededBy = neededBy;
    }

    public void submit() {
        if (status != Status.DRAFT) throw new IllegalArgumentException("Only draft requisitions can be submitted");
        status = Status.SUBMITTED;
    }

    public void decide(UUID actorId, boolean approved, String note) {
        if (status != Status.SUBMITTED) throw new IllegalArgumentException("Only submitted requisitions can be decided");
        status = approved ? Status.APPROVED : Status.REJECTED;
        decidedBy = actorId;
        decidedAt = Instant.now();
        decisionNote = note;
    }

    public void markOrdered() {
        if (status != Status.APPROVED) throw new IllegalArgumentException("Only approved requisitions can be ordered");
        status = Status.ORDERED;
    }

    public void assignBudget(UUID budgetId) {
        this.budgetId = budgetId;
    }

    public String getRequisitionNumber() { return requisitionNumber; }
    public UUID getDepartmentId() { return departmentId; }
    public UUID getRequestedBy() { return requestedBy; }
    public String getPurpose() { return purpose; }
    public LocalDate getNeededBy() { return neededBy; }
    public String getDecisionNote() { return decisionNote; }
    public UUID getDecidedBy() { return decidedBy; }
    public UUID getBudgetId() { return budgetId; }
    public Instant getDecidedAt() { return decidedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Status getStatus() { return status; }
}
