package com.server.TIMS.security;

import com.server.TIMS.identity.domain.UserAccount;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;
import java.util.Collection;
import java.util.UUID;

public final class TenantUserDetails implements UserDetails {
    private final UUID userId;
    private final UUID institutionId;
    private final String username;
    private final String password;
    private final boolean enabled;
    private final Collection<? extends GrantedAuthority> authorities;

    public TenantUserDetails(UUID userId, UUID institutionId, String username, String password,
                             boolean enabled, Collection<? extends GrantedAuthority> authorities) {
        this.userId = userId;
        this.institutionId = institutionId;
        this.username = username;
        this.password = password;
        this.enabled = enabled;
        this.authorities = List.copyOf(authorities);
    }

    public static TenantUserDetails from(UserAccount account, Collection<? extends GrantedAuthority> authorities) {
        return new TenantUserDetails(account.getId(), account.getInstitutionId(), account.getEmail(),
            account.getPasswordHash(), account.isActive(), authorities);
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getInstitutionId() {
        return institutionId;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
