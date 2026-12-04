-- V68: Seed branded Proof of Enrolment, Registration Confirmation, and Examination Permit templates

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT
    UUID(),
    inst.id,
    'PROOF_OF_ENROLMENT',
    1,
    'Proof of Enrolment',
    'OFFICIAL PROOF OF ENROLMENT',
    inst.name,
    inst.address,
    NULL,
    'OFFICE OF THE ACADEMIC REGISTRAR · OFFICIAL ENROLMENT CONFIRMATION',
    CONCAT(
        'This is to certify that {{studentName}} (Student Number: {{studentNumber}}) ',
        'is a formally enrolled and active student of ', inst.name, '.\n\n',
        'Enrolment verification, identity checks, and initial institutional requirements ',
        'have been completed and recorded in the Academic Registry.\n\n',
        'Issued on: {{issuedDate}}\n',
        'Document Reference: {{documentReference}}'
    ),
    'Academic Registrar',
    'Verify authenticity using reference {{documentReference}} · Official institutional record.',
    'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT
    UUID(),
    inst.id,
    'REGISTRATION_CONFIRMATION',
    1,
    'Semester Registration Confirmation',
    'SEMESTER REGISTRATION CONFIRMATION SLIP',
    inst.name,
    inst.address,
    NULL,
    'OFFICE OF THE ACADEMIC REGISTRAR · SEMESTER & COURSE REGISTRATION',
    CONCAT(
        'This confirms that {{studentName}} (Student Number: {{studentNumber}}) ',
        'has satisfied both academic eligibility and financial clearance policies ',
        'and is officially registered for the current academic period at ', inst.name, '.\n\n',
        'Issued on: {{issuedDate}}\n',
        'Registration Document Reference: {{documentReference}}'
    ),
    'Registry Officer / Academic Registrar',
    'Keep this slip for academic and examination verification · Reference {{documentReference}}',
    'PUBLISHED'
FROM institutions inst;

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT
    UUID(),
    inst.id,
    'EXAMINATION_PERMIT',
    1,
    'Examination Permit',
    'OFFICIAL EXAMINATION PERMIT',
    inst.name,
    inst.address,
    NULL,
    'EXAMINATIONS OFFICE · CANDIDATE ENTRY & CLEARANCE PERMIT',
    CONCAT(
        'Candidate Name: {{studentName}}\n',
        'Student Number: {{studentNumber}}\n',
        'Institution: ', inst.name, '\n\n',
        'The candidate named above has met the configured academic registration and ',
        'financial eligibility requirements for the scheduled examination session.\n\n',
        'Issued on: {{issuedDate}}\n',
        'Permit Verification Reference: {{documentReference}}'
    ),
    'Examinations Officer',
    'Present this permit with Student ID at the examination venue · Verify {{documentReference}}',
    'PUBLISHED'
FROM institutions inst;
