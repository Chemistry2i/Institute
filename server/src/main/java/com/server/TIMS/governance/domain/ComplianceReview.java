package com.server.TIMS.governance.domain;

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
@Table(name = "compliance_reviews")
public class ComplianceReview extends InstitutionScopedEntity {
    @Column(name = "title", nullable = false, length = 200)
    private String title;
    @Column(name = "scope", length = 1000)
    private String scope;
    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;
    @Column(name = "review_date")
    private LocalDate reviewDate;
    @Column(name = "status", nullable = false, length = 30)
    private String status;
    @Column(name = "summary", length = 4000)
    private String summary;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ComplianceReview() {}

    public ComplianceReview(String title, String scope, UUID reviewedBy, LocalDate reviewDate, String status, String summary) {
        this.title = title;
        this.scope = scope;
        this.reviewedBy = reviewedBy;
        this.reviewDate = reviewDate;
        this.status = status;
        this.summary = summary;
    }

    public String getTitle() { return title; }
    public String getScope() { return scope; }
    public UUID getReviewedBy() { return reviewedBy; }
    public LocalDate getReviewDate() { return reviewDate; }
    public String getStatus() { return status; }
    public String getSummary() { return summary; }
    public Instant getCreatedAt() { return createdAt; }
    public void setStatus(String status) { this.status = status; }
}
