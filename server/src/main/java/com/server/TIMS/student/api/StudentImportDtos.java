package com.server.TIMS.student.api;

import com.server.TIMS.student.domain.StudentImportItemStatus;
import com.server.TIMS.student.domain.StudentImportStatus;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class StudentImportDtos {
    private StudentImportDtos() {}

    public record BatchResponse(UUID id, String idempotencyKey, String sourceFileName, StudentImportStatus status,
                                Instant createdAt, Instant completedAt, int totalRows, int validRows,
                                int createdRows, int skippedRows, int rejectedRows, int failedRows,
                                List<ItemResponse> items) {}

    public record ItemResponse(UUID id, int rowNumber, String studentNumber, String firstName, String lastName,
                               String email, String programmeCode, Integer admissionYear,
                               StudentImportItemStatus status, String errorMessage, UUID studentId) {}
}
