package com.server.TIMS.learning.repository;

import com.server.TIMS.learning.domain.LearningAssignment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LearningAssignmentRepository extends JpaRepository<LearningAssignment, UUID> {
    List<LearningAssignment> findAllByInstitutionIdAndOfferingIdInOrderByDueAtAsc(
        UUID institutionId, Collection<UUID> offeringIds);
    List<LearningAssignment> findAllByInstitutionIdAndOfferingIdInAndPublishedTrueOrderByDueAtAsc(
        UUID institutionId, Collection<UUID> offeringIds);
    List<LearningAssignment> findAllByInstitutionIdAndIdInAndPublishedTrue(
        UUID institutionId, Collection<UUID> ids);
    Optional<LearningAssignment> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select assignment from LearningAssignment assignment where assignment.id = :id and assignment.institutionId = :institutionId")
    Optional<LearningAssignment> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);

    long countByInstitutionIdAndOfferingId(UUID institutionId, UUID offeringId);
}
