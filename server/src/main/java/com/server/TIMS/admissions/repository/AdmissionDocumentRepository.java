package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.AdmissionDocument;
import com.server.TIMS.admissions.domain.AdmissionDocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AdmissionDocumentRepository extends JpaRepository<AdmissionDocument, UUID> {
    Optional<AdmissionDocument> findByIdAndApplicationId(UUID id, UUID applicationId);
    long countByInstitutionIdAndStatus(UUID institutionId, AdmissionDocumentStatus status);
    long countByInstitutionIdAndRequiredTrueAndStatus(UUID institutionId, AdmissionDocumentStatus status);
}
