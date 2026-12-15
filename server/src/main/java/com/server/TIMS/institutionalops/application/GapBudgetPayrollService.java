package com.server.TIMS.institutionalops.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institutionalops.api.GapBudgetPayrollDtos;
import com.server.TIMS.institutionalops.domain.BudgetAllocation;
import com.server.TIMS.institutionalops.domain.BudgetRevision;
import com.server.TIMS.institutionalops.domain.InstitutionalBudget;
import com.server.TIMS.institutionalops.domain.PayrollApproval;
import com.server.TIMS.institutionalops.domain.PayrollItem;
import com.server.TIMS.institutionalops.domain.PayrollPeriod;
import com.server.TIMS.institutionalops.domain.Payslip;
import com.server.TIMS.institutionalops.repository.BudgetAllocationRepository;
import com.server.TIMS.institutionalops.repository.BudgetRevisionRepository;
import com.server.TIMS.institutionalops.repository.InstitutionalBudgetRepository;
import com.server.TIMS.institutionalops.repository.PayrollApprovalRepository;
import com.server.TIMS.institutionalops.repository.PayrollItemRepository;
import com.server.TIMS.institutionalops.repository.PayrollPeriodRepository;
import com.server.TIMS.institutionalops.repository.PayrollRunRepository;
import com.server.TIMS.institutionalops.repository.PayslipRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class GapBudgetPayrollService {
    private static final Map<String, String> NEXT_PAYROLL_PERIOD_STATUS = Map.of(
        "DRAFT", "CALCULATED",
        "CALCULATED", "APPROVED",
        "APPROVED", "PAID");

    private final BudgetAllocationRepository allocations;
    private final BudgetRevisionRepository revisions;
    private final PayrollPeriodRepository payrollPeriods;
    private final PayrollApprovalRepository payrollApprovals;
    private final PayslipRepository payslips;
    private final InstitutionalBudgetRepository budgets;
    private final PayrollRunRepository payrollRuns;
    private final PayrollItemRepository payrollItems;
    private final UserAccountRepository users;
    private final AuditService audit;

    public GapBudgetPayrollService(
            BudgetAllocationRepository allocations,
            BudgetRevisionRepository revisions,
            PayrollPeriodRepository payrollPeriods,
            PayrollApprovalRepository payrollApprovals,
            PayslipRepository payslips,
            InstitutionalBudgetRepository budgets,
            PayrollRunRepository payrollRuns,
            PayrollItemRepository payrollItems,
            UserAccountRepository users,
            AuditService audit) {
        this.allocations = allocations;
        this.revisions = revisions;
        this.payrollPeriods = payrollPeriods;
        this.payrollApprovals = payrollApprovals;
        this.payslips = payslips;
        this.budgets = budgets;
        this.payrollRuns = payrollRuns;
        this.payrollItems = payrollItems;
        this.users = users;
        this.audit = audit;
    }

    private UUID currentActorId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return null;
        return users.findByEmail(auth.getName()).map(UserAccount::getId).orElse(null);
    }

    @Transactional(readOnly = true)
    public GapBudgetPayrollDtos.EncumbranceCheckResponse validateEncumbrance(UUID budgetId, BigDecimal amount) {
        UUID inst = TenantContext.requireInstitutionId();
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Encumbrance amount must be positive");
        }
        InstitutionalBudget budget = budgets.findByIdAndInstitutionId(budgetId, inst)
            .orElseThrow(() -> new IllegalArgumentException("Budget not found"));
        BigDecimal available = budget.getAllocatedAmount()
            .subtract(budget.getCommittedAmount())
            .subtract(budget.getSpentAmount());
        if (amount.compareTo(available) > 0) {
            throw new IllegalArgumentException(
                "Amount exceeds the available budget balance (allocated - committed - spent)");
        }
        return new GapBudgetPayrollDtos.EncumbranceCheckResponse(
            budgetId, amount, budget.getAllocatedAmount(), budget.getCommittedAmount(),
            budget.getSpentAmount(), available);
    }

    @Transactional(readOnly = true)
    public List<GapBudgetPayrollDtos.BudgetAllocationResponse> listBudgetAllocations() {
        UUID inst = TenantContext.requireInstitutionId();
        return allocations.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(this::toBudgetAllocationResponse).toList();
    }

    @Transactional
    public GapBudgetPayrollDtos.BudgetAllocationResponse createBudgetAllocation(
            GapBudgetPayrollDtos.BudgetAllocationCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        validateEncumbrance(req.budgetId(), req.allocatedAmount());
        BudgetAllocation allocation = new BudgetAllocation(
            req.budgetId(), req.academicYear().trim(), req.unitOrDepartment().trim(),
            req.allocatedAmount(), req.currency());
        allocation.assignInstitutionId(inst);
        allocations.save(allocation);
        audit.record(currentActorId(), "CREATE_BUDGET_ALLOCATION", "BUDGET_ALLOCATION",
            allocation.getId().toString(), allocation.getUnitOrDepartment());
        return toBudgetAllocationResponse(allocation);
    }

    @Transactional
    public GapBudgetPayrollDtos.BudgetAllocationResponse approveBudgetAllocation(UUID id) {
        UUID inst = TenantContext.requireInstitutionId();
        BudgetAllocation allocation = allocations.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Budget allocation not found"));
        allocation.approve(currentActorId());
        allocations.save(allocation);
        audit.record(currentActorId(), "APPROVE_BUDGET_ALLOCATION", "BUDGET_ALLOCATION",
            id.toString(), allocation.getStatus());
        return toBudgetAllocationResponse(allocation);
    }

    @Transactional(readOnly = true)
    public List<GapBudgetPayrollDtos.BudgetRevisionResponse> listBudgetRevisions() {
        UUID inst = TenantContext.requireInstitutionId();
        return revisions.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(this::toBudgetRevisionResponse).toList();
    }

    @Transactional
    public GapBudgetPayrollDtos.BudgetRevisionResponse createBudgetRevision(
            GapBudgetPayrollDtos.BudgetRevisionCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        UUID actorId = currentActorId();
        if (actorId == null) {
            throw new IllegalStateException("Authenticated user is required");
        }
        InstitutionalBudget budget = budgets.findByIdAndInstitutionId(req.budgetId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Budget not found"));
        BudgetRevision revision = new BudgetRevision(
            req.budgetId(), budget.getAllocatedAmount(), req.newAmount(), req.reason().trim(), actorId);
        revision.assignInstitutionId(inst);
        revisions.save(revision);
        audit.record(actorId, "CREATE_BUDGET_REVISION", "BUDGET_REVISION",
            revision.getId().toString(), revision.getReason());
        return toBudgetRevisionResponse(revision);
    }

    @Transactional
    public GapBudgetPayrollDtos.BudgetRevisionResponse approveBudgetRevision(UUID id) {
        UUID inst = TenantContext.requireInstitutionId();
        UUID actorId = currentActorId();
        BudgetRevision revision = revisions.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Budget revision not found"));
        InstitutionalBudget budget = budgets.findByIdAndInstitutionIdForUpdate(revision.getBudgetId(), inst)
            .orElseThrow(() -> new IllegalArgumentException("Budget not found"));
        BigDecimal floor = budget.getCommittedAmount().add(budget.getSpentAmount());
        if (revision.getNewAmount().compareTo(floor) < 0) {
            throw new IllegalArgumentException(
                "Revised budget amount cannot be below committed plus spent amounts");
        }
        revision.approve(actorId);
        revisions.save(revision);
        budget.applyRevision(revision.getNewAmount());
        budgets.save(budget);
        audit.record(actorId, "APPROVE_BUDGET_REVISION", "BUDGET_REVISION", id.toString(),
            "Budget revised from " + revision.getPreviousAmount() + " to " + revision.getNewAmount());
        return toBudgetRevisionResponse(revision);
    }

    @Transactional
    public GapBudgetPayrollDtos.BudgetRevisionResponse rejectBudgetRevision(UUID id) {
        UUID inst = TenantContext.requireInstitutionId();
        UUID actorId = currentActorId();
        BudgetRevision revision = revisions.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Budget revision not found"));
        revision.reject(actorId);
        revisions.save(revision);
        audit.record(actorId, "REJECT_BUDGET_REVISION", "BUDGET_REVISION", id.toString(), revision.getStatus());
        return toBudgetRevisionResponse(revision);
    }

    @Transactional(readOnly = true)
    public List<GapBudgetPayrollDtos.PayrollPeriodResponse> listPayrollPeriods() {
        UUID inst = TenantContext.requireInstitutionId();
        return payrollPeriods.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(this::toPayrollPeriodResponse).toList();
    }

    @Transactional
    public GapBudgetPayrollDtos.PayrollPeriodResponse createPayrollPeriod(
            GapBudgetPayrollDtos.PayrollPeriodCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        if (req.periodEnd().isBefore(req.periodStart())) {
            throw new IllegalArgumentException("Payroll period end cannot be before its start");
        }
        if (req.payrollRunId() != null) {
            payrollRuns.findByIdAndInstitutionId(req.payrollRunId(), inst)
                .orElseThrow(() -> new IllegalArgumentException("Payroll run not found"));
        }
        PayrollPeriod period = new PayrollPeriod(
            req.periodLabel().trim(), req.periodStart(), req.periodEnd(), req.payDate(),
            req.currency(), req.payrollRunId());
        period.assignInstitutionId(inst);
        payrollPeriods.save(period);
        audit.record(currentActorId(), "CREATE_PAYROLL_PERIOD", "PAYROLL_PERIOD",
            period.getId().toString(), period.getPeriodLabel());
        return toPayrollPeriodResponse(period);
    }

    @Transactional
    public GapBudgetPayrollDtos.PayrollPeriodResponse changePayrollPeriodStatus(
            UUID id, GapBudgetPayrollDtos.PayrollPeriodStatusRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        PayrollPeriod period = payrollPeriods.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Payroll period not found"));
        String target = req.status().trim().toUpperCase();
        String expected = NEXT_PAYROLL_PERIOD_STATUS.get(period.getStatus());
        if (expected == null || !expected.equals(target)) {
            throw new IllegalArgumentException(
                "Payroll period cannot move from " + period.getStatus() + " to " + target);
        }
        period.changeStatus(target);
        payrollPeriods.save(period);
        audit.record(currentActorId(), "UPDATE_PAYROLL_PERIOD_STATUS", "PAYROLL_PERIOD",
            id.toString(), period.getStatus());
        return toPayrollPeriodResponse(period);
    }

    @Transactional
    public GapBudgetPayrollDtos.PayrollPeriodResponse disbursePayrollPeriod(
            UUID id, GapBudgetPayrollDtos.PayrollDisbursementRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        PayrollPeriod period = payrollPeriods.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Payroll period not found"));
        period.disburse(req.reference().trim(), currentActorId());
        payrollPeriods.save(period);
        audit.record(currentActorId(), "DISBURSE_PAYROLL_PERIOD", "PAYROLL_PERIOD",
            id.toString(), "Disbursed ref=" + req.reference().trim());
        return toPayrollPeriodResponse(period);
    }

    /**
     * Budget variance analysis: per budget line, allocated vs committed vs spent,
     * approved revision movement, available balance and utilization percentage.
     */
    @Transactional(readOnly = true)
    public GapBudgetPayrollDtos.BudgetVarianceResponse budgetVariance() {
        UUID inst = TenantContext.requireInstitutionId();
        List<GapBudgetPayrollDtos.BudgetVarianceRow> rows = budgets.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(budget -> {
                java.math.BigDecimal revisionDelta = revisions
                    .findByInstitutionIdAndBudgetIdOrderByCreatedAtDesc(inst, budget.getId()).stream()
                    .filter(revision -> "APPROVED".equals(revision.getStatus()))
                    .map(revision -> revision.getNewAmount().subtract(revision.getPreviousAmount()))
                    .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
                java.math.BigDecimal allocated = budget.getAllocatedAmount() != null ? budget.getAllocatedAmount() : java.math.BigDecimal.ZERO;
                java.math.BigDecimal committed = budget.getCommittedAmount() != null ? budget.getCommittedAmount() : java.math.BigDecimal.ZERO;
                java.math.BigDecimal spent = budget.getSpentAmount() != null ? budget.getSpentAmount() : java.math.BigDecimal.ZERO;
                java.math.BigDecimal utilization = allocated.compareTo(java.math.BigDecimal.ZERO) > 0
                    ? spent.multiply(java.math.BigDecimal.valueOf(100)).divide(allocated, 2, java.math.RoundingMode.HALF_UP)
                    : java.math.BigDecimal.ZERO;
                return new GapBudgetPayrollDtos.BudgetVarianceRow(budget.getId(), budget.getAcademicYear(),
                    budget.getUnitOrDepartment(), budget.getCategory(), budget.getStatus(),
                    allocated, revisionDelta, committed, spent,
                    allocated.subtract(committed), allocated.subtract(spent), utilization, budget.getCurrency());
            })
            .toList();
        java.math.BigDecimal totalAllocated = rows.stream().map(GapBudgetPayrollDtos.BudgetVarianceRow::allocatedAmount).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalCommitted = rows.stream().map(GapBudgetPayrollDtos.BudgetVarianceRow::committedAmount).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalSpent = rows.stream().map(GapBudgetPayrollDtos.BudgetVarianceRow::spentAmount).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalAvailable = rows.stream().map(GapBudgetPayrollDtos.BudgetVarianceRow::availableAmount).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal overall = totalAllocated.compareTo(java.math.BigDecimal.ZERO) > 0
            ? totalSpent.multiply(java.math.BigDecimal.valueOf(100)).divide(totalAllocated, 2, java.math.RoundingMode.HALF_UP)
            : java.math.BigDecimal.ZERO;
        return new GapBudgetPayrollDtos.BudgetVarianceResponse(rows, totalAllocated, totalCommitted, totalSpent, totalAvailable, overall);
    }

    @Transactional(readOnly = true)
    public List<GapBudgetPayrollDtos.PayrollApprovalResponse> listPayrollApprovals(UUID periodId) {
        UUID inst = TenantContext.requireInstitutionId();
        return payrollApprovals.findByInstitutionIdAndPayrollPeriodIdOrderByDecidedAtDesc(inst, periodId)
            .stream().map(this::toPayrollApprovalResponse).toList();
    }

    @Transactional
    public GapBudgetPayrollDtos.PayrollApprovalResponse createPayrollApproval(
            UUID periodId, GapBudgetPayrollDtos.PayrollApprovalCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        UUID actorId = currentActorId();
        if (actorId == null) {
            throw new IllegalStateException("Authenticated user is required");
        }
        String decision = req.decision().trim().toUpperCase();
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new IllegalArgumentException("Payroll approval decision must be APPROVED or REJECTED");
        }
        PayrollPeriod period = payrollPeriods.findByIdAndInstitutionId(periodId, inst)
            .orElseThrow(() -> new IllegalArgumentException("Payroll period not found"));
        if ("PAID".equals(period.getStatus())) {
            throw new IllegalArgumentException("A paid payroll period cannot be decided");
        }
        PayrollApproval approval = new PayrollApproval(
            periodId, actorId, decision, req.comment() == null ? null : req.comment().trim());
        approval.assignInstitutionId(inst);
        payrollApprovals.save(approval);
        period.changeStatus("APPROVED".equals(decision) ? "APPROVED" : "DRAFT");
        payrollPeriods.save(period);
        audit.record(actorId, "DECIDE_PAYROLL_PERIOD", "PAYROLL_PERIOD", periodId.toString(), decision);
        return toPayrollApprovalResponse(approval);
    }

    @Transactional(readOnly = true)
    public List<GapBudgetPayrollDtos.PayslipResponse> listPayslips() {
        UUID inst = TenantContext.requireInstitutionId();
        return payslips.findByInstitutionIdOrderByCreatedAtDesc(inst).stream()
            .map(this::toPayslipResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<GapBudgetPayrollDtos.PayslipResponse> listPayslipsByPeriod(UUID periodId) {
        UUID inst = TenantContext.requireInstitutionId();
        return payslips.findByInstitutionIdAndPayrollPeriodIdOrderByCreatedAtDesc(inst, periodId).stream()
            .map(this::toPayslipResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<GapBudgetPayrollDtos.PayslipResponse> listPayslipsByStaff(UUID staffAccountId) {
        UUID inst = TenantContext.requireInstitutionId();
        return payslips.findByInstitutionIdAndStaffAccountIdOrderByCreatedAtDesc(inst, staffAccountId).stream()
            .map(this::toPayslipResponse).toList();
    }

    @Transactional
    public GapBudgetPayrollDtos.PayslipResponse createPayslip(GapBudgetPayrollDtos.PayslipCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        PayrollItem item = payrollItems.findById(req.payrollItemId())
            .filter(row -> inst.equals(row.getInstitutionId()))
            .orElseThrow(() -> new IllegalArgumentException("Payroll item not found"));
        if (item.getStaffAccountId() == null) {
            throw new IllegalArgumentException("Payroll item has no staff account");
        }
        String currency = "UGX";
        if (req.payrollPeriodId() != null) {
            PayrollPeriod period = payrollPeriods.findByIdAndInstitutionId(req.payrollPeriodId(), inst)
                .orElseThrow(() -> new IllegalArgumentException("Payroll period not found"));
            currency = period.getCurrency();
        }
        Payslip payslip = new Payslip(
            item.getId(), req.payrollPeriodId(), item.getStaffAccountId(), item.getNetPay(),
            currency, req.pdfStorageKey() == null ? null : req.pdfStorageKey().trim());
        payslip.assignInstitutionId(inst);
        payslips.save(payslip);
        audit.record(currentActorId(), "GENERATE_PAYSLIP", "PAYSLIP",
            payslip.getId().toString(), "Payslip generated for payroll item " + item.getId());
        return toPayslipResponse(payslip);
    }

    private GapBudgetPayrollDtos.BudgetAllocationResponse toBudgetAllocationResponse(BudgetAllocation a) {
        return new GapBudgetPayrollDtos.BudgetAllocationResponse(
            a.getId(), a.getBudgetId(), a.getAcademicYear(), a.getUnitOrDepartment(),
            a.getAllocatedAmount(), a.getCurrency(), a.getStatus(), a.getApprovedBy(), a.getCreatedAt());
    }

    private GapBudgetPayrollDtos.BudgetRevisionResponse toBudgetRevisionResponse(BudgetRevision r) {
        return new GapBudgetPayrollDtos.BudgetRevisionResponse(
            r.getId(), r.getBudgetId(), r.getPreviousAmount(), r.getNewAmount(), r.getReason(),
            r.getRequestedBy(), r.getApprovedBy(), r.getStatus(), r.getCreatedAt());
    }

    private GapBudgetPayrollDtos.PayrollPeriodResponse toPayrollPeriodResponse(PayrollPeriod p) {
        return new GapBudgetPayrollDtos.PayrollPeriodResponse(
            p.getId(), p.getPeriodLabel(), p.getPeriodStart(), p.getPeriodEnd(), p.getPayDate(),
            p.getCurrency(), p.getStatus(), p.getPayrollRunId(), p.getCreatedAt(),
            p.getDisbursementReference(), p.getDisbursedAt(), p.getDisbursedBy());
    }

    private GapBudgetPayrollDtos.PayrollApprovalResponse toPayrollApprovalResponse(PayrollApproval a) {
        return new GapBudgetPayrollDtos.PayrollApprovalResponse(
            a.getId(), a.getPayrollPeriodId(), a.getApproverId(), a.getDecision(), a.getComment(),
            a.getDecidedAt(), a.getCreatedAt());
    }

    private GapBudgetPayrollDtos.PayslipResponse toPayslipResponse(Payslip p) {
        return new GapBudgetPayrollDtos.PayslipResponse(
            p.getId(), p.getPayrollItemId(), p.getPayrollPeriodId(), p.getStaffAccountId(),
            p.getNetPay(), p.getCurrency(), p.getGeneratedAt(), p.getPdfStorageKey(), p.getCreatedAt());
    }
}
