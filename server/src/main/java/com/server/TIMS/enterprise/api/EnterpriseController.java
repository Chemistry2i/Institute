package com.server.TIMS.enterprise.api;

import com.server.TIMS.enterprise.application.EnterpriseService;
import com.server.TIMS.enterprise.application.RegulatoryExportGenerator;
import com.server.TIMS.reports.api.ReportDtos;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/enterprise")
public class EnterpriseController {
    private final EnterpriseService service;
    private final RegulatoryExportGenerator regulatoryExportGenerator;

    public EnterpriseController(EnterpriseService service, RegulatoryExportGenerator regulatoryExportGenerator) {
        this.service = service;
        this.regulatoryExportGenerator = regulatoryExportGenerator;
    }

    @GetMapping("/gl-accounts")
    @PreAuthorize("hasAuthority('finance:read')")
    public List<EnterpriseDtos.GlAccountResponse> glAccounts() { return service.glAccounts(); }

    @PostMapping("/gl-accounts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('finance:write')")
    public EnterpriseDtos.GlAccountResponse createGlAccount(@Valid @RequestBody EnterpriseDtos.GlAccountRequest request) {
        return service.createGlAccount(request);
    }

    @GetMapping("/fx-rates")
    @PreAuthorize("hasAuthority('finance:read')")
    public List<EnterpriseDtos.FxRateResponse> fxRates() { return service.fxRates(); }

    @PostMapping("/fx-rates")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('finance:write')")
    public EnterpriseDtos.FxRateResponse createFxRate(@Valid @RequestBody EnterpriseDtos.FxRateRequest request) {
        return service.createFxRate(request);
    }

    @GetMapping("/jobs")
    @PreAuthorize("hasAuthority('staff:read')")
    public List<EnterpriseDtos.JobPostingResponse> jobPostings() { return service.jobPostings(); }

    @PostMapping("/jobs")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('staff:write')")
    public EnterpriseDtos.JobPostingResponse createJobPosting(@Valid @RequestBody EnterpriseDtos.JobPostingRequest request) {
        return service.createJobPosting(request);
    }

    @GetMapping("/jobs/{postingId}/applicants")
    @PreAuthorize("hasAuthority('staff:read')")
    public List<EnterpriseDtos.JobApplicantResponse> applicants(@PathVariable UUID postingId) {
        return service.jobApplicants(postingId);
    }

    @PostMapping("/jobs/applicants")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('staff:write')")
    public EnterpriseDtos.JobApplicantResponse createApplicant(@Valid @RequestBody EnterpriseDtos.JobApplicantRequest request) {
        return service.createJobApplicant(request);
    }

    @PatchMapping("/jobs/applicants/{id}")
    @PreAuthorize("hasAuthority('staff:write')")
    public EnterpriseDtos.JobApplicantResponse updateApplicant(@PathVariable UUID id,
                                                               @Valid @RequestBody EnterpriseDtos.JobApplicantStatusRequest request) {
        return service.updateJobApplicant(id, request);
    }

    @PostMapping("/jobs/applicants/{id}/convert-to-staff")
    @PreAuthorize("hasAuthority('staff:write')")
    public EnterpriseDtos.HiredCandidateConversionResponse convertHiredCandidateToStaff(@PathVariable UUID id,
        @Valid @RequestBody EnterpriseDtos.HiredCandidateConversionRequest request) {
        return service.convertHiredCandidateToStaff(id, request);
    }

    @GetMapping("/lms/assignments")
    @PreAuthorize("hasAuthority('learning:read')")
    public List<EnterpriseDtos.LmsAssignmentResponse> lmsAssignments() { return service.lmsAssignments(); }

    @PostMapping("/lms/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('learning:write')")
    public EnterpriseDtos.LmsAssignmentResponse createLmsAssignment(@Valid @RequestBody EnterpriseDtos.LmsAssignmentRequest request) {
        return service.createLmsAssignment(request);
    }

    @PostMapping("/lms/submissions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('student:self:learning:write')")
    public EnterpriseDtos.LmsSubmissionResponse submitLms(@Valid @RequestBody EnterpriseDtos.LmsSubmissionRequest request) {
        return service.submitLms(request);
    }

    @PatchMapping("/lms/submissions/{id}/grade")
    @PreAuthorize("hasAuthority('learning:grade')")
    public EnterpriseDtos.LmsSubmissionResponse gradeLms(@PathVariable UUID id,
                                                         @Valid @RequestBody EnterpriseDtos.LmsGradeRequest request) {
        return service.gradeLmsSubmission(id, request);
    }

    @GetMapping("/convocations")
    @PreAuthorize("hasAuthority('graduation:read')")
    public List<EnterpriseDtos.ConvocationResponse> convocations() { return service.convocations(); }

    @PostMapping("/convocations")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('graduation:manage')")
    public EnterpriseDtos.ConvocationResponse createConvocation(@Valid @RequestBody EnterpriseDtos.ConvocationRequest request) {
        return service.createConvocation(request);
    }

    @GetMapping("/convocations/{eventId}/attendees")
    @PreAuthorize("hasAuthority('graduation:read')")
    public List<EnterpriseDtos.ConvocationAttendeeResponse> convocationAttendees(@PathVariable UUID eventId) {
        return service.convocationAttendees(eventId);
    }

    @PostMapping("/convocations/{eventId}/attendees")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('graduation:manage')")
    public EnterpriseDtos.ConvocationAttendeeResponse allocateConvocationAttendee(
        @PathVariable UUID eventId, @Valid @RequestBody EnterpriseDtos.ConvocationAttendeeRequest request) {
        return service.allocateConvocationAttendee(eventId, request);
    }

    @PutMapping("/convocations/attendees/{attendeeId}/gown")
    @PreAuthorize("hasAuthority('graduation:manage')")
    public EnterpriseDtos.ConvocationAttendeeResponse updateConvocationGown(@PathVariable UUID attendeeId,
        @Valid @RequestBody EnterpriseDtos.ConvocationGownRequest request) {
        return service.updateConvocationGown(attendeeId, request);
    }

    @PostMapping("/convocations/{eventId}/check-in")
    @PreAuthorize("hasAuthority('graduation:manage')")
    public EnterpriseDtos.ConvocationAttendeeResponse checkInConvocationAttendee(@PathVariable UUID eventId,
        @Valid @RequestBody EnterpriseDtos.ConvocationCheckInRequest request) {
        return service.checkInConvocationAttendee(eventId, request.ticketCode());
    }

    @GetMapping("/alumni")
    @PreAuthorize("hasAuthority('graduation:read')")
    public List<EnterpriseDtos.AlumniResponse> alumni() { return service.alumni(); }

    @PostMapping("/alumni")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyAuthority('graduation:manage', 'graduation:alumni:manage')")
    public EnterpriseDtos.AlumniResponse createAlumni(@Valid @RequestBody EnterpriseDtos.AlumniRequest request) {
        return service.createAlumni(request);
    }

    @GetMapping("/exam-scripts")
    @PreAuthorize("hasAuthority('examinations:read')")
    public List<EnterpriseDtos.ExamScriptResponse> examScripts() { return service.examScripts(); }

    @PostMapping("/exam-scripts")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('examinations:write')")
    public EnterpriseDtos.ExamScriptResponse issueExamScript(@Valid @RequestBody EnterpriseDtos.ExamScriptRequest request) {
        return service.issueExamScript(request);
    }

    @PatchMapping("/exam-scripts/{id}/mark")
    @PreAuthorize("hasAuthority('examinations:write')")
    public EnterpriseDtos.ExamScriptResponse markExamScript(@PathVariable UUID id,
                                                            @Valid @RequestBody EnterpriseDtos.ExamScriptMarkRequest request) {
        return service.markExamScript(id, request);
    }

    @GetMapping("/regulatory-exports")
    @PreAuthorize("hasAuthority('reports:read')")
    public List<EnterpriseDtos.RegulatoryExportResponse> regulatoryExports() { return service.regulatoryExports(); }

    @GetMapping("/regulatory-export-templates")
    @PreAuthorize("hasAuthority('reports:read')")
    public List<EnterpriseDtos.RegulatoryExportTemplateResponse> regulatoryExportTemplates() {
        return service.regulatoryExportTemplates();
    }

    @PostMapping("/regulatory-export-templates")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('reports:write')")
    public EnterpriseDtos.RegulatoryExportTemplateResponse createRegulatoryExportTemplate(
            @Valid @RequestBody EnterpriseDtos.RegulatoryExportTemplateRequest request) {
        return service.createRegulatoryExportTemplate(request);
    }

    @DeleteMapping("/regulatory-export-templates/{id}")
    @PreAuthorize("hasAuthority('reports:write')")
    public void deleteRegulatoryExportTemplate(@PathVariable UUID id) {
        service.deleteRegulatoryExportTemplate(id);
    }

    @PostMapping("/regulatory-exports")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('reports:write')")
    public EnterpriseDtos.RegulatoryExportResponse createRegulatoryExport(
            @Valid @RequestBody EnterpriseDtos.RegulatoryExportRequest request) {
        return service.createRegulatoryExport(request);
    }

    @GetMapping("/regulatory-exports/download")
    @PreAuthorize("hasAuthority('reports:read')")
    public ResponseEntity<byte[]> downloadRegulatoryExport(
        @RequestParam RegulatoryExportPack pack,
        @RequestParam(required = false) String academicYear,
        @RequestParam(required = false) UUID academicPeriodId,
        @RequestParam(required = false) UUID programmeId,
        @RequestParam(required = false) String currency,
        @RequestParam(required = false) String intake,
        @RequestParam(required = false) java.time.LocalDate from,
        @RequestParam(required = false) java.time.LocalDate to
    ) {
        ReportDtos.ReportFilter filters = new ReportDtos.ReportFilter(
            academicPeriodId, programmeId, currency, intake, from, to);
        RegulatoryExportGenerator.GeneratedExport export =
            regulatoryExportGenerator.generate(pack, filters, academicYear);
        String fileName = "tims-" + pack.name().toLowerCase(java.util.Locale.ROOT) + "-"
            + export.academicYear().replace('/', '-') + ".csv";
        return ResponseEntity.ok()
            .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
            .header("X-Export-Id", export.id().toString())
            .body(export.csv());
    }
}
