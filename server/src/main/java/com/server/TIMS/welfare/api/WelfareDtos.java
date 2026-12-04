package com.server.TIMS.welfare.api;

import com.server.TIMS.welfare.domain.WelfareAppointmentStatus;
import com.server.TIMS.welfare.domain.WelfareCaseCategory;
import com.server.TIMS.welfare.domain.WelfareCaseStatus;
import com.server.TIMS.welfare.domain.WelfareFollowUpStatus;
import com.server.TIMS.welfare.domain.WelfarePriority;
import com.server.TIMS.welfare.domain.WelfareReferralStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class WelfareDtos {
    private WelfareDtos() {}

    public record CaseRequest(@NotNull UUID studentId,
                              @NotBlank @Size(max = 180) String title,
                              @NotNull WelfareCaseCategory category,
                              @NotNull WelfarePriority priority,
                              @NotBlank @Size(max = 3000) String studentDescription,
                              @Size(max = 6000) String internalNotes,
                              UUID assignedStaffId) {}

    public record StudentCaseRequest(@NotBlank @Size(max = 180) String title,
                                     @NotNull WelfareCaseCategory category,
                                     @NotBlank @Size(max = 3000) String description) {}

    public record CaseStatusRequest(@NotNull WelfareCaseStatus status,
                                    @Size(max = 1200) String resolutionNote) {}

    public record AppointmentRequest(@NotBlank @Size(max = 24) String appointmentType,
                                     @NotNull Instant startsAt,
                                     @NotNull Instant endsAt,
                                     @Size(max = 1000) String studentNote,
                                     UUID staffAccountId) {}

    public record AppointmentUpdateRequest(@NotNull Instant startsAt,
                                           @NotNull Instant endsAt,
                                           @NotNull WelfareAppointmentStatus status,
                                           @Size(max = 1000) String staffNote,
                                           UUID staffAccountId) {}

    public record ReferralRequest(@NotBlank @Size(max = 160) String serviceName,
                                  @NotBlank @Size(max = 1200) String reason) {}

    public record ReferralDecisionRequest(@NotNull WelfareReferralStatus status,
                                          @Size(max = 1200) String resolutionNote) {}

    public record FollowUpRequest(@NotBlank @Size(max = 180) String title,
                                  @NotBlank @Size(max = 1200) String description,
                                  LocalDate dueOn,
                                  UUID assignedStaffId) {}

    public record FollowUpStatusRequest(@NotNull WelfareFollowUpStatus status,
                                        @Size(max = 1200) String completionNote) {}

    public record StaffOption(UUID id, String employeeNumber, String name, String jobTitle) {}

    public record CaseResponse(UUID id, String reference, UUID studentId, String studentNumber,
                               String studentName, String title, WelfareCaseCategory category,
                               WelfarePriority priority, WelfareCaseStatus status,
                               String studentDescription, String internalNotes, String resolutionNote,
                               UUID assignedStaffId, String assignedStaffName,
                               Instant createdAt, Instant updatedAt, int escalationCount,
                               Instant lastEscalatedAt) {}

    public record StudentCaseResponse(UUID id, String reference, String title, WelfareCaseCategory category,
                                     WelfarePriority priority, WelfareCaseStatus status,
                                     String description,
                                     Instant createdAt, Instant updatedAt) {}

    public record AppointmentResponse(UUID id, UUID caseId, String caseReference, UUID studentId,
                                      String studentNumber, String studentName, String appointmentType,
                                      Instant startsAt, Instant endsAt, UUID staffAccountId,
                                      String staffName, String studentNote, String staffNote,
                                      WelfareAppointmentStatus status, Instant createdAt) {}

    public record StudentAppointmentResponse(UUID id, UUID caseId, String appointmentType,
                                             Instant startsAt, Instant endsAt,
                                             WelfareAppointmentStatus status, String staffName) {}

    public record ReferralResponse(UUID id, UUID caseId, String caseReference, String studentNumber,
                                   String studentName, String serviceName, String reason,
                                   String resolutionNote, WelfareReferralStatus status, Instant createdAt) {}

    public record FollowUpResponse(UUID id, UUID caseId, String caseReference, String studentNumber,
                                   String studentName, String title, String description, LocalDate dueOn,
                                   UUID assignedStaffId, String assignedStaffName,
                                   WelfareFollowUpStatus status, String completionNote,
                                   Instant completedAt, Instant createdAt) {}

    public record OverviewResponse(long openCases, long urgentCases, long upcomingAppointments,
                                   long pendingReferrals, long openFollowUps) {}
}
