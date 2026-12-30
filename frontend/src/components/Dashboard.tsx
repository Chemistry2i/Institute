import { startTransition, useEffect, useState } from 'react'
import { Badge, Button, Card, EmptyNotice, KpiCard, KpiSkeleton, Skeleton } from './ui'
import { useAppContext } from '../app-context'
import { adminNavigationItems, navigationItems, type Permission, type RoleName } from '../data'
import { Bell, BookOpen as BookOpenIcon, Building2, CalendarDays as CalendarDaysIcon, ChevronRight, ClipboardList, CreditCard, Database, Download, ExternalLink, FileText as FileTextIcon, GraduationCap, RefreshCw, ShieldCheck, UsersRound, Zap, type LucideIcon } from 'lucide-react'
import { Link } from 'react-router-dom'
import { admissionsApi, type ApiAuditEvent, type ApiDashboardBreakdown, type ApiInstitutionReport, type ApiReportDashboardOptions, type ApiSystemHealth } from '../admissions-api'

type RoleWorkspaceConfig = {
  title: string
  description: string
  error?: string
  dataSources?: string[]
  metrics: Array<{ label: string; value: string; detail: string; icon: LucideIcon; tone: 'blue' | 'teal' | 'purple' | 'amber' }>
  queue: Array<{ label: string; status: string }>
  queueMessage?: string
  actions: Array<{ label: string; href: string; permission: Permission; icon: LucideIcon }>
  actionsMessage?: string
  updatedAt?: Date
}

const roleWorkspaces: Partial<Record<RoleName, RoleWorkspaceConfig>> = {
  Student: {
    title: 'My student workspace', description: 'Personal registrations, attendance, results, finance, documents, and notices.',
    dataSources: ['My registrations', 'Attendance summary', 'Transcript', 'Finance statement', 'Document requests', 'Notifications'],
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
    dataSources: ['Consented student links', 'Academic summaries', 'Finance summaries'],
    metrics: [],
    queue: [],
    actions: [{ label: 'View linked students', href: '/sponsor/students', permission: 'student:sponsor:self:read', icon: UsersRound }],
  },
  Lecturer: {
    title: 'Teaching workspace', description: 'Prioritize teaching delivery, assessment, and assigned student work.',
    dataSources: ['Assigned offerings', 'Assigned sessions', 'Assessment, mark, and result summaries'],
    metrics: [],
    queue: [],
    actions: [
      { label: 'Review assessments', href: '/examinations/marks-entry', permission: 'examinations.view', icon: ClipboardList },
      { label: 'View academic structure', href: '/academics/courses', permission: 'academics.view', icon: BookOpenIcon },
    ],
  },
  'Class Tutor': {
    title: 'Tutor workspace', description: 'Follow assigned cohorts, attendance concerns, and student support tasks.',
    dataSources: ['Tutor assignments', 'Assigned attendance history', 'Assigned follow-ups'],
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
    dataSources: ['Admissions stages', 'Document verification', 'Offer response', 'Pre-enrollment clearance'],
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
    dataSources: ['Current-period registrations', 'Admissions matriculation queue'],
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
    dataSources: ['Invoices', 'General ledger', 'Reconciliation batches', 'Pending approvals'],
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
    dataSources: ['Assessment components', 'Marks', 'Result workflow', 'Corrections'],
    metrics: [],
    queue: [],
    actions: [
      { label: 'Review marks entry', href: '/examinations/marks-entry', permission: 'examinations.view', icon: FileTextIcon },
      { label: 'Open moderation queue', href: '/examinations/moderation', permission: 'examinations.view', icon: ShieldCheck },
      { label: 'Manage result releases', href: '/examinations/publication', permission: 'examinations.view', icon: GraduationCap },
    ],
  },
}

type DashboardLiveData = Pick<RoleWorkspaceConfig, 'metrics' | 'queue' | 'queueMessage' | 'updatedAt'> & { error?: string }

function dashboardMetric(label: string, value: string | number, detail: string, icon: LucideIcon, tone: RoleWorkspaceConfig['metrics'][number]['tone']): RoleWorkspaceConfig['metrics'][number] {
  return { label, value: `${value}`, detail, icon, tone }
}

function statusCount<T extends { status: string; count: number }>(items: T[], status: string) {
  return items.find((item) => item.status === status)?.count ?? 0
}

function unavailableDashboardData(message: string, error?: string): DashboardLiveData {
  return { metrics: [], queue: [], queueMessage: message, error }
}

async function loadRoleDashboardData(role: RoleName, can: (permission: Permission) => boolean): Promise<DashboardLiveData> {
  try {
    if (role === 'Student') {
      const [historyResult, transcriptResult, financeResult, documentsResult, requestsResult, unreadResult, attendanceResult] = await Promise.allSettled([
        admissionsApi.myRegistrationHistory(),
        admissionsApi.myTranscript(),
        admissionsApi.myFinanceStatement('UGX'),
        admissionsApi.myStudentDocuments(0, 6),
        admissionsApi.myOfficialDocumentRequests(0, 6),
        admissionsApi.myUnreadNotificationCount(),
        admissionsApi.studentAttendanceSummary(),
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
        metrics.push(dashboardMetric('UGX account balance', amount, balance > 0 ? 'Outstanding on your account' : balance < 0 ? 'Credit on your account' : 'No outstanding balance', CreditCard, 'amber'))
        if (balance > 0) queue.push({ label: 'Outstanding account balance', status: amount })
      } else errors.push('Your finance statement could not be loaded.')
      if (documentsResult.status === 'fulfilled') {
        metrics.push(dashboardMetric('Uploaded documents', documentsResult.value.totalElements, 'Documents on your student record', FileTextIcon, 'teal'))
        documentsResult.value.content
          .filter((document) => document.status === 'RECEIVED')
          .slice(0, 3)
          .forEach((document) => queue.push({ label: `${document.name} · verification`, status: 'Received' }))
      } else errors.push('Your uploaded documents could not be loaded.')
      if (requestsResult.status === 'fulfilled') {
        const pendingRequests = requestsResult.value.content.filter((request) => request.status === 'PENDING')
        metrics.push(dashboardMetric('Official document requests', requestsResult.value.totalElements, 'Requests on your student account', FileTextIcon, 'purple'))
        pendingRequests.slice(0, 3).forEach((request) => queue.push({ label: request.documentTitle, status: 'Pending' }))
      } else errors.push('Your official document requests could not be loaded.')
      if (unreadResult.status === 'fulfilled') {
        metrics.push(dashboardMetric('Unread notifications', unreadResult.value, 'Notifications addressed to your account', Bell, 'blue'))
        if (unreadResult.value > 0) queue.push({ label: 'Unread notifications', status: `${unreadResult.value}` })
      } else errors.push('Your notification count could not be loaded.')
      if (attendanceResult.status === 'fulfilled') {
        const { present, absent, excused, late } = attendanceResult.value
        const attendanceTotal = present + absent + late
        const rate = attendanceTotal ? `${Math.round((present / attendanceTotal) * 100)}%` : 'No records'
        metrics.push(dashboardMetric('Attendance rate', rate, `${present} present · ${absent} absent · ${late} late · ${excused} excused`, CalendarDaysIcon, 'amber'))
        if (absent + late > 0) queue.push({ label: 'Attendance absences and late arrivals', status: `${absent} absent · ${late} late` })
      } else errors.push('Your attendance summary could not be loaded.')
      return {
        metrics, queue,
        queueMessage: errors.length ? 'Some personal records could not be loaded. Refresh to try again.' : 'No pending personal actions were found.',
        ...(errors.length ? { error: errors.join(' ') } : {}),
      }
    }

    if (role === 'Parent / Sponsor') {
      const students = await admissionsApi.mySponsoredStudents()
      const summaryResults = await Promise.all(students.map(async (student) => {
        const [academic, finance] = await Promise.allSettled([
          admissionsApi.sponsoredStudentAcademicSummary(student.studentId),
          admissionsApi.sponsoredStudentFinanceSummary(student.studentId),
        ])
        return { student, academic, finance }
      }))
      const academicSummaries = summaryResults.filter((item) => item.academic.status === 'fulfilled')
      const financeSummaries = summaryResults.filter((item) => item.finance.status === 'fulfilled')
      const hasSummaryErrors = summaryResults.some((item) => item.academic.status === 'rejected' || item.finance.status === 'rejected')
      return {
        metrics: [
          dashboardMetric('Linked students', students.length, 'Active consented relationships', UsersRound, 'blue'),
          dashboardMetric('Published results shared', academicSummaries.reduce((total, item) => item.academic.status === 'fulfilled' ? total + item.academic.value.transcript.publishedResults.length : total, 0), 'Across linked students with available summaries', GraduationCap, 'purple'),
          dashboardMetric('Accounts with outstanding balances', financeSummaries.filter((item) => item.finance.status === 'fulfilled' && item.finance.value.statement.balance > 0).length, 'Among linked students with available statements', CreditCard, 'amber'),
        ],
        queue: summaryResults.map(({ student, academic, finance }) => {
          const academicStatus = academic.status === 'fulfilled'
            ? `${academic.value.transcript.publishedResults.length} published results`
            : 'Academic summary unavailable'
          const financeStatus = finance.status === 'fulfilled'
            ? new Intl.NumberFormat('en-UG', { style: 'currency', currency: finance.value.statement.currency, maximumFractionDigits: 0 }).format(finance.value.statement.balance)
            : 'Finance summary unavailable'
          return {
            label: `${student.studentNumber} · ${student.firstName} ${student.lastName}`.trim(),
            status: `${academicStatus} · ${financeStatus}`,
          }
        }),
        queueMessage: students.length ? '' : 'No students have an active consented relationship with your account.',
        ...(hasSummaryErrors ? { error: 'Some consented student summaries could not be loaded.' } : {}),
      }
    }

    if (role === 'Lecturer') {
      const now = new Date()
      const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
      const [sessionsResult, summaryResult] = await Promise.allSettled([
        admissionsApi.lecturerSessions(today),
        admissionsApi.lecturerDashboardSummary(),
      ])
      const metrics: RoleWorkspaceConfig['metrics'] = []
      const queue: RoleWorkspaceConfig['queue'] = []
      const errors: string[] = []
      if (sessionsResult.status === 'fulfilled') {
        const sessions = sessionsResult.value.filter((session) => session.status !== 'CANCELLED')
        metrics.push(dashboardMetric('Teaching sessions today', sessions.length, 'Assigned sessions scheduled or completed today', CalendarDaysIcon, 'teal'))
        sessions.slice(0, 3).forEach((session) => queue.push({
          label: `${session.sessionType.toLowerCase()} session · ${session.startsAt}`,
          status: session.status === 'COMPLETED' ? 'Completed' : 'Today',
        }))
      } else errors.push('Your teaching sessions could not be loaded.')
      if (summaryResult.status === 'fulfilled') {
        const summary = summaryResult.value
        const draftComponents = statusCount(summary.components, 'DRAFT')
        const submittedComponents = statusCount(summary.components, 'SUBMITTED')
        const approvedComponents = statusCount(summary.components, 'APPROVED')
        const publishedComponents = statusCount(summary.components, 'PUBLISHED')
        const archivedComponents = statusCount(summary.components, 'ARCHIVED')
        const submittedMarks = statusCount(summary.marks, 'SUBMITTED')
        const draftResults = statusCount(summary.results, 'DRAFT')
        const moderatedResults = statusCount(summary.results, 'MODERATED')
        const approvedResults = statusCount(summary.results, 'APPROVED')
        const publishedResults = statusCount(summary.results, 'PUBLISHED')
        metrics.push(dashboardMetric('Assigned offerings', summary.assignedOfferings, 'Active course offerings assigned to your account', BookOpenIcon, 'blue'))
        metrics.push(dashboardMetric(
          'Assessment components',
          summary.components.reduce((total, item) => total + item.count, 0),
          `${draftComponents} draft · ${submittedComponents} submitted · ${approvedComponents} approved · ${publishedComponents} published · ${archivedComponents} archived`,
          ClipboardList,
          'amber',
        ))
        metrics.push(dashboardMetric('Submitted marks', submittedMarks, 'Marks awaiting examination workflow', ShieldCheck, 'purple'))
        metrics.push(dashboardMetric(
          'Result workflow',
          summary.results.reduce((total, item) => total + item.count, 0),
          `${draftResults} draft · ${moderatedResults} moderated · ${approvedResults} approved · ${publishedResults} published`,
          GraduationCap,
          'teal',
        ))
        if (draftComponents) queue.push({ label: 'Draft assessment components', status: `${draftComponents}` })
        if (submittedComponents) queue.push({ label: 'Submitted assessment components', status: `${submittedComponents}` })
        if (submittedMarks) queue.push({ label: 'Submitted marks', status: `${submittedMarks}` })
        if (moderatedResults) queue.push({ label: 'Moderated results', status: `${moderatedResults}` })
      } else {
        errors.push('Assessment, mark, and result summaries could not be loaded.')
      }
      return {
        metrics,
        queue,
        queueMessage: errors.length ? 'Some teaching records could not be loaded. Refresh to try again.' : 'No sessions or assigned assessment work needs attention.',
        ...(errors.length ? { error: errors.join(' ') } : {}),
      }
    }

    if (role === 'Class Tutor') {
      const [assignmentsResult, followUpsResult, attendanceResult] = await Promise.allSettled([
        admissionsApi.tutorAssignments(),
        admissionsApi.tutorFollowUps(),
        admissionsApi.tutorAttendance(),
      ])
      const metrics: RoleWorkspaceConfig['metrics'] = []
      const queue: RoleWorkspaceConfig['queue'] = []
      const errors: string[] = []
      if (assignmentsResult.status === 'fulfilled') {
        const assignments = assignmentsResult.value.filter((assignment) => assignment.active)
        metrics.push(dashboardMetric('Assigned students', new Set(assignments.map((assignment) => assignment.studentId)).size, 'Active tutor assignments', UsersRound, 'blue'))
        metrics.push(dashboardMetric('Tutor groups', new Set(assignments.map((assignment) => assignment.groupCode)).size, 'Groups with active student assignments', BookOpenIcon, 'teal'))
      } else errors.push('Your tutor assignments could not be loaded.')
      if (followUpsResult.status === 'fulfilled') {
        const openFollowUps = followUpsResult.value.filter((followUp) => followUp.status === 'OPEN')
        metrics.push(dashboardMetric('Open follow-ups', openFollowUps.length, 'Assigned student support tasks', ClipboardList, 'amber'))
        openFollowUps.slice(0, 5).forEach((followUp) => queue.push({
          label: `${followUp.studentName} · ${followUp.subject}`,
          status: followUp.dueDate ? `Due ${followUp.dueDate}` : 'Open',
        }))
      } else errors.push('Your student follow-ups could not be loaded.')
      if (attendanceResult.status === 'fulfilled') {
        const concerns = attendanceResult.value.filter((record) => record.status === 'ABSENT' || record.status === 'LATE')
        metrics.push(dashboardMetric('Attendance concerns', concerns.length, 'Absences and late records for assigned students', CalendarDaysIcon, 'purple'))
        concerns.slice(0, 3).forEach((record) => queue.push({
          label: `${record.studentName} · ${record.sessionDate}`,
          status: record.status === 'ABSENT' ? 'Absent' : 'Late',
        }))
      } else errors.push('Attendance records for your assigned students could not be loaded.')
      return {
        metrics,
        queue,
        queueMessage: errors.length ? 'Some tutor records could not be loaded. Refresh to try again.' : 'No open follow-ups or attendance concerns are recorded.',
        ...(errors.length ? { error: errors.join(' ') } : {}),
      }
    }

    if (role === 'Admissions Officer') {
      const summary = await admissionsApi.summary()
      const stageCount = (stage: string) => summary.stages.find((item) => item.stage === stage)?.count ?? 0
      const awaitingReview = ['SUBMITTED', 'SCREENING', 'FACULTY_REVIEW', 'DOCUMENTS_PENDING']
        .reduce((total, stage) => total + stageCount(stage), 0)
      return {
        metrics: [
          dashboardMetric('Applications', summary.totalApplications, 'All recorded admissions periods', ClipboardList, 'blue'),
          dashboardMetric('Awaiting review', awaitingReview, 'Applications in screening, faculty, or document review', UsersRound, 'teal'),
          dashboardMetric('Documents to verify', summary.documentsAwaitingVerification, `${summary.requiredDocumentsMissing} required documents still missing`, FileTextIcon, 'amber'),
          dashboardMetric('Offers awaiting response', summary.offersAwaitingResponse, 'Offers issued to applicants', GraduationCap, 'purple'),
          dashboardMetric('Clearances outstanding', summary.clearancesOutstanding, 'Accepted applicants with incomplete pre-enrollment clearance', ShieldCheck, 'amber'),
          dashboardMetric('Accepted applications', summary.applicationsAwaitingMatriculation, 'Admission records not yet enrolled', GraduationCap, 'teal'),
        ],
        queue: [
          ...(awaitingReview ? [{ label: 'Applications awaiting review', status: `${awaitingReview}` }] : []),
          ...(summary.documentsAwaitingVerification ? [{ label: 'Documents awaiting verification', status: `${summary.documentsAwaitingVerification}` }] : []),
          ...(summary.offersAwaitingResponse ? [{ label: 'Offers awaiting response', status: `${summary.offersAwaitingResponse}` }] : []),
          ...(summary.clearancesOutstanding ? [{ label: 'Pre-enrollment clearances', status: `${summary.clearancesOutstanding}` }] : []),
          ...(summary.applicationsAwaitingMatriculation ? [{ label: 'Accepted applications', status: `${summary.applicationsAwaitingMatriculation}` }] : []),
        ],
        queueMessage: 'No admissions applications or clearances need attention.',
      }
    }

    if (role === 'Academic Registrar') {
      const [registrationResult, admissionsResult] = await Promise.allSettled([
        admissionsApi.registrationDashboardSummary(),
        admissionsApi.summary(),
      ])
      const metrics: RoleWorkspaceConfig['metrics'] = []
      const queue: RoleWorkspaceConfig['queue'] = []
      const errors: string[] = []
      if (registrationResult.status === 'fulfilled') {
        const summary = registrationResult.value
        metrics.push(dashboardMetric('Registered courses', summary.registeredCourses, `${summary.activePeriods} active academic periods`, BookOpenIcon, 'blue'))
        metrics.push(dashboardMetric('Pending course adds', summary.pendingAdds, 'Awaiting registration review', ClipboardList, 'amber'))
        metrics.push(dashboardMetric('Pending course drops', summary.pendingDrops, 'Awaiting registration review', ShieldCheck, 'purple'))
        if (summary.pendingAdds) queue.push({ label: 'Course add requests', status: `${summary.pendingAdds} pending` })
        if (summary.pendingDrops) queue.push({ label: 'Course drop requests', status: `${summary.pendingDrops} pending` })
      } else errors.push('Registration queues could not be loaded.')
      if (admissionsResult.status === 'fulfilled') {
        const count = admissionsResult.value.applicationsAwaitingMatriculation
        metrics.push(dashboardMetric('Accepted applications', count, 'Admission records awaiting matriculation', GraduationCap, 'teal'))
        if (count) queue.push({ label: 'Applications awaiting matriculation', status: `${count}` })
      } else errors.push('The matriculation queue could not be loaded.')
      return {
        metrics, queue,
        queueMessage: errors.length ? 'Some registrar records could not be loaded. Refresh to try again.' : 'No registration approvals or matriculation items are pending.',
        ...(errors.length ? { error: errors.join(' ') } : {}),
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
      const summary = await admissionsApi.financeDashboardSummary()
      const formatBalance = (currency: string, balance: number) =>
        new Intl.NumberFormat('en-UG', { style: 'currency', currency, maximumFractionDigits: 0 }).format(balance)
      const balanceDetails = summary.ledgerBalances.map((item) => formatBalance(item.currency, item.balance))
      const pendingReconciliation = summary.unappliedItems + summary.unmatchedItems
      const pendingApprovals = summary.pendingAdjustments + summary.pendingRefunds
      const metrics = [
        dashboardMetric('Invoices', summary.invoiceCount, 'Institution invoices across currencies', CreditCard, 'blue'),
        dashboardMetric('Invoices with balances', summary.invoicesWithOutstandingBalance, 'Posted invoices with an outstanding amount', ClipboardList, 'amber'),
        dashboardMetric(
          'Ledger balances',
          balanceDetails.length === 1 ? balanceDetails[0] : `${balanceDetails.length} currencies`,
          balanceDetails.length ? balanceDetails.join(' · ') : 'No ledger entries',
          CreditCard,
          'teal',
        ),
        dashboardMetric('Reconciliation batches', summary.reconciliationBatches, `${summary.matchedItems} matched items · ${pendingReconciliation} unapplied or unmatched`, Database, 'purple'),
        dashboardMetric('Pending approvals', pendingApprovals, `${summary.pendingAdjustments} adjustments · ${summary.pendingRefunds} refunds`, ShieldCheck, 'amber'),
      ]
      const queue = [
        ...(summary.unmatchedItems ? [{ label: 'Unmatched reconciliation items', status: `${summary.unmatchedItems}` }] : []),
        ...(summary.unappliedItems ? [{ label: 'Unapplied reconciliation items', status: `${summary.unappliedItems}` }] : []),
        ...(summary.pendingAdjustments ? [{ label: 'Financial adjustments', status: `${summary.pendingAdjustments} pending` }] : []),
        ...(summary.pendingRefunds ? [{ label: 'Refund requests', status: `${summary.pendingRefunds} pending` }] : []),
      ]
      return { metrics, queue, queueMessage: 'No reconciliation items or finance approvals are pending.' }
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
      const summaryResult = await Promise.allSettled([admissionsApi.examinationDashboardSummary()])
      const metrics: RoleWorkspaceConfig['metrics'] = []
      const queue: RoleWorkspaceConfig['queue'] = []
      const errors: string[] = []
      const result = summaryResult[0]
      if (result.status === 'fulfilled') {
        const summary = result.value
        const draftComponents = statusCount(summary.components, 'DRAFT')
        const submittedComponents = statusCount(summary.components, 'SUBMITTED')
        const approvedComponents = statusCount(summary.components, 'APPROVED')
        const publishedComponents = statusCount(summary.components, 'PUBLISHED')
        const archivedComponents = statusCount(summary.components, 'ARCHIVED')
        const draftMarks = statusCount(summary.marks, 'DRAFT')
        const submittedMarks = statusCount(summary.marks, 'SUBMITTED')
        const approvedMarks = statusCount(summary.marks, 'APPROVED')
        const rejectedMarks = statusCount(summary.marks, 'REJECTED')
        const draftResults = statusCount(summary.results, 'DRAFT')
        const moderatedResults = statusCount(summary.results, 'MODERATED')
        const approvedResults = statusCount(summary.results, 'APPROVED')
        const publishedResults = statusCount(summary.results, 'PUBLISHED')
        const pendingCorrections = statusCount(summary.corrections, 'PENDING')
        metrics.push(dashboardMetric('Assessment components', summary.components.reduce((total, item) => total + item.count, 0), `${draftComponents} draft · ${submittedComponents} submitted · ${approvedComponents} approved · ${publishedComponents} published · ${archivedComponents} archived`, ClipboardList, 'blue'))
        metrics.push(dashboardMetric('Submitted marks', submittedMarks, `${draftMarks} draft · ${approvedMarks} approved · ${rejectedMarks} rejected`, FileTextIcon, 'amber'))
        metrics.push(dashboardMetric('Results in workflow', draftResults + moderatedResults + approvedResults, `${draftResults} draft · ${moderatedResults} moderated · ${approvedResults} approved`, ShieldCheck, 'purple'))
        metrics.push(dashboardMetric('Published results', publishedResults, 'Results released to student transcripts', GraduationCap, 'teal'))
        metrics.push(dashboardMetric('Pending corrections', pendingCorrections, 'Awaiting examination review', FileTextIcon, 'amber'))
        if (draftComponents) queue.push({ label: 'Draft assessment components', status: `${draftComponents}` })
        if (submittedComponents) queue.push({ label: 'Submitted assessment components', status: `${submittedComponents}` })
        if (submittedMarks) queue.push({ label: 'Marks awaiting review', status: `${submittedMarks}` })
        if (moderatedResults) queue.push({ label: 'Results awaiting approval', status: `${moderatedResults}` })
        if (approvedResults) queue.push({ label: 'Results awaiting publication', status: `${approvedResults}` })
        if (pendingCorrections) queue.push({ label: 'Result corrections', status: `${pendingCorrections} pending` })
      } else errors.push('Examination workflow summaries could not be loaded.')
      return {
        metrics, queue,
        queueMessage: errors.length ? 'Some examination records could not be loaded. Refresh to try again.' : 'No assessment, mark, result, or correction work is pending.',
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
  if (!role) return <Card className="settings-card"><p className="application-details-empty">Please select a role to view the dashboard.</p></Card>
  return <DashboardForRole role={role} can={can} />
}

function DashboardForRole({ role, can }: { role: RoleName; can: (permission: Permission) => boolean }) {
  const roleWorkspace = roleWorkspaces[role] ?? (role === 'Super Administrator' ? undefined : buildRoleWorkspace(role, can))
  const [refreshKey, setRefreshKey] = useState(0)
  const [institutionReport, setInstitutionReport] = useState<ApiInstitutionReport | null>(null)
  const [institutionReportError, setInstitutionReportError] = useState('')
  const [institutionReportLoading, setInstitutionReportLoading] = useState(
    role === 'Super Administrator' && can('reports.view'),
  )
  const [reportOptions, setReportOptions] = useState<ApiReportDashboardOptions | null>(null)
  const [reportOptionsError, setReportOptionsError] = useState('')
  const [reportOptionsLoading, setReportOptionsLoading] = useState(
    role === 'Super Administrator' && can('reports.view'),
  )
  const [reportScope, setReportScope] = useState<'institution' | 'academic-period'>('institution')
  const [selectedAcademicPeriodId, setSelectedAcademicPeriodId] = useState('')
  const [selectedCurrency, setSelectedCurrency] = useState('')
  const [reportRefreshFailed, setReportRefreshFailed] = useState(false)
  const [dashboardAnnouncement, setDashboardAnnouncement] = useState('')
  const [reportUpdatedAt, setReportUpdatedAt] = useState<Date | null>(null)
  const [dashboardClock, setDashboardClock] = useState(Date.now())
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
    const timer = window.setInterval(() => startTransition(() => setDashboardClock(Date.now())), 60_000)
    return () => window.clearInterval(timer)
  }, [])

  useEffect(() => {
    let active = true
    if (role === 'Super Administrator') {
      startTransition(() => setRoleDashboardLoading(false))
      return () => { active = false }
    }
    startTransition(() => {
      setRoleDashboardLoading(true)
      setRoleDashboardError('')
    })
    void loadRoleDashboardData(role, can)
      .then((data) => {
        if (!active) return
        const updatedData = { ...data, updatedAt: new Date() }
        startTransition(() => {
          setRoleDashboardData(updatedData)
          setRoleDashboardError(data.error ?? '')
        })
      })
      .catch((error: unknown) => {
        if (!active) return
        startTransition(() => {
          setRoleDashboardData(unavailableDashboardData('Live dashboard data could not be loaded. Refresh to try again.'))
          setRoleDashboardError(error instanceof Error ? error.message : 'Dashboard data could not be loaded.')
        })
      })
      .finally(() => { if (active) startTransition(() => setRoleDashboardLoading(false)) })
    return () => { active = false }
  }, [can, refreshKey, role])

  useEffect(() => {
    if (role !== 'Super Administrator' || !can('reports.view')) {
      startTransition(() => {
        setReportOptions(null)
        setReportOptionsError('')
        setReportOptionsLoading(false)
      })
      return
    }
    let active = true
    startTransition(() => {
      setReportOptionsLoading(true)
      setReportOptionsError('')
    })
    void admissionsApi.reportDashboardOptions()
      .then((options) => {
        if (!active) return
        startTransition(() => {
          setReportOptions(options)
          setSelectedCurrency((current) => current || options.defaultCurrency)
          setSelectedAcademicPeriodId((current) => current ||
            options.academicPeriods.find((period) => period.active)?.id ||
            options.academicPeriods[0]?.id || '')
        })
      })
      .catch((error: unknown) => {
        if (active) startTransition(() => setReportOptionsError(error instanceof Error ? error.message : 'Dashboard filter options could not be loaded.'))
      })
      .finally(() => { if (active) startTransition(() => setReportOptionsLoading(false)) })
    return () => { active = false }
  }, [can, role])

  useEffect(() => {
    if (role !== 'Super Administrator' || !can('reports.view')) {
      startTransition(() => {
        setInstitutionReport(null)
        setInstitutionReportError('')
        setInstitutionReportLoading(false)
        setReportUpdatedAt(null)
        setReportRefreshFailed(false)
      })
      return
    }
    if (reportOptionsLoading) return
    let active = true
    startTransition(() => {
      setInstitutionReportLoading(true)
      setInstitutionReportError('')
      setDashboardAnnouncement('Refreshing dashboard report data.')
    })
    const academicPeriodId = reportScope === 'academic-period' ? selectedAcademicPeriodId || null : null
    const currency = selectedCurrency || reportOptions?.defaultCurrency || ''
    void admissionsApi.dashboardReport(academicPeriodId, currency)
      .then((report) => {
        if (!active) return
        const updatedAt = new Date()
        startTransition(() => {
          setInstitutionReport(report)
          setReportUpdatedAt(updatedAt)
          setReportRefreshFailed(false)
          setDashboardAnnouncement(`Dashboard report data updated at ${updatedAt.toLocaleTimeString()}.`)
        })
      })
      .catch((error: unknown) => {
        if (!active) return
        const message = error instanceof Error ? error.message : 'Live dashboard statistics could not be loaded.'
        startTransition(() => {
          setInstitutionReportError(message)
          setReportRefreshFailed(true)
          setDashboardAnnouncement('Dashboard report refresh failed. Any previously loaded snapshot was retained.')
        })
      })
      .finally(() => { if (active) startTransition(() => setInstitutionReportLoading(false)) })
    return () => { active = false }
  }, [can, refreshKey, role, reportOptionsLoading, reportOptions?.defaultCurrency, reportScope, selectedAcademicPeriodId, selectedCurrency])

  useEffect(() => {
    if (role !== 'Super Administrator') {
      startTransition(() => {
        setSystemHealthLoading(false)
        setSystemHealth(null)
      })
      return
    }
    let active = true
    startTransition(() => {
      setSystemHealthLoading(true)
      setSystemHealthError('')
    })
    void admissionsApi.systemHealth()
      .then((health) => { if (active) startTransition(() => setSystemHealth(health)) })
      .catch((error: unknown) => {
        if (active) startTransition(() => setSystemHealthError(error instanceof Error ? error.message : 'Application health could not be loaded.'))
      })
      .finally(() => { if (active) startTransition(() => setSystemHealthLoading(false)) })
    return () => { active = false }
  }, [refreshKey, role])

  useEffect(() => {
    if (!can('audit.read') && !can('administration.manage')) {
      startTransition(() => {
        setRecentActivity([])
        setRecentActivityError('')
        setRecentActivityLoading(false)
      })
      return
    }
    let active = true
    startTransition(() => {
      setRecentActivityLoading(true)
      setRecentActivityError('')
    })
    void admissionsApi.auditEvents('', 0, 5)
      .then((result) => { if (active) startTransition(() => setRecentActivity(result.content)) })
      .catch((error: unknown) => {
        if (active) startTransition(() => setRecentActivityError(error instanceof Error ? error.message : 'Recent audit activity could not be loaded.'))
      })
      .finally(() => { if (active) startTransition(() => setRecentActivityLoading(false)) })
    return () => { active = false }
  }, [can, refreshKey])

  if (roleWorkspace) {
    const liveConfig = { ...roleWorkspace, ...roleDashboardData, error: roleDashboardError }
    return <>
      {roleDashboardError && <div className="dashboard-empty-state" role="alert">{roleDashboardError}</div>}
      <RoleDashboard role={role} config={liveConfig} loading={roleDashboardLoading}
        onRefresh={() => setRefreshKey((key) => key + 1)} />
    </>
  }
  const activePeriodId = reportOptions?.academicPeriods.find((period) => period.active)?.id
  const reportPeriodId = reportScope === 'academic-period' ? selectedAcademicPeriodId || activePeriodId || null : null
  const reportCurrency = selectedCurrency || reportOptions?.defaultCurrency || institutionReport?.currency || ''
  const reportMatchesFilters = Boolean(institutionReport &&
    institutionReport.academicPeriodId === reportPeriodId &&
    institutionReport.currency === reportCurrency)
  const currentReport = reportMatchesFilters ? institutionReport : null
  const reportIsStale = Boolean(reportUpdatedAt &&
    (reportRefreshFailed || dashboardClock - reportUpdatedAt.getTime() > 5 * 60 * 1000))
  const totalStudents = currentReport?.students ?? 0
  const activeStudents = currentReport?.activeStudents ?? 0
  const registeredStudents = currentReport?.registeredStudents ?? 0
  const activeRate = totalStudents > 0 ? Math.min(100, Math.round(activeStudents / totalStudents * 100)) : 0
  const registrationRate = totalStudents > 0 ? Math.min(100, Math.round(registeredStudents / totalStudents * 100)) : 0
  const studentChange = periodChange(currentReport?.changes?.students)
  const activeStudentChange = periodChange(currentReport?.changes?.activeStudents)
  const applicationChange = periodChange(currentReport?.changes?.applications)
  const registrationChange = periodChange(currentReport?.changes?.registeredStudents)
  const admissionStages = Object.entries(currentReport?.admissionsByStage ?? {})
    .sort((left, right) => right[1] - left[1])
  const facultyMaximum = Math.max(1, ...(currentReport?.facultyTotals.map((item) => item.students) ?? []))
  const trends = currentReport?.trends ?? []
  const sumTrend = (read: (point: ApiInstitutionReport['trends'][number]) => number) =>
    trends.reduce((total, point) => total + read(point), 0)
  const publishedOutcomes = sumTrend((point) => point.publishedResults)
  const passedOutcomes = sumTrend((point) => point.passedResults)
  const countedAttendance = sumTrend((point) => point.countedAttendanceRecords)
  const presentAttendance = sumTrend((point) => point.presentRecords)
  const cohortApplications = sumTrend((point) => point.applications)
  const enrolledCohortApplications = sumTrend((point) => point.enrolledApplications)
  const passRate = publishedOutcomes > 0 ? Math.round(passedOutcomes / publishedOutcomes * 100) : null
  const attendanceRate = countedAttendance > 0 ? Math.round(presentAttendance / countedAttendance * 100) : null
  const cohortConversion = cohortApplications > 0
    ? Math.round(enrolledCohortApplications / cohortApplications * 100) : null
  const workloadHours = sumTrend((point) => point.workloadHours)
  const quickLinks = [
    { label: 'Student records', href: '/students', permission: 'students.view' as const, icon: UsersRound },
    { label: 'Application pipeline', href: '/admissions/application-pipeline', permission: 'admissions.view' as const, icon: ClipboardList },
    { label: 'Reports & analytics', href: '/reports', permission: 'reports.view' as const, icon: Download },
    { label: 'Users & access', href: '/users', permission: 'users.manage' as const, icon: ShieldCheck },
  ].filter((item) => can(item.permission))
  return <>
    <div className="dashboard-controls">
      <div className="dashboard-controls-heading"><strong>Live institution overview</strong>
        <span>{reportOptions?.institutionName ?? 'Institution-scoped report'}</span>
        <span className={reportIsStale ? 'dashboard-refresh-state dashboard-refresh-state-stale' : 'dashboard-refresh-state'}>
          {reportIsStale ? 'Data may be stale' : reportUpdatedAt ? `Updated ${reportUpdatedAt.toLocaleString()}` : reportRefreshFailed ? 'No successful report snapshot' : 'Waiting for the first report snapshot'}
        </span>
      </div>
      <div className="dashboard-filter-controls">
        <label>Institution
          <input value={reportOptions ? `${reportOptions.institutionName} (${reportOptions.institutionCode})` : 'Current institution'} readOnly />
        </label>
        <label htmlFor="dashboard-report-scope">Report scope
          <select id="dashboard-report-scope" value={reportScope} onChange={(event) => setReportScope(event.target.value as 'institution' | 'academic-period')}>
            <option value="institution">All academic periods</option>
            <option value="academic-period" disabled={!reportOptions?.academicPeriods.length}>Selected academic period</option>
          </select>
        </label>
        <label htmlFor="dashboard-academic-period">Academic period
          <select id="dashboard-academic-period" value={selectedAcademicPeriodId} disabled={reportScope !== 'academic-period' || !reportOptions?.academicPeriods.length}
            onChange={(event) => setSelectedAcademicPeriodId(event.target.value)}>
            {reportOptions?.academicPeriods.length
              ? reportOptions.academicPeriods.map((period) => <option key={period.id} value={period.id}>{period.label}{period.active ? ' · Active' : ''}</option>)
              : <option value="">No periods available</option>}
          </select>
        </label>
        <label htmlFor="dashboard-currency">Currency
          <select id="dashboard-currency" value={reportCurrency} disabled={!reportOptions?.currencies.length}
            onChange={(event) => setSelectedCurrency(event.target.value)}>
            {(reportOptions?.currencies ?? []).map((currency) => <option key={currency} value={currency}>{currency}</option>)}
          </select>
        </label>
        <Button type="button" variant="outline" size="sm" disabled={institutionReportLoading || reportOptionsLoading}
          onClick={() => setRefreshKey((key) => key + 1)}><RefreshCw size={14} />Refresh data</Button>
      </div>
    </div>
    <div className="dashboard-sr-only" role="status" aria-live="polite" aria-atomic="true">
      {reportOptionsLoading ? 'Loading report filters.' : dashboardAnnouncement}
    </div>
    {reportOptionsError && <div className="dashboard-empty-state" role="alert">Report filters could not be loaded: {reportOptionsError}</div>}
    {institutionReportError && <div className="dashboard-empty-state" role="alert">{institutionReportError}</div>}
    {institutionReportLoading ? <section className="stats-grid" role="status" aria-label="Loading dashboard statistics" aria-busy="true">
      {Array.from({ length: 10 }, (_, index) => <KpiSkeleton key={index} />)}
    </section> : <section className="stats-grid">
      <KpiCard label="Total students" value={currentReport ? `${currentReport.students.toLocaleString()}` : '—'} detail={`${currentReport?.activeStudents.toLocaleString() ?? '—'} active student records`} tone="blue" icon={UsersRound}
        change={studentChange?.value} changeDirection={studentChange?.direction} changeContext="new student records vs previous 30 days" />
      <KpiCard label="Active students" value={currentReport ? `${currentReport.activeStudents.toLocaleString()}` : '—'} detail="Current active records" tone="teal" icon={ShieldCheck}
        change={activeStudentChange?.value} changeDirection={activeStudentChange?.direction} changeContext="net active-status changes vs previous 30 days" />
      <KpiCard label="Applications" value={currentReport ? `${currentReport.applications}` : '—'} detail="Current institution-wide records" tone="purple" icon={ClipboardList}
        change={applicationChange?.value} changeDirection={applicationChange?.direction} changeContext="applications vs previous 30 days" />
      <KpiCard label="Registered students" value={currentReport ? `${currentReport.registeredStudents.toLocaleString()}` : '—'} detail={reportScope === 'academic-period' ? 'With active registrations in the selected period' : 'With active course registrations in any period'} tone="amber" icon={GraduationCap}
        change={registrationChange?.value} changeDirection={registrationChange?.direction} changeContext="institution-wide course registration actions vs previous 30 days" />
      <KpiCard label="Campuses" value={currentReport ? `${currentReport.campuses.toLocaleString()}` : '—'} detail="Configured institution locations" tone="blue" icon={Building2} />
      <KpiCard label="Faculties / schools" value={currentReport ? `${currentReport.faculties.toLocaleString()}` : '—'} detail="Configured academic organisation units" tone="teal" icon={Building2} />
      <KpiCard label="Departments" value={currentReport ? `${currentReport.departments.toLocaleString()}` : '—'} detail="Academic departments" tone="purple" icon={Building2} />
      <KpiCard label="Programmes" value={currentReport ? `${currentReport.programmes.toLocaleString()}` : '—'} detail={`${currentReport?.courseUnits.toLocaleString() ?? '—'} course units`} tone="amber" icon={GraduationCap} />
      <KpiCard label="Application cohort conversion" value={cohortConversion === null ? '—' : `${cohortConversion}%`}
        detail={`${enrolledCohortApplications.toLocaleString()} of ${cohortApplications.toLocaleString()} last-12-month applications enrolled`} tone="purple" icon={ClipboardList} />
      <KpiCard label="Published pass rate" value={passRate === null ? '—' : `${passRate}%`}
        detail={`${passedOutcomes.toLocaleString()} of ${publishedOutcomes.toLocaleString()} published results · 12 months`} tone="teal" icon={GraduationCap} />
      {/* <KpiCard label="Attendance rate" value={attendanceRate === null ? '—' : `${attendanceRate}%`}
        detail={`${presentAttendance.toLocaleString()} present of ${countedAttendance.toLocaleString()} non-excused records · 12 months`} tone="blue" icon={CalendarDaysIcon} />
      <KpiCard label="Workload hours assigned" value={workloadHours.toLocaleString(undefined, { maximumFractionDigits: 1 })}
        detail={`${sumTrend((point) => point.workloadAssignments).toLocaleString()} assignments started · 12 months`} tone="amber" icon={BookOpenIcon} /> */}
      {/* <KpiCard label="Progression eligible" value={currentReport ? `${currentReport.progressionEligibleStudents.toLocaleString()}` : '—'}
        detail={`${currentReport?.progressionIneligibleStudents.toLocaleString() ?? '—'} not eligible · ${((currentReport?.progressionEligibleStudents ?? 0) + (currentReport?.progressionIneligibleStudents ?? 0)).toLocaleString()} students with published results · current all-results rule`} tone="blue" icon={GraduationCap} /> */}
    </section>}
    <section className="dashboard-grid dashboard-grid-main">
      <Card className="chart-card enrolment-card dashboard-snapshot-card">
        <div className="card-header"><div><h2>Student participation</h2><p>Active and registered records compared with total students</p></div><GraduationCap size={18} className="header-icon" /></div>
        {institutionReportLoading ? <div className="dashboard-progress-list" role="status" aria-label="Loading student participation" aria-busy="true">
          <Skeleton className="dashboard-progress-skeleton" /><Skeleton className="dashboard-progress-skeleton" />
        </div> : currentReport ? <div className="dashboard-progress-list">
          <div className="dashboard-progress-item"><div><span>Active students</span><strong>{activeStudents.toLocaleString()} <small>({activeRate}%)</small></strong></div><div className="dashboard-progress-track" role="progressbar" aria-label="Active students as a share of all student records" aria-valuemin={0} aria-valuemax={100} aria-valuenow={activeRate}><span style={{ width: `${Math.min(activeRate, 100)}%` }} /></div></div>
          <div className="dashboard-progress-item"><div><span>Registered students</span><strong>{registeredStudents.toLocaleString()} <small>({registrationRate}%)</small></strong></div><div className="dashboard-progress-track dashboard-progress-track-teal" role="progressbar" aria-label="Registered students as a share of all student records" aria-valuemin={0} aria-valuemax={100} aria-valuenow={registrationRate}><span style={{ width: `${Math.min(registrationRate, 100)}%` }} /></div></div>
          <details className="dashboard-chart-data"><summary>View participation data table</summary>
            <DashboardDataTable caption="Student participation totals" headers={['Measure', 'Students', 'Share of all records']} rows={[
              ['Total students', totalStudents.toLocaleString(), '100%'],
              ['Active students', activeStudents.toLocaleString(), `${activeRate}%`],
              ['Registered students', registeredStudents.toLocaleString(), `${registrationRate}%`],
            ]} />
          </details>
        </div> : <EmptyNotice className="dashboard-empty-notice">{institutionReportLoading ? 'Loading the live report snapshot.' : 'Student participation metrics are unavailable for the selected filters.'}</EmptyNotice>}
      </Card>
      <Card className="chart-card faculty-card dashboard-snapshot-card">
        <div className="card-header"><div><h2>Students by faculty</h2><p>{reportScope === 'academic-period' ? 'Students registered in the selected academic period' : 'Current student records grouped by programme faculty'}</p></div><Database size={18} className="header-icon" /></div>
        {institutionReportLoading ? <div className="dashboard-data-metrics" role="status" aria-label="Loading institution snapshot" aria-busy="true">
          {Array.from({ length: 4 }, (_, index) => <Skeleton className="dashboard-data-metric-skeleton" key={index} />)}
        </div> : currentReport ? <>
          {currentReport.facultyTotals.length ? <div className="dashboard-faculty-chart" role="img" aria-label={`Student totals by faculty: ${currentReport.facultyTotals.map((item) => `${item.faculty}, ${item.students}`).join('; ')}`}>
            {currentReport.facultyTotals.map((item) => <div className="dashboard-faculty-row" key={item.faculty}>
              <span>{item.faculty}</span>
              <span className="dashboard-faculty-track"><span style={{ width: `${(item.students / facultyMaximum) * 100}%` }} /></span>
              <strong>{item.students.toLocaleString()}</strong>
            </div>)}
          </div> : <EmptyNotice className="dashboard-empty-notice">No student faculty totals are available for this scope.</EmptyNotice>}
          <details className="dashboard-chart-data"><summary>View faculty totals as a table</summary>
            <DashboardDataTable caption="Student counts by faculty" headers={['Faculty', 'Students']} rows={currentReport.facultyTotals.map((item) => [item.faculty, item.students.toLocaleString()])} />
          </details>
          <div className="dashboard-data-metrics dashboard-report-finance">
            <div><span>Published results</span><strong>{currentReport.publishedResults.toLocaleString()}</strong></div>
            <div><span>Staff accounts</span><strong>{currentReport.staff.toLocaleString()}</strong></div>
            <div><span>Invoices ({currentReport.currency})</span><strong>{currentReport.invoices.toLocaleString()}</strong></div>
            <div><span>Posted invoice total</span><strong>{formatReportCurrency(currentReport.invoicedAmount, currentReport.currency)}</strong></div>
            <div><span>Ledger balance</span><strong>{formatReportCurrency(currentReport.ledgerBalance, currentReport.currency)}</strong></div>
            <div><span>Overdue library loans</span><strong>{currentReport.overdueLoans.toLocaleString()}</strong></div>
            <div><span>Notifications sent</span><strong>{currentReport.sentNotifications.toLocaleString()}</strong></div>
          </div>
        </> : <EmptyNotice className="dashboard-empty-notice">{institutionReportLoading ? 'Loading live faculty totals.' : 'Faculty totals are unavailable for the selected filters.'}</EmptyNotice>}
      </Card>
    </section>
    <section className="dashboard-grid dashboard-grid-main dashboard-trend-section">
      {institutionReportLoading ? <Card className="chart-card dashboard-trend-card"><div className="dashboard-trend-skeleton" role="status" aria-label="Loading institutional trends" aria-busy="true">
        {Array.from({ length: 12 }, (_, index) => <Skeleton className="dashboard-trend-bar-skeleton" key={index} />)}
      </div></Card> : currentReport ? <>
        <MonthlyTrendCard title="Institution activity" description="New student records and course-registration actions by month."
          trends={trends} series={[
            { label: 'New students', colorClass: 'dashboard-trend-students', value: (point) => point.newStudents },
            { label: 'Applications', colorClass: 'dashboard-trend-applications', value: (point) => point.applications },
            { label: 'Registration actions', colorClass: 'dashboard-trend-registrations', value: (point) => point.registrations },
          ]} />
        <MonthlyTrendCard title="Admissions cohort conversion" description="Applications grouped by submission month; enrolled counts reflect their current stage."
          trends={trends} series={[
            { label: 'Enrolled from cohort', colorClass: 'dashboard-trend-admitted', value: (point) => point.enrolledApplications },
            { label: 'Not yet enrolled', colorClass: 'dashboard-trend-applications', value: (point) => Math.max(0, point.applications - point.enrolledApplications) },
          ]} />
        <MonthlyTrendCard title="Academic outcomes" description="Published course results by publication month; corrected results use their current recorded outcome."
          trends={trends} series={[
            { label: 'Passed', colorClass: 'dashboard-trend-academic-pass', value: (point) => point.passedResults },
            { label: 'Not passed', colorClass: 'dashboard-trend-academic-fail', value: (point) => Math.max(0, point.publishedResults - point.passedResults) },
          ]} />
        <MonthlyTrendCard title="Attendance rate" description="Present ÷ non-excused attendance records, grouped by teaching-session date."
          trends={trends} maxValue={100} series={[
            { label: 'Attendance rate', colorClass: 'dashboard-trend-attendance', value: (point) => point.countedAttendanceRecords
              ? point.presentRecords / point.countedAttendanceRecords * 100 : 0, format: (value) => `${Math.round(value)}%` },
          ]} />
        <MonthlyTrendCard title="Staff workload assigned" description="Planned workload hours on assignments starting in each month; not hours actually worked."
          trends={trends} series={[
            { label: 'Planned hours', colorClass: 'dashboard-trend-workload', value: (point) => point.workloadHours },
          ]} />
        <AcademicPeriodGpaCard periods={currentReport.academicPeriodGpas} />
      </> : <Card className="chart-card dashboard-trend-card"><EmptyNotice className="dashboard-empty-notice">{institutionReportError || 'Trend data is unavailable for the selected filters.'}</EmptyNotice></Card>}
      <Card className="dashboard-report-scope-note-card">
        <div className="card-header"><div><h2>Report scope</h2><p>How the selected filters are applied</p></div><ShieldCheck size={18} className="header-icon" /></div>
        <ul className="dashboard-scope-list">
          <li>Institution is fixed to your authenticated tenant; cross-institution reporting is not available here.</li>
          <li>Academic-period selection filters faculty enrollment, course registration counts, published results, and invoices.</li>
          <li>Currency filters invoices and ledger balances. Financial totals are never combined across currencies.</li>
          <li>GPA history always shows the latest 12 configured academic periods, independent of the selected period filter.</li>
          <li>Admission and student creation trends remain institution-wide because they are not tied to an academic period.</li>
          <li>Outcome, attendance, and workload charts use their recorded publication, session, and assignment-start dates.</li>
          <li>Progression counts apply the transcript's current all-published-results rule; historical eligibility snapshots are not stored.</li>
        </ul>
      </Card>
    </section>
    <section className="dashboard-grid dashboard-grid-operations">
      <Card className="priority-card dashboard-stage-card">
        <div className="card-header"><div><h2>Admissions pipeline</h2><p>Live application counts by current stage</p></div><Link className="ui-button ui-button-ghost ui-button-sm" to="/admissions/application-pipeline">Open pipeline <ChevronRight size={14} /></Link></div>
        {institutionReportLoading ? <div className="dashboard-stage-list" role="status" aria-label="Loading admissions stages" aria-busy="true">
          {Array.from({ length: 5 }, (_, index) => <Skeleton className="dashboard-stage-skeleton" key={index} />)}
        </div> : currentReport && admissionStages.length ? <>
          <div className="dashboard-stage-list">{admissionStages.slice(0, 6).map(([stage, count]) => <div className="dashboard-stage-row" key={stage}>
            <span>{stage.replace(/_/g, ' ').toLowerCase()}</span><strong>{count.toLocaleString()}</strong>
          </div>)}</div>
          <details className="dashboard-chart-data"><summary>View admissions stages as a table</summary>
            <DashboardDataTable caption="Admissions applications by stage" headers={['Stage', 'Applications']} rows={admissionStages.map(([stage, count]) => [stage.replace(/_/g, ' ').toLowerCase(), count.toLocaleString()])} />
          </details>
        </> : <EmptyNotice className="dashboard-empty-notice">Admissions stage totals are unavailable for the selected filters.</EmptyNotice>}
      </Card>
      <Card className="platform-card">
        <div className="card-header"><div><h2>Platform oversight</h2><p>Live institution status</p></div><Database size={18} className="header-icon" /></div>
        <div className="dashboard-sr-only" role="status" aria-live="polite">
          {systemHealthLoading ? 'Checking application health.' : systemHealthError ? `Application health check failed: ${systemHealthError}` : `Application health status: ${systemHealth?.status ?? 'unavailable'}.`}
        </div>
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
    <DashboardBreakdowns />
    {/* <section className="dashboard-grid dashboard-grid-bottom">
      <Card className="activity-card"><div className="card-header"><div><h2>Recent activity</h2><p>Latest authorized audit events</p></div>{(can('audit.read') || can('administration.manage')) && <Link to="/administration/audit-log" className="ui-button ui-button-ghost ui-button-sm">View audit log <ExternalLink size={14} /></Link>}</div>
        <div className="dashboard-sr-only" role="status" aria-live="polite">
          {recentActivityLoading ? 'Loading recent audit activity.' : recentActivityError ? `Recent activity failed to load: ${recentActivityError}` : `${recentActivity.length} recent audit events loaded.`}
        </div>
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
    </section> */}
  </>
}

function AcademicPeriodGpaCard({ periods }: { periods: ApiInstitutionReport['academicPeriodGpas'] }) {
  const maximumGpa = Math.max(0, ...periods.map((period) => period.averageGpa))
  const title = 'Average GPA by academic period'
  const description = "Average of student credit-weighted GPA, using each student's latest published result per course within the period. Latest 12 periods."
  return <Card className="chart-card dashboard-trend-card">
    <div className="card-header"><div><h2>{title}</h2><p>{description}</p></div><GraduationCap size={18} className="header-icon" /></div>
    {periods.length ? <>
      <div className="dashboard-faculty-chart" role="img" aria-label={`${title}: ${periods.map((period) => `${period.academicYear} ${period.semester.replace(/_/g, ' ')}, average GPA ${period.averageGpa.toFixed(2)} across ${period.students} students`).join('; ')}`}>
        {periods.map((period) => <div className="dashboard-faculty-row" key={period.academicPeriodId}>
          <span>{period.academicYear} · {period.semester.replace(/_/g, ' ')}</span>
          <span className="dashboard-faculty-track"><span style={{ width: `${maximumGpa > 0 ? period.averageGpa / maximumGpa * 100 : 0}%` }} /></span>
          <strong>{period.averageGpa.toFixed(2)} · {period.students} students</strong>
        </div>)}
      </div>
      <details className="dashboard-chart-data"><summary>View academic-period GPA data table</summary>
        <DashboardDataTable caption={title} headers={['Academic year', 'Period', 'Average GPA', 'Students']}
          rows={periods.map((period) => [period.academicYear, period.semester.replace(/_/g, ' '), period.averageGpa.toFixed(3), period.students.toLocaleString()])} />
      </details>
    </> : <EmptyNotice className="dashboard-empty-notice">No published results are available for the latest 12 academic periods.</EmptyNotice>}
  </Card>
}

type MonthlyTrendPoint = ApiInstitutionReport['trends'][number]
type MonthlyTrendSeries = {
  label: string
  colorClass: string
  value: (point: MonthlyTrendPoint) => number
  format?: (value: number) => string
}

function MonthlyTrendCard({ title, description, trends, series, maxValue }: {
  title: string
  description: string
  trends: MonthlyTrendPoint[]
  series: MonthlyTrendSeries[]
  maxValue?: number
}) {
  const maximum = Math.max(1, maxValue ?? 0, ...trends.flatMap((point) => series.map((item) => item.value(point))))
  const format = (item: MonthlyTrendSeries, point: MonthlyTrendPoint) => {
    const value = item.value(point)
    return item.format ? item.format(value) : value.toLocaleString()
  }
  const accessibleSummary = trends.map((point) =>
    `${point.month}: ${series.map((item) => `${item.label} ${format(item, point)}`).join(', ')}`,
  ).join('; ')

  return <Card className="chart-card dashboard-trend-card">
    <div className="card-header"><div><h2>{title}</h2><p>{description}</p></div><CalendarDaysIcon size={18} className="header-icon" /></div>
    <div className="dashboard-trend-chart" role="img" aria-label={`${title}, last 12 months. ${accessibleSummary}`}>
      {trends.map((point) => <div className="dashboard-trend-month" key={point.month}>
        <span className="dashboard-trend-bars" aria-hidden="true">
          {series.map((item) => {
            const value = item.value(point)
            return value > 0 ? <i key={item.label} className={item.colorClass}
              style={{ height: `${Math.min(value / maximum * 100, 100)}%` }}
              title={`${point.month}: ${item.label} ${format(item, point)}`} /> : null
          })}
        </span><span>{point.month}</span>
      </div>)}
    </div>
    <div className="dashboard-trend-legend" aria-hidden="true">
      {series.map((item) => <span key={item.label}><i className={item.colorClass} />{item.label}</span>)}
    </div>
    <details className="dashboard-chart-data"><summary>View {title.toLowerCase()} data table</summary>
      <DashboardDataTable caption={`${title} by month`} headers={['Month', ...series.map((item) => item.label)]}
        rows={trends.map((point) => [point.month, ...series.map((item) => format(item, point))])} />
    </details>
  </Card>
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
  const [now, setNow] = useState(Date.now())
  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), 60_000)
    return () => window.clearInterval(timer)
  }, [])
  const actions = config.actions.filter((action) => can(action.permission))
  const dataSources = config.dataSources?.length ? config.dataSources.join(' · ') : 'Authorized role APIs'
  const stale = Boolean(config.error || (config.updatedAt && now - config.updatedAt.getTime() > 5 * 60 * 1000))
  const dataStatus = loading ? 'Refreshing role dashboard data.'
    : config.error ? `Some role dashboard data could not be refreshed. ${config.updatedAt ? 'The last successful snapshot is stale.' : ''}`
      : config.updatedAt ? `Role dashboard data updated at ${config.updatedAt.toLocaleString()}.`
        : 'Role dashboard data has not been refreshed yet.'
  return <>
    <div className="role-banner"><div className="role-banner-icon"><ShieldCheck size={18} /></div><div><strong>{config.title}</strong><span><b>{role}</b> workspace · live server data</span><small>Sources: {dataSources}</small><small>{config.description}</small><small className={stale ? 'dashboard-refresh-state dashboard-refresh-state-stale' : 'dashboard-refresh-state'}>{stale ? 'Data may be stale · ' : ''}{config.updatedAt ? `Updated ${config.updatedAt.toLocaleString()}` : 'Waiting for first live snapshot'}</small></div>
      <Button type="button" variant="outline" size="sm" disabled={loading} onClick={onRefresh}><RefreshCw size={13} />Refresh</Button>
    </div>
    <div className="dashboard-sr-only" role="status" aria-live="polite" aria-atomic="true">{dataStatus}</div>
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

function DashboardDataTable({ caption, headers, rows }: { caption: string; headers: string[]; rows: string[][] }) {
  return <div className="dashboard-data-table-wrap">
    <table className="dashboard-data-table">
      <caption>{caption}</caption>
      <thead><tr>{headers.map((header) => <th key={header} scope="col">{header}</th>)}</tr></thead>
      <tbody>{rows.map((row, rowIndex) => <tr key={`${row[0]}-${rowIndex}`}>
        {row.map((cell, cellIndex) => <td key={`${cellIndex}-${cell}`}>{cell}</td>)}
      </tr>)}</tbody>
    </table>
  </div>
}

function formatReportCurrency(value: number, currency: string) {
  return new Intl.NumberFormat('en-UG', {
    style: 'currency',
    currency,
    maximumFractionDigits: 0,
  }).format(value)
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

type BreakdownArea = 'registration' | 'examinations' | 'graduation'

const breakdownAreas: Array<{ area: BreakdownArea; label: string; metricLabel: string }> = [
  { area: 'registration', label: 'Registration', metricLabel: 'Registrations' },
  { area: 'examinations', label: 'Examinations', metricLabel: 'Published results' },
  { area: 'graduation', label: 'Graduation', metricLabel: 'Graduates' },
]

function DashboardBreakdowns() {
  const [area, setArea] = useState<BreakdownArea>('registration')
  const [data, setData] = useState<ApiDashboardBreakdown | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    startTransition(() => {
      setLoading(true)
      setError('')
    })
    void admissionsApi.dashboardBreakdown(area)
      .then((result) => { if (active) startTransition(() => setData(result)) })
      .catch((caught: unknown) => {
        if (!active) return
        startTransition(() => {
          setData(null)
          setError(caught instanceof Error ? caught.message : 'Breakdowns could not be loaded.')
        })
      })
      .finally(() => { if (active) startTransition(() => setLoading(false)) })
    return () => { active = false }
  }, [area, reloadKey])

  const rows = (items: ApiDashboardBreakdown['byProgramme']) =>
    items.map((item) => [item.label, item.count.toLocaleString()])

  return <Card className="dashboard-breakdowns-card">
    <div className="card-header">
      <div><h2>Breakdowns by programme, department &amp; faculty</h2>
        <p>Counts for the selected academic area{data ? ` · total ${data.total.toLocaleString()}` : ''}.</p></div>
      <div className="student-row-actions">
        <div role="tablist" aria-label="Breakdown area" className="student-row-actions">
          {breakdownAreas.map((item) => <Button key={item.area} type="button" size="sm"
            variant={area === item.area ? 'primary' : 'outline'} role="tab" aria-selected={area === item.area}
            onClick={() => setArea(item.area)}>{item.label}</Button>)}
        </div>
        <Button type="button" size="sm" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Refresh</Button>
      </div>
    </div>
    {loading ? <p role="status">Loading {area} breakdowns…</p> :
      error ? <p role="alert">{error}</p> :
      data ? <div className="dashboard-breakdown-grid">
        <DashboardDataTable caption={`By programme (${area})`} headers={['Programme', breakdownAreas.find((item) => item.area === area)?.metricLabel ?? 'Count']}
          rows={rows(data.byProgramme)} />
        <DashboardDataTable caption={`By department (${area})`} headers={['Department', breakdownAreas.find((item) => item.area === area)?.metricLabel ?? 'Count']}
          rows={rows(data.byDepartment)} />
        <DashboardDataTable caption={`By faculty (${area})`} headers={['Faculty', breakdownAreas.find((item) => item.area === area)?.metricLabel ?? 'Count']}
          rows={rows(data.byFaculty)} />
      </div> : <EmptyNotice className="dashboard-empty-notice">No breakdown data available.</EmptyNotice>}
  </Card>
}