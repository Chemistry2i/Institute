package com.server.TIMS.operations.repository;

import com.server.TIMS.operations.domain.BackgroundJobExecution;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import java.time.Instant;

public interface BackgroundJobExecutionRepository extends JpaRepository<BackgroundJobExecution, UUID> {
    List<BackgroundJobExecution> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select job from BackgroundJobExecution job where job.id = :id and job.institutionId = :institutionId")
    Optional<BackgroundJobExecution> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);

    long countByInstitutionIdAndStatus(UUID institutionId,
        com.server.TIMS.operations.domain.BackgroundJobStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select job from BackgroundJobExecution job
        where job.institutionId = :institutionId
          and job.status = com.server.TIMS.operations.domain.BackgroundJobStatus.QUEUED
          and (job.nextRetryAt is null or job.nextRetryAt <= :now)
        order by job.createdAt asc
        """)
    List<BackgroundJobExecution> claimDue(
        @Param("institutionId") UUID institutionId,
        @Param("now") Instant now, Pageable pageable);
}
