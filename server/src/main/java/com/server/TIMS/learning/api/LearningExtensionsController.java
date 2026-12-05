package com.server.TIMS.learning.api;

import com.server.TIMS.learning.application.LearningExtensionsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/learning")
public class LearningExtensionsController {
    private final LearningExtensionsService service;

    public LearningExtensionsController(LearningExtensionsService service) {
        this.service = service;
    }

    @PostMapping("/quizzes")
    @PreAuthorize("hasAnyAuthority('learning:write','learning:manage')")
    public Map<String, UUID> createQuiz(@Valid @RequestBody LearningExtensionsDtos.QuizRequest request) {
        return Map.of("id", service.createQuiz(request));
    }

    @GetMapping("/student/quizzes")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<Map<String, Object>> studentQuizzes() {
        return service.quizzesForStudent();
    }

    @GetMapping("/student/quizzes/{quizId}")
    @PreAuthorize("hasAuthority('student:self:read')")
    public LearningExtensionsDtos.StudentQuizResponse studentQuiz(@PathVariable UUID quizId) {
        return service.studentQuiz(quizId);
    }

    @PostMapping("/student/quizzes/{quizId}/attempts")
    @PreAuthorize("hasAuthority('student:self:learning:write')")
    public LearningExtensionsDtos.QuizAttemptResponse startQuiz(@PathVariable UUID quizId) {
        return service.startQuiz(quizId);
    }

    @PostMapping("/student/quiz-attempts/{attemptId}/submit")
    @PreAuthorize("hasAuthority('student:self:learning:write')")
    public LearningExtensionsDtos.QuizAttemptResponse submitQuiz(@PathVariable UUID attemptId,
        @Valid @RequestBody LearningExtensionsDtos.QuizAnswerRequest request) {
        return service.submitQuiz(attemptId, request);
    }

    @PostMapping("/assignments/{assignmentId}/rubric")
    @PreAuthorize("hasAnyAuthority('learning:grade','learning:manage')")
    public List<Map<String, Object>> createRubric(@PathVariable UUID assignmentId,
        @Valid @RequestBody RubricRequest request) {
        return service.createRubric(assignmentId, request.criteria());
    }

    @PostMapping("/submissions/{submissionId}/rubric-grade")
    @PreAuthorize("hasAnyAuthority('learning:grade','learning:manage')")
    public Map<String, BigDecimal> gradeWithRubric(@PathVariable UUID submissionId,
        @Valid @RequestBody LearningExtensionsDtos.RubricScoreRequest request) {
        return Map.of("score", service.gradeWithRubric(submissionId, request));
    }

    @PostMapping("/gradebook/sync")
    @PreAuthorize("hasAnyAuthority('learning:grade','learning:manage')")
    public LearningExtensionsDtos.GradebookSyncResponse syncGradebook(
        @Valid @RequestBody LearningExtensionsDtos.GradebookSyncRequest request) {
        return service.syncGradebook(request);
    }

    @PostMapping("/announcements")
    @PreAuthorize("hasAnyAuthority('learning:write','learning:manage')")
    public Map<String, UUID> createAnnouncement(@Valid @RequestBody LearningExtensionsDtos.AnnouncementRequest request) {
        return Map.of("id", service.createAnnouncement(request));
    }

    @GetMapping("/student/announcements")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<LearningExtensionsDtos.AnnouncementResponse> announcements() {
        return service.announcements();
    }

    @PostMapping("/student/announcements/{announcementId}/read")
    @PreAuthorize("hasAuthority('student:self:read')")
    public void markAnnouncementRead(@PathVariable UUID announcementId) {
        service.markAnnouncementRead(announcementId);
    }

    @PostMapping("/student/forums")
    @PreAuthorize("hasAuthority('student:self:learning:write')")
    public Map<String, UUID> createForumThread(@Valid @RequestBody LearningExtensionsDtos.ThreadRequest request) {
        return Map.of("id", service.createForumThread(request));
    }

    @GetMapping("/student/forums")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<LearningExtensionsDtos.ForumThreadResponse> forumThreads(@RequestParam UUID offeringId) {
        return service.forumThreads(offeringId);
    }

    @PostMapping("/student/forums/{threadId}/posts")
    @PreAuthorize("hasAuthority('student:self:learning:write')")
    public Map<String, UUID> replyToForumThread(@PathVariable UUID threadId,
        @Valid @RequestBody LearningExtensionsDtos.ForumPostRequest request) {
        return Map.of("id", service.replyToForumThread(threadId, request));
    }

    @PostMapping("/integrations")
    @PreAuthorize("hasAnyAuthority('learning:write','learning:manage')")
    public Map<String, UUID> createIntegration(
        @Valid @RequestBody LearningExtensionsDtos.IntegrationRequest request) {
        return Map.of("id", service.createIntegration(request));
    }

    @GetMapping("/student/integrations")
    @PreAuthorize("hasAuthority('student:self:read')")
    public List<LearningExtensionsDtos.StudentIntegrationResponse> studentIntegrations() {
        return service.studentIntegrations();
    }

    @PostMapping("/student/integrations/{integrationId}/launch")
    @PreAuthorize("hasAuthority('student:self:learning:write')")
    public LearningExtensionsDtos.IntegrationLaunchResponse launchIntegration(
        @PathVariable UUID integrationId) {
        return service.launchStudentIntegration(integrationId);
    }

    @PostMapping("/webhooks/integration-launch/{institutionId}/exchange")
    public Map<String, Object> exchangeVideoLaunchTicket(@PathVariable UUID institutionId,
        @Valid @RequestBody LearningExtensionsDtos.VideoLaunchTicketRequest request) {
        return service.exchangeVideoLaunchTicket(institutionId, request.ticket());
    }

    @GetMapping("/student/integrations/{integrationId}/scorm-runtime")
    @PreAuthorize("hasAuthority('student:self:read')")
    public LearningExtensionsDtos.ScormRuntimeResponse readScormRuntime(@PathVariable UUID integrationId,
        @RequestHeader("X-SCORM-Session-Token") String sessionToken) {
        return service.readScormRuntime(integrationId, sessionToken);
    }

    @PutMapping("/student/integrations/{integrationId}/scorm-runtime")
    @PreAuthorize("hasAuthority('student:self:learning:write')")
    public LearningExtensionsDtos.ScormRuntimeResponse commitScormRuntime(@PathVariable UUID integrationId,
        @RequestHeader("X-SCORM-Session-Token") String sessionToken,
        @Valid @RequestBody LearningExtensionsDtos.ScormRuntimeRequest request) {
        return service.commitScormRuntime(integrationId, sessionToken, request);
    }

    @GetMapping("/lti/jwks")
    public Map<String, Object> ltiJwks() {
        return service.ltiJwks();
    }

    @GetMapping("/integrations/{integrationId}/attendance")
    @PreAuthorize("hasAnyAuthority('learning:grade','learning:manage')")
    public List<LearningExtensionsDtos.IntegrationAttendanceResponse> integrationAttendance(
        @PathVariable UUID integrationId) {
        return service.integrationAttendance(integrationId);
    }

    @PostMapping("/webhooks/integration-attendance/{institutionId}")
    public LearningExtensionsDtos.IntegrationAttendanceResponse integrationAttendanceWebhook(
        @PathVariable UUID institutionId,
        @RequestHeader("X-Webhook-Signature") @Size(max = 128) String signature,
        @Valid @RequestBody LearningExtensionsDtos.IntegrationAttendanceWebhookRequest request) {
        return service.acceptIntegrationAttendance(institutionId, request, signature);
    }

    @PostMapping("/webhooks/plagiarism/{institutionId}")
    public LearningExtensionsDtos.PlagiarismResponse plagiarismWebhook(@PathVariable UUID institutionId,
        @RequestHeader("X-Webhook-Signature") @Size(max = 128) String signature,
        @Valid @RequestBody LearningExtensionsDtos.PlagiarismWebhookRequest request) {
        return service.acceptPlagiarismWebhook(institutionId, request, signature);
    }

    public record RubricRequest(@NotNull @Size(min = 1, max = 50) @Valid
                                List<LearningExtensionsDtos.RubricCriterionRequest> criteria) {}
}
