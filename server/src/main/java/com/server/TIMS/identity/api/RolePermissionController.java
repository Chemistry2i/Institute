package com.server.TIMS.identity.api;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.domain.Permission;
import com.server.TIMS.identity.domain.Role;
import com.server.TIMS.identity.repository.PermissionRepository;
import com.server.TIMS.identity.repository.RoleRepository;
import com.server.TIMS.security.TenantUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/identity")
public class RolePermissionController {
    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final AuditService audit;

    public RolePermissionController(RoleRepository roles, PermissionRepository permissions, AuditService audit) {
        this.roles = roles;
        this.permissions = permissions;
        this.audit = audit;
    }

    public record PermissionRequest(@NotBlank @Size(max = 100) String code,
                                    @NotBlank @Size(max = 150) String description) {}
    public record PermissionResponse(String code, String description) {}
    public record RoleRequest(@NotBlank @Size(max = 50) String name,
                              @NotBlank @Size(max = 150) String description,
                              @Size(max = 500) Set<String> permissionCodes) {}
    public record RoleResponse(String name, String description, List<String> permissionCodes) {}

    @GetMapping("/permissions")
    @PreAuthorize("hasAuthority('users:manage')")
    public List<PermissionResponse> permissionList() {
        return permissions.findAll().stream()
            .map(permission -> new PermissionResponse(permission.getCode(), permission.getDescription()))
            .sorted(java.util.Comparator.comparing(PermissionResponse::code))
            .toList();
    }

    @PostMapping("/permissions")
    @PreAuthorize("hasAuthority('users:manage')")
    public PermissionResponse createPermission(@Valid @RequestBody PermissionRequest request, Authentication authentication) {
        String code = request.code().trim();
        if (permissions.existsById(code)) throw new IllegalArgumentException("Permission already exists");
        Permission permission = permissions.save(new Permission(code, request.description().trim()));
        audit.record(actorId(authentication), "CREATE", "PERMISSION", code, "Permission created");
        return new PermissionResponse(permission.getCode(), permission.getDescription());
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('users:manage')")
    public List<RoleResponse> roleList() {
        return roles.findAll().stream()
            .map(role -> new RoleResponse(role.getName(), role.getDescription(),
                role.getPermissions().stream().map(Permission::getCode).sorted().toList()))
            .sorted(java.util.Comparator.comparing(RoleResponse::name))
            .toList();
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('users:manage')")
    public RoleResponse createRole(@Valid @RequestBody RoleRequest request, Authentication authentication) {
        String name = request.name().trim().toUpperCase().replace(' ', '_');
        if (roles.existsById(name)) throw new IllegalArgumentException("Role already exists");
        Role role = new Role(name, request.description().trim());
        role.replacePermissions(resolvePermissions(request.permissionCodes()));
        roles.save(role);
        audit.record(actorId(authentication), "CREATE", "ROLE", name, "Role created");
        return toRole(role);
    }

    @PutMapping("/roles/{name}")
    @PreAuthorize("hasAuthority('users:manage')")
    public RoleResponse updateRole(@PathVariable String name, @Valid @RequestBody RoleRequest request, Authentication authentication) {
        String normalized = name.toUpperCase();
        Role role = roles.findById(normalized).orElseThrow(() -> new IllegalArgumentException("Role not found"));
        role.updateDescription(request.description().trim());
        role.replacePermissions(resolvePermissions(request.permissionCodes()));
        roles.save(role);
        audit.record(actorId(authentication), "UPDATE", "ROLE", normalized, "Role permissions or description updated");
        return toRole(role);
    }

    private Set<Permission> resolvePermissions(Set<String> codes) {
        if (codes == null) return Set.of();
        return codes.stream().map(code -> permissions.findById(code.trim())
            .orElseThrow(() -> new IllegalArgumentException("Permission not found: " + code))).collect(Collectors.toSet());
    }

    private RoleResponse toRole(Role role) {
        return new RoleResponse(role.getName(), role.getDescription(),
            role.getPermissions().stream().map(Permission::getCode).sorted().toList());
    }

    private UUID actorId(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof TenantUserDetails user) return user.getUserId();
        throw new IllegalStateException("Authenticated staff administrator is required");
    }
}
