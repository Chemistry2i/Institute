package com.server.TIMS.internship.domain;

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
@Table(name = "research_progress_reports")
public class ResearchProgressReport extends InstitutionScopedEntity {
    @Column(name = "project_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID projectId;
    @Column(name = "reported_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reportedBy;
    @Column(name = "progress_summary", nullable = false, length = 4000)
    private String progressSummary;
    @Column(name = "percentage_complete", nullable = false)
    private int percentageComplete;
    @Column(name = "report_date")
    private LocalDate reportDate;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ResearchProgressReport() {}

    public ResearchProgressReport(UUID projectId, UUID reportedBy, String progressSummary, int percentageComplete, LocalDate reportDate) {
        this.projectId = projectId;
        this.reportedBy = reportedBy;
        this.progressSummary = progressSummary;
        this.percentageComplete = percentageComplete;
        this.reportDate = reportDate;
    }

    public UUID getProjectId() { return projectId; }
    public UUID getReportedBy() { return reportedBy; }
    public String getProgressSummary() { return progressSummary; }
    public int getPercentageComplete() { return percentageComplete; }
    public LocalDate getReportDate() { return reportDate; }
    public Instant getCreatedAt() { return createdAt; }
}
