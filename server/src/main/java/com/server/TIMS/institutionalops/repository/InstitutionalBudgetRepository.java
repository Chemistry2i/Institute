package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.InstitutionalBudget;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InstitutionalBudgetRepository extends JpaRepository<InstitutionalBudget, UUID> {
    List<InstitutionalBudget> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<InstitutionalBudget> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
