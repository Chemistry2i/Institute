package com.server.TIMS.quality.api;

import com.server.TIMS.quality.domain.QualityActionPriority;
import com.server.TIMS.quality.domain.QualityActionStatus;
import com.server.TIMS.quality.domain.QualityProgrammeReviewStatus;
import com.server.TIMS.quality.domain.QualityQuestionType;
import com.server.TIMS.quality.domain.QualitySurveyStatus;
import com.server.TIMS.quality.domain.QualitySurveyType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class QualityDtos {
    private QualityDtos() {}

    public record QuestionRequest(@NotBlank @Size(max = 500) String prompt,
                                  @NotNull QualityQuestionType type) {}

    public record SurveyCreateRequest(@NotBlank @Size(max = 180) String title,
                                      @Size(max = 2000) String description,
                                      @NotNull QualitySurveyType type,
                                      UUID courseOfferingId, UUID programmeId,
                                      @NotNull LocalDate opensOn, @NotNull LocalDate closesOn,
                                      @NotEmpty @Size(max = 20) List<@Valid QuestionRequest> questions) {}

    public record SurveyUpdateRequest(@NotBlank @Size(max = 180) String title,
                                      @Size(max = 2000) String description,
                                      UUID courseOfferingId, UUID programmeId,
                                      @NotNull LocalDate opensOn, @NotNull LocalDate closesOn,
                                      @NotEmpty @Size(max = 20) List<@Valid QuestionRequest> questions) {}

    public record SurveyResponse(UUID id, String title, String description, QualitySurveyType type,
                                 UUID courseOfferingId, String courseCode, String courseTitle,
                                 String academicYear, String semester, UUID programmeId,
                                 String programmeName, LocalDate opensOn, LocalDate closesOn,
                                 QualitySurveyStatus status, int questionCount, long responseCount,
                                 long eligibleParticipants, int responseRatePercent,
                                 Instant openedAt, Instant publishedAt, Instant closedAt, Instant createdAt,
                                 Instant updatedAt, List<QuestionResponse> questions) {}

    public record QuestionResponse(UUID id, int sortOrder, String prompt, QualityQuestionType type) {}

    public record StudentSurveyResponse(UUID id, String title, String description, QualitySurveyType type,
                                        String courseCode, String courseTitle, String academicYear,
                                        String semester, LocalDate closesOn, boolean submitted,
                                        List<QuestionResponse> questions) {}

    public record AnswerRequest(@NotNull UUID questionId, @Size(max = 1500) String answer) {}

    public record SurveySubmissionRequest(@NotEmpty @Size(max = 20)
                                          List<@Valid AnswerRequest> answers) {}

    public record SurveySubmissionResponse(UUID surveyId, Instant submittedAt) {}

    public record QuestionResult(UUID questionId, String prompt, QualityQuestionType type,
                                 long answerCount, BigDecimal averageRating, List<String> comments) {}

    public record SurveyResultsResponse(UUID surveyId, String title, long responseCount,
                                        boolean resultsSuppressed, List<QuestionResult> questions) {}

    public record ProgrammeReviewCreateRequest(@NotNull UUID programmeId,
                                               @NotBlank @Size(max = 20) String academicYear,
                                               @NotBlank @Size(max = 180) String title,
                                               @NotNull LocalDate dueOn,
                                               @NotNull UUID leadStaffId) {}

    public record ProgrammeReviewUpdateRequest(@NotBlank @Size(max = 180) String title,
                                               @NotNull LocalDate dueOn,
                                               @NotNull UUID leadStaffId,
                                               @NotBlank @Size(max = 5000) String selfStudySummary,
                                               @NotBlank @Size(max = 3000) String strengths,
                                               @NotBlank @Size(max = 3000) String areasForImprovement,
                                               @NotBlank @Size(max = 3000) String recommendations) {}

    public record ProgrammeReviewDecisionRequest(@NotNull Boolean approved,
                                                 @NotBlank @Size(max = 1200) String decisionNote) {}

    public record ProgrammeReviewResponse(UUID id, UUID programmeId, String programmeCode,
                                          String programmeName, String academicYear, String title,
                                          LocalDate dueOn, UUID leadStaffId, String leadStaffName,
                                          QualityProgrammeReviewStatus status, String selfStudySummary,
                                          String strengths, String areasForImprovement,
                                          String recommendations, String decisionNote,
                                          long evidenceCount, long actionCount, UUID createdBy,
                                          UUID reviewedBy, Instant submittedAt, Instant reviewedAt,
                                          Instant createdAt, Instant updatedAt) {}

    public record EvidenceRequest(@NotBlank @Size(max = 180) String title,
                                  @NotBlank @Size(max = 1200) String description,
                                  @NotBlank @Size(max = 500) String evidenceReference) {}

    public record EvidenceResponse(UUID id, UUID reviewId, String title, String description,
                                  String evidenceReference, UUID addedBy, Instant createdAt) {}

    public record ImprovementActionCreateRequest(UUID reviewId,
                                                  @NotBlank @Size(max = 180) String title,
                                                  @NotBlank @Size(max = 2000) String description,
                                                  @NotNull UUID ownerStaffId,
                                                  @NotNull LocalDate dueOn,
                                                  @NotNull QualityActionPriority priority,
                                                  @Pattern(regexp = "FINDING|REVIEW_RECOMMENDATION|ACCREDITATION_RECOMMENDATION")
                                                  String sourceType,
                                                  UUID sourceReferenceId,
                                                  @Size(max = 2000) String sourceDescription) {}

    public record ImprovementActionUpdateRequest(@NotBlank @Size(max = 180) String title,
                                                  @NotBlank @Size(max = 2000) String description,
                                                  @NotNull UUID ownerStaffId,
                                                  @NotNull LocalDate dueOn,
                                                  @NotNull QualityActionPriority priority) {}

    public record ActionProgressRequest(@NotNull QualityActionStatus status,
                                        @NotBlank @Size(max = 2000) String progressNote,
                                        @Size(max = 1000) String evidenceReference) {}

    public record ActionVerificationRequest(@NotNull Boolean approved,
                                           @NotBlank @Size(max = 1200) String note) {}

    public record ImprovementActionResponse(UUID id, UUID reviewId, String reviewTitle,
                                            String sourceType, UUID sourceReferenceId,
                                            String sourceDescription,
                                            String title, String description, UUID ownerStaffId,
                                            String ownerEmployeeNumber, String ownerName,
                                            LocalDate dueOn, QualityActionPriority priority,
                                            QualityActionStatus status, String progressNote,
                                            String evidenceReference,
                                            String verificationNote, UUID createdBy, UUID verifiedBy,
                                            Instant verifiedAt, Instant createdAt, Instant updatedAt) {}

    public record ProgrammeOption(UUID id, String code, String name) {}

    public record CourseOfferingOption(UUID id, String courseCode, String courseTitle,
                                       UUID programmeId, String programmeName, String academicYear,
                                       String semester, String cohort) {}

    public record StaffOption(UUID accountId, String employeeNumber, String name,
                              String jobTitle, String department) {}

    public record OverviewResponse(long openEvaluations, long submittedReviews,
                                   long openActions, long overdueActions, long surveyResponses) {}
}
