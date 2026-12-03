package com.server.TIMS.quality.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "quality_programme_reviews")
public class QualityProgrammeReview extends InstitutionScopedEntity {
    @Column(name = "programme_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "academic_year", nullable = false, length = 20)
    private String academicYear;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;

    @Column(name = "lead_staff_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID leadStaffId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QualityProgrammeReviewStatus status = QualityProgrammeReviewStatus.DRAFT;

    @Column(name = "self_study_summary", nullable = false, length = 5000)
    private String selfStudySummary = "";

    @Column(nullable = false, length = 3000)
    private String strengths = "";

    @Column(name = "areas_for_improvement", nullable = false, length = 3000)
    private String areasForImprovement = "";

    @Column(nullable = false, length = 3000)
    private String recommendations = "";

    @Column(name = "decision_note", nullable = false, length = 1200)
    private String decisionNote = "";

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected QualityProgrammeReview() {}

    public QualityProgrammeReview(UUID programmeId, String academicYear, String title,
                                  LocalDate dueOn, UUID leadStaffId, UUID createdBy) {
        this.programmeId = programmeId;
        this.academicYear = academicYear;
        this.title = title;
        this.dueOn = dueOn;
        this.leadStaffId = leadStaffId;
        this.createdBy = createdBy;
    }

    public UUID getProgrammeId() { return programmeId; }
    public String getAcademicYear() { return academicYear; }
    public String getTitle() { return title; }
    public LocalDate getDueOn() { return dueOn; }
    public UUID getLeadStaffId() { return leadStaffId; }
    public QualityProgrammeReviewStatus getStatus() { return status; }
    public String getSelfStudySummary() { return selfStudySummary; }
    public String getStrengths() { return strengths; }
    public String getAreasForImprovement() { return areasForImprovement; }
    public String getRecommendations() { return recommendations; }
    public String getDecisionNote() { return decisionNote; }
    public UUID getCreatedBy() { return createdBy; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(String title, LocalDate dueOn, UUID leadStaffId, String selfStudySummary,
                       String strengths, String areasForImprovement, String recommendations) {
        if (status != QualityProgrammeReviewStatus.DRAFT
            && status != QualityProgrammeReviewStatus.IN_PROGRESS
            && status != QualityProgrammeReviewStatus.NEEDS_REVISION) {
            throw new IllegalArgumentException("Only draft or active programme reviews can be edited");
        }
        this.title = title;
        this.dueOn = dueOn;
        this.leadStaffId = leadStaffId;
        this.selfStudySummary = selfStudySummary;
        this.strengths = strengths;
        this.areasForImprovement = areasForImprovement;
        this.recommendations = recommendations;
        if (status == QualityProgrammeReviewStatus.DRAFT
            || status == QualityProgrammeReviewStatus.NEEDS_REVISION) {
            status = QualityProgrammeReviewStatus.IN_PROGRESS;
        }
        this.updatedAt = Instant.now();
    }

    public void submit() {
        if (status != QualityProgrammeReviewStatus.DRAFT
            && status != QualityProgrammeReviewStatus.IN_PROGRESS
            && status != QualityProgrammeReviewStatus.NEEDS_REVISION) {
            throw new IllegalArgumentException("Only active programme reviews can be submitted");
        }
        status = QualityProgrammeReviewStatus.SUBMITTED;
        submittedAt = Instant.now();
        updatedAt = submittedAt;
    }

    public void decide(boolean approved, UUID reviewerId, String note) {
        if (status != QualityProgrammeReviewStatus.SUBMITTED) {
            throw new IllegalArgumentException("Only submitted programme reviews can be decided");
        }
        status = approved ? QualityProgrammeReviewStatus.APPROVED : QualityProgrammeReviewStatus.NEEDS_REVISION;
        reviewedBy = reviewerId;
        decisionNote = note;
        reviewedAt = Instant.now();
        updatedAt = reviewedAt;
    }

    public void close() {
        if (status != QualityProgrammeReviewStatus.APPROVED) {
            throw new IllegalArgumentException("Only approved programme reviews can be closed");
        }
        status = QualityProgrammeReviewStatus.CLOSED;
        updatedAt = Instant.now();
    }
}
