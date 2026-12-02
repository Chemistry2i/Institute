package com.server.TIMS.security;

import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.UUID;

public final class TenantContext {
    private static final ThreadLocal<UUID> CURRENT_INSTITUTION = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setInstitutionId(UUID institutionId) {
        CURRENT_INSTITUTION.set(institutionId);
    }

    public static Optional<UUID> currentInstitutionId() {
        return Optional.ofNullable(CURRENT_INSTITUTION.get());
    }

    public static UUID requireInstitutionId() {
        return currentInstitutionId().orElseThrow(() -> new AccessDeniedException("An institution context is required"));
    }

    public static void clear() {
        CURRENT_INSTITUTION.remove();
    }
}
