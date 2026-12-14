package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.PayrollApproval;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PayrollApprovalRepository extends JpaRepository<PayrollApproval, UUID> {
    List<PayrollApproval> findByInstitutionIdAndPayrollPeriodIdOrderByDecidedAtDesc(
        UUID institutionId, UUID payrollPeriodId);
    Optional<PayrollApproval> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
