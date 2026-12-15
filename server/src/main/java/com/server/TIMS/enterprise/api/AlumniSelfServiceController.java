package com.server.TIMS.enterprise.api;

import com.server.TIMS.enterprise.application.AlumniSelfService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/enterprise/alumni")
public class AlumniSelfServiceController {
    private final AlumniSelfService service;

    public AlumniSelfServiceController(AlumniSelfService service) { this.service = service; }

    @GetMapping("/me") @PreAuthorize("isAuthenticated()")
    public EnterpriseDtos.AlumniResponse me() { return service.myProfileResponse(); }

    @PatchMapping("/me") @PreAuthorize("isAuthenticated()")
    public EnterpriseDtos.AlumniResponse updateMe(@Valid @RequestBody AlumniSelfService.AlumniSelfUpdateRequest request) {
        return service.updateMyProfile(request);
    }

    @PostMapping("/me/donations") @PreAuthorize("isAuthenticated()")
    public AlumniSelfService.AlumniDonationResponse donate(@Valid @RequestBody AlumniSelfService.AlumniDonationRequest request) {
        return service.donate(request);
    }

    @GetMapping("/me/donations") @PreAuthorize("isAuthenticated()")
    public List<AlumniSelfService.AlumniDonationResponse> myDonations() { return service.myDonations(); }

    @PostMapping("/me/transcript-requests") @PreAuthorize("isAuthenticated()")
    public AlumniSelfService.TranscriptRequestResponse requestTranscript(@Valid @RequestBody AlumniSelfService.TranscriptRequestRequest request) {
        return service.requestTranscript(request);
    }

    @PostMapping("/me/career-outcomes") @PreAuthorize("isAuthenticated()")
    public AlumniSelfService.CareerOutcomeResponse recordCareerOutcome(@Valid @RequestBody AlumniSelfService.CareerOutcomeRequest request) {
        return service.recordCareerOutcome(request);
    }

    @GetMapping("/me/career-outcomes") @PreAuthorize("isAuthenticated()")
    public List<AlumniSelfService.CareerOutcomeResponse> myCareerOutcomes() { return service.myCareerOutcomes(); }

    @GetMapping("/me/mentors") @PreAuthorize("isAuthenticated()")
    public List<AlumniSelfService.MentorResponse> availableMentors() { return service.availableMentors(); }
}
