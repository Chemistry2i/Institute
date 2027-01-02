import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { Award, Check, ClipboardList, CreditCard, HandCoins, History, LayoutDashboard, Pencil, Power, RefreshCw, RotateCcw, Plus } from 'lucide-react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiAcademicPeriod,
  type ApiScholarshipApplication,
  type ApiScholarshipProgram,
  type ApiSponsorshipAllocation,
  type ApiStudent,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { maskDatabaseId } from '../../lib/formatters'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState, KpiCard, OverviewSkeleton, SortableTableHeader, sortTableRows, TableRowActions, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'

type Section = 'overview' | 'awards' | 'applications' | 'sponsors' | 'renewals'
type StudentOption = { id: string; studentNumber: string; name: string }

function useSortedRows<T>(rows: T[], initialKey: string, valueFor: (row: T, key: string) => string | number | null | undefined, initialDirection: TableSortDirection = 'ascending') {
  const [sortKey, setSortKey] = useState(initialKey)
  const [direction, setDirection] = useState<TableSortDirection>(initialDirection)
  const sortBy = (key: string) => {
    if (key === sortKey) setDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key); setDirection('ascending') }
  }
  return { sortKey, direction, sortBy, sorted: sortTableRows(rows, (row) => valueFor(row, sortKey), direction) }
}

function sectionFromPath(path: string): Section {
  if (path.endsWith('/awards')) return 'awards'
  if (path.endsWith('/applications')) return 'applications'
  if (path.endsWith('/sponsors')) return 'sponsors'
  if (path.endsWith('/renewals')) return 'renewals'
  return 'overview'
}

function money(amount: number, currency: string) {
  return new Intl.NumberFormat(undefined, { style: 'currency', currency }).format(amount)
}

function dateLabel(date: string) {
  return new Date(`${date.slice(0, 10)}T00:00:00`).toLocaleDateString()
}

function message(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function isApplicationWindowOpen(program: ApiScholarshipProgram) {
  const now = new Date()
  const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
  return program.active && today >= program.opensOn.slice(0, 10) && today <= program.closesOn.slice(0, 10)
}

function sumByCurrency(programs: ApiScholarshipProgram[], amount: (program: ApiScholarshipProgram) => number) {
  const totals = new Map<string, number>()
  for (const program of programs) totals.set(program.currency, (totals.get(program.currency) ?? 0) + amount(program))
  return totals.size ? [...totals].map(([currency, value]) => money(value, currency)).join(' · ') : '—'
}

export function ScholarshipManagement() {
  const { can } = useAppContext()
  const { pathname } = useLocation()
  const section = sectionFromPath(pathname)
  const [programs, setPrograms] = useState<ApiScholarshipProgram[]>([])
  const [applications, setApplications] = useState<ApiScholarshipApplication[]>([])
  const [periods, setPeriods] = useState<ApiAcademicPeriod[]>([])
  const [loading, setLoading] = useState(true)
  const [referenceLoading, setReferenceLoading] = useState(false)
  const [error, setError] = useState('')
  const [referenceError, setReferenceError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [referenceReloadKey, setReferenceReloadKey] = useState(0)
  const [programModal, setProgramModal] = useState<ApiScholarshipProgram | null | false>(false)
  const [applicationModal, setApplicationModal] = useState<ApiScholarshipApplication | null | false>(false)
  const [decisionModal, setDecisionModal] = useState<ApiScholarshipApplication | null>(null)

  const canManage = can('scholarships.manage')
  const canApprove = can('scholarships.approve')

  useEffect(() => {
    if (!can('scholarships.view')) return
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([admissionsApi.scholarshipPrograms(), admissionsApi.scholarshipApplications()])
      .then(([programRows, applicationRows]) => {
        if (!active) return
        setPrograms(programRows)
        setApplications(applicationRows)
      })
      .catch((caught) => {
        if (!active) return
        setError(message(caught, 'Scholarship records could not be loaded.'))
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, reloadKey])

  useEffect(() => {
    if (!canManage) return
    let active = true
    setReferenceLoading(true)
    setReferenceError('')
    setPeriods([])
    void admissionsApi.academicPeriods().then((rows) => {
      if (active) setPeriods(rows.filter((period) => period.active))
    }).catch((caught) => {
      if (active) setReferenceError(message(caught, 'Academic periods could not be loaded.'))
    }).finally(() => {
      if (active) setReferenceLoading(false)
    })
    return () => { active = false }
  }, [canManage, referenceReloadKey])

  const refresh = () => setReloadKey((key) => key + 1)
  const saveProgram = (program: ApiScholarshipProgram) => {
    setPrograms((current) => [program, ...current.filter((item) => item.id !== program.id)])
    setProgramModal(false)
  }
  const saveApplication = (application: ApiScholarshipApplication) => {
    setApplications((current) => [application, ...current.filter((item) => item.id !== application.id)])
    setApplicationModal(false)
  }

  if (!can('scholarships.view')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have access to scholarship records.</p></Card>
  }

  const links = [
    { key: 'overview' as const, label: 'Overview', href: '/scholarships', icon: LayoutDashboard },
    { key: 'awards' as const, label: 'Awards & eligibility', href: '/scholarships/awards', icon: Award },
    { key: 'applications' as const, label: 'Applications', href: '/scholarships/applications', icon: ClipboardList },
    { key: 'sponsors' as const, label: 'Sponsors & allocations', href: '/scholarships/sponsors', icon: HandCoins },
    { key: 'renewals' as const, label: 'Renewals & exceptions', href: '/scholarships/renewals', icon: History },
  ]

  const updateProgram = (program: ApiScholarshipProgram) => {
    setPrograms((current) => current.map((item) => item.id === program.id ? program : item))
  }

  return <div className="scholarship-workspace module-workspace">
    <div className="module-toolbar">
      <nav className="staff-workspace-nav scholarship-tabs" aria-label="Scholarship sections">
        {links.map(({ key, label, href, icon: Icon }) => <Link key={key} className={section === key ? 'active' : ''} to={href}><Icon size={15} />{label}</Link>)}
      </nav>
      <div className="toolbar-actions">
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
        {canManage && section === 'awards' && <Button type="button" size="sm" onClick={() => setProgramModal(null)}><Plus size={14} /> Add scholarship program</Button>}
        {canManage && section === 'applications' && <Button type="button" size="sm" disabled={referenceLoading || !periods.length} onClick={() => setApplicationModal(null)}><Plus size={14} /> New application</Button>}
      </div>
    </div>

    {referenceError && canManage && <div className="scholarship-reference-error" role="alert">
      {referenceError} Application entry is unavailable until academic periods can be loaded.
      <Button type="button" size="sm" variant="outline" disabled={referenceLoading} onClick={() => setReferenceReloadKey((key) => key + 1)}>Retry</Button>
    </div>}
    {canManage && section === 'applications' && !referenceError && !referenceLoading && !periods.length
      && <EmptyNotice>No active academic periods are configured. Applications cannot be submitted.</EmptyNotice>}
    {loading ? section === 'overview' ? <OverviewSkeleton label="Loading scholarship overview" /> : <Card><ContentSkeleton label="Loading scholarship records" /></Card> :
      error ? <ErrorState title="Scholarship records unavailable" description={error} onRetry={refresh} /> :
      section === 'overview' ? <Overview programs={programs} applications={applications} /> :
      section === 'awards' ? <Awards programs={programs} canManage={canManage} onEdit={(program) => setProgramModal(program)} onToggle={async (program) => {
        try {
          const updated = await admissionsApi.setScholarshipProgramActive(program.id, !program.active)
          updateProgram(updated)
          toast.success(updated.active ? 'Scholarship program reopened.' : 'Scholarship program closed.')
        } catch (caught) {
          toast.error(message(caught, 'Program status could not be changed.'))
        }
      }} /> :
      section === 'applications' ? <Applications applications={applications} programs={programs} periods={periods} canManage={canManage}
        canApprove={canApprove} onReview={async (application) => {
          try {
            const updated = await admissionsApi.startScholarshipReview(application.id)
            setApplications((current) => current.map((row) => row.id === updated.id ? updated : row))
            toast.success('Application moved into review.')
          } catch (caught) {
            toast.error(message(caught, 'Application could not be moved into review.'))
          }
        }} onDecide={setDecisionModal} onRenew={(application) => setApplicationModal(application)} /> :
      section === 'sponsors' ? <SponsorAllocations programs={programs} /> :
      <Renewals applications={applications} programs={programs} canManage={canManage} onRenew={(application) => setApplicationModal(application)} />}

    {programModal !== false && <ProgramModal program={programModal} onClose={() => setProgramModal(false)} onSaved={saveProgram} />}
    {applicationModal !== false && <ApplicationModal
      programs={programs.filter(isApplicationWindowOpen)}
      periods={periods}
      renewalSource={applicationModal}
      onClose={() => setApplicationModal(false)}
      onSaved={saveApplication}
    />}
    {decisionModal && <DecisionModal application={decisionModal} onClose={() => setDecisionModal(null)} onSaved={() => {
      setDecisionModal(null)
      setReloadKey((key) => key + 1)
    }} />}
  </div>
}

function Overview({ programs, applications }: { programs: ApiScholarshipProgram[]; applications: ApiScholarshipApplication[] }) {
  const pending = applications.filter((application) => application.status === 'PENDING' || application.status === 'UNDER_REVIEW').length
  const oldestPending = applications.filter((application) => application.status === 'PENDING' || application.status === 'UNDER_REVIEW')
    .slice().sort((left, right) => left.createdAt.localeCompare(right.createdAt)).slice(0, 5)
  return <>
    <div className="stats-grid module-kpi-strip scholarship-kpis">
      <KpiCard label="Active programs" value={`${programs.filter((program) => program.active).length}`} detail="Live program records" tone="blue" icon={Award} />
      <KpiCard label="Applications awaiting decision" value={`${pending}`} detail={`${applications.length} applications in total`} tone="amber" icon={ClipboardList} />
      <KpiCard label="Committed funding" value={sumByCurrency(programs, (program) => program.committedAmount)} detail={`Across ${programs.length} programs`} tone="purple" icon={CreditCard} />
      <KpiCard label="Approved allocations" value={sumByCurrency(programs, (program) => program.allocatedAmount)} detail="Approved awards only" tone="teal" icon={HandCoins} />
    </div>
    <Card className="module-table-card">
      <div className="table-card-head"><div><h4>Funding programs</h4><p>Current sponsor commitments, approved awards, and funds remaining.</p></div></div>
      {programs.length ? <ProgramTable programs={programs} /> : <EmptyState>No scholarship programs are configured yet.</EmptyState>}
    </Card>
    <Card className="module-table-card">
      <div className="table-card-head"><div><h4>Applications awaiting decision</h4><p>Oldest pending applications first.</p></div></div>
      {oldestPending.length ? <div className="table-responsive"><table className="data-table">
        <thead><tr><th>Reference</th><th>Student</th><th>Program</th><th>Period</th><th>Status</th><th>Submitted</th></tr></thead>
        <tbody>{oldestPending.map((application) => <tr key={application.id}>
          <td>{application.reference}</td><td><strong>{application.studentName}</strong><small>{application.studentNumber}</small></td>
          <td>{application.programName}</td><td>{application.academicYear} · {application.semester}</td>
          <td><Badge tone="warning">{application.status.replace(/_/g, ' ').toLowerCase()}</Badge></td>
          <td>{dateLabel(application.createdAt.slice(0, 10))}</td>
        </tr>)}</tbody>
      </table></div> : <EmptyState>No scholarship applications are awaiting a decision.</EmptyState>}
    </Card>
  </>
}

function Awards({ programs, canManage, onEdit, onToggle }: {
  programs: ApiScholarshipProgram[]; canManage: boolean; onEdit: (program: ApiScholarshipProgram) => void
  onToggle: (program: ApiScholarshipProgram) => void
}) {
  const sorting = useSortedRows(programs, 'name', (program, key) => ({
    name: program.name, sponsor: program.sponsorName, opens: program.opensOn, closes: program.closesOn,
    maximum: program.maximumAwardAmount, status: program.active ? 'Active' : 'Closed',
  } as Record<string, string | number | null | undefined>)[key])
  return <Card className="module-table-card">
    <div className="table-card-head"><div><h4>Awards & eligibility</h4><p>Manage funding programs, eligibility policies, and award limits.</p></div></div>
    {programs.length ? <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Program" sortKey="name" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Sponsor" sortKey="sponsor" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><th>Eligibility</th><SortableTableHeader label="Window start" sortKey="opens" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Maximum award" sortKey="maximum" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><th /></tr></thead><tbody>
      {sorting.sorted.map((program) => <tr key={program.id}><td><strong>{program.name}</strong><small>{program.code}</small></td><td>{program.sponsorName}</td><td className="scholarship-criteria">{program.eligibilityCriteria}</td><td>{dateLabel(program.opensOn)} – {dateLabel(program.closesOn)}</td><td>{money(program.maximumAwardAmount, program.currency)}</td><td><Badge tone={program.active ? 'success' : 'neutral'}>{program.active ? 'active' : 'closed'}</Badge></td>
        <td>{canManage && <TableRowActions actions={[
          { label: 'Edit program', icon: Pencil, onClick: () => onEdit(program) },
          { label: program.active ? 'Close program' : 'Reopen program', icon: program.active ? Power : RotateCcw, tone: program.active ? 'warning' : 'success', confirmMessage: `Are you sure you want to ${program.active ? 'close' : 'reopen'} ${program.name}?`, onClick: () => void onToggle(program) },
        ]} />}</td>
      </tr>)}</tbody></table></div> : <EmptyState>No scholarship programs found.</EmptyState>}
  </Card>
}

function ProgramTable({ programs }: { programs: ApiScholarshipProgram[] }) {
  const sorting = useSortedRows(programs, 'name', (program, key) => ({
    name: program.name, sponsor: program.sponsorName, committed: program.committedAmount,
    allocated: program.allocatedAmount, available: program.availableAmount, status: program.active ? 'Active' : 'Closed',
  } as Record<string, string | number | null | undefined>)[key])
  return <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Program" sortKey="name" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Sponsor" sortKey="sponsor" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Committed" sortKey="committed" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Allocated" sortKey="allocated" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Available" sortKey="available" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /></tr></thead><tbody>
    {sorting.sorted.map((program) => <tr key={program.id}><td><strong>{program.name}</strong><small>{program.code}</small></td><td>{program.sponsorName}</td><td>{money(program.committedAmount, program.currency)}</td><td>{money(program.allocatedAmount, program.currency)}</td><td><strong>{money(program.availableAmount, program.currency)}</strong></td><td><Badge tone={program.active ? 'success' : 'neutral'}>{program.active ? 'active' : 'closed'}</Badge></td></tr>)}
  </tbody></table></div>
}

function SponsorAllocations({ programs }: { programs: ApiScholarshipProgram[] }) {
  const { can } = useAppContext()
  const currency = 'UGX'
  const canDisburse = can('finance.manage') || can('scholarships.approve')
  const [allocations, setAllocations] = useState<ApiSponsorshipAllocation[]>([])
  const [loading, setLoading] = useState(true)
  const [disbursing, setDisbursing] = useState<ApiSponsorshipAllocation | null>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const allocationSorting = useSortedRows(allocations, 'studentId', (row, key) => ({
    studentId: row.studentId, allocated: row.allocatedAmount, paid: row.paidAmount,
    outstanding: row.outstandingAmount, status: row.status, lastDisbursement: row.lastDisbursedAt,
  } as Record<string, string | number | null | undefined>)[key])

  useEffect(() => {
    let active = true
    setLoading(true)
    void admissionsApi.financeSponsorshipAllocations()
      .then((rows) => { if (active) setAllocations(rows) })
      .catch(() => { if (active) setAllocations([]) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const recordDisbursement = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!disbursing) return
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.recordSponsorshipDisbursement(disbursing.id, {
        amount: Number(form.get('amount')),
        reference: String(form.get('reference')).trim(),
      })
      toast.success('Sponsor disbursement recorded.')
      setDisbursing(null)
      setReloadKey((key) => key + 1)
    } catch (caught) {
      toast.error(caught instanceof Error ? caught.message : 'Disbursement could not be recorded.')
    }
  }

  return <>
    <Card className="module-table-card">
      <div className="table-card-head"><div><h4>Sponsors & allocations</h4><p>Commitments and approved awards are summarized by funding program.</p></div></div>
      {programs.length ? <ProgramTable programs={programs} /> : <EmptyState>No sponsor commitments are recorded.</EmptyState>}
    </Card>
    <Card className="module-table-card">
      <div className="table-card-head"><div><h4>Allocation disbursement tracking</h4><p>Funds received from sponsors against each student allocation: allocated, disbursed to date, outstanding balance and last disbursement reference.</p></div></div>
      {loading ? <ContentSkeleton label="Loading sponsorship allocations" /> :
        allocations.length ? <div className="table-responsive"><table className="data-table">
          <thead><tr><SortableTableHeader label="Student" sortKey="studentId" activeSortKey={allocationSorting.sortKey} direction={allocationSorting.direction} onSort={allocationSorting.sortBy} /><SortableTableHeader label="Allocated" sortKey="allocated" activeSortKey={allocationSorting.sortKey} direction={allocationSorting.direction} onSort={allocationSorting.sortBy} /><SortableTableHeader label="Disbursed" sortKey="paid" activeSortKey={allocationSorting.sortKey} direction={allocationSorting.direction} onSort={allocationSorting.sortBy} /><SortableTableHeader label="Outstanding" sortKey="outstanding" activeSortKey={allocationSorting.sortKey} direction={allocationSorting.direction} onSort={allocationSorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={allocationSorting.sortKey} direction={allocationSorting.direction} onSort={allocationSorting.sortBy} /><SortableTableHeader label="Last disbursement" sortKey="lastDisbursement" activeSortKey={allocationSorting.sortKey} direction={allocationSorting.direction} onSort={allocationSorting.sortBy} />{canDisburse && <th>Action</th>}</tr></thead>
          <tbody>{allocationSorting.sorted.map((row) => <tr key={row.id}>
            <td><strong className="reference-code">{maskDatabaseId(row.studentId)}</strong><small>Sponsorship {maskDatabaseId(row.sponsorshipId)}</small></td>
            <td>{money(row.allocatedAmount, currency)}</td>
            <td>{money(row.paidAmount, currency)}</td>
            <td><strong>{money(row.outstandingAmount, currency)}</strong></td>
            <td><Badge tone={row.status === 'FULLY_PAID' ? 'success' : row.status === 'PARTIALLY_PAID' ? 'info' : 'warning'}>{row.status.replace(/_/g, ' ')}</Badge></td>
            <td>{row.disbursementCount > 0 ? <><strong>{row.lastDisbursementReference ?? '—'}</strong><small>{row.disbursementCount} disbursement{row.disbursementCount === 1 ? '' : 's'}{row.lastDisbursedAt ? ` · ${new Date(row.lastDisbursedAt).toLocaleDateString()}` : ''}</small></> : 'None yet'}</td>
            {canDisburse && <td>{row.status !== 'FULLY_PAID'
              ? <Button type="button" size="sm" variant="outline" onClick={() => setDisbursing(row)}>Record disbursement</Button>
              : <small>Fully disbursed</small>}</td>}
          </tr>)}</tbody>
        </table></div> : <EmptyNotice>No sponsorship allocations have been recorded yet. Approved sponsor allocations will appear here with allocated versus disbursed tracking.</EmptyNotice>}
    </Card>
    {disbursing && <ModalShell title="Record sponsor disbursement"
      description={`Record funds received from the sponsor for allocation ${maskDatabaseId(disbursing.id)}. Outstanding: ${money(disbursing.outstandingAmount, currency)}.`}
      icon={<HandCoins size={20} />} onClose={() => setDisbursing(null)}
      footer={<><Button type="button" variant="ghost" onClick={() => setDisbursing(null)}>Cancel</Button>
        <Button type="submit" form="record-sponsorship-disbursement">Record disbursement</Button></>}>
      <form id="record-sponsorship-disbursement" className="modal-form-grid" onSubmit={(event) => void recordDisbursement(event)}>
        <label>Amount received<input name="amount" type="number" step="0.01" min="0.01" max={disbursing.outstandingAmount} required /></label>
        <label>Payment reference<input name="reference" required maxLength={100} placeholder="Bank transfer / receipt reference" /></label>
      </form>
    </ModalShell>}
  </>
}

function Applications({ applications, programs, periods, canManage, canApprove, onReview, onDecide, onRenew }: {
  applications: ApiScholarshipApplication[]; programs: ApiScholarshipProgram[]; periods: ApiAcademicPeriod[]; canManage: boolean; canApprove: boolean
  onReview: (application: ApiScholarshipApplication) => void
  onDecide: (application: ApiScholarshipApplication) => void
  onRenew: (application: ApiScholarshipApplication) => void
}) {
  const sorting = useSortedRows(applications, 'reference', (application, key) => ({
    reference: application.reference, student: application.studentName, program: application.programName,
    academicYear: application.academicYear, requested: application.requestedAmount, status: application.status,
  } as Record<string, string | number | null | undefined>)[key])
  return <Card className="module-table-card">
    <div className="table-card-head"><div><h4>Scholarship applications</h4><p>Applications are linked to active student and academic-period records.</p></div></div>
    {applications.length ? <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Reference" sortKey="reference" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Student" sortKey="student" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Program" sortKey="program" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Academic period" sortKey="academicYear" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Requested" sortKey="requested" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><SortableTableHeader label="Decision" sortKey="status" activeSortKey={sorting.sortKey} direction={sorting.direction} onSort={sorting.sortBy} /><th /></tr></thead><tbody>
      {sorting.sorted.map((application) => <tr key={application.id}><td className="reference-code">{application.reference}{application.renewalOfApplicationId && <small>Renewal</small>}</td><td><strong>{application.studentName}</strong><small>{application.studentNumber}</small></td><td>{application.programName}<small>{application.sponsorName}</small></td><td>{application.academicYear} · {application.semester.replace(/_/g, ' ').toLowerCase()}</td><td>{money(application.requestedAmount, application.currency)}</td><td><Badge tone={application.status === 'APPROVED' ? 'success' : application.status === 'REJECTED' ? 'danger' : 'warning'}>{application.status.replace(/_/g, ' ').toLowerCase()}</Badge>{application.approvedAmount !== null && <small>Awarded {money(application.approvedAmount, application.currency)}</small>}</td>
        <td><TableRowActions actions={[
          ...(canManage && application.status === 'PENDING' ? [{ label: 'Start review', icon: ClipboardList, onClick: () => onReview(application) }] : []),
          ...(canApprove && (application.status === 'PENDING' || application.status === 'UNDER_REVIEW') ? [{ label: 'Decide application', icon: Check, onClick: () => onDecide(application) }] : []),
          ...(canManage && application.status === 'APPROVED' && programs.some((program) => program.id === application.programId && isApplicationWindowOpen(program)) ? [{ label: 'Renew scholarship', icon: RotateCcw, onClick: () => onRenew(application) }] : []),
        ]} /></td>
      </tr>)}</tbody></table></div> : <EmptyState>No scholarship applications found.</EmptyState>}
    {applications.length > 0 && <p className="scholarship-application-note">Eligibility criteria are reviewed by scholarship staff; approval is limited by the program’s committed balance and maximum award.</p>}
  </Card>
}

function Renewals({ applications, programs, canManage, onRenew }: {
  applications: ApiScholarshipApplication[]; programs: ApiScholarshipProgram[]; canManage: boolean
  onRenew: (application: ApiScholarshipApplication) => void
}) {
  const renewalRows = applications.filter((application) => application.renewalOfApplicationId !== null)
  const renewalSorting = useSortedRows(renewalRows, 'createdAt', (application, key) => ({
    createdAt: application.createdAt, reference: application.reference, student: application.studentName,
    program: application.programName, academicYear: application.academicYear, requested: application.requestedAmount,
    status: application.status,
  } as Record<string, string | number | null | undefined>)[key], 'descending')
  const renewedIds = new Set(renewalRows.map((application) => application.renewalOfApplicationId))
  const eligible = applications.filter((application) => application.status === 'APPROVED' && !renewedIds.has(application.id)
    && programs.some((program) => program.id === application.programId && isApplicationWindowOpen(program)))
  return <div className="scholarship-renewals">
    {canManage && eligible.length > 0 && <Card><div className="table-card-head"><div><h4>Start a renewal</h4><p>Create a new application linked to an earlier approved award and a new academic period.</p></div></div>
      <div className="scholarship-renewal-actions">{eligible.map((application) => <div key={application.id}><span><strong>{application.studentName}</strong><small>{application.programName} · {application.reference}</small></span><Button type="button" size="sm" variant="outline" onClick={() => onRenew(application)}>Create renewal</Button></div>)}</div>
    </Card>}
    <Card className="module-table-card"><div className="table-card-head"><div><h4>Renewal history</h4><p>Applications linked to a prior approved scholarship award.</p></div></div>
      {renewalRows.length ? <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Reference" sortKey="reference" activeSortKey={renewalSorting.sortKey} direction={renewalSorting.direction} onSort={renewalSorting.sortBy} /><SortableTableHeader label="Student" sortKey="student" activeSortKey={renewalSorting.sortKey} direction={renewalSorting.direction} onSort={renewalSorting.sortBy} /><SortableTableHeader label="Program" sortKey="program" activeSortKey={renewalSorting.sortKey} direction={renewalSorting.direction} onSort={renewalSorting.sortBy} /><SortableTableHeader label="Period" sortKey="academicYear" activeSortKey={renewalSorting.sortKey} direction={renewalSorting.direction} onSort={renewalSorting.sortBy} /><SortableTableHeader label="Requested" sortKey="requested" activeSortKey={renewalSorting.sortKey} direction={renewalSorting.direction} onSort={renewalSorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={renewalSorting.sortKey} direction={renewalSorting.direction} onSort={renewalSorting.sortBy} /></tr></thead><tbody>
        {renewalSorting.sorted.map((application) => <tr key={application.id}><td>{application.reference}</td><td><strong>{application.studentName}</strong><small>{application.studentNumber}</small></td><td>{application.programName}</td><td>{application.academicYear} · {application.semester.replace(/_/g, ' ').toLowerCase()}</td><td>{money(application.requestedAmount, application.currency)}</td><td><Badge tone={application.status === 'APPROVED' ? 'success' : application.status === 'REJECTED' ? 'danger' : 'warning'}>{application.status.toLowerCase()}</Badge></td></tr>)}</tbody></table></div> : <EmptyState>No renewal applications have been submitted.</EmptyState>}
    </Card>
  </div>
}

function ProgramModal({ program, onClose, onSaved }: {
  program: ApiScholarshipProgram | null; onClose: () => void; onSaved: (program: ApiScholarshipProgram) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const payload = {
      code: String(form.get('code')).trim(),
      name: String(form.get('name')).trim(),
      sponsorName: String(form.get('sponsorName')).trim(),
      currency: String(form.get('currency')).trim().toUpperCase(),
      committedAmount: Number(form.get('committedAmount')),
      maximumAwardAmount: Number(form.get('maximumAwardAmount')),
      eligibilityCriteria: String(form.get('eligibilityCriteria')).trim(),
      opensOn: String(form.get('opensOn')),
      closesOn: String(form.get('closesOn')),
    }
    setBusy(true)
    setError('')
    try {
      const saved = program
        ? await admissionsApi.updateScholarshipProgram(program.id, payload)
        : await admissionsApi.createScholarshipProgram(payload)
      toast.success(program ? 'Scholarship program updated.' : 'Scholarship program created.')
      onSaved(saved)
    } catch (caught) {
      setError(message(caught, 'Scholarship program could not be saved.'))
    } finally {
      setBusy(false)
    }
  }
  return <ModalShell title={program ? 'Edit scholarship program' : 'Create scholarship program'}
    description="Record the funding partner commitment and the award’s eligibility policy."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="scholarship-program-form" loading={busy}>Save program</Button></>}>
    {error && <p className="scholarship-form-error" role="alert">{error}</p>}
    <form className="modal-form-grid" id="scholarship-program-form" onSubmit={(event) => void submit(event)}>
      <label>Program code<input name="code" maxLength={40} defaultValue={program?.code} required readOnly={!!program} /></label>
      <label>Program name<input name="name" maxLength={180} defaultValue={program?.name} required /></label>
      <label>Sponsor / funding partner<input name="sponsorName" maxLength={180} defaultValue={program?.sponsorName} required /></label>
      <label>Currency<input name="currency" maxLength={3} minLength={3} defaultValue={program?.currency ?? 'UGX'} required /></label>
      <label>Total commitment<input name="committedAmount" type="number" min="0.01" step="0.01" defaultValue={program?.committedAmount} required /></label>
      <label>Maximum award per student<input name="maximumAwardAmount" type="number" min="0.01" step="0.01" defaultValue={program?.maximumAwardAmount} required /></label>
      <label>Applications open<input name="opensOn" type="date" defaultValue={program?.opensOn.slice(0, 10)} required /></label>
      <label>Applications close<input name="closesOn" type="date" defaultValue={program?.closesOn.slice(0, 10)} required /></label>
      <label className="modal-form-wide">Eligibility criteria<textarea name="eligibilityCriteria" rows={3} maxLength={2000} defaultValue={program?.eligibilityCriteria} required /></label>
    </form>
  </ModalShell>
}

function ApplicationModal({ programs, periods, renewalSource, onClose, onSaved }: {
  programs: ApiScholarshipProgram[]; periods: ApiAcademicPeriod[]
  renewalSource: ApiScholarshipApplication | null; onClose: () => void
  onSaved: (application: ApiScholarshipApplication) => void
}) {
  const [student, setStudent] = useState<StudentOption | null>(renewalSource
    ? { id: renewalSource.studentId, studentNumber: renewalSource.studentNumber, name: renewalSource.studentName }
    : null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    if (!student) {
      setError('Select an active student from the institution records.')
      return
    }
    setBusy(true)
    setError('')
    try {
      const saved = await admissionsApi.createScholarshipApplication({
        programId: String(form.get('programId')),
        studentId: student.id,
        academicPeriodId: String(form.get('academicPeriodId')),
        requestedAmount: Number(form.get('requestedAmount')),
        personalStatement: String(form.get('personalStatement')).trim(),
        renewalOfApplicationId: renewalSource?.id,
      })
      toast.success(renewalSource ? 'Renewal application submitted.' : 'Scholarship application submitted.')
      onSaved(saved)
    } catch (caught) {
      setError(message(caught, 'Scholarship application could not be submitted.'))
    } finally {
      setBusy(false)
    }
  }
  return <ModalShell title={renewalSource ? 'Submit award renewal' : 'New scholarship application'}
    description={renewalSource ? `Renewal for ${renewalSource.studentName}; select a new academic period.` : 'Link the application to existing student, program, and academic-period records.'}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="scholarship-application-form" loading={busy}>Submit application</Button></>}>
    {error && <p className="scholarship-form-error" role="alert">{error}</p>}
    {!programs.length && <EmptyNotice>There are no active programs within an open application window.</EmptyNotice>}
    {!periods.length && <EmptyNotice>No active academic periods are available.</EmptyNotice>}
    <form className="modal-form-grid" id="scholarship-application-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Student <StudentPicker initial={student} onSelect={setStudent} /></label>
      <label>Scholarship program
        {renewalSource
        ? <><input type="hidden" name="programId" value={renewalSource.programId} /><input value={`${renewalSource.programCode} · ${renewalSource.programName}`} readOnly /></>
        : <select name="programId" defaultValue="" required disabled={!programs.length}>
          <option value="">Select program</option>{programs.map((program) => <option key={program.id} value={program.id}>{program.code} · {program.name} ({program.currency} {program.availableAmount.toLocaleString()} available)</option>)}
        </select>}</label>
      <label>Academic period<select name="academicPeriodId" defaultValue="" required><option value="">Select period</option>{periods.filter((period) => period.id !== renewalSource?.academicPeriodId).map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester.replace(/_/g, ' ').toLowerCase()}</option>)}</select></label>
      <label>Requested amount<input name="requestedAmount" type="number" min="0.01" step="0.01" required /></label>
      {renewalSource && <label>Renewing award<input value={`${renewalSource.reference} · ${renewalSource.academicYear}`} disabled readOnly /></label>}
      <label className="modal-form-wide">Applicant statement<textarea name="personalStatement" rows={4} maxLength={2000} required placeholder="Summarize the student's circumstances and funding need." /></label>
    </form>
  </ModalShell>
}

function StudentPicker({ initial, onSelect }: { initial: StudentOption | null; onSelect: (student: StudentOption | null) => void }) {
  const [query, setQuery] = useState('')
  const [rows, setRows] = useState<ApiStudent[]>([])
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  useEffect(() => {
    let active = true
    const timer = window.setTimeout(() => {
      setLoading(true)
      setError('')
      void admissionsApi.students(query, 'ACTIVE', 0, 10).then((page) => {
        if (active) setRows(page.content)
      }).catch((caught) => {
        if (active) setError(message(caught, 'Student records could not be searched.'))
      }).finally(() => { if (active) setLoading(false) })
    }, 250)
    return () => {
      active = false
      window.clearTimeout(timer)
    }
  }, [query])
  return <div className="scholarship-student-picker">
    {initial ? <div className="scholarship-selected-student"><span><strong>{initial.name}</strong><small>{initial.studentNumber}</small></span><Button type="button" variant="ghost" size="sm" onClick={() => onSelect(null)}>Change</Button></div> :
      <><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search active student name or number" aria-label="Search active students" />
        {loading && <ContentSkeleton compact label="Searching student records" />}
        {error && <small className="scholarship-form-error" role="alert">{error}</small>}
        {!loading && !error && <div className="scholarship-student-options">{rows.map((row) => <button type="button" key={row.id} onClick={() => onSelect({ id: row.id, studentNumber: row.studentNumber, name: `${row.firstName} ${row.lastName}` })}>
          <strong>{row.firstName} {row.lastName}</strong><small>{row.studentNumber}</small>
        </button>)}{rows.length === 0 && <EmptyNotice className="scholarship-student-empty">No active students match this search.</EmptyNotice>}</div>}
      </>}
  </div>
}

function DecisionModal({ application, onClose, onSaved }: {
  application: ApiScholarshipApplication; onClose: () => void; onSaved: (application: ApiScholarshipApplication) => void
}) {
  const [status, setStatus] = useState<'APPROVED' | 'REJECTED'>('APPROVED')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true)
    setError('')
    try {
      const saved = await admissionsApi.decideScholarshipApplication(application.id, {
        status,
        approvedAmount: status === 'APPROVED' ? Number(form.get('approvedAmount')) : undefined,
        decisionNote: String(form.get('decisionNote')).trim() || undefined,
      })
      toast.success(`Application ${status.toLowerCase()}.`)
      onSaved(saved)
    } catch (caught) {
      setError(message(caught, 'Scholarship decision could not be saved.'))
    } finally {
      setBusy(false)
    }
  }
  return <ModalShell title="Review scholarship application"
    description={`${application.reference} · ${application.studentName} · ${application.programName}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="scholarship-decision-form" loading={busy}>Save decision</Button></>}>
    {error && <p className="scholarship-form-error" role="alert">{error}</p>}
    <p className="scholarship-review-statement">{application.personalStatement}</p>
    <form className="modal-form-grid" id="scholarship-decision-form" onSubmit={(event) => void submit(event)}>
      <label>Decision<select value={status} onChange={(event) => setStatus(event.target.value as 'APPROVED' | 'REJECTED')}><option value="APPROVED">Approve</option><option value="REJECTED">Reject</option></select></label>
      {status === 'APPROVED' && <label>Approved amount<input name="approvedAmount" type="number" min="0.01" max={application.requestedAmount} step="0.01" defaultValue={application.requestedAmount} required /></label>}
      <label className="modal-form-wide">{status === 'REJECTED' ? 'Reason for rejection' : 'Decision note'}<textarea name="decisionNote" rows={3} maxLength={1000} required={status === 'REJECTED'} /></label>
    </form>
  </ModalShell>
}

function EmptyState({ children }: { children: ReactNode }) {
  return <EmptyNotice>{children}</EmptyNotice>
}
