package com.server.TIMS.governance.repository;

import com.server.TIMS.governance.domain.ApprovalWorkflowStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ApprovalWorkflowStepRepository extends JpaRepository<ApprovalWorkflowStep, UUID> {
    List<ApprovalWorkflowStep> findAllByInstitutionIdAndWorkflowIdOrderByStepOrderAsc(UUID institutionId, UUID workflowId);
    List<ApprovalWorkflowStep> findAllByInstitutionId(UUID institutionId);
    List<ApprovalWorkflowStep> findAllByInstitutionIdAndWorkflowIdAndWorkflowVersionOrderByStepOrderAsc(
        UUID institutionId, UUID workflowId, int workflowVersion);
}
