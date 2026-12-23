CREATE TABLE IF NOT EXISTS research_proposals (
    id UUID PRIMARY KEY,
    institution_id UUID NOT NULL,
    application_id UUID NOT NULL,
    title VARCHAR(300) NOT NULL,
    research_area VARCHAR(200),
    concept_summary VARCHAR(4000),
    status VARCHAR(30) NOT NULL DEFAULT 'SUBMITTED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
