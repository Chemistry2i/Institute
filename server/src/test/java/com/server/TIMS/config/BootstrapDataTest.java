package com.server.TIMS.config;

import com.server.TIMS.identity.domain.Permission;
import com.server.TIMS.identity.domain.Role;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.PermissionRepository;
import com.server.TIMS.identity.repository.RoleRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BootstrapDataTest {
    @Test
    void newUserAccountLeavesUuidGenerationToJpa() {
        UserAccount account = new UserAccount("admin@example.org", "hash", "Admin", "User", null);

        assertThat(account.getId()).isNull();
    }

    @Test
    void configuredBootstrapAccountReceivesEverySeededPermission() {
        RoleRepository roles = mock(RoleRepository.class);
        PermissionRepository permissions = mock(PermissionRepository.class);
        UserAccountRepository users = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        List<Permission> allPermissions = List.of(
            new Permission("institution:write", "Manage institution"),
            new Permission("admissions:read", "Read admissions"),
            new Permission("admissions:offer", "Issue offers")
        );
        UserAccount configuredAccount = new UserAccount("admin@example.org", "existing-hash", "Admin", "User", null);

        when(permissions.findById(anyString())).thenReturn(Optional.empty());
        when(permissions.save(any(Permission.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(permissions.findAll()).thenReturn(allPermissions);
        when(permissions.findAllById(any())).thenReturn(allPermissions);
        when(roles.findById(anyString())).thenReturn(Optional.empty());
        when(roles.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(users.findByEmailIgnoreCase("admin@example.org")).thenReturn(Optional.of(configuredAccount));
        when(users.save(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        new BootstrapData().seed(roles, permissions, users, passwordEncoder, "admin@example.org", "local-password");

        assertThat(configuredAccount.getRoles()).anySatisfy(role -> {
            assertThat(role.getName()).isEqualTo("SUPER_ADMINISTRATOR");
            assertThat(role.getPermissions()).containsAll(allPermissions);
        });
    }

    @Test
    void createsFirstSuperAdministratorUsingEncodedConfiguredPassword() {
        RoleRepository roles = mock(RoleRepository.class);
        PermissionRepository permissions = mock(PermissionRepository.class);
        UserAccountRepository users = mock(UserAccountRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(permissions.findById(anyString())).thenReturn(Optional.empty());
        when(permissions.save(any(Permission.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(permissions.findAll()).thenReturn(List.of());
        when(permissions.findAllById(any())).thenReturn(List.of());
        when(roles.findById(anyString())).thenReturn(Optional.empty());
        when(roles.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(passwordEncoder.encode("strong-password")).thenReturn("encoded-password");
        when(users.findByEmailIgnoreCase("new-admin@example.org")).thenReturn(Optional.empty());
        when(users.save(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        new BootstrapData().seed(roles, permissions, users, passwordEncoder, "new-admin@example.org", "strong-password");

        verify(passwordEncoder).encode("strong-password");
        verify(users).save(any(UserAccount.class));
    }

    @Test
    void refusesFreshStartupWithoutBootstrapCredentials() {
        RoleRepository roles = mock(RoleRepository.class);
        PermissionRepository permissions = mock(PermissionRepository.class);
        UserAccountRepository users = mock(UserAccountRepository.class);
        when(permissions.findById(anyString())).thenReturn(Optional.empty());
        when(permissions.save(any(Permission.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(permissions.findAll()).thenReturn(List.of());
        when(permissions.findAllById(any())).thenReturn(List.of());
        when(roles.findById(anyString())).thenReturn(Optional.empty());
        when(roles.save(any(Role.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(users.existsByRoles_Name("SUPER_ADMINISTRATOR")).thenReturn(false);

        assertThatThrownBy(() -> new BootstrapData().seed(roles, permissions, users, mock(PasswordEncoder.class), "", ""))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("No Super Administrator exists");
    }
}
