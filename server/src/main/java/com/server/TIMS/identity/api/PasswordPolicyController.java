package com.server.TIMS.identity.api;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.application.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth/password-policy")
public class PasswordPolicyController {
    private final AuthService authService;
    private final AuditService auditService;

    public PasswordPolicyController(AuthService authService, AuditService auditService) {
        this.authService = authService;
        this.auditService = auditService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('administration:read', 'administration:manage', 'institution:write')")
    public AuthService.PasswordPolicyResponse getPolicy() {
        return authService.getPasswordPolicy();
    }

    @PutMapping
    @PreAuthorize("hasAnyAuthority('administration:manage', 'institution:write')")
    public AuthService.PasswordPolicyResponse updatePolicy(
            Authentication authentication,
            @Valid @RequestBody UpdatePasswordPolicyRequest request) {
        var updated = authService.updatePasswordPolicy(
            request.rotationEnabled(),
            request.privilegedMaxAgeDays(),
            request.warnDaysBeforeExpiry(),
            request.maxFailedAttempts(),
            request.lockoutMinutes()
        );
        auditService.record(null, "PASSWORD_POLICY_UPDATED", "SYSTEM_POLICY", "PASSWORD_POLICY",
            "Updated password policy: rotation=" + updated.rotationEnabled()
                + ", maxAge=" + updated.privilegedMaxAgeDays() + "d, maxFailed=" + updated.maxFailedAttempts());
        return updated;
    }

    public record UpdatePasswordPolicyRequest(
        boolean rotationEnabled,
        @Min(7) @Max(365) int privilegedMaxAgeDays,
        @Min(1) @Max(60) int warnDaysBeforeExpiry,
        @Min(3) @Max(20) int maxFailedAttempts,
        @Min(1) @Max(1440) int lockoutMinutes
    ) {}
}
