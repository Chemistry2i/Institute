package com.server.TIMS.student.api;

import com.server.TIMS.student.application.SponsorRelationshipService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping
public class SponsorRelationshipController {
    private final SponsorRelationshipService sponsorRelationships;

    public SponsorRelationshipController(SponsorRelationshipService sponsorRelationships) {
        this.sponsorRelationships = sponsorRelationships;
    }

    @PostMapping("/students/{studentId}/sponsors")
    @PreAuthorize("hasAuthority('student:sponsor:manage')")
    public SponsorRelationshipDtos.RelationshipResponse request(
        @PathVariable UUID studentId, @Valid @RequestBody SponsorRelationshipDtos.Request request) {
        return sponsorRelationships.requestConsent(studentId, request);
    }

    @PostMapping("/students/me/sponsors")
    @PreAuthorize("hasAuthority('student:sponsor:self:manage')")
    public SponsorRelationshipDtos.RelationshipResponse requestForCurrentStudent(
        @Valid @RequestBody SponsorRelationshipDtos.Request request) {
        return sponsorRelationships.requestConsentForCurrentStudent(request);
    }

    @GetMapping("/students/{studentId}/sponsors")
    @PreAuthorize("hasAuthority('student:sponsor:manage')")
    public List<SponsorRelationshipDtos.RelationshipResponse> forStudent(@PathVariable UUID studentId) {
        return sponsorRelationships.forStudent(studentId);
    }

    @GetMapping("/students/me/sponsors")
    @PreAuthorize("hasAuthority('student:sponsor:self:manage')")
    public List<SponsorRelationshipDtos.RelationshipResponse> mySponsorRequests() {
        return sponsorRelationships.forCurrentStudent();
    }

    @PostMapping("/students/me/sponsors/{relationshipId}/decision")
    @PreAuthorize("hasAuthority('student:sponsor:self:manage')")
    public SponsorRelationshipDtos.RelationshipResponse decide(
        @PathVariable UUID relationshipId,
        @Valid @RequestBody SponsorRelationshipDtos.DecisionRequest request) {
        return sponsorRelationships.decide(relationshipId, request);
    }

    @GetMapping("/sponsors/me/students")
    @PreAuthorize("hasAuthority('student:sponsor:self:read')")
    public List<SponsorRelationshipDtos.SponsoredStudentResponse> sponsoredStudents() {
        return sponsorRelationships.forCurrentSponsor();
    }

    @GetMapping("/sponsors/me/students/{studentId}/academic-summary")
    @PreAuthorize("hasAuthority('student:sponsor:self:read')")
    public SponsorRelationshipDtos.AcademicSummaryResponse academicSummary(@PathVariable UUID studentId) {
        return sponsorRelationships.academicSummaryForCurrentSponsor(studentId);
    }

    @GetMapping("/sponsors/me/students/{studentId}/finance-summary")
    @PreAuthorize("hasAuthority('student:sponsor:self:read')")
    public SponsorRelationshipDtos.FinanceSummaryResponse financeSummary(
        @PathVariable UUID studentId, @RequestParam(defaultValue = "UGX") String currency) {
        return sponsorRelationships.financeSummaryForCurrentSponsor(studentId, currency);
    }

    @GetMapping("/sponsors/me/students/{studentId}/sponsorship-ledger")
    @PreAuthorize("hasAuthority('student:sponsor:self:read')")
    public SponsorRelationshipDtos.SponsorshipLedgerResponse sponsorshipLedger(@PathVariable UUID studentId) {
        return sponsorRelationships.sponsorshipLedgerForCurrentSponsor(studentId);
    }

    @GetMapping("/sponsors/me/students/{studentId}/attendance-summary")
    @PreAuthorize("hasAuthority('student:sponsor:self:read')")
    public StudentAttendanceDtos.Summary attendanceSummary(@PathVariable UUID studentId) {
        return sponsorRelationships.attendanceSummaryForCurrentSponsor(studentId);
    }
}
