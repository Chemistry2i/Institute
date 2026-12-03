package com.server.TIMS.notifications.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class NotificationPreferenceDtos {
    private NotificationPreferenceDtos() {}

    public record CategoryUpdate(@NotNull com.server.TIMS.notifications.domain.NotificationCategory category,
                                 @NotNull Boolean emailEnabled, @NotNull Boolean smsEnabled) {}
    public record UpdateRequest(Boolean emailEnabled, Boolean smsEnabled,
                                @Valid @Size(max = 6) List<CategoryUpdate> categories) {
        public UpdateRequest(Boolean emailEnabled) {
            this(emailEnabled, null, null);
        }
    }

    public record CategoryResponse(com.server.TIMS.notifications.domain.NotificationCategory category,
                                   boolean emailEnabled, boolean smsEnabled) {}
    public record Response(UUID recipientUserId, boolean emailEnabled, boolean smsEnabled,
                           List<CategoryResponse> categories, Instant updatedAt) {}
}
