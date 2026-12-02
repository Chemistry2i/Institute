package com.server.TIMS.audit.api;

import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.security.TenantContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/audit")
public class AuditController {
    private final AuditEventRepository events;

    public AuditController(AuditEventRepository events) {
        this.events = events;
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
        return events.search(TenantContext.requireInstitutionId(), normalized,
            PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "occurredAt")))
            .map(this::toResponse);
    }

    private AuditDtos.Response toResponse(AuditEvent event) {
        return new AuditDtos.Response(event.getId(), event.getActorUserId(), event.getAction(),
            event.getResource(), event.getResourceId(), event.getDetails(), event.getOccurredAt());
    }
}
