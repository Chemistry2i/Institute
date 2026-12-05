SET @v82_1_sql = IF(
    EXISTS(
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'invoices' AND non_unique = 0
        GROUP BY index_name
        HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'institution_id,id'
    ),
    'SELECT 1',
    'ALTER TABLE invoices ADD UNIQUE KEY uq_invoices_tenant_recovery (institution_id, id)'
);
PREPARE v82_1_stmt FROM @v82_1_sql;
EXECUTE v82_1_stmt;
DEALLOCATE PREPARE v82_1_stmt;

SET @v82_1_sql = IF(
    EXISTS(
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'payment_receipts' AND non_unique = 0
        GROUP BY index_name
        HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'institution_id,id'
    ),
    'SELECT 1',
    'ALTER TABLE payment_receipts ADD UNIQUE KEY uq_payment_receipts_tenant_recovery (institution_id, id)'
);
PREPARE v82_1_stmt FROM @v82_1_sql;
EXECUTE v82_1_stmt;
DEALLOCATE PREPARE v82_1_stmt;

SET @v82_1_sql = IF(
    EXISTS(
        SELECT 1 FROM information_schema.statistics
        WHERE table_schema = DATABASE() AND table_name = 'academic_periods' AND non_unique = 0
        GROUP BY index_name
        HAVING GROUP_CONCAT(column_name ORDER BY seq_in_index SEPARATOR ',') = 'institution_id,id'
    ),
    'SELECT 1',
    'ALTER TABLE academic_periods ADD UNIQUE KEY uq_academic_periods_tenant_recovery (institution_id, id)'
);
PREPARE v82_1_stmt FROM @v82_1_sql;
EXECUTE v82_1_stmt;
DEALLOCATE PREPARE v82_1_stmt;
