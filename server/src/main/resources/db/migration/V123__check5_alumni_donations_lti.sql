CREATE TABLE IF NOT EXISTS alumni_donations (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NOT NULL,
    alumni_profile_id CHAR(36) NOT NULL, student_id CHAR(36) NOT NULL,
    amount DECIMAL(18,2) NOT NULL, currency VARCHAR(3) NOT NULL DEFAULT 'UGX',
    donation_date DATE NOT NULL, purpose VARCHAR(200) NULL,
    channel VARCHAR(60) NULL, reference VARCHAR(100) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));

CREATE TABLE IF NOT EXISTS lti_launches (
    id CHAR(36) NOT NULL, institution_id CHAR(36) NULL,
    issuer VARCHAR(500) NOT NULL, subject VARCHAR(500) NULL,
    email VARCHAR(320) NULL, roles VARCHAR(2000) NULL,
    context_id VARCHAR(500) NULL, context_title VARCHAR(500) NULL,
    resource_link_id VARCHAR(500) NULL, deployment_id VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (id));
