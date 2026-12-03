ALTER TABLE campuses
    ADD CONSTRAINT uq_campuses_institution_id UNIQUE (institution_id, id);

CREATE TABLE staff_leadership_appointments (
    id CHAR(36) NOT NULL,
    institution_id CHAR(36) NOT NULL,
    account_id CHAR(36) NOT NULL,
    position VARCHAR(32) NOT NULL,
    academic_unit_id CHAR(36) NULL,
    campus_id CHAR(36) NULL,
    starts_on DATE NOT NULL,
    ends_on DATE NULL,
    acting BOOLEAN NOT NULL DEFAULT FALSE,
    appointment_reason VARCHAR(500) NOT NULL,
    appointment_reference VARCHAR(100) NULL,
    appointed_by CHAR(36) NOT NULL,
    appointed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_by CHAR(36) NULL,
    ended_at TIMESTAMP NULL,
    end_reason VARCHAR(500) NULL,
    CONSTRAINT pk_staff_leadership_appointments PRIMARY KEY (id),
    CONSTRAINT uq_staff_leadership_appointments_tenant UNIQUE (institution_id, id),
    CONSTRAINT fk_staff_leadership_appointments_institution
        FOREIGN KEY (institution_id) REFERENCES institutions (id),
    CONSTRAINT fk_staff_leadership_appointments_staff
        FOREIGN KEY (institution_id, account_id) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_staff_leadership_appointments_unit
        FOREIGN KEY (institution_id, academic_unit_id) REFERENCES academic_units (institution_id, id),
    CONSTRAINT fk_staff_leadership_appointments_campus
        FOREIGN KEY (institution_id, campus_id) REFERENCES campuses (institution_id, id),
    CONSTRAINT fk_staff_leadership_appointments_appointer
        FOREIGN KEY (institution_id, appointed_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT fk_staff_leadership_appointments_ender
        FOREIGN KEY (institution_id, ended_by) REFERENCES user_accounts (institution_id, id),
    CONSTRAINT ck_staff_leadership_appointment_scope CHECK (
        (position = 'DEAN_OF_FACULTY' AND academic_unit_id IS NOT NULL AND campus_id IS NULL)
        OR (position = 'HEAD_OF_DEPARTMENT' AND academic_unit_id IS NOT NULL AND campus_id IS NULL)
        OR (position = 'DEAN_OF_STUDENTS' AND academic_unit_id IS NULL)
    ),
    CONSTRAINT ck_staff_leadership_appointment_dates CHECK (
        ends_on IS NULL OR ends_on >= starts_on
    ),
    CONSTRAINT ck_staff_leadership_appointment_ending CHECK (
        (ended_by IS NULL AND ended_at IS NULL AND end_reason IS NULL)
        OR (ended_by IS NOT NULL AND ended_at IS NOT NULL AND end_reason IS NOT NULL)
    )
);

CREATE INDEX ix_staff_leadership_appointments_staff
    ON staff_leadership_appointments (institution_id, account_id, starts_on);
