import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { BriefcaseBusiness, Check, ClipboardCheck, ClipboardList, FlaskConical, LayoutDashboard, Pencil, Play, Plus, Power, RefreshCw, ShieldCheck, UserRound } from 'lucide-react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiAcademicUnit,
  type ApiInternshipHost,
  type ApiInternshipLogbookEntry,
  type ApiInternshipOverview,
  type ApiInternshipPeriod,
  type ApiInternshipPlacement,
  type ApiInternshipSupervisor,
  type ApiResearchMilestone,
  type ApiResearchFundingRequest,
  type ApiResearchProject,
  type ApiStudent,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState, KpiCard, OverviewSkeleton, SortableTableHeader, sortTableRows, TableEmptyRow, TableRowActions, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'

type Section = 'overview' | 'placements' | 'supervisors' | 'logbooks' | 'research'
type Dialog =
  | { kind: 'host'; host?: ApiInternshipHost }
  | { kind: 'placement' }
  | { kind: 'placement-supervisor'; placement: ApiInternshipPlacement }
  | { kind: 'placement-decision'; placement: ApiInternshipPlacement }
  | { kind: 'logbook-review'; entry: ApiInternshipLogbookEntry }
  | { kind: 'research-supervisor'; project: ApiResearchProject }
  | { kind: 'research-review'; project: ApiResearchProject }
  | { kind: 'ethics-review'; project: ApiResearchProject }
  | { kind: 'milestones'; project: ApiResearchProject }

function useSortedRows<T>(rows: T[], initialKey: string, valueFor: (row: T, key: string) => string | number | null | undefined, initialDirection: TableSortDirection = 'ascending') {
  const [sortKey, setSortKey] = useState(initialKey)
  const [direction, setDirection] = useState<TableSortDirection>(initialDirection)
  const sortBy = (key: string) => {
    if (key === sortKey) setDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key); setDirection('ascending') }
  }
  return { sortKey, direction, sortBy, sorted: sortTableRows(rows, (row) => valueFor(row, sortKey), direction) }
}

const links: Array<{ key: Section; label: string; href: string; icon: typeof LayoutDashboard }> = [
  { key: 'overview', label: 'Overview', href: '/internship', icon: LayoutDashboard },
  { key: 'placements', label: 'Student placements', href: '/internship/placements', icon: BriefcaseBusiness },
  { key: 'supervisors', label: 'Hosts & supervisors', href: '/internship/supervisors', icon: ClipboardList },
  { key: 'logbooks', label: 'Logbooks & reviews', href: '/internship/logbooks', icon: ShieldCheck },
  { key: 'research', label: 'Research projects', href: '/internship/research', icon: FlaskConical },
]

function sectionFor(path: string): Section {
  if (path.endsWith('/placements')) return 'placements'
  if (path.endsWith('/supervisors')) return 'supervisors'
  if (path.endsWith('/logbooks')) return 'logbooks'
  if (path.endsWith('/research')) return 'research'
  return 'overview'
}

function errorText(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function StatusBadge({ status }: { status: string }) {
  const tone = ['ACTIVE', 'APPROVED', 'COMPLETED', 'REVIEWED', 'IN_PROGRESS'].includes(status)
    ? 'success' : ['REJECTED', 'NEEDS_REVISION', 'BLOCKED'].includes(status)
      ? 'danger' : ['REQUESTED', 'SUBMITTED', 'ETHICS_REVIEW'].includes(status) ? 'warning' : 'neutral'
  return <Badge tone={tone}>{status.replace(/_/g, ' ').toLowerCase()}</Badge>
}

function EmptyState({ children }: { children: ReactNode }) {
  return <EmptyNotice>{children}</EmptyNotice>
}

function FormError({ children }: { children: ReactNode }) {
  return <p className="scholarship-form-error" role="alert">{children}</p>
}

export function InternshipManagement() {
  const { can } = useAppContext()
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const section = sectionFor(pathname)
  const [overview, setOverview] = useState<ApiInternshipOverview | null>(null)
  const [hosts, setHosts] = useState<ApiInternshipHost[]>([])
  const [supervisors, setSupervisors] = useState<ApiInternshipSupervisor[]>([])
  const [periods, setPeriods] = useState<ApiInternshipPeriod[]>([])
  const [placements, setPlacements] = useState<ApiInternshipPlacement[]>([])
  const [logbooks, setLogbooks] = useState<ApiInternshipLogbookEntry[]>([])
  const [projects, setProjects] = useState<ApiResearchProject[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [dialog, setDialog] = useState<Dialog | null>(null)
  const canManage = can('internship.manage')
  const canReview = can('internship.review')
  const canSupervise = can('internship.supervise')
  const canEthics = can('internship.ethics')

  useEffect(() => {
    if (!can('internship.view')) return
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.internshipOverview(),
      admissionsApi.internshipHosts(),
      admissionsApi.internshipSupervisors(),
      admissionsApi.internshipPeriods(),
      admissionsApi.internshipPlacements(),
      canManage || canSupervise ? admissionsApi.internshipLogbooks() : Promise.resolve([]),
      admissionsApi.internshipResearchProjects(),
    ]).then(([overviewRow, hostRows, supervisorRows, periodRows, placementRows, logbookRows, projectRows]) => {
      if (!active) return
      setOverview(overviewRow)
      setHosts(hostRows)
      setSupervisors(supervisorRows)
      setPeriods(periodRows)
      setPlacements(placementRows)
      setLogbooks(logbookRows)
      setProjects(projectRows)
    }).catch((caught) => {
      if (active) setError(errorText(caught, 'Internship and research records could not be loaded.'))
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, canManage, canSupervise, reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)
  const savePlacement = (row: ApiInternshipPlacement) => {
    setPlacements((current) => [row, ...current.filter((item) => item.id !== row.id)])
    setDialog(null)
    refresh()
  }
  const saveProject = (row: ApiResearchProject) => {
    setProjects((current) => [row, ...current.filter((item) => item.id !== row.id)])
    setDialog(null)
    refresh()
  }
  const toggleHostStatus = async (host: ApiInternshipHost) => {
    try {
      const updated = await admissionsApi.updateInternshipHost(host.id, {
        code: host.code, name: host.name, address: host.address, contactName: host.contactName,
        contactEmail: host.contactEmail, ...(host.contactPhone ? { contactPhone: host.contactPhone } : {}),
        active: !host.active,
      })
      setHosts((current) => current.map((row) => row.id === updated.id ? updated : row))
      toast.success(`${host.name} ${updated.active ? 'activated' : 'deactivated'}.`)
    } catch (caught) { toast.error(errorText(caught, 'Host organization status could not be changed.')) }
  }

  if (!can('internship.view')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have access to placements and research.</p></Card>
  }

  return <div className="internship-workspace module-workspace">
    <div className="module-toolbar">
      <nav className="staff-workspace-nav scholarship-tabs" aria-label="Internship and research sections">
        {links.map(({ key, label, href, icon: Icon }) => <Link key={key} className={section === key ? 'active' : ''} to={href}><Icon size={15} />{label}</Link>)}
      </nav>
      <div className="toolbar-actions">
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
        {canManage && section === 'placements' && <Button type="button" size="sm" disabled={!hosts.some((host) => host.active) || !periods.length}
          onClick={() => setDialog({ kind: 'placement' })}><Plus size={14} /> Create placement</Button>}
        {canManage && section === 'supervisors' && <Button type="button" size="sm" onClick={() => setDialog({ kind: 'host' })}>
          <Plus size={14} /> Add host organization</Button>}
      </div>
    </div>

    {loading ? section === 'overview' ? <OverviewSkeleton label="Loading internship overview" /> : <Card><ContentSkeleton label="Loading internship and research records" /></Card> :
      error ? <ErrorState title="Internship records unavailable" description={error} onRetry={refresh} /> :
      section === 'overview' ? <Overview overview={overview} placements={placements} projects={projects}
        logbooks={logbooks} onOpenPlacements={() => navigate('/internship/placements')} /> :
      section === 'placements' ? <PlacementTable placements={placements} canManage={canManage} canReview={canReview}
        onAssign={(placement) => setDialog({ kind: 'placement-supervisor', placement })}
        onDecision={(placement) => setDialog({ kind: 'placement-decision', placement })}
        onStatus={async (placement, status) => {
          try {
            const updated = await admissionsApi.changeInternshipPlacementStatus(placement.id, status)
            setPlacements((current) => current.map((row) => row.id === updated.id ? updated : row))
            toast.success(status === 'ACTIVE' ? 'Placement started.' : 'Placement marked complete.')
          } catch (caught) { toast.error(errorText(caught, 'Placement status could not be updated.')) }
        }} /> :
      section === 'supervisors' ? <HostDirectory hosts={hosts} supervisors={supervisors} canManage={canManage}
        onEdit={(host) => setDialog({ kind: 'host', host })}
        onToggleStatus={(host) => void toggleHostStatus(host)} /> :
      section === 'logbooks' ? <LogbookQueue entries={logbooks} canReview={canReview}
        onReview={(entry) => setDialog({ kind: 'logbook-review', entry })} /> :
      <><ResearchQueue projects={projects} canManage={canManage} canSupervise={canSupervise}
        canReview={canReview} canEthics={canEthics}
        onAssign={(project) => setDialog({ kind: 'research-supervisor', project })}
        onReview={(project) => setDialog({ kind: 'research-review', project })}
        onEthics={(project) => setDialog({ kind: 'ethics-review', project })}
        onMilestones={(project) => setDialog({ kind: 'milestones', project })}
        onStatus={async (project, status) => {
          try {
            const updated = await admissionsApi.changeResearchProjectStatus(project.id, status)
            setProjects((current) => current.map((row) => row.id === updated.id ? updated : row))
            toast.success(status === 'IN_PROGRESS' ? 'Research project started.' : 'Research project completed.')
          } catch (caught) { toast.error(errorText(caught, 'Research status could not be updated.')) }
        }} />
        <ResearchFundingPanel canManage={canManage} /></>}

    {dialog?.kind === 'host' && <HostDialog host={dialog.host} onClose={() => setDialog(null)}
      onSaved={(row) => { setHosts((current) => [row, ...current.filter((item) => item.id !== row.id)]); setDialog(null) }} />}
    {dialog?.kind === 'placement' && <PlacementDialog hosts={hosts} periods={periods}
      onClose={() => setDialog(null)} onSaved={savePlacement} />}
    {dialog?.kind === 'placement-supervisor' && <SupervisorDialog title="Assign placement supervisor"
      supervisors={supervisors} onClose={() => setDialog(null)} onAssign={async (supervisorId) => {
        const row = await admissionsApi.assignInternshipSupervisor(dialog.placement.id, supervisorId)
        savePlacement(row)
      }} />}
    {dialog?.kind === 'placement-decision' && <PlacementDecisionDialog placement={dialog.placement}
      onClose={() => setDialog(null)} onSaved={savePlacement} />}
    {dialog?.kind === 'logbook-review' && <LogbookReviewDialog entry={dialog.entry}
      onClose={() => setDialog(null)} onSaved={(row) => {
        setLogbooks((current) => current.map((item) => item.id === row.id ? row : item))
        setDialog(null)
        refresh()
      }} />}
    {dialog?.kind === 'research-supervisor' && <SupervisorDialog title="Assign research supervisor"
      supervisors={supervisors} onClose={() => setDialog(null)} onAssign={async (supervisorId) => {
        const row = await admissionsApi.assignResearchSupervisor(dialog.project.id, supervisorId)
        saveProject(row)
      }} />}
    {dialog?.kind === 'research-review' && <ResearchReviewDialog project={dialog.project}
      onClose={() => setDialog(null)} onSaved={saveProject} />}
    {dialog?.kind === 'ethics-review' && <EthicsDialog project={dialog.project}
      onClose={() => setDialog(null)} onSaved={saveProject} />}
    {dialog?.kind === 'milestones' && <MilestoneDialog project={dialog.project}
      canManage={canManage} canSupervise={canSupervise} onClose={() => setDialog(null)} />}
  </div>
}

function Overview({ overview, placements, projects, logbooks, onOpenPlacements }: {
  overview: ApiInternshipOverview | null; placements: ApiInternshipPlacement[]
  projects: ApiResearchProject[]; logbooks: ApiInternshipLogbookEntry[]; onOpenPlacements: () => void
}) {
  const metrics = [
    { label: 'Active placements', value: overview?.activePlacements ?? 0, detail: 'Current student placements', icon: BriefcaseBusiness, tone: 'teal' as const },
    { label: 'Placement requests', value: overview?.pendingPlacementReviews ?? 0, detail: 'Awaiting placement review', icon: ClipboardList, tone: 'blue' as const },
    { label: 'Logbooks awaiting review', value: overview?.pendingLogbookReviews ?? 0, detail: 'Submitted student entries', icon: ClipboardList, tone: 'amber' as const },
    { label: 'Research reviews', value: overview?.pendingResearchReviews ?? 0, detail: 'Awaiting a decision', icon: FlaskConical, tone: 'purple' as const },
    { label: 'Ethics review queue', value: overview?.ethicsReviews ?? 0, detail: 'Research ethics submissions', icon: ShieldCheck, tone: 'amber' as const },
    { label: 'Research in progress', value: overview?.activeResearchProjects ?? 0, detail: 'Active research projects', icon: FlaskConical, tone: 'teal' as const },
    { label: 'Research milestones outstanding', value: projects.filter((project) => ['APPROVED', 'IN_PROGRESS'].includes(project.status)).reduce((total, project) => total + Math.max(0, project.milestoneCount - project.completedMilestoneCount), 0), detail: `${projects.filter((project) => ['APPROVED', 'IN_PROGRESS'].includes(project.status)).reduce((total, project) => total + project.milestoneCount, 0)} milestones in active projects`, icon: ClipboardList, tone: 'amber' as const },
  ]
  return <>
    <div className="stats-grid module-kpi-strip internship-metrics">{metrics.map((metric) =>
      <KpiCard key={metric.label} {...metric} value={String(metric.value)} />)}</div>
    <div className="internship-overview-grid">
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Placement pipeline</h4><p>Current records by workflow stage.</p></div></div>
        {placements.length ? <div className="internship-status-list">{countStatuses(placements.map((row) => row.status)).map(([status, count]) =>
          <div className="internship-status-row" key={status}><StatusBadge status={status} /><span>{count} placement{count === 1 ? '' : 's'}</span></div>)}</div>
          : <EmptyState>No placement requests have been submitted.</EmptyState>}
        <Button type="button" variant="outline" size="sm" onClick={onOpenPlacements}>Review placement records</Button>
      </Card>
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Research pipeline</h4><p>Proposal, ethics, and project progress status.</p></div></div>
        {projects.length ? <div className="table-responsive"><table className="data-table"><thead><tr><th>Project</th><th>Supervisor</th><th>Milestones</th><th>Status</th></tr></thead><tbody>
          {projects.filter((row) => !['COMPLETED', 'REJECTED'].includes(row.status)).slice(0, 6).map((row) =>
            <tr key={row.id}><td><strong>{row.title}</strong><small>{row.reference} · {row.studentName}</small></td>
              <td>{row.supervisorName ?? 'Unassigned'}</td><td>{row.completedMilestoneCount}/{row.milestoneCount}</td><td><StatusBadge status={row.status} /></td></tr>)}
          {!projects.some((row) => !['COMPLETED', 'REJECTED'].includes(row.status)) && <TableEmptyRow colSpan={4} message="No active research projects need attention." />}
        </tbody></table></div>
          : <EmptyState>No research proposals have been submitted.</EmptyState>}
      </Card>
    </div>
    <Card className="module-table-card"><div className="table-card-head"><div><h4>Latest logbook activity</h4><p>{logbooks.length} entries across visible placements.</p></div></div>
      {logbooks.length ? <div className="table-responsive"><table className="data-table"><thead><tr><th>Student</th><th>Work date</th><th>Activity</th><th>Hours</th><th>Status</th></tr></thead><tbody>
        {logbooks.slice(0, 6).map((entry) => <tr key={entry.id}><td><strong>{entry.studentName}</strong><small>{entry.studentNumber}</small></td><td>{new Date(`${entry.workDate}T00:00:00`).toLocaleDateString()}</td><td className="internship-long-text">{entry.activitySummary}</td><td>{entry.hours}</td><td><StatusBadge status={entry.status} /></td></tr>)}
      </tbody></table></div> : <EmptyState>Student logbook entries will appear here after submission.</EmptyState>}
    </Card>
  </>
}

function countStatuses(statuses: string[]) {
  return [...statuses.reduce((counts, status) => counts.set(status, (counts.get(status) ?? 0) + 1), new Map<string, number>())]
}

function PlacementTable({ placements, canManage, canReview, onAssign, onDecision, onStatus }: {
  placements: ApiInternshipPlacement[]; canManage: boolean; canReview: boolean
  onAssign: (placement: ApiInternshipPlacement) => void; onDecision: (placement: ApiInternshipPlacement) => void
  onStatus: (placement: ApiInternshipPlacement, status: 'ACTIVE'|'COMPLETED') => void
}) {
  const sorting = useSortedRows(placements, 'studentName', (row, key) => ({
    studentName: row.studentName, studentNumber: row.studentNumber, academicYear: row.academicYear,
    hostName: row.hostName, startsOn: row.startsOn, supervisor: row.facultySupervisorName, status: row.status,
  } as Record<string, string | number | null | undefined>)[key])
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Student placements</h4><p>Host matching, internal supervision, placement decisions, and completion.</p></div></div>
    {placements.length ? <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Student" sortKey="studentName" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Period" sortKey="academicYear" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Host / position" sortKey="hostName" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Placement date" sortKey="startsOn" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Supervisor" sortKey="supervisor" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><th>Logbook</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><th>Actions</th></tr></thead><tbody>
      {sorting.sorted.map((placement) => <tr key={placement.id}>
        <td><strong>{placement.studentName}</strong><small>{placement.studentNumber} · {placement.reference}</small></td>
        <td>{placement.academicYear} · {placement.semester}</td>
        <td><strong>{placement.hostName}</strong><small>{placement.position}</small></td>
        <td>{new Date(`${placement.startsOn}T00:00:00`).toLocaleDateString()} – {new Date(`${placement.endsOn}T00:00:00`).toLocaleDateString()}</td>
        <td>{placement.facultySupervisorName ?? <span className="text-muted">Unassigned</span>}</td>
        <td>{placement.reviewedEntryCount}/{placement.logbookEntryCount} reviewed</td>
        <td><StatusBadge status={placement.status} /></td>
        <td><TableRowActions actions={[
          ...(canManage ? [{ label: 'Assign supervisor', icon: UserRound, onClick: () => onAssign(placement) }] : []),
          ...(canReview && ['REQUESTED', 'MATCHED'].includes(placement.status) ? [{ label: 'Review placement', icon: ShieldCheck, onClick: () => onDecision(placement) }] : []),
          ...(canManage && placement.status === 'APPROVED' ? [{ label: 'Start placement', icon: Play, tone: 'success' as const, confirmMessage: `Start the placement for ${placement.studentName}?`, onClick: () => onStatus(placement, 'ACTIVE') }] : []),
          ...(canManage && placement.status === 'ACTIVE' ? [{ label: 'Complete placement', icon: Check, tone: 'success' as const, confirmMessage: `Mark ${placement.studentName}'s placement as completed?`, onClick: () => onStatus(placement, 'COMPLETED') }] : []),
        ]} /></td>
      </tr>)}
    </tbody></table></div> : <EmptyState>No internship placement records match your access scope.</EmptyState>}
  </Card>
}

function HostDirectory({ hosts, supervisors, canManage, onEdit, onToggleStatus }: {
  hosts: ApiInternshipHost[]; supervisors: ApiInternshipSupervisor[]; canManage: boolean
  onEdit: (host: ApiInternshipHost) => void
  onToggleStatus: (host: ApiInternshipHost) => void
}) {
  const hostSorting = useSortedRows(hosts, 'name', (row, key) => ({
    name: row.name, address: row.address, contactName: row.contactName, active: row.active ? 'Active' : 'Inactive',
  } as Record<string, string | number | null | undefined>)[key])
  const supervisorSorting = useSortedRows(supervisors, 'name', (row, key) => ({
    name: row.name, employeeNumber: row.employeeNumber, jobTitle: row.jobTitle, department: row.department,
  } as Record<string, string | number | null | undefined>)[key])
  return <div className="internship-overview-grid">
    <Card className="module-table-card"><div className="table-card-head"><div><h4>Host organizations</h4><p>External placement sites and their verified contacts.</p></div></div>
      {hosts.length ? <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Organization" sortKey="name" activeSortKey={hostSorting.sortKey} direction={hostSorting.direction} onSort={hostSorting.sortBy} /><SortableTableHeader label="Location" sortKey="address" activeSortKey={hostSorting.sortKey} direction={hostSorting.direction} onSort={hostSorting.sortBy} /><SortableTableHeader label="Site contact" sortKey="contactName" activeSortKey={hostSorting.sortKey} direction={hostSorting.direction} onSort={hostSorting.sortBy} /><SortableTableHeader label="Status" sortKey="active" activeSortKey={hostSorting.sortKey} direction={hostSorting.direction} onSort={hostSorting.sortBy} />{canManage && <th />}</tr></thead><tbody>
        {hostSorting.sorted.map((host) => <tr key={host.id}><td><strong>{host.name}</strong><small>{host.code}</small></td><td>{host.address}</td><td>{host.contactName}<small>{host.contactEmail}{host.contactPhone ? ` · ${host.contactPhone}` : ''}</small></td><td><StatusBadge status={host.active ? 'ACTIVE' : 'CLOSED'} /></td>{canManage && <td><TableRowActions actions={[
          { label: 'Edit host organization', icon: Pencil, onClick: () => onEdit(host) },
          { label: host.active ? 'Deactivate host' : 'Activate host', icon: Power, tone: host.active ? 'warning' : 'success', confirmMessage: `Are you sure you want to ${host.active ? 'deactivate' : 'activate'} ${host.name}?`, onClick: () => onToggleStatus(host) },
        ]} /></td>}</tr>)}
      </tbody></table></div> : <EmptyState>No host organizations are configured. Add a host before creating placements.</EmptyState>}
    </Card>
    <Card className="module-table-card"><div className="table-card-head"><div><h4>Available faculty supervisors</h4><p>Active staff profiles available for placement and research supervision.</p></div></div>
      {supervisors.length ? <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Supervisor" sortKey="name" activeSortKey={supervisorSorting.sortKey} direction={supervisorSorting.direction} onSort={supervisorSorting.sortBy} /><SortableTableHeader label="Employee number" sortKey="employeeNumber" activeSortKey={supervisorSorting.sortKey} direction={supervisorSorting.direction} onSort={supervisorSorting.sortBy} /><SortableTableHeader label="Role" sortKey="jobTitle" activeSortKey={supervisorSorting.sortKey} direction={supervisorSorting.direction} onSort={supervisorSorting.sortBy} /><SortableTableHeader label="Department" sortKey="department" activeSortKey={supervisorSorting.sortKey} direction={supervisorSorting.direction} onSort={supervisorSorting.sortBy} /></tr></thead><tbody>
        {supervisorSorting.sorted.map((supervisor) => <tr key={supervisor.id}><td><strong>{supervisor.name}</strong></td><td>{supervisor.employeeNumber}</td><td>{supervisor.jobTitle}</td><td>{supervisor.department ?? '—'}</td></tr>)}
      </tbody></table></div> : <EmptyState>No active staff profiles are available to supervise.</EmptyState>}
    </Card>
  </div>
}

function LogbookQueue({ entries, canReview, onReview }: {
  entries: ApiInternshipLogbookEntry[]; canReview: boolean
  onReview: (entry: ApiInternshipLogbookEntry) => void
}) {
  const sorting = useSortedRows(entries, 'submittedAt', (row, key) => ({
    submittedAt: row.submittedAt, studentName: row.studentName, workDate: row.workDate,
    hours: row.hours, status: row.status,
  } as Record<string, string | number | null | undefined>)[key], 'descending')
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Internship logbooks</h4><p>Daily placement activity and faculty review history.</p></div></div>
    {entries.length ? <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Student" sortKey="studentName" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Work date" sortKey="workDate" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><th>Activity & learning</th><SortableTableHeader label="Hours" sortKey="hours" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Submitted" sortKey="submittedAt" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><th>Review note</th>{canReview && <th />}</tr></thead><tbody>
      {sorting.sorted.map((entry) => <tr key={entry.id}><td><strong>{entry.studentName}</strong><small>{entry.studentNumber}</small></td>
        <td>{new Date(`${entry.workDate}T00:00:00`).toLocaleDateString()}</td>
        <td className="internship-long-text"><strong>{entry.activitySummary}</strong><small>{entry.learningOutcomes}</small></td>
        <td>{entry.hours}</td><td>{new Date(entry.submittedAt).toLocaleString()}</td><td><StatusBadge status={entry.status} /></td>
        <td>{entry.reviewNote ?? '—'}</td>{canReview && ['SUBMITTED', 'NEEDS_REVISION'].includes(entry.status) && <td><TableRowActions actions={[{ label: 'Review logbook entry', icon: ClipboardCheck, onClick: () => onReview(entry) }]} /></td>}
      </tr>)}
    </tbody></table></div> : <EmptyState>No logbook entries are awaiting or have completed review in this scope.</EmptyState>}
  </Card>
}

function ResearchQueue({ projects, canManage, canSupervise, canReview, canEthics, onAssign, onReview, onEthics, onMilestones, onStatus }: {
  projects: ApiResearchProject[]; canManage: boolean; canSupervise: boolean; canReview: boolean; canEthics: boolean
  onAssign: (project: ApiResearchProject) => void; onReview: (project: ApiResearchProject) => void
  onEthics: (project: ApiResearchProject) => void; onMilestones: (project: ApiResearchProject) => void
  onStatus: (project: ApiResearchProject, status: 'IN_PROGRESS'|'COMPLETED') => void
}) {
  const sorting = useSortedRows(projects, 'title', (row, key) => ({
    title: row.title, studentName: row.studentName, supervisorName: row.supervisorName,
    ethicsRequired: row.ethicsRequired ? 'Required' : 'Not required', milestones: row.milestoneCount,
    status: row.status, createdAt: row.createdAt,
  } as Record<string, string | number | null | undefined>)[key])
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Research proposals & projects</h4><p>Supervisor, proposal, ethics, and milestone oversight.</p></div></div>
    {projects.length ? <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Project" sortKey="title" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Student / period" sortKey="studentName" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Supervisor" sortKey="supervisorName" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Ethics" sortKey="ethicsRequired" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Milestones" sortKey="milestones" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><th>Actions</th></tr></thead><tbody>
      {sorting.sorted.map((project) => <tr key={project.id}>
        <td><strong>{project.title}</strong><small>{project.reference}</small><small className="internship-long-text">{project.abstractText}</small>{project.proposalUrl && <a className="internship-proposal-link" href={project.proposalUrl} target="_blank" rel="noopener noreferrer">Open proposal</a>}</td>
        <td>{project.studentName}<small>{project.studentNumber} · {project.academicYear} {project.semester}</small></td>
        <td>{project.supervisorName ?? 'Unassigned'}</td>
        <td>{project.ethicsRequired ? <>{project.ethicsReference ?? 'Required'}<small>{project.ethicsDecisionNote ?? 'Awaiting ethics review'}</small></> : 'Not required'}</td>
        <td>{project.completedMilestoneCount}/{project.milestoneCount}</td>
        <td><StatusBadge status={project.status} /></td>
        <td><TableRowActions actions={[
          ...(canManage && !['COMPLETED', 'REJECTED'].includes(project.status) ? [{ label: 'Assign supervisor', icon: UserRound, onClick: () => onAssign(project) }] : []),
          ...(canReview && project.status === 'SUPERVISOR_REVIEW' ? [{ label: 'Review project', icon: ShieldCheck, onClick: () => onReview(project) }] : []),
          ...(canEthics && project.status === 'ETHICS_REVIEW' ? [{ label: 'Review ethics', icon: FlaskConical, onClick: () => onEthics(project) }] : []),
          ...((canManage || canSupervise || canEthics) && ['APPROVED', 'IN_PROGRESS'].includes(project.status) ? [{ label: 'Manage milestones', icon: ClipboardList, onClick: () => onMilestones(project) }] : []),
          ...((canManage || canSupervise) && project.status === 'APPROVED' ? [{ label: 'Start project', icon: Play, tone: 'success' as const, confirmMessage: `Start research project "${project.title}"?`, onClick: () => onStatus(project, 'IN_PROGRESS') }] : []),
          ...((canManage || canSupervise) && project.status === 'IN_PROGRESS' ? [{ label: 'Complete project', icon: Check, tone: 'success' as const, confirmMessage: `Mark research project "${project.title}" as completed?`, onClick: () => onStatus(project, 'COMPLETED') }] : []),
        ]} /></td>
      </tr>)}
    </tbody></table></div> : <EmptyState>No research projects match your access scope.</EmptyState>}
  </Card>
}

function HostDialog({ host, onClose, onSaved }: {
  host?: ApiInternshipHost; onClose: () => void; onSaved: (host: ApiInternshipHost) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const phone = String(form.get('contactPhone')).trim()
    const payload = {
      code: String(form.get('code')).trim(), name: String(form.get('name')).trim(),
      address: String(form.get('address')).trim(), contactName: String(form.get('contactName')).trim(),
      contactEmail: String(form.get('contactEmail')).trim(), ...(phone ? { contactPhone: phone } : {}),
      active: form.get('active') === 'on',
    }
    setBusy(true); setError('')
    try {
      const saved = host ? await admissionsApi.updateInternshipHost(host.id, payload)
        : await admissionsApi.createInternshipHost(payload)
      onSaved(saved)
      toast.success(host ? 'Host organization updated.' : 'Host organization created.')
    } catch (caught) { setError(errorText(caught, 'Host organization could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={host ? 'Edit host organization' : 'Add host organization'}
    description="Maintain a placement site and its external contact information."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="internship-host-form" loading={busy}>Save host</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="internship-host-form" onSubmit={(event) => void submit(event)}>
      <label>Host code<input name="code" required maxLength={30} defaultValue={host?.code ?? ''} readOnly={Boolean(host)} /></label>
      <label>Organization name<input name="name" required maxLength={160} defaultValue={host?.name ?? ''} /></label>
      <label className="modal-form-wide">Address / location<input name="address" required maxLength={300} defaultValue={host?.address ?? ''} /></label>
      <label>Contact name<input name="contactName" required maxLength={120} defaultValue={host?.contactName ?? ''} /></label>
      <label>Contact email<input name="contactEmail" type="email" required maxLength={180} defaultValue={host?.contactEmail ?? ''} /></label>
      <label>Contact phone<PhoneNumberInput name="contactPhone" defaultValue={host?.contactPhone ?? ''} /></label>
      <label className="modal-form-checkbox"><input type="checkbox" name="active" defaultChecked={host?.active ?? true} /> Active host</label>
    </form>
  </ModalShell>
}

function PlacementDialog({ hosts, periods, onClose, onSaved }: {
  hosts: ApiInternshipHost[]; periods: ApiInternshipPeriod[]; onClose: () => void
  onSaved: (placement: ApiInternshipPlacement) => void
}) {
  const [students, setStudents] = useState<ApiStudent[]>([])
  const [query, setQuery] = useState('')
  const [studentId, setStudentId] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  useEffect(() => {
    let active = true
    const timeout = window.setTimeout(() => {
      setLoading(true)
      void admissionsApi.students(query, 'ACTIVE', 0, 25).then((page) => {
        if (active) setStudents(page.content)
      }).catch((caught) => {
        if (active) setError(errorText(caught, 'Active student options could not be loaded.'))
      }).finally(() => { if (active) setLoading(false) })
    }, 180)
    return () => { active = false; window.clearTimeout(timeout) }
  }, [query])
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const industryName = String(form.get('industrySupervisorName')).trim()
    const industryEmail = String(form.get('industrySupervisorEmail')).trim()
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.createInternshipPlacement({
        studentId, academicPeriodId: String(form.get('academicPeriodId')), hostId: String(form.get('hostId')),
        position: String(form.get('position')).trim(), learningObjectives: String(form.get('learningObjectives')).trim(),
        startsOn: String(form.get('startsOn')), endsOn: String(form.get('endsOn')),
        ...(industryName ? { industrySupervisorName: industryName } : {}),
        ...(industryEmail ? { industrySupervisorEmail: industryEmail } : {}),
      })
      onSaved(row)
      toast.success('Placement request created.')
    } catch (caught) { setError(errorText(caught, 'Placement request could not be created.')) }
    finally { setBusy(false) }
  }
  const activeHosts = hosts.filter((host) => host.active)
  return <ModalShell title="Create placement request" description="Link an active student and academic period to an existing host organization."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="internship-placement-form" disabled={!studentId || loading || !activeHosts.length || !periods.length} loading={busy}>Create request</Button></>}>
    {error && <FormError>{error}</FormError>}
    {loading && <ContentSkeleton compact label="Loading active students" />}
    {!activeHosts.length && <FormError>Add an active host organization before creating a placement.</FormError>}
    <form className="modal-form-grid" id="internship-placement-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Search active students<input value={query} onChange={(event) => { setQuery(event.target.value); setStudentId('') }} placeholder="Name or student number" autoComplete="off" /></label>
      <label className="modal-form-wide">Student<select value={studentId} onChange={(event) => setStudentId(event.target.value)} required>
        <option value="">Select a student</option>{students.map((student) => <option key={student.id} value={student.id}>{student.studentNumber} · {student.firstName} {student.lastName}</option>)}
      </select></label>
      <label>Academic period<select name="academicPeriodId" required defaultValue=""><option value="" disabled>Select period</option>
        {periods.map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester}</option>)}
      </select></label>
      <label>Host organization<select name="hostId" required defaultValue=""><option value="" disabled>Select host</option>
        {activeHosts.map((host) => <option key={host.id} value={host.id}>{host.name}</option>)}
      </select></label>
      <label className="modal-form-wide">Placement role / position<input name="position" required maxLength={160} /></label>
      <label>Start date<input name="startsOn" type="date" required /></label>
      <label>End date<input name="endsOn" type="date" required /></label>
      <label>Site supervisor name<input name="industrySupervisorName" maxLength={120} /></label>
      <label>Site supervisor email<input name="industrySupervisorEmail" type="email" maxLength={180} /></label>
      <label className="modal-form-wide">Learning objectives<textarea name="learningObjectives" rows={4} maxLength={2000} required /></label>
    </form>
  </ModalShell>
}

function SupervisorDialog({ title, supervisors, onClose, onAssign }: {
  title: string; supervisors: ApiInternshipSupervisor[]; onClose: () => void
  onAssign: (supervisorId: string) => Promise<void>
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [supervisorId, setSupervisorId] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setBusy(true); setError('')
    try {
      await onAssign(supervisorId)
      toast.success('Supervisor assigned.')
    } catch (caught) { setError(errorText(caught, 'Supervisor could not be assigned.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={title} description="Choose an active staff profile from this institution."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="internship-supervisor-form" disabled={!supervisorId} loading={busy}>Assign supervisor</Button></>}>
    {error && <FormError>{error}</FormError>}
    {!supervisors.length && <FormError>No active staff profiles are available as supervisors.</FormError>}
    <form id="internship-supervisor-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Faculty supervisor<select value={supervisorId} onChange={(event) => setSupervisorId(event.target.value)} required>
        <option value="">Select active staff</option>{supervisors.map((supervisor) => <option key={supervisor.id} value={supervisor.id}>
          {supervisor.name} · {supervisor.employeeNumber} · {supervisor.jobTitle}{supervisor.department ? ` · ${supervisor.department}` : ''}
        </option>)}
      </select></label>
    </form>
  </ModalShell>
}

function PlacementDecisionDialog({ placement, onClose, onSaved }: {
  placement: ApiInternshipPlacement; onClose: () => void; onSaved: (placement: ApiInternshipPlacement) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.decideInternshipPlacement(placement.id,
        String(form.get('status')) as 'APPROVED'|'REJECTED', String(form.get('decisionNote')).trim())
      onSaved(row)
      toast.success('Placement decision saved.')
    } catch (caught) { setError(errorText(caught, 'Placement decision could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Review placement request" description={`${placement.studentName} · ${placement.hostName} · ${placement.position}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="internship-placement-decision-form" loading={busy}>Save decision</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="internship-placement-decision-form" onSubmit={(event) => void submit(event)}>
      <label>Decision<select name="status" defaultValue="APPROVED"><option value="APPROVED">Approve</option><option value="REJECTED">Reject</option></select></label>
      <label className="modal-form-wide">Decision note<textarea name="decisionNote" required maxLength={1000} rows={4} /></label>
    </form>
  </ModalShell>
}

function LogbookReviewDialog({ entry, onClose, onSaved }: {
  entry: ApiInternshipLogbookEntry; onClose: () => void; onSaved: (entry: ApiInternshipLogbookEntry) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.reviewInternshipLogbook(entry.id,
        String(form.get('status')) as 'REVIEWED'|'NEEDS_REVISION', String(form.get('reviewNote')).trim())
      onSaved(row)
      toast.success('Logbook review saved.')
    } catch (caught) { setError(errorText(caught, 'Logbook review could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Review logbook entry" description={`${entry.studentName} · ${entry.workDate} · ${entry.hours} hours`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="internship-logbook-review-form" loading={busy}>Save review</Button></>}>
    {error && <FormError>{error}</FormError>}
    <div className="internship-review-copy"><strong>Activity</strong><p>{entry.activitySummary}</p><strong>Learning outcomes</strong><p>{entry.learningOutcomes}</p></div>
    <form className="modal-form-grid" id="internship-logbook-review-form" onSubmit={(event) => void submit(event)}>
      <label>Decision<select name="status" defaultValue="REVIEWED"><option value="REVIEWED">Accept entry</option><option value="NEEDS_REVISION">Request revision</option></select></label>
      <label className="modal-form-wide">Feedback<textarea name="reviewNote" rows={4} maxLength={1000} required defaultValue={entry.reviewNote ?? ''} /></label>
    </form>
  </ModalShell>
}

function ResearchReviewDialog({ project, onClose, onSaved }: {
  project: ApiResearchProject; onClose: () => void; onSaved: (project: ApiResearchProject) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.reviewResearchProject(project.id,
        String(form.get('status')) as 'ETHICS_REVIEW'|'APPROVED'|'REJECTED', String(form.get('decisionNote')).trim())
      onSaved(row)
      toast.success('Research proposal review saved.')
    } catch (caught) { setError(errorText(caught, 'Research proposal could not be reviewed.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Review research proposal" description={`${project.reference} · ${project.studentName} · ${project.title}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="research-review-form" loading={busy}>Save review</Button></>}>
    {error && <FormError>{error}</FormError>}
    <p className="internship-review-copy">{project.abstractText}</p>
    <form className="modal-form-grid" id="research-review-form" onSubmit={(event) => void submit(event)}>
      <label>Decision<select name="status" defaultValue={project.ethicsRequired ? 'ETHICS_REVIEW' : 'APPROVED'}>
        {project.ethicsRequired && <option value="ETHICS_REVIEW">Forward to ethics review</option>}
        {!project.ethicsRequired && <option value="APPROVED">Approve</option>}
        <option value="REJECTED">Reject</option>
      </select></label>
      <label className="modal-form-wide">Supervisor comments<textarea name="decisionNote" required rows={4} maxLength={1200} /></label>
    </form>
  </ModalShell>
}

function EthicsDialog({ project, onClose, onSaved }: {
  project: ApiResearchProject; onClose: () => void; onSaved: (project: ApiResearchProject) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const status = String(form.get('status')) as 'APPROVED'|'REJECTED'
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.decideResearchEthics(project.id, status,
        String(form.get('ethicsReference')).trim(), String(form.get('decisionNote')).trim())
      onSaved(row)
      toast.success('Ethics review recorded.')
    } catch (caught) { setError(errorText(caught, 'Ethics decision could not be recorded.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Ethics review" description={`${project.reference} · ${project.title}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="research-ethics-form" loading={busy}>Record decision</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="research-ethics-form" onSubmit={(event) => void submit(event)}>
      <label>Decision<select name="status" defaultValue="APPROVED"><option value="APPROVED">Approve ethics</option><option value="REJECTED">Reject</option></select></label>
      <label>Ethics approval reference<input name="ethicsReference" maxLength={80} required /></label>
      <label className="modal-form-wide">Ethics committee note<textarea name="decisionNote" rows={4} required maxLength={1200} /></label>
    </form>
  </ModalShell>
}

function MilestoneDialog({ project, canManage, canSupervise, onClose }: {
  project: ApiResearchProject; canManage: boolean; canSupervise: boolean; onClose: () => void
}) {
  const [rows, setRows] = useState<ApiResearchMilestone[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [saving, setSaving] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)
  useEffect(() => {
    let active = true
    setLoading(true); setError('')
    void admissionsApi.researchMilestones(project.id).then((items) => {
      if (active) setRows(items)
    }).catch((caught) => { if (active) setError(errorText(caught, 'Research milestones could not be loaded.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [project.id, reloadKey])
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setSaving(true); setError('')
    try {
      const row = await admissionsApi.createResearchMilestone(project.id, {
        title: String(form.get('title')).trim(), description: String(form.get('description')).trim(),
        dueOn: String(form.get('dueOn')), status: 'PLANNED',
      })
      setRows((current) => [...current, row].sort((a, b) => a.dueOn.localeCompare(b.dueOn)))
      formElement.reset()
      toast.success('Milestone created.')
    } catch (caught) { setError(errorText(caught, 'Milestone could not be created.')) }
    finally { setSaving(false) }
  }
  const updateStatus = async (row: ApiResearchMilestone, status: ApiResearchMilestone['status']) => {
    try {
      const updated = await admissionsApi.updateResearchMilestone(row.id, {
        title: row.title, description: row.description ?? '', dueOn: row.dueOn, status,
      })
      setRows((current) => current.map((item) => item.id === updated.id ? updated : item))
      toast.success('Milestone updated.')
    } catch (caught) { setError(errorText(caught, 'Milestone status could not be updated.')) }
  }
  return <ModalShell title="Research milestones" description={`${project.reference} · ${project.title}`}
    onClose={onClose} footer={<Button type="button" variant="outline" onClick={onClose}>Close</Button>}>
    {error && <FormError>{error}</FormError>}
    {loading ? <ContentSkeleton compact label="Loading milestones" /> :
      rows.length ? <div className="internship-milestones">{rows.map((row) => <div className="internship-milestone" key={row.id}>
        <div><strong>{row.title}</strong><small>Due {new Date(`${row.dueOn}T00:00:00`).toLocaleDateString()}</small>
          {row.description && <small>{row.description}</small>}</div>
        <StatusBadge status={row.status} />
        {(canManage || canSupervise) && row.status !== 'COMPLETED' && <select aria-label={`Update milestone ${row.title}`}
          value={row.status} onChange={(event) => void updateStatus(row, event.target.value as ApiResearchMilestone['status'])}>
          <option value="PLANNED">Planned</option><option value="IN_PROGRESS">In progress</option>
          <option value="BLOCKED">Blocked</option><option value="COMPLETED">Completed</option>
        </select>}
      </div>)}</div> : <EmptyState>No milestones have been created for this project.</EmptyState>}
    {(canManage || canSupervise) && <form className="internship-milestone-form" onSubmit={(event) => void submit(event)}>
      <strong>Add milestone</strong><label>Title<input name="title" required maxLength={160} /></label>
      <label>Due date<input name="dueOn" type="date" required /></label>
      <label className="internship-milestone-wide">Description<textarea name="description" rows={2} maxLength={1000} /></label>
      <Button type="submit" disabled={saving} loading={saving}>Add milestone</Button>
    </form>}
  </ModalShell>
}

function StudentResearchList({ projects }: { projects: ApiResearchProject[] }) {
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>My research projects</h4><p>Proposal review and ethics status.</p></div></div>
    {projects.length ? <div className="internship-student-projects">{projects.map((project) => <div className="internship-student-project" key={project.id}>
      <div><strong>{project.title}</strong><small>{project.reference} · {project.academicYear} {project.semester}</small></div>
      <StatusBadge status={project.status} /><p>{project.abstractText}</p>
      <small>Supervisor: {project.supervisorName ?? 'Not assigned'} · {project.milestoneCount} milestones</small>
      {project.ethicsRequired && <small>Ethics: {project.ethicsReference ?? project.ethicsDecisionNote ?? 'Awaiting review'}</small>}
    </div>)}</div> : <EmptyState>You have not submitted a research proposal.</EmptyState>}
  </Card>
}

export function StudentInternshipPage() {
  const { can } = useAppContext()
  const canSubmit = can('student:self:internship:write')
  const [hosts, setHosts] = useState<ApiInternshipHost[]>([])
  const [periods, setPeriods] = useState<ApiInternshipPeriod[]>([])
  const [placements, setPlacements] = useState<ApiInternshipPlacement[]>([])
  const [logbooks, setLogbooks] = useState<ApiInternshipLogbookEntry[]>([])
  const [projects, setProjects] = useState<ApiResearchProject[]>([])
  const [selectedPlacementId, setSelectedPlacementId] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)
  const placementSorting = useSortedRows(placements, 'createdAt', (row, key) => ({
    host: row.hostName, position: row.position, period: `${row.academicYear} ${row.semester}`,
    dates: row.startsOn, supervisor: row.facultySupervisorName, status: row.status, createdAt: row.createdAt,
  }[key as 'host' | 'position' | 'period' | 'dates' | 'supervisor' | 'status' | 'createdAt']), 'descending')

  useEffect(() => {
    if (!can('student:self:read')) return
    let active = true
    setLoading(true); setError('')
    void Promise.all([
      admissionsApi.studentInternshipHosts(),
      admissionsApi.studentInternshipPeriods(),
      admissionsApi.studentInternshipPlacements(),
      admissionsApi.studentResearchProjects(),
    ]).then(([hostRows, periodRows, placementRows, projectRows]) => {
      if (!active) return
      setHosts(hostRows)
      setPeriods(periodRows)
      setPlacements(placementRows)
      setProjects(projectRows)
      setSelectedPlacementId((current) => current || placementRows.find((row) => row.status === 'ACTIVE')?.id || '')
    }).catch((caught) => { if (active) setError(errorText(caught, 'Your internship records could not be loaded.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, reloadKey])

  useEffect(() => {
    if (!selectedPlacementId) { setLogbooks([]); return }
    let active = true
    void admissionsApi.studentInternshipLogbook(selectedPlacementId).then((rows) => {
      if (active) setLogbooks(rows)
    }).catch((caught) => { if (active) setError(errorText(caught, 'Your logbook could not be loaded.')) })
    return () => { active = false }
  }, [selectedPlacementId, reloadKey])

  if (!can('student:self:read')) {
    return <Card className="permission-empty"><h2>Student access required</h2><p>Sign in with a student account to access placements and research.</p></Card>
  }

  const submitPlacement = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true)
    try {
      const row = await admissionsApi.createStudentInternshipPlacement({
        academicPeriodId: String(form.get('academicPeriodId')), hostId: String(form.get('hostId')),
        position: String(form.get('position')).trim(), learningObjectives: String(form.get('learningObjectives')).trim(),
        startsOn: String(form.get('startsOn')), endsOn: String(form.get('endsOn')),
      })
      setPlacements((current) => [row, ...current])
      toast.success('Placement request submitted.')
    } catch (caught) { toast.error(errorText(caught, 'Placement request could not be submitted.')) }
    finally { setBusy(false) }
  }
  const submitLogbook = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true)
    try {
      const row = await admissionsApi.createStudentInternshipLogbook(selectedPlacementId, {
        workDate: String(form.get('workDate')), activitySummary: String(form.get('activitySummary')).trim(),
        learningOutcomes: String(form.get('learningOutcomes')).trim(), hours: Number(form.get('hours')),
      })
      setLogbooks((current) => [row, ...current])
      formElement.reset()
      toast.success('Logbook entry submitted.')
    } catch (caught) { toast.error(errorText(caught, 'Logbook entry could not be submitted.')) }
    finally { setBusy(false) }
  }
  const submitResearch = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const proposalUrl = String(form.get('proposalUrl')).trim()
    setBusy(true)
    try {
      const row = await admissionsApi.createStudentResearchProject({
        academicPeriodId: String(form.get('academicPeriodId')), title: String(form.get('title')).trim(),
        abstractText: String(form.get('abstractText')).trim(), ...(proposalUrl ? { proposalUrl } : {}),
        ethicsRequired: form.get('ethicsRequired') === 'on',
      })
      setProjects((current) => [row, ...current])
      toast.success('Research proposal submitted.')
    } catch (caught) { toast.error(errorText(caught, 'Research proposal could not be submitted.')) }
    finally { setBusy(false) }
  }
  const withdrawPlacement = async (placement: ApiInternshipPlacement) => {
    try {
      await admissionsApi.withdrawStudentInternshipPlacement(placement.id)
      setPlacements((current) => current.map((row) => row.id === placement.id ? { ...row, status: 'WITHDRAWN' } : row))
      toast.success('Placement request withdrawn.')
    } catch (caught) { toast.error(errorText(caught, 'Placement request could not be withdrawn.')) }
  }

  return <div className="student-internship-workspace module-workspace">
    <div className="module-toolbar"><div><h2>My internship & research</h2><span>Submit placement requests, maintain your logbook, and track research approvals.</span></div>
      <Button type="button" variant="outline" size="sm" disabled={loading} onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14} /> Refresh</Button>
    </div>
    {error && <ErrorState title="Student workspace unavailable" description={error} onRetry={() => setReloadKey((key) => key + 1)} />}
    {loading ? <Card><ContentSkeleton label="Loading your internship and research records" /></Card> : <>
      <div className="student-internship-columns">
        <Card className="module-table-card"><div className="table-card-head"><div><h4>Request a placement</h4><p>Select an active host and your academic period.</p></div></div>
          {canSubmit && periods.length && hosts.length ? <form className="student-internship-form" onSubmit={(event) => void submitPlacement(event)}>
            <label>Academic period<select name="academicPeriodId" required defaultValue=""><option value="" disabled>Select period</option>
              {periods.map((period) => <option key={period.id} value={period.id} disabled={placements.some((item) => item.academicPeriodId === period.id)}>
                {period.academicYear} · {period.semester}{placements.some((item) => item.academicPeriodId === period.id) ? ' · request exists' : ''}
              </option>)}
            </select></label>
            <label>Host organization<select name="hostId" required defaultValue=""><option value="" disabled>Select host</option>
              {hosts.map((host) => <option key={host.id} value={host.id}>{host.name}</option>)}
            </select></label>
            <label className="student-internship-wide">Placement role<input name="position" required maxLength={160} /></label>
            <label>Start date<input name="startsOn" type="date" required /></label>
            <label>End date<input name="endsOn" type="date" required /></label>
            <label className="student-internship-wide">Learning objectives<textarea name="learningObjectives" required maxLength={2000} rows={3} /></label>
            <Button type="submit" disabled={busy || periods.every((period) => placements.some((item) => item.academicPeriodId === period.id))} loading={busy}>Submit placement request</Button>
          </form> : !canSubmit ? <EmptyState>Your account can view internship records but cannot submit requests.</EmptyState>
            : <EmptyState>No active periods or host organizations are available for placement requests.</EmptyState>}
        </Card>
        <Card className="module-table-card"><div className="table-card-head"><div><h4>Submit research proposal</h4><p>Attach an optional secure link to your proposal document.</p></div></div>
          {canSubmit && periods.length ? <form className="student-internship-form" onSubmit={(event) => void submitResearch(event)}>
            <label>Academic period<select name="academicPeriodId" required defaultValue=""><option value="" disabled>Select period</option>
              {periods.map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester}</option>)}
            </select></label>
            <label className="student-internship-wide">Project title<input name="title" required maxLength={200} /></label>
            <label className="student-internship-wide">Abstract / proposal summary<textarea name="abstractText" required maxLength={3000} rows={4} /></label>
            <label className="student-internship-wide">Proposal link<input name="proposalUrl" type="url" pattern="https://.+" maxLength={1000} placeholder="https://…" /></label>
            <label className="modal-form-checkbox"><input type="checkbox" name="ethicsRequired" /> This project requires ethics review</label>
            <Button type="submit" disabled={busy} loading={busy}>Submit research proposal</Button>
          </form> : <EmptyState>{canSubmit ? 'No active academic period is configured.' : 'Your account cannot submit research proposals.'}</EmptyState>}
        </Card>
      </div>
      <Card className="module-table-card"><div className="table-card-head"><div><h4>My placement requests</h4><p>Review decisions, assigned supervisors, and current placement activity.</p></div></div>
        {placements.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
          <SortableTableHeader label="Host" sortKey="host" activeSortKey={placementSorting.sortKey} direction={placementSorting.direction} onSort={placementSorting.sortBy} />
          <SortableTableHeader label="Position" sortKey="position" activeSortKey={placementSorting.sortKey} direction={placementSorting.direction} onSort={placementSorting.sortBy} />
          <SortableTableHeader label="Period" sortKey="period" activeSortKey={placementSorting.sortKey} direction={placementSorting.direction} onSort={placementSorting.sortBy} />
          <SortableTableHeader label="Dates" sortKey="dates" activeSortKey={placementSorting.sortKey} direction={placementSorting.direction} onSort={placementSorting.sortBy} />
          <SortableTableHeader label="Faculty supervisor" sortKey="supervisor" activeSortKey={placementSorting.sortKey} direction={placementSorting.direction} onSort={placementSorting.sortBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={placementSorting.sortKey} direction={placementSorting.direction} onSort={placementSorting.sortBy} />
          <th>Action</th></tr></thead><tbody>
          {placementSorting.sorted.map((placement) => <tr key={placement.id}><td><strong>{placement.hostName}</strong><small>{placement.reference}</small></td><td>{placement.position}</td>
            <td>{placement.academicYear} · {placement.semester}</td><td>{placement.startsOn} – {placement.endsOn}</td>
            <td>{placement.facultySupervisorName ?? 'Not assigned'}</td><td><StatusBadge status={placement.status} />{placement.decisionNote && <small>{placement.decisionNote}</small>}</td>
            <td>{placement.status === 'ACTIVE' && <Button type="button" size="sm" variant="outline" onClick={() => setSelectedPlacementId(placement.id)}>Open logbook</Button>}
              {placement.status === 'REQUESTED' && canSubmit && <Button type="button" size="sm" variant="ghost" onClick={() => void withdrawPlacement(placement)}>Withdraw</Button>}</td>
          </tr>)}
        </tbody></table></div> : <EmptyState>You have not requested an internship placement.</EmptyState>}
      </Card>
      {placements.some((placement) => placement.id === selectedPlacementId && placement.status === 'ACTIVE') && <div className="student-internship-columns">
        <Card className="module-table-card"><div className="table-card-head"><div><h4>Placement logbook</h4><p>Daily activity records for your active placement.</p></div>
          <select aria-label="Select active placement" value={selectedPlacementId} onChange={(event) => setSelectedPlacementId(event.target.value)}>
            {placements.filter((placement) => placement.status === 'ACTIVE').map((placement) => <option key={placement.id} value={placement.id}>{placement.hostName} · {placement.position}</option>)}
          </select>
        </div>
          {logbooks.length ? <div className="internship-student-logbook">{logbooks.map((entry) => <div key={entry.id} className="internship-logbook-card">
            <div><strong>{entry.workDate}</strong><StatusBadge status={entry.status} /></div><p>{entry.activitySummary}</p><small>{entry.hours} hours · {entry.learningOutcomes}</small>
            {entry.reviewNote && <small className="internship-review-feedback">Supervisor: {entry.reviewNote}</small>}
            {entry.status === 'NEEDS_REVISION' && canSubmit && <ResubmitLogbook entry={entry} onSaved={(saved) => setLogbooks((current) => current.map((row) => row.id === saved.id ? saved : row))} />}
          </div>)}</div> : <EmptyState>No logbook entries submitted yet.</EmptyState>}
          {canSubmit && <form className="student-internship-form" onSubmit={(event) => void submitLogbook(event)}>
            <strong>New daily entry</strong><label>Work date<input name="workDate" type="date" required max={new Date().toISOString().slice(0, 10)} /></label>
            <label>Hours<input name="hours" type="number" min="0.25" max="24" step="0.25" required /></label>
            <label className="student-internship-wide">Activity summary<textarea name="activitySummary" rows={3} required maxLength={3000} /></label>
            <label className="student-internship-wide">Learning outcomes<textarea name="learningOutcomes" rows={2} required maxLength={2000} /></label>
            <Button type="submit" disabled={busy} loading={busy}>Submit logbook entry</Button>
          </form>}
        </Card>
      </div>}
      <StudentResearchList projects={projects} />
    </>}
  </div>
}

function ResubmitLogbook({ entry, onSaved }: {
  entry: ApiInternshipLogbookEntry; onSaved: (entry: ApiInternshipLogbookEntry) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [editing, setEditing] = useState(false)
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      const row = await admissionsApi.resubmitStudentInternshipLogbook(entry.id, {
        workDate: String(form.get('workDate')), activitySummary: String(form.get('activitySummary')).trim(),
        learningOutcomes: String(form.get('learningOutcomes')).trim(), hours: Number(form.get('hours')),
      })
      onSaved(row); setEditing(false); toast.success('Logbook entry resubmitted.')
    } catch (caught) { setError(errorText(caught, 'Logbook entry could not be resubmitted.')) }
    finally { setBusy(false) }
  }
  return <>
    {!editing ? <Button type="button" size="sm" variant="outline" onClick={() => setEditing(true)}>Revise entry</Button> :
      <form className="internship-resubmit-form" onSubmit={(event) => void submit(event)}>
        {error && <FormError>{error}</FormError>}
        <label>Date<input name="workDate" type="date" required defaultValue={entry.workDate} /></label>
        <label>Hours<input name="hours" type="number" min="0.25" max="24" step="0.25" required defaultValue={entry.hours} /></label>
        <label>Activity<textarea name="activitySummary" rows={2} required maxLength={3000} defaultValue={entry.activitySummary} /></label>
        <label>Learning outcomes<textarea name="learningOutcomes" rows={2} required maxLength={2000} defaultValue={entry.learningOutcomes} /></label>
        <div><Button type="button" size="sm" variant="ghost" onClick={() => setEditing(false)}>Cancel</Button>
          <Button type="submit" size="sm" disabled={busy} loading={busy}>Resubmit</Button></div>
      </form>}
  </>
}

function ResearchFundingPanel({ canManage }: { canManage: boolean }) {
  const [requests, setRequests] = useState<ApiResearchFundingRequest[]>([])
  const [units, setUnits] = useState<ApiAcademicUnit[]>([])
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)
  const sorting = useSortedRows(requests, 'project', (row, key) => ({
    project: row.projectTitle, unit: row.unitName, applicant: row.applicantName,
    funder: row.funderName, requested: row.requestedAmount, status: row.status, submitted: row.submittedOn,
  }[key as 'project' | 'unit' | 'applicant' | 'funder' | 'requested' | 'status' | 'submitted']))

  useEffect(() => {
    let active = true
    void Promise.all([
      admissionsApi.researchFundingRequests().catch(() => [] as ApiResearchFundingRequest[]),
      admissionsApi.academicUnits().catch(() => [] as ApiAcademicUnit[]),
    ]).then(([fundingRows, unitRows]) => {
      if (!active) return
      setRequests(fundingRows)
      setUnits(unitRows)
      setError('')
    }).catch((caught: unknown) => { if (active) setError(errorText(caught, 'Research funding requests could not be loaded.')) })
    return () => { active = false }
  }, [reloadKey])

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true)
    try {
      const saved = await admissionsApi.createResearchFundingRequest({
        academicUnitId: String(form.get('academicUnitId')),
        projectTitle: String(form.get('projectTitle')).trim(),
        funderName: String(form.get('funderName')).trim(),
        requestedAmount: Number(form.get('requestedAmount')),
        currency: String(form.get('currency')).trim().toUpperCase() || 'UGX',
        submittedOn: String(form.get('submittedOn')),
      })
      setRequests((current) => [saved, ...current])
      formElement.reset()
      toast.success('Research funding request submitted.')
    } catch (caught) {
      toast.error(errorText(caught, 'Funding request could not be submitted.'))
    } finally { setBusy(false) }
  }

  return <Card className="module-table-card" style={{ marginTop: 16 }}>
    <div className="table-card-head"><div><h4>Research funding requests ({requests.length})</h4>
      <p>Grant and sponsorship funding sought for research projects, by academic unit and funder.</p></div>
      <Button type="button" variant="outline" size="sm" onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14} /> Refresh</Button></div>
    {error && <p role="alert">{error}</p>}
    {requests.length ? <div className="table-responsive"><table className="data-table live-data-table">
      <thead><tr>
        <SortableTableHeader label="Project" sortKey="project" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} />
        <SortableTableHeader label="Unit" sortKey="unit" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} />
        <SortableTableHeader label="Applicant" sortKey="applicant" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} />
        <SortableTableHeader label="Funder" sortKey="funder" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} />
        <SortableTableHeader label="Requested" sortKey="requested" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} />
        <SortableTableHeader label="Status" sortKey="status" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} />
        <SortableTableHeader label="Submitted" sortKey="submitted" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} />
      </tr></thead>
      <tbody>{sorting.sorted.map((row) => <tr key={row.id}>
        <td><strong>{row.projectTitle}</strong></td>
        <td>{row.unitName}</td>
        <td>{row.applicantName}</td>
        <td>{row.funderName}</td>
        <td>{row.currency} {row.requestedAmount.toLocaleString()}</td>
        <td><Badge tone={row.status === 'APPROVED' || row.status === 'FUNDED' ? 'success' : row.status === 'REJECTED' ? 'danger' : 'warning'}>{row.status.replace(/_/g, ' ')}</Badge></td>
        <td>{row.submittedOn}</td>
      </tr>)}</tbody>
    </table></div> : <EmptyNotice>No research funding requests have been submitted yet.</EmptyNotice>}
    {canManage && <form className="live-form-grid" style={{ marginTop: 16 }} onSubmit={(event) => void submit(event)}>
      <label className="live-field"><span>Academic unit</span><select name="academicUnitId" required defaultValue="">
        <option value="" disabled>Select unit</option>
        {units.map((unit) => <option key={unit.id} value={unit.id}>{unit.name}</option>)}</select></label>
      <label className="live-field"><span>Project title</span><input name="projectTitle" required maxLength={200} /></label>
      <label className="live-field"><span>Funder name</span><input name="funderName" required maxLength={150} /></label>
      <label className="live-field"><span>Requested amount</span><input name="requestedAmount" type="number" min="0.01" step="0.01" required /></label>
      <label className="live-field"><span>Currency</span><input name="currency" maxLength={3} defaultValue="UGX" /></label>
      <label className="live-field"><span>Submitted on</span><input name="submittedOn" type="date" required defaultValue={new Date().toISOString().slice(0, 10)} /></label>
      <div className="live-form-actions live-form-wide"><Button type="submit" disabled={busy} loading={busy}><Plus size={14} /> Submit funding request</Button></div>
    </form>}
  </Card>
}
