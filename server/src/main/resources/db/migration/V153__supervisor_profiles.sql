CREATE TABLE IF NOT EXISTS supervisor_profiles (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    staff_id CHAR(36),
    name VARCHAR(200) NOT NULL,
    research_interests VARCHAR(2000),
    max_students INT NOT NULL DEFAULT 5,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
