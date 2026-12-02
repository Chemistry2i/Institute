package com.server.TIMS.teaching.api;

import com.server.TIMS.teaching.domain.TutorFollowUpStatus;
import com.server.TIMS.teaching.domain.AttendanceStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public final class TutorFollowUpDtos {
    private TutorFollowUpDtos() {}

    public record CreateRequest(@NotNull UUID groupAssignmentId,
                                @NotBlank @Size(max = 120) String subject,
                                @NotBlank @Size(max = 1000) String summary,
                                LocalDate dueDate) {}

    public record CompleteRequest(@NotBlank @Size(max = 1000) String note) {}

    public record Response(UUID id, UUID groupAssignmentId, String groupCode, String groupName,
                           UUID studentId, String studentNumber, String studentName,
                           String subject, String summary, LocalDate dueDate,
                           TutorFollowUpStatus status, Instant createdAt, Instant completedAt,
                           String completionNote) {}

    public record AttendanceResponse(UUID studentId, String studentNumber, String studentName,
                                     UUID teachingSessionId, LocalDate sessionDate, UUID offeringId,
                                     UUID courseUnitId, AttendanceStatus status) {}
}
