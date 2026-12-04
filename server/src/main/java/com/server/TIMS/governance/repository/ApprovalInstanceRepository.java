package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.ApprovalInstance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApprovalInstanceRepository extends JpaRepository<ApprovalInstance, UUID> {
    List<ApprovalInstance> findAllByInstitutionIdOrderByUpdatedAtDesc(UUID institutionId);
    Optional<ApprovalInstance> findByIdAndInstitutionId(UUID id, UUID institutionId);
    Optional<ApprovalInstance> findFirstByInstitutionIdAndEntityTypeAndEntityIdOrderByUpdatedAtDesc(
        UUID institutionId, String entityType, String entityId);
}
