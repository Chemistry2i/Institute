package com.server.TIMS.documents.repository;

import com.server.TIMS.documents.domain.DocumentTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface DocumentTemplateRepository extends JpaRepository<DocumentTemplate, UUID> {
    Page<DocumentTemplate> findAllByInstitutionIdOrderByTemplateKeyAscVersionDesc(UUID institutionId, Pageable pageable);
    Optional<DocumentTemplate> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<DocumentTemplate> findFirstByInstitutionIdAndTemplateKeyOrderByVersionDesc(UUID institutionId, String templateKey);
}
