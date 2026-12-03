package com.server.TIMS.audit.api;

import java.time.Instant;
import java.util.UUID;

public final class AuditDtos {
    private AuditDtos() {}

    public record Response(UUID id, UUID actorUserId, String actorName, String action, String resource,
                           String resourceId, String details, Instant occurredAt) {}
}
