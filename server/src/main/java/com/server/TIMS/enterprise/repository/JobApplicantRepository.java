package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.JobApplicant;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobApplicantRepository extends JpaRepository<JobApplicant, UUID> {
    List<JobApplicant> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<JobApplicant> findByInstitutionIdAndJobPostingIdOrderByCreatedAtDesc(UUID institutionId, UUID jobPostingId);
    Optional<JobApplicant> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
