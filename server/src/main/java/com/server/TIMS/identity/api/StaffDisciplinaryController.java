package com.server.TIMS.identity.api;

import com.server.TIMS.identity.application.StaffDisciplinaryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/identity/staff/disciplinary")
public class StaffDisciplinaryController {
    private static final String WRITE = "hasAnyAuthority('staff:write', 'administration:manage')";

    private final StaffDisciplinaryService service;

    public StaffDisciplinaryController(StaffDisciplinaryService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('staff:read')")
    public List<StaffDisciplinaryService.CaseResponse> cases() {
        return service.listCases();
    }

    @PostMapping
    @PreAuthorize(WRITE)
    public StaffDisciplinaryService.CaseResponse createCase(@Valid @RequestBody CreateCaseRequest request) {
        return service.createCase(new StaffDisciplinaryService.CreateCaseRequest(
            request.staffAccountId(), request.category(), request.allegation(), request.caseReference()));
    }

    @PostMapping("/{id}/status")
    @PreAuthorize(WRITE)
    public StaffDisciplinaryService.CaseResponse changeStatus(@PathVariable UUID id,
                                                              @Valid @RequestBody StatusRequest request) {
        return service.changeStatus(id, new StaffDisciplinaryService.StatusRequest(request.status()));
    }

    @GetMapping("/{id}/evidence")
    @PreAuthorize("hasAuthority('staff:read')")
    public List<StaffDisciplinaryService.EvidenceResponse> evidence(@PathVariable UUID id) {
        return service.listEvidence(id);
    }

    @PostMapping("/{id}/evidence")
    @PreAuthorize(WRITE)
    public StaffDisciplinaryService.EvidenceResponse addEvidence(@PathVariable UUID id,
                                                                  @Valid @RequestBody EvidenceRequest request) {
        return service.addEvidence(id, new StaffDisciplinaryService.EvidenceRequest(
            request.title(), request.description(), request.fileReference()));
    }

    @GetMapping("/{id}/hearings")
    @PreAuthorize("hasAuthority('staff:read')")
    public List<StaffDisciplinaryService.HearingResponse> hearings(@PathVariable UUID id) {
        return service.listHearings(id);
    }

    @PostMapping("/{id}/hearings")
    @PreAuthorize(WRITE)
    public StaffDisciplinaryService.HearingResponse scheduleHearing(@PathVariable UUID id,
                                                                     @Valid @RequestBody HearingRequest request) {
        return service.scheduleHearing(id, new StaffDisciplinaryService.HearingRequest(
            request.hearingDate(), request.panelMembers(), request.outcomeNotes()));
    }

    @GetMapping("/{id}/decisions")
    @PreAuthorize("hasAuthority('staff:read')")
    public List<StaffDisciplinaryService.DecisionResponse> decisions(@PathVariable UUID id) {
        return service.listDecisions(id);
    }

    @PostMapping("/{id}/decisions")
    @PreAuthorize(WRITE)
    public StaffDisciplinaryService.DecisionResponse recordDecision(@PathVariable UUID id,
                                                                     @Valid @RequestBody DecisionRequest request) {
        return service.recordDecision(id, new StaffDisciplinaryService.DecisionRequest(
            request.sanction(), request.decisionNote(), request.appealWindowDays()));
    }

    @PostMapping("/{id}/appeal")
    @PreAuthorize(WRITE)
    public StaffDisciplinaryService.DecisionResponse fileAppeal(@PathVariable UUID id,
                                                                 @Valid @RequestBody AppealRequest request) {
        return service.fileAppeal(id, new StaffDisciplinaryService.AppealRequest(request.note()));
    }

    public record CreateCaseRequest(@NotNull UUID staffAccountId, @NotBlank @Size(max = 80) String category,
                                    @NotBlank @Size(max = 2000) String allegation, @Size(max = 60) String caseReference) {}
    public record StatusRequest(@NotBlank @Size(max = 30) String status) {}
    public record EvidenceRequest(@NotBlank @Size(max = 200) String title, @Size(max = 2000) String description,
                                  @Size(max = 500) String fileReference) {}
    public record HearingRequest(LocalDate hearingDate, @Size(max = 500) String panelMembers,
                                 @Size(max = 2000) String outcomeNotes) {}
    public record DecisionRequest(@NotBlank @Size(max = 200) String sanction, @Size(max = 2000) String decisionNote,
                                  Integer appealWindowDays) {}
    public record AppealRequest(@NotBlank @Size(max = 2000) String note) {}
}
