package com.server.TIMS.examinations.repository;

import com.server.TIMS.examinations.domain.ExternalExaminerGrant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExternalExaminerGrantRepository extends JpaRepository<ExternalExaminerGrant, UUID> {
    List<ExternalExaminerGrant> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<ExternalExaminerGrant> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<ExternalExaminerGrant> findByIdAndTokenHashAndRevokedAtIsNullAndExpiresAtAfter(
        UUID id, String tokenHash, Instant now);
}
