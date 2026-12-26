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
@Table(name = "user_sessions")
public class UserSession extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "revoked_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID revokedBy;

    @Column(name = "revoke_reason", length = 500)
    private String revokeReason;

    protected UserSession() { }

    public UserSession(UUID accountId, Instant issuedAt, Instant expiresAt) {
        this.accountId = accountId;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
    }

    public UUID getAccountId() { return accountId; }
    public Instant getIssuedAt() { return issuedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public UUID getRevokedBy() { return revokedBy; }
    public String getRevokeReason() { return revokeReason; }

    public void renew(Instant expiresAt) {
        if (!isActive(Instant.now())) throw new IllegalStateException("Session is no longer active");
        if (expiresAt == null || !expiresAt.isAfter(this.expiresAt)) {
            throw new IllegalArgumentException("Session expiry must be extended");
        }
        this.expiresAt = expiresAt;
    }

    public boolean isActive(Instant now) {
        return revokedAt == null && expiresAt.isAfter(now);
    }

    public void revoke(UUID actorId, String reason) {
        if (revokedAt != null) throw new IllegalArgumentException("Session has already been revoked");
        revokedAt = Instant.now();
        revokedBy = actorId;
        revokeReason = reason;
    }
}
