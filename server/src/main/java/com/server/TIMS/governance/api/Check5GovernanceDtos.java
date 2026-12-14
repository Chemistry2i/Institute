package com.server.TIMS.governance.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class Check5GovernanceDtos {
    private Check5GovernanceDtos() {}

    public record MeetingAgendaRequest(@NotNull UUID meetingId, @NotBlank String title, String description, UUID presenterId, Integer sortOrder) {}
    public record MeetingAgendaResponse(UUID id, UUID meetingId, String title, String description, UUID presenterId, int sortOrder, Instant createdAt) {}

    public record MeetingAttendeeRequest(@NotNull UUID meetingId, @NotNull UUID userId, boolean attended, String apologies) {}
    public record MeetingAttendeeResponse(UUID id, UUID meetingId, UUID userId, boolean attended, String apologies) {}

    public record MeetingMinuteRequest(@NotNull UUID meetingId, @NotBlank String minuteText, UUID recordedBy, boolean approved) {}
    public record MeetingMinuteResponse(UUID id, UUID meetingId, String minuteText, UUID recordedBy, boolean approved, Instant createdAt) {}

    public record MeetingActionItemRequest(@NotNull UUID meetingId, UUID resolutionId, @NotBlank String title, UUID responsibleUserId, LocalDate dueDate, String status) {}
    public record MeetingActionItemResponse(UUID id, UUID meetingId, UUID resolutionId, String title, UUID responsibleUserId, LocalDate dueDate, String status, Instant createdAt) {}

    public record PolicyVersionRequest(@NotNull UUID policyId, int versionNumber, String changeSummary, String documentReference, LocalDate effectiveFrom, UUID approvedBy) {}
    public record PolicyVersionResponse(UUID id, UUID policyId, int versionNumber, String changeSummary, String documentReference, LocalDate effectiveFrom, UUID approvedBy) {}

    public record RiskMitigationRequest(@NotNull UUID riskRegisterId, @NotBlank String action, UUID responsibleUserId, LocalDate dueDate, String status) {}
    public record RiskMitigationResponse(UUID id, UUID riskRegisterId, String action, UUID responsibleUserId, LocalDate dueDate, String status) {}

    public record ComplianceReviewRequest(@NotBlank String title, String scope, UUID reviewedBy, LocalDate reviewDate, String status, String summary) {}
    public record ComplianceReviewResponse(UUID id, String title, String scope, UUID reviewedBy, LocalDate reviewDate, String status, String summary) {}

    public record AuditFindingRequest(@NotBlank String title, String category, @NotBlank String severity, String recommendation, UUID responsibleUserId, LocalDate dueDate, String status, UUID linkedPolicyId) {}
    public record AuditFindingResponse(UUID id, String title, String category, String severity, String recommendation, UUID responsibleUserId, LocalDate dueDate, String status, UUID linkedPolicyId) {}

    public record IntegrationLogRequest(@NotBlank String integrationName, String direction, @NotBlank String status, String message, String entityType, String entityId) {}
    public record IntegrationLogResponse(UUID id, String integrationName, String direction, String status, String message, String entityType, String entityId, Instant createdAt) {}

    public record ResearchEthicsRequest(UUID projectId, UUID proposalId, @NotBlank String committeeDecision, String conditions, UUID approvedBy, LocalDate expiresOn, String status) {}
    public record ResearchEthicsResponse(UUID id, UUID projectId, UUID proposalId, String committeeDecision, String conditions, UUID approvedBy, LocalDate expiresOn, String status) {}

    public record ResearchExpenditureRequest(UUID fundingRequestId, UUID projectId, @NotNull BigDecimal amount, String currency, String description, LocalDate spentOn, String status) {}
    public record ResearchExpenditureResponse(UUID id, UUID fundingRequestId, UUID projectId, BigDecimal amount, String currency, String description, LocalDate spentOn, String status) {}

    public record ResearchProgressReportRequest(@NotNull UUID projectId, UUID reportedBy, @NotBlank String progressSummary, int percentageComplete, LocalDate reportDate) {}
    public record ResearchProgressReportResponse(UUID id, UUID projectId, UUID reportedBy, String progressSummary, int percentageComplete, LocalDate reportDate) {}

    public record StatusUpdateRequest(@NotBlank String status) {}
}
