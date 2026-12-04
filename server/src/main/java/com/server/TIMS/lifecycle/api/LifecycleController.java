package com.server.TIMS.lifecycle.api;

import com.server.TIMS.lifecycle.application.LifecycleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
}
