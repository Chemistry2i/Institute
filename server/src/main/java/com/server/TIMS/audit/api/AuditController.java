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
import java.time.Instant;
import java.util.stream.Collectors;
import java.nio.charset.StandardCharsets;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@RestController
@RequestMapping("/audit")
public class AuditController {
    private final AuditEventRepository events;
    private final UserAccountRepository users;

    @org.springframework.beans.factory.annotation.Autowired
    public AuditController(AuditEventRepository events, UserAccountRepository users) {
        this.events = events;
        this.users = users;
    }
    @GetMapping
    @PreAuthorize("hasAuthority('administration:read') or hasAuthority('audit:read')")
    public Page<AuditDtos.Response> search(@RequestParam(required = false) String query,
                                           @RequestParam(required = false) String actor,
                                           @RequestParam(required = false) String action,
                                           @RequestParam(required = false) String resource,
                                           @RequestParam(required = false) String deviceType,
                                           @RequestParam(required = false) String browser,
                                           @RequestParam(required = false) String operatingSystem,
                                           @RequestParam(required = false) Instant from,
                                           @RequestParam(required = false) Instant to,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "25") int size,
                                           @RequestParam(defaultValue = "occurredAt") String sort,
                                           @RequestParam(defaultValue = "desc") String direction) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        if (from != null && to != null && !from.isBefore(to)) {
            throw new IllegalArgumentException("The end of the date range must be later than its start");
        }
        String sortProperty = switch (sort) {
            case "occurredAt" -> "occurredAt";
            case "action" -> "action";
            case "resource" -> "resource";
            case "details" -> "details";
            case "deviceType" -> "deviceType";
            case "location" -> "location";
            default -> throw new IllegalArgumentException("Unsupported audit sort field");
        };
        Sort.Direction sortOrder = switch (direction.toLowerCase(java.util.Locale.ROOT)) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw new IllegalArgumentException("Sort direction must be asc or desc");
        };
        String normalized = normalize(query);
        String actorQuery = normalize(actor);
        String normalizedAction = normalize(action);
        String normalizedResource = normalize(resource);
        String normalizedDeviceType = normalize(deviceType);
        String normalizedBrowser = normalize(browser);
        String normalizedOperatingSystem = normalize(operatingSystem);
        UUID institutionId = TenantContext.requireInstitutionId();
        Page<AuditEvent> result = events.searchFiltered(institutionId, normalized, actorQuery,
            normalizedAction, normalizedResource, normalizedDeviceType, normalizedBrowser,
            normalizedOperatingSystem, from, to,
            PageRequest.of(page, size, Sort.by(sortOrder, sortProperty)));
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

    @GetMapping("/filters")
    @PreAuthorize("hasAuthority('administration:read') or hasAuthority('audit:read')")
    public AuditDtos.FilterOptions filterOptions() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return new AuditDtos.FilterOptions(
            events.findDistinctActions(institutionId),
            events.findDistinctResources(institutionId),
            events.findDistinctDeviceTypes(institutionId),
            events.findDistinctBrowsers(institutionId),
            events.findDistinctOperatingSystems(institutionId));
    }

    @GetMapping("/export")
    @PreAuthorize("hasAuthority('administration:manage') or hasAuthority('audit:export')")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String query,
                                         @RequestParam(required = false) String actor,
                                         @RequestParam(required = false) String action,
                                         @RequestParam(required = false) String resource,
                                         @RequestParam(required = false) String deviceType,
                                         @RequestParam(required = false) String browser,
                                         @RequestParam(required = false) String operatingSystem,
                                         @RequestParam(required = false) Instant from,
                                         @RequestParam(required = false) Instant to) {
        if (from != null && to != null && !from.isBefore(to)) {
            throw new IllegalArgumentException("The end of the date range must be later than its start");
        }
        UUID institutionId = TenantContext.requireInstitutionId();
        java.util.List<AuditEvent> records = events.findAllForExportFiltered(
            institutionId, normalize(query), normalize(actor), normalize(action), normalize(resource),
            normalize(deviceType), normalize(browser), normalize(operatingSystem), from, to,
            PageRequest.of(0, 5000,
                Sort.by(Sort.Direction.DESC, "occurredAt")));
        var actorIds = records.stream().map(AuditEvent::getActorUserId)
            .filter(java.util.Objects::nonNull).distinct().toList();
        java.util.Map<UUID, String> actorNames = actorIds.isEmpty()
            ? java.util.Map.of()
            : users.findAllByInstitutionIdAndIdIn(institutionId, actorIds).stream()
                .collect(java.util.stream.Collectors.toMap(UserAccount::getId,
                    user -> (user.getFirstName() + " " + user.getLastName()).trim()));
        StringBuilder csv = new StringBuilder(
            "\"occurred_at\",\"actor\",\"action\",\"resource\",\"resource_id\",\"details\","
                + "\"client_ip\",\"device_type\",\"browser\",\"operating_system\",\"location\",\"changes_json\"\n");
        for (AuditEvent event : records) {
            String actorDisplay = event.getActorUserId() == null ? "System or external actor"
                : actorNames.getOrDefault(event.getActorUserId(), "Unknown user");
            csv.append(csvRow(java.util.List.of(
                nullToEmpty(event.getOccurredAt().toString()), nullToEmpty(actorDisplay), nullToEmpty(event.getAction()),
                nullToEmpty(event.getResource()), nullToEmpty(event.getResourceId()), nullToEmpty(event.getDetails()),
                nullToEmpty(event.getClientIp()), nullToEmpty(event.getDeviceType()), nullToEmpty(event.getBrowser()),
                nullToEmpty(event.getOperatingSystem()), nullToEmpty(event.getLocation()),
                nullToEmpty(event.getChangesJson())))).append('\n');
        }
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"audit-log-" + institutionId + ".csv\"")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private String csvRow(java.util.List<String> values) {
        StringBuilder row = new StringBuilder();
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) row.append(',');
            String value = values.get(index) == null ? "" : values.get(index);
            if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) value = "'" + value;
            row.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        return row.toString();
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private AuditDtos.Response toResponse(AuditEvent event, Map<UUID, String> actorNames) {
        String actorName = event.getActorUserId() == null
            ? "System or external actor"
            : actorNames.getOrDefault(event.getActorUserId(), "Unknown user");
        return new AuditDtos.Response(event.getId(), event.getActorUserId(), actorName, event.getAction(),
            event.getResource(), event.getResourceId(), event.getDetails(), event.getClientIp(), event.getDeviceType(),
            event.getBrowser(), event.getOperatingSystem(), event.getLocation(), event.getChangesJson(),
            event.getOccurredAt());
    }
}
