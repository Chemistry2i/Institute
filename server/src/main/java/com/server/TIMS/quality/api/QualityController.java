package com.server.TIMS.quality.api;

import com.server.TIMS.quality.application.QualityService;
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
@RequestMapping("/quality")
public class QualityController {
    private final QualityService service;

    public QualityController(QualityService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('quality:read')")
    public QualityDtos.OverviewResponse overview() {
        return service.overview();
    }

    @GetMapping("/programmes")
    @PreAuthorize("hasAuthority('quality:read')")
    public List<QualityDtos.ProgrammeOption> programmes() {
        return service.programmeOptions();
    }

    @GetMapping("/course-offerings")
    @PreAuthorize("hasAuthority('quality:read')")
    public List<QualityDtos.CourseOfferingOption> courseOfferings() {
        return service.courseOfferingOptions();
    }

    @GetMapping("/staff")
    @PreAuthorize("hasAuthority('quality:read')")
    public List<QualityDtos.StaffOption> staff() {
        return service.staffOptions();
    }

    @GetMapping("/surveys")
    @PreAuthorize("hasAuthority('quality:read')")
    public List<QualityDtos.SurveyResponse> surveys() {
        return service.surveys();
    }

    @PostMapping("/surveys")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.SurveyResponse createSurvey(
        @Valid @RequestBody QualityDtos.SurveyCreateRequest request) {
        return service.createSurvey(request);
    }

    @PutMapping("/surveys/{surveyId}")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.SurveyResponse updateSurvey(@PathVariable UUID surveyId,
        @Valid @RequestBody QualityDtos.SurveyUpdateRequest request) {
        return service.updateSurvey(surveyId, request);
    }

    @PostMapping("/surveys/{surveyId}/open")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.SurveyResponse openSurvey(@PathVariable UUID surveyId) {
        return service.openSurvey(surveyId);
    }

    @PostMapping("/surveys/{surveyId}/close")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.SurveyResponse closeSurvey(@PathVariable UUID surveyId) {
        return service.closeSurvey(surveyId);
    }

    @PostMapping("/surveys/{surveyId}/publish")
    @PreAuthorize("hasAuthority('quality:publish')")
    public QualityDtos.SurveyResponse publishSurvey(@PathVariable UUID surveyId) {
        return service.publishSurveyResults(surveyId);
    }

    @GetMapping("/surveys/{surveyId}/results")
    @PreAuthorize("hasAuthority('quality:read')")
    public QualityDtos.SurveyResultsResponse surveyResults(@PathVariable UUID surveyId) {
        return service.surveyResults(surveyId);
    }

    @GetMapping("/programme-reviews")
    @PreAuthorize("hasAuthority('quality:read')")
    public List<QualityDtos.ProgrammeReviewResponse> programmeReviews() {
        return service.programmeReviews();
    }

    @PostMapping("/programme-reviews")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.ProgrammeReviewResponse createProgrammeReview(
        @Valid @RequestBody QualityDtos.ProgrammeReviewCreateRequest request) {
        return service.createProgrammeReview(request);
    }

    @PutMapping("/programme-reviews/{reviewId}")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.ProgrammeReviewResponse updateProgrammeReview(@PathVariable UUID reviewId,
        @Valid @RequestBody QualityDtos.ProgrammeReviewUpdateRequest request) {
        return service.updateProgrammeReview(reviewId, request);
    }

    @PostMapping("/programme-reviews/{reviewId}/submit")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.ProgrammeReviewResponse submitProgrammeReview(@PathVariable UUID reviewId) {
        return service.submitProgrammeReview(reviewId);
    }

    @PostMapping("/programme-reviews/{reviewId}/decision")
    @PreAuthorize("hasAuthority('quality:review')")
    public QualityDtos.ProgrammeReviewResponse decideProgrammeReview(@PathVariable UUID reviewId,
        @Valid @RequestBody QualityDtos.ProgrammeReviewDecisionRequest request) {
        return service.decideProgrammeReview(reviewId, request);
    }

    @PostMapping("/programme-reviews/{reviewId}/close")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.ProgrammeReviewResponse closeProgrammeReview(@PathVariable UUID reviewId) {
        return service.closeProgrammeReview(reviewId);
    }

    @GetMapping("/programme-reviews/{reviewId}/evidence")
    @PreAuthorize("hasAuthority('quality:read')")
    public List<QualityDtos.EvidenceResponse> reviewEvidence(@PathVariable UUID reviewId) {
        return service.reviewEvidence(reviewId);
    }

    @PostMapping("/programme-reviews/{reviewId}/evidence")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.EvidenceResponse addReviewEvidence(@PathVariable UUID reviewId,
        @Valid @RequestBody QualityDtos.EvidenceRequest request) {
        return service.addReviewEvidence(reviewId, request);
    }

    @GetMapping("/improvement-actions")
    @PreAuthorize("hasAuthority('quality:read')")
    public List<QualityDtos.ImprovementActionResponse> improvementActions() {
        return service.improvementActions();
    }

    @PostMapping("/improvement-actions")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.ImprovementActionResponse createImprovementAction(
        @Valid @RequestBody QualityDtos.ImprovementActionCreateRequest request) {
        return service.createImprovementAction(request);
    }

    @PutMapping("/improvement-actions/{actionId}")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.ImprovementActionResponse updateImprovementAction(@PathVariable UUID actionId,
        @Valid @RequestBody QualityDtos.ImprovementActionUpdateRequest request) {
        return service.updateImprovementAction(actionId, request);
    }

    @PatchMapping("/improvement-actions/{actionId}/progress")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.ImprovementActionResponse updateActionProgress(@PathVariable UUID actionId,
        @Valid @RequestBody QualityDtos.ActionProgressRequest request) {
        return service.updateActionProgress(actionId, request);
    }

    @PatchMapping("/improvement-actions/{actionId}/verification")
    @PreAuthorize("hasAuthority('quality:review')")
    public QualityDtos.ImprovementActionResponse verifyImprovementAction(@PathVariable UUID actionId,
        @Valid @RequestBody QualityDtos.ActionVerificationRequest request) {
        return service.verifyImprovementAction(actionId, request);
    }

    @PostMapping("/improvement-actions/{actionId}/cancel")
    @PreAuthorize("hasAuthority('quality:manage')")
    public QualityDtos.ImprovementActionResponse cancelImprovementAction(@PathVariable UUID actionId) {
        return service.cancelImprovementAction(actionId);
    }

    @GetMapping("/student/surveys")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<QualityDtos.StudentSurveyResponse> studentSurveys() {
        return service.studentSurveys();
    }

    @PostMapping("/student/surveys/{surveyId}/responses")
    @PreAuthorize("hasAuthority('student:self:quality:write')")
    public QualityDtos.SurveySubmissionResponse submitSurveyResponse(@PathVariable UUID surveyId,
        @Valid @RequestBody QualityDtos.SurveySubmissionRequest request) {
        return service.submitSurveyResponse(surveyId, request);
    }
}
