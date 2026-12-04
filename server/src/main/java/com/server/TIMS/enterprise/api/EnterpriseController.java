package com.server.TIMS.enterprise.api;

import com.server.TIMS.enterprise.application.EnterpriseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/enterprise")
public class EnterpriseController {
    private final EnterpriseService service;

    public EnterpriseController(EnterpriseService service) {
        this.service = service;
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
    @PreAuthorize("hasAuthority('graduation:write')")
    public EnterpriseDtos.ConvocationResponse createConvocation(@Valid @RequestBody EnterpriseDtos.ConvocationRequest request) {
        return service.createConvocation(request);
    }

    @GetMapping("/alumni")
    @PreAuthorize("hasAuthority('graduation:read')")
    public List<EnterpriseDtos.AlumniResponse> alumni() { return service.alumni(); }

    @PostMapping("/alumni")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('graduation:write')")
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
    @PreAuthorize("hasAuthority('examinations:marks:write')")
    public EnterpriseDtos.ExamScriptResponse markExamScript(@PathVariable UUID id,
                                                            @Valid @RequestBody EnterpriseDtos.ExamScriptMarkRequest request) {
        return service.markExamScript(id, request);
    }

    @GetMapping("/regulatory-exports")
    @PreAuthorize("hasAuthority('reports:read')")
    public List<EnterpriseDtos.RegulatoryExportResponse> regulatoryExports() { return service.regulatoryExports(); }

    @PostMapping("/regulatory-exports")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('reports:write')")
    public EnterpriseDtos.RegulatoryExportResponse createRegulatoryExport(
            @Valid @RequestBody EnterpriseDtos.RegulatoryExportRequest request) {
        return service.createRegulatoryExport(request);
    }
}
