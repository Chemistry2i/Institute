ALTER TABLE staff_leadership_appointments
    ADD COLUMN programme_id CHAR(36) NULL,
    ADD CONSTRAINT fk_staff_leadership_appointments_programme
        FOREIGN KEY (institution_id, programme_id) REFERENCES programmes (institution_id, id),
    DROP CHECK ck_staff_leadership_appointment_scope,
    ADD CONSTRAINT ck_staff_leadership_appointment_scope CHECK (
        (position IN ('DEAN_OF_FACULTY', 'DEPUTY_DEAN')
            AND academic_unit_id IS NOT NULL AND programme_id IS NULL AND campus_id IS NULL)
        OR (position = 'HEAD_OF_DEPARTMENT'
            AND academic_unit_id IS NOT NULL AND programme_id IS NULL AND campus_id IS NULL)
        OR (position = 'PROGRAMME_COORDINATOR'
            AND academic_unit_id IS NULL AND programme_id IS NOT NULL AND campus_id IS NULL)
        OR (position IN ('EXAMINATION_COORDINATOR', 'TIMETABLE_COORDINATOR')
            AND ((academic_unit_id IS NOT NULL AND programme_id IS NULL AND campus_id IS NULL)
                OR (academic_unit_id IS NULL AND programme_id IS NOT NULL AND campus_id IS NULL)))
        OR (position = 'DEAN_OF_STUDENTS'
            AND academic_unit_id IS NULL AND programme_id IS NULL)
    );
