package com.server.TIMS.learning.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class LearningDtos {
    private LearningDtos() {}

    public record ResourceRequest(@NotNull UUID offeringId, @NotBlank @Size(max = 180) String title,
                                  @NotBlank @Size(max = 2000) String description,
                                  @NotBlank @Size(max = 1000)
                                  @Pattern(regexp = "https://.+", message = "Resource URL must use HTTPS")
                                  String url, boolean published) {}

    public record AssignmentRequest(@NotNull UUID offeringId, @NotBlank @Size(max = 180) String title,
                                    @NotBlank @Size(max = 4000) String instructions,
                                    @NotNull Instant dueAt,
                                    @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal maximumScore,
                                    boolean published) {}

    public record SubmissionRequest(@NotBlank @Size(max = 8000) String responseText,
                                    @Size(max = 1000)
                                    @Pattern(regexp = "^$|https://.+", message = "Submission URL must use HTTPS")
                                    String responseUrl) {}

    public record GradeRequest(@NotNull @DecimalMin(value = "0.00") @Digits(integer = 17, fraction = 2) BigDecimal score,
                               @Size(max = 2000) String feedback) {}

    public record CourseSpaceResponse(UUID offeringId, String courseCode, String courseTitle,
                                      String academicYear, String semester, String cohort,
                                      boolean active, long enrolledStudents, long resourceCount,
                                      long assignmentCount) {}

    public record ResourceResponse(UUID id, UUID offeringId, String courseCode, String courseTitle,
                                  String title, String description, String url, boolean published,
                                  Instant createdAt) {}

    public record AssignmentResponse(UUID id, UUID offeringId, String courseCode, String courseTitle,
                                    String title, String instructions, Instant dueAt,
                                    BigDecimal maximumScore, boolean published, long submissionCount,
                                    long gradedCount, Instant createdAt) {}

    public record SubmissionResponse(UUID id, UUID assignmentId, UUID studentId, String studentNumber,
                                    String studentName, String responseText, String responseUrl,
                                    Instant submittedAt, boolean late, BigDecimal score, String feedback,
                                    Instant gradedAt) {}

    public record StudentAssignmentResponse(UUID id, UUID offeringId, String courseCode, String courseTitle,
                                           String title, String instructions, Instant dueAt,
                                           BigDecimal maximumScore, UUID submissionId, Instant submittedAt,
                                           boolean late, String responseText, String responseUrl,
                                           BigDecimal score, String feedback, Instant gradedAt) {}
}
