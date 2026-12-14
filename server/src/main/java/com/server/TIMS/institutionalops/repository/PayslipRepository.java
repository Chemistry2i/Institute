package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.Payslip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PayslipRepository extends JpaRepository<Payslip, UUID> {
    List<Payslip> findByInstitutionIdOrderByCreatedAtDesc(UUID institutionId);
    List<Payslip> findByInstitutionIdAndPayrollPeriodIdOrderByCreatedAtDesc(
        UUID institutionId, UUID payrollPeriodId);
    List<Payslip> findByInstitutionIdAndStaffAccountIdOrderByCreatedAtDesc(
        UUID institutionId, UUID staffAccountId);
    Optional<Payslip> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
