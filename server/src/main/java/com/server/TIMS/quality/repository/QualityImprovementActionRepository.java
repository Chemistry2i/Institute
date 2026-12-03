package com.server.TIMS.quality.repository;

import com.server.TIMS.quality.domain.QualityImprovementAction;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QualityImprovementActionRepository extends JpaRepository<QualityImprovementAction, UUID> {
    List<QualityImprovementAction> findAllByInstitutionIdOrderByDueOnAsc(UUID institutionId);
    List<QualityImprovementAction> findAllByInstitutionIdAndReviewIdOrderByDueOnAsc(
        UUID institutionId, UUID reviewId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select action from QualityImprovementAction action where action.id = :id and action.institutionId = :institutionId")
    Optional<QualityImprovementAction> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
