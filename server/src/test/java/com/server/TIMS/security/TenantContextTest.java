package com.server.TIMS.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class TenantContextTest {
    @AfterEach
    void clearContext() {
        TenantContext.clear();
    }

    @Test
    void tenantContextIsThreadLocalAndIsolated() {
        UUID institutionId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);

        assertThat(TenantContext.requireInstitutionId()).isEqualTo(institutionId);
        TenantContext.clear();
        assertThat(TenantContext.currentInstitutionId()).isEmpty();
    }
}
