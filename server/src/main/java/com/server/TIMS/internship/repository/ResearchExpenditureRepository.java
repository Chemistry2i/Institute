package com.server.TIMS.internship.repository;

import com.server.TIMS.internship.domain.ResearchExpenditure;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResearchExpenditureRepository extends JpaRepository<ResearchExpenditure, UUID> {
    List<ResearchExpenditure> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<ResearchExpenditure> findAllByInstitutionIdAndProjectIdOrderByCreatedAtDesc(UUID institutionId, UUID projectId);
    Optional<ResearchExpenditure> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
