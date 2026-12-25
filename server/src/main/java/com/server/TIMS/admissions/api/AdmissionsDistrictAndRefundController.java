package com.server.TIMS.admissions.api;

import com.server.TIMS.admissions.domain.AdmissionApplication;
import com.server.TIMS.admissions.domain.AdmissionDistrictQuota;
import com.server.TIMS.admissions.domain.AdmissionFeeRefund;
import com.server.TIMS.admissions.repository.AdmissionApplicationRepository;
import com.server.TIMS.admissions.repository.AdmissionDistrictQuotaRepository;
import com.server.TIMS.admissions.repository.AdmissionFeePaymentRepository;
import com.server.TIMS.admissions.repository.AdmissionFeeRefundRepository;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.notifications.application.NotificationService;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping("/admissions")
public class AdmissionsDistrictAndRefundController {
    private final AdmissionDistrictQuotaRepository quotas;
    private final AdmissionFeeRefundRepository refunds;
    private final AdmissionFeePaymentRepository feePayments;
    private final AdmissionApplicationRepository applications;
    private final AuditService audit;
    private NotificationService notifications;

    public AdmissionsDistrictAndRefundController(
        AdmissionDistrictQuotaRepository quotas,
        AdmissionFeeRefundRepository refunds,
        AdmissionFeePaymentRepository feePayments,
        AdmissionApplicationRepository applications,
        AuditService audit
    ) {
        this.quotas = quotas;
        this.refunds = refunds;
        this.feePayments = feePayments;
        this.applications = applications;
        this.audit = audit;
    }

    @Autowired(required = false)
    public void setNotificationService(NotificationService notifications) {
        this.notifications = notifications;
    }

    // ---- District Quota / Sponsorship Scheme Modeling ----

    @GetMapping("/district-quotas")
    @PreAuthorize("hasAnyAuthority('admissions:read', 'admissions:intake:manage', 'administration:manage')")
    @Transactional(readOnly = true)
    public List<DistrictQuotaResponse> listDistrictQuotas(
        @RequestParam(required = false) String intake,
        @RequestParam(required = false) UUID programmeId
    ) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<AdmissionDistrictQuota> rows = (intake != null && !intake.isBlank() && programmeId != null)
            ? quotas.findByInstitutionIdAndIntakeIgnoreCaseAndProgrammeIdAndActiveTrueOrderByDistrictAsc(
                institutionId, intake.trim(), programmeId)
            : quotas.findByInstitutionIdOrderByIntakeDescDistrictAsc(institutionId);
        return rows.stream().map(this::toQuotaResponse).toList();
    }

    @PostMapping("/district-quotas")
    @PreAuthorize("hasAnyAuthority('admissions:intake:manage', 'administration:manage')")
    @Transactional
    public ResponseEntity<DistrictQuotaResponse> upsertDistrictQuota(
        @Valid @RequestBody DistrictQuotaRequest request
    ) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String intake = request.intake().trim();
        String district = request.district().trim();
        String scheme = request.sponsorshipScheme() == null || request.sponsorshipScheme().isBlank()
            ? "DISTRICT_QUOTA" : request.sponsorshipScheme().trim().toUpperCase(Locale.ROOT);
        boolean active = request.active() == null || request.active();

        AdmissionDistrictQuota quota = quotas
            .findByInstitutionIdAndIntakeIgnoreCaseAndProgrammeIdAndDistrictIgnoreCaseAndSponsorshipSchemeIgnoreCase(
                institutionId, intake, request.programmeId(), district, scheme)
            .map(existing -> {
                existing.update(request.seatQuota(), request.scoreBonus(), active);
                return existing;
            })
            .orElseGet(() -> {
                AdmissionDistrictQuota created = new AdmissionDistrictQuota(
                    intake, request.programmeId(), district, scheme, request.seatQuota(), request.scoreBonus());
                created.assignInstitutionId(institutionId);
                created.update(request.seatQuota(), request.scoreBonus(), active);
                return created;
            });
        quota = quotas.save(quota);
        audit.record(actorId(), "UPSERT_DISTRICT_QUOTA", "ADMISSION_DISTRICT_QUOTA",
            quota.getId().toString(), intake + " · " + district + " (" + scheme + "): " + quota.getSeatQuota());
        return ResponseEntity.status(HttpStatus.CREATED).body(toQuotaResponse(quota));
    }

    // ---- Admissions-Linked Fee Refunds & Audit ----

    @GetMapping("/refunds")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'admissions:fee:verify', 'administration:manage')")
    @Transactional(readOnly = true)
    public List<RefundResponse> listRefunds(@RequestParam(required = false) UUID applicationId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<AdmissionFeeRefund> rows = applicationId != null
            ? refunds.findByInstitutionIdAndApplicationIdOrderByRequestedAtDesc(institutionId, applicationId)
            : refunds.findByInstitutionIdOrderByRequestedAtDesc(institutionId);
        return rows.stream().map(this::toRefundResponse).toList();
    }

    @PostMapping("/applications/{applicationId}/refunds")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'admissions:fee:verify', 'administration:manage')")
    @Transactional
    public ResponseEntity<RefundResponse> requestRefund(
        @PathVariable UUID applicationId,
        @Valid @RequestBody RefundCreateRequest request
    ) {
        UUID institutionId = TenantContext.requireInstitutionId();
        AdmissionApplication app = applications.findByIdAndInstitutionId(applicationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Admission application not found"));
        String paymentRef = request.paymentReference().trim();
        if (!feePayments.existsByInstitutionIdAndPaymentReference(institutionId, paymentRef)) {
            throw new IllegalArgumentException("No verified admission fee payment matches reference " + paymentRef);
        }
        if (refunds.existsByInstitutionIdAndPaymentReferenceAndStatusIn(
            institutionId, paymentRef,
            List.of(AdmissionFeeRefund.STATUS_PENDING, AdmissionFeeRefund.STATUS_APPROVED, AdmissionFeeRefund.STATUS_PAID_OUT))) {
            throw new IllegalArgumentException("An active or completed refund already exists for payment reference " + paymentRef);
        }
        if (app.getApplicationFeeAmount() != null && request.amount().compareTo(app.getApplicationFeeAmount()) > 0) {
            throw new IllegalArgumentException("Refund amount cannot exceed the application fee paid");
        }
        String currency = app.getApplicationFeeCurrency() == null ? "UGX" : app.getApplicationFeeCurrency();
        AdmissionFeeRefund refund = new AdmissionFeeRefund(
            applicationId, paymentRef, request.amount(), currency, request.reason().trim(), actorId());
        refund.assignInstitutionId(institutionId);
        refund = refunds.save(refund);
        app.record("Admission fee refund requested (" + currency + " " + request.amount() + " for " + paymentRef + ")",
            "STAFF", actorId());
        applications.save(app);
        audit.record(actorId(), "REQUEST_ADMISSION_REFUND", "ADMISSION_FEE_REFUND",
            refund.getId().toString(), paymentRef + " · " + currency + " " + request.amount());
        return ResponseEntity.status(HttpStatus.CREATED).body(toRefundResponse(refund));
    }

    @PostMapping("/refunds/{refundId}/decision")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'administration:manage')")
    @Transactional
    public RefundResponse decideRefund(
        @PathVariable UUID refundId,
        @Valid @RequestBody RefundDecisionRequest request
    ) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID reviewer = actorId();
        AdmissionFeeRefund refund = refunds.findByIdAndInstitutionId(refundId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Admission fee refund not found"));
        refund.decide(request.approved(), reviewer, request.decisionNote() == null ? null : request.decisionNote().trim());
        refunds.save(refund);
        audit.record(reviewer, request.approved() ? "APPROVE_ADMISSION_REFUND" : "REJECT_ADMISSION_REFUND",
            "ADMISSION_FEE_REFUND", refund.getId().toString(), refund.getPaymentReference());
        applications.findByIdAndInstitutionId(refund.getApplicationId(), institutionId).ifPresent(app -> {
            app.record("Admission fee refund " + refund.getStatus().toLowerCase(Locale.ROOT)
                + " (" + refund.getPaymentReference() + ")", "STAFF", reviewer);
            applications.save(app);
            notifySafely(institutionId, app,
                "Application fee refund " + refund.getStatus().toLowerCase(Locale.ROOT) + " — " + app.getReference(),
                "Your admission fee refund request for payment reference " + refund.getPaymentReference()
                    + " (" + refund.getCurrency() + " " + refund.getAmount() + ") has been "
                    + refund.getStatus().toLowerCase(Locale.ROOT) + "."
                    + (refund.getDecisionNote() != null ? "\n\nNote: " + refund.getDecisionNote() : ""));
        });
        return toRefundResponse(refund);
    }

    @PostMapping("/refunds/{refundId}/payout")
    @PreAuthorize("hasAnyAuthority('finance:manage', 'administration:manage')")
    @Transactional
    public RefundResponse markRefundPaidOut(
        @PathVariable UUID refundId,
        @Valid @RequestBody RefundPayoutRequest request
    ) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actor = actorId();
        AdmissionFeeRefund refund = refunds.findByIdAndInstitutionId(refundId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Admission fee refund not found"));
        String payoutRef = request.payoutReference().trim();
        refund.markPaidOut(payoutRef);
        refunds.save(refund);
        audit.record(actor, "PAYOUT_ADMISSION_REFUND", "ADMISSION_FEE_REFUND",
            refund.getId().toString(), payoutRef);
        applications.findByIdAndInstitutionId(refund.getApplicationId(), institutionId).ifPresent(app -> {
            app.record("Admission fee refund paid out (" + payoutRef + ")", "STAFF", actor);
            applications.save(app);
            notifySafely(institutionId, app,
                "Application fee refund paid — " + app.getReference(),
                "Your refund of " + refund.getCurrency() + " " + refund.getAmount()
                    + " (original payment " + refund.getPaymentReference() + ") has been disbursed.\n\n"
                    + "Payout reference: " + payoutRef);
        });
        return toRefundResponse(refund);
    }

    private void notifySafely(UUID institutionId, AdmissionApplication app, String subject, String body) {
        if (notifications == null || app.getEmail() == null || app.getEmail().isBlank()) return;
        try {
            notifications.queueSystemEmail(institutionId, null, app.getEmail(), subject, body);
        } catch (RuntimeException ignored) {
            // Do not roll back financial refund records if email queueing fails.
        }
    }

    private UUID actorId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated staff actor is required");
    }

    private DistrictQuotaResponse toQuotaResponse(AdmissionDistrictQuota q) {
        return new DistrictQuotaResponse(q.getId(), q.getIntake(), q.getProgrammeId(),
            q.getDistrict(), q.getSponsorshipScheme(), q.getSeatQuota(), q.getScoreBonus(), q.isActive());
    }

    private RefundResponse toRefundResponse(AdmissionFeeRefund r) {
        return new RefundResponse(r.getId(), r.getApplicationId(), r.getPaymentReference(),
            r.getAmount(), r.getCurrency(), r.getReason(), r.getStatus(),
            r.getRequestedBy(), r.getReviewedBy(), r.getDecisionNote(),
            r.getPayoutReference(), r.getRequestedAt(), r.getReviewedAt(), r.getPaidOutAt());
    }

    public record DistrictQuotaRequest(
        @NotBlank @Size(max = 120) String intake,
        @NotNull UUID programmeId,
        @NotBlank @Size(max = 120) String district,
        @Size(max = 80) String sponsorshipScheme,
        int seatQuota,
        BigDecimal scoreBonus,
        Boolean active
    ) {}

    public record DistrictQuotaResponse(
        UUID id, String intake, UUID programmeId, String district,
        String sponsorshipScheme, int seatQuota, BigDecimal scoreBonus, boolean active
    ) {}

    public record RefundCreateRequest(
        @NotBlank @Size(max = 100) String paymentReference,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotBlank @Size(max = 1000) String reason
    ) {}

    public record RefundDecisionRequest(
        boolean approved,
        @Size(max = 1000) String decisionNote
    ) {}

    public record RefundPayoutRequest(
        @NotBlank @Size(max = 120) String payoutReference
    ) {}

    public record RefundResponse(
        UUID id, UUID applicationId, String paymentReference, BigDecimal amount,
        String currency, String reason, String status, UUID requestedBy, UUID reviewedBy,
        String decisionNote, String payoutReference, Instant requestedAt,
        Instant reviewedAt, Instant paidOutAt
    ) {}
}
