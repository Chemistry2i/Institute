package com.server.TIMS.governance.application;

import com.server.TIMS.academic.domain.AcademicUnit;
import com.server.TIMS.academic.repository.AcademicUnitRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.governance.api.GovernanceDtos;
import com.server.TIMS.governance.domain.ApprovalAction;
import com.server.TIMS.governance.domain.ApprovalInstance;
import com.server.TIMS.governance.domain.ApprovalWorkflow;
import com.server.TIMS.governance.domain.ApprovalWorkflowStep;
import com.server.TIMS.governance.repository.ApprovalActionRepository;
import com.server.TIMS.governance.repository.ApprovalInstanceRepository;
import com.server.TIMS.governance.repository.ApprovalWorkflowRepository;
import com.server.TIMS.governance.repository.ApprovalWorkflowStepRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ApprovalEngineService {
    private final ApprovalWorkflowRepository workflows;
    private final ApprovalWorkflowStepRepository steps;
    private final ApprovalInstanceRepository instances;
    private final ApprovalActionRepository actions;
    private final AcademicUnitRepository academicUnits;
    private final UserAccountRepository users;
    private final OrganisationalScopeService scopeService;
    private final AuditService audit;

    public ApprovalEngineService(
            ApprovalWorkflowRepository workflows,
            ApprovalWorkflowStepRepository steps,
            ApprovalInstanceRepository instances,
            ApprovalActionRepository actions,
            AcademicUnitRepository academicUnits,
            UserAccountRepository users,
            OrganisationalScopeService scopeService,
            AuditService audit) {
        this.workflows = workflows;
        this.steps = steps;
        this.instances = instances;
        this.actions = actions;
        this.academicUnits = academicUnits;
        this.users = users;
        this.scopeService = scopeService;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.ApprovalWorkflowResponse> listWorkflows() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return workflows.findAllByInstitutionIdOrderByNameAsc(institutionId).stream()
            .map(workflow -> toWorkflowResponse(workflow, institutionId))
            .toList();
    }

    @Transactional
    public GovernanceDtos.ApprovalWorkflowResponse createWorkflow(GovernanceDtos.ApprovalWorkflowRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String code = request.code().trim().toUpperCase();
        if (workflows.findByInstitutionIdAndCodeIgnoreCase(institutionId, code).isPresent()) {
            throw new IllegalArgumentException("Approval workflow code already exists: " + code);
        }
        ApprovalWorkflow workflow = new ApprovalWorkflow(
            code, request.name().trim(), request.moduleKey().trim().toUpperCase(),
            request.scopeLevel().trim().toUpperCase(), request.sequential());
        workflow.assignInstitutionId(institutionId);
        ApprovalWorkflow saved = workflows.save(workflow);

        int order = 1;
        for (GovernanceDtos.ApprovalStepRequest stepReq : request.steps()) {
            ApprovalWorkflowStep step = new ApprovalWorkflowStep(
                saved.getId(),
                stepReq.stepOrder() > 0 ? stepReq.stepOrder() : order,
                stepReq.stepName().trim(),
                stepReq.approverRole().trim().toUpperCase(),
                stepReq.requiredPermission(),
                stepReq.allowReturn(),
                stepReq.allowDelegate(),
                stepReq.slaHours());
            step.assignInstitutionId(institutionId);
            steps.save(step);
            order++;
        }
        audit.record(scopeService.currentScope().accountId(), "CREATE_APPROVAL_WORKFLOW",
            "APPROVAL_WORKFLOW", saved.getId().toString(), "Created approval workflow " + code);
        return toWorkflowResponse(saved, institutionId);
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.ApprovalInstanceResponse> listInstances(String status) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        Set<UUID> allowedUnits = scopeService.accessibleUnitIdSet();
        Map<UUID, AcademicUnit> unitMap = academicUnits.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId)
            .stream().collect(Collectors.toMap(AcademicUnit::getId, u -> u));
        Map<UUID, ApprovalWorkflow> wfMap = workflows.findAllByInstitutionIdOrderByNameAsc(institutionId)
            .stream().collect(Collectors.toMap(ApprovalWorkflow::getId, w -> w));

        return instances.findAllByInstitutionIdOrderByUpdatedAtDesc(institutionId).stream()
            .filter(inst -> status == null || status.isBlank() || inst.getStatus().equalsIgnoreCase(status.trim()))
            .filter(inst -> scope.unrestricted()
                || inst.getAcademicUnitId() == null
                || allowedUnits.contains(inst.getAcademicUnitId())
                || inst.getRequestedBy().equals(scope.accountId()))
            .map(inst -> toInstanceResponse(inst, wfMap.get(inst.getWorkflowId()), unitMap, institutionId))
            .toList();
    }

    @Transactional
    public GovernanceDtos.ApprovalInstanceResponse submit(GovernanceDtos.ApprovalSubmitRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = scopeService.currentScope().accountId();
        ApprovalWorkflow workflow = workflows.findByInstitutionIdAndCodeIgnoreCase(
                institutionId, request.workflowCode().trim())
            .orElseThrow(() -> new IllegalArgumentException("Approval workflow not found: " + request.workflowCode()));
        if (!workflow.isActive()) {
            throw new IllegalArgumentException("Approval workflow is inactive");
        }
        ApprovalInstance instance = new ApprovalInstance(
            workflow.getId(),
            request.entityType().trim().toUpperCase(),
            request.entityId().trim(),
            request.academicUnitId(),
            request.title().trim(),
            request.summary(),
            actorId);
        instance.assignInstitutionId(institutionId);
        ApprovalInstance saved = instances.save(instance);

        ApprovalAction submitAction = new ApprovalAction(saved.getId(), 1, actorId, "SUBMIT", "Submitted for approval");
        submitAction.assignInstitutionId(institutionId);
        actions.save(submitAction);

        audit.record(actorId, "SUBMIT_APPROVAL", "APPROVAL_INSTANCE", saved.getId().toString(),
            "Submitted " + saved.getEntityType() + " (" + saved.getTitle() + ")");
        Map<UUID, AcademicUnit> unitMap = academicUnits.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId)
            .stream().collect(Collectors.toMap(AcademicUnit::getId, u -> u));
        return toInstanceResponse(saved, workflow, unitMap, institutionId);
    }

    @Transactional
    public GovernanceDtos.ApprovalInstanceResponse act(UUID instanceId, GovernanceDtos.ApprovalDecisionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        UUID actorId = scope.accountId();
        ApprovalInstance instance = instances.findByIdAndInstitutionId(instanceId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Approval instance not found"));
        scopeService.assertCanAccessUnit(instance.getAcademicUnitId());

        if (instance.getRequestedBy().equals(actorId)) {
            throw new AccessDeniedException("Segregation of duties prevents approving or rejecting your own request");
        }
        if (!"PENDING".equals(instance.getStatus()) && !"RETURNED".equals(instance.getStatus())) {
            throw new IllegalArgumentException("Approval instance is already finalized: " + instance.getStatus());
        }

        ApprovalWorkflow workflow = workflows.findByIdAndInstitutionId(instance.getWorkflowId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Workflow missing"));
        List<ApprovalWorkflowStep> wfSteps = steps
            .findAllByInstitutionIdAndWorkflowIdOrderByStepOrderAsc(institutionId, workflow.getId());

        String decision = request.decision().trim().toUpperCase();
        int currentStep = instance.getCurrentStepOrder();
        switch (decision) {
            case "APPROVE" -> {
                boolean hasNext = wfSteps.stream().anyMatch(s -> s.getStepOrder() > currentStep);
                if (hasNext) {
                    int nextOrder = wfSteps.stream()
                        .mapToInt(ApprovalWorkflowStep::getStepOrder)
                        .filter(o -> o > currentStep)
                        .min()
                        .orElse(currentStep + 1);
                    instance.advanceTo(nextOrder);
                } else {
                    instance.markStatus("APPROVED");
                }
            }
            case "REJECT" -> instance.markStatus("REJECTED");
            case "RETURN" -> {
                ApprovalWorkflowStep step = wfSteps.stream()
                    .filter(s -> s.getStepOrder() == currentStep).findFirst().orElse(null);
                if (step != null && !step.isAllowReturn()) {
                    throw new IllegalArgumentException("This step does not allow returning for correction");
                }
                instance.markStatus("RETURNED");
            }
            default -> throw new IllegalArgumentException("Unsupported decision: " + decision);
        }

        ApprovalAction action = new ApprovalAction(
            instance.getId(), currentStep, actorId, decision, request.comment().trim());
        action.assignInstitutionId(institutionId);
        actions.save(action);

        audit.record(actorId, "APPROVAL_" + decision, "APPROVAL_INSTANCE", instance.getId().toString(),
            decision + " at step " + currentStep + ": " + request.comment().trim());

        Map<UUID, AcademicUnit> unitMap = academicUnits.findAllByInstitutionIdOrderByTypeAscCodeAsc(institutionId)
            .stream().collect(Collectors.toMap(AcademicUnit::getId, u -> u));
        return toInstanceResponse(instance, workflow, unitMap, institutionId);
    }

    private GovernanceDtos.ApprovalWorkflowResponse toWorkflowResponse(ApprovalWorkflow workflow, UUID institutionId) {
        List<GovernanceDtos.ApprovalWorkflowStepResponse> stepResponses = steps
            .findAllByInstitutionIdAndWorkflowIdOrderByStepOrderAsc(institutionId, workflow.getId()).stream()
            .map(s -> new GovernanceDtos.ApprovalWorkflowStepResponse(
                s.getId(), s.getStepOrder(), s.getStepName(), s.getApproverRole(),
                s.getRequiredPermission(), s.isAllowReturn(), s.isAllowDelegate(), s.getSlaHours()))
            .toList();
        return new GovernanceDtos.ApprovalWorkflowResponse(
            workflow.getId(), workflow.getCode(), workflow.getName(), workflow.getModuleKey(),
            workflow.getScopeLevel(), workflow.isSequential(), workflow.isActive(), stepResponses);
    }

    private GovernanceDtos.ApprovalInstanceResponse toInstanceResponse(
            ApprovalInstance instance, ApprovalWorkflow workflow,
            Map<UUID, AcademicUnit> unitMap, UUID institutionId) {
        String stepName = workflow == null ? "Step " + instance.getCurrentStepOrder() : steps
            .findAllByInstitutionIdAndWorkflowIdOrderByStepOrderAsc(institutionId, workflow.getId()).stream()
            .filter(s -> s.getStepOrder() == instance.getCurrentStepOrder())
            .map(ApprovalWorkflowStep::getStepName)
            .findFirst()
            .orElse("Step " + instance.getCurrentStepOrder());
        List<GovernanceDtos.ApprovalActionResponse> actionRows = actions
            .findAllByInstitutionIdAndInstanceIdOrderByActedAtAsc(institutionId, instance.getId()).stream()
            .map(a -> new GovernanceDtos.ApprovalActionResponse(
                a.getId(), a.getStepOrder(), a.getActorUserId(), userName(institutionId, a.getActorUserId()),
                a.getDecision(), a.getComment(), a.getActedAt()))
            .toList();
        AcademicUnit unit = instance.getAcademicUnitId() == null ? null : unitMap.get(instance.getAcademicUnitId());
        return new GovernanceDtos.ApprovalInstanceResponse(
            instance.getId(), instance.getWorkflowId(),
            workflow != null ? workflow.getCode() : "",
            workflow != null ? workflow.getName() : "",
            instance.getEntityType(), instance.getEntityId(), instance.getAcademicUnitId(),
            unit != null ? unit.getName() : null,
            instance.getTitle(), instance.getSummary(), instance.getRequestedBy(),
            userName(institutionId, instance.getRequestedBy()),
            instance.getCurrentStepOrder(), stepName, instance.getStatus(),
            instance.getCreatedAt(), instance.getUpdatedAt(), actionRows);
    }

    @Transactional
    public void recordExternalApproval(
            String workflowCode, String workflowName, String moduleKey,
            String entityType, String entityId, UUID academicUnitId, String title,
            UUID requestedBy, UUID actorId, String decision, String comment) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ApprovalWorkflow workflow = workflows.findByInstitutionIdAndCodeIgnoreCase(institutionId, workflowCode)
            .orElseGet(() -> {
                ApprovalWorkflow created = new ApprovalWorkflow(
                    workflowCode, workflowName, moduleKey, "INSTITUTION", true);
                created.assignInstitutionId(institutionId);
                ApprovalWorkflow savedWf = workflows.save(created);
                ApprovalWorkflowStep step = new ApprovalWorkflowStep(
                    savedWf.getId(), 1, workflowName + " Review", "APPROVER", null, true, true, 48);
                step.assignInstitutionId(institutionId);
                steps.save(step);
                return savedWf;
            });

        ApprovalInstance instance = instances.findAllByInstitutionIdOrderByUpdatedAtDesc(institutionId).stream()
            .filter(i -> i.getEntityType().equalsIgnoreCase(entityType) && i.getEntityId().equals(entityId))
            .findFirst()
            .orElseGet(() -> {
                ApprovalInstance created = new ApprovalInstance(
                    workflow.getId(), entityType, entityId, academicUnitId, title, comment,
                    requestedBy != null ? requestedBy : actorId);
                created.assignInstitutionId(institutionId);
                return instances.save(created);
            });

        String normalizedDecision = decision.trim().toUpperCase();
        instance.markStatus(
            "APPROVE".equals(normalizedDecision) || "APPROVED".equals(normalizedDecision)
                ? "APPROVED"
                : "RETURN".equals(normalizedDecision) || "RETURNED".equals(normalizedDecision)
                    ? "RETURNED"
                    : "REJECTED");
        ApprovalAction action = new ApprovalAction(
            instance.getId(), instance.getCurrentStepOrder(),
            actorId != null ? actorId : instance.getRequestedBy(),
            normalizedDecision, comment != null && !comment.isBlank() ? comment.trim() : normalizedDecision);
        action.assignInstitutionId(institutionId);
        actions.save(action);
    }

    @Transactional
    public int checkSlaEscalations(java.time.Instant now) {
        UUID institutionId = TenantContext.requireInstitutionId();
        int escalated = 0;
        for (ApprovalInstance instance : instances.findAllByInstitutionIdOrderByUpdatedAtDesc(institutionId)) {
            if (!"PENDING".equals(instance.getStatus())) continue;
            List<ApprovalWorkflowStep> wfSteps = steps
                .findAllByInstitutionIdAndWorkflowIdOrderByStepOrderAsc(institutionId, instance.getWorkflowId());
            ApprovalWorkflowStep current = wfSteps.stream()
                .filter(s -> s.getStepOrder() == instance.getCurrentStepOrder())
                .findFirst().orElse(null);
            if (current != null && current.getSlaHours() != null && current.getSlaHours() > 0) {
                java.time.Instant deadline = instance.getUpdatedAt().plus(current.getSlaHours(), java.time.temporal.ChronoUnit.HOURS);
                if (deadline.isBefore(now)) {
                    audit.record(null, "SLA_ESCALATION_ALERT", "APPROVAL_INSTANCE", instance.getId().toString(),
                        "Approval SLA (" + current.getSlaHours() + "h) breached at step " + current.getStepName());
                    escalated++;
                }
            }
        }
        return escalated;
    }

    private String userName(UUID institutionId, UUID accountId) {
        if (accountId == null) return "System";
        return users.findByIdAndInstitutionId(accountId, institutionId)
            .map(u -> u.getFirstName() + " " + u.getLastName())
            .orElse(accountId.toString());
    }
}
