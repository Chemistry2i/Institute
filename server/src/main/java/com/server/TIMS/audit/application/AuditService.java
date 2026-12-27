package com.server.TIMS.audit.application;

import com.server.TIMS.audit.api.AuditDtos;
import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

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

    @Transactional(readOnly = true)
    public List<AuditDtos.Response> historyForResource(String resource, String resourceId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<AuditEvent> history = events.findAllByInstitutionIdAndResourceAndResourceIdOrderByOccurredAtDesc(
            institutionId, resource, resourceId);
        List<UUID> actorIds = history.stream()
            .map(AuditEvent::getActorUserId)
            .filter(actorId -> actorId != null)
            .distinct()
            .toList();
        Map<UUID, String> actorNames = actorIds.isEmpty()
            ? Map.of()
            : users.findAllByInstitutionIdAndIdIn(institutionId, actorIds).stream()
                .collect(Collectors.toMap(UserAccount::getId,
                    user -> (user.getFirstName() + " " + user.getLastName()).trim()));
        return history.stream().map(event -> new AuditDtos.Response(
            event.getId(),
            event.getActorUserId(),
            event.getActorUserId() == null ? "System or external actor"
                : actorNames.getOrDefault(event.getActorUserId(), "Unknown user"),
            event.getAction(),
            event.getResource(),
            event.getResourceId(),
            event.getDetails(),
            event.getOccurredAt()
        )).toList();
    }
}
