package com.server.TIMS.notifications.api;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public final class NotificationPreferenceDtos {
    private NotificationPreferenceDtos() {}

    public record UpdateRequest(@NotNull Boolean emailEnabled) {}

    public record Response(UUID recipientUserId, boolean emailEnabled, Instant updatedAt) {}
}
