CREATE TABLE graduation_ceremonies (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    name VARCHAR(180) NOT NULL,
    ceremony_date DATE NOT NULL,
    venue VARCHAR(180) NOT NULL,
    notes VARCHAR(1200) NOT NULL DEFAULT '',
    status VARCHAR(16) NOT NULL DEFAULT 'PLANNING',
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_graduation_ceremonies PRIMARY KEY (id),
    CONSTRAINT uq_graduation_ceremonies_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_graduation_ceremonies_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_graduation_ceremonies_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_graduation_ceremonies_date ON graduation_ceremonies (institution_id, ceremony_date, status);

CREATE TABLE graduation_candidates (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    candidate_reference VARCHAR(40) NOT NULL,
    student_id CHAR(36) NOT NULL,
    cohort_year INTEGER NOT NULL,
    academic_clearance VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    academic_clearance_note VARCHAR(1200) NOT NULL DEFAULT '',
    ceremony_id CHAR(36),
    seat_number VARCHAR(24),
    graduated_at TIMESTAMP,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_graduation_candidates PRIMARY KEY (id),
    CONSTRAINT uq_graduation_candidates_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_graduation_candidates_reference UNIQUE (institution_id, candidate_reference),
    CONSTRAINT uq_graduation_candidates_student UNIQUE (institution_id, student_id),
    CONSTRAINT uq_graduation_candidates_ceremony_seat UNIQUE (institution_id, ceremony_id, seat_number),
    CONSTRAINT fk_graduation_candidates_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_graduation_candidates_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_graduation_candidates_ceremony FOREIGN KEY (institution_id, ceremony_id)
        REFERENCES graduation_ceremonies (institution_id, id),
    CONSTRAINT fk_graduation_candidates_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_graduation_candidates_cohort ON graduation_candidates (institution_id, cohort_year, created_at);
CREATE INDEX ix_graduation_candidates_ceremony ON graduation_candidates (institution_id, ceremony_id, seat_number);

CREATE TABLE alumni_profiles (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    candidate_id CHAR(36),
    graduated_on DATE NOT NULL,
    preferred_email VARCHAR(180) NOT NULL,
    preferred_phone VARCHAR(40),
    contact_consent BOOLEAN NOT NULL DEFAULT FALSE,
    current_employer VARCHAR(180),
    occupation VARCHAR(140),
    city VARCHAR(120),
    linkedin_url VARCHAR(500),
    engagement_notes VARCHAR(3000) NOT NULL DEFAULT '',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_alumni_profiles PRIMARY KEY (id),
    CONSTRAINT uq_alumni_profiles_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_alumni_profiles_student UNIQUE (institution_id, student_id),
    CONSTRAINT fk_alumni_profiles_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_alumni_profiles_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_alumni_profiles_candidate FOREIGN KEY (institution_id, candidate_id)
        REFERENCES graduation_candidates (institution_id, id)
);
CREATE INDEX ix_alumni_profiles_graduated_on ON alumni_profiles (institution_id, graduated_on);

CREATE TABLE alumni_engagements (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    alumni_id CHAR(36) NOT NULL,
    engagement_type VARCHAR(20) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    occurred_on DATE NOT NULL,
    created_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_alumni_engagements PRIMARY KEY (id),
    CONSTRAINT uq_alumni_engagements_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_alumni_engagements_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_alumni_engagements_alumni FOREIGN KEY (institution_id, alumni_id)
        REFERENCES alumni_profiles (institution_id, id),
    CONSTRAINT fk_alumni_engagements_creator FOREIGN KEY (institution_id, created_by)
        REFERENCES user_accounts (institution_id, id)
);
CREATE INDEX ix_alumni_engagements_timeline ON alumni_engagements (institution_id, alumni_id, occurred_on);
