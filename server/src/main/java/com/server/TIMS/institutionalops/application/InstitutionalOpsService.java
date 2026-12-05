package com.server.TIMS.institutionalops.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institutionalops.api.InstitutionalOpsDtos;
import com.server.TIMS.institutionalops.domain.*;
import com.server.TIMS.institutionalops.repository.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class InstitutionalOpsService {
    private final InstitutionalRuleRepository rules;
    private final InstitutionalBudgetRepository budgets;
    private final PayrollRunRepository payrollRuns;
    private final PayrollItemRepository payrollItems;
    private final StaffAppraisalRepository appraisals;
    private final StaffMovementRequestRepository movements;
    private final InstitutionalPolicyRepository policies;
    private final UserAccountRepository users;
    private final AuditService audit;

    public InstitutionalOpsService(
            InstitutionalRuleRepository rules,
            InstitutionalBudgetRepository budgets,
            PayrollRunRepository payrollRuns,
            PayrollItemRepository payrollItems,
            StaffAppraisalRepository appraisals,
            StaffMovementRequestRepository movements,
            InstitutionalPolicyRepository policies,
            UserAccountRepository users,
            AuditService audit) {
        this.rules = rules;
        this.budgets = budgets;
        this.payrollRuns = payrollRuns;
        this.payrollItems = payrollItems;
        this.appraisals = appraisals;
        this.movements = movements;
        this.policies = policies;
        this.users = users;
        this.audit = audit;
    }

    private UUID currentActorId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return null;
        return users.findByEmail(auth.getName()).map(UserAccount::getId).orElse(null);
    }

    @Transactional(readOnly = true)
    public InstitutionalOpsDtos.InstitutionalRulesResponse getRules() {
        UUID inst = TenantContext.requireInstitutionId();
        InstitutionalRule r = rules.findByInstitutionId(inst).orElseGet(() -> {
            InstitutionalRule def = new InstitutionalRule();
            def.assignInstitutionId(inst);
            return def;
        });
        return toRulesResponse(r);
    }

    @Transactional
    public InstitutionalOpsDtos.InstitutionalRulesResponse updateRules(InstitutionalOpsDtos.InstitutionalRulesRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        InstitutionalRule r = rules.findByInstitutionId(inst).orElseGet(() -> {
            InstitutionalRule created = new InstitutionalRule();
            created.assignInstitutionId(inst);
            return created;
        });
        r.update(req.minProbationGpa(), req.maxConsecutiveProbations(), req.maxCreditsPerSemester(),
            req.retakeFeeAmount(), req.lateRegistrationFeeAmount(),
            req.retakeGradePolicy().trim().toUpperCase(),
            req.defermentMaxSemesters(), req.allowSelfProfileUpdate());
        rules.save(r);
        audit.record(currentActorId(), "UPDATE_INSTITUTIONAL_RULES", "INSTITUTIONAL_RULE", r.getId().toString(),
            "Updated institutional rules");
        return toRulesResponse(r);
    }

    @Transactional(readOnly = true)
    public List<InstitutionalOpsDtos.BudgetResponse> listBudgets() {
        UUID inst = TenantContext.requireInstitutionId();
        return budgets.findByInstitutionIdOrderByCreatedAtDesc(inst).stream().map(this::toBudgetResponse).toList();
    }

    @Transactional
    public InstitutionalOpsDtos.BudgetResponse createBudget(InstitutionalOpsDtos.BudgetCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        InstitutionalBudget b = new InstitutionalBudget(
            req.academicYear().trim(), req.unitOrDepartment().trim(),
            req.category().trim(), req.allocatedAmount(), req.currency(), req.notes());
        b.assignInstitutionId(inst);
        budgets.save(b);
        audit.record(currentActorId(), "CREATE_BUDGET", "INSTITUTIONAL_BUDGET", b.getId().toString(), b.getUnitOrDepartment());
        return toBudgetResponse(b);
    }

    @Transactional
    public InstitutionalOpsDtos.BudgetResponse updateBudget(UUID id, InstitutionalOpsDtos.BudgetUpdateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        InstitutionalBudget b = budgets.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Budget not found"));
        b.updateStatus(req.status().trim().toUpperCase(), req.spentAmount());
        budgets.save(b);
        audit.record(currentActorId(), "UPDATE_BUDGET", "INSTITUTIONAL_BUDGET", id.toString(), b.getStatus());
        return toBudgetResponse(b);
    }

    @Transactional(readOnly = true)
    public List<InstitutionalOpsDtos.PayrollRunResponse> listPayrollRuns() {
        UUID inst = TenantContext.requireInstitutionId();
        return payrollRuns.findByInstitutionIdOrderByPayDateDesc(inst).stream().map(this::toPayrollRunResponse).toList();
    }

    @Transactional
    public InstitutionalOpsDtos.PayrollRunResponse createPayrollRun(InstitutionalOpsDtos.PayrollRunCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        PayrollRun run = new PayrollRun(req.periodLabel().trim(), req.payDate(), req.currency());
        run.assignInstitutionId(inst);
        payrollRuns.save(run);
        audit.record(currentActorId(), "CREATE_PAYROLL_RUN", "PAYROLL_RUN", run.getId().toString(), run.getPeriodLabel());
        return toPayrollRunResponse(run);
    }

    @Transactional
    public InstitutionalOpsDtos.PayrollRunResponse updatePayrollRunStatus(UUID id, String status) {
        UUID inst = TenantContext.requireInstitutionId();
        PayrollRun run = payrollRuns.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Payroll run not found"));
        String normalized = status.trim().toUpperCase();
        if ("APPROVED".equals(normalized) || "PAID".equals(normalized)) {
            if (payrollItems.findByInstitutionIdAndPayrollRunIdOrderByStaffNameAsc(inst, id).isEmpty()
                || run.getTotalNet().compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Cannot approve or pay an empty payroll run with zero net pay");
            }
        }
        run.setStatus(normalized);
        payrollRuns.save(run);
        audit.record(currentActorId(), "UPDATE_PAYROLL_RUN", "PAYROLL_RUN", id.toString(), run.getStatus());
        return toPayrollRunResponse(run);
    }

    @Transactional(readOnly = true)
    public List<InstitutionalOpsDtos.PayrollItemResponse> listPayrollItems(UUID runId) {
        UUID inst = TenantContext.requireInstitutionId();
        return payrollItems.findByInstitutionIdAndPayrollRunIdOrderByStaffNameAsc(inst, runId).stream()
            .map(this::toPayrollItemResponse).toList();
    }

    @Transactional
    public InstitutionalOpsDtos.PayrollItemResponse addPayrollItem(UUID runId, InstitutionalOpsDtos.PayrollItemCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        PayrollRun run = payrollRuns.findByIdAndInstitutionId(runId, inst)
            .orElseThrow(() -> new IllegalArgumentException("Payroll run not found"));
        PayrollItem item = new PayrollItem(
            runId, req.staffName().trim(), req.staffNumber().trim(),
            req.basicSalary(), req.allowances(), req.deductions());
        item.assignInstitutionId(inst);
        payrollItems.save(item);
        BigDecimal gross = item.getBasicSalary().add(item.getAllowances());
        run.addItemTotals(gross, item.getDeductions(), item.getNetPay());
        payrollRuns.save(run);
        return toPayrollItemResponse(item);
    }

    @Transactional(readOnly = true)
    public List<InstitutionalOpsDtos.StaffAppraisalResponse> listAppraisals() {
        UUID inst = TenantContext.requireInstitutionId();
        return appraisals.findByInstitutionIdOrderByCreatedAtDesc(inst).stream().map(this::toAppraisalResponse).toList();
    }

    @Transactional
    public InstitutionalOpsDtos.StaffAppraisalResponse createAppraisal(InstitutionalOpsDtos.StaffAppraisalCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        StaffAppraisal a = new StaffAppraisal(
            req.staffName().trim(), req.staffNumber().trim(), req.reviewPeriod().trim(),
            req.objectivesSummary().trim(), req.score(), req.rating().trim(), req.reviewerNotes());
        a.assignInstitutionId(inst);
        appraisals.save(a);
        audit.record(currentActorId(), "CREATE_APPRAISAL", "STAFF_APPRAISAL", a.getId().toString(), a.getStaffNumber());
        return toAppraisalResponse(a);
    }

    @Transactional
    public InstitutionalOpsDtos.StaffAppraisalResponse approveAppraisal(UUID id) {
        UUID inst = TenantContext.requireInstitutionId();
        StaffAppraisal a = appraisals.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Staff appraisal not found"));
        a.setStatus("APPROVED");
        appraisals.save(a);
        return toAppraisalResponse(a);
    }

    @Transactional(readOnly = true)
    public List<InstitutionalOpsDtos.StaffMovementResponse> listMovements() {
        UUID inst = TenantContext.requireInstitutionId();
        return movements.findByInstitutionIdOrderByCreatedAtDesc(inst).stream().map(this::toMovementResponse).toList();
    }

    @Transactional
    public InstitutionalOpsDtos.StaffMovementResponse createMovement(InstitutionalOpsDtos.StaffMovementCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        StaffMovementRequest m = new StaffMovementRequest(
            req.staffName().trim(), req.staffNumber().trim(),
            req.requestType().trim().toUpperCase(), req.currentRoleOrUnit().trim(),
            req.targetRoleOrUnit().trim(), req.reason().trim());
        m.assignInstitutionId(inst);
        movements.save(m);
        audit.record(currentActorId(), "CREATE_STAFF_MOVEMENT", "STAFF_MOVEMENT", m.getId().toString(), m.getRequestType());
        return toMovementResponse(m);
    }

    @Transactional
    public InstitutionalOpsDtos.StaffMovementResponse decideMovement(UUID id, InstitutionalOpsDtos.StaffMovementDecisionRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        StaffMovementRequest m = movements.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Staff movement request not found"));
        m.decide(req.status().trim().toUpperCase(), req.decisionNotes());
        movements.save(m);
        audit.record(currentActorId(), "DECIDE_STAFF_MOVEMENT", "STAFF_MOVEMENT", id.toString(), m.getStatus());
        return toMovementResponse(m);
    }

    @Transactional(readOnly = true)
    public List<InstitutionalOpsDtos.PolicyResponse> listPolicies() {
        UUID inst = TenantContext.requireInstitutionId();
        return policies.findByInstitutionIdOrderByCreatedAtDesc(inst).stream().map(this::toPolicyResponse).toList();
    }

    @Transactional
    public InstitutionalOpsDtos.PolicyResponse createPolicy(InstitutionalOpsDtos.PolicyCreateRequest req) {
        UUID inst = TenantContext.requireInstitutionId();
        InstitutionalPolicy p = new InstitutionalPolicy(
            req.policyCode().trim(), req.title().trim(), req.category().trim(),
            req.versionNumber(), req.effectiveDate(), req.summary().trim());
        p.assignInstitutionId(inst);
        policies.save(p);
        audit.record(currentActorId(), "CREATE_POLICY", "INSTITUTIONAL_POLICY", p.getId().toString(), p.getPolicyCode());
        return toPolicyResponse(p);
    }

    @Transactional
    public InstitutionalOpsDtos.PolicyResponse updatePolicyStatus(UUID id, String status) {
        UUID inst = TenantContext.requireInstitutionId();
        InstitutionalPolicy p = policies.findByIdAndInstitutionId(id, inst)
            .orElseThrow(() -> new IllegalArgumentException("Policy not found"));
        p.setStatus(status.trim().toUpperCase());
        policies.save(p);
        audit.record(currentActorId(), "UPDATE_POLICY_STATUS", "INSTITUTIONAL_POLICY", id.toString(), p.getStatus());
        return toPolicyResponse(p);
    }

    private InstitutionalOpsDtos.InstitutionalRulesResponse toRulesResponse(InstitutionalRule r) {
        return new InstitutionalOpsDtos.InstitutionalRulesResponse(
            r.getId(), r.getMinProbationGpa(), r.getMaxConsecutiveProbations(),
            r.getMaxCreditsPerSemester(), r.getRetakeFeeAmount(), r.getLateRegistrationFeeAmount(),
            r.getRetakeGradePolicy(),
            r.getDefermentMaxSemesters(), r.isAllowSelfProfileUpdate(), r.getUpdatedAt());
    }

    private InstitutionalOpsDtos.BudgetResponse toBudgetResponse(InstitutionalBudget b) {
        return new InstitutionalOpsDtos.BudgetResponse(
            b.getId(), b.getAcademicYear(), b.getUnitOrDepartment(), b.getCategory(),
            b.getAllocatedAmount(), b.getCommittedAmount(), b.getSpentAmount(),
            b.getCurrency(), b.getStatus(), b.getNotes(), b.getCreatedAt());
    }

    private InstitutionalOpsDtos.PayrollRunResponse toPayrollRunResponse(PayrollRun r) {
        return new InstitutionalOpsDtos.PayrollRunResponse(
            r.getId(), r.getPeriodLabel(), r.getPayDate(), r.getTotalGross(),
            r.getTotalDeductions(), r.getTotalNet(), r.getCurrency(), r.getStatus(), r.getCreatedAt());
    }

    private InstitutionalOpsDtos.PayrollItemResponse toPayrollItemResponse(PayrollItem i) {
        return new InstitutionalOpsDtos.PayrollItemResponse(
            i.getId(), i.getPayrollRunId(), i.getStaffName(), i.getStaffNumber(),
            i.getBasicSalary(), i.getAllowances(), i.getDeductions(), i.getNetPay(),
            i.getStatus(), i.getCreatedAt(), i.getPayeAmount(), i.getPensionAmount(),
            i.getHealthAmount(), i.getOvertimeAllowance(), i.getTeachingAllowance());
    }

    private InstitutionalOpsDtos.StaffAppraisalResponse toAppraisalResponse(StaffAppraisal a) {
        return new InstitutionalOpsDtos.StaffAppraisalResponse(
            a.getId(), a.getStaffName(), a.getStaffNumber(), a.getReviewPeriod(),
            a.getObjectivesSummary(), a.getScore(), a.getRating(),
            a.getReviewerNotes(), a.getStatus(), a.getCreatedAt());
    }

    private InstitutionalOpsDtos.StaffMovementResponse toMovementResponse(StaffMovementRequest m) {
        return new InstitutionalOpsDtos.StaffMovementResponse(
            m.getId(), m.getStaffName(), m.getStaffNumber(), m.getRequestType(),
            m.getCurrentRoleOrUnit(), m.getTargetRoleOrUnit(), m.getReason(),
            m.getStatus(), m.getDecisionNotes(), m.getCreatedAt());
    }

    private InstitutionalOpsDtos.PolicyResponse toPolicyResponse(InstitutionalPolicy p) {
        return new InstitutionalOpsDtos.PolicyResponse(
            p.getId(), p.getPolicyCode(), p.getTitle(), p.getCategory(),
            p.getVersionNumber(), p.getEffectiveDate(), p.getSummary(),
            p.getStatus(), p.getCreatedAt());
    }
}
