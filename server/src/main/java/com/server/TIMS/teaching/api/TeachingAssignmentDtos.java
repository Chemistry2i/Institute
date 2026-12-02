package com.server.TIMS.teaching.api;

import com.server.TIMS.teaching.domain.TeachingSessionStatus;
import com.server.TIMS.teaching.domain.TeachingSessionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public final class TeachingAssignmentDtos {
    private TeachingAssignmentDtos() {}

    public record TutorAssignmentRequest(@NotBlank @Size(max = 40) String groupCode,
                                         @NotBlank @Size(max = 100) String groupName,
                                         @NotNull UUID tutorAccountId,
                                         @NotNull UUID studentId,
                                         @NotBlank @Size(max = 1000) String reason) {}

    public record LecturerAssignmentRequest(UUID assignedStaffId,
                                            @NotBlank @Size(max = 1000) String reason) {}

    public record RevokeRequest(@NotBlank @Size(max = 1000) String reason) {}

    public record TutorAssignmentResponse(UUID id, String groupCode, String groupName,
                                          UUID tutorAccountId, String tutorName,
                                          UUID studentId, String studentNumber, String studentName,
                                          boolean active, Instant assignedAt, Instant revokedAt) {}

    public record LecturerSessionResponse(UUID id, UUID offeringId, UUID roomId, UUID lecturerId,
                                          LocalDate sessionDate, LocalTime startsAt, LocalTime endsAt,
                                          TeachingSessionType sessionType, TeachingSessionStatus status) {}
}
