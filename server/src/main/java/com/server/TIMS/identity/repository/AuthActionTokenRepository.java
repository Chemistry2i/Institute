package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.AuthActionPurpose;
import com.server.TIMS.identity.domain.AuthActionToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AuthActionTokenRepository extends JpaRepository<AuthActionToken, UUID> {
    Optional<AuthActionToken> findByTokenHashAndPurpose(String tokenHash, AuthActionPurpose purpose);
    void deleteByUser_IdAndPurposeAndConsumedAtIsNull(UUID userId, AuthActionPurpose purpose);
}
