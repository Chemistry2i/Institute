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
@Table(name = "results_appeals")
public class ResultsAppeal extends InstitutionScopedEntity {
    @Column(name = "appeal_reference", nullable = false, length = 60)
    private String appealReference;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "academic_period_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID academicPeriodId;

    @Column(name = "course_unit_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID courseUnitId;

    @Column(name = "original_grade", nullable = false, length = 20)
    private String originalGrade;

    @Column(name = "amended_grade", length = 20)
    private String amendedGrade;

    @Column(nullable = false, length = 800)
    private String reason;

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

    protected ResultsAppeal() {}

    public ResultsAppeal(String appealReference, UUID studentId, UUID academicPeriodId, UUID courseUnitId,
                         String originalGrade, String reason) {
        this.appealReference = appealReference;
        this.studentId = studentId;
        this.academicPeriodId = academicPeriodId;
        this.courseUnitId = courseUnitId;
        this.originalGrade = originalGrade;
        this.reason = reason;
    }

    public void decide(String status, String amendedGrade, String decisionNotes, UUID actorId) {
        this.status = status;
        this.amendedGrade = amendedGrade;
        this.decisionNotes = decisionNotes;
        this.reviewedBy = actorId;
        this.reviewedAt = Instant.now();
    }

    public String getAppealReference() { return appealReference; }
    public UUID getStudentId() { return studentId; }
    public UUID getAcademicPeriodId() { return academicPeriodId; }
    public UUID getCourseUnitId() { return courseUnitId; }
    public String getOriginalGrade() { return originalGrade; }
    public String getAmendedGrade() { return amendedGrade; }
    public String getReason() { return reason; }
    public String getStatus() { return status; }
    public String getDecisionNotes() { return decisionNotes; }
    public Instant getCreatedAt() { return createdAt; }
}
