package com.server.TIMS.scholarship.api;

import com.server.TIMS.scholarship.domain.ScholarshipApplicationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class ScholarshipDtos {
    private ScholarshipDtos() {}

    public record ProgramRequest(@NotBlank @Size(max = 40) String code,
                                 @NotBlank @Size(max = 180) String name,
                                 @NotBlank @Size(max = 180) String sponsorName,
                                 @NotBlank @Pattern(regexp = "[A-Za-z]{3}") String currency,
                                 @NotNull @DecimalMin(value = "0.01") BigDecimal committedAmount,
                                 @NotNull @DecimalMin(value = "0.01") BigDecimal maximumAwardAmount,
                                 @NotBlank @Size(max = 2000) String eligibilityCriteria,
                                 @NotNull LocalDate opensOn, @NotNull LocalDate closesOn) {}

    public record ActiveRequest(@NotNull Boolean active) {}

    public record ApplicationRequest(@NotNull UUID programId, @NotNull UUID studentId,
                                     @NotNull UUID academicPeriodId,
                                     @NotNull @DecimalMin(value = "0.01") BigDecimal requestedAmount,
                                     @NotBlank @Size(max = 2000) String personalStatement,
                                     UUID renewalOfApplicationId) {}

    public record ReviewDecisionRequest(@NotNull ScholarshipApplicationStatus status,
                                        @DecimalMin(value = "0.01") BigDecimal approvedAmount,
                                        @Size(max = 1000) String decisionNote) {}

    public record ProgramResponse(UUID id, String code, String name, String sponsorName, String currency,
                                  BigDecimal committedAmount, BigDecimal allocatedAmount,
                                  BigDecimal availableAmount, BigDecimal maximumAwardAmount,
                                  String eligibilityCriteria, LocalDate opensOn, LocalDate closesOn,
                                  boolean active, UUID createdBy, Instant createdAt) {}

    public record ApplicationResponse(UUID id, String reference, UUID programId, String programCode,
                                      String programName, String sponsorName, String currency, UUID studentId,
                                      String studentNumber, String studentName, UUID academicPeriodId,
                                      String academicYear, String semester, BigDecimal requestedAmount,
                                      String personalStatement, UUID renewalOfApplicationId,
                                      ScholarshipApplicationStatus status, BigDecimal approvedAmount,
                                      String decisionNote, Instant createdAt, Instant reviewedAt,
                                      Instant decidedAt) {}
}
