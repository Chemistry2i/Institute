package com.server.TIMS.identity.repository;

import com.server.TIMS.identity.domain.RoleAssignmentApprovalRequest;
import com.server.TIMS.identity.domain.RoleAssignmentApprovalStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleAssignmentApprovalRequestRepository
    extends JpaRepository<RoleAssignmentApprovalRequest, UUID> {
    List<RoleAssignmentApprovalRequest> findTop100ByInstitutionIdAndStatusOrderByRequestedAtAsc(
        UUID institutionId, RoleAssignmentApprovalStatus status);
    List<RoleAssignmentApprovalRequest> findTop100ByInstitutionIdOrderByRequestedAtDesc(
        UUID institutionId);
    List<RoleAssignmentApprovalRequest> findTop100ByInstitutionIdAndStatusOrderByRequestedAtDesc(
        UUID institutionId, RoleAssignmentApprovalStatus status);
    List<RoleAssignmentApprovalRequest> findTop100ByInstitutionIdAndAccountIdOrderByRequestedAtDesc(
        UUID institutionId, UUID accountId);
    boolean existsByInstitutionIdAndAccountIdAndStatus(
        UUID institutionId, UUID accountId, RoleAssignmentApprovalStatus status);
    boolean existsByInstitutionIdAndStatusAndRequestedRoleNamesContaining(
        UUID institutionId, RoleAssignmentApprovalStatus status, String roleName);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        select request from RoleAssignmentApprovalRequest request
        where request.id = :id and request.institutionId = :institutionId
        """)
    Optional<RoleAssignmentApprovalRequest> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
