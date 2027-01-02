import { Fragment, useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { CalendarDays, Check, CheckCircle2, ClipboardCheck, ClipboardList, CreditCard, Eye, GraduationCap, HeartHandshake, LayoutDashboard, Pencil, Plus, Power, RefreshCw, Send, ShieldCheck, UsersRound, X } from 'lucide-react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiAlumniChapter,
  type ApiAlumniChapterMembership,
  type ApiAlumniEngagement,
  type ApiAlumniEngagementType,
  type ApiEnterpriseAlumniProfile,
  type ApiGraduationAlumni,
  type ApiGraduationCandidate,
  type ApiGraduationCeremony,
  type ApiGraduationCeremonyStatus,
  type ApiGraduationClearanceStatus,
  type ApiGraduationOverview,
  type ApiStudent,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { maskDatabaseId } from '../../lib/formatters'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState, KpiCard, OverviewSkeleton, SortableTableHeader, TableRowActions, sortTableRows, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'

type GraduationSection = 'overview'|'eligibility'|'clearances'|'ceremony'|'alumni'
type Dialog =
  | { kind: 'candidate' }
  | { kind: 'candidate-view'; row: ApiGraduationCandidate }
  | { kind: 'clearance'; row: ApiGraduationCandidate }
  | { kind: 'assignment'; row: ApiGraduationCandidate }
  | { kind: 'ceremony'; row?: ApiGraduationCeremony }
  | { kind: 'ceremony-view'; row: ApiGraduationCeremony }
  | { kind: 'alumni'; row?: ApiGraduationAlumni }
  | { kind: 'alumni-view'; row: ApiGraduationAlumni }
  | { kind: 'engagement'; row: ApiGraduationAlumni }

const links: Array<{ key: GraduationSection; label: string; href: string; icon: typeof LayoutDashboard }> = [
  { key: 'overview', label: 'Overview', href: '/graduation', icon: LayoutDashboard },
  { key: 'eligibility', label: 'Candidate eligibility', href: '/graduation/eligibility', icon: GraduationCap },
  { key: 'clearances', label: 'Clearance', href: '/graduation/clearances', icon: Check },
  { key: 'ceremony', label: 'Ceremony planning', href: '/graduation/ceremony', icon: CalendarDays },
  { key: 'alumni', label: 'Alumni records', href: '/graduation/alumni', icon: UsersRound },
]

const engagementTypes: ApiAlumniEngagementType[] =
  ['EVENT', 'MENTORSHIP', 'DONATION', 'CAREER_UPDATE', 'OUTREACH', 'OTHER']

function sectionFor(path: string): GraduationSection {
  if (path.endsWith('/eligibility')) return 'eligibility'
  if (path.endsWith('/clearances')) return 'clearances'
  if (path.endsWith('/ceremony')) return 'ceremony'
  if (path.endsWith('/alumni')) return 'alumni'
  return 'overview'
}

function errorText(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function display(value: string) {
  return value.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (letter) => letter.toUpperCase())
}

function dateLabel(value: string) {
  return new Date(`${value.slice(0, 10)}T00:00:00`).toLocaleDateString()
}

function dateTimeLabel(value: string | null) {
  if (!value) return '—'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString()
}

function todayLocal() {
  const date = new Date()
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function StatusBadge({ status }: { status: string }) {
  const tone = ['CLEARED', 'READY', 'GRADUATED', 'COMPLETED', 'CONFIRMED', 'CONSENTED'].includes(status)
    ? 'success' : ['BLOCKED', 'CANCELLED', 'WITHDRAWN'].includes(status)
      ? 'danger' : ['PENDING', 'PLANNING', 'GRADUATING'].includes(status) ? 'warning' : 'neutral'
  return <Badge tone={tone}>{display(status)}</Badge>
}

function EmptyState({ children }: { children: ReactNode }) {
  return <EmptyNotice>{children}</EmptyNotice>
}

function GraduationDetailGrid({ fields }: { fields: Array<[string, ReactNode]> }) {
  return <dl className="application-details-grid">
    {fields.map(([label, value]) => <div key={label} className="application-detail-field">
      <dt>{label}</dt><dd>{value}</dd>
    </div>)}
  </dl>
}

function FormError({ children }: { children: ReactNode }) {
  return <p className="scholarship-form-error" role="alert">{children}</p>
}

function moneyLabel(currency: string, value: number) {
  return new Intl.NumberFormat(undefined, { style: 'currency', currency }).format(value)
}

export function GraduationManagement() {
  const { can } = useAppContext()
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const section = sectionFor(pathname)
  const canRead = can('graduation.view')
  const canManage = can('graduation.manage')
  const canManageAlumni = canManage || can('graduation.alumni.manage')
  const [overview, setOverview] = useState<ApiGraduationOverview | null>(null)
  const [candidates, setCandidates] = useState<ApiGraduationCandidate[]>([])
  const [ceremonies, setCeremonies] = useState<ApiGraduationCeremony[]>([])
  const [alumni, setAlumni] = useState<ApiGraduationAlumni[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [dialog, setDialog] = useState<Dialog | null>(null)

  useEffect(() => {
    if (!canRead) return
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.graduationOverview(),
      admissionsApi.graduationCandidates(),
      admissionsApi.graduationCeremonies(),
      admissionsApi.graduationAlumni(),
    ]).then(([overviewRow, candidateRows, ceremonyRows, alumniRows]) => {
      if (!active) return
      setOverview(overviewRow)
      setCandidates(candidateRows)
      setCeremonies(ceremonyRows)
      setAlumni(alumniRows)
    }).catch((caught) => {
      if (active) setError(errorText(caught, 'Graduation records could not be loaded.'))
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [canRead, reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)
  const saved = () => {
    setDialog(null)
    refresh()
  }

  if (!canRead) {
    return <Card className="permission-empty"><h2>Permission required</h2>
      <p>Your role does not have access to graduation and alumni records.</p></Card>
  }

  return <div className="graduation-workspace module-workspace">
    <div className="module-toolbar">
      <nav className="staff-workspace-nav scholarship-tabs" aria-label="Graduation sections">
        {links.map(({ key, label, href, icon: Icon }) => <Link key={key} className={section === key ? 'active' : ''} to={href}><Icon size={15} />{label}</Link>)}
      </nav>
      <div className="toolbar-actions">
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
        {canManage && section === 'eligibility' && <Button type="button" size="sm" onClick={() => setDialog({ kind: 'candidate' })}>
          <Plus size={14} /> Add graduating candidate</Button>}
        {canManage && section === 'ceremony' && <Button type="button" size="sm" onClick={() => setDialog({ kind: 'ceremony' })}>
          <Plus size={14} /> Plan ceremony</Button>}
        {canManageAlumni && section === 'alumni' && <Button type="button" size="sm" onClick={() => setDialog({ kind: 'alumni' })}>
          <Plus size={14} /> Register historical alumnus</Button>}
      </div>
    </div>

    {loading ? section === 'overview' ? <OverviewSkeleton label="Loading graduation overview" /> : <Card><ContentSkeleton label="Loading graduation and alumni records" /></Card> :
      error ? <ErrorState title="Graduation records unavailable" description={error} onRetry={refresh} /> :
      section === 'overview' ? <GraduationOverview overview={overview} candidates={candidates}
        ceremonies={ceremonies} alumni={alumni} onNavigate={navigate} /> :
      section === 'eligibility' ? <CandidateTable rows={candidates} canManage={canManage}
        ceremonies={ceremonies} onView={(row) => setDialog({ kind: 'candidate-view', row })}
        onClearance={(row) => setDialog({ kind: 'clearance', row })}
        onAssign={(row) => setDialog({ kind: 'assignment', row })}
        onGraduate={async (row) => {
          try {
            await admissionsApi.graduateCandidate(row.id)
            toast.success(`Final graduation approval was requested for ${row.studentName}. An alumni profile will be created after approval.`)
            refresh()
          } catch (caught) { toast.error(errorText(caught, 'Graduation approval could not be requested.')) }
        }} /> :
      section === 'clearances' ? <CandidateTable rows={candidates} canManage={canManage}
        ceremonies={ceremonies} clearanceView onView={(row) => setDialog({ kind: 'candidate-view', row })}
        onClearance={(row) => setDialog({ kind: 'clearance', row })}
        onAssign={(row) => setDialog({ kind: 'assignment', row })}
        onGraduate={async (row) => {
          try {
            await admissionsApi.graduateCandidate(row.id)
            toast.success(`Final graduation approval was requested for ${row.studentName}. An alumni profile will be created after approval.`)
            refresh()
          } catch (caught) { toast.error(errorText(caught, 'Graduation approval could not be requested.')) }
        }} /> :
      section === 'ceremony' ? <CeremonyTable rows={ceremonies} canManage={canManage}
        onView={(row) => setDialog({ kind: 'ceremony-view', row })}
        onEdit={(row) => setDialog({ kind: 'ceremony', row })}
        onUpdate={async (row, status) => {
          try {
            const updated = await admissionsApi.updateGraduationCeremony(row.id, {
              name: row.name, ceremonyDate: row.ceremonyDate, venue: row.venue, notes: row.notes, status,
            })
            setCeremonies((current) => current.map((item) => item.id === updated.id ? updated : item))
            toast.success(`Ceremony marked ${display(status).toLowerCase()}.`)
          } catch (caught) { toast.error(errorText(caught, 'Ceremony status could not be updated.')) }
        }}
        /> :
      <><AlumniTable rows={alumni} canManage={canManageAlumni}
        onView={(row) => setDialog({ kind: 'alumni-view', row })}
        onEdit={(row) => setDialog({ kind: 'alumni', row })}
        onEngagement={(row) => setDialog({ kind: 'engagement', row })} />
        <AlumniChaptersPanel canManage={canManageAlumni} /></>}

    {dialog?.kind === 'candidate' && <CandidateDialog onClose={() => setDialog(null)} onSaved={saved} />}
    {dialog?.kind === 'candidate-view' && <CandidateViewDialog row={dialog.row} onClose={() => setDialog(null)} />}
    {dialog?.kind === 'clearance' && <ClearanceDialog row={dialog.row} onClose={() => setDialog(null)} onSaved={saved} />}
    {dialog?.kind === 'assignment' && <CandidateCeremonyDialog row={dialog.row} ceremonies={ceremonies}
      onClose={() => setDialog(null)} onSaved={saved} />}
    {dialog?.kind === 'ceremony' && <CeremonyDialog row={dialog.row} onClose={() => setDialog(null)} onSaved={saved} />}
    {dialog?.kind === 'ceremony-view' && <CeremonyViewDialog row={dialog.row} candidates={candidates} onClose={() => setDialog(null)} />}
    {dialog?.kind === 'alumni' && <AlumniDialog row={dialog.row} onClose={() => setDialog(null)} onSaved={saved} />}
    {dialog?.kind === 'alumni-view' && <AlumniViewDialog row={dialog.row} onClose={() => setDialog(null)} />}
    {dialog?.kind === 'engagement' && <EngagementDialog row={dialog.row} canManage={canManageAlumni} onClose={() => setDialog(null)}
      onCreated={() => { refresh() }} />}
  </div>
}

function GraduationOverview({ overview, candidates, ceremonies, alumni, onNavigate }: {
  overview: ApiGraduationOverview | null; candidates: ApiGraduationCandidate[]
  ceremonies: ApiGraduationCeremony[]; alumni: ApiGraduationAlumni[]; onNavigate: (path: string) => void
}) {
  const consentedAlumni = alumni.filter((row) => row.contactConsent).length
  const consentRate = alumni.length ? Math.round(consentedAlumni / alumni.length * 100) : 0
  const metrics = [
    { label: 'Graduation candidates', value: overview?.candidates ?? 0, detail: 'Registered for graduation', icon: GraduationCap, tone: 'blue' as const },
    { label: 'Ready to graduate', value: overview?.readyToGraduate ?? 0, detail: 'All clearance checks passed', icon: Check, tone: 'teal' as const },
    { label: 'Finance holds', value: overview?.financeBlocked ?? 0, detail: 'Outstanding student balances', icon: CreditCard, tone: 'amber' as const },
    { label: 'Library holds', value: overview?.libraryBlocked ?? 0, detail: 'Unreturned library items', icon: ClipboardList, tone: 'purple' as const },
    { label: 'Upcoming ceremonies', value: overview?.upcomingCeremonies ?? 0, detail: 'Planned and confirmed', icon: CalendarDays, tone: 'blue' as const },
    { label: 'Alumni profiles', value: overview?.alumni ?? 0, detail: 'Registered graduates', icon: UsersRound, tone: 'teal' as const },
    { label: 'Alumni contact consent', value: `${consentRate}%`, detail: `${consentedAlumni} of ${alumni.length} profiles opted in`, icon: ShieldCheck, tone: 'purple' as const },
  ]
  const upcoming = ceremonies.filter((row) => row.status === 'PLANNING' || row.status === 'CONFIRMED')
    .slice(0, 5)
  const needsAttention = candidates.filter((row) => row.studentStatus !== 'GRADUATED' && !row.readyToGraduate).slice(0, 6)
  return <>
    <div className="stats-grid module-kpi-strip graduation-metrics">{metrics.map((metric) =>
      <KpiCard key={metric.label} {...metric} value={String(metric.value)} />)}</div>
    <div className="graduation-overview-grid">
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Candidate readiness</h4>
        <p>Academic review and live finance and library clearance checks.</p></div></div>
        {needsAttention.length ? <div className="graduation-list">{needsAttention.map((row) => <div key={row.id}>
          <span><strong>{row.studentName}</strong><small>{row.studentNumber} · {row.programmeName} · {row.candidateReference}</small></span>
            <StatusBadge status={row.academicClearance} />
            {!row.financeCleared && <StatusBadge status="BLOCKED" />}
            {!row.libraryCleared && <StatusBadge status="BLOCKED" />}
        </div>)}</div> : <EmptyState>All current candidates have completed their clearances.</EmptyState>}
        <Button type="button" size="sm" variant="outline" onClick={() => onNavigate('/graduation/clearances')}>Review clearances</Button>
      </Card>
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Upcoming ceremonies</h4>
        <p>Schedules, venues, and candidate allocations.</p></div></div>
        {upcoming.length ? <div className="graduation-list">{upcoming.map((row) => <div key={row.id}>
          <span><strong>{row.name}</strong><small>{dateLabel(row.ceremonyDate)} · {row.venue} · {row.candidateCount} candidates</small></span>
          <StatusBadge status={row.status} />
        </div>)}</div> : <EmptyState>No upcoming ceremonies are planned.</EmptyState>}
        <Button type="button" size="sm" variant="outline" onClick={() => onNavigate('/graduation/ceremony')}>Plan ceremonies</Button>
      </Card>
    </div>
  </>
}

function CandidateTable({ rows, canManage, ceremonies, onView, clearanceView = false, onClearance, onAssign, onGraduate }: {
  rows: ApiGraduationCandidate[]; canManage: boolean; ceremonies: ApiGraduationCeremony[]
  onView: (row: ApiGraduationCandidate) => void
  clearanceView?: boolean; onClearance: (row: ApiGraduationCandidate) => void
  onAssign: (row: ApiGraduationCandidate) => void; onGraduate: (row: ApiGraduationCandidate) => void
}) {
  const candidates = rows.filter((row) => row.studentStatus !== 'GRADUATED')
  const [sortKey, setSortKey] = useState<'studentName' | 'programmeName' | 'academicClearance' | 'financeCleared' | 'libraryCleared' | 'ceremonyName' | 'readyToGraduate'>('studentName')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedCandidates = sortTableRows(candidates, (row) => {
    if (sortKey === 'financeCleared' || sortKey === 'libraryCleared' || sortKey === 'readyToGraduate') return row[sortKey] ? 'Yes' : 'No'
    return row[sortKey]
  }, sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div>
    <h4>{clearanceView ? 'Graduation clearances' : 'Graduation candidates'}</h4>
    <p>{clearanceView ? 'Academic decisions are recorded; finance and library checks use live institutional records.' :
      'Candidates are drawn from students whose completion status has been approved.'}</p>
  </div></div>
    {candidates.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Candidate" sortKey="studentName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Programme / cohort" sortKey="programmeName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Academic" sortKey="academicClearance" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Finance" sortKey="financeCleared" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Library" sortKey="libraryCleared" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Ceremony / seat" sortKey="ceremonyName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Readiness" sortKey="readyToGraduate" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Actions</th>
    </tr></thead><tbody>{sortedCandidates.map((row) => {
      const completedCeremony = row.ceremonyStatus === 'COMPLETED'
      const canRequestGraduation = row.readyToGraduate
      const awaitingApproval = row.graduationRequestStatus === 'PENDING'
      return <tr key={row.id}>
        <td><strong>{row.studentName}</strong><small>{row.studentNumber} · {row.candidateReference}</small></td>
        <td>{row.programmeName}<small>{row.cohortYear} cohort</small></td>
        <td><StatusBadge status={row.academicClearance} />{row.academicClearanceNote &&
          <small className="graduation-cell-note">{row.academicClearanceNote}</small>}</td>
        <td><StatusBadge status={row.financeCleared ? 'CLEARED' : 'BLOCKED'} />
          {row.financeBalances.filter((balance) => balance.balance > 0).map((balance) =>
            <small className="graduation-cell-note" key={balance.currency}>{moneyLabel(balance.currency, balance.balance)} due</small>)}</td>
        <td><StatusBadge status={row.libraryCleared ? 'CLEARED' : 'BLOCKED'} />
          {!row.libraryCleared && <small className="graduation-cell-note">{row.outstandingLibraryLoans} unreturned loan(s)</small>}</td>
        <td>{row.ceremonyName ?? 'Not assigned'}<small>{row.seatNumber ? `Seat ${row.seatNumber}` :
          row.ceremonyDate ? dateLabel(row.ceremonyDate) : ''}</small></td>
        <td><StatusBadge status={awaitingApproval ? 'PENDING' : canRequestGraduation ? 'READY' : 'PENDING'} />
          {awaitingApproval && <small className="graduation-cell-note">Awaiting independent lifecycle approval</small>}
          {row.academicClearance === 'CLEARED' && row.financeCleared && row.libraryCleared
            && !completedCeremony && <small className="graduation-cell-note">Awaiting completed ceremony</small>}</td>
        <td><TableRowActions actions={[
          { label: 'View candidate details', icon: Eye, onClick: () => onView(row) },
          ...(canManage ? [
            { label: 'Academic clearance review', icon: ClipboardCheck, onClick: () => onClearance(row) },
            { label: 'Assign ceremony', icon: CalendarDays, disabled: !ceremonies.some((ceremony) => ceremony.status === 'PLANNING' || ceremony.status === 'CONFIRMED'), onClick: () => onAssign(row) },
            ...(canRequestGraduation ? [{ label: row.graduationRequestStatus === 'REJECTED' ? 'Resubmit graduation approval' : 'Request graduation approval', icon: Send, tone: 'success' as const, onClick: () => onGraduate(row) }] : []),
          ] : []),
        ]} /></td>
      </tr>
    })}</tbody></table></div> : <EmptyState>No graduation candidates have been registered.</EmptyState>}
  </Card>
}

function CandidateViewDialog({ row, onClose }: { row: ApiGraduationCandidate; onClose: () => void }) {
  const outstandingBalances = row.financeBalances.filter((balance) => balance.balance > 0)
    .map((balance) => `${moneyLabel(balance.currency, balance.balance)} due`)
  return <ModalShell title={row.studentName}
    description={`${row.studentNumber} · ${row.candidateReference}`}
    onClose={onClose} footer={<Button type="button" variant="outline" onClick={onClose}>Close</Button>}>
    <GraduationDetailGrid fields={[
      ['Programme', row.programmeName],
      ['Cohort year', String(row.cohortYear)],
      ['Student status', display(row.studentStatus)],
      ['Academic clearance', <StatusBadge status={row.academicClearance} />],
      ['Academic clearance note', row.academicClearanceNote || 'No note recorded'],
      ['Finance clearance', <StatusBadge status={row.financeCleared ? 'CLEARED' : 'BLOCKED'} />],
      ['Outstanding balances', outstandingBalances.length ? outstandingBalances.join(', ') : 'None recorded'],
      ['Library clearance', <StatusBadge status={row.libraryCleared ? 'CLEARED' : 'BLOCKED'} />],
      ['Outstanding library loans', String(row.outstandingLibraryLoans)],
      ['Ceremony', row.ceremonyName ?? 'Not assigned'],
      ['Ceremony date', row.ceremonyDate ? dateLabel(row.ceremonyDate) : '—'],
      ['Seat number', row.seatNumber ?? '—'],
      ['Graduation approval', <StatusBadge status={row.graduationRequestStatus ?? 'NOT SUBMITTED'} />],
      ['Ready to graduate', <StatusBadge status={row.readyToGraduate ? 'READY' : 'PENDING'} />],
      ['Candidate added', dateTimeLabel(row.createdAt)],
      ['Last updated', dateTimeLabel(row.updatedAt)],
      ['Graduated at', dateTimeLabel(row.graduatedAt)],
    ]} />
  </ModalShell>
}

function CeremonyTable({ rows, canManage, onView, onEdit, onUpdate }: {
  rows: ApiGraduationCeremony[]; canManage: boolean; onView: (row: ApiGraduationCeremony) => void; onEdit: (row: ApiGraduationCeremony) => void
  onUpdate: (row: ApiGraduationCeremony, status: ApiGraduationCeremonyStatus) => void
}) {
  const [sortKey, setSortKey] = useState<'name' | 'ceremonyDate' | 'venue' | 'candidateCount' | 'status'>('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedRows = sortTableRows(rows, (row) => row[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Ceremony schedule</h4>
    <p>Plan event details, confirm arrangements, and complete ceremonies after they take place.</p></div></div>
    {rows.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Event" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Date" sortKey="ceremonyDate" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Venue" sortKey="venue" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Candidates" sortKey="candidateCount" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Actions</th>
    </tr></thead><tbody>{sortedRows.map((row) => <tr key={row.id}>
      <td><strong>{row.name}</strong><small>{row.notes || 'No planning notes'}</small></td>
      <td>{dateLabel(row.ceremonyDate)}</td><td>{row.venue}</td><td>{row.candidateCount}</td>
      <td><StatusBadge status={row.status} /></td>
      <td><TableRowActions actions={[
        { label: 'View ceremony details', icon: Eye, onClick: () => onView(row) },
        ...(canManage && !['COMPLETED', 'CANCELLED'].includes(row.status) ? [
          { label: 'Edit ceremony', icon: Pencil, onClick: () => onEdit(row) },
          ...(row.status === 'PLANNING' ? [{ label: 'Confirm ceremony', icon: Check, tone: 'success' as const, onClick: () => onUpdate(row, 'CONFIRMED') }] : []),
          ...(row.status === 'CONFIRMED' ? [
            { label: 'Complete ceremony', icon: CheckCircle2, tone: 'success' as const, disabled: row.ceremonyDate > todayLocal(), onClick: () => onUpdate(row, 'COMPLETED') },
            { label: 'Cancel ceremony', icon: X, tone: 'danger' as const, confirmMessage: `Cancel ceremony "${row.name}"?`, onClick: () => onUpdate(row, 'CANCELLED') },
          ] : []),
        ] : []),
      ]} /></td>
    </tr>)}</tbody></table></div> : <EmptyState>No graduation ceremonies have been planned.</EmptyState>}
  </Card>
}

function CeremonyViewDialog({ row, candidates, onClose }: {
  row: ApiGraduationCeremony; candidates: ApiGraduationCandidate[]; onClose: () => void
}) {
  const assignedCandidates = candidates.filter((candidate) => candidate.ceremonyId === row.id)
    .sort((left, right) => (left.seatNumber ?? '').localeCompare(right.seatNumber ?? ''))
  return <ModalShell title={row.name}
    description={`${dateLabel(row.ceremonyDate)} · ${row.venue}`}
    onClose={onClose} footer={<Button type="button" variant="outline" onClick={onClose}>Close</Button>}>
    <GraduationDetailGrid fields={[
      ['Ceremony date', dateLabel(row.ceremonyDate)],
      ['Venue', row.venue],
      ['Status', <StatusBadge status={row.status} />],
      ['Assigned candidates', String(row.candidateCount)],
      ['Planning notes', row.notes || 'No planning notes'],
      ['Plan created', dateTimeLabel(row.createdAt)],
      ['Last updated', dateTimeLabel(row.updatedAt)],
    ]} />
    <section className="application-details-section">
      <div className="student-section-heading"><UsersRound size={15} /><h3>Assigned candidates ({assignedCandidates.length})</h3></div>
      {assignedCandidates.length ? <div className="application-results-table-wrap" role="region" aria-label="Assigned graduation candidates" tabIndex={0}>
        <table className="application-results-table">
          <thead><tr><th>Candidate</th><th>Programme</th><th>Seat</th><th>Readiness</th></tr></thead>
          <tbody>{assignedCandidates.map((candidate) => <tr key={candidate.id}>
            <td><strong>{candidate.studentName}</strong><small>{candidate.studentNumber}</small></td>
            <td>{candidate.programmeName}</td>
            <td>{candidate.seatNumber ?? '—'}</td>
            <td><StatusBadge status={candidate.readyToGraduate ? 'READY' : 'PENDING'} /></td>
          </tr>)}</tbody>
        </table>
      </div> : <EmptyState>No candidates are assigned to this ceremony.</EmptyState>}
    </section>
  </ModalShell>
}

function AlumniTable({ rows, canManage, onView, onEdit, onEngagement }: {
  rows: ApiGraduationAlumni[]; canManage: boolean; onView: (row: ApiGraduationAlumni) => void; onEdit: (row: ApiGraduationAlumni) => void
  onEngagement: (row: ApiGraduationAlumni) => void
}) {
  const [sortKey, setSortKey] = useState<'graduateName' | 'programmeName' | 'graduatedOn' | 'career' | 'preferredEmail' | 'contactConsent'>('graduateName')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedRows = sortTableRows(rows, (row) => {
    if (sortKey === 'career') return `${row.currentEmployer ?? ''} ${row.occupation ?? ''} ${row.city ?? ''}`
    if (sortKey === 'contactConsent') return row.contactConsent ? 'Consented' : 'Not consented'
    return row[sortKey]
  }, sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Alumni directory</h4>
    <p>Graduate profiles, contact consent, career information, and engagement history.</p></div></div>
    {rows.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Graduate" sortKey="graduateName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Award programme" sortKey="programmeName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Graduated" sortKey="graduatedOn" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Career / location" sortKey="career" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Contact" sortKey="preferredEmail" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Consent" sortKey="contactConsent" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Actions</th>
    </tr></thead><tbody>{sortedRows.map((row) => <tr key={row.id}>
      <td><strong>{row.graduateName}</strong><small>{row.studentNumber}</small></td>
      <td>{row.programmeName}</td><td>{dateLabel(row.graduatedOn)}</td>
      <td>{row.currentEmployer || 'Employer not recorded'}<small>{[row.occupation, row.city].filter(Boolean).join(' · ') || 'Career details not recorded'}</small></td>
      <td>{row.preferredEmail}<small>{row.preferredPhone || 'No phone recorded'}</small></td>
      <td><StatusBadge status={row.contactConsent ? 'CONSENTED' : 'NOT CONSENTED'} /></td>
      <td><TableRowActions actions={[
        { label: 'View alumni profile', icon: Eye, onClick: () => onView(row) },
        { label: 'Alumni engagement', icon: HeartHandshake, onClick: () => onEngagement(row) },
        ...(canManage ? [{ label: 'Edit alumni profile', icon: Pencil, onClick: () => onEdit(row) }] : []),
      ]} /></td>
    </tr>)}</tbody></table></div> : <EmptyState>No alumni profiles have been registered.</EmptyState>}
  </Card>
}

function CandidateDialog({ onClose, onSaved }: { onClose: () => void; onSaved: () => void }) {
  const [query, setQuery] = useState('')
  const [students, setStudents] = useState<ApiStudent[]>([])
  const [studentId, setStudentId] = useState('')
  const [cohortYear, setCohortYear] = useState(String(new Date().getFullYear()))
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  useEffect(() => {
    let active = true
    const timer = window.setTimeout(() => {
      void admissionsApi.students(query, 'GRADUATING', 0, 25).then((page) => {
        if (active) setStudents(page.content)
      }).catch((caught) => {
        if (active) setError(errorText(caught, 'Graduating student options could not be loaded.'))
      })
    }, 180)
    return () => { active = false; window.clearTimeout(timer) }
  }, [query])
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setBusy(true); setError('')
    try {
      await admissionsApi.createGraduationCandidate({ studentId, cohortYear: Number(cohortYear) })
      toast.success('Graduation candidate added.')
      onSaved()
    } catch (caught) { setError(errorText(caught, 'Candidate could not be added.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Add graduation candidate"
    description="Only students with an approved completion status can be nominated."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="graduation-candidate-form" disabled={!studentId} loading={busy}>Add candidate</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="graduation-candidate-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Search graduating students<input value={query} onChange={(event) => {
        setQuery(event.target.value); setStudentId('')
      }} placeholder="Name or student number" autoComplete="off" /></label>
      <label className="modal-form-wide">Student<select value={studentId} onChange={(event) => setStudentId(event.target.value)} required>
        <option value="">Select a student approved for completion</option>
        {students.map((student) => <option key={student.id} value={student.id}>
          {student.studentNumber} · {student.firstName} {student.lastName}</option>)}
      </select></label>
      <label>Graduation cohort year<input type="number" min={1900} max={2100} required value={cohortYear}
        onChange={(event) => setCohortYear(event.target.value)} /></label>
    </form>
  </ModalShell>
}

function ClearanceDialog({ row, onClose, onSaved }: {
  row: ApiGraduationCandidate; onClose: () => void; onSaved: () => void
}) {
  const [status, setStatus] = useState<ApiGraduationClearanceStatus>(
    row.academicClearance === 'PENDING' ? 'CLEARED' : row.academicClearance)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true); setError('')
    try {
      await admissionsApi.updateGraduationAcademicClearance(row.id, {
        status, note: String(form.get('note')).trim(),
      })
      toast.success(`Academic clearance marked ${display(status).toLowerCase()}.`)
      onSaved()
    } catch (caught) { setError(errorText(caught, 'Academic clearance could not be updated.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={`Academic review · ${row.candidateReference}`}
    description={`${row.studentName} · ${row.programmeName}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="graduation-clearance-form" loading={busy}>Save decision</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="graduation-clearance-form" onSubmit={(event) => void submit(event)}>
      <label>Academic clearance<select value={status} onChange={(event) =>
        setStatus(event.target.value as ApiGraduationClearanceStatus)}>
        <option value="CLEARED">Cleared</option><option value="BLOCKED">Blocked</option>
      </select></label>
      <label className="modal-form-wide">Decision note{status === 'BLOCKED' && ' (required)'}
        <textarea name="note" rows={4} maxLength={1200} required={status === 'BLOCKED'}
          defaultValue={row.academicClearanceNote} /></label>
      <p className="modal-form-wide graduation-modal-note">Finance and library clearance are calculated from current ledger balances and unreturned library loans.</p>
    </form>
  </ModalShell>
}

function CandidateCeremonyDialog({ row, ceremonies, onClose, onSaved }: {
  row: ApiGraduationCandidate; ceremonies: ApiGraduationCeremony[]; onClose: () => void; onSaved: () => void
}) {
  const [ceremonyId, setCeremonyId] = useState(row.ceremonyId ?? '')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const options = ceremonies.filter((ceremony) =>
    ceremony.status === 'PLANNING' || ceremony.status === 'CONFIRMED')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      await admissionsApi.assignGraduationCeremony(row.id, {
        ceremonyId: ceremonyId || null,
        seatNumber: String(form.get('seatNumber')).trim() || null,
      })
      toast.success(ceremonyId ? 'Candidate assigned to ceremony.' : 'Candidate ceremony assignment removed.')
      onSaved()
    } catch (caught) { setError(errorText(caught, 'Ceremony assignment could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Assign ceremony and seat"
    description={`${row.studentName} · ${row.candidateReference}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="graduation-assignment-form" loading={busy}>Save assignment</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="graduation-assignment-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Ceremony<select value={ceremonyId} onChange={(event) => setCeremonyId(event.target.value)}>
        <option value="">Not assigned</option>{options.map((ceremony) => <option key={ceremony.id} value={ceremony.id}>
          {ceremony.name} · {dateLabel(ceremony.ceremonyDate)}</option>)}
      </select></label>
      <label>Seat number<input name="seatNumber" maxLength={24} defaultValue={row.seatNumber ?? ''} disabled={!ceremonyId} /></label>
    </form>
  </ModalShell>
}

function CeremonyDialog({ row, onClose, onSaved }: {
  row?: ApiGraduationCeremony; onClose: () => void; onSaved: () => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const availableStatuses: ApiGraduationCeremonyStatus[] = row?.status === 'CONFIRMED'
    ? ['CONFIRMED', 'COMPLETED', 'CANCELLED'] : ['PLANNING', 'CONFIRMED', 'CANCELLED']
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      const payload = {
        name: String(form.get('name')).trim(),
        ceremonyDate: String(form.get('ceremonyDate')),
        venue: String(form.get('venue')).trim(),
        notes: String(form.get('notes')).trim(),
      }
      if (row) {
        await admissionsApi.updateGraduationCeremony(row.id, {
          ...payload, status: String(form.get('status')) as ApiGraduationCeremonyStatus,
        })
      } else {
        await admissionsApi.createGraduationCeremony(payload)
      }
      toast.success(row ? 'Graduation ceremony updated.' : 'Graduation ceremony planned.')
      onSaved()
    } catch (caught) { setError(errorText(caught, 'Ceremony could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={row ? 'Update ceremony plan' : 'Plan graduation ceremony'}
    description="Confirm event details before assigning candidates."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="graduation-ceremony-form" loading={busy}>{row ? 'Save changes' : 'Create ceremony'}</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="graduation-ceremony-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Ceremony name<input name="name" required maxLength={180} defaultValue={row?.name ?? ''} /></label>
      <label>Date<input name="ceremonyDate" type="date" required defaultValue={row?.ceremonyDate.slice(0, 10) ?? ''} /></label>
      <label>Venue<input name="venue" required maxLength={180} defaultValue={row?.venue ?? ''} /></label>
      <label className="modal-form-wide">Planning notes<textarea name="notes" rows={3} maxLength={1200} defaultValue={row?.notes ?? ''} /></label>
      {row && <label>Status<select name="status" defaultValue={row.status}>
        {availableStatuses.map((status) => <option key={status} value={status}>{display(status)}</option>)}
      </select></label>}
    </form>
  </ModalShell>
}

function AlumniDialog({ row, onClose, onSaved }: {
  row?: ApiGraduationAlumni; onClose: () => void; onSaved: () => void
}) {
  const [query, setQuery] = useState('')
  const [students, setStudents] = useState<ApiStudent[]>([])
  const [studentId, setStudentId] = useState('')
  const [graduatedOn, setGraduatedOn] = useState(todayLocal())
  const [preferredEmail, setPreferredEmail] = useState(row?.preferredEmail ?? '')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  useEffect(() => {
    if (row) return
    let active = true
    const timer = window.setTimeout(() => {
      void admissionsApi.students(query, 'GRADUATED', 0, 25).then((page) => {
        if (active) setStudents(page.content)
      }).catch((caught) => {
        if (active) setError(errorText(caught, 'Graduated student options could not be loaded.'))
      })
    }, 180)
    return () => { active = false; window.clearTimeout(timer) }
  }, [query, row])
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true); setError('')
    try {
      if (row) {
        await admissionsApi.updateGraduationAlumni(row.id, {
          preferredEmail: String(form.get('preferredEmail')).trim(),
          preferredPhone: String(form.get('preferredPhone')).trim(),
          contactConsent: form.get('contactConsent') === 'on',
          currentEmployer: String(form.get('currentEmployer')).trim(),
          occupation: String(form.get('occupation')).trim(),
          city: String(form.get('city')).trim(),
          linkedinUrl: String(form.get('linkedinUrl')).trim(),
          engagementNotes: String(form.get('engagementNotes')).trim(),
        })
      } else {
        await admissionsApi.createGraduationAlumni({
          studentId, graduatedOn, preferredEmail: String(form.get('preferredEmail')).trim(),
          preferredPhone: String(form.get('preferredPhone')).trim(),
        })
      }
      toast.success(row ? 'Alumni profile updated.' : 'Historical alumni profile registered.')
      onSaved()
    } catch (caught) { setError(errorText(caught, 'Alumni profile could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={row ? `Edit alumni · ${row.studentNumber}` : 'Register historical alumnus'}
    description={row ? `${row.graduateName} · ${row.programmeName}` : 'Add a graduate whose student status is already GRADUATED.'}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="graduation-alumni-form" disabled={!row && !studentId} loading={busy}>
        {row ? 'Save profile' : 'Register alumnus'}</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid" id="graduation-alumni-form" onSubmit={(event) => void submit(event)}>
      {row ? <label className="modal-form-wide">Graduate<input readOnly value={`${row.studentNumber} · ${row.graduateName}`} /></label> :
        <>
          <label className="modal-form-wide">Search graduated students<input value={query} onChange={(event) => {
            setQuery(event.target.value); setStudentId('')
          }} placeholder="Name or student number" autoComplete="off" /></label>
          <label className="modal-form-wide">Student<select value={studentId} onChange={(event) => {
            const student = students.find((item) => item.id === event.target.value)
            setStudentId(event.target.value)
            if (student) setPreferredEmail(student.email)
          }} required>
            <option value="">Select a graduated student</option>{students.map((student) =>
              <option key={student.id} value={student.id}>{student.studentNumber} · {student.firstName} {student.lastName}</option>)}
          </select></label>
          <label>Graduation date<input type="date" value={graduatedOn} onChange={(event) => setGraduatedOn(event.target.value)} required /></label>
        </>}
      <label className="modal-form-wide">Preferred email<input name="preferredEmail" type="email" required maxLength={180}
        value={preferredEmail} onChange={(event) => setPreferredEmail(event.target.value)} /></label>
      <label>Preferred phone<PhoneNumberInput name="preferredPhone" defaultValue={row?.preferredPhone ?? ''} /></label>
      {row && <>
        <label>Current employer<input name="currentEmployer" maxLength={180} defaultValue={row.currentEmployer ?? ''} /></label>
        <label>Occupation<input name="occupation" maxLength={140} defaultValue={row.occupation ?? ''} /></label>
        <label>City<input name="city" maxLength={120} defaultValue={row.city ?? ''} /></label>
        <label className="modal-form-wide">LinkedIn profile<input name="linkedinUrl" type="url" maxLength={500} defaultValue={row.linkedinUrl ?? ''} /></label>
        <label className="graduation-consent-toggle"><input name="contactConsent" type="checkbox" defaultChecked={row.contactConsent} />
          Graduate has consented to alumni outreach</label>
        <label className="modal-form-wide">Engagement notes<textarea name="engagementNotes" rows={3} maxLength={3000} defaultValue={row.engagementNotes} /></label>
      </>}
    </form>
  </ModalShell>
}

function AlumniViewDialog({ row, onClose }: { row: ApiGraduationAlumni; onClose: () => void }) {
  const [entries, setEntries] = useState<ApiAlumniEngagement[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.alumniEngagements(row.id).then((rows) => {
      if (active) setEntries(rows)
    }).catch((caught) => {
      if (active) setError(errorText(caught, 'Alumni engagement history could not be loaded.'))
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [row.id, reloadKey])
  return <ModalShell title={row.graduateName}
    description={`${row.studentNumber} · ${row.programmeName}`}
    onClose={onClose} footer={<Button type="button" variant="outline" onClick={onClose}>Close</Button>}>
    <GraduationDetailGrid fields={[
      ['Programme', row.programmeName],
      ['Graduation date', dateLabel(row.graduatedOn)],
      ['Preferred email', row.preferredEmail],
      ['Preferred phone', row.preferredPhone ?? 'Not recorded'],
      ['Contact consent', <StatusBadge status={row.contactConsent ? 'CONSENTED' : 'NOT CONSENTED'} />],
      ['Current employer', row.currentEmployer ?? 'Not recorded'],
      ['Occupation', row.occupation ?? 'Not recorded'],
      ['City', row.city ?? 'Not recorded'],
      ['LinkedIn profile', row.linkedinUrl ?? 'Not recorded'],
      ['Engagement notes', row.engagementNotes || 'No notes recorded'],
      ['Profile created', dateTimeLabel(row.createdAt)],
      ['Last updated', dateTimeLabel(row.updatedAt)],
    ]} />
    <section className="application-details-section">
      <div className="student-section-heading"><HeartHandshake size={15} /><h3>Engagement history</h3></div>
      {error && <FormError>{error}<Button type="button" size="sm" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button></FormError>}
      {loading ? <ContentSkeleton compact label="Loading alumni engagement history" /> :
        entries.length ? <div className="graduation-engagement-list">{entries.map((entry) => <article key={entry.id}>
          <div><strong>{entry.title}</strong><StatusBadge status={entry.type} /></div>
          <p>{entry.description}</p><small>{dateLabel(entry.occurredOn)} · Recorded by {entry.createdByName}</small>
        </article>)}</div> : !error && <EmptyState>No alumni engagement records have been logged.</EmptyState>}
    </section>
  </ModalShell>
}

function EngagementDialog({ row, canManage, onClose, onCreated }: {
  row: ApiGraduationAlumni; canManage: boolean; onClose: () => void; onCreated: () => void
}) {
  const [entries, setEntries] = useState<ApiAlumniEngagement[]>([])
  const [busy, setBusy] = useState(false)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  useEffect(() => {
    let active = true
    setLoading(true); setError('')
    void admissionsApi.alumniEngagements(row.id).then((rows) => {
      if (active) setEntries(rows)
    }).catch((caught) => {
      if (active) setError(errorText(caught, 'Alumni engagement history could not be loaded.'))
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [row.id, reloadKey])
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true); setError('')
    try {
      const saved = await admissionsApi.createAlumniEngagement(row.id, {
        type: String(form.get('type')) as ApiAlumniEngagementType,
        title: String(form.get('title')).trim(),
        description: String(form.get('description')).trim(),
        occurredOn: String(form.get('occurredOn')),
      })
      setEntries((current) => [saved, ...current])
      onCreated()
      formElement.reset()
      toast.success('Alumni engagement recorded.')
    } catch (caught) { setError(errorText(caught, 'Engagement could not be recorded.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={`Engagement · ${row.graduateName}`}
    description={`${row.studentNumber} · ${row.programmeName}`}
    onClose={onClose} footer={<Button type="button" variant="outline" onClick={onClose}>Close</Button>}>
    {error && <FormError>{error}<Button type="button" size="sm" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button></FormError>}
    {loading ? <ContentSkeleton compact label="Loading alumni engagement history" /> :
      entries.length ? <div className="graduation-engagement-list">{entries.map((entry) => <article key={entry.id}>
        <div><strong>{entry.title}</strong><StatusBadge status={entry.type} /></div>
        <p>{entry.description}</p><small>{dateLabel(entry.occurredOn)} · Recorded by {entry.createdByName}</small>
      </article>)}</div> : <EmptyState>No alumni engagement records have been logged.</EmptyState>}
    {canManage && <form className="modal-form-grid graduation-engagement-form" onSubmit={(event) => void submit(event)}>
      <h3 className="modal-form-wide">Log engagement</h3>
      <label>Type<select name="type" defaultValue="OUTREACH">{engagementTypes.map((type) =>
        <option key={type} value={type}>{display(type)}</option>)}</select></label>
      <label>Date<input name="occurredOn" type="date" required defaultValue={todayLocal()} /></label>
      <label className="modal-form-wide">Title<input name="title" required maxLength={180} /></label>
      <label className="modal-form-wide">Details<textarea name="description" rows={3} required maxLength={2000} /></label>
      <Button type="submit" disabled={busy} loading={busy}>Save engagement</Button>
    </form>}
  </ModalShell>
}

function AlumniChaptersPanel({ canManage }: { canManage: boolean }) {
  const [chapters, setChapters] = useState<ApiAlumniChapter[]>([])
  const [profiles, setProfiles] = useState<ApiEnterpriseAlumniProfile[]>([])
  const [membersByChapter, setMembersByChapter] = useState<Record<string, ApiAlumniChapterMembership[]>>({})
  const [expandedChapterId, setExpandedChapterId] = useState('')
  const [error, setError] = useState('')
  const [busyId, setBusyId] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [sortKey, setSortKey] = useState<'name' | 'region' | 'members' | 'status'>('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')

  useEffect(() => {
    let active = true
    void Promise.all([
      admissionsApi.alumniChapters().catch(() => [] as ApiAlumniChapter[]),
      admissionsApi.enterpriseAlumniProfiles().catch(() => [] as ApiEnterpriseAlumniProfile[]),
    ]).then(([chapterRows, profileRows]) => {
      if (!active) return
      setChapters(chapterRows)
      setProfiles(profileRows)
      setError('')
    }).catch((caught: unknown) => { if (active) setError(errorText(caught, 'Alumni chapters could not be loaded.')) })
    return () => { active = false }
  }, [reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)
  const sortBy = (key: string) => {
    if (key === sortKey) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key as typeof sortKey); setSortDirection('ascending') }
  }
  const sortedChapters = sortTableRows(chapters, (chapter) => ({
    name: chapter.name, region: chapter.region, members: chapter.memberCount,
    status: chapter.active ? 'Active' : 'Inactive',
  }[sortKey]), sortDirection)
  const profileLabel = (profileId: string) => {
    const profile = profiles.find((row) => row.id === profileId)
    return profile ? `${profile.email ?? maskDatabaseId(profile.studentId)} · ${profile.programmeName} (${profile.graduationYear})` : maskDatabaseId(profileId)
  }

  const createChapter = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    try {
      await admissionsApi.createAlumniChapter({
        name: String(form.get('name')).trim(),
        region: String(form.get('region')).trim() || undefined,
        description: String(form.get('description')).trim() || undefined,
      })
      formElement.reset()
      toast.success('Alumni chapter created.')
      refresh()
    } catch (caught) { toast.error(errorText(caught, 'Chapter could not be created.')) }
  }

  const toggleActive = (chapter: ApiAlumniChapter) => {
    setBusyId(chapter.id)
    void admissionsApi.setAlumniChapterActive(chapter.id, !chapter.active)
      .then(() => { toast.success(chapter.active ? 'Chapter deactivated.' : 'Chapter activated.'); refresh() })
      .catch((caught: unknown) => toast.error(errorText(caught, 'Chapter status could not be updated.')))
      .finally(() => setBusyId(''))
  }

  const toggleMembers = (chapterId: string) => {
    if (expandedChapterId === chapterId) { setExpandedChapterId(''); return }
    setExpandedChapterId(chapterId)
    if (!membersByChapter[chapterId]) {
      void admissionsApi.alumniChapterMembers(chapterId)
        .then((rows) => setMembersByChapter((current) => ({ ...current, [chapterId]: rows })))
        .catch((caught: unknown) => toast.error(errorText(caught, 'Chapter members could not be loaded.')))
    }
  }

  const addMember = async (event: FormEvent<HTMLFormElement>, chapterId: string) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const alumniProfileId = String(new FormData(formElement).get('alumniProfileId'))
    if (!alumniProfileId) return
    setBusyId(chapterId)
    try {
      const membership = await admissionsApi.addAlumniChapterMember(chapterId, alumniProfileId)
      setMembersByChapter((current) => ({ ...current, [chapterId]: [...(current[chapterId] ?? []), membership] }))
      formElement.reset()
      toast.success('Alumnus added to chapter.')
      refresh()
    } catch (caught) {
      toast.error(errorText(caught, 'Member could not be added.'))
    } finally { setBusyId('') }
  }

  return <Card className="live-table-card" style={{ marginTop: 16 }}>
    <div className="live-table-heading"><div><h2>Alumni chapters ({chapters.length})</h2>
      <p>Regional and interest chapters with membership rolls for alumni engagement and events.</p></div>
      <Button type="button" variant="outline" size="sm" onClick={refresh}><RefreshCw size={14} /> Refresh</Button></div>
    {error && <p role="alert">{error}</p>}
    {canManage && <form className="live-form-grid" onSubmit={(event) => void createChapter(event)}>
      <label>Chapter name<input name="name" required maxLength={150} placeholder="e.g. Kampala Alumni Chapter" /></label>
      <label>Region<input name="region" maxLength={120} placeholder="e.g. Central Uganda" /></label>
      <label>Description<input name="description" maxLength={500} placeholder="Chapter focus or notes" /></label>
      <div className="live-form-actions"><Button type="submit"><Plus size={14} /> Create chapter</Button></div>
    </form>}
    {chapters.length ? <div className="table-responsive"><table className="data-table live-data-table">
      <thead><tr>
        <SortableTableHeader label="Chapter" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        <SortableTableHeader label="Region" sortKey="region" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        <SortableTableHeader label="Members" sortKey="members" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        <th>Action</th>
      </tr></thead>
      <tbody>{sortedChapters.map((chapter) => <Fragment key={chapter.id}>
        <tr>
          <td><strong>{chapter.name}</strong>{chapter.description && <small>{chapter.description}</small>}</td>
          <td>{chapter.region ?? '—'}</td>
          <td>{chapter.memberCount.toLocaleString()}</td>
          <td><Badge tone={chapter.active ? 'success' : 'neutral'}>{chapter.active ? 'Active' : 'Inactive'}</Badge></td>
          <td><TableRowActions actions={[
            { label: expandedChapterId === chapter.id ? 'Hide chapter members' : 'View chapter members', icon: UsersRound, onClick: () => toggleMembers(chapter.id) },
            ...(canManage ? [{ label: chapter.active ? 'Deactivate chapter' : 'Activate chapter', icon: Power, tone: chapter.active ? 'warning' as const : 'success' as const, disabled: busyId === chapter.id, confirmMessage: `${chapter.active ? 'Deactivate' : 'Activate'} ${chapter.name}?`, onClick: () => toggleActive(chapter) }] : []),
          ]} /></td>
        </tr>
        {expandedChapterId === chapter.id && <tr key={`${chapter.id}-members`}><td colSpan={5}>
          {membersByChapter[chapter.id] ? (membersByChapter[chapter.id].length
            ? <ul>{membersByChapter[chapter.id].map((member) => <li key={member.id}>
                {profileLabel(member.alumniProfileId)}
                {member.joinedAt && <small> · joined {new Date(member.joinedAt).toLocaleDateString()}</small>}
              </li>)}</ul>
            : <EmptyState>No members in this chapter yet.</EmptyState>)
            : <p>Loading members…</p>}
          {canManage && <form className="student-row-actions" onSubmit={(event) => void addMember(event, chapter.id)}>
            <select name="alumniProfileId" required aria-label="Alumnus to add" style={{ height: 34, padding: '0 10px', borderRadius: 8, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--ink)' }}>
              <option value="">Select alumnus</option>
              {profiles.map((profile) => <option key={profile.id} value={profile.id}>{profileLabel(profile.id)}</option>)}
            </select>
            <Button type="submit" size="sm" disabled={busyId === chapter.id}>Add member</Button>
          </form>}
        </td></tr>}
      </Fragment>)}</tbody>
    </table></div> : <EmptyState>No alumni chapters have been created yet.</EmptyState>}
  </Card>
}
