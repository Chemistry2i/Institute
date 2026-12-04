package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.AcademicAdvisingCase;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AcademicAdvisingCaseRepository extends JpaRepository<AcademicAdvisingCase, UUID> {
    List<AcademicAdvisingCase> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<AcademicAdvisingCase> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
