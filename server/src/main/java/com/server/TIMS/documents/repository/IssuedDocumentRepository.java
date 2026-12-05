package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.IssuedDocument;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface IssuedDocumentRepository extends JpaRepository<IssuedDocument, UUID> {
    Page<IssuedDocument> findAllByInstitutionIdOrderByIssuedAtDesc(UUID institutionId, Pageable pageable);
    java.util.Optional<IssuedDocument> findByIdAndInstitutionId(UUID id, UUID institutionId);
    java.util.Optional<IssuedDocument> findByReference(String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select document from IssuedDocument document where document.id = :id and document.institutionId = :institutionId")
    java.util.Optional<IssuedDocument> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
