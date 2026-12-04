package com.server.TIMS.operations.repository;

import com.server.TIMS.operations.domain.RetentionApprovalRequest;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface RetentionApprovalRequestRepository extends JpaRepository<RetentionApprovalRequest, UUID> {
    List<RetentionApprovalRequest> findTop100ByInstitutionIdOrderByRequestedAtDesc(UUID institutionId);
    boolean existsByInstitutionIdAndPolicyIdAndStatus(UUID institutionId, UUID policyId, String status);
    List<RetentionApprovalRequest> findTop100ByStatusOrderByRequestedAtAsc(String status);
    java.util.Optional<RetentionApprovalRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select request from RetentionApprovalRequest request where request.id = :id and request.institutionId = :institutionId")
    java.util.Optional<RetentionApprovalRequest> findByIdAndInstitutionIdForUpdate(
        @Param("id") UUID id, @Param("institutionId") UUID institutionId);
}
