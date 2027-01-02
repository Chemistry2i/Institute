package com.server.TIMS.identity.api;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.identity.domain.Permission;
import com.server.TIMS.identity.domain.Role;
import com.server.TIMS.identity.domain.RoleAssignmentApprovalRequest;
import com.server.TIMS.identity.domain.RoleAssignmentApprovalStatus;
import com.server.TIMS.identity.domain.StaffRoleHistory;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.PermissionRepository;
import com.server.TIMS.identity.repository.RoleAssignmentApprovalRequestRepository;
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
import org.springframework.http.ResponseEntity;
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
    private static final Set<String> PLATFORM_ADMIN_PERMISSIONS = Set.of(
        "user:write", "institution:write", "administration:manage");
    private static final Set<String> PRIVILEGED_PERMISSIONS = Set.of(
        "user:write", "institution:write", "finance:approve", "procurement:approve",
        "scholarships:approve", "communications:approve", "documents:approve",
        "student:lifecycle:approve", "welfare:manage", "administration:read", "administration:manage", "audit:read");
    private static final List<Set<String>> SEPARATION_OF_DUTIES = List.of(
        Set.of("finance:write", "finance:approve"),
        Set.of("procurement:manage", "procurement:approve"),
        Set.of("communications:write", "communications:approve"),
        Set.of("scholarships:write", "scholarships:approve"));

    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final UserAccountRepository users;
    private final RoleAssignmentApprovalRequestRepository approvalRequests;
    private final StaffRoleHistoryRepository roleHistory;
    private final AuditEventRepository auditEvents;
    private final AuditService audit;

    @org.springframework.beans.factory.annotation.Autowired
    public RolePermissionController(RoleRepository roles, PermissionRepository permissions,
                                    UserAccountRepository users,
                                    RoleAssignmentApprovalRequestRepository approvalRequests,
                                    StaffRoleHistoryRepository roleHistory,
                                    AuditEventRepository auditEvents, AuditService audit) {
        this.roles = roles;
        this.permissions = permissions;
        this.users = users;
        this.approvalRequests = approvalRequests;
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
    public record RoleAssignmentResult(boolean approvalRequired, UserResponse user,
                                       RoleApprovalResponse approvalRequest) {}
    public record RoleApprovalResponse(UUID id, UUID accountId, String accountName, String email,
                                       List<String> previousRoleNames, List<String> requestedRoleNames,
                                       String reason, UUID requestedBy, String requesterName,
                                       UUID decidedBy, String deciderName,
                                       RoleAssignmentApprovalStatus status, String decisionNote,
                                       Instant requestedAt, Instant decidedAt) {}
    public record RoleApprovalDecisionRequest(boolean approved,
                                              @NotBlank @Size(max = 500) String note) {}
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
        validateSeparationOfDuties(selectedPermissions.stream().map(Permission::getCode).collect(Collectors.toSet()));
        rejectPrivilegedCustomRolePermissions(selectedPermissions);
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
        validateSeparationOfDuties(replacement.stream().map(Permission::getCode).collect(Collectors.toSet()));
        rejectPrivilegedCustomRolePermissions(replacement);
        validateRoleUpdateForAssignedUsers(role, replacement, institutionId);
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

    @DeleteMapping("/roles/{name}")
    @PreAuthorize("hasAuthority('user:write')")
    @Transactional
    public ResponseEntity<Void> deleteRole(@PathVariable String name, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        Role role = roles.findById(name)
            .filter(existing -> institutionId.equals(existing.getInstitutionId()))
            .orElseThrow(() -> new IllegalArgumentException("Editable role template not found"));
        if (users.existsByRoles_Name(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Role is still assigned to user accounts");
        }
        if (approvalRequests.existsByInstitutionIdAndStatusAndRequestedRoleNamesContaining(
            institutionId, RoleAssignmentApprovalStatus.PENDING, name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Role is included in a pending privileged assignment request");
        }
        roles.delete(role);
        audit.record(actorId(authentication), "DELETE", "ROLE", name, "Role template deleted");
        return ResponseEntity.noContent().build();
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
                                       @RequestParam(required = false) Boolean active,
                                       @RequestParam(required = false) String roleName,
                                       @RequestParam(defaultValue = "0") int page,
                                       @RequestParam(defaultValue = "50") int size,
                                       @RequestParam(defaultValue = "name") String sort,
                                       @RequestParam(defaultValue = "asc") String direction) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        Sort.Direction sortDirection;
        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Direction must be asc or desc");
        }
        Sort userSort = switch (sort) {
            case "name" -> Sort.by(new Sort.Order(sortDirection, "lastName"),
                new Sort.Order(sortDirection, "firstName"));
            case "email" -> Sort.by(new Sort.Order(sortDirection, "email"));
            case "status" -> Sort.by(new Sort.Order(sortDirection, "active"));
            default -> throw new IllegalArgumentException("Unsupported user sort field");
        };
        UUID institutionId = TenantContext.requireInstitutionId();
        String normalized = query == null || query.isBlank() ? null : query.trim();
        String normalizedRole = roleName == null || roleName.isBlank() ? null : roleName.trim();
        return users.searchUsersByInstitution(institutionId, normalized, active, normalizedRole,
                PageRequest.of(page, size, userSort))
            .map(this::toUser);
    }

    @PatchMapping("/users/{userId}/roles")
    @PreAuthorize("hasAuthority('user:write')")
    @Transactional
    public RoleAssignmentResult updateUserRoles(@PathVariable UUID userId,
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
        if (previousSet.equals(nextSet)) return new RoleAssignmentResult(false, toUser(user), null);
        if (approvalRequests.existsByInstitutionIdAndAccountIdAndStatus(
            institutionId, userId, RoleAssignmentApprovalStatus.PENDING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "This account has a pending privileged role request; resolve it before changing roles");
        }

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
        validateUserSeparationOfDuties(replacement);
        boolean revokesPlatformAdministration = user.getRoles().stream()
            .filter(role -> previousSet.contains(role.getName()) && !nextSet.contains(role.getName()))
            .anyMatch(this::grantsPlatformAdministration);
        if (revokesPlatformAdministration && !isPlatformAdministrator(authentication)) {
            throw new AccessDeniedException(
                "Only a platform administrator can revoke roles that grant platform administration");
        }

        List<Role> privilegedAdditions = replacement.stream()
            .filter(role -> !previousSet.contains(role.getName()) && isPrivileged(role)).toList();
        if (!privilegedAdditions.isEmpty()) {
            if (approvalRequests.existsByInstitutionIdAndAccountIdAndStatus(
                institutionId, userId, RoleAssignmentApprovalStatus.PENDING)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This account already has a pending privileged role assignment request");
            }
            if (privilegedAdditions.stream().anyMatch(role -> !confirmations.contains("ASSIGN " + role.getDisplayName()))) {
                throw new IllegalArgumentException("Explicit confirmation is required for every privileged role assignment");
            }
            RoleAssignmentApprovalRequest approval = new RoleAssignmentApprovalRequest(userId, actorId,
                String.join(",", previous), String.join(",", next), request.reason().trim());
            approval.assignInstitutionId(institutionId);
            approvalRequests.save(approval);
            audit.record(actorId, "REQUEST_PRIVILEGED_ROLE_ASSIGNMENT", "ROLE_ASSIGNMENT_APPROVAL",
                approval.getId().toString(), "Requested roles [" + String.join(", ", next)
                    + "] for account " + userId + ". Reason: " + request.reason().trim());
            return new RoleAssignmentResult(true, null, approvalResponse(approval, institutionId));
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
        return new RoleAssignmentResult(false, toUser(user), null);
    }

    @GetMapping("/role-assignment-approvals/pending")
    @PreAuthorize("hasRole('SUPER_ADMINISTRATOR')")
    public List<RoleApprovalResponse> pendingRoleAssignmentApprovals() {
        UUID institutionId = TenantContext.requireInstitutionId();
        return approvalRequests.findTop100ByInstitutionIdAndStatusOrderByRequestedAtAsc(
                institutionId, RoleAssignmentApprovalStatus.PENDING).stream()
            .map(request -> approvalResponse(request, institutionId)).toList();
    }

    @GetMapping("/role-assignment-approvals")
    @PreAuthorize("hasRole('SUPER_ADMINISTRATOR')")
    public List<RoleApprovalResponse> roleAssignmentApprovals(
            @RequestParam(required = false) RoleAssignmentApprovalStatus status,
            @RequestParam(required = false) String query) {
        UUID institutionId = TenantContext.requireInstitutionId();
        List<RoleAssignmentApprovalRequest> rows = status == null
            ? approvalRequests.findTop100ByInstitutionIdOrderByRequestedAtDesc(institutionId)
            : approvalRequests.findTop100ByInstitutionIdAndStatusOrderByRequestedAtDesc(institutionId, status);
        String normalized = query == null || query.isBlank() ? null : query.trim().toLowerCase(java.util.Locale.ROOT);
        return rows.stream()
            .map(request -> approvalResponse(request, institutionId))
            .filter(response -> {
                if (normalized == null) return true;
                return (response.accountName() != null && response.accountName().toLowerCase(java.util.Locale.ROOT).contains(normalized))
                    || (response.email() != null && response.email().toLowerCase(java.util.Locale.ROOT).contains(normalized))
                    || response.requestedRoleNames().stream().anyMatch(r -> r.toLowerCase(java.util.Locale.ROOT).contains(normalized))
                    || (response.reason() != null && response.reason().toLowerCase(java.util.Locale.ROOT).contains(normalized));
            })
            .toList();
    }

    @PostMapping("/role-assignment-approvals/{requestId}/decision")
    @PreAuthorize("hasRole('SUPER_ADMINISTRATOR')")
    @Transactional
    public RoleApprovalResponse decideRoleAssignmentApproval(@PathVariable UUID requestId,
        @Valid @RequestBody RoleApprovalDecisionRequest decision, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UUID actorId = actorId(authentication);
        RoleAssignmentApprovalRequest approval = approvalRequests.findByIdAndInstitutionIdForUpdate(
                requestId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Role assignment approval request not found"));
        if (approval.getStatus() != RoleAssignmentApprovalStatus.PENDING) {
            throw new IllegalArgumentException("Only pending role assignment requests can be decided");
        }
        if (approval.getRequestedBy().equals(actorId) || approval.getAccountId().equals(actorId)) {
            throw new AccessDeniedException("The requester and target account cannot approve their own privileged role change");
        }
        UserAccount target = users.findByIdAndInstitutionIdForUpdate(approval.getAccountId(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Target account not found"));
        List<String> current = target.getRoles().stream().map(Role::getName).sorted().toList();
        List<String> expected = normalizeRoleNames(splitRoles(approval.getPreviousRoleNames()));
        if (!current.equals(expected)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "The target account's roles changed after this approval was requested");
        }
        if (decision.approved()) {
            List<Role> replacement = resolveRoles(
                splitRoles(approval.getRequestedRoleNames()), institutionId);
            validateUserSeparationOfDuties(replacement);
            target.getRoles().clear();
            target.getRoles().addAll(replacement);
            StaffRoleHistory history = new StaffRoleHistory(target.getId(), String.join(",", current),
                String.join(",", replacement.stream().map(Role::getName).sorted().toList()),
                approval.getReason(), actorId);
            history.assignInstitutionId(institutionId);
            roleHistory.save(history);
            users.save(target);
        }
        RoleAssignmentApprovalStatus status = decision.approved()
            ? RoleAssignmentApprovalStatus.APPROVED : RoleAssignmentApprovalStatus.REJECTED;
        approval.decide(status, decision.note().trim(), actorId);
        audit.record(actorId, decision.approved() ? "APPROVE_PRIVILEGED_ROLE_ASSIGNMENT"
                : "REJECT_PRIVILEGED_ROLE_ASSIGNMENT",
            "ROLE_ASSIGNMENT_APPROVAL", requestId.toString(),
            "Account " + approval.getAccountId() + "; requester " + approval.getRequestedBy()
                + "; note: " + decision.note().trim());
        return approvalResponse(approval, institutionId);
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

    @GetMapping("/users/{userId}/role-approval-history")
    @PreAuthorize("hasAuthority('user:write')")
    public List<RoleApprovalResponse> userRoleApprovalHistory(@PathVariable UUID userId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        if (!users.existsByInstitutionIdAndId(institutionId, userId)) {
            throw new IllegalArgumentException("User account not found");
        }
        return approvalRequests.findTop100ByInstitutionIdAndAccountIdOrderByRequestedAtDesc(
                institutionId, userId).stream()
            .map(request -> approvalResponse(request, institutionId)).toList();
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
        return isPrivileged(role);
    }

    private boolean isPrivileged(Role role) {
        return "SUPER_ADMINISTRATOR".equals(role.getName())
            || role.getPermissions().stream().map(Permission::getCode).anyMatch(PRIVILEGED_PERMISSIONS::contains);
    }

    private void rejectPrivilegedCustomRolePermissions(Set<Permission> selectedPermissions) {
        Set<String> privileged = selectedPermissions.stream().map(Permission::getCode)
            .filter(PRIVILEGED_PERMISSIONS::contains).collect(Collectors.toSet());
        if (!privileged.isEmpty()) {
            throw new IllegalArgumentException("Privileged permissions are reserved for institution-approved system roles: "
                + String.join(", ", privileged.stream().sorted().toList()));
        }
    }

    private void validateSeparationOfDuties(Set<String> permissionCodes) {
        for (Set<String> conflict : SEPARATION_OF_DUTIES) {
            if (permissionCodes.containsAll(conflict)) {
                throw new IllegalArgumentException("A role cannot combine conflicting permissions: "
                    + String.join(" and ", conflict.stream().sorted().toList()));
            }
        }
    }

    private void validateUserSeparationOfDuties(List<Role> selectedRoles) {
        if (selectedRoles.stream().anyMatch(role -> role.getName().equals("SUPER_ADMINISTRATOR"))) return;
        Set<String> permissionCodes = selectedRoles.stream().flatMap(role -> role.getPermissions().stream())
            .map(Permission::getCode).collect(Collectors.toSet());
        validateSeparationOfDuties(permissionCodes);
    }

    private void validateRoleUpdateForAssignedUsers(Role role, Set<Permission> replacement, UUID institutionId) {
        Set<String> replacementCodes = replacement.stream().map(Permission::getCode).collect(Collectors.toSet());
        for (UserAccount account : users.findAllByInstitutionIdAndRoles_Name(institutionId, role.getName())) {
            if (account.getRoles().stream().anyMatch(assigned -> assigned.getName().equals("SUPER_ADMINISTRATOR"))) {
                continue;
            }
            Set<String> accountPermissions = account.getRoles().stream()
                .filter(assigned -> !assigned.getName().equals(role.getName()))
                .flatMap(assigned -> assigned.getPermissions().stream())
                .map(Permission::getCode).collect(Collectors.toSet());
            accountPermissions.addAll(replacementCodes);
            validateSeparationOfDuties(accountPermissions);
        }
    }

    private RoleApprovalResponse approvalResponse(RoleAssignmentApprovalRequest request, UUID institutionId) {
        UserAccount target = users.findByIdAndInstitutionId(request.getAccountId(), institutionId)
            .orElseThrow(() -> new IllegalStateException("Approval target account is unavailable"));
        String requesterName = users.findByIdAndInstitutionId(request.getRequestedBy(), institutionId)
            .map(user -> user.getFirstName() + " " + user.getLastName())
            .orElse("Former or unavailable account");
        String deciderName = request.getDecidedBy() == null ? null
            : users.findByIdAndInstitutionId(request.getDecidedBy(), institutionId)
                .map(user -> user.getFirstName() + " " + user.getLastName())
                .orElse("Former or unavailable account");
        return new RoleApprovalResponse(request.getId(), target.getId(),
            target.getFirstName() + " " + target.getLastName(), target.getEmail(),
            splitRoles(request.getPreviousRoleNames()), splitRoles(request.getRequestedRoleNames()),
            request.getReason(), request.getRequestedBy(), requesterName, request.getDecidedBy(),
            deciderName, request.getStatus(),
            request.getDecisionNote(), request.getRequestedAt(), request.getDecidedAt());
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
