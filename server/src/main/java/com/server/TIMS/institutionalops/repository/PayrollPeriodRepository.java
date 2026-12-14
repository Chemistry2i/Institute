package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.PayrollPeriod;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PayrollPeriodRepository extends JpaRepository<PayrollPeriod, UUID> {
    List<PayrollPeriod> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<PayrollPeriod> findByInstitutionIdAndStatusOrderByCreatedAtDesc(UUID institutionId, String status);
    Optional<PayrollPeriod> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
