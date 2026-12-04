package com.server.TIMS.studentworkflows.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "special_examination_requests")
public class SpecialExaminationRequest extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(nullable = false, length = 800)
    private String reason;

    @Column(name = "supporting_reference", length = 255)
    private String supportingReference;

    @Column(name = "scheduled_date")
    private LocalDate scheduledDate;

    @Column(length = 160)
    private String venue;

    @Column(nullable = false, length = 40)
    private String status = "SUBMITTED";

    @Column(name = "decision_notes", length = 500)
    private String decisionNotes;

    @Column(name = "reviewed_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected SpecialExaminationRequest() {}

    public SpecialExaminationRequest(UUID studentId, UUID academicPeriodId, UUID courseUnitId,
                                     String reason, String supportingReference) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.courseUnitId = courseUnitId;
        this.reason = reason;
        this.supportingReference = supportingReference;
    }

    public void decide(String status, LocalDate scheduledDate, String venue, String decisionNotes, UUID actorId) {
        this.status = status;
        this.scheduledDate = scheduledDate;
        this.venue = venue;
        this.decisionNotes = decisionNotes;
        this.reviewedBy = actorId;
        this.reviewedAt = Instant.now();
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public String getReason() { return reason; }
    public String getSupportingReference() { return supportingReference; }
    public LocalDate getScheduledDate() { return scheduledDate; }
    public String getVenue() { return venue; }
    public String getStatus() { return status; }
    public String getDecisionNotes() { return decisionNotes; }
    public Instant getCreatedAt() { return createdAt; }
}
