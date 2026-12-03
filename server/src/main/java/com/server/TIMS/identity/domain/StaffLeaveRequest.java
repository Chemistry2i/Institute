package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "staff_leave_requests")
public class StaffLeaveRequest extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;
    @Column(name = "leave_type", nullable = false, length = 40)
    private String leaveType;
    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;
    @Column(name = "ends_on", nullable = false)
    private LocalDate endsOn;
    @Column(name = "requested_days", nullable = false, precision = 6, scale = 2)
    private BigDecimal requestedDays;
    @Column(nullable = false, length = 1000)
    private String reason;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LeaveRequestStatus status = LeaveRequestStatus.PENDING;
    @Column(name = "decision_note", length = 1000)
    private String decisionNote;
    @Column(name = "requested_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;
    @Column(name = "decided_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID decidedBy;
    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt = Instant.now();
    @Column(name = "decided_at")
    private Instant decidedAt;

    protected StaffLeaveRequest() {}

    public StaffLeaveRequest(UUID accountId, String leaveType, LocalDate startsOn, LocalDate endsOn,
                             BigDecimal requestedDays, String reason, UUID requestedBy) {
        this.accountId = accountId;
        this.leaveType = leaveType;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
        this.requestedDays = requestedDays;
        this.reason = reason;
        this.requestedBy = requestedBy;
    }

    public UUID getAccountId() { return accountId; }
    public String getLeaveType() { return leaveType; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public BigDecimal getRequestedDays() { return requestedDays; }
    public String getReason() { return reason; }
    public LeaveRequestStatus getStatus() { return status; }
    public String getDecisionNote() { return decisionNote; }
    public UUID getRequestedBy() { return requestedBy; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getDecidedAt() { return decidedAt; }

    public void decide(LeaveRequestStatus status, String note, UUID actorId) {
        if (this.status != LeaveRequestStatus.PENDING) {
            throw new IllegalArgumentException("Only pending leave requests can be decided");
        }
        if (status == LeaveRequestStatus.PENDING) {
            throw new IllegalArgumentException("Leave decision must be approved or rejected");
        }
        this.status = status;
        this.decisionNote = note;
        this.decidedBy = actorId;
        this.decidedAt = Instant.now();
    }
}
