SET @v100_issuance_changes = CONCAT_WS(', ',
    IF(
        (SELECT COUNT(*) FROM information_schema.columns
         WHERE table_schema = DATABASE()
           AND table_name = 'document_issuance_records'
           AND column_name = 'delivery_method') = 0,
        'ADD COLUMN delivery_method VARCHAR(40) NULL',
        NULL
    ),
    'MODIFY COLUMN notes VARCHAR(1000) NULL'
);
SET @v100_sql = CONCAT('ALTER TABLE document_issuance_records ', @v100_issuance_changes);
PREPARE v100_stmt FROM @v100_sql;
EXECUTE v100_stmt;
DEALLOCATE PREPARE v100_stmt;
