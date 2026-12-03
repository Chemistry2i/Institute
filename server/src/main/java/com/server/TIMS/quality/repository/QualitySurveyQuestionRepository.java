package com.server.TIMS.quality.repository;

import com.server.TIMS.quality.domain.QualitySurveyQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QualitySurveyQuestionRepository extends JpaRepository<QualitySurveyQuestion, UUID> {
    List<QualitySurveyQuestion> findAllByInstitutionIdAndSurveyIdOrderBySortOrderAsc(
        UUID institutionId, UUID surveyId);
    void deleteAllByInstitutionIdAndSurveyId(UUID institutionId, UUID surveyId);
}
