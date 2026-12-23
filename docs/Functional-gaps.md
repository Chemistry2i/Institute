# Functional Reference Gap Tracker

Derived from `docs/Functional-reference.txt`. Mark complete only after UI uses server data, enforces permissions, handles loading/empty/error states, and is backed by tests.

## Missing modules / roles

- [ ] Human Resources module (HR Director/Officer): staff records, recruitment, contracts, leave, performance, training, payroll summaries
- [ ] Central Registry / Correspondence Management: incoming/outgoing, reference numbers, routing, dispatch, archive retrieval
- [ ] Governance module (University Secretary): council/committee meetings, agendas, minutes, resolutions, official correspondence
- [ ] Alumni portal backend + frontend (graduation details, events, mentorship, tracer studies) — verify full lifecycle
- [ ] Parent/Guardian/Sponsor portal consent-scoped access — verify full implementation
- [ ] Research Management full lifecycle (beyond internship placement)
- [ ] Quality Assurance accreditation/compliance tracking (beyond evaluations)
- [ ] Procurement & Stores full workflow verification
- [ ] Student Welfare full case management verification (counselling, complaints, disciplinary)
- [ ] Multi-VC / Deputy VC portfolios dashboard

## RBAC & scope verification

- [ ] Granular permission naming consistency (module.resource.action) across all modules
- [ ] Organizational scope enforcement (campus/faculty/department/programme) for every role
- [ ] Shared workflow engine usage across all approval processes
- [ ] Multi-role account permission merging with correct scope

## Dashboards

- [ ] Role-specific dashboards for all 20+ roles (no aggregate substitution)
- [ ] Vice Chancellor / DVC / University Secretary dashboards

## Security & audit

- [ ] MFA for privileged accounts
- [ ] Secure session management completeness
- [ ] Audit trail completeness for all sensitive operations
