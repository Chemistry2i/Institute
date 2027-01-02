package com.server.TIMS.lifecycle.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.domain.Semester;
import com.server.TIMS.academic.application.StudyYearCalculator;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.admissions.domain.AdmissionApplication;
import com.server.TIMS.admissions.domain.AdmissionDocument;
import com.server.TIMS.admissions.domain.AdmissionDocumentStatus;
import com.server.TIMS.admissions.domain.AdmissionStage;
import com.server.TIMS.admissions.repository.AdmissionApplicationRepository;
import com.server.TIMS.finance.domain.Invoice;
import com.server.TIMS.finance.domain.InvoiceStatus;
import com.server.TIMS.finance.application.FinanceService;
import com.server.TIMS.finance.api.FinanceDtos;
import com.server.TIMS.finance.domain.PaymentReceipt;
import com.server.TIMS.finance.domain.PaymentAllocation;
import com.server.TIMS.finance.repository.InvoiceRepository;
import com.server.TIMS.finance.repository.PaymentAllocationRepository;
import com.server.TIMS.finance.repository.PaymentReceiptRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.lifecycle.api.LifecycleDtos;
import com.server.TIMS.lifecycle.domain.EnrolmentVerification;
import com.server.TIMS.lifecycle.domain.ExaminationPermit;
import com.server.TIMS.lifecycle.domain.ExaminationSession;
import com.server.TIMS.lifecycle.domain.FeeCategory;
import com.server.TIMS.lifecycle.domain.FinancialClearanceRecord;
import com.server.TIMS.lifecycle.domain.FinancialHold;
import com.server.TIMS.lifecycle.domain.InstitutionClearancePolicy;
import com.server.TIMS.lifecycle.domain.PaymentPlanInstalment;
import com.server.TIMS.lifecycle.domain.ProofOfEnrolmentRecord;
import com.server.TIMS.lifecycle.domain.RegistrationRequirement;
import com.server.TIMS.lifecycle.domain.RegistrationPeriod;
import com.server.TIMS.lifecycle.domain.StudentFeeAssessment;
import com.server.TIMS.lifecycle.domain.StudentPaymentPlan;
import com.server.TIMS.lifecycle.domain.StudentSemesterRegistration;
import com.server.TIMS.lifecycle.repository.EnrolmentVerificationRepository;
import com.server.TIMS.lifecycle.repository.ExaminationAttendanceRecordRepository;
import com.server.TIMS.lifecycle.repository.ExaminationPermitRepository;
import com.server.TIMS.lifecycle.repository.ExaminationSessionRepository;
import com.server.TIMS.lifecycle.repository.FeeCategoryRepository;
import com.server.TIMS.lifecycle.repository.FinancialClearanceRecordRepository;
import com.server.TIMS.lifecycle.repository.FinancialHoldRepository;
import com.server.TIMS.lifecycle.repository.InstitutionClearancePolicyRepository;
import com.server.TIMS.lifecycle.repository.PaymentPlanInstalmentRepository;
import com.server.TIMS.lifecycle.repository.ProofOfEnrolmentRecordRepository;
import com.server.TIMS.lifecycle.repository.RegistrationRequirementRepository;
import com.server.TIMS.lifecycle.repository.RegistrationPeriodRepository;
import com.server.TIMS.lifecycle.repository.StudentFeeAssessmentRepository;
import com.server.TIMS.lifecycle.repository.StudentPaymentPlanRepository;
import com.server.TIMS.lifecycle.repository.StudentSemesterRegistrationRepository;
import com.server.TIMS.registration.domain.CourseRegistration;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.application.CurrentStudentProvider;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.domain.StudentStatusHistory;
import com.server.TIMS.student.repository.StudentRepository;
import com.server.TIMS.student.repository.StudentStatusHistoryRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.time.Instant;
import java.util.stream.Collectors;

@Service
public class LifecycleService {
    private FinanceService financeService;
    private com.server.TIMS.library.repository.LibraryLoanRepository libraryLoans;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setFinanceService(FinanceService financeService) {
        this.financeService = financeService;
    }

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setLibraryLoans(com.server.TIMS.library.repository.LibraryLoanRepository libraryLoans) {
        this.libraryLoans = libraryLoans;
    }

    private final InstitutionClearancePolicyRepository policies;
    private final FinancialHoldRepository holds;
    private final StudentPaymentPlanRepository paymentPlans;
    private final FinancialClearanceRecordRepository clearances;
    private final StudentSemesterRegistrationRepository semesterRegistrations;
    private final ExaminationSessionRepository examSessions;
    private final ExaminationPermitRepository examPermits;
    private final StudentRepository students;
    private final AcademicPeriodRepository periods;
    private final ProgrammeRepository programmes;
    private final CourseUnitRepository courseUnits;
    private final CourseRegistrationRepository courseRegistrations;
    private final InvoiceRepository invoices;
    private final PaymentReceiptRepository receipts;
    private final UserAccountRepository users;
    private final CurrentStudentProvider currentStudentProvider;
    private final AuditService audit;
    private jakarta.persistence.EntityManager entityManager;
    private FeeCategoryRepository feeCategories;
    private StudentFeeAssessmentRepository feeAssessments;
    private PaymentPlanInstalmentRepository instalments;
    private EnrolmentVerificationRepository enrolmentVerifications;
    private ProofOfEnrolmentRecordRepository proofOfEnrolments;
    private RegistrationRequirementRepository registrationRequirements;
    private RegistrationPeriodRepository registrationPeriods;
    private ExaminationAttendanceRecordRepository examAttendanceRecords;
    private com.server.TIMS.identity.repository.RoleRepository roles;
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setIdentityProvisioning(
            com.server.TIMS.identity.repository.RoleRepository roles,
            org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
    }
    private com.server.TIMS.lifecycle.repository.ExaminationScheduleRepository examSchedules;
    private com.server.TIMS.lifecycle.repository.ExaminationPermitCourseRepository permitCourses;
    private com.server.TIMS.institutionalops.repository.InstitutionalRuleRepository institutionalRules;
    private AdmissionApplicationRepository admissionApplications;
    private StudentStatusHistoryRepository studentStatusHistory;
    private PaymentAllocationRepository paymentAllocations;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setExtendedDependencies(
            jakarta.persistence.EntityManager entityManager,
            FeeCategoryRepository feeCategories,
            StudentFeeAssessmentRepository feeAssessments,
            PaymentPlanInstalmentRepository instalments,
            EnrolmentVerificationRepository enrolmentVerifications,
            ProofOfEnrolmentRecordRepository proofOfEnrolments,
            RegistrationRequirementRepository registrationRequirements,
            RegistrationPeriodRepository registrationPeriods,
            ExaminationAttendanceRecordRepository examAttendanceRecords,
            com.server.TIMS.lifecycle.repository.ExaminationScheduleRepository examSchedules,
            com.server.TIMS.lifecycle.repository.ExaminationPermitCourseRepository permitCourses,
            com.server.TIMS.institutionalops.repository.InstitutionalRuleRepository institutionalRules) {
        this.entityManager = entityManager;
        this.feeCategories = feeCategories;
        this.feeAssessments = feeAssessments;
        this.instalments = instalments;
        this.enrolmentVerifications = enrolmentVerifications;
        this.proofOfEnrolments = proofOfEnrolments;
        this.registrationRequirements = registrationRequirements;
        this.registrationPeriods = registrationPeriods;
        this.examAttendanceRecords = examAttendanceRecords;
        this.examSchedules = examSchedules;
        this.permitCourses = permitCourses;
        this.institutionalRules = institutionalRules;
    }

    @org.springframework.beans.factory.annotation.Autowired
    public void setCentralRegistrationDependencies(AdmissionApplicationRepository admissionApplications,
                                                   StudentStatusHistoryRepository studentStatusHistory,
                                                   PaymentAllocationRepository paymentAllocations) {
        this.admissionApplications = admissionApplications;
        this.studentStatusHistory = studentStatusHistory;
        this.paymentAllocations = paymentAllocations;
    }

    public LifecycleService(
            InstitutionClearancePolicyRepository policies,
            FinancialHoldRepository holds,
            StudentPaymentPlanRepository paymentPlans,
            FinancialClearanceRecordRepository clearances,
            StudentSemesterRegistrationRepository semesterRegistrations,
            ExaminationSessionRepository examSessions,
            ExaminationPermitRepository examPermits,
            StudentRepository students,
            AcademicPeriodRepository periods,
            ProgrammeRepository programmes,
            CourseUnitRepository courseUnits,
            CourseRegistrationRepository courseRegistrations,
            InvoiceRepository invoices,
            PaymentReceiptRepository receipts,
            UserAccountRepository users,
            CurrentStudentProvider currentStudentProvider,
            AuditService audit) {
        this.policies = policies;
        this.holds = holds;
        this.paymentPlans = paymentPlans;
        this.clearances = clearances;
        this.semesterRegistrations = semesterRegistrations;
        this.examSessions = examSessions;
        this.examPermits = examPermits;
        this.students = students;
        this.periods = periods;
        this.programmes = programmes;
        this.courseUnits = courseUnits;
        this.courseRegistrations = courseRegistrations;
        this.invoices = invoices;
        this.receipts = receipts;
        this.users = users;
        this.currentStudentProvider = currentStudentProvider;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.ClearancePolicyResponse> listPolicies() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return policies.findAllByInstitutionIdOrderByActivityTypeAsc(institutionId).stream()
            .map(this::toPolicyResponse)
            .toList();
    }

    @Transactional
    public LifecycleDtos.ClearancePolicyResponse savePolicy(LifecycleDtos.ClearancePolicyRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String activity = request.activityType().trim().toUpperCase();
        InstitutionClearancePolicy policy = policies
            .findByInstitutionIdAndActivityTypeIgnoreCase(institutionId, activity)
            .orElseGet(() -> {
                InstitutionClearancePolicy created = new InstitutionClearancePolicy(
                    activity, request.minPaymentPercent(), request.allowApprovedPaymentPlan(),
                    request.requireNoFinancialHold(), request.minAttendancePercent());
                created.assignInstitutionId(institutionId);
                return created;
            });
        policy.update(request.minPaymentPercent(), request.allowApprovedPaymentPlan(),
            request.requireNoFinancialHold(), request.minAttendancePercent(), request.active());
        InstitutionClearancePolicy saved = policies.save(policy);
        audit.record(actorId(institutionId), "SAVE_CLEARANCE_POLICY", "CLEARANCE_POLICY",
            saved.getId().toString(), "Updated " + activity + " min payment " + saved.getMinPaymentPercent() + "%");
        return toPolicyResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.FinancialHoldResponse> listHolds() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return holds.findAllByInstitutionIdOrderByPlacedAtDesc(institutionId).stream()
            .map(h -> toHoldResponse(h, institutionId))
            .toList();
    }

    @Transactional
    public LifecycleDtos.FinancialHoldResponse placeHold(LifecycleDtos.FinancialHoldRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        UUID actor = actorId(institutionId);
        FinancialHold hold = new FinancialHold(request.studentId(), request.reason().trim(), actor);
        hold.assignInstitutionId(institutionId);
        FinancialHold saved = holds.save(hold);
        audit.record(actor, "PLACE_FINANCIAL_HOLD", "FINANCIAL_HOLD", saved.getId().toString(), request.reason().trim());
        return toHoldResponse(saved, institutionId);
    }

    @Transactional
    public LifecycleDtos.FinancialHoldResponse releaseHold(UUID id, LifecycleDtos.ReleaseHoldRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        FinancialHold hold = holds.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Financial hold not found"));
        UUID actor = actorId(institutionId);
        hold.release(actor, request.releaseNote().trim());
        audit.record(actor, "RELEASE_FINANCIAL_HOLD", "FINANCIAL_HOLD", id.toString(), request.releaseNote().trim());
        return toHoldResponse(hold, institutionId);
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.PaymentPlanResponse> listPaymentPlans() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return paymentPlans.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .map(p -> toPaymentPlanResponse(p, institutionId))
            .toList();
    }

    @Transactional
    public LifecycleDtos.PaymentPlanResponse createPaymentPlan(LifecycleDtos.PaymentPlanRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        UUID actor = actorId(institutionId);
        StudentPaymentPlan plan = new StudentPaymentPlan(
            request.studentId(), request.academicPeriodId(), request.agreedAmount(),
            request.currency().trim().toUpperCase(), Math.max(1, request.instalmentsCount()),
            request.nextDueOn(), actor, request.notes());
        plan.assignInstitutionId(institutionId);
        StudentPaymentPlan saved = paymentPlans.save(plan);
        if (instalments != null) {
            int count = Math.max(1, saved.getInstalmentsCount());
            BigDecimal each = saved.getAgreedAmount().divide(new BigDecimal(count), 2, RoundingMode.HALF_UP);
            for (int i = 1; i <= count; i++) {
                PaymentPlanInstalment inst = new PaymentPlanInstalment(
                    saved.getId(), i, saved.getNextDueOn().plusMonths(i - 1L), each);
                inst.assignInstitutionId(institutionId);
                instalments.save(inst);
            }
        }
        audit.record(actor, "CREATE_PAYMENT_PLAN", "PAYMENT_PLAN", saved.getId().toString(),
            "Approved payment plan " + saved.getCurrency() + " " + saved.getAgreedAmount());
        return toPaymentPlanResponse(saved, institutionId);
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.FinancialClearanceResponse> listClearances() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return clearances.findAllByInstitutionIdOrderByEvaluatedAtDesc(institutionId).stream()
            .map(c -> toClearanceResponse(c, institutionId))
            .toList();
    }

    @Transactional
    public LifecycleDtos.FinancialClearanceResponse evaluateFinancialClearance(
            UUID studentId, UUID academicPeriodId, String activityType) {
        UUID institutionId = TenantContext.requireInstitutionId();
        students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        ClearanceEvaluation evaluation = calculateFinancialClearance(
            institutionId, studentId, academicPeriodId, activityType);
        FinancialClearanceRecord record = new FinancialClearanceRecord(
            studentId, academicPeriodId, activityType, evaluation.assessed(), evaluation.paid(), evaluation.outstanding(),
            evaluation.status(), actorId(institutionId), evaluation.notes());
        record.assignInstitutionId(institutionId);
        FinancialClearanceRecord saved = clearances.save(record);
        return toClearanceResponse(saved, institutionId);
    }

    @Transactional(readOnly = true)
    public boolean registrationFinanciallyEligible(UUID studentId, UUID academicPeriodId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        students.findByIdAndInstitutionId(studentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        return calculateFinancialClearance(institutionId, studentId, academicPeriodId, "REGISTRATION").eligible();
    }

    private ClearanceEvaluation calculateFinancialClearance(
            UUID institutionId, UUID studentId, UUID academicPeriodId, String activityType) {
        String activity = activityType.trim().toUpperCase();
        InstitutionClearancePolicy policy = policies
            .findByInstitutionIdAndActivityTypeIgnoreCase(institutionId, activity)
            .filter(InstitutionClearancePolicy::isActive)
            .orElse(null);

        boolean hasHold = !holds.findAllByInstitutionIdAndStudentIdAndActiveTrue(institutionId, studentId).isEmpty();
        List<Invoice> studentInvoices = invoices.findAllByInstitutionIdAndStudentId(institutionId, studentId).stream()
            .filter(inv -> inv.getStatus() != InvoiceStatus.VOID && inv.getStatus() != InvoiceStatus.DRAFT)
            .filter(inv -> academicPeriodId == null || academicPeriodId.equals(inv.getAcademicPeriodId()))
            .toList();
        BigDecimal assessed = studentInvoices.stream()
            .map(Invoice::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        Set<UUID> invoiceIds = studentInvoices.stream().map(Invoice::getId).collect(java.util.stream.Collectors.toSet());
        if (!invoiceIds.isEmpty() && paymentAllocations == null) {
            throw new IllegalStateException("Payment allocation records are not configured");
        }
        Map<UUID, PaymentReceipt> studentReceipts = receipts
            .findAllByInstitutionIdAndStudentId(institutionId, studentId).stream()
            .collect(java.util.stream.Collectors.toMap(PaymentReceipt::getId, receipt -> receipt));
        BigDecimal paid = invoiceIds.isEmpty() ? BigDecimal.ZERO
            : paymentAllocations.findAllByInstitutionIdAndInvoiceIdIn(institutionId, invoiceIds).stream()
                .filter(allocation -> {
                    PaymentReceipt receipt = studentReceipts.get(allocation.getPaymentId());
                    return receipt != null && !receipt.isReversed();
                })
                .map(PaymentAllocation::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = assessed.subtract(paid).max(BigDecimal.ZERO);

        boolean hasPlan = academicPeriodId != null && !paymentPlans
            .findAllByInstitutionIdAndStudentIdAndAcademicPeriodIdAndStatus(
                institutionId, studentId, academicPeriodId, "ACTIVE")
            .isEmpty();

        String status;
        String notes;
        if (hasHold && (policy == null || policy.isRequireNoFinancialHold())) {
            status = "FINANCIAL_HOLD";
            notes = "Active financial hold prevents clearance";
        } else if (assessed.compareTo(BigDecimal.ZERO) == 0 || outstanding.compareTo(BigDecimal.ZERO) == 0) {
            status = "FINANCIALLY_CLEARED";
            notes = "No outstanding balance";
        } else {
            BigDecimal paidPct = paid.multiply(new BigDecimal("100"))
                .divide(assessed, 2, RoundingMode.HALF_UP);
            BigDecimal minPct = policy != null ? policy.getMinPaymentPercent() : BigDecimal.ZERO;
            boolean allowPlan = policy == null || policy.isAllowApprovedPaymentPlan();
            if (paidPct.compareTo(minPct) >= 0) {
                status = "FINANCIALLY_ELIGIBLE";
                notes = "Paid " + paidPct + "% (meets " + minPct + "% policy threshold)";
            } else if (allowPlan && hasPlan) {
                status = "FINANCIALLY_ELIGIBLE";
                notes = "Covered by approved active payment plan";
            } else if (paid.compareTo(BigDecimal.ZERO) > 0) {
                status = "PARTIALLY_PAID";
                notes = "Paid " + paidPct + "%, below required " + minPct + "%";
            } else {
                status = "PENDING_PAYMENT";
                notes = "No confirmed payments recorded against assessed fees";
            }
        }

        return new ClearanceEvaluation(assessed, paid, outstanding, status, notes);
    }

    private record ClearanceEvaluation(
        BigDecimal assessed, BigDecimal paid, BigDecimal outstanding, String status, String notes) {
        private boolean eligible() {
            return "FINANCIALLY_CLEARED".equals(status) || "FINANCIALLY_ELIGIBLE".equals(status);
        }
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.SemesterRegistrationResponse> listSemesterRegistrations() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return semesterRegistrations.findAllByInstitutionIdOrderByRegisteredAtDesc(institutionId).stream()
            .map(r -> toSemesterRegistrationResponse(r, institutionId))
            .toList();
    }

    @Transactional
    public LifecycleDtos.SemesterRegistrationResponse registerSemester(
            LifecycleDtos.SemesterRegistrationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        if (student.getStatus() != StudentStatus.ACTIVE) {
            throw new IllegalArgumentException("Only active students can complete semester registration");
        }
        AcademicPeriod period = periods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        Programme programme = programmes.findByIdAndInstitutionId(student.getProgrammeId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Student programme is unavailable"));
        int studyYear = StudyYearCalculator.requireForPeriod(student, period, programme);

        var existing = semesterRegistrations.findByInstitutionIdAndStudentIdAndAcademicPeriodId(
            institutionId, request.studentId(), request.academicPeriodId());
        if (existing.isPresent()) {
            if (existing.get().getYearOfStudy() != studyYear) {
                existing.get().updateYearOfStudy(studyYear);
                semesterRegistrations.save(existing.get());
                audit.record(actorId(institutionId), "SYNC_STUDY_YEAR", "SEMESTER_REGISTRATION",
                    existing.get().getId().toString(), "Synchronized with programme duration and admission year");
            }
            if (financeService != null) {
                financeService.billSemesterRegistration(student.getId(), request.academicPeriodId());
                applyLateRegistrationPenalty(institutionId, student.getId(), request.academicPeriodId());
            }
            return toSemesterRegistrationResponse(existing.get(), institutionId);
        }

        if (registrationPeriods != null) {
            RegistrationPeriod activeWindow = registrationPeriods
                .findFirstByInstitutionIdAndAcademicPeriodIdAndActiveTrue(institutionId, request.academicPeriodId())
                .orElse(null);
            if (activeWindow != null && !activeWindow.isOpenOn(java.time.LocalDate.now())) {
                throw new IllegalArgumentException("Semester registration window (" + activeWindow.getOpensOn()
                    + " to " + (activeWindow.getLateClosesOn() != null ? activeWindow.getLateClosesOn() : activeWindow.getClosesOn())
                    + ") is currently closed");
            }
        }

        RegistrationRequirement req = registrationRequirements == null ? null : registrationRequirements
            .findByInstitutionIdAndAcademicPeriodId(institutionId, request.academicPeriodId()).orElse(null);
        if (req != null) {
            if (req.isRequireEnrolmentVerified() && enrolmentVerifications != null) {
                boolean verified = enrolmentVerifications
                    .findByInstitutionIdAndStudentId(institutionId, request.studentId())
                    .map(v -> "VERIFIED".equals(v.getStatus())).orElse(false);
                if (!verified) {
                    throw new IllegalArgumentException("Enrolment verification must be completed before semester registration");
                }
            }
            if (req.getRegistrationDeadline() != null && !req.isLateRegistrationAllowed()
                && java.time.LocalDate.now().isAfter(req.getRegistrationDeadline())) {
                throw new IllegalArgumentException("Semester registration deadline (" + req.getRegistrationDeadline() + ") has passed");
            }
        }

        LifecycleDtos.FinancialClearanceResponse clearance = evaluateFinancialClearance(
            request.studentId(), request.academicPeriodId(), "REGISTRATION");
        if ((req == null || req.isRequireFinancialClearance()) && !clearance.eligible()) {
            throw new IllegalArgumentException("Financial clearance required for semester registration ("
                + clearance.status() + ": " + clearance.notes() + ")");
        }

        String ref = "REG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        StudentSemesterRegistration reg = new StudentSemesterRegistration(
            request.studentId(), request.academicPeriodId(), student.getProgrammeId(),
            studyYear, true, clearance.status(), ref, actorId(institutionId));
        reg.assignInstitutionId(institutionId);
        StudentSemesterRegistration saved = semesterRegistrations.save(reg);
        if (financeService != null) {
            financeService.billSemesterRegistration(student.getId(), request.academicPeriodId());
            applyLateRegistrationPenalty(institutionId, student.getId(), request.academicPeriodId());
        }
        audit.record(actorId(institutionId), "SEMESTER_REGISTRATION", "SEMESTER_REGISTRATION",
            saved.getId().toString(), "Confirmed semester registration " + ref);
        return toSemesterRegistrationResponse(saved, institutionId);
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.ExamSessionResponse> listExamSessions() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return examSessions.findAllByInstitutionIdOrderByStartsOnDesc(institutionId).stream()
            .map(s -> toExamSessionResponse(s, institutionId))
            .toList();
    }

    @Transactional
    public LifecycleDtos.ExamSessionResponse createExamSession(LifecycleDtos.ExamSessionRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (request.endsOn().isBefore(request.startsOn())) {
            throw new IllegalArgumentException("Session end date must be on or after start date");
        }
        AcademicPeriod period = periods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        ExaminationSession session = new ExaminationSession(
            request.academicPeriodId(), request.code().trim().toUpperCase(),
            request.title().trim(), request.startsOn(), request.endsOn());
        session.assignInstitutionId(institutionId);
        return toExamSessionResponse(examSessions.save(session), institutionId);
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.ExamPermitResponse> listExamPermits(UUID sessionId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<ExaminationPermit> rows = sessionId != null
            ? examPermits.findAllByInstitutionIdAndSessionIdOrderByPermitNumberAsc(institutionId, sessionId)
            : examPermits.findAllByInstitutionIdOrderByIssuedAtDesc(institutionId);
        return rows.stream().map(p -> toExamPermitResponse(p, institutionId)).toList();
    }

    @Transactional
    public LifecycleDtos.ExamPermitResponse generateExamPermit(LifecycleDtos.ExamPermitRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ExaminationSession session = examSessions.findByIdAndInstitutionId(request.sessionId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Examination session not found"));
        if (!"OPEN".equals(session.getStatus())) {
            throw new IllegalArgumentException("Examination session is closed");
        }
        students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));

        List<CourseRegistration> regs = courseRegistrations
            .findAllByInstitutionIdAndStudentIdAndAcademicPeriodId(
                institutionId, request.studentId(), session.getAcademicPeriodId())
            .stream().filter(r -> r.getStatus() == RegistrationStatus.REGISTERED).toList();
        boolean hasSemReg = semesterRegistrations.findByInstitutionIdAndStudentIdAndAcademicPeriodId(
            institutionId, request.studentId(), session.getAcademicPeriodId()).isPresent();

        String academicStatus = (!regs.isEmpty() || hasSemReg) ? "ELIGIBLE" : "NO_ACTIVE_REGISTRATION";
        LifecycleDtos.FinancialClearanceResponse clearance = evaluateFinancialClearance(
            request.studentId(), session.getAcademicPeriodId(), "EXAM_PERMIT");

        long overdueLibraryLoans = libraryLoans == null ? 0L
            : libraryLoans.findAllByInstitutionIdAndStudentIdAndReturnedAtIsNull(institutionId, request.studentId())
                .stream()
                .filter(loan -> loan.getDueOn() != null && loan.getDueOn().isBefore(java.time.LocalDate.now()))
                .count();

        String eligibilityStatus;
        String reason;
        if (!"ELIGIBLE".equals(academicStatus)) {
            eligibilityStatus = "INELIGIBLE";
            reason = "No active course or semester registration for this period";
        } else if (!clearance.eligible()) {
            eligibilityStatus = "INELIGIBLE";
            reason = "Financial requirement not met: " + clearance.notes();
        } else if (overdueLibraryLoans > 0) {
            eligibilityStatus = "INELIGIBLE";
            reason = "Blocked: " + overdueLibraryLoans + " overdue library loan(s) / fine must be cleared";
        } else {
            eligibilityStatus = "PERMIT_GENERATED";
            reason = "Academic, financial, and library requirements verified";
        }

        Map<UUID, CourseUnit> unitMap = courseUnits.findAllByInstitutionIdOrderByCodeAsc(institutionId).stream()
            .collect(Collectors.toMap(CourseUnit::getId, u -> u));
        String courseCodes = regs.stream()
            .map(r -> unitMap.get(r.getCourseUnitId()))
            .filter(java.util.Objects::nonNull)
            .map(CourseUnit::getCode)
            .collect(Collectors.joining(","));

        String permitNumber = "PRM-" + session.getCode() + "-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String verificationCode = "VRF-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        ExaminationPermit permit = new ExaminationPermit(
            session.getId(), request.studentId(), session.getAcademicPeriodId(),
            permitNumber, verificationCode, eligibilityStatus, academicStatus,
            clearance.status(), courseCodes, reason, actorId(institutionId));
        permit.assignInstitutionId(institutionId);
        ExaminationPermit saved = examPermits.save(permit);
        audit.record(actorId(institutionId), "EXAM_PERMIT_" + eligibilityStatus, "EXAMINATION_PERMIT",
            saved.getId().toString(), permitNumber + " (" + reason + ")");
        return toExamPermitResponse(saved, institutionId);
    }

    @Transactional
    public LifecycleDtos.ExamPermitResponse revokeExamPermit(UUID permitId, LifecycleDtos.RevokePermitRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ExaminationPermit permit = examPermits.findByIdAndInstitutionId(permitId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Examination permit not found"));
        permit.revoke(request.reason().trim());
        audit.record(actorId(institutionId), "REVOKE_EXAM_PERMIT", "EXAMINATION_PERMIT",
            permitId.toString(), request.reason().trim());
        return toExamPermitResponse(permit, institutionId);
    }

    @Transactional(readOnly = true)
    public LifecycleDtos.PermitVerificationResponse verifyPermit(String codeOrNumber) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String trimmed = codeOrNumber.trim();
        ExaminationPermit permit = examPermits
            .findByInstitutionIdAndVerificationCode(institutionId, trimmed)
            .or(() -> examPermits.findByInstitutionIdAndPermitNumber(institutionId, trimmed))
            .orElse(null);
        if (permit == null) {
            return new LifecycleDtos.PermitVerificationResponse(false, trimmed, "NOT_FOUND", "", "", "No matching examination permit found");
        }
        boolean valid = "PERMIT_GENERATED".equals(permit.getEligibilityStatus())
            || "PROVISIONALLY_ELIGIBLE".equals(permit.getEligibilityStatus());
        String sessionTitle = examSessions.findByIdAndInstitutionId(permit.getSessionId(), institutionId)
            .map(ExaminationSession::getTitle).orElse("");
        String studentNumber = students.findByIdAndInstitutionId(permit.getStudentId(), institutionId)
            .map(Student::getStudentNumber).orElse("");
        String message = valid ? "Valid examination permit"
            : ("PERMIT_REVOKED".equals(permit.getEligibilityStatus())
                ? "Permit revoked: " + permit.getRevokedReason()
                : "Permit is not valid (" + permit.getEligibilityStatus() + ")");
        return new LifecycleDtos.PermitVerificationResponse(
            valid, permit.getPermitNumber(), permit.getEligibilityStatus(), sessionTitle, studentNumber, message);
    }

    @Transactional(readOnly = true)
    public LifecycleDtos.StudentLifecycleSummaryResponse myLifecycleSummary() {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID accountId = actorId(institutionId);
        if (accountId == null) {
            throw new IllegalArgumentException("Authenticated student account not found");
        }
        Student student = students.findByInstitutionIdAndAccountId(institutionId, accountId)
            .orElseThrow(() -> new IllegalArgumentException("Student profile is not linked to this account"));
        UUID studentId = student.getId();
        List<LifecycleDtos.FinancialClearanceResponse> studentClearances = clearances
            .findAllByInstitutionIdAndStudentIdOrderByEvaluatedAtDesc(institutionId, studentId).stream()
            .map(c -> toClearanceResponse(c, institutionId)).toList();
        List<LifecycleDtos.FinancialHoldResponse> activeHolds = holds
            .findAllByInstitutionIdAndStudentIdAndActiveTrue(institutionId, studentId).stream()
            .map(h -> toHoldResponse(h, institutionId)).toList();
        List<LifecycleDtos.SemesterRegistrationResponse> regRows = semesterRegistrations
            .findAllByInstitutionIdAndStudentIdOrderByRegisteredAtDesc(institutionId, studentId).stream()
            .map(r -> toSemesterRegistrationResponse(r, institutionId)).toList();
        List<LifecycleDtos.ExamPermitResponse> permitRows = examPermits
            .findAllByInstitutionIdAndStudentIdOrderByIssuedAtDesc(institutionId, studentId).stream()
            .map(p -> toExamPermitResponse(p, institutionId)).toList();
        List<LifecycleDtos.FeeAssessmentResponse> assessmentRows = feeAssessments == null ? List.of()
            : feeAssessments.findAllByInstitutionIdAndStudentIdOrderByAssessedAtDesc(institutionId, studentId)
                .stream().map(a -> toFeeAssessmentResponse(a, institutionId)).toList();
        LifecycleDtos.EnrolmentVerificationResponse verifRow = enrolmentVerifications == null ? null
            : enrolmentVerifications.findByInstitutionIdAndStudentId(institutionId, studentId)
                .map(v -> toEnrolmentVerificationResponse(v, institutionId)).orElse(null);
        List<LifecycleDtos.ProofOfEnrolmentResponse> poeRows = proofOfEnrolments == null ? List.of()
            : proofOfEnrolments.findAllByInstitutionIdAndStudentIdOrderByVersionNumberDesc(institutionId, studentId)
                .stream().map(p -> toProofOfEnrolmentResponse(p, institutionId)).toList();
        return new LifecycleDtos.StudentLifecycleSummaryResponse(
            studentId, student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(),
            studentClearances, activeHolds, regRows, permitRows, assessmentRows, verifRow, poeRows);
    }

    // --- Fee Categories, Assessments, Instalments, Enrolment Proof, Reg Requirements, Bulk Permits, Dashboards ---

    @Transactional(readOnly = true)
    public List<LifecycleDtos.FeeCategoryResponse> listFeeCategories() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return feeCategories.findAllByInstitutionIdOrderByCodeAsc(institutionId).stream()
            .map(c -> new LifecycleDtos.FeeCategoryResponse(
                c.getId(), c.getCode(), c.getName(), c.getDescription(),
                c.isCompulsory(), c.isRecurring(), c.isActive()))
            .toList();
    }

    @Transactional
    public LifecycleDtos.FeeCategoryResponse createFeeCategory(LifecycleDtos.FeeCategoryRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String code = request.code().trim().toUpperCase();
        if (feeCategories.findByInstitutionIdAndCodeIgnoreCase(institutionId, code).isPresent()) {
            throw new IllegalArgumentException("Fee category code already exists: " + code);
        }
        FeeCategory cat = new FeeCategory(code, request.name().trim(), request.description(),
            request.compulsory(), request.recurring());
        cat.assignInstitutionId(institutionId);
        FeeCategory saved = feeCategories.save(cat);
        return new LifecycleDtos.FeeCategoryResponse(
            saved.getId(), saved.getCode(), saved.getName(), saved.getDescription(),
            saved.isCompulsory(), saved.isRecurring(), saved.isActive());
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.FeeAssessmentResponse> listFeeAssessments() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return feeAssessments.findAllByInstitutionIdOrderByAssessedAtDesc(institutionId).stream()
            .map(a -> toFeeAssessmentResponse(a, institutionId)).toList();
    }

    @Transactional
    public LifecycleDtos.FeeAssessmentResponse generateFeeAssessment(LifecycleDtos.FeeAssessmentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        AcademicPeriod period = periods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        Programme programme = programmes.findByIdAndInstitutionId(student.getProgrammeId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Student programme is unavailable"));
        int studyYear = StudyYearCalculator.requireForPeriod(student, period, programme);

        BigDecimal tuition = BigDecimal.ZERO;
        BigDecimal compulsory = BigDecimal.ZERO;
        String currency = "UGX";

        if (entityManager != null) {
            List<Object[]> items = entityManager.createQuery("""
                select item.description, item.amount, schedule.currency
                from FeeScheduleItem item, FeeSchedule schedule
                where item.institutionId = :institutionId and schedule.institutionId = :institutionId
                  and item.feeScheduleId = schedule.id
                  and (schedule.programmeId is null or schedule.programmeId = :programmeId)
                  and schedule.academicPeriodId = :periodId
                  and (schedule.yearOfStudy is null or schedule.yearOfStudy = :yearOfStudy)
                  and schedule.active = true
                """, Object[].class)
                .setParameter("institutionId", institutionId)
                .setParameter("programmeId", student.getProgrammeId())
                .setParameter("periodId", request.academicPeriodId())
                .setParameter("yearOfStudy", studyYear)
                .getResultList();
            for (Object[] row : items) {
                String desc = String.valueOf(row[0]).toLowerCase();
                BigDecimal amt = (BigDecimal) row[1];
                currency = String.valueOf(row[2]);
                if (desc.contains("tuition")) tuition = tuition.add(amt);
                else compulsory = compulsory.add(amt);
            }
        }

        BigDecimal prevAssessed = invoices.findAllByInstitutionIdAndStudentId(institutionId, student.getId()).stream()
            .filter(i -> i.getStatus() != InvoiceStatus.VOID && i.getStatus() != InvoiceStatus.DRAFT
                && !request.academicPeriodId().equals(i.getAcademicPeriodId()))
            .map(Invoice::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal prevPaid = receipts.findAllByInstitutionIdAndStudentId(institutionId, student.getId()).stream()
            .filter(r -> !r.isReversed()).map(PaymentReceipt::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal previousBalance = prevAssessed.subtract(prevPaid).max(BigDecimal.ZERO);

        BigDecimal scholarshipDiscount = BigDecimal.ZERO;
        if (entityManager != null) {
            BigDecimal awards = entityManager.createQuery("""
                select coalesce(sum(a.amount), 0) from ScholarshipAward a
                where a.institutionId = :institutionId and a.studentId = :studentId
                  and a.academicPeriodId = :periodId
                  and a.status = com.server.TIMS.scholarship.domain.ScholarshipAwardStatus.APPROVED
                """, BigDecimal.class)
                .setParameter("institutionId", institutionId)
                .setParameter("studentId", student.getId())
                .setParameter("periodId", request.academicPeriodId())
                .getSingleResult();
            if (awards != null) scholarshipDiscount = awards;
        }

        BigDecimal total = tuition.add(compulsory).add(previousBalance).subtract(scholarshipDiscount).max(BigDecimal.ZERO);
        StudentFeeAssessment assessment = new StudentFeeAssessment(
            student.getId(), request.academicPeriodId(), student.getProgrammeId(),
            studyYear, tuition, compulsory, BigDecimal.ZERO,
            previousBalance, scholarshipDiscount, total, currency, actorId(institutionId));
        assessment.assignInstitutionId(institutionId);
        return toFeeAssessmentResponse(feeAssessments.save(assessment), institutionId);
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.PaymentPlanInstalmentResponse> listPlanInstalments(UUID planId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return instalments.findAllByInstitutionIdAndPaymentPlanIdOrderByInstalmentNumberAsc(institutionId, planId)
            .stream().map(i -> new LifecycleDtos.PaymentPlanInstalmentResponse(
                i.getId(), i.getPaymentPlanId(), i.getInstalmentNumber(), i.getDueOn(),
                i.getAmount(), i.getPaidAmount(), i.getStatus(), i.getPaidAt(),
                i.getPaymentReceiptId(), paymentReference(i.getPaymentReceiptId(), institutionId)))
            .toList();
    }

    @Transactional
    public LifecycleDtos.PaymentPlanInstalmentResponse markInstalmentPaid(
            UUID instalmentId, LifecycleDtos.PaymentPlanInstalmentPaymentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID paymentPlanId = instalments.findPaymentPlanIdByIdAndInstitutionId(instalmentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Payment plan instalment not found"));
        if (financeService == null) {
            throw new IllegalStateException("Finance payment recording is unavailable");
        }
        StudentPaymentPlan plan = paymentPlans.findByIdAndInstitutionId(paymentPlanId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Payment plan not found"));
        students.findByIdAndInstitutionIdForUpdate(plan.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        PaymentPlanInstalment inst = instalments.findByIdAndInstitutionIdForUpdate(instalmentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Payment plan instalment not found"));
        if (!"ACTIVE".equalsIgnoreCase(plan.getStatus())) {
            throw new IllegalArgumentException("Only active payment plans can receive instalment payments");
        }
        if (request.amount() == null || request.amount().compareTo(inst.getAmount()) != 0) {
            throw new IllegalArgumentException("Payment amount must exactly match the instalment amount");
        }
        if ("PAID".equalsIgnoreCase(inst.getStatus())) {
            PaymentReceipt receipt = receipts.findByIdAndInstitutionId(inst.getPaymentReceiptId(), institutionId)
                .orElseThrow(() -> new IllegalStateException("The instalment receipt is missing"));
            if (!receipt.getIdempotencyKey().equals(request.idempotencyKey().trim())
                || !receipt.getPaymentReference().equals(request.paymentReference().trim())
                || receipt.getAmount().compareTo(request.amount()) != 0
                || !receipt.getCurrency().equals(plan.getCurrency())
                || !receipt.getPaymentMethod().equals(request.paymentMethod().trim())
                || receipt.isReversed()) {
                throw new IllegalArgumentException("This instalment has already been settled with different payment details");
            }
            return instalmentResponse(inst, institutionId);
        }
        FinanceDtos.PaymentResponse receipt = financeService.recordPayment(new FinanceDtos.PaymentRequest(
            request.paymentReference(), request.idempotencyKey(), plan.getStudentId(), plan.getCurrency(),
            request.amount(), request.paymentMethod()));
        if (instalments.existsByInstitutionIdAndPaymentReceiptId(institutionId, receipt.id())) {
            throw new IllegalArgumentException("This payment receipt is already linked to another instalment");
        }
        inst.markPaid(receipt.amount(), receipt.id());
        return new LifecycleDtos.PaymentPlanInstalmentResponse(
            inst.getId(), inst.getPaymentPlanId(), inst.getInstalmentNumber(), inst.getDueOn(),
            inst.getAmount(), inst.getPaidAmount(), inst.getStatus(), inst.getPaidAt(),
            inst.getPaymentReceiptId(), receipt.paymentReference());
    }

    private LifecycleDtos.PaymentPlanInstalmentResponse instalmentResponse(
            PaymentPlanInstalment instalment, UUID institutionId) {
        return new LifecycleDtos.PaymentPlanInstalmentResponse(
            instalment.getId(), instalment.getPaymentPlanId(), instalment.getInstalmentNumber(),
            instalment.getDueOn(), instalment.getAmount(), instalment.getPaidAmount(),
            instalment.getStatus(), instalment.getPaidAt(), instalment.getPaymentReceiptId(),
            paymentReference(instalment.getPaymentReceiptId(), institutionId));
    }

    private String paymentReference(UUID receiptId, UUID institutionId) {
        if (receiptId == null) return null;
        return receipts.findByIdAndInstitutionId(receiptId, institutionId)
            .map(PaymentReceipt::getPaymentReference)
            .orElseThrow(() -> new IllegalStateException("The linked payment receipt is missing"));
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.EnrolmentVerificationResponse> listEnrolmentVerifications() {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<EnrolmentVerification> records = enrolmentVerifications
            .findAllByInstitutionIdOrderByStudentIdAsc(institutionId);
        Set<UUID> periodIds = records.stream().map(EnrolmentVerification::getAcademicPeriodId)
            .filter(id -> id != null).collect(Collectors.toSet());
        Map<UUID, String> periodLabels = periodIds.isEmpty() ? Map.of()
            : periods.findAllByInstitutionIdAndIdIn(institutionId, periodIds).stream()
                .collect(Collectors.toMap(AcademicPeriod::getId, this::academicPeriodLabel));
        return records.stream()
            .map(v -> toEnrolmentVerificationResponse(v, institutionId, v.getAcademicPeriodId() == null
                ? null : periodLabels.get(v.getAcademicPeriodId())))
            .toList();
    }

    @Transactional
    public LifecycleDtos.EnrolmentVerificationResponse saveEnrolmentVerification(
            LifecycleDtos.EnrolmentVerificationRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        EnrolmentVerification verif = enrolmentVerifications
            .findByInstitutionIdAndStudentId(institutionId, request.studentId())
            .orElseGet(() -> {
                EnrolmentVerification created = new EnrolmentVerification(request.studentId());
                created.assignInstitutionId(institutionId);
                return created;
            });
        verif.updateRegistryChecks(request.identityVerified(), request.documentsVerified(),
            request.offerConditionsSatisfied(), request.notes());
        return toEnrolmentVerificationResponse(enrolmentVerifications.save(verif), institutionId);
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.ProofOfEnrolmentResponse> listProofOfEnrolments() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return proofOfEnrolments.findAllByInstitutionIdOrderByIssuedAtDesc(institutionId).stream()
            .map(p -> toProofOfEnrolmentResponse(p, institutionId)).toList();
    }

    @Transactional
    public LifecycleDtos.ProofOfEnrolmentResponse generateProofOfEnrolment(LifecycleDtos.ProofOfEnrolmentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        students.findByIdAndInstitutionId(request.studentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        EnrolmentVerification verif = enrolmentVerifications
            .findByInstitutionIdAndStudentId(institutionId, request.studentId())
            .orElseThrow(() -> new IllegalArgumentException("Complete enrolment verification checklist before generating Proof of Enrolment"));
        if (!"VERIFIED".equals(verif.getStatus())) {
            throw new IllegalArgumentException("Enrolment verification is incomplete (" + verif.getStatus() + ")");
        }
        int nextVersion = proofOfEnrolments
            .findAllByInstitutionIdAndStudentIdOrderByVersionNumberDesc(institutionId, request.studentId())
            .size() + 1;
        String docNum = "POE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String verifCode = "VRF-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
        ProofOfEnrolmentRecord poe = new ProofOfEnrolmentRecord(
            request.studentId(), verif.getId(), docNum, verifCode, nextVersion, actorId(institutionId));
        poe.assignInstitutionId(institutionId);
        ProofOfEnrolmentRecord saved = proofOfEnrolments.save(poe);
        audit.record(actorId(institutionId), "GENERATE_PROOF_OF_ENROLMENT", "PROOF_OF_ENROLMENT",
            saved.getId().toString(), docNum + " v" + nextVersion);
        return toProofOfEnrolmentResponse(saved, institutionId);
    }

    @Transactional
    public LifecycleDtos.ProofOfEnrolmentResponse revokeProofOfEnrolment(UUID id, String reason) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ProofOfEnrolmentRecord poe = proofOfEnrolments.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Proof of enrolment record not found"));
        poe.revoke(reason.trim());
        audit.record(actorId(institutionId), "REVOKE_PROOF_OF_ENROLMENT", "PROOF_OF_ENROLMENT",
            id.toString(), reason.trim());
        return toProofOfEnrolmentResponse(poe, institutionId);
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.RegistrationRequirementResponse> listRegistrationRequirements() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return registrationRequirements.findAllByInstitutionIdOrderByUpdatedAtDesc(institutionId).stream()
            .map(r -> {
                String periodLabel = periods.findByIdAndInstitutionId(r.getAcademicPeriodId(), institutionId)
                    .map(p -> p.getAcademicYear() + " · " + p.getSemester().name()).orElse("");
                return new LifecycleDtos.RegistrationRequirementResponse(
                    r.getId(), r.getAcademicPeriodId(), periodLabel,
                    r.isRequireActiveStudent(), r.isRequireEnrolmentVerified(),
                    r.isRequireFinancialClearance(), r.isLateRegistrationAllowed(),
                    r.getRegistrationDeadline(), r.getUpdatedAt());
            }).toList();
    }

    @Transactional
    public LifecycleDtos.RegistrationRequirementResponse saveRegistrationRequirement(
            LifecycleDtos.RegistrationRequirementRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        periods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        RegistrationRequirement req = registrationRequirements
            .findByInstitutionIdAndAcademicPeriodId(institutionId, request.academicPeriodId())
            .orElseGet(() -> {
                RegistrationRequirement created = new RegistrationRequirement(
                    request.academicPeriodId(), request.requireActiveStudent(),
                    request.requireEnrolmentVerified(), request.requireFinancialClearance(),
                    request.lateRegistrationAllowed(), request.registrationDeadline());
                created.assignInstitutionId(institutionId);
                return created;
            });
        req.update(request.requireActiveStudent(), request.requireEnrolmentVerified(),
            request.requireFinancialClearance(), request.lateRegistrationAllowed(), request.registrationDeadline());
        RegistrationRequirement saved = registrationRequirements.save(req);
        String periodLabel = periods.findByIdAndInstitutionId(saved.getAcademicPeriodId(), institutionId)
            .map(p -> p.getAcademicYear() + " · " + p.getSemester().name()).orElse("");
        return new LifecycleDtos.RegistrationRequirementResponse(
            saved.getId(), saved.getAcademicPeriodId(), periodLabel,
            saved.isRequireActiveStudent(), saved.isRequireEnrolmentVerified(),
            saved.isRequireFinancialClearance(), saved.isLateRegistrationAllowed(),
            saved.getRegistrationDeadline(), saved.getUpdatedAt());
    }

    @Transactional
    public LifecycleDtos.BulkExamPermitResponse bulkGenerateExamPermits(UUID sessionId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ExaminationSession session = examSessions.findByIdAndInstitutionId(sessionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Examination session not found"));
        List<UUID> studentIds = semesterRegistrations.findAllByInstitutionIdOrderByRegisteredAtDesc(institutionId).stream()
            .filter(r -> session.getAcademicPeriodId().equals(r.getAcademicPeriodId()))
            .map(StudentSemesterRegistration::getStudentId)
            .distinct().toList();
        int generated = 0;
        int ineligible = 0;
        for (UUID studentId : studentIds) {
            LifecycleDtos.ExamPermitResponse res = generateExamPermit(new LifecycleDtos.ExamPermitRequest(sessionId, studentId));
            if ("PERMIT_GENERATED".equals(res.eligibilityStatus())) generated++;
            else ineligible++;
        }
        return new LifecycleDtos.BulkExamPermitResponse(studentIds.size(), generated, ineligible);
    }

    @Transactional(readOnly = true)
    public LifecycleDtos.UnifiedDocumentVerificationResponse verifyAnyLifecycleDocument(String codeOrNumber) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String trimmed = codeOrNumber.trim();
        if (proofOfEnrolments != null) {
            var poe = proofOfEnrolments.findByInstitutionIdAndVerificationCode(institutionId, trimmed)
                .or(() -> proofOfEnrolments.findByInstitutionIdAndDocumentNumber(institutionId, trimmed))
                .orElse(null);
            if (poe != null) {
                boolean valid = !"REVOKED".equals(poe.getStatus());
                String num = students.findByIdAndInstitutionId(poe.getStudentId(), institutionId)
                    .map(Student::getStudentNumber).orElse("");
                return new LifecycleDtos.UnifiedDocumentVerificationResponse(
                    valid, "PROOF_OF_ENROLMENT", poe.getDocumentNumber(), poe.getStatus(), num,
                    valid ? "Valid Proof of Enrolment (v" + poe.getVersionNumber() + ")" : "Revoked: " + poe.getRevokedReason());
            }
        }
        var semReg = semesterRegistrations.findAllByInstitutionIdOrderByRegisteredAtDesc(institutionId).stream()
            .filter(r -> r.getConfirmationReference().equalsIgnoreCase(trimmed)).findFirst().orElse(null);
        if (semReg != null) {
            String num = students.findByIdAndInstitutionId(semReg.getStudentId(), institutionId)
                .map(Student::getStudentNumber).orElse("");
            return new LifecycleDtos.UnifiedDocumentVerificationResponse(
                true, "REGISTRATION_CONFIRMATION", semReg.getConfirmationReference(),
                semReg.getStatus(), num, "Valid Semester Registration Confirmation");
        }
        LifecycleDtos.PermitVerificationResponse permitRes = verifyPermit(trimmed);
        return new LifecycleDtos.UnifiedDocumentVerificationResponse(
            permitRes.valid(), "EXAMINATION_PERMIT", permitRes.permitNumber(),
            permitRes.eligibilityStatus(), permitRes.studentNumber(), permitRes.message());
    }

    @Transactional(readOnly = true)
    public LifecycleDtos.InstitutionalLifecycleDashboardResponse institutionalDashboards() {
        UUID institutionId = TenantContext.requireInstitutionId();
        BigDecimal totalAssessed = invoices.findAllByInstitutionIdOrderByPostedAtDesc(institutionId).stream()
            .filter(i -> i.getStatus() != InvoiceStatus.VOID && i.getStatus() != InvoiceStatus.DRAFT)
            .map(Invoice::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPaid = receipts.findAllByInstitutionIdOrderByReceivedAtDesc(institutionId).stream()
            .filter(r -> !r.isReversed()).map(PaymentReceipt::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = totalAssessed.subtract(totalPaid).max(BigDecimal.ZERO);
        long activeHolds = holds.findAllByInstitutionIdOrderByPlacedAtDesc(institutionId).stream()
            .filter(FinancialHold::isActive).count();
        long activePlans = paymentPlans.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId).stream()
            .filter(p -> "ACTIVE".equals(p.getStatus())).count();
        long registeredStudents = semesterRegistrations.findAllByInstitutionIdOrderByRegisteredAtDesc(institutionId).size();
        long pendingRegs = Math.max(0, students.countByInstitutionId(institutionId) - registeredStudents);
        long sessionsCount = examSessions.findAllByInstitutionIdOrderByStartsOnDesc(institutionId).size();
        List<ExaminationPermit> allPermits = examPermits.findAllByInstitutionIdOrderByIssuedAtDesc(institutionId);
        long permitsGen = allPermits.stream().filter(p -> "PERMIT_GENERATED".equals(p.getEligibilityStatus())).count();
        long permitsRev = allPermits.stream().filter(p -> "PERMIT_REVOKED".equals(p.getEligibilityStatus())).count();
        long gradCleared = clearances.findAllByInstitutionIdOrderByEvaluatedAtDesc(institutionId).stream()
            .filter(c -> "GRADUATION".equals(c.getActivityType())
                && ("FINANCIALLY_CLEARED".equals(c.getStatus()) || "FINANCIALLY_ELIGIBLE".equals(c.getStatus())))
            .count();
        long gradPending = clearances.findAllByInstitutionIdOrderByEvaluatedAtDesc(institutionId).stream()
            .filter(c -> "GRADUATION".equals(c.getActivityType())
                && !"FINANCIALLY_CLEARED".equals(c.getStatus()) && !"FINANCIALLY_ELIGIBLE".equals(c.getStatus()))
            .count();
        return new LifecycleDtos.InstitutionalLifecycleDashboardResponse(
            totalAssessed, totalPaid, outstanding, activeHolds, activePlans,
            registeredStudents, pendingRegs, sessionsCount, permitsGen, permitsRev,
            gradCleared, gradPending);
    }

    private LifecycleDtos.FeeAssessmentResponse toFeeAssessmentResponse(StudentFeeAssessment a, UUID institutionId) {
        String periodLabel = periods.findByIdAndInstitutionId(a.getAcademicPeriodId(), institutionId)
            .map(p -> p.getAcademicYear() + " · " + p.getSemester().name()).orElse("");
        String progLabel = programmes.findByIdAndInstitutionId(a.getProgrammeId(), institutionId)
            .map(p -> p.getCode() + " · " + p.getName()).orElse("");
        return new LifecycleDtos.FeeAssessmentResponse(
            a.getId(), a.getStudentId(), studentLabel(institutionId, a.getStudentId()),
            a.getAcademicPeriodId(), periodLabel, a.getProgrammeId(), progLabel,
            a.getYearOfStudy(), a.getTuitionAmount(), a.getCompulsoryAmount(),
            a.getOptionalAmount(), a.getPreviousBalance(), a.getDiscountOrScholarship(),
            a.getTotalAssessed(), a.getCurrency(), a.getStatus(), a.getAssessedAt());
    }

    private LifecycleDtos.EnrolmentVerificationResponse toEnrolmentVerificationResponse(
            EnrolmentVerification v, UUID institutionId) {
        String academicPeriodLabel = v.getAcademicPeriodId() == null ? null
            : periods.findByIdAndInstitutionId(v.getAcademicPeriodId(), institutionId)
                .map(this::academicPeriodLabel).orElse(null);
        return toEnrolmentVerificationResponse(v, institutionId, academicPeriodLabel);
    }

    private LifecycleDtos.EnrolmentVerificationResponse toEnrolmentVerificationResponse(
            EnrolmentVerification v, UUID institutionId, String academicPeriodLabel) {
        AdmissionApplication application = centralApplication(v, institutionId).orElse(null);
        String applicantName = application == null ? null
            : String.join(" ", application.getFirstName(),
                application.getMiddleName() == null ? "" : application.getMiddleName(),
                application.getLastName()).replaceAll("\\s+", " ").trim();
        return new LifecycleDtos.EnrolmentVerificationResponse(
            v.getId(), v.getStudentId(), studentLabel(institutionId, v.getStudentId()),
            v.isOfferAccepted(), v.isIdentityVerified(), v.isDocumentsVerified(),
            v.isStudentNumberAssigned(), v.isEnrolmentApproved(), v.isInitialFinanceCleared(),
            v.getStatus(), v.getVerifiedAt(), v.getNotes(), v.getAdmissionApplicationId(),
            v.getAcademicPeriodId(), academicPeriodLabel, v.isProfileConfirmed(), v.areOfferConditionsSatisfied(),
            application == null ? null : application.getReference(), applicantName,
            application == null || application.getOfferedChoice() == null
                ? null : application.getOfferedChoice().getProgramme().getName(),
            application == null ? null : application.getIntake(),
            application != null && application.isOfferConditional(),
            application == null ? null : application.getOfferConditions(),
            application == null ? List.of() : application.getDocuments().stream()
                .map(document -> new LifecycleDtos.EnrolmentDocumentResponse(document.getId(),
                    document.getName(), document.getStatus().name(), document.isRequired(),
                    document.getFileName())).toList());
    }

    private String academicPeriodLabel(AcademicPeriod period) {
        String semester = switch (period.getSemester()) {
            case SEMESTER_ONE -> "Semester I";
            case SEMESTER_TWO -> "Semester II";
            case SUMMER -> "Summer";
        };
        return period.getAcademicYear() + " · " + semester;
    }

    private java.util.Optional<AdmissionApplication> centralApplication(EnrolmentVerification verification,
                                                                        UUID institutionId) {
        if (verification.getAdmissionApplicationId() == null || admissionApplications == null) {
            return java.util.Optional.empty();
        }
        return admissionApplications.findByIdAndInstitutionId(verification.getAdmissionApplicationId(), institutionId);
    }

    private LifecycleDtos.ProofOfEnrolmentResponse toProofOfEnrolmentResponse(
            ProofOfEnrolmentRecord p, UUID institutionId) {
        return new LifecycleDtos.ProofOfEnrolmentResponse(
            p.getId(), p.getStudentId(), studentLabel(institutionId, p.getStudentId()),
            p.getEnrolmentVerificationId(), p.getDocumentNumber(), p.getVerificationCode(),
            p.getStatus(), p.getVersionNumber(), p.getRevokedReason(), p.getIssuedAt());
    }

    // --- Helpers ---

    private Student requireCurrentStudent(UUID institutionId) {
        return currentStudentProvider.currentStudent();
    }

    private UUID actorId(UUID institutionId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return users.findByEmailIgnoreCaseAndInstitutionId(auth.getName(), institutionId)
            .map(UserAccount::getId).orElse(null);
    }

    private UUID currentActorId() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return actorId(institutionId);
    }

    private String studentLabel(UUID institutionId, UUID studentId) {
        return students.findByIdAndInstitutionId(studentId, institutionId)
            .map(s -> s.getStudentNumber() + " · " + s.getFirstName() + " " + s.getLastName())
            .orElse(studentId.toString());
    }

    private LifecycleDtos.ClearancePolicyResponse toPolicyResponse(InstitutionClearancePolicy p) {
        return new LifecycleDtos.ClearancePolicyResponse(
            p.getId(), p.getActivityType(), p.getMinPaymentPercent(),
            p.isAllowApprovedPaymentPlan(), p.isRequireNoFinancialHold(),
            p.getMinAttendancePercent(), p.isActive(), p.getUpdatedAt());
    }

    private LifecycleDtos.FinancialHoldResponse toHoldResponse(FinancialHold h, UUID institutionId) {
        return new LifecycleDtos.FinancialHoldResponse(
            h.getId(), h.getStudentId(), studentLabel(institutionId, h.getStudentId()),
            h.getReason(), h.getPlacedBy(), h.getPlacedAt(), h.isActive(),
            h.getReleasedBy(), h.getReleasedAt(), h.getReleaseNote());
    }

    private LifecycleDtos.PaymentPlanResponse toPaymentPlanResponse(StudentPaymentPlan p, UUID institutionId) {
        return new LifecycleDtos.PaymentPlanResponse(
            p.getId(), p.getStudentId(), studentLabel(institutionId, p.getStudentId()),
            p.getAcademicPeriodId(), p.getAgreedAmount(), p.getCurrency(),
            p.getInstalmentsCount(), p.getNextDueOn(), p.getStatus(), p.getNotes(), p.getCreatedAt());
    }

    private LifecycleDtos.FinancialClearanceResponse toClearanceResponse(FinancialClearanceRecord c, UUID institutionId) {
        boolean eligible = "FINANCIALLY_CLEARED".equals(c.getStatus()) || "FINANCIALLY_ELIGIBLE".equals(c.getStatus());
        return new LifecycleDtos.FinancialClearanceResponse(
            c.getId(), c.getStudentId(), studentLabel(institutionId, c.getStudentId()),
            c.getAcademicPeriodId(), c.getActivityType(), c.getTotalAssessed(),
            c.getTotalPaid(), c.getOutstandingBalance(), c.getStatus(), eligible,
            c.getEvaluatedAt(), c.getNotes());
    }

    private LifecycleDtos.SemesterRegistrationResponse toSemesterRegistrationResponse(
            StudentSemesterRegistration r, UUID institutionId) {
        String periodLabel = periods.findByIdAndInstitutionId(r.getAcademicPeriodId(), institutionId)
            .map(p -> p.getAcademicYear() + " · " + p.getSemester().name()).orElse("");
        String progLabel = programmes.findByIdAndInstitutionId(r.getProgrammeId(), institutionId)
            .map(p -> p.getCode() + " · " + p.getName()).orElse("");
        return new LifecycleDtos.SemesterRegistrationResponse(
            r.getId(), r.getStudentId(), studentLabel(institutionId, r.getStudentId()),
            r.getAcademicPeriodId(), periodLabel, r.getProgrammeId(), progLabel,
            r.getYearOfStudy(), r.isAcademicEligible(), r.getFinancialStatus(),
            r.getStatus(), r.getConfirmationReference(), r.getRegisteredAt());
    }

    private LifecycleDtos.ExamSessionResponse toExamSessionResponse(ExaminationSession s, UUID institutionId) {
        String periodLabel = periods.findByIdAndInstitutionId(s.getAcademicPeriodId(), institutionId)
            .map(p -> p.getAcademicYear() + " · " + p.getSemester().name()).orElse("");
        return new LifecycleDtos.ExamSessionResponse(
            s.getId(), s.getAcademicPeriodId(), periodLabel, s.getCode(),
            s.getTitle(), s.getStartsOn(), s.getEndsOn(), s.getStatus());
    }

    private LifecycleDtos.ExamPermitResponse toExamPermitResponse(ExaminationPermit p, UUID institutionId) {
        String sessionTitle = examSessions.findByIdAndInstitutionId(p.getSessionId(), institutionId)
            .map(ExaminationSession::getTitle).orElse("");
        List<String> codes = p.getCourseCodesCsv() == null || p.getCourseCodesCsv().isBlank()
            ? List.of() : Arrays.stream(p.getCourseCodesCsv().split(",")).toList();
        return new LifecycleDtos.ExamPermitResponse(
            p.getId(), p.getSessionId(), sessionTitle, p.getStudentId(),
            studentLabel(institutionId, p.getStudentId()), p.getAcademicPeriodId(),
            p.getPermitNumber(), p.getVerificationCode(), p.getEligibilityStatus(),
            p.getAcademicStatus(), p.getFinancialStatus(), codes, p.getReason(),
            p.getRevokedReason(), p.getIssuedAt(), p.getRevokedAt());
    }

    @Transactional(readOnly = true)
    public List<LifecycleDtos.RegistrationPeriodResponse> listRegistrationPeriods() {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (registrationPeriods == null) return List.of();
        return registrationPeriods.findByInstitutionIdOrderByOpensOnDesc(institutionId).stream()
            .map(p -> new LifecycleDtos.RegistrationPeriodResponse(
                p.getId(), p.getAcademicPeriodId(), p.getPeriodLabel(),
                p.getOpensOn(), p.getClosesOn(), p.getLateClosesOn(),
                p.isActive(), p.getNotes(), p.getCreatedAt()))
            .toList();
    }

    @Transactional
    public LifecycleDtos.RegistrationPeriodResponse saveRegistrationPeriod(
            LifecycleDtos.RegistrationPeriodRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (request.closesOn().isBefore(request.opensOn())) {
            throw new IllegalArgumentException("Close date cannot be before open date");
        }
        AcademicPeriod period = periods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));
        String label = period.getAcademicYear() + " · " + period.getSemester().name();
        RegistrationPeriod entity = new RegistrationPeriod(
            request.academicPeriodId(), label, request.opensOn(),
            request.closesOn(), request.lateClosesOn(), request.active(), request.notes());
        entity.assignInstitutionId(institutionId);
        registrationPeriods.save(entity);
        audit.record(currentActorId(), "CREATE_REGISTRATION_PERIOD", "REGISTRATION_PERIOD",
            entity.getId().toString(), label);
        return new LifecycleDtos.RegistrationPeriodResponse(
            entity.getId(), entity.getAcademicPeriodId(), entity.getPeriodLabel(),
            entity.getOpensOn(), entity.getClosesOn(), entity.getLateClosesOn(),
            entity.isActive(), entity.getNotes(), entity.getCreatedAt());
    }

    @Transactional
    public LifecycleDtos.RegistrationPeriodResponse toggleRegistrationPeriod(UUID id) {
        UUID institutionId = TenantContext.requireInstitutionId();
        RegistrationPeriod entity = registrationPeriods.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Registration period not found"));
        entity.setActive(!entity.isActive());
        registrationPeriods.save(entity);
        return new LifecycleDtos.RegistrationPeriodResponse(
            entity.getId(), entity.getAcademicPeriodId(), entity.getPeriodLabel(),
            entity.getOpensOn(), entity.getClosesOn(), entity.getLateClosesOn(),
            entity.isActive(), entity.getNotes(), entity.getCreatedAt());
    }

    @Transactional
    public LifecycleDtos.EnrolmentVerificationResponse submitMyEnrolmentVerification(String notes) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Student student = requireCurrentStudent(institutionId);
        EnrolmentVerification ev = enrolmentVerifications.findByInstitutionIdAndStudentId(institutionId, student.getId())
            .orElseGet(() -> {
                EnrolmentVerification created = new EnrolmentVerification(student.getId());
                created.assignInstitutionId(institutionId);
                return created;
            });
        if ("VERIFIED".equals(ev.getStatus())) {
            throw new IllegalArgumentException("Your enrolment is already verified");
        }
        ev.submitForReview(notes);
        enrolmentVerifications.save(ev);
        audit.record(currentActorId(), "SELF_SUBMIT_ENROLMENT", "ENROLMENT_VERIFICATION",
            ev.getId().toString(), student.getStudentNumber());
        return toEnrolmentVerificationResponse(ev, institutionId);
    }

    @Transactional
    public LifecycleDtos.EnrolmentVerificationResponse approveEnrolmentVerification(UUID id, String notes) {
        UUID institutionId = TenantContext.requireInstitutionId();
        EnrolmentVerification ev = enrolmentVerifications.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Enrolment verification record not found"));
        UUID actor = currentActorId();
        Student student = students.findByIdAndInstitutionId(ev.getStudentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Student not found"));
        if (ev.getAdmissionApplicationId() != null) {
            approveCentralRegistration(ev, student, institutionId, actor, notes);
        } else {
            if (!ev.isOfferAccepted() || !ev.isIdentityVerified() || !ev.isDocumentsVerified()
                || !ev.isStudentNumberAssigned() || !ev.isInitialFinanceCleared()) {
                throw new IllegalArgumentException("Every legacy enrolment checklist item must be verified before approval");
            }
            ev.markApproved(actor, notes);
        }
        enrolmentVerifications.save(ev);
        audit.record(actor, "APPROVE_ENROLMENT", "ENROLMENT_VERIFICATION", ev.getId().toString(),
            studentLabel(institutionId, ev.getStudentId()));
        return toEnrolmentVerificationResponse(ev, institutionId);
    }

    private void approveCentralRegistration(EnrolmentVerification ev, Student student, UUID institutionId,
                                             UUID actor, String notes) {
        if (admissionApplications == null || studentStatusHistory == null) {
            throw new IllegalStateException("Central registration dependencies are unavailable");
        }
        AdmissionApplication application = admissionApplications
            .findByIdAndInstitutionId(ev.getAdmissionApplicationId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Linked admission application not found"));
        if (student.getStatus() != StudentStatus.PENDING_REGISTRATION
            || application.getStage() != AdmissionStage.ACCEPTED
            || !ev.isProfileConfirmed()
            || application.getApplicantProfileConfirmedAt() == null
            || !ev.areOfferConditionsSatisfied()
            || application.isDuplicateFlagged()
            || application.getStudentId() == null
            || !application.getStudentId().equals(student.getId())
            || application.getOfferedChoice() == null
            || student.getStudentNumber() == null || student.getStudentNumber().isBlank()
            || !ev.isStudentNumberAssigned()) {
            throw new IllegalArgumentException("The student record, accepted offer, applicant confirmation, or offer conditions are not ready for Registry approval");
        }
        if (application.isOfferConditional() && !ev.areOfferConditionsSatisfied()) {
            throw new IllegalArgumentException("The conditions on the admission offer have not been verified");
        }
        boolean requiredDocumentsPresent = application.getDocuments().stream().anyMatch(AdmissionDocument::isRequired);
        boolean requiredDocumentsVerified = requiredDocumentsPresent && application.getDocuments().stream()
            .filter(AdmissionDocument::isRequired)
            .allMatch(document -> document.getStatus() == AdmissionDocumentStatus.VERIFIED);
        if (!ev.isIdentityVerified() || !ev.isDocumentsVerified() || !requiredDocumentsVerified) {
            throw new IllegalArgumentException("Registry must verify the applicant identity and every required admission document");
        }
        if (ev.getAcademicPeriodId() == null) {
            throw new IllegalStateException("Central registration is missing its entry academic period");
        }
        List<Invoice> entryInvoices = invoices.findAllByInstitutionIdAndStudentIdAndAcademicPeriodId(
            institutionId, student.getId(), ev.getAcademicPeriodId()).stream()
            .filter(invoice -> invoice.getStatus() != InvoiceStatus.VOID && invoice.getStatus() != InvoiceStatus.DRAFT)
            .filter(invoice -> invoice.getTotalAmount().signum() > 0)
            .toList();
        if (entryInvoices.isEmpty()) {
            throw new IllegalArgumentException("No positive fee invoice is recorded for the entry academic period");
        }
        if (paymentAllocations == null) {
            throw new IllegalStateException("Payment-allocation service is unavailable");
        }
        InstitutionClearancePolicy admissionPolicy = policies
            .findByInstitutionIdAndActivityTypeIgnoreCase(institutionId, "ENROLMENT")
            .filter(InstitutionClearancePolicy::isActive)
            .orElseThrow(() -> new IllegalArgumentException("Configure an active ENROLMENT financial-clearance policy before approving central registration"));
        BigDecimal assessed = entryInvoices.stream().map(Invoice::getTotalAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal paid = entryInvoices.stream()
            .flatMap(invoice -> paymentAllocations.findAllByInstitutionIdAndInvoiceId(institutionId, invoice.getId()).stream())
            .filter(allocation -> receipts.findByIdAndInstitutionId(allocation.getPaymentId(), institutionId)
                .filter(receipt -> !receipt.isReversed()).isPresent())
            .map(PaymentAllocation::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal outstanding = assessed.subtract(paid).max(BigDecimal.ZERO);
        boolean hasActivePlan = !paymentPlans
            .findAllByInstitutionIdAndStudentIdAndAcademicPeriodIdAndStatus(
                institutionId, student.getId(), ev.getAcademicPeriodId(), "ACTIVE")
            .isEmpty();
        BigDecimal paidPercent = assessed.signum() == 0 ? BigDecimal.ZERO
            : paid.multiply(new BigDecimal("100")).divide(assessed, 2, RoundingMode.HALF_UP);
        boolean hasHold = !holds.findAllByInstitutionIdAndStudentIdAndActiveTrue(
            institutionId, student.getId()).isEmpty();
        boolean holdBlocksClearance = hasHold && admissionPolicy.isRequireNoFinancialHold();
        boolean paymentThresholdMet = paidPercent.compareTo(admissionPolicy.getMinPaymentPercent()) >= 0;
        boolean planCoversClearance = admissionPolicy.isAllowApprovedPaymentPlan() && hasActivePlan;
        boolean upfrontPaymentRequired = admissionPolicy.getMinPaymentPercent().signum() > 0;
        if (holdBlocksClearance || (outstanding.signum() > 0 && !paymentThresholdMet && !planCoversClearance)
            || (upfrontPaymentRequired && paid.signum() <= 0 && !planCoversClearance)) {
            throw new IllegalArgumentException("Financial clearance is not satisfied for the entry academic period "
                + "(assessed " + assessed + ", allocated payments " + paid + ", outstanding " + outstanding
                + ", policy threshold " + admissionPolicy.getMinPaymentPercent() + "%)");
        }

        ev.markFinanciallyCleared();
        ev.markApproved(actor, notes);
        student.changeStatus(StudentStatus.ACTIVE);
        if (student.getAccountId() == null) {
            UserAccount existingAccount = users.findByEmailIgnoreCaseAndInstitutionId(student.getEmail(), institutionId)
                .orElse(null);
            if (existingAccount == null && roles != null && passwordEncoder != null) {
                UserAccount created = new UserAccount(
                    student.getEmail(),
                    passwordEncoder.encode(UUID.randomUUID().toString()),
                    student.getFirstName(),
                    student.getLastName(),
                    institutionId);
                created.invite();
                roles.findById("STUDENT").ifPresent(role -> created.getRoles().add(role));
                existingAccount = users.save(created);
            }
            if (existingAccount != null) {
                student.linkAccount(existingAccount.getId());
            }
        }
        students.save(student);
        if (semesterRegistrations.findByInstitutionIdAndStudentIdAndAcademicPeriodId(
                institutionId, student.getId(), ev.getAcademicPeriodId()).isEmpty()) {
            String regRef = "REG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            StudentSemesterRegistration entryReg = new StudentSemesterRegistration(
                student.getId(), ev.getAcademicPeriodId(), student.getProgrammeId(),
                entryStudyYear(student, ev.getAcademicPeriodId(), institutionId),
                true, "FINANCIALLY_CLEARED", regRef, actor);
            entryReg.assignInstitutionId(institutionId);
            semesterRegistrations.save(entryReg);
        }
        StudentStatusHistory activated = new StudentStatusHistory(student.getId(),
            StudentStatus.PENDING_REGISTRATION, StudentStatus.ACTIVE,
            "Central registration approved by Registry", null, actor);
        activated.assignInstitutionId(institutionId);
        studentStatusHistory.save(activated);
        application.changeStage(AdmissionStage.ENROLLED);
        application.record("Central registration completed as " + student.getStudentNumber(), "STAFF", actor);
        admissionApplications.save(application);
    }

    private int entryStudyYear(Student student, UUID academicPeriodId, UUID institutionId) {
        AcademicPeriod period = periods.findByIdAndInstitutionId(academicPeriodId, institutionId)
            .orElseThrow(() -> new IllegalStateException("Entry academic period is unavailable"));
        Programme programme = programmes.findByIdAndInstitutionId(student.getProgrammeId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Student programme is unavailable"));
        return StudyYearCalculator.requireForPeriod(student, period, programme);
    }

    @Transactional
    public LifecycleDtos.EnrolmentVerificationResponse rejectEnrolmentVerification(UUID id, String reason) {
        UUID institutionId = TenantContext.requireInstitutionId();
        EnrolmentVerification ev = enrolmentVerifications.findByIdAndInstitutionId(id, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Enrolment verification record not found"));
        ev.reject(reason);
        enrolmentVerifications.save(ev);
        audit.record(currentActorId(), "REJECT_ENROLMENT", "ENROLMENT_VERIFICATION", ev.getId().toString(), reason);
        return toEnrolmentVerificationResponse(ev, institutionId);
    }

    @Transactional
    public LifecycleDtos.BulkDocumentResponse bulkGenerateDocuments(LifecycleDtos.BulkDocumentRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String docType = request.documentType().trim().toUpperCase(java.util.Locale.ROOT);
        if ("EXAMINATION_PERMIT".equals(docType)) {
            if (request.sessionId() == null) {
                throw new IllegalArgumentException("sessionId is required for bulk EXAMINATION_PERMIT generation");
            }
            var res = bulkGenerateExamPermits(request.sessionId());
            return new LifecycleDtos.BulkDocumentResponse(docType, res.evaluatedCount(), res.generatedCount(), res.ineligibleCount(), List.of());
        }
        List<Student> activeStudents = students.findAllByInstitutionId(institutionId).stream()
            .filter(s -> s.getStatus() == StudentStatus.ACTIVE)
            .toList();
        int generated = 0;
        List<String> skippedReasons = new ArrayList<>();
        if ("PROOF_OF_ENROLMENT".equals(docType)) {
            for (Student s : activeStudents) {
                try {
                    generateProofOfEnrolment(new LifecycleDtos.ProofOfEnrolmentRequest(s.getId()));
                    generated++;
                } catch (RuntimeException ex) {
                    skippedReasons.add(s.getStudentNumber() + ": " + ex.getMessage());
                }
            }
            return new LifecycleDtos.BulkDocumentResponse(docType, activeStudents.size(), generated, skippedReasons.size(), skippedReasons);
        }
        if ("REGISTRATION_CONFIRMATION".equals(docType)) {
            if (request.academicPeriodId() == null) {
                throw new IllegalArgumentException("academicPeriodId is required for bulk REGISTRATION_CONFIRMATION generation");
            }
            for (Student s : activeStudents) {
                try {
                    registerSemester(new LifecycleDtos.SemesterRegistrationRequest(
                        s.getId(), request.academicPeriodId()));
                    generated++;
                } catch (RuntimeException ex) {
                    skippedReasons.add(s.getStudentNumber() + ": " + ex.getMessage());
                }
            }
            return new LifecycleDtos.BulkDocumentResponse(docType, activeStudents.size(), generated, skippedReasons.size(), skippedReasons);
        }
        throw new IllegalArgumentException("Unsupported bulk document type: " + request.documentType());
    }

    @Transactional
    public String bulkGenerateDocumentsCsv(LifecycleDtos.BulkDocumentRequest request) {
        LifecycleDtos.BulkDocumentResponse result = bulkGenerateDocuments(request);
        StringBuilder csv = new StringBuilder("student,blocker_reason\n");
        for (String skipped : result.skippedReasons()) {
            int delimiter = skipped.indexOf(": ");
            String student = delimiter < 0 ? "" : skipped.substring(0, delimiter);
            String reason = delimiter < 0 ? skipped : skipped.substring(delimiter + 2);
            csv.append(csvValue(student)).append(',').append(csvValue(reason)).append('\n');
        }
        return csv.toString();
    }

    private String csvValue(String value) {
        return "\"" + (value == null ? "" : value.replace("\"", "\"\"")) + "\"";
    }

    @Transactional
    public LifecycleDtos.ExamCheckInResponse checkInExamPermit(LifecycleDtos.ExamCheckInRequest request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String trimmed = request.code().trim();
        ExaminationPermit permit = examPermits
            .findByInstitutionIdAndVerificationCode(institutionId, trimmed)
            .or(() -> examPermits.findByInstitutionIdAndPermitNumber(institutionId, trimmed))
            .orElseThrow(() -> new IllegalArgumentException("Examination permit not found for code: " + trimmed));

        String sessionTitle = examSessions.findByIdAndInstitutionId(permit.getSessionId(), institutionId)
            .map(ExaminationSession::getTitle).orElse("");
        String holder = studentLabel(institutionId, permit.getStudentId());

        if (!"PERMIT_GENERATED".equals(permit.getEligibilityStatus())) {
            return new LifecycleDtos.ExamCheckInResponse(
                false, permit.getPermitNumber(), holder, sessionTitle,
                permit.getEligibilityStatus(),
                "Entry denied: permit status is " + permit.getEligibilityStatus()
                    + (permit.getRevokedReason() != null ? " (" + permit.getRevokedReason() + ")" : ""),
                null);
        }

        UUID scheduleId = request.examinationScheduleId() != null
            ? request.examinationScheduleId() : permit.getSessionId();
        if (request.examinationScheduleId() != null && examSchedules != null) {
            var schedule = examSchedules.findByIdAndInstitutionId(request.examinationScheduleId(), institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Examination schedule not found"));
            if (!schedule.getExaminationSessionId().equals(permit.getSessionId())
                || !"SCHEDULED".equals(schedule.getStatus())) {
                throw new IllegalArgumentException("Schedule is not valid for this examination permit");
            }
            if (permitCourses != null && permitCourses.findByInstitutionIdAndExaminationPermitIdAndCourseUnitId(
                institutionId, permit.getId(), schedule.getCourseUnitId()).isEmpty()) {
                throw new IllegalArgumentException("Student is not eligible for the scheduled examination course");
            }
        }
        if (examAttendanceRecords != null) {
            var existing = examAttendanceRecords.findByInstitutionIdAndExaminationScheduleIdAndStudentId(
                institutionId, scheduleId, permit.getStudentId());
            if (existing.isPresent()) {
                return new LifecycleDtos.ExamCheckInResponse(
                    true, permit.getPermitNumber(), holder, sessionTitle, "CHECKED_IN",
                    "Candidate is already checked in for this examination.", existing.get().getCheckInTime());
            }
            var rec = new com.server.TIMS.lifecycle.domain.ExaminationAttendanceRecord(
                scheduleId, permit.getId(), permit.getStudentId(),
                "CHECKED_IN", currentActorId(), request.notes());
            rec.assignInstitutionId(institutionId);
            examAttendanceRecords.save(rec);
        }
        audit.record(currentActorId(), "EXAM_CHECK_IN", "EXAMINATION_PERMIT",
            permit.getId().toString(), permit.getPermitNumber());
        return new LifecycleDtos.ExamCheckInResponse(
            true, permit.getPermitNumber(), holder, sessionTitle,
            "CHECKED_IN", "Candidate verified and checked in for examination.", Instant.now());
    }

    private void applyLateRegistrationPenalty(UUID institutionId, UUID studentId, UUID academicPeriodId) {
        if (registrationPeriods == null || institutionalRules == null || financeService == null) return;
        java.time.LocalDate today = java.time.LocalDate.now();
        registrationPeriods.findFirstByInstitutionIdAndAcademicPeriodIdAndActiveTrue(
            institutionId, academicPeriodId).ifPresent(period -> {
                if (period.getLateClosesOn() == null
                    || !today.isAfter(period.getClosesOn())
                    || today.isAfter(period.getLateClosesOn())) return;
                java.math.BigDecimal amount = institutionalRules.findByInstitutionId(institutionId)
                    .map(com.server.TIMS.institutionalops.domain.InstitutionalRule::getLateRegistrationFeeAmount)
                    .orElse(java.math.BigDecimal.ZERO);
                if (amount.signum() > 0) {
                    financeService.postLateRegistrationPenalty(studentId, academicPeriodId, amount);
                }
            });
    }

    @Transactional
    public void applyLateRegistrationPenaltyForCourseRegistration(UUID studentId, UUID academicPeriodId) {
            UUID institutionId = TenantContext.requireInstitutionId();
            students.findByIdAndInstitutionId(studentId, institutionId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found"));
            applyLateRegistrationPenalty(institutionId, studentId, academicPeriodId);
    }
}
