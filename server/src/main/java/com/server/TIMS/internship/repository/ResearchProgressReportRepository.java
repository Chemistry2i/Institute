package com.server.TIMS.internship.repository;

import com.server.TIMS.internship.domain.ResearchProgressReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResearchProgressReportRepository extends JpaRepository<ResearchProgressReport, UUID> {
    List<ResearchProgressReport> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<ResearchProgressReport> findAllByInstitutionIdAndProjectIdOrderByCreatedAtDesc(UUID institutionId, UUID projectId);
    Optional<ResearchProgressReport> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
