package com.server.TIMS.quality.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "quality_survey_answers")
public class QualitySurveyAnswer extends InstitutionScopedEntity {
    @Column(name = "response_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID responseId;

    @Column(name = "question_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID questionId;

    @Column(name = "answer_text", nullable = false, length = 1500)
    private String answerText;

    protected QualitySurveyAnswer() {}

    public QualitySurveyAnswer(UUID responseId, UUID questionId, String answerText) {
        this.responseId = responseId;
        this.questionId = questionId;
        this.answerText = answerText;
    }

    public UUID getResponseId() { return responseId; }
    public UUID getQuestionId() { return questionId; }
    public String getAnswerText() { return answerText; }
}
