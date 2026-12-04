package com.server.TIMS.reports.application;

import com.server.TIMS.reports.api.ReportDtos;
import com.server.TIMS.identity.domain.UserAccount;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class ReportAccessPolicy {
    public boolean canRead(ReportDtos.ReportType type) {
        Set<String> authorities = SecurityContextHolder.getContext().getAuthentication()
            .getAuthorities().stream().map(authority -> authority.getAuthority())
            .collect(java.util.stream.Collectors.toSet());
        return authorities.contains(requiredAuthority(type));
    }

    public boolean canRead(UserAccount account, ReportDtos.ReportType type) {
        return account.isActive() && account.getRoles().stream()
            .flatMap(role -> role.getPermissions().stream())
            .anyMatch(permission -> requiredAuthority(type).equals(permission.getCode()));
    }

    private String requiredAuthority(ReportDtos.ReportType type) {
        return switch (type) {
            case FINANCE -> "finance:read";
            case ACADEMIC_OUTCOMES -> "examinations:read";
            case REGISTRATION -> "registration:read";
            case ATTENDANCE -> "attendance:read";
            case ADMISSIONS -> "admissions:read";
            case STAFF_WORKLOAD -> "staff:read";
            case LIBRARY_CLEARANCE -> "library:read";
        };
    }

    public void assertCanRead(ReportDtos.ReportType type) {
        if (!canRead(type)) {
            throw new AccessDeniedException("Your role cannot access this report");
        }
    }
}
