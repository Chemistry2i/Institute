package com.server.TIMS.finance.repository;

import com.server.TIMS.finance.domain.FxSettlement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FxSettlementRepository extends JpaRepository<FxSettlement, UUID> {
    Optional<FxSettlement> findByInstitutionIdAndIdempotencyKey(UUID institutionId, String idempotencyKey);
    List<FxSettlement> findAllByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
}
