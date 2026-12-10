package com.server.TIMS.admissions.applicant.domain;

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
@Table(name = "applicant_account_challenges")
public class ApplicantAccountChallenge extends InstitutionScopedEntity {
    @Column(name = "account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ApplicantAccountChallengePurpose purpose;

    @Column(name = "code_hash", nullable = false, length = 255)
    private String codeHash;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    protected ApplicantAccountChallenge() {}

    public ApplicantAccountChallenge(UUID accountId, ApplicantAccountChallengePurpose purpose,
                                     String codeHash, Instant createdAt, Instant expiresAt) {
        this.accountId = accountId;
        this.purpose = purpose;
        this.codeHash = codeHash;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public UUID getAccountId() { return accountId; }
    public ApplicantAccountChallengePurpose getPurpose() { return purpose; }
    public String getCodeHash() { return codeHash; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getConsumedAt() { return consumedAt; }
    public int getFailedAttempts() { return failedAttempts; }

    public boolean isUsable(Instant now) {
        return consumedAt == null && expiresAt.isAfter(now) && failedAttempts < 5;
    }

    public void recordFailedAttempt() {
        failedAttempts++;
    }

    public void consume(Instant now) {
        consumedAt = now;
    }
}
