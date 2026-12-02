package com.server.TIMS.audit.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_events")
public class AuditEvent extends InstitutionScopedEntity {
    @Column(name = "actor_user_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID actorUserId;

    @Column(nullable = false, length = 80)
    private String action;

    @Column(nullable = false, length = 80)
    private String resource;

    @Column(name = "resource_id", length = 80)
    private String resourceId;

    @Column(nullable = false, length = 2000)
    private String details;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected AuditEvent() {
    }

    public UUID getActorUserId() { return actorUserId; }
    public String getAction() { return action; }
    public String getResource() { return resource; }
    public String getResourceId() { return resourceId; }
    public String getDetails() { return details; }
    public Instant getOccurredAt() { return occurredAt; }

    public AuditEvent(UUID actorUserId, String action, String resource, String resourceId, String details) {
        this.actorUserId = actorUserId;
        this.action = action;
        this.resource = resource;
        this.resourceId = resourceId;
        this.details = details;
        this.occurredAt = Instant.now();
    }
}
