package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.UserSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {
    Optional<UserSession> findByIdAndInstitutionIdAndAccountId(UUID id, UUID institutionId, UUID accountId);
    boolean existsByIdAndInstitutionIdAndAccountIdAndRevokedAtIsNullAndExpiresAtAfter(
        UUID id, UUID institutionId, UUID accountId, Instant now);

    List<UserSession> findTop50ByInstitutionIdAndAccountIdOrderByIssuedAtDesc(
        UUID institutionId, UUID accountId);
    List<UserSession> findAllByInstitutionIdAndAccountIdAndRevokedAtIsNullAndExpiresAtAfter(
        UUID institutionId, UUID accountId, Instant now);

    long countByInstitutionIdAndAccountIdAndRevokedAtIsNullAndExpiresAtAfter(
        UUID institutionId, UUID accountId, Instant now);
}
