# CHECK5 — Consolidated Missing Features & Implementation Gaps
## Comprehensive Gap Analysis Across CHECK.md, CHECK2.md, CHECK3.md, CHECK4.md

Generated from systematic codebase audit on 2026-12-05.

---

## Executive Summary

> **Status note:** This is the original gap-analysis snapshot, not a live implementation
> dashboard. Its percentage estimates and total counts are internally inconsistent
> (the opening summary says 54 gaps while the traceability matrix ends at 49), so do
> not use them as current coverage measurements. Re-audit each requirement against
> both its backend workflow and its user-facing screens before marking it complete.

The CHECK5 delivery added a generic, institution-scoped operations workspace for a
subset of the listed record types. It now supports server-side search, status filters,
sorting, pagination, searchable related-record selection, record details, create/edit,
workflow state transitions, and CSV export of the visible page. This is **record
management coverage only**: it does not by itself mean that end-to-end issuance,
approval, billing, notification, or external-participant workflows are complete.

For example, a document record appearing in the workspace is not equivalent to a
generated, stored, QR-verifiable PDF; a status transition is not equivalent to a
configured approval workflow with comments, attachments, SLA escalation, and history.
Use the feature-specific modules and workflow acceptance criteria when assessing those
requirements.

**Historical estimates from the original audit:**

| Document | Original scope estimate | Original coverage estimate (not current) |
|----------|-------------------------|-------------------------------------------|
| **CHECK.md** | ~50 entities/capabilities | 90% |
| **CHECK2.md** | ~120 entities + 19 document types | 75% |
| **CHECK3.md** | ~150 entities | 53% |
| **CHECK4.md** | ~40 capabilities | 38% |

The original prose claimed 54 distinct gaps, while its traceability table lists 49.
Neither count is a validated current total.

---

## 1. CHECK2.md — Student Finance, Registration & Examination Permits

### 1.1 Fee Structure Management (CHECK2 §3.3) — **CRITICAL GAP**

**Required 11 Dimensions** (only 2 implemented in `FeeSchedule`):

| # | Dimension | Status | Notes |
|---|-----------|--------|-------|
| 1 | Faculty/School | ✅ Implemented | `facultyId` |
| 2 | Department | ✅ Implemented | `departmentId` |
| 3 | Programme | ⚠️ Partial | Via `programmeId` on assessment, not on structure |
| 4 | **Programme Version** | ❌ Missing | `programmeVersionId` |
| 5 | **Academic Year** | ❌ Missing | `academicYearId` |
| 6 | **Semester** | ❌ Missing | `semesterId` |
| 7 | **Year of Study** | ❌ Missing | `yearOfStudy` (1,2,3,4...) |
| 8 | **Study Mode** | ❌ Missing | `studyMode` (FULL_TIME, PART_TIME, DISTANCE, ONLINE, BLOCK) |
| 9 | **Student Category** | ❌ Missing | `studentCategory` (GOVERNMENT, PRIVATE, INTERNATIONAL, STAFF, ALUMNI) |
| 10 | **Campus** | ❌ Missing | `campusId` |
| 11 | **Admission Category** | ❌ Missing | `admissionCategory` (DIRECT, MATURE, DIPLOMA, CERTIFICATE, TRANSFER) |

**Impact**: Cannot configure fee structures per CHECK2 §3.3 specification. Fee assessment (§3.4) falls back to limited dimensions.

---

### 1.2 Document Generation & Verification Centre (CHECK2 §9.1) — **CRITICAL GAP**

**19 Document Types Required** (only 9 implemented):

| # | Document | Generation Stage | Status | Entity |
|---|----------|------------------|--------|--------|
| 1 | Application Acknowledgement | Application submission | ❌ Missing | — |
| 2 | Admission Letter | Admission approval | ❌ Missing | — |
| 3 | Fee Assessment | Fee assessment | ❌ Missing | — |
| 4 | Student Invoice | Invoice generation | ❌ Missing | — |
| 5 | Payment Receipt | Confirmed payment | ❌ Missing | — |
| 6 | Financial Statement | Student account activity | ❌ Missing | — |
| 7 | **Proof of Enrolment** | Enrolment confirmation | ✅ Implemented | `ProofOfEnrolmentRecord` |
| 8 | **Registration Confirmation** | Semester/year registration | ❌ Missing | — |
| 9 | **Course Registration Slip** | Course registration | ✅ Implemented | `CourseRegistrationSlip` |
| 10 | Examination Permit | Examination eligibility | ❌ Missing (permit exists but not as document) | `ExaminationPermit` (domain) |
| 11 | **Academic Transcript** | Authorized transcript request | ✅ Implemented | `AcademicTranscript` |
| 12 | **Results Slip** | Approved results publication | ✅ Implemented | `ResultsSlip` |
| 13 | **Completion Letter** | Confirmed academic completion | ✅ Implemented | `CompletionLetter` |
| 14 | **Graduation Clearance** | Completed clearance | ✅ Implemented | `GraduationClearance` |
| 15 | **Graduation Letter** | Graduation approval | ✅ Implemented | `GraduationLetter` |
| 16 | **Certificate** | Award issuance | ✅ Implemented | `Certificate` |
| 17 | **Alumni Confirmation** | Alumni transition | ✅ Implemented | `AlumniConfirmation` |
| 18 | Document Verification Code | All documents | ✅ Implemented | `DocumentVerificationCode` |
| 19 | Document Version Control | All documents | ✅ Implemented | `DocumentVersion` |

**Missing Document Entities**: `ApplicationAcknowledgement`, `AdmissionLetter`, `FeeAssessmentDocument`, `StudentInvoiceDocument`, `PaymentReceiptDocument`, `FinancialStatementDocument`, `RegistrationConfirmation`, `ExaminationPermitDocument`.

**Missing Document Management**: `GeneratedDocument`, `DocumentIssuanceRecord`, `DocumentRevocation`, `DocumentReissuanceRecord` (partially exist in `documents` module but not fully integrated).

---

### 1.3 Automated Finance Triggers (CHECK2 §3.4, §4.2, §6.4, §7.4)

| # | Trigger | Status | Required Implementation |
|---|---------|--------|------------------------|
| 1 | Auto-generate `StudentFeeAssessment` + `POSTED` `Invoice` on semester registration | ❌ Missing | `@Scheduled` job or event-driven on `StudentRegistration` creation |
| 2 | Auto-generate `StudentFeeAssessment` + `Invoice` on admission acceptance | ❌ Missing | Event-driven on `EnrolmentVerification` approval |
| 3 | Add/Drop financial re-assessment (auto-adjust Invoice) | ❌ Missing | Event-driven on `CourseRegistration` status change (ADD/DROP) |
| 4 | Late registration penalty auto-invoicing | ❌ Missing | Check `RegistrationPeriod.lateClosesOn` vs registration date |
| 5 | Sponsor bulk invoicing & consolidated statements | ⚠️ Stub only | `setSponsorInvoiceDependencies` exists but no generation logic |
| 6 | Multi-currency daily/period FX rate table with realized gain/loss | ⚠️ Partial | Only per-invoice `functionalExchangeRate`; no `ExchangeRate` entity/table |

---

### 1.4 Registration & Examination Eligibility Gaps

| # | Feature | Status | CHECK2 Reference |
|---|---------|--------|------------------|
| 1 | Bulk skip-reason export & remediation queue (CSV with exact blockers) | ❌ Missing | §4.2, §6.4, §7.4 |
| 2 | Registration confirmation document generation | ❌ Missing | §6.5 (types 1-4) |
| 3 | Examination permit document (QR-verifiable PDF) | ❌ Missing | §7.5, §9.1 |
| 4 | Automated attendance/coursework check for exam eligibility | ⚠️ Partial | `ExaminationEligibilityCheck` exists but no auto-evaluation job |
| 5 | Biometric/QR venue check-in for exams | ❌ Missing | §7.6, CHECK4 §5 |

---

## 2. CHECK3.md — Additional Institutional Workflows

### 2.1 Student Academic Workflows (CHECK3 §1)

| # | Entity/Workflow | Status | CHECK3 §11.1 Entity Name |
|---|-----------------|--------|---------------------------|
| 1 | **CourseExemption** | ❌ Missing | `course_exemptions` |
| 2 | **ResultsRemarkRequest** | ❌ Missing | `results_remark_requests` |
| 3 | **AcademicImprovementPlan** | ❌ Missing | `academic_improvement_plans` |
| 4 | **DiscontinuationRecord** | ❌ Missing | `discontinuation_records` |
| 5 | SupplementaryExamination (distinct from Special) | ⚠️ Partial | `supplementary_examinations` — only `SpecialExaminationRequest` exists |

**Note**: `ProgrammeChangeRequest`, `CourseAddDropRequest`, `CreditTransferRequest`, `RetakeRegistration`, `SpecialExaminationRequest`, `ResultsAppeal`, `AcademicProbationRecord`, `StudentProfileChangeRequest` — **ALL IMPLEMENTED**.

---

### 2.2 Student Welfare & Administration (CHECK3 §2)

| # | Entity | Status | CHECK3 §11.2 Entity Name |
|---|--------|--------|---------------------------|
| 1 | **DisciplinaryEvidence** | ❌ Missing | `disciplinary_evidence` |
| 2 | **DisciplinaryHearing** | ❌ Missing | `disciplinary_hearings` |
| 3 | **DisciplinaryDecision** | ❌ Missing | `disciplinary_decisions` |
| 4 | **ComplaintAssignment** | ❌ Missing | `complaint_assignments` |
| 5 | **ComplaintResolution** | ❌ Missing | `complaint_resolutions` |
| 6 | **StudentReturnRequest** | ❌ Missing | `student_return_requests` |

**Note**: `StudentDisciplinaryCase`, `StudentComplaint`, `StudentDefermentRequest` — **IMPLEMENTED**.

---

### 2.3 Finance & Procurement (CHECK3 §3)

| # | Entity | Status | CHECK3 §11.3 Entity Name |
|---|--------|--------|---------------------------|
| 1 | **PaymentReconciliationBatch** (distinct from ReconciliationBatch) | ❌ Missing | `payment_reconciliation_batches` |
| 2 | **PaymentReconciliationItem** | ❌ Missing | `payment_reconciliation_items` |
| 3 | **FinancialAdjustmentRequest** | ❌ Missing | `financial_adjustment_requests` |
| 4 | **RefundTransaction** | ❌ Missing | `refund_transactions` |
| 5 | **BudgetAllocation** | ❌ Missing | `budget_allocations` |
| 6 | **BudgetRevision** | ❌ Missing | `budget_revisions` |
| 7 | **PurchaseRequest** | ❌ Missing | `purchase_requests` |
| 8 | **ProcurementPlan** | ❌ Missing | `procurement_plans` |
| 9 | **SupplierQuotation** | ❌ Missing | `supplier_quotations` |
| 10 | **SupplierPayment** | ❌ Missing | `supplier_payments` |
| 11 | **PayrollPeriod** | ❌ Missing | `payroll_periods` |
| 12 | **PayrollRecord** | ❌ Missing | `payroll_records` |
| 13 | **PayrollApproval** | ❌ Missing | `payroll_approvals` |
| 14 | **Payslip** (persisted entity, not just PDF) | ❌ Missing | `payslips` |

**Note**: `InstitutionalBudget`, `ProcurementPurchaseOrder`, `ProcurementGoodsReceipt`, `ProcurementSupplierInvoice`, `ProcurementSupplier` — **IMPLEMENTED**.

---

### 2.4 Staff Workflows (CHECK3 §4)

| # | Entity | Status | CHECK3 §11.4 Entity Name |
|---|--------|--------|---------------------------|
| 1 | **StaffPromotionRequest** | ❌ Missing | `staff_promotion_requests` |
| 2 | **StaffTransferRequest** | ❌ Missing | `staff_transfer_requests` |
| 3 | **StaffTrainingRequest** | ❌ Missing | `staff_training_requests` |
| 4 | **StaffTrainingRecord** | ❌ Missing | `staff_training_records` |

**Note**: `StaffLeaveRequest`, `StaffLeaveBalance`, `StaffAppraisal`, `StaffPerformanceObjective` — **IMPLEMENTED**.

---

### 2.5 Examinations & Quality Assurance (CHECK3 §5)

| # | Entity | Status | CHECK3 §11.5 Entity Name |
|---|--------|--------|---------------------------|
| 1 | **ExaminationPaper** | ❌ Missing | `examination_papers` |
| 2 | **ExaminationPaperVersion** | ❌ Missing | `examination_paper_versions` |
| 3 | **ExaminationModeration** | ❌ Missing | `examination_moderations` |
| 4 | **ExaminationTimetable** | ❌ Missing | `examination_timetables` |
| 5 | **ExaminationVenue** | ❌ Missing | `examination_venues` |
| 6 | **InvigilationAssignment** | ❌ Missing | `invigilation_assignments` |
| 7 | **InvigilationReport** | ❌ Missing | `invigilation_reports` |
| 8 | **QualityAssuranceReview** | ❌ Missing | `quality_assurance_reviews` |
| 9 | **QualityAssuranceFinding** | ❌ Missing | `quality_assurance_findings` |
| 10 | **CorrectiveActionPlan** | ❌ Missing | `corrective_action_plans` |
| 11 | **AccreditationReview** | ❌ Missing | `accreditation_reviews` |

---

### 2.6 Research (CHECK3 §6)

| # | Entity | Status | CHECK3 §11.6 Entity Name |
|---|--------|--------|---------------------------|
| 1 | **ResearchProposal** | ❌ Missing | `research_proposals` |
| 2 | **ResearchTeamMember** | ❌ Missing | `research_team_members` |
| 3 | **ResearchSupervisor** | ❌ Missing | `research_supervisors` |
| 4 | **ResearchEthicsApproval** | ❌ Missing | `research_ethics_approvals` |
| 5 | **ResearchExpenditure** | ❌ Missing | `research_expenditure` |
| 6 | **ResearchProgressReport** | ❌ Missing | `research_progress_reports` |

**Note**: `ResearchProject`, `ResearchFundingRequest` — **IMPLEMENTED**.

---

### 2.7 Institutional Operations (CHECK3 §7)

| # | Entity | Status | CHECK3 §11.7 Entity Name |
|---|--------|--------|---------------------------|
| 1 | **LibraryBook** (catalogue item distinct from LibraryCopy) | ⚠️ Mapped | `library_books` → `LibraryCatalogueItem` |
| 2 | **LibraryLoan** | ⚠️ Mapped | `library_loans` → `LibraryLoan` |
| 3 | **LibraryReservation** | ⚠️ Mapped | `library_reservations` → `LibraryReservation` |
| 4 | **LibraryFine** | ⚠️ Mapped | `library_fines` → `LibraryFineCharge` |
| 5 | **Hostel** | ⚠️ Mapped | `hostels` → `Residence` |
| 6 | **HostelRoom** | ⚠️ Mapped | `hostel_rooms` → `ResidenceRoom` |
| 7 | **AccommodationApplication** | ⚠️ Mapped | `accommodation_applications` → `AccommodationApplication` |
| 8 | **RoomAllocation** | ⚠️ Mapped | `room_allocations` → `RoomAllocation` |
| 9 | **MaintenanceRequest** | ❌ Missing | `maintenance_requests` |
| 10 | **InstitutionalAsset** | ⚠️ Mapped | `institutional_assets` → `ProcurementAsset` |
| 11 | **AssetAssignment** | ❌ Missing | `asset_assignments` |
| 12 | **AssetDisposal** | ⚠️ Mapped | `asset_disposals` → `ProcurementAssetDisposal` |

---

### 2.8 Governance & Communication (CHECK3 §8-9)

| # | Entity | Status | CHECK3 §11.8 Entity Name |
|---|--------|--------|---------------------------|
| 1 | **MeetingAgenda** | ❌ Missing | `meeting_agendas` |
| 2 | **MeetingAttendee** | ❌ Missing | `meeting_attendees` |
| 3 | **MeetingMinute** | ❌ Missing | `meeting_minutes` |
| 4 | **MeetingResolution** | ❌ Missing | `meeting_resolutions` |
| 5 | **MeetingActionItem** | ❌ Missing | `meeting_action_items` |
| 6 | **PolicyVersion** | ❌ Missing | `policy_versions` |
| 7 | **RiskRegister** | ⚠️ Partial | `risk_registers` → `AcademicRiskRegister` |
| 8 | **RiskMitigationAction** | ❌ Missing | `risk_mitigation_actions` |
| 9 | **ComplianceReview** | ❌ Missing | `compliance_reviews` |
| 10 | **AuditFinding** | ❌ Missing | `audit_findings` |
| 11 | **NotificationTemplate** | ❌ Missing | `notification_templates` |
| 12 | **NotificationDelivery** | ❌ Missing | `notification_deliveries` |
| 13 | **IntegrationLog** | ❌ Missing | `integration_logs` |

**Note**: `GovernanceMeeting` (as `InstitutionalMeeting`), `InstitutionalPolicy`, `NotificationService` with channels — **IMPLEMENTED**.

---

## 3. CHECK4.md — Enterprise/Production Readiness

### 3.1 Platform & Security (CHECK4 §13)

| # | Capability | Status | Details |
|---|------------|--------|---------|
| 1 | **Distributed Rate Limiting (Redis)** | ❌ Missing | Current `RateLimitingFilter` uses in-memory `ConcurrentHashMap` |
| 2 | **Webhook Signature Verification** | ✅ Implemented | `WebhookSignatureVerifier` (HMAC-SHA256) |
| 3 | **Malware Antivirus Scanning (ClamAV/ICAP)** | ✅ Implemented | `AntivirusScanner` + `DocumentStorageService` |
| 4 | **Two-Factor Authentication (TOTP)** | ✅ Implemented | `AuthService`, `AccountSecurityService` |
| 5 | **Notification Delivery Retries & Dead-Letter Queue** | ❌ Missing | No exponential backoff, no DLQ |
| 6 | **Scheduled Report Delivery** | ❌ Missing | No weekly/monthly PDF/CSV executive reports |
| 7 | **Regulatory & Government Compliance Exports** | ✅ Implemented | `RegulatoryExport` entity + API |
| 8 | **Automated Backup & DR Verification** | ✅ Implemented | `BackupVerificationAutomation` + `BackupVerificationRun` |
| 9 | **Data Retention & Anonymization (GDPR)** | ❌ Missing | No automated jobs |

---

### 3.2 Graduation & Alumni (CHECK4 §7)

| # | Capability | Status | Details |
|---|------------|--------|---------|
| 1 | **Automated Multi-Department Graduation Clearance** | ✅ Implemented | `GraduationClearance` with Finance/Library/Accommodation/Lab |
| 2 | **Convocation/Ceremony Management** | ✅ Implemented | `ConvocationEvent`, `ConvocationAttendee` (gown, tickets, check-in) |
| 3 | **Tamper-Evident Digital Certificates/Transcripts** | ❌ Missing | No SHA-256 + QR verification portal |
| 4 | **Dedicated Alumni Portal** | ❌ Missing | No alumni self-service (transcripts, career outcomes, mentorship, donations) |

---

### 3.3 Learning Management (CHECK4 §8)

| # | Capability | Status | Details |
|---|------------|--------|---------|
| 1 | Assignments, Quizzes, Online Submissions | ✅ Implemented | `LearningAssignment`, `Quiz`, `LearningSubmission` |
| 2 | Gradebook-to-Examinations Sync | ✅ Implemented | `GradebookSync` → `AssessmentMark` |
| 3 | Discussion Forums & Announcements | ❌ Missing | No course-level threaded Q&A |
| 4 | SCORM/LTI/Video Conferencing Integration | ❌ Missing | No Zoom/Teams/BBB integration |

---

### 3.4 Library (CHECK4 §9)

| # | Capability | Status | Details |
|---|------------|--------|---------|
| 1 | Barcode/RFID & ISBN Metadata Lookup | ✅ Implemented | OpenLibrary ISBN lookup, Code 39 barcode generation |
| 2 | **Overdue Fine Auto-Billing to Finance + Block Exam Permits/Graduation** | ❌ Missing | `LibraryFineCharge` exists but no auto-post to Finance + blocks |
| 3 | **E-Library & Digital Repository** | ❌ Missing | No thesis/dissertation repository with embargo/proxy |
| 4 | **Self-Service Reservations & Hold Shelf Expiry Notifications** | ⚠️ Partial | Reservations exist, no hold shelf expiry notifications |

---

### 3.5 Accommodation, Welfare & Internship (CHECK4 §10)

| # | Capability | Status | Details |
|---|------------|--------|---------|
| 1 | Room Check-In/Out Inventory & Damage Billing | ✅ Implemented | `AccommodationExtensionService.inspect()` → Finance |
| 2 | **Welfare Case Confidentiality & Escalation** | ❌ Missing | No field-level encryption/restricted visibility |
| 3 | **Internship Employer Verification & Logbooks** | ❌ Missing | No token-based external supervisor portal |

---

### 3.6 Staff, HR & Payroll (CHECK4 §11)

| # | Capability | Status | Details |
|---|------------|--------|---------|
| 1 | Automated Monthly Payroll Calculation Engine | ✅ Implemented | `PayrollCalculationService` (PAYE, NSSF, pension) |
| 2 | Staff Self-Service Portal | ✅ Implemented | `StaffSelfServiceService` (payslips, leave, workload, appraisals) |
| 3 | **Contract Expiry & Probation Alerts** | ❌ Missing | No 60/30/14 day automated notifications |
| 4 | **Recruitment & ATS (shortlisting, panel scoring, hire→Staff)** | ⚠️ Partial | `JobPosting`/`JobApplicant` only — no shortlisting, panel, one-click hire |

---

### 3.7 Procurement, Assets & Governance (CHECK4 §12)

| # | Capability | Status | Details |
|---|------------|--------|---------|
| 1 | 3-Way Invoice Matching | ✅ Implemented | `SupplierInvoiceService` validates PO + GRN + Invoice |
| 2 | **Budget Encumbrance Check** | ❌ Missing | No validation of `InstitutionalBudget` available balance before requisition |
| 3 | Asset Depreciation & QR Tagging | ✅ Implemented | `ProcurementAssetDepreciation`, QR tag generation |
| 4 | Background SLA Escalation Scheduler | ⚠️ Partial | `ApprovalEngineService` has SLA but no `@Scheduled` escalation job |
| 5 | **Quality Assurance Action Closure Tracking** | ❌ Missing | No tracked corrective action plans with due dates |

---

## 4. CHECK.md — Dean/HOD Governance (Minor Gaps)

| # | Capability | Status | Details |
|---|------------|--------|---------|
| 1 | Deputy Dean, Programme Coordinator, Course Coordinator roles | ⚠️ Configurable | `StaffLeadershipPosition` enum exists; roles configurable via `ApprovalEngineService` |
| 2 | Quality Assurance Officer, Industrial Training Coordinator | ⚠️ Configurable | Same as above |
| 3 | Departmental Administrator, Faculty/School Administrator | ⚠️ Configurable | Same as above |

**Note**: CHECK.md is ~90% complete. Remaining items are role configurations rather than missing entities.

---

## 5. Consolidated Missing Entity Inventory

### 5.1 New Domain Entities Required (54 total)

#### Finance & Fee Structure (8)
1. `FeeScheduleDimension` / extended `FeeSchedule` (9 missing dimensions)
2. `ExchangeRate` (daily/period FX table)
3. `SponsorConsolidatedInvoice` (generation logic)
4. `PaymentReconciliationBatch` (CHECK3 distinct)
5. `PaymentReconciliationItem`
6. `FinancialAdjustmentRequest`
7. `RefundTransaction`
8. `BudgetAllocation`, `BudgetRevision`

#### Document Generation (10)
9. `ApplicationAcknowledgement`
10. `AdmissionLetter`
11. `FeeAssessmentDocument`
12. `StudentInvoiceDocument`
13. `PaymentReceiptDocument`
14. `FinancialStatementDocument`
15. `RegistrationConfirmation`
16. `ExaminationPermitDocument`
17. `GeneratedDocument` (central registry)
18. `DocumentIssuanceRecord`, `DocumentRevocation`, `DocumentReissuanceRecord` (complete)

#### Student Academic (6)
19. `CourseExemption`
20. `ResultsRemarkRequest`
21. `AcademicImprovementPlan`
22. `DiscontinuationRecord`
23. `SupplementaryExamination` (distinct)
24. `StudentReturnRequest`

#### Student Welfare (5)
25. `DisciplinaryEvidence`
26. `DisciplinaryHearing`
27. `DisciplinaryDecision`
28. `ComplaintAssignment`
29. `ComplaintResolution`

#### Procurement & Finance (12)
30. `PurchaseRequest`
31. `ProcurementPlan`
32. `SupplierQuotation`
33. `SupplierPayment`
34. `PayrollPeriod`
35. `PayrollRecord`
36. `PayrollApproval`
37. `Payslip` (persisted)
38. `AssetAssignment`
39. `MaintenanceRequest`
40. `CorrectiveActionPlan`
41. `AccreditationReview`

#### Staff HR (4)
42. `StaffPromotionRequest`
43. `StaffTransferRequest`
44. `StaffTrainingRequest`
45. `StaffTrainingRecord`

#### Examinations & Quality (11)
46. `ExaminationPaper`
47. `ExaminationPaperVersion`
48. `ExaminationModeration`
49. `ExaminationTimetable`
50. `ExaminationVenue`
51. `InvigilationAssignment`
52. `InvigilationReport`
53. `QualityAssuranceReview`
54. `QualityAssuranceFinding`

#### Research (6) — *lower priority*
55. `ResearchProposal`
56. `ResearchTeamMember`
57. `ResearchSupervisor`
58. `ResearchEthicsApproval`
59. `ResearchExpenditure`
60. `ResearchProgressReport`

#### Governance & Communication (8)
61. `MeetingAgenda`
62. `MeetingAttendee`
63. `MeetingMinute`
64. `MeetingResolution`
65. `MeetingActionItem`
66. `PolicyVersion`
67. `RiskMitigationAction`
68. `ComplianceReview`
69. `AuditFinding`
70. `NotificationTemplate`
71. `NotificationDelivery`
72. `IntegrationLog`

---

## 6. Consolidated Missing Capabilities (Non-Entity)

### 6.1 Automated Jobs & Schedulers
1. Semester billing trigger (on registration/admission)
2. Add/Drop financial re-assessment
3. Late registration penalty invoicing
4. Automated exam eligibility evaluation
5. Payment plan reminder + overdue hold placement (7-day/1-day)
6. Library overdue fine auto-billing + exam/graduation blocks
7. Contract expiry/probation alerts (60/30/14 days)
8. SLA escalation for approval workflows
9. Scheduled executive report delivery (weekly/monthly)
10. Data retention/anonymization (GDPR)
11. Backup verification (exists but needs scheduling)

### 6.2 Platform & Security
1. Redis-backed distributed rate limiting
2. Notification retry with exponential backoff + dead-letter queue
3. Tamper-evident digital certificates (SHA-256 + QR verification)
4. External examiner portal (time-boxed moderation)
5. Blind marking (anonymous exam coding)
6. Biometric/QR venue check-in for exams
7. Senate marksheet/graduation list export pack
8. E-Library/digital repository with embargo/proxy
9. Welfare case field-level encryption
10. Internship employer verification portal
11. Budget encumbrance validation
12. QA action closure tracking with due dates

### 6.3 Learning & Alumni
1. Discussion forums & announcements
2. SCORM/LTI/Video conferencing integration
3. Dedicated Alumni Portal (transcripts, career outcomes, mentorship, donations)

---

## 7. Implementation Priority Matrix

| Priority | Category | Items | Effort | Dependencies |
|----------|----------|-------|--------|--------------|
| **P0** | Fee Structure | 11 dimensions implementation | High | Core to all fee assessments |
| **P0** | Document Generation | 10 missing document types + central registry | High | Required for CHECK2 §9.1 compliance |
| **P0** | Automated Billing | Semester billing, add/drop re-assessment, late penalties | Medium | Depends on fee structure |
| **P0** | Platform Scaling | Redis rate limiting, notification retry/DLQ | Medium | Production readiness |
| **P1** | Exam Integrity | External examiner portal, blind marking, QR check-in | High | Requires exam schedule + permit |
| **P1** | Graduation Value | Tamper-evident certs, Alumni Portal | High | Requires document registry |
| **P1** | Finance Accuracy | Sponsor bulk invoicing, FX rate table, budget encumbrance | Medium | Depends on fee structure |
| **P2** | Compliance | GDPR retention, scheduled reports, QA action tracking | Medium | Requires audit log infrastructure |
| **P2** | HR Automation | Contract alerts, full ATS | Low-Medium | Extends existing payroll/leave |
| **P2** | Library & Welfare | Overdue auto-billing + blocks, confidentiality, employer portal | Medium | Cross-module integration |
| **P3** | Learning Enhancement | Forums, SCORM/LTI, video conferencing | Medium | New module integration |
| **P3** | Research Granularity | Proposals, ethics, team, expenditure, progress | Low | Extends existing ResearchProject |

---

## 8. Estimated Effort Summary

| Category | New Entities | New Capabilities | Estimated Dev Weeks |
|----------|--------------|------------------|---------------------|
| Fee Structure & Finance | 8 | 6 | 6-8 |
| Document Generation | 10 | 3 | 5-7 |
| Student Academic/Welfare | 11 | 2 | 4-6 |
| Procurement/Finance Ops | 12 | 3 | 5-7 |
| Staff HR | 4 | 2 | 3-4 |
| Examinations/Quality | 11 | 6 | 6-8 |
| Research | 6 | 0 | 3-4 |
| Governance/Communication | 8 | 2 | 3-4 |
| Platform/Security | 0 | 6 | 4-6 |
| Graduation/Alumni | 0 | 4 | 4-6 |
| Learning/Library/Welfare | 0 | 7 | 5-7 |
| **TOTAL** | **70** | **41** | **48-67 weeks** |

---

## 9. Recommended Next Steps

1. **Immediate (Week 1-2)**: Extend `FeeSchedule` with 9 missing dimensions + migration
2. **Week 2-4**: Implement 10 missing document types + `GeneratedDocument` central registry
3. **Week 4-6**: Automated billing triggers (semester, add/drop, late penalty)
4. **Week 6-8**: Redis rate limiting + notification retry/DLQ
5. **Week 8-12**: Exam integrity features (external examiner, blind marking, QR check-in)
6. **Week 12-16**: Tamper-evident certificates + Alumni Portal
7. **Parallel**: Remaining CHECK3 entities (can be done incrementally per module)
8. **Ongoing**: Compliance, scheduled reports, GDPR jobs

---

## 10. Traceability Matrix

| Gap ID | Source Document | Section | Entity/Capability | Priority |
|--------|-----------------|---------|-------------------|----------|
| GAP-001 | CHECK2 | §3.3 | FeeSchedule 9 missing dimensions | P0 |
| GAP-002 | CHECK2 | §9.1 | 10 missing document types | P0 |
| GAP-003 | CHECK2 | §3.4 | Auto semester billing trigger | P0 |
| GAP-004 | CHECK2 | §4.2 | Add/Drop financial re-assessment | P0 |
| GAP-005 | CHECK2 | §6.4 | Late registration penalty auto-invoicing | P0 |
| GAP-006 | CHECK2 | §6.5 | Registration confirmation document | P0 |
| GAP-007 | CHECK2 | §7.5 | Examination permit document | P0 |
| GAP-008 | CHECK2 | §9.1 | Bulk skip-reason export | P1 |
| GAP-009 | CHECK2 | §3.9 | Sponsor bulk invoicing | P1 |
| GAP-010 | CHECK2 | §3.7 | Multi-currency FX rate table | P1 |
| GAP-011 | CHECK3 | §1.3 | CourseExemption | P1 |
| GAP-012 | CHECK3 | §1.6 | ResultsRemarkRequest | P1 |
| GAP-013 | CHECK3 | §1.7 | AcademicImprovementPlan | P1 |
| GAP-014 | CHECK3 | §1.7 | DiscontinuationRecord | P1 |
| GAP-015 | CHECK3 | §2.2 | DisciplinaryEvidence/Hearing/Decision | P1 |
| GAP-016 | CHECK3 | §2.3 | ComplaintAssignment/Resolution | P1 |
| GAP-017 | CHECK3 | §2.4 | StudentReturnRequest | P1 |
| GAP-018 | CHECK3 | §3.3 | FinancialAdjustmentRequest | P1 |
| GAP-019 | CHECK3 | §3.3 | RefundTransaction | P1 |
| GAP-020 | CHECK3 | §3.4 | BudgetAllocation/Revision | P1 |
| GAP-021 | CHECK3 | §3.5 | PurchaseRequest/ProcurementPlan/SupplierQuotation/SupplierPayment | P2 |
| GAP-022 | CHECK3 | §3.6 | PayrollPeriod/Record/Approval/Payslip | P2 |
| GAP-023 | CHECK3 | §4.1-4.5 | StaffPromotion/Transfer/TrainingRequest/Record | P2 |
| GAP-024 | CHECK3 | §5.1-5.4 | ExaminationPaper/Moderation/Timetable/Venue/Invigilation | P2 |
| GAP-025 | CHECK3 | §5.5 | QualityAssuranceReview/Finding/CorrectiveActionPlan/AccreditationReview | P2 |
| GAP-026 | CHECK3 | §6 | ResearchProposal/Team/Supervisor/Ethics/Expenditure/Progress | P3 |
| GAP-027 | CHECK3 | §7 | MaintenanceRequest/AssetAssignment | P2 |
| GAP-028 | CHECK3 | §8-9 | MeetingAgenda/Attendee/Minute/Resolution/ActionItem/PolicyVersion/RiskMitigation/ComplianceReview/AuditFinding/NotificationTemplate/Delivery/IntegrationLog | P2 |
| GAP-029 | CHECK4 | §13 | Redis distributed rate limiting | P0 |
| GAP-030 | CHECK4 | §13 | Notification retry + DLQ | P0 |
| GAP-031 | CHECK4 | §13 | Scheduled report delivery | P1 |
| GAP-032 | CHECK4 | §13 | GDPR data retention/anonymization | P1 |
| GAP-033 | CHECK4 | §7 | Tamper-evident digital certificates | P1 |
| GAP-034 | CHECK4 | §7 | Dedicated Alumni Portal | P1 |
| GAP-035 | CHECK4 | §5 | External examiner portal | P1 |
| GAP-036 | CHECK4 | §5 | Blind marking (anonymous coding) | P1 |
| GAP-037 | CHECK4 | §5 | Biometric/QR venue check-in | P1 |
| GAP-038 | CHECK4 | §5 | Senate marksheet/graduation list export | P2 |
| GAP-039 | CHECK4 | §9 | Library overdue auto-billing + blocks | P1 |
| GAP-040 | CHECK4 | §9 | E-Library/digital repository | P2 |
| GAP-041 | CHECK4 | §9 | Hold shelf expiry notifications | P2 |
| GAP-042 | CHECK4 | §10 | Welfare case confidentiality | P1 |
| GAP-043 | CHECK4 | §10 | Internship employer verification portal | P1 |
| GAP-044 | CHECK4 | §11 | Contract expiry/probation alerts | P2 |
| GAP-045 | CHECK4 | §11 | Full ATS (shortlisting, panel, hire) | P2 |
| GAP-046 | CHECK4 | §12 | Budget encumbrance check | P1 |
| GAP-047 | CHECK4 | §12 | QA action closure tracking | P2 |
| GAP-048 | CHECK4 | §8 | Discussion forums & announcements | P3 |
| GAP-049 | CHECK4 | §8 | SCORM/LTI/Video conferencing | P3 |

**Total: 49 distinct gaps** (some CHECK3 entities consolidated)

---

*End of CHECK5.md — Consolidated Gap Analysis*