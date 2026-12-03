package com.server.TIMS.scholarship.api;

import com.server.TIMS.scholarship.application.ScholarshipService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/scholarships")
public class ScholarshipController {
    private final ScholarshipService service;

    public ScholarshipController(ScholarshipService service) {
        this.service = service;
    }

    @GetMapping("/programs")
    @PreAuthorize("hasAuthority('scholarships:read')")
    public List<ScholarshipDtos.ProgramResponse> programs() {
        return service.programs();
    }

    @PostMapping("/programs")
    @PreAuthorize("hasAuthority('scholarships:write')")
    public ScholarshipDtos.ProgramResponse createProgram(@Valid @RequestBody ScholarshipDtos.ProgramRequest request) {
        return service.createProgram(request);
    }

    @PutMapping("/programs/{programId}")
    @PreAuthorize("hasAuthority('scholarships:write')")
    public ScholarshipDtos.ProgramResponse updateProgram(@PathVariable UUID programId,
        @Valid @RequestBody ScholarshipDtos.ProgramRequest request) {
        return service.updateProgram(programId, request);
    }

    @PatchMapping("/programs/{programId}/active")
    @PreAuthorize("hasAuthority('scholarships:write')")
    public ScholarshipDtos.ProgramResponse changeProgramActive(@PathVariable UUID programId,
        @Valid @RequestBody ScholarshipDtos.ActiveRequest request) {
        return service.changeProgramActive(programId, request.active());
    }

    @GetMapping("/applications")
    @PreAuthorize("hasAuthority('scholarships:read')")
    public List<ScholarshipDtos.ApplicationResponse> applications(@RequestParam(required = false) UUID programId) {
        return service.applications(programId);
    }

    @PostMapping("/applications")
    @PreAuthorize("hasAuthority('scholarships:write')")
    public ScholarshipDtos.ApplicationResponse createApplication(
        @Valid @RequestBody ScholarshipDtos.ApplicationRequest request) {
        return service.createApplication(request);
    }

    @PatchMapping("/applications/{applicationId}/review")
    @PreAuthorize("hasAuthority('scholarships:write')")
    public ScholarshipDtos.ApplicationResponse startReview(@PathVariable UUID applicationId) {
        return service.startReview(applicationId);
    }

    @PatchMapping("/applications/{applicationId}/decision")
    @PreAuthorize("hasAuthority('scholarships:approve')")
    public ScholarshipDtos.ApplicationResponse decide(@PathVariable UUID applicationId,
        @Valid @RequestBody ScholarshipDtos.ReviewDecisionRequest request) {
        return service.decide(applicationId, request);
    }
}
