package com.server.TIMS.identity.api;

import com.server.TIMS.identity.application.AuthService;
import com.server.TIMS.identity.application.AccountSecurityService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService authService;
    private final AccountSecurityService accountSecurityService;

    public AuthController(AuthService authService, AccountSecurityService accountSecurityService) {
        this.authService = authService;
        this.accountSecurityService = accountSecurityService;
    }

    @PostMapping("/login")
    public AuthDtos.LoginResponse login(@Valid @RequestBody AuthDtos.LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/login/email-code")
    public AuthDtos.InviteResponse sendLoginEmailCode(@Valid @RequestBody AuthDtos.MfaEmailRequest request) {
        accountSecurityService.sendLoginEmailCode(request.challengeToken());
        return new AuthDtos.InviteResponse("A verification code has been sent to your email.");
    }

    @PostMapping("/login/verify-mfa")
    public AuthDtos.LoginResponse verifyMfa(@Valid @RequestBody AuthDtos.MfaVerifyRequest request) {
        return authService.verifyMfa(request);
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
}
