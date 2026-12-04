package com.server.TIMS.lifecycle.application;

import com.server.TIMS.academic.domain.AcademicPeriod;
import com.server.TIMS.academic.domain.CourseUnit;
import com.server.TIMS.academic.domain.Programme;
import com.server.TIMS.academic.repository.AcademicPeriodRepository;
import com.server.TIMS.academic.repository.CourseUnitRepository;
import com.server.TIMS.academic.repository.ProgrammeRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.finance.domain.Invoice;
import com.server.TIMS.finance.domain.InvoiceStatus;
import com.server.TIMS.finance.domain.PaymentReceipt;
import com.server.TIMS.finance.repository.InvoiceRepository;
import com.server.TIMS.finance.repository.PaymentReceiptRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.lifecycle.api.LifecycleDtos;
import com.server.TIMS.lifecycle.domain.ExaminationPermit;
import com.server.TIMS.lifecycle.domain.ExaminationSession;
import com.server.TIMS.lifecycle.domain.FinancialClearanceRecord;
import com.server.TIMS.lifecycle.domain.FinancialHold;
import com.server.TIMS.lifecycle.domain.InstitutionClearancePolicy;
import com.server.TIMS.lifecycle.domain.StudentPaymentPlan;
import com.server.TIMS.lifecycle.domain.StudentSemesterRegistration;
import com.server.TIMS.lifecycle.repository.ExaminationPermitRepository;
import com.server.TIMS.lifecycle.repository.ExaminationSessionRepository;
import com.server.TIMS.lifecycle.repository.FinancialClearanceRecordRepository;
import com.server.TIMS.lifecycle.repository.FinancialHoldRepository;
import com.server.TIMS.lifecycle.repository.InstitutionClearancePolicyRepository;
import com.server.TIMS.lifecycle.repository.StudentPaymentPlanRepository;
import com.server.TIMS.lifecycle.repository.StudentSemesterRegistrationRepository;
import com.server.TIMS.registration.domain.CourseRegistration;
import com.server.TIMS.registration.domain.RegistrationStatus;
import com.server.TIMS.registration.repository.CourseRegistrationRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.student.domain.Student;
import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.repository.StudentRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class LifecycleService {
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
    private final AuditService audit;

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
        String activity = activityType.trim().toUpperCase();
        InstitutionClearancePolicy policy = policies
            .findByInstitutionIdAndActivityTypeIgnoreCase(institutionId, activity)
            .filter(InstitutionClearancePolicy::isActive)
            .orElse(null);

        boolean hasHold = !holds.findAllByInstitutionIdAndStudentIdAndActiveTrue(institutionId, studentId).isEmpty();
        List<Invoice> studentInvoices = invoices.findAllByInstitutionIdAndStudentId(institutionId, studentId).stream()
            .filter(inv -> inv.getStatus() != InvoiceStatus.CANCELLED && inv.getStatus() != InvoiceStatus.DRAFT)
            .filter(inv -> academicPeriodId == null || academicPeriodId.equals(inv.getAcademicPeriodId()))
            .toList();
        BigDecimal assessed = studentInvoices.stream()
            .map(Invoice::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal paid = receipts.findAllByInstitutionIdAndStudentId(institutionId, studentId).stream()
            .filter(r -> !r.isReversed())
            .map(PaymentReceipt::getAmount)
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

        FinancialClearanceRecord record = new FinancialClearanceRecord(
            studentId, academicPeriodId, activity, assessed, paid, outstanding,
            status, actorId(institutionId), notes);
        record.assignInstitutionId(institutionId);
        FinancialClearanceRecord saved = clearances.save(record);
        return toClearanceResponse(saved, institutionId);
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
        periods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Academic period not found"));

        var existing = semesterRegistrations.findByInstitutionIdAndStudentIdAndAcademicPeriodId(
            institutionId, request.studentId(), request.academicPeriodId());
        if (existing.isPresent()) {
            return toSemesterRegistrationResponse(existing.get(), institutionId);
        }

        LifecycleDtos.FinancialClearanceResponse clearance = evaluateFinancialClearance(
            request.studentId(), request.academicPeriodId(), "REGISTRATION");
        if (!clearance.eligible()) {
            throw new IllegalArgumentException("Financial clearance required for semester registration ("
                + clearance.status() + ": " + clearance.notes() + ")");
        }

        String ref = "REG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        StudentSemesterRegistration reg = new StudentSemesterRegistration(
            request.studentId(), request.academicPeriodId(), student.getProgrammeId(),
            Math.max(1, request.yearOfStudy()), true, clearance.status(), ref, actorId(institutionId));
        reg.assignInstitutionId(institutionId);
        StudentSemesterRegistration saved = semesterRegistrations.save(reg);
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
        periods.findByIdAndInstitutionId(request.academicPeriodId(), institutionId)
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

        String eligibilityStatus;
        String reason;
        if (!"ELIGIBLE".equals(academicStatus)) {
            eligibilityStatus = "INELIGIBLE";
            reason = "No active course or semester registration for this period";
        } else if (!clearance.eligible()) {
            eligibilityStatus = "INELIGIBLE";
            reason = "Financial requirement not met: " + clearance.notes();
        } else {
            eligibilityStatus = "PERMIT_GENERATED";
            reason = "Academic and financial requirements verified";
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
        return new LifecycleDtos.StudentLifecycleSummaryResponse(
            studentId, student.getStudentNumber(),
            student.getFirstName() + " " + student.getLastName(),
            studentClearances, activeHolds, regRows, permitRows);
    }

    // --- Helpers ---

    private UUID actorId(UUID institutionId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return null;
        return users.findByEmailIgnoreCaseAndInstitutionId(auth.getName(), institutionId)
            .map(UserAccount::getId).orElse(null);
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
}
