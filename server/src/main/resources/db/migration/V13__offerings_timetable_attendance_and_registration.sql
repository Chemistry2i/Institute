ALTER TABLE academic_periods
    ADD COLUMN registration_opens_on DATE NULL,
    ADD COLUMN registration_closes_on DATE NULL;

ALTER TABLE course_registrations
    MODIFY COLUMN status VARCHAR(20) NOT NULL;

CREATE TABLE rooms (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    code VARCHAR(24) NOT NULL,
    name VARCHAR(150) NOT NULL,
    location VARCHAR(200),
    capacity INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT pk_rooms PRIMARY KEY (id),
    CONSTRAINT uq_rooms_tenant_code UNIQUE (institution_id, code),
    CONSTRAINT uq_rooms_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_rooms_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id)
);
CREATE INDEX ix_rooms_tenant_active ON rooms (institution_id, active);

CREATE TABLE course_offerings (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    course_unit_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    programme_id CHAR(36) NOT NULL,
    cohort VARCHAR(100),
    capacity INT NOT NULL,
    assigned_staff_id CHAR(36),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_course_offerings PRIMARY KEY (id),
    CONSTRAINT uq_course_offerings_tenant UNIQUE (institution_id, id),
    CONSTRAINT uq_course_offerings_unique UNIQUE (institution_id, course_unit_id, academic_period_id, cohort),
    CONSTRAINT fk_course_offerings_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_course_offerings_course FOREIGN KEY (institution_id, course_unit_id)
        REFERENCES course_units (institution_id, id),
    CONSTRAINT fk_course_offerings_period FOREIGN KEY (institution_id, academic_period_id)
        REFERENCES academic_periods (institution_id, id),
    CONSTRAINT fk_course_offerings_programme FOREIGN KEY (institution_id, programme_id)
        REFERENCES programmes (institution_id, id)
);

CREATE INDEX ix_course_offerings_tenant_period ON course_offerings (institution_id, academic_period_id, active);

CREATE TABLE teaching_sessions (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    offering_id CHAR(36) NOT NULL,
    room_id CHAR(36) NOT NULL,
    lecturer_id CHAR(36),
    session_date DATE NOT NULL,
    starts_at TIME NOT NULL,
    ends_at TIME NOT NULL,
    session_type VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',
    CONSTRAINT pk_teaching_sessions PRIMARY KEY (id),
    CONSTRAINT uq_teaching_sessions_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_teaching_sessions_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_teaching_sessions_offering FOREIGN KEY (institution_id, offering_id)
        REFERENCES course_offerings (institution_id, id),
    CONSTRAINT fk_teaching_sessions_room FOREIGN KEY (institution_id, room_id)
        REFERENCES rooms (institution_id, id)
);
CREATE INDEX ix_teaching_sessions_schedule ON teaching_sessions (institution_id, session_date, starts_at);

CREATE TABLE attendance_records (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    teaching_session_id CHAR(36) NOT NULL,
    student_id CHAR(36) NOT NULL,
    status VARCHAR(20) NOT NULL,
    recorded_by CHAR(36),
    recorded_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_attendance_records PRIMARY KEY (id),
    CONSTRAINT uq_attendance_student_session UNIQUE (institution_id, teaching_session_id, student_id),
    CONSTRAINT fk_attendance_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_attendance_session FOREIGN KEY (institution_id, teaching_session_id)
        REFERENCES teaching_sessions (institution_id, id),
    CONSTRAINT fk_attendance_student FOREIGN KEY (institution_id, student_id)
        REFERENCES students (institution_id, id)
);

CREATE TABLE attendance_corrections (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    attendance_record_id CHAR(36) NOT NULL,
    requested_status VARCHAR(20) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    requested_by CHAR(36),
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reviewed_by CHAR(36),
    reviewed_at TIMESTAMP NULL,
    review_note VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_attendance_corrections PRIMARY KEY (id),
    CONSTRAINT fk_attendance_corrections_tenant FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_attendance_corrections_record FOREIGN KEY (institution_id, attendance_record_id)
        REFERENCES attendance_records (institution_id, id)
);
