package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.DocumentBrandingAsset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DocumentBrandingAssetRepository extends JpaRepository<DocumentBrandingAsset, UUID> {
    Optional<DocumentBrandingAsset> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
