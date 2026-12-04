package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.StaffLeaveBalance;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffLeaveBalanceRepository extends JpaRepository<StaffLeaveBalance, UUID> {
    List<StaffLeaveBalance> findAllByInstitutionIdAndAccountIdOrderByLeaveYearDesc(UUID institutionId, UUID accountId);
    Optional<StaffLeaveBalance> findByInstitutionIdAndAccountIdAndLeaveYear(
        UUID institutionId, UUID accountId, int leaveYear);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select balance from StaffLeaveBalance balance
        where balance.institutionId = :institutionId
          and balance.accountId = :accountId
          and balance.leaveYear = :leaveYear
        """)
    Optional<StaffLeaveBalance> findByInstitutionIdAndAccountIdAndLeaveYearForUpdate(
        @Param("institutionId") UUID institutionId, @Param("accountId") UUID accountId,
        @Param("leaveYear") int leaveYear);
}
