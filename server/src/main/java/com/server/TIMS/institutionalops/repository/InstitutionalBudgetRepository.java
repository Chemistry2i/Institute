package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.InstitutionalBudget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InstitutionalBudgetRepository extends JpaRepository<InstitutionalBudget, UUID> {
    List<InstitutionalBudget> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select budget from InstitutionalBudget budget where budget.id = :id and budget.institutionId = :institutionId")
    Optional<InstitutionalBudget> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
    Optional<InstitutionalBudget> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
