ALTER TABLE admission_programme_choices ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE admission_intake_capacities ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE admission_academic_results ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE admission_documents ADD COLUMN institution_id CHAR(36) NULL;
ALTER TABLE admission_history ADD COLUMN institution_id CHAR(36) NULL;

UPDATE admission_programme_choices choice
JOIN admission_applications application ON application.id = choice.application_id
SET choice.institution_id = application.institution_id
WHERE choice.institution_id IS NULL;

UPDATE admission_intake_capacities capacity
JOIN admission_intakes intake ON intake.id = capacity.intake_id
SET capacity.institution_id = intake.institution_id
WHERE capacity.institution_id IS NULL;

UPDATE admission_academic_results result
JOIN admission_applications application ON application.id = result.application_id
SET result.institution_id = application.institution_id
WHERE result.institution_id IS NULL;

UPDATE admission_documents document
JOIN admission_applications application ON application.id = document.application_id
SET document.institution_id = application.institution_id
WHERE document.institution_id IS NULL;

UPDATE admission_history history
JOIN admission_applications application ON application.id = history.application_id
SET history.institution_id = application.institution_id
WHERE history.institution_id IS NULL;

ALTER TABLE admission_programme_choices MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE admission_intake_capacities MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE admission_academic_results MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE admission_documents MODIFY institution_id CHAR(36) NOT NULL;
ALTER TABLE admission_history MODIFY institution_id CHAR(36) NOT NULL;

ALTER TABLE programmes ADD CONSTRAINT uq_programmes_institution_id UNIQUE (institution_id, id);
ALTER TABLE students ADD CONSTRAINT uq_students_institution_id UNIQUE (institution_id, id);
ALTER TABLE course_units ADD CONSTRAINT uq_course_units_institution_id UNIQUE (institution_id, id);
ALTER TABLE academic_periods ADD CONSTRAINT uq_academic_periods_institution_id UNIQUE (institution_id, id);
ALTER TABLE admission_applications ADD CONSTRAINT uq_admission_applications_institution_id UNIQUE (institution_id, id);
ALTER TABLE admission_intakes ADD CONSTRAINT uq_admission_intakes_institution_id UNIQUE (institution_id, id);
ALTER TABLE user_accounts ADD CONSTRAINT uq_user_accounts_institution_id UNIQUE (institution_id, id);

ALTER TABLE course_units
    ADD CONSTRAINT fk_course_units_programme_tenant
    FOREIGN KEY (institution_id, programme_id) REFERENCES programmes (institution_id, id);
ALTER TABLE students
    ADD CONSTRAINT fk_students_programme_tenant
    FOREIGN KEY (institution_id, programme_id) REFERENCES programmes (institution_id, id);
ALTER TABLE course_registrations
    ADD CONSTRAINT fk_course_registrations_student_tenant
    FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id);
ALTER TABLE course_registrations
    ADD CONSTRAINT fk_course_registrations_course_tenant
    FOREIGN KEY (institution_id, course_unit_id) REFERENCES course_units (institution_id, id);
ALTER TABLE course_registrations
    ADD CONSTRAINT fk_course_registrations_period_tenant
    FOREIGN KEY (institution_id, academic_period_id) REFERENCES academic_periods (institution_id, id);
ALTER TABLE admission_applications
    ADD CONSTRAINT fk_admission_applications_student_tenant
    FOREIGN KEY (institution_id, student_id) REFERENCES students (institution_id, id);

ALTER TABLE admission_programme_choices
    ADD CONSTRAINT fk_admission_choices_application_tenant
    FOREIGN KEY (institution_id, application_id) REFERENCES admission_applications (institution_id, id);
ALTER TABLE admission_programme_choices
    ADD CONSTRAINT fk_admission_choices_programme_tenant
    FOREIGN KEY (institution_id, programme_id) REFERENCES programmes (institution_id, id);
ALTER TABLE admission_intake_capacities
    ADD CONSTRAINT fk_admission_capacities_intake_tenant
    FOREIGN KEY (institution_id, intake_id) REFERENCES admission_intakes (institution_id, id);
ALTER TABLE admission_intake_capacities
    ADD CONSTRAINT fk_admission_capacities_programme_tenant
    FOREIGN KEY (institution_id, programme_id) REFERENCES programmes (institution_id, id);
ALTER TABLE admission_academic_results
    ADD CONSTRAINT fk_admission_results_application_tenant
    FOREIGN KEY (institution_id, application_id) REFERENCES admission_applications (institution_id, id);
ALTER TABLE admission_documents
    ADD CONSTRAINT fk_admission_documents_application_tenant
    FOREIGN KEY (institution_id, application_id) REFERENCES admission_applications (institution_id, id);
ALTER TABLE admission_history
    ADD CONSTRAINT fk_admission_history_application_tenant
    FOREIGN KEY (institution_id, application_id) REFERENCES admission_applications (institution_id, id);
ALTER TABLE admission_history
    ADD CONSTRAINT fk_admission_history_actor_tenant
    FOREIGN KEY (institution_id, actor_user_id) REFERENCES user_accounts (institution_id, id);
ALTER TABLE audit_events
    ADD CONSTRAINT fk_audit_events_actor_tenant
    FOREIGN KEY (institution_id, actor_user_id) REFERENCES user_accounts (institution_id, id);

CREATE INDEX ix_admission_programme_choices_institution ON admission_programme_choices (institution_id);
CREATE INDEX ix_admission_intake_capacities_institution ON admission_intake_capacities (institution_id);
CREATE INDEX ix_admission_academic_results_institution ON admission_academic_results (institution_id);
CREATE INDEX ix_admission_documents_institution ON admission_documents (institution_id);
CREATE INDEX ix_admission_history_institution ON admission_history (institution_id);
