package com.server.TIMS.governance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "integration_logs")
public class IntegrationLog extends InstitutionScopedEntity {
    @Column(name = "integration_name", nullable = false, length = 100)
    private String integrationName;
    @Column(name = "direction", nullable = false, length = 20)
    private String direction;
    @Column(name = "status", nullable = false, length = 30)
    private String status;
    @Column(name = "message", length = 2000)
    private String message;
    @Column(name = "entity_type", length = 80)
    private String entityType;
    @Column(name = "entity_id", length = 80)
    private String entityId;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected IntegrationLog() {}

    public IntegrationLog(String integrationName, String direction, String status, String message, String entityType, String entityId) {
        this.integrationName = integrationName;
        this.direction = direction;
        this.status = status;
        this.message = message;
        this.entityType = entityType;
        this.entityId = entityId;
    }

    public String getIntegrationName() { return integrationName; }
    public String getDirection() { return direction; }
    public String getStatus() { return status; }
    public String getMessage() { return message; }
    public String getEntityType() { return entityType; }
    public String getEntityId() { return entityId; }
    public Instant getCreatedAt() { return createdAt; }
}
