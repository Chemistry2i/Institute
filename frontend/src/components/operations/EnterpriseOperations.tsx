import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { NavLink } from 'react-router-dom'
import toast from 'react-hot-toast'
import { confirmAction } from '../../lib/alerts'
import { CalendarDays, Download, Plus, RefreshCw, ShieldCheck, Trash2 } from 'lucide-react'
import {
  admissionsApi,
  type ApiEnterpriseConvocation,
  type ApiEnterpriseConvocationAttendee,
  type ApiEnterpriseExamScript,
  type ApiEnterpriseFxRate,
  type ApiEnterpriseGlAccount,
  type ApiEnterpriseRegulatoryExport,
  type ApiEnterpriseRegulatoryExportPack,
  type ApiGraduationCandidate,
  type ApiRegulatoryExportTemplate,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { enterpriseItems } from '../../data'
import { EnterpriseRecruitment } from '../staff/EnterpriseRecruitment'
import { EntitySearchSelect, StudentSearchSelect, type StudentSearchOption } from '../shared/EntitySearchSelect'
import { ModalShell } from '../shared/ModuleWorkspace'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState, TableEmptyRow } from '../shared/ui'

const regulatoryPacks: Array<{ value: ApiEnterpriseRegulatoryExportPack; label: string }> = [
  { value: 'NCHE_ENROLMENT', label: 'NCHE enrolment' },
  { value: 'NCHE_EXAM_OUTCOMES', label: 'NCHE examination outcomes' },
  { value: 'EMIS_ADMISSIONS', label: 'EMIS admissions' },
  { value: 'TAX_FINANCE', label: 'Tax finance' },
  { value: 'ATTENDANCE_SUMMARY', label: 'Attendance summary' },
  { value: 'LIBRARY_CLEARANCE', label: 'Library clearance' },
]
const gownSizes = ['XS', 'S', 'M', 'L', 'XL', '2XL', '3XL', '4XL']
const today = () => {
  const date = new Date()
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}
const messageOf = (error: unknown, fallback: string) => error instanceof Error ? error.message : fallback

export function EnterpriseOperations({ path }: { path: string }) {
  const { can } = useAppContext()
  const [reloadKey, setReloadKey] = useState(0)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [accounts, setAccounts] = useState<ApiEnterpriseGlAccount[]>([])
  const [rates, setRates] = useState<ApiEnterpriseFxRate[]>([])
  const [convocations, setConvocations] = useState<ApiEnterpriseConvocation[]>([])
  const [attendees, setAttendees] = useState<ApiEnterpriseConvocationAttendee[]>([])
  const [candidates, setCandidates] = useState<ApiGraduationCandidate[]>([])
  const [scripts, setScripts] = useState<ApiEnterpriseExamScript[]>([])
  const [periods, setPeriods] = useState<Awaited<ReturnType<typeof admissionsApi.academicPeriods>>>([])
  const [courses, setCourses] = useState<Awaited<ReturnType<typeof admissionsApi.academicCourses>>>([])
  const [exports, setExports] = useState<ApiEnterpriseRegulatoryExport[]>([])
  const [eventId, setEventId] = useState('')
  const [attendeeLoading, setAttendeeLoading] = useState(false)
  const [attendeeError, setAttendeeError] = useState('')
  const [selectedStudent, setSelectedStudent] = useState<StudentSearchOption | null>(null)

  const section = path === '/enterprise/finance' ? 'finance'
    : path === '/enterprise/recruitment' ? 'recruitment'
    : path === '/enterprise/convocations' ? 'convocations'
      : path === '/enterprise/exam-scripts' ? 'scripts'
        : path === '/enterprise/regulatory-exports' ? 'exports' : 'overview'
  const canWriteFinance = can('finance.manage') || can('administration.manage')
  const canManageConvocation = can('graduation.manage') || can('administration.manage')
  const canManageScripts = can('examinations.manage') || can('administration.manage')
  const canMarkScripts = can('examinations.manage') || can('administration.manage')
  const canManageExportRecords = can('reports.manage') || can('administration.manage')

  useEffect(() => {
    let active = true
    setError('')
    if (section === 'overview') {
      setLoading(false)
      return () => { active = false }
    }
    setLoading(true)
    const load = async () => {
      try {
        if (section === 'finance' && can('finance.view')) {
          const [accountRows, rateRows] = await Promise.all([
            admissionsApi.enterpriseGlAccounts(),
            admissionsApi.enterpriseFxRates(),
          ])
          if (active) { setAccounts(accountRows); setRates(rateRows) }
        } else if (section === 'convocations' && can('graduation.view')) {
          const [eventRows, candidateRows] = await Promise.all([
            admissionsApi.enterpriseConvocations(),
            admissionsApi.graduationCandidates(),
          ])
          if (active) {
            setConvocations(eventRows)
            setCandidates(candidateRows)
            setEventId((current) => eventRows.some((event) => event.id === current) ? current : eventRows[0]?.id ?? '')
          }
        } else if (section === 'scripts' && can('examinations.view')) {
          const [scriptRows, periodRows, courseRows] = await Promise.all([
            admissionsApi.enterpriseExamScripts(),
            admissionsApi.academicPeriods(),
            admissionsApi.academicCourses(),
          ])
          if (active) { setScripts(scriptRows); setPeriods(periodRows); setCourses(courseRows) }
        } else if (section === 'exports' && can('reports.view')) {
          const exportRows = await admissionsApi.enterpriseRegulatoryExports()
          if (active) setExports(exportRows)
        }
      } catch (caught) {
        if (active) setError(messageOf(caught, 'Enterprise records could not be loaded.'))
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [can, reloadKey, section])

  useEffect(() => {
    if (section !== 'convocations' || !eventId || !can('graduation.view')) {
      setAttendees([])
      setAttendeeError('')
      return
    }
    let active = true
    setAttendeeLoading(true)
    setAttendeeError('')
    void admissionsApi.enterpriseConvocationAttendees(eventId).then((rows) => {
      if (active) setAttendees(rows)
    }).catch((caught: unknown) => {
      if (active) setAttendeeError(messageOf(caught, 'Convocation attendees could not be loaded.'))
    }).finally(() => {
      if (active) setAttendeeLoading(false)
    })
    return () => { active = false }
  }, [can, eventId, reloadKey, section])

  const selectedEvent = convocations.find((event) => event.id === eventId)
  const refresh = () => setReloadKey((key) => key + 1)

  return <div className="enterprise-operations">
    <div className="live-module-tabbar enterprise-operations-tabbar">
      <nav className="live-module-tabs" aria-label="Enterprise operations">
        {enterpriseItems.filter((item) => !item.permission || can(item.permission)).map((item) => <NavLink key={item.href} end={item.href === '/enterprise'} to={item.href}
          className={({ isActive }) => isActive ? 'live-module-tab active' : 'live-module-tab'}>
          <item.icon size={15} />{item.label}
        </NavLink>)}
      </nav>
      <Button type="button" variant="outline" size="sm" disabled={loading || attendeeLoading} onClick={refresh}>
        <RefreshCw size={14} /> Refresh
      </Button>
    </div>

    {section === 'overview' ? <Overview /> :
      section === 'recruitment' ? <EnterpriseRecruitment /> :
      section === 'finance' ? !can('finance.view')
        ? <PermissionMessage /> : loading
          ? <Card><ContentSkeleton label="Loading accounting reference data" /></Card>
          : error ? <ErrorState title="Accounting data unavailable" description={error} onRetry={refresh} />
            : <FinancePanel accounts={accounts} rates={rates} canWrite={canWriteFinance}
              onAccount={(account) => setAccounts((rows) => [account, ...rows])}
              onRate={(rate) => setRates((rows) => [rate, ...rows])} />
        : section === 'convocations' ? !can('graduation.view')
          ? <PermissionMessage /> : loading
            ? <Card><ContentSkeleton label="Loading convocation operations" /></Card>
            : error ? <ErrorState title="Convocation data unavailable" description={error} onRetry={refresh} />
              : <ConvocationPanel events={convocations} candidates={candidates} selectedEvent={selectedEvent}
                eventId={eventId} onEventChange={setEventId} attendees={attendees} attendeeLoading={attendeeLoading}
                attendeeError={attendeeError} canManage={canManageConvocation} onRefresh={refresh}
                onEvent={(event) => { setConvocations((rows) => [event, ...rows]); setEventId(event.id) }}
                onAttendee={(attendee) => setAttendees((rows) => [...rows, attendee])}
                onAttendeeUpdate={(attendee) => setAttendees((rows) => rows.map((row) => row.id === attendee.id ? attendee : row))} />
          : section === 'scripts' ? !can('examinations.view')
            ? <PermissionMessage /> : loading
              ? <Card><ContentSkeleton label="Loading examination scripts" /></Card>
              : error ? <ErrorState title="Examination scripts unavailable" description={error} onRetry={refresh} />
                : <ScriptsPanel scripts={scripts} periods={periods} courses={courses} student={selectedStudent}
                  onStudentChange={setSelectedStudent} canIssue={canManageScripts} canMark={canMarkScripts} onRefresh={refresh}
                  onScript={(script) => setScripts((rows) => [script, ...rows])}
                  onMarked={(script) => setScripts((rows) => rows.map((row) => row.id === script.id ? script : row))} />
            : !can('reports.view') ? <PermissionMessage /> : loading
              ? <Card><ContentSkeleton label="Loading regulatory exports" /></Card>
              : error ? <ErrorState title="Regulatory exports unavailable" description={error} onRetry={refresh} />
                : <ExportsPanel exports={exports} canCreateRecord={canManageExportRecords} onRefresh={refresh}
                  onExport={(row) => setExports((rows) => [row, ...rows])} />}
  </div>
}

function Overview() {
  const { can } = useAppContext()
  const cards = enterpriseItems.filter((item) => item.href !== '/enterprise' && (!item.permission || can(item.permission)))
  return <div className="student-learning-cards">
    {cards.length ? cards.map((item) => <Card key={item.href} className="student-learning-card">
      <div className="student-learning-card-heading"><item.icon size={19} /><Badge tone="neutral">Server-backed</Badge></div>
      <h2>{item.label}</h2><p>{item.description}</p><NavLink className="ui-button ui-button-outline ui-button-sm" to={item.href}>Open workspace</NavLink>
    </Card>) : <PermissionMessage />}
    <Card className="student-learning-card">
      <div className="student-learning-card-heading"><ShieldCheck size={19} /><Badge tone="success">Canonical workflows</Badge></div>
      <h2>Existing domain workspaces</h2>
      <p>Hiring, coursework, and alumni engagement remain in their established domain modules to avoid duplicate records and competing lifecycle rules.</p>
      <div className="module-toolbar">
        {can('staff.view') && <NavLink to="/staff/hiring" className="ui-button ui-button-outline ui-button-sm">Staff hiring</NavLink>}
        {can('learning.view') && <NavLink to="/learning" className="ui-button ui-button-outline ui-button-sm">Learning</NavLink>}
        {can('graduation.view') && <NavLink to="/graduation/alumni" className="ui-button ui-button-outline ui-button-sm">Alumni</NavLink>}
      </div>
    </Card>
  </div>
}

function PermissionMessage() {
  return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={24} /></div>
    <h2>Permission required</h2><p>Your role does not have access to this enterprise workflow.</p></Card>
}

function Panel({ title, description, children }: { title: string; description: string; children: ReactNode }) {
  return <Card className="live-table-card"><div className="live-form-heading"><div><h2>{title}</h2><p>{description}</p></div></div>{children}</Card>
}

function FinancePanel({ accounts, rates, canWrite, onAccount, onRate }: {
  accounts: ApiEnterpriseGlAccount[]; rates: ApiEnterpriseFxRate[]; canWrite: boolean
  onAccount: (row: ApiEnterpriseGlAccount) => void; onRate: (row: ApiEnterpriseFxRate) => void
}) {
  const [dialog, setDialog] = useState<'account' | 'rate' | null>(null)
  const createAccount = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    try {
      const row = await admissionsApi.createEnterpriseGlAccount({
        accountCode: String(form.get('accountCode')).trim(),
        accountName: String(form.get('accountName')).trim(),
        accountType: String(form.get('accountType')),
        currency: String(form.get('currency')).trim().toUpperCase(),
        balance: Number(form.get('balance') || 0),
      })
      onAccount(row)
      setDialog(null)
      toast.success('General-ledger account created.')
    } catch (caught) { toast.error(messageOf(caught, 'Account could not be created.')) }
  }
  const createRate = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    try {
      const row = await admissionsApi.createEnterpriseFxRate({
        baseCurrency: String(form.get('baseCurrency')).trim().toUpperCase(),
        quoteCurrency: String(form.get('quoteCurrency')).trim().toUpperCase(),
        rate: Number(form.get('rate')),
        effectiveDate: String(form.get('effectiveDate')),
      })
      onRate(row)
      setDialog(null)
      toast.success('Foreign-exchange rate recorded.')
    } catch (caught) { toast.error(messageOf(caught, 'Exchange rate could not be recorded.')) }
  }
  return <>
    {canWrite && <div className="live-module-action-row finance-reference-actions">
      <Button type="button" onClick={() => setDialog('account')}><Plus size={14} /> Add GL account</Button>
      <Button type="button" variant="outline" onClick={() => setDialog('rate')}><Plus size={14} /> Record FX rate</Button>
    </div>}
    <div className="student-learning-cards">
      <Panel title="General-ledger accounts" description={`${accounts.length} records · account references are separate from transactional finance ledgers.`}>
        <Table>
          <thead><tr><th>Code</th><th>Account</th><th>Type</th><th>Currency</th><th>Balance</th><th>Status</th></tr></thead>
          <tbody>{accounts.length ? accounts.map((row) => <tr key={row.id}><td>{row.accountCode}</td><td>{row.accountName}</td>
            <td>{row.accountType}</td><td>{row.currency}</td><td>{Number(row.balance).toLocaleString()}</td>
            <td><Badge tone={row.active ? 'success' : 'neutral'}>{row.active ? 'Active' : 'Inactive'}</Badge></td></tr>)
            : <TableEmptyRow colSpan={6} message="No general-ledger accounts found." />}</tbody>
        </Table>
      </Panel>
      <Panel title="Foreign-exchange rates" description={`${rates.length} dated conversion rates.`}>
        <Table>
          <thead><tr><th>Currency pair</th><th>Rate</th><th>Effective date</th><th>Status</th></tr></thead>
          <tbody>{rates.length ? rates.map((row) => <tr key={row.id}><td>{row.baseCurrency} / {row.quoteCurrency}</td>
            <td>{Number(row.rate).toLocaleString(undefined, { maximumFractionDigits: 8 })}</td><td>{row.effectiveDate}</td>
            <td><Badge tone={row.active ? 'success' : 'neutral'}>{row.active ? 'Active' : 'Inactive'}</Badge></td></tr>)
            : <TableEmptyRow colSpan={4} message="No FX rates found." />}</tbody>
        </Table>
      </Panel>
    </div>
    {dialog === 'account' && <ModalShell title="Add general-ledger account" description="Create an institution-scoped chart-of-accounts reference." onClose={() => setDialog(null)} footer={<>
      <Button type="button" variant="ghost" onClick={() => setDialog(null)}>Cancel</Button>
      <Button type="submit" form="enterprise-gl-account">Create account</Button>
    </>}>
      <form id="enterprise-gl-account" className="live-form-grid" onSubmit={(event) => void createAccount(event)}>
        <label>Account code<input name="accountCode" required maxLength={40} /></label>
        <label>Account name<input name="accountName" required maxLength={160} /></label>
        <label>Account type<select name="accountType" required defaultValue=""><option value="" disabled>Select type</option>
          {['ASSET', 'LIABILITY', 'EQUITY', 'REVENUE', 'EXPENSE'].map((type) => <option key={type}>{type}</option>)}</select></label>
        <label>Currency<input name="currency" defaultValue="UGX" maxLength={3} /></label>
        <label>Opening balance<input name="balance" type="number" step="0.01" defaultValue="0" /></label>
      </form>
    </ModalShell>}
    {dialog === 'rate' && <ModalShell title="Record foreign-exchange rate" description="Store a dated base-to-quote currency conversion rate." onClose={() => setDialog(null)} footer={<>
      <Button type="button" variant="ghost" onClick={() => setDialog(null)}>Cancel</Button>
      <Button type="submit" form="enterprise-fx-rate">Save FX rate</Button>
    </>}>
      <form id="enterprise-fx-rate" className="live-form-grid" onSubmit={(event) => void createRate(event)}>
        <label>Base currency<input name="baseCurrency" required maxLength={3} placeholder="UGX" /></label>
        <label>Quote currency<input name="quoteCurrency" required maxLength={3} placeholder="USD" /></label>
        <label>Rate<input name="rate" type="number" min="0.000001" step="any" required /></label>
        <label>Effective date<input name="effectiveDate" type="date" defaultValue={today()} required /></label>
      </form>
    </ModalShell>}
  </>
}

function ConvocationPanel({ events, candidates, selectedEvent, eventId, onEventChange, attendees, attendeeLoading,
  attendeeError, canManage, onRefresh, onEvent, onAttendee, onAttendeeUpdate }: {
  events: ApiEnterpriseConvocation[]; candidates: ApiGraduationCandidate[]; selectedEvent?: ApiEnterpriseConvocation
  eventId: string; onEventChange: (id: string) => void; attendees: ApiEnterpriseConvocationAttendee[]
  attendeeLoading: boolean; attendeeError: string; canManage: boolean; onRefresh: () => void
  onEvent: (row: ApiEnterpriseConvocation) => void; onAttendee: (row: ApiEnterpriseConvocationAttendee) => void
  onAttendeeUpdate: (row: ApiEnterpriseConvocationAttendee) => void
}) {
  const [ticketCode, setTicketCode] = useState('')
  const [selectedCandidate, setSelectedCandidate] = useState('')
  const eligibleCandidates = candidates.filter((candidate) => candidate.readyToGraduate)
  const createEvent = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    try {
      const row = await admissionsApi.createEnterpriseConvocation({
        title: String(form.get('title')).trim(),
        ceremonyDate: String(form.get('ceremonyDate')),
        venue: String(form.get('venue')).trim(),
        gownFee: Number(form.get('gownFee')),
      })
      onEvent(row)
      formElement.reset()
      toast.success('Convocation created.')
    } catch (caught) { toast.error(messageOf(caught, 'Convocation could not be created.')) }
  }
  const allocate = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!selectedEvent || !selectedCandidate) return
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    try {
      const row = await admissionsApi.allocateEnterpriseConvocationAttendee(selectedEvent.id, {
        candidateId: selectedCandidate,
        guestTickets: Number(form.get('guestTickets')),
        gownSize: String(form.get('gownSize')) || undefined,
        seatNumber: String(form.get('seatNumber')).trim(),
        awardClassification: String(form.get('awardClassification')).trim(),
      })
      onAttendee(row)
      setSelectedCandidate('')
      formElement.reset()
      toast.success(`Ticket allocated to ${row.graduateName}.`)
    } catch (caught) { toast.error(messageOf(caught, 'Convocation ticket could not be allocated.')) }
  }
  const updateGown = async (row: ApiEnterpriseConvocationAttendee, status: 'ISSUED' | 'RETURNED') => {
    try {
      onAttendeeUpdate(await admissionsApi.updateEnterpriseConvocationGown(row.id, status))
      toast.success(`Gown marked ${status.toLowerCase()}.`)
    } catch (caught) { toast.error(messageOf(caught, 'Gown status could not be updated.')) }
  }
  const checkIn = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!selectedEvent) return
    try {
      onAttendeeUpdate(await admissionsApi.checkInEnterpriseConvocationAttendee(selectedEvent.id, ticketCode.trim()))
      setTicketCode('')
      toast.success('Graduate checked in.')
    } catch (caught) { toast.error(messageOf(caught, 'Ticket could not be checked in.')) }
  }
  return <div className="student-learning-cards">
    {canManage && <Panel title="Plan convocation" description="Create a ceremony in the enterprise convocation register.">
      <form className="live-form-grid" onSubmit={(event) => void createEvent(event)}>
        <label>Convocation title<input name="title" required maxLength={180} /></label>
        <label>Ceremony date<input name="ceremonyDate" type="date" min={today()} required /></label>
        <label>Venue<input name="venue" required maxLength={180} /></label>
        <label>Gown fee<input name="gownFee" type="number" min="0" step="0.01" required defaultValue="0" /></label>
        <div className="live-form-actions"><Button type="submit"><CalendarDays size={14} /> Create convocation</Button></div>
      </form>
    </Panel>}
    <Panel title="Attendee and ticket operations" description="Allocate eligible graduation candidates, reserve seats, manage gown circulation, and check in by ticket code.">
      <div className="live-form-grid">
        <label>Convocation<select value={eventId} onChange={(event) => onEventChange(event.target.value)}>
          <option value="">Select a convocation</option>
          {events.map((event) => <option key={event.id} value={event.id}>{event.title} · {event.ceremonyDate} · {event.status}</option>)}
        </select></label>
      </div>
      {canManage && selectedEvent?.status === 'PLANNED' && <form className="live-form-grid" onSubmit={(event) => void allocate(event)}>
        <EntitySearchSelect label="Eligible graduation candidate" name="candidateId" value={selectedCandidate} required
          onChange={setSelectedCandidate} options={eligibleCandidates.map((candidate) => ({
            value: candidate.id, label: `${candidate.studentName} · ${candidate.studentNumber}`,
            detail: `${candidate.programmeName} · ${candidate.cohortYear}`,
          }))} emptyMessage="No eligible graduation candidates found." />
        <label>Seat number<input name="seatNumber" required maxLength={24} placeholder="A-01" /></label>
        <label>Award classification<input name="awardClassification" required maxLength={80} placeholder="First Class" /></label>
        <label>Guest tickets<input name="guestTickets" type="number" min="0" max="10" defaultValue="0" required /></label>
        <label>Gown size<select name="gownSize" defaultValue=""><option value="">No gown requested</option>
          {gownSizes.map((size) => <option key={size}>{size}</option>)}</select></label>
        <div className="live-form-actions"><Button type="submit" disabled={!selectedEvent}>Allocate ticket</Button></div>
      </form>}
      {canManage && selectedEvent && selectedEvent.ceremonyDate === today() && <form className="live-form-grid" onSubmit={(event) => void checkIn(event)}>
        <label>Ticket code for check-in<input value={ticketCode} onChange={(event) => setTicketCode(event.target.value)}
          required maxLength={36} autoComplete="off" /></label>
        <div className="live-form-actions"><Button type="submit"><ShieldCheck size={14} /> Check in</Button></div>
      </form>}
      {!selectedEvent && <EmptyNotice>Select a convocation to review its attendee list.</EmptyNotice>}
      {attendeeError && <p className="scholarship-form-error" role="alert">{attendeeError}</p>}
      {attendeeLoading ? <ContentSkeleton label="Loading attendee allocations" /> : selectedEvent && <Table>
        <thead><tr><th>Graduate</th><th>Award classification</th><th>Seat</th><th>Guests</th><th>Gown</th><th>Ticket</th><th>Check-in</th><th>Actions</th></tr></thead>
        <tbody>{attendees.length ? attendees.map((row) => <tr key={row.id}>
          <td><strong>{row.graduateName}</strong><small>{row.studentNumber}</small></td>
          <td>{row.awardClassification}</td><td>{row.seatNumber}</td><td>{row.guestTickets}</td>
          <td><Badge tone={row.gownStatus === 'ISSUED' ? 'success' : row.gownStatus === 'RETURNED' ? 'neutral' : 'warning'}>{row.gownStatus}</Badge>
            {row.gownSize && <small>Size {row.gownSize}</small>}</td>
          <td><code>{row.ticketCode}</code></td><td>{row.checkedInAt ? new Date(row.checkedInAt).toLocaleTimeString() : 'Not checked in'}</td>
          <td>{canManage && row.gownStatus === 'REQUESTED' && <Button size="sm" type="button" onClick={() => void updateGown(row, 'ISSUED')}>Issue gown</Button>}
            {canManage && row.gownStatus === 'ISSUED' && <Button size="sm" type="button" variant="outline" onClick={() => void updateGown(row, 'RETURNED')}>Return gown</Button>}</td>
        </tr>) : <TableEmptyRow colSpan={8} message="No attendees allocated to this convocation." />}</tbody>
      </Table>}
      {selectedEvent && selectedEvent.ceremonyDate !== today() && <p className="text-muted">Ticket check-in is enabled only on the scheduled ceremony date.</p>}
    </Panel>
    <Button type="button" variant="outline" onClick={onRefresh}><RefreshCw size={14} /> Refresh convocation data</Button>
  </div>
}

function ScriptsPanel({ scripts, periods, courses, student, onStudentChange, canIssue, canMark, onRefresh, onScript, onMarked }: {
  scripts: ApiEnterpriseExamScript[]; periods: Awaited<ReturnType<typeof admissionsApi.academicPeriods>>
  courses: Awaited<ReturnType<typeof admissionsApi.academicCourses>>; student: StudentSearchOption | null
  onStudentChange: (student: StudentSearchOption | null) => void; canIssue: boolean; canMark: boolean; onRefresh: () => void
  onScript: (row: ApiEnterpriseExamScript) => void; onMarked: (row: ApiEnterpriseExamScript) => void
}) {
  const [selectedPeriodId, setSelectedPeriodId] = useState('')
  const createScript = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    if (!student) return
    try {
      const row = await admissionsApi.issueEnterpriseExamScript({
        academicPeriodId: String(form.get('academicPeriodId')),
        courseUnitId: String(form.get('courseUnitId')),
        studentId: student.id,
      })
      onScript(row)
      onStudentChange(null)
      formElement.reset()
      toast.success(`Anonymous script ${row.scriptCode} issued.`)
    } catch (caught) { toast.error(messageOf(caught, 'Exam script could not be issued.')) }
  }
  const markScript = async (event: FormEvent<HTMLFormElement>, id: string) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      onMarked(await admissionsApi.markEnterpriseExamScript(id, Number(form.get('mark'))))
      toast.success('Anonymous script marked.')
    } catch (caught) { toast.error(messageOf(caught, 'Exam script could not be marked.')) }
  }
  const courseOptions = courses.filter((course) => course.active)
    .map((course) => ({ value: course.id, label: `${course.code} — ${course.title}` }))
  return <div className="student-learning-cards">
    {canIssue && <Panel title="Issue anonymous examination script" description="Issue a script against a student and academic period. The script table keeps student identity hidden during marking.">
      <form className="live-form-grid" onSubmit={(event) => void createScript(event)}>
        <label>Academic period<select name="academicPeriodId" required value={selectedPeriodId}
          onChange={(event) => setSelectedPeriodId(event.target.value)}>
          <option value="">Select a period</option>{periods.map((period) => <option key={period.id} value={period.id}>
            {period.academicYear} · {period.semester.replace(/_/g, ' ')}{period.active ? ' · Active' : ''}</option>)}
        </select></label>
        <EntitySearchSelect label="Course unit" name="courseUnitId" required options={courseOptions}
          emptyMessage="No course units available." />
        <StudentSearchSelect label="Student" name="studentId" selectedStudent={student}
          onSelect={onStudentChange} required />
        <div className="live-form-actions"><Button type="submit" disabled={!selectedPeriodId || !student}>Issue script</Button></div>
      </form>
    </Panel>}
    <Panel title="Anonymous script register" description={`${scripts.length} issued scripts · scripts are displayed by anonymous code and course only.`}>
      <Table>
        <thead><tr><th>Script code</th><th>Course</th><th>Mark</th><th>Status</th><th>Issued</th>{canMark && <th>Record mark</th>}</tr></thead>
        <tbody>{scripts.length ? scripts.map((row) => {
          const course = courses.find((item) => item.id === row.courseUnitId)
          return <tr key={row.id}><td><strong>{row.scriptCode}</strong></td>
            <td>{course ? `${course.code} — ${course.title}` : 'Course details unavailable'}</td>
            <td>{row.anonymousMark ?? '—'}</td><td><Badge tone={row.status === 'MARKED' ? 'success' : 'warning'}>{row.status}</Badge></td>
            <td>{new Date(row.createdAt).toLocaleDateString()}</td>
            {canMark && <td>{row.status === 'ISSUED' ? <form className="enterprise-inline-form" onSubmit={(event) => void markScript(event, row.id)}>
              <label className="visually-hidden" htmlFor={`script-mark-${row.id}`}>Mark for {row.scriptCode}</label>
              <input id={`script-mark-${row.id}`} name="mark" type="number" min="0" step="0.01" required aria-label={`Mark for ${row.scriptCode}`} />
              <Button size="sm" type="submit">Save mark</Button>
            </form> : 'Complete'}</td>}
          </tr>
        }) : <TableEmptyRow colSpan={canMark ? 6 : 5} message="No examination scripts found." />}</tbody>
      </Table>
    </Panel>
    <Button type="button" variant="outline" onClick={onRefresh}><RefreshCw size={14} /> Refresh script register</Button>
  </div>
}

function ExportsPanel({ exports, canCreateRecord, onRefresh, onExport }: {
  exports: ApiEnterpriseRegulatoryExport[]; canCreateRecord: boolean; onRefresh: () => void
  onExport: (row: ApiEnterpriseRegulatoryExport) => void
}) {
  const [filterOptions, setFilterOptions] = useState<Awaited<ReturnType<typeof admissionsApi.reportOptions>> | null>(null)
  const [downloading, setDownloading] = useState(false)
  const [downloadError, setDownloadError] = useState('')
  useEffect(() => {
    let active = true
    void admissionsApi.reportOptions().then((options) => {
      if (active) setFilterOptions(options)
    }).catch((caught: unknown) => {
      if (active) setDownloadError(messageOf(caught, 'Export filters could not be loaded.'))
    })
    return () => { active = false }
  }, [])

  const download = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const packOption = regulatoryPacks.find((option) => option.value === String(form.get('pack')))
    if (!packOption) {
      setDownloadError('Select a supported regulatory export pack.')
      return
    }
    const pack = packOption.value
    const year = String(form.get('academicYear')).trim()
    const from = String(form.get('from'))
    const to = String(form.get('to'))
    if (from && to && from > to) {
      setDownloadError('The start date must be on or before the end date.')
      return
    }
    setDownloading(true)
    setDownloadError('')
    try {
      const blob = await admissionsApi.downloadEnterpriseRegulatoryExport(pack, {
        academicYear: year,
        academicPeriodId: String(form.get('academicPeriodId')) || undefined,
        programmeId: String(form.get('programmeId')) || undefined,
        currency: String(form.get('currency')).trim().toUpperCase() || undefined,
        intake: String(form.get('intake')).trim() || undefined,
        from: from || undefined,
        to: to || undefined,
      })
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `tims-${pack.toLowerCase()}-${year.replace(/\//g, '-')}.csv`
      document.body.appendChild(link)
      link.click()
      link.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 0)
      toast.success('Regulatory export generated and downloaded.')
      onRefresh()
    } catch (caught) {
      setDownloadError(messageOf(caught, 'Regulatory export could not be generated.'))
    } finally { setDownloading(false) }
  }
  const createRecord = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    try {
      const row = await admissionsApi.createEnterpriseRegulatoryExport({
        exportType: String(form.get('exportType')),
        academicYear: String(form.get('recordYear')).trim(),
        recordCount: Number(form.get('recordCount')),
        summary: String(form.get('summary')).trim(),
      })
      onExport(row)
      formElement.reset()
      toast.success('Regulatory export record created.')
    } catch (caught) { toast.error(messageOf(caught, 'Export record could not be created.')) }
  }
  const currentYear = String(new Date().getFullYear())
  return <div className="student-learning-cards">
    <Panel title="Generate regulatory data pack" description="Generate a filtered CSV pack. Each successful download is automatically recorded in the export history.">
      <form className="live-form-grid" onSubmit={(event) => void download(event)}>
        <label>Export pack<select name="pack" required defaultValue="NCHE_ENROLMENT">
          {regulatoryPacks.map((pack) => <option key={pack.value} value={pack.value}>{pack.label}</option>)}
        </select></label>
        <label>Academic year<input name="academicYear" required maxLength={30} defaultValue={currentYear} /></label>
        <label>Academic period<select name="academicPeriodId" defaultValue=""><option value="">All periods</option>
          {filterOptions?.academicPeriods.map((period) => <option key={period.id} value={period.id}>{period.label}</option>)}</select></label>
        <label>Programme<select name="programmeId" defaultValue=""><option value="">All programmes</option>
          {filterOptions?.programmes.map((programme) => <option key={programme.id} value={programme.id}>{programme.code} — {programme.name}</option>)}</select></label>
        <label>Currency<select name="currency" defaultValue=""><option value="">All currencies</option>
          {filterOptions?.currencies.map((currency) => <option key={currency}>{currency}</option>)}</select></label>
        <label>Intake<input name="intake" maxLength={80} /></label>
        <label>From date<input name="from" type="date" /></label>
        <label>To date<input name="to" type="date" /></label>
        <div className="live-form-actions"><Button type="submit" loading={downloading}><Download size={14} /> Generate CSV</Button></div>
      </form>
      {downloadError && <p className="scholarship-form-error" role="alert">{downloadError}</p>}
    </Panel>
    {canCreateRecord && <Panel title="Record an externally generated export" description="Use this audit record only for exports generated outside this workspace. Downloads above are recorded automatically.">
      <form className="live-form-grid" onSubmit={(event) => void createRecord(event)}>
        <label>Export type<input name="exportType" required maxLength={120} /></label>
        <label>Academic year<input name="recordYear" required maxLength={30} defaultValue={currentYear} /></label>
        <label>Record count<input name="recordCount" type="number" min="1" step="1" required /></label>
        <label className="live-form-wide">Summary<textarea name="summary" required maxLength={2000} rows={3} /></label>
        <div className="live-form-actions"><Button type="submit">Save audit record</Button></div>
      </form>
    </Panel>}
    <Panel title="Export history" description={`${exports.length} export records.`}>
      <Table>
        <thead><tr><th>Pack</th><th>Academic year</th><th>Rows</th><th>Summary</th><th>Created</th></tr></thead>
        <tbody>{exports.length ? exports.map((row) => <tr key={row.id}><td>{regulatoryPacks.find((pack) => pack.value === row.exportType)?.label ?? row.exportType}</td>
          <td>{row.academicYear}</td><td>{row.recordCount.toLocaleString()}</td><td>{row.summary}</td>
          <td>{new Date(row.createdAt).toLocaleString()}</td></tr>)
          : <TableEmptyRow colSpan={5} message="No regulatory exports have been recorded." />}</tbody>
      </Table>
    </Panel>
    <RegulatoryTemplatesPanel canCreateRecord={canCreateRecord} onApplied={onRefresh} />
    <Button type="button" variant="outline" onClick={onRefresh}><RefreshCw size={14} /> Refresh export history</Button>
  </div>
}

function RegulatoryTemplatesPanel({ canCreateRecord, onApplied }: { canCreateRecord: boolean; onApplied: () => void }) {
  const [templates, setTemplates] = useState<ApiRegulatoryExportTemplate[]>([])
  const [error, setError] = useState('')
  const [busyId, setBusyId] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    void admissionsApi.enterpriseRegulatoryExportTemplates()
      .then((rows) => { if (active) { setTemplates(rows); setError('') } })
      .catch((caught: unknown) => { if (active) setError(messageOf(caught, 'Export templates could not be loaded.')) })
    return () => { active = false }
  }, [reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)

  const createTemplate = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const filtersText = String(form.get('filtersJson')).trim()
    if (filtersText) {
      try {
        const parsed: unknown = JSON.parse(filtersText)
        if (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed)) throw new Error('not-object')
      } catch {
        setError('Filters must be a valid JSON object, e.g. {"currency":"UGX"}.')
        return
      }
    }
    try {
      await admissionsApi.createEnterpriseRegulatoryExportTemplate({
        name: String(form.get('name')).trim(),
        packType: String(form.get('packType')),
        academicYear: String(form.get('academicYear')).trim() || undefined,
        filtersJson: filtersText || undefined,
      })
      formElement.reset()
      toast.success('Regulatory export template saved.')
      refresh()
    } catch (caught) { setError(messageOf(caught, 'Template could not be saved.')) }
  }

  const applyTemplate = async (template: ApiRegulatoryExportTemplate) => {
    setBusyId(template.id)
    setError('')
    try {
      let filters: { academicPeriodId?: string; programmeId?: string; currency?: string; intake?: string; from?: string; to?: string } = {}
      if (template.filtersJson) {
        try { filters = JSON.parse(template.filtersJson) as typeof filters } catch { /* ignore malformed stored filters */ }
      }
      const academicYear = template.academicYear ?? String(new Date().getFullYear())
      const blob = await admissionsApi.downloadEnterpriseRegulatoryExport(
        template.packType as ApiEnterpriseRegulatoryExportPack,
        { academicYear, ...filters },
      )
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `tims-${template.packType.toLowerCase()}-${academicYear.replace(/\//g, '-')}.csv`
      document.body.appendChild(link)
      link.click()
      link.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 0)
      toast.success(`Template "${template.name}" applied and downloaded.`)
      onApplied()
    } catch (caught) {
      setError(messageOf(caught, 'Template could not be applied.'))
    } finally { setBusyId('') }
  }

  const deleteTemplate = async (template: ApiRegulatoryExportTemplate) => {
    const ok = await confirmAction({
      title: `Delete export template "${template.name}"?`,
      text: 'This action cannot be undone.',
      confirmText: 'Delete template',
      tone: 'danger',
    })
    if (!ok) return
    setBusyId(template.id)
    void admissionsApi.deleteEnterpriseRegulatoryExportTemplate(template.id)
      .then(() => { toast.success('Export template deleted.'); refresh() })
      .catch((caught: unknown) => toast.error(messageOf(caught, 'Template could not be deleted.')))
      .finally(() => setBusyId(''))
  }

  return <>
    {canCreateRecord && <Panel title="Save an export template" description="Reusable pack, academic year, and filter set (JSON object such as currency, programme, intake, or date range) for repeat regulatory submissions.">
      <form className="live-form-grid" onSubmit={(event) => void createTemplate(event)}>
        <label>Template name<input name="name" required maxLength={120} placeholder="e.g. NCHE 2026 enrolment — UGX" /></label>
        <label>Export pack<select name="packType" required defaultValue="NCHE_ENROLMENT">
          {regulatoryPacks.map((pack) => <option key={pack.value} value={pack.value}>{pack.label}</option>)}
        </select></label>
        <label>Academic year (optional)<input name="academicYear" maxLength={30} placeholder="Defaults to current year when applied" /></label>
        <label className="live-form-wide">Filters JSON (optional)<textarea name="filtersJson" rows={2} maxLength={2000}
          placeholder='{"currency":"UGX","intake":"August"}' /></label>
        <div className="live-form-actions"><Button type="submit">Save template</Button></div>
      </form>
      {error && <p className="scholarship-form-error" role="alert">{error}</p>}
    </Panel>}
    <Panel title="Export templates" description={`${templates.length} saved templates. Applying a template downloads the pack with its stored filters.`}>
      <Table>
        <thead><tr><th>Name</th><th>Pack</th><th>Academic year</th><th>Filters</th><th>Created</th><th>Action</th></tr></thead>
        <tbody>{templates.length ? templates.map((row) => <tr key={row.id}>
          <td><strong>{row.name}</strong></td>
          <td>{regulatoryPacks.find((pack) => pack.value === row.packType)?.label ?? row.packType}</td>
          <td>{row.academicYear ?? 'Current year'}</td>
          <td>{row.filtersJson ? <code>{row.filtersJson}</code> : '—'}</td>
          <td>{row.createdAt ? new Date(row.createdAt).toLocaleString() : '—'}</td>
          <td><div className="student-row-actions">
            <Button type="button" size="sm" disabled={busyId === row.id} onClick={() => void applyTemplate(row)}><Download size={14} /> Apply &amp; download</Button>
            {canCreateRecord && <Button type="button" size="sm" variant="outline" disabled={busyId === row.id} onClick={() => deleteTemplate(row)}><Trash2 size={14} /> Delete</Button>}
          </div></td>
        </tr>) : <TableEmptyRow colSpan={6} message="No export templates saved yet." />}</tbody>
      </Table>
      {error && !canCreateRecord && <p className="scholarship-form-error" role="alert">{error}</p>}
    </Panel>
  </>
}

function Table({ children }: { children: ReactNode }) {
  return <div className="table-responsive"><table className="data-table live-data-table">{children}</table></div>
}
