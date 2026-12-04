package com.server.TIMS.lifecycle.repository;

import com.server.TIMS.lifecycle.domain.ProofOfEnrolmentRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProofOfEnrolmentRecordRepository extends JpaRepository<ProofOfEnrolmentRecord, UUID> {
    List<ProofOfEnrolmentRecord> findAllByInstitutionIdOrderByIssuedAtDesc(UUID institutionId);
    List<ProofOfEnrolmentRecord> findAllByInstitutionIdAndStudentIdOrderByVersionNumberDesc(UUID institutionId, UUID studentId);
    Optional<ProofOfEnrolmentRecord> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<ProofOfEnrolmentRecord> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<ProofOfEnrolmentRecord> findByInstitutionIdAndDocumentNumber(UUID institutionId, String documentNumber);
}
