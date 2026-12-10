package com.server.TIMS.lifecycle.api;

import com.server.TIMS.lifecycle.application.LifecycleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/lifecycle")
public class LifecycleController {
    private final LifecycleService service;

    public LifecycleController(LifecycleService service) {
        this.service = service;
    }

    @GetMapping("/policies")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:read', 'registration:confirm', 'examinations:permits', 'administration:manage')")
    public List<LifecycleDtos.ClearancePolicyResponse> policies() {
        return service.listPolicies();
    }

    @PostMapping("/policies")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'administration:manage')")
    public LifecycleDtos.ClearancePolicyResponse savePolicy(@Valid @RequestBody LifecycleDtos.ClearancePolicyRequest request) {
        return service.savePolicy(request);
    }

    @GetMapping("/holds")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:read', 'administration:manage')")
    public List<LifecycleDtos.FinancialHoldResponse> holds() {
        return service.listHolds();
    }

    @PostMapping("/holds")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:write', 'administration:manage')")
    public ResponseEntity<LifecycleDtos.FinancialHoldResponse> placeHold(@Valid @RequestBody LifecycleDtos.FinancialHoldRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.placeHold(request));
    }

    @PostMapping("/holds/{id}/release")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:approve', 'administration:manage')")
    public LifecycleDtos.FinancialHoldResponse releaseHold(
            @PathVariable UUID id, @Valid @RequestBody LifecycleDtos.ReleaseHoldRequest request) {
        return service.releaseHold(id, request);
    }

    @GetMapping("/payment-plans")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:read', 'administration:manage')")
    public List<LifecycleDtos.PaymentPlanResponse> paymentPlans() {
        return service.listPaymentPlans();
    }

    @PostMapping("/payment-plans")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:write', 'administration:manage')")
    public ResponseEntity<LifecycleDtos.PaymentPlanResponse> createPaymentPlan(@Valid @RequestBody LifecycleDtos.PaymentPlanRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createPaymentPlan(request));
    }

    @GetMapping("/clearances")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:read', 'registration:confirm', 'examinations:permits', 'administration:manage')")
    public List<LifecycleDtos.FinancialClearanceResponse> clearances() {
        return service.listClearances();
    }

    @PostMapping("/clearances/evaluate")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'registration:confirm', 'examinations:permits', 'administration:manage')")
    public LifecycleDtos.FinancialClearanceResponse evaluate(
            @RequestParam UUID studentId,
            @RequestParam(required = false) UUID academicPeriodId,
            @RequestParam String activityType) {
        return service.evaluateFinancialClearance(studentId, academicPeriodId, activityType);
    }

    @GetMapping("/semester-registrations")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'registration:read', 'administration:manage')")
    public List<LifecycleDtos.SemesterRegistrationResponse> semesterRegistrations() {
        return service.listSemesterRegistrations();
    }

    @PostMapping("/semester-registrations")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'registration:write', 'administration:manage')")
    public ResponseEntity<LifecycleDtos.SemesterRegistrationResponse> registerSemester(
            @Valid @RequestBody LifecycleDtos.SemesterRegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registerSemester(request));
    }

    @GetMapping("/exam-sessions")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'examinations:read', 'administration:manage')")
    public List<LifecycleDtos.ExamSessionResponse> examSessions() {
        return service.listExamSessions();
    }

    @PostMapping("/exam-sessions")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'examinations:write', 'administration:manage')")
    public ResponseEntity<LifecycleDtos.ExamSessionResponse> createExamSession(@Valid @RequestBody LifecycleDtos.ExamSessionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createExamSession(request));
    }

    @GetMapping("/exam-permits")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'examinations:read', 'administration:manage')")
    public List<LifecycleDtos.ExamPermitResponse> examPermits(@RequestParam(required = false) UUID sessionId) {
        return service.listExamPermits(sessionId);
    }

    @PostMapping("/exam-permits")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'examinations:write', 'administration:manage')")
    public ResponseEntity<LifecycleDtos.ExamPermitResponse> generatePermit(@Valid @RequestBody LifecycleDtos.ExamPermitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.generateExamPermit(request));
    }

    @PostMapping("/exam-permits/{id}/revoke")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'examinations:approve', 'administration:manage')")
    public LifecycleDtos.ExamPermitResponse revokePermit(
            @PathVariable UUID id, @Valid @RequestBody LifecycleDtos.RevokePermitRequest request) {
        return service.revokeExamPermit(id, request);
    }

    @GetMapping("/exam-permits/verify")
    @PreAuthorize("isAuthenticated()")
    public LifecycleDtos.PermitVerificationResponse verifyPermit(@RequestParam String code) {
        return service.verifyPermit(code);
    }

    @GetMapping("/me/summary")
    @PreAuthorize("hasAuthority('student:self:read')")
    public LifecycleDtos.StudentLifecycleSummaryResponse mySummary() {
        return service.myLifecycleSummary();
    }

    @GetMapping("/fee-categories")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:read', 'administration:manage')")
    public List<LifecycleDtos.FeeCategoryResponse> feeCategories() {
        return service.listFeeCategories();
    }

    @PostMapping("/fee-categories")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:write', 'administration:manage')")
    public ResponseEntity<LifecycleDtos.FeeCategoryResponse> createFeeCategory(
            @Valid @RequestBody LifecycleDtos.FeeCategoryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createFeeCategory(request));
    }

    @GetMapping("/fee-assessments")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:read', 'administration:manage')")
    public List<LifecycleDtos.FeeAssessmentResponse> feeAssessments() {
        return service.listFeeAssessments();
    }

    @PostMapping("/fee-assessments/generate")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:write', 'administration:manage')")
    public ResponseEntity<LifecycleDtos.FeeAssessmentResponse> generateFeeAssessment(
            @Valid @RequestBody LifecycleDtos.FeeAssessmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.generateFeeAssessment(request));
    }

    @GetMapping("/payment-plans/{planId}/instalments")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:read', 'administration:manage')")
    public List<LifecycleDtos.PaymentPlanInstalmentResponse> planInstalments(@PathVariable UUID planId) {
        return service.listPlanInstalments(planId);
    }

    @PostMapping("/payment-plans/instalments/{instalmentId}/mark-paid")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'finance:write', 'administration:manage')")
    public LifecycleDtos.PaymentPlanInstalmentResponse markInstalmentPaid(
            @PathVariable UUID instalmentId,
            @Valid @RequestBody LifecycleDtos.PaymentPlanInstalmentPaymentRequest request) {
        return service.markInstalmentPaid(instalmentId, request);
    }

    @GetMapping("/enrolment-verifications")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'registration:read', 'admissions:read', 'admissions:central-registration', 'student:read', 'administration:manage')")
    public List<LifecycleDtos.EnrolmentVerificationResponse> enrolmentVerifications() {
        return service.listEnrolmentVerifications();
    }

    @PostMapping("/enrolment-verifications")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'admissions:central-registration', 'student:write', 'administration:manage')")
    public LifecycleDtos.EnrolmentVerificationResponse saveEnrolmentVerification(
            @Valid @RequestBody LifecycleDtos.EnrolmentVerificationRequest request) {
        return service.saveEnrolmentVerification(request);
    }

    @GetMapping("/proof-of-enrolment")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'student:read', 'administration:manage')")
    public List<LifecycleDtos.ProofOfEnrolmentResponse> proofOfEnrolments() {
        return service.listProofOfEnrolments();
    }

    @PostMapping("/proof-of-enrolment")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'student:write', 'administration:manage')")
    public ResponseEntity<LifecycleDtos.ProofOfEnrolmentResponse> generateProofOfEnrolment(
            @Valid @RequestBody LifecycleDtos.ProofOfEnrolmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.generateProofOfEnrolment(request));
    }

    @PostMapping("/proof-of-enrolment/{id}/revoke")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'admissions:central-registration', 'administration:manage')")
    public LifecycleDtos.ProofOfEnrolmentResponse revokeProofOfEnrolment(
            @PathVariable UUID id, @Valid @RequestBody LifecycleDtos.RevokePermitRequest request) {
        return service.revokeProofOfEnrolment(id, request.reason());
    }

    @GetMapping("/registration-requirements")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'registration:read', 'administration:manage')")
    public List<LifecycleDtos.RegistrationRequirementResponse> registrationRequirements() {
        return service.listRegistrationRequirements();
    }

    @PostMapping("/registration-requirements")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public LifecycleDtos.RegistrationRequirementResponse saveRegistrationRequirement(
            @Valid @RequestBody LifecycleDtos.RegistrationRequirementRequest request) {
        return service.saveRegistrationRequirement(request);
    }

    @PostMapping("/exam-permits/bulk")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'administration:manage')")
    public LifecycleDtos.BulkExamPermitResponse bulkGenerateExamPermits(@RequestParam UUID sessionId) {
        return service.bulkGenerateExamPermits(sessionId);
    }

    @GetMapping("/documents/verify")
    @PreAuthorize("isAuthenticated()")
    public LifecycleDtos.UnifiedDocumentVerificationResponse verifyAnyDocument(@RequestParam String code) {
        return service.verifyAnyLifecycleDocument(code);
    }

    @GetMapping("/dashboards/summary")
    @PreAuthorize("hasAnyAuthority('finance:clearance', 'registration:confirm', 'examinations:permits', 'reports:read', 'administration:manage')")
    public LifecycleDtos.InstitutionalLifecycleDashboardResponse institutionalDashboards() {
        return service.institutionalDashboards();
    }

    @GetMapping("/registration-periods")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'registration:read', 'administration:manage', 'student:portal')")
    public List<LifecycleDtos.RegistrationPeriodResponse> registrationPeriods() {
        return service.listRegistrationPeriods();
    }

    @PostMapping("/registration-periods")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public LifecycleDtos.RegistrationPeriodResponse saveRegistrationPeriod(
            @Valid @RequestBody LifecycleDtos.RegistrationPeriodRequest request) {
        return service.saveRegistrationPeriod(request);
    }

    @PatchMapping("/registration-periods/{id}/toggle")
    @PreAuthorize("hasAnyAuthority('registration:confirm', 'administration:manage')")
    public LifecycleDtos.RegistrationPeriodResponse toggleRegistrationPeriod(@PathVariable UUID id) {
        return service.toggleRegistrationPeriod(id);
    }

    @PostMapping("/me/enrolment-verification")
    @PreAuthorize("hasAuthority('student:portal')")
    public LifecycleDtos.EnrolmentVerificationResponse submitMyEnrolmentVerification(
            @Valid @RequestBody(required = false) LifecycleDtos.StudentEnrolmentSelfVerifyRequest request) {
        return service.submitMyEnrolmentVerification(request == null ? null : request.notes());
    }

    @PostMapping("/enrolment-verifications/{id}/approve")
    @PreAuthorize("hasAnyAuthority('admissions:matriculate', 'admissions:central-registration', 'registration:confirm', 'administration:manage')")
    public LifecycleDtos.EnrolmentVerificationResponse approveEnrolmentVerification(
            @PathVariable UUID id, @Valid @RequestBody(required = false) LifecycleDtos.StudentEnrolmentSelfVerifyRequest request) {
        return service.approveEnrolmentVerification(id, request == null ? null : request.notes());
    }

    @PostMapping("/enrolment-verifications/{id}/reject")
    @PreAuthorize("hasAnyAuthority('admissions:matriculate', 'admissions:central-registration', 'registration:confirm', 'administration:manage')")
    public LifecycleDtos.EnrolmentVerificationResponse rejectEnrolmentVerification(
            @PathVariable UUID id, @Valid @RequestBody LifecycleDtos.RevokePermitRequest request) {
        return service.rejectEnrolmentVerification(id, request.reason());
    }

    @PostMapping("/documents/bulk")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'registration:confirm', 'administration:manage')")
    public LifecycleDtos.BulkDocumentResponse bulkGenerateDocuments(
            @Valid @RequestBody LifecycleDtos.BulkDocumentRequest request) {
        return service.bulkGenerateDocuments(request);
    }

    @PostMapping(value = "/documents/bulk/csv", produces = "text/csv")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'registration:confirm', 'administration:manage')")
    public String bulkGenerateDocumentsCsv(@Valid @RequestBody LifecycleDtos.BulkDocumentRequest request) {
        return service.bulkGenerateDocumentsCsv(request);
    }

    @PostMapping("/exam-permits/check-in")
    @PreAuthorize("hasAnyAuthority('examinations:permits', 'administration:manage')")
    public LifecycleDtos.ExamCheckInResponse checkInExamPermit(
            @Valid @RequestBody LifecycleDtos.ExamCheckInRequest request) {
        return service.checkInExamPermit(request);
    }
}
