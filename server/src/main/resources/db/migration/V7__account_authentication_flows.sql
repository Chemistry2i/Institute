ALTER TABLE user_accounts
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN mfa_email_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN mfa_totp_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN totp_secret VARCHAR(64);

CREATE TABLE auth_action_tokens (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    token_hash CHAR(64) NOT NULL,
    code_hash CHAR(64),
    purpose VARCHAR(30) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    consumed_at TIMESTAMP,
    failed_attempts INT NOT NULL DEFAULT 0,
    CONSTRAINT pk_auth_action_tokens PRIMARY KEY (id),
    CONSTRAINT uq_auth_action_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_auth_action_tokens_user FOREIGN KEY (user_id) REFERENCES user_accounts (id)
);

CREATE INDEX ix_auth_action_token_user_purpose ON auth_action_tokens (user_id, purpose);
CREATE INDEX ix_auth_action_token_expiry ON auth_action_tokens (expires_at);
