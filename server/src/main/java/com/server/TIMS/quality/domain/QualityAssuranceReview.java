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
@Table(name = "quality_assurance_reviews")
public class QualityAssuranceReview extends InstitutionScopedEntity {
    @Column(name = "academic_unit_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicUnitId;

    @Column(name = "programme_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID programmeId;

    @Column(name = "review_type", nullable = false, length = 40)
    private String reviewType;

    @Column(name = "scheduled_on", nullable = false)
    private LocalDate scheduledOn;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ReviewStatus status = ReviewStatus.SCHEDULED;

    @Column(name = "findings_summary", length = 4000)
    private String findingsSummary;

    @Column(name = "completed_on")
    private LocalDate completedOn;

    @Column(name = "created_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected QualityAssuranceReview() {}

    public QualityAssuranceReview(UUID academicUnitId, UUID programmeId, String reviewType,
                                  LocalDate scheduledOn, UUID createdBy) {
        this.academicUnitId = academicUnitId;
        this.programmeId = programmeId;
        this.reviewType = reviewType;
        this.scheduledOn = scheduledOn;
        this.createdBy = createdBy;
    }

    public UUID getAcademicUnitId() { return academicUnitId; }
    public UUID getProgrammeId() { return programmeId; }
    public String getReviewType() { return reviewType; }
    public LocalDate getScheduledOn() { return scheduledOn; }
    public ReviewStatus getStatus() { return status; }
    public String getFindingsSummary() { return findingsSummary; }
    public LocalDate getCompletedOn() { return completedOn; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void start() {
        if (status != ReviewStatus.SCHEDULED) {
            throw new IllegalArgumentException("Only scheduled reviews can be started");
        }
        this.status = ReviewStatus.IN_PROGRESS;
    }

    public void complete(String findingsSummary, LocalDate completedOn) {
        if (status != ReviewStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("Only in-progress reviews can be completed");
        }
        this.status = ReviewStatus.COMPLETED;
        this.findingsSummary = findingsSummary;
        this.completedOn = completedOn;
    }

    public void cancel() {
        if (status == ReviewStatus.COMPLETED || status == ReviewStatus.CANCELLED) {
            throw new IllegalArgumentException("Completed or cancelled reviews cannot be cancelled");
        }
        this.status = ReviewStatus.CANCELLED;
    }
}
