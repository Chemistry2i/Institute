package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.LeaveRequestStatus;
import com.server.TIMS.identity.domain.StaffLeaveRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StaffLeaveRequestRepository extends JpaRepository<StaffLeaveRequest, UUID> {
    List<StaffLeaveRequest> findAllByInstitutionIdAndAccountIdOrderByRequestedAtDesc(UUID institutionId, UUID accountId);
    List<StaffLeaveRequest> findAllByInstitutionIdAndStatusOrderByRequestedAtAsc(
        UUID institutionId, LeaveRequestStatus status);
    @Query("""
        select request from StaffLeaveRequest request
        where request.institutionId = :institutionId
          and request.accountId = :accountId
          and request.status = :status
        """)
    List<StaffLeaveRequest> findByStaffAndStatus(@Param("institutionId") UUID institutionId,
        @Param("accountId") UUID accountId, @Param("status") LeaveRequestStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from StaffLeaveRequest request where request.id = :id and request.institutionId = :institutionId")
    Optional<StaffLeaveRequest> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
