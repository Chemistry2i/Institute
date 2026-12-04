package com.server.TIMS.notifications.api;

import com.server.TIMS.notifications.domain.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record TemplateRequest(
        @NotBlank @Pattern(regexp = "[A-Za-z0-9._-]{2,60}") String templateKey,
        @NotBlank @Size(max = 120) String name,
        @NotNull NotificationCategory category,
        @NotBlank @Size(max = 150) String subjectTemplate,
        @NotBlank @Size(max = 4000) String bodyTemplate,
        @NotNull @Size(max = 48) List<@NotNull @Pattern(regexp = "[A-Za-z][A-Za-z0-9_]{0,39}") String> allowedVariables) {}

    public record TemplateResponse(UUID id, String templateKey, String name, NotificationCategory category,
                                   String subjectTemplate, String bodyTemplate, List<String> allowedVariables,
                                   boolean active, int version, Instant createdAt, Instant updatedAt) {}

    public record CreateRequest(
        UUID templateId,
        @Email @Size(max = 180) String recipient,
        @Pattern(regexp = "^$|^\\+?[0-9][0-9 ()-]{6,38}$") String phone,
        @NotEmpty List<@NotNull NotificationChannel> channels,
        Map<String, String> variables,
        Instant scheduledAt,
        @Size(max = 150) String subject,
        @Size(max = 4000) String body) {}

    public record ScheduleRequest(
        @NotNull UUID templateId,
        @Email @Size(max = 180) String recipient,
        @Pattern(regexp = "^$|^\\+?[0-9][0-9 ()-]{6,38}$") String phone,
        boolean emailEnabled,
        boolean smsEnabled,
        Map<String, String> variables,
        @NotNull Instant startsAt,
        @NotNull NotificationScheduleFrequency frequency,
        Instant endsAt) {}

    public record ScheduleResponse(UUID id, UUID templateId, String recipientEmail, String recipientPhone,
                                   boolean emailEnabled, boolean smsEnabled, Instant nextRunAt,
                                   NotificationScheduleFrequency frequency, Instant endsAt, boolean active,
                                   Instant lastRunAt, Instant createdAt) {}

    public record DeliveryResponse(UUID id, NotificationChannel channel, String recipientAddress,
                                   NotificationChannelStatus status, int attemptCount, String lastError,
                                   Instant nextAttemptAt, Instant sentAt, Instant deliveredAt,
                                   String providerMessageId, Instant createdAt) {}

    public record Response(UUID id, UUID recipientUserId, String recipient, String recipientPhone,
                           String subject, String body, NotificationCategory category,
                           NotificationDeliveryStatus status, int attemptCount, String lastError,
                           Instant nextAttemptAt, Instant sentAt, Instant createdAt, Instant readAt,
                           Instant scheduledAt, List<DeliveryResponse> deliveries) {}

    public record DeliveryHistoryResponse(Response notification, List<DeliveryResponse> deliveries,
                                          List<AuditEventResponse> auditEvents) {}

    public record AuditEventResponse(UUID id, UUID actorUserId, String actorName, String action,
                                     String details, Instant occurredAt) {}

}
