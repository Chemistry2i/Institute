package com.server.TIMS.quality.repository;

import com.server.TIMS.quality.domain.QualityAssuranceReview;
import com.server.TIMS.quality.domain.ReviewStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QualityAssuranceReviewRepository extends JpaRepository<QualityAssuranceReview, UUID> {
    List<QualityAssuranceReview> findAllByInstitutionIdOrderByScheduledOnDesc(UUID institutionId);
    List<QualityAssuranceReview> findAllByInstitutionIdAndAcademicUnitId(UUID institutionId, UUID academicUnitId);
    List<QualityAssuranceReview> findAllByInstitutionIdAndProgrammeId(UUID institutionId, UUID programmeId);
    List<QualityAssuranceReview> findAllByInstitutionIdAndStatus(UUID institutionId, ReviewStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from QualityAssuranceReview r where r.id = :id and r.institutionId = :institutionId")
    Optional<QualityAssuranceReview> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
