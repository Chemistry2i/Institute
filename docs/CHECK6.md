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
- These workspaces are routed and linked from the Enterprise operations navigation.
  Their pages and actions are gated by frontend role permissions and the backend
  continues to enforce its own endpoint authorities.

For overlapping domains, the already-integrated feature APIs remain canonical:
`/staff-hiring` for recruiting and hire lifecycle, `/learning` for LMS assignments
and submissions, and `/graduation` for alumni management and engagement. The
parallel Enterprise endpoints for these same concepts are not wired into a second
competing UI or data lifecycle.

The local-storage student and generic-module preview implementations remain
unmounted legacy code; they were not replaced or represented as live workflows.
No backend behavior was changed. Builds and tests were intentionally not run.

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

`EnterpriseController` exposes the following endpoint groups. A search of
`frontend/src` found no `/enterprise` references, and the frontend API client does
not define wrappers for these paths.

| Backend capability | Frontend comparison | Finding / follow-up |
|---|---|---|
| General-ledger accounts and FX rates (`/enterprise/gl-accounts`, `/enterprise/fx-rates`) | Finance screens and APIs exist under the finance feature area. | The Enterprise contracts are unwired. Confirm whether the established finance API already owns these workflows; integrate one canonical contract or retire the duplicate. |
| Job postings, applicants, applicant status, and hire-to-staff conversion (`/enterprise/jobs`) | The public Careers screen uses `/staff-hiring` APIs; the staff hiring workspace also uses its dedicated feature. | Hiring exists through a different API. Compare lifecycle and conversion behavior before treating Enterprise hiring as a missing user feature. |
| LMS assignments, submissions, and grading (`/enterprise/lms`) | Learning screens use the dedicated `/learning` API family. | No direct Enterprise integration. Reconcile which API is authoritative and whether any submission/grading workflow is unique to Enterprise. |
| Convocations, attendees, gown issue/return, and ceremony-day check-in (`/enterprise/convocations`) | Graduation screens use `/graduation`; they already support ceremony planning and candidate ceremony/seat assignment. | Ceremony planning overlaps, but no direct Enterprise calls were found for attendee records, gown status, or ticket check-in. Confirm whether these are required additions or duplicate domain models. |
| Alumni records (`/enterprise/alumni`) | The graduation module has alumni records and engagement features using its own API. | Likely overlapping domain capability; compare the Enterprise alumni model and data ownership before building another screen. |
| Exam-script issue and marking (`/enterprise/exam-scripts`) | The examination screen supports assessment components, marks, results, and transcripts through the examination APIs. | No direct script-management integration was found. Determine whether script custody/anonymous marking is a distinct workflow that needs a screen and client methods. |
| Regulatory export records and downloadable export packs (`/enterprise/regulatory-exports`) | The reports module supports filtered reports and file exports through the reports APIs. | General reporting is present, but no dedicated regulatory-pack selection, registry, or download integration was found. Confirm the regulatory formats and audit requirements. |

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
   use their existing dedicated APIs and routed workspaces. Enterprise-specific
   workflows use the `/enterprise` endpoints where there was no equivalent live UI.
2. **Distinct workflow implementation — completed in source.** Accounting
   references, convocation operations, anonymous script management, and regulatory
   export generation/history now have route-accessible UI, typed API methods,
   loading/error states, and role gating.
3. **Duplicate data ownership — resolved for the frontend.** No second Enterprise UI
   was created for hiring, assignments/submissions, or alumni profiles.
4. **Legacy previews — classified.** The local-storage implementations remain
   unreachable from application routes and are identified as legacy previews here;
   they were not deleted because shared UI helpers and active pages live alongside
   them.
5. **Runtime validation — deferred by request.** Builds, tests, and application runs
   remain for the later validation phase. The code changes have only had static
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
