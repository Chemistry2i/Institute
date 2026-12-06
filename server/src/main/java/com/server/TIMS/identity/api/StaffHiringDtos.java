package com.server.TIMS.identity.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class StaffHiringDtos {
    private StaffHiringDtos() {}

    public record VacancyRequest(
        @NotBlank @Size(max = 140) String title,
        @Size(max = 100) String department,
        @NotBlank @Size(max = 30) String employmentType,
        @NotBlank @Size(max = 3000) String description,
        @NotNull LocalDate closesOn
    ) {}

    public record VacancyResponse(
        UUID id, String title, String department, String employmentType,
        String description, LocalDate closesOn, String status, Instant createdAt
    ) {}

    public record ApplicationRequest(
        @NotNull UUID vacancyId,
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        @NotBlank @Email @Size(max = 180) String email,
        @Size(max = 40) String phone,
        @NotBlank @Size(max = 3000) String coverLetter
    ) {}

    public record ReviewRequest(
        @NotBlank String decision,
        @Size(max = 1000) String note
    ) {}

    public record InterviewRequest(@Size(max = 1000) String note) {}

    public record OfferRequest(
        @NotBlank @Size(max = 30) String employeeNumber,
        @NotBlank @Size(max = 100) String jobTitle,
        @Size(max = 100) String department,
        @NotEmpty @Size(max = 50) List<@NotBlank @Size(max = 50) String> roleNames,
        @NotBlank @Size(max = 30) String employmentType,
        @NotBlank @Size(max = 30) String contractType,
        @NotBlank @Size(max = 80) String contractReference,
        @Size(max = 1000) String contractNotes,
        @NotNull LocalDate startsOn,
        LocalDate endsOn,
        LocalDate probationEndsOn
    ) {}

    public record CandidateDecisionRequest(@NotBlank @Size(max = 200) String token) {}

    public record AccessRolesRequest(
        @NotEmpty @Size(max = 50) List<@NotBlank @Size(max = 50) String> roleNames
    ) {}

    public record ApplicationResponse(
        UUID id, UUID vacancyId, String vacancyTitle,
        String firstName, String lastName, String email, String phone, String coverLetter,
        String status, String decisionNote, Instant submittedAt,
        String employeeNumber, String jobTitle, String employmentType,
        List<String> roleNames, String contractType, String contractReference, LocalDate startsOn, LocalDate endsOn,
        Instant offerExpiresAt, Instant acceptedAt, UUID staffAccountId
    ) {}

    public record CandidateDecisionResponse(String status, String message) {}
}
