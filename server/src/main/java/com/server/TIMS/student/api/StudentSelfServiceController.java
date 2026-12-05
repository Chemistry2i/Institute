package com.server.TIMS.student.api;

import com.server.TIMS.registration.api.RegistrationDtos;
import com.server.TIMS.student.application.StudentAcademicSelfService;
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
@RequestMapping("/students/me")
public class StudentSelfServiceController {
    private final StudentAcademicSelfService selfService;

    public StudentSelfServiceController(StudentAcademicSelfService selfService) {
        this.selfService = selfService;
    }

    @GetMapping("/registrations")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<RegistrationDtos.Response> registrations(@RequestParam UUID academicPeriodId) {
        return selfService.myRegistrations(academicPeriodId);
    }

    @GetMapping("/registration-history")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<RegistrationDtos.StudentHistoryResponse> registrationHistory() {
        return selfService.myRegistrationHistory();
    }

    @GetMapping("/registration-slips")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<RegistrationDtos.CourseRegistrationSlipResponse> registrationSlips() {
        return selfService.myRegistrationSlips();
    }

    @GetMapping("/registration-options")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<RegistrationDtos.StudentOfferingOption> registrationOptions() {
        return selfService.availableRegistrationOptions();
    }

    @PostMapping("/registrations")
    @PreAuthorize("hasAuthority('student:self:registration:write')")
    public RegistrationDtos.Response addRegistration(
        @Valid @RequestBody RegistrationDtos.StudentAddRequest request) {
        return selfService.addRegistration(request.offeringId());
    }

    @PostMapping("/registrations/{registrationId}/drop")
    @PreAuthorize("hasAuthority('student:self:registration:write')")
    public RegistrationDtos.Response requestDrop(@PathVariable UUID registrationId) {
        return selfService.requestRegistrationDrop(registrationId);
    }

    @GetMapping("/transcript")
    @PreAuthorize("hasAuthority('student:self:read')")
    public StudentAcademicDtos.TranscriptResponse transcript() {
        return selfService.myTranscript();
    }
}
