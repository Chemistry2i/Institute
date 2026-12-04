package com.server.TIMS.enterprise.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class EnterpriseDtos {
    private EnterpriseDtos() {}

    public record GlAccountRequest(
        @NotBlank String accountCode,
        @NotBlank String accountName,
        @NotBlank String accountType,
        String currency,
        BigDecimal balance
    ) {}

    public record GlAccountResponse(UUID id, String accountCode, String accountName, String accountType,
                                    String currency, BigDecimal balance, boolean active, Instant createdAt) {}

    public record FxRateRequest(
        @NotBlank String baseCurrency,
        @NotBlank String quoteCurrency,
        @NotNull @DecimalMin("0.000001") BigDecimal rate,
        @NotNull LocalDate effectiveDate
    ) {}

    public record FxRateResponse(UUID id, String baseCurrency, String quoteCurrency, BigDecimal rate,
                                 LocalDate effectiveDate, boolean active, Instant createdAt) {}

    public record JobPostingRequest(
        @NotBlank String code,
        @NotBlank String title,
        @NotBlank String department,
        @NotBlank String employmentType,
        @NotNull LocalDate closesOn
    ) {}

    public record JobPostingResponse(UUID id, String code, String title, String department,
                                     String employmentType, LocalDate closesOn, String status, Instant createdAt) {}

    public record JobApplicantRequest(
        @NotNull UUID jobPostingId,
        @NotBlank String fullName,
        @NotBlank String email,
        String phone,
        @NotBlank String qualification
    ) {}

    public record JobApplicantResponse(UUID id, UUID jobPostingId, String fullName, String email,
                                       String phone, String qualification, Integer interviewScore,
                                       String status, Instant createdAt) {}

    public record JobApplicantStatusRequest(@NotBlank String status, Integer interviewScore) {}

    public record LmsAssignmentRequest(
        @NotNull UUID courseUnitId,
        @NotNull UUID academicPeriodId,
        @NotBlank String title,
        String description,
        @NotNull @DecimalMin("0.01") BigDecimal maxScore,
        @NotNull LocalDate dueAt
    ) {}

    public record LmsAssignmentResponse(UUID id, UUID courseUnitId, UUID academicPeriodId, String title,
                                        String description, BigDecimal maxScore, LocalDate dueAt,
                                        boolean published, Instant createdAt) {}

    public record LmsSubmissionRequest(
        @NotNull UUID assignmentId,
        @NotNull UUID studentId,
        @NotBlank String submissionText
    ) {}

    public record LmsSubmissionResponse(UUID id, UUID assignmentId, UUID studentId, String submissionText,
                                        BigDecimal score, String feedback, String status, Instant submittedAt) {}

    public record LmsGradeRequest(@NotNull @DecimalMin("0.00") BigDecimal score, String feedback) {}

    public record ConvocationRequest(
        @NotBlank String title,
        @NotNull LocalDate ceremonyDate,
        @NotBlank String venue,
        @NotNull BigDecimal gownFee
    ) {}

    public record ConvocationResponse(UUID id, String title, LocalDate ceremonyDate, String venue,
                                      BigDecimal gownFee, String status, Instant createdAt) {}

    public record AlumniRequest(
        @NotNull UUID studentId,
        @Positive int graduationYear,
        @NotBlank String programmeName,
        String awardClassification,
        String employer,
        String jobTitle,
        String email,
        String phone,
        boolean mentorshipOptIn
    ) {}

    public record AlumniResponse(UUID id, UUID studentId, int graduationYear, String programmeName,
                                 String awardClassification, String employer, String jobTitle,
                                 String email, String phone, boolean mentorshipOptIn, Instant createdAt) {}

    public record ExamScriptRequest(
        @NotNull UUID academicPeriodId,
        @NotNull UUID courseUnitId,
        @NotNull UUID studentId
    ) {}

    public record ExamScriptResponse(UUID id, UUID academicPeriodId, UUID courseUnitId, UUID studentId,
                                     String scriptCode, BigDecimal anonymousMark, String status, Instant createdAt) {}

    public record ExamScriptMarkRequest(@NotNull @DecimalMin("0.00") BigDecimal mark) {}

    public record RegulatoryExportRequest(
        @NotBlank String exportType,
        @NotBlank String academicYear,
        @Positive int recordCount,
        @NotBlank String summary
    ) {}

    public record RegulatoryExportResponse(UUID id, String exportType, String academicYear,
                                           int recordCount, String summary, Instant createdAt) {}
}
