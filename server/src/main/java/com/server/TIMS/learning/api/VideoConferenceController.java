package com.server.TIMS.learning.api;

import com.server.TIMS.learning.application.VideoConferenceService;
import jakarta.validation.Valid;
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
@RequestMapping("/learning/video-sessions")
public class VideoConferenceController {
    private final VideoConferenceService service;

    public VideoConferenceController(VideoConferenceService service) { this.service = service; }

    @PostMapping @PreAuthorize("isAuthenticated()")
    public VideoConferenceService.SessionResponse create(@Valid @RequestBody VideoConferenceService.CreateSessionRequest request) {
        return service.create(request);
    }

    @GetMapping @PreAuthorize("isAuthenticated()")
    public List<VideoConferenceService.SessionResponse> list(@RequestParam(required = false) UUID offeringId) {
        return offeringId == null ? service.listAll() : service.listByOffering(offeringId);
    }

    @GetMapping("/upcoming") @PreAuthorize("isAuthenticated()")
    public List<VideoConferenceService.SessionResponse> upcoming() { return service.upcoming(); }

    @PatchMapping("/{id}/cancel") @PreAuthorize("isAuthenticated()")
    public VideoConferenceService.SessionResponse cancel(@PathVariable UUID id) { return service.cancel(id); }

    @PatchMapping("/{id}/recording") @PreAuthorize("isAuthenticated()")
    public VideoConferenceService.SessionResponse recording(@PathVariable UUID id,
                                                            @Valid @RequestBody VideoConferenceService.RecordingRequest request) {
        return service.attachRecording(id, request);
    }
}
