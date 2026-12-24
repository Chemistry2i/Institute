package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "supervisor_assignments")
public class SupervisorAssignment extends InstitutionScopedEntity {
    @Column(name = "application_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicationId;
    @Column(name = "supervisor_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID supervisorId;
    @Column(name = "status", nullable = false, length = 30)
    private String status = "PROPOSED";
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected SupervisorAssignment() {}

    public SupervisorAssignment(UUID applicationId, UUID supervisorId) {
        this.applicationId = applicationId;
        this.supervisorId = supervisorId;
    }

    public UUID getApplicationId() { return applicationId; }
    public void setApplicationId(UUID applicationId) { this.applicationId = applicationId; }
    public UUID getSupervisorId() { return supervisorId; }
    public void setSupervisorId(UUID supervisorId) { this.supervisorId = supervisorId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status == null ? "PROPOSED" : status; }
    public Instant getCreatedAt() { return createdAt; }
}
