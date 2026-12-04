package com.server.TIMS.graduation.api;

import com.server.TIMS.graduation.domain.AlumniEngagementType;
import com.server.TIMS.graduation.domain.GraduationCeremonyStatus;
import com.server.TIMS.graduation.domain.GraduationClearanceStatus;
import com.server.TIMS.student.domain.StudentLifecycleStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class GraduationDtos {
    private GraduationDtos() {}

    public record CandidateCreateRequest(@NotNull UUID studentId, @Min(1900) @Max(2100) int cohortYear) {}

    public record AcademicClearanceRequest(@NotNull GraduationClearanceStatus status,
                                           @Size(max = 1200) String note) {}

    public record DepartmentClearanceRequest(@NotBlank @Size(max = 40) String departmentCode,
                                             @NotNull GraduationClearanceStatus status,
                                             @Size(max = 1200) String note) {}

    public record DepartmentClearanceResponse(String departmentCode, GraduationClearanceStatus status,
                                               String note, UUID reviewedBy, Instant reviewedAt) {}

    public record CandidateCeremonyRequest(UUID ceremonyId, @Size(max = 24) String seatNumber) {}

    public record CeremonyRequest(@NotBlank @Size(max = 180) String name,
                                  @NotNull LocalDate ceremonyDate,
                                  @NotBlank @Size(max = 180) String venue,
                                  @Size(max = 1200) String notes) {}

    public record CeremonyUpdateRequest(@NotBlank @Size(max = 180) String name,
                                        @NotNull LocalDate ceremonyDate,
                                        @NotBlank @Size(max = 180) String venue,
                                        @Size(max = 1200) String notes,
                                        @NotNull GraduationCeremonyStatus status) {}

    public record AlumniCreateRequest(@NotNull UUID studentId,
                                      @NotNull LocalDate graduatedOn,
                                      @NotBlank @Email @Size(max = 180) String preferredEmail,
                                      @Size(max = 40) String preferredPhone) {}

    public record AlumniUpdateRequest(@NotBlank @Email @Size(max = 180) String preferredEmail,
                                      @Size(max = 40) String preferredPhone,
                                      boolean contactConsent,
                                      @Size(max = 180) String currentEmployer,
                                      @Size(max = 140) String occupation,
                                      @Size(max = 120) String city,
                                      @Size(max = 500) String linkedinUrl,
                                      @Size(max = 3000) String engagementNotes) {}

    public record EngagementRequest(@NotNull AlumniEngagementType type,
                                    @NotBlank @Size(max = 180) String title,
                                    @NotBlank @Size(max = 2000) String description,
                                    @NotNull LocalDate occurredOn) {}

    public record OverviewResponse(long candidates, long readyToGraduate, long financeBlocked,
                                   long libraryBlocked, long upcomingCeremonies, long alumni) {}

    public record CurrencyBalance(String currency, BigDecimal balance) {}

    public record CandidateResponse(UUID id, String candidateReference, UUID studentId,
                                   String studentNumber, String studentName, String email,
                                   UUID programmeId, String programmeName, String studentStatus,
                                   int cohortYear, GraduationClearanceStatus academicClearance,
                                   String academicClearanceNote, UUID ceremonyId, String ceremonyName,
                                   LocalDate ceremonyDate, GraduationCeremonyStatus ceremonyStatus,
                                   String seatNumber, boolean financeCleared,
                                   List<CurrencyBalance> financeBalances, int outstandingLibraryLoans,
                                   boolean libraryCleared, boolean readyToGraduate,
                                   StudentLifecycleStatus graduationRequestStatus,
                                   Instant graduatedAt, Instant createdAt, Instant updatedAt) {}

    public record CeremonyResponse(UUID id, String name, LocalDate ceremonyDate, String venue,
                                   String notes, GraduationCeremonyStatus status, long candidateCount,
                                   Instant createdAt, Instant updatedAt) {}

    public record AlumniResponse(UUID id, UUID studentId, String studentNumber, String graduateName,
                                 String programmeName, UUID candidateId, LocalDate graduatedOn,
                                 String preferredEmail, String preferredPhone, boolean contactConsent,
                                 String currentEmployer, String occupation, String city, String linkedinUrl,
                                 String engagementNotes, Instant createdAt, Instant updatedAt) {}

    public record EngagementResponse(UUID id, UUID alumniId, AlumniEngagementType type, String title,
                                     String description, LocalDate occurredOn, String createdByName,
                                     Instant createdAt) {}
}
