package com.server.TIMS.admissions.applicant.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "applicant_portal_sessions")
public class ApplicantPortalSession extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "last_activity_at")
    private Instant lastActivityAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    protected ApplicantPortalSession() {}

    public ApplicantPortalSession(UUID accountId, String tokenHash, Instant issuedAt, Instant expiresAt) {
        this.accountId = accountId;
        this.tokenHash = tokenHash;
        this.issuedAt = issuedAt;
        this.lastActivityAt = issuedAt;
        this.expiresAt = expiresAt;
    }

    public UUID getAccountId() { return accountId; }
    public String getTokenHash() { return tokenHash; }
    public Instant getLastActivityAt() { return lastActivityAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getRevokedAt() { return revokedAt; }

    public boolean isActive(Instant now) {
        return revokedAt == null && expiresAt.isAfter(now);
    }

    public boolean isActive(Instant now, java.time.Duration idleTimeout) {
        if (!isActive(now)) return false;
        if (idleTimeout == null || idleTimeout.isZero() || idleTimeout.isNegative()) return true;
        Instant reference = lastActivityAt != null ? lastActivityAt : issuedAt;
        return reference == null || reference.plus(idleTimeout).isAfter(now);
    }

    public void touch(Instant now) {
        this.lastActivityAt = now;
    }

    public void revoke(Instant now) {
        revokedAt = now;
    }
}
