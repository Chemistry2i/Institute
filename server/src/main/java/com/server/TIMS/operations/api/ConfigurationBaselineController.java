package com.server.TIMS.operations.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.operations.domain.ConfigurationBaselineRequest;
import com.server.TIMS.operations.repository.ConfigurationBaselineRequestRepository;
import com.server.TIMS.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/administration/configuration-baseline")
public class ConfigurationBaselineController {
    private static final List<String> CONFIGURATION_KEYS = List.of(
        "document-storage", "smtp", "sms", "jwt-secret", "database-credential", "smtp-credential", "backup");
    private static final TypeReference<Map<String, String>> SNAPSHOT_TYPE = new TypeReference<>() { };

    private final SystemHealthController health;
    private final ConfigurationBaselineRequestRepository baselines;
    private final UserAccountRepository users;
    private final AuditService audit;
    private final ObjectMapper objectMapper;

    public ConfigurationBaselineController(SystemHealthController health,
        ConfigurationBaselineRequestRepository baselines, UserAccountRepository users,
        AuditService audit, ObjectMapper objectMapper) {
        this.health = health;
        this.baselines = baselines;
        this.users = users;
        this.audit = audit;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('administration:read') or hasAuthority('administration:manage')")
    public BaselineComparison comparison() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Map<String, String> current = currentSnapshot();
        ConfigurationBaselineRequest approved = baselines
            .findTopByInstitutionIdAndStatusOrderByApprovedAtDesc(institutionId, "APPROVED")
            .orElse(null);
        if (approved == null) {
            return new BaselineComparison(false, Instant.now(), null, null, null, current, Map.of(), List.of());
        }
        Map<String, String> snapshot = readSnapshot(approved.getSnapshotJson());
        List<ConfigurationDrift> drifts = CONFIGURATION_KEYS.stream()
            .filter(key -> !Objects.equals(current.get(key), snapshot.get(key)))
            .map(key -> new ConfigurationDrift(key,
                snapshot.getOrDefault(key, "NOT_RECORDED"),
                current.getOrDefault(key, "NOT_REPORTED")))
            .toList();
        return new BaselineComparison(true, Instant.now(), approved.getApprovedAt(),
            approved.getDecidedBy(), approved.getReason(), current, snapshot, drifts);
    }

    @GetMapping("/requests")
    @PreAuthorize("hasAuthority('administration:manage')")
    public List<BaselineRequestResponse> requests() {
        return baselines.findTop100ByInstitutionIdOrderByRequestedAtDesc(TenantContext.requireInstitutionId())
            .stream().map(ConfigurationBaselineController::toResponse).toList();
    }

    @PostMapping("/requests")
    @PreAuthorize("hasAuthority('administration:manage')")
    @Transactional
    public BaselineRequestResponse request(@Valid @RequestBody BaselineRequestBody request,
                                           Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId(authentication, institutionId);
        String snapshotJson = serialize(currentSnapshot());
        ConfigurationBaselineRequest baseline = new ConfigurationBaselineRequest(
            snapshotJson, request.reason().trim(), actorId);
        baseline.assignInstitutionId(institutionId);
        baselines.save(baseline);
        audit.record(actorId, "CONFIGURATION_BASELINE_REQUESTED", "CONFIGURATION_BASELINE",
            baseline.getId().toString(), "Proposed redacted configuration baseline. Reason: " + request.reason().trim());
        return toResponse(baseline);
    }

    @PostMapping("/requests/{requestId}/decision")
    @PreAuthorize("hasAuthority('administration:manage')")
    @Transactional
    public BaselineRequestResponse decide(@PathVariable UUID requestId,
        @Valid @RequestBody BaselineDecisionBody request, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        ConfigurationBaselineRequest baseline = baselines.findByIdAndInstitutionIdForUpdate(requestId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Configuration baseline request not found"));
        UUID actorId = actorId(authentication, institutionId);
        baseline.decide(request.approved(), actorId, request.reason().trim());
        audit.record(actorId, request.approved() ? "CONFIGURATION_BASELINE_APPROVED" : "CONFIGURATION_BASELINE_REJECTED",
            "CONFIGURATION_BASELINE", requestId.toString(),
            "Redacted configuration baseline request " + (request.approved() ? "approved." : "rejected.")
                + " Reason: " + request.reason().trim());
        return toResponse(baseline);
    }

    private Map<String, String> currentSnapshot() {
        Map<String, String> statuses = health.status().checks().stream()
            .filter(check -> CONFIGURATION_KEYS.contains(check.key()))
            .collect(Collectors.toMap(SystemHealthController.Check::key, SystemHealthController.Check::status));
        return new TreeMap<>(statuses);
    }

    private Map<String, String> readSnapshot(String snapshotJson) {
        try {
            return objectMapper.readValue(snapshotJson, SNAPSHOT_TYPE);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("The approved configuration baseline cannot be read", exception);
        }
    }

    private String serialize(Map<String, String> snapshot) {
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("The redacted configuration baseline cannot be saved", exception);
        }
    }

    private UUID actorId(Authentication authentication, UUID institutionId) {
        return users.findByEmailIgnoreCaseAndInstitutionId(authentication.getName(), institutionId)
            .map(UserAccount::getId)
            .orElseThrow(() -> new IllegalArgumentException("Authenticated account not found"));
    }

    private static BaselineRequestResponse toResponse(ConfigurationBaselineRequest request) {
        return new BaselineRequestResponse(request.getId(), request.getReason(), request.getRequestedBy(),
            request.getRequestedAt(), request.getStatus(), request.getDecidedBy(), request.getDecidedAt(),
            request.getDecisionReason());
    }

    public record BaselineRequestBody(@NotBlank @Size(max = 500) String reason) { }
    public record BaselineDecisionBody(@NotNull Boolean approved, @NotBlank @Size(max = 500) String reason) { }
    public record BaselineRequestResponse(UUID id, String reason, UUID requestedBy, Instant requestedAt,
        String status, UUID decidedBy, Instant decidedAt, String decisionReason) { }
    public record ConfigurationDrift(String key, String approvedStatus, String currentStatus) { }
    public record BaselineComparison(boolean baselineAvailable, Instant checkedAt, Instant approvedAt,
        UUID approvedBy, String approvalReason, Map<String, String> currentSnapshot,
        Map<String, String> approvedSnapshot, List<ConfigurationDrift> drifts) { }
}
