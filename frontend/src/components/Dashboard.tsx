import { useEffect, useState } from 'react'
import { Badge, Button, Card, EmptyNotice, KpiCard, KpiSkeleton, Skeleton } from './ui'
import { useAppContext } from '../app-context'
import { adminNavigationItems, navigationItems, type Permission, type RoleName } from '../data'
import { BookOpen as BookOpenIcon, CalendarDays as CalendarDaysIcon, ChevronRight, ClipboardList, CreditCard, Database, Download, ExternalLink, FileText as FileTextIcon, GraduationCap, RefreshCw, ShieldCheck, UserRound, UsersRound, Zap, type LucideIcon } from 'lucide-react'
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
    title: 'My student workspace', description: 'A personal view of course registration, results, attendance, and account tasks.',
    metrics: [
      { label: 'Course units', value: '6', detail: 'Current semester', icon: BookOpenIcon, tone: 'blue' },
      { label: 'Attendance', value: '92%', detail: 'Current teaching period', icon: CalendarDaysIcon, tone: 'teal' },
      { label: 'Account balance', value: 'UGX 680K', detail: 'Review your fee account', icon: CreditCard, tone: 'amber' },
      { label: 'Results available', value: '4', detail: 'Published course units', icon: GraduationCap, tone: 'purple' },
    ],
    queue: [{ label: 'Registration', status: 'Open' }, { label: 'CSC 204 attendance', status: '92%' }, { label: 'Fee account statement', status: 'Ready' }],
    actions: [
      { label: 'Register for courses', href: '/registration/course-registration', permission: 'registration.view', icon: ClipboardList },
      { label: 'View results', href: '/examinations', permission: 'examinations.view', icon: GraduationCap },
      { label: 'View fee account', href: '/finance/accounts', permission: 'finance.view', icon: CreditCard },
    ],
  },
  'Parent / Sponsor': {
    title: 'Sponsor workspace', description: 'Review students who have explicitly consented to share their relationship with you.',
    metrics: [
      { label: 'Linked accounts', value: '1', detail: 'Explicitly linked students', icon: UsersRound, tone: 'blue' },
      { label: 'Balance due', value: 'UGX 680K', detail: 'Current account preview', icon: CreditCard, tone: 'amber' },
      { label: 'Payments this term', value: '2', detail: 'Recent account activity', icon: ShieldCheck, tone: 'teal' },
      { label: 'Statements ready', value: '1', detail: 'Available for review', icon: FileTextIcon, tone: 'purple' },
    ],
    queue: [{ label: 'Fee statement', status: 'Ready' }, { label: 'Payment confirmation', status: 'Posted' }],
    actions: [{ label: 'View linked students', href: '/sponsor/students', permission: 'student:sponsor:self:read', icon: UsersRound }],
  },
  Lecturer: {
    title: 'Teaching workspace', description: 'Prioritize teaching delivery, assessment, and assigned student work.',
    metrics: [
      { label: 'Course units', value: '6', detail: 'Assigned this semester', icon: BookOpenIcon, tone: 'blue' },
      { label: 'Marks pending', value: '3', detail: 'Course submissions to review', icon: ClipboardList, tone: 'amber' },
      { label: 'Results ready', value: '2', detail: 'Awaiting faculty approval', icon: ShieldCheck, tone: 'teal' },
      { label: 'Teaching load', value: '18 hrs', detail: 'Weekly contact hours', icon: CalendarDaysIcon, tone: 'purple' },
    ],
    queue: [{ label: 'CSC 204 marks', status: 'Under review' }, { label: 'BBA 310 results', status: 'Ready to approve' }, { label: 'Course resources', status: 'Updated' }],
    actions: [
      { label: 'Review assessments', href: '/examinations/marks-entry', permission: 'examinations.view', icon: ClipboardList },
      { label: 'View academic structure', href: '/academics/courses', permission: 'academics.view', icon: BookOpenIcon },
    ],
  },
  'Class Tutor': {
    title: 'Tutor workspace', description: 'Follow assigned cohorts, attendance concerns, and student support tasks.',
    metrics: [
      { label: 'Assigned students', value: '42', detail: 'Current tutor group', icon: UsersRound, tone: 'blue' },
      { label: 'Attendance alerts', value: '5', detail: 'Need advisor follow-up', icon: CalendarDaysIcon, tone: 'amber' },
      { label: 'Support follow-ups', value: '3', detail: 'Open assigned tasks', icon: ShieldCheck, tone: 'purple' },
      { label: 'Registers today', value: '4', detail: 'Scheduled class sessions', icon: ClipboardList, tone: 'teal' },
    ],
    queue: [{ label: 'Low attendance cases', status: '5 open' }, { label: 'Student support follow-ups', status: '3 open' }],
    actions: [
      { label: 'Review attendance alerts', href: '/attendance/alerts', permission: 'attendance.view', icon: CalendarDaysIcon },
      { label: 'Open student directory', href: '/students/directory', permission: 'students.view', icon: UsersRound },
      { label: 'Review welfare follow-ups', href: '/welfare/follow-up', permission: 'welfare.view', icon: ShieldCheck },
    ],
  },
  'Admissions Officer': {
    title: 'Admissions workspace', description: 'Work applicant review, verification, offers, and matriculation queues.',
    metrics: [
      { label: 'Applications', value: '968', detail: 'Current intake', icon: ClipboardList, tone: 'blue' },
      { label: 'Under review', value: '342', detail: 'Faculty decision queue', icon: UsersRound, tone: 'amber' },
      { label: 'Offers accepted', value: '122', detail: 'Ready for matriculation', icon: ShieldCheck, tone: 'teal' },
      { label: 'Matriculation ready', value: '68', detail: 'Clearance completed', icon: GraduationCap, tone: 'purple' },
    ],
    queue: [{ label: 'Applications awaiting review', status: '342' }, { label: 'Document verification', status: '42 missing' }, { label: 'Enrollment clearance', status: '34 open' }],
    actions: [
      { label: 'Review application pipeline', href: '/admissions/application-pipeline', permission: 'admissions.view', icon: ClipboardList },
      { label: 'Process matriculation', href: '/admissions/matriculation', permission: 'admissions.view', icon: GraduationCap },
      { label: 'Verify documents', href: '/admissions/document-verification', permission: 'admissions.view', icon: FileTextIcon },
    ],
  },
  'Academic Registrar': {
    title: 'Registrar workspace', description: 'Coordinate enrollment, academic records, approvals, and student progression.',
    metrics: [
      { label: 'Registration complete', value: '85%', detail: 'Current semester cohort', icon: GraduationCap, tone: 'blue' },
      { label: 'Awaiting approvals', value: '146', detail: 'Across registrar queues', icon: ClipboardList, tone: 'amber' },
      { label: 'Matriculation ready', value: '68', detail: 'Accepted intake applicants', icon: UsersRound, tone: 'teal' },
      { label: 'Credit exceptions', value: '38', detail: 'Need policy review', icon: ShieldCheck, tone: 'purple' },
    ],
    queue: [{ label: 'Late registration requests', status: '24 pending' }, { label: 'Credit-load exceptions', status: '38 open' }, { label: 'Matriculation clearances', status: '34 in review' }],
    actions: [
      { label: 'Review registration approvals', href: '/registration/approvals', permission: 'registration.view', icon: ClipboardList },
      { label: 'Review enrollment pipeline', href: '/admissions/matriculation', permission: 'admissions.view', icon: GraduationCap },
      { label: 'Manage academic periods', href: '/academics/calendar', permission: 'academics.view', icon: CalendarDaysIcon },
    ],
  },
  'Finance Officer': {
    title: 'Finance workspace', description: 'Prioritize billing, unmatched payments, student accounts, and approvals.',
    metrics: [
      { label: 'Fees billed', value: 'UGX 5.14B', detail: 'Current semester', icon: CreditCard, tone: 'blue' },
      { label: 'Collected', value: 'UGX 3.86B', detail: '75% of billed fees', icon: ShieldCheck, tone: 'teal' },
      { label: 'Unmatched payments', value: 'UGX 186M', detail: 'Reconciliation queue', icon: ClipboardList, tone: 'amber' },
      { label: 'Refunds pending', value: '6', detail: 'Approval required', icon: FileTextIcon, tone: 'purple' },
    ],
    queue: [{ label: 'Unmatched payments', status: 'UGX 186M' }, { label: 'Refund approvals', status: '6 pending' }, { label: 'Student account holds', status: '82 open' }],
    actions: [
      { label: 'Review reconciliation', href: '/finance/reconciliation', permission: 'finance.view', icon: CreditCard },
      { label: 'Review student accounts', href: '/finance/accounts', permission: 'finance.view', icon: UsersRound },
      { label: 'Manage billing', href: '/finance/billing', permission: 'finance.view', icon: ClipboardList },
    ],
  },
  'Examination Officer': {
    title: 'Examinations workspace', description: 'Monitor marks entry, moderation, approvals, and results publication.',
    metrics: [
      { label: 'Assessments', value: '184', detail: 'Current semester', icon: ClipboardList, tone: 'blue' },
      { label: 'Marks complete', value: '82%', detail: 'Across course units', icon: FileTextIcon, tone: 'teal' },
      { label: 'Moderation queue', value: '26', detail: 'Awaiting review', icon: ShieldCheck, tone: 'amber' },
      { label: 'Ready to publish', value: '18', detail: 'Approved result sets', icon: GraduationCap, tone: 'purple' },
    ],
    queue: [{ label: 'Missing marks', status: '12 courses' }, { label: 'Moderation', status: '26 open' }, { label: 'Publication approvals', status: '9 pending' }],
    actions: [
      { label: 'Review marks entry', href: '/examinations/marks-entry', permission: 'examinations.view', icon: FileTextIcon },
      { label: 'Open moderation queue', href: '/examinations/moderation', permission: 'examinations.view', icon: ShieldCheck },
      { label: 'Manage result releases', href: '/examinations/publication', permission: 'examinations.view', icon: GraduationCap },
    ],
  },
}

function applyLiveRoleMetrics(role: RoleName, config: RoleWorkspaceConfig, report: ApiInstitutionReport | null): RoleWorkspaceConfig {
  const personalScopeRoles: RoleName[] = ['Student', 'Parent / Sponsor', 'Lecturer', 'Class Tutor']
  const metrics = config.metrics.map((metric) => ({
    ...metric,
    value: '—',
    detail: 'No actor-scoped API is available yet',
  }))
  if (!report || personalScopeRoles.includes(role)) {
    const studentActions: RoleWorkspaceConfig['actions'] = role === 'Student'
      ? [
        { label: 'Review my registrations', href: '/student/registrations', permission: 'student:self:read', icon: BookOpenIcon },
        { label: 'Add or request to drop a course', href: '/student/registrations', permission: 'student:self:registration:write', icon: BookOpenIcon },
        { label: 'View my published results', href: '/student/results', permission: 'student:self:read', icon: GraduationCap },
        { label: 'View my finance statement', href: '/student/finance', permission: 'finance:self:read', icon: CreditCard },
        { label: 'Request official documents', href: '/student/documents', permission: 'documents:self:request', icon: FileTextIcon },
        { label: 'Upload my documents', href: '/student/uploads', permission: 'student:self:documents', icon: FileTextIcon },
        { label: 'Manage sponsor relationships', href: '/student/sponsors', permission: 'student:sponsor:self:manage', icon: UsersRound },
        { label: 'Update my profile', href: '/student/profile', permission: 'student:self:profile:read', icon: UserRound },
        { label: 'Manage notification preferences', href: '/notifications/preferences', permission: 'communications:self:preferences', icon: ShieldCheck },
      ]
      : []
    const sponsorActions: RoleWorkspaceConfig['actions'] = role === 'Parent / Sponsor'
      ? [{ label: 'View linked students', href: '/sponsor/students', permission: 'student:sponsor:self:read', icon: UsersRound }]
      : []
    const actions = role === 'Student' ? studentActions
      : role === 'Parent / Sponsor' ? sponsorActions
        : config.actions
    return {
      ...config,
      metrics,
      queue: [],
      actions,
      queueMessage: role === 'Student'
        ? 'Your courses, attendance, marks, and account require a verified student-account link.'
        : role === 'Parent / Sponsor'
          ? 'Only students with an active, consented relationship can be shown here.'
          : role === 'Lecturer'
            ? 'Assigned classes, attendance, and marks require lecturer-scoped assignments.'
            : role === 'Class Tutor'
              ? 'Tutor groups and support queues require tutor-scoped assignments.'
              : 'Institution metrics could not be loaded.',
      actionsMessage: role === 'Student'
        ? 'Review registrations, add courses or request drops, view published results, check your finance statement, request official documents, upload documents for review, update your profile, or manage email notification preferences.'
        : role === 'Parent / Sponsor'
          ? 'View the students who have consented to share with your account. Students control relationship requests and consent.'
          : role === 'Lecturer'
              ? 'Open the teaching workspaces assigned to your role. Record-level queues appear when the server provides assignment-scoped data.'
            : role === 'Class Tutor'
                ? 'Open attendance, student, and support workspaces available to your role. Record-level queues require assigned-student data.'
              : 'No permitted actions are available.',
    }
  }

  const queue: RoleWorkspaceConfig['queue'] = []
  if (role === 'Admissions Officer') {
    metrics[0] = { ...metrics[0], label: 'Applications', value: `${report.applications}`, detail: 'Institution total · all intakes' }
    const stages = Object.entries(report.admissionsByStage)
    if (stages.length) {
      queue.push(...stages.map(([stage, count]) => ({ label: `Applications · ${stage.replace(/_/g, ' ').toLowerCase()}`, status: `${count} institution-wide` })))
    }
  } else if (role === 'Academic Registrar') {
    metrics[0] = { ...metrics[0], label: 'Registered students', value: `${report.registeredStudents}`, detail: 'Institution total' }
    metrics[1] = { ...metrics[1], label: 'Active students', value: `${report.activeStudents}`, detail: 'Institution total' }
  } else if (role === 'Finance Officer') {
    metrics[0] = { ...metrics[0], label: 'Invoices', value: `${report.invoices}`, detail: 'Institution total · not a ledger balance' }
    metrics[1] = { ...metrics[1], label: 'Failed notifications', value: `${report.failedNotifications}`, detail: 'Institution total · delivery queue' }
  } else if (role === 'Examination Officer') {
    metrics[0] = { ...metrics[0], label: 'Published results', value: `${report.publishedResults}`, detail: 'Institution total' }
  } else {
    metrics[0] = { ...metrics[0], label: 'Students', value: `${report.students}`, detail: 'Institution total' }
    metrics[1] = { ...metrics[1], label: 'Active students', value: `${report.activeStudents}`, detail: 'Institution total' }
    metrics[2] = { ...metrics[2], label: 'Staff', value: `${report.staff}`, detail: 'Institution total' }
    metrics[3] = { ...metrics[3], label: 'Published results', value: `${report.publishedResults}`, detail: 'Institution total' }
  }
  return { ...config, metrics, queue, queueMessage: 'Personal work queues are not included in the institution totals API.' }
}

export function Dashboard() {
  const { role, can } = useAppContext()
  const roleWorkspace = roleWorkspaces[role] ?? (role === 'Super Administrator' ? undefined : buildRoleWorkspace(role, can))
  const [refreshKey, setRefreshKey] = useState(0)
  const [institutionReport, setInstitutionReport] = useState<ApiInstitutionReport | null>(null)
  const [institutionReportError, setInstitutionReportError] = useState('')
  const [institutionReportLoading, setInstitutionReportLoading] = useState(
    role !== 'Student' && role !== 'Parent / Sponsor' && can('reports.view'),
  )
  const [reportUpdatedAt, setReportUpdatedAt] = useState<Date | null>(null)
  const [systemHealth, setSystemHealth] = useState<ApiSystemHealth | null>(null)
  const [systemHealthError, setSystemHealthError] = useState('')
  const [systemHealthLoading, setSystemHealthLoading] = useState(role === 'Super Administrator')
  const [recentActivity, setRecentActivity] = useState<ApiAuditEvent[]>([])
  const [recentActivityError, setRecentActivityError] = useState('')
  const [recentActivityLoading, setRecentActivityLoading] = useState(false)

  useEffect(() => {
    if (role === 'Student' || role === 'Parent / Sponsor' || !can('reports.view')) {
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
    const liveConfig = applyLiveRoleMetrics(role, roleWorkspace, institutionReport)
    return <>
      {institutionReportError && <div className="dashboard-empty-state" role="alert">{institutionReportError}</div>}
      <RoleDashboard role={role} config={liveConfig} loading={institutionReportLoading}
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
  const metrics = [
    { label: 'Assigned modules', value: `${permittedModules.length}`, detail: 'Available to this role', icon: UsersRound, tone: 'blue' as const },
  ]
  const queue: RoleWorkspaceConfig['queue'] = []

  return {
    title: `${role} workspace`,
    description: 'A role-specific view built from live institution totals and the modules available to this permission profile.',
    metrics,
    queue,
    actions: permittedModules.slice(0, 6).map((item) => ({ label: `Open ${item.label}`, href: item.href, permission: item.permission, icon: item.icon })),
  }
}

function RoleDashboard({ role, config, loading, onRefresh }: { role: RoleName; config: RoleWorkspaceConfig; loading: boolean; onRefresh: () => void }) {
  const { can } = useAppContext()
  const actions = config.actions.filter((action) => can(action.permission))
  return <>
    <div className="role-banner"><div className="role-banner-icon"><ShieldCheck size={18} /></div><div><strong>{config.title}</strong><span><b>{role}</b> workspace · actor-owned metrics appear only when the server can verify their scope</span></div>
      {can('reports.view') && <Button type="button" variant="outline" size="sm" disabled={loading} onClick={onRefresh}><RefreshCw size={13} />Refresh</Button>}
    </div>
    {loading ? <section className="stats-grid" role="status" aria-label="Loading dashboard statistics" aria-busy="true">
      {config.metrics.map((metric) => <KpiSkeleton key={metric.label} />)}
    </section> : <section className="stats-grid">{config.metrics.map((metric) => <KpiCard key={metric.label} {...metric} />)}</section>}
    <section className="dashboard-grid dashboard-grid-bottom role-dashboard-grid">
      <Card className="activity-card"><div className="card-header"><div><h2>Role work queue</h2><p>Server-scoped work, not demo tasks</p></div><ShieldCheck size={18} className="header-icon" /></div>{config.queue.length ? <div className="role-dashboard-queue">{config.queue.map((item) => <div className="role-dashboard-queue-row" key={item.label}><span>{item.label}</span><strong>{item.status}</strong></div>)}</div> : <EmptyNotice className="dashboard-empty-notice">{config.queueMessage ?? 'No role-scoped queue data is available yet.'}</EmptyNotice>}</Card>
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