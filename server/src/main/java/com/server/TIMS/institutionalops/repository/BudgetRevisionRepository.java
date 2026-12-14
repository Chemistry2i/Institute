package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.BudgetRevision;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BudgetRevisionRepository extends JpaRepository<BudgetRevision, UUID> {
    List<BudgetRevision> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<BudgetRevision> findByInstitutionIdAndBudgetIdOrderByCreatedAtDesc(UUID institutionId, UUID budgetId);
    Optional<BudgetRevision> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
