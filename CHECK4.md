# CHECK4 — Deep Module-by-Module Missing Features & Robustness Roadmap
## Comprehensive Audit of Forgotten, Advanced, and Enterprise-Grade Capabilities for TIMS

This document complements [CHECK.md](CHECK.md), [CHECK2.md](CHECK2.md), and [CHECK3.md](CHECK3.md) by identifying **remaining missing features, automation gaps, edge cases, and robustness upgrades** across every module in TIMS so the platform can operate as a production-grade, end-to-end Tertiary Institution Management System.

---

## 1. Admissions (`admissions`)
- **Automated Eligibility & Cut-Off Scoring Engine**: Auto-calculate weighted subject points (e.g., A-Level / Diploma / Mature Age entry) against programme minimum entry criteria and auto-flag ineligible vs. borderline applicants.
- **Application Fee Payment Gate**: Require verified application fee payment (via Mobile Money / Card / Bank slip) before transitioning an application from `DRAFT`/`SUBMITTED` to `SCREENING`.
- **Conditional vs. Unconditional Offer Letters**: Support conditional offers (e.g., pending final transcript/certificate) with automated expiry reminders and conversion to unconditional offers.
- **Branded Server-Side Admission Letter PDF**: Generate a formal, signed, QR-verifiable `ADMISSION_LETTER` PDF automatically on `OFFER_ISSUED` and attach it to the applicant portal.
- **Duplicate Applicant Detection**: Flag duplicate National IDs, Passport numbers, emails, or phone numbers across intakes to prevent multiple identities.
- **Batch Offer & Waitlist Promotion**: Bulk-issue offers by intake/programme cut-off and auto-promote waitlisted applicants when offers expire or are declined.

---

## 2. Student Management (`student`) & Student Workflows (`studentworkflows`)
- **Central Person / Unified Identity Graph**: Link `Applicant -> Student -> Alumni` (and Staff if an alumnus is hired) under one `person_id` so historical records remain unified across lifecycle transitions.
- **Student Digital ID Card Generation**: Generate printable/mobile Student ID cards with photo, barcode/QR code, validity dates, and lost-card replacement tracking.
- **Emergency / Guardian Portal Access**: Optional read-only guardian/parent view (if consented by student) for fee balances, attendance alerts, and academic standing.
- **Automated Progression & Probation Evaluation**: Scheduled end-of-semester job that evaluates published `CourseResult` GPAs against `InstitutionalRule` (`minProbationGpa`, `maxConsecutiveProbations`) to auto-create `AcademicProbationRecord`s and discontinuation recommendations.
- **Automated Credit Transfer Mapping**: When a `CreditTransferRequest` is approved, automatically record the exempted `CourseUnit` credits toward the student's `CurriculumVersion` degree audit so they count toward graduation without requiring re-registration.
- **Cross-Module `ApprovalEngineService` Routing**: Route multi-step student requests (Programme Change: Current Dept -> Receiving Dept -> Dean -> Registrar) through `ApprovalEngineService` with SLA timers and escalation instead of single-step decisions.

---

## 3. Academic Structure (`academic`) & Teaching / Timetabling (`teaching`)
- **Degree Audit / Curriculum Progress Tracker**: Real-time visual progress per student showing Core, Elective, and Audited credits completed vs. remaining toward graduation.
- **Prerequisite & Co-requisite Graph Enforcement**: Block course registration when prerequisite courses were failed or not yet taken (unless a formal waiver/exemption exists).
- **Automated Clash-Free Timetable Solver**: Detect and prevent lecturer, room/venue capacity, and student-cohort clashes when scheduling lectures and examinations.
- **Lecturer Workload & Overload Calculation**: Compute contact hours vs. contractual load per semester (`AcademicWorkPlan` + assigned offerings) and flag under/over-allocation for HR/Payroll.
- **Room & Facility Utilization Analytics**: Track seat occupancy, lab/equipment requirements, and peak-hour bottlenecks across campuses.

---

## 4. Course Registration & Lifecycle (`registration`, `lifecycle`)
- **Add/Drop Financial Re-assessment**: Automatically adjust tuition/per-credit invoices (`StudentFeeAssessment` / `Invoice`) when a student adds or drops courses after initial billing.
- **Late Registration Penalty Auto-Invoicing**: Automatically post a configured late-registration fee when a student registers between `closesOn` and `lateClosesOn` of a `RegistrationPeriod`.
- **Course Registration Slip & Audit Trail**: Auto-issue a versioned, QR-verifiable `COURSE_REGISTRATION_SLIP` whenever courses are registered, added, or dropped.
- **Bulk Skip-Reason Export & Remediation Queue**: Exportable CSV of students skipped during bulk Proof of Enrolment / Registration Confirmation / Exam Permit runs with exact blocker reasons (e.g., `Unverified Enrolment`, `Active Hold`, `Unpaid Tuition Threshold`).

---

## 5. Examinations & Assessment (`examinations`)
- **Automated GPA / CGPA & Award Classification Engine**: Deterministic calculation of semester GPA, cumulative GPA, credit-weighted averages, and degree classification (First Class, Second Upper, etc.) per `GradingScale`.
- **Retake Grade Policy Enforcement**: Automatically apply `InstitutionalRule.retakeGradePolicy` (`REPLACE`, `AVERAGE`, or `CAP_PASS`) when retake marks are published.
- **Anonymous Exam Script Coding / Blind Marking**: Generate random exam script barcodes/seat numbers so markers grade without seeing student names or numbers.
- **External Examiner Portal**: Time-boxed, read-only/moderation access for external examiners to review sample scripts, moderation reports, and sign off marksheets.
- **Biometric / QR Venue Check-in**: Mobile/tablet scanner endpoint for invigilators to scan `ExaminationPermit` QR codes at exam room doors, log attendance (`ExaminationAttendanceRecord`), and block revoked/ineligible permits in real time.
- **Senate Marksheet & Graduation List Export**: One-click Senate approval pack with pass/fail statistics, retake lists, missing-mark alerts, and borderline-case flags.

---

## 6. Finance, Scholarships & Accounting (`finance`, `scholarship`)
- **Double-Entry General Ledger & Chart of Accounts**: Full Chart of Accounts (Assets, Liabilities, Tuition Revenue, Waivers, Receivables) with trial balance, income statement, and balance sheet exports.
- **Automated Semester Billing Triggers**: Automatically generate `StudentFeeAssessment` and `POSTED` `Invoice`s upon semester registration or admission acceptance without manual trigger.
- **Payment Gateway & Bank Feed Integration**: Live webhook signature verification (HMAC-SHA256) for Mobile Money (MTN/Airtel), Pesapal/Flutterwave/Stripe, and automated bank statement MT940/CSV matching in `ReconciliationBatch`.
- **Automated Arrears & Instalment Reminders**: Scheduled `@Scheduled` jobs to send SMS/email reminders 7 days and 1 day before `PaymentPlanInstalment.dueOn`, and auto-place a `FinancialHold` on overdue instalments.
- **Multi-Currency Exchange Rate Table**: Daily/period FX rates so students paying in USD/EUR/KES settle UGX invoices accurately with realized FX gain/loss tracking.
- **Sponsor Bulk Invoicing & Consolidated Statements**: Generate a single consolidated invoice/statement for corporate/government sponsors covering all sponsored students.

---

## 7. Graduation & Alumni (`graduation`)
- **Automated Multi-Department Graduation Clearance**: Parallel clearance workflow across Finance (zero balance), Library (zero unreturned books/fines), Accommodation (room key/damages cleared), Lab/Assets, and Academic Registry.
- **Convocation / Ceremony Management**: Gown hire tracking, guest ticket allocation, seating order by award classification, and live ceremony check-in.
- **Tamper-Evident Digital Certificates & Transcripts**: Cryptographic digital signatures (SHA-256 + verifiable public QR verification portal) for `ACADEMIC_TRANSCRIPT` and `CERTIFICATE`.
- **Dedicated Alumni Portal**: Post-graduation self-service login for alumni to request transcripts, update employment/career outcomes, join mentorship networks, and donate.

---

## 8. Learning Management (`learning`)
- **Assignments, Quizzes & Online Submissions**: File/text assignment submissions, timed online quizzes with auto-grading, rubric grading, and plagiarism-check webhook hooks.
- **Gradebook-to-Examinations Sync**: Automatically push verified coursework/continuous-assessment (CA) totals from `learning` into `examinations` `AssessmentMark`s (e.g., 30%/40% CA weight).
- **Discussion Forums & Announcements**: Course-level threaded Q&A, lecturer announcements, and read receipts.
- **SCORM / LTI / Video Conferencing Integration**: Zoom/Teams/BigBlueButton live class links and attendance sync.

---

## 9. Library (`library`)
- **Barcode / RFID & ISBN Metadata Lookup**: Auto-populate book title, author, publisher, and edition via OpenLibrary/Google Books ISBN lookup and print spine barcode labels.
- **Overdue Fine Auto-Billing**: Automatically post overdue library fines to the student's `finance` ledger and block exam permits/graduation clearance until settled.
- **E-Library & Digital Repository**: Institutional thesis/dissertation repository with embargo controls and off-campus proxy/SSO access.
- **Self-Service Reservations & Hold Shelf**: Queue management when all copies are loaned, with automatic expiry notifications when a reserved book is returned.

---

## 10. Accommodation, Welfare & Internship (`accommodation`, `welfare`, `internship`)
- **Room Check-In / Check-Out Inventory & Damage Billing**: Condition checklists on move-in/move-out that auto-bill room damages to `finance` and block graduation clearance until resolved.
- **Welfare Case Confidentiality & Escalation**: Field-level encryption/restricted visibility for counselling/medical welfare notes, separate from general academic staff.
- **Internship Employer Verification & Logbooks**: External supervisor portal link (token-based) to sign off weekly student logbooks and submit final placement evaluations.

---

## 11. Staff, HR & Payroll (`staff`, `institutionalops`)
- **Automated Monthly Payroll Calculation Engine**: Auto-compute PAYE income tax, NSSF/pension, NHIF/health deductions, overtime/overload teaching allowances, and generate downloadable PDF payslips per staff member.
- **Staff Self-Service Portal**: Let staff view their own payslips, leave balances, contracts, teaching workload, and appraisal history in one dedicated `/staff/me` workspace.
- **Contract Expiry & Probation Alerts**: Automated notifications 60/30/14 days before fixed-term contracts or probation periods expire.
- **Recruitment & Applicant Tracking (ATS)**: Job postings, applicant shortlisting, interview panel scoring, and one-click conversion from hired candidate to `Staff` record.

---

## 12. Procurement, Assets & Governance (`procurement`, `governance`, `quality`)
- **3-Way Invoice Matching**: Enforce automated matching between `PurchaseOrder`, `GoodsReceivedNote`, and `SupplierInvoice` before releasing supplier payment.
- **Budget Encumbrance Check**: Validate `InstitutionalBudget` available balance before approving a `ProcurementRequisition` and automatically move funds from `committedAmount` to `spentAmount`.
- **Asset Depreciation & QR Tagging**: Track fixed asset depreciation schedules, preventive maintenance, custodian handovers, and disposal approvals.
- **Background SLA Escalation Scheduler**: `@Scheduled` cron jobs for `ApprovalEngineService` `slaHours` escalations and `CourseCoverageRecord` delayed-coverage alerts.
- **Quality Assurance Action Closure Tracking**: Link `QualityManagement` survey findings and accreditation recommendations to tracked corrective action plans with due dates.

---

## 13. Platform, Security, Audit & Integrations (`identity`, `security`, `audit`, `notifications`, `communications`, `reports`, `operations`)
- **Distributed Rate Limiting (Redis)**: Replace in-memory `RateLimitingFilter` counters with Redis-backed rate limiting for multi-instance horizontal scaling.
- **Webhook Signature Verification**: Enforce HMAC-SHA256 / shared-secret signature verification on `/finance/payment-provider-webhooks/**` and `/notifications/providers/africastalking/delivery-report` (currently `permitAll()`).
- **Malware Antivirus Scanning (ClamAV / ICAP)**: Integrate real antivirus scanning on uploaded files in `DocumentStorageService` in addition to magic-byte, ImageIO, and PDF directive checks.
- **Two-Factor Authentication (TOTP / Authenticator App)**: Support TOTP QR enrollment alongside email OTP codes, plus backup recovery codes and active session revocation.
- **Notification Delivery Retries & Dead-Letter Queue**: Automatic exponential-backoff retries and dead-letter monitoring for failed Email/SMS/WhatsApp dispatches.
- **Scheduled Report Delivery**: Allow admins to schedule weekly/monthly PDF/CSV executive reports (admissions, finance collection, attendance, exam pass rates) emailed automatically.
- **Regulatory & Government Compliance Exports**: Pre-built export packs for national regulators (e.g., NCHE, EMIS, tax authorities) and automated data retention/anonymization jobs (GDPR/Data Protection compliance).
- **Automated Backup & Disaster Recovery Verification**: Scheduled database + document storage backup verification alerts in `SystemAdministration`.
