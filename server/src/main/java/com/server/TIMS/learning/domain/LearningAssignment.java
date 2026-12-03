package com.server.TIMS.learning.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "learning_assignments")
public class LearningAssignment extends InstitutionScopedEntity {
    @Column(name = "offering_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID offeringId;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(nullable = false, length = 4000)
    private String instructions;
    @Column(name = "due_at", nullable = false)
    private Instant dueAt;
    @Column(name = "maximum_score", nullable = false, precision = 19, scale = 2)
    private BigDecimal maximumScore;
    @Column(nullable = false)
    private boolean published;
    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected LearningAssignment() {}

    public LearningAssignment(UUID offeringId, String title, String instructions, Instant dueAt,
                              BigDecimal maximumScore, boolean published, UUID createdBy) {
        this.offeringId = offeringId;
        this.title = title;
        this.instructions = instructions;
        this.dueAt = dueAt;
        this.maximumScore = maximumScore;
        this.published = published;
        this.createdBy = createdBy;
    }

    public UUID getOfferingId() { return offeringId; }
    public String getTitle() { return title; }
    public String getInstructions() { return instructions; }
    public Instant getDueAt() { return dueAt; }
    public BigDecimal getMaximumScore() { return maximumScore; }
    public boolean isPublished() { return published; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void update(String title, String instructions, Instant dueAt, BigDecimal maximumScore, boolean published) {
        this.title = title;
        this.instructions = instructions;
        this.dueAt = dueAt;
        this.maximumScore = maximumScore;
        this.published = published;
    }
}
