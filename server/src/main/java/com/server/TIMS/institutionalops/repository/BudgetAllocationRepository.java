package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.BudgetAllocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BudgetAllocationRepository extends JpaRepository<BudgetAllocation, UUID> {
    List<BudgetAllocation> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<BudgetAllocation> findByInstitutionIdAndBudgetIdOrderByCreatedAtDesc(UUID institutionId, UUID budgetId);
    Optional<BudgetAllocation> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
