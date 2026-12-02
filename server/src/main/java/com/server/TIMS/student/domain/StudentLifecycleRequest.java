package com.server.TIMS.student.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "student_lifecycle_requests", uniqueConstraints = {
    @UniqueConstraint(name = "uq_student_lifecycle_requests_idempotency", columnNames = {"institution_id", "idempotency_key"})
})
public class StudentLifecycleRequest extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, length = 30)
    private StudentLifecycleType requestType;

    @Column(name = "target_programme_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID targetProgrammeId;

    @Column(name = "effective_on", nullable = false)
    private LocalDate effectiveOn;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudentLifecycleStatus status = StudentLifecycleStatus.PENDING;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "requested_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID requestedBy;

    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;

    @Column(name = "decision_note", length = 1000)
    private String decisionNote;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt = LocalDateTime.now();

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    protected StudentLifecycleRequest() {
    }

    public StudentLifecycleRequest(UUID studentId, StudentLifecycleType requestType, UUID targetProgrammeId,
                                   LocalDate effectiveOn, String reason, String idempotencyKey, UUID requestedBy) {
        this.studentId = studentId;
        this.requestType = requestType;
        this.targetProgrammeId = targetProgrammeId;
        this.effectiveOn = effectiveOn;
        this.reason = reason;
        this.idempotencyKey = idempotencyKey;
        this.requestedBy = requestedBy;
    }

    public UUID getStudentId() { return studentId; }
    public StudentLifecycleType getRequestType() { return requestType; }
    public UUID getTargetProgrammeId() { return targetProgrammeId; }
    public LocalDate getEffectiveOn() { return effectiveOn; }
    public String getReason() { return reason; }
    public StudentLifecycleStatus getStatus() { return status; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public UUID getRequestedBy() { return requestedBy; }
    public UUID getReviewedBy() { return reviewedBy; }
    public String getDecisionNote() { return decisionNote; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }

    public void decide(boolean approved, UUID reviewerId, String note) {
        if (status != StudentLifecycleStatus.PENDING) {
            throw new IllegalArgumentException("Lifecycle request is not pending");
        }
        status = approved ? StudentLifecycleStatus.APPROVED : StudentLifecycleStatus.REJECTED;
        reviewedBy = reviewerId;
        decisionNote = note;
        reviewedAt = LocalDateTime.now();
    }
}
