package com.server.TIMS.quality.repository;

import com.server.TIMS.quality.domain.QualityReviewEvidence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface QualityReviewEvidenceRepository extends JpaRepository<QualityReviewEvidence, UUID> {
    List<QualityReviewEvidence> findAllByInstitutionIdAndReviewIdOrderByCreatedAtDesc(
        UUID institutionId, UUID reviewId);
    long countByInstitutionIdAndReviewId(UUID institutionId, UUID reviewId);
}
