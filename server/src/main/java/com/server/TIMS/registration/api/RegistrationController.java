package com.server.TIMS.registration.api;

import com.server.TIMS.registration.application.RegistrationService;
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
@RequestMapping("/registrations")
public class RegistrationController {
    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/dashboard-summary")
    @PreAuthorize("hasAuthority('registration:read')")
    public RegistrationDtos.DashboardSummaryResponse dashboardSummary() {
        return registrationService.dashboardSummary();
    }

    @PostMapping
    @PreAuthorize("hasAuthority('registration:write')")
    public RegistrationDtos.Response register(@Valid @RequestBody RegistrationDtos.CreateRequest request) {
        return registrationService.register(request);
    }

    @PostMapping("/batch")
    @PreAuthorize("hasAuthority('registration:write')")
    public List<RegistrationDtos.Response> registerBatch(
            @Valid @RequestBody RegistrationDtos.BatchCreateRequest request) {
        return registrationService.registerBatch(request.registrations());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('registration:read')")
    public List<RegistrationDtos.Response> periodRegistrations(
        @RequestParam UUID academicPeriodId,
        @RequestParam(required = false) com.server.TIMS.registration.domain.RegistrationStatus status) {
        return registrationService.periodRegistrations(academicPeriodId, status);
    }

    @GetMapping("/students/{studentId}")
    @PreAuthorize("hasAuthority('registration:read')")
    public List<RegistrationDtos.Response> studentRegistrations(@PathVariable UUID studentId, @RequestParam UUID academicPeriodId) {
        return registrationService.studentRegistrations(studentId, academicPeriodId);
    }

    @GetMapping("/students/{studentId}/slips/latest")
    @PreAuthorize("hasAuthority('registration:read')")
    public List<RegistrationDtos.CourseRegistrationSlipResponse> latestSlips(
            @PathVariable UUID studentId, @RequestParam UUID academicPeriodId) {
        return registrationService.latestSlips(studentId, academicPeriodId);
    }

    @GetMapping("/slips/verify")
    @PreAuthorize("hasAuthority('registration:read')")
    public RegistrationDtos.CourseRegistrationSlipResponse verifySlip(@RequestParam String code) {
        return registrationService.verifySlip(code);
    }

    @PostMapping("/{id}/request-drop")
    @PreAuthorize("hasAuthority('registration:write')")
    public RegistrationDtos.Response requestDrop(@PathVariable UUID id) {
        return registrationService.requestDrop(id);
    }

    @PostMapping("/{id}/approve-drop")
    @PreAuthorize("hasAuthority('registration:write')")
    public RegistrationDtos.Response approveDrop(@PathVariable UUID id) {
        return registrationService.approveDrop(id);
    }
}
