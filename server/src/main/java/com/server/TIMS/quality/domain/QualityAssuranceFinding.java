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
@Table(name = "quality_assurance_findings")
public class QualityAssuranceFinding extends InstitutionScopedEntity {
    @Column(name = "review_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewId;

    @Column(nullable = false, length = 3000)
    private String finding;

    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private FindingSeverity severity;

    @Column(name = "recommendation", length = 3000)
    private String recommendation;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private FindingStatus status = FindingStatus.OPEN;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected QualityAssuranceFinding() {}

    public QualityAssuranceFinding(UUID reviewId, String finding, FindingSeverity severity,
                                   String recommendation, LocalDate dueDate) {
        this.reviewId = reviewId;
        this.finding = finding;
        this.severity = severity;
        this.recommendation = recommendation;
        this.dueDate = dueDate;
    }

    public UUID getReviewId() { return reviewId; }
    public String getFinding() { return finding; }
    public FindingSeverity getSeverity() { return severity; }
    public String getRecommendation() { return recommendation; }
    public LocalDate getDueDate() { return dueDate; }
    public FindingStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public void updateStatus(FindingStatus status) {
        this.status = status;
    }
}
