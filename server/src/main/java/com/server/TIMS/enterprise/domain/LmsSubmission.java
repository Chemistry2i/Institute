package com.server.TIMS.enterprise.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "lms_submissions")
public class LmsSubmission extends InstitutionScopedEntity {
    @Column(name = "assignment_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assignmentId;
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "submission_text", nullable = false, length = 2000)
    private String submissionText;
    @Column(precision = 7, scale = 2)
    private BigDecimal score;
    @Column(length = 500)
    private String feedback;
    @Column(nullable = false, length = 30)
    private String status = "SUBMITTED";
    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    protected LmsSubmission() {}

    public LmsSubmission(UUID assignmentId, UUID studentId, String submissionText) {
        this.assignmentId = assignmentId;
        this.studentId = studentId;
        this.submissionText = submissionText;
    }

    public void grade(BigDecimal score, String feedback) {
        this.score = score;
        this.feedback = feedback;
        this.status = "GRADED";
    }

    public UUID getAssignmentId() { return assignmentId; }
    public UUID getStudentId() { return studentId; }
    public String getSubmissionText() { return submissionText; }
    public BigDecimal getScore() { return score; }
    public String getFeedback() { return feedback; }
    public String getStatus() { return status; }
    public Instant getSubmittedAt() { return submittedAt; }
}
