package com.server.TIMS.notifications.api;

import com.server.TIMS.notifications.domain.NotificationDeliveryStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record CreateRequest(@Email @NotBlank @Size(max = 180) String recipient,
                                @NotBlank @Size(max = 150) String subject,
                                @NotBlank @Size(max = 4000) String body) {}

    public record Response(UUID id, UUID recipientUserId, String recipient, String subject, String body,
                           NotificationDeliveryStatus status, int attemptCount, String lastError,
                           Instant nextAttemptAt, Instant sentAt, Instant createdAt) {}
}
