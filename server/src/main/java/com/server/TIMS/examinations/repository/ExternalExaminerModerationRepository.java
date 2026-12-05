package com.server.TIMS.examinations.repository;

import com.server.TIMS.examinations.domain.ExternalExaminerModeration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExternalExaminerModerationRepository
        extends JpaRepository<ExternalExaminerModeration, UUID> {
    List<ExternalExaminerModeration> findAllByInstitutionIdAndGrantIdOrderBySubmittedAtAsc(
        UUID institutionId, UUID grantId);

    Optional<ExternalExaminerModeration> findByInstitutionIdAndGrantIdAndScriptCode(
        UUID institutionId, UUID grantId, String scriptCode);
}
