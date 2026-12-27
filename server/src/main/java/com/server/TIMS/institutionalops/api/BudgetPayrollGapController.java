package com.server.TIMS.institutionalops.api;

import com.server.TIMS.institutionalops.application.GapBudgetPayrollService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/institutional-ops")
public class BudgetPayrollGapController {
    private final GapBudgetPayrollService service;

    public BudgetPayrollGapController(GapBudgetPayrollService service) {
        this.service = service;
    }

    @GetMapping("/budget-allocations")
    @PreAuthorize("hasAnyAuthority('finance:read', 'administration:manage')")
    public List<GapBudgetPayrollDtos.BudgetAllocationResponse> budgetAllocations() {
        return service.listBudgetAllocations();
    }

    @PostMapping("/budget-allocations")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'administration:manage')")
    public GapBudgetPayrollDtos.BudgetAllocationResponse createBudgetAllocation(
            @Valid @RequestBody GapBudgetPayrollDtos.BudgetAllocationCreateRequest req) {
        return service.createBudgetAllocation(req);
    }

    @PostMapping("/budget-allocations/{id}/approve")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'administration:manage')")
    public GapBudgetPayrollDtos.BudgetAllocationResponse approveBudgetAllocation(@PathVariable UUID id) {
        return service.approveBudgetAllocation(id);
    }

    @GetMapping("/budget-revisions")
    @PreAuthorize("hasAnyAuthority('finance:read', 'administration:manage')")
    public List<GapBudgetPayrollDtos.BudgetRevisionResponse> budgetRevisions() {
        return service.listBudgetRevisions();
    }

    @PostMapping("/budget-revisions")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'administration:manage')")
    public GapBudgetPayrollDtos.BudgetRevisionResponse createBudgetRevision(
            @Valid @RequestBody GapBudgetPayrollDtos.BudgetRevisionCreateRequest req) {
        return service.createBudgetRevision(req);
    }

    @PostMapping("/budget-revisions/{id}/approve")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'administration:manage')")
    public GapBudgetPayrollDtos.BudgetRevisionResponse approveBudgetRevision(@PathVariable UUID id) {
        return service.approveBudgetRevision(id);
    }

    @PostMapping("/budget-revisions/{id}/reject")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'administration:manage')")
    public GapBudgetPayrollDtos.BudgetRevisionResponse rejectBudgetRevision(@PathVariable UUID id) {
        return service.rejectBudgetRevision(id);
    }

    @PostMapping("/budgets/{budgetId}/validate-encumbrance")
    @PreAuthorize("hasAnyAuthority('finance:read', 'finance:manage', 'administration:manage')")
    public GapBudgetPayrollDtos.EncumbranceCheckResponse validateEncumbrance(
            @PathVariable UUID budgetId,
            @Valid @RequestBody GapBudgetPayrollDtos.EncumbranceCheckRequest req) {
        return service.validateEncumbrance(budgetId, req.amount());
    }

    @GetMapping("/payroll-periods")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:read', 'finance:manage', 'administration:manage')")
    public List<GapBudgetPayrollDtos.PayrollPeriodResponse> payrollPeriods() {
        return service.listPayrollPeriods();
    }

    @PostMapping("/payroll-periods")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:manage', 'administration:manage')")
    public GapBudgetPayrollDtos.PayrollPeriodResponse createPayrollPeriod(
            @Valid @RequestBody GapBudgetPayrollDtos.PayrollPeriodCreateRequest req) {
        return service.createPayrollPeriod(req);
    }

    @PostMapping("/payroll-periods/{id}/status")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:manage', 'administration:manage')")
    public GapBudgetPayrollDtos.PayrollPeriodResponse changePayrollPeriodStatus(
            @PathVariable UUID id, @Valid @RequestBody GapBudgetPayrollDtos.PayrollPeriodStatusRequest req) {
        return service.changePayrollPeriodStatus(id, req);
    }

    @PostMapping("/payroll-periods/{id}/disburse")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:manage', 'administration:manage')")
    public GapBudgetPayrollDtos.PayrollPeriodResponse disbursePayrollPeriod(
            @PathVariable UUID id, @Valid @RequestBody GapBudgetPayrollDtos.PayrollDisbursementRequest req) {
        return service.disbursePayrollPeriod(id, req);
    }

    @GetMapping("/budget/variance")
    @PreAuthorize("hasAnyAuthority('finance:read', 'administration:manage', 'administration:read')")
    public GapBudgetPayrollDtos.BudgetVarianceResponse budgetVariance() {
        return service.budgetVariance();
    }

    @GetMapping("/payroll-periods/{periodId}/approvals")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:read', 'finance:manage', 'administration:manage')")
    public List<GapBudgetPayrollDtos.PayrollApprovalResponse> payrollApprovals(@PathVariable UUID periodId) {
        return service.listPayrollApprovals(periodId);
    }

    @PostMapping("/payroll-periods/{periodId}/approvals")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:manage', 'administration:manage')")
    public GapBudgetPayrollDtos.PayrollApprovalResponse createPayrollApproval(
            @PathVariable UUID periodId, @Valid @RequestBody GapBudgetPayrollDtos.PayrollApprovalCreateRequest req) {
        return service.createPayrollApproval(periodId, req);
    }

    @GetMapping("/payslips")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:read', 'finance:manage', 'administration:manage')")
    public List<GapBudgetPayrollDtos.PayslipResponse> payslips(
            @RequestParam(required = false) UUID payrollPeriodId,
            @RequestParam(required = false) UUID staffAccountId) {
        if (payrollPeriodId != null) return service.listPayslipsByPeriod(payrollPeriodId);
        if (staffAccountId != null) return service.listPayslipsByStaff(staffAccountId);
        return service.listPayslips();
    }

    @PostMapping("/payslips")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'finance:manage', 'administration:manage')")
    public GapBudgetPayrollDtos.PayslipResponse createPayslip(
            @Valid @RequestBody GapBudgetPayrollDtos.PayslipCreateRequest req) {
        return service.createPayslip(req);
    }
}
