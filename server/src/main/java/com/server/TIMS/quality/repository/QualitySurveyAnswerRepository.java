package com.server.TIMS.quality.repository;

import com.server.TIMS.quality.domain.QualitySurveyAnswer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface QualitySurveyAnswerRepository extends JpaRepository<QualitySurveyAnswer, UUID> {
    List<QualitySurveyAnswer> findAllByInstitutionIdAndQuestionIdIn(
        UUID institutionId, Collection<UUID> questionIds);
}
