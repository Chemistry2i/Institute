package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.MfaRecoveryCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MfaRecoveryCodeRepository extends JpaRepository<MfaRecoveryCode, UUID> {
    Optional<MfaRecoveryCode> findByInstitutionIdAndUserIdAndCodeHashAndUsedAtIsNull(
        UUID institutionId, UUID userId, String codeHash);
    void deleteAllByInstitutionIdAndUserId(UUID institutionId, UUID userId);
}
