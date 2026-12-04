package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.GraduationClearance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GraduationClearanceRepository extends JpaRepository<GraduationClearance, UUID> {
    List<GraduationClearance> findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(UUID institutionId, UUID studentId);
    List<GraduationClearance> findAllByInstitutionIdAndGraduationCandidateId(UUID institutionId, UUID graduationCandidateId);
    List<GraduationClearance> findAllByInstitutionIdAndClearanceType(UUID institutionId, String clearanceType);
    List<GraduationClearance> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<GraduationClearance> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<GraduationClearance> findByInstitutionIdAndDocumentNumber(UUID institutionId, String documentNumber);
}