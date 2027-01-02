package com.server.TIMS.identity.api;

import com.server.TIMS.identity.domain.StaffImportItemStatus;
import com.server.TIMS.identity.domain.StaffImportStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class StaffImportDtos {
    private StaffImportDtos() {}

    public record BatchResponse(UUID id, String idempotencyKey, String sourceFileName,
                                StaffImportStatus status, Instant createdAt, Instant completedAt,
                                int totalRows, int validRows, int createdRows, int skippedRows, int rejectedRows,
                                int failedRows, List<ItemResponse> items) {}

    public record BatchSummaryResponse(UUID id, String idempotencyKey, String sourceFileName,
                                       StaffImportStatus status, Instant createdAt, Instant completedAt,
                                       int totalRows, int validRows, int createdRows, int skippedRows, int rejectedRows,
                                       int failedRows) {}

    public record ItemResponse(UUID id, int rowNumber, String employeeNumber, String firstName,
                               String lastName, String email, String jobTitle, String employmentType,
                               LocalDate startDate, String phone, List<String> roleNames,
                               String academicUnitCode, UUID academicUnitId,
                               StaffImportItemStatus status, String errorMessage, UUID staffAccountId) {}
}
