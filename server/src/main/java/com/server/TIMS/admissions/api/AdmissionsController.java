package com.server.TIMS.admissions.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.server.TIMS.admissions.application.AdmissionPaymentService;
import com.server.TIMS.admissions.application.AdmissionsService;
import com.server.TIMS.admissions.domain.AdmissionStage;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

import java.util.UUID;

@RestController
@RequestMapping("/admissions")
public class AdmissionsController {
    private final AdmissionsService admissionsService;
    private final AdmissionPaymentService paymentService;

    public AdmissionsController(AdmissionsService admissionsService, AdmissionPaymentService paymentService) {
        this.admissionsService = admissionsService;
        this.paymentService = paymentService;
    }

    @GetMapping("/catalog/programmes")
    public java.util.List<AdmissionsDtos.ProgrammeOption> programmes() {
        return admissionsService.publicProgrammes();
    }

    @GetMapping("/catalog/intakes")
    public java.util.List<AdmissionsDtos.IntakeResponse> openIntakes() {
        return admissionsService.publicIntakes();
    }

    @GetMapping("/catalog/eligibility-criteria")
    public List<AdmissionsDtos.PublicEligibilityCriteriaResponse> publicEligibilityCriteria(
        @RequestParam String intake, @RequestParam String admissionScheme) {
        return admissionsService.publicEligibilityCriteria(intake, admissionScheme);
    }

    @GetMapping("/catalog/institution")
    public AdmissionsDtos.PublicInstitutionProfile publicInstitutionProfile() {
        return admissionsService.publicInstitutionProfile();
    }

    @GetMapping("/portal/letter-verification/{verificationCode}")
    public ResponseEntity<AdmissionsDtos.AdmissionLetterVerificationResponse> verifyAdmissionLetter(
        @PathVariable String verificationCode) {
        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore())
            .body(admissionsService.verifyAdmissionLetter(verificationCode));
    }

    @PostMapping("/applications")
    public ResponseEntity<AdmissionsDtos.ApplicationCreatedResponse> submit(
        @Valid @RequestBody AdmissionsDtos.ApplicationSubmissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(admissionsService.submit(request));
    }

    @GetMapping("/portal/application")
    public AdmissionsDtos.ApplicationResponse applicantApplication(
        @RequestParam String reference, @RequestHeader(name = "X-Applicant-Token", required = false) String token) {
        return admissionsService.applicantApplication(reference, token);
    }

    @GetMapping("/portal/application/central-registration-status")
    public AdmissionsDtos.ApplicantCentralRegistrationStatusResponse applicantCentralRegistrationStatus(
        @RequestParam String reference, @RequestHeader("X-Applicant-Token") String token) {
        return admissionsService.applicantCentralRegistrationStatus(reference, token);
    }

    @PutMapping("/portal/application/registration-profile")
    public AdmissionsDtos.ApplicationResponse confirmRegistrationProfile(
        @RequestParam String reference, @RequestHeader("X-Applicant-Token") String token,
        @Valid @RequestBody AdmissionsDtos.ApplicantRegistrationProfileRequest request) {
        return admissionsService.confirmApplicantRegistrationProfile(reference, token, request);
    }

    @PostMapping("/portal/application/payment/checkout")
    public AdmissionsDtos.ApplicantCheckoutResponse startApplicantPayment(
        @RequestParam String reference, @RequestHeader("X-Applicant-Token") String token) {
        return paymentService.startApplicantCheckout(reference, token);
    }

    @PostMapping("/portal/application/payment/verify")
    public AdmissionsDtos.ApplicationResponse verifyApplicantPayment(
        @RequestParam String reference, @RequestHeader("X-Applicant-Token") String token,
        @Valid @RequestBody AdmissionsDtos.ApplicantPaymentVerificationRequest request) {
        return paymentService.verifyApplicantPayment(reference, token, request);
    }

    @PostMapping("/payment-webhooks/flutterwave")
    public ResponseEntity<Void> flutterwaveWebhook(
        @RequestHeader(name = "verif-hash", required = false) String secretHash,
        @RequestBody JsonNode payload) {
        paymentService.processWebhook(secretHash, payload);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/portal/documents/{documentId}/file")
    public ResponseEntity<Resource> applicantDocumentFile(@PathVariable UUID documentId,
        @RequestHeader("X-Applicant-Token") String token) {
        var file = admissionsService.applicantDocumentFile(documentId, token);
        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore())
            .contentType(MediaType.parseMediaType(file.contentType()))
            .contentLength(file.content().length)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(file.fileName()).build().toString())
            .body(new org.springframework.core.io.ByteArrayResource(file.content()));
    }

    @GetMapping("/portal/application/admission-letter")
    public ResponseEntity<Resource> applicantAdmissionLetterFile(@RequestParam String reference,
        @RequestHeader("X-Applicant-Token") String token) {
        var file = admissionsService.applicantAdmissionLetterFile(reference, token);
        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore())
            .contentType(MediaType.parseMediaType(file.contentType()))
            .contentLength(file.content().length)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(file.fileName()).build().toString())
            .body(new org.springframework.core.io.ByteArrayResource(file.content()));
    }

    @PostMapping("/portal/application/form-download")
    public AdmissionsDtos.ApplicationResponse applicantFormDownload(
        @RequestParam String reference, @RequestHeader("X-Applicant-Token") String token) {
        return admissionsService.recordApplicantFormDownload(reference, token);
    }

    @PostMapping("/portal/documents/{documentId}")
    public AdmissionsDtos.DocumentResponse uploadDocument(@PathVariable UUID documentId,
        @RequestHeader("X-Applicant-Token") String token, @RequestParam("file") MultipartFile file) {
        return admissionsService.uploadApplicantDocument(documentId, token, file);
    }

    @PostMapping("/portal/offer-response")
    public AdmissionsDtos.ApplicationResponse respondToOffer(@RequestHeader("X-Applicant-Token") String token,
        @Valid @RequestBody AdmissionsDtos.OfferResponseRequest request) {
        return admissionsService.applicantOfferResponse(request, token);
    }

    @PostMapping("/portal/application/withdraw")
    public AdmissionsDtos.ApplicationResponse withdrawApplicantApplication(
        @RequestParam String reference,
        @RequestHeader("X-Applicant-Token") String token,
        @RequestParam(required = false) String reason) {
        return admissionsService.applicantWithdraw(reference, token, reason);
    }

    @GetMapping("/portal/application/evaluations")
    public List<AdmissionsDtos.ApplicationEvaluationResponse> applicantEvaluations(
        @RequestParam String reference,
        @RequestHeader("X-Applicant-Token") String token) {
        return admissionsService.applicantEvaluations(reference, token);
    }

    @GetMapping("/portal/application/appeals")
    public List<AdmissionsDtos.ApplicationAppealResponse> applicantAppeals(
        @RequestParam String reference,
        @RequestHeader("X-Applicant-Token") String token) {
        return admissionsService.applicantAppeals(reference, token);
    }

    @PostMapping("/portal/application/appeals")
    public AdmissionsDtos.ApplicationAppealResponse submitApplicantAppeal(
        @RequestParam String reference,
        @RequestHeader("X-Applicant-Token") String token,
        @Valid @RequestBody AdmissionsDtos.ApplicationAppealRequest request) {
        return admissionsService.submitApplicantAppeal(reference, token, request.reason());
    }

    @GetMapping("/portal/application/deferments")
    public List<AdmissionsDtos.ApplicationDefermentResponse> applicantDeferments(
        @RequestParam String reference,
        @RequestHeader("X-Applicant-Token") String token) {
        return admissionsService.applicantDeferments(reference, token);
    }

    @PostMapping("/portal/application/deferments")
    public AdmissionsDtos.ApplicationDefermentResponse submitApplicantDeferment(
        @RequestParam String reference,
        @RequestHeader("X-Applicant-Token") String token,
        @Valid @RequestBody AdmissionsDtos.ApplicationDefermentRequest request) {
        return admissionsService.submitApplicantDeferment(reference, token, request.reason());
    }

    @GetMapping("/applications")
    @PreAuthorize("hasAuthority('admissions:read')")
    public Page<AdmissionsDtos.ApplicationResponse> search(
        @RequestParam(required = false) String query,
        @RequestParam(required = false) AdmissionStage stage,
        @RequestParam(required = false) String intake,
        @RequestParam(required = false) UUID programmeId,
        @RequestParam(required = false) String queue,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100) throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        return admissionsService.search(query, stage, intake, programmeId,
            queue, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/applications/cursor")
    @PreAuthorize("hasAuthority('admissions:read')")
    public com.server.TIMS.common.api.CursorPageResponse<AdmissionsDtos.ApplicationResponse> searchCursor(
        @RequestParam(required = false) String query,
        @RequestParam(required = false) AdmissionStage stage,
        @RequestParam(required = false) String intake,
        @RequestParam(required = false) UUID programmeId,
        @RequestParam(required = false) String queue,
        @RequestParam(required = false) String cursor,
        @RequestParam(defaultValue = "50") int size) {
        return admissionsService.searchCursor(query, stage, intake, programmeId, queue, cursor, size);
    }

    @GetMapping("/applications/{id}")
    @PreAuthorize("hasAuthority('admissions:read')")
    public AdmissionsDtos.ApplicationResponse application(@PathVariable UUID id) {
        return admissionsService.application(id);
    }

    @PatchMapping("/applications/{id}")
    @PreAuthorize("hasAuthority('admissions:review')")
    public AdmissionsDtos.ApplicationResponse updateApplication(@PathVariable UUID id,
        @Valid @RequestBody AdmissionsDtos.ApplicationUpdateRequest request, java.security.Principal principal) {
        return admissionsService.updateApplication(id, request, principal.getName());
    }

    @PostMapping("/applications/{id}/form-download")
    @PreAuthorize("hasAuthority('admissions:read')")
    public AdmissionsDtos.ApplicationResponse staffFormDownload(@PathVariable UUID id, java.security.Principal principal) {
        return admissionsService.recordStaffFormDownload(id, principal.getName());
    }

    @PostMapping("/applications/{id}/review")
    @PreAuthorize("hasAuthority('admissions:review')")
    public AdmissionsDtos.ApplicationResponse review(@PathVariable UUID id,
        @Valid @RequestBody AdmissionsDtos.ReviewRequest request, java.security.Principal principal) {
        return admissionsService.review(id, request, principal.getName());
    }

    @PostMapping("/applications/bulk-review")
    @PreAuthorize("hasAuthority('admissions:review')")
    public AdmissionsDtos.BulkReviewResponse bulkReview(
        @Valid @RequestBody AdmissionsDtos.BulkReviewRequest request, java.security.Principal principal) {
        return admissionsService.bulkReview(request, principal.getName());
    }

    @PostMapping("/applications/{id}/notes")
    @PreAuthorize("hasAnyAuthority('admissions:review', 'admissions:documents:verify')")
    public AdmissionsDtos.ApplicationResponse recordNote(@PathVariable UUID id,
        @Valid @RequestBody AdmissionsDtos.NoteRequest request, java.security.Principal principal) {
        return admissionsService.recordNote(id, request.note(), principal.getName());
    }

    @PostMapping("/applications/{id}/duplicate-review")
    @PreAuthorize("hasAuthority('admissions:review')")
    public AdmissionsDtos.ApplicationResponse resolveDuplicate(@PathVariable UUID id,
        @Valid @RequestBody AdmissionsDtos.NoteRequest request, java.security.Principal principal) {
        return admissionsService.resolveDuplicateFlag(id, request.note(), principal.getName());
    }

    @PostMapping("/applications/{id}/offer")
    @PreAuthorize("hasAuthority('admissions:offer')")
    public AdmissionsDtos.ApplicationResponse issueOffer(@PathVariable UUID id,
        @Valid @RequestBody AdmissionsDtos.OfferRequest request, java.security.Principal principal) {
        return admissionsService.offerAction(id, request, principal.getName());
    }

    @PostMapping("/applications/{id}/application-fee")
    @PreAuthorize("hasAnyAuthority('admissions:fee:verify', 'finance:manage', 'administration:manage')")
    public AdmissionsDtos.ApplicationResponse verifyApplicationFee(@PathVariable UUID id,
        @Valid @RequestBody AdmissionsDtos.FeeVerificationRequest request, java.security.Principal principal) {
        return admissionsService.verifyApplicationFee(id, request, principal.getName());
    }

    @PostMapping("/applications/{id}/eligibility/evaluate")
    @PreAuthorize("hasAnyAuthority('admissions:review', 'admissions:offer')")
    public AdmissionsDtos.ApplicationResponse evaluateEligibility(@PathVariable UUID id) {
        return admissionsService.evaluateApplicantEligibility(id);
    }

    @PostMapping("/applications/{id}/offer/convert")
    @PreAuthorize("hasAuthority('admissions:offer')")
    public AdmissionsDtos.ApplicationResponse convertConditionalOffer(@PathVariable UUID id,
        @Valid @RequestBody AdmissionsDtos.NoteRequest request,
        java.security.Principal principal) {
        return admissionsService.convertConditionalOffer(id, request.note(), principal.getName());
    }

    @GetMapping("/eligibility-criteria")
    @PreAuthorize("hasAnyAuthority('admissions:intake:manage', 'admissions:criteria:propose', 'admissions:criteria:review', 'administration:manage')")
    public AdmissionsDtos.EligibilityCriteriaResponse getEligibilityCriteria(
        @RequestParam String intake, @RequestParam UUID programmeId,
        @RequestParam(required = false) String admissionScheme) {
        return admissionsService.getEligibilityCriteria(intake, programmeId, admissionScheme);
    }

    @PostMapping("/eligibility-criteria")
    @PreAuthorize("hasAnyAuthority('admissions:intake:manage', 'administration:manage')")
    public ResponseEntity<Void> setEligibilityCriteria(
        @Valid @RequestBody AdmissionsDtos.EligibilityCriteriaRequest request,
        @RequestParam(defaultValue = "ADMISSIONS") String proposalRole, java.security.Principal principal) {
        admissionsService.setEligibilityCriteria(request, proposalRole, principal.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/eligibility-criteria/proposals")
    @PreAuthorize("hasAnyAuthority('admissions:criteria:propose', 'admissions:criteria:review', 'administration:manage')")
    public List<AdmissionsDtos.EligibilityCriteriaResponse> eligibilityCriteriaProposals(@RequestParam String intake) {
        return admissionsService.eligibilityCriteriaProposals(intake);
    }

    @PostMapping("/eligibility-criteria/proposals")
    @PreAuthorize("hasAnyAuthority('admissions:criteria:propose', 'administration:manage')")
    public AdmissionsDtos.EligibilityCriteriaResponse saveEligibilityCriteriaProposal(
        @RequestParam String proposalRole,
        @Valid @RequestBody AdmissionsDtos.EligibilityCriteriaRequest request,
        java.security.Principal principal) {
        return admissionsService.toEligibilityCriteriaResponse(
            admissionsService.setEligibilityCriteria(request, proposalRole, principal.getName()));
    }

    @PostMapping("/eligibility-criteria/proposals/{id}/submit")
    @PreAuthorize("hasAnyAuthority('admissions:criteria:propose', 'admissions:intake:manage', 'administration:manage')")
    public AdmissionsDtos.EligibilityCriteriaResponse submitEligibilityCriteriaProposal(
        @PathVariable UUID id, java.security.Principal principal) {
        return admissionsService.submitEligibilityCriteriaProposal(id, principal.getName());
    }

    @PostMapping("/eligibility-criteria/proposals/{id}/decision")
    @PreAuthorize("hasAnyAuthority('admissions:criteria:propose', 'admissions:criteria:review', 'administration:manage')")
    public AdmissionsDtos.EligibilityCriteriaResponse decideEligibilityCriteriaProposal(
        @PathVariable UUID id, @Valid @RequestBody AdmissionsDtos.EligibilityCriteriaDecisionRequest request,
        java.security.Principal principal) {
        return admissionsService.decideEligibilityCriteriaProposal(id, request, principal.getName());
    }

    @PostMapping("/eligibility/approve")
    @PreAuthorize("hasAnyAuthority('admissions:criteria:review', 'administration:manage')")
    public ResponseEntity<Void> approveEligibilityCriteria(
        @RequestParam String intake, @RequestParam UUID programmeId,
        @RequestParam(required = false) String admissionScheme) {
        admissionsService.approveEligibilityCriteria(intake, programmeId, admissionScheme);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/applications/{id}/evaluations")
    @PreAuthorize("hasAnyAuthority('admissions:view', 'admissions:review', 'admissions:offer', 'administration:manage')")
    public List<AdmissionsDtos.ApplicationEvaluationResponse> applicationEvaluations(@PathVariable UUID id) {
        return admissionsService.applicationEvaluations(id);
    }

    @GetMapping("/applications/{id}/proposals")
    @PreAuthorize("hasAnyAuthority('admissions:view', 'admissions:review', 'admissions:offer', 'administration:manage')")
    public List<AdmissionsDtos.ResearchProposalResponse> researchProposals(@PathVariable UUID id) {
        return admissionsService.researchProposals(id);
    }

    @PostMapping("/applications/{id}/proposals")
    @PreAuthorize("hasAnyAuthority('admissions:review', 'admissions:offer', 'administration:manage')")
    public AdmissionsDtos.ResearchProposalResponse saveResearchProposal(
        @PathVariable UUID id, @Valid @RequestBody AdmissionsDtos.ResearchProposalRequest request,
        java.security.Principal principal) {
        return admissionsService.saveResearchProposal(id, request, principal.getName());
    }

    @GetMapping("/supervisors")
    @PreAuthorize("hasAnyAuthority('admissions:view', 'admissions:review', 'admissions:offer', 'administration:manage')")
    public List<AdmissionsDtos.SupervisorProfileResponse> supervisorProfiles() {
        return admissionsService.supervisorProfiles();
    }

    @GetMapping("/applications/{id}/supervisors")
    @PreAuthorize("hasAnyAuthority('admissions:view', 'admissions:review', 'admissions:offer', 'administration:manage')")
    public List<AdmissionsDtos.SupervisorAssignmentResponse> supervisorAssignments(@PathVariable UUID id) {
        return admissionsService.supervisorAssignments(id);
    }

    @PostMapping("/applications/{id}/supervisors")
    @PreAuthorize("hasAnyAuthority('admissions:review', 'admissions:offer', 'administration:manage')")
    public AdmissionsDtos.SupervisorAssignmentResponse assignSupervisor(
        @PathVariable UUID id, @Valid @RequestBody AdmissionsDtos.SupervisorAssignmentRequest request,
        java.security.Principal principal) {
        return admissionsService.assignSupervisor(id, request, principal.getName());
    }

    @GetMapping("/applications/{id}/higher-degrees-reviews")
    @PreAuthorize("hasAnyAuthority('admissions:view', 'admissions:review', 'admissions:offer', 'administration:manage')")
    public List<AdmissionsDtos.HigherDegreesReviewResponse> higherDegreesReviews(@PathVariable UUID id) {
        return admissionsService.higherDegreesReviews(id);
    }

    @PostMapping("/applications/{id}/higher-degrees-reviews")
    @PreAuthorize("hasAnyAuthority('admissions:review', 'admissions:offer', 'administration:manage')")
    public AdmissionsDtos.HigherDegreesReviewResponse addHigherDegreesReview(
        @PathVariable UUID id, @Valid @RequestBody AdmissionsDtos.HigherDegreesReviewRequest request,
        java.security.Principal principal) {
        return admissionsService.addHigherDegreesReview(id, request, principal.getName());
    }

    @GetMapping("/applications/{id}/appeals")
    @PreAuthorize("hasAnyAuthority('admissions:view', 'admissions:review', 'admissions:offer', 'administration:manage')")
    public List<AdmissionsDtos.ApplicationAppealResponse> applicationAppeals(@PathVariable UUID id) {
        return admissionsService.applicationAppeals(id);
    }

    @PostMapping("/applications/{id}/appeals")
    @PreAuthorize("hasAnyAuthority('admissions:review', 'admissions:offer', 'administration:manage')")
    public AdmissionsDtos.ApplicationAppealResponse saveApplicationAppeal(
        @PathVariable UUID id, @Valid @RequestBody AdmissionsDtos.ApplicationAppealRequest request,
        java.security.Principal principal) {
        return admissionsService.saveApplicationAppeal(id, request, principal.getName());
    }

    @GetMapping("/applications/{id}/deferments")
    @PreAuthorize("hasAnyAuthority('admissions:view', 'admissions:review', 'admissions:offer', 'administration:manage')")
    public List<AdmissionsDtos.ApplicationDefermentResponse> applicationDeferments(@PathVariable UUID id) {
        return admissionsService.applicationDeferments(id);
    }

    @PostMapping("/applications/{id}/deferments")
    @PreAuthorize("hasAnyAuthority('admissions:review', 'admissions:offer', 'administration:manage')")
    public AdmissionsDtos.ApplicationDefermentResponse saveApplicationDeferment(
        @PathVariable UUID id, @Valid @RequestBody AdmissionsDtos.ApplicationDefermentRequest request,
        java.security.Principal principal) {
        return admissionsService.saveApplicationDeferment(id, request, principal.getName());
    }

    @GetMapping("/applications/{id}/staff-study")
    @PreAuthorize("hasAnyAuthority('admissions:view', 'admissions:review', 'admissions:offer', 'staff:read', 'administration:manage')")
    public List<AdmissionsDtos.StaffStudyResponse> staffStudyApplications(@PathVariable UUID id) {
        return admissionsService.staffStudyApplications(id);
    }

    @PostMapping("/applications/{id}/staff-study")
    @PreAuthorize("hasAnyAuthority('admissions:review', 'admissions:offer', 'staff:write', 'administration:manage')")
    public AdmissionsDtos.StaffStudyResponse saveStaffStudyApplication(
        @PathVariable UUID id, @Valid @RequestBody AdmissionsDtos.StaffStudyRequest request,
        java.security.Principal principal) {
        return admissionsService.saveStaffStudyApplication(id, request, principal.getName());
    }

    @PostMapping("/applications/{id}/staff-study/{studyId}/decision")
    @PreAuthorize("hasAnyAuthority('admissions:review', 'admissions:offer', 'staff:manage', 'administration:manage')")
    public AdmissionsDtos.StaffStudyResponse decideStaffStudyApplication(
        @PathVariable UUID id, @PathVariable UUID studyId,
        @Valid @RequestBody AdmissionsDtos.StaffStudyDecisionRequest request,
        java.security.Principal principal) {
        return admissionsService.decideStaffStudyApplication(id, studyId, request, principal.getName());
    }
    @PostMapping("/applications/{id}/withdraw")
    @PreAuthorize("hasAnyAuthority('admissions:review', 'admissions:intake:manage', 'administration:manage')")
    public AdmissionsDtos.ApplicationResponse withdrawApplication(@PathVariable UUID id,
        @RequestParam(required = false) String reason) {
        return admissionsService.withdrawApplication(id, reason);
    }

    @PostMapping("/eligibility/rank")
    @PreAuthorize("hasAnyAuthority('admissions:intake:manage', 'administration:manage', 'admissions:offer')")
    public ResponseEntity<Void> rankEligibleApplicants(@RequestParam String intake, @RequestParam UUID programmeId,
        @RequestParam(defaultValue = "UACE_DIRECT") String admissionScheme) {
        admissionsService.rankEligibleApplicants(intake, programmeId, admissionScheme);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/offers/batch")
    @PreAuthorize("hasAuthority('admissions:offer')")
    public AdmissionsDtos.BatchOfferResponse batchIssueOffers(
        @Valid @RequestBody AdmissionsDtos.BatchOfferRequest request, java.security.Principal principal) {
        return admissionsService.batchIssueOffers(request, principal.getName());
    }

    @PatchMapping("/applications/{id}/documents/{documentId}")
    @PreAuthorize("hasAuthority('admissions:documents:verify')")
    public AdmissionsDtos.ApplicationResponse updateDocument(@PathVariable UUID id, @PathVariable UUID documentId,
        @Valid @RequestBody AdmissionsDtos.DocumentStatusRequest request, java.security.Principal principal) {
        return admissionsService.updateDocument(id, documentId, request, principal.getName());
    }

    @PostMapping("/applications/{id}/documents/{documentId}/file")
    @PreAuthorize("hasAuthority('admissions:documents:verify')")
    public AdmissionsDtos.ApplicationResponse uploadStaffDocument(@PathVariable UUID id, @PathVariable UUID documentId,
        @RequestParam("file") MultipartFile file, java.security.Principal principal) {
        return admissionsService.uploadStaffDocument(id, documentId, file, principal.getName());
    }

    @GetMapping("/applications/{id}/documents/{documentId}/file")
    @PreAuthorize("hasAnyAuthority('admissions:documents:verify', 'admissions:central-registration', 'registration:confirm', 'administration:manage')")
    public ResponseEntity<Resource> documentFile(@PathVariable UUID id, @PathVariable UUID documentId) {
        var file = admissionsService.documentFile(id, documentId);
        return ResponseEntity.ok()
            .cacheControl(org.springframework.http.CacheControl.noStore())
            .contentType(MediaType.parseMediaType(file.contentType()))
            .contentLength(file.content().length)
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(file.fileName()).build().toString())
            .body(new org.springframework.core.io.ByteArrayResource(file.content()));
    }

    @GetMapping("/applications/{id}/admission-letter/file")
    @PreAuthorize("hasAnyAuthority('admissions:offer', 'admissions:review', 'admissions:documents:verify', 'administration:manage')")
    public ResponseEntity<Resource> admissionLetterFile(@PathVariable UUID id) {
        var file = admissionsService.admissionLetterFile(id);
        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore())
            .contentType(MediaType.parseMediaType(file.contentType()))
            .contentLength(file.content().length)
            .header(HttpHeaders.CONTENT_DISPOSITION,
                ContentDisposition.attachment().filename(file.fileName()).build().toString())
            .body(new org.springframework.core.io.ByteArrayResource(file.content()));
    }

    @PatchMapping("/applications/{id}/clearance")
    @PreAuthorize("hasAuthority('admissions:matriculate')")
    public AdmissionsDtos.ApplicationResponse updateClearance(@PathVariable UUID id,
        @Valid @RequestBody AdmissionsDtos.ClearanceRequest request, java.security.Principal principal) {
        return admissionsService.updateClearance(id, request, principal.getName());
    }

    @PostMapping("/applications/{id}/matriculate")
    @PreAuthorize("hasAuthority('admissions:matriculate')")
    public AdmissionsDtos.ApplicationResponse matriculate(@PathVariable UUID id, java.security.Principal principal) {
        return admissionsService.matriculate(id, principal.getName());
    }

    @GetMapping("/intakes")
    @PreAuthorize("hasAuthority('admissions:intake:manage')")
    public java.util.List<AdmissionsDtos.IntakeResponse> intakes() {
        return admissionsService.intakes();
    }

    @PostMapping("/intakes")
    @PreAuthorize("hasAuthority('admissions:intake:manage')")
    public ResponseEntity<AdmissionsDtos.IntakeResponse> createIntake(
        @Valid @RequestBody AdmissionsDtos.IntakeRequest request, java.security.Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(admissionsService.createIntake(request, principal.getName()));
    }

    @PutMapping("/intakes/{id}")
    @PreAuthorize("hasAuthority('admissions:intake:manage')")
    public AdmissionsDtos.IntakeResponse updateIntake(@PathVariable UUID id,
        @Valid @RequestBody AdmissionsDtos.IntakeRequest request, java.security.Principal principal) {
        return admissionsService.updateIntake(id, request, principal.getName());
    }

    @PatchMapping("/intakes/{id}/status")
    @PreAuthorize("hasAuthority('admissions:intake:manage')")
    public AdmissionsDtos.IntakeResponse changeIntakeStatus(@PathVariable UUID id,
        @Valid @RequestBody AdmissionsDtos.IntakeStatusRequest request, java.security.Principal principal) {
        return admissionsService.changeIntakeStatus(id, request.active(), principal.getName());
    }

    @GetMapping("/reports/summary")
    @PreAuthorize("hasAuthority('admissions:report')")
    public AdmissionsDtos.SummaryResponse summary() {
        return admissionsService.summary();
    }
}
