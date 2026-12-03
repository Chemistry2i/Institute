package com.server.TIMS.quality.domain;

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
@Table(name = "quality_survey_questions")
public class QualitySurveyQuestion extends InstitutionScopedEntity {
    @Column(name = "survey_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID surveyId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false, length = 500)
    private String prompt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private QualityQuestionType questionType;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected QualitySurveyQuestion() {}

    public QualitySurveyQuestion(UUID surveyId, int sortOrder, String prompt,
                                 QualityQuestionType questionType) {
        this.surveyId = surveyId;
        this.sortOrder = sortOrder;
        this.prompt = prompt;
        this.questionType = questionType;
    }

    public UUID getSurveyId() { return surveyId; }
    public int getSortOrder() { return sortOrder; }
    public String getPrompt() { return prompt; }
    public QualityQuestionType getQuestionType() { return questionType; }
    public Instant getCreatedAt() { return createdAt; }
}
