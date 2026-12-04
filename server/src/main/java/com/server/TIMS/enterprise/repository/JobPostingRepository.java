package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.JobPosting;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JobPostingRepository extends JpaRepository<JobPosting, UUID> {
    List<JobPosting> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<JobPosting> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByIdAndInstitutionId(UUID id, UUID institutionId);
}
