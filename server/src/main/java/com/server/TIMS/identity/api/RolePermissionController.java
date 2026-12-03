package com.server.TIMS.identity.api;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.identity.domain.Permission;
import com.server.TIMS.identity.domain.Role;
import com.server.TIMS.identity.domain.StaffRoleHistory;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.PermissionRepository;
import com.server.TIMS.identity.repository.RoleRepository;
import com.server.TIMS.identity.repository.StaffRoleHistoryRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/identity")
public class RolePermissionController {
    private static final Set<String> SENSITIVE_PERMISSIONS = Set.of(
        "user:write", "institution:write", "finance:approve", "welfare:manage", "administration:read", "audit:read");
    private static final Set<String> PLATFORM_ADMIN_PERMISSIONS = Set.of("user:write", "institution:write");

    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final UserAccountRepository users;
    private final StaffRoleHistoryRepository roleHistory;
    private final AuditEventRepository auditEvents;
    private final AuditService audit;

    public RolePermissionController(RoleRepository roles, PermissionRepository permissions,
                                    UserAccountRepository users, StaffRoleHistoryRepository roleHistory,
                                    AuditEventRepository auditEvents, AuditService audit) {
        this.roles = roles;
        this.permissions = permissions;
        this.users = users;
        this.roleHistory = roleHistory;
        this.auditEvents = auditEvents;
        this.audit = audit;
    }

    public record PermissionRequest(@NotBlank @Size(max = 100) String code,
                                    @NotBlank @Size(max = 150) String description) {}
    public record PermissionResponse(String code, String description) {}
    public record RoleRequest(@NotBlank @Size(max = 50) String name,
                              @NotBlank @Size(max = 150) String description,
                              @Size(max = 100) Set<String> permissionCodes) {}
    public record RoleResponse(String name, String displayName, String description,
                               List<String> permissionCodes, boolean systemRole) {}
    public record UserResponse(UUID id, String firstName, String lastName, String email,
                               boolean active, List<String> roleNames) {}
    public record AccountRoleChangeRequest(@NotNull @Size(max = 15) List<String> expectedRoleNames,
                                           @NotEmpty @Size(max = 15) List<String> roleNames,
                                           @NotBlank @Size(max = 500) String reason,
                                           @Size(max = 15) List<String> sensitiveRoleConfirmations) {}
    public record RoleHistoryResponse(UUID id, List<String> previousRoles, List<String> newRoles,
                                      String reason, UUID actorUserId, String actorName, Instant changedAt) {}
    public record AuditHistoryResponse(String action, String resource, String details,
                                       UUID actorUserId, String actorName, Instant occurredAt) {}

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('user:write')")
    public List<PermissionResponse> permissionList() {
        return permissions.findAll().stream()
            .map(permission -> new PermissionResponse(permission.getCode(), permission.getDescription()))
            .sorted(Comparator.comparing(PermissionResponse::code))
            .toList();
    }

    @PostMapping("/permissions")
    @PreAuthorize("hasRole('SUPER_ADMINISTRATOR')")
    public PermissionResponse createPermission(@Valid @RequestBody PermissionRequest request,
                                               Authentication authentication) {
        String code = request.code().trim();
        if (permissions.existsById(code)) throw new IllegalArgumentException("Permission already exists");
        Permission permission = permissions.save(new Permission(code, request.description().trim()));
        audit.record(actorId(authentication), "CREATE", "PERMISSION", code, "Permission created");
        return new PermissionResponse(permission.getCode(), permission.getDescription());
    }

    @PutMapping("/permissions/{code}")
    @PreAuthorize("hasRole('SUPER_ADMINISTRATOR')")
    @Transactional
    public PermissionResponse updatePermission(@PathVariable String code,
                                               @Valid @RequestBody PermissionRequest request,
                                               Authentication authentication) {
        if (!code.equals(request.code().trim())) {
            throw new IllegalArgumentException("Permission codes are immutable; create a new permission instead");
        }
        Permission permission = permissions.findById(code)
            .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
        permission.updateDescription(request.description().trim());
        audit.record(actorId(authentication), "UPDATE", "PERMISSION", code, "Permission description updated");
        return new PermissionResponse(permission.getCode(), permission.getDescription());
    }

    @DeleteMapping("/permissions/{code}")
    @PreAuthorize("hasRole('SUPER_ADMINISTRATOR')")
    @Transactional
    public void deletePermission(@PathVariable String code, Authentication authentication) {
        Permission permission = permissions.findById(code)
            .orElseThrow(() -> new IllegalArgumentException("Permission not found"));
        if (roles.existsByPermissions_Code(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Remove this permission from every role before deleting it");
        }
        permissions.delete(permission);
        audit.record(actorId(authentication), "DELETE", "PERMISSION", code, "Permission deleted");
    }

    @GetMapping("/permissions/{code}/history")
    @PreAuthorize("hasAuthority('user:write')")
    public List<AuditHistoryResponse> permissionHistory(@PathVariable String code) {
        return historyRows("PERMISSION", code);
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('user:write')")
    public List<RoleResponse> roleList() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return roles.findAllByInstitutionIdIsNullOrInstitutionId(institutionId).stream()
            .map(this::toRole)
            .sorted(Comparator.comparing(RoleResponse::displayName, String.CASE_INSENSITIVE_ORDER))
            .toList();
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('user:write')")
    @Transactional
    public RoleResponse createRole(@Valid @RequestBody RoleRequest request, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        String displayName = cleanRoleName(request.name());
        if (roles.existsByInstitutionIdAndDisplayNameIgnoreCase(institutionId, displayName)) {
            throw new IllegalArgumentException("A role template with this name already exists");
        }
        String code = "CUSTOM_" + UUID.randomUUID().toString().replace("-", "");
        Role role = new Role(code, displayName, request.description().trim(), institutionId);
        Set<Permission> selectedPermissions = resolvePermissions(request.permissionCodes());
        requirePlatformAdministratorFor(selectedPermissions, authentication);
        role.replacePermissions(selectedPermissions);
        roles.save(role);
        UUID actorId = actorId(authentication);
        audit.record(actorId, "CREATE", "ROLE", code, "Role template created: " + displayName);
        selectedPermissions.stream().map(Permission::getCode).sorted()
            .forEach(permissionCode -> recordPermissionGrant(actorId, role, permissionCode));
        return toRole(role);
    }

    @PutMapping("/roles/{name}")
    @PreAuthorize("hasAuthority('user:write')")
    @Transactional
    public RoleResponse updateRole(@PathVariable String name, @Valid @RequestBody RoleRequest request,
                                   Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Role role = roles.findById(name)
            .filter(existing -> institutionId.equals(existing.getInstitutionId()))
            .orElseThrow(() -> new IllegalArgumentException("Editable role template not found"));
        String displayName = cleanRoleName(request.name());
        if (!role.getDisplayName().equalsIgnoreCase(displayName)
            && roles.existsByInstitutionIdAndDisplayNameIgnoreCase(institutionId, displayName)) {
            throw new IllegalArgumentException("A role template with this name already exists");
        }

        Set<Permission> replacement = resolvePermissions(request.permissionCodes());
        requirePlatformAdministratorFor(replacement, authentication);
        Set<String> oldCodes = role.getPermissions().stream().map(Permission::getCode).collect(Collectors.toSet());
        Set<String> newCodes = replacement.stream().map(Permission::getCode).collect(Collectors.toSet());
        Set<String> granted = new HashSet<>(newCodes);
        granted.removeAll(oldCodes);
        Set<String> revoked = new HashSet<>(oldCodes);
        revoked.removeAll(newCodes);

        UUID actorId = actorId(authentication);
        if (role.getPermissions().stream().anyMatch(permission -> permission.getCode().equals("user:write"))
            && replacement.stream().noneMatch(permission -> permission.getCode().equals("user:write"))) {
            boolean actorDependsOnRole = users.findByIdAndInstitutionId(actorId, institutionId)
                .map(account -> account.getRoles().contains(role)
                    && account.getRoles().stream().filter(assigned -> !assigned.equals(role))
                        .flatMap(assigned -> assigned.getPermissions().stream())
                        .noneMatch(permission -> permission.getCode().equals("user:write")))
                .orElse(false);
            if (actorDependsOnRole) {
                throw new IllegalArgumentException("You cannot remove your own user-management access");
            }
        }

        role.updateDetails(displayName, request.description().trim());
        role.replacePermissions(replacement);
        roles.save(role);
        audit.record(actorId, "UPDATE", "ROLE", role.getName(),
            "Role template details updated; permissions granted=" + granted.size() + ", revoked=" + revoked.size());
        granted.stream().sorted().forEach(code -> recordPermissionGrant(actorId, role, code));
        revoked.stream().sorted().forEach(code -> recordPermissionRevoke(actorId, role, code));
        return toRole(role);
    }

    @GetMapping("/roles/{name}/history")
    @PreAuthorize("hasAuthority('user:write')")
    public List<AuditHistoryResponse> roleHistory(@PathVariable String name) {
        UUID institutionId = TenantContext.requireInstitutionId();
        roles.findById(name).filter(role -> role.getInstitutionId() == null
                || role.getInstitutionId().equals(institutionId))
            .orElseThrow(() -> new IllegalArgumentException("Role template not found"));
        List<AuditHistoryResponse> roleChanges = historyRows("ROLE", name);
        List<AuditHistoryResponse> permissionChanges = historyRows("ROLE_PERMISSION", name);
        return java.util.stream.Stream.concat(roleChanges.stream(), permissionChanges.stream())
            .sorted(Comparator.comparing(AuditHistoryResponse::occurredAt).reversed())
            .limit(200)
            .toList();
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('user:write')")
    public Page<UserResponse> userList(@RequestParam(required = false) String query,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "50") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        UUID institutionId = TenantContext.requireInstitutionId();
        String normalized = query == null || query.isBlank() ? null : query.trim();
        return users.searchByInstitution(institutionId, normalized,
                PageRequest.of(page, size, Sort.by(Sort.Order.asc("lastName"), Sort.Order.asc("firstName"))))
            .map(this::toUser);
    }

    @PatchMapping("/users/{userId}/roles")
    @PreAuthorize("hasAuthority('user:write')")
    @Transactional
    public UserResponse updateUserRoles(@PathVariable UUID userId,
                                        @Valid @RequestBody AccountRoleChangeRequest request,
                                        Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId(authentication);
        UserAccount user = users.findByIdAndInstitutionIdForUpdate(userId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("User account not found"));

        List<String> previous = user.getRoles().stream().map(Role::getName).sorted().toList();
        List<String> expected = normalizeRoleNames(request.expectedRoleNames());
        if (!previous.equals(expected)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This account's roles changed after the preview. Reload before applying your change.");
        }
        List<Role> replacement = resolveRoles(request.roleNames(), institutionId);
        List<String> next = replacement.stream().map(Role::getName).sorted().toList();
        Set<String> previousSet = new HashSet<>(previous);
        Set<String> nextSet = new HashSet<>(next);
        if (previousSet.equals(nextSet)) return toUser(user);

        if (userId.equals(actorId) && replacement.stream()
            .noneMatch(role -> role.getPermissions().stream().anyMatch(permission -> permission.getCode().equals("user:write")))) {
            throw new IllegalArgumentException("You cannot remove your own user-management access");
        }

        Set<String> confirmations = request.sensitiveRoleConfirmations() == null
            ? Set.of() : Set.copyOf(request.sensitiveRoleConfirmations());
        for (Role role : replacement) {
            if (!previousSet.contains(role.getName())) {
                if (grantsPlatformAdministration(role) && !isPlatformAdministrator(authentication)) {
                    throw new AccessDeniedException(
                        "Only a platform administrator can assign roles that grant platform administration");
                }
                if (isSensitive(role) && !confirmations.contains("ASSIGN " + role.getDisplayName())) {
                    throw new IllegalArgumentException("Explicit confirmation is required to assign sensitive role: "
                        + role.getDisplayName());
                }
            }
        }
        boolean revokesPlatformAdministration = user.getRoles().stream()
            .filter(role -> previousSet.contains(role.getName()) && !nextSet.contains(role.getName()))
            .anyMatch(this::grantsPlatformAdministration);
        if (revokesPlatformAdministration && !isPlatformAdministrator(authentication)) {
            throw new AccessDeniedException(
                "Only a platform administrator can revoke roles that grant platform administration");
        }

        user.getRoles().clear();
        user.getRoles().addAll(replacement);
        StaffRoleHistory history = new StaffRoleHistory(userId, String.join(",", previous),
            String.join(",", next), request.reason().trim(), actorId);
        history.assignInstitutionId(institutionId);
        roleHistory.save(history);
        audit.record(actorId, "UPDATE_ROLES", "USER_ACCOUNT", userId.toString(),
            "Role assignment changed from [" + String.join(", ", previous) + "] to ["
                + String.join(", ", next) + "]. Reason: " + request.reason().trim());
        return toUser(user);
    }

    @GetMapping("/users/{userId}/role-history")
    @PreAuthorize("hasAuthority('user:write')")
    public List<RoleHistoryResponse> userRoleHistory(@PathVariable UUID userId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (!users.existsByInstitutionIdAndId(institutionId, userId)) {
            throw new IllegalArgumentException("User account not found");
        }
        return roleHistory.findAllByInstitutionIdAndAccountIdOrderByChangedAtDesc(institutionId, userId)
            .stream().map(row -> new RoleHistoryResponse(row.getId(), splitRoles(row.getPreviousRoles()),
                splitRoles(row.getNewRoles()), row.getReason(), row.getActorUserId(),
                actorName(row.getActorUserId(), institutionId), row.getChangedAt()))
            .toList();
    }

    private List<AuditHistoryResponse> historyRows(String resource, String resourceId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        return auditEvents.findAllByInstitutionIdAndResourceAndResourceIdOrderByOccurredAtDesc(
                institutionId, resource, resourceId).stream()
            .map(event -> toAuditHistory(event, institutionId))
            .toList();
    }

    private AuditHistoryResponse toAuditHistory(AuditEvent event, UUID institutionId) {
        return new AuditHistoryResponse(event.getAction(), event.getResource(), event.getDetails(),
            event.getActorUserId(), actorName(event.getActorUserId(), institutionId), event.getOccurredAt());
    }

    private String actorName(UUID actorId, UUID institutionId) {
        if (actorId == null) return "System";
        return users.findByIdAndInstitutionId(actorId, institutionId)
            .map(user -> user.getFirstName() + " " + user.getLastName())
            .orElse("Former or unavailable account");
    }

    private void recordPermissionGrant(UUID actorId, Role role, String code) {
        audit.record(actorId, "GRANT_PERMISSION", "ROLE_PERMISSION", role.getName(),
            "Granted permission " + code + " to " + role.getDisplayName());
    }

    private void recordPermissionRevoke(UUID actorId, Role role, String code) {
        audit.record(actorId, "REVOKE_PERMISSION", "ROLE_PERMISSION", role.getName(),
            "Revoked permission " + code + " from " + role.getDisplayName());
    }

    private Set<Permission> resolvePermissions(Set<String> codes) {
        if (codes == null || codes.isEmpty()) return Set.of();
        return codes.stream().map(code -> permissions.findById(code.trim())
            .orElseThrow(() -> new IllegalArgumentException("Permission not found: " + code)))
            .collect(Collectors.toSet());
    }

    private List<Role> resolveRoles(List<String> codes, UUID institutionId) {
        List<String> normalized = normalizeRoleNames(codes);
        if (normalized.isEmpty()) throw new IllegalArgumentException("At least one role is required");
        List<Role> selected = new ArrayList<>();
        for (String code : normalized) {
            Role role = roles.findById(code)
                .filter(candidate -> candidate.getInstitutionId() == null
                    || candidate.getInstitutionId().equals(institutionId))
                .orElseThrow(() -> new IllegalArgumentException("Role unavailable: " + code));
            selected.add(role);
        }
        return selected;
    }

    private List<String> normalizeRoleNames(List<String> names) {
        if (names == null) return List.of();
        List<String> normalized = names.stream().map(name -> {
            if (name == null || name.isBlank()) throw new IllegalArgumentException("Role name is required");
            return name.trim().toUpperCase();
        }).sorted().toList();
        if (new HashSet<>(normalized).size() != normalized.size()) {
            throw new IllegalArgumentException("Role names must be unique");
        }
        return normalized;
    }

    private boolean isSensitive(Role role) {
        return "SUPER_ADMINISTRATOR".equals(role.getName())
            || role.getPermissions().stream().map(Permission::getCode).anyMatch(SENSITIVE_PERMISSIONS::contains);
    }

    private boolean grantsPlatformAdministration(Role role) {
        return "SUPER_ADMINISTRATOR".equals(role.getName())
            || role.getPermissions().stream().map(Permission::getCode).anyMatch(PLATFORM_ADMIN_PERMISSIONS::contains);
    }

    private void requirePlatformAdministratorFor(Set<Permission> selectedPermissions, Authentication authentication) {
        if (selectedPermissions.stream().map(Permission::getCode).anyMatch(PLATFORM_ADMIN_PERMISSIONS::contains)
            && !isPlatformAdministrator(authentication)) {
            throw new AccessDeniedException("Only a platform administrator can grant user or institution administration");
        }
    }

    private boolean isPlatformAdministrator(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_SUPER_ADMINISTRATOR"));
    }

    private String cleanRoleName(String name) {
        String cleaned = name.trim().replaceAll("\\s+", " ");
        if (cleaned.isBlank()) throw new IllegalArgumentException("Role name is required");
        return cleaned;
    }

    private RoleResponse toRole(Role role) {
        return new RoleResponse(role.getName(), role.getDisplayName(), role.getDescription(),
            role.getPermissions().stream().map(Permission::getCode).sorted().toList(),
            role.getInstitutionId() == null);
    }

    private UserResponse toUser(UserAccount user) {
        return new UserResponse(user.getId(), user.getFirstName(), user.getLastName(), user.getEmail(),
            user.isActive(), user.getRoles().stream().map(Role::getName).sorted().toList());
    }

    private List<String> splitRoles(String rolesValue) {
        if (rolesValue == null || rolesValue.isBlank()) return List.of();
        return List.of(rolesValue.split(","));
    }

    private UUID actorId(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) {
            return user.getUserId();
        }
        throw new IllegalStateException("Authenticated staff administrator is required");
    }
}
