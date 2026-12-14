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
@Table(name = "audit_findings")
public class AuditFinding extends InstitutionScopedEntity {
    @Column(name = "title", nullable = false, length = 200)
    private String title;
    @Column(name = "category", length = 100)
    private String category;
    @Column(name = "severity", nullable = false, length = 20)
    private String severity;
    @Column(name = "recommendation", length = 2000)
    private String recommendation;
    @Column(name = "responsible_user_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID responsibleUserId;
    @Column(name = "due_date")
    private LocalDate dueDate;
    @Column(name = "status", nullable = false, length = 30)
    private String status;
    @Column(name = "linked_policy_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID linkedPolicyId;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected AuditFinding() {}

    public AuditFinding(String title, String category, String severity, String recommendation, UUID responsibleUserId, LocalDate dueDate, String status, UUID linkedPolicyId) {
        this.title = title;
        this.category = category;
        this.severity = severity;
        this.recommendation = recommendation;
        this.responsibleUserId = responsibleUserId;
        this.dueDate = dueDate;
        this.status = status;
        this.linkedPolicyId = linkedPolicyId;
    }

    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public String getSeverity() { return severity; }
    public String getRecommendation() { return recommendation; }
    public UUID getResponsibleUserId() { return responsibleUserId; }
    public LocalDate getDueDate() { return dueDate; }
    public String getStatus() { return status; }
    public UUID getLinkedPolicyId() { return linkedPolicyId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setStatus(String status) { this.status = status; }
}
