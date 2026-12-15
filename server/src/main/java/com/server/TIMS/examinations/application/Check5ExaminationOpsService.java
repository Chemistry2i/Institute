package com.server.TIMS.examinations.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.examinations.api.Check5ExaminationOpsDtos;
import com.server.TIMS.examinations.domain.ExaminationModeration;
import com.server.TIMS.examinations.domain.ExaminationPaperVersion;
import com.server.TIMS.examinations.domain.InvigilationClaim;
import com.server.TIMS.examinations.domain.ModerationStatus;
import com.server.TIMS.examinations.domain.ModerationType;
import com.server.TIMS.examinations.domain.PaperVersionStatus;
import com.server.TIMS.examinations.repository.ExaminationModerationRepository;
import com.server.TIMS.examinations.repository.ExaminationPaperVersionRepository;
import com.server.TIMS.examinations.repository.InvigilationClaimRepository;
import com.server.TIMS.lifecycle.domain.InvigilationAssignment;
import com.server.TIMS.lifecycle.domain.InvigilationReport;
import com.server.TIMS.lifecycle.domain.InvigilationRole;
import com.server.TIMS.lifecycle.domain.ReportStatus;
import com.server.TIMS.lifecycle.repository.InvigilationAssignmentRepository;
import com.server.TIMS.lifecycle.repository.InvigilationReportRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class Check5ExaminationOpsService {
    private final ExaminationPaperVersionRepository paperVersions;
    private final ExaminationModerationRepository moderations;
    private final InvigilationAssignmentRepository assignments;
    private final InvigilationReportRepository reports;
    private final InvigilationClaimRepository claims;
    private final AuditService audit;

    public Check5ExaminationOpsService(ExaminationPaperVersionRepository paperVersions,
                                       ExaminationModerationRepository moderations,
                                       InvigilationAssignmentRepository assignments,
                                       InvigilationReportRepository reports,
                                       InvigilationClaimRepository claims,
                                       AuditService audit) {
        this.paperVersions = paperVersions;
        this.moderations = moderations;
        this.assignments = assignments;
        this.reports = reports;
        this.claims = claims;
        this.audit = audit;
    }

    // Examination Paper Versions
    @Transactional
    public Check5ExaminationOpsDtos.PaperVersionResponse createPaperVersion(Check5ExaminationOpsDtos.PaperVersionCreate request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        int nextVersion = paperVersions.findAllByInstitutionIdAndExaminationPaperIdOrderByVersionNumberDesc(institutionId, request.examinationPaperId())
            .stream().findFirst().map(v -> v.getVersionNumber() + 1).orElse(1);
        ExaminationPaperVersion entity = new ExaminationPaperVersion(request.examinationPaperId(), nextVersion,
            request.fileReference(), request.storageKey(), actorId);
        entity.assignInstitutionId(institutionId);
        paperVersions.save(entity);
        audit.record(actorId, "CREATE_PAPER_VERSION", "EXAMINATION_PAPER_VERSION", entity.getId().toString(),
            "Paper version " + nextVersion + " created for paper " + request.examinationPaperId());
        return toPaperVersionResponse(entity);
    }

    @Transactional(readOnly = true)
    public List<Check5ExaminationOpsDtos.PaperVersionResponse> listPaperVersions(UUID examinationPaperId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return paperVersions.findAllByInstitutionIdAndExaminationPaperIdOrderByVersionNumberDesc(institutionId, examinationPaperId)
            .stream().map(this::toPaperVersionResponse).toList();
    }

    @Transactional
    public Check5ExaminationOpsDtos.PaperVersionResponse submitPaperVersionForApproval(UUID versionId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ExaminationPaperVersion version = paperVersions.findByIdAndInstitutionIdForUpdate(versionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Paper version not found"));
        version.submitForApproval();
        audit.record(actorId, "SUBMIT_PAPER_VERSION", "EXAMINATION_PAPER_VERSION", versionId.toString(),
            "Paper version submitted for approval");
        return toPaperVersionResponse(version);
    }

    @Transactional
    public Check5ExaminationOpsDtos.PaperVersionResponse approvePaperVersion(UUID versionId, String sha256Hash) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ExaminationPaperVersion version = paperVersions.findByIdAndInstitutionIdForUpdate(versionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Paper version not found"));
        version.approve(actorId, sha256Hash);
        audit.record(actorId, "APPROVE_PAPER_VERSION", "EXAMINATION_PAPER_VERSION", versionId.toString(),
            "Paper version approved");
        return toPaperVersionResponse(version);
    }

    @Transactional
    public Check5ExaminationOpsDtos.PaperVersionResponse rejectPaperVersion(UUID versionId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ExaminationPaperVersion version = paperVersions.findByIdAndInstitutionIdForUpdate(versionId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Paper version not found"));
        version.reject();
        audit.record(actorId, "REJECT_PAPER_VERSION", "EXAMINATION_PAPER_VERSION", versionId.toString(),
            "Paper version rejected");
        return toPaperVersionResponse(version);
    }

    // Examination Moderations
    @Transactional
    public Check5ExaminationOpsDtos.ModerationResponse createModeration(Check5ExaminationOpsDtos.ModerationCreate request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ExaminationModeration entity = new ExaminationModeration(request.examinationPaperId(),
            request.moderatorId(), request.moderationType(), request.observations());
        entity.assignInstitutionId(institutionId);
        moderations.save(entity);
        audit.record(actorId, "CREATE_MODERATION", "EXAMINATION_MODERATION", entity.getId().toString(),
            "Moderation created for paper " + request.examinationPaperId());
        return toModerationResponse(entity);
    }

    @Transactional(readOnly = true)
    public List<Check5ExaminationOpsDtos.ModerationResponse> listModerations(UUID examinationPaperId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return moderations.findAllByInstitutionIdAndExaminationPaperIdOrderByCreatedAtDesc(institutionId, examinationPaperId)
            .stream().map(this::toModerationResponse).toList();
    }

    @Transactional
    public Check5ExaminationOpsDtos.ModerationResponse decideModeration(UUID moderationId,
            Check5ExaminationOpsDtos.ModerationDecision decision) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        ExaminationModeration moderation = moderations.findByIdAndInstitutionIdForUpdate(moderationId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Moderation not found"));
        moderation.decide(actorId, decision.status(), decision.corrections());
        audit.record(actorId, "DECIDE_MODERATION", "EXAMINATION_MODERATION", moderationId.toString(),
            "Moderation decided: " + decision.status());
        return toModerationResponse(moderation);
    }

    // Invigilation Assignments
    @Transactional
    public Check5ExaminationOpsDtos.InvigilationAssignmentResponse createAssignment(Check5ExaminationOpsDtos.InvigilationAssignmentCreate request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InvigilationAssignment entity = new InvigilationAssignment(request.examinationScheduleId(),
            request.examinationSessionId(), request.staffAccountId(), request.venueId(),
            request.role(), actorId);
        entity.assignInstitutionId(institutionId);
        assignments.save(entity);
        audit.record(actorId, "CREATE_INVIGILATION_ASSIGNMENT", "INVIGILATION_ASSIGNMENT", entity.getId().toString(),
            "Invigilation assignment created for session " + request.examinationSessionId());
        return toAssignmentResponse(entity);
    }

    @Transactional(readOnly = true)
    public List<Check5ExaminationOpsDtos.InvigilationAssignmentResponse> listAssignments(UUID examinationSessionId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return assignments.findAllByInstitutionIdAndExaminationSessionId(institutionId, examinationSessionId)
            .stream().map(this::toAssignmentResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<Check5ExaminationOpsDtos.InvigilationAssignmentResponse> listAssignmentsBySchedule(UUID examinationScheduleId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return assignments.findAllByInstitutionIdAndExaminationScheduleId(institutionId, examinationScheduleId)
            .stream().map(this::toAssignmentResponse).toList();
    }

    // Invigilation Reports
    @Transactional
    public Check5ExaminationOpsDtos.InvigilationReportResponse createReport(UUID assignmentId,
            Check5ExaminationOpsDtos.InvigilationReportCreate request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        assignments.findByIdAndInstitutionId(assignmentId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Invigilation assignment not found"));
        InvigilationReport entity = new InvigilationReport(assignmentId, request.incidents(),
            request.attendanceCount(), request.report(), actorId);
        entity.assignInstitutionId(institutionId);
        reports.save(entity);
        audit.record(actorId, "CREATE_INVIGILATION_REPORT", "INVIGILATION_REPORT", entity.getId().toString(),
            "Invigilation report created for assignment " + assignmentId);
        return toReportResponse(entity);
    }

    @Transactional(readOnly = true)
    public List<Check5ExaminationOpsDtos.InvigilationReportResponse> listReports(UUID assignmentId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return reports.findAllByInstitutionIdAndAssignmentId(institutionId, assignmentId)
            .stream().map(this::toReportResponse).toList();
    }

    @Transactional
    public Check5ExaminationOpsDtos.InvigilationReportResponse submitReport(UUID reportId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InvigilationReport report = reports.findByIdAndInstitutionIdForUpdate(reportId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Invigilation report not found"));
        report.submit(actorId);
        audit.record(actorId, "SUBMIT_INVIGILATION_REPORT", "INVIGILATION_REPORT", reportId.toString(),
            "Invigilation report submitted");
        return toReportResponse(report);
    }

    @Transactional
    public Check5ExaminationOpsDtos.InvigilationReportResponse reviewReport(UUID reportId,
            Check5ExaminationOpsDtos.InvigilationReportReview decision) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InvigilationReport report = reports.findByIdAndInstitutionIdForUpdate(reportId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Invigilation report not found"));
        report.review(actorId, decision.status());
        audit.record(actorId, "REVIEW_INVIGILATION_REPORT", "INVIGILATION_REPORT", reportId.toString(),
            "Invigilation report reviewed: " + decision.status());
        return toReportResponse(report);
    }

    // Invigilation Claims
    @Transactional
    public Check5ExaminationOpsDtos.InvigilationClaimResponse createClaim(Check5ExaminationOpsDtos.InvigilationClaimCreate request) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InvigilationAssignment assignment = assignments.findByIdAndInstitutionId(request.invigilationAssignmentId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Invigilation assignment not found"));
        String reference;
        do {
            reference = "INV-CLM-" + java.time.LocalDate.now().getYear() + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        } while (claims.existsByInstitutionIdAndClaimReference(institutionId, reference));
        String currency = request.currency() == null || request.currency().isBlank()
            ? "UGX" : request.currency().trim().toUpperCase(java.util.Locale.ROOT);
        InvigilationClaim claim = new InvigilationClaim(reference, assignment.getId(),
            request.staffAccountId() != null ? request.staffAccountId() : assignment.getStaffAccountId(),
            request.sessionsClaimed(), request.amount(), currency,
            request.notes() != null && !request.notes().isBlank() ? request.notes().trim() : null, actorId);
        claim.assignInstitutionId(institutionId);
        claim = claims.save(claim);
        audit.record(actorId, "CREATE_INVIGILATION_CLAIM", "INVIGILATION_CLAIM", claim.getId().toString(),
            "Invigilation claim " + reference + " submitted for assignment " + assignment.getId());
        return toClaimResponse(claim);
    }

    @Transactional(readOnly = true)
    public List<Check5ExaminationOpsDtos.InvigilationClaimResponse> listClaims(UUID assignmentId, String status) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<InvigilationClaim> rows;
        if (assignmentId != null) {
            rows = claims.findAllByInstitutionIdAndInvigilationAssignmentIdOrderByCreatedAtDesc(institutionId, assignmentId);
        } else if (status != null && !status.isBlank()) {
            rows = claims.findAllByInstitutionIdAndStatusOrderByCreatedAtDesc(institutionId, status.trim().toUpperCase(java.util.Locale.ROOT));
        } else {
            rows = claims.findAllByInstitutionIdOrderByCreatedAtDesc(institutionId);
        }
        return rows.stream().map(this::toClaimResponse).toList();
    }

    @Transactional
    public Check5ExaminationOpsDtos.InvigilationClaimResponse decideClaim(UUID claimId,
            Check5ExaminationOpsDtos.InvigilationClaimDecision decision) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InvigilationClaim claim = claims.findByIdAndInstitutionId(claimId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Invigilation claim not found"));
        claim.decide(actorId, Boolean.TRUE.equals(decision.approved()),
            decision.decisionNote() != null && !decision.decisionNote().isBlank() ? decision.decisionNote().trim() : null);
        audit.record(actorId, "DECIDE_INVIGILATION_CLAIM", "INVIGILATION_CLAIM", claimId.toString(),
            "Claim " + claim.getClaimReference() + " " + claim.getStatus());
        return toClaimResponse(claim);
    }

    @Transactional
    public Check5ExaminationOpsDtos.InvigilationClaimResponse payClaim(UUID claimId,
            Check5ExaminationOpsDtos.InvigilationClaimPayment payment) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId();
        InvigilationClaim claim = claims.findByIdAndInstitutionId(claimId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Invigilation claim not found"));
        claim.markPaid(payment.paymentReference().trim());
        audit.record(actorId, "PAY_INVIGILATION_CLAIM", "INVIGILATION_CLAIM", claimId.toString(),
            "Claim " + claim.getClaimReference() + " paid ref=" + claim.getPaymentReference());
        return toClaimResponse(claim);
    }

    private Check5ExaminationOpsDtos.PaperVersionResponse toPaperVersionResponse(ExaminationPaperVersion v) {
        return new Check5ExaminationOpsDtos.PaperVersionResponse(v.getId(), v.getExaminationPaperId(),
            v.getVersionNumber(), v.getFileReference(), v.getStorageKey(), v.getSha256Hash(),
            v.getStatus(), v.getPreparedBy(), v.getApprovedBy(), v.getCreatedAt());
    }

    private Check5ExaminationOpsDtos.ModerationResponse toModerationResponse(ExaminationModeration m) {
        return new Check5ExaminationOpsDtos.ModerationResponse(m.getId(), m.getExaminationPaperId(),
            m.getModeratorId(), m.getModerationType(), m.getObservations(), m.getCorrections(),
            m.getStatus(), m.getDecidedBy(), m.getDecidedAt(), m.getCreatedAt());
    }

    private Check5ExaminationOpsDtos.InvigilationAssignmentResponse toAssignmentResponse(InvigilationAssignment a) {
        return new Check5ExaminationOpsDtos.InvigilationAssignmentResponse(a.getId(), a.getExaminationScheduleId(),
            a.getExaminationSessionId(), a.getStaffAccountId(), a.getVenueId(), a.getRole(),
            a.getAssignedBy(), a.getCreatedAt());
    }

    private Check5ExaminationOpsDtos.InvigilationReportResponse toReportResponse(InvigilationReport r) {
        return new Check5ExaminationOpsDtos.InvigilationReportResponse(r.getId(), r.getAssignmentId(),
            r.getIncidents(), r.getAttendanceCount(), r.getReport(), r.getSubmittedBy(),
            r.getStatus(), r.getSubmittedAt(), r.getCreatedAt());
    }

    private Check5ExaminationOpsDtos.InvigilationClaimResponse toClaimResponse(InvigilationClaim c) {
        return new Check5ExaminationOpsDtos.InvigilationClaimResponse(c.getId(), c.getClaimReference(),
            c.getInvigilationAssignmentId(), c.getStaffAccountId(), c.getSessionsClaimed(), c.getAmount(),
            c.getCurrency(), c.getStatus(), c.getNotes(), c.getSubmittedBy(), c.getSubmittedAt(),
            c.getDecidedBy(), c.getDecidedAt(), c.getDecisionNote(), c.getPaymentReference(), c.getPaidAt(), c.getCreatedAt());
    }

    private UUID actorId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            if (!TenantContext.requireInstitutionId().equals(user.getInstitutionId())) {
                throw new IllegalStateException("Authenticated user does not belong to the current institution");
            }
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated examination officer is required");
    }
}
