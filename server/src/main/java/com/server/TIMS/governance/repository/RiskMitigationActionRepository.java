package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.RiskMitigationAction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RiskMitigationActionRepository extends JpaRepository<RiskMitigationAction, UUID> {
    List<RiskMitigationAction> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<RiskMitigationAction> findAllByInstitutionIdAndRiskRegisterId(UUID institutionId, UUID riskRegisterId);
    Optional<RiskMitigationAction> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
