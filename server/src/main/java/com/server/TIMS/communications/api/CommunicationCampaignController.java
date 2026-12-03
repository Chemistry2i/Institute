package com.server.TIMS.communications.api;

import com.server.TIMS.communications.application.CommunicationCampaignService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/communications/campaigns")
public class CommunicationCampaignController {
    private final CommunicationCampaignService service;

    public CommunicationCampaignController(CommunicationCampaignService service) {
        this.service = service;
    }

    @GetMapping("/audiences")
    @PreAuthorize("hasAuthority('communications:read')")
    public CommunicationCampaignDtos.AudienceResponse audiences() {
        return service.audiences();
    }

    @GetMapping
    @PreAuthorize("hasAuthority('communications:read')")
    public List<CommunicationCampaignDtos.CampaignResponse> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('communications:write')")
    public CommunicationCampaignDtos.CampaignResponse create(
        @Valid @RequestBody CommunicationCampaignDtos.DraftRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('communications:write')")
    public CommunicationCampaignDtos.CampaignResponse update(@PathVariable UUID id,
        @Valid @RequestBody CommunicationCampaignDtos.DraftRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('communications:write')")
    public CommunicationCampaignDtos.CampaignResponse submit(@PathVariable UUID id) {
        return service.submit(id);
    }

    @PostMapping("/{id}/decision")
    @PreAuthorize("hasAuthority('communications:approve')")
    public CommunicationCampaignDtos.CampaignResponse decide(@PathVariable UUID id,
        @Valid @RequestBody CommunicationCampaignDtos.DecisionRequest request) {
        return service.decide(id, request);
    }

    @PostMapping("/{id}/dispatch")
    @PreAuthorize("hasAuthority('communications:write')")
    public CommunicationCampaignDtos.CampaignResponse dispatch(@PathVariable UUID id) {
        return service.dispatch(id);
    }

    @PostMapping("/{id}/schedule")
    @PreAuthorize("hasAuthority('communications:write')")
    public CommunicationCampaignDtos.CampaignResponse schedule(@PathVariable UUID id,
        @Valid @RequestBody CommunicationCampaignDtos.ScheduleRequest request) {
        return service.schedule(id, request);
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('communications:write')")
    public CommunicationCampaignDtos.CampaignResponse cancel(@PathVariable UUID id) {
        return service.cancel(id);
    }
}
