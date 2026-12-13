-- Composite index for notification delivery queue polling and retry scheduling.
CREATE INDEX idx_notification_deliveries_inst_status_next
    ON notification_deliveries (institution_id, status, next_attempt_at);
