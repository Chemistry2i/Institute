package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.AcademicWorkPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AcademicWorkPlanRepository extends JpaRepository<AcademicWorkPlan, UUID> {
    List<AcademicWorkPlan> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<AcademicWorkPlan> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
