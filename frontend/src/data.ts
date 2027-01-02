import type { LucideIcon } from 'lucide-react'
import {
  Award,
  BookOpen,
  Building2,
  CalendarDays,
  ChartNoAxesCombined,
  ClipboardList,
  CreditCard,
  FileCheck2,
  GraduationCap,
  HeartHandshake,
  Inbox,
  Landmark,
  LayoutDashboard,
  Library,
  ListTree,
  Network,
  BookOpenText,
  ArrowRightLeft,
  Bell,
  CirclePause,
  FileText,
  Gavel,
  MapPin,
  Megaphone,
  Plus,
  Settings2,
  ShieldCheck,
  UserRound,
  UsersRound,
  UploadCloud,
} from 'lucide-react'

export type Permission =
  | 'dashboard.view'
  | 'admissions.view'
  | 'admissions.manage'
  | 'students.view'
  | 'students.manage'
  | 'student:account:link'
  | 'student:sponsor:manage'
  | 'student:self:profile:read'
  | 'student:self:profile:write'
  | 'student:self:read'
  | 'student:self:registration:write'
  | 'student:self:documents'
  | 'student:sponsor:self:manage'
  | 'student:sponsor:self:read'
  | 'finance:self:read'
  | 'students.lifecycle.approve'
  | 'students.documents.verify'
  | 'documents:self:request'
  | 'documents:read'
  | 'documents:write'
  | 'documents:approve'
  | 'academics.view'
  | 'registration.view'
  | 'registration.manage'
  | 'timetabling.view'
  | 'teaching:assignment:manage'
  | 'teaching:scope:read'
  | 'admissions:criteria:propose'
  | 'admissions:criteria:review'
  | 'attendance.view'
  | 'examinations.view'
  | 'examinations.manage'
  | 'teaching:lecturer:self:read'
  | 'teaching:lecturer:self:write'
  | 'teaching:tutor:self:read'
  | 'teaching:tutor:self:write'
  | 'finance.view'
  | 'finance.manage'
  | 'finance.approve'
  | 'scholarships.view'
  | 'scholarships.manage'
  | 'scholarships.approve'
  | 'learning.view'
  | 'learning.write'
  | 'learning.manage'
  | 'learning.grade'
  | 'student:self:learning:write'
  | 'library.view'
  | 'staff.view'
  | 'staff.manage'
  | 'accommodation.view'
  | 'accommodation.write'
  | 'accommodation.manage'
  | 'student:self:accommodation:write'
  | 'internship.view'
  | 'internship.manage'
  | 'internship.review'
  | 'internship.supervise'
  | 'internship.ethics'
  | 'student:self:internship:write'
  | 'welfare.view'
  | 'welfare.manage'
  | 'welfare.assigned'
  | 'student:self:welfare:write'
  | 'student:self:quality:write'
  | 'graduation.view'
  | 'graduation.manage'
  | 'graduation.alumni.manage'
  | 'communications.view'
  | 'communications.read'
  | 'communications.write'
  | 'communications.approve'
  | 'communications:self:preferences'
  | 'quality.view'
  | 'quality.manage'
  | 'quality.review'
  | 'quality.publish'
  | 'procurement.view'
  | 'procurement.manage'
  | 'procurement.approve'
  | 'procurement.receive'
  | 'procurement.stock'
  | 'procurement.assets'
  | 'administration.manage'
  | 'administration.read'
  | 'audit.read'
  | 'reports.view'
  | 'reports.manage'
  | 'users.manage'
  | 'settings.manage'
  | 'operations:read'
  | 'operations:write'
  | 'governance.view'
  | 'governance.manage'
  | 'governance.write'
  | 'governance.approve'
  | 'approval.act'
  | 'approval.configure'
  | 'dean.dashboard'
  | 'hod.dashboard'

export type RoleName =
  | 'Super Administrator'
  | 'ICT Administrator'
  | 'Institution Head'
  | 'Academic Director'
  | 'Academic Registrar'
  | 'Graduation Officer'
  | 'Alumni Relations Officer'
  | 'Deputy Registrar'
  | 'Faculty Registrar'
  | 'Admissions Officer'
  | 'Programme Coordinator'
  | 'Examination Officer'
  | 'Finance Officer'
  | 'Finance Controller'
  | 'Student Registrar'
  | 'Student Lifecycle Approver'
  | 'Student Document Verifier'
  | 'Official Document Officer'
  | 'Document Template Approver'
  | 'Accounts Officer'
  | 'Scholarship Officer'
  | 'Human Resources Officer'
  | 'Communications Officer'
  | 'Librarian'
  | 'Accommodation Officer'
  | 'Internship Coordinator'
  | 'Quality Assurance Officer'
  | 'Welfare Officer'
  | 'Procurement Officer'
  | 'Auditor'
  | 'Learning Coordinator'
  | 'Lecturer'
  | 'Class Tutor'
  | 'Dean of Faculty / School'
  | 'Head of Department'
  | 'Deputy Dean'
  | 'Course Coordinator'
  | 'Academic Advisor'
  | 'Research Coordinator'
  | 'Departmental Administrator'
  | 'Faculty / School Administrator'
  | 'Student'
  | 'Parent / Sponsor'
  | 'Bursar'
  | 'Finance Clearance Officer'
  | 'Sponsorship Officer'
  | 'Enrolment Officer'
  | 'Registry Officer'
  | 'Dean'

export interface NavigationItem {
  label: string
  href: string
  icon: LucideIcon
  permission: Permission
  anyPermission?: Permission[]
  badge?: string
}

export interface RoleTemplate {
  name: RoleName
  shortName: string
  description: string
  color: string
  permissions: Permission[]
}

export interface StudentRecord {
  id: string
  name: string
  programme: string
  year: string
  status: 'Active' | 'On hold' | 'Graduating'
  balance: string
  lastSeen: string
}

export interface StudentProfileData {
  campus: string
  faculty: string
  department: string
  semester: string
  intake: string
  email: string
  phone: string
  phoneCountry?: string
  phoneNumber?: string
  firstName?: string
  middleName?: string
  lastName?: string
  dateOfBirth: string
  gender: string
  nationality?: string
  address: string
  district?: string
  location?: string
  nextOfKin: { name: string; firstName?: string; middleName?: string; lastName?: string; relationship: string; phone: string; phoneCountry?: string; phoneNumber?: string; email: string }
  statusHistory: Array<{ date: string; status: string; detail: string }>
  documents: Array<{ name: string; status: 'Verified' | 'Received' | 'Pending'; updated: string }>
  previousEducation?: Array<{ institution: string; qualification: string; completionYear: string }>
  academicResults?: Array<{ subject: string; grade: string; examinationBody?: string }>
  secondChoiceProgramme?: string
  studyMode?: string
}

export interface ActivityItem {
  title: string
  detail: string
  time: string
  tone: 'blue' | 'teal' | 'amber' | 'violet'
  icon: LucideIcon
}

export interface KpiMetric {
  label: string
  value: string
  detail: string
  icon: LucideIcon
  tone: 'blue' | 'teal' | 'purple' | 'amber'
}

export const navigationItems: NavigationItem[] = [
  { label: 'Dashboard', href: '/', icon: LayoutDashboard, permission: 'dashboard.view' },
  { label: 'Notifications', href: '/notifications', icon: Bell, permission: 'dashboard.view' },
  { label: 'Admissions', href: '/admissions', icon: ClipboardList, permission: 'admissions.view', badge: '24' },
  { label: 'Central registration', href: '/central-registration', icon: ShieldCheck, permission: 'registration.view' },
  { label: 'Student management', href: '/students', icon: UsersRound, permission: 'students.view' },
  { label: 'Academic structure', href: '/academics', icon: BookOpen, permission: 'academics.view' },
  { label: 'Registration', href: '/registration', icon: GraduationCap, permission: 'registration.view', badge: '8' },
  { label: 'Timetabling', href: '/timetabling', icon: ClipboardList, permission: 'timetabling.view', anyPermission: ['teaching:scope:read', 'teaching:assignment:manage'] },
  { label: 'Attendance', href: '/attendance', icon: UsersRound, permission: 'attendance.view' },
  { label: 'Examinations', href: '/examinations', icon: ClipboardList, permission: 'examinations.view', anyPermission: ['teaching:lecturer:self:read'] },
  { label: 'Finance', href: '/finance', icon: CreditCard, permission: 'finance.view' },
  { label: 'Scholarships', href: '/scholarships', icon: GraduationCap, permission: 'scholarships.view' },
  { label: 'Learning resources', href: '/learning', icon: BookOpen, permission: 'learning.view' },
  { label: 'Library', href: '/library', icon: Library, permission: 'library.view' },
  { label: 'Staff & HR', href: '/staff', icon: UserRound, permission: 'staff.view' },
  { label: 'Accommodation', href: '/accommodation', icon: Building2, permission: 'accommodation.view' },
  { label: 'Internship & research', href: '/internship', icon: GraduationCap, permission: 'internship.view' },
  { label: 'Student welfare', href: '/welfare', icon: UsersRound, permission: 'welfare.view' },
  { label: 'Graduation & alumni', href: '/graduation', icon: GraduationCap, permission: 'graduation.view' },
  { label: 'Communications', href: '/communications', icon: ClipboardList, permission: 'communications.view' },
  { label: 'Quality assurance', href: '/quality', icon: ChartNoAxesCombined, permission: 'quality.view' },
  { label: 'Academic governance', href: '/governance', icon: ShieldCheck, permission: 'governance.view' },
  { label: 'Procurement & inventory', href: '/procurement', icon: Building2, permission: 'procurement.view' },
  { label: 'Reports', href: '/reports', icon: ChartNoAxesCombined, permission: 'reports.view' },
  { label: 'Enterprise operations', href: '/enterprise', icon: Landmark, permission: 'reports.view' },
  { label: 'Alumni self-service', href: '/alumni/me', icon: Award, permission: 'student:self:read' },
]

export const enterpriseItems = [
  { label: 'Overview', href: '/enterprise', icon: LayoutDashboard, description: 'Open backend-backed enterprise workflows.' },
  { label: 'Accounting reference data', href: '/enterprise/finance', icon: Landmark, description: 'Maintain general-ledger accounts and foreign-exchange rates.', permission: 'finance.view' },
  { label: 'Panel recruitment', href: '/enterprise/recruitment', icon: UsersRound, description: 'Score interview panels and convert hired applicants into staff records.', permission: 'staff.view' },
  { label: 'Convocation operations', href: '/enterprise/convocations', icon: GraduationCap, description: 'Manage attendee allocations, gown circulation, and ceremony check-in.', permission: 'graduation.view' },
  { label: 'Examination scripts', href: '/enterprise/exam-scripts', icon: FileCheck2, description: 'Issue anonymous scripts and record marks.', permission: 'examinations.view' },
  { label: 'Regulatory exports', href: '/enterprise/regulatory-exports', icon: ChartNoAxesCombined, description: 'Generate regulator data packs and review export history.', permission: 'reports.view' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string; permission?: Permission }>

export const studentSelfServiceItems: NavigationItem[] = [
  { label: 'Dashboard', href: '/', icon: LayoutDashboard, permission: 'dashboard.view' },
  { label: 'Notifications', href: '/notifications', icon: Bell, permission: 'dashboard.view' },
  { label: 'My registrations', href: '/student/registrations', icon: BookOpen, permission: 'student:self:read' },
  { label: 'My learning', href: '/student/learning', icon: BookOpen, permission: 'student:self:read' },
  { label: 'My accommodation', href: '/student/accommodation', icon: Building2, permission: 'student:self:read' },
  { label: 'My internship & research', href: '/student/internship', icon: GraduationCap, permission: 'student:self:read' },
  { label: 'My welfare requests', href: '/student/welfare', icon: HeartHandshake, permission: 'student:self:read' },
  { label: 'Course evaluations & surveys', href: '/student/quality-surveys', icon: ClipboardList, permission: 'student:self:read' },
  { label: 'My results', href: '/student/results', icon: GraduationCap, permission: 'student:self:read' },
  { label: 'My clearance & permits', href: '/student/permits', icon: ShieldCheck, permission: 'student:self:read' },
  { label: 'My academic requests', href: '/student/requests', icon: ClipboardList, permission: 'student:self:read' },
  { label: 'My finance', href: '/student/finance', icon: CreditCard, permission: 'finance:self:read' },
  { label: 'My documents', href: '/student/documents', icon: FileText, permission: 'documents:self:request' },
  { label: 'My uploads', href: '/student/uploads', icon: UploadCloud, permission: 'student:self:documents' },
  { label: 'Sponsor relationships', href: '/student/sponsors', icon: UsersRound, permission: 'student:sponsor:self:manage' },
  { label: 'My profile', href: '/student/profile', icon: UserRound, permission: 'student:self:profile:read' },
]

export const sponsorSelfServiceItems: NavigationItem[] = [
  { label: 'Dashboard', href: '/', icon: LayoutDashboard, permission: 'dashboard.view' },
  { label: 'Notifications', href: '/notifications', icon: Bell, permission: 'dashboard.view' },
  { label: 'My linked students', href: '/sponsor/students', icon: UsersRound, permission: 'student:sponsor:self:read' },
]

export const notificationItems = [
  { label: 'Inbox', href: '/notifications/inbox', icon: Inbox },
  { label: 'Preferences', href: '/notifications/preferences', icon: Settings2 },
]

export const studentManagementItems = [
  { label: 'Overview', href: '/students', icon: ChartNoAxesCombined, description: 'Live student counts and status distribution from institutional records.' },
  { label: 'Student directory', href: '/students/directory', icon: UserRound, description: 'Search student records and open full profiles.' },
  { label: 'Placement & status', href: '/students/placement', icon: MapPin, description: 'Review programme, campus, cohort, and student status.' },
  { label: 'Lifecycle requests', href: '/students/lifecycle', icon: ArrowRightLeft, description: 'Review transfers, deferments, withdrawals, and reinstatements.' },
  { label: 'Academic requests & standing', href: '/students/academic-requests', icon: GraduationCap, description: 'Review programme changes, credit transfers, probation, and academic progression.' },
  { label: 'Deferments & profile corrections', href: '/students/lifecycle-review', icon: UserRound, description: 'Review deferment, return-to-study, and profile correction requests.' },
  { label: 'Documents & verification', href: '/students/documents', icon: FileText, description: 'Track student documents and verification progress.' },
  { label: 'Guardian summary', href: '/students/guardian', icon: FileText, description: 'Verify a guardian by phone and view fee and standing summary.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const academicStructureItems = [
  { label: 'Overview', href: '/academics', icon: LayoutDashboard, description: 'See the complete academic setup and how its parts connect.' },
  { label: 'Institutions & campuses', href: '/academics/institutions', icon: Building2, description: 'Institution profile, locations, and campuses.' },
  { label: 'Faculties & schools', href: '/academics/faculties', icon: Landmark, description: 'Create institution-scoped faculties and schools.' },
  { label: 'Departments', href: '/academics/departments', icon: Network, description: 'Create departments under a faculty or school.' },
  { label: 'Programmes', href: '/academics/programmes', icon: GraduationCap, description: 'Awards, duration, and programme ownership.' },
  { label: 'Course units', href: '/academics/courses', icon: BookOpenText, description: 'Course codes, levels, and credit units.' },
  { label: 'Curriculum & credit units', href: '/academics/curricula', icon: ListTree, description: 'Programme course plans and progression requirements.' },
  { label: 'Academic years & semesters', href: '/academics/calendar', icon: CalendarDays, description: 'Academic periods and their key dates.' },
  { label: 'Grading systems', href: '/academics/grading', icon: ShieldCheck, description: 'Grading scales and result interpretation rules.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const admissionsItems = [
  { label: 'Overview', href: '/admissions', icon: LayoutDashboard, description: 'See the intake funnel, decision queue, and current admissions pressure points.' },
  { label: 'Online application portal', href: '/admissions/online-application', icon: Plus, description: 'Submit an applicant form or check progress using an application reference.' },
  { label: 'Application pipeline', href: '/admissions/application-pipeline', icon: ClipboardList, description: 'Track new applications, review stages, and applicant demand by intake.' },
  { label: 'Applicant review', href: '/admissions/applicant-review', icon: UserRound, description: 'Review applicant quality, faculty preferences, and shortlist decisions.' },
  { label: 'Document verification', href: '/admissions/document-verification', icon: FileText, description: 'Confirm missing, received, and verified applicant documents.' },
  { label: 'Offers & decisions', href: '/admissions/offers-decisions', icon: ShieldCheck, description: 'Issue offers, manage waitlists, acceptances, and release windows.' },
  { label: 'Enrollment & matriculation', href: '/admissions/matriculation', icon: GraduationCap, description: 'Convert accepted offers into verified, enrolled student records.' },
  { label: 'Intake planning', href: '/admissions/intake-planning', icon: CalendarDays, description: 'Align applicant volume, capacity, and enrolment planning by intake.' },
  { label: 'Entry criteria', href: '/admissions/criteria', icon: ShieldCheck, anyPermission: ['admissions:criteria:propose', 'admissions:criteria:review', 'administration.manage'], description: 'Draft, endorse, review, and activate programme admission requirements.' },
  { label: 'Governance', href: '/admissions/governance', icon: Gavel, permission: 'admissions.manage', description: 'Configure district quotas, sponsorship schemes, and admission fee refunds.' },
  { label: 'Reports & trends', href: '/admissions/reports', icon: ChartNoAxesCombined, description: 'Measure conversion and performance across the admissions intake cycle.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string; permission?: Permission; anyPermission?: Permission[] }>

export const registrationItems = [
  { label: 'Overview', href: '/registration', icon: LayoutDashboard, description: 'Monitor registration progress, outstanding actions, and credit compliance.' },
  { label: 'Course registration', href: '/registration/course-registration', icon: GraduationCap, description: 'Track student course selections and registration completion.' },
  { label: 'Approvals & exceptions', href: '/registration/approvals', icon: ShieldCheck, description: 'Review pending approvals and resolve registration exceptions.' },
  { label: 'Add/drop requests', href: '/registration/add-drop', icon: ArrowRightLeft, description: 'Process course changes within the approved registration window.' },
  { label: 'Student course-change requests', href: '/registration/course-changes', icon: ArrowRightLeft, description: 'Review student-submitted course additions and drops.' },
  { label: 'Credit-load compliance', href: '/registration/credit-load', icon: ListTree, description: 'Identify students outside programme credit-load rules.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const examinationItems = [
  { label: 'Overview', href: '/examinations', icon: LayoutDashboard, description: 'See assessment readiness, marks progress, moderation, and publication queues.', permission: 'examinations.view' },
  { label: 'Assessment setup', href: '/examinations/assessment-setup', icon: ClipboardList, description: 'Coordinate assessment components, schedules, and course coverage.', permission: 'examinations.view' },
  { label: 'Exam papers', href: '/examinations/exam-papers', icon: FileText, description: 'Submit exam papers for moderation and review their status.', permission: 'examinations.view' },
  { label: 'Examination timetable', href: '/examinations/exam-timetable', icon: CalendarDays, description: 'Schedule examination sessions and review venues and invigilators.', permission: 'examinations.view' },
  { label: 'Student exam requests', href: '/examinations/student-requests', icon: FileCheck2, description: 'Review special exams, results remarks and appeals, and retakes.', permission: 'examinations.view' },
  { label: 'Marks entry', href: '/examinations/marks-entry', icon: FileText, description: 'Monitor marks submission and resolve missing result records.', anyPermission: ['examinations.view', 'teaching:lecturer:self:read'] },
  { label: 'Moderation & approvals', href: '/examinations/moderation', icon: ShieldCheck, description: 'Review moderated results and approval readiness.', permission: 'examinations.view' },
  { label: 'Results publication', href: '/examinations/publication', icon: CalendarDays, description: 'Control approved result release and publication status.', permission: 'examinations.view' },
  { label: 'Anonymous scripts', href: '/enterprise/exam-scripts', icon: FileCheck2, description: 'Issue anonymous examination scripts and record marks.', permission: 'examinations.view' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string; permission?: Permission; anyPermission?: Permission[] }>

export const check4Items = [
  { label: 'Timetable optimization', href: '/check4/timetable', parentPath: '/timetabling', icon: CalendarDays, description: 'Build teaching schedules while checking room and lecturer conflicts.', permission: 'administration.manage' },
  { label: 'People & identity records', href: '/check4/identity', icon: Network, description: 'Link applicant, student, staff, and alumni records to one person.', permission: 'administration.manage' },
  { label: 'Alumni mentorship & giving', href: '/check4/alumni', parentPath: '/graduation', icon: GraduationCap, description: 'Manage alumni mentorship requests and donations.', permission: 'administration.manage' },
  { label: 'Digital library access', href: '/check4/repository', parentPath: '/library', icon: Library, description: 'Manage secure access to the digital repository.', permission: 'administration.manage' },
  { label: 'Import bank statement', href: '/check4/bank', parentPath: '/finance', icon: CreditCard, description: 'Import bank statements into finance reconciliation.', permission: 'administration.manage' },
  { label: 'Certificate & transcript signing', href: '/check4/integrity', parentPath: '/graduation', icon: ShieldCheck, description: 'Create verification signatures for certificates and transcripts.', permission: 'administration.manage' },
] satisfies Array<{ label: string; href: string; parentPath?: string; icon: LucideIcon; description: string; permission: Permission }>

export const financeItems: Array<{ label: string; href: string; icon: LucideIcon; description: string; permission?: Permission }> = [
  { label: 'Overview', href: '/finance', icon: LayoutDashboard, description: 'Monitor billed fees, collections, reconciliation, and account exceptions.' },
  { label: 'Fees & billing', href: '/finance/billing', icon: CreditCard, description: 'Review fee schedules, invoices, and billing batches.' },
  { label: 'Payments & reconciliation', href: '/finance/reconciliation', icon: ArrowRightLeft, description: 'Match received payments and resolve unmatched transactions.' },
  { label: 'Student accounts', href: '/finance/accounts', icon: UsersRound, description: 'Review balances, statements, and account holds.' },
  { label: 'Clearance & permits', href: '/finance/clearance', icon: ClipboardList, description: 'Configure clearance policies, payment plans, enrolment verification, registration, and examination permits.', permission: 'finance.view' },
  { label: 'Accounting reference data', href: '/enterprise/finance', icon: Landmark, description: 'Maintain general-ledger accounts and foreign-exchange rates.', permission: 'finance.view' },
  { label: 'Payroll', href: '/staff/payroll', icon: CreditCard, description: 'Manage payroll runs, payslip items, and settlement status.', permission: 'staff.view' },
  { label: 'Budgets', href: '/finance/budgets', icon: ChartNoAxesCombined, description: 'Plan and review institutional budget allocations.' },
  { label: 'Refunds & adjustments', href: '/finance/refunds', icon: FileText, description: 'Process adjustment requests and controlled refund approvals.' },
]

export const timetablingItems = [
  { label: 'Overview', href: '/timetabling', icon: LayoutDashboard, description: 'Review schedule readiness, venue use, lecturer allocation, and conflicts.', permission: 'timetabling.view' },
  { label: 'Workload', href: '/timetabling/scoped-overview', icon: ClipboardList, description: 'Review sessions and lecturer workload within your active academic leadership appointment.', permission: 'teaching:scope:read' },
  { label: 'Weekly schedules', href: '/timetabling/schedules', icon: CalendarDays, description: 'Review teaching sessions by course, group, day, and time.', permission: 'timetabling.view' },
  { label: 'Rooms & venues', href: '/timetabling/venues', icon: Building2, description: 'Track venue capacity, utilization, and room availability.', permission: 'timetabling.view' },
  { label: 'Lecturer allocation', href: '/timetabling/lecturer-allocation', icon: UserRound, description: 'Balance teaching assignments and lecturer availability.', anyPermission: ['timetabling.view', 'teaching:assignment:manage'] },
  { label: 'Conflict resolution', href: '/timetabling/conflicts', icon: ShieldCheck, description: 'Resolve room, lecturer, and cohort scheduling clashes.', permission: 'timetabling.view' },
  ...check4Items.filter((item) => item.parentPath === '/timetabling'),
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string; permission?: Permission; anyPermission?: Permission[] }>

export const attendanceItems = [
  { label: 'Overview', href: '/attendance', icon: LayoutDashboard, description: 'Review attendance activity, thresholds, corrections, and participation trends.' },
  { label: 'Sessions & registers', href: '/attendance/sessions', icon: ClipboardList, description: 'Track class registers and lecturer submission status by scheduled session.' },
  { label: 'Attendance alerts', href: '/attendance/alerts', icon: CirclePause, description: 'Follow students and cohorts below the institution attendance threshold.' },
  { label: 'Correction requests', href: '/attendance/corrections', icon: ArrowRightLeft, description: 'Review authorized requests to correct submitted attendance records.' },
  { label: 'Reports & trends', href: '/attendance/reports', icon: ChartNoAxesCombined, description: 'Compare participation by course, programme, cohort, and teaching period.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const scholarshipItems = [
  { label: 'Overview', href: '/scholarships', icon: LayoutDashboard, description: 'Review awards, applications, sponsor balances, and renewal risks.' },
  { label: 'Awards & eligibility', href: '/scholarships/awards', icon: GraduationCap, description: 'Track active awards, eligibility rules, and student coverage.' },
  { label: 'Applications', href: '/scholarships/applications', icon: ClipboardList, description: 'Review new funding applications and committee decisions.' },
  { label: 'Sponsors & allocations', href: '/scholarships/sponsors', icon: Building2, description: 'Monitor sponsor commitments, disbursements, and remaining balances.' },
  { label: 'Renewals & exceptions', href: '/scholarships/renewals', icon: ShieldCheck, description: 'Manage award renewals, academic conditions, and funding exceptions.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const learningItems = [
  { label: 'Overview', href: '/learning', icon: LayoutDashboard, description: 'Review course spaces, learning materials, assignments, and submissions.' },
  { label: 'Course spaces', href: '/learning/courses', icon: BookOpen, description: 'Track assigned course offerings, learners, resources, and assessment activity.' },
  { label: 'Learning resources', href: '/learning/resources', icon: FileText, description: 'Organize course materials and resource publication status.' },
  { label: 'Assignments', href: '/learning/assignments', icon: ClipboardList, description: 'Monitor assignment schedules, due dates, and marking progress.' },
  { label: 'Submissions', href: '/learning/submissions', icon: ShieldCheck, description: 'Review learner submissions, feedback, and late work.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const libraryItems = [
  { label: 'Overview', href: '/library', icon: LayoutDashboard, description: 'Monitor catalogue activity, circulation, overdue items, and clearance.' },
  { label: 'Catalogue', href: '/library/catalogue', icon: Library, description: 'Maintain bibliographic records, copies, and collection locations.' },
  { label: 'Circulation', href: '/library/circulation', icon: ArrowRightLeft, description: 'Track loans, returns, renewals, and reservations.' },
  { label: 'Overdue & fines', href: '/library/overdue', icon: CirclePause, description: 'Follow overdue items, posted fine balances, and borrower reminders.' },
  { label: 'Clearances', href: '/library/clearances', icon: ShieldCheck, description: 'Process library clearance requests for graduating students.' },
  { label: 'Policy', href: '/library/policy', icon: Settings2, description: 'Configure loan periods, renewals, hold windows, overdue escalation, and fines.' },
  ...check4Items.filter((item) => item.parentPath === '/library'),
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string; permission?: Permission }>

export const staffItems = [
  { label: 'Overview', href: '/staff', icon: LayoutDashboard, description: 'Review staff records, contracts, leave, and workload exceptions.' },
  { label: 'Staff directory', href: '/staff/directory', icon: UsersRound, description: 'Find staff profiles, departments, positions, and contact records.' },
  { label: 'Contracts & credentials', href: '/staff/contracts', icon: FileText, description: 'Track contract dates, qualifications, and credential verification.' },
  { label: 'Leave management', href: '/staff/leave', icon: CalendarDays, description: 'Review leave balances, requests, and approval queues.' },
  { label: 'Workload planning', href: '/staff/workload', icon: ListTree, description: 'Monitor teaching and service allocations across faculties.' },
  { label: 'Hiring', href: '/staff/hiring', icon: UsersRound, description: 'Manage vacancies, candidate applications, and hiring decisions.' },
  { label: 'Panel scoring & conversion', href: '/enterprise/recruitment', icon: UsersRound, description: 'Score recruitment panels and convert hired applicants into staff accounts.', permission: 'staff.manage' },
  { label: 'Payroll', href: '/staff/payroll', icon: CreditCard, description: 'Manage payroll runs, payslip items, and settlement status.' },
  { label: 'Appraisals', href: '/staff/appraisals', icon: ShieldCheck, description: 'Record performance reviews and manage staff development outcomes.' },
  { label: 'Training & development', href: '/staff/training', icon: GraduationCap, description: 'Manage staff training requests and completed development records.' },
  { label: 'Staff discipline', href: '/staff/disciplinary', icon: Gavel, description: 'Manage staff disciplinary cases, evidence, hearings, decisions, and appeals.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string; permission?: Permission }>

export const accommodationItems = [
  { label: 'Overview', href: '/accommodation', icon: LayoutDashboard, description: 'Review residence capacity, applications, allocations, and operations.' },
  { label: 'Residences & rooms', href: '/accommodation/residences', icon: Building2, description: 'Monitor beds, room inventory, occupancy, and maintenance status.' },
  { label: 'Applications', href: '/accommodation/applications', icon: ClipboardList, description: 'Review housing requests, eligibility, and applicant priorities.' },
  { label: 'Room allocations', href: '/accommodation/allocations', icon: MapPin, description: 'Assign residents to available rooms and track allocation changes.' },
  { label: 'Check-in & maintenance', href: '/accommodation/operations', icon: Settings2, description: 'Coordinate check-ins, check-outs, inspections, and repair tasks.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const internshipItems = [
  { label: 'Overview', href: '/internship', icon: LayoutDashboard, description: 'Track placements, supervisors, logbooks, and research activity.' },
  { label: 'Student placements', href: '/internship/placements', icon: MapPin, description: 'Monitor placement matching, host organizations, and student progress.' },
  { label: 'Supervisors', href: '/internship/supervisors', icon: UsersRound, description: 'Manage industry and faculty supervisors and their assigned students.' },
  { label: 'Logbooks & reviews', href: '/internship/logbooks', icon: FileText, description: 'Review submitted logbooks, supervisor feedback, and approval status.' },
  { label: 'Research projects', href: '/internship/research', icon: GraduationCap, description: 'Track research proposals, ethics review, and project milestones.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const welfareItems = [
  { label: 'Overview', href: '/welfare', icon: LayoutDashboard, description: 'Coordinate restricted support cases, appointments, and follow-up.' },
  { label: 'Support cases', href: '/welfare/cases', icon: ShieldCheck, description: 'Manage confidential cases with role-limited access and audit history.' },
  { label: 'Student concerns', href: '/welfare/student-concerns', icon: UsersRound, description: 'Review student complaints and disciplinary cases.' },
  { label: 'Appointments', href: '/welfare/appointments', icon: CalendarDays, description: 'Coordinate counselling and student support appointments.' },
  { label: 'Referrals', href: '/welfare/referrals', icon: ArrowRightLeft, description: 'Track authorized referrals to internal and external services.' },
  { label: 'Follow-up tasks', href: '/welfare/follow-up', icon: ClipboardList, description: 'Monitor assigned follow-ups without exposing restricted case details.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const graduationItems = [
  { label: 'Overview', href: '/graduation', icon: LayoutDashboard, description: 'Review candidate eligibility, clearance, ceremony planning, and alumni.' },
  { label: 'Candidate eligibility', href: '/graduation/eligibility', icon: GraduationCap, description: 'Verify academic completion and identify graduation candidates.' },
  { label: 'Clearance', href: '/graduation/clearances', icon: ShieldCheck, description: 'Track academic, finance, and library clearance requirements.' },
  { label: 'Ceremony planning', href: '/graduation/ceremony', icon: CalendarDays, description: 'Coordinate ceremony schedules, awards, and candidate logistics.' },
  { label: 'Convocation operations', href: '/enterprise/convocations', icon: CalendarDays, description: 'Manage attendee tickets, gown circulation, and ceremony-day check-in.', permission: 'graduation.view' },
  { label: 'Alumni records', href: '/graduation/alumni', icon: UsersRound, description: 'Maintain graduate profiles and alumni engagement records.' },
  ...check4Items.filter((item) => item.parentPath === '/graduation'),
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string; permission?: Permission }>

export const communicationsItems = [
  { label: 'Overview', href: '/communications', icon: LayoutDashboard, description: 'Review announcements, templates, campaigns, and delivery status.' },
  { label: 'Message templates', href: '/communications/templates', icon: FileText, description: 'Maintain approved templates for email, SMS, and in-app notices.' },
  { label: 'Campaigns', href: '/communications/broadcasts', icon: Megaphone, description: 'Target account audiences, approve, schedule, and track institutional campaigns.' },
  { label: 'Compose & schedules', href: '/communications/campaigns', icon: UsersRound, description: 'Send single-recipient messages and manage recurring schedules.' },
  { label: 'Delivery logs', href: '/communications/delivery', icon: ChartNoAxesCombined, description: 'Monitor delivery, failures, retries, and recipient responses.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const qualityItems = [
  { label: 'Overview', href: '/quality', icon: LayoutDashboard, description: 'Track evaluations, programme reviews, actions, and surveys.' },
  { label: 'Course evaluations', href: '/quality/evaluations', icon: ClipboardList, description: 'Review course feedback response rates and evaluation results.' },
  { label: 'Programme reviews', href: '/quality/programme-reviews', icon: GraduationCap, description: 'Coordinate periodic programme reviews and evidence submissions.' },
  { label: 'Improvement actions', href: '/quality/improvement-actions', icon: ShieldCheck, description: 'Track assigned quality actions, owners, deadlines, and outcomes.' },
  { label: 'Surveys & tracer studies', href: '/quality/surveys', icon: ChartNoAxesCombined, description: 'Manage institutional surveys and graduate tracer studies.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const procurementItems = [
  { label: 'Overview', href: '/procurement', icon: LayoutDashboard, description: 'Review requisitions, suppliers, stock, and institutional assets.' },
  { label: 'Requisitions', href: '/procurement/requisitions', icon: ClipboardList, description: 'Track requests, approvals, sourcing, and purchase orders.' },
  { label: 'Suppliers', href: '/procurement/suppliers', icon: Building2, description: 'Maintain supplier records, compliance documents, and performance.' },
  { label: 'Inventory & stores', href: '/procurement/inventory', icon: Library, description: 'Monitor stock levels, receipts, issues, and reorder alerts.' },
  { label: 'Asset register', href: '/procurement/assets', icon: ListTree, description: 'Track institutional assets, assignments, locations, and lifecycle.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const reportsItems = [
  { label: 'Overview', href: '/reports', icon: LayoutDashboard, description: 'Browse institutional, academic, finance, and operations reporting.' },
  { label: 'Institutional performance', href: '/reports/institutional', icon: ChartNoAxesCombined, description: 'Review enrolment, retention, completion, and institutional KPIs.' },
  { label: 'Academic outcomes', href: '/reports/academic-performance', icon: GraduationCap, description: 'Compare results, progression, course outcomes, and attendance.' },
  { label: 'Finance analytics', href: '/reports/finance-analytics', icon: CreditCard, description: 'Analyze billing, collections, balances, and receivables ageing.' },
  { label: 'Operations reports', href: '/reports/operations', icon: Settings2, description: 'Review service queues, processing times, and operational exceptions.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const administrationItems = [
  { label: 'Overview', href: '/administration', icon: LayoutDashboard, description: 'Monitor audit events, jobs, integrations, and data operations.' },
  { label: 'Audit log', href: '/administration/audit-log', icon: ClipboardList, description: 'Inspect privileged actions with actor, timestamp, and resource context.' },
  { label: 'Jobs & integrations', href: '/administration/jobs-integrations', icon: ArrowRightLeft, description: 'Monitor notification queues and schedules; connector status is shown only when available.' },
  { label: 'Scheduled maintenance', href: '/administration/maintenance', icon: CalendarDays, description: 'Schedule, publish, and cancel tenant-scoped service notices.' },
  { label: 'Data retention review', href: '/administration/retention', icon: ClipboardList, description: 'Configure audit-event retention and request a dry-run approval review.' },
  { label: 'Configuration baseline', href: '/administration/configuration-baseline', icon: ShieldCheck, description: 'Compare redacted configuration statuses to an independently approved baseline.' },
  { label: 'Imports & data quality', href: '/administration/imports', icon: FileText, description: 'Validate import batches and resolve data quality exceptions.' },
  { label: 'Official document templates', href: '/administration/document-templates', icon: FileText, description: 'Design, publish, and issue versioned institutional PDFs.' },
] satisfies Array<{ label: string; href: string; icon: LucideIcon; description: string }>

export const genericOperationalGroups = [
  { basePath: '/scholarships', items: scholarshipItems },
  { basePath: '/learning', items: learningItems },
  { basePath: '/library', items: libraryItems },
  { basePath: '/staff', items: staffItems },
  { basePath: '/accommodation', items: accommodationItems },
  { basePath: '/internship', items: internshipItems },
  { basePath: '/welfare', items: welfareItems },
  { basePath: '/graduation', items: graduationItems },
  { basePath: '/communications', items: communicationsItems },
  { basePath: '/quality', items: qualityItems },
  { basePath: '/procurement', items: procurementItems },
  { basePath: '/reports', items: reportsItems },
  { basePath: '/administration', items: administrationItems },
]

export const adminNavigationItems: NavigationItem[] = [
  { label: 'Users & roles', href: '/users', icon: ShieldCheck, permission: 'users.manage' },
  { label: 'People & identity records', href: '/check4/identity', icon: Network, permission: 'administration.manage' },
  { label: 'Data management', href: '/check5', icon: ClipboardList, permission: 'administration.manage' },
  { label: 'System administration', href: '/administration', icon: Settings2, permission: 'administration.manage' },
  { label: 'System health', href: '/administration/system-health', icon: ShieldCheck, permission: 'administration.read' },
  { label: 'Security & access', href: '/administration/security', icon: ShieldCheck, permission: 'administration.read' },
  { label: 'Settings', href: '/settings', icon: Settings2, permission: 'settings.manage' },
]

export const roles: RoleTemplate[] = [
  {
    name: 'Super Administrator',
    shortName: 'SA',
    description: 'Full configuration, access, security, and institutional oversight.',
    color: '#174A84',
    permissions: [...navigationItems, ...adminNavigationItems].map((item) => item.permission)
      .concat('finance.approve', 'scholarships.manage', 'scholarships.approve', 'learning.manage', 'learning.grade',
        'students.manage', 'student:account:link', 'students.lifecycle.approve', 'students.documents.verify', 'staff.manage',
        'finance.manage', 'examinations.manage', 'reports.manage',
        'documents:read', 'documents:write', 'documents:approve',
        'communications.read', 'communications.write', 'communications.approve', 'administration.read', 'accommodation.write', 'accommodation.manage',
        'procurement.manage', 'procurement.approve', 'procurement.receive', 'procurement.stock', 'procurement.assets',
        'governance.view', 'governance.manage', 'governance.write', 'governance.approve', 'approval.act',
        'approval.configure',
        'dean.dashboard', 'hod.dashboard'),
  },
  {
    name: 'Dean of Faculty / School',
    shortName: 'DN',
    description: 'School/Faculty academic oversight, department performance, accreditation, and approvals.',
    color: '#174A84',
    permissions: ['dashboard.view', 'dean.dashboard', 'admissions.view', 'admissions:criteria:propose', 'teaching:scope:read', 'governance.view', 'governance.manage', 'governance.write', 'governance.approve', 'approval.act', 'academics.view', 'students.view', 'staff.view', 'teaching:assignment:manage', 'examinations.view', 'quality.view', 'quality.review', 'internship.view', 'reports.view'],
  },
  {
    name: 'Head of Department',
    shortName: 'HD',
    description: 'Departmental teaching coordination, course coverage, advising, and results verification.',
    color: '#0F766E',
    permissions: ['dashboard.view', 'hod.dashboard', 'admissions.view', 'admissions:criteria:propose', 'teaching:scope:read', 'governance.view', 'governance.manage', 'governance.write', 'governance.approve', 'approval.act', 'academics.view', 'students.view', 'staff.view', 'teaching:assignment:manage', 'attendance.view', 'examinations.view', 'registration.view', 'quality.view', 'internship.view', 'reports.view'],
  },
  {
    name: 'Deputy Dean',
    shortName: 'DD',
    description: 'Assists the Dean and acts under delegated School-level authority.',
    color: '#1D4ED8',
    permissions: ['dashboard.view', 'dean.dashboard', 'admissions.view', 'admissions:criteria:propose', 'teaching:scope:read', 'governance.view', 'governance.manage', 'governance.write', 'approval.act', 'academics.view', 'examinations.view', 'reports.view'],
  },
  {
    name: 'Course Coordinator',
    shortName: 'CC',
    description: 'Coordinates delivery, syllabus coverage, and assessments for assigned course units.',
    color: '#0369A1',
    permissions: ['dashboard.view', 'governance.view', 'governance.manage', 'governance.write', 'timetabling.view', 'examinations.view'],
  },
  {
    name: 'Academic Advisor',
    shortName: 'AA',
    description: 'Guides students on progression, retakes, probation, and academic appeals.',
    color: '#7C3AED',
    permissions: ['dashboard.view', 'governance.view', 'students.view', 'registration.view', 'examinations.view'],
  },
  {
    name: 'Research Coordinator',
    shortName: 'RC',
    description: 'Coordinates departmental and School research projects, publications, and defences.',
    color: '#0D9488',
    permissions: ['dashboard.view', 'governance.view', 'governance.manage', 'internship.view', 'internship.review'],
  },
  {
    name: 'Departmental Administrator',
    shortName: 'DA',
    description: 'Supports departmental timetabling, meetings, and operational records.',
    color: '#475569',
    permissions: ['dashboard.view', 'governance.view', 'governance.manage', 'governance.write', 'timetabling.view', 'registration.view'],
  },
  {
    name: 'Faculty / School Administrator',
    shortName: 'FA',
    description: 'Supports Faculty/School administration, accreditation, and reporting.',
    color: '#334155',
    permissions: ['dashboard.view', 'governance.view', 'governance.manage', 'governance.write', 'academics.view', 'quality.view', 'reports.view'],
  },
  {
    name: 'ICT Administrator',
    shortName: 'IA',
    description: 'Technical operations, account support, and platform configuration.',
    color: '#16856B',
    permissions: ['dashboard.view', 'students.view', 'reports.view', 'users.manage', 'settings.manage'],
  },
  {
    name: 'Institution Head',
    shortName: 'IH',
    description: 'Read-only institutional performance, quality, and finance summaries.',
    color: '#7C3AED',
    permissions: ['dashboard.view', 'students.view', 'academics.view', 'finance.view', 'reports.view'],
  },
  {
    name: 'Academic Registrar',
    shortName: 'AR',
    description: 'Student records, registration, curricula, results, and academic reports.',
    color: '#B45309',
    permissions: ['dashboard.view', 'admissions.view', 'students.view', 'students.manage', 'academics.view', 'registration.view', 'examinations.view', 'learning.view', 'learning.manage', 'learning.grade', 'graduation.view', 'graduation.manage', 'reports.view', 'teaching:assignment:manage'],
  },
  {
    name: 'Student Registrar',
    shortName: 'SR',
    description: 'Manage student records, central registration, and lifecycle requests.',
    color: '#0F766E',
    permissions: ['dashboard.view', 'students.view', 'students.manage', 'student:account:link', 'student:sponsor:manage', 'academics.view', 'registration.view', 'registration.manage', 'reports.view'],
  },
  {
    name: 'Student Lifecycle Approver',
    shortName: 'LA',
    description: 'Review and approve student status and programme lifecycle requests.',
    color: '#4338CA',
    permissions: ['dashboard.view', 'students.view', 'students.lifecycle.approve', 'academics.view', 'reports.view'],
  },
  {
    name: 'Student Document Verifier',
    shortName: 'DV',
    description: 'Review uploaded student documents and record verification decisions.',
    color: '#7C3AED',
    permissions: ['dashboard.view', 'students.view', 'students.documents.verify'],
  },
  {
    name: 'Finance Officer',
    shortName: 'FO',
    description: 'Fee structures, student accounts, reconciliations, and finance reporting.',
    color: '#15803D',
    permissions: ['dashboard.view', 'students.view', 'finance.view', 'finance.manage', 'reports.view'],
  },
  {
    name: 'Finance Controller',
    shortName: 'FC',
    description: 'Independent oversight and approval of financial adjustments, refunds, and reversals.',
    color: '#166534',
    permissions: ['dashboard.view', 'students.view', 'finance.view', 'finance.manage', 'finance.approve', 'reports.view'],
  },
  {
    name: 'Learning Coordinator',
    shortName: 'LD',
    description: 'Manage course spaces, publish resources and assignments, and coordinate assessment feedback.',
    color: '#0F766E',
    permissions: ['dashboard.view', 'learning.view', 'learning.write', 'learning.manage', 'learning.grade', 'reports.view'],
  },
  {
    name: 'Lecturer',
    shortName: 'LC',
    description: 'Assigned course delivery, attendance, assessment, and results workflows.',
    color: '#0369A1',
    permissions: ['dashboard.view', 'teaching:lecturer:self:read', 'teaching:lecturer:self:write', 'learning.view', 'learning.write', 'learning.grade', 'internship.view', 'internship.review', 'internship.supervise'],
  },
  {
    name: 'Student',
    shortName: 'ST',
    description: 'Personal registration, learning, results, finance, and support access.',
    color: '#64748B',
    permissions: ['dashboard.view', 'student:self:read', 'finance:self:read', 'student:self:documents', 'student:self:learning:write',
      'documents:self:request', 'student:self:profile:read', 'student:self:profile:write',
      'communications:self:preferences', 'student:sponsor:self:manage', 'student:self:accommodation:write',
      'student:self:internship:write', 'student:self:welfare:write', 'student:self:quality:write'],
  },
]

roles.push(
  { name: 'Official Document Officer', shortName: 'DO', description: 'Design official templates, issue documents, and manage issued copies.', color: '#92400E', permissions: ['dashboard.view', 'documents:read', 'documents:write'] },
  { name: 'Document Template Approver', shortName: 'DA', description: 'Independently review and approve official document templates.', color: '#7C3AED', permissions: ['dashboard.view', 'documents:read', 'documents:approve'] },
  { name: 'Graduation Officer', shortName: 'GO', description: 'Verify candidate eligibility, clearances, ceremonies, and graduation records.', color: '#1D4ED8', permissions: ['dashboard.view', 'students.view', 'graduation.view', 'graduation.manage', 'reports.view'] },
  { name: 'Alumni Relations Officer', shortName: 'AR', description: 'Maintain graduate contact profiles and alumni engagement history.', color: '#7C3AED', permissions: ['dashboard.view', 'students.view', 'graduation.view', 'graduation.alumni.manage', 'reports.view'] },
  { name: 'Academic Director', shortName: 'AD', description: 'Institution-wide academic operations and approval oversight.', color: '#5B21B6', permissions: ['dashboard.view', 'academics.view', 'registration.view', 'timetabling.view', 'attendance.view', 'examinations.view', 'learning.view', 'learning.manage', 'learning.grade', 'graduation.view', 'reports.view'] },
  { name: 'Deputy Registrar', shortName: 'DR', description: 'Academic records, registration, and student progression support.', color: '#7C3AED', permissions: ['dashboard.view', 'admissions.view', 'students.view', 'academics.view', 'registration.view', 'examinations.view', 'graduation.view', 'reports.view'] },
  { name: 'Faculty Registrar', shortName: 'FR', description: 'Faculty-level records, applications, registrations, and reports.', color: '#8B5CF6', permissions: ['dashboard.view', 'admissions.view', 'students.view', 'registration.view', 'examinations.view', 'reports.view'] },
  { name: 'Admissions Officer', shortName: 'AO', description: 'Application review, missing documents, decisions, and offers.', color: '#0E7490', permissions: ['dashboard.view', 'admissions.view', 'admissions:criteria:review'] },
  { name: 'Programme Coordinator', shortName: 'PC', description: 'Programme curriculum, course delivery, and student progression.', color: '#0891B2', permissions: ['dashboard.view', 'students.view', 'academics.view', 'registration.view', 'timetabling.view', 'examinations.view', 'reports.view'] },
  { name: 'Examination Officer', shortName: 'EO', description: 'Assessment processing, moderation, approvals, and publication readiness.', color: '#155E75', permissions: ['dashboard.view', 'students.view', 'academics.view', 'examinations.view', 'examinations.manage', 'reports.view'] },
  { name: 'Accounts Officer', shortName: 'AC', description: 'Payment entry, receipts, reconciliations, and student accounts.', color: '#166534', permissions: ['dashboard.view', 'students.view', 'finance.view', 'scholarships.view', 'reports.view'] },
  { name: 'Scholarship Officer', shortName: 'SO', description: 'Scholarship applications, awards, sponsor balances, and allocations.', color: '#15803D', permissions: ['dashboard.view', 'students.view', 'finance.view', 'scholarships.view', 'scholarships.manage', 'scholarships.approve', 'reports.view'] },
  { name: 'Human Resources Officer', shortName: 'HR', description: 'Staff profiles, contracts, qualifications, leave, and HR reports.', color: '#A16207', permissions: ['dashboard.view', 'staff.view', 'staff.manage', 'reports.view', 'users.manage'] },
  { name: 'Communications Officer', shortName: 'CO', description: 'Create, approve, schedule, and monitor institutional campaigns and notifications.', color: '#0369A1', permissions: ['dashboard.view', 'communications.view', 'communications.read', 'communications.write', 'communications.approve', 'reports.view'] },
  { name: 'Librarian', shortName: 'LB', description: 'Catalogue, circulation, overdue records, fines, and clearance.', color: '#92400E', permissions: ['dashboard.view', 'library.view', 'reports.view'] },
  { name: 'Accommodation Officer', shortName: 'HA', description: 'Residence inventory, housing applications, allocations, check-in, and maintenance.', color: '#9A3412', permissions: ['dashboard.view', 'students.view', 'accommodation.view', 'accommodation.write', 'accommodation.manage', 'academics.view', 'reports.view'] },
  { name: 'Internship Coordinator', shortName: 'IC', description: 'Coordinate placements, host organizations, supervisors, logbooks, ethics review, and research milestones.', color: '#6D28D9', permissions: ['dashboard.view', 'students.view', 'academics.view', 'internship.view', 'internship.manage', 'internship.review', 'internship.supervise', 'internship.ethics', 'reports.view'] },
  { name: 'Quality Assurance Officer', shortName: 'QA', description: 'Manage evaluations, programme reviews, surveys, improvement actions, and independent quality decisions.', color: '#4338CA', permissions: ['dashboard.view', 'academics.view', 'quality.view', 'quality.manage', 'quality.review', 'quality.publish', 'reports.view'] },
  { name: 'Welfare Officer', shortName: 'WO', description: 'Manage confidential student support cases, appointments, referrals, and follow-up.', color: '#BE185D', permissions: ['dashboard.view', 'students.view', 'welfare.view', 'welfare.manage', 'reports.view'] },
  { name: 'Procurement Officer', shortName: 'PO', description: 'Manage suppliers, requisitions, approvals, purchase orders, stock, and asset registers.', color: '#475569', permissions: ['dashboard.view', 'procurement.view', 'procurement.manage', 'procurement.approve', 'procurement.receive', 'procurement.stock', 'procurement.assets', 'reports.view'] },
  { name: 'Auditor', shortName: 'AU', description: 'Read-only review of authorised audit, academic, and financial records.', color: '#334155', permissions: ['dashboard.view', 'reports.view', 'audit.read'] },
  { name: 'Class Tutor', shortName: 'CT', description: 'Assigned students, attendance, advising, and assigned welfare follow-up.', color: '#0F766E', permissions: ['dashboard.view', 'students.view', 'attendance.view', 'teaching:tutor:self:read', 'teaching:tutor:self:write', 'welfare.view', 'welfare.assigned'] },
  { name: 'Parent / Sponsor', shortName: 'PS', description: 'Read-only access to students who have explicitly consented to share.', color: '#64748B', permissions: ['dashboard.view', 'student:sponsor:self:read'] },
)

// Named institutional roles seeded server-side (V134 role_permissions)
roles.push(
  { name: 'Bursar', shortName: 'BU', description: 'Institutional finance oversight: fee structures, approvals, clearances, and finance reporting.', color: '#14532D', permissions: ['dashboard.view', 'students.view', 'finance.view', 'finance.manage', 'finance.approve', 'reports.view'] },
  { name: 'Finance Clearance Officer', shortName: 'FC', description: 'Finance clearance evaluation, holds, and student account verification for permits and graduation.', color: '#166534', permissions: ['dashboard.view', 'students.view', 'finance.view', 'finance.approve'] },
  { name: 'Sponsorship Officer', shortName: 'SP', description: 'Sponsor-funded awards, sponsor allocations, and disbursement tracking.', color: '#15803D', permissions: ['dashboard.view', 'students.view', 'student:sponsor:manage', 'finance.view', 'scholarships.view', 'scholarships.manage', 'scholarships.approve'] },
  { name: 'Enrolment Officer', shortName: 'EN', description: 'Matriculation of admitted applicants and student registration confirmation.', color: '#0F766E', permissions: ['dashboard.view', 'students.view', 'admissions.view', 'registration.view', 'registration.manage'] },
  { name: 'Registry Officer', shortName: 'RO', description: 'Registry records, registration confirmation, and official document issuance.', color: '#5B21B6', permissions: ['dashboard.view', 'students.view', 'registration.view', 'registration.manage', 'documents:read', 'documents:write', 'graduation.view'] },
  { name: 'Head of Department', shortName: 'HD', description: 'Departmental coordination: teaching assignments, approvals, registration confirmation, and academic oversight.', color: '#0369A1', permissions: ['dashboard.view', 'students.view', 'academics.view', 'staff.view', 'governance.view', 'governance.write', 'examinations.view', 'quality.view', 'reports.view', 'admissions.view', 'hod.dashboard', 'admissions:criteria:propose', 'teaching:scope:read', 'teaching:assignment:manage'] },
  { name: 'Dean', shortName: 'DN', description: 'School-level oversight and approvals across academics, governance, quality, and examinations.', color: '#7C3AED', permissions: ['dashboard.view', 'students.view', 'academics.view', 'staff.view', 'governance.view', 'governance.approve', 'quality.view', 'quality.review', 'examinations.view', 'finance.view', 'reports.view', 'admissions.view', 'dean.dashboard', 'admissions:criteria:propose', 'teaching:scope:read', 'teaching:assignment:manage'] },
)

export const students: StudentRecord[] = [
  { id: '24/BCS/0142', name: 'Aisha Namukasa', programme: 'BSc Computer Science', year: 'Year 2', status: 'Active', balance: 'UGX 680,000', lastSeen: 'Today, 09:42' },
  { id: '23/BBA/0871', name: 'Daniel Okello', programme: 'Bachelor of Business Admin', year: 'Year 3', status: 'Graduating', balance: 'UGX 0', lastSeen: 'Today, 08:18' },
  { id: '24/DCS/0256', name: 'Mariam Atim', programme: 'Diploma in Computing', year: 'Year 1', status: 'Active', balance: 'UGX 420,000', lastSeen: 'Yesterday, 17:04' },
  { id: '22/BED/0319', name: 'Peter Ssekabira', programme: 'Bachelor of Education', year: 'Year 4', status: 'On hold', balance: 'UGX 1,240,000', lastSeen: 'Yesterday, 15:27' },
  { id: '24/BIT/0053', name: 'Sarah Achieng', programme: 'BSc Information Technology', year: 'Year 1', status: 'Active', balance: 'UGX 0', lastSeen: '12 Nov, 10:56' },
]

export const studentProfiles: Record<string, StudentProfileData> = {
  '24/BCS/0142': {
    campus: 'Main campus', faculty: 'Faculty of Computing', department: 'Computer Science', semester: 'Semester II · 2025', intake: 'August 2024',
    email: 'aisha.namukasa@students.mmi.ac.ug', phone: '+256 772 410 284', dateOfBirth: '18 Mar 2005', gender: 'Female', address: 'Ntinda, Kampala',
    nextOfKin: { name: 'Margaret Namukasa', relationship: 'Mother', phone: '+256 701 338 290', email: 'margaret.namukasa@example.com' },
    statusHistory: [
      { date: '03 Feb 2025', status: 'Active', detail: 'Registered for Semester II · 2025' },
      { date: '12 Aug 2024', status: 'Active', detail: 'Student record activated after admission' },
      { date: '05 Aug 2024', status: 'Admitted', detail: 'Offer accepted for BSc Computer Science' },
    ],
    documents: [
      { name: 'National identity document', status: 'Verified', updated: '12 Aug 2024' },
      { name: 'UACE certificate', status: 'Verified', updated: '12 Aug 2024' },
      { name: 'Passport photograph', status: 'Received', updated: '10 Aug 2024' },
    ],
  },
  '23/BBA/0871': {
    campus: 'Main campus', faculty: 'Faculty of Business', department: 'Business Management', semester: 'Semester II · 2025', intake: 'August 2023',
    email: 'daniel.okello@students.mmi.ac.ug', phone: '+256 783 215 904', dateOfBirth: '02 Jul 2002', gender: 'Male', address: 'Kawempe, Kampala',
    nextOfKin: { name: 'Peter Okello', relationship: 'Father', phone: '+256 772 112 608', email: 'peter.okello@example.com' },
    statusHistory: [
      { date: '10 Jun 2025', status: 'Graduating', detail: 'Added to November graduation readiness review' },
      { date: '03 Feb 2025', status: 'Active', detail: 'Registered for Semester II · 2025' },
      { date: '14 Aug 2023', status: 'Active', detail: 'Student record activated after admission' },
    ],
    documents: [
      { name: 'National identity document', status: 'Verified', updated: '14 Aug 2023' },
      { name: 'UACE certificate', status: 'Verified', updated: '14 Aug 2023' },
      { name: 'Graduation clearance form', status: 'Pending', updated: '10 Jun 2025' },
    ],
  },
  '24/DCS/0256': {
    campus: 'Main campus', faculty: 'Faculty of Computing', department: 'Computer Science', semester: 'Semester II · 2025', intake: 'August 2024',
    email: 'mariam.atim@students.mmi.ac.ug', phone: '+256 758 204 117', dateOfBirth: '29 Nov 2006', gender: 'Female', address: 'Kira, Wakiso',
    nextOfKin: { name: 'Josephine Atim', relationship: 'Guardian', phone: '+256 704 603 421', email: 'josephine.atim@example.com' },
    statusHistory: [
      { date: '03 Feb 2025', status: 'Active', detail: 'Registered for Semester II · 2025' },
      { date: '15 Aug 2024', status: 'Active', detail: 'Student record activated after admission' },
      { date: '08 Aug 2024', status: 'Admitted', detail: 'Offer accepted for Diploma in Computing' },
    ],
    documents: [
      { name: 'National identity document', status: 'Received', updated: '15 Aug 2024' },
      { name: 'UCE certificate', status: 'Verified', updated: '15 Aug 2024' },
      { name: 'Passport photograph', status: 'Received', updated: '12 Aug 2024' },
    ],
  },
  '22/BED/0319': {
    campus: 'East campus', faculty: 'Faculty of Education', department: 'Teacher Education', semester: 'Semester II · 2025', intake: 'August 2022',
    email: 'peter.ssekabira@students.mmi.ac.ug', phone: '+256 772 551 806', dateOfBirth: '07 Jan 2001', gender: 'Male', address: 'Njeru, Buikwe',
    nextOfKin: { name: 'Ruth Ssekabira', relationship: 'Mother', phone: '+256 703 882 514', email: 'ruth.ssekabira@example.com' },
    statusHistory: [
      { date: '19 May 2025', status: 'On hold', detail: 'Registration paused pending finance review' },
      { date: '03 Feb 2025', status: 'Active', detail: 'Registered for Semester II · 2025' },
      { date: '16 Aug 2022', status: 'Active', detail: 'Student record activated after admission' },
    ],
    documents: [
      { name: 'National identity document', status: 'Verified', updated: '16 Aug 2022' },
      { name: 'UACE certificate', status: 'Verified', updated: '16 Aug 2022' },
      { name: 'Finance clearance', status: 'Pending', updated: '19 May 2025' },
    ],
  },
  '24/BIT/0053': {
    campus: 'Main campus', faculty: 'Faculty of Computing', department: 'Information Systems', semester: 'Semester II · 2025', intake: 'August 2024',
    email: 'sarah.achieng@students.mmi.ac.ug', phone: '+256 759 421 377', dateOfBirth: '11 Sep 2005', gender: 'Female', address: 'Kansanga, Kampala',
    nextOfKin: { name: 'Alice Achieng', relationship: 'Mother', phone: '+256 772 291 834', email: 'alice.achieng@example.com' },
    statusHistory: [
      { date: '03 Feb 2025', status: 'Active', detail: 'Registered for Semester II · 2025' },
      { date: '18 Aug 2024', status: 'Active', detail: 'Student record activated after admission' },
      { date: '09 Aug 2024', status: 'Admitted', detail: 'Offer accepted for BSc Information Technology' },
    ],
    documents: [
      { name: 'National identity document', status: 'Verified', updated: '18 Aug 2024' },
      { name: 'UACE certificate', status: 'Verified', updated: '18 Aug 2024' },
      { name: 'Passport photograph', status: 'Received', updated: '16 Aug 2024' },
    ],
  },
}

export const activities: ActivityItem[] = [
  { title: 'New application received', detail: 'Grace Nabbosa applied for BSc Computer Science', time: '12 min ago', tone: 'blue', icon: ClipboardList },
  { title: 'Payment reconciled', detail: '48 student payments matched to bank statement', time: '34 min ago', tone: 'teal', icon: CreditCard },
  { title: 'Results awaiting review', detail: 'CSC 204 has 6 missing marks to resolve', time: '1 hr ago', tone: 'amber', icon: BookOpen },
  { title: 'Graduation list exported', detail: 'November 2025 list is ready for approval', time: '2 hrs ago', tone: 'violet', icon: GraduationCap },
]

export const enrolmentData = [
  { month: 'Jan', students: 1840, applications: 420 },
  { month: 'Feb', students: 1970, applications: 510 },
  { month: 'Mar', students: 2050, applications: 498 },
  { month: 'Apr', students: 2140, applications: 625 },
  { month: 'May', students: 2260, applications: 710 },
  { month: 'Jun', students: 2320, applications: 694 },
  { month: 'Jul', students: 2380, applications: 755 },
  { month: 'Aug', students: 2470, applications: 840 },
  { month: 'Sep', students: 2560, applications: 912 },
  { month: 'Oct', students: 2640, applications: 876 },
  { month: 'Nov', students: 2710, applications: 942 },
  { month: 'Dec', students: 2846, applications: 968 },
]

export const facultyData = [
  { name: 'Computing', value: 32, color: '#174A84' },
  { name: 'Business', value: 24, color: '#16856B' },
  { name: 'Education', value: 18, color: '#7C3AED' },
  { name: 'Health sciences', value: 14, color: '#B45309' },
  { name: 'Other', value: 12, color: '#CBD5E1' },
]

export const pageMeta: Record<string, { eyebrow: string; title: string; description: string }> = {
  '/profile': { eyebrow: 'Account', title: 'My profile', description: 'Review your signed-in account details and assigned access roles.' },
  '/student/profile': { eyebrow: 'My account', title: 'Student profile', description: 'Update your contact and next-of-kin details while reviewing your verified identity information.' },
  '/student/registrations': { eyebrow: 'My studies', title: 'Course registration and add/drop', description: 'Review your registrations, add eligible courses, and request course drops for staff review.' },
  '/student/learning': { eyebrow: 'My studies', title: 'My learning', description: 'Open course resources, complete assignments, and review submission feedback.' },
  '/student/results': { eyebrow: 'My studies', title: 'Results and transcript', description: 'Review your GPA and officially published course results.' },
  '/student/permits': { eyebrow: 'My clearance', title: 'Clearance, registration & exam permits', description: 'Review your financial clearance status, semester registration confirmations, and examination permits.' },
  '/student/requests': { eyebrow: 'Student requests', title: 'Academic & welfare requests', description: 'Submit and track programme changes, course add/drop, appeals, deferments, and complaints.' },
  '/academic/student-workflows': { eyebrow: 'Student administration', title: 'Student academic requests', description: 'Review programme changes, credit transfers, and academic standing.' },
  '/academic/student-workflows/exams': { eyebrow: 'Student administration', title: 'Student exam requests', description: 'Review special examinations, results remarks and appeals, and retakes.' },
  '/academic/student-workflows/welfare': { eyebrow: 'Student administration', title: 'Student concerns', description: 'Review student complaints and disciplinary cases.' },
  '/examinations/exam-papers': { eyebrow: 'Examinations', title: 'Exam papers', description: 'Submit exam papers for moderation and review their status.' },
  '/examinations/exam-timetable': { eyebrow: 'Examinations', title: 'Examination timetable', description: 'Schedule examination sessions and review venues and invigilators.' },
  '/governance': { eyebrow: 'Academic governance', title: 'Dean of Faculty', description: 'Review faculty operations, academic performance, and institution-scoped priorities.' },
  '/governance/dean-students': { eyebrow: 'Academic governance', title: 'Dean of Students', description: 'Review student support, welfare, and student-affairs operations.' },
  '/governance/hod': { eyebrow: 'Academic governance', title: 'HOD dashboard', description: 'Monitor department operations, academic delivery, and outstanding decisions.' },
  '/governance/coverage': { eyebrow: 'Academic governance', title: 'Course coverage', description: 'Track course delivery and coverage across academic units.' },
  '/governance/meetings': { eyebrow: 'Academic governance', title: 'Meetings & resolutions', description: 'Coordinate governance meetings, decisions, and follow-up actions.' },
  '/governance/approvals': { eyebrow: 'Academic governance', title: 'Approvals & delegations', description: 'Review approval flows, delegated authority, and pending decisions.' },
  '/governance/planning': { eyebrow: 'Academic governance', title: 'Planning, accreditation & risks', description: 'Manage academic plans, accreditation activity, and institutional risks.' },
  '/governance/research-advising': { eyebrow: 'Academic governance', title: 'Research, advising & partnerships', description: 'Coordinate research advising, partnerships, and related academic activity.' },
  '/finance/clearance': { eyebrow: 'Student lifecycle', title: 'Clearance & permits', description: 'Manage clearance policies, payment plans, enrolment verification, registration, and examination permits.' },
  '/finance/clearance/assessments': { eyebrow: 'Student lifecycle', title: 'Fee categories & assessments', description: 'Configure fee categories and assess student financial obligations.' },
  '/finance/clearance/enrolment': { eyebrow: 'Student lifecycle', title: 'Enrolment verification & proof', description: 'Review enrolment evidence and verification status.' },
  '/finance/clearance/registration': { eyebrow: 'Student lifecycle', title: 'Semester registration', description: 'Manage semester registration requirements and confirmations.' },
  '/finance/clearance/permits': { eyebrow: 'Student lifecycle', title: 'Exam sessions & permits', description: 'Manage examination sessions, permits, and verification.' },
  '/student/finance': { eyebrow: 'My account', title: 'Finance statement and receipts', description: 'Review your account balance, posted activity, and recorded payment receipts.' },
  '/student/documents': { eyebrow: 'My documents', title: 'Official document requests', description: 'Request published official documents and track review, issuance, and secure downloads.' },
  '/student/uploads': { eyebrow: 'My documents', title: 'Uploaded documents', description: 'Upload your own documents and track verification status and reviewer feedback.' },
  '/student/sponsors': { eyebrow: 'My account', title: 'Sponsor relationships', description: 'Request sponsor links and manage the consent you have granted.' },
  '/sponsor/students': { eyebrow: 'Sponsor access', title: 'My linked students', description: 'View student identities that have explicitly consented to share with your account.' },
  '/student/notifications': { eyebrow: 'My account', title: 'Notification preferences', description: 'Choose which notification channels and categories may reach your account.' },
  '/notifications/inbox': { eyebrow: 'My account', title: 'Notification inbox', description: 'Review in-app notices delivered to your account and manage read status.' },
  '/notifications/preferences': { eyebrow: 'My account', title: 'Notification preferences', description: 'Choose which channels and notification categories may reach your account.' },
  '/admissions': { eyebrow: 'Admissions office', title: 'Keep every application moving', description: 'Review intake activity, missing documents, and decision queues from one place.' },
  '/admissions/online-application': { eyebrow: 'Applicant portal', title: 'Apply to Peculiar Metropolitan Institute', description: 'Submit an application or track progress using your application reference.' },
  '/admissions/criteria': { eyebrow: 'Admissions governance', title: 'Programme entry criteria', description: 'Draft, endorse, and approve programme admission requirements.' },
  '/admissions/application-pipeline': { eyebrow: 'Admissions office', title: 'Application pipeline', description: 'Follow applicants from submission through review and decision stages.' },
  '/admissions/applicant-review': { eyebrow: 'Admissions office', title: 'Applicant review', description: 'Review shortlist quality, programme fit, and faculty-level decision readiness.' },
  '/admissions/document-verification': { eyebrow: 'Admissions office', title: 'Document verification', description: 'Monitor required documents, missing files, and verification completion.' },
  '/admissions/offers-decisions': { eyebrow: 'Admissions office', title: 'Offers & decisions', description: 'Manage offers, acceptances, waitlists, and programme allocation decisions.' },
  '/admissions/matriculation': { eyebrow: 'Enrollment services', title: 'Enrollment & matriculation', description: 'Move accepted applicants through confirmation, document clearance, student ID creation, and first registration.' },
  '/central-registration': { eyebrow: 'Registry services', title: 'Central registration', description: 'Verify accepted applicants, resolve offer conditions, confirm fees, and activate official student records.' },
  '/admissions/intake-planning': { eyebrow: 'Admissions office', title: 'Intake planning', description: 'Plan capacity, intakes, and applicant volume for each programme and campus.' },
  '/admissions/reports': { eyebrow: 'Admissions office', title: 'Reports & trends', description: 'Measure conversion rates and track admissions performance over time.' },
  '/students': { eyebrow: 'Student management', title: 'Student overview', description: 'Monitor student records, status distribution, and pending lifecycle work.' },
  '/students/directory': { eyebrow: 'Student management', title: 'Student directory', description: 'Search student records and review academic, contact, and document details.' },
  '/students/guardian': { eyebrow: 'Student management', title: 'Guardian summary', description: 'Verify a guardian by phone and view the student fee and standing summary.' },
  '/students/placement': { eyebrow: 'Student management', title: 'Placement & status', description: 'Review each student’s programme, campus, year, and current status.' },
  '/students/lifecycle': { eyebrow: 'Student management', title: 'Lifecycle requests', description: 'Coordinate student transfers, deferments, withdrawals, and reinstatements.' },
  '/students/academic-requests': { eyebrow: 'Student management', title: 'Academic requests & standing', description: 'Review programme changes, credit transfers, probation, and academic progression.' },
  '/students/lifecycle-review': { eyebrow: 'Student management', title: 'Deferments & profile corrections', description: 'Review deferment, return-to-study, and profile correction requests.' },
  '/students/documents': { eyebrow: 'Student management', title: 'Documents & verification', description: 'Monitor student document completeness and verification state.' },
  '/academics': { eyebrow: 'Academic structure', title: 'Academic structure overview', description: 'Explore how your institution, academic organisation, programmes, and policies fit together.' },
  '/academics/institutions': { eyebrow: 'Academic structure', title: 'Institutions & campuses', description: 'Manage institutional identity and the campuses where academic activity takes place.' },
  '/academics/faculties': { eyebrow: 'Academic structure', title: 'Faculties & schools', description: 'Organise academic departments under faculties, schools, and colleges.' },
  '/academics/departments': { eyebrow: 'Academic structure', title: 'Departments', description: 'Maintain departments and their parent academic units.' },
  '/academics/programmes': { eyebrow: 'Academic structure', title: 'Programmes', description: 'Define awards, study duration, and the academic units responsible for delivery.' },
  '/academics/courses': { eyebrow: 'Academic structure', title: 'Course units', description: 'Maintain course units, codes, credit units, and academic levels.' },
  '/academics/curricula': { eyebrow: 'Academic structure', title: 'Curriculum & credit units', description: 'Arrange course units into programme structures and progression requirements.' },
  '/academics/calendar': { eyebrow: 'Academic structure', title: 'Academic years & semesters', description: 'Configure academic years, semesters, and their key dates.' },
  '/academics/grading': { eyebrow: 'Academic structure', title: 'Grading systems', description: 'Configure grading scales and the rules used to interpret academic results.' },
  '/registration': { eyebrow: 'Semester operations', title: 'Registration control room', description: 'Track registration progress, exceptions, and credit-load compliance.' },
  '/registration/course-registration': { eyebrow: 'Semester operations', title: 'Course registration', description: 'Track student course selections and registration completion.' },
  '/registration/course-changes': { eyebrow: 'Semester operations', title: 'Student course-change requests', description: 'Review student-submitted course additions and drops.' },
  '/examinations/student-requests': { eyebrow: 'Examinations', title: 'Student exam requests', description: 'Review special exams, results remarks and appeals, and retakes.' },
  '/welfare/student-concerns': { eyebrow: 'Student welfare', title: 'Student concerns', description: 'Review student complaints and disciplinary cases.' },
  '/registration/approvals': { eyebrow: 'Semester operations', title: 'Approvals & exceptions', description: 'Review pending approvals and resolve registration exceptions.' },
  '/registration/add-drop': { eyebrow: 'Semester operations', title: 'Add/drop requests', description: 'Process course changes within the approved registration window.' },
  '/registration/credit-load': { eyebrow: 'Semester operations', title: 'Credit-load compliance', description: 'Identify students outside programme credit-load rules.' },
  '/timetabling': { eyebrow: 'Teaching operations', title: 'Timetabling', description: 'Coordinate rooms, lecturers, exam slots, and conflict-free academic schedules.' },
  '/timetabling/schedules': { eyebrow: 'Teaching operations', title: 'Weekly schedules', description: 'Review teaching sessions by course, group, day, and time.' },
  '/timetabling/venues': { eyebrow: 'Teaching operations', title: 'Rooms & venues', description: 'Track venue capacity, utilization, and room availability.' },
  '/timetabling/lecturer-allocation': { eyebrow: 'Teaching operations', title: 'Lecturer allocation', description: 'Balance teaching assignments and lecturer availability.' },
  '/timetabling/conflicts': { eyebrow: 'Teaching operations', title: 'Conflict resolution', description: 'Resolve room, lecturer, and cohort scheduling clashes.' },
  '/attendance': { eyebrow: 'Teaching operations', title: 'Attendance', description: 'Monitor attendance sessions, corrections, and student participation signals.' },
  '/attendance/sessions': { eyebrow: 'Teaching operations', title: 'Sessions & registers', description: 'Track class registers and lecturer submission status by scheduled session.' },
  '/attendance/alerts': { eyebrow: 'Teaching operations', title: 'Attendance alerts', description: 'Follow students and cohorts below the institution attendance threshold.' },
  '/attendance/corrections': { eyebrow: 'Teaching operations', title: 'Correction requests', description: 'Review authorized requests to correct submitted attendance records.' },
  '/attendance/reports': { eyebrow: 'Teaching operations', title: 'Attendance reports & trends', description: 'Compare participation by course, programme, cohort, and teaching period.' },
  '/examinations': { eyebrow: 'Assessment & results', title: 'Examinations', description: 'Monitor marks entry, moderation, approvals, and publication readiness.' },
  '/examinations/assessment-setup': { eyebrow: 'Assessment & results', title: 'Assessment setup', description: 'Coordinate assessment components, schedules, and course coverage.' },
  '/examinations/marks-entry': { eyebrow: 'Assessment & results', title: 'Marks entry', description: 'Monitor marks submission and resolve missing result records.' },
  '/examinations/moderation': { eyebrow: 'Assessment & results', title: 'Moderation & approvals', description: 'Review moderated results and approval readiness.' },
  '/examinations/publication': { eyebrow: 'Assessment & results', title: 'Results publication', description: 'Control approved result release and publication status.' },
  '/finance': { eyebrow: 'Student finance', title: 'Finance overview', description: 'See fees, reconciliations, collections, and student account exceptions.' },
  '/finance/billing': { eyebrow: 'Student finance', title: 'Fees & billing', description: 'Review fee schedules, invoices, and billing batches.' },
  '/finance/reconciliation': { eyebrow: 'Student finance', title: 'Payments & reconciliation', description: 'Match received payments and resolve unmatched transactions.' },
  '/finance/accounts': { eyebrow: 'Student finance', title: 'Student accounts', description: 'Review balances, statements, and account holds.' },
  '/finance/budgets': { eyebrow: 'Student finance', title: 'Institutional budgets', description: 'Plan and review departmental and academic-year budget allocations.' },
  '/finance/refunds': { eyebrow: 'Student finance', title: 'Refunds & adjustments', description: 'Process adjustment requests and controlled refund approvals.' },
  '/scholarships': { eyebrow: 'Student finance', title: 'Scholarships & sponsorships', description: 'Manage approved awards, sponsor allocations, limits, and student funding.' },
  '/learning': { eyebrow: 'Learning resources', title: 'Learning resources', description: 'Organize course materials, assignments, submissions, and learner access.' },
  '/library': { eyebrow: 'Library services', title: 'Library management', description: 'Keep catalogues, circulation, overdue items, and clearance visible.' },
  '/staff': { eyebrow: 'People operations', title: 'Staff & HR', description: 'Maintain staff profiles, contracts, qualifications, leave, and workload.' },
  '/staff/directory': { eyebrow: 'People operations', title: 'Staff directory', description: 'Find staff profiles, departments, positions, and contact records.' },
  '/staff/contracts': { eyebrow: 'People operations', title: 'Contracts & credentials', description: 'Track contract dates, qualifications, and credential verification.' },
  '/staff/leave': { eyebrow: 'People operations', title: 'Leave management', description: 'Review leave balances, requests, and approval queues.' },
  '/staff/workload': { eyebrow: 'People operations', title: 'Workload planning', description: 'Monitor teaching and service allocations across faculties.' },
  '/staff/hiring': { eyebrow: 'People operations', title: 'Hiring', description: 'Manage vacancies, candidate applications, and hiring decisions.' },
  '/staff/payroll': { eyebrow: 'People operations', title: 'Payroll', description: 'Manage payroll runs, payslip items, and settlement status.' },
  '/staff/appraisals': { eyebrow: 'People operations', title: 'Appraisals', description: 'Record performance reviews and manage staff development outcomes.' },
  '/staff/training': { eyebrow: 'People operations', title: 'Training & development', description: 'Manage staff training requests and completed development records.' },
  '/staff/disciplinary': { eyebrow: 'People operations', title: 'Staff discipline', description: 'Manage staff disciplinary cases, evidence, hearings, decisions, and appeals.' },
  '/accommodation': { eyebrow: 'Campus life', title: 'Accommodation', description: 'Manage residences, rooms, allocations, check-ins, and occupancy.' },
  '/internship': { eyebrow: 'Experiential learning', title: 'Internship & research', description: 'Track placements, supervisors, logbooks, research projects, and approvals.' },
  '/welfare': { eyebrow: 'Student support', title: 'Student welfare', description: 'Coordinate restricted support cases, appointments, and follow-up tasks.' },
  '/graduation': { eyebrow: 'Completion & alumni', title: 'Graduation & alumni', description: 'Review academic, financial, and library clearance before graduation.' },
  '/communications': { eyebrow: 'Institution communications', title: 'Communications', description: 'Create announcements, templates, and controlled notification campaigns.' },
  '/communications/broadcasts': { eyebrow: 'Institution communications', title: 'Campaigns', description: 'Target active account audiences with independently approved communications.' },
  '/communications/templates': { eyebrow: 'Institution communications', title: 'Notification templates', description: 'Maintain reusable message content, variables, and category classifications.' },
  '/communications/campaigns': { eyebrow: 'Institution communications', title: 'Compose & schedule', description: 'Send channel-specific notices or create recurring notification schedules.' },
  '/communications/delivery': { eyebrow: 'Institution communications', title: 'Delivery history', description: 'Inspect recipient-level channel status, audit details, and retry failed deliveries.' },
  '/quality': { eyebrow: 'Quality assurance', title: 'Quality assurance', description: 'Track evaluations, programme performance, surveys, and improvement actions.' },
  '/quality/evaluations': { eyebrow: 'Quality assurance', title: 'Course evaluations', description: 'Manage course feedback windows, eligible responses, and aggregate results.' },
  '/quality/programme-reviews': { eyebrow: 'Quality assurance', title: 'Programme reviews', description: 'Coordinate self-study, supporting evidence, independent decisions, and close-out.' },
  '/quality/improvement-actions': { eyebrow: 'Quality assurance', title: 'Improvement actions', description: 'Assign owners, monitor progress, and independently verify completed actions.' },
  '/quality/surveys': { eyebrow: 'Quality assurance', title: 'Surveys & tracer studies', description: 'Manage student surveys, graduate tracer studies, and published aggregate findings.' },
  '/student/quality-surveys': { eyebrow: 'Student self-service', title: 'Course evaluations & surveys', description: 'Complete eligible course evaluations, institutional surveys, and graduate tracer studies.' },
  '/check4/timetable': { eyebrow: 'Timetabling', title: 'Timetable optimization', description: 'Build teaching schedules while checking room and lecturer conflicts.' },
  '/check4/identity': { eyebrow: 'Administration', title: 'People & identity records', description: 'Link applicant, student, staff, and alumni records to one person.' },
  '/check4/alumni': { eyebrow: 'Graduation & alumni', title: 'Alumni mentorship & giving', description: 'Manage alumni mentorship requests and donations.' },
  '/check4/repository': { eyebrow: 'Library services', title: 'Digital library access', description: 'Manage secure access to the digital repository.' },
  '/check4/bank': { eyebrow: 'Student finance', title: 'Import bank statement', description: 'Import bank statements into finance reconciliation.' },
  '/check4/integrity': { eyebrow: 'Graduation & alumni', title: 'Certificate & transcript signing', description: 'Create verification signatures for certificates and transcripts.' },
  '/check5': { eyebrow: 'Administration', title: 'Data management', description: 'Review and maintain institution-scoped operational records.' },
  '/procurement': { eyebrow: 'Operations', title: 'Procurement & inventory', description: 'Coordinate suppliers, requisitions, stock movements, and institutional assets.' },
  '/administration': { eyebrow: 'Platform governance', title: 'System administration & audit', description: 'Monitor health, audit events, jobs, integrations, imports, and operational controls.' },
  '/administration/audit-log': { eyebrow: 'Platform governance', title: 'Audit log', description: 'Review authorized changes and actions recorded across TIMS.' },
  '/administration/system-health': { eyebrow: 'Platform governance', title: 'System health', description: 'Inspect the live status of application services and dependencies.' },
  '/administration/security': { eyebrow: 'Platform governance', title: 'Security & access', description: 'Review security events and institution account MFA enrollment status.' },
  '/administration/maintenance': { eyebrow: 'Platform governance', title: 'Scheduled maintenance', description: 'Schedule tenant-scoped maintenance notices and review published windows.' },
  '/administration/retention': { eyebrow: 'Platform governance', title: 'Data retention review', description: 'Configure retention and submit dry-run counts for independent review.' },
  '/administration/configuration-baseline': { eyebrow: 'Platform governance', title: 'Configuration baseline', description: 'Compare redacted configuration statuses with the latest approved deployment baseline.' },
  '/administration/jobs-integrations': { eyebrow: 'Platform governance', title: 'Jobs & integrations', description: 'Monitor scheduled jobs and connected service health.' },
  '/administration/imports': { eyebrow: 'Platform governance', title: 'Data imports', description: 'Review import batches, validation results, and processing status.' },
  '/administration/document-templates': { eyebrow: 'Institution administration', title: 'Official document templates', description: 'Design branded, versioned templates and issue traceable student documents.' },
  '/reports': { eyebrow: 'Institutional intelligence', title: 'Reports & analytics', description: 'Build a clear view of institutional performance and operational health.' },
  '/enterprise': { eyebrow: 'Enterprise services', title: 'Enterprise operations', description: 'Access backend-backed accounting, convocation, examination, and regulator workflows.' },
  '/alumni/me': { eyebrow: 'Alumni portal', title: 'Alumni self-service', description: 'Manage your alumni profile, record donations, and request official transcripts.' },
  '/enterprise/finance': { eyebrow: 'Enterprise services', title: 'Accounting reference data', description: 'Maintain general-ledger account references and dated foreign-exchange rates.' },
  '/enterprise/recruitment': { eyebrow: 'Enterprise services', title: 'Panel recruitment', description: 'Coordinate interview scoring, hiring decisions, and staff conversion.' },
  '/enterprise/convocations': { eyebrow: 'Enterprise services', title: 'Convocation operations', description: 'Manage attendee tickets, gown circulation, and ceremony-day check-in.' },
  '/enterprise/exam-scripts': { eyebrow: 'Enterprise services', title: 'Anonymous examination scripts', description: 'Issue examination scripts and record marks using anonymous script codes.' },
  '/enterprise/regulatory-exports': { eyebrow: 'Enterprise services', title: 'Regulatory exports', description: 'Generate filtered regulator data packs and review recorded exports.' },
  '/reports/institutional': { eyebrow: 'Institutional intelligence', title: 'Institution-wide indicators', description: 'Review enrolment, registrations, admissions, and published results across the institution.' },
  '/reports/academic-performance': { eyebrow: 'Academic intelligence', title: 'Academic analysis', description: 'Compare published results, progression, registration, and attendance outcomes.' },
  '/reports/finance-analytics': { eyebrow: 'Finance intelligence', title: 'Financial overview', description: 'Analyze billing totals, balances, and finance records for the selected filters.' },
  '/reports/operations': { eyebrow: 'Operations intelligence', title: 'Operational analysis', description: 'Review staff workload and library clearance records, including exceptions that need attention.' },
  '/users': { eyebrow: 'Access governance', title: 'Users & roles', description: 'Configure permission-led access for staff and institutional users.' },
  '/settings': { eyebrow: 'Institution configuration', title: 'Settings', description: 'Shape the institution identity, visual system, and operational preferences.' },
  '/settings/identity': { eyebrow: 'Institution configuration', title: 'Institution identity', description: 'Maintain the institution name, logo, location, and official contact details.' },
  '/settings/appearance': { eyebrow: 'Institution configuration', title: 'Theme & appearance', description: 'Configure the visual system and display mode for the workspace.' },
  '/settings/calendar': { eyebrow: 'Institution configuration', title: 'Academic calendar', description: 'Set the active academic year, semester, and teaching period dates.' },
  '/settings/notifications': { eyebrow: 'Institution configuration', title: 'Notifications', description: 'Choose which operational updates reach this workspace.' },
  '/settings/roles': { eyebrow: 'Institution configuration', title: 'Roles & permissions', description: 'Review access templates and permission governance.' },
  '/settings/security': { eyebrow: 'Institution configuration', title: 'Security policy', description: 'Configure session policy, password guidance, and privileged action review.' },
  '/settings/defaults': { eyebrow: 'Institution configuration', title: 'System defaults', description: 'Set record formats, academic defaults, and retention periods.' },
  '/settings/integrations': { eyebrow: 'Institution configuration', title: 'Integrations', description: 'Review connector endpoints, environment settings, and preview checks.' },
  '/settings/backups': { eyebrow: 'Institution configuration', title: 'Backups & restore', description: 'Export local settings, configure retention, and restore an approved settings backup.' },
}




export const moduleIcons: Record<string, LucideIcon> = {
  '/admissions': ClipboardList,
  '/admissions/application-pipeline': ClipboardList,
  '/admissions/applicant-review': UserRound,
  '/admissions/document-verification': FileText,
  '/admissions/offers-decisions': ShieldCheck,
  '/admissions/matriculation': GraduationCap,
  '/admissions/criteria': ShieldCheck,
  '/admissions/intake-planning': CalendarDays,
  '/admissions/reports': ChartNoAxesCombined,
  '/students': UserRound,
  '/students/directory': UserRound,
  '/students/placement': MapPin,
  '/students/lifecycle': ArrowRightLeft,
  '/students/documents': FileText,
  '/academics': LayoutDashboard,
  '/academics/institutions': Building2,
  '/academics/faculties': Landmark,
  '/academics/departments': Network,
  '/academics/programmes': GraduationCap,
  '/academics/courses': BookOpenText,
  '/academics/curricula': ListTree,
  '/academics/calendar': CalendarDays,
  '/academics/grading': ShieldCheck,
  '/registration': GraduationCap,
  '/registration/course-registration': GraduationCap,
  '/registration/approvals': ShieldCheck,
  '/registration/add-drop': ArrowRightLeft,
  '/registration/credit-load': ListTree,
  '/timetabling': ClipboardList,
  '/timetabling/schedules': CalendarDays,
  '/timetabling/venues': Building2,
  '/timetabling/lecturer-allocation': UsersRound,
  '/timetabling/conflicts': ShieldCheck,
  '/attendance': UsersRound,
  '/attendance/sessions': ClipboardList,
  '/attendance/alerts': CirclePause,
  '/attendance/corrections': ArrowRightLeft,
  '/attendance/reports': ChartNoAxesCombined,
  '/examinations': ClipboardList,
  '/examinations/assessment-setup': ClipboardList,
  '/examinations/marks-entry': FileText,
  '/examinations/moderation': ShieldCheck,
  '/examinations/publication': CalendarDays,
  '/finance': CreditCard,
  '/finance/billing': CreditCard,
  '/finance/reconciliation': ArrowRightLeft,
  '/finance/accounts': UsersRound,
  '/finance/refunds': FileText,
  '/scholarships': GraduationCap,
  '/reports': ChartNoAxesCombined,
  '/enterprise': Landmark,
  '/enterprise/finance': Landmark,
  '/enterprise/recruitment': UsersRound,
  '/enterprise/convocations': GraduationCap,
  '/enterprise/exam-scripts': FileCheck2,
  '/enterprise/regulatory-exports': ChartNoAxesCombined,
  '/learning': BookOpen,
  '/library': Library,
  '/staff': UserRound,
  '/accommodation': Building2,
  '/internship': GraduationCap,
  '/welfare': UsersRound,
  '/graduation': GraduationCap,
  '/communications': ClipboardList,
  '/quality': ChartNoAxesCombined,
  '/procurement': Building2,
  '/administration': Settings2,
}



for (const group of genericOperationalGroups) {
  const parentMeta = pageMeta[group.basePath]

  for (const area of group.items) {
    if (area.href === group.basePath) continue

    pageMeta[area.href] = { eyebrow: parentMeta.eyebrow, title: area.label, description: area.description }
    moduleIcons[area.href] = area.icon
  }
}

export const institutionDefaults = {
  name: 'Peculiar Metropolitan Institute',
  shortName: 'MMI',
  location: 'Kampala, Uganda',
  type: 'University',
  activeTerm: 'Semester II · 2025',
  phone: '+256 312 880 000',
  email: 'registry@mmi.ac.ug',
  address: 'Plot 24, University Avenue, Kampala',
  campusCount: '3 campuses',
  accreditation: 'NCHE-ready configuration',
  library: Library,
  institution: Building2,
}
