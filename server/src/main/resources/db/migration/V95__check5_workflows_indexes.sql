CREATE INDEX ix_course_exemptions_student ON course_exemptions (institution_id, student_id);
CREATE INDEX ix_results_remark_student ON results_remark_requests (institution_id, student_id, status);
CREATE INDEX ix_academic_improvement_student ON academic_improvement_plans (institution_id, student_id, status);
CREATE INDEX ix_discontinuation_student ON discontinuation_records (institution_id, student_id, status);
CREATE INDEX ix_student_return_student ON student_return_requests (institution_id, student_id, status);

CREATE INDEX ix_disciplinary_evidence_case ON disciplinary_evidence (institution_id, disciplinary_case_id);
CREATE INDEX ix_disciplinary_hearings_case ON disciplinary_hearings (institution_id, disciplinary_case_id, status);
CREATE INDEX ix_disciplinary_decisions_case ON disciplinary_decisions (institution_id, disciplinary_case_id);
CREATE INDEX ix_complaint_assignments_complainant ON complaint_assignments (institution_id, complaint_id, status);
CREATE INDEX ix_complaint_resolutions_complainant ON complaint_resolutions (institution_id, complaint_id, status);

CREATE INDEX ix_payment_reconciliation_batch_status ON payment_reconciliation_batches (institution_id, status);
CREATE INDEX ix_payment_reconciliation_item_status ON payment_reconciliation_items (institution_id, batch_id, status);
CREATE INDEX ix_financial_adjustment_status ON financial_adjustment_requests (institution_id, student_id, status);
CREATE INDEX ix_refund_transaction_status ON refund_transactions (institution_id, refund_request_id, status);
CREATE INDEX ix_budget_allocation_status ON budget_allocations (institution_id, budget_id, status);
CREATE INDEX ix_budget_revision_budget ON budget_revisions (institution_id, budget_id);
CREATE INDEX ix_purchase_request_status ON purchase_requests (institution_id, status);
CREATE INDEX ix_procurement_plan_status ON procurement_plans (institution_id, status);
CREATE INDEX ix_supplier_quotation_status ON supplier_quotations (institution_id, status);
CREATE INDEX ix_supplier_payment_status ON supplier_payments (institution_id, status);
CREATE INDEX ix_payroll_period_status ON payroll_periods (institution_id, status);
CREATE INDEX ix_payroll_record_status ON payroll_records (institution_id, payroll_period_id, status);
CREATE INDEX ix_payroll_approval_period ON payroll_approvals (institution_id, payroll_period_id, decision);

CREATE INDEX ix_staff_promotion_status ON staff_promotion_requests (institution_id, staff_id, status);
CREATE INDEX ix_staff_transfer_status ON staff_transfer_requests (institution_id, staff_id, status);
CREATE INDEX ix_staff_training_request_status ON staff_training_requests (institution_id, staff_id, status);
CREATE INDEX ix_staff_training_record_status ON staff_training_records (institution_id, staff_id, status);

CREATE INDEX ix_exam_paper_version_paper ON examination_paper_versions (institution_id, examination_paper_id);
CREATE INDEX ix_exam_moderation_paper ON examination_moderations (institution_id, examination_paper_id, status);
CREATE INDEX ix_exam_venue_status ON examination_venues (institution_id, status);
CREATE INDEX ix_invigilation_assignment_exam ON invigilation_assignments (institution_id, examination_timetable_id, status);
CREATE INDEX ix_invigilation_report_exam ON invigilation_reports (institution_id, examination_timetable_id, status);
CREATE INDEX ix_qa_review_status ON quality_assurance_reviews (institution_id, status);
CREATE INDEX ix_qa_finding_status ON quality_assurance_findings (institution_id, review_id, status);
CREATE INDEX ix_corrective_action_status ON corrective_action_plans (institution_id, finding_id, status);
CREATE INDEX ix_accreditation_review_status ON accreditation_reviews (institution_id, programme_id, status);

CREATE INDEX ix_research_proposal_status ON research_proposals (institution_id, status);
CREATE INDEX ix_research_team_project ON research_team_members (institution_id, research_project_id);
CREATE INDEX ix_research_supervisor_project ON research_supervisors (institution_id, research_project_id);
CREATE INDEX ix_research_ethics_project ON research_ethics_approvals (institution_id, research_project_id);
CREATE INDEX ix_research_expenditure_project ON research_expenditure (institution_id, research_project_id);
CREATE INDEX ix_research_progress_project ON research_progress_reports (institution_id, research_project_id, status);

CREATE INDEX ix_meeting_agenda_meeting ON meeting_agendas (institution_id, meeting_id);
CREATE INDEX ix_meeting_attendees_meeting ON meeting_attendees (institution_id, meeting_id);
CREATE INDEX ix_meeting_minutes_meeting ON meeting_minutes (institution_id, meeting_id);
CREATE INDEX ix_meeting_resolution_meeting ON meeting_resolutions (institution_id, meeting_id, status);
CREATE INDEX ix_meeting_action_meeting ON meeting_action_items (institution_id, meeting_id, status);
CREATE INDEX ix_policy_version_policy ON policy_versions (institution_id, policy_id, status);
CREATE INDEX ix_risk_mitigation_risk ON risk_mitigation_actions (institution_id, risk_register_id, status);
CREATE INDEX ix_compliance_review_status ON compliance_reviews (institution_id, status);
CREATE INDEX ix_audit_finding_status ON audit_findings (institution_id, status);
CREATE INDEX ix_integration_log_status ON integration_logs (institution_id, status, occurred_at);
CREATE INDEX ix_asset_assignment_status ON asset_assignments (institution_id, asset_id, status);

CREATE INDEX ix_application_acknowledgement_applicant ON application_acknowledgements (institution_id, applicant_id);
CREATE INDEX ix_admission_letter_application ON admission_letters (institution_id, application_id);
CREATE INDEX ix_fee_assessment_document_assessment ON fee_assessment_documents (institution_id, assessment_id);
CREATE INDEX ix_student_invoice_document_invoice ON student_invoice_documents (institution_id, invoice_id);
CREATE INDEX ix_payment_receipt_document_payment ON payment_receipt_documents (institution_id, payment_id);
CREATE INDEX ix_financial_statement_document_student ON financial_statement_documents (institution_id, student_id);
CREATE INDEX ix_exam_permit_document_permit ON examination_permit_documents (institution_id, permit_id);
