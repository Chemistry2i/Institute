package com.server.TIMS.quality.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quality_review_evidence")
public class QualityReviewEvidence extends InstitutionScopedEntity {
    @Column(name = "review_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewId;

    @Column(nullable = false, length = 180)
    private String title;

    @Column(nullable = false, length = 1200)
    private String description;

    @Column(name = "evidence_reference", nullable = false, length = 500)
    private String evidenceReference;

    @Column(name = "added_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID addedBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected QualityReviewEvidence() {}

    public QualityReviewEvidence(UUID reviewId, String title, String description,
                                 String evidenceReference, UUID addedBy) {
        this.reviewId = reviewId;
        this.title = title;
        this.description = description;
        this.evidenceReference = evidenceReference;
        this.addedBy = addedBy;
    }

    public UUID getReviewId() { return reviewId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getEvidenceReference() { return evidenceReference; }
    public UUID getAddedBy() { return addedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
