package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.ResearchPublication;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ResearchPublicationRepository extends JpaRepository<ResearchPublication, UUID> {
    List<ResearchPublication> findAllByInstitutionIdOrderByPublicationYearDesc(UUID institutionId);
}
