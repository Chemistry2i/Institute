package com.server.TIMS.admissions.applicant.repository;

import com.server.TIMS.admissions.applicant.domain.ApplicantPortalSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApplicantPortalSessionRepository extends JpaRepository<ApplicantPortalSession, UUID> {
    Optional<ApplicantPortalSession> findByInstitutionIdAndTokenHash(UUID institutionId, String tokenHash);
    List<ApplicantPortalSession> findAllByInstitutionIdAndAccountIdAndRevokedAtIsNull(
        UUID institutionId, UUID accountId);
}
