package com.server.TIMS.institutionalops.api;

import com.server.TIMS.institutionalops.application.InstitutionalOpsService;
import com.server.TIMS.institutionalops.application.PayrollCalculationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/institutional-ops")
public class InstitutionalOpsController {
    private final InstitutionalOpsService service;
    private final PayrollCalculationService payroll;

    public InstitutionalOpsController(InstitutionalOpsService service, PayrollCalculationService payroll) {
        this.service = service;
        this.payroll = payroll;
    }

    @GetMapping("/rules")
    @PreAuthorize("isAuthenticated()")
    public InstitutionalOpsDtos.InstitutionalRulesResponse getRules() {
        return service.getRules();
    }

    @PutMapping("/rules")
    @PreAuthorize("hasAuthority('administration:manage')")
    public InstitutionalOpsDtos.InstitutionalRulesResponse updateRules(
            @Valid @RequestBody InstitutionalOpsDtos.InstitutionalRulesRequest req) {
        return service.updateRules(req);
    }

    @GetMapping("/budgets")
    @PreAuthorize("hasAnyAuthority('finance:read', 'finance:clearance', 'administration:manage')")
    public List<InstitutionalOpsDtos.BudgetResponse> budgets() {
        return service.listBudgets();
    }

    @PostMapping("/budgets")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'administration:manage')")
    public InstitutionalOpsDtos.BudgetResponse createBudget(
            @Valid @RequestBody InstitutionalOpsDtos.BudgetCreateRequest req) {
        return service.createBudget(req);
    }

    @PostMapping("/budgets/{id}/update")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'administration:manage')")
    public InstitutionalOpsDtos.BudgetResponse updateBudget(
            @PathVariable UUID id, @Valid @RequestBody InstitutionalOpsDtos.BudgetUpdateRequest req) {
        return service.updateBudget(id, req);
    }

    @GetMapping("/payroll-runs")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:read', 'finance:manage', 'administration:manage')")
    public List<InstitutionalOpsDtos.PayrollRunResponse> payrollRuns() {
        return service.listPayrollRuns();
    }

    @GetMapping("/payroll-profiles")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:read', 'finance:manage', 'administration:manage')")
    public List<InstitutionalOpsDtos.PayrollProfileResponse> payrollProfiles() {
        return payroll.payrollProfiles();
    }

    @PutMapping("/payroll-profiles/{accountId}")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:manage', 'administration:manage')")
    public InstitutionalOpsDtos.PayrollProfileResponse configurePayrollProfile(
            @PathVariable UUID accountId, @Valid @RequestBody InstitutionalOpsDtos.PayrollProfileRequest request) {
        return payroll.configurePayrollProfile(accountId, request);
    }

    @PostMapping("/payroll-runs")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:manage', 'administration:manage')")
    public InstitutionalOpsDtos.PayrollRunResponse createPayrollRun(
            @Valid @RequestBody InstitutionalOpsDtos.PayrollRunCreateRequest req) {
        return service.createPayrollRun(req);
    }

    @PostMapping("/payroll-runs/{id}/status")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:manage', 'administration:manage')")
    public InstitutionalOpsDtos.PayrollRunResponse updatePayrollRunStatus(
            @PathVariable UUID id, @RequestParam String status) {
        return service.updatePayrollRunStatus(id, status);
    }

    @PostMapping("/payroll-runs/{id}/settlement")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'administration:manage')")
    public InstitutionalOpsDtos.PayrollRunResponse settlePayrollRun(
            @PathVariable UUID id,
            @Valid @RequestBody InstitutionalOpsDtos.PayrollSettlementRequest request) {
        return service.settlePayrollRun(id, request);
    }

    @PostMapping("/payroll-runs/{runId}/calculate")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:manage', 'administration:manage')")
    public List<InstitutionalOpsDtos.PayrollItemResponse> calculatePayroll(
            @PathVariable UUID runId,
            @Valid @RequestBody InstitutionalOpsDtos.PayrollCalculationRequest request) {
        return payroll.calculate(runId, request);
    }

    @GetMapping("/payroll-runs/{runId}/items")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:read', 'finance:manage', 'administration:manage')")
    public List<InstitutionalOpsDtos.PayrollItemResponse> payrollItems(@PathVariable UUID runId) {
        return service.listPayrollItems(runId);
    }

    @PostMapping("/payroll-runs/{runId}/items")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:manage', 'administration:manage')")
    public InstitutionalOpsDtos.PayrollItemResponse addPayrollItem(
            @PathVariable UUID runId, @Valid @RequestBody InstitutionalOpsDtos.PayrollItemCreateRequest req) {
        return service.addPayrollItem(runId, req);
    }

    @GetMapping("/staff-appraisals")
    @PreAuthorize("hasAnyAuthority('staff:read', 'administration:manage')")
    public List<InstitutionalOpsDtos.StaffAppraisalResponse> appraisals() {
        return service.listAppraisals();
    }

    @PostMapping("/staff-appraisals")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'administration:manage')")
    public InstitutionalOpsDtos.StaffAppraisalResponse createAppraisal(
            @Valid @RequestBody InstitutionalOpsDtos.StaffAppraisalCreateRequest req) {
        return service.createAppraisal(req);
    }

    @PostMapping("/staff-appraisals/{id}/approve")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'administration:manage')")
    public InstitutionalOpsDtos.StaffAppraisalResponse approveAppraisal(@PathVariable UUID id) {
        return service.approveAppraisal(id);
    }

    @GetMapping("/staff-movements")
    @PreAuthorize("hasAnyAuthority('staff:read', 'administration:manage')")
    public List<InstitutionalOpsDtos.StaffMovementResponse> movements() {
        return service.listMovements();
    }

    @PostMapping("/staff-movements")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'administration:manage')")
    public InstitutionalOpsDtos.StaffMovementResponse createMovement(
            @Valid @RequestBody InstitutionalOpsDtos.StaffMovementCreateRequest req) {
        return service.createMovement(req);
    }

    @PostMapping("/staff-movements/{id}/decide")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'administration:manage')")
    public InstitutionalOpsDtos.StaffMovementResponse decideMovement(
            @PathVariable UUID id, @Valid @RequestBody InstitutionalOpsDtos.StaffMovementDecisionRequest req) {
        return service.decideMovement(id, req);
    }

    @GetMapping("/policies")
    @PreAuthorize("isAuthenticated()")
    public List<InstitutionalOpsDtos.PolicyResponse> policies() {
        return service.listPolicies();
    }

    @PostMapping("/policies")
    @PreAuthorize("hasAnyAuthority('governance:manage', 'administration:manage')")
    public InstitutionalOpsDtos.PolicyResponse createPolicy(
            @Valid @RequestBody InstitutionalOpsDtos.PolicyCreateRequest req) {
        return service.createPolicy(req);
    }

    @PostMapping("/policies/{id}/status")
    @PreAuthorize("hasAnyAuthority('governance:manage', 'administration:manage')")
    public InstitutionalOpsDtos.PolicyResponse updatePolicyStatus(
            @PathVariable UUID id, @RequestParam String status) {
        return service.updatePolicyStatus(id, status);
    }
}
