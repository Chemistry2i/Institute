package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.IntegrationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationLogRepository extends JpaRepository<IntegrationLog, UUID> {
    List<IntegrationLog> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    Optional<IntegrationLog> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
