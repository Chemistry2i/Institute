package com.server.TIMS.operations.api;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.operations.application.RetentionDataLifecycle;
import com.server.TIMS.operations.domain.RetentionApprovalRequest;
import com.server.TIMS.operations.domain.RetentionPolicy;
import com.server.TIMS.operations.repository.RetentionApprovalRequestRepository;
import com.server.TIMS.operations.repository.RetentionPolicyRepository;
import com.server.TIMS.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/administration/retention")
@PreAuthorize("hasAuthority('administration:manage')")
public class RetentionOperationsController {
    private final RetentionPolicyRepository policies;
    private final RetentionApprovalRequestRepository approvals;
    private final AuditEventRepository auditEvents;
    private final RetentionDataLifecycle dataLifecycle;
    private final UserAccountRepository users;
    private final AuditService audit;

    public RetentionOperationsController(RetentionPolicyRepository policies,
        RetentionApprovalRequestRepository approvals, AuditEventRepository auditEvents,
        UserAccountRepository users, AuditService audit, RetentionDataLifecycle dataLifecycle) {
        this.policies = policies;
        this.approvals = approvals;
        this.auditEvents = auditEvents;
        this.dataLifecycle = dataLifecycle;
        this.users = users;
        this.audit = audit;
    }

    @GetMapping("/policies")
    public List<PolicyResponse> listPolicies() {
        return policies.findAllByInstitutionIdOrderByCreatedAtDesc(TenantContext.requireInstitutionId())
            .stream().map(RetentionOperationsController::toPolicyResponse).toList();
    }

    @PostMapping("/policies")
    @Transactional
    public PolicyResponse createPolicy(@Valid @RequestBody PolicyRequest request, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String resourceType = dataLifecycle.requireSupportedResourceType(request.resourceType());
        if (policies.existsByInstitutionIdAndResourceType(institutionId, resourceType)) {
            throw new IllegalArgumentException("A retention policy for this resource already exists for this institution");
        }
        UUID actorId = actorId(authentication, institutionId);
        RetentionPolicy policy = new RetentionPolicy(request.retentionDays(), request.enabled(),
            request.reason().trim(), actorId, resourceType);
        policy.assignInstitutionId(institutionId);
        policies.save(policy);
        audit.record(actorId, "CREATE_RETENTION_POLICY", "RETENTION_POLICY", policy.getId().toString(),
            policy.getResourceType() + " retention set to " + policy.getRetentionDays()
                + " day(s); enabled=" + policy.isEnabled());
        return toPolicyResponse(policy);
    }

    @PutMapping("/policies/{policyId}")
    @Transactional
    public PolicyResponse updatePolicy(@PathVariable UUID policyId, @Valid @RequestBody PolicyRequest request,
                                      Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        RetentionPolicy policy = policies.findByIdAndInstitutionIdForUpdate(policyId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Retention policy not found"));
        UUID actorId = actorId(authentication, institutionId);
        policy.update(request.retentionDays(), request.enabled(), request.reason().trim(), actorId);
        audit.record(actorId, "UPDATE_RETENTION_POLICY", "RETENTION_POLICY", policyId.toString(),
            policy.getResourceType() + " retention set to " + policy.getRetentionDays()
                + " day(s); enabled=" + policy.isEnabled());
        return toPolicyResponse(policy);
    }

    @GetMapping("/policies/{policyId}/preview")
    public RetentionPreview preview(@PathVariable UUID policyId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        RetentionPolicy policy = policies.findByIdAndInstitutionId(policyId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Retention policy not found"));
        Instant generatedAt = Instant.now();
        Instant cutoffAt = generatedAt.minus(policy.getRetentionDays(), ChronoUnit.DAYS);
        long candidateCount = dataLifecycle.countCandidates(policy.getResourceType(), institutionId, cutoffAt, auditEvents);
        return new RetentionPreview(policy.getResourceType(), policy.getRetentionDays(), generatedAt, cutoffAt,
            candidateCount, false, "Preview only. Execution requires an independent approval; approved requests are deleted by the retention scheduler.");
    }

    @PostMapping("/policies/{policyId}/approval-requests")
    @Transactional
    public RetentionApprovalResponse requestApproval(@PathVariable UUID policyId,
        @Valid @RequestBody ApprovalRequest request, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        RetentionPolicy policy = policies.findByIdAndInstitutionIdForUpdate(policyId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Retention policy not found"));
        if (!policy.isEnabled()) throw new IllegalArgumentException("Enable the policy before requesting approval");
        if (approvals.existsByInstitutionIdAndPolicyIdAndStatus(institutionId, policyId, "PENDING")) {
            throw new IllegalArgumentException("A retention approval request is already pending for this policy");
        }
        UUID actorId = actorId(authentication, institutionId);
        Instant cutoffAt = Instant.now().minus(policy.getRetentionDays(), ChronoUnit.DAYS);
        long candidateCount = dataLifecycle.countCandidates(policy.getResourceType(), institutionId, cutoffAt, auditEvents);
        RetentionApprovalRequest approval = new RetentionApprovalRequest(policyId, policy.getResourceType(),
            policy.getRetentionDays(),
            cutoffAt, candidateCount, actorId, request.reason().trim());
        approval.assignInstitutionId(institutionId);
        approvals.save(approval);
        audit.record(actorId, "REQUEST_RETENTION_APPROVAL", "RETENTION_APPROVAL", approval.getId().toString(),
            "Dry-run identified " + candidateCount + " " + policy.getResourceType()
                + " record(s) before " + cutoffAt
                + ". No records are deleted until independently approved; approved requests run asynchronously. Request note: "
                + request.reason().trim());
        return toApprovalResponse(approval);
    }

    @GetMapping("/approval-requests")
    public List<RetentionApprovalResponse> listApprovalRequests() {
        return approvals.findTop100ByInstitutionIdOrderByRequestedAtDesc(TenantContext.requireInstitutionId())
            .stream().map(RetentionOperationsController::toApprovalResponse).toList();
    }

    @PostMapping("/approval-requests/{requestId}/decision")
    @Transactional
    public RetentionApprovalResponse decide(@PathVariable UUID requestId,
        @Valid @RequestBody ApprovalDecision request, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        RetentionApprovalRequest approval = approvals.findByIdAndInstitutionIdForUpdate(requestId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Retention approval request not found"));
        UUID actorId = actorId(authentication, institutionId);
        approval.decide(request.approved(), actorId, request.reason().trim());
        audit.record(actorId, request.approved() ? "APPROVE_RETENTION_POLICY" : "REJECT_RETENTION_POLICY",
            "RETENTION_APPROVAL", requestId.toString(),
            approval.getResourceTypeSnapshot() + " retention request decided. " + approval.getCandidateCount()
                + " candidate(s) at " + approval.getCutoffAt()
                + (request.approved() ? "; approved for asynchronous deletion." : "; no records were deleted.")
                + " Reason: "
                + request.reason().trim());
        return toApprovalResponse(approval);
    }

    private UUID actorId(Authentication authentication, UUID institutionId) {
        return users.findByEmailIgnoreCaseAndInstitutionId(authentication.getName(), institutionId)
            .map(UserAccount::getId)
            .orElseThrow(() -> new IllegalArgumentException("Authenticated account not found"));
    }

    private static PolicyResponse toPolicyResponse(RetentionPolicy policy) {
        return new PolicyResponse(policy.getId(), policy.getResourceType(), policy.getRetentionDays(),
            policy.isEnabled(), policy.getReason(), policy.getCreatedBy(), policy.getUpdatedBy(),
            policy.getCreatedAt(), policy.getUpdatedAt());
    }

    private static RetentionApprovalResponse toApprovalResponse(RetentionApprovalRequest approval) {
        return new RetentionApprovalResponse(approval.getId(), approval.getPolicyId(),
            approval.getResourceTypeSnapshot(), approval.getRetentionDaysSnapshot(),
            approval.getCutoffAt(), approval.getCandidateCount(),
            approval.getRequestReason(),
            approval.getRequestedBy(), approval.getRequestedAt(), approval.getStatus(),
            approval.getDecidedBy(), approval.getDecidedAt(), approval.getDecisionReason(),
            approval.getExecutedAt(), approval.getDeletedCount());
    }

    public record PolicyRequest(@Min(1) @Max(36500) int retentionDays, boolean enabled,
                                @Pattern(regexp = "AUDIT_EVENTS|JOB_APPLICANT_PII|NOTIFICATION_DELIVERIES|INTEGRATION_LOGS") String resourceType,
                                @NotBlank @Size(max = 500) String reason) { }
    public record ApprovalRequest(@NotBlank @Size(max = 500) String reason) { }
    public record ApprovalDecision(@NotNull Boolean approved, @NotBlank @Size(max = 500) String reason) { }
    public record PolicyResponse(UUID id, String resourceType, int retentionDays, boolean enabled,
                                 String reason, UUID createdBy, UUID updatedBy,
                                 Instant createdAt, Instant updatedAt) { }
    public record RetentionPreview(String resourceType, int retentionDays, Instant generatedAt,
                                   Instant cutoffAt, long candidateCount, boolean deletionExecuted,
                                   String disclosure) { }
    public record RetentionApprovalResponse(UUID id, UUID policyId, String resourceTypeSnapshot,
        int retentionDaysSnapshot,
        Instant cutoffAt, long candidateCount, String requestReason, UUID requestedBy, Instant requestedAt, String status,
        UUID decidedBy, Instant decidedAt, String decisionReason, Instant executedAt, long deletedCount) { }
}
