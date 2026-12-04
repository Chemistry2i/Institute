package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.RegulatoryExport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface RegulatoryExportRepository extends JpaRepository<RegulatoryExport, UUID> {
    List<RegulatoryExport> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
}
