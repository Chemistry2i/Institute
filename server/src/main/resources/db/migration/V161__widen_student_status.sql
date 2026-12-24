ALTER TABLE students MODIFY status VARCHAR(32) NOT NULL;
ALTER TABLE student_status_history MODIFY previous_status VARCHAR(32) NULL, MODIFY new_status VARCHAR(32) NOT NULL;
ALTER TABLE staff_status_history MODIFY previous_status VARCHAR(32) NULL, MODIFY new_status VARCHAR(32) NOT NULL;
