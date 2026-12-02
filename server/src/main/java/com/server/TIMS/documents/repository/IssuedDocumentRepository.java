package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.IssuedDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface IssuedDocumentRepository extends JpaRepository<IssuedDocument, UUID> {
    Page<IssuedDocument> findAllByInstitutionIdOrderByIssuedAtDesc(UUID institutionId, Pageable pageable);
    java.util.Optional<IssuedDocument> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
