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
import com.server.TIMS.governance.repository.AuthorityDelegationRepository;
import com.server.TIMS.governance.domain.AuthorityDelegation;
import com.server.TIMS.identity.domain.Permission;
import com.server.TIMS.identity.domain.Role;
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
import java.time.LocalDate;
import java.util.stream.Collectors;

@Service
public class ApprovalEngineService {
    private final ApprovalWorkflowRepository workflows;
    private final ApprovalWorkflowStepRepository steps;
    private final ApprovalInstanceRepository instances;
    private final ApprovalActionRepository actions;
    private final AcademicUnitRepository academicUnits;
    private final UserAccountRepository users;
    private final AuthorityDelegationRepository delegations;
    private final OrganisationalScopeService scopeService;
    private final AuditService audit;

    public ApprovalEngineService(
            ApprovalWorkflowRepository workflows,
            ApprovalWorkflowStepRepository steps,
            ApprovalInstanceRepository instances,
            ApprovalActionRepository actions,
            AcademicUnitRepository academicUnits,
            UserAccountRepository users,
            AuthorityDelegationRepository delegations,
            OrganisationalScopeService scopeService,
            AuditService audit) {
        this.workflows = workflows;
        this.steps = steps;
        this.instances = instances;
        this.actions = actions;
        this.academicUnits = academicUnits;
        this.users = users;
        this.delegations = delegations;
        this.scopeService = scopeService;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<GovernanceDtos.ApprovalWorkflowResponse> listWorkflows() {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        return workflows.findAllByInstitutionIdOrderByNameAsc(institutionId).stream()
            .filter(workflow -> scope.unrestricted()
                || (workflow.getAcademicUnitId() != null
                    && scope.accessibleUnits().stream().anyMatch(unit -> unit.id().equals(workflow.getAcademicUnitId())))
                || ("EXAMINATIONS".equalsIgnoreCase(workflow.getModuleKey()) && hasCentralExaminationsAuthority()))
            .map(workflow -> toWorkflowResponse(workflow, institutionId))
            .toList();
    }

    @Transactional
    public GovernanceDtos.ApprovalWorkflowResponse createWorkflow(GovernanceDtos.ApprovalWorkflowRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String scopeLevel = request.scopeLevel().trim().toUpperCase();
        if (!Set.of("INSTITUTION", "FACULTY", "SCHOOL", "DEPARTMENT").contains(scopeLevel)) {
            throw new IllegalArgumentException("Unsupported approval workflow scope level: " + scopeLevel);
        }
        String moduleKey = request.moduleKey().trim().toUpperCase();
        AcademicUnit scopeUnit = validateWorkflowUnit(scopeLevel, request.academicUnitId(), moduleKey);
        String code = request.code().trim().toUpperCase();
        if (workflows.findByInstitutionIdAndCodeIgnoreCase(institutionId, code).isPresent()) {
            throw new IllegalArgumentException("Approval workflow code already exists: " + code);
        }
        if (scopeUnit != null && workflows.existsByInstitutionIdAndModuleKeyIgnoreCaseAndAcademicUnitId(
            institutionId, moduleKey, scopeUnit.getId())) {
            throw new IllegalArgumentException("A workflow already exists for this module and academic unit");
        }
        if ("EXAMINATIONS".equals(moduleKey) && (scopeLevel.equals("INSTITUTION")
            || request.steps().size() != 5 || !request.sequential())) {
            throw new IllegalArgumentException(
                "Examination result workflows must be sequential and define five approval stages at faculty or school scope");
        }
        ApprovalWorkflow workflow = new ApprovalWorkflow(
            code, request.name().trim(), moduleKey, scopeLevel,
            scopeUnit == null ? null : scopeUnit.getId(), request.sequential());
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
            .filter(inst -> {
                ApprovalWorkflow workflow = wfMap.get(inst.getWorkflowId());
                boolean centralExaminations = hasCentralExaminationsAuthority()
                    && workflow != null && "EXAMINATIONS".equalsIgnoreCase(workflow.getModuleKey());
                return scope.unrestricted() || centralExaminations
                    || (inst.getAcademicUnitId() != null && allowedUnits.contains(inst.getAcademicUnitId()))
                    || inst.getRequestedBy().equals(scope.accountId());
            })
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
        if ("EXAMINATIONS".equalsIgnoreCase(workflow.getModuleKey())
            && "COURSE_RESULT".equalsIgnoreCase(request.entityType())) {
            throw new AccessDeniedException("Submit course results through the examination result workflow");
        }
        assertWorkflowScope(workflow, request.academicUnitId(), scopeService.currentScope());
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
    public boolean submitIfConfigured(String workflowCode, String entityType, String entityId,
                                      UUID academicUnitId, String title, String summary) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (instances.findFirstByInstitutionIdAndEntityTypeAndEntityIdOrderByUpdatedAtDesc(
            institutionId, entityType.trim().toUpperCase(), entityId).isPresent()) {
            return false;
        }
        ApprovalWorkflow workflow = workflows.findByInstitutionIdAndCodeIgnoreCase(institutionId, workflowCode)
            .orElse(null);
        if (workflow == null) {
            return false;
        }
        if (!workflow.isActive()) {
            throw new IllegalArgumentException("Approval workflow is inactive: " + workflowCode);
        }
        submit(new GovernanceDtos.ApprovalSubmitRequest(
            workflowCode, entityType, entityId, academicUnitId, title, summary));
        return true;
    }

    @Transactional
    public GovernanceDtos.ApprovalInstanceResponse act(UUID instanceId, GovernanceDtos.ApprovalDecisionRequest request) {
        return actInternal(instanceId, request, false);
    }

    @Transactional
    public void submitCourseResult(UUID resultId, UUID departmentId, UUID facultyOrSchoolId, String title) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ApprovalWorkflow workflow = workflows
            .findFirstByInstitutionIdAndModuleKeyIgnoreCaseAndAcademicUnitId(
                institutionId, "EXAMINATIONS", facultyOrSchoolId)
            .filter(ApprovalWorkflow::isActive)
            .orElseThrow(() -> new IllegalStateException(
                "Configure an active examination approval workflow for this faculty or school before submitting results"));
        if (!isDepartmentWithinScope(departmentId, facultyOrSchoolId)) {
            throw new AccessDeniedException("Result department is outside the configured approval workflow scope");
        }
        List<ApprovalWorkflowStep> workflowSteps = steps
            .findAllByInstitutionIdAndWorkflowIdOrderByStepOrderAsc(institutionId, workflow.getId());
        boolean validSequence = workflow.isSequential() && workflowSteps.size() == 5;
        for (int index = 0; validSequence && index < workflowSteps.size(); index++) {
            validSequence = workflowSteps.get(index).getStepOrder() == index + 1;
        }
        if (!validSequence) {
            throw new IllegalStateException("Examination approval workflow must contain five ordered sequential steps");
        }
        ApprovalInstance latest = instances.findFirstByInstitutionIdAndEntityTypeAndEntityIdOrderByUpdatedAtDesc(
            institutionId, "COURSE_RESULT", resultId.toString()).orElse(null);
        if (latest != null && !"RETURNED".equals(latest.getStatus())) {
            throw new IllegalArgumentException("Course result already has an active or finalized approval workflow");
        }
        UUID actorId = scopeService.currentScope().accountId();
        ApprovalInstance instance = new ApprovalInstance(workflow.getId(), "COURSE_RESULT",
            resultId.toString(), departmentId, title, "Submitted for sequential academic result approval", actorId);
        instance.assignInstitutionId(institutionId);
        instances.save(instance);
        audit.record(actorId, "SUBMIT_APPROVAL", "COURSE_RESULT", resultId.toString(),
            "Course result submitted to workflow " + workflow.getCode());
    }

    @Transactional
    public void actOnCourseResult(UUID resultId, int expectedStepOrder, String decision, String comment) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ApprovalInstance instance = instances
            .findFirstByInstitutionIdAndEntityTypeAndEntityIdOrderByUpdatedAtDesc(
                institutionId, "COURSE_RESULT", resultId.toString())
            .orElseThrow(() -> new IllegalStateException("Course result approval workflow is missing"));
        ApprovalWorkflow workflow = workflows.findByIdAndInstitutionId(instance.getWorkflowId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Course result approval workflow is missing"));
        if (!"EXAMINATIONS".equalsIgnoreCase(workflow.getModuleKey())
            || !workflow.isActive() || instance.getCurrentStepOrder() != expectedStepOrder) {
            throw new IllegalArgumentException("Course result is not waiting at the expected approval step");
        }
        actInternal(instance.getId(), new GovernanceDtos.ApprovalDecisionRequest(decision, comment), true);
    }

    private GovernanceDtos.ApprovalInstanceResponse actInternal(
            UUID instanceId, GovernanceDtos.ApprovalDecisionRequest request, boolean resultTransition) {
        UUID institutionId = TenantContext.requireInstitutionId();
        GovernanceDtos.ScopeSummaryResponse scope = scopeService.currentScope();
        UUID actorId = scope.accountId();
        ApprovalInstance instance = instances.findByIdAndInstitutionId(instanceId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Approval instance not found"));
        if (instance.getRequestedBy().equals(actorId)) {
            throw new AccessDeniedException("Segregation of duties prevents approving or rejecting your own request");
        }
        if (!"PENDING".equals(instance.getStatus()) && !"RETURNED".equals(instance.getStatus())) {
            throw new IllegalArgumentException("Approval instance is already finalized: " + instance.getStatus());
        }

        ApprovalWorkflow workflow = workflows.findByIdAndInstitutionId(instance.getWorkflowId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Workflow missing"));
        if ("EXAMINATIONS".equalsIgnoreCase(workflow.getModuleKey())
            && "COURSE_RESULT".equalsIgnoreCase(instance.getEntityType()) && !resultTransition) {
            throw new AccessDeniedException("Course result approvals must use the examination result review actions");
        }
        assertWorkflowScope(workflow, instance.getAcademicUnitId(), scope, resultTransition);
        List<ApprovalWorkflowStep> wfSteps = steps
            .findAllByInstitutionIdAndWorkflowIdOrderByStepOrderAsc(institutionId, workflow.getId());
        ApprovalWorkflowStep currentApprovalStep = wfSteps.stream()
            .filter(step -> step.getStepOrder() == instance.getCurrentStepOrder())
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("Current approval step is missing"));
        UserAccount actor = users.findByIdAndInstitutionId(actorId, institutionId)
            .orElseThrow(() -> new AccessDeniedException("Approver account not found"));
        if (!isAuthorizedForStep(actor, currentApprovalStep, instance.getAcademicUnitId(), institutionId)) {
            throw new AccessDeniedException("You do not have the configured role or permission for this approval step");
        }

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
                if (!currentApprovalStep.isAllowReturn()) {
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

    private boolean isDepartmentWithinScope(UUID departmentId, UUID facultyOrSchoolId) {
        AcademicUnit department = academicUnits.findByIdAndInstitutionId(
            departmentId, TenantContext.requireInstitutionId()).orElse(null);
        if (department == null || department.getType() != com.server.TIMS.academic.domain.AcademicUnitType.DEPARTMENT) {
            return false;
        }
        return isDescendantOf(department, facultyOrSchoolId);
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
            workflow.getScopeLevel(), workflow.getAcademicUnitId(),
            workflow.isSequential(), workflow.isActive(), stepResponses);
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
            instance.getCreatedAt(), instance.getUpdatedAt(), instance.getSlaEscalatedAt(), actionRows);
    }

    private boolean isAuthorizedForStep(UserAccount actor, ApprovalWorkflowStep step,
                                        UUID academicUnitId, UUID institutionId) {
        if (!actor.isActive()) {
            return false;
        }
        if (hasRoleAndPermission(actor, step)) {
            return true;
        }
        if (!step.isAllowDelegate()) {
            return false;
        }
        LocalDate today = LocalDate.now();
        return delegations.findAllByInstitutionIdAndDelegateAccountIdAndActiveTrueAndStartsOnLessThanEqualAndEndsOnGreaterThanEqual(
                institutionId, actor.getId(), today, today).stream()
            .filter(delegation -> delegation.getAcademicUnitId() == null
                || delegation.getAcademicUnitId().equals(academicUnitId))
            .filter(delegation -> delegationCoversStep(delegation, step))
            .map(delegation -> users.findByIdAndInstitutionId(delegation.getDelegatorAccountId(), institutionId).orElse(null))
            .anyMatch(delegator -> delegator != null && delegator.isActive()
                && hasRoleAndPermission(delegator, step));
    }

    private boolean hasRoleAndPermission(UserAccount account, ApprovalWorkflowStep step) {
        boolean hasRole = account.getRoles().stream().anyMatch(role ->
            "APPROVER".equalsIgnoreCase(step.getApproverRole())
                ? hasGenericApprovalPermission(role)
                : role.getName().equalsIgnoreCase(step.getApproverRole()));
        boolean hasRequiredPermission = step.getRequiredPermission() == null
            || step.getRequiredPermission().isBlank()
            || account.getRoles().stream().flatMap(role -> role.getPermissions().stream())
                .map(Permission::getCode).anyMatch(step.getRequiredPermission()::equals);
        boolean administrator = account.getRoles().stream().anyMatch(role ->
            role.getPermissions().stream().map(Permission::getCode)
                .anyMatch("administration:manage"::equals));
        return administrator || (hasRole && hasRequiredPermission);
    }

    private boolean hasGenericApprovalPermission(Role role) {
        return role.getPermissions().stream().map(Permission::getCode).anyMatch(code ->
            "approval:act".equals(code) || "administration:manage".equals(code) || code.endsWith(":approve"));
    }

    private boolean delegationCoversStep(AuthorityDelegation delegation, ApprovalWorkflowStep step) {
        Set<String> delegatedPermissions = java.util.Arrays.stream(delegation.getPermissionsCsv().split(","))
            .map(String::trim).filter(value -> !value.isBlank()).collect(Collectors.toSet());
        String requiredPermission = step.getRequiredPermission();
        if (requiredPermission != null && !requiredPermission.isBlank()) {
            return delegatedPermissions.contains(requiredPermission) || delegatedPermissions.contains("*");
        }
        return delegatedPermissions.contains("approval:act")
            || delegatedPermissions.contains(step.getApproverRole())
            || delegatedPermissions.contains("*");
    }

    @Transactional
    public void recordExternalApproval(
            String workflowCode, String workflowName, String moduleKey,
            String entityType, String entityId, UUID academicUnitId, String title,
            UUID requestedBy, UUID actorId, String decision, String comment) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (actorId == null) {
            throw new AccessDeniedException("An authenticated approver is required");
        }
        ApprovalWorkflow workflow = workflows.findByInstitutionIdAndCodeIgnoreCase(institutionId, workflowCode)
            .orElseGet(() -> {
                ApprovalWorkflow created = new ApprovalWorkflow(
                    workflowCode, workflowName, moduleKey, "INSTITUTION", null, true);
                created.assignInstitutionId(institutionId);
                ApprovalWorkflow savedWf = workflows.save(created);
                ApprovalWorkflowStep step = new ApprovalWorkflowStep(
                    savedWf.getId(), 1, workflowName + " Review", "APPROVER", null, true, true, 48);
                step.assignInstitutionId(institutionId);
                steps.save(step);
                return savedWf;
            });
        assertWorkflowScope(workflow, academicUnitId, scopeService.currentScope());
        List<ApprovalWorkflowStep> workflowSteps = steps
            .findAllByInstitutionIdAndWorkflowIdOrderByStepOrderAsc(institutionId, workflow.getId());
        if (workflowSteps.isEmpty()) {
            throw new IllegalStateException("Approval workflow has no configured steps");
        }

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
        String targetStatus = switch (normalizedDecision) {
            case "APPROVE", "APPROVED" -> "APPROVED";
            case "RETURN", "RETURNED" -> "RETURNED";
            case "REJECT", "REJECTED" -> "REJECTED";
            default -> throw new IllegalArgumentException("Unsupported approval decision: " + decision);
        };
        if ("PENDING".equals(instance.getStatus()) || "RETURNED".equals(instance.getStatus())) {
            if (workflowSteps.size() != 1) {
                throw new IllegalArgumentException(
                    "This request must complete its configured approval workflow before the module decision can be recorded");
            }
            if (instance.getRequestedBy().equals(actorId)) {
                throw new AccessDeniedException("Segregation of duties prevents deciding your own request");
            }
            ApprovalWorkflowStep step = workflowSteps.getFirst();
            UserAccount actor = users.findByIdAndInstitutionId(actorId, institutionId)
                .orElseThrow(() -> new AccessDeniedException("Approver account not found"));
            if (!isAuthorizedForStep(actor, step, instance.getAcademicUnitId(), institutionId)) {
                throw new AccessDeniedException("You do not have the configured role or permission for this approval step");
            }
        } else if (!targetStatus.equals(instance.getStatus())) {
            throw new IllegalArgumentException("The module decision does not match the finalized approval outcome");
        }
        if (!"PENDING".equals(instance.getStatus()) && !"RETURNED".equals(instance.getStatus())) {
            ApprovalAction externalAction = new ApprovalAction(
                instance.getId(), instance.getCurrentStepOrder(), actorId, normalizedDecision,
                comment != null && !comment.isBlank() ? comment.trim() : normalizedDecision);
            externalAction.assignInstitutionId(institutionId);
            actions.save(externalAction);
            return;
        }
        instance.markStatus(
            targetStatus);
        ApprovalAction action = new ApprovalAction(
            instance.getId(), instance.getCurrentStepOrder(),
            actorId != null ? actorId : instance.getRequestedBy(),
            normalizedDecision, comment != null && !comment.isBlank() ? comment.trim() : normalizedDecision);
        action.assignInstitutionId(institutionId);
        actions.save(action);
    }

    private void assertWorkflowScope(ApprovalWorkflow workflow, UUID academicUnitId,
                                     GovernanceDtos.ScopeSummaryResponse scope) {
        assertWorkflowScope(workflow, academicUnitId, scope, false);
    }

    private void assertWorkflowScope(ApprovalWorkflow workflow, UUID academicUnitId,
                                     GovernanceDtos.ScopeSummaryResponse scope, boolean resultTransition) {
        if (!Set.of("EXAMINATIONS", "CURRICULUM", "GOVERNANCE", "ACADEMICS")
            .contains(workflow.getModuleKey().toUpperCase())) {
            return;
        }
        if ("EXAMINATIONS".equalsIgnoreCase(workflow.getModuleKey())
            && hasCentralExaminationsAuthority() && !resultTransition) {
            return;
        }
        String scopeLevel = workflow.getScopeLevel().toUpperCase();
        if ("INSTITUTION".equals(scopeLevel)) {
            if (!scope.unrestricted()) {
                throw new AccessDeniedException("Institution-wide approval workflows require institution-wide authority");
            }
            return;
        }
        if (academicUnitId == null) {
            throw new AccessDeniedException("This approval workflow requires an academic-unit scope");
        }
        AcademicUnit unit = academicUnits.findByIdAndInstitutionId(academicUnitId, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Approval academic unit not found"));
        if (workflow.getAcademicUnitId() != null) {
            if ("EXAMINATIONS".equalsIgnoreCase(workflow.getModuleKey())) {
                if (unit.getType() != com.server.TIMS.academic.domain.AcademicUnitType.DEPARTMENT
                    || !isDescendantOf(unit, workflow.getAcademicUnitId())) {
                    throw new AccessDeniedException(
                        "Result approval department is outside the workflow faculty or school");
                }
            } else if (!workflow.getAcademicUnitId().equals(academicUnitId)) {
                throw new AccessDeniedException(
                    "Approval unit does not match the workflow's configured academic unit");
            }
        } else if ("EXAMINATIONS".equalsIgnoreCase(workflow.getModuleKey())) {
            throw new AccessDeniedException("Examination result workflow must be bound to a faculty or school");
        }
        boolean matchingLevel = switch (scopeLevel) {
            case "FACULTY" -> unit.getType().name().equals("FACULTY");
            case "SCHOOL" -> unit.getType().name().equals("SCHOOL");
            case "DEPARTMENT" -> unit.getType().name().equals("DEPARTMENT");
            default -> false;
        };
        if ("EXAMINATIONS".equalsIgnoreCase(workflow.getModuleKey())) matchingLevel = true;
        if (!matchingLevel) {
            throw new IllegalArgumentException("Approval academic unit does not match the workflow scope level");
        }
        if (!resultTransition) {
            scopeService.assertCanAccessUnit(academicUnitId);
        }
    }

    private AcademicUnit validateWorkflowUnit(String scopeLevel, UUID academicUnitId, String moduleKey) {
        if ("INSTITUTION".equals(scopeLevel)) {
            if (academicUnitId != null) {
                throw new IllegalArgumentException("Institution-wide workflows cannot be bound to an academic unit");
            }
            return null;
        }
        if (academicUnitId == null) {
            throw new IllegalArgumentException("Select the academic unit this workflow applies to");
        }
        AcademicUnit unit = academicUnits.findByIdAndInstitutionId(
            academicUnitId, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new IllegalArgumentException("Approval academic unit not found"));
        boolean matchingType = switch (scopeLevel) {
            case "FACULTY" -> unit.getType().name().equals("FACULTY");
            case "SCHOOL" -> unit.getType().name().equals("SCHOOL");
            case "DEPARTMENT" -> unit.getType().name().equals("DEPARTMENT");
            default -> false;
        };
        if (!matchingType) {
            throw new IllegalArgumentException("Approval academic unit does not match the selected scope level");
        }
        if ("EXAMINATIONS".equals(moduleKey) && !Set.of("FACULTY", "SCHOOL").contains(scopeLevel)) {
            throw new IllegalArgumentException("Examination result workflows must be scoped to a faculty or school");
        }
        scopeService.assertCanAccessUnit(academicUnitId);
        return unit;
    }

    private boolean isDescendantOf(AcademicUnit unit, UUID ancestorId) {
        Map<UUID, AcademicUnit> unitMap = academicUnits
            .findAllByInstitutionIdOrderByTypeAscCodeAsc(TenantContext.requireInstitutionId()).stream()
            .collect(Collectors.toMap(AcademicUnit::getId, value -> value));
        UUID parentId = unit.getParentUnitId();
        Set<UUID> visited = new java.util.HashSet<>();
        while (parentId != null && visited.add(parentId)) {
            if (parentId.equals(ancestorId)) return true;
            AcademicUnit parent = unitMap.get(parentId);
            parentId = parent == null ? null : parent.getParentUnitId();
        }
        return false;
    }

    private boolean hasCentralExaminationsAuthority() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder
            .getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> Set.of("examinations:institution:manage", "examinations:publish")
                .contains(authority.getAuthority()));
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
                if (deadline.isBefore(now) && instance.getSlaEscalatedAt() == null) {
                    instance.markSlaEscalated(now);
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
