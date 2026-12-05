SET @v101_reversed_column_exists = (
    SELECT COUNT(*)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'payment_receipts'
      AND column_name = 'reversed'
);

SET @v101_sql = IF(
    @v101_reversed_column_exists = 0,
    'ALTER TABLE payment_receipts ADD COLUMN reversed BOOLEAN NOT NULL DEFAULT FALSE',
    'SELECT 1'
);
PREPARE v101_stmt FROM @v101_sql;
EXECUTE v101_stmt;
DEALLOCATE PREPARE v101_stmt;
