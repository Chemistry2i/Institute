package com.server.TIMS.admissions.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity(name = "AdmissionResearchProposal")
@Table(name = "research_proposals")
public class ResearchProposal extends InstitutionScopedEntity {
    @Column(name = "application_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID applicationId;
    @Column(name = "title", nullable = false, length = 300)
    private String title;
    @Column(name = "research_area", length = 200)
    private String researchArea;
    @Column(name = "concept_summary", length = 4000)
    private String conceptSummary;
    @Column(name = "status", nullable = false, length = 30)
    private String status = "SUBMITTED";
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected ResearchProposal() {}

    public ResearchProposal(UUID applicationId, String title) {
        this.applicationId = applicationId;
        this.title = title;
    }

    public UUID getApplicationId() { return applicationId; }
    public void setApplicationId(UUID applicationId) { this.applicationId = applicationId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getResearchArea() { return researchArea; }
    public void setResearchArea(String researchArea) { this.researchArea = researchArea; }
    public String getConceptSummary() { return conceptSummary; }
    public void setConceptSummary(String conceptSummary) { this.conceptSummary = conceptSummary; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status == null ? "SUBMITTED" : status; }
    public Instant getCreatedAt() { return createdAt; }
}
