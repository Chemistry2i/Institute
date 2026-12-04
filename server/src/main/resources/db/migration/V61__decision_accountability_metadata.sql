ALTER TABLE course_results ADD COLUMN moderation_approved BOOLEAN NULL;
ALTER TABLE course_results ADD COLUMN moderation_note VARCHAR(500) NULL;
ALTER TABLE course_results ADD COLUMN approval_note VARCHAR(500) NULL;

ALTER TABLE finance_adjustments ADD COLUMN reviewed_by CHAR(36) NULL;
ALTER TABLE finance_adjustments ADD COLUMN decision_note VARCHAR(500) NULL;
ALTER TABLE refund_requests ADD COLUMN reviewed_by CHAR(36) NULL;
ALTER TABLE refund_requests ADD COLUMN decision_note VARCHAR(500) NULL;

ALTER TABLE course_results
    ADD CONSTRAINT fk_course_results_moderator
        FOREIGN KEY (institution_id, moderated_by) REFERENCES user_accounts (institution_id, id);
ALTER TABLE course_results
    ADD CONSTRAINT fk_course_results_approver
        FOREIGN KEY (institution_id, approved_by) REFERENCES user_accounts (institution_id, id);
ALTER TABLE result_corrections
    ADD CONSTRAINT fk_result_corrections_reviewer
        FOREIGN KEY (institution_id, reviewed_by) REFERENCES user_accounts (institution_id, id);
ALTER TABLE attendance_corrections
    ADD CONSTRAINT fk_attendance_corrections_reviewer
        FOREIGN KEY (institution_id, reviewed_by) REFERENCES user_accounts (institution_id, id);
ALTER TABLE finance_adjustments
    ADD CONSTRAINT fk_finance_adjustments_reviewer
        FOREIGN KEY (institution_id, reviewed_by) REFERENCES user_accounts (institution_id, id);
ALTER TABLE refund_requests
    ADD CONSTRAINT fk_refund_requests_reviewer
        FOREIGN KEY (institution_id, reviewed_by) REFERENCES user_accounts (institution_id, id);
