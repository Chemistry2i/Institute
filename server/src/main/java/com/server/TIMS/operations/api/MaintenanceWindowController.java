package com.server.TIMS.operations.api;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.operations.domain.MaintenanceWindow;
import com.server.TIMS.operations.repository.MaintenanceWindowRepository;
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
import java.util.UUID;

@RestController
public class MaintenanceWindowController {
    private final MaintenanceWindowRepository windows;
    private final UserAccountRepository users;
    private final AuditService audit;

    public MaintenanceWindowController(MaintenanceWindowRepository windows, UserAccountRepository users,
                                       AuditService audit) {
        this.windows = windows;
        this.users = users;
        this.audit = audit;
    }

    @GetMapping("/administration/maintenance-windows")
    @PreAuthorize("hasAuthority('administration:read')")
    public List<MaintenanceWindowResponse> list() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return windows.findTop100ByInstitutionIdOrderByStartsAtDesc(institutionId).stream()
            .map(MaintenanceWindowController::toResponse).toList();
    }

    @PostMapping("/administration/maintenance-windows")
    @PreAuthorize("hasAuthority('administration:manage')")
    @Transactional
    public MaintenanceWindowResponse create(@Valid @RequestBody MaintenanceWindowRequest request,
                                             Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (!request.startsAt().isAfter(Instant.now())) {
            throw new IllegalArgumentException("A maintenance window must start in the future");
        }
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new IllegalArgumentException("The maintenance end time must be after its start time");
        }
        UUID actorId = actorId(authentication, institutionId);
        MaintenanceWindow window = new MaintenanceWindow(request.title().trim(), request.message().trim(),
            request.startsAt(), request.endsAt(), request.published(), actorId);
        window.assignInstitutionId(institutionId);
        windows.save(window);
        audit.record(actorId, "CREATE_MAINTENANCE_WINDOW", "MAINTENANCE_WINDOW", window.getId().toString(),
            "Scheduled " + window.getStartsAt() + " to " + window.getEndsAt());
        return toResponse(window);
    }

    @PostMapping("/administration/maintenance-windows/{windowId}/cancel")
    @PreAuthorize("hasAuthority('administration:manage')")
    @Transactional
    public MaintenanceWindowResponse cancel(@PathVariable UUID windowId,
        @Valid @RequestBody MaintenanceWindowCancelRequest request, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        MaintenanceWindow window = windows.findByIdAndInstitutionId(windowId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Maintenance window not found"));
        UUID actorId = actorId(authentication, institutionId);
        window.cancel(actorId);
        audit.record(actorId, "CANCEL_MAINTENANCE_WINDOW", "MAINTENANCE_WINDOW", windowId.toString(),
            "Reason: " + request.reason().trim());
        return toResponse(window);
    }

    @GetMapping("/maintenance/notices/current")
    public List<MaintenanceNoticeResponse> currentNotices() {
        UUID institutionId = TenantContext.requireInstitutionId();
        Instant now = Instant.now();
        return windows.findAllByInstitutionIdAndPublishedTrueAndCancelledAtIsNullAndStartsAtLessThanEqualAndEndsAtAfterOrderByStartsAtAsc(
                institutionId, now, now).stream()
            .map(window -> new MaintenanceNoticeResponse(window.getId(), window.getTitle(), window.getMessage(),
                window.getStartsAt(), window.getEndsAt()))
            .toList();
    }

    private UUID actorId(Authentication authentication, UUID institutionId) {
        return users.findByEmailIgnoreCaseAndInstitutionId(authentication.getName(), institutionId)
            .map(UserAccount::getId)
            .orElseThrow(() -> new IllegalArgumentException("Authenticated account not found"));
    }

    private static MaintenanceWindowResponse toResponse(MaintenanceWindow window) {
        return new MaintenanceWindowResponse(window.getId(), window.getTitle(), window.getMessage(),
            window.getStartsAt(), window.getEndsAt(), window.isPublished(), window.getCreatedBy(),
            window.getCreatedAt(), window.getCancelledAt(), window.getCancelledBy());
    }

    public record MaintenanceWindowRequest(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 1000) String message,
        @NotNull Instant startsAt,
        @NotNull Instant endsAt,
        boolean published
    ) { }

    public record MaintenanceWindowCancelRequest(@NotBlank @Size(max = 500) String reason) { }
    public record MaintenanceWindowResponse(UUID id, String title, String message, Instant startsAt,
                                            Instant endsAt, boolean published, UUID createdBy,
                                            Instant createdAt, Instant cancelledAt, UUID cancelledBy) { }
    public record MaintenanceNoticeResponse(UUID id, String title, String message, Instant startsAt, Instant endsAt) { }
}
