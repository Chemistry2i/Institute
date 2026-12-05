package com.server.TIMS.learning.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMax;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class LearningExtensionsDtos {
    private LearningExtensionsDtos() {}

    public record QuestionRequest(@NotBlank @Size(max = 2000) String prompt,
                                  @NotBlank @Pattern(regexp = "MULTIPLE_CHOICE|TRUE_FALSE")
                                  String questionType,
                                  @NotNull @Size(min = 2, max = 10) List<@NotBlank @Size(max = 300) String> options,
                                  @NotBlank @Size(max = 500) String correctAnswer,
                                  @NotNull @DecimalMin("0.01") @Digits(integer = 6, fraction = 2)
                                  BigDecimal points) {}
    public record QuizRequest(@NotNull UUID offeringId, @NotBlank @Size(max = 180) String title,
                              @Size(max = 2000) String instructions, @NotNull Instant opensAt,
                              @NotNull Instant closesAt, @Min(1) @Max(600) int timeLimitMinutes,
                              @Min(1) @Max(20) int maximumAttempts, boolean published,
                              @NotNull @Size(min = 1, max = 100) List<@Valid QuestionRequest> questions) {}
    public record QuizAnswerRequest(@NotNull Map<UUID, @NotBlank @Size(max = 1000) String> answers) {}
    public record RubricCriterionRequest(@NotBlank @Size(max = 180) String title,
                                         @Size(max = 1000) String description,
                                         @NotNull @DecimalMin("0.01") @Digits(integer = 6, fraction = 2)
                                         BigDecimal maximumPoints) {}
    public record RubricScoreRequest(@NotNull Map<UUID, @NotNull @DecimalMin("0.00")
        @Digits(integer = 6, fraction = 2) BigDecimal> scores,
        @Size(max = 1000) String feedback) {}
    public record AnnouncementRequest(@NotNull UUID offeringId, @NotBlank @Size(max = 180) String title,
                                      @NotBlank @Size(max = 4000) String body) {}
    public record ThreadRequest(@NotNull UUID offeringId, @NotBlank @Size(max = 180) String title,
                                @NotBlank @Size(max = 4000) String body) {}
    public record ForumPostRequest(@NotBlank @Size(max = 4000) String body, UUID parentPostId) {}
    public record IntegrationRequest(@NotNull UUID offeringId,
                                     @NotBlank @Pattern(regexp = "SCORM|LTI|VIDEO") String integrationType,
                                     @NotBlank @Size(max = 180) String title,
                                     @NotBlank @Size(max = 1000)
                                     @Pattern(regexp = "https://.+") String launchUrl,
                                     @Size(max = 4000) String configurationJson, boolean enabled) {}
    public record GradebookSyncRequest(@NotNull UUID offeringId,
                                       @NotNull @DecimalMin("0.01") @Digits(integer = 3, fraction = 2)
                                       BigDecimal assessmentWeight) {}
    public record PlagiarismWebhookRequest(@NotNull UUID submissionId, @NotBlank @Size(max = 80) String provider,
                                           @Size(max = 180) String providerReference,
                                           @NotNull @DecimalMin("0.00") @Digits(integer = 3, fraction = 2)
                                           BigDecimal similarityPercent) {}
    public record PlagiarismResponse(UUID id, UUID submissionId, String provider, String providerReference,
                                     BigDecimal similarityPercent, Instant receivedAt) {}
    public record AnnouncementResponse(UUID id, UUID offeringId, String title, String body,
                                       Instant publishedAt, boolean read) {}
    public record ForumThreadResponse(UUID id, UUID offeringId, String title, UUID createdBy,
                                      Instant createdAt, boolean locked, List<Map<String, Object>> posts) {}
    public record QuizAttemptResponse(UUID attemptId, UUID quizId, int attemptNumber, Instant startedAt,
                                      Instant submittedAt, BigDecimal score, String status) {}
    public record StudentQuizResponse(UUID id, String title, String instructions, Instant opensAt,
                                      Instant closesAt, int timeLimitMinutes, int attemptsRemaining,
                                      List<Map<String, Object>> questions) {}
    public record StudentIntegrationResponse(UUID id, UUID offeringId, String integrationType,
                                             String title, String launchUrl, String launchEndpoint,
                                             String launchMethod) {}
    public record IntegrationAttendanceWebhookRequest(@NotNull UUID integrationId,
        @NotNull UUID studentId, @NotBlank @Size(max = 180)
        @Pattern(regexp = "[A-Za-z0-9._:-]{1,180}") String eventReference,
        @Min(1) @Max(1440) int attendedMinutes) {}
    public record IntegrationAttendanceResponse(UUID integrationId, UUID studentId,
        String eventReference, int attendedMinutes, Instant receivedAt) {}
    public record IntegrationLaunchResponse(UUID integrationId, String integrationType, String launchUrl,
        String method, Map<String, String> formFields, String sessionToken, String runtimeEndpoint,
        Instant expiresAt) {}
    public record VideoLaunchTicketRequest(@NotBlank @Size(min = 32, max = 128) String ticket) {}
    public record ScormRuntimeRequest(
        @Pattern(regexp = "not attempted|incomplete|completed|passed|failed|browsed") String lessonStatus,
        @DecimalMin("0.00") @DecimalMax("100.00") @Digits(integer = 3, fraction = 2) BigDecimal score,
        @Size(max = 64000) String suspendData,
        @Pattern(regexp = "[0-9]{4}:[0-9]{2}:[0-9]{2}(\\.[0-9]{1,2})?") String totalTime) {}
    public record ScormRuntimeResponse(UUID integrationId, String lessonStatus, BigDecimal score,
        String suspendData, String totalTime, Instant startedAt, Instant expiresAt) {}
    public record GradebookSyncResponse(UUID componentId, int updatedMarks, int skippedMarks,
                                        int studentsWithGradedCoursework) {}
}
