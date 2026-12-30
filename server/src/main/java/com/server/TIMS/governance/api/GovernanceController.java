package com.server.TIMS.governance.api;

import com.server.TIMS.governance.application.ApprovalAttachmentService;
import com.server.TIMS.governance.application.ApprovalEngineService;
import com.server.TIMS.governance.application.GovernanceService;
import com.server.TIMS.governance.application.OrganisationalScopeService;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/governance")
public class GovernanceController {
    private final OrganisationalScopeService scopeService;
    private final GovernanceService governanceService;
    private final ApprovalEngineService approvalEngine;
    private final ApprovalAttachmentService approvalAttachments;

    public GovernanceController(
            OrganisationalScopeService scopeService,
            GovernanceService governanceService,
            ApprovalEngineService approvalEngine,
            ApprovalAttachmentService approvalAttachments) {
        this.scopeService = scopeService;
        this.governanceService = governanceService;
        this.approvalEngine = approvalEngine;
        this.approvalAttachments = approvalAttachments;
    }

    @GetMapping("/scope")
    @PreAuthorize("isAuthenticated()")
    public GovernanceDtos.ScopeSummaryResponse scope() {
        return scopeService.currentScope();
    }

    @GetMapping("/dean-dashboard")
    @PreAuthorize("hasAnyAuthority('dean:dashboard', 'governance:read', 'administration:manage')")
    public GovernanceDtos.DeanDashboardResponse deanDashboard(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) UUID academicPeriodId,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) UUID programmeId,
            @RequestParam(required = false) Integer academicLevel) {
        return governanceService.deanDashboard(unitId, academicPeriodId, departmentId, programmeId, academicLevel);
    }

    @GetMapping("/hod-dashboard")
    @PreAuthorize("hasAnyAuthority('hod:dashboard', 'governance:read', 'administration:manage')")
    public GovernanceDtos.HodDashboardResponse hodDashboard(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) UUID academicPeriodId,
            @RequestParam(required = false) UUID programmeId,
            @RequestParam(required = false) Integer academicLevel) {
        return governanceService.hodDashboard(unitId, academicPeriodId, programmeId, academicLevel);
    }

    @GetMapping("/dean-students-dashboard")
    @PreAuthorize("hasAnyAuthority('dean:dashboard', 'governance:read', 'welfare:read', 'administration:manage')")
    public GovernanceDtos.DeanOfStudentsDashboardResponse deanOfStudentsDashboard(
            @RequestParam(required = false) UUID campusId) {
        return governanceService.deanOfStudentsDashboard(campusId);
    }

    @GetMapping("/reporting-lines")
    @PreAuthorize("hasAnyAuthority('governance:read', 'delegation:manage', 'administration:manage')")
    public List<GovernanceDtos.ReportingRelationshipResponse> reportingLines() {
        return governanceService.listReportingRelationships();
    }

    @PostMapping("/reporting-lines")
    @PreAuthorize("hasAnyAuthority('delegation:manage', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.ReportingRelationshipResponse> createReportingLine(
            @Valid @RequestBody GovernanceDtos.ReportingRelationshipRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(governanceService.createReportingRelationship(request));
    }

    @GetMapping("/delegations")
    @PreAuthorize("hasAnyAuthority('governance:read', 'delegation:manage', 'administration:manage')")
    public List<GovernanceDtos.AuthorityDelegationResponse> delegations() {
        return governanceService.listDelegations();
    }

    @PostMapping("/delegations")
    @PreAuthorize("hasAnyAuthority('delegation:manage', 'governance:approve', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.AuthorityDelegationResponse> createDelegation(
            @Valid @RequestBody GovernanceDtos.AuthorityDelegationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(governanceService.createDelegation(request));
    }

    @PostMapping("/delegations/{id}/revoke")
    @PreAuthorize("hasAnyAuthority('delegation:manage', 'governance:approve', 'administration:manage')")
    public GovernanceDtos.AuthorityDelegationResponse revokeDelegation(@PathVariable UUID id) {
        return governanceService.revokeDelegation(id);
    }

    @GetMapping("/approvals/workflows")
    @PreAuthorize("hasAnyAuthority('governance:read', 'approval:configure', 'approval:act', 'administration:manage')")
    public List<GovernanceDtos.ApprovalWorkflowResponse> workflows() {
        return approvalEngine.listWorkflows();
    }

    @PostMapping("/approvals/workflows")
    @PreAuthorize("hasAnyAuthority('approval:configure', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.ApprovalWorkflowResponse> createWorkflow(
            @Valid @RequestBody GovernanceDtos.ApprovalWorkflowRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(approvalEngine.createWorkflow(request));
    }

    @PutMapping("/approvals/workflows/{id}")
    @PreAuthorize("hasAnyAuthority('approval:configure', 'administration:manage')")
    public GovernanceDtos.ApprovalWorkflowResponse reviseWorkflow(
            @PathVariable UUID id, @Valid @RequestBody GovernanceDtos.ApprovalWorkflowRevisionRequest request) {
        return approvalEngine.reviseWorkflow(id, request);
    }

    @GetMapping("/approvals/instances")
    @PreAuthorize("hasAnyAuthority('governance:read', 'governance:write', 'governance:approve', 'approval:act', 'administration:manage')")
    public List<GovernanceDtos.ApprovalInstanceResponse> approvalInstances(
            @RequestParam(required = false) String status) {
        return approvalEngine.listInstances(status);
    }

    @PostMapping("/approvals/instances")
    @PreAuthorize("hasAnyAuthority('governance:write', 'governance:approve', 'approval:act', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.ApprovalInstanceResponse> submitApproval(
            @Valid @RequestBody GovernanceDtos.ApprovalSubmitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(approvalEngine.submit(request));
    }

    @PostMapping("/approvals/instances/{id}/decision")
    @PreAuthorize("hasAnyAuthority('approval:act', 'governance:approve', 'administration:manage')")
    public GovernanceDtos.ApprovalInstanceResponse decideApproval(
            @PathVariable UUID id,
            @Valid @RequestBody GovernanceDtos.ApprovalDecisionRequest request) {
        return approvalEngine.act(id, request);
    }

    @GetMapping("/approvals/instances/{id}/attachments")
    @PreAuthorize("hasAnyAuthority('governance:read', 'governance:write', 'governance:approve', 'approval:act', 'administration:manage')")
    public List<GovernanceDtos.ApprovalAttachmentResponse> approvalAttachments(@PathVariable UUID id) {
        return approvalAttachments.list(id);
    }

    @PostMapping(value = "/approvals/instances/{id}/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyAuthority('governance:write', 'governance:approve', 'approval:act', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.ApprovalAttachmentResponse> uploadApprovalAttachment(
            @PathVariable UUID id,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(approvalAttachments.upload(id, file));
    }

    @GetMapping("/approvals/instances/{id}/attachments/{attachmentId}/file")
    @PreAuthorize("hasAnyAuthority('governance:read', 'governance:write', 'governance:approve', 'approval:act', 'administration:manage')")
    public ResponseEntity<ByteArrayResource> downloadApprovalAttachment(
            @PathVariable UUID id, @PathVariable UUID attachmentId) {
        ApprovalAttachmentService.DownloadableAttachment file = approvalAttachments.download(id, attachmentId);
        return ResponseEntity.ok()
            .cacheControl(org.springframework.http.CacheControl.noStore())
            .contentType(MediaType.parseMediaType(file.contentType()))
            .contentLength(file.content().length)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(file.fileName()).build().toString())
            .body(new ByteArrayResource(file.content()));
    }

    @GetMapping("/course-coverage")
    @PreAuthorize("hasAnyAuthority('governance:read', 'teaching:read', 'administration:manage')")
    public List<GovernanceDtos.CourseCoverageResponse> courseCoverage(@RequestParam(required = false) UUID unitId) {
        return governanceService.listCoverage(unitId);
    }

    @PostMapping("/course-coverage")
    @PreAuthorize("hasAnyAuthority('governance:write', 'teaching:write', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.CourseCoverageResponse> createCoverage(
            @Valid @RequestBody GovernanceDtos.CourseCoverageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createCoverage(request));
    }

    @PatchMapping("/course-coverage/{id}")
    @PreAuthorize("hasAnyAuthority('governance:write', 'teaching:write', 'administration:manage')")
    public GovernanceDtos.CourseCoverageResponse updateCoverage(
            @PathVariable UUID id,
            @Valid @RequestBody GovernanceDtos.CourseCoverageUpdateRequest request) {
        return governanceService.updateCoverage(id, request);
    }

    @GetMapping("/meetings")
    @PreAuthorize("hasAnyAuthority('governance:read', 'administration:manage')")
    public List<GovernanceDtos.GovernanceMeetingResponse> meetings(@RequestParam(required = false) UUID unitId) {
        return governanceService.listMeetings(unitId);
    }

    @PostMapping("/meetings")
    @PreAuthorize("hasAnyAuthority('governance:write', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.GovernanceMeetingResponse> createMeeting(
            @Valid @RequestBody GovernanceDtos.GovernanceMeetingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createMeeting(request));
    }

    @PatchMapping("/meetings/{id}/minutes")
    @PreAuthorize("hasAnyAuthority('governance:write', 'administration:manage')")
    public GovernanceDtos.GovernanceMeetingResponse recordMinutes(
            @PathVariable UUID id,
            @Valid @RequestBody GovernanceDtos.GovernanceMeetingMinutesRequest request) {
        return governanceService.recordMinutes(id, request);
    }

    @PostMapping("/meetings/{id}/resolutions")
    @PreAuthorize("hasAnyAuthority('governance:write', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.GovernanceResolutionResponse> addResolution(
            @PathVariable UUID id,
            @Valid @RequestBody GovernanceDtos.GovernanceResolutionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.addResolution(id, request));
    }

    @PatchMapping("/resolutions/{id}/status")
    @PreAuthorize("hasAnyAuthority('governance:write', 'administration:manage')")
    public GovernanceDtos.GovernanceResolutionResponse updateResolutionStatus(
            @PathVariable UUID id, @RequestParam String status) {
        return governanceService.updateResolutionStatus(id, status);
    }

    @GetMapping("/work-plans")
    @PreAuthorize("hasAnyAuthority('governance:read', 'administration:manage')")
    public List<GovernanceDtos.AcademicWorkPlanResponse> workPlans() {
        return governanceService.listWorkPlans();
    }

    @PostMapping("/work-plans")
    @PreAuthorize("hasAnyAuthority('governance:write', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.AcademicWorkPlanResponse> createWorkPlan(
            @Valid @RequestBody GovernanceDtos.AcademicWorkPlanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createWorkPlan(request));
    }

    @GetMapping("/accreditations")
    @PreAuthorize("hasAnyAuthority('governance:read', 'quality:read', 'administration:manage')")
    public List<GovernanceDtos.ProgrammeAccreditationResponse> accreditations() {
        return governanceService.listAccreditations();
    }

    @PostMapping("/accreditations")
    @PreAuthorize("hasAnyAuthority('governance:write', 'quality:manage', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.ProgrammeAccreditationResponse> createAccreditation(
            @Valid @RequestBody GovernanceDtos.ProgrammeAccreditationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createAccreditation(request));
    }

    @GetMapping("/staff-development")
    @PreAuthorize("hasAnyAuthority('governance:read', 'staff:read', 'administration:manage')")
    public List<GovernanceDtos.StaffDevelopmentResponse> staffDevelopment() {
        return governanceService.listStaffDevelopment();
    }

    @PostMapping("/staff-development")
    @PreAuthorize("hasAnyAuthority('governance:write', 'staff:write', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.StaffDevelopmentResponse> createStaffDevelopment(
            @Valid @RequestBody GovernanceDtos.StaffDevelopmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createStaffDevelopment(request));
    }

    @GetMapping("/resource-requests")
    @PreAuthorize("hasAnyAuthority('governance:read', 'administration:manage')")
    public List<GovernanceDtos.UnitResourceRequestResponse> resourceRequests() {
        return governanceService.listResourceRequests();
    }

    @PostMapping("/resource-requests")
    @PreAuthorize("hasAnyAuthority('governance:write', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.UnitResourceRequestResponse> createResourceRequest(
            @Valid @RequestBody GovernanceDtos.UnitResourceRequestBody request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createResourceRequest(request));
    }

    @PatchMapping("/resource-requests/{id}/status")
    @PreAuthorize("hasAnyAuthority('governance:approve', 'administration:manage')")
    public GovernanceDtos.UnitResourceRequestResponse transitionResourceRequest(
            @PathVariable UUID id, @RequestParam String status) {
        return governanceService.transitionResourceRequest(id, status);
    }

    @GetMapping("/risks")
    @PreAuthorize("hasAnyAuthority('governance:read', 'administration:manage')")
    public List<GovernanceDtos.AcademicRiskResponse> risks() {
        return governanceService.listRisks();
    }

    @PostMapping("/risks")
    @PreAuthorize("hasAnyAuthority('governance:write', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.AcademicRiskResponse> createRisk(
            @Valid @RequestBody GovernanceDtos.AcademicRiskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createRisk(request));
    }

    @PostMapping("/course-coverage/notify-delayed")
    @PreAuthorize("hasAnyAuthority('governance:write', 'governance:approve', 'administration:manage')")
    public GovernanceDtos.DelayedCoverageNotificationResult notifyDelayedCoverage() {
        return governanceService.notifyDelayedCoverage();
    }

    @GetMapping("/partnerships")
    @PreAuthorize("hasAnyAuthority('governance:read', 'administration:manage')")
    public List<GovernanceDtos.AcademicPartnershipResponse> partnerships() {
        return governanceService.listPartnerships();
    }

    @PostMapping("/partnerships")
    @PreAuthorize("hasAnyAuthority('governance:write', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.AcademicPartnershipResponse> createPartnership(
            @Valid @RequestBody GovernanceDtos.AcademicPartnershipRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createPartnership(request));
    }

    @GetMapping("/publications")
    @PreAuthorize("hasAnyAuthority('governance:read', 'internship:read', 'administration:manage')")
    public List<GovernanceDtos.ResearchPublicationResponse> publications() {
        return governanceService.listPublications();
    }

    @PostMapping("/publications")
    @PreAuthorize("hasAnyAuthority('governance:write', 'internship:manage', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.ResearchPublicationResponse> createPublication(
            @Valid @RequestBody GovernanceDtos.ResearchPublicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createPublication(request));
    }

    @GetMapping("/research-funding")
    @PreAuthorize("hasAnyAuthority('governance:read', 'internship:read', 'administration:manage')")
    public List<GovernanceDtos.ResearchFundingResponse> researchFunding() {
        return governanceService.listResearchFunding();
    }

    @PostMapping("/research-funding")
    @PreAuthorize("hasAnyAuthority('governance:write', 'internship:manage', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.ResearchFundingResponse> createResearchFunding(
            @Valid @RequestBody GovernanceDtos.ResearchFundingRequestBody request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createResearchFunding(request));
    }

    @GetMapping("/advising-cases")
    @PreAuthorize("hasAnyAuthority('governance:read', 'student:read', 'administration:manage')")
    public List<GovernanceDtos.AcademicAdvisingResponse> advisingCases() {
        return governanceService.listAdvisingCases();
    }

    @PostMapping("/advising-cases")
    @PreAuthorize("hasAnyAuthority('governance:write', 'student:write', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.AcademicAdvisingResponse> createAdvisingCase(
            @Valid @RequestBody GovernanceDtos.AcademicAdvisingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createAdvisingCase(request));
    }

    @PatchMapping("/advising-cases/{id}/status")
    @PreAuthorize("hasAnyAuthority('governance:write', 'governance:approve', 'administration:manage')")
    public GovernanceDtos.AcademicAdvisingResponse updateAdvisingCaseStatus(
            @PathVariable UUID id,
            @RequestParam String status,
            @RequestParam(required = false) String recommendation) {
        return governanceService.updateAdvisingCaseStatus(id, status, recommendation);
    }

    @GetMapping("/project-defences")
    @PreAuthorize("hasAnyAuthority('governance:read', 'internship:read', 'administration:manage')")
    public List<GovernanceDtos.ProjectDefenceResponse> projectDefences() {
        return governanceService.listProjectDefences();
    }

    @PostMapping("/project-defences")
    @PreAuthorize("hasAnyAuthority('governance:write', 'internship:manage', 'administration:manage')")
    public ResponseEntity<GovernanceDtos.ProjectDefenceResponse> createProjectDefence(
            @Valid @RequestBody GovernanceDtos.ProjectDefenceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(governanceService.createProjectDefence(request));
    }
}
