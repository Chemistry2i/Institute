package com.server.TIMS.examinations.api;

import com.server.TIMS.examinations.application.Check5ExaminationOpsService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/examinations/ops")
public class Check5ExaminationOpsController {
    private final Check5ExaminationOpsService service;

    public Check5ExaminationOpsController(Check5ExaminationOpsService service) {
        this.service = service;
    }

    // Paper Versions
    @PostMapping("/paper-versions")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.PaperVersionResponse createPaperVersion(
            @Valid @RequestBody Check5ExaminationOpsDtos.PaperVersionCreate request) {
        return service.createPaperVersion(request);
    }

    @GetMapping("/paper-versions")
    @PreAuthorize("hasAuthority('examinations:read')")
    public List<Check5ExaminationOpsDtos.PaperVersionResponse> listPaperVersions(
            @RequestParam UUID examinationPaperId) {
        return service.listPaperVersions(examinationPaperId);
    }

    @PostMapping("/paper-versions/{versionId}/submit")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.PaperVersionResponse submitPaperVersion(@PathVariable UUID versionId) {
        return service.submitPaperVersionForApproval(versionId);
    }

    @PostMapping("/paper-versions/{versionId}/approve")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.PaperVersionResponse approvePaperVersion(@PathVariable UUID versionId,
            @RequestParam(required = false) String sha256Hash) {
        return service.approvePaperVersion(versionId, sha256Hash);
    }

    @PostMapping("/paper-versions/{versionId}/reject")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.PaperVersionResponse rejectPaperVersion(@PathVariable UUID versionId) {
        return service.rejectPaperVersion(versionId);
    }

    // Moderations
    @PostMapping("/moderations")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.ModerationResponse createModeration(
            @Valid @RequestBody Check5ExaminationOpsDtos.ModerationCreate request) {
        return service.createModeration(request);
    }

    @GetMapping("/moderations")
    @PreAuthorize("hasAuthority('examinations:read')")
    public List<Check5ExaminationOpsDtos.ModerationResponse> listModerations(
            @RequestParam UUID examinationPaperId) {
        return service.listModerations(examinationPaperId);
    }

    @PostMapping("/moderations/{moderationId}/decision")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.ModerationResponse decideModeration(@PathVariable UUID moderationId,
            @Valid @RequestBody Check5ExaminationOpsDtos.ModerationDecision decision) {
        return service.decideModeration(moderationId, decision);
    }

    // Invigilation Assignments
    @PostMapping("/invigilation/assignments")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.InvigilationAssignmentResponse createAssignment(
            @Valid @RequestBody Check5ExaminationOpsDtos.InvigilationAssignmentCreate request) {
        return service.createAssignment(request);
    }

    @GetMapping("/invigilation/assignments")
    @PreAuthorize("hasAuthority('examinations:read')")
    public List<Check5ExaminationOpsDtos.InvigilationAssignmentResponse> listAssignments(
            @RequestParam UUID examinationSessionId) {
        return service.listAssignments(examinationSessionId);
    }

    @GetMapping("/invigilation/assignments/by-schedule")
    @PreAuthorize("hasAuthority('examinations:read')")
    public List<Check5ExaminationOpsDtos.InvigilationAssignmentResponse> listAssignmentsBySchedule(
            @RequestParam UUID examinationScheduleId) {
        return service.listAssignmentsBySchedule(examinationScheduleId);
    }

    // Invigilation Reports
    @PostMapping("/invigilation/assignments/{assignmentId}/reports")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.InvigilationReportResponse createReport(@PathVariable UUID assignmentId,
            @Valid @RequestBody Check5ExaminationOpsDtos.InvigilationReportCreate request) {
        return service.createReport(assignmentId, request);
    }

    @GetMapping("/invigilation/assignments/{assignmentId}/reports")
    @PreAuthorize("hasAuthority('examinations:read')")
    public List<Check5ExaminationOpsDtos.InvigilationReportResponse> listReports(@PathVariable UUID assignmentId) {
        return service.listReports(assignmentId);
    }

    @PostMapping("/invigilation/reports/{reportId}/submit")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.InvigilationReportResponse submitReport(@PathVariable UUID reportId) {
        return service.submitReport(reportId);
    }

    @PostMapping("/invigilation/reports/{reportId}/review")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.InvigilationReportResponse reviewReport(@PathVariable UUID reportId,
            @Valid @RequestBody Check5ExaminationOpsDtos.InvigilationReportReview decision) {
        return service.reviewReport(reportId, decision);
    }

    // Invigilation Claims
    @PostMapping("/invigilation/claims")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.InvigilationClaimResponse createClaim(
            @Valid @RequestBody Check5ExaminationOpsDtos.InvigilationClaimCreate request) {
        return service.createClaim(request);
    }

    @GetMapping("/invigilation/claims")
    @PreAuthorize("hasAuthority('examinations:read')")
    public List<Check5ExaminationOpsDtos.InvigilationClaimResponse> listClaims(
            @RequestParam(required = false) UUID assignmentId,
            @RequestParam(required = false) String status) {
        return service.listClaims(assignmentId, status);
    }

    @PostMapping("/invigilation/claims/{claimId}/decision")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.InvigilationClaimResponse decideClaim(@PathVariable UUID claimId,
            @Valid @RequestBody Check5ExaminationOpsDtos.InvigilationClaimDecision decision) {
        return service.decideClaim(claimId, decision);
    }

    @PostMapping("/invigilation/claims/{claimId}/pay")
    @PreAuthorize("hasAuthority('examinations:write')")
    public Check5ExaminationOpsDtos.InvigilationClaimResponse payClaim(@PathVariable UUID claimId,
            @Valid @RequestBody Check5ExaminationOpsDtos.InvigilationClaimPayment payment) {
        return service.payClaim(claimId, payment);
    }
}
