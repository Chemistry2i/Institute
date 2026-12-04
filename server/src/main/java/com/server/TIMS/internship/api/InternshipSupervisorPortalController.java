package com.server.TIMS.internship.api;

import com.server.TIMS.internship.application.InternshipSupervisorPortalService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;
import java.util.List;

@RestController
@RequestMapping("/internship")
public class InternshipSupervisorPortalController {
    private final InternshipSupervisorPortalService service;

    public InternshipSupervisorPortalController(InternshipSupervisorPortalService service) {
        this.service = service;
    }

    @PostMapping("/placements/{placementId}/supervisor-link")
    @PreAuthorize("hasAuthority('internship:manage')")
    public InternshipSupervisorDtos.LinkResponse issueLink(@PathVariable UUID placementId,
        @Valid @RequestBody LinkRequest request) {
        return service.issueLink(placementId, request.expiryDays());
    }

    @GetMapping("/placements/{placementId}/employer-reviews")
    @PreAuthorize("hasAuthority('internship:manage')")
    public List<InternshipSupervisorDtos.EmployerReviewResponse> employerReviews(
        @PathVariable UUID placementId) {
        return service.employerReviews(placementId);
    }

    @GetMapping("/supervisor/placement")
    public InternshipSupervisorDtos.PlacementResponse placement(
        @RequestHeader("X-Internship-Supervisor-Token") String token) {
        return service.placement(token);
    }

    @PostMapping("/supervisor/logbook/{entryId}/signoff")
    public void signOff(@RequestHeader("X-Internship-Supervisor-Token") String token,
        @PathVariable UUID entryId, @Valid @RequestBody InternshipSupervisorDtos.LogbookSignoffRequest request) {
        service.signOffLogbook(token, entryId, request);
    }

    @PostMapping("/supervisor/evaluation")
    public InternshipSupervisorDtos.EvaluationResponse submitEvaluation(
        @RequestHeader("X-Internship-Supervisor-Token") String token,
        @Valid @RequestBody InternshipSupervisorDtos.EvaluationRequest request) {
        return service.submitEvaluation(token, request);
    }

    public record LinkRequest(@Min(1) @Max(90) int expiryDays) {}
}
