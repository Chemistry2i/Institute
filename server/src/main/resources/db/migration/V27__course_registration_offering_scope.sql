ALTER TABLE course_registrations
    ADD COLUMN offering_id CHAR(36) NULL;

UPDATE course_registrations registration
JOIN students student
    ON student.institution_id = registration.institution_id
   AND student.id = registration.student_id
JOIN course_offerings offering
    ON offering.institution_id = registration.institution_id
   AND offering.course_unit_id = registration.course_unit_id
   AND offering.academic_period_id = registration.academic_period_id
   AND offering.programme_id = student.programme_id
   AND offering.active = TRUE
SET registration.offering_id = offering.id
WHERE registration.offering_id IS NULL
  AND (
      SELECT COUNT(*)
      FROM course_offerings candidate
      WHERE candidate.institution_id = registration.institution_id
        AND candidate.course_unit_id = registration.course_unit_id
        AND candidate.academic_period_id = registration.academic_period_id
        AND candidate.programme_id = student.programme_id
        AND candidate.active = TRUE
  ) = 1;

ALTER TABLE course_registrations
    ADD CONSTRAINT fk_course_registrations_offering_tenant
        FOREIGN KEY (institution_id, offering_id) REFERENCES course_offerings (institution_id, id);

CREATE INDEX ix_course_registrations_offering
    ON course_registrations (institution_id, offering_id, status);
