package com.server.TIMS.reports.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import com.server.TIMS.reports.api.ReportDtos;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "report_schedules")
public class ReportSchedule extends InstitutionScopedEntity {
    @Enumerated(EnumType.STRING)
    @Column(name = "report_type", nullable = false, length = 30)
    private ReportDtos.ReportType reportType;

    @Column(name = "filters_json", nullable = false, length = 2000)
    private String filtersJson;

    @Column(name = "recipients_json", nullable = false, length = 2000)
    private String recipientsJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReportDtos.ReportFrequency frequency;

    @Enumerated(EnumType.STRING)
    @Column(name = "file_format", nullable = false, length = 10)
    private ReportDtos.ReportFormat format;

    @Column(name = "next_run_at", nullable = false)
    private Instant nextRunAt;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "last_run_at")
    private Instant lastRunAt;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ReportSchedule() {}

    public ReportSchedule(ReportDtos.ReportType reportType, String filtersJson, String recipientsJson,
                          ReportDtos.ReportFrequency frequency, ReportDtos.ReportFormat format,
                          Instant nextRunAt, UUID createdBy) {
        this.reportType = reportType;
        this.filtersJson = filtersJson;
        this.recipientsJson = recipientsJson;
        this.frequency = frequency;
        this.format = format;
        this.nextRunAt = nextRunAt;
        this.createdBy = createdBy;
    }

    public ReportDtos.ReportType getReportType() { return reportType; }
    public String getFiltersJson() { return filtersJson; }
    public String getRecipientsJson() { return recipientsJson; }
    public ReportDtos.ReportFrequency getFrequency() { return frequency; }
    public ReportDtos.ReportFormat getFormat() { return format; }
    public Instant getNextRunAt() { return nextRunAt; }
    public boolean isActive() { return active; }
    public Instant getLastRunAt() { return lastRunAt; }
    public String getLastError() { return lastError; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }

    public void delivered(Instant now, Instant nextRun) {
        lastRunAt = now;
        lastError = null;
        nextRunAt = nextRun;
    }

    public void failed(String error, Instant retryAt) {
        lastError = error;
        nextRunAt = retryAt;
    }

    public void suspend(String reason) {
        active = false;
        lastError = reason;
    }

    public void cancel() {
        active = false;
    }

    public void resume(Instant nextRun) {
        active = true;
        lastError = null;
        nextRunAt = nextRun;
    }
}
