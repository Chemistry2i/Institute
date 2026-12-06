package com.server.TIMS.institutionalops.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.StaffProfile;
import com.server.TIMS.identity.domain.StaffContract;
import com.server.TIMS.identity.domain.ContractStatus;
import com.server.TIMS.identity.repository.StaffContractRepository;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.institutionalops.api.InstitutionalOpsDtos;
import com.server.TIMS.institutionalops.domain.PayrollItem;
import com.server.TIMS.institutionalops.domain.PayrollRun;
import com.server.TIMS.institutionalops.domain.StaffPayrollProfile;
import com.server.TIMS.institutionalops.repository.PayrollItemRepository;
import com.server.TIMS.institutionalops.repository.PayrollRunRepository;
import com.server.TIMS.institutionalops.repository.StaffPayrollProfileRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.time.LocalDate;
import java.time.YearMonth;

@Service
public class PayrollCalculationService {
    private final PayrollRunRepository runs;
    private final PayrollItemRepository items;
    private final StaffProfileRepository profiles;
    private StaffContractRepository contracts;
    private final UserAccountRepository users;
    private final AuditService audit;
    private final StaffPayrollProfileRepository payrollProfiles;
    private final List<PayeBand> payeBands;
    private final BigDecimal pensionRate;
    private final BigDecimal healthRate;
    private final BigDecimal overtimeMultiplier;

    public PayrollCalculationService(
        PayrollRunRepository runs, PayrollItemRepository items, StaffProfileRepository profiles,
        UserAccountRepository users, AuditService audit, StaffPayrollProfileRepository payrollProfiles,
        @Value("${app.payroll.paye-bands:235000:0,335000:0.1,410000:0.2,2147483647:0.3}") String bands,
        @Value("${app.payroll.employee-pension-rate:0.05}") BigDecimal pensionRate,
        @Value("${app.payroll.health-insurance-rate:0}") BigDecimal healthRate,
        @Value("${app.payroll.overtime-multiplier:1.5}") BigDecimal overtimeMultiplier
    ) {
        this.runs = runs;
        this.items = items;
        this.profiles = profiles;
        this.users = users;
        this.audit = audit;
        this.payrollProfiles = payrollProfiles;
        this.payeBands = parseBands(bands);
        this.pensionRate = validateRate(pensionRate, "pension");
        this.healthRate = validateRate(healthRate, "health");
        this.overtimeMultiplier = validateNonNegative(overtimeMultiplier, "overtime multiplier");
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setStaffContractRepository(StaffContractRepository contracts) {
        this.contracts = contracts;
    }

    @Transactional(readOnly = true)
    public List<InstitutionalOpsDtos.PayrollProfileResponse> payrollProfiles() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return payrollProfiles.findAllByInstitutionIdOrderByAccountIdAsc(institutionId).stream()
            .map(profile -> payrollProfileResponse(profile, institutionId)).toList();
    }

    @Transactional
    public InstitutionalOpsDtos.PayrollProfileResponse configurePayrollProfile(UUID accountId,
        InstitutionalOpsDtos.PayrollProfileRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        StaffProfile staff = profiles.findByAccountIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        if (users.findByIdAndInstitutionId(accountId, institutionId).isEmpty()) {
            throw new IllegalArgumentException("Staff account not found");
        }
        BigDecimal basic = money(request.basicSalary());
        BigDecimal allowances = money(nonNegative(request.fixedAllowances(), "Allowances"));
        BigDecimal overtimeRate = money(nonNegative(request.overtimeHourlyRate(), "Overtime rate"));
        BigDecimal teaching = money(nonNegative(request.teachingAllowance(), "Teaching allowance"));
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        UUID actorId = authentication == null ? null
            : users.findByEmailIgnoreCaseAndInstitutionId(authentication.getName(), institutionId)
                .map(user -> user.getId()).orElse(null);
        if (actorId == null) throw new IllegalStateException("Authenticated payroll administrator account not found");
        StaffPayrollProfile profile = payrollProfiles.findByInstitutionIdAndAccountId(institutionId, accountId)
            .orElseGet(() -> {
                StaffPayrollProfile created = new StaffPayrollProfile(accountId, basic, allowances,
                    overtimeRate, teaching, request.currency().trim().toUpperCase(java.util.Locale.ROOT), actorId);
                created.assignInstitutionId(institutionId);
                return created;
            });
        profile.update(basic, allowances, overtimeRate, teaching,
            request.currency().trim().toUpperCase(java.util.Locale.ROOT), request.active(), actorId);
        payrollProfiles.save(profile);
        audit.record(actorId, "CONFIGURE_PAYROLL_PROFILE", "STAFF_PAYROLL_PROFILE", accountId.toString(),
            "Monthly payroll compensation profile updated");
        return payrollProfileResponse(profile, institutionId);
    }

    @Transactional
    public void generateMonthlyFor(UUID institutionId, YearMonth period, LocalDate payDate) {
        String periodLabel = period.toString();
        if (runs.existsByInstitutionIdAndPeriodLabel(institutionId, periodLabel)) return;
        List<StaffPayrollProfile> profilesForInstitution = payrollProfiles
            .findAllByInstitutionIdAndActiveTrue(institutionId).stream()
            .filter(profile -> profiles.findByAccountIdAndInstitutionId(profile.getAccountId(), institutionId)
                .map(staff -> staff.getEmploymentStatus()
                    == com.server.TIMS.identity.domain.StaffEmploymentStatus.ACTIVE)
                .orElse(false))
            .filter(profile -> hasValidContract(profile.getAccountId(), institutionId, payDate))
            .filter(profile -> users.findByIdAndInstitutionId(profile.getAccountId(), institutionId)
                .map(account -> account.isActive())
                .orElse(false))
            .toList();
        if (profilesForInstitution.isEmpty()) return;
        String currency = profilesForInstitution.getFirst().getCurrency();
        if (profilesForInstitution.stream().anyMatch(profile -> !currency.equals(profile.getCurrency()))) {
            throw new IllegalStateException("Monthly payroll profiles must use one institution currency");
        }
        PayrollRun run = new PayrollRun(periodLabel, payDate, currency);
        run.assignInstitutionId(institutionId);
        run = runs.save(run);
        for (StaffPayrollProfile profile : profilesForInstitution) {
            calculateItem(run, new InstitutionalOpsDtos.PayrollStaffInput(profile.getAccountId(),
                profile.getBasicSalary(), profile.getFixedAllowances(), BigDecimal.ZERO,
                profile.getOvertimeHourlyRate(), profile.getTeachingAllowance(), BigDecimal.ZERO), institutionId);
        }
        audit.recordForInstitution(institutionId, null, "MONTHLY_PAYROLL_CALCULATED",
            "PAYROLL_RUN", run.getId().toString(), "Monthly payroll calculated for " + periodLabel);
    }

    @Transactional
    public List<InstitutionalOpsDtos.PayrollItemResponse> calculate(
        UUID runId, InstitutionalOpsDtos.PayrollCalculationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        PayrollRun run = runs.findByIdAndInstitutionId(runId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Payroll run not found"));
        if (!"DRAFT".equals(run.getStatus())) {
            throw new IllegalArgumentException("Payroll can only be calculated for a draft run");
        }
        if (request.staff().isEmpty()) throw new IllegalArgumentException("At least one staff member is required");
        long distinctStaff = request.staff().stream().map(InstitutionalOpsDtos.PayrollStaffInput::accountId)
            .distinct().count();
        if (distinctStaff != request.staff().size()) {
            throw new IllegalArgumentException("Each staff member may appear only once in a payroll calculation");
        }

        List<InstitutionalOpsDtos.PayrollItemResponse> result = request.staff().stream()
            .sorted(Comparator.comparing(input -> input.accountId().toString()))
            .map(input -> calculateItem(run, input, institutionId))
            .toList();
        audit.record(actorId(), "CALCULATE_PAYROLL", "PAYROLL_RUN", runId.toString(),
            "Calculated payroll for " + result.size() + " staff member(s)");
        return result;
    }

    private InstitutionalOpsDtos.PayrollItemResponse calculateItem(
        PayrollRun run, InstitutionalOpsDtos.PayrollStaffInput input, UUID institutionId) {
        StaffProfile profile = profiles.findByAccountIdAndInstitutionId(input.accountId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        if (profile.getEmploymentStatus() != com.server.TIMS.identity.domain.StaffEmploymentStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active staff may be included in payroll");
        }
        if (!hasValidContract(input.accountId(), institutionId, run.getPayDate())) {
            throw new IllegalArgumentException("Staff must have an accepted, active contract on the payroll pay date");
        }
        var account = users.findByIdAndInstitutionId(input.accountId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff account not found"));
        if (!account.isActive()) {
            throw new IllegalArgumentException("Staff account must be activated before payroll eligibility");
        }
        if (items.findByInstitutionIdAndPayrollRunIdOrderByStaffNameAsc(institutionId, run.getId()).stream()
            .anyMatch(existing -> input.accountId().equals(existing.getStaffAccountId()))) {
            throw new IllegalArgumentException("A payroll item already exists for staff member " + profile.getEmployeeNumber());
        }

        BigDecimal basic = money(nonNegative(input.basicSalary(), "Basic salary"));
        BigDecimal fixedAllowances = money(nonNegative(input.fixedAllowances(), "Allowances"));
        BigDecimal hours = nonNegative(input.overtimeHours(), "Overtime hours");
        BigDecimal hourlyRate = nonNegative(input.overtimeHourlyRate(), "Overtime rate");
        BigDecimal teaching = money(nonNegative(input.teachingAllowance(), "Teaching allowance"));
        BigDecimal otherDeductions = money(nonNegative(input.otherDeductions(), "Other deductions"));
        BigDecimal overtime = money(hours.multiply(hourlyRate).multiply(overtimeMultiplier));
        BigDecimal gross = basic.add(fixedAllowances).add(overtime).add(teaching);
        BigDecimal paye = progressivePaye(gross);
        BigDecimal pension = money(basic.multiply(pensionRate));
        BigDecimal health = money(gross.multiply(healthRate));
        BigDecimal deductions = otherDeductions.add(paye).add(pension).add(health);
        if (deductions.compareTo(gross) > 0) {
            throw new IllegalArgumentException("Deductions cannot exceed gross pay for " + profile.getEmployeeNumber());
        }
        BigDecimal aggregateAllowances = fixedAllowances.add(overtime).add(teaching);
        PayrollItem item = new PayrollItem(run.getId(), input.accountId(),
            account.getFirstName() + " " + account.getLastName(), profile.getEmployeeNumber(),
            basic, aggregateAllowances, deductions, paye, pension, health, overtime, teaching);
        item.assignInstitutionId(institutionId);
        item = items.save(item);
        run.addItemTotals(gross, deductions, gross.subtract(deductions));
        runs.save(run);
        return response(item);
    }

    private boolean hasValidContract(UUID accountId, UUID institutionId, LocalDate payrollDate) {
        if (contracts == null) return false;
        return contracts.findAllByInstitutionIdAndAccountIdOrderByStartsOnDesc(institutionId, accountId).stream()
            .anyMatch(contract -> contract.getStatus() == ContractStatus.ACTIVE
                && !contract.getStartsOn().isAfter(payrollDate)
                && (contract.getEndsOn() == null || !contract.getEndsOn().isBefore(payrollDate)));
    }

    private BigDecimal progressivePaye(BigDecimal taxableGross) {
        BigDecimal lower = BigDecimal.ZERO;
        BigDecimal tax = BigDecimal.ZERO;
        for (int index = 0; index < payeBands.size(); index++) {
            PayeBand band = payeBands.get(index);
            BigDecimal upper = index == payeBands.size() - 1
                ? taxableGross.max(band.upperBound()) : band.upperBound();
            if (taxableGross.compareTo(lower) > 0) {
                BigDecimal taxableInBand = taxableGross.min(upper).subtract(lower).max(BigDecimal.ZERO);
                tax = tax.add(taxableInBand.multiply(band.rate()));
            }
            if (taxableGross.compareTo(upper) <= 0) break;
            lower = upper;
        }
        return money(tax);
    }

    private List<PayeBand> parseBands(String value) {
        if (value == null || value.isBlank()) return List.of(new PayeBand(new BigDecimal("2147483647"), BigDecimal.ZERO));
        List<PayeBand> parsed = java.util.Arrays.stream(value.split(","))
            .map(token -> {
                String[] parts = token.trim().split(":");
                if (parts.length != 2) throw new IllegalArgumentException("PAYE bands must use upper-bound:rate entries");
                BigDecimal upper = new BigDecimal(parts[0]);
                BigDecimal rate = validateRate(new BigDecimal(parts[1]), "PAYE");
                if (upper.signum() <= 0) throw new IllegalArgumentException("PAYE thresholds must be positive");
                return new PayeBand(upper, rate);
            }).sorted(Comparator.comparing(PayeBand::upperBound)).toList();
        if (parsed.isEmpty()) throw new IllegalArgumentException("At least one PAYE band is required");
        return parsed;
    }

    private BigDecimal validateRate(BigDecimal rate, String name) {
        if (rate == null || rate.signum() < 0 || rate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("Configured " + name + " rate must be between 0 and 1");
        }
        return rate;
    }

    private BigDecimal validateNonNegative(BigDecimal value, String name) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException("Configured " + name + " must be non-negative");
        }
        return value;
    }

    private BigDecimal nonNegative(BigDecimal amount, String name) {
        BigDecimal value = amount == null ? BigDecimal.ZERO : amount;
        if (value.signum() < 0) throw new IllegalArgumentException(name + " cannot be negative");
        return value;
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private UUID actorId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) return null;
        return users.findByEmailIgnoreCase(auth.getName()).map(user -> user.getId()).orElse(null);
    }

    private InstitutionalOpsDtos.PayrollItemResponse response(PayrollItem item) {
        return new InstitutionalOpsDtos.PayrollItemResponse(item.getId(), item.getPayrollRunId(),
            item.getStaffName(), item.getStaffNumber(), item.getBasicSalary(), item.getAllowances(),
            item.getDeductions(), item.getNetPay(), item.getStatus(), item.getCreatedAt(),
            item.getPayeAmount(), item.getPensionAmount(), item.getHealthAmount(),
            item.getOvertimeAllowance(), item.getTeachingAllowance());
    }

    private InstitutionalOpsDtos.PayrollProfileResponse payrollProfileResponse(
        StaffPayrollProfile profile, UUID institutionId) {
        StaffProfile staff = profiles.findByAccountIdAndInstitutionId(profile.getAccountId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile not found"));
        var account = users.findByIdAndInstitutionId(profile.getAccountId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Staff account not found"));
        return new InstitutionalOpsDtos.PayrollProfileResponse(profile.getAccountId(), staff.getEmployeeNumber(),
            account.getFirstName() + " " + account.getLastName(), profile.getBasicSalary(),
            profile.getFixedAllowances(), profile.getOvertimeHourlyRate(), profile.getTeachingAllowance(),
            profile.getCurrency(), profile.isActive(), profile.getUpdatedAt());
    }

    private record PayeBand(BigDecimal upperBound, BigDecimal rate) {}
}
