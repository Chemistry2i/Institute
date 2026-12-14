package com.server.TIMS.governance.api;

import com.server.TIMS.governance.application.Check5GovernanceService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/governance/check5")
public class Check5GovernanceController {
    private final Check5GovernanceService service;

    public Check5GovernanceController(Check5GovernanceService service) { this.service = service; }

    @GetMapping("/meeting-agendas") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.MeetingAgendaResponse> agendas(@RequestParam(required = false) UUID meetingId) { return service.agendas(meetingId); }
    @PostMapping("/meeting-agendas") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.MeetingAgendaResponse createAgenda(@Valid @RequestBody Check5GovernanceDtos.MeetingAgendaRequest r) { return service.createAgenda(r); }

    @GetMapping("/meeting-attendees") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.MeetingAttendeeResponse> attendees(@RequestParam(required = false) UUID meetingId) { return service.attendees(meetingId); }
    @PostMapping("/meeting-attendees") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.MeetingAttendeeResponse createAttendee(@Valid @RequestBody Check5GovernanceDtos.MeetingAttendeeRequest r) { return service.createAttendee(r); }

    @GetMapping("/meeting-minutes") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.MeetingMinuteResponse> minutes(@RequestParam(required = false) UUID meetingId) { return service.minutes(meetingId); }
    @PostMapping("/meeting-minutes") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.MeetingMinuteResponse createMinute(@Valid @RequestBody Check5GovernanceDtos.MeetingMinuteRequest r) { return service.createMinute(r); }

    @GetMapping("/meeting-action-items") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.MeetingActionItemResponse> actionItems(@RequestParam(required = false) UUID meetingId) { return service.actionItems(meetingId); }
    @PostMapping("/meeting-action-items") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.MeetingActionItemResponse createActionItem(@Valid @RequestBody Check5GovernanceDtos.MeetingActionItemRequest r) { return service.createActionItem(r); }
    @PostMapping("/meeting-action-items/{id}/status") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.MeetingActionItemResponse updateActionItem(@PathVariable UUID id, @Valid @RequestBody Check5GovernanceDtos.StatusUpdateRequest r) { return service.updateActionItemStatus(id, r.status()); }

    @GetMapping("/policy-versions") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.PolicyVersionResponse> policyVersions(@RequestParam(required = false) UUID policyId) { return service.policyVersions(policyId); }
    @PostMapping("/policy-versions") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.PolicyVersionResponse createPolicyVersion(@Valid @RequestBody Check5GovernanceDtos.PolicyVersionRequest r) { return service.createPolicyVersion(r); }

    @GetMapping("/risk-mitigations") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.RiskMitigationResponse> mitigations(@RequestParam(required = false) UUID riskRegisterId) { return service.mitigations(riskRegisterId); }
    @PostMapping("/risk-mitigations") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.RiskMitigationResponse createMitigation(@Valid @RequestBody Check5GovernanceDtos.RiskMitigationRequest r) { return service.createMitigation(r); }
    @PostMapping("/risk-mitigations/{id}/status") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.RiskMitigationResponse updateMitigation(@PathVariable UUID id, @Valid @RequestBody Check5GovernanceDtos.StatusUpdateRequest r) { return service.updateMitigationStatus(id, r.status()); }

    @GetMapping("/compliance-reviews") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.ComplianceReviewResponse> complianceReviews() { return service.complianceReviews(); }
    @PostMapping("/compliance-reviews") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.ComplianceReviewResponse createCompliance(@Valid @RequestBody Check5GovernanceDtos.ComplianceReviewRequest r) { return service.createComplianceReview(r); }
    @PostMapping("/compliance-reviews/{id}/status") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.ComplianceReviewResponse updateCompliance(@PathVariable UUID id, @Valid @RequestBody Check5GovernanceDtos.StatusUpdateRequest r) { return service.updateComplianceStatus(id, r.status()); }

    @GetMapping("/audit-findings") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.AuditFindingResponse> auditFindings() { return service.auditFindings(); }
    @PostMapping("/audit-findings") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.AuditFindingResponse createFinding(@Valid @RequestBody Check5GovernanceDtos.AuditFindingRequest r) { return service.createAuditFinding(r); }
    @PostMapping("/audit-findings/{id}/status") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.AuditFindingResponse updateFinding(@PathVariable UUID id, @Valid @RequestBody Check5GovernanceDtos.StatusUpdateRequest r) { return service.updateFindingStatus(id, r.status()); }

    @GetMapping("/integration-logs") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.IntegrationLogResponse> integrationLogs() { return service.integrationLogs(); }
    @PostMapping("/integration-logs") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.IntegrationLogResponse createLog(@Valid @RequestBody Check5GovernanceDtos.IntegrationLogRequest r) { return service.createIntegrationLog(r); }

    @GetMapping("/research-ethics") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.ResearchEthicsResponse> ethics(@RequestParam(required = false) UUID projectId) { return service.ethicsApprovals(projectId); }
    @PostMapping("/research-ethics") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.ResearchEthicsResponse createEthics(@Valid @RequestBody Check5GovernanceDtos.ResearchEthicsRequest r) { return service.createEthicsApproval(r); }

    @GetMapping("/research-expenditures") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.ResearchExpenditureResponse> expenditures(@RequestParam(required = false) UUID projectId) { return service.expenditures(projectId); }
    @PostMapping("/research-expenditures") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.ResearchExpenditureResponse createExpenditure(@Valid @RequestBody Check5GovernanceDtos.ResearchExpenditureRequest r) { return service.createExpenditure(r); }
    @PostMapping("/research-expenditures/{id}/status") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.ResearchExpenditureResponse updateExpenditure(@PathVariable UUID id, @Valid @RequestBody Check5GovernanceDtos.StatusUpdateRequest r) { return service.updateExpenditureStatus(id, r.status()); }

    @GetMapping("/research-progress-reports") @PreAuthorize("isAuthenticated()")
    public List<Check5GovernanceDtos.ResearchProgressReportResponse> progressReports(@RequestParam(required = false) UUID projectId) { return service.progressReports(projectId); }
    @PostMapping("/research-progress-reports") @PreAuthorize("isAuthenticated()")
    public Check5GovernanceDtos.ResearchProgressReportResponse createProgress(@Valid @RequestBody Check5GovernanceDtos.ResearchProgressReportRequest r) { return service.createProgressReport(r); }
}
