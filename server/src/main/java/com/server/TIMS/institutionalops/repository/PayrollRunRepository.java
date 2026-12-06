package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.PayrollRun;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PayrollRunRepository extends JpaRepository<PayrollRun, UUID> {
    List<PayrollRun> findByInstitutionIdOrderByPayDateDesc(UUID institutionId);
    Optional<PayrollRun> findByIdAndInstitutionId(UUID id, UUID institutionId);
    boolean existsByInstitutionIdAndPeriodLabel(UUID institutionId, String periodLabel);
    boolean existsByInstitutionIdAndSettlementIdempotencyKey(UUID institutionId, String settlementIdempotencyKey);
}
