package com.server.TIMS.identity.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.api.AuthDtos;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.identity.repository.UserSessionRepository;
import com.server.TIMS.identity.domain.UserSession;
import com.server.TIMS.security.JwtService;
import com.server.TIMS.security.TenantContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class AuthService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthService.class);
    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository users;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final AccountSecurityService accountSecurityService;
    private final UserSessionRepository sessions;
    private final long tokenTtlSeconds;
    private final long sessionTtlSeconds;

    @org.springframework.beans.factory.annotation.Autowired
    public AuthService(AuthenticationManager authenticationManager, UserAccountRepository users, JwtService jwtService,
                       AuditService auditService, AccountSecurityService accountSecurityService,
                       UserSessionRepository sessions,
                       @Value("${app.security.access-token-ttl:PT15M}") java.time.Duration tokenTtl,
                       @Value("${app.security.session-ttl:P30D}") java.time.Duration sessionTtl) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.accountSecurityService = accountSecurityService;
        this.sessions = sessions;
        this.tokenTtlSeconds = tokenTtl.toSeconds();
        this.sessionTtlSeconds = sessionTtl.toSeconds();
    }
    private static final java.util.Set<String> PRIVILEGED_ROLES = java.util.Set.of(
        "SUPER_ADMINISTRATOR", "ICT_ADMINISTRATOR", "ADMIN", "ADMINISTRATOR",
        "REGISTRAR", "FINANCE_OFFICER", "BURSAR", "ADMISSIONS_OFFICER",
        "DEAN", "DEAN_OF_FACULTY", "HEAD_OF_DEPARTMENT", "EXAMINATIONS_OFFICER"
    );

    private volatile boolean rotationEnabled = true;
    private volatile int privilegedMaxAgeDays = 90;
    private volatile int warnDaysBeforeExpiry = 14;
    private volatile int maxFailedAttempts = 5;
    private volatile int lockoutMinutes = 15;

    public PasswordPolicyResponse getPasswordPolicy() {
        return new PasswordPolicyResponse(
            rotationEnabled, privilegedMaxAgeDays, warnDaysBeforeExpiry, maxFailedAttempts, lockoutMinutes);
    }

    public PasswordPolicyResponse updatePasswordPolicy(boolean rotationEnabled, int privilegedMaxAgeDays,
                                                       int warnDaysBeforeExpiry, int maxFailedAttempts,
                                                       int lockoutMinutes) {
        this.rotationEnabled = rotationEnabled;
        this.privilegedMaxAgeDays = Math.max(7, Math.min(365, privilegedMaxAgeDays));
        this.warnDaysBeforeExpiry = Math.max(1, Math.min(60, warnDaysBeforeExpiry));
        this.maxFailedAttempts = Math.max(3, Math.min(20, maxFailedAttempts));
        this.lockoutMinutes = Math.max(1, Math.min(1440, lockoutMinutes));
        return getPasswordPolicy();
    }

    public record PasswordPolicyResponse(
        boolean rotationEnabled,
        int privilegedMaxAgeDays,
        int warnDaysBeforeExpiry,
        int maxFailedAttempts,
        int lockoutMinutes
    ) {}

    @Transactional
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        String identifier = request.identifier().trim();
        java.time.Instant now = java.time.Instant.now();
        UserAccount existing = users.findByEmailIgnoreCase(identifier).orElse(null);
        if (existing != null && existing.isLocked(now)) {
            LOGGER.warn("Staff sign-in rejected: reason=account_locked accountId={} institutionId={}",
                existing.getId(), TenantContext.currentInstitutionId().orElse(null));
            throw new org.springframework.security.authentication.LockedException(
                "Account is temporarily locked due to repeated failed sign-in attempts. Please try again later.");
        }
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(identifier, request.password()));
        } catch (AuthenticationException exception) {
            if (existing != null) {
                existing.recordFailedLogin(now, maxFailedAttempts, java.time.Duration.ofMinutes(lockoutMinutes));
                users.save(existing);
            }
            LOGGER.warn("Staff sign-in rejected: reason=authentication_failed exceptionType={} accountId={} institutionId={}",
                exception.getClass().getSimpleName(), existing == null ? "unknown" : existing.getId(),
                TenantContext.currentInstitutionId().orElse(null));
            auditFailedLoginAttempt(identifier);
            throw exception;
        }
        UserAccount user = accountForIdentifier(identifier);
        user.clearFailedLogins();
        users.save(user);
        try {
            requireSelectedInstitution(user);
        } catch (AuthenticationException exception) {
            auditFailedLoginAttempt(identifier);
            throw exception;
        }
        if (user.isMfaEnabled()) {
            String challengeToken = accountSecurityService.createLoginMfaChallenge(user);
            Set<String> methods = new LinkedHashSet<>();
            if (user.isMfaEmailEnabled()) methods.add("EMAIL");
            if (user.isMfaTotpEnabled()) {
                methods.add("TOTP");
                methods.add("RECOVERY");
            }
            LOGGER.info("Staff sign-in requires MFA: accountId={} institutionId={}",
                user.getId(), user.getInstitutionId());
            auditService.record(user.getId(), "MFA_CHALLENGE", "USER_ACCOUNT", user.getId().toString(), "Password accepted; second factor required");
            return new AuthDtos.LoginResponse(null, null, 0, true, challengeToken, methods);
        }
        return authenticatedResponse(user);
    }

    @Transactional
    public AuthDtos.LoginResponse verifyMfa(AuthDtos.MfaVerifyRequest request) {
        UserAccount user;
        try {
            user = accountSecurityService.completeLoginMfa(request.challengeToken(), request.method(), request.code());
        } catch (AuthenticationException exception) {
            LOGGER.warn("Staff MFA verification rejected: exceptionType={} institutionId={}",
                exception.getClass().getSimpleName(), TenantContext.currentInstitutionId().orElse(null));
            throw exception;
        }
        requireSelectedInstitution(user);
        return authenticatedResponse(user);
    }

    private void requireSelectedInstitution(UserAccount user) {
        java.util.UUID selectedInstitutionId = TenantContext.currentInstitutionId().orElse(null);
        if (selectedInstitutionId == null) {
            LOGGER.warn("Staff sign-in rejected: reason=institution_context_missing accountId={}", user.getId());
            throw new BadCredentialsException("Invalid credentials");
        }
        if (!selectedInstitutionId.equals(user.getInstitutionId())) {
            LOGGER.warn("Staff sign-in rejected: reason=institution_mismatch accountId={} selectedInstitutionId={} accountInstitutionId={}",
                user.getId(), selectedInstitutionId, user.getInstitutionId());
            throw new BadCredentialsException("Invalid credentials");
        }
    }

    private UserAccount accountForIdentifier(String identifier) {
        if (identifier.contains("@")) {
            return users.findByEmailIgnoreCase(identifier)
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        }
        return users.findByStudentNumberIgnoreCaseAndInstitutionId(identifier, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
    }

    private void auditFailedLoginAttempt(String identifier) {
        TenantContext.currentInstitutionId().ifPresent(institutionId -> {
            var account = identifier.contains("@")
                ? users.findByEmailIgnoreCaseAndInstitutionId(identifier, institutionId)
                : users.findByStudentNumberIgnoreCaseAndInstitutionId(identifier, institutionId);
            String accountId = account
                .map(user -> user.getId().toString()).orElse(null);
            auditService.recordForInstitution(institutionId, null, "LOGIN_FAILED", "AUTHENTICATION",
                accountId, "Invalid credentials");
        });
    }

    private AuthDtos.LoginResponse authenticatedResponse(UserAccount user) {
        LOGGER.info("Staff sign-in succeeded: accountId={} institutionId={}",
            user.getId(), user.getInstitutionId());
        auditService.record(user.getId(), "LOGIN", "USER_ACCOUNT", user.getId().toString(), "Successful authentication");
        java.time.Instant issuedAt = java.time.Instant.now();
        var session = new UserSession(user.getId(), issuedAt, issuedAt.plusSeconds(sessionTtlSeconds));
        session.assignInstitutionId(user.getInstitutionId());
        UserSession persistedSession = sessions.save(session);
        return new AuthDtos.LoginResponse(
            jwtService.issue(user.getId(), user.getEmail(), persistedSession.getId()), "Bearer", tokenTtlSeconds);
    }

    @Transactional
    public AuthDtos.LoginResponse refreshSession(java.util.UUID accountId, java.util.UUID sessionId) {
        java.util.UUID institutionId = TenantContext.requireInstitutionId();
        UserAccount user = users.findByIdAndInstitutionId(accountId, institutionId)
            .orElseThrow(() -> new BadCredentialsException("Session is missing or expired"));
        if (!user.isActive()) throw new BadCredentialsException("Session is missing or expired");
        UserSession session = sessions.findByIdAndInstitutionIdAndAccountId(sessionId, institutionId, user.getId())
            .orElseThrow(() -> new BadCredentialsException("Session is missing or expired"));
        java.time.Instant now = java.time.Instant.now();
        if (!session.isActive(now)) throw new BadCredentialsException("Session is missing or expired");
        session.renew(now.plusSeconds(sessionTtlSeconds));
        sessions.save(session);
        return new AuthDtos.LoginResponse(
            jwtService.issue(user.getId(), user.getEmail(), session.getId()), "Bearer", tokenTtlSeconds);
    }

    @Transactional(readOnly = true)
    public AuthDtos.CurrentUser currentUser(String email) {
        UserAccount user = users.findByEmailIgnoreCase(email).orElseThrow();
        var roleNames = user.getRoles().stream()
            .map(role -> role.getName())
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
        boolean isPrivileged = roleNames.stream()
            .anyMatch(name -> PRIVILEGED_ROLES.contains(name.toUpperCase(java.util.Locale.ROOT)));
        Long daysRemaining = null;
        boolean expiringSoon = false;
        boolean expired = false;
        if (rotationEnabled && isPrivileged && user.getPasswordChangedAt() != null) {
            long ageDays = java.time.Duration.between(user.getPasswordChangedAt(), java.time.Instant.now()).toDays();
            daysRemaining = Math.max(0L, privilegedMaxAgeDays - ageDays);
            expiringSoon = daysRemaining <= warnDaysBeforeExpiry;
            expired = daysRemaining == 0L;
        }
        return new AuthDtos.CurrentUser(
            user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
            roleNames,
            user.getInstitutionId(),
            user.isMustChangePassword() || expired,
            expiringSoon,
            daysRemaining
        );
    }

    @Transactional(readOnly = true)
    public AuthDtos.AccountPreferencesResponse accountPreferences(String email) {
        UserAccount user = currentInstitutionUser(email);
        return new AuthDtos.AccountPreferencesResponse(user.getPreferredThemeMode());
    }

    @Transactional
    public AuthDtos.AccountPreferencesResponse updateAccountPreferences(
            String email, AuthDtos.AccountPreferencesRequest request) {
        UserAccount user = currentInstitutionUser(email);
        user.setPreferredThemeMode(request.themeMode());
        auditService.record(user.getId(), "ACCOUNT_PREFERENCES_UPDATED", "USER_ACCOUNT",
            user.getId().toString(), "Updated personal theme preference");
        return new AuthDtos.AccountPreferencesResponse(user.getPreferredThemeMode());
    }

    private UserAccount currentInstitutionUser(String email) {
        return users.findByEmailIgnoreCaseAndInstitutionId(email, TenantContext.requireInstitutionId())
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
    }

    @Transactional(readOnly = true)
    public java.util.List<AuthDtos.UserSessionResponse> mySessions(String email) {
        java.util.UUID institutionId = TenantContext.requireInstitutionId();
        UserAccount user = currentInstitutionUser(email);
        java.time.Instant now = java.time.Instant.now();
        return sessions.findTop50ByInstitutionIdAndAccountIdOrderByIssuedAtDesc(institutionId, user.getId()).stream()
            .map(s -> new AuthDtos.UserSessionResponse(
                s.getId(), s.getIssuedAt(), s.getExpiresAt(), s.getRevokedAt(), s.isActive(now)))
            .toList();
    }

    @Transactional
    public void revokeMySession(String email, java.util.UUID sessionId) {
        java.util.UUID institutionId = TenantContext.requireInstitutionId();
        UserAccount user = currentInstitutionUser(email);
        UserSession session = sessions.findByIdAndInstitutionIdAndAccountId(sessionId, institutionId, user.getId())
            .orElseThrow(() -> new IllegalArgumentException("Session not found"));
        if (session.getRevokedAt() != null) {
            return;
        }
        session.revoke(user.getId(), "Revoked by account owner");
        sessions.save(session);
        auditService.record(user.getId(), "SESSION_REVOKED", "USER_SESSION",
            session.getId().toString(), "User revoked an active session");
    }

    @Transactional
    public void revokeMySessionByAccountId(java.util.UUID accountId, java.util.UUID sessionId) {
        java.util.UUID institutionId = TenantContext.requireInstitutionId();
        UserSession session = sessions.findByIdAndInstitutionIdAndAccountId(sessionId, institutionId, accountId)
            .orElse(null);
        if (session == null || session.getRevokedAt() != null) return;
        session.revoke(accountId, "User logged out");
        sessions.save(session);
        auditService.record(accountId, "SESSION_REVOKED", "USER_SESSION",
            session.getId().toString(), "User logged out");
    }

    @Transactional
    public int revokeAllMySessions(String email) {
        java.util.UUID institutionId = TenantContext.requireInstitutionId();
        UserAccount user = currentInstitutionUser(email);
        java.time.Instant now = java.time.Instant.now();
        var active = sessions.findAllByInstitutionIdAndAccountIdAndRevokedAtIsNullAndExpiresAtAfter(
            institutionId, user.getId(), now);
        for (UserSession session : active) {
            session.revoke(user.getId(), "Revoked all sessions by account owner");
        }
        sessions.saveAll(active);
        auditService.record(user.getId(), "ALL_SESSIONS_REVOKED", "USER_ACCOUNT",
            user.getId().toString(), "Revoked " + active.size() + " active session(s)");
        return active.size();
    }
}
