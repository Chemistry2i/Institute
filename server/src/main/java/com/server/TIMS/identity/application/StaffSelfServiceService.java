package com.server.TIMS.identity.application;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.server.TIMS.identity.domain.StaffContract;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffContractRepository;
import com.server.TIMS.identity.repository.StaffLeaveBalanceRepository;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.StaffWorkloadAssignmentRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institutionalops.domain.PayrollItem;
import com.server.TIMS.institutionalops.domain.PayrollRun;
import com.server.TIMS.institutionalops.repository.PayrollItemRepository;
import com.server.TIMS.institutionalops.repository.PayrollRunRepository;
import com.server.TIMS.institutionalops.repository.StaffAppraisalRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
public class StaffSelfServiceService {
    private final UserAccountRepository users;
    private final StaffProfileRepository profiles;
    private final StaffContractRepository contracts;
    private final StaffLeaveBalanceRepository leaveBalances;
    private final StaffWorkloadAssignmentRepository workloads;
    private final StaffAppraisalRepository appraisals;
    private final PayrollItemRepository payrollItems;
    private final PayrollRunRepository payrollRuns;

    public StaffSelfServiceService(
        UserAccountRepository users, StaffProfileRepository profiles, StaffContractRepository contracts,
        StaffLeaveBalanceRepository leaveBalances, StaffWorkloadAssignmentRepository workloads,
        StaffAppraisalRepository appraisals, PayrollItemRepository payrollItems, PayrollRunRepository payrollRuns
    ) {
        this.users = users;
        this.profiles = profiles;
        this.contracts = contracts;
        this.leaveBalances = leaveBalances;
        this.workloads = workloads;
        this.appraisals = appraisals;
        this.payrollItems = payrollItems;
        this.payrollRuns = payrollRuns;
    }

    @Transactional(readOnly = true)
    public SelfServiceResponse overview() {
        UUID institutionId = TenantContext.requireInstitutionId();
        UserAccount account = currentAccount(institutionId);
        StaffProfile profile = profiles.findByAccountIdAndInstitutionId(account.getId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        List<ContractResponse> contractRows = contracts
            .findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(institutionId, account.getId()).stream()
            .map(contract -> new ContractResponse(contract.getId(), contract.getContractType(), contract.getReference(),
                contract.getStartsOn(), contract.getEndsOn(), contract.getProbationEndsOn(), contract.getStatus().name()))
            .toList();
        List<LeaveBalanceResponse> balances = leaveBalances
            .findAllByInstitutionIdAndAccountIdOrderByLeaveYearDesc(institutionId, account.getId()).stream()
            .map(balance -> new LeaveBalanceResponse(balance.getLeaveYear(), balance.getAnnualAllowanceDays(),
                balance.getCarryOverDays()))
            .toList();
        List<WorkloadResponse> workloadRows = workloads
            .findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(institutionId, account.getId()).stream()
            .map(workload -> new WorkloadResponse(workload.getAssignmentTitle(), workload.getWorkloadHours(),
                workload.getStartsOn(), workload.getEndsOn(), workload.isActive()))
            .toList();
        List<AppraisalResponse> appraisalRows = appraisals
            .findByInstitutionIdAndStaffNumberOrderByCreatedAtDesc(institutionId, profile.getEmployeeNumber()).stream()
            .map(appraisal -> new AppraisalResponse(appraisal.getReviewPeriod(), appraisal.getScore(),
                appraisal.getRating(), appraisal.getStatus(), appraisal.getCreatedAt()))
            .toList();
        List<PayslipSummary> payslips = payrollItems
            .findByInstitutionIdAndStaffAccountIdOrderByCreatedAtDesc(institutionId, account.getId()).stream()
            .filter(item -> payrollRuns.findByIdAndInstitutionId(item.getPayrollRunId(), institutionId)
                .map(run -> "PAID".equals(run.getStatus())).orElse(false))
            .map(item -> payrollRuns.findByIdAndInstitutionId(item.getPayrollRunId(), institutionId)
                .map(run -> new PayslipSummary(run.getId(), run.getPeriodLabel(), run.getPayDate(),
                    item.getNetPay(), run.getCurrency())).orElse(null))
            .filter(java.util.Objects::nonNull).toList();
        return new SelfServiceResponse(profile.getEmployeeNumber(), account.getFirstName(), account.getLastName(),
            profile.getJobTitle(), profile.getDepartment(), contractRows, balances, workloadRows, appraisalRows, payslips);
    }

    @Transactional(readOnly = true)
    public PdfPayslip payslip(UUID runId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UserAccount account = currentAccount(institutionId);
        PayrollRun run = payrollRuns.findByIdAndInstitutionId(runId, institutionId)
            .filter(candidate -> "PAID".equals(candidate.getStatus()))
            .orElseThrow(() -> new IllegalArgumentException("Paid payslip not found"));
        PayrollItem item = payrollItems.findByInstitutionIdAndStaffAccountIdOrderByCreatedAtDesc(
                institutionId, account.getId()).stream()
            .filter(candidate -> runId.equals(candidate.getPayrollRunId()))
            .findFirst().orElseThrow(() -> new IllegalArgumentException("Paid payslip not found"));
        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter.getInstance(document, output);
            document.open();
            document.add(new Paragraph("PAYSLIP", new Font(Font.HELVETICA, 18, Font.BOLD)));
            document.add(new Paragraph("Pay period: " + run.getPeriodLabel()));
            document.add(new Paragraph("Pay date: " + run.getPayDate()));
            document.add(new Paragraph("Staff: " + item.getStaffName() + " (" + item.getStaffNumber() + ")"));
            document.add(new Paragraph("Currency: " + run.getCurrency()));
            document.add(new Paragraph("Basic salary: " + item.getBasicSalary()));
            document.add(new Paragraph("Fixed and other allowances: " + item.getAllowances()));
            document.add(new Paragraph("Overtime allowance: " + item.getOvertimeAllowance()));
            document.add(new Paragraph("Teaching allowance: " + item.getTeachingAllowance()));
            document.add(new Paragraph("PAYE: " + item.getPayeAmount()));
            document.add(new Paragraph("Pension/NSSF: " + item.getPensionAmount()));
            document.add(new Paragraph("Health contribution: " + item.getHealthAmount()));
            document.add(new Paragraph("Other deductions: " + item.getDeductions()
                .subtract(item.getPayeAmount()).subtract(item.getPensionAmount()).subtract(item.getHealthAmount())));
            document.add(new Paragraph("Total deductions: " + item.getDeductions()));
            document.add(new Paragraph("NET PAY: " + item.getNetPay(), new Font(Font.HELVETICA, 14, Font.BOLD)));
            document.close();
            return new PdfPayslip("payslip-" + run.getPeriodLabel().replaceAll("[^A-Za-z0-9_-]", "_") + ".pdf",
                output.toByteArray());
        } catch (Exception exception) {
            throw new IllegalStateException("Payslip PDF could not be generated", exception);
        }
    }

    private UserAccount currentAccount(UUID institutionId) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) {
            throw new IllegalArgumentException("Authenticated staff account is required");
        }
        return users.findByEmailIgnoreCaseAndInstitutionId(authentication.getName(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff account not found"));
    }

    public record SelfServiceResponse(String employeeNumber, String firstName, String lastName, String jobTitle,
        String department, List<ContractResponse> contracts, List<LeaveBalanceResponse> leaveBalances,
        List<WorkloadResponse> workloads, List<AppraisalResponse> appraisals, List<PayslipSummary> payslips) {}
    public record ContractResponse(UUID id, String type, String reference, LocalDate startsOn, LocalDate endsOn,
        LocalDate probationEndsOn, String status) {}
    public record LeaveBalanceResponse(int year, java.math.BigDecimal annualDays, java.math.BigDecimal carryOverDays) {}
    public record WorkloadResponse(String title, java.math.BigDecimal hours, LocalDate startsOn, LocalDate endsOn, boolean active) {}
    public record AppraisalResponse(String period, int score, String rating, String status, java.time.Instant createdAt) {}
    public record PayslipSummary(UUID payrollRunId, String period, LocalDate payDate, java.math.BigDecimal netPay, String currency) {}
    public record PdfPayslip(String fileName, byte[] content) {}
}
