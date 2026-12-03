package com.server.TIMS.quality.repository;

import com.server.TIMS.quality.domain.QualityProgrammeReview;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QualityProgrammeReviewRepository extends JpaRepository<QualityProgrammeReview, UUID> {
    List<QualityProgrammeReview> findAllByInstitutionIdOrderByDueOnAsc(UUID institutionId);
    Optional<QualityProgrammeReview> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndProgrammeIdAndAcademicYear(
        UUID institutionId, UUID programmeId, String academicYear);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select review from QualityProgrammeReview review where review.id = :id and review.institutionId = :institutionId")
    Optional<QualityProgrammeReview> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
