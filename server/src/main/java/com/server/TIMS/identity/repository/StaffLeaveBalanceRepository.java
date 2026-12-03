package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffLeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffLeaveBalanceRepository extends JpaRepository<StaffLeaveBalance, UUID> {
    List<StaffLeaveBalance> findAllByInstitutionIdAndAccountIdOrderByLeaveYearDesc(UUID institutionId, UUID accountId);
    Optional<StaffLeaveBalance> findByInstitutionIdAndAccountIdAndLeaveYear(
        UUID institutionId, UUID accountId, int leaveYear);
}
