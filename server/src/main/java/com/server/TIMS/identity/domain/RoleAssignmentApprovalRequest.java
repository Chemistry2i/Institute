package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "role_assignment_approval_requests")
public class RoleAssignmentApprovalRequest extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Column(name = "requested_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;

    @Column(name = "requested_role_names", nullable = false, length = 1000)
    private String requestedRoleNames;

    @Column(name = "previous_role_names", nullable = false, length = 1000)
    private String previousRoleNames;

    @Column(nullable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoleAssignmentApprovalStatus status = RoleAssignmentApprovalStatus.PENDING;

    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;

    @Column(name = "decision_note", length = 500)
    private String decisionNote;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt = Instant.now();

    @Column(name = "decided_at")
    private Instant decidedAt;

    protected RoleAssignmentApprovalRequest() {}

    public RoleAssignmentApprovalRequest(UUID accountId, UUID requestedBy,
                                         String previousRoleNames, String requestedRoleNames,
                                         String reason) {
        this.accountId = accountId;
        this.requestedBy = requestedBy;
        this.previousRoleNames = previousRoleNames;
        this.requestedRoleNames = requestedRoleNames;
        this.reason = reason;
    }

    public UUID getAccountId() { return accountId; }
    public UUID getRequestedBy() { return requestedBy; }
    public String getRequestedRoleNames() { return requestedRoleNames; }
    public String getPreviousRoleNames() { return previousRoleNames; }
    public String getReason() { return reason; }
    public RoleAssignmentApprovalStatus getStatus() { return status; }
    public UUID getDecidedBy() { return decidedBy; }
    public String getDecisionNote() { return decisionNote; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getDecidedAt() { return decidedAt; }

    public void decide(RoleAssignmentApprovalStatus decision, String note, UUID actorId) {
        if (status != RoleAssignmentApprovalStatus.PENDING) {
            throw new IllegalArgumentException("Only pending role assignment requests can be decided");
        }
        if (decision == RoleAssignmentApprovalStatus.PENDING) {
            throw new IllegalArgumentException("A role assignment decision must be approved or rejected");
        }
        status = decision;
        decisionNote = note;
        decidedBy = actorId;
        decidedAt = Instant.now();
    }
}
