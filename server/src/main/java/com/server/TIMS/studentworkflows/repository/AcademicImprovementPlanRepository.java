package com.server.TIMS.studentworkflows.repository;

import com.server.TIMS.studentworkflows.domain.AcademicImprovementPlan;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AcademicImprovementPlanRepository extends JpaRepository<AcademicImprovementPlan, UUID> {
    List<AcademicImprovementPlan> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<AcademicImprovementPlan> findByInstitutionIdAndStudentIdOrderByCreatedAtDesc(UUID institutionId, UUID studentId);
    Optional<AcademicImprovementPlan> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
