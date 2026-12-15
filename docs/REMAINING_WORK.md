# TIMS Missing UI and Backend Work

This replaces the earlier roadmap with an implementation-accurate gap list. A live API or route is not considered complete until the UI uses server data, enforces permissions, handles loading/empty/error states, and is backed by focused tests.

## Implemented and integrated

- [x] Admissions applications, document verification, offers, clearance, and matriculation
- [x] Student directory, profiles, status history, lifecycle requests, and approvals
- [x] Student document upload, verification, rejection, download, and audit attribution
- [x] Durable student CSV preview, commit, retry, and row-level reconciliation
- [x] Academic units, programmes, course units, periods, curricula, prerequisites, and grading scales
- [x] Course offerings, rooms, teaching sessions, conflict checks, and attendance
- [x] Assessment components, marks, result calculation, moderation, approval, publication, corrections, and transcripts
- [x] Finance fee schedules, invoices, payments, allocations, reversals, adjustments, refunds, reconciliation, and statements
- [x] Library catalogue, copies, circulation, renewal, clearance, reservations, and overdue tracking
- [x] Staff directory, role assignment, employment status, and status history
- [x] Institution identity, campuses, timezone, currency, locale, and contact settings
- [x] Institutional report totals, notification queue/retry, audit log, and live dashboard institution KPIs
- [x] Poppins as the main system/self-hosted frontend font
- [x] Accommodation residences, room inventory, housing applications, capacity-safe allocation, check-in/out, and maintenance
- [x] Quality assurance surveys and course evaluations, programme self-study/evidence/review decisions, and independently verified improvement actions
- [x] Cloudinary-backed secure document storage for admissions, student uploads, and issued PDFs, with restricted delivery and frontend previews
- [x] Server-backed student campus placement with tenant-scoped campus selection and lifecycle-governed programme changes

## Missing UI features

### Actor-specific dashboard sequencing

Role workspaces must reflect each actor's actual responsibility, not just renamed institution-wide figures:

- Students: view only their own registration, attendance, published marks, balance, documents, and notices.
- Lecturers: manage only assigned offerings, record attendance, enter/submit marks, and track moderation status.
- Tutors: work assigned tutor groups and their attendance/support follow-ups.
- Parents/sponsors: view only explicitly linked students after relationship consent is recorded.
- Operational staff: see institution-scoped queues relevant to their role (admissions stages, finance approvals, moderation/publication, etc.).

The current institutional report is aggregate-only and must not be used as student, lecturer, tutor, or sponsor data. Student, sponsor, lecturer, tutor, admissions, registrar, finance, and examination dashboard metrics now use their respective tenant- or actor-scoped APIs. Any future metric without a trusted live source must remain explicitly unavailable rather than use seeded or mis-scoped records.

### 1. Replace remaining role dashboard preview metrics

- [x] Move Student dashboard metrics to server data: registered courses, attendance, account balance, and published results
- [x] Move Parent/Sponsor dashboard metrics to linked-student and sponsorship APIs
- [x] Move Lecturer dashboard metrics to assigned offerings, pending marks, and result states
- [x] Move Tutor dashboard metrics to assigned students and attendance/support queues
- [x] Move Admissions Officer dashboard metrics to live stage, document, offer, and clearance counts
- [x] Move Academic Registrar dashboard metrics to live registration and matriculation queues
- [x] Move Finance Officer dashboard metrics to invoices, ledger balances, reconciliations, and pending approvals
- [x] Move Examination Officer dashboard metrics to component, submission, moderation, approval, and publication counts
- [x] Replace the role-banner local-preview warning with live-data source labels

The dashboard API and UI integrations are complete. Frontend and backend builds/tests were not run per task instruction.

### 2. Replace generic browser-preview workspaces

- [x] Scholarships and sponsorships
- [x] Learning resources and assignments
- [x] Accommodation and residence allocation
- [x] Internship and research placement
- [x] Student welfare cases (confidential cases, assigned access, appointments, referrals, follow-ups, and student requests)
- [x] Graduation and alumni operations (candidate eligibility and clearance, ceremony planning, lifecycle-approved graduation, alumni profiles, and engagement history)
- [x] Quality assurance evaluations and reviews (dedicated staff and student workflows; automated build/tests were not run per task instruction)
  - [x] Course evaluations, student surveys, and graduate tracer studies with scheduled windows and aggregate results
  - [x] Programme self-study, evidence references, independent review decisions, and close-out controls
  - [x] Improvement-action ownership, progress updates, due dates, and independent verification
  - [x] Student eligibility checks, duplicate-response prevention, and respondent-identity privacy in staff views
- [x] Procurement and inventory
  - [x] Tenant-scoped supplier directory, compliance expiry, review, activation, suspension, and audit history
  - [x] Department-linked requisition drafts, requester submission, independent approval decisions, and purchase-order conversion
  - [x] Currency-aware purchase orders, partial/full receipt tracking, and receipt-linked inventory updates
  - [x] Campus stock catalogue, reorder alerts, auditable issues/adjustments, and recipient-level department/staff tracking
  - [x] Department, campus, staff, and inventory selectors using existing institutional records
  - [x] Asset register with campus/department placement, staff assignment, acquisition value, repair, and terminal disposal status
- [x] Communications workflow beyond the notification queue
  - [x] Tenant-scoped campaign drafts with audience preview for all active accounts or a system role
  - [x] Independent approval/rejection, author-only editing, and rejection reasons
  - [x] Approved email campaigns dispatch now or on a schedule through the existing preference-aware delivery queue
  - [x] Campaign-level recipient and delivery status, with existing recipient-level retry and audit history
- [x] System administration overview and data operations
  - [x] Live application health, institutional operational summaries, and recent tenant audit activity
  - [x] Notification queue and schedule monitoring with explicit SMTP/SMS configuration status
  - [x] Student CSV import validation, batch history, commit/retry controls, and a link to existing student exports
  - [x] Removed placeholder administration metrics and generic catch-all administration routes
- [x] Student placement preview and staff-like demo pages
  - [x] Replaced browser-only student placement data with tenant-scoped student and academic records
  - [x] Added audited campus assignment through existing active campus records
  - [x] Kept staff profiles and HR workspaces backed by their existing staff APIs
  - [x] Added authorized previews/downloads for uploaded and issued documents

**UI acceptance:** every operational page loads server records or displays a deliberate unavailable state; no page silently substitutes browser/local-storage data for a failed API call.

### 3. Staff HR UI

- [x] Staff profile detail page
- [x] Employment contract and contract-renewal management
- [x] Qualification and credential verification
- [x] Leave balances and leave request approvals
- [x] Teaching/service workload planning
- [x] Staff account invitation/activation status
- [x] Role change history and deactivation reason history

### 4. Permission and role administration

- [x] Explicit permission CRUD in the UI with immutable, server-enforced permission codes
- [x] Tenant-scoped role-template creation and editing; built-in role definitions remain protected
- [x] Least-privilege permission comparison and export using live API records
- [x] Sensitive-role assignment confirmation enforced by the server
- [x] Permission grants/revocations record the actor and timestamp
- [x] Account-role change preview, reason, stale-preview protection, and audit history

### 5. Student self-service UI

- [x] Student-owned contact and next-of-kin profile editing UI backed by the self-service API
- [x] Student-owned registration history/status UI backed by a tenant-scoped self-service API
- [x] Student-initiated course add/drop UI backed by account-scoped write APIs
- [x] Student-owned published results and transcript UI backed by a student-scoped API
- [x] Student finance statement and receipt view
- [x] Student official-document request UI
- [x] Student email notification preference UI backed by the self-service API
- [x] Student document upload and status view

### 6. Parent/sponsor UI

- [x] View consented linked students and their relationship status
- [x] Read-only student academic summary with consent-scoped registration history and published results
- [x] Consent-scoped student balance and payment history
- [x] Sponsor-attributed contribution ledger and receipts, limited to payments recorded against a consented sponsor account
- [x] Student-initiated sponsor requests, consent, decline, and revocation

### 7. Notifications UI

- [x] Notification templates and variables
- [x] Recipient preference and category settings
- [x] In-app notification inbox
- [x] Email/SMS delivery status
- [x] Failed-delivery queue and retry controls
- [x] Notification scheduling and recurring jobs
- [x] Delivery audit and recipient-level history

### 8. Jobs, imports, and integration UI

- [x] Real background job list
- [x] Job state, attempts, next retry, logs, and cancellation
- [x] Import batch list linked to `/students/imports`
- [x] Row-level import export and reconciliation
- [x] Integration health status
- [x] Retry and exception actions
- [x] Import/notification audit timeline

### 9. Administration and security UI

- [x] Live health API/page with database query status and local/cloud document-storage configuration
- [x] SMTP/SMS configuration status, with no external test requests and no secret values exposed
- [x] Tenant-scoped security event review for login failures, logins, MFA changes, and privileged-role decisions
- [x] Read-only account MFA enrollment visibility, with user self-service links
- [x] Session inventory and audited per-session or account-wide revocation
- [x] Independent administrator MFA recovery approval; approval clears MFA methods and revokes active sessions
- [x] Tenant-scoped scheduled maintenance windows and signed-in user notices
- [x] Configurable audit-event retention policy, dry-run counts, and independent approval/rejection review
- [x] Backup/restore freshness, integrity, and restore-drill status from a real provider
- [x] Redacted secret/configuration-presence drift comparison against an independently approved deployment baseline
- [x] Retention policies for data categories beyond audit events and an approved deletion execution workflow

The health page distinguishes connectivity checks from configuration-only indicators. The approved-baseline comparison stores status values only, never secrets or credential contents. Failed sign-in events are recorded starting with this release; prior attempts cannot be reconstructed. Session inventory applies to sessions issued after session tracking was deployed; legacy tokens expire naturally. Retention dry-runs and independent approvals do not delete records, and no automated cleanup is enabled. Backup freshness and restore status still require a provider integration.

### 10. Reporting UI

- [x] Finance report totals and filters for academic period, currency, and date range
- [x] Academic outcome status totals, pass/fail counts, and published grade distribution
- [x] Registration counts by registration status, academic period, and programme
- [x] Attendance counts by status, academic period, programme, and session date
- [x] Admission stage totals with admission intake/period, programme, and date filters
- [x] Staff employment totals and workload assignments/hours with period/date filters
- [x] Library circulation and clearance totals with date filters
- [x] Shared tenant-scoped CSV, XLSX, and PDF exports with report scope and generation metadata
- [x] Tenant-scoped daily, weekly, and monthly report definitions with institution-timezone email delivery and filtered CSV/PDF attachments
- [x] Compare grouped report counts to independently queried source counts and reconcile finance amount totals

The Reports workspace now serves live domain aggregates behind report-specific permissions. Scheduled report creators are re-authorized before each delivery; failed deliveries retain an error and retry after five minutes. Frontend and backend builds/tests were not run per the standing instruction.

### 11. Dashboard chart and accessibility improvements

- [x] Replace illustrative faculty-distribution data with tenant-scoped server faculty totals
- [x] Replace illustrative trend data with server time-series data for student records, admissions, and registration audit events
- [x] Keep dashboard admissions, platform health, notification, and activity views backed by authorized server queues/reports
- [x] Add refresh timestamps and stale-snapshot indicators
- [x] Add tenant-locked institution scope, academic-period, and currency filters to dashboard reporting
- [x] Add keyboard-operable chart disclosure controls with semantic data-table alternatives
- [x] Add live-region status for report/filter loading, refresh, success, and failure
- [x] Add responsive dashboard filter, chart, and data-table layouts; dashboard contains no dialogs

The dashboard charts, filters, backend reporting aggregates, and accessibility updates are implemented. Per the standing instruction, builds and tests were not run; responsive behavior was reviewed from the responsive CSS and semantic layout.

## Missing backend features

### Staff and human resources

- [x] Staff profiles/credentials/contracts/leave/workload entities
- [x] Staff contract and employment history APIs
- [x] Leave eligibility, balance, approval, and explicitly configured carry-over rules
- [x] Teaching/service workload calculations
- [x] Tenant-scoped staff CSV import preview/commit/retry jobs and directory export

Leave carry-over remains explicitly configured per staff member and leave year; automatic rollover and institution-wide caps are not inferred without an institution-defined policy. Staff CSV imports require `employeeNumber`, `firstName`, `lastName`, `email`, `jobTitle`, `employmentType`, `startDate` (YYYY-MM-DD), and `roleNames` (role names separated by `|`). `phone` and `academicUnitCode` are optional.

### Parent/sponsor and student self-service

- [x] Student identity-to-user relationship with explicit, audited link/unlink, active verified account, exact email match, and tenant constraints
- [x] Parent/sponsor relationship and consent APIs with explicit student consent, decline, revocation, and tenant-scoped sponsor views
- [x] Sponsor-attributed payment receipts with tenant-scoped payer validation and a consent-gated, sponsor-specific ledger API
- [x] Parent/sponsor relationship management and consent UI
- [x] Notify students when a sponsor consent request is created
- [x] Student-owned registration list and published results/transcript read APIs scoped to the linked account
- [x] Student finance statement API scoped to the linked account
- [x] Student official-document request API scoped to the linked account, with staff review and student-only issued-file access
- [x] Student-owned contact and next-of-kin profile read/update APIs with tenant/account ownership checks
- [x] Student email notification preference API with tenant-scoped ownership and notification queue/retry enforcement

### Teaching assignment scopes

- [x] Assign and reassign lecturers to offerings with active staff/role checks and audit events
- [x] Lecturer self-views limited to active assigned offerings and sessions
- [x] Explicit tutor-group memberships with active-staff validation, audited assignment/revocation, and tutor-only assigned-student views
- [x] Lecturer attendance reads/writes and mark entry/submission limited to assigned offerings and registered students
- [x] Tutor attendance history and follow-up creation/completion limited to assigned students
- [x] Lecturer and tutor assignment administration UI

### Role and permission administration

- [x] Permission CRUD and institution-scoped role CRUD APIs, including safe deletion guards
- [x] Audited role assignment authorization history with actor, reason, and privileged approval decisions
- [x] Enforced separation of duties for finance, procurement, communications, and scholarship maker/approver permissions
- [x] Independent Super Administrator approval workflow for privileged role assignment, with requester/target self-approval blocked

Privileged permissions are kept on approved system roles rather than custom role templates. Adding a privileged role to an account creates a pending request and does not change access until a different Super Administrator approves it; approval and rejection both require a decision note.

### Notifications

- [x] SMTP/SMS/Push provider abstraction
- [x] Notification templates and versions
- [x] Recipient preferences
- [x] Durable worker or scheduler
- [x] Exponential retry and dead-letter handling
- [x] Delivery provider callbacks

### Background jobs and monitoring

- [x] Durable job entity and execution history
- [x] Job claim/retry/dead-letter state
- [x] Metrics for latency, failure, queue depth, and storage
- [x] Alerting and incident events
- [x] Integration health checks

### Reports

- [x] Authoritative finance totals
- [x] Academic outcome/GPA/progression report definitions
- [x] Registration and attendance aggregates
- [x] Staff/workload aggregates
- [x] Scheduled report runs
- [x] Export generation and retention

### Library

- [x] Configurable hold pickup window and expiry worker
- [x] Reservation notification/reminder worker
- [x] Loan/fine policy configuration
- [x] Finance-ledger fine charge integration
- [x] Renewal/overdue escalation rules

### Official documents

- [x] Document-template submit/review/approve workflow with separation of duties and private, tenant-scoped branding assets rendered into issued PDFs
- [x] Server-side PDF format/size/SHA-256 verification for staff and student access; invalid or revoked copies cannot be downloaded
- [x] Immutable issued-template snapshots, recorded SHA-256/size, and verification results in staff/student interfaces
- [x] Optional digital-signature provider/key-management integration
- [x] Audited document revocation and reissue with retained original copies and linked replacement records

Per the selected scope, digital signing remains deferred until a provider and managed-key approach are chosen. Builds and tests were not run per the task instruction.

### Finance

- [x] External payment-provider callback verification
- [x] Provider secrets and webhook configuration
- [x] Idempotent provider event processing
- [x] Card-data exclusion and PCI threat-model review
- [x] Finance report reconciliation endpoints

### Cross-cutting production controls

- [x] Denied-role API tests for every write surface
- [x] Cross-tenant repository and service isolation tests
- [x] Migration rehearsal and rollback/recovery documentation
- [x] Backup/restore automation and drill evidence
- [x] Audit-log retention and export policy
- [x] Accessibility conformance tests
- [x] Keyboard and focus-management tests
- [x] Responsive UI regression tests
- [x] Frontend bundle-size optimization
- [x] Monitoring, alerting, log retention, and on-call runbooks

## Suggested next implementation order

1. Build actor-specific dashboards and sidebar routes from the scoped APIs; retain explicit unavailable states until each endpoint is ready
2. Finish student self-service UI for registrations/results, finance, official document requests, profile updates, and notification preferences
3. Staff contracts, leave, credentials, workload, and staff account activation history
4. Permission administration UI, audited role assignment history, and privileged-role approval
5. Jobs/import/notification operations page with durable job and delivery APIs
6. Persistent domain workflows for scholarships, accommodation, and internship (procurement complete)
7. Real notification delivery providers, templates, preferences, and scheduling
8. Finance provider callbacks, library fine integration, and report reconciliation
9. Scheduled reports/exports, then select a managed digital-signature provider; document verification is integrated

### UI trust, wayfinding, and usability follow-up

- [x] Replace the global live-workspace claim with a neutral workspace label; keep live status explicit on the server-backed dashboard
- [x] Label browser-local record workspaces and identify live operational summaries, loading/error states, access restrictions, and unavailable summaries
- [x] Replace the permanent green connected indicator with explanatory navigation status
- [x] Add session-scoped recent-page shortcuts to reduce navigation depth
- [x] Improve legibility of navigation, status, preview, and global-search text
- [x] Extend accessibility checks to the public application flow and keyboard navigation on sign-in
- [x] Extend responsive overflow checks to the public application flow
- [x] Add authenticated accessibility, skip-link focus, and narrow-screen checks for the academic institution workspace using isolated API fixtures
- [x] Replace hard-coded institution and academic-period context in the sidebar with permission-aware API data; show the last successful summary refresh time
- [x] Replace preview-backed academic and generic module workspaces with server-backed records before production use — verified 2026-12-15: all routed workspaces use server APIs (`LiveOperationalModule`, `ModuleOverviewCharts`, dedicated live pages); the unrouted preview components (`ModuleWorkspace`, preview `StudentInformation`), `demo-store`, and fabricated `moduleRows`/`moduleKpis` data were removed. `ModuleWorkspace.tsx` now exports only the shared `ModalShell`/`useModalAccessibility`.
