package com.server.TIMS.quality.repository;

import com.server.TIMS.quality.domain.QualityAssuranceFinding;
import com.server.TIMS.quality.domain.FindingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface QualityAssuranceFindingRepository extends JpaRepository<QualityAssuranceFinding, UUID> {
    List<QualityAssuranceFinding> findAllByInstitutionIdAndReviewIdOrderByCreatedAtDesc(UUID institutionId, UUID reviewId);
    List<QualityAssuranceFinding> findAllByInstitutionIdAndStatus(UUID institutionId, FindingStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from QualityAssuranceFinding f where f.id = :id and f.institutionId = :institutionId")
    Optional<QualityAssuranceFinding> findByIdAndInstitutionIdForUpdate(@Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
