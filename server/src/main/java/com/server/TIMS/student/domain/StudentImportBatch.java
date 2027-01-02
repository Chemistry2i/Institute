package com.server.TIMS.student.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "student_import_batches", uniqueConstraints = {
    @UniqueConstraint(name = "uq_student_import_batches_idempotency", columnNames = {"institution_id", "idempotency_key"})
})
public class StudentImportBatch extends InstitutionScopedEntity {
    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "payload_hash", nullable = false, length = 64)
    private String payloadHash;

    @Column(name = "source_file_name", nullable = false, length = 255)
    private String sourceFileName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StudentImportStatus status = StudentImportStatus.PREVIEWED;

    @Column(name = "created_by", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "total_rows", nullable = false)
    private int totalRows;

    @Column(name = "valid_rows", nullable = false)
    private int validRows;

    @Column(name = "created_rows", nullable = false)
    private int createdRows;

    @Column(name = "rejected_rows", nullable = false)
    private int rejectedRows;

    @Column(name = "failed_rows", nullable = false)
    private int failedRows;

    protected StudentImportBatch() {}

    public StudentImportBatch(String idempotencyKey, String payloadHash, String sourceFileName,
                              UUID createdBy, int totalRows) {
        this.idempotencyKey = idempotencyKey;
        this.payloadHash = payloadHash;
        this.sourceFileName = sourceFileName;
        this.createdBy = createdBy;
        this.totalRows = totalRows;
    }

    public String getIdempotencyKey() { return idempotencyKey; }
    public String getPayloadHash() { return payloadHash; }
    public String getSourceFileName() { return sourceFileName; }
    public StudentImportStatus getStatus() { return status; }
    public UUID getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getCompletedAt() { return completedAt; }
    public int getTotalRows() { return totalRows; }
    public int getValidRows() { return validRows; }
    public int getCreatedRows() { return createdRows; }
    public int getRejectedRows() { return rejectedRows; }
    public int getFailedRows() { return failedRows; }

    public void setCounts(int validRows, int createdRows, int skippedRows, int rejectedRows, int failedRows) {
        this.validRows = validRows;
        this.createdRows = createdRows;
        this.rejectedRows = rejectedRows;
        this.failedRows = failedRows;
        if (failedRows > 0) status = StudentImportStatus.FAILED;
        else if (rejectedRows > 0 && createdRows < validRows) status = StudentImportStatus.PARTIALLY_IMPORTED;
        else if (rejectedRows > 0) status = StudentImportStatus.PARTIALLY_IMPORTED;
        else if (createdRows + skippedRows == validRows) {
            status = StudentImportStatus.COMPLETED;
            completedAt = Instant.now();
        } else status = StudentImportStatus.PREVIEWED;
    }

    public void markPreviewed(int validRows, int rejectedRows) {
        this.validRows = validRows;
        this.rejectedRows = rejectedRows;
        this.failedRows = 0;
        this.createdRows = 0;
        this.completedAt = null;
        this.status = StudentImportStatus.PREVIEWED;
    }
}
