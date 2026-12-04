-- V70: Seed branded Official Admission Application Form template into document_templates

INSERT IGNORE INTO document_templates (
    id, institution_id, template_key, version, name, document_title,
    institution_name, institution_address, logo_url, header_text,
    body_text, signature_label, footer_text, status
)
SELECT
    UUID(),
    inst.id,
    'APPLICATION_FORM',
    1,
    'Admission Application Form',
    'OFFICIAL ADMISSION APPLICATION FORM',
    inst.name,
    inst.address,
    NULL,
    'OFFICE OF ADMISSIONS · OFFICIAL APPLICATION RECORD',
    CONCAT(
        'Application Reference: {{applicationReference}}\n',
        'Applicant Name: {{applicantName}}\n',
        'Intake & Study Mode: {{intake}} ({{studyMode}})\n',
        'Programme Choices: {{programmeChoices}}\n',
        'Current Stage: {{stage}}\n\n',
        'This document is a system-generated copy of the official admission application ',
        'submitted to ', inst.name, ' and stored in the Admissions Registry.'
    ),
    'Applicant / Admissions Registrar',
    'Official admissions record · Reference {{applicationReference}} · Regenerable from system.',
    'PUBLISHED'
FROM institutions inst;
