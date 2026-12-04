package com.server.TIMS.welfare.api;

import com.server.TIMS.welfare.application.WelfareService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/welfare")
public class WelfareController {
    private final WelfareService service;

    public WelfareController(WelfareService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public WelfareDtos.OverviewResponse overview() {
        return service.overview();
    }

    @GetMapping("/staff")
    @PreAuthorize("hasAuthority('welfare:manage')")
    public List<WelfareDtos.StaffOption> staffOptions() {
        return service.staffOptions();
    }

    @GetMapping("/cases")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public List<WelfareDtos.CaseResponse> cases() {
        return service.cases();
    }

    @PostMapping("/cases")
    @PreAuthorize("hasAuthority('welfare:manage')")
    public WelfareDtos.CaseResponse createCase(@Valid @RequestBody WelfareDtos.CaseRequest request) {
        return service.createCase(request);
    }

    @GetMapping("/cases/{caseId}")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public WelfareDtos.CaseResponse caseDetails(@PathVariable UUID caseId) {
        return service.caseDetails(caseId);
    }

    @PutMapping("/cases/{caseId}")
    @PreAuthorize("hasAuthority('welfare:manage')")
    public WelfareDtos.CaseResponse updateCase(@PathVariable UUID caseId,
        @Valid @RequestBody WelfareDtos.CaseRequest request) {
        return service.updateCase(caseId, request);
    }

    @PatchMapping("/cases/{caseId}/status")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public WelfareDtos.CaseResponse changeCaseStatus(@PathVariable UUID caseId,
        @Valid @RequestBody WelfareDtos.CaseStatusRequest request) {
        return service.changeCaseStatus(caseId, request);
    }

    @PostMapping("/cases/{caseId}/escalate")
    @PreAuthorize("hasAuthority('welfare:manage')")
    public WelfareDtos.CaseResponse escalateCase(@PathVariable UUID caseId) {
        return service.escalateCase(caseId);
    }

    @GetMapping("/appointments")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public List<WelfareDtos.AppointmentResponse> appointments() {
        return service.appointments();
    }

    @PostMapping("/cases/{caseId}/appointments")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public WelfareDtos.AppointmentResponse createAppointment(@PathVariable UUID caseId,
        @Valid @RequestBody WelfareDtos.AppointmentRequest request) {
        return service.createAppointment(caseId, request);
    }

    @PatchMapping("/appointments/{appointmentId}")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public WelfareDtos.AppointmentResponse updateAppointment(@PathVariable UUID appointmentId,
        @Valid @RequestBody WelfareDtos.AppointmentUpdateRequest request) {
        return service.updateAppointment(appointmentId, request);
    }

    @GetMapping("/referrals")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public List<WelfareDtos.ReferralResponse> referrals() {
        return service.referrals();
    }

    @PostMapping("/cases/{caseId}/referrals")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public WelfareDtos.ReferralResponse createReferral(@PathVariable UUID caseId,
        @Valid @RequestBody WelfareDtos.ReferralRequest request) {
        return service.createReferral(caseId, request);
    }

    @PatchMapping("/referrals/{referralId}")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public WelfareDtos.ReferralResponse updateReferral(@PathVariable UUID referralId,
        @Valid @RequestBody WelfareDtos.ReferralDecisionRequest request) {
        return service.updateReferral(referralId, request);
    }

    @GetMapping("/follow-ups")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public List<WelfareDtos.FollowUpResponse> followUps() {
        return service.followUps();
    }

    @PostMapping("/cases/{caseId}/follow-ups")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public WelfareDtos.FollowUpResponse createFollowUp(@PathVariable UUID caseId,
        @Valid @RequestBody WelfareDtos.FollowUpRequest request) {
        return service.createFollowUp(caseId, request);
    }

    @PatchMapping("/follow-ups/{followUpId}")
    @PreAuthorize("hasAnyAuthority('welfare:read','welfare:assigned:read','welfare:manage')")
    public WelfareDtos.FollowUpResponse updateFollowUp(@PathVariable UUID followUpId,
        @Valid @RequestBody WelfareDtos.FollowUpStatusRequest request) {
        return service.updateFollowUp(followUpId, request);
    }

    @GetMapping("/student/cases")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<WelfareDtos.StudentCaseResponse> studentCases() {
        return service.studentCases();
    }

    @PostMapping("/student/cases")
    @PreAuthorize("hasAuthority('student:self:welfare:write')")
    public WelfareDtos.StudentCaseResponse createStudentCase(
        @Valid @RequestBody WelfareDtos.StudentCaseRequest request) {
        return service.createStudentCase(request);
    }

    @GetMapping("/student/cases/{caseId}/appointments")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<WelfareDtos.StudentAppointmentResponse> studentAppointments(@PathVariable UUID caseId) {
        return service.studentAppointments(caseId);
    }

    @PostMapping("/student/cases/{caseId}/appointments")
    @PreAuthorize("hasAuthority('student:self:welfare:write')")
    public WelfareDtos.StudentAppointmentResponse requestStudentAppointment(@PathVariable UUID caseId,
        @Valid @RequestBody WelfareDtos.AppointmentRequest request) {
        return service.requestStudentAppointment(caseId, request);
    }
}
