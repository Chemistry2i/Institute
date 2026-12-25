-- V165: Password rotation metadata and per-account failed-login lockout (MySQL 8.0 compatible).

SET @add_col_pw_changed = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'user_accounts' AND column_name = 'password_changed_at') = 0,
    'ALTER TABLE user_accounts ADD COLUMN password_changed_at TIMESTAMP NULL',
    'SELECT 1'
);
PREPARE stmt_pw1 FROM @add_col_pw_changed; EXECUTE stmt_pw1; DEALLOCATE PREPARE stmt_pw1;

SET @add_col_must_change = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'user_accounts' AND column_name = 'must_change_password') = 0,
    'ALTER TABLE user_accounts ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE',
    'SELECT 1'
);
PREPARE stmt_pw2 FROM @add_col_must_change; EXECUTE stmt_pw2; DEALLOCATE PREPARE stmt_pw2;

SET @add_col_failed = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'user_accounts' AND column_name = 'failed_login_attempts') = 0,
    'ALTER TABLE user_accounts ADD COLUMN failed_login_attempts INT NOT NULL DEFAULT 0',
    'SELECT 1'
);
PREPARE stmt_pw3 FROM @add_col_failed; EXECUTE stmt_pw3; DEALLOCATE PREPARE stmt_pw3;

SET @add_col_locked = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'user_accounts' AND column_name = 'locked_until') = 0,
    'ALTER TABLE user_accounts ADD COLUMN locked_until TIMESTAMP NULL',
    'SELECT 1'
);
PREPARE stmt_pw4 FROM @add_col_locked; EXECUTE stmt_pw4; DEALLOCATE PREPARE stmt_pw4;

UPDATE user_accounts
SET password_changed_at = CURRENT_TIMESTAMP
WHERE password_changed_at IS NULL;
