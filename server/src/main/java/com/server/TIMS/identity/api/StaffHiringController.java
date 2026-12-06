package com.server.TIMS.identity.api;

import com.server.TIMS.identity.application.StaffHiringService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/staff-hiring")
public class StaffHiringController {
    private final StaffHiringService service;

    public StaffHiringController(StaffHiringService service) {
        this.service = service;
    }

    @GetMapping("/vacancies/open")
    public List<StaffHiringDtos.VacancyResponse> openVacancies() {
        return service.openVacancies();
    }

    @GetMapping("/vacancies")
    @PreAuthorize("hasAnyAuthority('staff:read', 'staff:manage', 'administration:manage')")
    public List<StaffHiringDtos.VacancyResponse> vacancies() {
        return service.vacancies();
    }

    @PostMapping("/vacancies")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'administration:manage')")
    public StaffHiringDtos.VacancyResponse createVacancy(
            @Valid @RequestBody StaffHiringDtos.VacancyRequest request) {
        return service.createVacancy(request);
    }

    @PostMapping("/vacancies/{id}/publish")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'administration:manage')")
    public StaffHiringDtos.VacancyResponse publishVacancy(@PathVariable UUID id) {
        return service.publishVacancy(id);
    }

    @PostMapping("/vacancies/{id}/close")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'administration:manage')")
    public StaffHiringDtos.VacancyResponse closeVacancy(@PathVariable UUID id) {
        return service.closeVacancy(id);
    }

    @GetMapping("/applications")
    @PreAuthorize("hasAnyAuthority('staff:read', 'staff:manage', 'administration:manage')")
    public List<StaffHiringDtos.ApplicationResponse> applications() {
        return service.applications();
    }

    @PostMapping("/applications")
    public StaffHiringDtos.ApplicationResponse apply(
            @Valid @RequestBody StaffHiringDtos.ApplicationRequest request) {
        return service.apply(request);
    }

    @PostMapping("/applications/{id}/review")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'administration:manage')")
    public StaffHiringDtos.ApplicationResponse review(@PathVariable UUID id,
            @Valid @RequestBody StaffHiringDtos.ReviewRequest request) {
        return service.review(id, request);
    }

    @PostMapping("/applications/{id}/interview")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'administration:manage')")
    public StaffHiringDtos.ApplicationResponse interview(@PathVariable UUID id,
            @Valid @RequestBody StaffHiringDtos.InterviewRequest request) {
        return service.recordInterview(id, request);
    }

    @PostMapping("/applications/{id}/offer")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'administration:manage')")
    public StaffHiringDtos.ApplicationResponse offer(@PathVariable UUID id,
            @Valid @RequestBody StaffHiringDtos.OfferRequest request) {
        return service.issueOffer(id, request);
    }

    @PostMapping("/applications/{id}/access-roles")
    @PreAuthorize("hasAnyAuthority('staff:manage', 'administration:manage')")
    public StaffHiringDtos.ApplicationResponse assignAccessRoles(@PathVariable UUID id,
            @Valid @RequestBody StaffHiringDtos.AccessRolesRequest request) {
        return service.assignAccessRoles(id, request);
    }

    @PostMapping("/offers/accept")
    public StaffHiringDtos.CandidateDecisionResponse accept(
            @Valid @RequestBody StaffHiringDtos.CandidateDecisionRequest request) {
        return service.acceptOffer(request.token());
    }

    @PostMapping("/offers/decline")
    public StaffHiringDtos.CandidateDecisionResponse decline(
            @Valid @RequestBody StaffHiringDtos.CandidateDecisionRequest request) {
        return service.declineOffer(request.token());
    }
}
