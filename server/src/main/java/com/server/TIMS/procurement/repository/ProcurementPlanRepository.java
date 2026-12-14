package com.server.TIMS.procurement.repository;

import com.server.TIMS.procurement.domain.ProcurementPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProcurementPlanRepository extends JpaRepository<ProcurementPlan, UUID> {
    List<ProcurementPlan> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<ProcurementPlan> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndCodeIgnoreCase(UUID institutionId, String code);
}
