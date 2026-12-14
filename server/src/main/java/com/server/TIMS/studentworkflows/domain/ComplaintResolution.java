package com.server.TIMS.studentworkflows.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "complaint_resolutions")
public class ComplaintResolution extends InstitutionScopedEntity {
    @Column(name = "complaint_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID complaintId;

    @Column(name = "resolution_summary", nullable = false, length = 2000)
    private String resolutionSummary;

    @Column(name = "resolved_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID resolvedBy;

    @Column(name = "student_feedback", length = 1000)
    private String studentFeedback;

    @Column(nullable = false, length = 30)
    private String status = "RESOLVED";

    @Column(name = "resolved_at")
    private Instant resolvedAt = Instant.now();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ComplaintResolution() {}

    public ComplaintResolution(UUID complaintId, String resolutionSummary, UUID resolvedBy, String studentFeedback) {
        this.complaintId = complaintId;
        this.resolutionSummary = resolutionSummary;
        this.resolvedBy = resolvedBy;
        this.studentFeedback = studentFeedback;
    }

    public UUID getComplaintId() { return complaintId; }
    public String getResolutionSummary() { return resolutionSummary; }
    public UUID getResolvedBy() { return resolvedBy; }
    public String getStudentFeedback() { return studentFeedback; }
    public String getStatus() { return status; }
    public Instant getResolvedAt() { return resolvedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
