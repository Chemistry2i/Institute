package com.server.TIMS.student.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "student_status_history")
public class StudentStatusHistory extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 20)
    private StudentStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    private StudentStatus newStatus;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(name = "lifecycle_request_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID lifecycleRequestId;

    @Column(name = "actor_user_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID actorUserId;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt = LocalDateTime.now();

    protected StudentStatusHistory() {
    }

    public StudentStatusHistory(UUID studentId, StudentStatus previousStatus, StudentStatus newStatus,
                                String reason, UUID lifecycleRequestId, UUID actorUserId) {
        this.studentId = studentId;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.reason = reason;
        this.lifecycleRequestId = lifecycleRequestId;
        this.actorUserId = actorUserId;
    }

    public StudentStatus getPreviousStatus() { return previousStatus; }
    public StudentStatus getNewStatus() { return newStatus; }
    public String getReason() { return reason; }
    public UUID getLifecycleRequestId() { return lifecycleRequestId; }
    public UUID getActorUserId() { return actorUserId; }
    public LocalDateTime getChangedAt() { return changedAt; }
}
