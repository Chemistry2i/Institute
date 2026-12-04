package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.CompletionLetter;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CompletionLetterRepository extends JpaRepository<CompletionLetter, UUID> {
    List<CompletionLetter> findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(UUID institutionId, UUID studentId);
    List<CompletionLetter> findAllByInstitutionIdAndProgrammeId(UUID institutionId, UUID programmeId);
    List<CompletionLetter> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<CompletionLetter> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<CompletionLetter> findByInstitutionIdAndDocumentNumber(UUID institutionId, String documentNumber);
}