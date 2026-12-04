package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "registration_approvals")
public class RegistrationApproval extends InstitutionScopedEntity {
    @Column(name = "student_registration_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentRegistrationId;

    @Column(name = "approval_step", nullable = false, length = 40)
    private String approvalStep;

    @Column(name = "approver_role", nullable = false, length = 60)
    private String approverRole;

    @Column(name = "approver_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approverId;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "PENDING";

    @Column(name = "decision_note", length = 1000)
    private String decisionNote;

    @Column(name = "decided_at")
    private Instant decidedAt;

    protected RegistrationApproval() {}

    public RegistrationApproval(UUID studentRegistrationId, String approvalStep, String approverRole) {
        this.studentRegistrationId = studentRegistrationId;
        this.approvalStep = approvalStep;
        this.approverRole = approverRole;
    }

    public UUID getStudentRegistrationId() { return studentRegistrationId; }
    public String getApprovalStep() { return approvalStep; }
    public String getApproverRole() { return approverRole; }
    public UUID getApproverId() { return approverId; }
    public String getStatus() { return status; }
    public String getDecisionNote() { return decisionNote; }
    public Instant getDecidedAt() { return decidedAt; }

    public void approve(UUID actorId, String note) {
        this.status = "APPROVED";
        this.approverId = actorId;
        this.decisionNote = note;
        this.decidedAt = Instant.now();
    }

    public void reject(UUID actorId, String note) {
        this.status = "REJECTED";
        this.approverId = actorId;
        this.decisionNote = note;
        this.decidedAt = Instant.now();
    }
}