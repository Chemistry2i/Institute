package com.server.TIMS.audit.api;

import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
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
        when(events.search(any(), any(), any(Pageable.class))).thenReturn(empty);

        AuditController controller = new AuditController(events, mock(UserAccountRepository.class));
        controller.search("login", 0, 25);

        verify(events).search(eq(institutionId), eq("login"), any(Pageable.class));
    }
}
