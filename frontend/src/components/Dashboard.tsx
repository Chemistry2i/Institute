import { useEffect, useState } from 'react'
import { Badge, Button, Card, EmptyNotice, KpiCard, KpiSkeleton, Skeleton } from './ui'
import { useAppContext } from '../app-context'
import { adminNavigationItems, navigationItems, type Permission, type RoleName } from '../data'
import { BookOpen as BookOpenIcon, CalendarDays as CalendarDaysIcon, ChevronRight, ClipboardList, CreditCard, Database, Download, ExternalLink, FileText as FileTextIcon, GraduationCap, RefreshCw, ShieldCheck, UsersRound, Zap, type LucideIcon } from 'lucide-react'
import { Link } from 'react-router-dom'
import { admissionsApi, type ApiAuditEvent, type ApiInstitutionReport, type ApiSystemHealth } from '../admissions-api'

type RoleWorkspaceConfig = {
  title: string
  description: string
  metrics: Array<{ label: string; value: string; detail: string; icon: LucideIcon; tone: 'blue' | 'teal' | 'purple' | 'amber' }>
  queue: Array<{ label: string; status: string }>
  queueMessage?: string
  actions: Array<{ label: string; href: string; permission: Permission; icon: LucideIcon }>
  actionsMessage?: string
}

const roleWorkspaces: Partial<Record<RoleName, RoleWorkspaceConfig>> = {
  Student: {
    title: 'My student workspace', description: 'A personal view of registration history, published results, and account tasks.',
    metrics: [],
    queue: [],
    actions: [
      { label: 'Review my registrations', href: '/student/registrations', permission: 'student:self:read', icon: BookOpenIcon },
      { label: 'Add or request to drop a course', href: '/student/registrations', permission: 'student:self:registration:write', icon: BookOpenIcon },
      { label: 'View my published results', href: '/student/results', permission: 'student:self:read', icon: GraduationCap },
      { label: 'View my finance statement', href: '/student/finance', permission: 'finance:self:read', icon: CreditCard },
      { label: 'Request official documents', href: '/student/documents', permission: 'documents:self:request', icon: FileTextIcon },
      { label: 'Upload my documents', href: '/student/uploads', permission: 'student:self:documents', icon: FileTextIcon },
      { label: 'Manage sponsor relationships', href: '/student/sponsors', permission: 'student:sponsor:self:manage', icon: UsersRound },
      { label: 'Update my profile', href: '/student/profile', permission: 'student:self:profile:read', icon: UsersRound },
      { label: 'Manage notification preferences', href: '/notifications/preferences', permission: 'communications:self:preferences', icon: ShieldCheck },
    ],
  },
  'Parent / Sponsor': {
    title: 'Sponsor workspace', description: 'Review students who have explicitly consented to share their relationship with you.',
    metrics: [],
    queue: [],
    actions: [{ label: 'View linked students', href: '/sponsor/students', permission: 'student:sponsor:self:read', icon: UsersRound }],
  },
  Lecturer: {
    title: 'Teaching workspace', description: 'Prioritize teaching delivery, assessment, and assigned student work.',
    metrics: [],
    queue: [],
    actions: [
      { label: 'Review assessments', href: '/examinations/marks-entry', permission: 'examinations.view', icon: ClipboardList },
      { label: 'View academic structure', href: '/academics/courses', permission: 'academics.view', icon: BookOpenIcon },
    ],
  },
  'Class Tutor': {
    title: 'Tutor workspace', description: 'Follow assigned cohorts, attendance concerns, and student support tasks.',
    metrics: [],
    queue: [],
    actions: [
      { label: 'Review attendance alerts', href: '/attendance/alerts', permission: 'attendance.view', icon: CalendarDaysIcon },
      { label: 'Open student directory', href: '/students/directory', permission: 'students.view', icon: UsersRound },
      { label: 'Review welfare follow-ups', href: '/welfare/follow-up', permission: 'welfare.view', icon: ShieldCheck },
    ],
  },
  'Admissions Officer': {
    title: 'Admissions workspace', description: 'Work applicant review, verification, offers, and matriculation queues.',
    metrics: [],
    queue: [],
    actions: [
      { label: 'Review application pipeline', href: '/admissions/application-pipeline', permission: 'admissions.view', icon: ClipboardList },
      { label: 'Process matriculation', href: '/admissions/matriculation', permission: 'admissions.view', icon: GraduationCap },
      { label: 'Verify documents', href: '/admissions/document-verification', permission: 'admissions.view', icon: FileTextIcon },
    ],
  },
  'Academic Registrar': {
    title: 'Registrar workspace', description: 'Coordinate enrollment, academic records, approvals, and student progression.',
    metrics: [],
    queue: [],
    actions: [
      { label: 'Review registration approvals', href: '/registration/approvals', permission: 'registration.view', icon: ClipboardList },
      { label: 'Review enrollment pipeline', href: '/admissions/matriculation', permission: 'admissions.view', icon: GraduationCap },
      { label: 'Manage academic periods', href: '/academics/calendar', permission: 'academics.view', icon: CalendarDaysIcon },
    ],
  },
  'Finance Officer': {
    title: 'Finance workspace', description: 'Prioritize billing, unmatched payments, student accounts, and approvals.',
    metrics: [],
    queue: [],
    actions: [
      { label: 'Review reconciliation', href: '/finance/reconciliation', permission: 'finance.view', icon: CreditCard },
      { label: 'Review student accounts', href: '/finance/accounts', permission: 'finance.view', icon: UsersRound },
      { label: 'Manage billing', href: '/finance/billing', permission: 'finance.view', icon: ClipboardList },
    ],
  },
  'Examination Officer': {
    title: 'Examinations workspace', description: 'Monitor marks entry, moderation, approvals, and results publication.',
    metrics: [],
    queue: [],
    actions: [
      { label: 'Review marks entry', href: '/examinations/marks-entry', permission: 'examinations.view', icon: FileTextIcon },
      { label: 'Open moderation queue', href: '/examinations/moderation', permission: 'examinations.view', icon: ShieldCheck },
      { label: 'Manage result releases', href: '/examinations/publication', permission: 'examinations.view', icon: GraduationCap },
    ],
  },
}

type DashboardLiveData = Pick<RoleWorkspaceConfig, 'metrics' | 'queue' | 'queueMessage'> & { error?: string }

function dashboardMetric(label: string, value: string | number, detail: string, icon: LucideIcon, tone: RoleWorkspaceConfig['metrics'][number]['tone']): RoleWorkspaceConfig['metrics'][number] {
  return { label, value: `${value}`, detail, icon, tone }
}

function unavailableDashboardData(message: string, error?: string): DashboardLiveData {
  return { metrics: [], queue: [], queueMessage: message, error }
}

async function loadRoleDashboardData(role: RoleName, can: (permission: Permission) => boolean): Promise<DashboardLiveData> {
  try {
    if (role === 'Student') {
      const [historyResult, transcriptResult, financeResult] = await Promise.allSettled([
        admissionsApi.myRegistrationHistory(),
        admissionsApi.myTranscript(),
        admissionsApi.myFinanceStatement('UGX'),
      ])
      const metrics: RoleWorkspaceConfig['metrics'] = []
      const queue: RoleWorkspaceConfig['queue'] = []
      const errors: string[] = []
      if (historyResult.status === 'fulfilled') {
        const history = historyResult.value
        const registered = history.filter((item) => item.status === 'REGISTERED').length
        const pending = history.filter((item) => item.status === 'PENDING_ADD' || item.status === 'PENDING_DROP').length
        metrics.push(dashboardMetric('Registered course units', registered, 'Across available registration history', BookOpenIcon, 'blue'))
        if (pending) queue.push({ label: 'Pending add/drop requests', status: `${pending}` })
      } else errors.push('Registration history could not be loaded.')
      if (transcriptResult.status === 'fulfilled') {
        metrics.push(dashboardMetric('Published results', transcriptResult.value.publishedResults.length, 'Available on your transcript', GraduationCap, 'purple'))
      } else errors.push('Published results could not be loaded.')
      if (financeResult.status === 'fulfilled') {
        const { balance, currency } = financeResult.value
        const amount = new Intl.NumberFormat('en-UG', { style: 'currency', currency, maximumFractionDigits: 0 }).format(Math.abs(balance))
        metrics.push(dashboardMetric('Account balance', amount, balance > 0 ? 'Outstanding on your account' : balance < 0 ? 'Credit on your account' : 'No outstanding balance', CreditCard, 'amber'))
        if (balance > 0) queue.push({ label: 'Outstanding account balance', status: amount })
      } else errors.push('Your finance statement could not be loaded.')
      return {
        metrics, queue,
        queueMessage: errors.length ? 'Some personal records could not be loaded. Refresh to try again.' : 'No pending registration or finance actions were found.',
        ...(errors.length ? { error: errors.join(' ') } : {}),
      }
    }

    if (role === 'Parent / Sponsor') {
      const students = await admissionsApi.mySponsoredStudents()
      return {
        metrics: [dashboardMetric('Linked students', students.length, 'Active consented relationships', UsersRound, 'blue')],
        queue: students.map((student) => ({
          label: `${student.studentNumber} · ${student.firstName} ${student.lastName}`.trim(),
          status: 'Consent active',
        })),
        queueMessage: students.length ? '' : 'No students have an active consented relationship with your account.',
      }
    }

    if (role === 'Lecturer' || role === 'Class Tutor') {
      return unavailableDashboardData(
        role === 'Lecturer'
          ? 'Teaching assignments and marks are not exposed through a verified lecturer-scoped dashboard API yet.'
          : 'Tutor groups, attendance alerts, and follow-ups are not exposed through a verified tutor-scoped dashboard API yet.',
      )
    }

    if (role === 'Admissions Officer') {
      const summary = await admissionsApi.summary()
      return {
        metrics: [
          dashboardMetric('Applications', summary.totalApplications, 'All recorded admissions periods', ClipboardList, 'blue'),
          dashboardMetric('Intake groups', summary.intakes.length, 'Intakes represented in application records', UsersRound, 'teal'),
          dashboardMetric('Application stages', summary.stages.length, 'Stages with recorded applications', ShieldCheck, 'purple'),
        ],
        queue: summary.stages.map((item) => ({
          label: `Applications · ${item.stage.replace(/_/g, ' ').toLowerCase()}`,
          status: `${item.count}`,
        })),
        queueMessage: 'No applications are currently recorded.',
      }
    }

    if (role === 'Student Registrar') {
      const overview = await admissionsApi.studentOverview()
      const active = overview.statusCounts.find((item) => item.status === 'ACTIVE')?.total
      return {
        metrics: [
          dashboardMetric('Student records', overview.totalStudents, 'Institution-wide student total', UsersRound, 'blue'),
          ...(active === undefined ? [] : [dashboardMetric('Active students', active, 'Institution-wide active records', ShieldCheck, 'teal')]),
        ],
        queue: [],
        queueMessage: 'Student totals are live; student-account assignment queues are not provided by this summary endpoint.',
      }
    }

    if (role === 'Student Lifecycle Approver') {
      const requests = await admissionsApi.studentLifecycleRequests('PENDING')
      return {
        metrics: [dashboardMetric('Pending lifecycle requests', requests.length, 'Awaiting a lifecycle decision', ClipboardList, 'amber')],
        queue: requests.slice(0, 6).map((request) => ({
          label: `${request.studentNumber} · ${request.type.replace(/_/g, ' ').toLowerCase()}`,
          status: 'Pending',
        })),
        queueMessage: 'No lifecycle requests are awaiting review.',
      }
    }

    if (role === 'Student Document Verifier') {
      const page = await admissionsApi.studentDocuments('', 'RECEIVED', 0, 6)
      return {
        metrics: [dashboardMetric('Documents awaiting verification', page.totalElements, 'Received documents across the institution', FileTextIcon, 'amber')],
        queue: page.content.map((document) => ({
          label: `${document.studentName} · ${document.name}`,
          status: 'Received',
        })),
        queueMessage: 'No received student documents are awaiting verification.',
      }
    }

    if (role === 'Finance Officer' || role === 'Finance Controller' || role === 'Accounts Officer') {
      const [invoiceResult, refundResult] = await Promise.allSettled([
        admissionsApi.financeInvoices(),
        admissionsApi.pendingFinanceRefunds(),
      ])
      const metrics: RoleWorkspaceConfig['metrics'] = []
      const queue: RoleWorkspaceConfig['queue'] = []
      const errors: string[] = []
      if (invoiceResult.status === 'fulfilled') {
        const invoices = invoiceResult.value
        const outstanding = invoices.filter((invoice) => invoice.status === 'POSTED' && invoice.outstanding > 0).length
        metrics.push(dashboardMetric('Invoices', invoices.length, 'Live finance records across currencies', CreditCard, 'blue'))
        metrics.push(dashboardMetric('Invoices with balances', outstanding, 'Posted invoices with an outstanding amount', ClipboardList, 'amber'))
      } else errors.push('Finance invoices could not be loaded.')
      if (refundResult.status === 'fulfilled') {
        metrics.push(dashboardMetric('Refunds pending', refundResult.value.length, 'Awaiting a finance decision', FileTextIcon, 'purple'))
        if (refundResult.value.length) queue.push({ label: 'Pending refund requests', status: `${refundResult.value.length}` })
      } else errors.push('Pending refunds could not be loaded.')
      if (can('finance.approve')) {
        try {
          const adjustments = await admissionsApi.pendingFinanceAdjustments()
          metrics.push(dashboardMetric('Adjustments pending', adjustments.length, 'Awaiting controller approval', ShieldCheck, 'teal'))
          if (adjustments.length) queue.push({ label: 'Pending financial adjustments', status: `${adjustments.length}` })
        } catch (error) {
          errors.push(error instanceof Error ? error.message : 'Pending adjustments could not be loaded.')
        }
      }
      return {
        metrics, queue,
        queueMessage: errors.length ? 'Some finance records could not be loaded. Refresh to try again.' : 'No pending finance approvals were reported.',
        ...(errors.length ? { error: errors.join(' ') } : {}),
      }
    }

    if (role === 'Learning Coordinator') {
      const [spaces, assignments, resources] = await Promise.all([
        admissionsApi.learningCourseSpaces(),
        admissionsApi.learningAssignments(),
        admissionsApi.learningResources(),
      ])
      const publishedResources = resources.filter((resource) => resource.published).length
      return {
        metrics: [
          dashboardMetric('Course spaces', spaces.length, 'Available learning course spaces', BookOpenIcon, 'blue'),
          dashboardMetric('Assignments', assignments.length, 'Assignments across available course spaces', ClipboardList, 'teal'),
          dashboardMetric('Published resources', publishedResources, 'Resources available to students', FileTextIcon, 'purple'),
        ],
        queue: [],
        queueMessage: 'Course, assignment, and resource totals are live; submission review counts are not included.',
      }
    }

    if (role === 'Graduation Officer' || role === 'Alumni Relations Officer') {
      const overview = await admissionsApi.graduationOverview()
      return {
        metrics: role === 'Graduation Officer'
          ? [
            dashboardMetric('Graduation candidates', overview.candidates, 'Current candidate records', GraduationCap, 'blue'),
            dashboardMetric('Ready to graduate', overview.readyToGraduate, 'Candidates meeting recorded clearance requirements', ShieldCheck, 'teal'),
            dashboardMetric('Finance blocked', overview.financeBlocked, 'Candidates with finance clearance outstanding', CreditCard, 'amber'),
            dashboardMetric('Upcoming ceremonies', overview.upcomingCeremonies, 'Scheduled future ceremonies', CalendarDaysIcon, 'purple'),
          ]
          : [dashboardMetric('Alumni records', overview.alumni, 'Institution-wide alumni records', UsersRound, 'purple')],
        queue: overview.financeBlocked ? [{ label: 'Candidates with finance clearance outstanding', status: `${overview.financeBlocked}` }] : [],
        queueMessage: 'No graduation clearance follow-ups are currently reported.',
      }
    }

    if (role === 'Human Resources Officer') {
      const [staffResult, leaveResult] = await Promise.allSettled([
        admissionsApi.staff('', 0, 1),
        admissionsApi.pendingStaffLeaveRequests(),
      ])
      const metrics: RoleWorkspaceConfig['metrics'] = []
      const queue: RoleWorkspaceConfig['queue'] = []
      const errors: string[] = []
      if (staffResult.status === 'fulfilled') {
        metrics.push(dashboardMetric('Staff records', staffResult.value.totalElements, 'Institution-wide staff directory', UsersRound, 'blue'))
      } else errors.push('Staff totals could not be loaded.')
      if (leaveResult.status === 'fulfilled') {
        metrics.push(dashboardMetric('Leave requests pending', leaveResult.value.length, 'Awaiting HR review', CalendarDaysIcon, 'amber'))
        if (leaveResult.value.length) queue.push({ label: 'Pending staff leave requests', status: `${leaveResult.value.length}` })
      } else errors.push('Pending leave requests could not be loaded.')
      return {
        metrics, queue,
        queueMessage: errors.length ? 'Some HR records could not be loaded. Refresh to try again.' : 'No leave requests are awaiting HR review.',
        ...(errors.length ? { error: errors.join(' ') } : {}),
      }
    }

    if (role === 'Communications Officer') {
      const campaigns = await admissionsApi.communicationCampaigns()
      const pending = campaigns.filter((campaign) => campaign.status === 'PENDING_APPROVAL')
      return {
        metrics: [
          dashboardMetric('Campaigns', campaigns.length, 'Institutional communication campaigns', ClipboardList, 'blue'),
          dashboardMetric('Awaiting approval', pending.length, 'Campaigns in the approval queue', ShieldCheck, 'amber'),
        ],
        queue: pending.slice(0, 6).map((campaign) => ({ label: campaign.name, status: campaign.status.replace(/_/g, ' ').toLowerCase() })),
        queueMessage: 'No communication campaigns are awaiting approval.',
      }
    }

    if (role === 'Librarian') {
      const summary = await admissionsApi.librarySummary()
      return {
        metrics: [
          dashboardMetric('Catalogue titles', summary.catalogueTitles, 'Live library catalogue', BookOpenIcon, 'blue'),
          dashboardMetric('Available copies', summary.availableCopies, 'Ready for checkout', UsersRound, 'teal'),
          dashboardMetric('Active loans', summary.activeLoans, 'Currently on loan', ClipboardList, 'purple'),
          dashboardMetric('Overdue loans', summary.overdueLoans, 'Require follow-up', summary.overdueLoans ? ShieldCheck : BookOpenIcon, summary.overdueLoans ? 'amber' : 'teal'),
        ],
        queue: summary.overdueLoans ? [{ label: 'Overdue loans', status: `${summary.overdueLoans}` }] : [],
        queueMessage: 'No library loans are overdue.',
      }
    }

    if (role === 'Accommodation Officer') {
      const overview = await admissionsApi.accommodationOverview()
      return {
        metrics: [
          dashboardMetric('Residences', overview.residenceCount, 'Active residence inventory', UsersRound, 'blue'),
          dashboardMetric('Available beds', overview.availableBeds, `${overview.occupiedBeds} of ${overview.totalBeds} beds occupied`, BookOpenIcon, 'teal'),
          dashboardMetric('Applications pending', overview.pendingApplications, 'Awaiting accommodation decisions', ClipboardList, 'amber'),
          dashboardMetric('Maintenance requests', overview.openMaintenanceRequests, 'Open residence maintenance work', ShieldCheck, 'purple'),
        ],
        queue: [
          ...(overview.pendingApplications ? [{ label: 'Accommodation applications', status: `${overview.pendingApplications} pending` }] : []),
          ...(overview.openMaintenanceRequests ? [{ label: 'Maintenance requests', status: `${overview.openMaintenanceRequests} open` }] : []),
        ],
        queueMessage: 'No accommodation or maintenance items need attention.',
      }
    }

    if (role === 'Internship Coordinator') {
      const overview = await admissionsApi.internshipOverview()
      const pendingReviews = overview.pendingPlacementReviews + overview.pendingLogbookReviews + overview.pendingResearchReviews + overview.ethicsReviews
      return {
        metrics: [
          dashboardMetric('Active placements', overview.activePlacements, `${overview.studentsInPlacement} students in placement`, UsersRound, 'blue'),
          dashboardMetric('Placement reviews', overview.pendingPlacementReviews, 'Awaiting placement review', ClipboardList, 'amber'),
          dashboardMetric('Logbook reviews', overview.pendingLogbookReviews, 'Awaiting supervisor review', FileTextIcon, 'teal'),
          dashboardMetric('Research / ethics reviews', overview.pendingResearchReviews + overview.ethicsReviews, 'Research and ethics decisions pending', ShieldCheck, 'purple'),
        ],
        queue: pendingReviews ? [{ label: 'Internship and research reviews', status: `${pendingReviews} pending` }] : [],
        queueMessage: 'No internship or research reviews are pending.',
      }
    }

    if (role === 'Quality Assurance Officer') {
      const overview = await admissionsApi.qualityOverview()
      return {
        metrics: [
          dashboardMetric('Open evaluations', overview.openEvaluations, 'Course evaluations accepting responses', ClipboardList, 'blue'),
          dashboardMetric('Submitted reviews', overview.submittedReviews, 'Awaiting quality review', FileTextIcon, 'teal'),
          dashboardMetric('Open actions', overview.openActions, 'Improvement actions not yet closed', ShieldCheck, 'amber'),
          dashboardMetric('Overdue actions', overview.overdueActions, 'Require follow-up', overview.overdueActions ? CalendarDaysIcon : ShieldCheck, overview.overdueActions ? 'amber' : 'purple'),
        ],
        queue: overview.overdueActions ? [{ label: 'Overdue improvement actions', status: `${overview.overdueActions}` }] : [],
        queueMessage: 'No overdue quality improvement actions are reported.',
      }
    }

    if (role === 'Welfare Officer') {
      const overview = await admissionsApi.welfareOverview()
      return {
        metrics: [
          dashboardMetric('Open cases', overview.openCases, 'Cases requiring welfare follow-up', UsersRound, 'blue'),
          dashboardMetric('Urgent cases', overview.urgentCases, 'Priority support cases', ShieldCheck, 'amber'),
          dashboardMetric('Upcoming appointments', overview.upcomingAppointments, 'Scheduled student support', CalendarDaysIcon, 'teal'),
          dashboardMetric('Open follow-ups', overview.openFollowUps, 'Assigned follow-up tasks', ClipboardList, 'purple'),
        ],
        queue: overview.urgentCases || overview.openFollowUps
          ? [{ label: 'Urgent cases and open follow-ups', status: `${overview.urgentCases} urgent · ${overview.openFollowUps} follow-ups` }]
          : [],
        queueMessage: 'No urgent cases or open follow-ups are reported.',
      }
    }

    if (role === 'Procurement Officer') {
      const overview = await admissionsApi.procurementOverview()
      return {
        metrics: [
          dashboardMetric('Open requisitions', overview.openRequisitions, 'Awaiting processing', ClipboardList, 'amber'),
          dashboardMetric('Open purchase orders', overview.openPurchaseOrders, 'Orders not yet fully received', FileTextIcon, 'blue'),
          dashboardMetric('Low-stock items', overview.lowStockItems, 'Inventory items at or below reorder level', ShieldCheck, 'purple'),
          dashboardMetric('Active suppliers', overview.activeSuppliers, `${overview.pendingSuppliers} pending supplier reviews`, UsersRound, 'teal'),
        ],
        queue: overview.openRequisitions || overview.lowStockItems
          ? [{ label: 'Requisitions and stock follow-up', status: `${overview.openRequisitions} requisitions · ${overview.lowStockItems} low-stock items` }]
          : [],
        queueMessage: 'No open requisitions or low-stock items are reported.',
      }
    }

    if (role === 'Scholarship Officer') {
      const [programs, applications] = await Promise.all([
        admissionsApi.scholarshipPrograms(),
        admissionsApi.scholarshipApplications(),
      ])
      const pending = applications.filter((application) => application.status === 'PENDING' || application.status === 'UNDER_REVIEW')
      return {
        metrics: [
          dashboardMetric('Active programs', programs.filter((program) => program.active).length, 'Currently accepting or managing awards', BookOpenIcon, 'blue'),
          dashboardMetric('Applications', applications.length, 'Recorded scholarship applications', UsersRound, 'teal'),
          dashboardMetric('Awaiting decision', pending.length, 'Pending or under review', ClipboardList, 'amber'),
        ],
        queue: pending.slice(0, 6).map((application) => ({
          label: `${application.studentNumber} · ${application.programName}`,
          status: application.status.replace(/_/g, ' ').toLowerCase(),
        })),
        queueMessage: 'No scholarship applications are awaiting a decision.',
      }
    }

    if (role === 'Examination Officer') {
      const [reportResult, correctionsResult] = await Promise.allSettled([
        admissionsApi.institutionalReport(),
        admissionsApi.resultCorrections(),
      ])
      const metrics: RoleWorkspaceConfig['metrics'] = []
      const queue: RoleWorkspaceConfig['queue'] = []
      const errors: string[] = []
      if (reportResult.status === 'fulfilled') {
        metrics.push(dashboardMetric('Published results', reportResult.value.publishedResults, 'Institution-wide published results', GraduationCap, 'blue'))
      } else errors.push('Published result totals could not be loaded.')
      if (correctionsResult.status === 'fulfilled') {
        const pending = correctionsResult.value.filter((correction) => correction.status === 'PENDING')
        metrics.push(dashboardMetric('Pending result corrections', pending.length, 'Awaiting examination review', FileTextIcon, 'amber'))
        if (pending.length) queue.push({ label: 'Result corrections', status: `${pending.length} pending` })
      } else errors.push('Result corrections could not be loaded.')
      return {
        metrics, queue,
        queueMessage: errors.length ? 'Some examination records could not be loaded. Refresh to try again.' : 'No result corrections are pending.',
        ...(errors.length ? { error: errors.join(' ') } : {}),
      }
    }

    if (role === 'Auditor') {
      const [reportResult, auditResult] = await Promise.allSettled([
        admissionsApi.institutionalReport(),
        admissionsApi.auditEvents('', 0, 1),
      ])
      const metrics: RoleWorkspaceConfig['metrics'] = []
      const errors: string[] = []
      if (reportResult.status === 'fulfilled') {
        metrics.push(dashboardMetric('Student records', reportResult.value.students, 'Institution-wide report total', UsersRound, 'blue'))
        metrics.push(dashboardMetric('Published results', reportResult.value.publishedResults, 'Institution-wide report total', GraduationCap, 'teal'))
      } else errors.push('Institution totals could not be loaded.')
      if (auditResult.status === 'fulfilled') {
        metrics.push(dashboardMetric('Audit events', auditResult.value.totalElements, 'Recorded institution-wide audit events', ShieldCheck, 'purple'))
      } else errors.push('Audit event totals could not be loaded.')
      return {
        metrics, queue: [],
        queueMessage: 'The available reports show institution totals; they do not represent assigned audit findings.',
        ...(errors.length ? { error: errors.join(' ') } : {}),
      }
    }

    if (can('reports.view')) {
      const report = await admissionsApi.institutionalReport()
      return {
        metrics: [
          dashboardMetric('Student records', report.students, 'Institution-wide total', UsersRound, 'blue'),
          dashboardMetric('Registered students', report.registeredStudents, 'Institution-wide total', GraduationCap, 'teal'),
          dashboardMetric('Applications', report.applications, 'Institution-wide total', ClipboardList, 'purple'),
          dashboardMetric('Published results', report.publishedResults, 'Institution-wide total', FileTextIcon, 'amber'),
        ],
        queue: [],
        queueMessage: 'Institution totals are live; role-assigned work queues are not included in the reporting API.',
      }
    }

    return unavailableDashboardData('No trusted live summary API is currently available for this role.')
  } catch (error) {
    return unavailableDashboardData(
      'Live dashboard data could not be loaded. Refresh to try again.',
      error instanceof Error ? error.message : 'Dashboard data could not be loaded.',
    )
  }
}

export function Dashboard() {
  const { role, can } = useAppContext()
  const roleWorkspace = roleWorkspaces[role] ?? (role === 'Super Administrator' ? undefined : buildRoleWorkspace(role, can))
  const [refreshKey, setRefreshKey] = useState(0)
  const [institutionReport, setInstitutionReport] = useState<ApiInstitutionReport | null>(null)
  const [institutionReportError, setInstitutionReportError] = useState('')
  const [institutionReportLoading, setInstitutionReportLoading] = useState(
    role === 'Super Administrator' && can('reports.view'),
  )
  const [reportUpdatedAt, setReportUpdatedAt] = useState<Date | null>(null)
  const [systemHealth, setSystemHealth] = useState<ApiSystemHealth | null>(null)
  const [systemHealthError, setSystemHealthError] = useState('')
  const [systemHealthLoading, setSystemHealthLoading] = useState(role === 'Super Administrator')
  const [recentActivity, setRecentActivity] = useState<ApiAuditEvent[]>([])
  const [recentActivityError, setRecentActivityError] = useState('')
  const [recentActivityLoading, setRecentActivityLoading] = useState(false)
  const [roleDashboardData, setRoleDashboardData] = useState<DashboardLiveData>(() =>
    unavailableDashboardData('Live dashboard data is loading.'),
  )
  const [roleDashboardError, setRoleDashboardError] = useState('')
  const [roleDashboardLoading, setRoleDashboardLoading] = useState(Boolean(roleWorkspace))

  useEffect(() => {
    let active = true
    if (role === 'Super Administrator') {
      setRoleDashboardLoading(false)
      return () => { active = false }
    }
    setRoleDashboardLoading(true)
    setRoleDashboardError('')
    void loadRoleDashboardData(role, can)
      .then((data) => {
        if (!active) return
        setRoleDashboardData(data)
        setRoleDashboardError(data.error ?? '')
      })
      .catch((error: unknown) => {
        if (!active) return
        setRoleDashboardData(unavailableDashboardData('Live dashboard data could not be loaded. Refresh to try again.'))
        setRoleDashboardError(error instanceof Error ? error.message : 'Dashboard data could not be loaded.')
      })
      .finally(() => { if (active) setRoleDashboardLoading(false) })
    return () => { active = false }
  }, [can, refreshKey, role])

  useEffect(() => {
    if (role !== 'Super Administrator' || !can('reports.view')) {
      setInstitutionReport(null)
      setInstitutionReportError('')
      setInstitutionReportLoading(false)
      setReportUpdatedAt(null)
      return
    }
    let active = true
    setInstitutionReportLoading(true)
    setInstitutionReportError('')
    void admissionsApi.institutionalReport()
      .then((report) => {
        if (!active) return
        setInstitutionReport(report)
        setReportUpdatedAt(new Date())
      })
      .catch((error) => { if (active) setInstitutionReportError(error instanceof Error ? error.message : 'Live dashboard statistics could not be loaded.') })
      .finally(() => { if (active) setInstitutionReportLoading(false) })
    return () => { active = false }
  }, [can, refreshKey, role])

  useEffect(() => {
    if (role !== 'Super Administrator') {
      setSystemHealthLoading(false)
      setSystemHealth(null)
      return
    }
    let active = true
    setSystemHealthLoading(true)
    setSystemHealthError('')
    void admissionsApi.systemHealth()
      .then((health) => { if (active) setSystemHealth(health) })
      .catch((error: unknown) => {
        if (active) setSystemHealthError(error instanceof Error ? error.message : 'Application health could not be loaded.')
      })
      .finally(() => { if (active) setSystemHealthLoading(false) })
    return () => { active = false }
  }, [refreshKey, role])

  useEffect(() => {
    if (!can('audit.read') && !can('administration.manage')) {
      setRecentActivity([])
      setRecentActivityError('')
      setRecentActivityLoading(false)
      return
    }
    let active = true
    setRecentActivityLoading(true)
    setRecentActivityError('')
    void admissionsApi.auditEvents('', 0, 5)
      .then((result) => { if (active) setRecentActivity(result.content) })
      .catch((error: unknown) => {
        if (active) setRecentActivityError(error instanceof Error ? error.message : 'Recent audit activity could not be loaded.')
      })
      .finally(() => { if (active) setRecentActivityLoading(false) })
    return () => { active = false }
  }, [can, refreshKey])

  if (roleWorkspace) {
    const liveConfig = { ...roleWorkspace, ...roleDashboardData }
    return <>
      {roleDashboardError && <div className="dashboard-empty-state" role="alert">{roleDashboardError}</div>}
      <RoleDashboard role={role} config={liveConfig} loading={roleDashboardLoading}
        onRefresh={() => setRefreshKey((key) => key + 1)} />
    </>
  }
  const totalStudents = institutionReport?.students ?? 0
  const activeStudents = institutionReport?.activeStudents ?? 0
  const registeredStudents = institutionReport?.registeredStudents ?? 0
  const activeRate = totalStudents > 0 ? Math.min(100, Math.round(activeStudents / totalStudents * 100)) : 0
  const registrationRate = totalStudents > 0 ? Math.min(100, Math.round(registeredStudents / totalStudents * 100)) : 0
  const studentChange = periodChange(institutionReport?.changes?.students)
  const activeStudentChange = periodChange(institutionReport?.changes?.activeStudents)
  const applicationChange = periodChange(institutionReport?.changes?.applications)
  const registrationChange = periodChange(institutionReport?.changes?.registeredStudents)
  const admissionStages = Object.entries(institutionReport?.admissionsByStage ?? {})
    .sort((left, right) => right[1] - left[1])
  const quickLinks = [
    { label: 'Student records', href: '/students', permission: 'students.view' as const, icon: UsersRound },
    { label: 'Application pipeline', href: '/admissions/application-pipeline', permission: 'admissions.view' as const, icon: ClipboardList },
    { label: 'Reports & analytics', href: '/reports', permission: 'reports.view' as const, icon: Download },
    { label: 'Users & access', href: '/users', permission: 'users.manage' as const, icon: ShieldCheck },
  ].filter((item) => can(item.permission))
  return <>
    <div className="dashboard-controls">
      <div><strong>Live institution overview</strong><span>{reportUpdatedAt ? `Snapshot refreshed ${reportUpdatedAt.toLocaleTimeString()}` : 'Institution totals from authorized live reports.'}</span></div>
      <Button type="button" variant="outline" size="sm" disabled={institutionReportLoading}
        onClick={() => setRefreshKey((key) => key + 1)}><RefreshCw size={14} />Refresh data</Button>
    </div>
    {institutionReportError && <div className="dashboard-empty-state" role="alert">{institutionReportError}</div>}
    {institutionReportLoading ? <section className="stats-grid" role="status" aria-label="Loading dashboard statistics" aria-busy="true">
      {Array.from({ length: 4 }, (_, index) => <KpiSkeleton key={index} />)}
    </section> : <section className="stats-grid">
      <KpiCard label="Total students" value={institutionReport ? `${institutionReport.students.toLocaleString()}` : '—'} detail={`${institutionReport?.activeStudents.toLocaleString() ?? '—'} active student records`} tone="blue" icon={UsersRound}
        change={studentChange?.value} changeDirection={studentChange?.direction} changeContext="new student records vs previous 30 days" />
      <KpiCard label="Active students" value={institutionReport ? `${institutionReport.activeStudents.toLocaleString()}` : '—'} detail="Current active records" tone="teal" icon={ShieldCheck}
        change={activeStudentChange?.value} changeDirection={activeStudentChange?.direction} changeContext="net active-status changes vs previous 30 days" />
      <KpiCard label="Applications" value={institutionReport ? `${institutionReport.applications}` : '—'} detail="Current institution-wide records" tone="purple" icon={ClipboardList}
        change={applicationChange?.value} changeDirection={applicationChange?.direction} changeContext="applications vs previous 30 days" />
      <KpiCard label="Registered students" value={institutionReport ? `${institutionReport.registeredStudents.toLocaleString()}` : '—'} detail="With active course registrations" tone="amber" icon={GraduationCap}
        change={registrationChange?.value} changeDirection={registrationChange?.direction} changeContext="course registration actions vs previous 30 days" />
    </section>}
    <section className="dashboard-grid dashboard-grid-main">
      <Card className="chart-card enrolment-card dashboard-snapshot-card">
        <div className="card-header"><div><h2>Student participation</h2><p>Active and registered records compared with total students</p></div><GraduationCap size={18} className="header-icon" /></div>
        {institutionReportLoading ? <div className="dashboard-progress-list" role="status" aria-label="Loading student participation" aria-busy="true">
          <Skeleton className="dashboard-progress-skeleton" /><Skeleton className="dashboard-progress-skeleton" />
        </div> : institutionReport ? <div className="dashboard-progress-list">
          <div className="dashboard-progress-item"><div><span>Active students</span><strong>{activeStudents.toLocaleString()} <small>({activeRate}%)</small></strong></div><div className="dashboard-progress-track" role="progressbar" aria-label="Active students as a share of all student records" aria-valuemin={0} aria-valuemax={100} aria-valuenow={activeRate}><span style={{ width: `${Math.min(activeRate, 100)}%` }} /></div></div>
          <div className="dashboard-progress-item"><div><span>Registered students</span><strong>{registeredStudents.toLocaleString()} <small>({registrationRate}%)</small></strong></div><div className="dashboard-progress-track dashboard-progress-track-teal" role="progressbar" aria-label="Registered students as a share of all student records" aria-valuemin={0} aria-valuemax={100} aria-valuenow={registrationRate}><span style={{ width: `${Math.min(registrationRate, 100)}%` }} /></div></div>
        </div> : <EmptyNotice className="dashboard-empty-notice">Student participation metrics are unavailable until the live report loads.</EmptyNotice>}
      </Card>
      <Card className="chart-card faculty-card dashboard-snapshot-card">
        <div className="card-header"><div><h2>Institution snapshot</h2><p>Additional live totals from authorized report data</p></div><Database size={18} className="header-icon" /></div>
        {institutionReportLoading ? <div className="dashboard-data-metrics" role="status" aria-label="Loading institution snapshot" aria-busy="true">
          {Array.from({ length: 4 }, (_, index) => <Skeleton className="dashboard-data-metric-skeleton" key={index} />)}
        </div> : institutionReport ? <div className="dashboard-data-metrics">
          <div><span>Published results</span><strong>{institutionReport.publishedResults.toLocaleString()}</strong></div>
          <div><span>Staff accounts</span><strong>{institutionReport.staff.toLocaleString()}</strong></div>
          <div><span>Overdue library loans</span><strong>{institutionReport.overdueLoans.toLocaleString()}</strong></div>
          <div><span>Notifications sent</span><strong>{institutionReport.sentNotifications.toLocaleString()}</strong></div>
        </div> : <EmptyNotice className="dashboard-empty-notice">No institution report data is available.</EmptyNotice>}
      </Card>
    </section>
    <section className="dashboard-grid dashboard-grid-operations">
      <Card className="priority-card dashboard-stage-card">
        <div className="card-header"><div><h2>Admissions pipeline</h2><p>Live application counts by current stage</p></div><Link className="ui-button ui-button-ghost ui-button-sm" to="/admissions/application-pipeline">Open pipeline <ChevronRight size={14} /></Link></div>
        {institutionReportLoading ? <div className="dashboard-stage-list" role="status" aria-label="Loading admissions stages" aria-busy="true">
          {Array.from({ length: 5 }, (_, index) => <Skeleton className="dashboard-stage-skeleton" key={index} />)}
        </div> : admissionStages.length ? <div className="dashboard-stage-list">{admissionStages.slice(0, 6).map(([stage, count]) => <div className="dashboard-stage-row" key={stage}>
          <span>{stage.replace(/_/g, ' ').toLowerCase()}</span><strong>{count.toLocaleString()}</strong>
        </div>)}</div> : <EmptyNotice className="dashboard-empty-notice">Admissions stage totals are unavailable.</EmptyNotice>}
      </Card>
      <Card className="platform-card">
        <div className="card-header"><div><h2>Platform oversight</h2><p>Live institution status</p></div><Database size={18} className="header-icon" /></div>
        <div className="platform-health-list">
          <div className="platform-health-row"><span><strong>Notifications queued</strong><small>Durable notification queue</small></span><b>{institutionReportLoading ? <Skeleton className="dashboard-platform-value-skeleton" /> : institutionReport?.queuedNotifications ?? '—'}</b>
            {institutionReportLoading ? <Skeleton className="dashboard-platform-badge-skeleton" /> : <Badge tone={institutionReport ? 'info' : 'neutral'}>{institutionReport ? 'Live' : 'Unavailable'}</Badge>}</div>
          <div className="platform-health-row"><span><strong>Failed notifications</strong><small>Delivery retry queue</small></span><b>{institutionReportLoading ? <Skeleton className="dashboard-platform-value-skeleton" /> : institutionReport?.failedNotifications ?? '—'}</b>
            {institutionReportLoading ? <Skeleton className="dashboard-platform-badge-skeleton" /> : <Badge tone={!institutionReport ? 'neutral' : institutionReport.failedNotifications ? 'danger' : 'success'}>{!institutionReport ? 'Unavailable' : institutionReport.failedNotifications ? 'Attention' : 'Healthy'}</Badge>}</div>
          <div className="platform-health-row"><span><strong>Application health</strong><small>Backend health endpoint</small></span><b>{systemHealthLoading ? <Skeleton className="dashboard-platform-value-skeleton" /> : systemHealth?.status ?? '—'}</b>
            {systemHealthLoading ? <Skeleton className="dashboard-platform-badge-skeleton" /> : <Badge tone={systemHealth?.status === 'UP' ? 'success' : systemHealth?.status === 'DOWN' || systemHealth?.status === 'OUT_OF_SERVICE' || systemHealthError ? 'danger' : 'neutral'}>
              {systemHealth?.status ?? 'Unavailable'}
            </Badge>}</div>
        </div>
        {systemHealthError && <p className="dashboard-empty-state" role="alert">{systemHealthError}</p>}
        {can('administration.manage') && <Link className="platform-link" to="/administration">Open system administration <ChevronRight size={15} /></Link>}
      </Card>
    </section>
    <section className="dashboard-grid dashboard-grid-bottom">
      <Card className="activity-card"><div className="card-header"><div><h2>Recent activity</h2><p>Latest authorized audit events</p></div>{(can('audit.read') || can('administration.manage')) && <Link to="/administration/audit-log" className="ui-button ui-button-ghost ui-button-sm">View audit log <ExternalLink size={14} /></Link>}</div>
        {recentActivityLoading ? <div className="dashboard-activity-list" role="status" aria-label="Loading recent activity" aria-busy="true">{Array.from({ length: 4 }, (_, index) => <Skeleton className="dashboard-activity-skeleton" key={index} />)}</div>
          : recentActivityError ? <div className="dashboard-empty-state" role="alert">{recentActivityError}</div>
            : recentActivity.length ? <div className="dashboard-activity-list">{recentActivity.map((event) => <div className="dashboard-activity-row" key={event.id}>
              <span className="dashboard-activity-dot" /><span><strong>{event.actorName} · {event.action.replace(/_/g, ' ')}</strong><small>{event.resource} · {new Date(event.occurredAt).toLocaleString()}</small></span>
            </div>)}</div>
              : <EmptyNotice className="dashboard-empty-notice">{can('audit.read') || can('administration.manage') ? 'No recent audit events were found.' : 'Recent audit activity is available only to roles with audit access.'}</EmptyNotice>}
      </Card>
      <Card className="quick-card"><div className="card-header"><div><h2>Quick links</h2><p>Workspaces available to your role</p></div><Zap size={18} className="quick-bolt" /></div>
        {quickLinks.length ? <div className="quick-actions">{quickLinks.map((item) => <QuickAction key={item.href} label={item.label} href={item.href} icon={item.icon} />)}</div>
          : <EmptyNotice className="dashboard-empty-notice">No quick links are available for this role.</EmptyNotice>}
      </Card>
    </section>
  </>
}

function buildRoleWorkspace(role: RoleName, can: (permission: Permission) => boolean): RoleWorkspaceConfig {
  const permittedModules = [...navigationItems, ...adminNavigationItems]
    .filter((item) => item.href !== '/' && can(item.permission))

  return {
    title: `${role} workspace`,
    description: 'Live role-relevant metrics are loaded from authorized institutional APIs.',
    metrics: [],
    queue: [],
    actions: permittedModules.slice(0, 6).map((item) => ({ label: `Open ${item.label}`, href: item.href, permission: item.permission, icon: item.icon })),
  }
}

function RoleDashboard({ role, config, loading, onRefresh }: { role: RoleName; config: RoleWorkspaceConfig; loading: boolean; onRefresh: () => void }) {
  const { can } = useAppContext()
  const actions = config.actions.filter((action) => can(action.permission))
  return <>
    <div className="role-banner"><div className="role-banner-icon"><ShieldCheck size={18} /></div><div><strong>{config.title}</strong><span><b>{role}</b> workspace · actor-owned metrics appear only when the server can verify their scope</span></div>
      <Button type="button" variant="outline" size="sm" disabled={loading} onClick={onRefresh}><RefreshCw size={13} />Refresh</Button>
    </div>
    {loading ? <section className="stats-grid" role="status" aria-label="Loading dashboard statistics" aria-busy="true">
      {Array.from({ length: 4 }, (_, index) => <KpiSkeleton key={index} />)}
    </section> : config.metrics.length
      ? <section className="stats-grid">{config.metrics.map((metric) => <KpiCard key={metric.label} {...metric} />)}</section>
      : null}
    <section className="dashboard-grid dashboard-grid-bottom role-dashboard-grid">
      <Card className="activity-card"><div className="card-header"><div><h2>{role === 'Parent / Sponsor' ? 'My linked students' : 'Role work queue'}</h2><p>{role === 'Parent / Sponsor' ? 'Students who have consented to share with your account' : 'Live items from authorized role data sources'}</p></div><ShieldCheck size={18} className="header-icon" /></div>{config.queue.length ? <div className="role-dashboard-queue">{config.queue.map((item) => <div className="role-dashboard-queue-row" key={item.label}><span>{item.label}</span><strong>{item.status}</strong></div>)}</div> : <EmptyNotice className="dashboard-empty-notice">{config.queueMessage ?? 'No role-scoped queue data is available yet.'}</EmptyNotice>}</Card>
      <Card className="quick-card"><div className="card-header"><div><h2>Role actions</h2><p>Available in this workspace</p></div><Zap size={18} className="quick-bolt" /></div>{actions.length ? <div className="quick-actions">{actions.map((action) => { const ActionIcon = action.icon; return <Link className="quick-action" key={action.href} to={action.href}><span className="quick-icon"><ActionIcon size={16} /></span><span>{action.label}</span><ChevronRight size={15} className="ms-auto" /></Link> })}</div> : <EmptyNotice className="dashboard-empty-notice">{config.actionsMessage ?? 'No role actions are available yet.'}</EmptyNotice>}</Card>
    </section>
  </>
}

function QuickAction({ label, href, icon: Icon }: { label: string; href: string; icon: LucideIcon }) {
  return <Link className="quick-action" to={href}><span className="quick-icon"><Icon size={16} /></span><span>{label}</span><ChevronRight size={15} className="ms-auto" /></Link>
}

function periodChange(change: { currentPeriod: number; previousPeriod: number } | undefined) {
  if (!change) return undefined
  const difference = change.currentPeriod - change.previousPeriod
  if (difference === 0) return { value: '0%', direction: 'neutral' as const }
  const direction = difference > 0 ? 'up' as const : 'down' as const
  if (change.previousPeriod > 0) {
    const percent = Math.round(Math.abs(difference) / change.previousPeriod * 100)
    if (percent > 0) return { value: `${difference > 0 ? '+' : '-'}${percent}%`, direction }
  }
  return { value: `${difference > 0 ? '+' : ''}${difference}`, direction }
}