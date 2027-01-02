package com.server.TIMS.finance.domain;

import com.server.TIMS.common.domain.InstitutionScopedEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "reconciliation_import_skips", uniqueConstraints = @UniqueConstraint(
    name = "uq_reconciliation_import_skips_row", columnNames = {"institution_id", "batch_id", "row_number"}))
public class ReconciliationImportSkip extends InstitutionScopedEntity {
    @Column(name = "batch_id", nullable = false, length = 36)
    @JdbcTypeCode(SqlTypes.CHAR)
    private UUID batchId;

    @Column(name = "`row_number`", nullable = false)
    private int rowNumber;

    @Column(name = "external_reference", nullable = false, length = 100)
    private String externalReference;

    @Column(nullable = false, length = 240)
    private String reason;

    protected ReconciliationImportSkip() {}

    public ReconciliationImportSkip(UUID batchId, int rowNumber, String externalReference, String reason) {
        this.batchId = batchId;
        this.rowNumber = rowNumber;
        this.externalReference = externalReference;
        this.reason = reason;
    }

    public UUID getBatchId() { return batchId; }
    public int getRowNumber() { return rowNumber; }
    public String getExternalReference() { return externalReference; }
    public String getReason() { return reason; }
}
