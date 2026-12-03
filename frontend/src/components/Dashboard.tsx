import { useEffect, useState } from 'react'
import { Badge, Card, KpiCard } from './ui'
import { useAppContext } from '../app-context'
import { activities, adminNavigationItems, enrolmentData, facultyData, moduleRows, navigationItems, type Permission, type RoleName } from '../data'
import { demoDataChangedEvent, readModuleRows } from '../demo-store'
import { Area, AreaChart, CartesianGrid, Cell, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'
import { BookOpen as BookOpenIcon, CalendarDays as CalendarDaysIcon, ChevronRight, ClipboardList, CreditCard, Database, Download, ExternalLink, FileText as FileTextIcon, GraduationCap, Plus, ShieldCheck, UserRound, UsersRound, Zap } from 'lucide-react'
import { Link } from 'react-router-dom'
import { admissionsApi, type ApiInstitutionReport, type ApiSystemHealth } from '../admissions-api'

type RoleWorkspaceConfig = {
  title: string
  description: string
  metrics: Array<{ label: string; value: string; detail: string; icon: typeof UsersRound; tone: 'blue' | 'teal' | 'purple' | 'amber' }>
  queue: Array<{ label: string; status: string }>
  queueMessage?: string
  actions: Array<{ label: string; href: string; permission: Permission; icon: typeof Plus }>
  actionsMessage?: string
}

const dashboardPrioritySources = [
  { area: 'Admissions', href: '/admissions/application-pipeline' },
  { area: 'Finance', href: '/finance/reconciliation' },
  { area: 'Registration', href: '/registration/approvals' },
  { area: 'Assessments', href: '/examinations/marks-entry' },
  { area: 'Graduation', href: '/graduation' },
] as const

const dashboardPriorityAreas: PriorityArea[] = ['All areas', ...dashboardPrioritySources.map((source) => source.area)]
const activityRoutes: Record<string, string> = {
  'New application received': '/admissions/application-pipeline',
  'Payment reconciled': '/finance/reconciliation',
  'Results awaiting review': '/examinations/marks-entry',
  'Graduation list exported': '/graduation',
}

type PriorityArea = typeof dashboardPrioritySources[number]['area'] | 'All areas'
type DashboardPriority = { id: string; area: Exclude<PriorityArea, 'All areas'>; href: string; label: string; detail: string; status: string }

function readDashboardPriorities(): DashboardPriority[] {
  return dashboardPrioritySources.flatMap(({ area, href }) =>
    readModuleRows(href, moduleRows[href] ?? [])
      .filter((row) => /needs attention|pending|missing|under review|unmatched|overdue|failed|draft/i.test(row.status ?? ''))
      .map((row, index) => ({
        id: `${href}:${row.reference || index}`,
        area,
        href,
        label: row.applicant || row.reference || 'Untitled item',
        detail: row.programme || row.intake || '',
        status: row.status || 'Review',
      })),
  ).sort((left, right) => priorityRank(left.status) - priorityRank(right.status))
}

function priorityRank(status: string) {
  if (/needs attention|missing|unmatched|overdue|failed/i.test(status)) return 0
  if (/pending/i.test(status)) return 1
  return 2
}

function badgeTone(status: string): 'neutral' | 'success' | 'warning' | 'danger' | 'info' {
  if (/needs attention|missing|unmatched|overdue|failed/i.test(status)) return 'danger'
  if (/pending|under review|draft/i.test(status)) return 'warning'
  if (/ready|approved|active|complete|registered/i.test(status)) return 'success'
  return 'info'
}

function isPriorityArea(value: string): value is PriorityArea {
  return dashboardPriorityAreas.some((area) => area === value)
}

function isTrendWindow(value: number): value is 3 | 6 | 12 {
  return value === 3 || value === 6 || value === 12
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
        { label: 'Manage notification preferences', href: '/student/notifications', permission: 'communications:self:preferences', icon: ShieldCheck },
      ]
      : []
    const sponsorActions: RoleWorkspaceConfig['actions'] = role === 'Parent / Sponsor'
      ? [{ label: 'View linked students', href: '/sponsor/students', permission: 'student:sponsor:self:read', icon: UsersRound }]
      : []
    return {
      ...config,
      metrics,
      queue: [],
      actions: role === 'Student' ? studentActions : sponsorActions,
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
            ? 'Teaching actions will appear when assigned-offering permissions are enforced by the server.'
            : role === 'Class Tutor'
              ? 'Tutor actions will appear when assigned-student permissions are enforced by the server.'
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
  const [trendMonths, setTrendMonths] = useState<3 | 6 | 12>(12)
  const [priorityArea, setPriorityArea] = useState<PriorityArea>('All areas')
  const [priorities, setPriorities] = useState(readDashboardPriorities)
  const [institutionReport, setInstitutionReport] = useState<ApiInstitutionReport | null>(null)
  const [institutionReportError, setInstitutionReportError] = useState('')
  const [institutionReportLoading, setInstitutionReportLoading] = useState(false)
  const [systemHealth, setSystemHealth] = useState<ApiSystemHealth | null>(null)
  const [systemHealthError, setSystemHealthError] = useState('')
  const [systemHealthLoading, setSystemHealthLoading] = useState(role === 'Super Administrator')

  useEffect(() => {
    const refresh = () => {
      setPriorities(readDashboardPriorities())
    }
    window.addEventListener(demoDataChangedEvent, refresh)
    return () => window.removeEventListener(demoDataChangedEvent, refresh)
  }, [])

  useEffect(() => {
    if (role === 'Student' || role === 'Parent / Sponsor' || !can('reports.view')) {
      setInstitutionReport(null)
      setInstitutionReportError('')
      setInstitutionReportLoading(false)
      return
    }
    let active = true
    setInstitutionReportLoading(true)
    setInstitutionReportError('')
    void admissionsApi.institutionalReport()
      .then((report) => { if (active) setInstitutionReport(report) })
      .catch((error) => { if (active) setInstitutionReportError(error instanceof Error ? error.message : 'Live dashboard statistics could not be loaded.') })
      .finally(() => { if (active) setInstitutionReportLoading(false) })
    return () => { active = false }
  }, [can, role])

  useEffect(() => {
    if (role !== 'Super Administrator') return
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
  }, [role])

  if (roleWorkspace) {
    const liveConfig = applyLiveRoleMetrics(role, roleWorkspace, institutionReport)
    return <>
      {institutionReportLoading && <div className="dashboard-empty-state" role="status">Loading institution-scoped totals…</div>}
      {institutionReportError && <div className="dashboard-empty-state" role="alert">{institutionReportError}</div>}
      <RoleDashboard role={role} config={liveConfig} />
    </>
  }
  const trend = enrolmentData.slice(-trendMonths)
  const visiblePriorities: DashboardPriority[] = []
  return <>
    <div className="dashboard-controls">
      <div><strong>Institution-wide overview</strong><span>Monitor performance and review priority work.</span></div>
      <label>Trend window<select value={trendMonths} onChange={(event) => { const value = Number(event.target.value); if (isTrendWindow(value)) setTrendMonths(value) }}><option value={3}>Last 3 months</option><option value={6}>Last 6 months</option><option value={12}>Last 12 months</option></select></label>
    </div>
    {institutionReportLoading && <div className="dashboard-empty-state">Loading live institution statistics…</div>}
    {institutionReportError && <div className="dashboard-empty-state" role="alert">{institutionReportError}</div>}
    <section className="stats-grid">
      <KpiCard label="Total students" value={institutionReport ? `${institutionReport.students}` : '—'} detail={`${institutionReport?.activeStudents ?? 0} active`} tone="blue" icon={UsersRound} />
      <KpiCard label="Applications" value={institutionReport ? `${institutionReport.applications}` : '—'} detail="Current institution-wide records" tone="purple" icon={ClipboardList} />
      <KpiCard label="Registered students" value={institutionReport ? `${institutionReport.registeredStudents}` : '—'} detail="With active course registrations" tone="teal" icon={GraduationCap} />
      <KpiCard label="Published results" value={institutionReport ? `${institutionReport.publishedResults}` : '—'} detail="Tenant-published course results" tone="amber" icon={ShieldCheck} />
    </section>
    <section className="dashboard-grid dashboard-grid-main">
      <Card className="chart-card enrolment-card">
        <div className="card-header"><div><h2>Enrolment movement</h2><p>Live active students and applications · server totals</p></div></div>
        <div className="legend-row"><span><i className="legend-dot legend-blue" /> Active students</span><span><i className="legend-dot legend-teal" /> Applications</span><span className="chart-period">Current server snapshot</span></div>
        <div className="chart-area">{institutionReportLoading ? <div className="dashboard-empty-state">Loading live totals…</div> : institutionReportError ? <div className="dashboard-empty-state" role="alert">{institutionReportError}</div> : institutionReport ? <ResponsiveContainer width="100%" height="100%"><AreaChart data={[{ month: 'Current', students: institutionReport.activeStudents, applications: institutionReport.applications }]} margin={{ top: 12, right: 8, left: -20, bottom: 0 }}>
          <defs>
            <linearGradient id="studentFill" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="var(--primary)" stopOpacity={0.22} /><stop offset="100%" stopColor="var(--primary)" stopOpacity={0} /></linearGradient>
            <linearGradient id="appFill" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stopColor="var(--secondary)" stopOpacity={0.16} /><stop offset="100%" stopColor="var(--secondary)" stopOpacity={0} /></linearGradient>
          </defs>
          <CartesianGrid vertical={false} stroke="var(--border)" strokeDasharray="4 4" />
          <XAxis dataKey="month" axisLine={false} tickLine={false} tick={{ fill: 'var(--muted)', fontSize: 11, fontFamily: 'Poppins' }} />
          <YAxis axisLine={false} tickLine={false} tick={{ fill: 'var(--muted)', fontSize: 11, fontFamily: 'Poppins' }} />
          <Tooltip contentStyle={{ borderRadius: 12, border: '1px solid var(--border)', fontFamily: 'Poppins', fontSize: 12 }} />
          <Area type="monotone" dataKey="students" stroke="var(--primary)" strokeWidth={2.5} fill="url(#studentFill)" />
          <Area type="monotone" dataKey="applications" stroke="var(--secondary)" strokeWidth={2.5} fill="url(#appFill)" />
        </AreaChart></ResponsiveContainer> : <div className="dashboard-empty-state">Live enrolment totals are unavailable.</div>}</div>
      </Card>
      <Card className="chart-card faculty-card">
        <div className="card-header"><div><h2>Students by faculty</h2><p>Faculty totals are not exposed by the current report API</p></div></div>
        <div className="dashboard-empty-state">Faculty distribution unavailable — no illustrative totals shown.</div>
      </Card>
    </section>
    <section className="dashboard-grid dashboard-grid-operations">
      <Card className="priority-card">
        <div className="card-header dashboard-priority-header"><div><h2>Priority work</h2><p>Live operational queues require a dedicated queue API</p></div><label>Focus area<select value={priorityArea} onChange={(event) => { const value = event.target.value; if (isPriorityArea(value)) setPriorityArea(value) }}><option>All areas</option>{dashboardPrioritySources.map((source) => <option key={source.area}>{source.area}</option>)}</select></label></div>
        <div className="priority-list">{visiblePriorities.length ? visiblePriorities.map((item) => <Link className="priority-row" key={item.id} to={item.href}>
          <span className="priority-area">{item.area}</span><span className="priority-copy"><strong>{item.label}</strong><small>{item.detail}</small></span><Badge tone={badgeTone(item.status)}>{item.status}</Badge><ChevronRight size={16} className="priority-chevron" />
        </Link>) : <div className="dashboard-empty-state">No server-backed priority queue is available in this snapshot.</div>}</div>
      </Card>
      <Card className="platform-card">
        <div className="card-header"><div><h2>Platform oversight</h2><p>Live institution status</p></div><Database size={18} className="header-icon" /></div>
        <div className="platform-health-list">
          <div className="platform-health-row"><span><strong>Notifications queued</strong><small>Durable notification queue</small></span><b>{institutionReport?.queuedNotifications ?? '—'}</b><Badge tone={institutionReport ? 'info' : 'neutral'}>{institutionReport ? 'Live' : institutionReportLoading ? 'Loading' : 'Unavailable'}</Badge></div>
          <div className="platform-health-row"><span><strong>Failed notifications</strong><small>Delivery retry queue</small></span><b>{institutionReport?.failedNotifications ?? '—'}</b><Badge tone={!institutionReport ? 'neutral' : institutionReport.failedNotifications ? 'danger' : 'success'}>{!institutionReport ? institutionReportLoading ? 'Loading' : 'Unavailable' : institutionReport.failedNotifications ? 'Attention' : 'Healthy'}</Badge></div>
          <div className="platform-health-row"><span><strong>Application health</strong><small>Backend health endpoint</small></span><b>{systemHealthLoading ? '…' : systemHealth?.status ?? '—'}</b>
            <Badge tone={systemHealth?.status === 'UP' ? 'success' : systemHealth?.status === 'DOWN' || systemHealth?.status === 'OUT_OF_SERVICE' || systemHealthError ? 'danger' : 'neutral'}>
              {systemHealthLoading ? 'Checking' : systemHealth?.status ?? 'Unavailable'}
            </Badge></div>
        </div>
        {systemHealthError && <p className="dashboard-empty-state" role="alert">{systemHealthError}</p>}
        <Link className="platform-link" to="/administration">Open system administration <ChevronRight size={15} /></Link>
      </Card>
    </section>
    <section className="dashboard-grid dashboard-grid-bottom">
      <Card className="activity-card"><div className="card-header"><div><h2>Recent activity</h2><p>Server audit events</p></div><Link to="/administration/audit-log" className="ui-button ui-button-ghost ui-button-sm">View activity log <ExternalLink size={14} /></Link></div><div className="dashboard-empty-state">Open the audit log for authoritative recent activity.</div></Card>
      <Card className="quick-card"><div className="card-header"><div><h2>Quick links</h2><p>Common Super Administrator destinations</p></div><Zap size={18} className="quick-bolt" /></div><div className="quick-actions">
        <QuickAction label="Student records" href="/students" icon={UsersRound} />
        <QuickAction label="Application pipeline" href="/admissions/application-pipeline" icon={ClipboardList} />
        <QuickAction label="Reports & analytics" href="/reports" icon={Download} />
        <QuickAction label="Users & access" href="/users" icon={ShieldCheck} />
      </div></Card>
    </section>
  </>
}

function buildRoleWorkspace(role: RoleName, can: (permission: Permission) => boolean): RoleWorkspaceConfig {
  const permittedModules = [...navigationItems, ...adminNavigationItems]
    .filter((item) => item.href !== '/' && can(item.permission))
  const metrics = [
    { label: 'Assigned modules', value: `${permittedModules.length}`, detail: 'Available to this role', icon: UsersRound, tone: 'blue' as const },
  ]
  const queue = [{ label: 'Live work queue', status: 'Loading server totals' }]

  return {
    title: `${role} workspace`,
    description: 'A role-specific view built from live institution totals and the modules available to this permission profile.',
    metrics,
    queue,
    actions: permittedModules.slice(0, 6).map((item) => ({ label: `Open ${item.label}`, href: item.href, permission: item.permission, icon: item.icon })),
  }
}

function RoleDashboard({ role, config }: { role: RoleName; config: RoleWorkspaceConfig }) {
  const { can } = useAppContext()
  const actions = config.actions.filter((action) => can(action.permission))
  return <>
    <div className="role-banner"><div className="role-banner-icon"><ShieldCheck size={18} /></div><div><strong>{config.title}</strong><span><b>{role}</b> workspace · actor-owned metrics appear only when the server can verify their scope</span></div></div>
    <section className="stats-grid">{config.metrics.map((metric) => <KpiCard key={metric.label} {...metric} />)}</section>
    <section className="dashboard-grid dashboard-grid-bottom role-dashboard-grid">
      <Card className="activity-card"><div className="card-header"><div><h2>Role work queue</h2><p>Server-scoped work, not demo tasks</p></div><ShieldCheck size={18} className="header-icon" /></div>{config.queue.length ? <div className="role-dashboard-queue">{config.queue.map((item) => <div className="role-dashboard-queue-row" key={item.label}><span>{item.label}</span><strong>{item.status}</strong></div>)}</div> : <div className="dashboard-empty-state">{config.queueMessage ?? 'No role-scoped queue data is available yet.'}</div>}</Card>
      <Card className="quick-card"><div className="card-header"><div><h2>Role actions</h2><p>Available in this workspace</p></div><Zap size={18} className="quick-bolt" /></div>{actions.length ? <div className="quick-actions">{actions.map((action) => { const ActionIcon = action.icon; return <Link className="quick-action" key={action.href} to={action.href}><span className="quick-icon"><ActionIcon size={16} /></span><span>{action.label}</span><ChevronRight size={15} className="ms-auto" /></Link> })}</div> : <div className="dashboard-empty-state">{config.actionsMessage ?? 'No role actions are available yet.'}</div>}</Card>
    </section>
  </>
}

function QuickAction({ label, href, icon: Icon }: { label: string; href: string; icon: typeof Plus }) {
  return <Link className="quick-action" to={href}><span className="quick-icon"><Icon size={16} /></span><span>{label}</span><ChevronRight size={15} className="ms-auto" /></Link>
}