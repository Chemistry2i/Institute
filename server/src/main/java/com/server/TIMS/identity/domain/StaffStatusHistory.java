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
@Table(name = "staff_status_history")
public class StaffStatusHistory extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 20)
    private StaffEmploymentStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    private StaffEmploymentStatus newStatus;

    @Column(nullable = false, length = 1000)
    private String reason;

    @Column(name = "actor_user_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID actorUserId;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt = Instant.now();

    protected StaffStatusHistory() {}

    public StaffStatusHistory(UUID accountId, StaffEmploymentStatus previousStatus,
                              StaffEmploymentStatus newStatus, String reason, UUID actorUserId) {
        this.accountId = accountId;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.reason = reason;
        this.actorUserId = actorUserId;
    }

    public UUID getAccountId() { return accountId; }
    public StaffEmploymentStatus getPreviousStatus() { return previousStatus; }
    public StaffEmploymentStatus getNewStatus() { return newStatus; }
    public String getReason() { return reason; }
    public UUID getActorUserId() { return actorUserId; }
    public Instant getChangedAt() { return changedAt; }
}
