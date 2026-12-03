package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "staff_role_history")
public class StaffRoleHistory extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;
    @Column(name = "previous_roles", nullable = false, length = 2000)
    private String previousRoles;
    @Column(name = "new_roles", nullable = false, length = 2000)
    private String newRoles;
    @Column(nullable = false, length = 500)
    private String reason;
    @Column(name = "actor_user_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID actorUserId;
    @Column(name = "changed_at", nullable = false)
    private Instant changedAt = Instant.now();

    protected StaffRoleHistory() {}

    public StaffRoleHistory(UUID accountId, String previousRoles, String newRoles, String reason, UUID actorUserId) {
        this.accountId = accountId;
        this.previousRoles = previousRoles;
        this.newRoles = newRoles;
        this.reason = reason;
        this.actorUserId = actorUserId;
    }

    public UUID getAccountId() { return accountId; }
    public String getPreviousRoles() { return previousRoles; }
    public String getNewRoles() { return newRoles; }
    public String getReason() { return reason; }
    public UUID getActorUserId() { return actorUserId; }
    public Instant getChangedAt() { return changedAt; }
}
