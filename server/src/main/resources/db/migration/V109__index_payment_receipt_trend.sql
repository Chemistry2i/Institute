SET @payment_trend_index_exists = (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'payment_receipts'
      AND index_name = 'ix_payment_receipts_tenant_reversed_received'
);

SET @payment_trend_index_sql = IF(
    @payment_trend_index_exists = 0,
    'CREATE INDEX ix_payment_receipts_tenant_reversed_received ON payment_receipts (institution_id, reversed, received_at, currency)',
    'SELECT 1'
);

PREPARE payment_trend_index_statement FROM @payment_trend_index_sql;
EXECUTE payment_trend_index_statement;
DEALLOCATE PREPARE payment_trend_index_statement;
