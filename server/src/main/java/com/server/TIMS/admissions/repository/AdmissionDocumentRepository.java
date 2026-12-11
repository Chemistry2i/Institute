package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionDocument;
import com.server.TIMS.admissions.domain.AdmissionDocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface AdmissionDocumentRepository extends JpaRepository<AdmissionDocument, UUID> {
    @Query("select document from AdmissionDocument document where document.id = :id and document.application.id = :applicationId")
    Optional<AdmissionDocument> findByIdAndApplicationId(@Param("id") UUID id,
                                                         @Param("applicationId") UUID applicationId);
    long countByInstitutionIdAndStatus(UUID institutionId, AdmissionDocumentStatus status);
    long countByInstitutionIdAndRequiredTrueAndStatus(UUID institutionId, AdmissionDocumentStatus status);
}
