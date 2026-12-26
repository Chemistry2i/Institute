package com.server.TIMS.identity.api;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(@NotBlank @Size(max = 180) @JsonAlias("email") String identifier,
                               @NotBlank String password) {}
    public record LoginResponse(String accessToken, String tokenType, long expiresInSeconds,
                                boolean mfaRequired, String challengeToken, Set<String> availableMethods) {
        public LoginResponse(String accessToken, String tokenType, long expiresInSeconds) {
            this(accessToken, tokenType, expiresInSeconds, false, null, Set.of());
        }
    }
    public record CsrfTokenResponse(String token) {}
    public record CurrentUser(UUID id, String email, String firstName, String lastName, Set<String> roles,
                              UUID institutionId, boolean mustChangePassword, boolean passwordExpiringSoon,
                              Long passwordDaysRemaining) {
        public CurrentUser(UUID id, String email, String firstName, String lastName, Set<String> roles, UUID institutionId) {
            this(id, email, firstName, lastName, roles, institutionId, false, false, null);
        }
    }
    public record BootstrapResponse(CurrentUser user, AccountPreferencesResponse preferences) {}
    public record AccountPreferencesRequest(@Pattern(regexp = "(?i)light|dark") String themeMode) {}
    public record AccountPreferencesResponse(String themeMode) {}
    public record InviteRequest(@NotBlank @Email @Size(max = 180) String email,
                                @NotBlank @Size(max = 80) String firstName,
                                @NotBlank @Size(max = 80) String lastName,
                                @NotBlank @Size(max = 50) String roleName,
                                @Size(max = 100) String sensitiveRoleConfirmation) {}
    public record ActivationRequest(@NotBlank String token, @NotBlank @Size(min = 12, max = 128) String password) {}
    public record PasswordResetRequest(@NotBlank String token, @NotBlank @Size(min = 12, max = 128) String password) {}
    public record ForgotPasswordRequest(@NotBlank @Email @Size(max = 180) String email) {}
    public record ForgotPasswordResponse(String message) {}
    public record MfaEmailRequest(@NotBlank String challengeToken) {}
    public record MfaVerifyRequest(@NotBlank String challengeToken, @NotBlank String method,
                                   @NotBlank @Pattern(regexp = "(\\d{6}|[A-Za-z0-9-]{8,32})") String code) {}
    public record MfaCodeRequest(@NotBlank @Pattern(regexp = "\\d{6}") String code) {}
    public record MfaEmailSetupRequest(@NotBlank String challengeToken,
                                       @NotBlank @Pattern(regexp = "\\d{6}") String code) {}
    public record MfaEmailSetupResponse(String challengeToken) {}
    public record MfaStatusResponse(boolean emailVerified, boolean emailMfaEnabled, boolean totpMfaEnabled) {}
    public record TotpSetupResponse(String secret, String otpauthUri) {}
    public record RecoveryCodesResponse(java.util.List<String> codes) {}
    public record ChangePasswordRequest(@NotBlank String currentPassword,
                                        @NotBlank @Size(min = 12, max = 128) String newPassword) {}
    public record ChangePasswordResponse(String message) {}
    public record UserSessionResponse(UUID id, java.time.Instant issuedAt, java.time.Instant expiresAt,
                                      java.time.Instant revokedAt, boolean active) {}
    public record RevokeSessionsResponse(int revokedCount, String message) {}
    public record InviteResponse(String message) {}
}
