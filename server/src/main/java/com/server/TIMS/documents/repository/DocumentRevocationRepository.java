package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.DocumentRevocation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentRevocationRepository extends JpaRepository<DocumentRevocation, UUID> {
    List<DocumentRevocation> findAllByInstitutionIdAndDocumentId(UUID institutionId, UUID documentId);
    List<DocumentRevocation> findAllByInstitutionIdAndStudentId(UUID institutionId, UUID studentId);
    List<DocumentRevocation> findAllByInstitutionIdAndRevokedBy(UUID institutionId, UUID revokedBy);
    List<DocumentRevocation> findAllByInstitutionIdAndDocumentType(UUID institutionId, String documentType);
}