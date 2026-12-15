package com.server.TIMS.examinations.repository;

import com.server.TIMS.examinations.domain.InvigilationClaim;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvigilationClaimRepository extends JpaRepository<InvigilationClaim, UUID> {
    Optional<InvigilationClaim> findByIdAndInstitutionId(UUID id, UUID institutionId);
    List<InvigilationClaim> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<InvigilationClaim> findAllByInstitutionIdAndInvigilationAssignmentIdOrderByCreatedAtDesc(
            UUID institutionId, UUID invigilationAssignmentId);
    List<InvigilationClaim> findAllByInstitutionIdAndStatusOrderByCreatedAtDesc(UUID institutionId, String status);
    boolean existsByInstitutionIdAndClaimReference(UUID institutionId, String claimReference);
}
