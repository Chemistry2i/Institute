package com.server.TIMS.finance.application;

import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.academic.application.StudyYearCalculator;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.finance.domain.*;
import com.server.TIMS.finance.repository.*;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.lifecycle.domain.FinancialHold;
import com.server.TIMS.lifecycle.domain.PaymentPlanInstalment;
import com.server.TIMS.lifecycle.repository.FinancialHoldRepository;
import com.server.TIMS.lifecycle.repository.PaymentPlanInstalmentRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.enterprise.domain.FxRate;
import com.server.TIMS.enterprise.repository.FxRateRepository;
import com.server.TIMS.finance.repository.SponsorshipAllocationRepository;
import com.server.TIMS.finance.repository.SponsorshipRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import com.server.TIMS.student.domain.SponsorConsentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.repository.StudentSponsorRelationshipRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class FinanceService {
    private final FeeScheduleRepository feeSchedules;
    private final FeeScheduleItemRepository feeItems;
    private final InvoiceRepository invoices;
    private final InvoiceLineRepository invoiceLines;
    private final PaymentReceiptRepository payments;
    private final PaymentAllocationRepository allocations;
    private final PaymentReversalRepository reversals;
    private final LedgerEntryRepository ledger;
    private final FinanceAdjustmentRepository adjustments;
    private final RefundRequestRepository refunds;
    private final ReconciliationBatchRepository batches;
    private final ReconciliationItemRepository reconciliationItems;
    private final ReconciliationImportSkipRepository reconciliationImportSkips;
    private final StudentRepository students;
    private final AcademicPeriodRepository periods;
    private final ProgrammeRepository programmes;
    private final AuditService audit;
    private final UserAccountRepository userAccounts;
    private final StudentSponsorRelationshipRepository sponsorRelationships;
    private final FinancialHoldRepository financialHolds;
    private final PaymentPlanInstalmentRepository planInstalments;
    private CourseUnitRepository courseUnits;

    @org.springframework.beans.factory.annotation.Autowired
    public FinanceService(FeeScheduleRepository feeSchedules, FeeScheduleItemRepository feeItems,
                          InvoiceRepository invoices, InvoiceLineRepository invoiceLines,
                          PaymentReceiptRepository payments, PaymentAllocationRepository allocations,
                          PaymentReversalRepository reversals,
                          LedgerEntryRepository ledger, FinanceAdjustmentRepository adjustments,
                          RefundRequestRepository refunds, ReconciliationBatchRepository batches,
                          ReconciliationItemRepository reconciliationItems,
                          ReconciliationImportSkipRepository reconciliationImportSkips, StudentRepository students,
                          AcademicPeriodRepository periods, ProgrammeRepository programmes, AuditService audit,
                          UserAccountRepository userAccounts, StudentSponsorRelationshipRepository sponsorRelationships,
                          FinancialHoldRepository financialHolds,
                          PaymentPlanInstalmentRepository planInstalments) {
        this.feeSchedules=feeSchedules; this.feeItems=feeItems; this.invoices=invoices; this.invoiceLines=invoiceLines;
        this.payments=payments; this.allocations=allocations; this.reversals=reversals; this.ledger=ledger; this.adjustments=adjustments;
        this.refunds=refunds; this.batches=batches; this.reconciliationItems=reconciliationItems;
        this.reconciliationImportSkips=reconciliationImportSkips; this.students=students;
        this.periods=periods; this.programmes=programmes; this.audit=audit;
        this.userAccounts=userAccounts; this.sponsorRelationships=sponsorRelationships;
        this.financialHolds=financialHolds;
        this.planInstalments=planInstalments;
    }
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setCourseUnits(CourseUnitRepository courseUnits) {
        this.courseUnits = courseUnits;
    }

    @Transactional
    public FinanceDtos.FeeScheduleResponse createFeeSchedule(FinanceDtos.FeeScheduleRequest request) {
        UUID tenant=TenantContext.requireInstitutionId();
        if(feeSchedules.existsByInstitutionIdAndCodeIgnoreCase(tenant,request.code().trim()))throw new IllegalArgumentException("Fee schedule code is already in use");
        periods.findByIdAndInstitutionId(request.academicPeriodId(),tenant).orElseThrow(()->new IllegalArgumentException("Academic period not found"));
        if(request.programmeId()!=null)programmes.findByIdAndInstitutionId(request.programmeId(),tenant).orElseThrow(()->new IllegalArgumentException("Programme not found"));
        // Multi-programme fan-out: one schedule (with the same fee items) per selected programme.
        List<UUID> programmeScope = request.programmeIds() != null && !request.programmeIds().isEmpty()
            ? request.programmeIds() : (request.programmeId() != null ? List.of(request.programmeId()) : List.of());
        List<com.server.TIMS.academic.domain.Programme> selectedProgrammes = programmeScope.stream()
            .distinct()
            .map(id -> programmes.findByIdAndInstitutionId(id, tenant)
                .orElseThrow(() -> new IllegalArgumentException("Programme not found: " + id)))
            .toList();
        if (request.yearOfStudy() != null && request.yearOfStudy() < 1) {
            throw new IllegalArgumentException("Fee schedule year of study must be positive");
        }
        if (request.yearOfStudy() != null && selectedProgrammes.stream()
            .anyMatch(programme -> request.yearOfStudy() > programme.getDurationYears())) {
            throw new IllegalArgumentException("Fee schedule year cannot exceed the selected programme duration");
        }
        String baseCode = request.code().trim();
        FeeScheduleResponseHolder first = new FeeScheduleResponseHolder();
        for (int index = 0; index < Math.max(1, selectedProgrammes.size()); index++) {
            var programme = selectedProgrammes.isEmpty() ? null : selectedProgrammes.get(index);
            String suffix = selectedProgrammes.size() > 1 ? "-" + (index + 1) : "";
            String code = baseCode.length() + suffix.length() > 30
                ? baseCode.substring(0, 30 - suffix.length()) + suffix : baseCode + suffix;
            if (feeSchedules.existsByInstitutionIdAndCodeIgnoreCase(tenant, code)) {
                throw new IllegalArgumentException("Fee schedule code is already in use: " + code);
            }
            String name = programme != null && selectedProgrammes.size() > 1
                ? (request.name().trim() + " — " + programme.getCode()).substring(0, Math.min(150, (request.name().trim() + " — " + programme.getCode()).length()))
                : request.name().trim();
            FeeSchedule schedule = new FeeSchedule(code, name, request.academicPeriodId(),
                programme != null ? programme.getId() : null, request.currency());
            schedule.setFacultyId(request.facultyId());
            schedule.setDepartmentId(request.departmentId());
            schedule.setProgrammeVersionId(request.programmeVersionId());
            schedule.setAcademicYearId(request.academicYearId());
            schedule.setSemesterId(request.semesterId());
            schedule.setYearOfStudy(request.yearOfStudy());
            schedule.setStudyMode(request.studyMode());
            schedule.setStudentCategory(request.studentCategory());
            schedule.setCampusId(request.campusId());
            schedule.setAdmissionCategory(request.admissionCategory());
            schedule.assignInstitutionId(tenant); feeSchedules.save(schedule);
            for (FinanceDtos.FeeItemRequest item : request.items()) {
                if (item.amount().compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Fee item amounts must be positive");
                FeeScheduleItem row = new FeeScheduleItem(schedule.getId(), item.code().trim(), item.description().trim(), money(item.amount()));
                row.assignInstitutionId(tenant); feeItems.save(row);
            }
            audit.record(actorId(), "CREATE", "FEE_SCHEDULE", schedule.getId().toString(), "Fee schedule created");
            if (first.value == null) first.value = feeSchedule(schedule, tenant);
        }
        return first.value;
    }

    private static final class FeeScheduleResponseHolder {
        private FinanceDtos.FeeScheduleResponse value;
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.AcademicYearLookupResponse> academicYearLookups() {
        requireJdbc();
        UUID tenant = TenantContext.requireInstitutionId();
        return jdbc.query("SELECT id, code, name FROM academic_years WHERE institution_id = ? AND active = 1 ORDER BY code",
            (rs, i) -> new FinanceDtos.AcademicYearLookupResponse(UUID.fromString(rs.getString(1)), rs.getString(2), rs.getString(3)),
            tenant.toString());
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.SemesterLookupResponse> semesterLookups(UUID academicYearId) {
        requireJdbc();
        UUID tenant = TenantContext.requireInstitutionId();
        if (academicYearId != null) {
            return jdbc.query("SELECT id, academic_year_id, code, name FROM academic_semesters WHERE institution_id = ? AND academic_year_id = ? AND active = 1 ORDER BY code",
                (rs, i) -> new FinanceDtos.SemesterLookupResponse(UUID.fromString(rs.getString(1)), UUID.fromString(rs.getString(2)), rs.getString(3), rs.getString(4)),
                tenant.toString(), academicYearId.toString());
        }
        return jdbc.query("SELECT id, academic_year_id, code, name FROM academic_semesters WHERE institution_id = ? AND active = 1 ORDER BY academic_year_id, code",
            (rs, i) -> new FinanceDtos.SemesterLookupResponse(UUID.fromString(rs.getString(1)), UUID.fromString(rs.getString(2)), rs.getString(3), rs.getString(4)),
            tenant.toString());
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.ProgrammeVersionLookupResponse> programmeVersionLookups(UUID programmeId) {
        requireJdbc();
        UUID tenant = TenantContext.requireInstitutionId();
        if (programmeId != null) {
            return jdbc.query("SELECT id, programme_id, code, name FROM programme_versions WHERE institution_id = ? AND programme_id = ? AND active = 1 ORDER BY code",
                (rs, i) -> new FinanceDtos.ProgrammeVersionLookupResponse(UUID.fromString(rs.getString(1)), UUID.fromString(rs.getString(2)), rs.getString(3), rs.getString(4)),
                tenant.toString(), programmeId.toString());
        }
        return jdbc.query("SELECT id, programme_id, code, name FROM programme_versions WHERE institution_id = ? AND active = 1 ORDER BY programme_id, code",
            (rs, i) -> new FinanceDtos.ProgrammeVersionLookupResponse(UUID.fromString(rs.getString(1)), UUID.fromString(rs.getString(2)), rs.getString(3), rs.getString(4)),
            tenant.toString());
    }

    private void requireJdbc() {
        if (jdbc == null) throw new IllegalStateException("Fee dimension lookups are not configured");
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.FeeScheduleResponse> feeSchedules(){
        UUID tenant=TenantContext.requireInstitutionId();
        List<FeeSchedule> rows=feeSchedules.findAllByInstitutionId(tenant);
        if(rows.isEmpty())return List.of();
        List<UUID> scheduleIds=rows.stream().map(FeeSchedule::getId).toList();
        Map<UUID,List<FeeScheduleItem>> itemsBySchedule=feeItems
            .findAllByInstitutionIdAndFeeScheduleIdIn(tenant,scheduleIds).stream()
            .collect(Collectors.groupingBy(FeeScheduleItem::getFeeScheduleId));
        return rows.stream().map(row->feeSchedule(row,itemsBySchedule.getOrDefault(row.getId(),List.of()))).toList();
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.AcademicPeriodLookupResponse> academicPeriodLookups(){
        UUID tenant=TenantContext.requireInstitutionId();
        return periods.findAllByInstitutionId(tenant).stream()
            .map(row->new FinanceDtos.AcademicPeriodLookupResponse(row.getId(),row.getAcademicYear(),
                row.getSemester().name(),row.getStartsOn(),row.getEndsOn()))
            .toList();
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.ProgrammeLookupResponse> programmeLookups(){
        UUID tenant=TenantContext.requireInstitutionId();
        return programmes.findAllByInstitutionId(tenant).stream()
            .map(row->new FinanceDtos.ProgrammeLookupResponse(
                row.getId(), row.getCode(), row.getName(), row.getFaculty(), row.getDurationYears()))
            .toList();
    }

    @Transactional
    public FinanceDtos.InvoiceResponse createInvoice(FinanceDtos.CreateInvoiceRequest request){
        UUID tenant=TenantContext.requireInstitutionId();
        if(invoices.existsByInstitutionIdAndInvoiceNumberIgnoreCase(tenant,request.invoiceNumber().trim()))throw new IllegalArgumentException("Invoice number is already in use");
        var student=students.findByIdAndInstitutionId(request.studentId(),tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        FeeSchedule schedule=feeSchedules.findByIdAndInstitutionId(request.feeScheduleId(),tenant).filter(FeeSchedule::isActive).orElseThrow(()->new IllegalArgumentException("Active fee schedule not found"));
        if(schedule.getProgrammeId()!=null&&!schedule.getProgrammeId().equals(student.getProgrammeId()))throw new IllegalArgumentException("Fee schedule does not apply to the student's programme");
        List<FeeScheduleItem> items=feeItems.findAllByInstitutionIdAndFeeScheduleId(tenant,schedule.getId());
        if(items.isEmpty())throw new IllegalArgumentException("Fee schedule has no billable items");
        BigDecimal total=items.stream().map(FeeScheduleItem::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        Invoice invoice=new Invoice(request.invoiceNumber().trim(),student.getId(),schedule.getAcademicPeriodId(),schedule.getCurrency(),money(total),request.dueOn());
        invoice.assignInstitutionId(tenant);invoices.save(invoice);
        for(FeeScheduleItem item:items){InvoiceLine line=new InvoiceLine(invoice.getId(),item.getDescription(),BigDecimal.ONE,item.getAmount(),item.getAmount());line.assignInstitutionId(tenant);invoiceLines.save(line);}
        audit.record(actorId(),"CREATE","INVOICE",invoice.getId().toString(),"Draft invoice created");
        return invoice(invoice,tenant);
    }

    @Transactional
    public void reassessCourseChange(UUID studentId, UUID academicPeriodId, UUID courseUnitId,
                                     boolean add, String reason) {
        UUID tenant = TenantContext.requireInstitutionId();
        BigDecimal perCredit = new BigDecimal("50000");
        int creditUnits = courseUnits == null ? 3 : courseUnits
            .findByIdAndInstitutionId(courseUnitId, tenant)
            .map(com.server.TIMS.academic.domain.CourseUnit::getCreditUnits).orElse(3);
        BigDecimal courseAmount = perCredit.multiply(BigDecimal.valueOf(creditUnits));
        for (Invoice invoice : invoices.findAllByInstitutionIdAndStudentIdAndAcademicPeriodId(
            tenant, studentId, academicPeriodId)) {
            if (invoice.getStatus() == InvoiceStatus.VOID) continue;
            BigDecimal delta = add ? courseAmount : courseAmount.negate();
            invoice.adjustTotal(delta);
            invoices.save(invoice);
            InvoiceLine line = new InvoiceLine(invoice.getId(),
                (add ? "ADDED COURSE " : "DROPPED COURSE ") + courseUnitId,
                BigDecimal.ONE, delta.abs(), delta.abs());
            line.assignInstitutionId(tenant);
            invoiceLines.save(line);
            postLedger(studentId, invoice.getCurrency(), delta.abs(),
                add ? LedgerEntryType.DEBIT : LedgerEntryType.CREDIT,
                "COURSE_REGISTRATION_ADJUSTMENT", courseUnitId,
                reason == null || reason.isBlank() ? "Course registration financial re-assessment" : reason);
        }
        audit.record(actorId(), "REASSESS_COURSE_CHANGE", "COURSE_REGISTRATION",
            courseUnitId.toString(), reason == null ? "Course finance re-assessed" : reason);
    }

    @Transactional
    public void postLateRegistrationPenalty(UUID studentId, UUID academicPeriodId,
                                            BigDecimal amount) {
        UUID tenant = TenantContext.requireInstitutionId();
        if (amount == null || amount.signum() <= 0) return;
        students.findByIdAndInstitutionIdForUpdate(studentId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        String key = "LATE-REG-" + studentId + "-" + academicPeriodId;
        if (adjustments.findByInstitutionIdAndIdempotencyKey(tenant, key).isPresent()) return;
        postAdjustment(new FinanceDtos.AdjustmentRequest(studentId, "UGX", amount,
            AdjustmentType.DEBIT, "Late registration penalty",
            key));
    }

    @Transactional
    public List<FinanceDtos.InvoiceResponse> billSemesterRegistration(UUID studentId, UUID academicPeriodId) {
        UUID tenant = TenantContext.requireInstitutionId();
        var student = students.findByIdAndInstitutionIdForUpdate(studentId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        var period = periods.findByIdAndInstitutionId(academicPeriodId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        var programme = programmes.findByIdAndInstitutionId(student.getProgrammeId(), tenant)
            .orElseThrow(() -> new IllegalStateException("Student programme is unavailable"));
        int studyYear = StudyYearCalculator.requireForPeriod(student, period, programme);
        List<FeeSchedule> applicableSchedules = feeSchedules.findAllByInstitutionId(tenant).stream()
            .filter(FeeSchedule::isActive)
            .filter(row -> row.getAcademicPeriodId().equals(academicPeriodId))
            .filter(row -> row.getProgrammeId() == null || row.getProgrammeId().equals(student.getProgrammeId()))
            .filter(row -> row.getYearOfStudy() == null || row.getYearOfStudy() == studyYear)
            .toList();
        List<FinanceDtos.InvoiceResponse> posted = new java.util.ArrayList<>();
        for (FeeSchedule schedule : applicableSchedules) {
            String invoiceNumber = "SEM-" + schedule.getId().toString().replace("-", "").substring(0, 8)
                + "-" + studentId.toString().replace("-", "").substring(0, 8)
                + "-" + academicPeriodId.toString().replace("-", "").substring(0, 8);
            Invoice existing = invoices.findByInstitutionIdAndInvoiceNumberIgnoreCase(tenant, invoiceNumber)
                .orElse(null);
            if (existing != null) {
                if (!existing.getStudentId().equals(studentId)
                    || !existing.getAcademicPeriodId().equals(academicPeriodId)
                    || !existing.getCurrency().equals(schedule.getCurrency())) {
                    throw new IllegalStateException("Automated semester invoice identity conflicts with existing data");
                }
                if (existing.getStatus() == InvoiceStatus.POSTED) continue;
                captureInvoiceFunctionalValue(existing, tenant);
                existing.post();
                postLedger(studentId, existing.getCurrency(), existing.getTotalAmount(), LedgerEntryType.DEBIT,
                    "INVOICE", existing.getId(), "Semester fee invoice " + invoiceNumber);
                posted.add(invoice(existing, tenant));
                continue;
            }
            List<FeeScheduleItem> items = feeItems.findAllByInstitutionIdAndFeeScheduleId(tenant, schedule.getId());
            if (items.isEmpty()) continue;
            BigDecimal total = items.stream().map(FeeScheduleItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            Invoice invoice = new Invoice(invoiceNumber, studentId, academicPeriodId, schedule.getCurrency(),
                money(total), period.getStartsOn());
            invoice.assignInstitutionId(tenant);
            invoices.save(invoice);
            for (FeeScheduleItem item : items) {
                InvoiceLine line = new InvoiceLine(invoice.getId(), item.getDescription(), BigDecimal.ONE,
                    item.getAmount(), item.getAmount());
                line.assignInstitutionId(tenant);
                invoiceLines.save(line);
            }
            captureInvoiceFunctionalValue(invoice, tenant);
            invoice.post();
            postLedger(studentId, invoice.getCurrency(), invoice.getTotalAmount(), LedgerEntryType.DEBIT,
                "INVOICE", invoice.getId(), "Semester fee invoice " + invoiceNumber);
            audit.record(actorId(), "AUTO_BILL", "INVOICE", invoice.getId().toString(),
                "Invoice generated from semester registration");
            posted.add(invoice(invoice, tenant));
        }
        return posted;
    }

    @Transactional
    public List<FinanceDtos.InvoiceResponse> billAdmissionAcceptance(UUID studentId) {
        UUID tenant = TenantContext.requireInstitutionId();
        var student = students.findByIdAndInstitutionIdForUpdate(studentId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        java.time.LocalDate today = java.time.LocalDate.now();
        List<com.server.TIMS.academic.domain.AcademicPeriod> currentPeriods =
            periods.findAllByInstitutionIdAndActiveTrue(tenant).stream()
                .filter(period -> !today.isBefore(period.getStartsOn()) && !today.isAfter(period.getEndsOn()))
                .toList();
        if (currentPeriods.size() != 1) return List.of();
        UUID periodId = currentPeriods.get(0).getId();
        boolean hasApplicableSchedule = feeSchedules.findAllByInstitutionId(tenant).stream()
            .anyMatch(schedule -> schedule.isActive() && schedule.getAcademicPeriodId().equals(periodId)
                && (schedule.getProgrammeId() == null || schedule.getProgrammeId().equals(student.getProgrammeId())));
        if (!hasApplicableSchedule) return List.of();
        return billSemesterRegistration(studentId, periodId);
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.InvoiceResponse> invoices(UUID studentId){
        UUID tenant=TenantContext.requireInstitutionId();
        List<Invoice> rows=studentId==null?invoices.findAllByInstitutionId(tenant):invoices.findAllByInstitutionIdAndStudentId(tenant,studentId);
        if(rows.isEmpty())return List.of();
        List<UUID> invoiceIds=rows.stream().map(Invoice::getId).toList();
        Map<UUID,List<InvoiceLine>> linesByInvoice=invoiceLines
            .findAllByInstitutionIdAndInvoiceIdIn(tenant,invoiceIds).stream()
            .collect(Collectors.groupingBy(InvoiceLine::getInvoiceId));
        Map<UUID,BigDecimal> allocatedByInvoice=allocations.sumByInstitutionIdAndInvoiceIdIn(tenant,invoiceIds)
            .stream().collect(Collectors.toMap(
                PaymentAllocationRepository.InvoiceAllocatedAmount::getInvoiceId,
                PaymentAllocationRepository.InvoiceAllocatedAmount::getAllocatedAmount));
        return rows.stream().map(row->invoice(row,linesByInvoice.getOrDefault(row.getId(),List.of()),
            allocatedByInvoice.getOrDefault(row.getId(),BigDecimal.ZERO))).toList();
    }

    @Transactional(readOnly = true)
    public FinanceDtos.InvoiceResponse accommodationInvoice(UUID invoiceId, UUID studentId, UUID academicPeriodId) {
        UUID tenant = TenantContext.requireInstitutionId();
        Invoice row = invoices.findByIdAndInstitutionId(invoiceId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        if (!row.getStudentId().equals(studentId) || !row.getAcademicPeriodId().equals(academicPeriodId)) {
            throw new IllegalArgumentException("Invoice must belong to the allocation's student and academic period");
        }
        return invoice(row, tenant);
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.StudentLookupResponse> searchStudents(String query){
        String normalized=query==null?"":query.trim();
        if(normalized.length()<2)return List.of();
        UUID tenant=TenantContext.requireInstitutionId();
        return students.search(tenant,normalized,PageRequest.of(0,10,Sort.by(Sort.Direction.ASC,"studentNumber")))
            .getContent().stream()
            .map(student->new FinanceDtos.StudentLookupResponse(student.getId(),student.getStudentNumber(),
                student.getFirstName(),student.getLastName()))
            .toList();
    }

    @Transactional(readOnly=true)
    public FinanceDtos.DashboardSummaryResponse dashboardSummary(){
        return dashboardSummary(false);
    }

    @Transactional(readOnly=true)
    public FinanceDtos.DashboardSummaryResponse dashboardSummary(boolean includeInvoiceTotals){
        UUID tenant=TenantContext.requireInstitutionId();
        long invoiceCount;
        long invoicesWithOutstandingBalance;
        List<FinanceDtos.InvoiceCurrencySummary> invoiceTotals=List.of();
        if(includeInvoiceTotals){
            List<InvoiceRepository.CurrencyInvoiceSummary> totals=invoices
                .summarizePostedBalancesByCurrency(tenant,LocalDate.now());
            invoiceCount=totals.stream().mapToLong(InvoiceRepository.CurrencyInvoiceSummary::getInvoiceCount).sum();
            invoicesWithOutstandingBalance=totals.stream()
                .mapToLong(InvoiceRepository.CurrencyInvoiceSummary::getInvoicesWithOutstandingBalance).sum();
            invoiceTotals=totals.stream().filter(row->row.getPostedInvoiceCount()>0)
                .map(row->new FinanceDtos.InvoiceCurrencySummary(row.getCurrency(),row.getBilledAmount(),
                    row.getOutstandingAmount(),row.getOverdueAmount(),row.getOverdueCount()))
                .toList();
        }else{
            invoiceCount=invoices.countByInstitutionId(tenant);
            invoicesWithOutstandingBalance=invoices.countPostedWithOutstandingBalance(tenant);
        }
        return new FinanceDtos.DashboardSummaryResponse(
            invoiceCount,
            invoicesWithOutstandingBalance,
            ledger.dashboardBalances(tenant).stream()
                .map(row->new FinanceDtos.LedgerCurrencyBalance(row.getCurrency(),row.getBalance())).toList(),
            batches.countByInstitutionId(tenant),
            reconciliationItems.countByInstitutionIdAndStatus(tenant,ReconciliationItemStatus.MATCHED),
            reconciliationItems.countByInstitutionIdAndStatus(tenant,ReconciliationItemStatus.UNAPPLIED),
            reconciliationItems.countByInstitutionIdAndStatus(tenant,ReconciliationItemStatus.UNMATCHED),
            adjustments.countByInstitutionIdAndStatus(tenant,AdjustmentStatus.PENDING),
            refunds.countByInstitutionIdAndStatus(tenant,RefundStatus.PENDING),
            invoiceTotals);
    }

    @Transactional(readOnly=true)
    public FinanceDtos.PaymentsReceivedTrend paymentsReceivedTrend(){
        UUID tenant=TenantContext.requireInstitutionId();
        YearMonth currentMonth=YearMonth.now();
        LocalDateTime from=currentMonth.minusMonths(11).atDay(1).atStartOfDay();
        LocalDateTime to=currentMonth.plusMonths(1).atDay(1).atStartOfDay();
        Map<String, Map<String, FinanceDtos.PaymentTrendMonth>> totals=new TreeMap<>();
        for(PaymentReceiptRepository.MonthlyPaymentTotal row:payments.monthlyPaymentsReceived(tenant,from,to)){
            totals.computeIfAbsent(row.getCurrency(),ignored->new TreeMap<>())
                .put(row.getMonth(),new FinanceDtos.PaymentTrendMonth(
                    row.getMonth(),row.getCurrency(),row.getAmount(),row.getReceiptCount()));
        }
        List<FinanceDtos.PaymentTrendMonth> months=new java.util.ArrayList<>();
        for(String currency:totals.keySet()){
            for(int offset=0;offset<12;offset++){
                String month=currentMonth.minusMonths(11-offset).toString();
                months.add(totals.get(currency).getOrDefault(month,
                    new FinanceDtos.PaymentTrendMonth(month,currency,BigDecimal.ZERO,0)));
            }
        }
        return new FinanceDtos.PaymentsReceivedTrend(months);
    }

    @Transactional
    public FinanceDtos.InvoiceResponse postInvoice(UUID invoiceId){
        UUID tenant=TenantContext.requireInstitutionId();
        Invoice initial=invoices.findByIdAndInstitutionId(invoiceId,tenant).orElseThrow(()->new IllegalArgumentException("Invoice not found"));
        students.findByIdAndInstitutionIdForUpdate(initial.getStudentId(),tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        Invoice invoice=invoices.findByIdAndInstitutionIdForUpdate(invoiceId,tenant).orElseThrow(()->new IllegalArgumentException("Invoice not found"));
        captureInvoiceFunctionalValue(invoice, tenant);
        invoice.post();
        postLedger(invoice.getStudentId(),invoice.getCurrency(),invoice.getTotalAmount(),LedgerEntryType.DEBIT,"INVOICE",invoice.getId(),"Invoice "+invoice.getInvoiceNumber());
        audit.record(actorId(),"POST","INVOICE",invoiceId.toString(),"Invoice posted to student ledger");
        return invoice(invoice,tenant);
    }

    @Transactional
    public FinanceDtos.PaymentResponse recordPayment(FinanceDtos.PaymentRequest request){
        UUID tenant=TenantContext.requireInstitutionId();
        UUID payerAccountId=sponsorPayerAccountId(request.sponsorEmail(),tenant);
        PaymentReceipt existing=payments.findByInstitutionIdAndIdempotencyKey(tenant,request.idempotencyKey().trim()).orElse(null);
        if(existing!=null){
            if(!existing.getStudentId().equals(request.studentId())||!existing.getAmount().equals(money(request.amount()))||
                !existing.getCurrency().equals(request.currency())||!existing.getPaymentReference().equals(request.paymentReference().trim())||
                !existing.getPaymentMethod().equals(request.paymentMethod().trim())||
                !java.util.Objects.equals(existing.getPayerAccountId(),payerAccountId))
                throw new IllegalArgumentException("Idempotency key was already used with different payment details");
            return payment(existing,tenant);
        }
        students.findByIdAndInstitutionIdForUpdate(request.studentId(),tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        requireConsentedSponsorPayer(payerAccountId,request.studentId(),tenant);
        if(payments.findByInstitutionIdAndPaymentReference(tenant,request.paymentReference().trim()).isPresent())throw new IllegalArgumentException("Payment reference has already been recorded");
        PaymentReceipt receipt=new PaymentReceipt(request.paymentReference().trim(),request.idempotencyKey().trim(),request.studentId(),request.currency(),money(request.amount()),request.paymentMethod().trim(),payerAccountId);
        receipt.assignInstitutionId(tenant);payments.save(receipt);
        postLedger(receipt.getStudentId(),receipt.getCurrency(),receipt.getAmount(),LedgerEntryType.CREDIT,"PAYMENT",receipt.getId(),"Payment received "+receipt.getPaymentReference());
        audit.record(actorId(),"RECEIVE","PAYMENT",receipt.getId().toString(),"Payment receipt recorded");
        return payment(receipt,tenant);
    }

    @Transactional
    public FinanceDtos.PaymentResponse processProviderPayment(String paymentReference, String idempotencyKey,
                                                               UUID studentId, String currency,
                                                               java.math.BigDecimal amount, String paymentMethod){
        UUID tenant=TenantContext.requireInstitutionId();
        String reference=paymentReference.trim();
        String key=idempotencyKey.trim();
        PaymentReceipt existing=payments.findByInstitutionIdAndIdempotencyKey(tenant,key).orElse(null);
        if(existing!=null){
            if(!existing.getStudentId().equals(studentId)||!existing.getAmount().equals(money(amount))||
                !existing.getCurrency().equals(currency)||!existing.getPaymentReference().equals(reference))
                throw new IllegalArgumentException("Provider event ID was already used with different payment details");
            return payment(existing,tenant);
        }
        students.findByIdAndInstitutionIdForUpdate(studentId,tenant)
            .orElseThrow(()->new IllegalArgumentException("Student not found"));
        if(payments.findByInstitutionIdAndPaymentReference(tenant,reference).isPresent())
            throw new IllegalArgumentException("Payment reference has already been recorded");
        PaymentReceipt receipt=new PaymentReceipt(reference,key,studentId,currency,money(amount),paymentMethod);
        receipt.assignInstitutionId(tenant);payments.save(receipt);
        postLedger(receipt.getStudentId(),receipt.getCurrency(),receipt.getAmount(),LedgerEntryType.CREDIT,
            "PAYMENT",receipt.getId(),"External payment provider receipt "+reference);
        audit.record(null,"RECEIVE","PAYMENT",receipt.getId().toString(),
            "Payment recorded from verified external provider webhook");
        return payment(receipt,tenant);
    }

    @Transactional
    public FinanceDtos.PaymentResponse processProviderInvoicePayment(String paymentReference, String idempotencyKey,
                                                                      UUID studentId, UUID invoiceId, String currency,
                                                                      BigDecimal amount, String paymentMethod) {
        UUID tenant = TenantContext.requireInstitutionId();
        students.findByIdAndInstitutionIdForUpdate(studentId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        Invoice invoice = invoices.findByIdAndInstitutionIdForUpdate(invoiceId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        if (!invoice.getStudentId().equals(studentId) || !invoice.getCurrency().equals(currency)) {
            throw new IllegalArgumentException("Payment and invoice student/currency must match");
        }

        FinanceDtos.PaymentResponse receipt = processProviderPayment(paymentReference, idempotencyKey,
            studentId, currency, amount, paymentMethod);
        List<PaymentAllocation> existingAllocations = allocations.findAllByInstitutionIdAndPaymentId(
            tenant, receipt.id());
        BigDecimal alreadyAppliedToInvoice = existingAllocations.stream()
            .filter(allocation -> allocation.getInvoiceId().equals(invoiceId))
            .map(PaymentAllocation::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (alreadyAppliedToInvoice.compareTo(BigDecimal.ZERO) > 0) {
            return payments.findByIdAndInstitutionIdForUpdate(receipt.id(), tenant)
                .map(payment -> payment(payment, tenant))
                .orElseThrow(() -> new IllegalStateException("Provider payment receipt was not persisted"));
        }

        if (invoice.getStatus() == InvoiceStatus.POSTED) {
            BigDecimal due = outstanding(invoice, tenant);
            BigDecimal amountToApply = receipt.unappliedAmount().min(due);
            if (amountToApply.signum() > 0) {
                PaymentAllocation allocation = new PaymentAllocation(receipt.id(), invoiceId, money(amountToApply));
                allocation.assignInstitutionId(tenant);
                allocations.save(allocation);
                audit.recordForInstitution(tenant, null, "ALLOCATE", "PAYMENT", receipt.id().toString(),
                    "Flutterwave payment allocated to invoice " + invoice.getInvoiceNumber());
            }
        }

        return payments.findByIdAndInstitutionIdForUpdate(receipt.id(), tenant)
            .map(payment -> payment(payment, tenant))
            .orElseThrow(() -> new IllegalStateException("Provider payment receipt was not persisted"));
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.PaymentResponse> payments(){
        UUID tenant=TenantContext.requireInstitutionId();
        return paymentResponses(payments.findAllByInstitutionIdOrderByReceivedAtDesc(tenant),tenant);
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.PaymentAllocationResponse> allocations(){
        UUID tenant=TenantContext.requireInstitutionId();
        return allocations.findAllByInstitutionIdOrderByAllocatedAtDesc(tenant).stream()
            .map(row->new FinanceDtos.PaymentAllocationResponse(row.getId(),row.getPaymentId(),row.getInvoiceId(),row.getAmount(),row.getAllocatedAt()))
            .toList();
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.ReconciliationBatchResponse> reconciliationBatches(){
        UUID tenant=TenantContext.requireInstitutionId();
        List<ReconciliationBatch> rows=batches.findAllByInstitutionIdOrderByCreatedAtDesc(tenant);
        if(rows.isEmpty())return List.of();
        List<UUID> batchIds=rows.stream().map(ReconciliationBatch::getId).toList();
        Map<UUID,List<ReconciliationItem>> itemsByBatch=reconciliationItems
            .findAllByInstitutionIdAndBatchIdIn(tenant,batchIds).stream()
            .collect(Collectors.groupingBy(ReconciliationItem::getBatchId));
        Map<UUID,List<ReconciliationImportSkip>> skipsByBatch=reconciliationImportSkips
            .findAllByInstitutionIdAndBatchIdInOrderByRowNumberAsc(tenant,batchIds).stream()
            .collect(Collectors.groupingBy(ReconciliationImportSkip::getBatchId));
        return rows.stream().map(row->reconciliationBatch(row,
            itemsByBatch.getOrDefault(row.getId(),List.of()),
            skipsByBatch.getOrDefault(row.getId(),List.of()))).toList();
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.PaymentResponse> payments(UUID studentId){
        UUID tenant=TenantContext.requireInstitutionId();
        students.findByIdAndInstitutionId(studentId,tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        return paymentResponses(payments.findAllByInstitutionIdAndStudentId(tenant,studentId),tenant);
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.PaymentResponse> sponsorPayments(UUID studentId,UUID sponsorAccountId){
        UUID tenant=TenantContext.requireInstitutionId();
        students.findByIdAndInstitutionId(studentId,tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        return payments.findAllByInstitutionIdAndStudentIdAndPayerAccountId(tenant,studentId,sponsorAccountId)
            .stream().map(row->payment(row,tenant)).toList();
    }

    @Transactional
    public FinanceDtos.PaymentResponse allocatePayment(UUID paymentId,FinanceDtos.AllocationRequest request){
        UUID tenant=TenantContext.requireInstitutionId();
        PaymentReceipt initial=payments.findByIdAndInstitutionId(paymentId,tenant).orElseThrow(()->new IllegalArgumentException("Payment not found"));
        students.findByIdAndInstitutionIdForUpdate(initial.getStudentId(),tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        PaymentReceipt payment=payments.findByIdAndInstitutionIdForUpdate(paymentId,tenant).orElseThrow(()->new IllegalArgumentException("Payment not found"));
        Invoice invoice=invoices.findByIdAndInstitutionIdForUpdate(request.invoiceId(),tenant).orElseThrow(()->new IllegalArgumentException("Invoice not found"));
        if(reversals.findByInstitutionIdAndPaymentId(tenant,paymentId).isPresent())throw new IllegalArgumentException("Reversed payments cannot be allocated");
        if(invoice.getStatus()!=InvoiceStatus.POSTED)throw new IllegalArgumentException("Payment can only be allocated to a posted invoice");
        if(!invoice.getStudentId().equals(payment.getStudentId())||!invoice.getCurrency().equals(payment.getCurrency()))throw new IllegalArgumentException("Payment and invoice student/currency must match");
        BigDecimal unapplied=unapplied(payment,tenant);
        BigDecimal due=outstanding(invoice,tenant);
        BigDecimal amount=money(request.amount());
        if(amount.compareTo(unapplied)>0)throw new IllegalArgumentException("Allocation exceeds unapplied payment funds");
        if(amount.compareTo(due)>0)throw new IllegalArgumentException("Allocation exceeds invoice balance");
        PaymentAllocation allocation=new PaymentAllocation(payment.getId(),invoice.getId(),amount);allocation.assignInstitutionId(tenant);allocations.save(allocation);
        audit.record(actorId(),"ALLOCATE","PAYMENT",paymentId.toString(),"Payment allocated to invoice "+invoice.getInvoiceNumber());
        return payment(payment,tenant);
    }

    @Transactional
    public FinanceDtos.LedgerEntryResponse reversePayment(UUID paymentId,FinanceDtos.PaymentReversalRequest request){
        UUID tenant=TenantContext.requireInstitutionId();
        PaymentReceipt initial=payments.findByIdAndInstitutionId(paymentId,tenant).orElseThrow(()->new IllegalArgumentException("Payment not found"));
        students.findByIdAndInstitutionIdForUpdate(initial.getStudentId(),tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        PaymentReceipt payment=payments.findByIdAndInstitutionIdForUpdate(paymentId,tenant).orElseThrow(()->new IllegalArgumentException("Payment not found"));
        PaymentReversal priorKey=reversals.findByInstitutionIdAndIdempotencyKey(tenant,request.idempotencyKey().trim()).orElse(null);
        if(priorKey!=null){
            if(!priorKey.getPaymentId().equals(paymentId)||!priorKey.getReason().equals(request.reason().trim()))throw new IllegalArgumentException("Idempotency key was already used with different reversal details");
            return ledger.findAllByInstitutionIdAndStudentIdOrderByPostedAtAsc(tenant,payment.getStudentId()).stream()
                .filter(row->row.getSourceType().equals("PAYMENT_REVERSAL")&&row.getSourceId().equals(priorKey.getId())).findFirst()
                .map(this::ledgerEntry).orElseThrow(()->new IllegalStateException("Payment reversal ledger entry is missing"));
        }
        if(reversals.findByInstitutionIdAndPaymentId(tenant,paymentId).isPresent())throw new IllegalArgumentException("Payment has already been reversed");
        if(unapplied(payment,tenant).compareTo(payment.getAmount())!=0)throw new IllegalArgumentException("Only a fully unapplied payment can be reversed");
        PaymentReversal reversal=new PaymentReversal(paymentId,request.reason().trim(),request.idempotencyKey().trim());
        reversal.assignInstitutionId(tenant);reversals.save(reversal);
        payment.setReversed(true);
        payments.save(payment);
        planInstalments.findByInstitutionIdAndPaymentReceiptIdForUpdate(tenant, paymentId)
            .ifPresent(PaymentPlanInstalment::reversePayment);
        LedgerEntry entry=postLedger(payment.getStudentId(),payment.getCurrency(),payment.getAmount(),LedgerEntryType.DEBIT,
            "PAYMENT_REVERSAL",reversal.getId(),"Payment reversal "+payment.getPaymentReference()+": "+request.reason().trim());
        audit.record(actorId(),"REVERSE","PAYMENT",paymentId.toString(),"Unapplied payment reversed");
        return ledgerEntry(entry);
    }

    @Transactional(readOnly=true)
    public FinanceDtos.AccountStatement statement(UUID studentId,String currency){
        UUID tenant=TenantContext.requireInstitutionId();
        students.findByIdAndInstitutionId(studentId,tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        List<LedgerEntry> entries=ledger.findAllByInstitutionIdAndStudentIdOrderByPostedAtAsc(tenant,studentId).stream()
            .filter(row->row.getCurrency().equals(currency)).toList();
        BigDecimal balance=entries.stream().map(row->row.getEntryType()==LedgerEntryType.DEBIT?row.getAmount():row.getAmount().negate())
            .reduce(BigDecimal.ZERO,BigDecimal::add);
        return new FinanceDtos.AccountStatement(studentId,currency,money(balance),entries.stream().map(this::ledgerEntry).toList());
    }

    @Transactional
    public FinanceDtos.AdjustmentResponse postAdjustment(FinanceDtos.AdjustmentRequest request){
        UUID tenant=TenantContext.requireInstitutionId();
        FinanceAdjustment existing=adjustments.findByInstitutionIdAndIdempotencyKey(tenant,request.idempotencyKey().trim()).orElse(null);
        if(existing!=null){
            if(!existing.getStudentId().equals(request.studentId())||!existing.getAmount().equals(money(request.amount()))||
                existing.getAdjustmentType()!=request.type()||!existing.getCurrency().equals(request.currency())||
                !existing.getReason().equals(request.reason().trim()))
                throw new IllegalArgumentException("Idempotency key was already used with different adjustment details");
            return adjustment(existing);
        }
        students.findByIdAndInstitutionIdForUpdate(request.studentId(),tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        FinanceAdjustment adjustment=new FinanceAdjustment(request.studentId(),request.currency(),money(request.amount()),request.type(),request.reason().trim(),request.idempotencyKey().trim());
        adjustment.assignInstitutionId(tenant);adjustments.save(adjustment);
        audit.record(actorId(),"REQUEST_ADJUSTMENT","FINANCE_ADJUSTMENT",adjustment.getId().toString(),"Student account adjustment submitted for approval");
        if (approvalEngine != null) {
            approvalEngine.submitIfConfigured("FINANCE_ADJUSTMENT", "FINANCE_ADJUSTMENT",
                adjustment.getId().toString(), null,
                "Adjustment " + adjustment.getAdjustmentType() + " " + adjustment.getAmount() + " " + adjustment.getCurrency(),
                adjustment.getReason());
        }
        return adjustment(adjustment);
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.AdjustmentResponse> pendingAdjustments(){
        UUID tenant=TenantContext.requireInstitutionId();
        return adjustments.findAllByInstitutionIdAndStatus(tenant,AdjustmentStatus.PENDING).stream().map(this::adjustment).toList();
    }
    @Transactional(readOnly=true)
    public List<FinanceDtos.AdjustmentResponse> adjustments(){
        UUID tenant=TenantContext.requireInstitutionId();
        return adjustments.findAllByInstitutionId(tenant).stream().map(this::adjustment).toList();
    }

    private com.server.TIMS.governance.application.ApprovalEngineService approvalEngine;

    private GeneralLedgerService generalLedger;
    private FxRateRepository fxRates;
    private FxSettlementRepository fxSettlements;
    private SponsorshipRepository sponsorships;
    private SponsorshipAllocationRepository sponsorshipAllocations;
    private SponsorConsolidatedInvoiceRepository sponsorInvoices;
    private SponsorConsolidatedInvoiceLineRepository sponsorInvoiceLines;
    private RefundTransactionRepository refundTransactions;
    private org.springframework.jdbc.core.JdbcTemplate jdbc;

    @org.springframework.beans.factory.annotation.Autowired
    public void setGeneralLedgerService(GeneralLedgerService generalLedger) {
        this.generalLedger = generalLedger;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setFxSettlementDependencies(FxRateRepository fxRates, FxSettlementRepository fxSettlements) {
        this.fxRates = fxRates;
        this.fxSettlements = fxSettlements;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setSponsorInvoiceDependencies(SponsorshipRepository sponsorships,
        SponsorshipAllocationRepository sponsorshipAllocations,
        SponsorConsolidatedInvoiceRepository sponsorInvoices,
        SponsorConsolidatedInvoiceLineRepository sponsorInvoiceLines) {
        this.sponsorships = sponsorships;
        this.sponsorshipAllocations = sponsorshipAllocations;
        this.sponsorInvoices = sponsorInvoices;
        this.sponsorInvoiceLines = sponsorInvoiceLines;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setRefundTransactionRepository(RefundTransactionRepository refundTransactions) {
        this.refundTransactions = refundTransactions;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setJdbcTemplate(org.springframework.jdbc.core.JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public FinanceDtos.FxSettlementResponse settleFx(FinanceDtos.FxSettlementRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        if (fxRates == null || fxSettlements == null || generalLedger == null) {
            throw new IllegalStateException("FX settlement is not configured");
        }
        if (request.paymentReference().trim().length() > 60) {
            throw new IllegalArgumentException("Payment reference must not exceed 60 characters");
        }
        String idempotencyKey = request.idempotencyKey().trim();
        FxSettlement existing = fxSettlements.findByInstitutionIdAndIdempotencyKey(tenant, idempotencyKey)
            .orElse(null);
        if (existing != null) {
            if (!existing.getInvoiceId().equals(request.invoiceId())
                || !existing.getSourceCurrency().equals(request.sourceCurrency().trim().toUpperCase(Locale.ROOT))
                || existing.getSourceAmount().compareTo(money(request.sourceAmount())) != 0
                || !existing.getPaymentId().equals(payments.findByInstitutionIdAndIdempotencyKey(
                    tenant, "fx:" + idempotencyKey)
                    .filter(payment -> payment.getPaymentReference().equals(request.paymentReference().trim()))
                    .map(PaymentReceipt::getId).orElse(null))) {
                throw new IllegalArgumentException("FX idempotency key was already used with different details");
            }
            return fxSettlementResponse(existing);
        }
        Invoice invoice = invoices.findByIdAndInstitutionIdForUpdate(request.invoiceId(), tenant)
            .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        if (invoice.getStatus() != InvoiceStatus.POSTED) {
            throw new IllegalArgumentException("FX settlements can only be applied to posted invoices");
        }
        students.findByIdAndInstitutionIdForUpdate(invoice.getStudentId(), tenant)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        String sourceCurrency = request.sourceCurrency().trim().toUpperCase(Locale.ROOT);
        String targetCurrency = invoice.getCurrency();
        java.time.LocalDate today = java.time.LocalDate.now();
        BigDecimal currentSourceToUgx = rateToUgx(sourceCurrency, today, tenant);
        BigDecimal currentTargetToUgx = rateToUgx(targetCurrency, today, tenant);
        if (!"UGX".equals(invoice.getFunctionalCurrency()) || invoice.getFunctionalExchangeRate() == null) {
            throw new IllegalArgumentException(
                "The invoice has no recorded UGX carrying rate; FX settlement requires an invoice posted with an effective rate");
        }
        BigDecimal carryingTargetToUgx = invoice.getFunctionalExchangeRate();
        BigDecimal conversionRate = currentSourceToUgx.divide(currentTargetToUgx, 10, RoundingMode.HALF_UP);
        BigDecimal targetAmount = money(request.sourceAmount().multiply(conversionRate));
        if (targetAmount.signum() <= 0) throw new IllegalArgumentException("FX conversion rounds to zero");

        FinanceDtos.PaymentResponse payment = recordPayment(new FinanceDtos.PaymentRequest(
            request.paymentReference(), "fx:" + idempotencyKey, invoice.getStudentId(), targetCurrency,
            targetAmount, "FX_" + sourceCurrency));
        BigDecimal amountToAllocate = targetAmount.min(outstanding(invoice, tenant));
        if (amountToAllocate.signum() <= 0) throw new IllegalArgumentException("Invoice has no outstanding balance");
        allocatePayment(payment.id(), new FinanceDtos.AllocationRequest(invoice.getId(), amountToAllocate));

        BigDecimal realizedGainLoss = amountToAllocate.multiply(currentTargetToUgx.subtract(carryingTargetToUgx))
            .setScale(4, RoundingMode.HALF_UP);
        FxSettlement settlement = new FxSettlement(invoice.getId(), payment.id(), sourceCurrency,
            money(request.sourceAmount()), targetCurrency, targetAmount, conversionRate, realizedGainLoss,
            idempotencyKey);
        settlement.assignInstitutionId(tenant);
        fxSettlements.save(settlement);
        generalLedger.postRealizedFx(tenant, settlement.getId(), realizedGainLoss,
            "Realized FX on invoice " + invoice.getInvoiceNumber());
        audit.record(actorId(), "FX_SETTLEMENT", "FX_SETTLEMENT", settlement.getId().toString(),
            "Converted " + request.sourceAmount() + " " + sourceCurrency + " to " + targetAmount
                + " " + targetCurrency + "; realized UGX FX " + realizedGainLoss);
        return fxSettlementResponse(settlement);
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.FxSettlementResponse> fxSettlements() {
        UUID tenant = TenantContext.requireInstitutionId();
        if (fxSettlements == null) return List.of();
        return fxSettlements.findAllByInstitutionIdOrderByCreatedAtDesc(tenant).stream()
            .map(this::fxSettlementResponse).toList();
    }

    private BigDecimal rateToUgx(String currency, java.time.LocalDate effectiveDate, UUID institutionId) {
        if ("UGX".equalsIgnoreCase(currency)) return BigDecimal.ONE;
        String normalized = currency.toUpperCase(Locale.ROOT);
        return fxRates.findFirstByInstitutionIdAndBaseCurrencyAndQuoteCurrencyAndEffectiveDateLessThanEqualAndActiveTrueOrderByEffectiveDateDesc(
                institutionId, normalized, "UGX", effectiveDate)
            .map(FxRate::getRate)
            .or(() -> fxRates.findFirstByInstitutionIdAndBaseCurrencyAndQuoteCurrencyAndEffectiveDateLessThanEqualAndActiveTrueOrderByEffectiveDateDesc(
                    institutionId, "UGX", normalized, effectiveDate)
                .map(rate -> BigDecimal.ONE.divide(rate.getRate(), 10, RoundingMode.HALF_UP)))
            .orElseThrow(() -> new IllegalArgumentException(
                "No configured FX rate is available for " + normalized + "/UGX on " + effectiveDate));
    }

    private void captureInvoiceFunctionalValue(Invoice invoice, UUID institutionId) {
        if (invoice.getFunctionalExchangeRate() != null) return;
        if (fxRates == null) {
            if ("UGX".equalsIgnoreCase(invoice.getCurrency())) {
                invoice.captureFunctionalExchangeRate("UGX", BigDecimal.ONE);
            }
            return;
        }
        try {
            invoice.captureFunctionalExchangeRate("UGX",
                rateToUgx(invoice.getCurrency(), java.time.LocalDate.now(), institutionId));
        } catch (IllegalArgumentException missingRate) {
            if ("UGX".equalsIgnoreCase(invoice.getCurrency())) {
                invoice.captureFunctionalExchangeRate("UGX", BigDecimal.ONE);
            }
        }
    }

    private FinanceDtos.FxSettlementResponse fxSettlementResponse(FxSettlement row) {
        return new FinanceDtos.FxSettlementResponse(row.getId(), row.getInvoiceId(), row.getPaymentId(),
            row.getSourceCurrency(), row.getSourceAmount(), row.getTargetCurrency(), row.getTargetAmount(),
            row.getConversionRate(), row.getRealizedGainLossUgx(), row.getIdempotencyKey(), row.getCreatedAt());
    }

    @Transactional
    public FinanceDtos.SponsorConsolidatedInvoiceResponse createSponsorConsolidatedInvoice(
        UUID sponsorshipId, FinanceDtos.SponsorConsolidatedInvoiceRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        if (sponsorships == null || sponsorshipAllocations == null || sponsorInvoices == null
            || sponsorInvoiceLines == null) {
            throw new IllegalStateException("Sponsor consolidated billing is not configured");
        }
        var existing = sponsorInvoices.findByInstitutionIdAndSponsorshipIdAndAcademicPeriodId(
            tenant, sponsorshipId, request.academicPeriodId()).orElse(null);
        if (existing != null) return sponsorConsolidatedResponse(existing, tenant);
        Sponsorship sponsorship = sponsorships.findByIdAndInstitutionId(sponsorshipId, tenant)
            .filter(Sponsorship::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Active sponsorship not found"));
        periods.findByIdAndInstitutionId(request.academicPeriodId(), tenant)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        List<SponsorshipAllocation> allocationsForSponsor = sponsorshipAllocations
            .findAllByInstitutionIdAndSponsorshipId(tenant, sponsorshipId).stream()
            .filter(row -> row.getAcademicPeriodId().equals(request.academicPeriodId()))
            .filter(row -> List.of("APPROVED", "PARTIALLY_PAID", "ALLOCATED").contains(row.getStatus()))
            .toList();
        if (allocationsForSponsor.isEmpty()) {
            throw new IllegalArgumentException("No approved student allocations exist for this sponsor and period");
        }
        String number = "SP-" + sponsorshipId.toString().replace("-", "").substring(0, 10)
            + "-" + request.academicPeriodId().toString().replace("-", "").substring(0, 10);
        List<PendingSponsorLine> pendingLines = new java.util.ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (SponsorshipAllocation allocation : allocationsForSponsor) {
            BigDecimal remainingAward = allocation.getAllocatedAmount().subtract(allocation.getPaidAmount())
                .max(BigDecimal.ZERO);
            if (remainingAward.signum() == 0) continue;
            List<Invoice> studentInvoices = invoices.findAllByInstitutionIdAndStudentId(tenant, allocation.getStudentId())
                .stream().filter(row -> row.getStatus() == InvoiceStatus.POSTED)
                .filter(row -> row.getAcademicPeriodId().equals(request.academicPeriodId()))
                .filter(row -> row.getCurrency().equals(sponsorship.getCurrency()))
                .sorted(java.util.Comparator.comparing(Invoice::getDueOn)).toList();
            for (Invoice studentInvoice : studentInvoices) {
                BigDecimal amount = outstanding(studentInvoice, tenant).min(remainingAward);
                if (amount.signum() <= 0) continue;
                pendingLines.add(new PendingSponsorLine(allocation.getStudentId(), studentInvoice.getId(), amount));
                total = total.add(amount);
                remainingAward = remainingAward.subtract(amount);
                if (remainingAward.signum() == 0) break;
            }
        }
        if (pendingLines.isEmpty()) {
            throw new IllegalArgumentException("No outstanding student fees are eligible for sponsor billing");
        }
        SponsorConsolidatedInvoice consolidated = new SponsorConsolidatedInvoice(sponsorshipId,
            request.academicPeriodId(), number, sponsorship.getCurrency(), money(total));
        consolidated.assignInstitutionId(tenant);
        sponsorInvoices.save(consolidated);
        for (PendingSponsorLine pending : pendingLines) {
            SponsorConsolidatedInvoiceLine line = new SponsorConsolidatedInvoiceLine(consolidated.getId(),
                pending.studentId(), pending.invoiceId(), money(pending.amount()));
            line.assignInstitutionId(tenant);
            sponsorInvoiceLines.save(line);
        }
        audit.record(actorId(), "ISSUE_CONSOLIDATED_BILL", "SPONSOR_INVOICE", consolidated.getId().toString(),
            "Sponsor consolidated invoice issued for " + pendingLines.size() + " student fee lines");
        return sponsorConsolidatedResponse(consolidated, tenant);
    }

    @Transactional(readOnly = true)
    public List<FinanceDtos.SponsorConsolidatedInvoiceResponse> sponsorConsolidatedInvoices() {
        UUID tenant = TenantContext.requireInstitutionId();
        if (sponsorInvoices == null) return List.of();
        return sponsorInvoices.findAllByInstitutionIdOrderByCreatedAtDesc(tenant).stream()
            .map(row -> sponsorConsolidatedResponse(row, tenant)).toList();
    }

    private FinanceDtos.SponsorConsolidatedInvoiceResponse sponsorConsolidatedResponse(
        SponsorConsolidatedInvoice row, UUID tenant) {
        Sponsorship sponsorship = sponsorships.findByIdAndInstitutionId(row.getSponsorshipId(), tenant)
            .orElseThrow(() -> new IllegalStateException("Sponsor record is missing"));
        List<FinanceDtos.SponsorConsolidatedInvoiceLineResponse> linesForResponse =
            sponsorInvoiceLines.findAllByInstitutionIdAndConsolidatedInvoiceId(tenant, row.getId()).stream()
                .map(line -> {
                    var student = students.findByIdAndInstitutionId(line.getStudentId(), tenant)
                        .orElseThrow(() -> new IllegalStateException("Sponsor invoice student is missing"));
                    Invoice source = invoices.findByIdAndInstitutionId(line.getSourceInvoiceId(), tenant)
                        .orElseThrow(() -> new IllegalStateException("Sponsor invoice source fee invoice is missing"));
                    return new FinanceDtos.SponsorConsolidatedInvoiceLineResponse(student.getId(),
                        student.getStudentNumber(), student.getFirstName() + " " + student.getLastName(),
                        source.getInvoiceNumber(), line.getAmount());
                }).toList();
        return new FinanceDtos.SponsorConsolidatedInvoiceResponse(row.getId(), row.getSponsorshipId(),
            row.getAcademicPeriodId(), sponsorship.getSponsorName(), row.getInvoiceNumber(), row.getCurrency(),
            row.getTotalAmount(), row.getStatus(), row.getCreatedAt(), linesForResponse);
    }

    private record PendingSponsorLine(UUID studentId, UUID invoiceId, BigDecimal amount) {}

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setApprovalEngine(com.server.TIMS.governance.application.ApprovalEngineService approvalEngine) {
        this.approvalEngine = approvalEngine;
    }

    @Transactional
    public FinanceDtos.AdjustmentResponse decideAdjustment(UUID id,FinanceDtos.AdjustmentDecision decision){
        UUID tenant=TenantContext.requireInstitutionId();
        FinanceAdjustment row=adjustments.findByIdAndInstitutionId(id,tenant).orElseThrow(()->new IllegalArgumentException("Adjustment not found"));
        students.findByIdAndInstitutionIdForUpdate(row.getStudentId(),tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        row=adjustments.findByIdAndInstitutionId(id,tenant).orElseThrow(()->new IllegalArgumentException("Adjustment not found"));
        UUID reviewer=actorId();
        if (approvalEngine != null) {
            var progress = approvalEngine.advanceConfiguredWorkflow(
                "FINANCE_ADJUSTMENT", "FINANCE_ADJUSTMENT", id,
                decision.approved() ? "APPROVE" : "REJECT", decision.note().trim());
            if (progress.isPresent()) {
                if ("APPROVED".equals(progress.get().status())) {
                    row.approve(reviewer, decision.note().trim());
                    LedgerEntryType type = row.getAdjustmentType() == AdjustmentType.CREDIT
                        ? LedgerEntryType.CREDIT : LedgerEntryType.DEBIT;
                    postLedger(row.getStudentId(), row.getCurrency(), row.getAmount(), type,
                        "ADJUSTMENT", row.getId(), row.getReason());
                    audit.record(reviewer, "APPROVE_ADJUSTMENT", "FINANCE_ADJUSTMENT", id.toString(),
                        "Student account adjustment approved: " + decision.note().trim());
                } else if ("REJECTED".equals(progress.get().status())) {
                    row.reject(reviewer, decision.note().trim());
                    audit.record(reviewer, "REJECT_ADJUSTMENT", "FINANCE_ADJUSTMENT", id.toString(),
                        "Student account adjustment rejected: " + decision.note().trim());
                }
                return adjustment(row);
            }
        }
        requireDecisionAuthority("finance:approve");
        if(decision.approved()){
            row.approve(reviewer,decision.note().trim());
            LedgerEntryType type=row.getAdjustmentType()==AdjustmentType.CREDIT?LedgerEntryType.CREDIT:LedgerEntryType.DEBIT;
            postLedger(row.getStudentId(),row.getCurrency(),row.getAmount(),type,"ADJUSTMENT",row.getId(),row.getReason());
        }else row.reject(reviewer,decision.note().trim());
        audit.record(reviewer,decision.approved()?"APPROVE_ADJUSTMENT":"REJECT_ADJUSTMENT","FINANCE_ADJUSTMENT",id.toString(),"Student account adjustment reviewed: "+decision.note().trim());
        return adjustment(row);
    }

    @Transactional
    public FinanceDtos.RefundResponse requestRefund(FinanceDtos.RefundRequestDto request){
        UUID tenant=TenantContext.requireInstitutionId();
        RefundRequest existing=refunds.findByInstitutionIdAndIdempotencyKey(tenant,request.idempotencyKey().trim()).orElse(null);
        if(existing!=null){
            if(!existing.getStudentId().equals(request.studentId())||!existing.getAmount().equals(money(request.amount()))||
                !existing.getCurrency().equals(request.currency())||!existing.getReason().equals(request.reason().trim()))
                throw new IllegalArgumentException("Idempotency key was already used with different refund details");
            return refund(existing);
        }
        students.findByIdAndInstitutionIdForUpdate(request.studentId(),tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        BigDecimal balance=balance(request.studentId(),request.currency(),tenant);
        BigDecimal pending=refunds.findAllByInstitutionIdAndStatus(tenant,RefundStatus.PENDING).stream()
            .filter(row->row.getStudentId().equals(request.studentId())&&row.getCurrency().equals(request.currency()))
            .map(RefundRequest::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        BigDecimal availableCredit=balance.negate().subtract(pending);
        if(request.amount().compareTo(availableCredit)>0)throw new IllegalArgumentException("Refund exceeds the student's available credit");
        RefundRequest row=new RefundRequest(request.studentId(),request.currency(),money(request.amount()),request.reason().trim(),request.idempotencyKey().trim());
        row.assignInstitutionId(tenant);refunds.save(row);audit.record(actorId(),"REQUEST_REFUND","REFUND",row.getId().toString(),"Refund request submitted");
        if (approvalEngine != null) {
            approvalEngine.submitIfConfigured("FINANCE_REFUND", "REFUND", row.getId().toString(), null,
                "Refund " + row.getAmount() + " " + row.getCurrency(), row.getReason());
        }
        return refund(row);
    }

    @Transactional
    public FinanceDtos.RefundResponse recordRefundPayout(UUID id,FinanceDtos.RefundPayoutRequest request){
        UUID tenant=TenantContext.requireInstitutionId();
        RefundRequest row=refunds.findByIdAndInstitutionId(id,tenant).orElseThrow(()->new IllegalArgumentException("Refund request not found"));
        UUID actor=actorId();
        row.recordPayout(actor,request.payoutReference().trim());
        if (refundTransactions != null) {
            RefundTransaction transaction = new RefundTransaction(row.getId(), request.payoutReference().trim(),
                row.getAmount(), "COMPLETED", row.getPaidOutAt());
            transaction.assignInstitutionId(tenant);
            refundTransactions.save(transaction);
        }
        audit.record(actor,"REFUND_PAYOUT","REFUND",id.toString(),"Refund paid out ref="+request.payoutReference().trim());
        return refund(row);
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.RefundTransactionResponse> refundTransactions(UUID refundRequestId){
        UUID tenant=TenantContext.requireInstitutionId();
        refunds.findByIdAndInstitutionId(refundRequestId,tenant).orElseThrow(()->new IllegalArgumentException("Refund request not found"));
        if (refundTransactions == null) throw new IllegalStateException("Refund transactions are not configured");
        return refundTransactions.findAllByInstitutionIdAndRefundRequestIdOrderByProcessedAtDesc(tenant,refundRequestId)
            .stream().map(this::refundTransaction).toList();
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.SponsorshipAllocationResponse> sponsorshipAllocations(UUID sponsorshipId){
        UUID tenant=TenantContext.requireInstitutionId();
        if (sponsorshipAllocations == null) throw new IllegalStateException("Sponsorship allocations are not configured");
        List<SponsorshipAllocation> rows = sponsorshipId != null
            ? sponsorshipAllocations.findAllByInstitutionIdAndSponsorshipId(tenant, sponsorshipId)
            : sponsorshipAllocations.findAllByInstitutionId(tenant);
        return rows.stream().map(this::sponsorshipAllocation).toList();
    }

    @Transactional
    public FinanceDtos.SponsorshipAllocationResponse recordSponsorshipDisbursement(UUID allocationId, FinanceDtos.SponsorshipDisbursementRequest request){
        UUID tenant=TenantContext.requireInstitutionId();
        if (sponsorshipAllocations == null) throw new IllegalStateException("Sponsorship allocations are not configured");
        SponsorshipAllocation row = sponsorshipAllocations.findByIdAndInstitutionId(allocationId, tenant)
            .orElseThrow(()->new IllegalArgumentException("Sponsorship allocation not found"));
        if ("FULLY_PAID".equals(row.getStatus())) throw new IllegalArgumentException("Sponsorship allocation is already fully disbursed");
        row.recordDisbursement(money(request.amount()), request.reference().trim());
        audit.record(actorId(),"SPONSORSHIP_DISBURSEMENT","SPONSORSHIP_ALLOCATION",allocationId.toString(),
            "Disbursement recorded ref="+request.reference().trim()+" amount="+request.amount());
        return sponsorshipAllocation(row);
    }

    @Transactional(readOnly=true)
    public List<FinanceDtos.RefundResponse> pendingRefunds(){UUID tenant=TenantContext.requireInstitutionId();return refunds.findAllByInstitutionIdAndStatus(tenant,RefundStatus.PENDING).stream().map(this::refund).toList();}
    @Transactional(readOnly=true)
    public List<FinanceDtos.RefundResponse> refunds(){UUID tenant=TenantContext.requireInstitutionId();return refunds.findAllByInstitutionId(tenant).stream().map(this::refund).toList();}

    @Transactional
    public FinanceDtos.RefundResponse decideRefund(UUID id,FinanceDtos.RefundDecision decision){
        UUID tenant=TenantContext.requireInstitutionId();
        RefundRequest initial=refunds.findByIdAndInstitutionId(id,tenant).orElseThrow(()->new IllegalArgumentException("Refund request not found"));
        students.findByIdAndInstitutionIdForUpdate(initial.getStudentId(),tenant).orElseThrow(()->new IllegalArgumentException("Student not found"));
        RefundRequest row=refunds.findByIdAndInstitutionId(id,tenant).orElseThrow(()->new IllegalArgumentException("Refund request not found"));
        UUID reviewer=actorId();
        if (approvalEngine != null) {
            var progress = approvalEngine.advanceConfiguredWorkflow(
                "FINANCE_REFUND", "REFUND", id,
                decision.approved() ? "APPROVE" : "REJECT", decision.note().trim());
            if (progress.isPresent()) {
                if ("APPROVED".equals(progress.get().status())) {
                    BigDecimal balance=balance(row.getStudentId(),row.getCurrency(),tenant);
                    BigDecimal pending=refunds.findAllByInstitutionIdAndStatus(tenant,RefundStatus.PENDING).stream()
                        .filter(candidate->candidate.getStudentId().equals(row.getStudentId())&&candidate.getCurrency().equals(row.getCurrency()))
                        .map(RefundRequest::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
                    if(row.getAmount().compareTo(balance.negate().subtract(pending.subtract(row.getAmount())))>0)
                        throw new IllegalArgumentException("Refund exceeds the student's available credit");
                    row.approve(reviewer,decision.note().trim());
                    postLedger(row.getStudentId(),row.getCurrency(),row.getAmount(),LedgerEntryType.DEBIT,
                        "REFUND",row.getId(),"Refund approved: "+row.getReason());
                    audit.record(reviewer, "APPROVE_REFUND", "REFUND", id.toString(),
                        "Refund approved: " + decision.note().trim());
                } else if ("REJECTED".equals(progress.get().status())) {
                    row.reject(reviewer,decision.note().trim());
                    audit.record(reviewer, "REJECT_REFUND", "REFUND", id.toString(),
                        "Refund rejected: " + decision.note().trim());
                }
                return refund(row);
            }
        }
        requireDecisionAuthority("finance:approve");
        if(decision.approved()){
            BigDecimal balance=balance(row.getStudentId(),row.getCurrency(),tenant);
            BigDecimal pending=refunds.findAllByInstitutionIdAndStatus(tenant,RefundStatus.PENDING).stream()
                .filter(candidate->candidate.getStudentId().equals(row.getStudentId())&&candidate.getCurrency().equals(row.getCurrency()))
                .map(RefundRequest::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
            if(row.getAmount().compareTo(balance.negate().subtract(pending.subtract(row.getAmount())))>0)
                throw new IllegalArgumentException("Refund exceeds the student's available credit");
            row.approve(reviewer,decision.note().trim());
            postLedger(row.getStudentId(),row.getCurrency(),row.getAmount(),LedgerEntryType.DEBIT,"REFUND",row.getId(),"Refund approved: "+row.getReason());
        }else row.reject(reviewer,decision.note().trim());
        audit.record(reviewer,decision.approved()?"APPROVE_REFUND":"REJECT_REFUND","REFUND",id.toString(),"Refund request reviewed: "+decision.note().trim());
        return refund(row);
    }

    @Transactional
    public FinanceDtos.ReconciliationBatchResponse importReconciliation(FinanceDtos.ReconciliationImportRequest request){
        UUID tenant=TenantContext.requireInstitutionId();
        String hash=payloadHash(request);
        ReconciliationBatch existing=batches.findByInstitutionIdAndIdempotencyKey(tenant,request.idempotencyKey().trim()).orElse(null);
        if(existing!=null){
            if(!existing.getPayloadHash().equals(hash))throw new IllegalArgumentException("Reconciliation idempotency key was already used with a different file");
            return reconciliationBatch(existing,tenant);
        }
        ReconciliationBatch batch=new ReconciliationBatch(request.idempotencyKey().trim(),hash,request.currency());
        batch.assignInstitutionId(tenant);batches.save(batch);
        java.util.Set<String> references = new java.util.HashSet<>();
        int rowNumber = 0;
        for(FinanceDtos.ReconciliationLineRequest line:request.transactions()){
            rowNumber++;
            String reference=line.externalReference().trim();
            String normalizedReference = reference.toLowerCase(Locale.ROOT);
            if (!references.add(normalizedReference)) {
                saveReconciliationSkip(batch, tenant, rowNumber, reference,
                    "Duplicate external reference in this import; the first row is retained");
                continue;
            }
            if(reconciliationItems.findByInstitutionIdAndExternalReferenceIgnoreCase(tenant,reference).isPresent()||
                payments.findByInstitutionIdAndPaymentReferenceIgnoreCase(tenant,reference).isPresent()) {
                saveReconciliationSkip(batch, tenant, rowNumber, reference,
                    "External payment reference has already been imported");
                continue;
            }
            var student=students.findByIdAndInstitutionIdForUpdate(line.studentId(),tenant).orElseThrow(()->new IllegalArgumentException("Student not found for payment "+reference));
            UUID payerAccountId=sponsorPayerAccountId(line.sponsorEmail(),tenant);
            requireConsentedSponsorPayer(payerAccountId,student.getId(),tenant);
            PaymentReceipt receipt=new PaymentReceipt(reference,"reconciliation:"+reference,student.getId(),request.currency(),money(line.amount()),line.paymentMethod().trim(),payerAccountId);
            receipt.assignInstitutionId(tenant);payments.save(receipt);
            postLedger(student.getId(),request.currency(),money(line.amount()),LedgerEntryType.CREDIT,"PAYMENT",receipt.getId(),"Reconciled payment "+reference);
            ReconciliationItemStatus itemStatus=ReconciliationItemStatus.UNAPPLIED;
            String message="Payment recorded as unapplied funds";
            if(line.invoiceNumber()!=null&&!line.invoiceNumber().isBlank()){
                Invoice invoiceInitial=invoices.findByInstitutionIdAndInvoiceNumberIgnoreCase(tenant,line.invoiceNumber().trim()).orElseThrow(()->new IllegalArgumentException("Invoice not found for payment "+reference));
                Invoice invoice=invoices.findByIdAndInstitutionIdForUpdate(invoiceInitial.getId(),tenant).orElseThrow(()->new IllegalArgumentException("Invoice not found for payment "+reference));
                if(!invoice.getStudentId().equals(student.getId())||!invoice.getCurrency().equals(request.currency()))throw new IllegalArgumentException("Invoice and payment student/currency must match for "+reference);
                if(invoice.getStatus()!=InvoiceStatus.POSTED)throw new IllegalArgumentException("Invoice must be posted before allocating payment "+reference);
                BigDecimal amount=money(line.amount());
                if(amount.compareTo(outstanding(invoice,tenant))>0)throw new IllegalArgumentException("Payment exceeds invoice balance for "+reference);
                PaymentAllocation allocation=new PaymentAllocation(receipt.getId(),invoice.getId(),amount);allocation.assignInstitutionId(tenant);allocations.save(allocation);
                itemStatus=ReconciliationItemStatus.MATCHED;message="Payment allocated to invoice";
            }
            ReconciliationItem item=new ReconciliationItem(batch.getId(),reference,student.getId(),line.invoiceNumber(),money(line.amount()),itemStatus,receipt.getId(),message);
            item.assignInstitutionId(tenant);reconciliationItems.save(item);
        }
        audit.record(actorId(),"IMPORT","RECONCILIATION_BATCH",batch.getId().toString(),"Payment reconciliation batch imported");
        return reconciliationBatch(batch,tenant);
    }

    @Transactional
    public FinanceDtos.ReconciliationBatchResponse importBankFeed(FinanceDtos.BankFeedImportRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        List<List<String>> records = parseBankCsv(request.csv());
        if (records.size() < 2 || records.size() > 2001) {
            throw new IllegalArgumentException("Bank CSV must contain a header and between 1 and 2000 transactions");
        }
        List<String> header = records.get(0).stream().map(value -> value.trim().toLowerCase(Locale.ROOT)).toList();
        if (!header.equals(List.of("externalreference", "amount", "transactiondate", "description"))) {
            throw new IllegalArgumentException("Bank CSV columns must be externalReference,amount,transactionDate,description");
        }
        String normalizedCurrency = request.currency().trim().toUpperCase(Locale.ROOT);
        String payloadHash = sha256Hex(normalizedCurrency + "\n" + request.csv());
        ReconciliationBatch prior = batches.findByInstitutionIdAndIdempotencyKey(
            tenant, request.idempotencyKey().trim()).orElse(null);
        if (prior != null) {
            if (!prior.getPayloadHash().equals(payloadHash)) {
                throw new IllegalArgumentException("Bank feed idempotency key was reused with different content");
            }
            return reconciliationBatch(prior, tenant);
        }
        ReconciliationBatch batch = new ReconciliationBatch(request.idempotencyKey().trim(),
            payloadHash, normalizedCurrency);
        batch.assignInstitutionId(tenant);
        batches.save(batch);
        java.util.Set<String> references = new java.util.HashSet<>();
        int importedCount = 0;
        for (int index = 1; index < records.size(); index++) {
            List<String> columns = records.get(index);
            if (columns.size() != 4) throw new IllegalArgumentException("Bank CSV row " + (index + 1) + " must have 4 columns");
            String reference = columns.get(0).trim();
            if (reference.isBlank() || reference.length() > 60) {
                throw new IllegalArgumentException("Bank CSV contains an empty or oversized external reference");
            }
            String normalizedReference = reference.toLowerCase(Locale.ROOT);
            if (!references.add(normalizedReference)) {
                saveReconciliationSkip(batch, tenant, index + 1, reference,
                    "Duplicate external reference in this import; the first row is retained");
                continue;
            }
            if (reconciliationItems.findByInstitutionIdAndExternalReferenceIgnoreCase(tenant, reference).isPresent()
                || payments.findByInstitutionIdAndPaymentReferenceIgnoreCase(tenant, reference).isPresent()) {
                saveReconciliationSkip(batch, tenant, index + 1, reference,
                    "Bank reference has already been imported");
                continue;
            }
            BigDecimal amount;
            java.time.LocalDate transactionDate;
            try {
                amount = money(new BigDecimal(columns.get(1).trim()));
                transactionDate = java.time.LocalDate.parse(columns.get(2).trim());
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException("Bank CSV row " + (index + 1) + " contains an invalid amount or date");
            }
            if (amount.signum() <= 0) throw new IllegalArgumentException("Bank CSV amounts must be positive");
            String description = columns.get(3).trim();
            if (description.length() > 170) description = description.substring(0, 170);
            String note = "Imported from bank feed on " + transactionDate
                + (description.isBlank() ? "" : ": " + description);
            ReconciliationItem item = new ReconciliationItem(batch.getId(), reference, null, null, amount,
                ReconciliationItemStatus.UNMATCHED, null, note);
            item.assignInstitutionId(tenant);
            reconciliationItems.save(item);
            importedCount++;
        }
        audit.record(actorId(), "IMPORT_BANK_FEED", "RECONCILIATION_BATCH", batch.getId().toString(),
            "Imported " + importedCount + " unmatched bank transactions; "
                + reconciliationImportSkips.findAllByInstitutionIdAndBatchIdOrderByRowNumberAsc(
                    tenant, batch.getId()).size() + " duplicates skipped");
        return reconciliationBatch(batch, tenant);
    }

    @Transactional
    public FinanceDtos.ReconciliationBatchResponse importMt940(FinanceDtos.Mt940ImportRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        String statement = request.statement();
        if (statement == null || statement.length() > 500000) {
            throw new IllegalArgumentException("MT940 statement is empty or too large");
        }
        String normalizedCurrency = request.currency().trim().toUpperCase(Locale.ROOT);
        String payloadHash = sha256Hex(normalizedCurrency + "\n" + statement);
        ReconciliationBatch prior = batches.findByInstitutionIdAndIdempotencyKey(
            tenant, request.idempotencyKey().trim()).orElse(null);
        if (prior != null) {
            if (!prior.getPayloadHash().equals(payloadHash)) {
                throw new IllegalArgumentException("MT940 idempotency key was reused with different content");
            }
            return reconciliationBatch(prior, tenant);
        }
        ReconciliationBatch batch = new ReconciliationBatch(request.idempotencyKey().trim(),
            payloadHash, normalizedCurrency);
        batch.assignInstitutionId(tenant);
        batches.save(batch);
        int imported = 0;
        int transactionRow = 0;
        java.util.Set<String> references = new java.util.HashSet<>();
        String description = "";
        for (String rawLine : statement.replace("\r", "").split("\\n")) {
            String line = rawLine.trim();
            if (line.startsWith(":86:")) {
                description = line.substring(4).trim();
                continue;
            }
            if (!line.startsWith(":61:")) continue;
            transactionRow++;
            String value = line.substring(4);
            if (value.length() < 11) throw new IllegalArgumentException("Invalid MT940 :61: transaction line");
            String dateText = value.substring(0, 6);
            java.time.LocalDate date;
            try {
                int year = Integer.parseInt("20" + dateText.substring(0, 2));
                int month = Integer.parseInt(dateText.substring(2, 4));
                int day = Integer.parseInt(dateText.substring(4, 6));
                date = java.time.LocalDate.of(year, month, day);
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException("Invalid MT940 transaction date");
            }
            int markIndex = -1;
            char mark = ' ';
            boolean reversal = false;
            for (int i = 6; i < value.length(); i++) {
                char candidate = value.charAt(i);
                if (candidate == 'C' || candidate == 'D') {
                    markIndex = i;
                    mark = candidate;
                    reversal = i > 6 && value.charAt(i - 1) == 'R';
                    break;
                }
            }
            if (markIndex < 0) throw new IllegalArgumentException("Invalid MT940 debit/credit marker");
            String amountPart = value.substring(markIndex + 1);
            amountPart = amountPart.replaceFirst("^[A-Z]{3}", "");
            amountPart = amountPart.replaceAll("[^0-9,.].*$", "").replace(",", ".");
            BigDecimal amount;
            try {
                amount = money(new BigDecimal(amountPart));
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException("Invalid MT940 transaction amount");
            }
            if (amount.signum() <= 0) throw new IllegalArgumentException("MT940 amounts must be positive");
            boolean debit = mark == 'D';
            if (reversal) debit = !debit;
            if (debit) amount = amount.negate();
            String reference = value.contains("//") ? value.substring(value.indexOf("//") + 2).trim() : "";
            if (reference.length() > 60) reference = reference.substring(0, 60);
            if (reference.isBlank()) {
                reference = "MT940-" + batch.getId().toString().substring(0, 8) + "-" + transactionRow;
            }
            String normalizedReference = reference.toLowerCase(Locale.ROOT);
            if (!references.add(normalizedReference)) {
                saveReconciliationSkip(batch, tenant, transactionRow, reference,
                    "Duplicate MT940 reference in this statement; the first transaction is retained");
                description = "";
                continue;
            }
            if (reconciliationItems.findByInstitutionIdAndExternalReferenceIgnoreCase(tenant, reference).isPresent()
                || payments.findByInstitutionIdAndPaymentReferenceIgnoreCase(tenant, reference).isPresent()) {
                saveReconciliationSkip(batch, tenant, transactionRow, reference,
                    "MT940 reference has already been imported");
                description = "";
                continue;
            }
            ReconciliationItem item = new ReconciliationItem(batch.getId(), reference, null, null,
                amount.abs(), ReconciliationItemStatus.UNMATCHED, null,
                "Imported from MT940 " + date + (description.isBlank() ? "" : ": " + description));
            item.assignInstitutionId(tenant);
            reconciliationItems.save(item);
            imported++;
            description = "";
        }
        if (transactionRow == 0) throw new IllegalArgumentException("MT940 statement contains no :61: transactions");
        audit.record(actorId(), "IMPORT_MT940", "RECONCILIATION_BATCH", batch.getId().toString(),
            "Imported " + imported + " MT940 bank transactions; "
                + reconciliationImportSkips.findAllByInstitutionIdAndBatchIdOrderByRowNumberAsc(
                    tenant, batch.getId()).size() + " duplicates skipped");
        return reconciliationBatch(batch, tenant);
    }

    @Transactional
    public FinanceDtos.ReconciliationBatchResponse matchBankFeedItem(UUID itemId,
        FinanceDtos.BankFeedMatchRequest request) {
        UUID tenant = TenantContext.requireInstitutionId();
        ReconciliationItem item = reconciliationItems.findByIdAndInstitutionId(itemId, tenant)
            .orElseThrow(() -> new IllegalArgumentException("Bank feed item not found"));
        if (item.getStatus() != ReconciliationItemStatus.UNMATCHED) {
            throw new IllegalArgumentException("Only unmatched bank feed items can be matched");
        }
        ReconciliationBatch batch = batches.findByIdAndInstitutionId(item.getBatchId(), tenant)
            .orElseThrow(() -> new IllegalStateException("Bank feed batch is missing"));
        Invoice invoice = invoices.findByIdAndInstitutionIdForUpdate(request.invoiceId(), tenant)
            .orElseThrow(() -> new IllegalArgumentException("Invoice not found"));
        if (invoice.getStatus() != InvoiceStatus.POSTED || !invoice.getStudentId().equals(request.studentId())
            || !invoice.getCurrency().equals(batch.getCurrency())) {
            throw new IllegalArgumentException("Bank transaction, student, and posted invoice must have matching currency and ownership");
        }
        BigDecimal amount = money(item.getAmount());
        if (amount.compareTo(outstanding(invoice, tenant)) > 0) {
            throw new IllegalArgumentException("Bank transaction exceeds the selected invoice's outstanding balance");
        }
        var student = students.findByIdAndInstitutionIdForUpdate(request.studentId(), tenant)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        FinanceDtos.PaymentResponse payment = recordPayment(new FinanceDtos.PaymentRequest(item.getExternalReference(),
            "bf:" + batch.getId() + ":" + item.getExternalReference(), student.getId(), batch.getCurrency(),
            amount, "BANK_FEED"));
        allocatePayment(payment.id(), new FinanceDtos.AllocationRequest(invoice.getId(), amount));
        item.match(student.getId(), invoice.getInvoiceNumber(), payment.id(),
            "Matched bank feed transaction to invoice " + invoice.getInvoiceNumber());
        reconciliationItems.save(item);
        audit.record(actorId(), "MATCH_BANK_FEED_ITEM", "RECONCILIATION_ITEM", itemId.toString(),
            "Bank feed payment matched and allocated to invoice");
        return reconciliationBatch(batch, tenant);
    }

    private List<List<String>> parseBankCsv(String csv) {
        if (csv == null || csv.isBlank() || csv.length() > 1_000_000) {
            throw new IllegalArgumentException("Bank CSV is empty or exceeds the 1 MB limit");
        }
        List<List<String>> rows = new java.util.ArrayList<>();
        List<String> row = new java.util.ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int index = 0; index < csv.length(); index++) {
            char current = csv.charAt(index);
            if (quoted) {
                if (current == '"' && index + 1 < csv.length() && csv.charAt(index + 1) == '"') {
                    field.append('"');
                    index++;
                } else if (current == '"') {
                    quoted = false;
                } else {
                    field.append(current);
                }
            } else if (current == '"' && field.isEmpty()) {
                quoted = true;
            } else if (current == ',') {
                row.add(field.toString());
                field.setLength(0);
            } else if (current == '\n' || current == '\r') {
                if (current == '\r' && index + 1 < csv.length() && csv.charAt(index + 1) == '\n') index++;
                row.add(field.toString());
                field.setLength(0);
                if (row.stream().anyMatch(value -> !value.isBlank())) {
                    rows.add(List.copyOf(row));
                    if (rows.size() > 2001) throw new IllegalArgumentException("Bank CSV exceeds 2000 transaction rows");
                }
                row.clear();
            } else {
                field.append(current);
            }
            if (field.length() > 2000) throw new IllegalArgumentException("Bank CSV field exceeds 2000 characters");
        }
        if (quoted) throw new IllegalArgumentException("Bank CSV contains an unterminated quoted field");
        row.add(field.toString());
        if (row.stream().anyMatch(value -> !value.isBlank())) {
            rows.add(List.copyOf(row));
            if (rows.size() > 2001) throw new IllegalArgumentException("Bank CSV exceeds 2000 transaction rows");
        }
        return rows;
    }

    private BigDecimal balance(UUID studentId,String currency,UUID tenant){
        return ledger.findAllByInstitutionIdAndStudentIdOrderByPostedAtAsc(tenant,studentId).stream().filter(row->row.getCurrency().equals(currency))
            .map(row->row.getEntryType()==LedgerEntryType.DEBIT?row.getAmount():row.getAmount().negate()).reduce(BigDecimal.ZERO,BigDecimal::add);
    }
    private LedgerEntry postLedger(UUID studentId,String currency,BigDecimal amount,LedgerEntryType type,String sourceType,UUID sourceId,String description){
        UUID tenant=TenantContext.requireInstitutionId();
        if(ledger.existsByInstitutionIdAndSourceTypeAndSourceIdAndEntryType(tenant,sourceType,sourceId,type))
            throw new IllegalArgumentException("Ledger source has already been posted");
        LedgerEntry entry=new LedgerEntry(studentId,currency,money(amount),type,sourceType,sourceId,description);
        entry.assignInstitutionId(tenant);ledger.save(entry);
        if (generalLedger != null) {
            generalLedger.post(tenant, currency, amount, type, sourceType, sourceId, description);
        }
        return entry;
    }

    @Transactional
    public void postLibraryFine(UUID institutionId, UUID studentId, String currency,
                                BigDecimal amount, UUID fineChargeId, String description) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Library fine charges must be positive");
        }
        students.findByIdAndInstitutionIdForUpdate(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Library fine student not found"));
        if (ledger.existsByInstitutionIdAndSourceTypeAndSourceIdAndEntryType(
            institutionId, "LIBRARY_FINE", fineChargeId, LedgerEntryType.DEBIT)) {
            return;
        }
        LedgerEntry entry = new LedgerEntry(studentId, currency, money(amount), LedgerEntryType.DEBIT,
            "LIBRARY_FINE", fineChargeId, description);
        entry.assignInstitutionId(institutionId);
        ledger.save(entry);
        boolean alreadyRestricted = !financialHolds
            .findAllByInstitutionIdAndStudentIdAndActiveTrue(institutionId, studentId).isEmpty();
        if (!alreadyRestricted) {
            FinancialHold hold = new FinancialHold(studentId,
                "Library fine outstanding: " + description, null);
            hold.assignInstitutionId(institutionId);
            financialHolds.save(hold);
        }
        if (generalLedger != null) {
            generalLedger.post(institutionId, currency, amount, LedgerEntryType.DEBIT,
                "LIBRARY_FINE", fineChargeId, description);
        }
        audit.recordForInstitution(institutionId, null, "POST_FINE", "LIBRARY_FINE",
            fineChargeId.toString(), description);
    }

    @Transactional(readOnly = true)
    public FinanceDtos.GeneralLedgerReport generalLedgerReport(String reportType,
                                                                java.time.LocalDate from,
                                                                java.time.LocalDate to) {
        if (generalLedger == null) throw new IllegalStateException("General ledger is not configured");
        if (!List.of("TRIAL_BALANCE", "INCOME_STATEMENT", "BALANCE_SHEET").contains(reportType)) {
            throw new IllegalArgumentException("Unsupported general ledger report");
        }
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("Report start date must not be after end date");
        }
        return generalLedger.report(reportType, from, to);
    }

    @Transactional
    public void postAccommodationDamage(UUID institutionId, UUID studentId, String currency,
                                        BigDecimal amount, UUID damageChargeId, String description) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Accommodation damage charges must be positive");
        }
        students.findByIdAndInstitutionIdForUpdate(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Accommodation damage student not found"));
        if (ledger.existsByInstitutionIdAndSourceTypeAndSourceIdAndEntryType(
            institutionId, "ACCOMMODATION_DAMAGE", damageChargeId, LedgerEntryType.DEBIT)) {
            return;
        }
        LedgerEntry entry = new LedgerEntry(studentId, currency, money(amount), LedgerEntryType.DEBIT,
            "ACCOMMODATION_DAMAGE", damageChargeId, description);
        entry.assignInstitutionId(institutionId);
        ledger.save(entry);
        audit.recordForInstitution(institutionId, null, "POST_DAMAGE_CHARGE", "ACCOMMODATION_DAMAGE",
            damageChargeId.toString(), description);
    }

    private BigDecimal outstanding(Invoice invoice,UUID tenant){
        BigDecimal allocated=allocations.findAllByInstitutionIdAndInvoiceId(tenant,invoice.getId()).stream().map(PaymentAllocation::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        return money(invoice.getTotalAmount().subtract(allocated).max(BigDecimal.ZERO));
    }
    private BigDecimal unapplied(PaymentReceipt payment,UUID tenant){
        BigDecimal allocated=allocations.findAllByInstitutionIdAndPaymentId(tenant,payment.getId()).stream().map(PaymentAllocation::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        return money(payment.getAmount().subtract(allocated).max(BigDecimal.ZERO));
    }
    private BigDecimal money(BigDecimal value){return value.setScale(4,RoundingMode.HALF_UP);}
    private FinanceDtos.FeeScheduleResponse feeSchedule(FeeSchedule schedule,UUID tenant){
        return feeSchedule(schedule,feeItems.findAllByInstitutionIdAndFeeScheduleId(tenant,schedule.getId()));
    }
    private FinanceDtos.FeeScheduleResponse feeSchedule(FeeSchedule schedule,List<FeeScheduleItem> rows){
        List<FinanceDtos.FeeItemResponse> items=rows.stream()
            .map(row->new FinanceDtos.FeeItemResponse(row.getId(),row.getCode(),row.getDescription(),row.getAmount())).toList();
        return new FinanceDtos.FeeScheduleResponse(schedule.getId(),schedule.getCode(),schedule.getName(),
            schedule.getAcademicPeriodId(),schedule.getProgrammeId(),schedule.getFacultyId(),
            schedule.getDepartmentId(),schedule.getProgrammeVersionId(),schedule.getAcademicYearId(),
            schedule.getSemesterId(),schedule.getYearOfStudy(),schedule.getStudyMode(),
            schedule.getStudentCategory(),schedule.getCampusId(),schedule.getAdmissionCategory(),
            schedule.getCurrency(),schedule.isActive(),items);
    }
    private FinanceDtos.InvoiceResponse invoice(Invoice row,UUID tenant){
        List<InvoiceLine> lines=invoiceLines.findAllByInstitutionIdAndInvoiceId(tenant,row.getId());
        BigDecimal allocated=allocations.findAllByInstitutionIdAndInvoiceId(tenant,row.getId()).stream()
            .map(PaymentAllocation::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        return invoice(row,lines,allocated);
    }
    private FinanceDtos.InvoiceResponse invoice(Invoice row,List<InvoiceLine> lineRows,BigDecimal allocated){
        List<FinanceDtos.InvoiceLineResponse> lines=lineRows.stream()
            .map(line->new FinanceDtos.InvoiceLineResponse(line.getId(),line.getDescription(),line.getQuantity(),line.getUnitAmount(),line.getLineAmount())).toList();
        BigDecimal due=row.getStatus()==InvoiceStatus.POSTED
            ?money(row.getTotalAmount().subtract(allocated).max(BigDecimal.ZERO)):row.getTotalAmount();
        return new FinanceDtos.InvoiceResponse(row.getId(),row.getInvoiceNumber(),row.getStudentId(),row.getAcademicPeriodId(),row.getCurrency(),row.getTotalAmount(),due,row.getStatus(),row.getDueOn(),lines);
    }
    private FinanceDtos.PaymentResponse payment(PaymentReceipt row,UUID tenant){
        BigDecimal allocated=allocations.findAllByInstitutionIdAndPaymentId(tenant,row.getId()).stream()
            .map(PaymentAllocation::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        boolean reversed=reversals.findByInstitutionIdAndPaymentId(tenant,row.getId()).isPresent();
        return payment(row,allocated,reversed);
    }
    private List<FinanceDtos.PaymentResponse> paymentResponses(List<PaymentReceipt> rows,UUID tenant){
        if(rows.isEmpty())return List.of();
        List<UUID> paymentIds=rows.stream().map(PaymentReceipt::getId).toList();
        Map<UUID,BigDecimal> allocatedByPayment=allocations.sumByInstitutionIdAndPaymentIdIn(tenant,paymentIds)
            .stream().collect(Collectors.toMap(
                PaymentAllocationRepository.PaymentAllocatedAmount::getPaymentId,
                PaymentAllocationRepository.PaymentAllocatedAmount::getAllocatedAmount));
        Set<UUID> reversedPaymentIds=reversals.findAllByInstitutionIdAndPaymentIdIn(tenant,paymentIds).stream()
            .map(PaymentReversal::getPaymentId).collect(Collectors.toSet());
        return rows.stream().map(row->payment(row,
            allocatedByPayment.getOrDefault(row.getId(),BigDecimal.ZERO),
            reversedPaymentIds.contains(row.getId()))).toList();
    }
    private FinanceDtos.PaymentResponse payment(PaymentReceipt row,BigDecimal allocated,boolean reversed){
        BigDecimal unappliedAmount=money(row.getAmount().subtract(allocated).max(BigDecimal.ZERO));
        return new FinanceDtos.PaymentResponse(row.getId(),row.getPaymentReference(),row.getStudentId(),
            row.getCurrency(),row.getAmount(),row.getPaymentMethod(),unappliedAmount,reversed,row.getReceivedAt());
    }
    private UUID sponsorPayerAccountId(String sponsorEmail,UUID tenant){
        if(sponsorEmail==null||sponsorEmail.isBlank())return null;
        return userAccounts.findByEmailIgnoreCaseAndInstitutionId(sponsorEmail.trim(),tenant)
            .map(UserAccount::getId)
            .orElseThrow(()->new IllegalArgumentException("Sponsor payer account was not found in this institution"));
    }
    private void requireConsentedSponsorPayer(UUID sponsorAccountId,UUID studentId,UUID tenant){
        if(sponsorAccountId==null)return;
        userAccounts.findByIdAndInstitutionId(sponsorAccountId,tenant)
            .filter(UserAccount::isActive)
            .filter(UserAccount::isEmailVerified)
            .orElseThrow(()->new IllegalArgumentException("Sponsor payer account must be active and verified"));
        sponsorRelationships.findByInstitutionIdAndStudentIdAndSponsorAccountIdForUpdate(tenant,studentId,sponsorAccountId)
            .filter(relationship->relationship.getConsentStatus()==SponsorConsentStatus.CONSENTED)
            .orElseThrow(()->new IllegalArgumentException("Sponsor payer must have an active consented relationship with this student"));
    }
    private FinanceDtos.LedgerEntryResponse ledgerEntry(LedgerEntry row){
        return new FinanceDtos.LedgerEntryResponse(row.getId(),row.getCurrency(),row.getAmount(),row.getEntryType(),row.getSourceType(),row.getSourceId(),row.getDescription(),row.getPostedAt());
    }
    private FinanceDtos.RefundResponse refund(RefundRequest row){return new FinanceDtos.RefundResponse(row.getId(),row.getStudentId(),row.getCurrency(),row.getAmount(),row.getReason(),row.getStatus(),row.getReviewedBy(),row.getReviewedAt(),row.getDecisionNote(),row.getPayoutReference(),row.getPaidOutAt(),row.getPaidOutBy());}
    private FinanceDtos.RefundTransactionResponse refundTransaction(RefundTransaction row){return new FinanceDtos.RefundTransactionResponse(row.getId(),row.getRefundRequestId(),row.getTransactionReference(),row.getAmount(),row.getStatus(),row.getProcessedAt(),row.getCreatedAt());}
    private FinanceDtos.SponsorshipAllocationResponse sponsorshipAllocation(SponsorshipAllocation row){
        BigDecimal outstanding = row.getAllocatedAmount().subtract(row.getPaidAmount());
        if (outstanding.compareTo(BigDecimal.ZERO) < 0) outstanding = BigDecimal.ZERO;
        return new FinanceDtos.SponsorshipAllocationResponse(row.getId(),row.getSponsorshipId(),row.getStudentId(),row.getAcademicPeriodId(),
            row.getAllocatedAmount(),row.getPaidAmount(),outstanding,row.getStatus(),row.getDisbursementCount(),
            row.getLastDisbursementReference(),row.getLastDisbursedAt(),row.getApprovedAt(),row.getNotes());
    }
    private FinanceDtos.AdjustmentResponse adjustment(FinanceAdjustment row){return new FinanceDtos.AdjustmentResponse(row.getId(),row.getStudentId(),row.getCurrency(),row.getAmount(),row.getAdjustmentType(),row.getReason(),row.getStatus(),row.getReviewedBy(),row.getReviewedAt(),row.getDecisionNote());}
    private UUID actorId(){
        Object principal=SecurityContextHolder.getContext().getAuthentication()==null?null:SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if(principal instanceof TenantUserDetails user)return user.getUserId();
        throw new IllegalStateException("Authenticated finance actor is required for audit logging");
    }
    private void requireDecisionAuthority(String authority) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getAuthorities().stream()
            .noneMatch(granted -> authority.equals(granted.getAuthority()))) {
            throw new org.springframework.security.access.AccessDeniedException(
                "The configured approval workflow is unavailable and a module approver authority is required");
        }
    }
    private FinanceDtos.ReconciliationBatchResponse reconciliationBatch(ReconciliationBatch batch,UUID tenant){
        List<ReconciliationItem> itemRows=reconciliationItems.findAllByInstitutionIdAndBatchId(tenant,batch.getId());
        List<ReconciliationImportSkip> skipRows=reconciliationImportSkips
            .findAllByInstitutionIdAndBatchIdOrderByRowNumberAsc(tenant,batch.getId());
        return reconciliationBatch(batch,itemRows,skipRows);
    }
    private FinanceDtos.ReconciliationBatchResponse reconciliationBatch(ReconciliationBatch batch,
            List<ReconciliationItem> itemRows,List<ReconciliationImportSkip> skipRows){
        List<FinanceDtos.ReconciliationItemResponse> items=itemRows.stream()
            .map(row->new FinanceDtos.ReconciliationItemResponse(row.getExternalReference(),row.getStudentId(),row.getInvoiceNumber(),row.getAmount(),row.getStatus(),row.getPaymentId(),row.getMessage())).toList();
        List<FinanceDtos.ReconciliationImportSkipResponse> skippedRows=skipRows.stream()
            .map(row->new FinanceDtos.ReconciliationImportSkipResponse(
                row.getRowNumber(),row.getExternalReference(),row.getReason())).toList();
        return new FinanceDtos.ReconciliationBatchResponse(
            batch.getId(), batch.getIdempotencyKey(), batch.getCurrency(), batch.getCreatedAt(), items, skippedRows);
    }
    private void saveReconciliationSkip(ReconciliationBatch batch, UUID tenant, int rowNumber,
                                        String reference, String reason) {
        ReconciliationImportSkip skipped = new ReconciliationImportSkip(
            batch.getId(), rowNumber, reference, reason);
        skipped.assignInstitutionId(tenant);
        reconciliationImportSkips.save(skipped);
    }
    private String payloadHash(FinanceDtos.ReconciliationImportRequest request){
        String payload=request.currency()+"|"+request.transactions().stream()
            .map(line->line.externalReference()+"|"+line.studentId()+"|"+line.invoiceNumber()+"|"+money(line.amount())+"|"+line.paymentMethod()
                +(line.sponsorEmail()==null||line.sponsorEmail().isBlank()?"":"|"+line.sponsorEmail().trim()))
            .reduce("",(left,right)->left+"\n"+right);
        return sha256Hex(payload);
    }
    private String sha256Hex(String payload) {
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(payload.getBytes(StandardCharsets.UTF_8)));}
        catch(NoSuchAlgorithmException exception){throw new IllegalStateException("SHA-256 is unavailable",exception);}
    }
}
