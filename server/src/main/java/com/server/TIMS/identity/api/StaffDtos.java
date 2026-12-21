package com.server.TIMS.identity.api;

import com.server.TIMS.identity.domain.StaffEmploymentStatus;
import com.server.TIMS.identity.domain.ContractStatus;
import com.server.TIMS.identity.domain.LeaveRequestStatus;
import com.server.TIMS.identity.domain.QualificationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class StaffDtos {
    private StaffDtos() {}

    public record CreateRequest(@NotBlank @Size(max = 30) String employeeNumber,
                                @NotBlank @Size(max = 80) String firstName,
                                @NotBlank @Size(max = 80) String lastName,
                                @NotBlank @Size(max = 180) String email,
                                @NotBlank @Size(max = 100) String jobTitle,
                                @Size(max = 100) String department,
                                @NotBlank @Size(max = 30) String employmentType,
                                @NotNull @PastOrPresent LocalDate startDate,
                                @Size(max = 40) String phone,
                                @Size(min = 1, max = 50) List<String> roleNames,
                                UUID primaryAcademicUnitId) {}

    public record UpdateRequest(@NotBlank @Size(max = 100) String jobTitle,
                                @Size(max = 100) String department,
                                @NotBlank @Size(max = 30) String employmentType,
                                @Size(max = 40) String phone,
                                @Size(max = 50) List<String> roleNames,
                                UUID primaryAcademicUnitId,
                                @Size(max = 500) String roleChangeReason,
                                @Size(max = 80) String firstName,
                                @Size(max = 80) String lastName,
                                @Size(max = 30) String employeeNumber,
                                LocalDate startDate,
                                LocalDate endDate) {}

    public record AccountStatusRequest(@NotNull StaffEmploymentStatus status,
                                       @Size(min = 1, max = 1000) String reason,
                                       LocalDate endDate) {}

    public record Response(UUID id, String employeeNumber, String email, String firstName, String lastName,
                           String jobTitle, String department, String employmentType, StaffEmploymentStatus employmentStatus,
                           LocalDate startDate, LocalDate endDate, String phone, boolean accountActive,
                           boolean emailVerified, String accountInvitationStatus, UUID primaryAcademicUnitId,
                           String primaryAcademicUnitName, List<String> roles) {}

    public record HistoryResponse(UUID id, StaffEmploymentStatus previousStatus,
                                  StaffEmploymentStatus newStatus, String reason, UUID actorUserId,
                                  Instant changedAt) {}

    public record ContractRequest(@NotBlank @Size(max = 30) String contractType,
                                  @NotBlank @Size(max = 80) String reference,
                                  @NotNull LocalDate startsOn, LocalDate endsOn,
                                  @Size(max = 1000) String notes) {}
    public record ContractResponse(UUID id, String contractType, String reference, LocalDate startsOn,
                                   LocalDate endsOn, ContractStatus status, String notes,
                                   UUID createdBy, Instant createdAt) {}

    public record QualificationRequest(@NotBlank @Size(max = 150) String credential,
                                       @NotBlank @Size(max = 150) String awardingBody,
                                       @Size(max = 100) String credentialReference,
                                       LocalDate awardedOn, LocalDate expiresOn) {}
    public record QualificationDecisionRequest(@NotNull QualificationStatus status,
                                               @Size(max = 1000) String note) {}
    public record QualificationResponse(UUID id, String credential, String awardingBody,
                                         String credentialReference, LocalDate awardedOn, LocalDate expiresOn,
                                         QualificationStatus verificationStatus, String verificationNote,
                                         UUID verifiedBy, Instant verifiedAt, UUID createdBy, Instant createdAt) {}

    public record LeaveBalanceRequest(@Positive int leaveYear,
                                      @NotNull @DecimalMin("0.00") BigDecimal annualAllowanceDays,
                                      @NotNull @DecimalMin("0.00") BigDecimal carryOverDays) {}
    public record LeaveBalanceResponse(UUID id, int leaveYear, BigDecimal annualAllowanceDays,
                                       BigDecimal carryOverDays, BigDecimal usedDays, BigDecimal availableDays,
                                       UUID updatedBy, Instant updatedAt) {}
    public record LeaveRequestCreate(@NotBlank @Size(max = 40) String leaveType,
                                     @NotNull LocalDate startsOn, @NotNull LocalDate endsOn,
                                     @NotNull @DecimalMin(value = "0.01") BigDecimal requestedDays,
                                     @NotBlank @Size(max = 1000) String reason) {}
    public record LeaveDecisionRequest(@NotNull LeaveRequestStatus status,
                                       @NotBlank @Size(max = 1000) String decisionNote) {}
    public record LeaveRequestResponse(UUID id, UUID staffAccountId, String staffEmployeeNumber,
                                       String staffFirstName, String staffLastName,
                                       String leaveType, LocalDate startsOn, LocalDate endsOn,
                                       BigDecimal requestedDays, String reason, LeaveRequestStatus status,
                                       String decisionNote, UUID requestedBy, UUID decidedBy,
                                       Instant requestedAt, Instant decidedAt) {}

    public record WorkloadRequest(@NotBlank @Size(max = 120) String assignmentTitle,
                                  UUID academicUnitId, UUID courseUnitId, UUID academicPeriodId,
                                  @NotNull @DecimalMin(value = "0.01") BigDecimal workloadHours,
                                  @NotNull LocalDate startsOn, LocalDate endsOn) {}
    public record WorkloadResponse(UUID id, String assignmentTitle, UUID academicUnitId, String academicUnitName,
                                   UUID courseUnitId, String courseCode, String courseTitle,
                                   UUID academicPeriodId, BigDecimal workloadHours, LocalDate startsOn,
                                   LocalDate endsOn, boolean active, UUID assignedBy, Instant createdAt) {}
    public record RoleHistoryResponse(UUID id, List<String> previousRoles, List<String> newRoles,
                                      String reason, UUID actorUserId, Instant changedAt) {}
    public record AccessRoleOption(String name, String displayName, boolean privileged) {}
    public record CourseAssignmentResponse(UUID offeringId, UUID courseUnitId, String courseCode,
                                           String courseTitle, UUID academicPeriodId,
                                           UUID programmeId, String cohort, boolean active) {}
    public record WorkloadSummary(BigDecimal plannedTeachingHours, BigDecimal plannedServiceHours,
                                  BigDecimal totalPlannedHours, long activeCourseOfferingCount) {}
    public record DetailResponse(Response profile, List<ContractResponse> contracts,
                                 List<QualificationResponse> qualifications,
                                 List<LeaveBalanceResponse> leaveBalances,
                                 List<LeaveRequestResponse> leaveRequests,
                                 List<WorkloadResponse> workloadAssignments,
                                 List<CourseAssignmentResponse> courseAssignments,
                                 List<HistoryResponse> statusHistory,
                                 List<RoleHistoryResponse> roleHistory,
                                 List<StaffLeadershipDtos.Response> leadershipAppointments,
                                 WorkloadSummary workloadSummary) {}
}
