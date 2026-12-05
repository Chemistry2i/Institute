package com.server.TIMS.operations.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.operations.domain.RetentionApprovalRequest;
import com.server.TIMS.operations.repository.RetentionApprovalRequestRepository;
import com.server.TIMS.operations.repository.RetentionPolicyRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
public class RetentionExecutionAutomation {
    private final RetentionApprovalRequestRepository approvals;
    private final RetentionPolicyRepository policies;
    private final AuditEventRepository auditEvents;
    private final RetentionDataLifecycle dataLifecycle;
    private final AuditService audit;

    public RetentionExecutionAutomation(RetentionApprovalRequestRepository approvals,
        RetentionPolicyRepository policies, AuditEventRepository auditEvents,
        RetentionDataLifecycle dataLifecycle, AuditService audit) {
        this.approvals = approvals;
        this.policies = policies;
        this.auditEvents = auditEvents;
        this.dataLifecycle = dataLifecycle;
        this.audit = audit;
    }

    @Scheduled(fixedDelayString = "${app.retention.execution-poll-interval-ms:60000}")
    @Transactional
    public void executeApprovedAuditRetention() {
        for (RetentionApprovalRequest candidate : approvals.findTop100ByStatusOrderByRequestedAtAsc("APPROVED")) {
            RetentionApprovalRequest request = approvals.findByIdAndInstitutionIdForUpdate(
                candidate.getId(), candidate.getInstitutionId()).orElse(null);
            if (request == null || request.getExecutedAt() != null || !"APPROVED".equals(request.getStatus())) continue;
            var policy = policies.findByIdAndInstitutionId(request.getPolicyId(), request.getInstitutionId())
                .orElse(null);
            if (policy == null || !policy.isEnabled()) continue;
            long affected = dataLifecycle.execute(request.getResourceTypeSnapshot(),
                request.getInstitutionId(), request.getCutoffAt(), auditEvents);
            request.markExecuted(affected);
            audit.recordForInstitution(request.getInstitutionId(), request.getDecidedBy(),
                "RETENTION_EXECUTED", "RETENTION_APPROVAL", request.getId().toString(),
                "Approved " + request.getResourceTypeSnapshot() + " retention executed at "
                    + Instant.now() + "; affected " + affected + " record(s).");
        }
    }
}
