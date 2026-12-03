package com.server.TIMS.quality.repository;

import com.server.TIMS.quality.domain.QualitySurvey;
import com.server.TIMS.quality.domain.QualitySurveyStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QualitySurveyRepository extends JpaRepository<QualitySurvey, UUID> {
    List<QualitySurvey> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<QualitySurvey> findAllByInstitutionIdAndStatusOrderByOpensOnAsc(
        UUID institutionId, QualitySurveyStatus status);
    Optional<QualitySurvey> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select survey from QualitySurvey survey where survey.id = :id and survey.institutionId = :institutionId")
    Optional<QualitySurvey> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
