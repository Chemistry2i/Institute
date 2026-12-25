package com.server.TIMS.identity.application;

import com.server.TIMS.audit.application.AuditService;
import com.server.TIMS.identity.api.AuthDtos;
import com.server.TIMS.identity.domain.UserAccount;
import com.server.TIMS.identity.repository.UserAccountRepository;
import com.server.TIMS.identity.repository.UserSessionRepository;
import com.server.TIMS.identity.domain.UserSession;
import com.server.TIMS.security.JwtService;
import com.server.TIMS.security.TenantContext;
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
    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository users;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final AccountSecurityService accountSecurityService;
    private final UserSessionRepository sessions;
    private final long tokenTtlSeconds;

    @org.springframework.beans.factory.annotation.Autowired
    public AuthService(AuthenticationManager authenticationManager, UserAccountRepository users, JwtService jwtService,
                       AuditService auditService, AccountSecurityService accountSecurityService,
                       UserSessionRepository sessions,
                       @Value("${app.security.access-token-ttl:PT15M}") java.time.Duration tokenTtl) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.accountSecurityService = accountSecurityService;
        this.sessions = sessions;
        this.tokenTtlSeconds = tokenTtl.toSeconds();
    }
    @Transactional
    public AuthDtos.LoginResponse login(AuthDtos.LoginRequest request) {
        String identifier = request.identifier().trim();
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(identifier, request.password()));
        } catch (AuthenticationException exception) {
            auditFailedLoginAttempt(identifier);
            throw exception;
        }
        UserAccount user = accountForIdentifier(identifier);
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
            auditService.record(user.getId(), "MFA_CHALLENGE", "USER_ACCOUNT", user.getId().toString(), "Password accepted; second factor required");
            return new AuthDtos.LoginResponse(null, null, 0, true, challengeToken, methods);
        }
        return authenticatedResponse(user);
    }

    @Transactional
    public AuthDtos.LoginResponse verifyMfa(AuthDtos.MfaVerifyRequest request) {
        UserAccount user = accountSecurityService.completeLoginMfa(request.challengeToken(), request.method(), request.code());
        requireSelectedInstitution(user);
        return authenticatedResponse(user);
    }

    private void requireSelectedInstitution(UserAccount user) {
        if (!TenantContext.requireInstitutionId().equals(user.getInstitutionId())) {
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
        auditService.record(user.getId(), "LOGIN", "USER_ACCOUNT", user.getId().toString(), "Successful authentication");
        java.time.Instant issuedAt = java.time.Instant.now();
        var session = new UserSession(user.getId(), issuedAt, issuedAt.plusSeconds(tokenTtlSeconds));
        session.assignInstitutionId(user.getInstitutionId());
        UserSession persistedSession = sessions.save(session);
        return new AuthDtos.LoginResponse(
            jwtService.issue(user.getId(), user.getEmail(), persistedSession.getId()), "Bearer", tokenTtlSeconds);
    }

    @Transactional(readOnly = true)
    public AuthDtos.CurrentUser currentUser(String email) {
        UserAccount user = users.findByEmailIgnoreCase(email).orElseThrow();
        return new AuthDtos.CurrentUser(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
            user.getRoles().stream().map(role -> role.getName()).collect(java.util.stream.Collectors.toUnmodifiableSet()), user.getInstitutionId());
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
