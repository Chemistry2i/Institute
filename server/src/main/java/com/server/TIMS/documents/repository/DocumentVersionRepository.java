package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.DocumentVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentVersionRepository extends JpaRepository<DocumentVersion, UUID> {
    List<DocumentVersion> findAllByInstitutionIdAndDocumentIdOrderByVersionNumberDesc(UUID institutionId, UUID documentId);
    List<DocumentVersion> findAllByInstitutionIdAndDocumentType(UUID institutionId, String documentType);
    Optional<DocumentVersion> findByInstitutionIdAndDocumentIdAndVersionNumber(UUID institutionId, UUID documentId, int versionNumber);
}