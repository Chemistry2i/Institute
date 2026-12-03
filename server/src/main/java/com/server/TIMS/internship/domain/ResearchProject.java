package com.server.TIMS.internship.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "research_projects", uniqueConstraints = @UniqueConstraint(
    name = "uq_research_projects_tenant_id", columnNames = {"institution_id", "id"}))
public class ResearchProject extends InstitutionScopedEntity {
    @Column(nullable = false, length = 40)
    private String reference;
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(nullable = false, length = 3000)
    private String abstractText;
    @Column(name = "proposal_url", length = 1000)
    private String proposalUrl;
    @Column(name = "supervisor_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID supervisorId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private ResearchProjectStatus status = ResearchProjectStatus.SUBMITTED;
    @Column(name = "ethics_required", nullable = false)
    private boolean ethicsRequired;
    @Column(name = "ethics_reference", length = 80)
    private String ethicsReference;
    @Column(name = "ethics_decision_note", length = 1200)
    private String ethicsDecisionNote;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(name = "reviewed_at")
    private Instant reviewedAt;
    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;

    protected ResearchProject() {}

    public ResearchProject(String reference, UUID studentId, UUID academicPeriodId, String title,
                           String abstractText, String proposalUrl, boolean ethicsRequired) {
        this.reference = reference;
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.title = title;
        this.abstractText = abstractText;
        this.proposalUrl = proposalUrl;
        this.ethicsRequired = ethicsRequired;
    }

    public String getReference() { return reference; }
    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public String getTitle() { return title; }
    public String getAbstractText() { return abstractText; }
    public String getProposalUrl() { return proposalUrl; }
    public UUID getSupervisorId() { return supervisorId; }
    public ResearchProjectStatus getStatus() { return status; }
    public boolean isEthicsRequired() { return ethicsRequired; }
    public String getEthicsReference() { return ethicsReference; }
    public String getEthicsDecisionNote() { return ethicsDecisionNote; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReviewedAt() { return reviewedAt; }
    public UUID getReviewedBy() { return reviewedBy; }

    public void update(String title, String abstractText, String proposalUrl, boolean ethicsRequired) {
        if (status != ResearchProjectStatus.SUBMITTED && status != ResearchProjectStatus.REJECTED) {
            throw new IllegalArgumentException("Research proposals can only be updated before review or after rejection");
        }
        this.title = title;
        this.abstractText = abstractText;
        this.proposalUrl = proposalUrl;
        this.ethicsRequired = ethicsRequired;
        this.status = ResearchProjectStatus.SUBMITTED;
    }

    public void assignSupervisor(UUID supervisorId) {
        this.supervisorId = supervisorId;
        if (status == ResearchProjectStatus.SUBMITTED) status = ResearchProjectStatus.SUPERVISOR_REVIEW;
    }

    public void review(String decision, String note, UUID reviewerId) {
        if (status != ResearchProjectStatus.SUPERVISOR_REVIEW) {
            throw new IllegalArgumentException("Only proposals in supervisor review can be decided");
        }
        if (decision.equals("REJECTED")) {
            status = ResearchProjectStatus.REJECTED;
        } else if (decision.equals("ETHICS_REVIEW") && ethicsRequired) {
            status = ResearchProjectStatus.ETHICS_REVIEW;
        } else if (decision.equals("APPROVED") && !ethicsRequired) {
            status = ResearchProjectStatus.APPROVED;
        } else {
            throw new IllegalArgumentException("Decision is incompatible with proposal ethics requirements");
        }
        ethicsDecisionNote = note;
        reviewedBy = reviewerId;
        reviewedAt = Instant.now();
    }

    public void decideEthics(String decision, String reference, String note, UUID reviewerId) {
        if (status != ResearchProjectStatus.ETHICS_REVIEW) {
            throw new IllegalArgumentException("Only proposals in ethics review can receive an ethics decision");
        }
        if (!decision.equals("APPROVED") && !decision.equals("REJECTED")) {
            throw new IllegalArgumentException("Ethics decision must approve or reject");
        }
        if (decision.equals("APPROVED") && (reference == null || reference.isBlank())) {
            throw new IllegalArgumentException("Ethics approval reference is required");
        }
        status = decision.equals("APPROVED") ? ResearchProjectStatus.APPROVED : ResearchProjectStatus.REJECTED;
        ethicsReference = reference;
        ethicsDecisionNote = note;
        reviewedBy = reviewerId;
        reviewedAt = Instant.now();
    }

    public void changeStatus(ResearchProjectStatus status) {
        if (this.status != ResearchProjectStatus.APPROVED && this.status != ResearchProjectStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Only approved research projects can be started or completed");
        }
        if (status != ResearchProjectStatus.IN_PROGRESS && status != ResearchProjectStatus.COMPLETED) {
            throw new IllegalArgumentException("Research project status must be in progress or completed");
        }
        if (status == ResearchProjectStatus.COMPLETED && this.status != ResearchProjectStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Only active research projects can be completed");
        }
        this.status = status;
    }
}
