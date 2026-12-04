package com.server.TIMS.operations.repository;

import com.server.TIMS.operations.domain.RetentionApprovalRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RetentionApprovalRequestRepository extends JpaRepository<RetentionApprovalRequest, UUID> {
    List<RetentionApprovalRequest> findTop100ByInstitutionIdOrderByRequestedAtDesc(UUID institutionId);
    boolean existsByInstitutionIdAndPolicyIdAndStatus(UUID institutionId, UUID policyId, String status);
    java.util.Optional<RetentionApprovalRequest> findByIdAndInstitutionId(UUID id, UUID institutionId);
}
