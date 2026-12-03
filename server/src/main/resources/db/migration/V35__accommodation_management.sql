CREATE TABLE residences (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(30) NOT NULL,
    name VARCHAR(150) NOT NULL,
    location VARCHAR(250) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_residences PRIMARY KEY (id),
    CONSTRAINT uq_residences_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_residences_tenant_code UNIQUE (institution_id, code),
    CONSTRAINT fk_residences_institution FOREIGN KEY (institution_id) REFERENCES institutions (id)
);

CREATE TABLE residence_rooms (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    residence_id CHAR(36) NOT NULL,
    room_number VARCHAR(30) NOT NULL,
    room_type VARCHAR(40) NOT NULL,
    capacity INT NOT NULL,
    fee_per_period DECIMAL(19,2) NOT NULL DEFAULT 0,
    currency CHAR(3) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_residence_rooms PRIMARY KEY (id),
    CONSTRAINT uq_residence_rooms_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_residence_rooms_number UNIQUE (institution_id, residence_id, room_number),
    CONSTRAINT fk_residence_rooms_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_residence_rooms_residence FOREIGN KEY (institution_id, residence_id)
        REFERENCES residences (institution_id, id),
    CONSTRAINT ck_residence_rooms_capacity CHECK (capacity > 0),
    CONSTRAINT ck_residence_rooms_fee CHECK (fee_per_period >= 0)
);

CREATE TABLE accommodation_applications (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    reference VARCHAR(40) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    preferred_residence_id CHAR(36),
    request_note VARCHAR(2000) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    decision_note VARCHAR(1000),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by CHAR(36),
    reviewed_at TIMESTAMP,
    CONSTRAINT pk_accommodation_applications PRIMARY KEY (id),
    CONSTRAINT uq_accommodation_applications_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_accommodation_applications_reference UNIQUE (institution_id, reference),
    CONSTRAINT uq_accommodation_applications_student_period UNIQUE (institution_id, student_id, academic_period_id),
    CONSTRAINT fk_accommodation_applications_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_accommodation_applications_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_accommodation_applications_period FOREIGN KEY (institution_id, academic_period_id)
        REFERENCES academic_periods (institution_id, id),
    CONSTRAINT fk_accommodation_applications_preference FOREIGN KEY (institution_id, preferred_residence_id)
        REFERENCES residences (institution_id, id),
    CONSTRAINT fk_accommodation_applications_reviewer FOREIGN KEY (institution_id, reviewed_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE TABLE room_allocations (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    application_id CHAR(36) NOT NULL,
    room_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'RESERVED',
    allocated_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_room_allocations PRIMARY KEY (id),
    CONSTRAINT uq_room_allocations_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT uq_room_allocations_application UNIQUE (institution_id, application_id),
    CONSTRAINT uq_room_allocations_student_period UNIQUE (institution_id, student_id, academic_period_id),
    CONSTRAINT fk_room_allocations_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_room_allocations_application FOREIGN KEY (institution_id, application_id)
        REFERENCES accommodation_applications (institution_id, id),
    CONSTRAINT fk_room_allocations_room FOREIGN KEY (institution_id, room_id)
        REFERENCES residence_rooms (institution_id, id),
    CONSTRAINT fk_room_allocations_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id),
    CONSTRAINT fk_room_allocations_period FOREIGN KEY (institution_id, academic_period_id)
        REFERENCES academic_periods (institution_id, id),
    CONSTRAINT fk_room_allocations_creator FOREIGN KEY (institution_id, allocated_by)
        REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_room_allocations_dates CHECK (check_out_date >= check_in_date)
);

CREATE TABLE accommodation_maintenance (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    room_id CHAR(36) NOT NULL,
    title VARCHAR(180) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    priority VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    reported_by CHAR(36) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolution_note VARCHAR(1000),
    resolved_at TIMESTAMP,
    CONSTRAINT pk_accommodation_maintenance PRIMARY KEY (id),
    CONSTRAINT uq_accommodation_maintenance_tenant_id UNIQUE (institution_id, id),
    CONSTRAINT fk_accommodation_maintenance_institution FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_accommodation_maintenance_room FOREIGN KEY (institution_id, room_id)
        REFERENCES residence_rooms (institution_id, id),
    CONSTRAINT fk_accommodation_maintenance_reporter FOREIGN KEY (institution_id, reported_by)
        REFERENCES user_accounts (institution_id, id)
);

CREATE INDEX ix_residence_rooms_available ON residence_rooms (institution_id, residence_id, active);
CREATE INDEX ix_accommodation_applications_queue ON accommodation_applications (institution_id, status, created_at);
CREATE INDEX ix_room_allocations_occupancy ON room_allocations (institution_id, room_id, status);
CREATE INDEX ix_accommodation_maintenance_queue ON accommodation_maintenance (institution_id, status, priority);
