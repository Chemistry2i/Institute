package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.GeneratedDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GeneratedDocumentRepository extends JpaRepository<GeneratedDocument, UUID> {
    List<GeneratedDocument> findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(UUID institutionId, UUID studentId);
    List<GeneratedDocument> findAllByInstitutionIdAndDocumentType(UUID institutionId, String documentType);
    List<GeneratedDocument> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
    Optional<GeneratedDocument> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    Optional<GeneratedDocument> findByInstitutionIdAndDocumentNumber(UUID institutionId, String documentNumber);
    List<GeneratedDocument> findAllByInstitutionIdAndReferenceIdAndReferenceType(
            UUID institutionId, UUID referenceId, String referenceType);
}