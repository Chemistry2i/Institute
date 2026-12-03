package com.server.TIMS.quality.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "quality_survey_responses")
public class QualitySurveyResponse extends InstitutionScopedEntity {
    @Column(name = "survey_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID surveyId;

    @Column(name = "student_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID studentId;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    protected QualitySurveyResponse() {}

    public QualitySurveyResponse(UUID surveyId, UUID studentId) {
        this.surveyId = surveyId;
        this.studentId = studentId;
    }

    public UUID getSurveyId() { return surveyId; }
    public UUID getStudentId() { return studentId; }
    public Instant getSubmittedAt() { return submittedAt; }
}
