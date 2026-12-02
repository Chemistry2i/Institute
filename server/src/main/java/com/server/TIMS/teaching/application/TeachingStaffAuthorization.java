package com.server.TIMS.teaching.application;

import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.StaffProfileRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.security.TenantContext;
import com.server.TIMS.security.TenantUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class TeachingStaffAuthorization {
    private final UserAccountRepository users;
    private final StaffProfileRepository profiles;

    public TeachingStaffAuthorization(UserAccountRepository users, StaffProfileRepository profiles) {
        this.users = users;
        this.profiles = profiles;
    }

    public TenantUserDetails currentUser(UUID institutionId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof TenantUserDetails user)) {
            throw new IllegalStateException("An authenticated tenant user is required");
        }
        if (!user.getInstitutionId().equals(institutionId)
            || !TenantContext.requireInstitutionId().equals(institutionId)) {
            throw new IllegalStateException("Authenticated user does not belong to the current institution");
        }
        return user;
    }

    public void requireActiveStaffRole(UUID accountId, UUID institutionId, String roleName) {
        UserAccount account = users.findByIdAndInstitutionId(accountId, institutionId)
            .filter(UserAccount::isActive)
            .filter(UserAccount::isEmailVerified)
            .orElseThrow(() -> new IllegalArgumentException("Staff account is not active and verified"));
        profiles.findByAccountIdAndInstitutionId(accountId, institutionId)
            .filter(profile -> profile.getEmploymentStatus() == StaffEmploymentStatus.ACTIVE)
            .orElseThrow(() -> new IllegalArgumentException("Staff profile is not active"));
        if (account.getRoles().stream().noneMatch(role -> role.getName().equals(roleName))) {
            throw new IllegalArgumentException("Staff account must have the " + roleName + " role");
        }
    }

    public void requireCurrentStaffRole(UUID institutionId, String roleName) {
        TenantUserDetails user = currentUser(institutionId);
        requireActiveStaffRole(user.getUserId(), institutionId, roleName);
    }
}
