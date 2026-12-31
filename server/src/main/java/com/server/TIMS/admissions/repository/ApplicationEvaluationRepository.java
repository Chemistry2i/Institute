package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.ApplicationEvaluation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicationEvaluationRepository extends JpaRepository<ApplicationEvaluation, UUID> {
    List<ApplicationEvaluation> findAllByInstitutionIdAndApplicationIdOrderByEvaluatedAtDesc(
        UUID institutionId, UUID applicationId);
    Optional<ApplicationEvaluation> findByInstitutionIdAndApplicationIdAndProgrammeChoiceId(
        UUID institutionId, UUID applicationId, UUID programmeChoiceId);
    List<ApplicationEvaluation> findAllByInstitutionIdAndApplicationIdIn(UUID institutionId, List<UUID> applicationIds);
}
