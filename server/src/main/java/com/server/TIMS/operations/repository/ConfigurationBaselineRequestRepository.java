package com.server.TIMS.operations.repository;

import com.server.TIMS.operations.domain.ConfigurationBaselineRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConfigurationBaselineRequestRepository extends JpaRepository<ConfigurationBaselineRequest, UUID> {
    List<ConfigurationBaselineRequest> findTop100ByInstitutionIdOrderByRequestedAtDesc(UUID institutionId);
    Optional<ConfigurationBaselineRequest> findTopByInstitutionIdAndStatusOrderByApprovedAtDesc(
        UUID institutionId, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from ConfigurationBaselineRequest request where request.id = :id and request.institutionId = :institutionId")
    Optional<ConfigurationBaselineRequest> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
