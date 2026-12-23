# TIMS Gap Analysis — Functional Reference vs Implementation

## Modules present (backend + frontend)
Admissions, Student, Academic, Registration, Teaching, Examinations, Results, Finance, Library, Staff, Institution, Accommodation, Quality, Internship/Research, Governance, Audit, Reports, Notifications, Documents, Communications, Security, Lifecycle, StudentWorkflows, Procurement, Operations, Enterprise, Scholarship, Learning.

## Modules/areas missing or partial vs Functional Reference
- Human Resources full module (HR Director/Officer roles, contracts, leave, payroll, recruitment, performance, training) — only StaffManagement exists.
- Central Registry / Correspondence Management (incoming/outgoing, reference numbers, routing, dispatch) — not implemented.
- Governance (University Secretary): council/committee meetings, minutes, agendas, resolutions tracking — governance package exists but scope unclear.
- Procurement & Stores partially (packages exist) — verify full workflow.
- Student Welfare (counselling, complaints, disciplinary) — Welfare package exists but verify.
- Alumni portal — AlumniSelfServicePage exists; verify backend.
- Parent/Guardian/Sponsor portal — GuardianPortalPage exists; verify consent-scoped access.
- Research Management — internship package; verify full research lifecycle.
- Quality Assurance — exists; verify accreditation/compliance tracking.

## RBAC / Roles
- Multi-role assignment supported via user_role_assignments (identity package).
- Organizational scope (campus/faculty/department/programme) partially.
- Granular permissions module.resource.action — verify naming consistency.
- Approval workflows shared engine — workflow packages present; verify all modules use it.

## Dashboards
- Role-specific dashboards partially; aggregate institutional report must not substitute for actor-scoped metrics (per REMAINING_WORK).

## Security & Audit
- Audit logs, MFA for privileged accounts, secure session management — verify completeness.

## Recommendation
Track each gap in REMAINING_WORK.md; implement missing modules (HR, Central Registry) next.
