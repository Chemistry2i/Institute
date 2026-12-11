package com.server.TIMS.admissions.applicant.api;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.server.TIMS.admissions.applicant.domain.ApplicantAccountChallengePurpose;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class ApplicantAccountDtos {
    private ApplicantAccountDtos() {}

    public record RegisterRequest(
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Size(max = 40) String phone,
        @NotBlank @Size(min = 12, max = 128) String password
    ) {}

    public record LoginRequest(
        @NotBlank @Size(max = 180) @JsonAlias("email") String identifier,
        @NotBlank @Size(max = 128) String password
    ) {}

    public record VerifyRequest(
        @NotBlank @Email @Size(max = 180) String email,
        ApplicantAccountChallengePurpose purpose,
        @NotBlank @Size(min = 6, max = 6) String code
    ) {}

    public record ResendRequest(
        @NotBlank @Email @Size(max = 180) String email,
        ApplicantAccountChallengePurpose purpose
    ) {}

    public record PasswordResetRequest(
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Size(min = 6, max = 6) String code,
        @NotBlank @Size(min = 12, max = 128) String newPassword
    ) {}

    public record PasswordResetStartRequest(@NotBlank @Email @Size(max = 180) String email) {}

    public record ApplicantAccountResponse(
        UUID id,
        String firstName,
        String lastName,
        String email,
        String phone,
        boolean emailVerified,
        boolean phoneVerified
    ) {}

    public record AccountSessionResponse(String sessionToken, Instant expiresAt,
                                         ApplicantAccountResponse account) {}

    public record VerificationResponse(boolean emailVerified, boolean phoneVerified, String message) {}
    public record ApplicationCreatedResponse(String reference) {}
    public record ClaimApplicationRequest(
        @NotBlank @Size(max = 30) String reference,
        @NotBlank @Size(max = 200) String legacyAccessToken
    ) {}
}
