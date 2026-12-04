package com.server.TIMS.institutionalops.repository;

import com.server.TIMS.institutionalops.domain.PayrollItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface PayrollItemRepository extends JpaRepository<PayrollItem, UUID> {
    List<PayrollItem> findByInstitutionIdAndPayrollRunIdOrderByStaffNameAsc(UUID institutionId, UUID payrollRunId);
    List<PayrollItem> findByInstitutionIdAndStaffAccountIdOrderByCreatedAtDesc(UUID institutionId, UUID staffAccountId);
}
