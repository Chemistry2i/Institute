package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.ExaminationEligibilityCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationEligibilityCheckRepository extends JpaRepository<ExaminationEligibilityCheck, UUID> {
    List<ExaminationEligibilityCheck> findAllByInstitutionIdAndExaminationPermitId(
            UUID institutionId, UUID examinationPermitId);
    List<ExaminationEligibilityCheck> findAllByInstitutionIdAndCheckType(UUID institutionId, String checkType);
    List<ExaminationEligibilityCheck> findAllByInstitutionIdAndCheckResult(UUID institutionId, String checkResult);
    Optional<ExaminationEligibilityCheck> findByInstitutionIdAndExaminationPermitIdAndCheckType(
            UUID institutionId, UUID examinationPermitId, String checkType);
}