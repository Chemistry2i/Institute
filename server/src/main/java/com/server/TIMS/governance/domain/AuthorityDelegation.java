package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "authority_delegations")
public class AuthorityDelegation extends InstitutionScopedEntity {
    @Column(name = "delegator_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID delegatorAccountId;

    @Column(name = "delegate_account_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID delegateAccountId;

    @Column(name = "academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "scope_type", nullable = false, length = 30)
    private String scopeType = "DEPARTMENT";

    @Column(name = "permissions_csv", nullable = false, length = 1000)
    private String permissionsCsv;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "starts_on", nullable = false)
    private LocalDate startsOn;

    @Column(name = "ends_on", nullable = false)
    private LocalDate endsOn;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AuthorityDelegation() {}

    public AuthorityDelegation(UUID delegatorAccountId, UUID delegateAccountId, UUID academicUnitId,
                               String scopeType, String permissionsCsv, String reason,
                               LocalDate startsOn, LocalDate endsOn) {
        this.delegatorAccountId = delegatorAccountId;
        this.delegateAccountId = delegateAccountId;
        this.academicUnitId = academicUnitId;
        this.scopeType = scopeType;
        this.permissionsCsv = permissionsCsv;
        this.reason = reason;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
    }

    public UUID getDelegatorAccountId() { return delegatorAccountId; }
    public UUID getDelegateAccountId() { return delegateAccountId; }
    public UUID getAcademicUnitId() { return academicUnitId; }
    public String getScopeType() { return scopeType; }
    public String getPermissionsCsv() { return permissionsCsv; }
    public String getReason() { return reason; }
    public LocalDate getStartsOn() { return startsOn; }
    public LocalDate getEndsOn() { return endsOn; }
    public boolean isActive() { return active; }
    public Instant getRevokedAt() { return revokedAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void revoke() {
        this.active = false;
        this.revokedAt = Instant.now();
    }
}
