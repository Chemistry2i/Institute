package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "application_audit_logs")
public class ApplicationAuditLog extends InstitutionScopedEntity {
    @Column(name = "application_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicationId;
    @Column(name = "action", nullable = false, length = 120)
    private String action;
    @Column(name = "actor", length = 120)
    private String actor;
    @Column(name = "details", length = 2000)
    private String details;

    protected ApplicationAuditLog() {}

    public ApplicationAuditLog(UUID applicationId, String action) {
        this.applicationId = applicationId;
        this.action = action;
    }

    public UUID getApplicationId() { return applicationId; }
    public void setApplicationId(UUID applicationId) { this.applicationId = applicationId; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getActor() { return actor; }
    public void setActor(String actor) { this.actor = actor; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
}
