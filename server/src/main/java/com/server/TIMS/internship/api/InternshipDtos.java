package com.server.TIMS.internship.api;

import com.server.TIMS.internship.domain.InternshipPlacementStatus;
import com.server.TIMS.internship.domain.LogbookStatus;
import com.server.TIMS.internship.domain.ResearchMilestoneStatus;
import com.server.TIMS.internship.domain.ResearchProjectStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class InternshipDtos {
    private InternshipDtos() {}

    public record HostRequest(@NotBlank @Size(max = 30) String code, @NotBlank @Size(max = 160) String name,
                              @NotBlank @Size(max = 300) String address,
                              @NotBlank @Size(max = 120) String contactName,
                              @NotBlank @Email @Size(max = 180) String contactEmail,
                              @Size(max = 40) String contactPhone, boolean active) {}
    public record PlacementRequest(@NotNull UUID studentId, @NotNull UUID academicPeriodId,
                                   @NotNull UUID hostId, @NotBlank @Size(max = 160) String position,
                                   @NotBlank @Size(max = 2000) String learningObjectives,
                                   @NotNull LocalDate startsOn, @NotNull LocalDate endsOn,
                                   @Size(max = 120) String industrySupervisorName,
                                   @Email @Size(max = 180) String industrySupervisorEmail) {}
    public record StudentPlacementRequest(@NotNull UUID academicPeriodId, @NotNull UUID hostId,
                                          @NotBlank @Size(max = 160) String position,
                                          @NotBlank @Size(max = 2000) String learningObjectives,
                                          @NotNull LocalDate startsOn, @NotNull LocalDate endsOn) {}
    public record SupervisorRequest(@NotNull UUID supervisorId) {}
    public record PlacementDecisionRequest(@NotNull InternshipPlacementStatus status,
                                           @NotBlank @Size(max = 1000) String decisionNote) {}
    public record PlacementStatusRequest(@NotNull InternshipPlacementStatus status) {}
    public record LogbookRequest(@NotNull LocalDate workDate, @NotBlank @Size(max = 3000) String activitySummary,
                                 @NotBlank @Size(max = 2000) String learningOutcomes,
                                 @NotNull @DecimalMin(value = "0.25") @DecimalMax(value = "24.00")
                                 @Digits(integer = 2, fraction = 2) BigDecimal hours) {}
    public record LogbookReviewRequest(@NotNull LogbookStatus status,
                                       @NotBlank @Size(max = 1000) String reviewNote) {}
    public record ResearchProjectRequest(@NotNull UUID academicPeriodId, @NotBlank @Size(max = 200) String title,
                                         @NotBlank @Size(max = 3000) String abstractText,
                                         @Size(max = 1000) String proposalUrl, boolean ethicsRequired) {}
    public record ResearchSupervisorRequest(@NotNull UUID supervisorId) {}
    public record ResearchReviewRequest(@NotNull ResearchProjectStatus status,
                                        @NotBlank @Size(max = 1200) String decisionNote) {}
    public record EthicsDecisionRequest(@NotNull ResearchProjectStatus status,
                                        @Size(max = 80) String ethicsReference,
                                        @NotBlank @Size(max = 1200) String decisionNote) {}
    public record ResearchStatusRequest(@NotNull ResearchProjectStatus status) {}
    public record MilestoneRequest(@NotBlank @Size(max = 160) String title,
                                   @Size(max = 1000) String description,
                                   @NotNull LocalDate dueOn,
                                   @NotNull ResearchMilestoneStatus status) {}

    public record HostResponse(UUID id, String code, String name, String address, String contactName,
                               String contactEmail, String contactPhone, boolean active) {}
    public record SupervisorOption(UUID id, String employeeNumber, String name, String jobTitle, String department) {}
    public record AcademicPeriodOption(UUID id, String academicYear, String semester,
                                       LocalDate startsOn, LocalDate endsOn) {}
    public record PlacementResponse(UUID id, String reference, UUID studentId, String studentNumber,
                                    String studentName, UUID academicPeriodId, String academicYear,
                                    String semester, UUID hostId, String hostName, String position,
                                    String learningObjectives, UUID facultySupervisorId,
                                    String facultySupervisorName, String industrySupervisorName,
                                    String industrySupervisorEmail, LocalDate startsOn, LocalDate endsOn,
                                    InternshipPlacementStatus status, String decisionNote,
                                    Instant createdAt, Instant reviewedAt, long logbookEntryCount,
                                    long reviewedEntryCount) {}
    public record LogbookResponse(UUID id, UUID placementId, UUID studentId, String studentNumber,
                                  String studentName, LocalDate workDate, String activitySummary,
                                  String learningOutcomes, BigDecimal hours, LogbookStatus status,
                                  Instant submittedAt, String reviewNote, Instant reviewedAt) {}
    public record ResearchProjectResponse(UUID id, String reference, UUID studentId, String studentNumber,
                                          String studentName, UUID academicPeriodId, String academicYear,
                                          String semester, String title, String abstractText, String proposalUrl,
                                          UUID supervisorId, String supervisorName, ResearchProjectStatus status,
                                          boolean ethicsRequired, String ethicsReference,
                                          String ethicsDecisionNote, Instant createdAt, Instant reviewedAt,
                                          int milestoneCount, int completedMilestoneCount) {}
    public record ResearchMilestoneResponse(UUID id, UUID projectId, String title, String description,
                                            LocalDate dueOn, ResearchMilestoneStatus status,
                                            Instant completedAt) {}
    public record OverviewResponse(long activePlacements, long studentsInPlacement,
                                   long pendingPlacementReviews, long pendingLogbookReviews,
                                   long pendingResearchReviews, long ethicsReviews,
                                   long activeResearchProjects) {}
}
