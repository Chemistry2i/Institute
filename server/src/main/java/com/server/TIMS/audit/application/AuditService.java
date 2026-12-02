package com.server.TIMS.audit.application;

import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuditService {
    private final AuditEventRepository events;
    private final UserAccountRepository users;

    public AuditService(AuditEventRepository events, UserAccountRepository users) {
        this.events = events;
        this.users = users;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(UUID actorUserId, String action, String resource, String resourceId, String details) {
        UUID institutionId = TenantContext.currentInstitutionId()
            .orElseGet(() -> actorUserId == null ? null : users.findById(actorUserId)
                .map(user -> user.getInstitutionId()).orElse(null));
        recordForInstitution(institutionId, actorUserId, action, resource, resourceId, details);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordForInstitution(UUID institutionId, UUID actorUserId, String action,
                                     String resource, String resourceId, String details) {
        if (institutionId == null) {
            throw new IllegalStateException("An institution context is required to record audit events");
        }
        AuditEvent event = new AuditEvent(actorUserId, action, resource, resourceId, details);
        event.assignInstitutionId(institutionId);
        events.save(event);
    }
}
