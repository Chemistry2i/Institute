package com.server.TIMS.examinations.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "external_examiner_grants")
public class ExternalExaminerGrant extends InstitutionScopedEntity {
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "examiner_name", nullable = false, length = 150)
    private String examinerName;

    @Column(name = "token_hash", nullable = false, length = 64, unique = true)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "created_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ExternalExaminerGrant() {}

    public ExternalExaminerGrant(UUID academicPeriodId, String examinerName, String tokenHash,
                                 Instant expiresAt, UUID createdBy) {
        this.academicPeriodId = academicPeriodId;
        this.examinerName = examinerName;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.createdBy = createdBy;
    }

    public void revoke() {
        if (revokedAt == null) revokedAt = Instant.now();
    }

    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getExaminerName() { return examinerName; }
    public String getTokenHash() { return tokenHash; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
