package com.server.TIMS.operations.api;

import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.domain.UserSession;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.identity.repository.UserSessionRepository;
import com.server.TIMS.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/administration/security")
public class SystemSecurityController {
    private static final List<String> SECURITY_ACTIONS = List.of(
        "LOGIN_FAILED", "LOGIN", "MFA_CHALLENGE", "MFA_TOTP_ENABLE", "MFA_TOTP_DISABLE",
        "MFA_EMAIL_ENABLE", "MFA_EMAIL_DISABLE", "REQUEST_PRIVILEGED_ROLE_ASSIGNMENT",
        "APPROVE_PRIVILEGED_ROLE_ASSIGNMENT", "REJECT_PRIVILEGED_ROLE_ASSIGNMENT");

    private final UserAccountRepository users;
    private final UserSessionRepository sessions;
    private final AuditEventRepository auditEvents;
    private final AuditService audit;

    public SystemSecurityController(UserAccountRepository users, UserSessionRepository sessions,
                                   AuditEventRepository auditEvents, AuditService audit) {
        this.users = users;
        this.sessions = sessions;
        this.auditEvents = auditEvents;
        this.audit = audit;
    }

    @GetMapping("/accounts")
    @PreAuthorize("hasAuthority('user:write') or hasAuthority('administration:manage')")
    public Page<AccountSecurityResponse> accounts(
        @RequestParam(required = false) String query,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        UUID institutionId = TenantContext.requireInstitutionId();
        String normalized = query == null || query.isBlank() ? null : query.trim();
        return users.searchByInstitution(institutionId, normalized,
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "lastName", "firstName")))
            .map(user -> toAccountSecurityResponse(user, institutionId));
    }

    @GetMapping("/accounts/{accountId}/sessions")
    @PreAuthorize("hasAuthority('user:write') or hasAuthority('administration:manage')")
    public List<SessionResponse> sessions(@PathVariable UUID accountId) {
        UUID institutionId = TenantContext.requireInstitutionId();
        requireAccount(accountId, institutionId);
        return sessions.findTop50ByInstitutionIdAndAccountIdOrderByIssuedAtDesc(institutionId, accountId)
            .stream().map(SystemSecurityController::toSessionResponse).toList();
    }

    @PostMapping("/accounts/{accountId}/sessions/{sessionId}/revoke")
    @PreAuthorize("hasAuthority('user:write') or hasAuthority('administration:manage')")
    @Transactional
    public SessionResponse revokeSession(@PathVariable UUID accountId, @PathVariable UUID sessionId,
        @Valid @RequestBody SessionRevokeRequest request, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        requireAccount(accountId, institutionId);
        UserSession session = sessions.findByIdAndInstitutionIdAndAccountId(sessionId, institutionId, accountId)
            .orElseThrow(() -> new IllegalArgumentException("Account session not found"));
        if (!session.isActive(java.time.Instant.now())) {
            throw new IllegalArgumentException("Only an active session can be revoked");
        }
        UUID actorId = actorId(authentication, institutionId);
        session.revoke(actorId, request.reason().trim());
        audit.record(actorId, "REVOKE_USER_SESSION", "USER_SESSION", sessionId.toString(),
            "Revoked session for account " + accountId + ". Reason: " + request.reason().trim());
        return toSessionResponse(session);
    }

    @PostMapping("/accounts/{accountId}/sessions/revoke-all")
    @PreAuthorize("hasAuthority('user:write') or hasAuthority('administration:manage')")
    @Transactional
    public RevokeSessionsResponse revokeAllSessions(@PathVariable UUID accountId,
        @Valid @RequestBody SessionRevokeRequest request, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        requireAccount(accountId, institutionId);
        UUID actorId = actorId(authentication, institutionId);
        List<UserSession> activeSessions = sessions.findAllByInstitutionIdAndAccountIdAndRevokedAtIsNullAndExpiresAtAfter(
            institutionId, accountId, java.time.Instant.now());
        activeSessions.forEach(session -> session.revoke(actorId, request.reason().trim()));
        sessions.saveAll(activeSessions);
        audit.record(actorId, "REVOKE_ALL_USER_SESSIONS", "USER_ACCOUNT", accountId.toString(),
            "Revoked " + activeSessions.size() + " active session(s). Reason: " + request.reason().trim());
        return new RevokeSessionsResponse(activeSessions.size());
    }

    @GetMapping("/events")
    @PreAuthorize("hasAuthority('administration:read') or hasAuthority('audit:read')")
    public Page<SecurityEventResponse> securityEvents(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "25") int size
    ) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100");
        }
        return auditEvents.findAllByInstitutionIdAndActionInOrderByOccurredAtDesc(
                TenantContext.requireInstitutionId(), SECURITY_ACTIONS, PageRequest.of(page, size))
            .map(SystemSecurityController::toSecurityEventResponse);
    }

    private AccountSecurityResponse toAccountSecurityResponse(UserAccount user, UUID institutionId) {
        List<String> roleNames = user.getRoles().stream().map(role -> role.getName()).sorted().toList();
        return new AccountSecurityResponse(user.getId(), user.getFirstName(), user.getLastName(),
            user.getEmail(), user.isActive(), user.isEmailVerified(), user.isMfaEmailEnabled(),
            user.isMfaTotpEnabled(), roleNames,
            sessions.countByInstitutionIdAndAccountIdAndRevokedAtIsNullAndExpiresAtAfter(
                institutionId, user.getId(), java.time.Instant.now()));
    }

    private UserAccount requireAccount(UUID accountId, UUID institutionId) {
        return users.findByIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));
    }

    private UUID actorId(Authentication authentication, UUID institutionId) {
        return users.findByEmailIgnoreCaseAndInstitutionId(authentication.getName(), institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Authenticated account not found"))
            .getId();
    }

    private static SessionResponse toSessionResponse(UserSession session) {
        return new SessionResponse(session.getId(), session.getIssuedAt(), session.getExpiresAt(),
            session.getRevokedAt(), session.getRevokeReason());
    }

    private static SecurityEventResponse toSecurityEventResponse(AuditEvent event) {
        return new SecurityEventResponse(event.getId(), event.getResourceId(), event.getOccurredAt(),
            event.getAction().replace('_', ' '));
    }

    public record AccountSecurityResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        boolean active,
        boolean emailVerified,
        boolean emailMfaEnabled,
        boolean totpMfaEnabled,
        List<String> roleNames,
        long activeSessions
    ) { }

    public record SecurityEventResponse(UUID id, String relatedRecordId, java.time.Instant occurredAt, String summary) { }
    public record SessionResponse(UUID id, java.time.Instant issuedAt, java.time.Instant expiresAt,
                                  java.time.Instant revokedAt, String revokeReason) { }
    public record RevokeSessionsResponse(int revokedCount) { }
    public record SessionRevokeRequest(@NotBlank @Size(max = 500) String reason) { }
}
