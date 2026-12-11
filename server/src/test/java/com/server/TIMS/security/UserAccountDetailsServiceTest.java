package com.server.TIMS.security;

import com.server.TIMS.identity.domain.Permission;
import com.server.TIMS.identity.domain.Role;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.PermissionRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserAccountDetailsServiceTest {
    @Test
    void superAdministratorReceivesEveryRegisteredPermission() {
        UserAccountRepository users = mock(UserAccountRepository.class);
        PermissionRepository permissions = mock(PermissionRepository.class);
        UserAccount account = accountWithRole("SUPER_ADMINISTRATOR");
        when(users.findByEmailIgnoreCase(account.getEmail())).thenReturn(Optional.of(account));
        when(permissions.findAll()).thenReturn(List.of(new Permission("finance:read", "Read finance")));
        UserAccountDetailsService service = new UserAccountDetailsService(users, permissions);

        var details = service.loadUserByUsername(account.getEmail());

        assertThat(authorityNames(details.getAuthorities()))
            .contains("ROLE_SUPER_ADMINISTRATOR", "finance:read");
        verify(permissions).findAll();
    }

    @Test
    void otherRolesDoNotReceiveUnassignedRegisteredPermissions() {
        UserAccountRepository users = mock(UserAccountRepository.class);
        PermissionRepository permissions = mock(PermissionRepository.class);
        UserAccount account = accountWithRole("LECTURER");
        when(users.findByEmailIgnoreCase(account.getEmail())).thenReturn(Optional.of(account));
        UserAccountDetailsService service = new UserAccountDetailsService(users, permissions);

        var details = service.loadUserByUsername(account.getEmail());

        assertThat(authorityNames(details.getAuthorities()))
            .containsExactly("ROLE_LECTURER");
    }

    @Test
    void loadsLinkedStudentAccountByStudentNumberWithinInstitution() {
        UUID institutionId = UUID.randomUUID();
        TenantContext.setInstitutionId(institutionId);
        UserAccountRepository users = mock(UserAccountRepository.class);
        PermissionRepository permissions = mock(PermissionRepository.class);
        UserAccount account = new UserAccount(
            "student@example.com", "password-hash", "Test", "Student", institutionId);
        account.getRoles().add(new Role("STUDENT", "Student role"));
        when(users.findByStudentNumberIgnoreCaseAndInstitutionId("stu-2026-001", institutionId))
            .thenReturn(Optional.of(account));
        UserAccountDetailsService service = new UserAccountDetailsService(users, permissions);

        try {
            var details = service.loadUserByUsername("stu-2026-001");

            assertThat(details.getUsername()).isEqualTo("student@example.com");
            assertThat(authorityNames(details.getAuthorities())).contains("ROLE_STUDENT");
            verify(users).findByStudentNumberIgnoreCaseAndInstitutionId("stu-2026-001", institutionId);
        } finally {
            TenantContext.clear();
        }
    }

    private static UserAccount accountWithRole(String roleName) {
        UserAccount account = new UserAccount(
            "user@example.com", "password-hash", "Test", "User", UUID.randomUUID());
        account.getRoles().add(new Role(roleName, "Test role"));
        return account;
    }

    private static List<String> authorityNames(Iterable<? extends GrantedAuthority> authorities) {
        var names = new java.util.ArrayList<String>();
        authorities.forEach(authority -> names.add(authority.getAuthority()));
        return names;
    }
}
