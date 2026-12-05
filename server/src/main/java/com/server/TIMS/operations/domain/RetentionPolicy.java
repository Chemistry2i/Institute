package com.server.TIMS.operations.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "retention_policies")
public class RetentionPolicy extends InstitutionScopedEntity {
    @Column(name = "resource_type", nullable = false, length = 40)
    private String resourceType;

    @Column(name = "retention_days", nullable = false)
    private int retentionDays;

    @Column(nullable = false)
    private boolean enabled;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "updated_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID updatedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected RetentionPolicy() { }

    public RetentionPolicy(int retentionDays, boolean enabled, String reason, UUID actorId, String resourceType) {
        this.resourceType = resourceType;
        this.retentionDays = retentionDays;
        this.enabled = enabled;
        this.reason = reason;
        this.createdBy = actorId;
        this.updatedBy = actorId;
    }

    public String getResourceType() { return resourceType; }
    public int getRetentionDays() { return retentionDays; }
    public boolean isEnabled() { return enabled; }
    public String getReason() { return reason; }
    public UUID getCreatedBy() { return createdBy; }
    public UUID getUpdatedBy() { return updatedBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(int newRetentionDays, boolean newEnabled, String newReason, UUID actorId) {
        retentionDays = newRetentionDays;
        enabled = newEnabled;
        reason = newReason;
        updatedBy = actorId;
        updatedAt = Instant.now();
    }
}
