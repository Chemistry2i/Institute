package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.DocumentVerificationCode;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentVerificationCodeRepository extends JpaRepository<DocumentVerificationCode, UUID> {
    Optional<DocumentVerificationCode> findByInstitutionIdAndVerificationCode(UUID institutionId, String verificationCode);
    List<DocumentVerificationCode> findAllByInstitutionIdAndDocumentId(UUID institutionId, UUID documentId);
    List<DocumentVerificationCode> findAllByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    List<DocumentVerificationCode> findAllByInstitutionIdAndStatus(UUID institutionId, String status);
}