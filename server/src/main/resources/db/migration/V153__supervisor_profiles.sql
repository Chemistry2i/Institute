CREATE TABLE IF NOT EXISTS supervisor_profiles (
    id UUID PRIMARY KEY,
    institution_id UUID NOT NULL,
    staff_id UUID,
    name VARCHAR(200) NOT NULL,
    research_interests VARCHAR(2000),
    max_students INT NOT NULL DEFAULT 5,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
