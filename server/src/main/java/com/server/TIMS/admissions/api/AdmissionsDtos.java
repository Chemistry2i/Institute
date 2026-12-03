package com.server.TIMS.admissions.api;

import com.server.TIMS.admissions.domain.AdmissionDocumentStatus;
import com.server.TIMS.admissions.domain.AdmissionStage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class AdmissionsDtos {
    private AdmissionsDtos() {}

    public record ResultRequest(@NotBlank @Size(max = 100) String subject,
                                @NotBlank @Size(max = 30) String grade,
                                @NotBlank @Size(max = 80) String examinationBody) {}

    public record ApplicationSubmissionRequest(
        @NotBlank @Size(max = 80) String firstName,
        @Size(max = 80) String middleName,
        @NotBlank @Size(max = 80) String lastName,
        @NotBlank @Email @Size(max = 180) String email,
        @NotBlank @Size(max = 40) String phone,
        @NotNull @Past LocalDate dateOfBirth,
        @NotBlank @Size(max = 30) String gender,
        @NotBlank @Size(max = 80) String nationality,
        @Size(max = 100) String district,
        @NotBlank @Size(max = 180) String location,
        @NotBlank @Size(max = 80) String kinFirstName,
        @Size(max = 80) String kinMiddleName,
        @NotBlank @Size(max = 80) String kinLastName,
        @NotBlank @Size(max = 40) String kinRelationship,
        @NotBlank @Size(max = 40) String kinPhone,
        @Email @Size(max = 180) String kinEmail,
        @NotBlank @Size(max = 180) String previousInstitution,
        @NotBlank @Size(max = 120) String qualification,
        @Positive int completionYear,
        @NotBlank @Size(max = 80) String intake,
        @NotBlank @Size(max = 30) String studyMode,
        @NotEmpty @Size(max = 6) List<@NotNull UUID> programmeChoices,
        @NotEmpty @Size(max = 30) List<@Valid ResultRequest> academicResults
    ) {}

    public record ApplicationCreatedResponse(String reference, String applicantAccessToken) {}
    public record ProgrammeOption(UUID id, String code, String name, String faculty) {}
    public record IntakeOption(UUID id, String name, LocalDate opensOn, LocalDate closesOn) {}
    public record ProgrammeChoiceResponse(UUID id, UUID programmeId, String code, String name, String faculty, int priority) {}
    public record AcademicResultResponse(String subject, String grade, String examinationBody) {}
    public record DocumentResponse(UUID id, String name, AdmissionDocumentStatus status, boolean required,
                                   String fileName, Long fileSize) {}
    public record HistoryResponse(String message, AdmissionStage stage, String actorType, UUID actorUserId, Instant occurredAt) {}
    public record ApplicationResponse(
        UUID id,
        String reference,
        String firstName,
        String middleName,
        String lastName,
        String email,
        String phone,
        LocalDate dateOfBirth,
        String gender,
        String nationality,
        String district,
        String location,
        String kinFirstName,
        String kinMiddleName,
        String kinLastName,
        String kinRelationship,
        String kinPhone,
        String kinEmail,
        String previousInstitution,
        String qualification,
        int completionYear,
        String intake,
        String studyMode,
        AdmissionStage stage,
        boolean identityVerified,
        boolean feesCleared,
        UUID studentId,
        UUID offeredProgrammeChoiceId,
        LocalDate offerExpiresOn,
        Instant createdAt,
        Instant updatedAt,
        List<ProgrammeChoiceResponse> programmeChoices,
        List<AcademicResultResponse> academicResults,
        List<DocumentResponse> documents,
        List<HistoryResponse> history
    ) {}

    public record ReviewRequest(@NotNull AdmissionStage stage, @Size(max = 500) String note) {}
    public record OfferRequest(@NotNull AdmissionStage stage, UUID programmeChoiceId, LocalDate expiresOn, @Size(max = 500) String note) {}
    public record NoteRequest(@NotBlank @Size(max = 500) String note) {}
    public record OfferResponseRequest(@NotBlank String reference, boolean accepted) {}
    public record DocumentStatusRequest(@NotNull AdmissionDocumentStatus status, @Size(max = 500) String note) {}
    public record ClearanceRequest(boolean identityVerified, boolean feesCleared, @Size(max = 500) String note) {}
    public record IntakeCapacityRequest(@NotNull UUID programmeId, @Positive int seatCapacity) {}
    public record IntakeRequest(@NotBlank @Size(max = 80) String name, @NotNull LocalDate opensOn,
                                @NotNull LocalDate closesOn, boolean active,
                                @NotEmpty @Size(max = 100) List<@Valid IntakeCapacityRequest> programmeCapacities) {}
    public record IntakeCapacityResponse(UUID programmeId, String programmeCode, String programmeName,
                                         int seatCapacity, long applications) {}
    public record IntakeResponse(UUID id, String name, LocalDate opensOn, LocalDate closesOn, boolean active,
                                 List<IntakeCapacityResponse> programmeCapacities) {}
    public record StageCount(AdmissionStage stage, long count) {}
    public record IntakeCount(String intake, long count) {}
    public record SummaryResponse(long totalApplications, List<StageCount> stages, List<IntakeCount> intakes,
                                  long documentsAwaitingVerification, long requiredDocumentsMissing,
                                  long offersAwaitingResponse, long clearancesOutstanding,
                                  long applicationsAwaitingMatriculation) {}
}
