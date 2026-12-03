package com.server.TIMS.internship.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "internship_logbook_entries", uniqueConstraints = @UniqueConstraint(
    name = "uq_internship_logbook_tenant_id", columnNames = {"institution_id", "id"}))
public class InternshipLogbookEntry extends InstitutionScopedEntity {
    @Column(name = "placement_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID placementId;
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;
    @Column(name = "activity_summary", nullable = false, length = 3000)
    private String activitySummary;
    @Column(name = "learning_outcomes", nullable = false, length = 2000)
    private String learningOutcomes;
    @Column(nullable = false, precision = 5, scale = 2)
    private java.math.BigDecimal hours;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LogbookStatus status = LogbookStatus.SUBMITTED;
    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();
    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;
    @Column(name = "reviewed_at")
    private Instant reviewedAt;
    @Column(name = "review_note", length = 1000)
    private String reviewNote;

    protected InternshipLogbookEntry() {}

    public InternshipLogbookEntry(UUID placementId, UUID studentId, LocalDate workDate,
                                   String activitySummary, String learningOutcomes,
                                   java.math.BigDecimal hours) {
        this.placementId = placementId;
        this.studentId = studentId;
        this.workDate = workDate;
        this.activitySummary = activitySummary;
        this.learningOutcomes = learningOutcomes;
        this.hours = hours;
    }

    public UUID getPlacementId() { return placementId; }
    public UUID getStudentId() { return studentId; }
    public LocalDate getWorkDate() { return workDate; }
    public String getActivitySummary() { return activitySummary; }
    public String getLearningOutcomes() { return learningOutcomes; }
    public java.math.BigDecimal getHours() { return hours; }
    public LogbookStatus getStatus() { return status; }
    public Instant getSubmittedAt() { return submittedAt; }
    public UUID getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public String getReviewNote() { return reviewNote; }

    public void review(LogbookStatus status, String note, UUID reviewerId) {
        if (this.status != LogbookStatus.SUBMITTED && this.status != LogbookStatus.NEEDS_REVISION) {
            throw new IllegalArgumentException("Only submitted or revised logbook entries can be reviewed");
        }
        if (status != LogbookStatus.REVIEWED && status != LogbookStatus.NEEDS_REVISION) {
            throw new IllegalArgumentException("Logbook decision must be reviewed or returned for revision");
        }
        if (note == null || note.isBlank()) throw new IllegalArgumentException("A review note is required");
        this.status = status;
        this.reviewNote = note;
        this.reviewedBy = reviewerId;
        this.reviewedAt = Instant.now();
    }

    public void resubmit(LocalDate workDate, String activitySummary, String learningOutcomes,
                         java.math.BigDecimal hours) {
        if (status != LogbookStatus.NEEDS_REVISION) {
            throw new IllegalArgumentException("Only entries returned for revision can be resubmitted");
        }
        this.workDate = workDate;
        this.activitySummary = activitySummary;
        this.learningOutcomes = learningOutcomes;
        this.hours = hours;
        this.status = LogbookStatus.SUBMITTED;
        this.submittedAt = Instant.now();
        this.reviewedBy = null;
        this.reviewedAt = null;
        this.reviewNote = null;
    }
}
