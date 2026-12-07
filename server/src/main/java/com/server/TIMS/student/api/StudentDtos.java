package com.server.TIMS.student.api;

import com.server.TIMS.student.domain.StudentStatus;
import com.server.TIMS.student.domain.StudentLifecycleStatus;
import com.server.TIMS.student.domain.StudentLifecycleType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public final class StudentDtos {
    private StudentDtos() {}

    public record CreateRequest(@NotBlank @Size(max = 30) String studentNumber,
                                @NotBlank @Size(max = 80) String firstName,
                                @NotBlank @Size(max = 80) String lastName,
                                @NotBlank @Email String email,
                                @NotNull UUID programmeId,
                                @Positive int admissionYear) {}
    public record StatusRequest(@NotNull StudentStatus status, @NotBlank @Size(max = 1000) String reason) {}
    public record CampusPlacementRequest(@NotNull UUID campusId) {}
    public record AccountLinkRequest(@NotNull UUID accountId, @NotBlank @Size(max = 1000) String reason) {}
    public record AccountUnlinkRequest(@NotBlank @Size(max = 1000) String reason) {}
    public record AccountCandidateResponse(UUID id, String email, String firstName, String lastName) {}
    public record AccountLinkResponse(UUID studentId, UUID accountId, String email, String action) {}
    public record Response(UUID id, String studentNumber, String firstName, String lastName, String email,
                           UUID programmeId, UUID campusId, int admissionYear, StudentStatus status,
                           boolean accountLinked) {}
    public record StatusCount(StudentStatus status, long total) {}
    public record OverviewResponse(long totalStudents, List<StatusCount> statusCounts,
                                   long unlinkedAccounts, long pendingDocumentReviews,
                                   long pendingLifecycleRequests) {}
    public record ProfileRequest(@Size(max = 40) String phone, @Past LocalDate dateOfBirth,
                                 @Size(max = 40) String gender, @Size(max = 300) String address,
                                 @Size(max = 250) String nextOfKinName,
                                 @Size(max = 40) String nextOfKinRelationship,
                                 @Size(max = 40) String nextOfKinPhone,
                                 @Email @Size(max = 180) String nextOfKinEmail) {}
    public record ProfileResponse(UUID studentId, String studentNumber, String firstName, String lastName,
                                  String email, String phone, LocalDate dateOfBirth, String gender, String address,
                                  String nextOfKinName, String nextOfKinRelationship,
                                  String nextOfKinPhone, String nextOfKinEmail) {}
    public record LifecycleCreateRequest(@NotBlank @Size(max = 30) String studentNumber,
                                         @NotNull StudentLifecycleType type, UUID targetProgrammeId,
                                         @NotNull LocalDate effectiveOn,
                                         @NotBlank @Size(max = 1000) String reason,
                                         @NotBlank @Size(max = 100) String idempotencyKey) {}
    public record LifecycleDecisionRequest(@NotNull Boolean approved,
                                           @Size(max = 1000) String decisionNote) {}
    public record LifecycleResponse(UUID id, UUID studentId, String studentNumber, String studentName,
                                    StudentLifecycleType type, UUID targetProgrammeId, LocalDate effectiveOn,
                                    String reason, StudentLifecycleStatus status, LocalDateTime requestedAt,
                                    UUID requestedBy, LocalDateTime reviewedAt, UUID reviewedBy, String decisionNote) {}
    public record StatusHistoryResponse(UUID id, StudentStatus previousStatus, StudentStatus newStatus,
                                        String reason, UUID lifecycleRequestId, UUID actorUserId,
                                        LocalDateTime changedAt) {}
}
