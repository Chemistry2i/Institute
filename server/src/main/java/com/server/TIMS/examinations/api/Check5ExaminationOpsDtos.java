package com.server.TIMS.examinations.api;

import com.server.TIMS.examinations.domain.ModerationStatus;
import com.server.TIMS.examinations.domain.ModerationType;
import com.server.TIMS.examinations.domain.PaperVersionStatus;
import com.server.TIMS.lifecycle.domain.InvigilationRole;
import com.server.TIMS.lifecycle.domain.ReportStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class Check5ExaminationOpsDtos {
    private Check5ExaminationOpsDtos() {}

    public record PaperVersionCreate(@NotNull UUID examinationPaperId,
                                     @Size(max = 500) String fileReference,
                                     @Size(max = 255) String storageKey) {}

    public record PaperVersionResponse(UUID id, UUID examinationPaperId, int versionNumber,
                                       String fileReference, String storageKey, String sha256Hash,
                                       PaperVersionStatus status, UUID preparedBy, UUID approvedBy,
                                       Instant createdAt) {}

    public record ModerationCreate(@NotNull UUID examinationPaperId,
                                   UUID moderatorId,
                                   @NotNull ModerationType moderationType,
                                   @Size(max = 3000) String observations) {}

    public record ModerationDecision(@NotNull ModerationStatus status,
                                     @Size(max = 3000) String corrections) {}

    public record ModerationResponse(UUID id, UUID examinationPaperId, UUID moderatorId,
                                     ModerationType moderationType, String observations, String corrections,
                                     ModerationStatus status, UUID decidedBy, Instant decidedAt,
                                     Instant createdAt) {}

    public record InvigilationAssignmentCreate(UUID examinationScheduleId,
                                               @NotNull UUID examinationSessionId,
                                               @NotNull UUID staffAccountId,
                                               UUID venueId,
                                               @NotNull InvigilationRole role) {}

    public record InvigilationAssignmentResponse(UUID id, UUID examinationScheduleId, UUID examinationSessionId,
                                                 UUID staffAccountId, UUID venueId, InvigilationRole role,
                                                 UUID assignedBy, Instant createdAt) {}

    public record InvigilationReportCreate(@Size(max = 3000) String incidents,
                                           Integer attendanceCount,
                                           @Size(max = 4000) String report) {}

    public record InvigilationReportReview(@NotNull ReportStatus status) {}

    public record InvigilationReportResponse(UUID id, UUID assignmentId, String incidents,
                                             Integer attendanceCount, String report, UUID submittedBy,
                                             ReportStatus status, Instant submittedAt, Instant createdAt) {}
}
