package com.server.TIMS.audit.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AuditDtos {
    private AuditDtos() {}

    public record Response(UUID id, UUID actorUserId, String actorName, String action, String resource,
                           String resourceId, String details, String clientIp, String deviceType, String browser,
                           String operatingSystem, String location, String changesJson, Instant occurredAt) {}

    public record FilterOptions(List<String> actions, List<String> resources, List<String> deviceTypes,
                                List<String> browsers, List<String> operatingSystems) {}
}
