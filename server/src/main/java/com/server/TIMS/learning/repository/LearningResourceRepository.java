package com.server.TIMS.learning.repository;

import com.server.TIMS.learning.domain.LearningResource;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LearningResourceRepository extends JpaRepository<LearningResource, UUID> {
    List<LearningResource> findAllByInstitutionIdAndOfferingIdInOrderByCreatedAtDesc(
        UUID institutionId, Collection<UUID> offeringIds);
    List<LearningResource> findAllByInstitutionIdAndOfferingIdInAndPublishedTrueOrderByCreatedAtDesc(
        UUID institutionId, Collection<UUID> offeringIds);
    Optional<LearningResource> findByIdAndInstitutionId(UUID id, UUID institutionId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select resource from LearningResource resource where resource.id = :id and resource.institutionId = :institutionId")
    Optional<LearningResource> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
    long countByInstitutionIdAndOfferingId(UUID institutionId, UUID offeringId);
}
