SET @v179_reconciliation_batch_index_sql = IF(
    EXISTS(
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'reconciliation_batches' AND non_unique = 0
        GROUP BY index_name
        HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'institution_id,id'
    ),
    'SELECT 1',
    'ALTER TABLE reconciliation_batches ADD UNIQUE KEY uq_reconciliation_batches_tenant_recovery (institution_id, id)'
);
PREPARE v179_reconciliation_batch_index_stmt FROM @v179_reconciliation_batch_index_sql;
EXECUTE v179_reconciliation_batch_index_stmt;
DEALLOCATE PREPARE v179_reconciliation_batch_index_stmt;

CREATE TABLE reconciliation_import_skips (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    batch_id CHAR(36) NOT NULL,
    `row_number` INT NOT NULL,
    external_reference VARCHAR(100) NOT NULL,
    reason VARCHAR(240) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_reconciliation_import_skips PRIMARY KEY (id),
    CONSTRAINT uq_reconciliation_import_skips_row UNIQUE (institution_id, batch_id, `row_number`),
    CONSTRAINT uq_reconciliation_import_skips_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_reconciliation_import_skips_tenant
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_reconciliation_import_skips_batch
        FOREIGN KEY (institution_id, batch_id) REFERENCES reconciliation_batches (institution_id, id)
);
