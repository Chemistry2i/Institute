package com.server.TIMS.identity.api;

import com.server.TIMS.identity.application.AuthService;
import com.server.TIMS.identity.application.AccountSecurityService;
import com.server.TIMS.security.JwtService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private static final String ACCESS_COOKIE = "TIMS_ACCESS_TOKEN";
    private final AuthService authService;
    private final AccountSecurityService accountSecurityService;
    private final JwtService jwtService;
    private final boolean cookieSecure;
    private final long sessionTtlSeconds;

    public AuthController(AuthService authService, AccountSecurityService accountSecurityService,
                          JwtService jwtService,
                          @Value("${app.security.cookie-secure:true}") boolean cookieSecure,
                          @Value("${app.security.session-ttl:P30D}") Duration sessionTtl) {
        this.authService = authService;
        this.accountSecurityService = accountSecurityService;
        this.jwtService = jwtService;
        this.cookieSecure = cookieSecure;
        this.sessionTtlSeconds = sessionTtl.toSeconds();
    }

    @PostMapping("/login")
    public AuthDtos.LoginResponse login(@Valid @RequestBody AuthDtos.LoginRequest request,
                                        @RequestParam(defaultValue = "true") boolean remember,
                                        HttpServletResponse response) {
        AuthDtos.LoginResponse result = authService.login(request);
        if (result.accessToken() == null) return result;
        setAccessCookie(response, result.accessToken(), remember);
        return withoutAccessToken(result);
    }

    @PostMapping("/login/email-code")
    public AuthDtos.InviteResponse sendLoginEmailCode(@Valid @RequestBody AuthDtos.MfaEmailRequest request) {
        accountSecurityService.sendLoginEmailCode(request.challengeToken());
        return new AuthDtos.InviteResponse("A verification code has been sent to your email.");
    }

    @PostMapping("/login/verify-mfa")
    public AuthDtos.LoginResponse verifyMfa(@Valid @RequestBody AuthDtos.MfaVerifyRequest request,
                                            @RequestParam(defaultValue = "true") boolean remember,
                                            HttpServletResponse response) {
        AuthDtos.LoginResponse result = authService.verifyMfa(request);
        if (result.accessToken() == null) return result;
        setAccessCookie(response, result.accessToken(), remember);
        return withoutAccessToken(result);
    }

    @GetMapping("/csrf")
    public AuthDtos.CsrfTokenResponse csrfToken(CsrfToken csrfToken) {
        return new AuthDtos.CsrfTokenResponse(csrfToken.getToken());
    }

    @PostMapping("/refresh")
    public AuthDtos.LoginResponse refresh(HttpServletRequest request, HttpServletResponse response,
                                          @RequestParam(defaultValue = "true") boolean remember) {
        String token = accessCookieValue(request);
        if (token == null) throw new BadCredentialsException("Session is missing or expired");
        AuthDtos.LoginResponse result;
        try {
            var claims = jwtService.claimsForRefresh(token);
            String subject = claims.getSubject();
            if (subject == null || subject.isBlank()) {
                throw new IllegalArgumentException("Refresh token has no account identifier");
            }
            UUID accountId = UUID.fromString(subject);
            UUID sessionId = claims.getId() == null ? null : UUID.fromString(claims.getId());
            if (sessionId == null) throw new IllegalArgumentException("Refresh token has no session identifier");
            result = authService.refreshSession(accountId, sessionId);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new BadCredentialsException("Session is missing or expired", exception);
        }
        setAccessCookie(response, result.accessToken(), remember);
        return withoutAccessToken(result);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        clearAccessCookie(response);
        String token = accessCookieValue(request);
        if (token == null) return ResponseEntity.noContent().build();
        UUID accountId;
        UUID sessionId;
        try {
            var claims = jwtService.claimsForRefresh(token);
            String subject = claims.getSubject();
            if (subject == null || subject.isBlank() || claims.getId() == null) {
                return ResponseEntity.noContent().build();
            }
            accountId = UUID.fromString(subject);
            sessionId = UUID.fromString(claims.getId());
        } catch (JwtException | IllegalArgumentException exception) {
            return ResponseEntity.noContent().build();
        }
        authService.revokeMySessionByAccountId(accountId, sessionId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot-password")
    public AuthDtos.ForgotPasswordResponse forgotPassword(@Valid @RequestBody AuthDtos.ForgotPasswordRequest request) {
        return new AuthDtos.ForgotPasswordResponse(accountSecurityService.requestPasswordReset(request.email()));
    }

    @PostMapping("/reset-password")
    public AuthDtos.InviteResponse resetPassword(@Valid @RequestBody AuthDtos.PasswordResetRequest request) {
        accountSecurityService.resetPassword(request);
        return new AuthDtos.InviteResponse("Your password has been reset. You can now sign in.");
    }

    @PostMapping("/activate")
    public AuthDtos.InviteResponse activate(@Valid @RequestBody AuthDtos.ActivationRequest request) {
        accountSecurityService.activateAccount(request);
        return new AuthDtos.InviteResponse("Your account is active. You can now sign in.");
    }

    @PostMapping("/invitations")
    @PreAuthorize("hasRole('SUPER_ADMINISTRATOR')")
    public AuthDtos.InviteResponse invite(@Valid @RequestBody AuthDtos.InviteRequest request, Authentication authentication) {
        accountSecurityService.invite(request, authentication.getName());
        return new AuthDtos.InviteResponse("Invitation email sent.");
    }

    @GetMapping("/mfa")
    public AuthDtos.MfaStatusResponse mfaStatus(Authentication authentication) {
        return accountSecurityService.mfaStatus(authentication.getName());
    }

    @PostMapping("/mfa/email/setup")
    public AuthDtos.MfaEmailSetupResponse beginEmailMfaSetup(Authentication authentication) {
        return new AuthDtos.MfaEmailSetupResponse(accountSecurityService.beginEmailMfaSetup(authentication.getName()));
    }

    @PostMapping("/mfa/email/verify")
    public AuthDtos.InviteResponse confirmEmailMfaSetup(@Valid @RequestBody AuthDtos.MfaEmailSetupRequest request) {
        accountSecurityService.confirmEmailMfaSetup(request.challengeToken(), request.code());
        return new AuthDtos.InviteResponse("Email verification is enabled for sign-in.");
    }

    @DeleteMapping("/mfa/email")
    public AuthDtos.InviteResponse disableEmailMfa(Authentication authentication) {
        accountSecurityService.disableEmailMfa(authentication.getName());
        return new AuthDtos.InviteResponse("Email verification has been disabled.");
    }

    @PostMapping("/mfa/totp/setup")
    public AuthDtos.TotpSetupResponse beginTotpSetup(Authentication authentication) {
        return accountSecurityService.beginTotpSetup(authentication.getName());
    }

    @PostMapping("/mfa/totp/verify")
    public AuthDtos.InviteResponse confirmTotpSetup(Authentication authentication,
                                                     @Valid @RequestBody AuthDtos.MfaCodeRequest request) {
        accountSecurityService.confirmTotpSetup(authentication.getName(), request.code());
        return new AuthDtos.InviteResponse("Authenticator-app verification is enabled for sign-in.");
    }

    @DeleteMapping("/mfa/totp")
    public AuthDtos.InviteResponse disableTotp(Authentication authentication) {
        accountSecurityService.disableTotp(authentication.getName());
        return new AuthDtos.InviteResponse("Authenticator-app verification has been disabled.");
    }

    @PostMapping("/mfa/totp/recovery-codes")
    public AuthDtos.RecoveryCodesResponse regenerateRecoveryCodes(Authentication authentication) {
        return new AuthDtos.RecoveryCodesResponse(
            accountSecurityService.regenerateRecoveryCodes(authentication.getName()));
    }

    @GetMapping("/me")
    public AuthDtos.CurrentUser currentUser(Authentication authentication) {
        return authService.currentUser(authentication.getName());
    }

    @GetMapping("/me/bootstrap")
    public AuthDtos.BootstrapResponse bootstrap(Authentication authentication) {
        String email = authentication.getName();
        return new AuthDtos.BootstrapResponse(
            authService.currentUser(email),
            authService.accountPreferences(email));
    }

    @GetMapping("/me/preferences")
    public AuthDtos.AccountPreferencesResponse accountPreferences(Authentication authentication) {
        return authService.accountPreferences(authentication.getName());
    }

    @PutMapping("/me/preferences")
    public AuthDtos.AccountPreferencesResponse updateAccountPreferences(
            Authentication authentication,
            @Valid @RequestBody AuthDtos.AccountPreferencesRequest request) {
        return authService.updateAccountPreferences(authentication.getName(), request);
    }

    @PostMapping("/me/change-password")
    public AuthDtos.ChangePasswordResponse changePassword(
            Authentication authentication,
            @Valid @RequestBody AuthDtos.ChangePasswordRequest request) {
        accountSecurityService.changePassword(authentication.getName(), request);
        return new AuthDtos.ChangePasswordResponse("Your password has been updated successfully.");
    }

    @GetMapping("/me/sessions")
    public java.util.List<AuthDtos.UserSessionResponse> mySessions(Authentication authentication) {
        return authService.mySessions(authentication.getName());
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/me/sessions/{sessionId}")
    public ResponseEntity<Void> revokeMySession(
            Authentication authentication,
            @org.springframework.web.bind.annotation.PathVariable java.util.UUID sessionId) {
        authService.revokeMySession(authentication.getName(), sessionId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/me/sessions/revoke-all")
    public AuthDtos.RevokeSessionsResponse revokeAllMySessions(Authentication authentication) {
        int count = authService.revokeAllMySessions(authentication.getName());
        return new AuthDtos.RevokeSessionsResponse(count, "Revoked " + count + " active session(s).");
    }

    private void setAccessCookie(HttpServletResponse response, String token, boolean remember) {
        ResponseCookie.ResponseCookieBuilder cookie = ResponseCookie.from(ACCESS_COOKIE, token)
            .httpOnly(true)
            .secure(cookieSecure)
            .sameSite("Lax")
            .path("/");
        if (remember) cookie.maxAge(Duration.ofSeconds(sessionTtlSeconds));
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.build().toString());
    }

    private void clearAccessCookie(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(ACCESS_COOKIE, "")
            .httpOnly(true)
            .secure(cookieSecure)
            .sameSite("Lax")
            .path("/")
            .maxAge(Duration.ZERO)
            .build()
            .toString());
    }

    private String accessCookieValue(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if (ACCESS_COOKIE.equals(cookie.getName())) return cookie.getValue();
        }
        return null;
    }

    private AuthDtos.LoginResponse withoutAccessToken(AuthDtos.LoginResponse response) {
        return new AuthDtos.LoginResponse(null, response.tokenType(), response.expiresInSeconds(),
            response.mfaRequired(), response.challengeToken(), response.availableMethods());
    }
}
