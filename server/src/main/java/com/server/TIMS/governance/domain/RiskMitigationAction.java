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
@Table(name = "risk_mitigation_actions")
public class RiskMitigationAction extends InstitutionScopedEntity {
    @Column(name = "risk_register_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID riskRegisterId;
    @Column(name = "action", nullable = false, length = 1000)
    private String action;
    @Column(name = "responsible_user_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID responsibleUserId;
    @Column(name = "due_date")
    private LocalDate dueDate;
    @Column(name = "status", nullable = false, length = 30)
    private String status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected RiskMitigationAction() {}

    public RiskMitigationAction(UUID riskRegisterId, String action, UUID responsibleUserId, LocalDate dueDate, String status) {
        this.riskRegisterId = riskRegisterId;
        this.action = action;
        this.responsibleUserId = responsibleUserId;
        this.dueDate = dueDate;
        this.status = status;
    }

    public UUID getRiskRegisterId() { return riskRegisterId; }
    public String getAction() { return action; }
    public UUID getResponsibleUserId() { return responsibleUserId; }
    public LocalDate getDueDate() { return dueDate; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setStatus(String status) { this.status = status; }
}
