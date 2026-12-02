package com.server.TIMS.identity.domain;

import com.server.TIMS.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Index;

import java.time.Instant;

@Entity
@Table(name = "auth_action_tokens", indexes = {
    @Index(name = "ix_auth_action_token_user_purpose", columnList = "user_id,purpose"),
    @Index(name = "ix_auth_action_token_expiry", columnList = "expires_at")
})
public class AuthActionToken extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserAccount user;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "code_hash", length = 64)
    private String codeHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AuthActionPurpose purpose;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    protected AuthActionToken() {}

    public AuthActionToken(UserAccount user, String tokenHash, AuthActionPurpose purpose, Instant expiresAt) {
        this.user = user;
        this.tokenHash = tokenHash;
        this.purpose = purpose;
        this.expiresAt = expiresAt;
    }

    public UserAccount getUser() { return user; }
    public String getTokenHash() { return tokenHash; }
    public String getCodeHash() { return codeHash; }
    public AuthActionPurpose getPurpose() { return purpose; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getConsumedAt() { return consumedAt; }
    public int getFailedAttempts() { return failedAttempts; }

    public boolean isUsable(Instant now) {
        return consumedAt == null && expiresAt.isAfter(now) && failedAttempts < 5;
    }

    public void setCodeHash(String codeHash) {
        this.codeHash = codeHash;
    }

    public void recordFailedAttempt() {
        failedAttempts++;
    }

    public void consume(Instant now) {
        consumedAt = now;
    }
}
