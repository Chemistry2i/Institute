package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.RegulatoryExportTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegulatoryExportTemplateRepository extends JpaRepository<RegulatoryExportTemplate, UUID> {
    List<RegulatoryExportTemplate> findAllByInstitutionIdOrderByNameAsc(UUID institutionId);
    Optional<RegulatoryExportTemplate> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndNameIgnoreCase(UUID institutionId, String name);
}
