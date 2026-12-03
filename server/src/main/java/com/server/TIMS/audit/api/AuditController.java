package com.server.TIMS.audit.api;

import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/audit")
public class AuditController {
    private final AuditEventRepository events;
    private final UserAccountRepository users;

    public AuditController(AuditEventRepository events, UserAccountRepository users) {
        this.events = events;
        this.users = users;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('administration:read') or hasAuthority('audit:read')")
    public Page<AuditDtos.Response> search(@RequestParam(required = false) String query,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "25") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        String normalized = query == null || query.isBlank() ? null : query.trim();
        UUID institutionId = TenantContext.requireInstitutionId();
        Page<AuditEvent> result = events.search(institutionId, normalized,
            PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt")));
        var actorIds = result.getContent().stream()
            .map(AuditEvent::getActorUserId)
            .filter(actorId -> actorId != null)
            .distinct()
            .toList();
        Map<UUID, String> actorNames = actorIds.isEmpty()
            ? Map.of()
            : users.findAllByInstitutionIdAndIdIn(institutionId, actorIds).stream()
                .collect(Collectors.toMap(UserAccount::getId,
                    user -> (user.getFirstName() + " " + user.getLastName()).trim()));
        return result.map(event -> toResponse(event, actorNames));
    }

    private AuditDtos.Response toResponse(AuditEvent event, Map<UUID, String> actorNames) {
        String actorName = event.getActorUserId() == null
            ? "System or external actor"
            : actorNames.getOrDefault(event.getActorUserId(), "Unknown user");
        return new AuditDtos.Response(event.getId(), event.getActorUserId(), actorName, event.getAction(),
            event.getResource(), event.getResourceId(), event.getDetails(), event.getOccurredAt());
    }
}
