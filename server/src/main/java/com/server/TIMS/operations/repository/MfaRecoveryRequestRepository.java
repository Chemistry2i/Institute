package com.server.TIMS.operations.repository;

import com.server.TIMS.operations.domain.MfaRecoveryRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MfaRecoveryRequestRepository extends JpaRepository<MfaRecoveryRequest, UUID> {
    List<MfaRecoveryRequest> findTop100ByInstitutionIdOrderByRequestedAtDesc(UUID institutionId);
    boolean existsByInstitutionIdAndTargetAccountIdAndStatus(UUID institutionId, UUID targetAccountId, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from MfaRecoveryRequest request where request.id = :id and request.institutionId = :institutionId")
    Optional<MfaRecoveryRequest> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
