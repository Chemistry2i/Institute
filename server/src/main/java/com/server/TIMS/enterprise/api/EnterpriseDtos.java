package com.server.TIMS.enterprise.api;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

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
                                       java.math.BigDecimal panelScore, String panelNotes,
                                       String panelMembersJson, String shortlistingNotes,
                                       String status, Instant createdAt, UUID convertedStaffAccountId,
                                       Instant convertedAt) {}

    public record HiredCandidateConversionRequest(
        @NotBlank @Size(max = 30) String employeeNumber,
        @NotNull @PastOrPresent LocalDate startDate,
        @NotEmpty @Size(max = 50) java.util.List<String> roleNames,
        UUID primaryAcademicUnitId
    ) {}

    public record HiredCandidateConversionResponse(JobApplicantResponse applicant,
                                                  UUID staffAccountId,
                                                  boolean alreadyConverted) {}

    public record JobApplicantStatusRequest(
        @NotBlank @Pattern(regexp = "APPLIED|SHORTLISTED|INTERVIEW|OFFERED|HIRED|REJECTED|WITHDRAWN") String status,
        @Min(0) @Max(100) Integer interviewScore,
        @DecimalMin("0.00") @DecimalMax("100.00") java.math.BigDecimal panelScore,
        @Size(max=2000) String panelNotes,
        @Size(max=65535) String panelMembersJson,
        @Size(max=2000) String shortlistingNotes
    ) {}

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
        @NotBlank String submissionText
    ) {}

    public record LmsSubmissionResponse(UUID id, UUID assignmentId, UUID studentId, String submissionText,
                                        BigDecimal score, String feedback, String status, Instant submittedAt) {}

    public record LmsGradeRequest(@NotNull @DecimalMin("0.00") BigDecimal score, String feedback) {}

    public record ConvocationRequest(
        @NotBlank String title,
        @NotNull LocalDate ceremonyDate,
        @NotBlank String venue,
        @NotNull @DecimalMin("0.00") BigDecimal gownFee
    ) {}

    public record ConvocationResponse(UUID id, String title, LocalDate ceremonyDate, String venue,
                                      BigDecimal gownFee, String status, Instant createdAt) {}

    public record ConvocationAttendeeRequest(@NotNull UUID candidateId,
        @Min(0) @Max(10) int guestTickets,@Size(max=12) String gownSize,
        @NotBlank @Size(max=24) String seatNumber,@NotBlank @Size(max=80) String awardClassification) {}

    public record ConvocationAttendeeResponse(UUID id,UUID eventId,UUID candidateId,String studentNumber,
        String graduateName,int guestTickets,String gownSize,String gownStatus,String seatNumber,
        String awardClassification,String ticketCode,Instant checkedInAt,Instant createdAt) {}

    public record ConvocationCheckInRequest(@NotBlank @Size(max=36) String ticketCode) {}
    public record ConvocationGownRequest(@NotNull @Pattern(regexp="ISSUED|RETURNED") String status) {}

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

    public record RegulatoryExportTemplateRequest(
        @NotBlank @Size(max = 150) String name,
        @NotBlank @Size(max = 60) String packType,
        @Size(max = 30) String academicYear,
        @Size(max = 4000) String filtersJson
    ) {}

    public record RegulatoryExportTemplateResponse(UUID id, String name, String packType,
                                                   String academicYear, String filtersJson,
                                                   UUID createdBy, Instant createdAt) {}
}
