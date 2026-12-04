-- V71: Seed remaining CHECK2.md document templates & create registration_periods table

CREATE TABLE IF NOT EXISTS registration_periods (
    id CHAR(36) PRIMARY KEY,
    institution_id CHAR(36) NOT NULL,
    academic_period_id CHAR(36) NOT NULL,
    period_label VARCHAR(120) NOT NULL,
    opens_on DATE NOT NULL,
    closes_on DATE NOT NULL,
    late_closes_on DATE NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_reg_periods_inst_period (institution_id, academic_period_id)
);

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT UUID(), inst.id, 'ADMISSION_LETTER', 1, 'Admission Letter', 'OFFICIAL ADMISSION OFFER LETTER',
    inst.name, inst.address, NULL, 'OFFICE OF ADMISSIONS · ADMISSION OFFER',
    CONCAT('Dear {{studentName}},\n\nCongratulations! You have been offered admission to ', inst.name,
        ' (Reference: {{studentNumber}}).\n\nIssued on: {{issuedDate}}\nDocument Reference: {{documentReference}}'),
    'Admissions Registrar', 'Verify authenticity using reference {{documentReference}} · Official admissions record.', 'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT UUID(), inst.id, 'FEE_ASSESSMENT', 1, 'Student Fee Assessment', 'OFFICIAL STUDENT FEE ASSESSMENT',
    inst.name, inst.address, NULL, 'OFFICE OF THE BURSAR · STUDENT FEE ASSESSMENT',
    CONCAT('Student: {{studentName}} ({{studentNumber}})\n\nThis document summarizes the assessed tuition, ',
        'functional fees, prior balance, and scholarship waivers for the academic period.\n\n',
        'Issued on: {{issuedDate}}\nDocument Reference: {{documentReference}}'),
    'University Bursar', 'Verify authenticity using reference {{documentReference}} · Student Finance Office.', 'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT UUID(), inst.id, 'PAYMENT_RECEIPT', 1, 'Payment Receipt', 'OFFICIAL PAYMENT RECEIPT',
    inst.name, inst.address, NULL, 'OFFICE OF THE BURSAR · OFFICIAL RECEIPT',
    CONCAT('Received from {{studentName}} (Student Number: {{studentNumber}}).\n\n',
        'Payment has been verified and posted to the student finance ledger.\n\n',
        'Issued on: {{issuedDate}}\nDocument Reference: {{documentReference}}'),
    'Cashier / Bursar', 'Verify authenticity using reference {{documentReference}} · Official receipt.', 'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT UUID(), inst.id, 'FINANCIAL_STATEMENT', 1, 'Financial Statement', 'STUDENT FINANCIAL ACCOUNT STATEMENT',
    inst.name, inst.address, NULL, 'OFFICE OF THE BURSAR · ACCOUNT STATEMENT',
    CONCAT('Account Holder: {{studentName}} (Student Number: {{studentNumber}}).\n\n',
        'This statement reflects all posted invoices, verified payments, adjustments, and current balance.\n\n',
        'Issued on: {{issuedDate}}\nDocument Reference: {{documentReference}}'),
    'University Bursar', 'Verify authenticity using reference {{documentReference}} · Student Finance Ledger.', 'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT UUID(), inst.id, 'RESULTS_SLIP', 1, 'Provisional Results Slip', 'PROVISIONAL SEMESTER RESULTS SLIP',
    inst.name, inst.address, NULL, 'OFFICE OF THE ACADEMIC REGISTRAR · EXAMINATIONS',
    CONCAT('Candidate: {{studentName}} (Student Number: {{studentNumber}}).\n\n',
        'This provisional results slip summarizes approved course grades and semester GPA.\n\n',
        'Issued on: {{issuedDate}}\nDocument Reference: {{documentReference}}'),
    'Academic Registrar', 'Verify authenticity using reference {{documentReference}} · Official examination record.', 'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT UUID(), inst.id, 'ACADEMIC_TRANSCRIPT', 1, 'Academic Transcript', 'OFFICIAL ACADEMIC TRANSCRIPT',
    inst.name, inst.address, NULL, 'OFFICE OF THE ACADEMIC REGISTRAR · ACADEMIC TRANSCRIPT',
    CONCAT('Student: {{studentName}} (Student Number: {{studentNumber}}).\n\n',
        'This official transcript certifies the complete academic record and cumulative GPA achieved at ', inst.name, '.\n\n',
        'Issued on: {{issuedDate}}\nDocument Reference: {{documentReference}}'),
    'Academic Registrar', 'Verify authenticity using reference {{documentReference}} · Official institutional transcript.', 'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT UUID(), inst.id, 'COMPLETION_LETTER', 1, 'Completion Letter', 'LETTER OF PROGRAMME COMPLETION',
    inst.name, inst.address, NULL, 'OFFICE OF THE ACADEMIC REGISTRAR · COMPLETION NOTICE',
    CONCAT('This certifies that {{studentName}} (Student Number: {{studentNumber}}) ',
        'has fulfilled all academic requirements for programme completion at ', inst.name, '.\n\n',
        'Issued on: {{issuedDate}}\nDocument Reference: {{documentReference}}'),
    'Academic Registrar', 'Verify authenticity using reference {{documentReference}} · Official registry letter.', 'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT UUID(), inst.id, 'GRADUATION_CLEARANCE', 1, 'Graduation Clearance Certificate', 'OFFICIAL GRADUATION CLEARANCE',
    inst.name, inst.address, NULL, 'SENATE & ACADEMIC REGISTRAR · GRADUATION CLEARANCE',
    CONCAT('Candidate: {{studentName}} (Student Number: {{studentNumber}}).\n\n',
        'All academic, financial, library, and institutional clearances for graduation have been verified.\n\n',
        'Issued on: {{issuedDate}}\nDocument Reference: {{documentReference}}'),
    'Academic Registrar', 'Verify authenticity using reference {{documentReference}} · Graduation Clearance Registry.', 'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT UUID(), inst.id, 'GRADUATION_LETTER', 1, 'Graduation Letter', 'OFFICIAL GRADUATION CONFIRMATION LETTER',
    inst.name, inst.address, NULL, 'OFFICE OF THE ACADEMIC REGISTRAR · GRADUATION',
    CONCAT('This confirms that {{studentName}} (Student Number: {{studentNumber}}) ',
        'has been approved by Senate for graduation from ', inst.name, '.\n\n',
        'Issued on: {{issuedDate}}\nDocument Reference: {{documentReference}}'),
    'Academic Registrar', 'Verify authenticity using reference {{documentReference}} · Official graduation confirmation.', 'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT UUID(), inst.id, 'CERTIFICATE', 1, 'Academic Certificate', 'OFFICIAL ACADEMIC AWARD CERTIFICATE',
    inst.name, inst.address, NULL, 'SENATE CONFERMENT · OFFICIAL CERTIFICATE',
    CONCAT('By authority of Senate, ', inst.name, ' confers this academic award upon ',
        '{{studentName}} (Student Number: {{studentNumber}}).\n\n',
        'Issued on: {{issuedDate}}\nDocument Reference: {{documentReference}}'),
    'Vice Chancellor / Academic Registrar', 'Verify authenticity using reference {{documentReference}} · Award Registry.', 'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT UUID(), inst.id, 'ALUMNI_CONFIRMATION', 1, 'Alumni Confirmation', 'OFFICIAL ALUMNI STATUS CONFIRMATION',
    inst.name, inst.address, NULL, 'ALUMNI RELATIONS & REGISTRY · STATUS CONFIRMATION',
    CONCAT('This confirms that {{studentName}} (Student Number: {{studentNumber}}) ',
        'is a recognized alumnus/alumna in good standing of ', inst.name, '.\n\n',
        'Issued on: {{issuedDate}}\nDocument Reference: {{documentReference}}'),
    'Alumni & Registry Office', 'Verify authenticity using reference {{documentReference}} · Alumni Registry.', 'PUBLISHED'
FROM institutions inst;
