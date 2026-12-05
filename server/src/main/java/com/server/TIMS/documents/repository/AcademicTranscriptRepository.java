package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.AcademicTranscript;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AcademicTranscriptRepository extends JpaRepository<AcademicTranscript, UUID> {
    List<AcademicTranscript> findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(UUID institutionId, UUID studentId);
    List<AcademicTranscript> findAllByInstitutionIdAndProgrammeId(UUID institutionId, UUID programmeId);
    List<AcademicTranscript> findAllByInstitutionIdAndTranscriptType(UUID institutionId, String transcriptType);
    List<AcademicTranscript> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<AcademicTranscript> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<AcademicTranscript> findByVerificationCode(String verificationCode);
    Optional<AcademicTranscript> findByInstitutionIdAndDocumentNumber(UUID institutionId, String documentNumber);
    Optional<AcademicTranscript> findByIdAndInstitutionId(UUID id, UUID institutionId);
}