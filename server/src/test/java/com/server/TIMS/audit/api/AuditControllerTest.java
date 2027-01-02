package com.server.TIMS.audit.api;

import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditControllerTest {
    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void auditSearchUsesTenantContext() {
        UUID institutionId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        AuditEventRepository events = mock(AuditEventRepository.class);
        Page<AuditEvent> empty = Page.empty();
        when(events.searchFiltered(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
            any(Pageable.class))).thenReturn(empty);

        AuditController controller = new AuditController(events, mock(UserAccountRepository.class));
        controller.search("login", null, null, null, null, null, null, null, null, 0, 25,
            "occurredAt", "desc");

        verify(events).searchFiltered(eq(institutionId), eq("login"), any(), any(), any(), any(),
            any(), any(), any(), any(), any(Pageable.class));
    }

    @Test
    void auditSearchPassesActorAndClientFiltersWithinTenant() {
        UUID institutionId = UUID.randomUUID();
        Instant from = Instant.parse("2026-12-01T00:00:00Z");
        Instant to = Instant.parse("2027-01-01T00:00:00Z");
        TenantContext.setInstitutionId(institutionId);
        AuditEventRepository events = mock(AuditEventRepository.class);
        when(events.searchFiltered(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
            any(Pageable.class))).thenReturn(Page.empty());

        AuditController controller = new AuditController(events, mock(UserAccountRepository.class));
        controller.search(null, "Ada", "UPDATE", "STAFF_ACCOUNT", "Desktop", "Chrome", "Linux",
            from, to, 0, 25, "occurredAt", "desc");

        verify(events).searchFiltered(eq(institutionId), isNull(), eq("Ada"), eq("UPDATE"),
            eq("STAFF_ACCOUNT"), eq("Desktop"), eq("Chrome"), eq("Linux"), eq(from), eq(to),
            any(Pageable.class));
    }
}
