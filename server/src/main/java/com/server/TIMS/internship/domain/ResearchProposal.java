package com.server.TIMS.internship.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity(name = "InternshipResearchProposal")
@Table(name = "research_proposals")
public class ResearchProposal extends InstitutionScopedEntity {
    @Column(name = "reference", nullable = false, length = 80)
    private String reference;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(name = "principal_investigator_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID principalInvestigatorId;

    @Column(name = "department_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID departmentId;

    @Column(name = "objectives", length = 4000)
    private String objectives;

    @Column(name = "estimated_budget", precision = 18, scale = 2)
    private BigDecimal estimatedBudget;

    @Column(name = "currency", length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ResearchProposalStatus status = ResearchProposalStatus.DRAFT;

    @Column(name = "submitted_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID submittedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ResearchProposal() {}

    public ResearchProposal(String reference, String title, UUID principalInvestigatorId,
                            UUID departmentId, String objectives, BigDecimal estimatedBudget,
                            String currency, UUID submittedBy) {
        this.reference = reference;
        this.title = title;
        this.principalInvestigatorId = principalInvestigatorId;
        this.departmentId = departmentId;
        this.objectives = objectives;
        this.estimatedBudget = estimatedBudget;
        this.currency = currency;
        this.submittedBy = submittedBy;
    }

    public String getReference() { return reference; }
    public String getTitle() { return title; }
    public UUID getPrincipalInvestigatorId() { return principalInvestigatorId; }
    public UUID getDepartmentId() { return departmentId; }
    public String getObjectives() { return objectives; }
    public BigDecimal getEstimatedBudget() { return estimatedBudget; }
    public String getCurrency() { return currency; }
    public ResearchProposalStatus getStatus() { return status; }
    public UUID getSubmittedBy() { return submittedBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void submit() {
        if (status != ResearchProposalStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft proposals can be submitted");
        }
        this.status = ResearchProposalStatus.SUBMITTED;
    }

    public void decide(ResearchProposalStatus status, UUID actorId) {
        if (this.status != ResearchProposalStatus.SUBMITTED && this.status != ResearchProposalStatus.UNDER_REVIEW) {
            throw new IllegalArgumentException("Only submitted or under review proposals can be decided");
        }
        if (status != ResearchProposalStatus.APPROVED && status != ResearchProposalStatus.REJECTED && status != ResearchProposalStatus.REVISION_REQUIRED) {
            throw new IllegalArgumentException("Invalid proposal decision status");
        }
        this.status = status;
    }
}
