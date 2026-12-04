package com.server.TIMS.operations.api;

import com.server.TIMS.audit.domain.AuditEvent;
import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.audit.repository.AuditEventRepository;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.domain.UserSession;
import com.server.TIMS.identity.domain.AuthActionPurpose;
import com.server.TIMS.identity.repository.AuthActionTokenRepository;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.identity.repository.UserSessionRepository;
import com.server.TIMS.operations.domain.MfaRecoveryRequest;
import com.server.TIMS.operations.repository.MfaRecoveryRequestRepository;
import com.server.TIMS.security.TenantContext;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
        "APPROVE_PRIVILEGED_ROLE_ASSIGNMENT", "REJECT_PRIVILEGED_ROLE_ASSIGNMENT",
        "MFA_RECOVERY_REQUESTED", "MFA_RECOVERY_APPROVED", "MFA_RECOVERY_REJECTED",
        "CONFIGURATION_BASELINE_REQUESTED", "CONFIGURATION_BASELINE_APPROVED", "CONFIGURATION_BASELINE_REJECTED");

    private final UserAccountRepository users;
    private final UserSessionRepository sessions;
    private final AuthActionTokenRepository authTokens;
    private final MfaRecoveryRequestRepository mfaRecoveryRequests;
    private final AuditEventRepository auditEvents;
    private final AuditService audit;

    public SystemSecurityController(UserAccountRepository users, UserSessionRepository sessions,
        AuthActionTokenRepository authTokens, MfaRecoveryRequestRepository mfaRecoveryRequests,
        AuditEventRepository auditEvents, AuditService audit) {
        this.users = users;
        this.sessions = sessions;
        this.authTokens = authTokens;
        this.mfaRecoveryRequests = mfaRecoveryRequests;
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

    @PostMapping("/accounts/{accountId}/mfa-recovery-requests")
    @PreAuthorize("hasAuthority('administration:manage')")
    @Transactional
    public MfaRecoveryResponse requestMfaRecovery(@PathVariable UUID accountId,
        @Valid @RequestBody MfaRecoveryRequestBody request, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        UserAccount target = users.findByIdAndInstitutionIdForUpdate(accountId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("Account not found"));
        UUID actorId = actorId(authentication, institutionId);
        if (actorId.equals(accountId)) {
            throw new IllegalArgumentException("An administrator cannot request MFA recovery for their own account");
        }
        if (!target.isMfaEnabled()) throw new IllegalArgumentException("The account has no enabled MFA method to recover");
        if (mfaRecoveryRequests.existsByInstitutionIdAndTargetAccountIdAndStatus(
            institutionId, accountId, "PENDING")) {
            throw new IllegalArgumentException("An MFA recovery request is already pending for this account");
        }
        MfaRecoveryRequest recovery = new MfaRecoveryRequest(accountId, actorId, request.reason().trim());
        recovery.assignInstitutionId(institutionId);
        mfaRecoveryRequests.save(recovery);
        audit.record(actorId, "MFA_RECOVERY_REQUESTED", "MFA_RECOVERY", recovery.getId().toString(),
            "Recovery requested for account " + accountId + ". Reason: " + request.reason().trim());
        return toMfaRecoveryResponse(recovery);
    }

    @GetMapping("/mfa-recovery-requests")
    @PreAuthorize("hasAuthority('administration:manage')")
    public List<MfaRecoveryResponse> mfaRecoveryRequests() {
        return mfaRecoveryRequests.findTop100ByInstitutionIdOrderByRequestedAtDesc(
                TenantContext.requireInstitutionId()).stream()
            .map(SystemSecurityController::toMfaRecoveryResponse).toList();
    }

    @PostMapping("/mfa-recovery-requests/{requestId}/decision")
    @PreAuthorize("hasAuthority('administration:manage')")
    @Transactional
    public MfaRecoveryResponse decideMfaRecovery(@PathVariable UUID requestId,
        @Valid @RequestBody MfaRecoveryDecisionRequest request, Authentication authentication) {
        UUID institutionId = TenantContext.requireInstitutionId();
        MfaRecoveryRequest recovery = mfaRecoveryRequests.findByIdAndInstitutionIdForUpdate(requestId, institutionId)
            .orElseThrow(() -> new IllegalArgumentException("MFA recovery request not found"));
        UUID actorId = actorId(authentication, institutionId);
        recovery.decide(request.approved(), actorId, request.reason().trim());
        if (request.approved()) {
            UserAccount target = users.findByIdAndInstitutionIdForUpdate(
                recovery.getTargetAccountId(), institutionId)
                .orElseThrow(() -> new IllegalArgumentException("MFA recovery target account not found"));
            if (!target.isMfaEnabled()) {
                throw new IllegalArgumentException("The target account no longer has MFA enabled");
            }
            target.setMfaEmailEnabled(false);
            target.setMfaTotpEnabled(false);
            authTokens.deleteByUser_IdAndPurposeAndConsumedAtIsNull(target.getId(), AuthActionPurpose.MFA_CHALLENGE);
            authTokens.deleteByUser_IdAndPurposeAndConsumedAtIsNull(target.getId(), AuthActionPurpose.MFA_EMAIL_ENROLLMENT);
            List<UserSession> activeSessions = sessions
                .findAllByInstitutionIdAndAccountIdAndRevokedAtIsNullAndExpiresAtAfter(
                    institutionId, target.getId(), java.time.Instant.now());
            activeSessions.forEach(session -> session.revoke(actorId, "MFA recovery request approved"));
            sessions.saveAll(activeSessions);
        }
        audit.record(actorId, request.approved() ? "MFA_RECOVERY_APPROVED" : "MFA_RECOVERY_REJECTED",
            "MFA_RECOVERY", requestId.toString(),
            "Recovery request for account " + recovery.getTargetAccountId() + " "
                + (request.approved() ? "approved; MFA methods cleared and active sessions revoked." : "rejected.")
                + " Reason: " + request.reason().trim());
        return toMfaRecoveryResponse(recovery);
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

    private static MfaRecoveryResponse toMfaRecoveryResponse(MfaRecoveryRequest request) {
        return new MfaRecoveryResponse(request.getId(), request.getTargetAccountId(), request.getRequestedBy(),
            request.getReason(), request.getStatus(), request.getRequestedAt(), request.getDecidedBy(),
            request.getDecidedAt(), request.getDecisionReason());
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
    public record MfaRecoveryRequestBody(@NotBlank @Size(max = 500) String reason) { }
    public record MfaRecoveryDecisionRequest(@NotNull Boolean approved, @NotBlank @Size(max = 500) String reason) { }
    public record MfaRecoveryResponse(UUID id, UUID targetAccountId, UUID requestedBy, String reason,
        String status, java.time.Instant requestedAt, UUID decidedBy, java.time.Instant decidedAt,
        String decisionReason) { }
}
