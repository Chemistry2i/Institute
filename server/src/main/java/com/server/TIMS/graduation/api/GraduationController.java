package com.server.TIMS.graduation.api;

import com.server.TIMS.graduation.application.GraduationService;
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
@RequestMapping("/graduation")
public class GraduationController {
    private final GraduationService service;

    public GraduationController(GraduationService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('graduation:read')")
    public GraduationDtos.OverviewResponse overview() {
        return service.overview();
    }

    @GetMapping("/candidates")
    @PreAuthorize("hasAuthority('graduation:read')")
    public List<GraduationDtos.CandidateResponse> candidates() {
        return service.candidates();
    }

    @PostMapping("/candidates")
    @PreAuthorize("hasAuthority('graduation:manage')")
    public GraduationDtos.CandidateResponse createCandidate(
        @Valid @RequestBody GraduationDtos.CandidateCreateRequest request) {
        return service.createCandidate(request);
    }

    @PatchMapping("/candidates/{candidateId}/academic-clearance")
    @PreAuthorize("hasAuthority('graduation:manage')")
    public GraduationDtos.CandidateResponse updateAcademicClearance(@PathVariable UUID candidateId,
        @Valid @RequestBody GraduationDtos.AcademicClearanceRequest request) {
        return service.updateAcademicClearance(candidateId, request);
    }

    @GetMapping("/candidates/{candidateId}/department-clearances")
    @PreAuthorize("hasAuthority('graduation:read')")
    public List<GraduationDtos.DepartmentClearanceResponse> departmentClearances(@PathVariable UUID candidateId) {
        return service.departmentClearances(candidateId);
    }

    @PutMapping("/candidates/{candidateId}/department-clearances")
    @PreAuthorize("hasAuthority('graduation:manage')")
    public List<GraduationDtos.DepartmentClearanceResponse> updateDepartmentClearance(
        @PathVariable UUID candidateId,
        @Valid @RequestBody GraduationDtos.DepartmentClearanceRequest request) {
        return service.updateDepartmentClearance(candidateId, request);
    }

    @PutMapping("/candidates/{candidateId}/ceremony")
    @PreAuthorize("hasAuthority('graduation:manage')")
    public GraduationDtos.CandidateResponse assignCeremony(@PathVariable UUID candidateId,
        @Valid @RequestBody GraduationDtos.CandidateCeremonyRequest request) {
        return service.assignCeremony(candidateId, request);
    }

    @PostMapping("/candidates/{candidateId}/graduate")
    @PreAuthorize("hasAuthority('graduation:manage')")
    public GraduationDtos.CandidateResponse graduate(@PathVariable UUID candidateId) {
        return service.requestGraduation(candidateId);
    }

    @GetMapping("/ceremonies")
    @PreAuthorize("hasAuthority('graduation:read')")
    public List<GraduationDtos.CeremonyResponse> ceremonies() {
        return service.ceremonies();
    }

    @PostMapping("/ceremonies")
    @PreAuthorize("hasAuthority('graduation:manage')")
    public GraduationDtos.CeremonyResponse createCeremony(
        @Valid @RequestBody GraduationDtos.CeremonyRequest request) {
        return service.createCeremony(request);
    }

    @PutMapping("/ceremonies/{ceremonyId}")
    @PreAuthorize("hasAuthority('graduation:manage')")
    public GraduationDtos.CeremonyResponse updateCeremony(@PathVariable UUID ceremonyId,
        @Valid @RequestBody GraduationDtos.CeremonyUpdateRequest request) {
        return service.updateCeremony(ceremonyId, request);
    }

    @GetMapping("/alumni")
    @PreAuthorize("hasAnyAuthority('graduation:read','graduation:alumni:manage')")
    public List<GraduationDtos.AlumniResponse> alumni() {
        return service.alumni();
    }

    @GetMapping("/alumni/me")
    @PreAuthorize("hasAuthority('student:self:profile:read')")
    public GraduationDtos.AlumniResponse myAlumniProfile() {
        return service.myAlumniProfile();
    }

    @PutMapping("/alumni/me")
    @PreAuthorize("hasAuthority('student:self:profile:write')")
    public GraduationDtos.AlumniResponse updateMyAlumniProfile(
        @Valid @RequestBody GraduationDtos.AlumniUpdateRequest request) {
        return service.updateMyAlumniProfile(request);
    }

    @PostMapping("/alumni")
    @PreAuthorize("hasAnyAuthority('graduation:manage','graduation:alumni:manage')")
    public GraduationDtos.AlumniResponse createAlumni(
        @Valid @RequestBody GraduationDtos.AlumniCreateRequest request) {
        return service.createAlumni(request);
    }

    @PutMapping("/alumni/{alumniId}")
    @PreAuthorize("hasAnyAuthority('graduation:manage','graduation:alumni:manage')")
    public GraduationDtos.AlumniResponse updateAlumni(@PathVariable UUID alumniId,
        @Valid @RequestBody GraduationDtos.AlumniUpdateRequest request) {
        return service.updateAlumni(alumniId, request);
    }

    @GetMapping("/alumni/{alumniId}/engagements")
    @PreAuthorize("hasAnyAuthority('graduation:read','graduation:alumni:manage')")
    public List<GraduationDtos.EngagementResponse> engagements(@PathVariable UUID alumniId) {
        return service.engagements(alumniId);
    }

    @PostMapping("/alumni/{alumniId}/engagements")
    @PreAuthorize("hasAnyAuthority('graduation:manage','graduation:alumni:manage')")
    public GraduationDtos.EngagementResponse createEngagement(@PathVariable UUID alumniId,
        @Valid @RequestBody GraduationDtos.EngagementRequest request) {
        return service.createEngagement(alumniId, request);
    }
}
