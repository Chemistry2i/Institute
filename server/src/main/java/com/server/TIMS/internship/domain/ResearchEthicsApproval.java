package com.server.TIMS.internship.domain;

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
@Table(name = "research_ethics_approvals")
public class ResearchEthicsApproval extends InstitutionScopedEntity {
    @Column(name = "project_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID projectId;
    @Column(name = "proposal_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID proposalId;
    @Column(name = "committee_decision", nullable = false, length = 40)
    private String committeeDecision;
    @Column(name = "conditions", length = 2000)
    private String conditions;
    @Column(name = "approved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID approvedBy;
    @Column(name = "expires_on")
    private LocalDate expiresOn;
    @Column(name = "status", nullable = false, length = 30)
    private String status;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ResearchEthicsApproval() {}

    public ResearchEthicsApproval(UUID projectId, UUID proposalId, String committeeDecision, String conditions, UUID approvedBy, LocalDate expiresOn, String status) {
        this.projectId = projectId;
        this.proposalId = proposalId;
        this.committeeDecision = committeeDecision;
        this.conditions = conditions;
        this.approvedBy = approvedBy;
        this.expiresOn = expiresOn;
        this.status = status;
    }

    public UUID getProjectId() { return projectId; }
    public UUID getProposalId() { return proposalId; }
    public String getCommitteeDecision() { return committeeDecision; }
    public String getConditions() { return conditions; }
    public UUID getApprovedBy() { return approvedBy; }
    public LocalDate getExpiresOn() { return expiresOn; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setStatus(String status) { this.status = status; }
}
