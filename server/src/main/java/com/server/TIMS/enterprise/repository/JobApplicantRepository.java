package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.JobApplicant;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobApplicantRepository extends JpaRepository<JobApplicant, UUID> {
    List<JobApplicant> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<JobApplicant> findByInstitutionIdAndJobPostingIdOrderByCreatedAtDesc(UUID institutionId, UUID jobPostingId);
    Optional<JobApplicant> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select applicant from JobApplicant applicant where applicant.id = :id and applicant.institutionId = :institutionId")
    Optional<JobApplicant> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
