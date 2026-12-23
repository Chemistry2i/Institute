CREATE TABLE IF NOT EXISTS staff_study_applications (
    id UUID PRIMARY KEY,
    institution_id UUID NOT NULL,
    application_id UUID NOT NULL,
    staff_number VARCHAR(60),
    job_title VARCHAR(120),
    department VARCHAR(120),
    requests_study_leave BOOLEAN NOT NULL DEFAULT FALSE,
    requests_financial_support BOOLEAN NOT NULL DEFAULT FALSE,
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
