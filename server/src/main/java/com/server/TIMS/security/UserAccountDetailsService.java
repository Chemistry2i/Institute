package com.server.TIMS.security;

import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.PermissionRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class UserAccountDetailsService implements UserDetailsService {
    private static final String SUPER_ADMINISTRATOR = "SUPER_ADMINISTRATOR";
    private final UserAccountRepository users;
    private final PermissionRepository permissions;

    public UserAccountDetailsService(UserAccountRepository users, PermissionRepository permissions) {
        this.users = users;
        this.permissions = permissions;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String identifier = username == null ? "" : username.trim();
        UserAccount account = identifier.contains("@")
            ? users.findByEmailIgnoreCase(identifier).orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"))
            : users.findByStudentNumberIgnoreCaseAndInstitutionId(
                identifier, TenantContext.requireInstitutionId()).orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
        Set<GrantedAuthority> authorities = new LinkedHashSet<>();
        boolean superAdministrator = account.getRoles().stream()
            .anyMatch(role -> SUPER_ADMINISTRATOR.equals(role.getName()));
        account.getRoles().forEach(role -> {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName()));
            role.getPermissions().stream()
                .map(permission -> new SimpleGrantedAuthority(permission.getCode()))
                .forEach(authorities::add);
        });
        if (superAdministrator) {
            permissions.findAll().stream()
                .map(permission -> new SimpleGrantedAuthority(permission.getCode()))
                .forEach(authorities::add);
        }
        return TenantUserDetails.from(account, authorities);
    }

    public UserDetails loadById(UUID userId) throws UsernameNotFoundException {
        UserAccount account = users.findById(userId)
            .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
        return loadUserByUsername(account.getEmail());
    }
}
