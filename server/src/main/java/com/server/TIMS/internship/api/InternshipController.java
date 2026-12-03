package com.server.TIMS.internship.api;

import com.server.TIMS.internship.application.InternshipService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/internship")
public class InternshipController {
    private final InternshipService service;

    public InternshipController(InternshipService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('internship:read')")
    public InternshipDtos.OverviewResponse overview() {
        return service.overview();
    }

    @GetMapping("/hosts")
    @PreAuthorize("hasAuthority('internship:read')")
    public List<InternshipDtos.HostResponse> hosts() {
        return service.hosts(false);
    }

    @PostMapping("/hosts")
    @PreAuthorize("hasAuthority('internship:manage')")
    public InternshipDtos.HostResponse createHost(@Valid @RequestBody InternshipDtos.HostRequest request) {
        return service.createHost(request);
    }

    @PutMapping("/hosts/{hostId}")
    @PreAuthorize("hasAuthority('internship:manage')")
    public InternshipDtos.HostResponse updateHost(@PathVariable UUID hostId,
        @Valid @RequestBody InternshipDtos.HostRequest request) {
        return service.updateHost(hostId, request);
    }

    @GetMapping("/supervisors")
    @PreAuthorize("hasAuthority('internship:read')")
    public List<InternshipDtos.SupervisorOption> supervisors() {
        return service.supervisors();
    }

    @GetMapping("/periods")
    @PreAuthorize("hasAuthority('internship:read')")
    public List<InternshipDtos.AcademicPeriodOption> periods() {
        return service.activePeriods();
    }

    @GetMapping("/placements")
    @PreAuthorize("hasAnyAuthority('internship:read','internship:manage','internship:supervise')")
    public List<InternshipDtos.PlacementResponse> placements() {
        return service.placements();
    }

    @PostMapping("/placements")
    @PreAuthorize("hasAuthority('internship:manage')")
    public InternshipDtos.PlacementResponse createPlacement(
        @Valid @RequestBody InternshipDtos.PlacementRequest request) {
        return service.createPlacement(request);
    }

    @PutMapping("/placements/{placementId}")
    @PreAuthorize("hasAuthority('internship:manage')")
    public InternshipDtos.PlacementResponse updatePlacement(@PathVariable UUID placementId,
        @Valid @RequestBody InternshipDtos.PlacementRequest request) {
        return service.updatePlacement(placementId, request);
    }

    @PutMapping("/placements/{placementId}/supervisor")
    @PreAuthorize("hasAuthority('internship:manage')")
    public InternshipDtos.PlacementResponse assignPlacementSupervisor(@PathVariable UUID placementId,
        @Valid @RequestBody InternshipDtos.SupervisorRequest request) {
        return service.assignPlacementSupervisor(placementId, request);
    }

    @PatchMapping("/placements/{placementId}/decision")
    @PreAuthorize("hasAuthority('internship:review')")
    public InternshipDtos.PlacementResponse decidePlacement(@PathVariable UUID placementId,
        @Valid @RequestBody InternshipDtos.PlacementDecisionRequest request) {
        return service.decidePlacement(placementId, request);
    }

    @PatchMapping("/placements/{placementId}/status")
    @PreAuthorize("hasAuthority('internship:manage')")
    public InternshipDtos.PlacementResponse changePlacementStatus(@PathVariable UUID placementId,
        @Valid @RequestBody InternshipDtos.PlacementStatusRequest request) {
        return service.changePlacementStatus(placementId, request);
    }

    @GetMapping("/placements/{placementId}/logbook")
    @PreAuthorize("hasAnyAuthority('internship:manage','internship:supervise')")
    public List<InternshipDtos.LogbookResponse> logbook(@PathVariable UUID placementId) {
        return service.logbook(placementId);
    }

    @GetMapping("/logbook")
    @PreAuthorize("hasAnyAuthority('internship:manage','internship:supervise')")
    public List<InternshipDtos.LogbookResponse> logbooks() {
        return service.logbooks();
    }

    @PatchMapping("/logbook/{entryId}/review")
    @PreAuthorize("hasAuthority('internship:review')")
    public InternshipDtos.LogbookResponse reviewLogbookEntry(@PathVariable UUID entryId,
        @Valid @RequestBody InternshipDtos.LogbookReviewRequest request) {
        return service.reviewLogbookEntry(entryId, request);
    }

    @GetMapping("/research")
    @PreAuthorize("hasAnyAuthority('internship:read','internship:manage','internship:supervise','internship:ethics')")
    public List<InternshipDtos.ResearchProjectResponse> researchProjects() {
        return service.researchProjects();
    }

    @PutMapping("/research/{projectId}/supervisor")
    @PreAuthorize("hasAuthority('internship:manage')")
    public InternshipDtos.ResearchProjectResponse assignResearchSupervisor(@PathVariable UUID projectId,
        @Valid @RequestBody InternshipDtos.ResearchSupervisorRequest request) {
        return service.assignResearchSupervisor(projectId, request);
    }

    @PatchMapping("/research/{projectId}/review")
    @PreAuthorize("hasAuthority('internship:review')")
    public InternshipDtos.ResearchProjectResponse reviewResearchProject(@PathVariable UUID projectId,
        @Valid @RequestBody InternshipDtos.ResearchReviewRequest request) {
        return service.reviewResearchProject(projectId, request);
    }

    @PatchMapping("/research/{projectId}/ethics")
    @PreAuthorize("hasAuthority('internship:ethics')")
    public InternshipDtos.ResearchProjectResponse decideEthics(@PathVariable UUID projectId,
        @Valid @RequestBody InternshipDtos.EthicsDecisionRequest request) {
        return service.decideEthics(projectId, request);
    }

    @PatchMapping("/research/{projectId}/status")
    @PreAuthorize("hasAnyAuthority('internship:manage','internship:supervise')")
    public InternshipDtos.ResearchProjectResponse changeResearchStatus(@PathVariable UUID projectId,
        @Valid @RequestBody InternshipDtos.ResearchStatusRequest request) {
        return service.changeResearchStatus(projectId, request);
    }

    @GetMapping("/research/{projectId}/milestones")
    @PreAuthorize("hasAnyAuthority('internship:manage','internship:supervise','internship:ethics')")
    public List<InternshipDtos.ResearchMilestoneResponse> milestones(@PathVariable UUID projectId) {
        return service.milestones(projectId);
    }

    @PostMapping("/research/{projectId}/milestones")
    @PreAuthorize("hasAnyAuthority('internship:manage','internship:supervise')")
    public InternshipDtos.ResearchMilestoneResponse createMilestone(@PathVariable UUID projectId,
        @Valid @RequestBody InternshipDtos.MilestoneRequest request) {
        return service.createMilestone(projectId, request);
    }

    @PutMapping("/milestones/{milestoneId}")
    @PreAuthorize("hasAnyAuthority('internship:manage','internship:supervise')")
    public InternshipDtos.ResearchMilestoneResponse updateMilestone(@PathVariable UUID milestoneId,
        @Valid @RequestBody InternshipDtos.MilestoneRequest request) {
        return service.updateMilestone(milestoneId, request);
    }

    @GetMapping("/student/hosts")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<InternshipDtos.HostResponse> studentHosts() {
        return service.studentHosts();
    }

    @GetMapping("/student/periods")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<InternshipDtos.AcademicPeriodOption> studentPeriods() {
        return service.studentPeriods();
    }

    @GetMapping("/student/placements")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<InternshipDtos.PlacementResponse> studentPlacements() {
        return service.studentPlacements();
    }

    @PostMapping("/student/placements")
    @PreAuthorize("hasAuthority('student:self:internship:write')")
    public InternshipDtos.PlacementResponse createStudentPlacement(
        @Valid @RequestBody InternshipDtos.StudentPlacementRequest request) {
        return service.createStudentPlacement(request);
    }

    @PostMapping("/student/placements/{placementId}/withdraw")
    @PreAuthorize("hasAuthority('student:self:internship:write')")
    public ResponseEntity<Void> withdrawStudentPlacement(@PathVariable UUID placementId) {
        service.withdrawStudentPlacement(placementId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/student/placements/{placementId}/logbook")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<InternshipDtos.LogbookResponse> studentLogbook(@PathVariable UUID placementId) {
        return service.studentLogbook(placementId);
    }

    @PostMapping("/student/placements/{placementId}/logbook")
    @PreAuthorize("hasAuthority('student:self:internship:write')")
    public InternshipDtos.LogbookResponse createLogbookEntry(@PathVariable UUID placementId,
        @Valid @RequestBody InternshipDtos.LogbookRequest request) {
        return service.createLogbookEntry(placementId, request);
    }

    @PutMapping("/student/logbook/{entryId}")
    @PreAuthorize("hasAuthority('student:self:internship:write')")
    public InternshipDtos.LogbookResponse resubmitLogbookEntry(@PathVariable UUID entryId,
        @Valid @RequestBody InternshipDtos.LogbookRequest request) {
        return service.resubmitLogbookEntry(entryId, request);
    }

    @GetMapping("/student/research")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<InternshipDtos.ResearchProjectResponse> studentResearchProjects() {
        return service.studentResearchProjects();
    }

    @PostMapping("/student/research")
    @PreAuthorize("hasAuthority('student:self:internship:write')")
    public InternshipDtos.ResearchProjectResponse createResearchProject(
        @Valid @RequestBody InternshipDtos.ResearchProjectRequest request) {
        return service.createResearchProject(request);
    }
}
