package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.ApprovalAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApprovalAttachmentRepository extends JpaRepository<ApprovalAttachment, UUID> {
    List<ApprovalAttachment> findAllByInstitutionIdAndInstanceIdOrderByUploadedAtAsc(
        UUID institutionId, UUID instanceId);
    Optional<ApprovalAttachment> findByIdAndInstitutionIdAndInstanceId(
        UUID id, UUID institutionId, UUID instanceId);
}
