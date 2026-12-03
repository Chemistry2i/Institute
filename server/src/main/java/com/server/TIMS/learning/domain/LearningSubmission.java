package com.server.TIMS.learning.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "learning_submissions", uniqueConstraints = @UniqueConstraint(
    name = "uq_learning_submissions_student", columnNames = {"institution_id", "assignment_id", "student_id"}))
public class LearningSubmission extends InstitutionScopedEntity {
    @Column(name = "assignment_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID assignmentId;
    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;
    @Column(name = "response_text", nullable = false, length = 8000)
    private String responseText;
    @Column(name = "response_url", length = 1000)
    private String responseUrl;
    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;
    @Column(nullable = false)
    private boolean late;
    @Column(precision = 19, scale = 2)
    private BigDecimal score;
    @Column(length = 2000)
    private String feedback;
    @Column(name = "graded_by", length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID gradedBy;
    @Column(name = "graded_at")
    private Instant gradedAt;

    protected LearningSubmission() {}

    public LearningSubmission(UUID assignmentId, UUID studentId, String responseText,
                              String responseUrl, Instant submittedAt, boolean late) {
        this.assignmentId = assignmentId;
        this.studentId = studentId;
        this.responseText = responseText;
        this.responseUrl = responseUrl;
        this.submittedAt = submittedAt;
        this.late = late;
    }

    public UUID getAssignmentId() { return assignmentId; }
    public UUID getStudentId() { return studentId; }
    public String getResponseText() { return responseText; }
    public String getResponseUrl() { return responseUrl; }
    public Instant getSubmittedAt() { return submittedAt; }
    public boolean isLate() { return late; }
    public BigDecimal getScore() { return score; }
    public String getFeedback() { return feedback; }
    public UUID getGradedBy() { return gradedBy; }
    public Instant getGradedAt() { return gradedAt; }

    public void resubmit(String responseText, String responseUrl, Instant submittedAt, boolean late) {
        if (gradedAt != null) {
            throw new IllegalArgumentException("A graded submission cannot be changed");
        }
        this.responseText = responseText;
        this.responseUrl = responseUrl;
        this.submittedAt = submittedAt;
        this.late = late;
    }

    public void grade(BigDecimal score, String feedback, UUID gradedBy) {
        this.score = score;
        this.feedback = feedback;
        this.gradedBy = gradedBy;
        this.gradedAt = Instant.now();
    }
}
