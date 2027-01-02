import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { ArrowRightLeft, CalendarDays, ClipboardList, HeartHandshake, LayoutDashboard, Pencil, Plus, RefreshCw, ShieldCheck } from 'lucide-react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiStudent,
  type ApiWelfareAppointment,
  type ApiWelfareAppointmentStatus,
  type ApiWelfareCase,
  type ApiWelfareCaseCategory,
  type ApiWelfareCaseStatus,
  type ApiWelfareFollowUp,
  type ApiWelfareFollowUpStatus,
  type ApiWelfareOverview,
  type ApiWelfarePriority,
  type ApiWelfareReferral,
  type ApiWelfareReferralStatus,
  type ApiWelfareStaff,
  type ApiWelfareStudentAppointment,
  type ApiWelfareStudentCase,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState, KpiCard, OverviewSkeleton, SortableTableHeader, TableRowActions, sortTableRows, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'

type WelfareSection = 'overview'|'cases'|'appointments'|'referrals'|'follow-up'
type Dialog =
  | { kind: 'case'; row?: ApiWelfareCase }
  | { kind: 'case-status'; row: ApiWelfareCase }
  | { kind: 'appointment'; caseRow?: ApiWelfareCase; row?: ApiWelfareAppointment }
  | { kind: 'referral'; caseRow?: ApiWelfareCase; row?: ApiWelfareReferral }
  | { kind: 'follow-up'; caseRow?: ApiWelfareCase; row?: ApiWelfareFollowUp }

const categoryOptions: ApiWelfareCaseCategory[] =
  ['ACADEMIC', 'FINANCIAL', 'HEALTH', 'COUNSELLING', 'DISABILITY', 'HOUSING', 'SAFETY', 'OTHER']
const priorityOptions: ApiWelfarePriority[] = ['LOW', 'NORMAL', 'HIGH', 'URGENT']
const caseStatusOptions: ApiWelfareCaseStatus[] = ['OPEN', 'IN_PROGRESS', 'ON_HOLD', 'RESOLVED', 'CLOSED']
const appointmentTypes = ['COUNSELLING', 'ADVISING', 'CHECK_IN', 'OTHER']
const welfareLinks: Array<{ key: WelfareSection; label: string; href: string; icon: typeof LayoutDashboard }> = [
  { key: 'overview', label: 'Overview', href: '/welfare', icon: LayoutDashboard },
  { key: 'cases', label: 'Support cases', href: '/welfare/cases', icon: HeartHandshake },
  { key: 'appointments', label: 'Appointments', href: '/welfare/appointments', icon: CalendarDays },
  { key: 'referrals', label: 'Referrals', href: '/welfare/referrals', icon: ArrowRightLeft },
  { key: 'follow-up', label: 'Follow-up tasks', href: '/welfare/follow-up', icon: ClipboardList },
]

function sectionFor(path: string): WelfareSection {
  if (path.endsWith('/cases')) return 'cases'
  if (path.endsWith('/appointments')) return 'appointments'
  if (path.endsWith('/referrals')) return 'referrals'
  if (path.endsWith('/follow-up')) return 'follow-up'
  return 'overview'
}

function errorText(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function display(value: string) {
  return value.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (letter) => letter.toUpperCase())
}

function StatusBadge({ status }: { status: string }) {
  const tone = ['IN_PROGRESS', 'RESOLVED', 'COMPLETED', 'ACCEPTED', 'CONFIRMED'].includes(status)
    ? 'success' : ['URGENT', 'HIGH', 'OPEN', 'REQUESTED', 'PENDING', 'ON_HOLD'].includes(status)
      ? 'warning' : ['CLOSED', 'CANCELLED', 'DECLINED', 'NO_SHOW'].includes(status) ? 'neutral' : 'info'
  return <Badge tone={tone}>{display(status)}</Badge>
}

function EmptyState({ children }: { children: ReactNode }) {
  return <EmptyNotice>{children}</EmptyNotice>
}

function FormError({ children }: { children: ReactNode }) {
  return <p className="scholarship-form-error" role="alert">{children}</p>
}

function toLocalDateTime(value?: string) {
  if (!value) return ''
  const date = new Date(value)
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
}

function toInstant(value: string) {
  return new Date(value).toISOString()
}

export function WelfareManagement() {
  const { can } = useAppContext()
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const section = sectionFor(pathname)
  const canManage = can('welfare.manage')
  const canAssigned = can('welfare.assigned')
  const [overview, setOverview] = useState<ApiWelfareOverview | null>(null)
  const [cases, setCases] = useState<ApiWelfareCase[]>([])
  const [appointments, setAppointments] = useState<ApiWelfareAppointment[]>([])
  const [referrals, setReferrals] = useState<ApiWelfareReferral[]>([])
  const [followUps, setFollowUps] = useState<ApiWelfareFollowUp[]>([])
  const [staff, setStaff] = useState<ApiWelfareStaff[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [dialog, setDialog] = useState<Dialog | null>(null)

  useEffect(() => {
    if (!can('welfare.view')) return
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.welfareOverview(),
      admissionsApi.welfareCases(),
      admissionsApi.welfareAppointments(),
      admissionsApi.welfareReferrals(),
      admissionsApi.welfareFollowUps(),
      canManage ? admissionsApi.welfareStaffOptions() : Promise.resolve([]),
    ]).then(([overviewRow, caseRows, appointmentRows, referralRows, followUpRows, staffRows]) => {
      if (!active) return
      setOverview(overviewRow)
      setCases(caseRows)
      setAppointments(appointmentRows)
      setReferrals(referralRows)
      setFollowUps(followUpRows)
      setStaff(staffRows)
    }).catch((caught) => {
      if (active) setError(errorText(caught, 'Confidential welfare records could not be loaded.'))
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, canManage, reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)
  const updateCase = (row: ApiWelfareCase) => {
    setCases((current) => [row, ...current.filter((item) => item.id !== row.id)])
    setDialog(null)
    refresh()
  }
  const saveAppointment = (row: ApiWelfareAppointment) => {
    setAppointments((current) => [row, ...current.filter((item) => item.id !== row.id)])
    setDialog(null)
    refresh()
  }
  const saveReferral = (row: ApiWelfareReferral) => {
    setReferrals((current) => [row, ...current.filter((item) => item.id !== row.id)])
    setDialog(null)
    refresh()
  }
  const saveFollowUp = (row: ApiWelfareFollowUp) => {
    setFollowUps((current) => [row, ...current.filter((item) => item.id !== row.id)])
    setDialog(null)
    refresh()
  }

  if (!can('welfare.view')) {
    return <Card className="permission-empty"><h2>Permission required</h2>
      <p>Your role does not have access to confidential student welfare records.</p></Card>
  }

  return <div className="welfare-workspace module-workspace">
    <div className="module-toolbar">
      <nav className="staff-workspace-nav scholarship-tabs" aria-label="Welfare sections">
        {welfareLinks.map(({ key, label, href, icon: Icon }) => <Link key={key} className={section === key ? 'active' : ''} to={href}><Icon size={15} />{label}</Link>)}
      </nav>
      <div className="toolbar-actions">
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
        {canManage && section === 'cases' && <Button type="button" size="sm" onClick={() => setDialog({ kind: 'case' })}>
          <Plus size={14} /> Open welfare case</Button>}
      </div>
    </div>
    {loading ? section === 'overview' ? <OverviewSkeleton label="Loading welfare overview" /> : <Card><ContentSkeleton label="Loading confidential welfare records" /></Card> :
      error ? <ErrorState title="Welfare records unavailable" description={error} onRetry={refresh} /> :
      section === 'overview' ? <WelfareOverview overview={overview} cases={cases} appointments={appointments}
        referrals={referrals} followUps={followUps} onNavigate={navigate} /> :
      section === 'cases' ? <WelfareCasesTable cases={cases} canManage={canManage} canAssigned={canAssigned}
        onEdit={(row) => setDialog({ kind: 'case', row })}
        onStatus={(row) => setDialog({ kind: 'case-status', row })}
        onAppointment={(row) => setDialog({ kind: 'appointment', caseRow: row })}
        onReferral={(row) => setDialog({ kind: 'referral', caseRow: row })}
        onFollowUp={(row) => setDialog({ kind: 'follow-up', caseRow: row })} /> :
      section === 'appointments' ? <AppointmentsTable rows={appointments} canEdit={canManage || canAssigned}
        onCreate={() => setDialog({ kind: 'appointment' })}
        onEdit={(row) => setDialog({ kind: 'appointment', row })} /> :
      section === 'referrals' ? <ReferralsTable rows={referrals} canEdit={canManage || canAssigned}
        onCreate={() => setDialog({ kind: 'referral' })}
        onEdit={(row) => setDialog({ kind: 'referral', row })} /> :
      <FollowUpsTable rows={followUps} canEdit={canManage || canAssigned}
        onCreate={() => setDialog({ kind: 'follow-up' })}
        onEdit={(row) => setDialog({ kind: 'follow-up', row })} />}

    {dialog?.kind === 'case' && <CaseDialog row={dialog.row} staff={staff} canManage={canManage}
      onClose={() => setDialog(null)} onSaved={updateCase} />}
    {dialog?.kind === 'case-status' && <CaseStatusDialog row={dialog.row}
      onClose={() => setDialog(null)} onSaved={updateCase} />}
    {dialog?.kind === 'appointment' && <AppointmentDialog row={dialog.row} caseRow={dialog.caseRow}
      cases={cases} staff={staff} canManage={canManage} onClose={() => setDialog(null)} onSaved={saveAppointment} />}
    {dialog?.kind === 'referral' && <ReferralDialog row={dialog.row} caseRow={dialog.caseRow}
      cases={cases} onClose={() => setDialog(null)} onSaved={saveReferral} />}
    {dialog?.kind === 'follow-up' && <FollowUpDialog row={dialog.row} caseRow={dialog.caseRow}
      cases={cases} staff={staff} canManage={canManage} onClose={() => setDialog(null)} onSaved={saveFollowUp} />}
  </div>
}

function WelfareOverview({ overview, cases, appointments, referrals, followUps, onNavigate }: {
  overview: ApiWelfareOverview | null; cases: ApiWelfareCase[]; appointments: ApiWelfareAppointment[]
  referrals: ApiWelfareReferral[]; followUps: ApiWelfareFollowUp[]
  onNavigate: (path: string) => void
}) {
  const now = new Date()
  const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
  const overdueFollowUps = followUps.filter((row) => row.status === 'OPEN' && row.dueOn !== null && row.dueOn < today).length
  const metrics = [
    { label: 'Open cases', value: overview?.openCases ?? 0, detail: 'Confidential active cases', icon: HeartHandshake, tone: 'blue' as const },
    { label: 'Urgent cases', value: overview?.urgentCases ?? 0, detail: 'Require priority attention', icon: ShieldCheck, tone: 'amber' as const },
    { label: 'Upcoming appointments', value: overview?.upcomingAppointments ?? 0, detail: 'Requested or confirmed', icon: CalendarDays, tone: 'teal' as const },
    { label: 'Pending referrals', value: overview?.pendingReferrals ?? 0, detail: 'Awaiting service follow-up', icon: ArrowRightLeft, tone: 'purple' as const },
    { label: 'Open follow-ups', value: overview?.openFollowUps ?? 0, detail: 'Assigned support tasks', icon: ClipboardList, tone: 'blue' as const },
    { label: 'Overdue follow-ups', value: overdueFollowUps, detail: 'Open tasks past their due date', icon: CalendarDays, tone: overdueFollowUps ? 'amber' as const : 'teal' as const },
  ]
  return <>
    <div className="stats-grid module-kpi-strip welfare-metrics">{metrics.map((metric) =>
      <KpiCard key={metric.label} {...metric} value={String(metric.value)} />)}</div>
    <div className="welfare-overview-grid">
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Case queue</h4><p>Confidential records visible to your role and assignments.</p></div></div>
        {cases.length ? <div className="welfare-case-queue">{cases.slice(0, 6).map((row) => <div key={row.id} className="welfare-case-queue-item">
          <div><strong>{row.title}</strong><small>{row.reference} · {row.studentName} · {display(row.category)}</small></div>
          <StatusBadge status={row.priority} /><StatusBadge status={row.status} />
        </div>)}</div> : <EmptyState>No welfare cases are currently in your access scope.</EmptyState>}
        <Button type="button" size="sm" variant="outline" onClick={() => onNavigate('/welfare/cases')}>Open case queue</Button>
      </Card>
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Upcoming meetings</h4><p>Requests and confirmed support appointments.</p></div></div>
        {appointments.filter((row) => ['REQUESTED', 'CONFIRMED'].includes(row.status)).slice(0, 5).length ?
          <div className="welfare-case-queue">{appointments.filter((row) => ['REQUESTED', 'CONFIRMED'].includes(row.status)).slice(0, 5).map((row) =>
            <div key={row.id} className="welfare-case-queue-item"><div><strong>{row.studentName} · {display(row.appointmentType)}</strong>
              <small>{row.caseReference} · {new Date(row.startsAt).toLocaleString()}</small></div><StatusBadge status={row.status} /></div>)}</div>
          : <EmptyState>No upcoming appointments in your access scope.</EmptyState>}
        <Button type="button" size="sm" variant="outline" onClick={() => onNavigate('/welfare/appointments')}>Open appointments</Button>
      </Card>
    </div>
    <div className="welfare-overview-grid">
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Referral activity</h4><p>Referrals to internal and external support services.</p></div></div>
        {referrals.length ? <div className="welfare-compact-list">{referrals.slice(0, 5).map((row) =>
          <div key={row.id}><strong>{row.serviceName}</strong><small>{row.caseReference} · {row.studentName}</small><StatusBadge status={row.status} /></div>)}</div>
          : <EmptyState>No referrals in your access scope.</EmptyState>}
      </Card>
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Follow-up tasks</h4><p>Assigned welfare actions and due dates.</p></div></div>
        {followUps.length ? <div className="welfare-compact-list">{followUps.slice(0, 5).map((row) =>
          <div key={row.id}><strong>{row.title}</strong><small>{row.caseReference} · {row.studentName} · {row.dueOn ?? 'No due date'}</small><StatusBadge status={row.status} /></div>)}</div>
          : <EmptyState>No follow-up tasks in your access scope.</EmptyState>}
      </Card>
    </div>
  </>
}

function WelfareCasesTable({ cases, canManage, canAssigned, onEdit, onStatus, onAppointment, onReferral, onFollowUp }: {
  cases: ApiWelfareCase[]; canManage: boolean; canAssigned: boolean
  onEdit: (row: ApiWelfareCase) => void; onStatus: (row: ApiWelfareCase) => void
  onAppointment: (row: ApiWelfareCase) => void; onReferral: (row: ApiWelfareCase) => void
  onFollowUp: (row: ApiWelfareCase) => void
}) {
  const [sortKey, setSortKey] = useState<'studentName' | 'title' | 'priority' | 'assignedStaffName' | 'status' | 'updatedAt'>('studentName')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedCases = sortTableRows(cases, (row) => row[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Confidential support cases</h4>
    <p>Access is limited to welfare managers and support workers assigned to each case.</p></div></div>
    {cases.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Student / reference" sortKey="studentName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Case summary" sortKey="title" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Priority" sortKey="priority" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Assigned support" sortKey="assignedStaffName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Last updated" sortKey="updatedAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Actions</th>
    </tr></thead><tbody>{sortedCases.map((row) => <tr key={row.id}>
      <td><strong>{row.studentName}</strong><small>{row.studentNumber} · {row.reference}</small></td>
      <td className="welfare-case-summary"><strong>{row.title}</strong><small>{display(row.category)} · {row.studentDescription}</small></td>
      <td><StatusBadge status={row.priority} /></td><td>{row.assignedStaffName ?? 'Unassigned'}</td>
      <td><StatusBadge status={row.status} /></td><td>{new Date(row.updatedAt).toLocaleDateString()}</td>
      <td><TableRowActions actions={[
        ...((canManage || canAssigned) && row.status !== 'CLOSED' ? [{ label: 'Change case status', icon: ShieldCheck, onClick: () => onStatus(row) }] : []),
        ...(canManage && row.status !== 'CLOSED' ? [{ label: 'Edit case', icon: Pencil, onClick: () => onEdit(row) }] : []),
        ...((canManage || canAssigned) && !['RESOLVED', 'CLOSED'].includes(row.status) ? [
          { label: 'Schedule appointment', icon: CalendarDays, onClick: () => onAppointment(row) },
          { label: 'Create referral', icon: ArrowRightLeft, onClick: () => onReferral(row) },
          { label: 'Add follow-up', icon: ClipboardList, onClick: () => onFollowUp(row) },
        ] : []),
      ]} /></td>
    </tr>)}</tbody></table></div> : <EmptyState>No cases match your assignments.</EmptyState>}
  </Card>
}

function AppointmentsTable({ rows, canEdit, onCreate, onEdit }: {
  rows: ApiWelfareAppointment[]; canEdit: boolean
  onCreate: () => void; onEdit: (row: ApiWelfareAppointment) => void
}) {
  const [sortKey, setSortKey] = useState<'studentName' | 'appointmentType' | 'startsAt' | 'endsAt' | 'staffName' | 'status'>('startsAt')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedRows = sortTableRows(rows, (row) => row[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Support appointments</h4><p>Requests, scheduled consultations, and completion records.</p></div>
    {canEdit && <Button type="button" size="sm" onClick={onCreate}><Plus size={14} /> Schedule</Button>}</div>
    {rows.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Student / case" sortKey="studentName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Appointment" sortKey="appointmentType" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Start" sortKey="startsAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="End" sortKey="endsAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Assigned staff" sortKey="staffName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Student note</th><th />
    </tr></thead><tbody>{sortedRows.map((row) => <tr key={row.id}>
      <td><strong>{row.studentName}</strong><small>{row.studentNumber} · {row.caseReference}</small></td>
      <td>{display(row.appointmentType)}</td><td>{new Date(row.startsAt).toLocaleString()}</td><td>{new Date(row.endsAt).toLocaleString()}</td>
      <td>{row.staffName ?? 'Awaiting assignment'}</td><td><StatusBadge status={row.status} /></td>
      <td className="welfare-case-summary">{row.studentNote || '—'}</td>
      <td>{canEdit && !['COMPLETED', 'CANCELLED', 'NO_SHOW'].includes(row.status) &&
        <TableRowActions actions={[{ label: 'Update appointment', icon: Pencil, onClick: () => onEdit(row) }]} />}</td>
    </tr>)}</tbody></table></div> : <EmptyState>No support appointments in your access scope.</EmptyState>}
  </Card>
}

function ReferralsTable({ rows, canEdit, onCreate, onEdit }: {
  rows: ApiWelfareReferral[]; canEdit: boolean
  onCreate: () => void; onEdit: (row: ApiWelfareReferral) => void
}) {
  const [sortKey, setSortKey] = useState<'studentName' | 'serviceName' | 'reason' | 'status' | 'createdAt'>('createdAt')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('descending')
  const sortedRows = sortTableRows(rows, (row) => row[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection(nextKey === 'createdAt' ? 'descending' : 'ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Support referrals</h4>
    <p>Referral status and internal outcome notes.</p></div>{canEdit && <Button type="button" size="sm" onClick={onCreate}><Plus size={14} /> New referral</Button>}</div>
    {rows.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Student / case" sortKey="studentName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Service" sortKey="serviceName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Referral reason" sortKey="reason" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Outcome note</th>
      <SortableTableHeader label="Created" sortKey="createdAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th />
    </tr></thead><tbody>{sortedRows.map((row) => <tr key={row.id}>
      <td><strong>{row.studentName}</strong><small>{row.studentNumber} · {row.caseReference}</small></td>
      <td>{row.serviceName}</td><td className="welfare-case-summary">{row.reason}</td><td><StatusBadge status={row.status} /></td>
      <td className="welfare-case-summary">{row.resolutionNote || '—'}</td><td>{new Date(row.createdAt).toLocaleDateString()}</td>
      <td>{canEdit && !['COMPLETED', 'DECLINED', 'CANCELLED'].includes(row.status) &&
        <TableRowActions actions={[{ label: 'Update referral', icon: Pencil, onClick: () => onEdit(row) }]} />}</td>
    </tr>)}</tbody></table></div> : <EmptyState>No referrals have been created in your access scope.</EmptyState>}
  </Card>
}

function FollowUpsTable({ rows, canEdit, onCreate, onEdit }: {
  rows: ApiWelfareFollowUp[]; canEdit: boolean
  onCreate: () => void; onEdit: (row: ApiWelfareFollowUp) => void
}) {
  const [sortKey, setSortKey] = useState<'studentName' | 'title' | 'dueOn' | 'assignedStaffName' | 'status'>('dueOn')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedRows = sortTableRows(rows, (row) => row[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Follow-up tasks</h4>
    <p>Work assigned to welfare staff and linked to a confidential support case.</p></div>
    {canEdit && <Button type="button" size="sm" onClick={onCreate}><Plus size={14} /> New follow-up</Button>}</div>
    {rows.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Student / case" sortKey="studentName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Task" sortKey="title" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Due" sortKey="dueOn" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Assigned staff" sortKey="assignedStaffName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Completion note</th><th />
    </tr></thead><tbody>{sortedRows.map((row) => <tr key={row.id}>
      <td><strong>{row.studentName}</strong><small>{row.studentNumber} · {row.caseReference}</small></td>
      <td className="welfare-case-summary"><strong>{row.title}</strong><small>{row.description}</small></td>
      <td>{row.dueOn ?? '—'}</td><td>{row.assignedStaffName}</td><td><StatusBadge status={row.status} /></td>
      <td className="welfare-case-summary">{row.completionNote || '—'}</td>
      <td>{canEdit && row.status === 'OPEN' && <TableRowActions actions={[{ label: 'Update follow-up', icon: Pencil, onClick: () => onEdit(row) }]} />}</td>
    </tr>)}</tbody></table></div> : <EmptyState>No follow-up tasks are assigned in your access scope.</EmptyState>}
  </Card>
}

function CaseDialog({ row, staff, canManage, onClose, onSaved }: {
  row?: ApiWelfareCase; staff: ApiWelfareStaff[]; canManage: boolean; onClose: () => void
  onSaved: (row: ApiWelfareCase) => void
}) {
  const [students, setStudents] = useState<ApiStudent[]>([])
  const [query, setQuery] = useState(row?.studentNumber ?? '')
  const [studentId, setStudentId] = useState(row?.studentId ?? '')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  useEffect(() => {
    if (!canManage || row) return
    let active = true
    const timer = window.setTimeout(() => {
      void admissionsApi.students(query, 'ACTIVE', 0, 25).then((page) => {
        if (active) setStudents(page.content)
      }).catch((caught) => {
        if (active) setError(errorText(caught, 'Active student options could not be loaded.'))
      })
    }, 180)
    return () => { active = false; window.clearTimeout(timer) }
  }, [canManage, query, row])
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      const payload = {
        studentId, title: String(form.get('title')).trim(),
        category: String(form.get('category')) as ApiWelfareCaseCategory,
        priority: String(form.get('priority')) as ApiWelfarePriority,
        studentDescription: String(form.get('studentDescription')).trim(),
        internalNotes: String(form.get('internalNotes')).trim(),
        assignedStaffId: String(form.get('assignedStaffId') || '') || null,
      }
      const saved = row ? await admissionsApi.updateWelfareCase(row.id, payload)
        : await admissionsApi.createWelfareCase(payload)
      toast.success(row ? 'Welfare case updated.' : 'Confidential welfare case opened.')
      onSaved(saved)
    } catch (caught) { setError(errorText(caught, 'Welfare case could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={row ? 'Update welfare case' : 'Open confidential welfare case'}
    description="Case content is visible only to welfare staff and support workers assigned to this case."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="welfare-case-form" disabled={!studentId} loading={busy}>Save case</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="welfare-case-form" onSubmit={(event) => void submit(event)}>
      {row ? <label className="modal-form-wide">Student<input readOnly value={`${row.studentNumber} · ${row.studentName}`} /></label> :
        <><label className="modal-form-wide">Search active students<input value={query} onChange={(event) => {
          setQuery(event.target.value); setStudentId('')
        }} placeholder="Name or student number" autoComplete="off" /></label>
          <label className="modal-form-wide">Student<select value={studentId} onChange={(event) => setStudentId(event.target.value)} required>
            <option value="">Select an active student</option>{students.map((student) =>
              <option key={student.id} value={student.id}>{student.studentNumber} · {student.firstName} {student.lastName}</option>)}
          </select></label></>}
      <label className="modal-form-wide">Case title<input name="title" required maxLength={180} defaultValue={row?.title ?? ''} /></label>
      <label>Category<select name="category" defaultValue={row?.category ?? 'OTHER'}>
        {categoryOptions.map((option) => <option key={option} value={option}>{display(option)}</option>)}
      </select></label>
      <label>Priority<select name="priority" defaultValue={row?.priority ?? 'NORMAL'}>
        {priorityOptions.map((option) => <option key={option} value={option}>{display(option)}</option>)}
      </select></label>
      <label className="modal-form-wide">Student concern description<textarea name="studentDescription" rows={4} required maxLength={3000} defaultValue={row?.studentDescription ?? ''} /></label>
      <label className="modal-form-wide">Confidential staff notes<textarea name="internalNotes" rows={4} maxLength={6000} defaultValue={row?.internalNotes ?? ''} /></label>
      <label className="modal-form-wide">Assigned support worker<select name="assignedStaffId" defaultValue={row?.assignedStaffId ?? ''}>
        <option value="">Unassigned</option>{staff.map((person) => <option key={person.id} value={person.id}>
          {person.name} · {person.employeeNumber} · {person.jobTitle}</option>)}
      </select></label>
    </form>
  </ModalShell>
}

function CaseStatusDialog({ row, onClose, onSaved }: {
  row: ApiWelfareCase; onClose: () => void; onSaved: (row: ApiWelfareCase) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [status, setStatus] = useState<ApiWelfareCaseStatus>(row.status)
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      const updated = await admissionsApi.changeWelfareCaseStatus(row.id,
        String(form.get('status')) as ApiWelfareCaseStatus, String(form.get('resolutionNote')).trim())
      toast.success('Welfare case status updated.')
      onSaved(updated)
    } catch (caught) { setError(errorText(caught, 'Welfare case status could not be updated.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={`Update ${row.reference}`} description={row.title}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="welfare-case-status-form" loading={busy}>Update status</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="welfare-case-status-form" onSubmit={(event) => void submit(event)}>
      <label>Case status<select name="status" value={status} onChange={(event) => setStatus(event.target.value as ApiWelfareCaseStatus)}>
        {caseStatusOptions.filter((status) => status !== 'CLOSED' || row.status === 'RESOLVED')
          .map((status) => <option key={status} value={status}>{display(status)}</option>)}
      </select></label>
      <label className="modal-form-wide">Resolution note{status === 'RESOLVED' && ' (required)'}<textarea name="resolutionNote" rows={3} maxLength={1200} required={status === 'RESOLVED'} defaultValue={row.resolutionNote ?? ''} /></label>
    </form>
  </ModalShell>
}

function AppointmentDialog({ row, caseRow, cases, staff, canManage, onClose, onSaved }: {
  row?: ApiWelfareAppointment; caseRow?: ApiWelfareCase; cases: ApiWelfareCase[]
  staff: ApiWelfareStaff[]; canManage: boolean; onClose: () => void
  onSaved: (row: ApiWelfareAppointment) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [selectedCase, setSelectedCase] = useState(caseRow?.id ?? row?.caseId ?? '')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      const startsAt = toInstant(String(form.get('startsAt')))
      const endsAt = toInstant(String(form.get('endsAt')))
      const staffAccountId = String(form.get('staffAccountId') || '') || null
      if (row) {
        const saved = await admissionsApi.updateWelfareAppointment(row.id, {
          startsAt, endsAt, staffAccountId,
          status: String(form.get('status')) as ApiWelfareAppointmentStatus,
          staffNote: String(form.get('staffNote')).trim(),
        })
        toast.success('Appointment updated.')
        onSaved(saved)
      } else {
        const saved = await admissionsApi.createWelfareAppointment(selectedCase, {
          appointmentType: String(form.get('appointmentType')),
          startsAt, endsAt, staffAccountId,
          studentNote: String(form.get('studentNote')).trim(),
        })
        toast.success('Support appointment scheduled.')
        onSaved(saved)
      }
    } catch (caught) { setError(errorText(caught, 'Appointment could not be saved.')) }
    finally { setBusy(false) }
  }
  const editableStatuses: ApiWelfareAppointmentStatus[] = row?.status === 'REQUESTED'
    ? ['REQUESTED', 'CONFIRMED', 'CANCELLED']
    : ['CONFIRMED', 'COMPLETED', 'CANCELLED', 'NO_SHOW']
  return <ModalShell title={row ? 'Update support appointment' : 'Schedule support appointment'}
    description={row ? `${row.caseReference} · ${row.studentName}` : 'Schedule a confidential meeting for an accessible welfare case.'}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="welfare-appointment-form" disabled={!row && !selectedCase} loading={busy}>Save appointment</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="welfare-appointment-form" onSubmit={(event) => void submit(event)}>
      {row ? <label className="modal-form-wide">Appointment type<input readOnly value={display(row.appointmentType)} /></label> :
        <><label className="modal-form-wide">Case<select value={selectedCase} onChange={(event) => setSelectedCase(event.target.value)} required>
          <option value="">Select a support case</option>{cases.filter((item) => !['RESOLVED', 'CLOSED'].includes(item.status)).map((item) =>
            <option key={item.id} value={item.id}>{item.reference} · {item.studentName} · {item.title}</option>)}
        </select></label>
        <label>Appointment type<select name="appointmentType" defaultValue="COUNSELLING">
          {appointmentTypes.map((type) => <option key={type} value={type}>{display(type)}</option>)}
        </select></label></>}
      <label>Starts<input name="startsAt" type="datetime-local" required defaultValue={toLocalDateTime(row?.startsAt)} /></label>
      <label>Ends<input name="endsAt" type="datetime-local" required defaultValue={toLocalDateTime(row?.endsAt)} /></label>
      {canManage && <label className="modal-form-wide">Counsellor / support worker<select name="staffAccountId" defaultValue={row?.staffAccountId ?? ''}>
        <option value="">Awaiting assignment</option>{staff.map((person) => <option key={person.id} value={person.id}>{person.name} · {person.jobTitle}</option>)}
      </select></label>}
      {row ? <><label>Status<select name="status" defaultValue={row.status}>
        {editableStatuses.map((status) => <option key={status} value={status}>{display(status)}</option>)}
      </select></label><label className="modal-form-wide">Internal staff note<textarea name="staffNote" rows={3} maxLength={1000} defaultValue={row.staffNote} /></label></> :
        <label className="modal-form-wide">Student scheduling note<textarea name="studentNote" rows={3} maxLength={1000} /></label>}
    </form>
  </ModalShell>
}

function ReferralDialog({ row, caseRow, cases, onClose, onSaved }: {
  row?: ApiWelfareReferral; caseRow?: ApiWelfareCase; cases: ApiWelfareCase[]
  onClose: () => void; onSaved: (row: ApiWelfareReferral) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [selectedCase, setSelectedCase] = useState(caseRow?.id ?? row?.caseId ?? '')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      if (row) {
        const saved = await admissionsApi.updateWelfareReferral(row.id,
          String(form.get('status')) as ApiWelfareReferralStatus, String(form.get('resolutionNote')).trim())
        toast.success('Referral status updated.')
        onSaved(saved)
      } else {
        const saved = await admissionsApi.createWelfareReferral(selectedCase, {
          serviceName: String(form.get('serviceName')).trim(), reason: String(form.get('reason')).trim(),
        })
        toast.success('Support referral created.')
        onSaved(saved)
      }
    } catch (caught) { setError(errorText(caught, 'Referral could not be saved.')) }
    finally { setBusy(false) }
  }
  const statuses: ApiWelfareReferralStatus[] = row?.status === 'ACCEPTED'
    ? ['ACCEPTED', 'COMPLETED', 'CANCELLED'] : ['PENDING', 'ACCEPTED', 'DECLINED', 'CANCELLED']
  return <ModalShell title={row ? 'Update support referral' : 'Create support referral'}
    description={row ? `${row.caseReference} · ${row.studentName} · ${row.serviceName}` : 'Record an authorized referral to an internal or external support service.'}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="welfare-referral-form" disabled={!row && !selectedCase} loading={busy}>{row ? 'Update referral' : 'Create referral'}</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="welfare-referral-form" onSubmit={(event) => void submit(event)}>
      {row ? <label className="modal-form-wide">Referral reason<textarea readOnly rows={3} value={row.reason} /></label> :
        <><label className="modal-form-wide">Case<select value={selectedCase} onChange={(event) => setSelectedCase(event.target.value)} required>
          <option value="">Select a support case</option>{cases.filter((item) => !['RESOLVED', 'CLOSED'].includes(item.status)).map((item) =>
            <option key={item.id} value={item.id}>{item.reference} · {item.studentName} · {item.title}</option>)}
        </select></label>
        <label className="modal-form-wide">Service / organization<input name="serviceName" required maxLength={160} /></label>
        <label className="modal-form-wide">Referral reason<textarea name="reason" required rows={4} maxLength={1200} /></label></>}
      {row && <><label>Status<select name="status" defaultValue={row.status}>
        {statuses.map((status) => <option key={status} value={status}>{display(status)}</option>)}
      </select></label><label className="modal-form-wide">Outcome note<textarea name="resolutionNote" rows={3} maxLength={1200} defaultValue={row.resolutionNote} /></label></>}
    </form>
  </ModalShell>
}

function FollowUpDialog({ row, caseRow, cases, staff, canManage, onClose, onSaved }: {
  row?: ApiWelfareFollowUp; caseRow?: ApiWelfareCase; cases: ApiWelfareCase[]
  staff: ApiWelfareStaff[]; canManage: boolean; onClose: () => void
  onSaved: (row: ApiWelfareFollowUp) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [selectedCase, setSelectedCase] = useState(caseRow?.id ?? row?.caseId ?? '')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      if (row) {
        const saved = await admissionsApi.updateWelfareFollowUp(row.id,
          String(form.get('status')) as ApiWelfareFollowUpStatus, String(form.get('completionNote')).trim())
        toast.success('Follow-up task updated.')
        onSaved(saved)
      } else {
        const dueOn = String(form.get('dueOn')).trim()
        const assignedStaffId = String(form.get('assignedStaffId') || '')
        const saved = await admissionsApi.createWelfareFollowUp(selectedCase, {
          title: String(form.get('title')).trim(), description: String(form.get('description')).trim(),
          ...(dueOn ? { dueOn } : {}), ...(assignedStaffId ? { assignedStaffId } : {}),
        })
        toast.success('Follow-up task created.')
        onSaved(saved)
      }
    } catch (caught) { setError(errorText(caught, 'Follow-up task could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={row ? 'Update follow-up task' : 'Create follow-up task'}
    description={row ? `${row.caseReference} · ${row.studentName}` : 'Assign a confidential follow-up to a case support worker.'}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="welfare-followup-form" disabled={!row && !selectedCase} loading={busy}>{row ? 'Update task' : 'Create task'}</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="welfare-followup-form" onSubmit={(event) => void submit(event)}>
      {row ? <><label className="modal-form-wide">Task<input readOnly value={row.title} /></label>
        <label>Status<select name="status" defaultValue="COMPLETED"><option value="COMPLETED">Complete</option>
          {canManage && <option value="CANCELLED">Cancel task</option>}</select></label>
        <label className="modal-form-wide">Completion note<textarea name="completionNote" required rows={3} maxLength={1200} /></label></> :
        <><label className="modal-form-wide">Case<select value={selectedCase} onChange={(event) => setSelectedCase(event.target.value)} required>
          <option value="">Select a support case</option>{cases.filter((item) => !['RESOLVED', 'CLOSED'].includes(item.status)).map((item) =>
            <option key={item.id} value={item.id}>{item.reference} · {item.studentName} · {item.title}</option>)}
        </select></label>
        <label className="modal-form-wide">Task title<input name="title" required maxLength={180} /></label>
        <label className="modal-form-wide">Follow-up details<textarea name="description" rows={3} required maxLength={1200} /></label>
        <label>Due date<input name="dueOn" type="date" /></label>
        {canManage && <label>Assigned worker<select name="assignedStaffId" required defaultValue="">
          <option value="" disabled>Select staff</option>{staff.map((person) => <option key={person.id} value={person.id}>{person.name} · {person.jobTitle}</option>)}
        </select></label>}
        </>}
    </form>
  </ModalShell>
}

export function StudentWelfarePage() {
  const { can } = useAppContext()
  const canSubmit = can('student:self:welfare:write')
  const [cases, setCases] = useState<ApiWelfareStudentCase[]>([])
  const [appointments, setAppointments] = useState<ApiWelfareStudentAppointment[]>([])
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    if (!can('student:self:read')) return
    let active = true
    setLoading(true); setError('')
    void admissionsApi.studentWelfareCases().then(async (rows) => {
      const meetingLists = await Promise.all(rows.map((row) => admissionsApi.studentWelfareAppointments(row.id)))
      if (!active) return
      setCases(rows)
      setAppointments(meetingLists.flat())
    }).catch((caught) => {
      if (active) setError(errorText(caught, 'Your welfare requests could not be loaded.'))
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, reloadKey])

  if (!can('student:self:read')) {
    return <Card className="permission-empty"><h2>Student access required</h2>
      <p>Sign in with a student account to access confidential welfare requests.</p></Card>
  }

  const submitCase = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.createStudentWelfareCase({
        title: String(form.get('title')).trim(),
        category: String(form.get('category')) as ApiWelfareCaseCategory,
        description: String(form.get('description')).trim(),
      })
      setCases((current) => [row, ...current])
      formElement.reset()
      toast.success('Your confidential support request has been submitted.')
    } catch (caught) { setError(errorText(caught, 'Your welfare request could not be submitted.')) }
    finally { setBusy(false) }
  }
  const submitAppointment = async (event: FormEvent<HTMLFormElement>, caseId: string) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const formElement = event.currentTarget
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.requestStudentWelfareAppointment(caseId, {
        appointmentType: String(form.get('appointmentType')),
        startsAt: toInstant(String(form.get('startsAt'))), endsAt: toInstant(String(form.get('endsAt'))),
        studentNote: String(form.get('studentNote')).trim(),
      })
      setAppointments((current) => [row, ...current.filter((item) => item.id !== row.id)])
      formElement.reset()
      toast.success('Appointment request submitted.')
    } catch (caught) { setError(errorText(caught, 'Appointment request could not be submitted.')) }
    finally { setBusy(false) }
  }
  const activeCases = cases.filter((row) => !['RESOLVED', 'CLOSED'].includes(row.status))

  return <div className="student-welfare-workspace module-workspace">
    <div className="module-toolbar"><div><h2>My welfare support</h2>
      <span>Your requests and appointment details are private to you and authorized welfare staff.</span></div>
      <Button type="button" size="sm" variant="outline" disabled={loading} onClick={() => setReloadKey((key) => key + 1)}>
        <RefreshCw size={14} /> Refresh</Button>
    </div>
    {loading ? <Card><ContentSkeleton label="Loading your confidential requests" /></Card> :
      error ? <ErrorState title="Welfare requests unavailable" description={error} onRetry={() => setReloadKey((key) => key + 1)} /> : <>
      {canSubmit && <Card className="module-table-card"><div className="table-card-head"><div><h4>Request student support</h4>
        <p>Describe the support you need. Only authorized welfare staff can see your submission.</p></div></div>
        <form className="student-welfare-form" onSubmit={(event) => void submitCase(event)}>
          <label>Case title<input name="title" required maxLength={180} placeholder="Briefly name the support request" /></label>
          <label>Support category<select name="category" defaultValue="OTHER">
            {categoryOptions.map((category) => <option key={category} value={category}>{display(category)}</option>)}
          </select></label>
          <label className="student-welfare-wide">What support do you need?<textarea name="description" rows={4} required maxLength={3000} /></label>
          <Button type="submit" disabled={busy} loading={busy}>Submit confidential request</Button>
        </form>
      </Card>}
      {cases.length ? <div className="student-welfare-cases">{cases.map((row) => <Card className="student-welfare-case" key={row.id}>
        <div className="student-welfare-case-head"><div><strong>{row.title}</strong><small>{row.reference} · {display(row.category)} · Submitted {new Date(row.createdAt).toLocaleDateString()}</small></div>
          <StatusBadge status={row.status} /></div>
        <p>{row.description}</p>
        <div className="student-welfare-appointments"><strong>Appointments</strong>
          {appointments.filter((appointment) => appointment.caseId === row.id).length ?
            appointments.filter((appointment) => appointment.caseId === row.id).map((appointment) => <div key={appointment.id}>
              <span>{display(appointment.appointmentType)} · {new Date(appointment.startsAt).toLocaleString()} – {new Date(appointment.endsAt).toLocaleTimeString()}</span>
              <StatusBadge status={appointment.status} /><small>{appointment.staffName ?? 'Counsellor to be assigned'}</small>
            </div>) : <EmptyNotice>No appointment requests yet.</EmptyNotice>}
        </div>
        {canSubmit && !['RESOLVED', 'CLOSED'].includes(row.status) && <form className="student-welfare-form student-welfare-appointment-form"
          onSubmit={(event) => void submitAppointment(event, row.id)}>
          <strong>Request an appointment</strong>
          <label>Meeting type<select name="appointmentType" defaultValue="COUNSELLING">
            {appointmentTypes.map((type) => <option key={type} value={type}>{display(type)}</option>)}
          </select></label>
          <label>Preferred start<input name="startsAt" type="datetime-local" required /></label>
          <label>Preferred end<input name="endsAt" type="datetime-local" required /></label>
          <label className="student-welfare-wide">Scheduling note<textarea name="studentNote" rows={2} maxLength={1000} /></label>
          <Button type="submit" size="sm" disabled={busy} loading={busy}>Request appointment</Button>
        </form>}
      </Card>)}</div> : <Card><EmptyState>You have not submitted a welfare support request.</EmptyState></Card>}
      {cases.length > 0 && activeCases.length === 0 && <p className="student-welfare-closed-note">All of your cases are resolved or closed. Submit a new request if you need additional support.</p>}
    </>}
  </div>
}
