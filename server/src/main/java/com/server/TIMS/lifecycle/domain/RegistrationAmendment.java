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
@Table(name = "registration_amendments")
public class RegistrationAmendment extends InstitutionScopedEntity {
    @Column(name = "student_registration_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentRegistrationId;

    @Column(name = "amendment_type", nullable = false, length = 40)
    private String amendmentType;

    @Column(name = "previous_value", length = 500)
    private String previousValue;

    @Column(name = "new_value", length = 500)
    private String newValue;

    @Column(name = "reason", length = 1000)
    private String reason;

    @Column(name = "requested_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt = Instant.now();

    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "PENDING";

    protected RegistrationAmendment() {}

    public RegistrationAmendment(UUID studentRegistrationId, String amendmentType,
                                 String previousValue, String newValue, String reason, UUID requestedBy) {
        this.studentRegistrationId = studentRegistrationId;
        this.amendmentType = amendmentType;
        this.previousValue = previousValue;
        this.newValue = newValue;
        this.reason = reason;
        this.requestedBy = requestedBy;
    }

    public UUID getStudentRegistrationId() { return studentRegistrationId; }
    public String getAmendmentType() { return amendmentType; }
    public String getPreviousValue() { return previousValue; }
    public String getNewValue() { return newValue; }
    public String getReason() { return reason; }
    public UUID getRequestedBy() { return requestedBy; }
    public Instant getRequestedAt() { return requestedAt; }
    public UUID getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }
    public String getStatus() { return status; }

    public void approve(UUID actorId) {
        this.status = "APPROVED";
        this.approvedBy = actorId;
        this.approvedAt = Instant.now();
    }

    public void reject(UUID actorId, String note) {
        this.status = "REJECTED";
        this.approvedBy = actorId;
        this.approvedAt = Instant.now();
        this.reason = note;
    }
}