CREATE TABLE IF NOT EXISTS admission_application_drafts (
    id UUID PRIMARY KEY,
    institution_id UUID NOT NULL,
    applicant_account_id UUID NOT NULL,
    intake VARCHAR(120),
    programme_name VARCHAR(200),
    current_step INTEGER NOT NULL DEFAULT 1,
    payload_json TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_admission_draft_inst_account UNIQUE (institution_id, applicant_account_id)
);

CREATE INDEX IF NOT EXISTS idx_admission_drafts_institution
    ON admission_application_drafts (institution_id, updated_at DESC);
