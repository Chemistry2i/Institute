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
@Table(name = "course_add_drop_requests")
public class CourseAddDropRequest extends InstitutionScopedEntity {
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(name = "action_type", nullable = false, length = 20)
    private String actionType;

    @Column(nullable = false, length = 600)
    private String reason;

    @Column(name = "prerequisite_checked", nullable = false)
    private boolean prerequisiteChecked;

    @Column(name = "credit_limit_checked", nullable = false)
    private boolean creditLimitChecked;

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

    protected CourseAddDropRequest() {}

    public CourseAddDropRequest(UUID studentId, UUID academicPeriodId, UUID courseUnitId, String actionType, String reason) {
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.courseUnitId = courseUnitId;
        this.actionType = actionType;
        this.reason = reason;
    }

    public void decide(String status, boolean prerequisiteChecked, boolean creditLimitChecked, String notes, UUID actorId) {
        this.status = status;
        this.prerequisiteChecked = prerequisiteChecked;
        this.creditLimitChecked = creditLimitChecked;
        this.decisionNotes = notes;
        this.reviewedBy = actorId;
        this.reviewedAt = Instant.now();
    }

    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public String getActionType() { return actionType; }
    public String getReason() { return reason; }
    public boolean isPrerequisiteChecked() { return prerequisiteChecked; }
    public boolean isCreditLimitChecked() { return creditLimitChecked; }
    public String getStatus() { return status; }
    public String getDecisionNotes() { return decisionNotes; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
