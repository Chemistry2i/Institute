---
date: "2026-12-03"
toc: true
---

# Tertiary Institute Management System (TIMS)

## Project Progress, Responsibilities, and Production Readiness Report

**Status date:** 3 December 2026

**Audience:** Project Manager, institutional sponsors, technical leads, and delivery team

**Baseline reviewed:** Commit `e6ebc2b` plus the current worktree changes

**Overall delivery assessment:** Broad, active application implementation; production deployment readiness is not yet demonstrated.

## Purpose and evidence boundary

This report gives the project manager a repository-based view of what TIMS currently contains, who the application is designed to serve, what remains, and what must be added before a production rollout. It is intended to be converted to PDF or DOCX with Pandoc.

The report is based on source code, database migrations, the frontend package manifest, runtime configuration, and the project roadmap in the repository. It confirms that implementation exists in source; it does **not** prove that the latest migrations have been applied to a live institution database, that external providers have production credentials, or that a production environment is operating.

The repository includes 45 ordered Flyway migrations through `V45__staff_leadership_appointments.sql`. The current `README.md` and `REMAINING_WORK.md` contain older statements that do not consistently reflect those migrations and the current module implementations. The project manager should treat this report and a verified deployment inventory as the working baseline, then reconcile the older documents.

## Executive summary

TIMS is a multi-tenant web application for tertiary-institution administration. It combines a React and TypeScript browser application with a Java 21 and Spring Boot REST API, relational persistence in MySQL, and a set of institution-facing academic, student, financial, operational, and administrative modules.

The codebase has progressed beyond an initial prototype: many major workflows have UI, APIs, domain models, database migrations, tenant scoping, and role-based authorization. Recent work completed explicit permission management, tenant-scoped custom role templates, sensitive-role safeguards, assignment previews, and role-change audit history. Cloudinary is integrated for selected document flows, and email and SMS provider adapters are present.

The system should currently be treated as **pre-production**. No complete application Docker deployment, NGINX edge, CI/CD workflow, production secrets manager, high-availability database, tested backup/restore process, or full production monitoring configuration is evidenced in the repository. Datadog metric export is optional and disabled by default. A local Docker Compose file provisions MySQL only.

### Progress at a glance

| Area | Current assessment | Project-manager interpretation |
|---|---|---|
| Application feature scope | Broad and implemented across many domains | A substantial portion of the intended product is present in code; validate each workflow with institutional users |
| Identity and authorization | Implemented, including tenant-scoped custom roles and permission audits | Continue role/permission acceptance testing and least-privilege review |
| Data and migrations | MySQL persistence and 45 Flyway migrations are present | Confirm which environment has applied which migration before any rollout |
| External services | Cloudinary, SMTP, Africa's Talking, and optional Datadog code/configuration exist | Provider code is not proof of configured production credentials, delivery, or monitoring |
| Build confidence | Frontend production build passed; clean focused backend build/tests passed | Repeat the complete backend suite in CI; a broad local run had one transient application-context class-loading error |
| Production operations | Incomplete / not demonstrated | Infrastructure, deployment automation, recovery, monitoring, and operating procedures are still required |

### Latest verification recorded

- Frontend: `npm --prefix frontend run build` passed. Vite emitted a non-blocking warning that the main JavaScript bundle is approximately 2.46 MB before gzip (approximately 649 KB gzip).
- Backend: a clean compile plus `RolePermissionControllerTest` and `TimsApplicationTests` passed, 5 tests total.
- A prior broad backend run executed 79 tests: 78 passed, while `TimsApplicationTests` initially failed with a class-loading error. That application-context test passed in a subsequent clean focused run. Re-run the complete suite in a controlled CI job before declaring the full backend suite green.
- These checks establish build/test evidence only; they are not user acceptance, penetration testing, load testing, or production-readiness certification.

## Product scope and implementation progress

Status labels in this report mean:

- **Implemented in code:** relevant UI and/or API/domain code is present.
- **Integrated, configuration-dependent:** a provider or subsystem is present but needs environment configuration and operational verification.
- **Partial / follow-up required:** useful workflows exist, but business policies, end-to-end coverage, integrations, or reporting remain incomplete.
- **Planned:** no production-grade implementation has been verified in the repository.

### Application capabilities

| Capability | Current implementation | Remaining qualification or work |
|---|---|---|
| Identity, accounts, and access control | JWT-based authentication, account invitations and activation, password reset, email-code and authenticator-app MFA, tenant-aware authorization, audit records, and a seeded role catalogue | Complete privileged-route and cross-tenant test coverage; review role grants with each institution |
| Permission and role administration | Permission catalogue CRUD, protected built-in roles, institution-scoped custom role templates, permission comparison/export, account-role change previews, required reasons, sensitive-grant confirmations, stale-preview protection, and actor/time history | Add formal separation-of-duties policies and privileged-role approval workflows if required by institutional governance |
| Institutions and academic structure | Institution settings, campuses, academic units, departments/schools, programmes, course units, academic periods, curricula, prerequisites, and grading configuration | Confirm institution-specific policy requirements and migration state in each deployment |
| Admissions | Applicant applications, choices, document review, offers, clearance, and matriculation workflows | Confirm intake policy, operational notifications, and end-to-end acceptance criteria for a pilot |
| Student records and lifecycle | Student directory and profiles, status/lifecycle records, imports, campus placement, document verification, and account/relationship links | Some actor-specific dashboards and operational reports still need authoritative scoped APIs |
| Student self-service | Linked-account profile, registration and published-result views, add/drop requests, finance statement, official-document requests, document status, and notification preferences | Validate full policy coverage for all academic periods and notification/approval cases |
| Parent and sponsor access | Explicit relationship consent, sponsor-linked student views, contribution attribution, and consent-scoped read access | Student notifications for sponsor requests and additional consent edge cases require verification |
| Academic delivery and teaching | Course offerings, lecturer assignments, teaching sessions, timetable/room allocation, attendance, tutor-group scopes, and follow-up work | Lecturer/tutor assignment administration and some actor-specific dashboard metrics remain follow-up work |
| Learning and assessment | Learning resources and assignments, assessment components, mark entry, moderation, approval, publication, and transcript access | Confirm institution-specific assessment policy and complete end-to-end results release tests |
| Finance and scholarships | Fee schedules, student accounts, invoices, payment recording and allocation, adjustments/reversals/refunds, reconciliation support, scholarships, and sponsor attribution | External payment-provider callbacks, webhook verification, idempotency, PCI boundary review, and complete financial reports are not demonstrated |
| Library | Catalogue, physical copies, circulation, returns, renewals, reservations, overdue tracking, and clearance integration | Fine policy, finance-ledger integration, reminder jobs, and overdue escalation remain to be completed |
| Human resources | Staff detail, contracts, qualifications/verification, leave balances and requests, workload, account invitation state, status changes, and role/deactivation history | Validate institutional HR rules, approval segregation, and reporting with HR stakeholders |
| Academic and student-affairs appointments | Staff records can capture Dean of Faculty/School, Head of Department, and Dean of Students appointments, including unit/campus scope, acting status, dates, reason/reference, appointment history, and who recorded changes | Appointments are HR records, not authorization roles; unit-limited dashboards, data filtering, and delegated approvals are not implemented by these records |
| Accommodation | Residence/room inventory, applications, capacity-aware allocation, occupancy transitions, and maintenance | Confirm billing integrations and institution-specific allocation policies |
| Internship and research | Placement and research workflows, supervision/review, and related student records | Confirm placement partner integration, consent, and institution-specific ethics workflow |
| Student welfare | Confidential case management, assigned access, appointments, referrals, follow-ups, and student requests | Validate privacy, retention, escalation, and safeguarding procedures with the institution |
| Graduation and alumni | Candidate eligibility and clearance, ceremony planning, graduation lifecycle, alumni profiles, and engagement history | Validate graduation rule sets, approvals, and alumni data-retention requirements |
| Quality assurance | Surveys/course evaluations, self-study and evidence, independent reviews, and improvement actions | Complete accessibility, privacy, and reporting acceptance checks |
| Procurement and inventory | Supplier review, requisitions, independent approval, purchase orders, receiving, stock, assets, and audit history | Validate financial approval thresholds, purchasing policy, and accounting-system integration |
| Communications and notifications | Campaign drafts and independent approval, audiences, scheduled dispatch, in-app notifications, delivery queue/status, retry, and email/SMS adapters | External provider configuration and delivery callbacks need production verification; a generic durable background-job platform is not present |
| Reporting and system administration | Operational summaries, audit views, integration configuration status, application health endpoints, and student import operations | Comprehensive finance, academic outcome, attendance, workload, scheduled-report, export, backup, security-event, and integration-health reporting remains incomplete |
| Document storage | Cloudinary integration for selected admissions/student uploads and issued PDFs, restricted delivery, database URLs/identifiers, and authenticated application access; legacy local storage remains supported | Do not assume every system document has moved to Cloudinary; inventory all file types, retention, malware scanning, and recovery requirements |

### Implementation shape

The backend is organized into domain-oriented packages with REST controllers, application services, entities, and repositories. The frontend has role workspaces and API-backed modules. The relational schema is evolved through Flyway migrations, and tenant-owned data is intended to be constrained by institution scope in both authorization and persistence.

The presence of an endpoint or screen does not imply that every policy variation, report, notification, provider callback, or accessibility requirement is complete. The institution must review workflows against its own processes before production acceptance.

## Application roles and responsibilities

The following are seeded backend role identifiers and a concise summary of their implemented purpose. Permissions are the authorization mechanism; role names are not a substitute for checking each endpoint's permission and tenant scope. Built-in roles are protected from template editing, while custom role templates can be scoped to an institution.

| Seeded role | Primary responsibility |
|---|---|
| `SUPER_ADMINISTRATOR` | Platform-wide setup, account administration, and privileged configuration; seeded with all current permissions |
| `ACADEMIC_REGISTRAR` | Academic structure, teaching administration, registration, timetable, attendance, and academic workflow oversight |
| `LECTURER` | Assigned offerings, learning activities, supervision, and course assessment work within assigned scope |
| `LEARNING_COORDINATOR` | Course resources, assignments, grading, and academic feedback |
| `CLASS_TUTOR` | Assigned tutor groups, student follow-up, and permitted welfare-related referrals |
| `STUDENT` | Own profile, registration, learning, document, finance, sponsor, accommodation, internship, welfare, quality, and notification self-service |
| `INTERNSHIP_COORDINATOR` | Student placements, research coordination, review, supervision, and ethics workflows |
| `WELFARE_OFFICER` | Confidential student welfare case coordination and related student support |
| `GRADUATION_OFFICER` | Graduation candidate eligibility, clearance, and ceremony coordination |
| `ALUMNI_RELATIONS_OFFICER` | Alumni profiles and engagement activity |
| `QUALITY_ASSURANCE_OFFICER` | Evaluations, surveys, programme review, quality decisions, and improvement actions |
| `PROCUREMENT_OFFICER` | Supplier, requisition, purchasing, inventory, receiving, and asset operations |
| `ACCOMMODATION_OFFICER` | Residence inventory, room allocation, occupancy, and maintenance |
| `PARENT_SPONSOR` | Read-only access to information explicitly shared by a linked student through consent |
| `AUDITOR` | Read-only audit and compliance review within authorized scope |
| `ADMISSIONS_OFFICER` | Application processing, document verification, offers, matriculation, and admissions reporting |
| `LIBRARIAN` | Library catalogue and circulation operations |
| `DOCUMENT_OFFICER` | Official document templates and issuance |
| `STUDENT_LIFECYCLE_APPROVER` | Approval of eligible student lifecycle transitions |
| `STUDENT_REGISTRAR` | Student records, lifecycle requests, and authorized account/relationship administration |
| `STUDENT_DOCUMENT_VERIFIER` | Student document review and verification |
| `HUMAN_RESOURCES_OFFICER` | Staff administration and HR workflows |
| `COMMUNICATIONS_OFFICER` | Institutional communications and campaign workflows |
| `FINANCE_OFFICER` | Finance records, student accounts, and scholarship visibility |
| `FINANCE_CONTROLLER` | Financial approvals and oversight |
| `SCHOLARSHIP_OFFICER` | Scholarship programmes, applications, awards, and sponsor allocations |

Leadership appointments are recorded separately from these permission roles. A Dean or HOD appointment does not automatically grant TIMS permissions, and the recorded faculty, school, department, or campus scope does not currently restrict existing API data access. Institutions may create additional tenant-scoped permission templates for roles such as campus administrator, ICT support, or cashier, provided the institution maps them to explicit permissions and reviews the resulting least-privilege access.

### Leadership appointments (separate from access roles)

The staff-management workflow supports appointments for **Dean of Faculty / School**, **Head of Department**, and **Dean of Students**. A Dean must be linked to an active Faculty or School unit; an HOD must be linked to an active Department; a Dean of Students may be institution-wide or campus-specific. Records capture effective dates, acting status, appointment reason and optional reference, the person who recorded the appointment, and end-date/reason history.

These records identify institutional office-holders; they do not automatically grant access, approval authority, or unit-scoped visibility. Access must be assigned separately using existing permission roles and reviewed by the institution. A practical registration guide is available in [`TIMS_LEADERSHIP_APPOINTMENT_GUIDE.md`](./TIMS_LEADERSHIP_APPOINTMENT_GUIDE.md).

### Delivery and operations responsibilities

The repository does not identify named project staff. The following responsibility assignments are recommended for delivery and operation; the project manager should assign people and deputies before a pilot.

| Delivery responsibility | Accountable work |
|---|---|
| Project Manager / Product Owner | Scope, priority, acceptance criteria, risk/decision log, stakeholder sign-off, rollout coordination, and status reporting |
| Institutional Steering Group | Approve policy, budget, data ownership, service expectations, and go-live decisions |
| Registrar and academic process owners | Validate admissions, academic structure, registration, assessment, results, progression, and graduation rules |
| Finance and procurement process owners | Validate fee, reconciliation, approval, procurement, sponsor, and audit requirements |
| HR, welfare, and student-support owners | Validate staff workflows, confidential-case access, student safeguarding, retention, and escalation |
| Technical Lead / Solution Architect | API and domain boundaries, security architecture, migration strategy, technical decisions, and design review |
| Frontend Engineers | Accessible role-based workflows, user experience, responsive behavior, and API error/loading states |
| Backend Engineers | Domain rules, tenant isolation, API contracts, integrations, auditability, and persistence |
| QA / Test Engineer | Test strategy, release gates, regression suites, cross-tenant/authorization tests, and acceptance evidence |
| DevOps / Site Reliability Engineer | Environments, container build/release, secrets, deployment, monitoring, incident response, and recovery drills |
| Database Administrator / Data Engineer | Database capacity, migration rehearsal, backups/restores, data import/reconciliation, and retention |
| Security / Privacy Lead | Threat model, access review, vulnerability handling, privacy controls, incident procedures, and compliance evidence |
| Service Desk / Change Lead | Account support, staff/student guidance, training, knowledge base, and feedback after release |

## Technical architecture baseline

### Current implementation

| Layer | Verified in repository |
|---|---|
| Browser application | React 18, TypeScript, Vite, React Router, Bootstrap-based styling, and role-specific workspaces |
| API | Java 21, Spring Boot 4.1.2, Spring MVC, Spring Security, Spring Data JPA/Hibernate, validation, and OpenAPI/Swagger |
| Authentication | JWT access tokens; invitation/activation and password recovery; email MFA and authenticator-app MFA flows |
| Persistence | MySQL 8.4 is the Compose development database; Flyway migrations V1-V45 are present. H2 is used by tests |
| Document objects | Cloudinary client dependency and application integration for selected document flows; restricted access is mediated by backend endpoints |
| Email and SMS | SMTP email sender and Africa's Talking SMS sender with configuration-status reporting; delivery requires environment-specific setup |
| Health and metrics | Spring Actuator endpoints and Micrometer Datadog registry dependency; Datadog export is controlled by configuration and disabled by default |
| Local container support | `server/compose.yaml` describes MySQL only. Spring Boot Docker Compose support is optional and disabled by default |
| Scheduling | Notification and campaign automation exist; the present implementation includes application/database-backed scheduling rather than a general job platform |
| Automated testing | Backend JUnit/Mockito/Spring tests exist. The frontend package currently defines `dev`, `build`, and `preview` scripts only; no frontend test command is configured |

### Production infrastructure not yet evidenced

The following should be treated as target architecture, not current deployment:

- Container images and deployment definitions for the frontend and API.
- NGINX or equivalent production reverse proxy, TLS termination, WAF, and production DNS/CDN configuration.
- GitHub Actions or another configured CI/CD workflow. No tracked GitHub Actions workflow was found.
- Container registry, staging/prod promotion, release approvals, deployment rollback, and environment policy.
- Redis service. The Maven manifest declares a Hazelcast starter, but no project-level Redis dependency or configured production cache topology is evidenced. Avoid operating two cache systems without an explicit decision.
- A separate durable message broker/job platform for asynchronous work at scale.
- Datadog dashboards, monitors, APM/tracing, structured-log routing, alert ownership, and production retention policy.
- Managed/high-availability MySQL, point-in-time recovery, encrypted backups, restore drills, and defined RPO/RTO.
- Central secret management, key rotation, production network segmentation, and production access controls.
- A production configuration profile that fails safely when local/development defaults are not replaced.
- Defined capacity, availability, latency, and support targets.

The current backend configuration has development-oriented fallbacks: Hibernate schema auto-update is the default, Flyway is disabled by default, the database username defaults to `root` with an empty password, and a known development JWT secret is supplied as a fallback. These are not suitable production settings. Production deployment must explicitly set a unique strong `JWT_SECRET`, a least-privilege database account, `DDL_AUTO=validate`, `FLYWAY_ENABLED=true` through a reviewed migration process, and explicit allowed CORS origins. A production startup check should fail when required settings are missing or unsafe.

## Recommended production target

The companion file [`TIMS_PRODUCTION_ARCHITECTURE.txt`](TIMS_PRODUCTION_ARCHITECTURE.txt) contains the full Mermaid source diagram with current and planned components visually distinguished.

The recommended target is deliberately incremental:

1. Build immutable frontend and API Docker images, run them in a managed container environment, and place NGINX or a managed HTTPS load balancer/WAF in front of the API and frontend.
2. Keep MySQL as the system of record. Use a managed, highly available MySQL service for production, apply Flyway migrations through controlled releases, and prove backup/restore before launch.
3. Use Redis only for explicitly selected non-authoritative capabilities such as cache, rate-limit counters, or short-lived coordination. Do not use Redis as the sole store for finance, academic, audit, or job history.
4. Introduce a durable queue or managed messaging service when notification and other background workloads require independent scaling/retry. Keep job state, audit history, and business decisions in durable relational storage.
5. Enable Datadog metrics export only after providing credentials securely. Add service dashboards, alerts, application logs, traces, and alert runbooks; do not send student, welfare, or financial personal data into telemetry.
6. Use GitHub Actions for pull-request checks and image publishing, then deploy to staging, require approval for production, and support a tested rollback path. GHCR is a reasonable registry option, subject to the organization's hosting decision.
7. Store secrets in a managed secret store, limit access by environment and role, rotate credentials, and keep production values out of the frontend bundle and repository.

Redis, NGINX, GitHub Actions, a container registry, a durable broker, and full Datadog operations are **recommendations for the target system**; they are not represented as already deployed services.

## Prioritized delivery plan

No dates or effort estimates are assigned here because staffing, hosting provider, pilot scope, and institutional sign-off have not been established in the repository. The project manager should add owners, estimates, dependencies, and dates after the steering group confirms the target.

### P0 - Confirm scope, risks, and acceptance

- Name the pilot institution, user cohorts, data domains, and workflows for the first release.
- Reconcile the current README and roadmap with code, this report, and the pilot scope.
- Appoint process owners for admissions, academic records, finance, HR, library, welfare, procurement, and communications.
- Define data classification, retention, privacy obligations, accessibility target, support hours, and acceptance evidence.
- Record RPO/RTO, uptime/latency objectives, incident severity definitions, and go/no-go authority.

**Exit evidence:** approved scope, role matrix, acceptance test plan, migration plan, and decision/risk register.

### P1 - Establish repeatable build and staging delivery

- Add CI for frontend type-check/build and a frontend test suite, backend clean compile/full tests, migration validation, dependency/security scanning, and artifact publication.
- Add reproducible Docker builds for the frontend and API; keep development MySQL Compose separate from production topology.
- Create isolated development, staging, and production configuration; move credentials to secrets management.
- Add release approvals, migration preflight, health checks, and rollback/runbook steps.

**Exit evidence:** a successful pull-request pipeline and repeatable staging deployment from a tagged image.

### P2 - Production data and service reliability

- Provision managed MySQL with encryption, high availability, backups, point-in-time recovery, least-privilege credentials, and monitoring.
- Rehearse Flyway changes against a production-like copy and verify restore/recovery from backup.
- Review Cloudinary access controls, retention, migration of legacy files, and restore/export requirements.
- Test SMTP and SMS delivery, provider callbacks, retries, opt-out/preference behavior, and failure handling.

**Exit evidence:** signed migration/restore rehearsal, documented recovery objectives, and verified provider configuration.

### P3 - Observability and asynchronous operations

- Enable Datadog metrics and add API/database/queue dashboards, actionable thresholds, alert routing, and on-call runbooks.
- Add structured logs and traces with data minimization and appropriate retention.
- Establish a durable job model/worker and retry/dead-letter operations for notifications, imports, reports, and scheduled work.
- Decide whether Redis is required and select a single caching/coordination strategy; document what is cached and how stale data is handled.

**Exit evidence:** alerts tested through a game day, job failures visible and retryable, and queue/database saturation observable.

### P4 - Complete functional and assurance gaps

- Finish actor-specific dashboard metrics and comprehensive institutional reports/exports.
- Complete payment-provider webhooks, idempotency, reconciliation, PCI boundary review, and provider incident handling.
- Add document integrity verification/signature decisions, broader file-storage coverage, and malware scanning.
- Complete cross-tenant and denied-role tests across all write surfaces; conduct security review and accessibility/responsive testing.
- Reduce the frontend bundle size and verify performance under an agreed load profile.

**Exit evidence:** product-owner acceptance, security/privacy sign-off, performance results, and resolved release-blocking defects.

### P5 - Pilot and controlled rollout

- Train administrators, staff, and support users; publish role-specific guides and an escalation path.
- Migrate or onboard pilot data with reconciliation and rollback planning.
- Run a limited pilot, monitor service and workflow outcomes, triage feedback, then approve wider rollout.

**Exit evidence:** signed go-live decision, trained support coverage, monitored pilot, and reviewed post-launch actions.

## Key risks and decisions for the project manager

| Risk / decision | Why it matters | Recommended action |
|---|---|---|
| Production status is unknown | Source code and local configuration do not show whether an environment is deployed or what version it runs | Request a deployment inventory, environment owner, current version, and migration state |
| Documentation is inconsistent | README and roadmap contain historical statements that conflict with later migrations and modules | Adopt this report as a temporary baseline and assign one owner to reconcile project documentation |
| Test suite not yet proven green as a whole | A prior 79-test run had one context-loading error, although the exact context test and clean focused test later passed | Add full-suite CI and investigate only if the issue reproduces there |
| Development configuration defaults can be unsafe if deployed unchanged | `application.properties` defaults to Hibernate schema updates, disabled Flyway, a root/blank-password database login, and a known JWT secret | Require explicit production configuration, validate it at startup, and block release until a reviewed migration and secret configuration are present |
| Frontend automated test coverage is not configured | The frontend manifest contains build/dev/preview scripts but no test script | Add frontend unit/component/API tests and include them in the CI release gate |
| Data migration and recovery | Institution and student data are sensitive and difficult to reconstruct | Define migration approvals, backups, restore drills, retention, and named database ownership |
| Tenant isolation and privileged access | A cross-institution access flaw could expose sensitive academic, financial, or welfare data | Require tenant-isolation and denied-role tests on every privileged API and review sensitive permissions |
| External provider readiness | Cloudinary, SMTP, SMS, and Datadog depend on credentials, service plans, callbacks, and configuration | Assign integration owners; validate test credentials, production credentials, quotas, delivery evidence, and incident contacts |
| Operational workload | Polling/scheduled work is not the same as a fully observable, horizontally coordinated job platform | Decide on worker/queue strategy before scaling app instances and duplicate notification risk |
| Financial and privacy obligations | Payments, staff records, student records, and welfare cases have different risk profiles | Complete threat model, data classification, privacy review, audit retention, and payment-provider assessment |
| Unbounded scope | Many domains can be developed independently of launch readiness | Set a release baseline and defer features that do not support the agreed pilot |

## Project reporting and governance recommendations

For each project status meeting, report:

- Scope changes and decisions required from the steering group.
- Feature completion by workflow, including acceptance-test evidence rather than screen/API counts alone.
- Build and regression results, open defects, and security findings.
- Migration, backup/restore, provider, and environment readiness.
- Delivery risks, accountable owner, due date, and mitigation.
- User training, support readiness, and pilot feedback.
- Production-readiness gate status and any exception accepted by the accountable executive.

Use a traceable work item for each requirement, API/UI change, test, and migration. A feature should not be marked production-ready until access scope, errors, audit behavior, accessibility, monitoring, recovery, and user acceptance have been addressed.

## Repository references

- [`README.md`](../README.md) - repository overview, local setup, and configuration reference; portions are historical and need reconciliation.
- [`REMAINING_WORK.md`](../REMAINING_WORK.md) - implementation roadmap; several unchecked items should be reviewed against current code before being treated as open.
- [`server/pom.xml`](../server/pom.xml) - backend framework and integration dependencies.
- [`server/src/main/resources/application.properties`](../server/src/main/resources/application.properties) - runtime configuration and optional integrations.
- [`server/compose.yaml`](../server/compose.yaml) - development MySQL Compose service.
- [`server/src/main/resources/db/migration/`](../server/src/main/resources/db/migration/) - Flyway schema history through V45.
- [`server/src/main/java/com/server/TIMS/config/BootstrapData.java`](../server/src/main/java/com/server/TIMS/config/BootstrapData.java) - seeded permission catalogue and built-in role definitions.
- [`server/src/main/java/com/server/TIMS/identity/api/RolePermissionController.java`](../server/src/main/java/com/server/TIMS/identity/api/RolePermissionController.java) - role/permission APIs and assignment safeguards.
- [`frontend/src/components/UsersRolesPage.tsx`](../frontend/src/components/UsersRolesPage.tsx) - permission and role administration UI.

