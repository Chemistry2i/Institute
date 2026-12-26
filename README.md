# 🎓 Tertiary Institution Management System

<p align="center">
  <strong>A centralized, secure and scalable platform for managing tertiary institution operations and academic processes.</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/React-Frontend-61DAFB?style=for-the-badge&logo=react&logoColor=black" alt="React">
  <img src="https://img.shields.io/badge/TypeScript-Strict-3178C6?style=for-the-badge&logo=typescript&logoColor=white" alt="TypeScript">
  <img src="https://img.shields.io/badge/Spring%20Boot-Backend-6DB33F?style=for-the-badge&logo=springboot&logoColor=white" alt="Spring Boot">
  <img src="https://img.shields.io/badge/MySQL-Database-4479A1?style=for-the-badge&logo=mysql&logoColor=white" alt="MySQL">
  <img src="https://img.shields.io/badge/Bootstrap-UI-7952B3?style=for-the-badge&logo=bootstrap&logoColor=white" alt="Bootstrap">
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Status-In%20Development-orange?style=flat-square" alt="Project Status">
  <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="License">
  <img src="https://img.shields.io/badge/Region-Uganda-green?style=flat-square" alt="Uganda">
</p>

---

## 📖 Overview

The **Tertiary Institution Management System (TIMS)** is a comprehensive web-based platform designed to digitize, automate and centralize the administrative, academic, financial and operational activities of tertiary institutions in Uganda.

The platform provides a unified environment where institution administrators, academic staff, lecturers, finance officers and students can interact with institutional services through role-specific dashboards.

It aims to reduce manual administrative processes, improve academic record management, enhance transparency and provide reliable access to institutional information.

The system is designed with scalability, security, maintainability and extensibility in mind.

## 🎯 Project Objectives

- Centralize student and institutional records.
- Automate admissions and student registration.
- Simplify academic programme and curriculum management.
- Improve examination, grading and results processing.
- Streamline tuition and other institutional payments.
- Provide real-time academic and administrative reporting.
- Improve communication between students and institutional departments.
- Support configurable academic policies and institutional structures.
- Provide secure role-based access to institutional resources.

## ✨ Core Features

### Cloud document storage

Uploaded admissions and student documents, along with generated official PDFs, are stored in Cloudinary using restricted delivery (authenticated image assets and signed private raw PDFs). The database retains each asset's HTTPS URL and Cloudinary identifiers; users access files through the existing authenticated TIMS endpoints, which enforce tenant and record ownership before streaming the file. Configure these backend environment variables before accepting new uploads:

- `CLOUDINARY_CLOUD_NAME`
- `CLOUDINARY_API_KEY`
- `CLOUDINARY_API_SECRET`
- `CLOUDINARY_DOCUMENTS_FOLDER` (optional; defaults to `tims/documents`)

Keep the API secret in deployment secrets, never in frontend configuration or source control. Existing locally stored records remain readable from the configured legacy document directory.

### 1. Authentication and Access Control
- Secure user authentication.
- Role-based access control (RBAC).
- Permission-based authorization.
- Password reset and account recovery.
- Session and token management.
- User account activation and deactivation.
- Audit logging for sensitive activities.

### 2. Admissions Management
- Online application management.
- Applicant registration and application tracking.
- Admission requirements and eligibility configuration.
- Document submission and verification.
- Application review and approval workflows.
- Admission letters and reporting.

### 3. Student Information Management
- Centralized student profiles.
- Student identification and registration numbers.
- Academic history and progression.
- Faculty, department and programme allocation.
- Student status management.
- Next-of-kin and emergency contact records.
- Student document management.

### 4. Academic Structure Management
- Institution and campus management.
- Faculties and schools.
- Departments.
- Academic programmes.
- Course units and modules.
- Academic years and semesters.
- Curriculum and credit-unit management.
- Configurable grading systems.

### 5. Course Registration
- Semester-based course registration.
- Core and elective course selection.
- Registration approval workflows.
- Course prerequisites.
- Registration status tracking.
- Add/drop course management.

### 6. Timetable and Attendance
- Lecture timetable management.
- Examination timetable management.
- Room and venue allocation.
- Lecturer allocation.
- Student attendance tracking.
- Timetable conflict detection.

### 7. Examinations and Results
- Examination management.
- Continuous assessment records.
- Examination marks entry.
- Configurable grading scales.
- GPA and CGPA computation.
- Results moderation and approval.
- Transcript generation.
- Academic progression tracking.
- Results publication and student access.

### 8. Finance and Payments
- Tuition and functional fee management.
- Student billing and invoices.
- Payment recording and reconciliation.
- Outstanding balance tracking.
- Receipts generation.
- Scholarships and sponsorship management.
- Financial statements and reports.

### 9. Learning Resources
- Course materials management.
- Notes and document uploads.
- Academic resource sharing.
- Student access to learning materials.
- Resource categorization and search.

### 10. Library Management
- Library catalogue management.
- Book borrowing and returns.
- Member management.
- Due-date tracking.
- Overdue book management.
- Library usage reports.

### 11. Human Resource Management
- Staff profiles.
- Departmental staff allocation.
- Employment records.
- Staff attendance.
- Leave management.
- Staff-related reporting.

### 12. Communication and Notifications
- Institutional announcements.
- Student notifications.
- Staff notifications.
- Email notifications.
- Academic calendar announcements.
- Department-specific communication.

### 13. Accommodation Management
- Hostel and residence management.
- Room allocation.
- Student accommodation applications.
- Occupancy tracking.
- Accommodation fee management.

### 14. Reporting and Analytics
- Student enrolment reports.
- Admissions statistics.
- Academic performance reports.
- Financial reports.
- Staff reports.
- Course registration reports.
- Graduation reports.
- Exportable reports.

## 👥 User Roles

The platform supports configurable roles and permissions, including:

| Role | Responsibilities |
|---|---|
| Super Administrator | System-wide configuration and management |
| ICT Administrator | Technical administration and user support |
| Institution Head | Institutional oversight and reporting |
| Academic Registrar | Academic records and academic administration |
| Admissions Officer | Applicant processing and admissions |
| Faculty Dean | Faculty administration and oversight |
| Head of Department | Departmental academic management |
| Programme Coordinator | Programme and course coordination |
| Examination Officer | Examination and results administration |
| Lecturer | Course management, attendance and marks |
| Academic Adviser | Student academic guidance |
| Finance Officer | Fees, billing and financial reporting |
| Cashier | Payment recording and receipts |
| Librarian | Library operations |
| HR Officer | Staff records and HR processes |
| Student | Academic profile, registration and results |
| Parent/Sponsor | Authorized access to selected student information |
| Auditor | Read-only access to authorized audit records |

Permissions should be configurable rather than permanently tied to role names.

The Users & Roles workspace manages a shared permission catalogue and institution-scoped custom role templates. Built-in roles are read-only; custom templates can be edited without changing another institution's assignments. Permission codes remain immutable because backend authorization rules use those identifiers; only the platform super administrator can create, describe, or delete catalogue entries, and a permission cannot be deleted while a role still grants it. Account role changes show a before/after preview, require a reason, require typed confirmation for sensitive grants, and record the actor and timestamp in role history and the audit log.

## Production operations baseline

- Run migrations with `FLYWAY_ENABLED=true` only after a successful backup and staging rehearsal.
- Use a unique production `JWT_SECRET` of at least 32 characters and set `SPRING_PROFILES_ACTIVE=prod`.
- Set `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD`, `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` through secrets management.
- Keep document storage on durable mounted storage and include it in backup and restore drills.
- Back up MySQL and document storage together, then rehearse restore and integrity verification.
- `/api/v1/actuator/health` and `/api/v1/actuator/health/liveness` are the platform liveness checks.
- Tenant context and server authorization must be tested for every privileged read/write operation.
- Retain audit events for identity, role, lifecycle, finance, marks, document, and administrative changes.
- Notification delivery failures should remain visible and retryable; no delivery result may be silently discarded.

Example migration command:

```bash
cd server
mvn flyway:migrate
```

Do not run migrations or destructive database commands without an approved backup and staging rehearsal.

## 🛠️ Technology Stack

### Frontend

| Technology | Purpose |
|---|---|
| React | Component-based user interface |
| TypeScript | Type-safe frontend development |
| Vite | Frontend build tooling |
| Bootstrap 5.3+ | Responsive layout and components |
| shadcn/ui | Reusable interface components |
| Tailwind CSS | Utility-based styling |
| Poppins | Primary typography |
| Font Awesome | Icons |
| React Router | Application routing |
| TanStack Query | Server state management |
| React Hook Form | Form management |
| Zod | Form and data validation |
| Axios | HTTP communication |
| SweetAlert2 | Alerts and confirmations |
| jsPDF | Browser-generated official PDF documents |
| SheetJS (`xlsx`) | Catalogue spreadsheet import and export |
| Papa Parse | Catalogue CSV imports |

### Backend

| Technology | Purpose |
|---|---|
| Java 21 LTS | Backend programming language |
| Spring Boot | Backend application framework |
| Spring Security | Authentication and authorization |
| Spring Data JPA | Database persistence |
| Hibernate | ORM |
| MySQL 8+ | Relational database |
| Flyway | Database migration management |
| BCrypt | Password hashing |
| OpenAPI / Swagger | API documentation |
| JUnit 5 | Backend testing |
| Maven | Dependency and build management |

### Infrastructure and Tools

- Git and GitHub — version control.
- Docker and Docker Compose — containerization.
- Nginx — frontend serving and reverse proxy.
- GitHub Actions — CI/CD automation.
- Object storage — documents and uploaded files.
- Centralized logging and monitoring — operational visibility.

## 🏗️ System Architecture

The application follows a modular, layered backend architecture with a separate frontend client.

```text
                  USERS
                    |
                    v
          REACT + TYPESCRIPT
                    |
                    v
              NGINX / API
                    |
                    v
          SPRING BOOT BACKEND
                    |
       +------------+------------+
       |            |            |
       v            v            v
   SECURITY     CONTROLLERS   VALIDATION
       |            |            |
       +------------+------------+
                    |
                    v
              SERVICE LAYER
                    |
       +------------+------------+
       |            |            |
       v            v            v
   ADMISSIONS   ACADEMICS     FINANCE
       |            |            |
       +------------+------------+
                    |
                    v
             REPOSITORY LAYER
                    |
                    v
                 MYSQL
                    |
          +---------+---------+
          |                   |
          v                   v
     FILE STORAGE         BACKUPS
```

### Architectural Principles

- Modular monolith as the initial deployment architecture.
- Clear separation of concerns.
- Layered backend architecture.
- RESTful API design.
- Role-based and permission-based security.
- Database normalization and referential integrity.
- Centralized exception handling.
- Database versioning with Flyway.
- Automated testing.
- Future-ready integration boundaries.

## 📁 Proposed Project Structure

```text
tertiary-institution-management/
│
├── frontend/
│   ├── public/
│   ├── src/
│   │   ├── assets/
│   │   ├── components/
│   │   ├── layouts/
│   │   ├── modules/
│   │   │   ├── admissions/
│   │   │   ├── students/
│   │   │   ├── academics/
│   │   │   ├── registration/
│   │   │   ├── examinations/
│   │   │   ├── finance/
│   │   │   ├── library/
│   │   │   ├── human-resources/
│   │   │   ├── accommodation/
│   │   │   └── reports/
│   │   ├── hooks/
│   │   ├── services/
│   │   ├── types/
│   │   ├── utils/
│   │   ├── routes/
│   │   └── main.tsx
│   └── package.json
│
├── backend/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── com/institution/tims/
│   │   │   │       ├── config/
│   │   │   │       ├── security/
│   │   │   │       ├── common/
│   │   │   │       ├── admissions/
│   │   │   │       ├── students/
│   │   │   │       ├── academics/
│   │   │   │       ├── registration/
│   │   │   │       ├── examinations/
│   │   │   │       ├── finance/
│   │   │   │       ├── library/
│   │   │   │       ├── humanresources/
│   │   │   │       └── reports/
│   │   │   └── resources/
│   │   │       ├── db/migration/
│   │   │       └── application.yml
│   │   └── test/
│   └── pom.xml
│
├── docker/
├── docs/
├── scripts/
├── docker-compose.yml
├── .env.example
└── README.md
```

## ⚙️ Installation and Setup

### Prerequisites

Ensure you have installed:

- Node.js (LTS)
- npm
- Java 21
- Maven
- MySQL 8+
- Git
- Docker and Docker Compose (optional)

### 1. Clone the Repository

```bash
git clone https://github.com/your-username/tertiary-institution-management.git

cd tertiary-institution-management
```

### 2. Configure the Backend

Navigate to the backend directory:

```bash
cd backend
```

Configure your database connection in `application.yml` or through environment variables.

Example:

```properties
DB_URL=jdbc:mysql://localhost:3306/tims_db
DB_USERNAME=root
DB_PASSWORD=your_password
```

Run the backend:

```bash
./mvnw spring-boot:run
```

On Windows:

```bash
mvnw.cmd spring-boot:run
```

### 3. Configure the Frontend

Open another terminal:

```bash
cd frontend
```

Install dependencies:

```bash
npm install
```

Create a `.env` file:

```env
VITE_API_BASE_URL=http://localhost:8080/api/v1
VITE_INSTITUTION_CODE=MMI
```

Start the development server:

```bash
npm run dev
```

### 4. Access the Application

| Service | URL |
|---|---|
| Frontend | http://localhost:5173 |
| Backend API | http://localhost:8080/api/v1 |
| Swagger UI | http://localhost:8080/swagger-ui/index.html |

*These are the proposed local development addresses; actual ports depend on your configuration.*

### Admissions API setup

The admissions workflow is served by the Spring Boot application in `server/`. The backend defaults to a local MySQL database named `TIMS` at `localhost:3306`, using the `root` account; provide its password through `DB_PASSWORD` in your local environment. Create the database before startup. Hibernate manages the schema by default. No admissions catalog records are seeded; first create active academic programmes, then sign in as an administrator and configure an open intake with programme seat targets.

Start the backend from the repository root, supplying the initial Super Administrator credentials. Choose your own strong password; these are environment variables, not defaults embedded in the code:

```bash
cd server
DB_PASSWORD='set-your-local-mysql-password' \
BOOTSTRAP_ADMIN_EMAIL=you@example.org \
BOOTSTRAP_ADMIN_PASSWORD='replace-with-a-unique-strong-password' \
./mvnw spring-boot:run
```

On its first run, the backend initializer creates this account and grants it every seeded system permission. If the email already belongs to an account, that account is promoted without changing its password. After the Super Administrator exists in the persistent database, later starts can omit both bootstrap variables. Starting a fresh database without them fails with a clear setup error instead of leaving the system without a login. Never use a real or production password in a committed file.

In another terminal, start the frontend:

```bash
cd frontend
npm install
npm run dev
```

The frontend runs at `http://localhost:3000` using the Vite/Node SSR server and proxies `/api/v1` to the backend at `http://localhost:8080`. `VITE_INSTITUTION_CODE` selects the tenant for public admissions and sign-in; authenticated staff requests use the tenant assigned to their account. Staff access tokens are issued as HttpOnly cookies; set `COOKIE_SECURE=true` behind HTTPS (the default outside the local profile). Existing local-storage bearer sessions require one sign-in after this migration. For a persistent MySQL deployment, configure `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_DRIVER`, `JWT_SECRET`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD`, and `ADMISSIONS_DOCUMENT_DIRECTORY`. Use a unique random JWT secret and strong bootstrap password; do not use development defaults in production. For a new empty database, enable Flyway with `FLYWAY_ENABLED=true` and set `DDL_AUTO=validate`. Do not simply enable Flyway on an existing non-Flyway database: back it up, confirm its schema matches migrations V1–V7, and baseline it at version 7 before applying the remaining migrations. V8 assigns existing application data and user accounts to the initial MMI institution; V9 adds institution-consistent foreign keys for relationships between tenant-owned records; V10 adds the library catalogue/circulation and official-document tables; V11 adds academic faculties, schools, departments, and programme-to-department links; V111 adds application-fee snapshots and durable payment attempts; V167 adds MySQL full-text indexes. The initial institution’s name, timezone, and currency can be updated later through institution settings.

### Current end-to-end workflows

1. **Tenant and staff setup:** configure `VITE_INSTITUTION_CODE`, apply the database migrations using the safe procedure above, provision the first administrator, then invite staff and grant only the permissions needed for their work. Staff tenant scope comes from their account; public requests use the configured institution code.
2. **Academic setup:** create faculties/schools, departments, programmes, course units, and academic periods in the tenant-scoped academic workflows. Department ownership is retained on programmes, and activating a period deactivates the previous one.
3. **Admissions:** applicants create a separate portal account with email, international-format phone number, and password, verify email and phone independently, then manage applications from their account dashboard. Applications with a nonzero intake fee remain **Pending payment**; zero-fee applications are submitted immediately. Paid applications become **Submitted** only after server-side Flutterwave transaction verification. Applicants can upload documents, respond to offers, and complete registration details from their account. Existing reference/token applications remain accessible and can be linked after the verified account contacts match. Admissions staff review submitted applications with cursor pagination and MySQL full-text search, verify required documents, issue an offer, and record enrollment clearance; eligible accepted applicants can then be matriculated into a student record.
4. **Student records:** `/students/directory` reads, searches, filters, creates, and updates status on backend student records using keyset cursor pagination. MySQL searches with a token containing three or more alphanumeric characters use natural-language full-text matching rather than substring matching; short searches and H2 use the legacy substring behavior. CSV imports validate against active programme codes and create records individually; successful rows are not rolled back if a later row fails. CSV and JSON exports traverse all matching cursor pages. Other student subpages still need persistent APIs.
5. **Student registration:** staff can register an active student in an active course and period and view that student's registrations. Registration currently enforces duplicate and 30-credit checks; broader institutional policies are not implemented yet.
6. **Library:** `/library/catalogue` manages bibliographic titles and physical copies; circulation supports 14-day loans, a single renewal, returns, overdue tracking, and clearance checks. CSV and Excel imports accept `title` and `author`, plus optional `isbn`, `publisher`, `subject`, `publicationYear`, `barcode`/`barcodes`, and `location` columns. Imports are capped at 500 rows and report partial failures; exports include all matching catalogue pages. Overdue fees are not calculated until an institution configures a fine schedule and finance integration.
7. **Official documents:** `/administration/document-templates` supports editable drafts, immutable published versions, student-specific issuance, an audit register, print, and browser-generated branded PDFs with a reference, signature area, and footer. Supported placeholders are `{{studentName}}`, `{{studentNumber}}`, `{{issuedDate}}`, and `{{documentReference}}`.
8. **Reporting and export:** admissions application exports include all matching server pages. The `/reports` overview reads live admissions totals and generic operational-record summaries; the latter are not full finance, attendance, or academic-outcome reports.
9. **Release workflow:** validate a backup and migration plan in staging, apply migrations, run tenant-isolation and permission tests, exercise applicant-to-matriculation, registration, library, and document issuance flows, check restore procedures, then deploy and monitor.

The workflow is **not yet complete across all modules**. The V11 migration is authored but has not been applied to any database. Curriculum versions, prerequisites, grading configuration, course offerings, teaching, assessments, result moderation/publication, full student lifecycle, add/drop and approval policies, finance, campus services, detailed reporting, and several administration workflows still need persistent APIs, connected screens, and end-to-end tests. Institution/campus management remains a separate unfinished workflow. Library fine payments are not integrated with finance, and PDFs are rendered in the browser rather than digitally signed by the server. See the [remaining implementation roadmap](REMAINING_WORK.md) for prioritized work and acceptance criteria.

Docker Compose integration is disabled by default. To use the bundled MySQL service instead of an existing local server, set `DOCKER_COMPOSE_ENABLED=true`; it publishes container port `3306` on host port `3306` for Spring Boot readiness and JDBC connection discovery. This development mapping is exposed on host interfaces; do not use it with the sample credentials on an untrusted network.

For another local MySQL database or user, leave Compose disabled and set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `DB_DRIVER=com.mysql.cj.jdbc.Driver` in the backend's environment. Supply `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` there as well to seed or promote the Super Administrator. Keep passwords in your local environment or secret manager, not in source files.

Datadog metrics export is disabled by default, so local startup does not require a monitoring API key. To enable it in an environment configured for Datadog, set `DATADOG_METRICS_ENABLED=true` and provide `MANAGEMENT_DATADOG_METRICS_EXPORT_API_KEY` through the environment or a secret manager.

On startup, set both `BOOTSTRAP_ADMIN_EMAIL` and `BOOTSTRAP_ADMIN_PASSWORD` to create the Super Administrator, or to grant the Super Administrator role to the configured existing account. The role is assigned every permission seeded by the application, including admissions management. The existing account's password is not overwritten. Keep these values in your environment or secret manager; do not commit credentials.

For local email testing, use [Mailpit](https://github.com/axllent/mailpit), a free SMTP catcher that stores test messages locally instead of delivering them. Start it with `docker run -d --name institute-mailpit --restart unless-stopped -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 axllent/mailpit`; view captured mail at `http://localhost:8025`. Set `MAIL_HOST=127.0.0.1`, `MAIL_PORT=1025`, `MAIL_SMTP_AUTH=false`, and `MAIL_SMTP_STARTTLS=false` in `server/.env`, then restart the backend. No SMTP account is required.

Account invitations, password recovery, and email MFA require SMTP. For real delivery, replace the local Mailpit settings with your SMTP provider's `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, and `MAIL_FROM` values, plus `MAIL_SMTP_AUTH` / `MAIL_SMTP_STARTTLS` as required, and set `FRONTEND_BASE_URL` for links in messages. Keep SMTP credentials in environment variables or a secret manager. A Super Administrator can invite users from **Users & Roles**; invited users activate their accounts using the email link. Existing users can request a password reset from the login page, and can enroll in email-code MFA, an authenticator app, or both under **Settings → Security policy**. If both methods are enabled, either method can be selected at sign-in. MFA codes and activation/reset tokens expire and are single-use.

Admission submissions queue a confirmation for both email and SMS. Configure `AFRICASTALKING_USERNAME` and `AFRICASTALKING_API_KEY` alongside the SMTP settings; `AFRICASTALKING_SENDER_ID` is optional and `AFRICASTALKING_BASE_URL` defaults to the production API. Keep provider credentials in `server/.env` (ignored by Git), deployment environment variables, or a secret manager. SMS phone numbers must be submitted in international E.164 format. Delivery is asynchronous and can be monitored from the notification and integration health screens.

For paid admissions, intake application fees are charged in UGX. Set `FLUTTERWAVE_SECRET_KEY` and `FLUTTERWAVE_WEBHOOK_SECRET_HASH` from your Flutterwave account, and set `FRONTEND_BASE_URL` to the public frontend origin. Register `https://<api-host>/api/v1/admissions/payment-webhooks/flutterwave` as the Flutterwave webhook URL. Enable Uganda Mobile Money (MTN and Airtel) for the account; checkout requests Mobile Money Uganda and the applicant chooses the network in Flutterwave's hosted checkout. Use Flutterwave test credentials in non-production environments. The application is not marked submitted based on the browser redirect: the backend verifies the transaction reference, amount, and currency with Flutterwave before confirming payment. See the [Flutterwave admissions setup guide](docs/FLUTTERWAVE_ADMISSIONS.md) for deployment, webhook, applicant, and troubleshooting instructions.

The login page displays the bundled Peculiar Metropolitan Institute mark at `frontend/public/institution-logo.svg`, including inside the sign-in card. To show a different institution logo, set `VITE_INSTITUTION_LOGO_URL` in `frontend/.env.local` to a public image URL or a path served from `frontend/public` (for example `/my-institution-logo.png`). The bundled mark is used when the setting is empty or the configured image fails to load.

Applicants can submit up to six distinct programme choices in priority order. Applicant tracking and document actions require the access token returned at submission. Staff workflow and intake/report APIs require a backend-authenticated staff account with the corresponding admissions permissions. Uploaded files are stored outside the database in the configured private document directory; production deployments should use durable, access-controlled storage and malware scanning.

The API persists applications, choices, academic results, documents, history, intakes, capacity targets, and payment attempts. Admissions review-stage notifications, rate limiting, reviewer assignment/scoring, resumable drafts, and production object storage are not yet implemented.

## 🇺🇬 Uganda-Focused Capabilities

The platform is designed with the Ugandan tertiary education environment in mind.

- Uganda Shillings (UGX) as the default currency.
- Africa/Kampala timezone.
- Configurable academic years and semester structures.
- Configurable academic grading systems.
- Institution-specific admission requirements.
- Support for faculties, schools, departments and programmes.
- Configurable student identification and registration formats.
- Support for institution-specific fees and payment policies.
- Academic reporting aligned with institutional requirements.
- Configurable regulatory and accreditation reporting requirements.

The system should support institution-specific policies rather than assuming every Ugandan institution follows identical academic procedures.

## 🔐 Security

Security is a core requirement.

- Spring Security authentication and authorization.
- BCrypt password hashing.
- Role-based and permission-based access control.
- Input validation on frontend and backend.
- Secure API endpoints.
- Protection against unauthorized data access.
- Audit trails for sensitive operations.
- Environment-based secrets management.
- Secure file upload validation.
- Database backups and recovery procedures.
- HTTPS in production.
- Protection against common web application vulnerabilities.

## 🧪 Testing

The project should maintain automated tests across frontend and backend components.

**Backend**
- JUnit 5.
- Mockito.
- Spring Boot Test.
- Repository and service tests.
- API integration tests.

**Frontend**
- Vitest.
- React Testing Library.
- Component tests.
- Form validation tests.
- API integration tests.

**System**
- Authentication and authorization tests.
- Admission workflow tests.
- Course registration tests.
- Examination and results tests.
- Financial transaction tests.

## 🚀 Deployment

The application is designed to support containerized deployment.

A production environment may include:

- React frontend served through Nginx.
- Spring Boot backend container.
- MySQL database.
- Persistent document storage.
- Docker Compose orchestration.
- HTTPS reverse proxy.
- Automated database backups.
- CI/CD through GitHub Actions.

A sample Docker Compose configuration can be introduced as the infrastructure is implemented.

Set `PUBLIC_BASE_URL` to the externally reachable API origin to make registration-slip QR codes open
the public verification endpoint. TIMS appends the configured servlet context path; if the supplied URL
already ends with that path, it is not appended twice.

## 🗺️ Development Roadmap

- [ ] Project initialization and architecture setup.
- [ ] Database configuration and migrations.
- [ ] Authentication and authorization.
- [ ] Institution configuration.
- [ ] User and role management.
- [ ] Admissions management.
- [ ] Student information management.
- [ ] Academic structure management.
- [ ] Course registration.
- [ ] Timetable and attendance.
- [ ] Examination and results management.
- [ ] Finance and payments.
- [ ] Library management.
- [ ] Human resource management.
- [ ] Accommodation management.
- [ ] Notifications and communication.
- [ ] Reporting and analytics.
- [ ] Automated testing.
- [ ] Docker deployment.
- [ ] Production deployment and monitoring.

## 🤝 Contribution Guidelines

Contributions are welcome.

1. Fork the repository.
2. Create a feature branch.
3. Follow the established project architecture.
4. Write clean, maintainable and tested code.
5. Commit your changes with meaningful messages.
6. Push your branch.
7. Open a pull request.

Example:

```bash
git checkout -b feature/admissions-module

git add .

git commit -m "feat: implement admissions module"

git push origin feature/admissions-module
```

## 📌 Development Guidelines

- Follow consistent naming conventions.
- Keep modules independent and maintainable.
- Avoid unnecessary duplication.
- Use DTOs for API request and response objects.
- Validate all incoming data.
- Never expose passwords or sensitive records in API responses.
- Use database migrations for schema changes.
- Document important API endpoints.
- Write tests for critical business logic.
- Never commit credentials, secrets or production environment files.

## 📄 License

This project is intended to be distributed under the MIT License.

See the `LICENSE` file for details.

## 👨‍💻 Project Team

Developed as a technology initiative focused on modernizing tertiary institution administration and academic management in Uganda.

**Project:** Tertiary Institution Management System

**Focus:** Education Technology | Academic Information Systems | Digital Transformation

---

<p align="center">
  <strong>Transforming institutional operations through technology.</strong>
  <br>
  Built for efficient, transparent and connected higher education management.
</p>
