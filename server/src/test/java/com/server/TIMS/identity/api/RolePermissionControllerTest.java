package com.server.TIMS.identity.api;

import com.server.TIMS.audit.application.AuditService;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RolePermissionControllerTest {
    private final UUID institutionId = UUID.randomUUID();

    @AfterEach
    void clearTenant() {
        TenantContext.clear();
    }

    @Test
    void roleListIncludesSystemAndCurrentInstitutionTemplatesOnly() {
        TenantContext.setInstitutionId(institutionId);
        Role systemRole = new Role("LECTURER", "Teaching access");
        Role localRole = new Role("CUSTOM_LOCAL", "Teaching Assistant", "Scoped role", institutionId);
        when(roleRepository().findAllByInstitutionIdIsNullOrInstitutionId(institutionId))
            .thenReturn(List.of(systemRole, localRole));

        List<RolePermissionController.RoleResponse> response = controller().roleList();

        assertThat(response).extracting(RolePermissionController.RoleResponse::name)
            .containsExactlyInAnyOrder("LECTURER", "CUSTOM_LOCAL");
        assertThat(response).filteredOn(RolePermissionController.RoleResponse::systemRole)
            .extracting(RolePermissionController.RoleResponse::displayName).containsExactly("LECTURER");
    }

    @Test
    void sensitiveRoleAssignmentRequiresExactConfirmationAndIndependentApproval() {
        TenantContext.setInstitutionId(institutionId);
        UUID accountId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UserAccount account = new UserAccount("staff@example.test", "encoded", "Asha", "Njeri", institutionId);
        Role currentRole = new Role("LECTURER", "Teaching access");
        Role sensitiveRole = new Role("SUPER_ADMINISTRATOR", "Full administration");
        sensitiveRole.getPermissions().add(new Permission("user:write", "Manage access"));
        account.getRoles().add(currentRole);
        when(users().findByIdAndInstitutionIdForUpdate(accountId, institutionId)).thenReturn(Optional.of(account));
        when(users().findByIdAndInstitutionId(accountId, institutionId)).thenReturn(Optional.of(account));
        when(roleRepository().findById("SUPER_ADMINISTRATOR")).thenReturn(Optional.of(sensitiveRole));
        when(approvalRequests().save(any(RoleAssignmentApprovalRequest.class))).thenAnswer(invocation -> {
            RoleAssignmentApprovalRequest approval = invocation.getArgument(0);
            ReflectionTestUtils.setField(approval, "id", UUID.randomUUID());
            return approval;
        });
        var authentication = authentication(actorId, true);
        var invalidRequest = new RolePermissionController.AccountRoleChangeRequest(
            List.of("LECTURER"), List.of("SUPER_ADMINISTRATOR"), "Approved access review", List.of());

        assertThatThrownBy(() -> controller().updateUserRoles(accountId, invalidRequest, authentication))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Explicit confirmation");
        assertThat(account.getRoles()).containsExactly(currentRole);

        var confirmedRequest = new RolePermissionController.AccountRoleChangeRequest(
            List.of("LECTURER"), List.of("SUPER_ADMINISTRATOR"), "Approved access review",
            List.of("ASSIGN SUPER ADMINISTRATOR"));
        RolePermissionController.RoleAssignmentResult result =
            controller().updateUserRoles(accountId, confirmedRequest, authentication);

        assertThat(result.approvalRequired()).isTrue();
        assertThat(result.user()).isNull();
        assertThat(result.approvalRequest().status()).isEqualTo(RoleAssignmentApprovalStatus.PENDING);
        assertThat(result.approvalRequest().requestedRoleNames()).containsExactly("SUPER_ADMINISTRATOR");
        assertThat(account.getRoles()).containsExactly(currentRole);
        verify(approvalRequests()).save(any(RoleAssignmentApprovalRequest.class));
        verify(roleHistory(), never()).save(any());
        verify(audit()).record(eq(actorId), eq("REQUEST_PRIVILEGED_ROLE_ASSIGNMENT"),
            eq("ROLE_ASSIGNMENT_APPROVAL"), eq(result.approvalRequest().id().toString()), any());
    }

    @Test
    void nonPlatformAdministratorCannotAssignSuperAdministratorEvenWithConfirmation() {
        TenantContext.setInstitutionId(institutionId);
        UUID accountId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UserAccount account = new UserAccount("staff@example.test", "encoded", "Asha", "Njeri", institutionId);
        Role currentRole = new Role("LECTURER", "Teaching access");
        Role sensitiveRole = new Role("SUPER_ADMINISTRATOR", "Full administration");
        sensitiveRole.getPermissions().add(new Permission("user:write", "Manage access"));
        account.getRoles().add(currentRole);
        when(users().findByIdAndInstitutionIdForUpdate(accountId, institutionId)).thenReturn(Optional.of(account));
        when(roleRepository().findById("SUPER_ADMINISTRATOR")).thenReturn(Optional.of(sensitiveRole));
        var request = new RolePermissionController.AccountRoleChangeRequest(
            List.of("LECTURER"), List.of("SUPER_ADMINISTRATOR"), "Approved access review",
            List.of("ASSIGN SUPER ADMINISTRATOR"));

        assertThatThrownBy(() -> controller().updateUserRoles(accountId, request, authentication(actorId, false)))
            .isInstanceOf(org.springframework.security.access.AccessDeniedException.class)
            .hasMessageContaining("Only a platform administrator");
        assertThat(account.getRoles()).containsExactly(currentRole);
    }

    @Test
    void nonPlatformAdministratorCannotAssignTenantRoleWithPlatformAdministrationPermission() {
        TenantContext.setInstitutionId(institutionId);
        UUID accountId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UserAccount account = new UserAccount("staff@example.test", "encoded", "Asha", "Njeri", institutionId);
        Role currentRole = new Role("LECTURER", "Teaching access");
        Role customRole = new Role("CUSTOM_REGISTRY_ADMIN", "Registry administration", "Tenant template", institutionId);
        customRole.getPermissions().add(new Permission("user:write", "Manage access"));
        account.getRoles().add(currentRole);
        when(users().findByIdAndInstitutionIdForUpdate(accountId, institutionId)).thenReturn(Optional.of(account));
        when(roleRepository().findById(customRole.getName())).thenReturn(Optional.of(customRole));
        var request = new RolePermissionController.AccountRoleChangeRequest(
            List.of("LECTURER"), List.of(customRole.getName()), "Approved access review",
            List.of("ASSIGN Registry administration"));

        assertThatThrownBy(() -> controller().updateUserRoles(accountId, request, authentication(actorId, false)))
            .isInstanceOf(org.springframework.security.access.AccessDeniedException.class)
            .hasMessage("Only a platform administrator can assign roles that grant platform administration");
        assertThat(account.getRoles()).containsExactly(currentRole);
    }

    private RolePermissionController controller() {
        return new RolePermissionController(roleRepository(), mock(PermissionRepository.class), users(),
            approvalRequests(), roleHistory(),
            mock(AuditEventRepository.class), audit());
    }

    private RoleRepository roleRepository() {
        return roleRepository;
    }

    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final UserAccountRepository users = mock(UserAccountRepository.class);
    private final RoleAssignmentApprovalRequestRepository approvalRequests =
        mock(RoleAssignmentApprovalRequestRepository.class);
    private final StaffRoleHistoryRepository roleHistory = mock(StaffRoleHistoryRepository.class);
    private final AuditService audit = mock(AuditService.class);

    private UserAccountRepository users() { return users; }
    private RoleAssignmentApprovalRequestRepository approvalRequests() { return approvalRequests; }
    private StaffRoleHistoryRepository roleHistory() { return roleHistory; }
    private AuditService audit() { return audit; }

    private UsernamePasswordAuthenticationToken authentication(UUID userId) {
        return authentication(userId, false);
    }

    private UsernamePasswordAuthenticationToken authentication(UUID userId, boolean platformAdmin) {
        TenantUserDetails principal = new TenantUserDetails(userId, institutionId, "admin@example.test",
            "encoded", true, platformAdmin
                ? Set.of(new SimpleGrantedAuthority("user:write"), new SimpleGrantedAuthority("ROLE_SUPER_ADMINISTRATOR"))
                : Set.of(new SimpleGrantedAuthority("user:write")));
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }
}
