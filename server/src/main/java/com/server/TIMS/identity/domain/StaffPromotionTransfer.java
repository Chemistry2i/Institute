package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity(name = "IdentityStaffPromotionTransfer")
@Table(name = "staff_promotion_transfers")
public class StaffPromotionTransfer extends InstitutionScopedEntity {
    @Column(name = "staff_account_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID staffAccountId;

    @Column(name = "staff_name", nullable = false, length = 160)
    private String staffName;

    @Column(name = "staff_number", nullable = false, length = 60)
    private String staffNumber;

    @Column(name = "action_type", nullable = false, length = 30)
    private String actionType;

    @Column(name = "from_designation", nullable = false, length = 160)
    private String fromDesignation;

    @Column(name = "to_designation", nullable = false, length = 160)
    private String toDesignation;

    @Column(name = "from_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID fromUnitId;

    @Column(name = "to_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID toUnitId;

    @Column(name = "from_unit_name", length = 160)
    private String fromUnitName;

    @Column(name = "to_unit_name", length = 160)
    private String toUnitName;

    @Column(name = "from_salary_grade", length = 60)
    private String fromSalaryGrade;

    @Column(name = "to_salary_grade", length = 60)
    private String toSalaryGrade;

    @Column(name = "effective_date")
    private LocalDate effectiveDate;

    @Column(nullable = false, length = 600)
    private String reason;

    @Column(nullable = false, length = 30)
    private String status = "SUBMITTED";

    @Column(name = "endorsed_by", length = 160)
    private String endorsedBy;

    @Column(name = "approved_by", length = 160)
    private String approvedBy;

    @Column(name = "implemented_at")
    private Instant implementedAt;

    @Column(name = "decision_notes", length = 500)
    private String decisionNotes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected StaffPromotionTransfer() {}

    public StaffPromotionTransfer(UUID staffAccountId, String staffName, String staffNumber, String actionType,
                                  String fromDesignation, String toDesignation, UUID fromUnitId, UUID toUnitId,
                                  String fromUnitName, String toUnitName, String fromSalaryGrade, String toSalaryGrade,
                                  LocalDate effectiveDate, String reason) {
        this.staffAccountId = staffAccountId;
        this.staffName = staffName;
        this.staffNumber = staffNumber;
        this.actionType = actionType;
        this.fromDesignation = fromDesignation;
        this.toDesignation = toDesignation;
        this.fromUnitId = fromUnitId;
        this.toUnitId = toUnitId;
        this.fromUnitName = fromUnitName;
        this.toUnitName = toUnitName;
        this.fromSalaryGrade = fromSalaryGrade;
        this.toSalaryGrade = toSalaryGrade;
        this.effectiveDate = effectiveDate;
        this.reason = reason;
    }

    public void endorse(String actorName) {
        requireStatus("SUBMITTED", "Only submitted requests can be endorsed");
        this.status = "ENDORSED";
        this.endorsedBy = actorName;
    }

    public void approve(String actorName) {
        requireAnyStatus("ENDORSED", "Only endorsed requests can be approved");
        this.status = "APPROVED";
        this.approvedBy = actorName;
    }

    public void reject(String notes) {
        requireAnyStatus("SUBMITTED", "ENDORSED");
        this.status = "REJECTED";
        this.decisionNotes = notes;
    }

    public void implement() {
        requireStatus("APPROVED", "Only approved requests can be implemented");
        this.status = "IMPLEMENTED";
        this.implementedAt = Instant.now();
    }

    private void requireStatus(String expected, String message) {
        if (!expected.equals(status)) throw new IllegalArgumentException(message + " (current status: " + status + ")");
    }

    private void requireAnyStatus(String first, String second) {
        if (!first.equals(status) && !second.equals(status))
            throw new IllegalArgumentException("Request in status " + status + " cannot move to the next stage");
    }

    public UUID getStaffAccountId() { return staffAccountId; }
    public String getStaffName() { return staffName; }
    public String getStaffNumber() { return staffNumber; }
    public String getActionType() { return actionType; }
    public String getFromDesignation() { return fromDesignation; }
    public String getToDesignation() { return toDesignation; }
    public UUID getFromUnitId() { return fromUnitId; }
    public UUID getToUnitId() { return toUnitId; }
    public String getFromUnitName() { return fromUnitName; }
    public String getToUnitName() { return toUnitName; }
    public String getFromSalaryGrade() { return fromSalaryGrade; }
    public String getToSalaryGrade() { return toSalaryGrade; }
    public LocalDate getEffectiveDate() { return effectiveDate; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public String getEndorsedBy() { return endorsedBy; }
    public String getApprovedBy() { return approvedBy; }
    public Instant getImplementedAt() { return implementedAt; }
    public String getDecisionNotes() { return decisionNotes; }
    public Instant getCreatedAt() { return createdAt; }
}
