package com.server.TIMS.lifecycle.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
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
@Table(name = "invigilation_reports")
public class InvigilationReport extends InstitutionScopedEntity {
    @Column(name = "assignment_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assignmentId;

    @Column(name = "incidents", length = 3000)
    private String incidents;

    @Column(name = "attendance_count")
    private Integer attendanceCount;

    @Column(name = "report", length = 4000)
    private String report;

    @Column(name = "submitted_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID submittedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ReportStatus status = ReportStatus.DRAFT;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected InvigilationReport() {}

    public InvigilationReport(UUID assignmentId, String incidents, Integer attendanceCount,
                              String report, UUID submittedBy) {
        this.assignmentId = assignmentId;
        this.incidents = incidents;
        this.attendanceCount = attendanceCount;
        this.report = report;
        this.submittedBy = submittedBy;
    }

    public UUID getAssignmentId() { return assignmentId; }
    public String getIncidents() { return incidents; }
    public Integer getAttendanceCount() { return attendanceCount; }
    public String getReport() { return report; }
    public UUID getSubmittedBy() { return submittedBy; }
    public ReportStatus getStatus() { return status; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void submit(UUID actorId) {
        if (status != ReportStatus.DRAFT) {
            throw new IllegalArgumentException("Only draft reports can be submitted");
        }
        this.status = ReportStatus.SUBMITTED;
        this.submittedBy = actorId;
        this.submittedAt = Instant.now();
    }

    public void review(UUID actorId, ReportStatus status) {
        if (this.status != ReportStatus.SUBMITTED) {
            throw new IllegalArgumentException("Only submitted reports can be reviewed");
        }
        if (status != ReportStatus.ACCEPTED && status != ReportStatus.REQUIRES_ACTION) {
            throw new IllegalArgumentException("Invalid report review status");
        }
        this.status = status;
    }
}
