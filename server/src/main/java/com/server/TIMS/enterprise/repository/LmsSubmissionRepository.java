package com.server.TIMS.enterprise.repository;

import com.server.TIMS.enterprise.domain.LmsSubmission;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LmsSubmissionRepository extends JpaRepository<LmsSubmission, UUID> {
    List<LmsSubmission> findByInstitutionIdOrderBySubmittedAtDesc(UUID institutionId);
    Optional<LmsSubmission> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
