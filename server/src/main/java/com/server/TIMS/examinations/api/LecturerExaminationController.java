package com.server.TIMS.examinations.api;

import com.server.TIMS.examinations.application.LecturerExaminationService;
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
@RequestMapping("/examinations/me")
public class LecturerExaminationController {
    private final LecturerExaminationService examinations;

    public LecturerExaminationController(LecturerExaminationService examinations) {
        this.examinations = examinations;
    }

    @GetMapping("/dashboard-summary")
    @PreAuthorize("hasAuthority('teaching:lecturer:self:read')")
    public ExaminationDtos.LecturerDashboardSummaryResponse dashboardSummary() {
        return examinations.dashboardSummary();
    }

    @GetMapping("/offerings")
    @PreAuthorize("hasAuthority('teaching:lecturer:self:read')")
    public List<ExaminationDtos.LecturerOfferingResponse> offerings() {
        return examinations.offerings();
    }

    @GetMapping("/offerings/{offeringId}/components")
    @PreAuthorize("hasAuthority('teaching:lecturer:self:read')")
    public List<ExaminationDtos.ComponentResponse> components(@PathVariable UUID offeringId) {
        return examinations.components(offeringId);
    }

    @GetMapping("/offerings/{offeringId}/roster")
    @PreAuthorize("hasAuthority('teaching:lecturer:self:read')")
    public List<ExaminationDtos.AssignedStudentResponse> roster(@PathVariable UUID offeringId) {
        return examinations.roster(offeringId);
    }

    @GetMapping("/components/{componentId}/marks")
    @PreAuthorize("hasAuthority('teaching:lecturer:self:read')")
    public List<ExaminationDtos.MarkResponse> marks(@PathVariable UUID componentId) {
        return examinations.marks(componentId);
    }

    @PostMapping("/components/{componentId}/marks")
    @PreAuthorize("hasAuthority('teaching:lecturer:self:write')")
    public ExaminationDtos.MarkResponse recordMark(
        @PathVariable UUID componentId, @Valid @RequestBody ExaminationDtos.MarkRequest request) {
        return examinations.recordMark(componentId, request);
    }

    @PostMapping("/components/{componentId}/marks/import")
    @PreAuthorize("hasAuthority('teaching:lecturer:self:write')")
    public ExaminationDtos.MarkImportResponse importMark(
        @PathVariable UUID componentId, @Valid @RequestBody ExaminationDtos.MarkRequest request) {
        return examinations.importMark(componentId, request);
    }

    @PostMapping("/marks/{markId}/submit")
    @PreAuthorize("hasAuthority('teaching:lecturer:self:write')")
    public ExaminationDtos.MarkResponse submitMark(@PathVariable UUID markId) {
        return examinations.submitMark(markId);
    }
}
