package com.server.TIMS.admissions.repository;

import com.server.TIMS.admissions.domain.HigherDegreesReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface HigherDegreesReviewRepository extends JpaRepository<HigherDegreesReview, UUID> {
    List<HigherDegreesReview> findByInstitutionIdAndApplicationId(UUID institutionId, UUID applicationId);
}
