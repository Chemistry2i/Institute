package com.server.TIMS.student.api;

import com.server.TIMS.student.domain.StudentDocumentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class StudentDocumentDtos {
    private StudentDocumentDtos() {}

    public record ReviewRequest(@NotNull StudentDocumentStatus status, @Size(max = 1000) String note) {}

    public record Response(UUID id, UUID studentId, String studentNumber, String studentName, String name,
                           String fileName, String contentType, long fileSize, StudentDocumentStatus status,
                           UUID uploadedBy, Instant uploadedAt, UUID reviewedBy, Instant reviewedAt,
                           String reviewNote) {}

    public record FileResponse(java.nio.file.Path path, String fileName, String contentType, long fileSize) {}
}
