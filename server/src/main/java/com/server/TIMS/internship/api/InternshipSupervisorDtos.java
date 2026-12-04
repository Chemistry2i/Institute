package com.server.TIMS.internship.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class InternshipSupervisorDtos {
    private InternshipSupervisorDtos() {}

    public record LinkResponse(String token, Instant expiresAt, String endpoint) {}
    public record PlacementResponse(UUID placementId, String reference, String position,
                                    LocalDate startsOn, LocalDate endsOn, String status,
                                    String studentNumber, String studentName,
                                    List<LogbookResponse> pendingLogbook) {}
    public record LogbookResponse(UUID id, LocalDate workDate, String activitySummary,
                                  String learningOutcomes, java.math.BigDecimal hours,
                                  String status, Instant submittedAt) {}
    public record LogbookSignoffRequest(@NotBlank @Size(max = 1000) String reviewNote) {}
    public record EvaluationRequest(@NotNull @Min(1) @Max(5) Integer overallRating,
                                    @NotBlank @Size(max = 3000) String evaluation,
                                    @Size(max = 1000) String strengths,
                                    @Size(max = 1000) String improvementAreas) {}
    public record EvaluationResponse(UUID id, Instant submittedAt) {}
    public record EmployerReviewResponse(UUID id, UUID placementId, UUID logbookEntryId,
                                         String supervisorEmail, String evaluationType,
                                         String evaluationJson, Instant submittedAt) {}
}
