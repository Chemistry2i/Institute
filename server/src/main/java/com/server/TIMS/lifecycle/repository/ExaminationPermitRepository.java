package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.ExaminationPermit;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExaminationPermitRepository extends JpaRepository<ExaminationPermit, UUID> {
    List<ExaminationPermit> findAllByInstitutionIdOrderByIssuedAtDesc(UUID institutionId);
    List<ExaminationPermit> findAllByInstitutionIdAndSessionIdOrderByPermitNumberAsc(UUID institutionId, UUID sessionId);
    List<ExaminationPermit> findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(UUID institutionId, UUID studentId);
    Optional<ExaminationPermit> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<ExaminationPermit> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<ExaminationPermit> findByInstitutionIdAndPermitNumber(UUID institutionId, String permitNumber);
}
