package com.server.TIMS.internship.repository;

import com.server.TIMS.internship.domain.ResearchMilestone;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ResearchMilestoneRepository extends JpaRepository<ResearchMilestone, UUID> {
    List<ResearchMilestone> findAllByInstitutionIdAndProjectIdOrderByDueOnAsc(
        UUID institutionId, UUID projectId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select milestone from ResearchMilestone milestone where milestone.id = :id and milestone.institutionId = :institutionId")
    Optional<ResearchMilestone> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
