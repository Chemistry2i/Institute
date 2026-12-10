# CHECK6 — Frontend / Backend Capability Gap Audit

## Purpose and scope

This is a source-level snapshot of frontend/backend alignment at the repository
state reviewed for CHECK6. It focuses on API routes exposed by backend controllers,
frontend API-client references, and whether relevant screens are mounted from the
application router. It does not claim exhaustive parity for every entity or workflow.

## Implementation update — 2026-12-10

The actionable CHECK6 gaps have now been wired to the existing backend contracts:

- Accounting reference data is available at `/enterprise/finance`, including
  general-ledger account listing/creation and dated FX-rate listing/creation.
- Convocation planning and operations are available at `/enterprise/convocations`,
  including candidate allocation, guest tickets, seat assignment, gown issue/return,
  ticket lookup/check-in, and attendee status.
- Anonymous examination script issue and marking are available at
  `/enterprise/exam-scripts`. The register intentionally does not display candidate
  identity beside script codes.
- Regulatory exports are available at `/enterprise/regulatory-exports`, including
  all supported pack types, period/programme/currency/intake/date filters, CSV
  download, and export history. Successful generated exports are persisted by the
  backend download endpoint; manually imported export metadata can also be recorded.
- Extended panel recruitment is available at `/enterprise/recruitment`, including
  enterprise job postings, applicant tracking, interview and panel scoring, panel
  notes, hiring decisions, and conversion of a hired applicant into a staff account.
- These workspaces are routed and linked from the Enterprise operations navigation.
  Recruitment is linked from Staff & HR, accounting references from Finance,
  convocation operations from Graduation, and anonymous scripts from Examinations,
  so these role-specific workflows do not depend on Reports access. Pages and
  actions are gated by frontend role permissions and the backend enforces its own
  endpoint authorities. Backend authorities and bootstrap role grants were aligned
  for alumni creation, examination scripts, and regulatory export records; the
  Examination Officer also has read access to academic periods and courses required
  by the script-issue form.

For overlapping domains, the established APIs remain canonical for their main
workflows: `/staff-hiring` for vacancies, candidate applications, offers, and
acceptance; `/learning` for course-aligned assignments, submissions, and grading;
and `/graduation` for alumni profiles and engagement. The additional Enterprise
recruitment workspace is limited to the distinct panel-scoring and direct
hire-to-staff conversion contract; it does not replace the staff-hiring lifecycle.
The reduced Enterprise LMS and alumni APIs remain unused because the canonical
workspaces provide complete, richer workflows, and duplicating their records would
create competing sources of truth.

The local-storage student and generic-module preview implementations remain
unmounted legacy code; they were not replaced or represented as live workflows.
Builds and tests were intentionally not run.

The comparison deliberately distinguishes:

- a backend endpoint family with no direct frontend integration;
- a similar feature implemented through a different, established API; and
- legacy/demo frontend code that is not reachable as a current screen.

No coverage percentages are included. Endpoint presence alone does not establish
that a complete business workflow is implemented or enabled in a deployment.

## Summary

At the time of the original audit, no `/enterprise` client calls or UI references
were found under `frontend/src`. The unique finance reference, convocation attendee,
exam-script, and regulatory export workflows are now integrated as detailed above.
Several other Enterprise endpoints overlap with established feature APIs; those
canonical ownership decisions are recorded in the implementation update.

The reverse-direction review found legacy browser-local student and generic-module
workspace implementations, but neither is mounted as the live general student
directory or generic operational module. The live student directory and the routed
placement, lifecycle, and document pages are separate implementations. This audit
did not confirm an active, routed frontend workflow that has no backend counterpart.

## Original backend integration findings (pre-implementation)

The following table records the state at the original audit, before implementation.
`EnterpriseController` exposes these endpoint groups. A search of
`frontend/src` found no `/enterprise` references, and the frontend API client does
not define wrappers for these paths.

| Backend capability | Frontend comparison | Finding / follow-up |
|---|---|---|
| General-ledger accounts and FX rates (`/enterprise/gl-accounts`, `/enterprise/fx-rates`) | Finance screens and APIs exist under the finance feature area. | **Implemented as a distinct Enterprise reference-data workflow** at `/enterprise/finance`, linked from Finance. |
| Job postings, applicants, applicant status, and hire-to-staff conversion (`/enterprise/jobs`) | The public Careers screen and staff hiring workspace use `/staff-hiring`; `/enterprise/recruitment` now surfaces Enterprise panel evaluation and direct hire conversion. | **Implemented where distinct.** The richer offer/acceptance lifecycle remains on `/staff-hiring`; Enterprise recruitment covers panel scores, panel members/notes, and direct conversion without replacing that lifecycle. |
| LMS assignments, submissions, and grading (`/enterprise/lms`) | Learning screens use the dedicated `/learning` API family. | **Covered by canonical workflow.** The `/learning` workspace supports course-aligned assignments, retrieves submissions, and grades them. The reduced Enterprise API lacks a submission-list endpoint, so it cannot independently provide a complete staff grading workflow. |
| Convocations, attendees, gown issue/return, and ceremony-day check-in (`/enterprise/convocations`) | Graduation screens use `/graduation`; they already support ceremony planning and candidate ceremony/seat assignment. | **Implemented as distinct attendee operations** at `/enterprise/convocations`, linked from Graduation. |
| Alumni records (`/enterprise/alumni`) | The graduation module has alumni records and engagement features using its own API. | **Covered by canonical workflow.** `/graduation/alumni` provides profile management and engagement; keep this as the single alumni source of truth rather than duplicating Enterprise alumni records. |
| Exam-script issue and marking (`/enterprise/exam-scripts`) | The examination screen supports assessment components, marks, results, and transcripts through the examination APIs. | **Implemented as a distinct anonymous-script workflow** at `/enterprise/exam-scripts`, linked from Examinations. |
| Regulatory export records and downloadable export packs (`/enterprise/regulatory-exports`) | The reports module supports filtered reports and file exports through the reports APIs. | **Implemented** at `/enterprise/regulatory-exports`, with supported pack selection, filters, download, and export history. |

**Evidence:** [EnterpriseController.java](../server/src/main/java/com/server/TIMS/enterprise/api/EnterpriseController.java),
[admissions-api.ts](../frontend/src/admissions-api.ts),
[StaffCareersPage.tsx](../frontend/src/components/StaffCareersPage.tsx),
[GraduationManagement.tsx](../frontend/src/components/GraduationManagement.tsx),
[LiveExaminations.tsx](../frontend/src/components/LiveExaminations.tsx), and
[LiveReportsOverview.tsx](../frontend/src/components/LiveReportsOverview.tsx).

## Frontend-only or non-persistent code found

### Legacy student overview preview

`StudentInformation` reads and writes student records and profiles through
`demo-store.ts` browser `localStorage`, rather than the backend. However, the
`StudentInformation` component itself is not mounted by the application router.
The live `/students/directory` route renders `LiveStudentDirectory`; the routed
`/students/placement`, `/students/lifecycle`, and `/students/documents` pages are
separate exports from the same source file and must be assessed independently.
Therefore, the local preview is not evidence that the current student directory
lacks backend persistence.

### Generic ModuleWorkspace preview

`ModuleWorkspace` contains generic record screens backed by `demo-store.ts`
`localStorage`, but the `ModuleWorkspace` component is not mounted as an application
route. Current feature screens import shared modal helpers from that file; those
imports do not mount its local-data workspace. Do not count this preview as live
frontend coverage or as a current user-facing persistence gap.

**Evidence:** [App.tsx](../frontend/src/App.tsx),
[StudentInformation.tsx](../frontend/src/components/StudentInformation.tsx),
[ModuleWorkspace.tsx](../frontend/src/components/ModuleWorkspace.tsx), and
[demo-store.ts](../frontend/src/demo-store.ts).

## Follow-up status

1. **Canonical API ownership — resolved.** Staff hiring, LMS, and alumni continue to
   use their existing dedicated APIs and routed workspaces. The distinct Enterprise
   panel scoring and direct hire conversion operations are available in the Enterprise
   recruitment workspace.
2. **Distinct workflow implementation — completed in source.** Accounting
   references, panel recruitment, convocation operations, anonymous script
   management, and regulatory export generation/history have route-accessible UI,
   typed API methods, loading/error states, role-specific navigation, and role
   gating.
3. **Duplicate data ownership — resolved for the frontend.** The Enterprise
   recruitment page is scoped to panel evaluation and direct conversion. The full
   staff hiring, LMS submission/grade, and alumni engagement lifecycles continue to
   use their canonical feature APIs and records.
4. **Legacy previews — classified.** The local-storage implementations remain
   unreachable from application routes and are identified as legacy previews here;
   they were not deleted because shared UI helpers and active pages live alongside
   them.
5. **Runtime validation — deferred by request.** Builds, tests, and application runs
   remain for the later validation phase. Current changes have only had static
   source and whitespace review.

## Audit limitations

- This review was static: it compared controller mappings, frontend API references,
  route wiring, and relevant component code. It did not execute API calls or verify
  runtime role configuration, database migrations, or environment-specific feature
  flags.
- Similar domain labels do not prove equivalent behavior. The overlap notes above
  identify areas to reconcile, not conclusions that one implementation replaces
  another.
- Historical CHECK documents contain earlier point-in-time findings and estimates;
  they were not treated as current coverage measurements.
