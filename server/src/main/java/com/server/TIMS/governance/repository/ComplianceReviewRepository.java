package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.ComplianceReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ComplianceReviewRepository extends JpaRepository<ComplianceReview, UUID> {
    List<ComplianceReview> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<ComplianceReview> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
