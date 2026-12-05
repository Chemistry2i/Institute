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
@Table(name = "quality_improvement_actions")
public class QualityImprovementAction extends InstitutionScopedEntity {
    @Column(name = "review_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewId;

    @Column(name = "source_type", nullable = false, length = 40)
    private String sourceType = "FINDING";

    @Column(name = "source_reference_id", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID sourceReferenceId;

    @Column(name = "source_description", nullable = false, length = 2000)
    private String sourceDescription = "";

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(name = "owner_staff_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID ownerStaffId;

    @Column(name = "due_on", nullable = false)
    private LocalDate dueOn;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private QualityActionPriority priority;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private QualityActionStatus status = QualityActionStatus.OPEN;

    @Column(name = "progress_note", nullable = false, length = 2000)
    private String progressNote = "";

    @Column(name = "evidence_reference", nullable = false, length = 1000)
    private String evidenceReference = "";

    @Column(name = "verification_note", nullable = false, length = 1200)
    private String verificationNote = "";

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "verified_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID verifiedBy;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected QualityImprovementAction() {}

    public QualityImprovementAction(UUID reviewId, String sourceType, UUID sourceReferenceId,
                                    String sourceDescription, String title, String description,
                                    UUID ownerStaffId, LocalDate dueOn,
                                    QualityActionPriority priority, UUID createdBy) {
        this.reviewId = reviewId;
        this.sourceType = sourceType;
        this.sourceReferenceId = sourceReferenceId;
        this.sourceDescription = sourceDescription;
        this.title = title;
        this.description = description;
        this.ownerStaffId = ownerStaffId;
        this.dueOn = dueOn;
        this.priority = priority;
        this.createdBy = createdBy;
    }

    public UUID getReviewId() { return reviewId; }
    public String getSourceType() { return sourceType; }
    public UUID getSourceReferenceId() { return sourceReferenceId; }
    public String getSourceDescription() { return sourceDescription; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public UUID getOwnerStaffId() { return ownerStaffId; }
    public LocalDate getDueOn() { return dueOn; }
    public QualityActionPriority getPriority() { return priority; }
    public QualityActionStatus getStatus() { return status; }
    public String getProgressNote() { return progressNote; }
    public String getEvidenceReference() { return evidenceReference; }
    public String getVerificationNote() { return verificationNote; }
    public UUID getCreatedBy() { return createdBy; }
    public UUID getVerifiedBy() { return verifiedBy; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void update(String title, String description, UUID ownerStaffId, LocalDate dueOn,
                       QualityActionPriority priority) {
        if (status == QualityActionStatus.VERIFIED || status == QualityActionStatus.CANCELLED) {
            throw new IllegalArgumentException("Verified or cancelled actions cannot be edited");
        }
        this.title = title;
        this.description = description;
        this.ownerStaffId = ownerStaffId;
        this.dueOn = dueOn;
        this.priority = priority;
        this.updatedAt = Instant.now();
    }

    public void updateProgress(QualityActionStatus status, String progressNote) {
        updateProgress(status, progressNote, "");
    }

    public void updateProgress(QualityActionStatus status, String progressNote, String evidenceReference) {
        if (this.status == QualityActionStatus.VERIFIED || this.status == QualityActionStatus.CANCELLED) {
            throw new IllegalArgumentException("Verified or cancelled actions cannot be updated");
        }
        if (status != QualityActionStatus.IN_PROGRESS && status != QualityActionStatus.COMPLETED) {
            throw new IllegalArgumentException("Action progress must be in progress or completed");
        }
        this.status = status;
        this.progressNote = progressNote;
        this.evidenceReference = evidenceReference == null ? "" : evidenceReference;
        this.updatedAt = Instant.now();
    }

    public void verify(boolean approved, String note, UUID reviewerId) {
        if (status != QualityActionStatus.COMPLETED) {
            throw new IllegalArgumentException("Only completed improvement actions can be verified");
        }
        if (approved) {
            status = QualityActionStatus.VERIFIED;
            verifiedBy = reviewerId;
            verifiedAt = Instant.now();
        } else {
            status = QualityActionStatus.NEEDS_REVISION;
        }
        verificationNote = note;
        updatedAt = Instant.now();
    }

    public void cancel() {
        if (status == QualityActionStatus.VERIFIED || status == QualityActionStatus.CANCELLED) {
            throw new IllegalArgumentException("Verified or cancelled actions cannot be cancelled");
        }
        status = QualityActionStatus.CANCELLED;
        updatedAt = Instant.now();
    }
}
