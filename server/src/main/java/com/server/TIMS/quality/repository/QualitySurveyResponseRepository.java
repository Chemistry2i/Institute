package com.server.TIMS.quality.repository;

import com.server.TIMS.quality.domain.QualitySurveyResponse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QualitySurveyResponseRepository extends JpaRepository<QualitySurveyResponse, UUID> {
    List<QualitySurveyResponse> findAllByInstitutionIdAndSurveyId(UUID institutionId, UUID surveyId);
    boolean existsByInstitutionIdAndSurveyIdAndStudentId(
        UUID institutionId, UUID surveyId, UUID studentId);
    long countByInstitutionIdAndSurveyId(UUID institutionId, UUID surveyId);
    long countByInstitutionId(UUID institutionId);
}
