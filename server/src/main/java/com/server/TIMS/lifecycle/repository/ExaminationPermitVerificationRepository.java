package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.ExaminationPermitVerification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationPermitVerificationRepository extends JpaRepository<ExaminationPermitVerification, UUID> {
    List<ExaminationPermitVerification> findAllByInstitutionIdAndExaminationPermitId(
            UUID institutionId, UUID examinationPermitId);
    List<ExaminationPermitVerification> findAllByInstitutionIdAndVerificationCode(
            UUID institutionId, String verificationCode);
    Optional<ExaminationPermitVerification> findByInstitutionIdAndVerificationCode(
            UUID institutionId, String verificationCode);
}