package com.server.TIMS.communications.api;

import com.server.TIMS.communications.domain.CommunicationAudienceType;
import com.server.TIMS.communications.domain.CommunicationCampaignStatus;
import com.server.TIMS.notifications.domain.NotificationCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class CommunicationCampaignDtos {
    private CommunicationCampaignDtos() { }

    public record DraftRequest(
        @NotBlank @Size(max = 140) String name,
        @NotNull UUID templateId,
        @NotNull CommunicationAudienceType audienceType,
        @Size(max = 50) String audienceRole,
        @NotNull Map<String, String> variables) { }

    public record DecisionRequest(@NotNull Boolean approved, @Size(max = 1200) String note) { }
    public record ScheduleRequest(@NotNull Instant scheduledAt) { }

    public record AudienceOption(CommunicationAudienceType type, String roleName, String label, long activeRecipients) { }

    public record CampaignResponse(
        UUID id,
        String reference,
        String name,
        UUID templateId,
        NotificationCategory category,
        CommunicationAudienceType audienceType,
        String audienceRole,
        CommunicationCampaignStatus status,
        UUID createdBy,
        UUID submittedBy,
        UUID decidedBy,
        String decisionNote,
        Instant scheduledAt,
        Instant dispatchedAt,
        long estimatedAudience,
        int recipientCount,
        long pendingDeliveries,
        long sentDeliveries,
        long deliveredDeliveries,
        long failedDeliveries,
        Map<String, String> variables,
        Instant createdAt,
        Instant updatedAt) { }

    public record AudienceResponse(List<AudienceOption> options) { }
}
