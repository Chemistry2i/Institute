CREATE TABLE IF NOT EXISTS higher_degrees_reviews (
    id UUID PRIMARY KEY,
    institution_id UUID NOT NULL,
    application_id UUID NOT NULL,
    committee VARCHAR(120),
    decision VARCHAR(40),
    comments VARCHAR(2000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
