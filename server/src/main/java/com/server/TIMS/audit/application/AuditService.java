package com.server.TIMS.audit.application;

import com.server.TIMS.audit.api.AuditDtos;
import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuditService {
    private final AuditEventRepository events;
    private final UserAccountRepository users;
    private final ObjectMapper objectMapper;
    private final AuditRequestMetadataProvider requestMetadata;

    public AuditService(AuditEventRepository events, UserAccountRepository users, ObjectMapper objectMapper,
                        AuditRequestMetadataProvider requestMetadata) {
        this.events = events;
        this.users = users;
        this.objectMapper = objectMapper;
        this.requestMetadata = requestMetadata;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(UUID actorUserId, String action, String resource, String resourceId, String details) {
        UUID institutionId = TenantContext.currentInstitutionId()
            .orElseGet(() -> actorUserId == null ? null : users.findById(actorUserId)
                .map(user -> user.getInstitutionId()).orElse(null));
        store(institutionId, actorUserId, action, resource, resourceId, details, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordForInstitution(UUID institutionId, UUID actorUserId, String action,
                                     String resource, String resourceId, String details) {
        store(institutionId, actorUserId, action, resource, resourceId, details, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordChanges(UUID actorUserId, String action, String resource, String resourceId, String details,
                              Map<String, ?> before, Map<String, ?> after) {
        UUID institutionId = TenantContext.currentInstitutionId()
            .orElseGet(() -> actorUserId == null ? null : users.findById(actorUserId)
                .map(user -> user.getInstitutionId()).orElse(null));
        store(institutionId, actorUserId, action, resource, resourceId, details, serializeChanges(before, after));
    }

    private void store(UUID institutionId, UUID actorUserId, String action, String resource,
                       String resourceId, String details, String changesJson) {
        if (institutionId == null) {
            throw new IllegalStateException("An institution context is required to record audit events");
        }
        UUID resolvedActor = resolveActor(actorUserId, institutionId);
        AuditRequestMetadataProvider.Metadata metadata = requestMetadata.capture();
        AuditEvent event = new AuditEvent(resolvedActor, action, resource, resourceId, details,
            metadata.clientIp(), metadata.deviceType(), metadata.browser(), metadata.operatingSystem(),
            metadata.location(), changesJson);
        event.assignInstitutionId(institutionId);
        events.save(event);
    }

    private UUID resolveActor(UUID requestedActorId, UUID institutionId) {
        if (requestedActorId != null) return requestedActorId;
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
            || authentication instanceof AnonymousAuthenticationToken) return null;
        String email = authentication.getName();
        if (email == null || email.isBlank()) return null;
        return users.findByEmailIgnoreCaseAndInstitutionId(email, institutionId)
            .map(UserAccount::getId)
            .orElse(null);
    }

    private String serializeChanges(Map<String, ?> before, Map<String, ?> after) {
        Map<String, Object> previous = before == null ? Map.of() : before;
        Map<String, Object> current = after == null ? Map.of() : after;
        List<Map<String, String>> changes = new ArrayList<>();
        var fields = new java.util.LinkedHashSet<String>();
        fields.addAll(previous.keySet());
        fields.addAll(current.keySet());
        for (String field : fields) {
            if (field == null || field.isBlank()) {
                throw new IllegalArgumentException("Audit changes must use non-empty field names");
            }
            Object oldValue = previous.get(field);
            Object newValue = current.get(field);
            if (Objects.deepEquals(oldValue, newValue)) continue;
            boolean redact = isSensitiveField(field);
            Map<String, String> change = new LinkedHashMap<>();
            change.put("field", field);
            change.put("before", redact ? "[REDACTED]" : safeValue(oldValue));
            change.put("after", redact ? "[REDACTED]" : safeValue(newValue));
            changes.add(change);
        }
        if (changes.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(changes);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize audit field changes", exception);
        }
    }

    private boolean isSensitiveField(String field) {
        String normalized = field.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z]", "");
        return normalized.contains("password") || normalized.contains("secret")
            || normalized.contains("token") || normalized.contains("credential")
            || normalized.contains("authorization") || normalized.contains("cookie")
            || normalized.contains("recovery") || normalized.contains("otp")
            || normalized.contains("hash") || normalized.contains("disability")
            || normalized.contains("medical") || normalized.contains("health")
            || normalized.contains("nationalid") || normalized.contains("passport")
            || normalized.contains("biometric") || normalized.contains("bankaccount");
    }

    private String safeValue(Object value) {
        if (value == null) return null;
        if (value instanceof byte[] || value instanceof java.sql.Blob) return "[binary value]";
        String normalized = value.toString();
        return normalized.length() > 500 ? normalized.substring(0, 500) + "..." : normalized;
    }

    public static Map<String, Object> snapshot(Object... fieldValues) {
        if (fieldValues.length % 2 != 0) {
            throw new IllegalArgumentException("Audit snapshots require field/value pairs");
        }
        Map<String, Object> snapshot = new LinkedHashMap<>();
        for (int index = 0; index < fieldValues.length; index += 2) {
            if (!(fieldValues[index] instanceof String field) || field.isBlank()) {
                throw new IllegalArgumentException("Audit snapshot field names must be non-empty strings");
            }
            snapshot.put(field, fieldValues[index + 1]);
        }
        return snapshot;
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
            event.getClientIp(),
            event.getDeviceType(),
            event.getBrowser(),
            event.getOperatingSystem(),
            event.getLocation(),
            event.getChangesJson(),
            event.getOccurredAt()
        )).toList();
    }
}
