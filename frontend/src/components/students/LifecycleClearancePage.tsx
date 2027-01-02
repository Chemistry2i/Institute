import { useEffect, useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router-dom'
import {
  Ban,
  CheckCircle2,
  ClipboardCheck,
  CreditCard,
  Download,
  Eye,
  FileCheck2,
  GraduationCap,
  Lock,
  Power,
  RefreshCw,
  ShieldCheck,
  Unlock,
  UsersRound,
} from 'lucide-react'
import toast from 'react-hot-toast'
import { promptInput } from '../../lib/alerts'
import { maskDatabaseId } from '../../lib/formatters'
import {
  admissionsApi,
  type ApiAcademicPeriod,
  type ApiClearancePolicy,
  type ApiEnrolmentVerification,
  type ApiRegistrationPeriod,
  type ApiExamPermit,
  type ApiExamSession,
  type ApiFeeAssessment,
  type ApiFeeCategory,
  type ApiFinancialClearance,
  type ApiFinancialHold,
  type ApiInstitutionalLifecycleDashboard,
  type ApiPaymentPlanInstalment,
  type ApiProofOfEnrolment,
  type ApiRegistrationRequirement,
  type ApiSemesterRegistration,
  type ApiStudentPaymentPlan,
  type ApiUnifiedDocumentVerification,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { StudentSearchSelect } from '../shared/EntitySearchSelect'
import { ModalShell } from '../shared/ModuleWorkspace'
import { ModuleAnalyticsPanel } from '../shared/ModuleAnalyticsPanel'
import { Badge, Button, Card, ErrorState, KpiCard, SortableTableHeader, sortTableRows, TableEmptyRow, TableRowActions, TableSkeleton, type TableSortDirection } from '../shared/ui'

type LifecycleTab = 'policies' | 'assessments' | 'enrolment' | 'registration' | 'permits'

function sortLifecycleRows<T>(rows: T[], key: string, direction: TableSortDirection,
  values: (row: T) => Record<string, string | number | null | undefined>) {
  return sortTableRows(rows, (row) => values(row)[key], direction)
}

function tabFromPath(pathname: string): LifecycleTab {
  if (pathname.startsWith('/finance/clearance/assessments')) return 'assessments'
  if (pathname.startsWith('/finance/clearance/enrolment')) return 'enrolment'
  if (pathname.startsWith('/finance/clearance/registration')) return 'registration'
  if (pathname.startsWith('/finance/clearance/permits')) return 'permits'
  return 'policies'
}

export function LifecycleClearancePage() {
  const { can } = useAppContext()
  const { pathname } = useLocation()
  const tab = tabFromPath(pathname)

  const [periods, setPeriods] = useState<ApiAcademicPeriod[]>([])
  const [dashboard, setDashboard] = useState<ApiInstitutionalLifecycleDashboard | null>(null)
  const [policies, setPolicies] = useState<ApiClearancePolicy[]>([])
  const [policyActivity, setPolicyActivity] = useState('REGISTRATION')
  const [holds, setHolds] = useState<ApiFinancialHold[]>([])
  const [plans, setPlans] = useState<ApiStudentPaymentPlan[]>([])
  const [selectedPlanId, setSelectedPlanId] = useState('')
  const [instalments, setInstalments] = useState<ApiPaymentPlanInstalment[]>([])
  const [clearances, setClearances] = useState<ApiFinancialClearance[]>([])
  const [feeCategories, setFeeCategories] = useState<ApiFeeCategory[]>([])
  const [feeAssessments, setFeeAssessments] = useState<ApiFeeAssessment[]>([])
  const [verifications, setVerifications] = useState<ApiEnrolmentVerification[]>([])
  const [proofs, setProofs] = useState<ApiProofOfEnrolment[]>([])
  const [regRequirements, setRegRequirements] = useState<ApiRegistrationRequirement[]>([])
  const [regPeriods, setRegPeriods] = useState<ApiRegistrationPeriod[]>([])
  const [semRegs, setSemRegs] = useState<ApiSemesterRegistration[]>([])
  const [sessions, setSessions] = useState<ApiExamSession[]>([])
  const [permits, setPermits] = useState<ApiExamPermit[]>([])
  const [bulkSessionId, setBulkSessionId] = useState('')
  const [verification, setVerification] = useState<ApiUnifiedDocumentVerification | null>(null)
  const [verifyInput, setVerifyInput] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [sortKey, setSortKey] = useState('student')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const [instalmentSortKey, setInstalmentSortKey] = useState('dueDate')
  const [instalmentSortDirection, setInstalmentSortDirection] = useState<TableSortDirection>('ascending')
  const sortBy = (key: string) => {
    if (key === sortKey) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key); setSortDirection('ascending') }
  }
  const sortInstalmentsBy = (key: string) => {
    if (key === instalmentSortKey) setInstalmentSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setInstalmentSortKey(key); setInstalmentSortDirection('ascending') }
  }
  useEffect(() => {
    setSortKey('student')
    setSortDirection('ascending')
  }, [tab])
  const [detailRecord, setDetailRecord] = useState<{ title: string; subtitle: string; rows: Array<[string, string]> } | null>(null)
  const selectedPolicy = policies.find(policy => policy.activityType === policyActivity)
  const policyFormKey = `${policyActivity}:${selectedPolicy?.updatedAt ?? 'new'}`

  const refresh = () => setReloadKey((k) => k + 1)
  const recordInstalmentPayment = async (instalment: ApiPaymentPlanInstalment) => {
    const paymentReference = await promptInput({
      title: 'Record instalment payment',
      label: 'Receipt or transaction reference',
      placeholder: 'e.g. RCP-2026-00918',
      confirmText: 'Continue',
      tone: 'primary',
    })
    if (!paymentReference?.trim()) return
    const paymentMethod = await promptInput({
      title: 'Payment method',
      label: 'Enter payment method',
      placeholder: 'e.g. MANUAL, BANK_TRANSFER, MOBILE_MONEY',
      defaultValue: 'MANUAL',
      confirmText: 'Record payment',
      tone: 'primary',
    })
    if (!paymentMethod?.trim()) return
    try {
      await admissionsApi.markInstalmentPaid(instalment.id, {
        paymentReference: paymentReference.trim(),
        idempotencyKey: `${instalment.id}:${paymentReference.trim()}`,
        amount: instalment.amount,
        paymentMethod: paymentMethod.trim(),
      })
      toast.success('Payment receipt recorded and instalment settled.')
      refresh()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Payment could not be recorded.')
    }
  }

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    Promise.all([
      admissionsApi.academicPeriods().catch(() => [] as ApiAcademicPeriod[]),
      admissionsApi.institutionalLifecycleDashboard().catch(() => null),
      admissionsApi.clearancePolicies().catch(() => [] as ApiClearancePolicy[]),
      admissionsApi.financialHolds().catch(() => [] as ApiFinancialHold[]),
      admissionsApi.studentPaymentPlans().catch(() => [] as ApiStudentPaymentPlan[]),
      admissionsApi.financialClearances().catch(() => [] as ApiFinancialClearance[]),
      admissionsApi.feeCategories().catch(() => [] as ApiFeeCategory[]),
      admissionsApi.feeAssessments().catch(() => [] as ApiFeeAssessment[]),
      admissionsApi.enrolmentVerifications().catch(() => [] as ApiEnrolmentVerification[]),
      admissionsApi.proofOfEnrolments().catch(() => [] as ApiProofOfEnrolment[]),
      admissionsApi.registrationRequirements().catch(() => [] as ApiRegistrationRequirement[]),
      admissionsApi.registrationPeriods().catch(() => [] as ApiRegistrationPeriod[]),
      admissionsApi.semesterRegistrations().catch(() => [] as ApiSemesterRegistration[]),
      admissionsApi.examSessions().catch(() => [] as ApiExamSession[]),
      admissionsApi.examPermits().catch(() => [] as ApiExamPermit[]),
    ])
      .then(([p, dash, pol, h, pl, cl, cats, assess, verif, poe, reqs, rper, sr, ses, perm]) => {
        if (!active) return
        setPeriods(p)
        setDashboard(dash)
        setPolicies(pol)
        setHolds(h)
        setPlans(pl)
        setClearances(cl)
        setFeeCategories(cats)
        setFeeAssessments(assess)
        setVerifications(verif)
        setProofs(poe)
        setRegRequirements(reqs)
        setRegPeriods(rper)
        setSemRegs(sr)
        setSessions(ses)
        setPermits(perm)
        if (!bulkSessionId && ses[0]) setBulkSessionId(ses[0].id)
      })
      .catch((err: unknown) => {
        if (active) setError(err instanceof Error ? err.message : 'Lifecycle clearance data could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  useEffect(() => {
    if (!selectedPlanId) {
      setInstalments([])
      return
    }
    void admissionsApi.paymentPlanInstalments(selectedPlanId).then(setInstalments).catch(() => setInstalments([]))
  }, [selectedPlanId, reloadKey])

  if (!can('finance.view') && !can('registration.view') && !can('examinations.view') && !can('administration.read')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your current role does not have access to financial clearance and examination permits.</p></Card>
  }

  const savePolicy = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    try {
      await admissionsApi.saveClearancePolicy({
        activityType: String(form.get('activityType')),
        minPaymentPercent: Number(form.get('minPaymentPercent')),
        allowApprovedPaymentPlan: form.get('allowApprovedPaymentPlan') === 'on',
        requireNoFinancialHold: form.get('requireNoFinancialHold') === 'on',
        active: form.get('active') === 'on',
      })
      toast.success('Clearance policy saved.')
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not save policy.')
    }
  }

  const placeHold = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    try {
      await admissionsApi.placeFinancialHold({
        studentId: String(form.get('studentId')),
        reason: String(form.get('reason')).trim(),
      })
      toast.success('Financial hold placed.')
      e.currentTarget.reset()
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not place hold.')
    }
  }

  const createPlan = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    try {
      const created = await admissionsApi.createStudentPaymentPlan({
        studentId: String(form.get('studentId')),
        academicPeriodId: String(form.get('academicPeriodId')),
        agreedAmount: Number(form.get('agreedAmount')),
        currency: String(form.get('currency')).trim() || 'UGX',
        instalmentsCount: Number(form.get('instalmentsCount')),
        nextDueOn: String(form.get('nextDueOn')),
        notes: String(form.get('notes')).trim() || undefined,
      })
      setSelectedPlanId(created.id)
      toast.success('Payment plan & instalments created.')
      e.currentTarget.reset()
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not create payment plan.')
    }
  }

  const evaluateClearance = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    try {
      const res = await admissionsApi.evaluateFinancialClearance(
        String(form.get('studentId')),
        String(form.get('academicPeriodId')) || undefined,
        String(form.get('activityType')),
      )
      toast.success(`Evaluated: ${res.status}`)
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not evaluate clearance.')
    }
  }

  return <>
    {tab === 'policies' && dashboard && <section className="stats-grid module-kpi-strip" aria-label="Institutional lifecycle dashboards">
      <KpiCard label="Assessed fees" value={dashboard.totalAssessedFees.toLocaleString()} detail={`Paid: ${dashboard.totalConfirmedPayments.toLocaleString()}`} tone="blue" icon={CreditCard} />
      <KpiCard label="Outstanding" value={dashboard.totalOutstandingBalances.toLocaleString()} detail={`${dashboard.activeFinancialHolds} active holds · ${dashboard.activePaymentPlans} plans`} tone="amber" icon={Lock} />
      <KpiCard label="Registered students" value={String(dashboard.registeredStudents)} detail={`${dashboard.pendingSemesterRegistrations} unregistered`} tone="teal" icon={UsersRound} />
      <KpiCard label="Exam permits" value={String(dashboard.permitsGenerated)} detail={`${dashboard.examSessionsCount} sessions · ${dashboard.permitsRevoked} revoked`} tone="purple" icon={FileCheck2} />
      <KpiCard label="Graduation clearance" value={String(dashboard.graduationClearedCount)} detail={`${dashboard.graduationPendingCount} pending clearance`} tone="teal" icon={GraduationCap} />
    </section>}
    {tab === 'policies' && dashboard && (() => {
      const feePct = dashboard.totalAssessedFees > 0 ? Math.min(100, Math.round((dashboard.totalConfirmedPayments / dashboard.totalAssessedFees) * 100)) : 0
      const regTotal = dashboard.registeredStudents + dashboard.pendingSemesterRegistrations
      const regPct = regTotal > 0 ? Math.min(100, Math.round((dashboard.registeredStudents / regTotal) * 100)) : 0
      const gradTotal = dashboard.graduationClearedCount + dashboard.graduationPendingCount
      const gradPct = gradTotal > 0 ? Math.min(100, Math.round((dashboard.graduationClearedCount / gradTotal) * 100)) : 0
      const bars = [
        { label: 'Fee collection rate', detail: `${dashboard.totalConfirmedPayments.toLocaleString()} / ${dashboard.totalAssessedFees.toLocaleString()} (${feePct}%)`, pct: feePct },
        { label: 'Semester registration completion', detail: `${dashboard.registeredStudents} / ${regTotal} students (${regPct}%)`, pct: regPct },
        { label: 'Graduation clearance completion', detail: `${dashboard.graduationClearedCount} / ${gradTotal} candidates (${gradPct}%)`, pct: gradPct },
      ]
      return (
        <Card className="live-table-card" style={{ marginBottom: 16 }}>
          <div className="table-card-head"><div><h4>Lifecycle completion analytics</h4><p>Live collection, registration, and graduation clearance progress.</p></div></div>
          <div className="module-analytics-bars" style={{ padding: '0 20px 20px' }}>
            {bars.map((b) => (
              <div className="module-analytics-bar" key={b.label}>
                <div className="module-analytics-bar-meta"><span>{b.label}</span><strong>{b.detail}</strong></div>
                <div className="module-analytics-track"><span style={{ width: `${b.pct}%` }} /></div>
              </div>
            ))}
          </div>
        </Card>
      )
    })()}

    <div className="live-module-tabbar finance-clearance-tabbar">
      <nav className="staff-workspace-nav finance-clearance-tabs" aria-label="Lifecycle clearance sections">
        <Link className={tab === 'policies' ? 'active' : ''} to="/finance/clearance"><ShieldCheck size={15} />Policies, holds & plans</Link>
        <Link className={tab === 'assessments' ? 'active' : ''} to="/finance/clearance/assessments"><CreditCard size={15} />Fee assessments</Link>
        <Link className={tab === 'enrolment' ? 'active' : ''} to="/finance/clearance/enrolment"><FileCheck2 size={15} />Enrolment verification</Link>
        <Link className={tab === 'registration' ? 'active' : ''} to="/finance/clearance/registration"><ClipboardCheck size={15} />Semester registration</Link>
        <Link className={tab === 'permits' ? 'active' : ''} to="/finance/clearance/permits"><GraduationCap size={15} />Exam permits</Link>
      </nav>
      <Button type="button" size="sm" variant="outline" disabled={loading} onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
    </div>

    {error && <ErrorState title="Lifecycle clearance unavailable" description={error} onRetry={refresh} />}
    {loading && <TableSkeleton rows={5} columns={6} label="Loading clearance and permits" />}

    {!loading && !error && tab === 'policies' && <>
      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Configure clearance policy</h4><p>Set per-activity payment thresholds without hardcoding rules.</p></div></div>
          <form key={policyFormKey} className="modal-form-grid" onSubmit={(e) => void savePolicy(e)}>
            <label>Activity<select name="activityType" value={policyActivity} onChange={event => setPolicyActivity(event.target.value)}><option value="ENROLMENT">Initial enrolment</option><option value="REGISTRATION">Semester registration</option><option value="EXAM_PERMIT">Examination permit</option><option value="GRADUATION">Graduation clearance</option></select></label>
            <label>Min payment %<input name="minPaymentPercent" type="number" min="0" max="100" step="0.01" defaultValue={selectedPolicy?.minPaymentPercent ?? 100} required /></label>
            <label className="settings-inline-toggle"><input name="allowApprovedPaymentPlan" type="checkbox" defaultChecked={selectedPolicy?.allowApprovedPaymentPlan ?? true} /> Allow approved payment plan</label>
            <label className="settings-inline-toggle"><input name="requireNoFinancialHold" type="checkbox" defaultChecked={selectedPolicy?.requireNoFinancialHold ?? true} /> Require no active financial hold</label>
            <label className="settings-inline-toggle"><input name="active" type="checkbox" defaultChecked={selectedPolicy?.active ?? true} /> Policy active</label>
            <div className="modal-form-wide"><Button type="submit">Save policy</Button></div>
          </form>
          {policies.length > 0 && <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Activity" sortKey="activity" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Min %" sortKey="minimum" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Payment plan</th><th>Hold check</th></tr></thead><tbody>
            {sortLifecycleRows(policies, sortKey, sortDirection, (row) => ({ activity: row.activityType, minimum: row.minPaymentPercent })) .map((p) => <tr key={p.id}><td><strong>{p.activityType}</strong></td><td>{p.minPaymentPercent}%</td><td>{p.allowApprovedPaymentPlan ? 'Allowed' : 'No'}</td><td>{p.requireNoFinancialHold ? 'Enforced' : 'Bypassed'}</td></tr>)}
          </tbody></table></div>}
        </Card>

        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Evaluate student clearance</h4><p>Live check against invoices, receipts, holds, and payment plans.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void evaluateClearance(e)}>
            <StudentSearchSelect label="Student" name="studentId" required />
            <label>Academic period<select name="academicPeriodId"><option value="">All periods</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <label>Activity<select name="activityType"><option value="REGISTRATION">Semester registration</option><option value="EXAM_PERMIT">Examination permit</option><option value="ENROLMENT">Initial enrolment</option><option value="GRADUATION">Graduation clearance</option></select></label>
            <div className="modal-form-wide"><Button type="submit"><CheckCircle2 size={14} /> Evaluate clearance</Button></div>
          </form>
        </Card>
      </div>

      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Place financial hold</h4><p>{holds.filter((h) => h.active).length} active holds</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void placeHold(e)}>
            <StudentSearchSelect label="Student" name="studentId" required />
            <label className="modal-form-wide">Reason<input name="reason" maxLength={500} required /></label>
            <div className="modal-form-wide"><Button type="submit"><Lock size={14} /> Place hold</Button></div>
          </form>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Approve student payment plan</h4><p>{plans.length} plans with instalment tracking</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void createPlan(e)}>
            <StudentSearchSelect label="Student" name="studentId" required />
            <label>Academic period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <label>Agreed amount<input name="agreedAmount" type="number" min="1" step="0.01" required /></label>
            <label>Currency<input name="currency" defaultValue="UGX" maxLength={3} required /></label>
            <label>Instalments<input name="instalmentsCount" type="number" min="1" defaultValue="2" required /></label>
            <label>First due date<input name="nextDueOn" type="date" required /></label>
            <div className="modal-form-wide"><Button type="submit">Approve payment plan</Button></div>
          </form>
        </Card>
      </div>

      {plans.length > 0 && <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Payment plans & instalments ({plans.length})</h4><p>Select a plan to view and record instalment payments.</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Agreed" sortKey="amount" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Instalments" sortKey="count" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Next due" sortKey="date" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>{sortTableRows(plans, (row) => ({
            student: row.studentLabel, amount: row.agreedAmount, count: row.instalmentsCount, date: row.nextDueOn, status: row.status,
          } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((pl) => <tr key={pl.id}>
            <td><strong>{pl.studentLabel}</strong></td><td>{pl.currency} {pl.agreedAmount.toLocaleString()}</td>
            <td>{pl.instalmentsCount}</td><td>{pl.nextDueOn}</td><td><Badge tone="info">{pl.status}</Badge></td>
            <td><Button type="button" size="sm" variant="outline" onClick={() => setSelectedPlanId(selectedPlanId === pl.id ? '' : pl.id)}>{selectedPlanId === pl.id ? 'Hide' : 'Instalments'}</Button></td>
          </tr>)}</tbody>
        </table></div>
        {selectedPlanId && instalments.length > 0 && <div className="table-responsive governance-inline-panel"><table className="data-table live-data-table">
          <thead><tr>
            <SortableTableHeader label="#" sortKey="number" activeSortKey={instalmentSortKey} direction={instalmentSortDirection} onSort={sortInstalmentsBy} />
            <SortableTableHeader label="Due date" sortKey="dueDate" activeSortKey={instalmentSortKey} direction={instalmentSortDirection} onSort={sortInstalmentsBy} />
            <SortableTableHeader label="Amount" sortKey="amount" activeSortKey={instalmentSortKey} direction={instalmentSortDirection} onSort={sortInstalmentsBy} />
            <SortableTableHeader label="Paid" sortKey="paid" activeSortKey={instalmentSortKey} direction={instalmentSortDirection} onSort={sortInstalmentsBy} />
            <SortableTableHeader label="Status" sortKey="status" activeSortKey={instalmentSortKey} direction={instalmentSortDirection} onSort={sortInstalmentsBy} />
            <SortableTableHeader label="Receipt" sortKey="receipt" activeSortKey={instalmentSortKey} direction={instalmentSortDirection} onSort={sortInstalmentsBy} />
            <th>Action</th>
          </tr></thead>
          <tbody>{sortTableRows(instalments, (row) => ({
            number: row.instalmentNumber, dueDate: row.dueOn, amount: row.amount,
            paid: row.paidAmount, status: row.status, receipt: row.paymentReference,
          } as Record<string, string | number | null | undefined>)[instalmentSortKey], instalmentSortDirection).map((inst) => <tr key={inst.id}>
            <td>Instalment {inst.instalmentNumber}</td><td>{inst.dueOn}</td><td>{inst.amount.toLocaleString()}</td>
            <td>{inst.paidAmount.toLocaleString()}</td><td><Badge tone={inst.status === 'PAID' ? 'success' : 'warning'}>{inst.status}</Badge></td>
            <td>{inst.paymentReference ?? '—'}</td>
            <td>{inst.status !== 'PAID' && <Button type="button" size="sm" variant="outline" onClick={() => void recordInstalmentPayment(inst)}>Record payment</Button>}</td>
          </tr>)}</tbody>
        </table></div>}
      </Card>}

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Evaluated clearances ({clearances.length}) · Active holds ({holds.filter((h) => h.active).length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Activity" sortKey="activity" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Assessed" sortKey="assessed" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Paid" sortKey="paid" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Outstanding" sortKey="outstanding" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Notes</th><th>Action</th></tr></thead>
          <tbody>{clearances.length ? sortTableRows(clearances, (row) => ({
            student: row.studentLabel, activity: row.activityType, assessed: row.totalAssessed,
            paid: row.totalPaid, outstanding: row.outstandingBalance, status: row.status,
          } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((c) => <tr key={c.id}>
            <td><strong>{c.studentLabel}</strong></td><td>{c.activityType}</td>
            <td>{c.totalAssessed.toLocaleString()}</td><td>{c.totalPaid.toLocaleString()}</td><td>{c.outstandingBalance.toLocaleString()}</td>
            <td><Badge tone={c.eligible ? 'success' : 'danger'}>{c.status}</Badge></td><td>{c.notes ?? '—'}</td>
            <td><Button type="button" size="sm" variant="outline" onClick={() => setDetailRecord({ title: 'Clearance evaluation', subtitle: c.studentLabel, rows: [['Student', c.studentLabel], ['Activity', c.activityType], ['Total assessed', c.totalAssessed.toLocaleString()], ['Total paid', c.totalPaid.toLocaleString()], ['Outstanding', c.outstandingBalance.toLocaleString()], ['Status', c.status], ['Eligible', c.eligible ? 'Yes' : 'No'], ['Notes', c.notes ?? '—']] })}><Eye size={13} /> View</Button></td>
          </tr>) : <TableEmptyRow colSpan={8} message="No clearance evaluations recorded yet." />}</tbody>
        </table></div>
        {holds.filter((h) => h.active).length > 0 && <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Student on hold" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Reason" sortKey="reason" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Placed" sortKey="placed" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>{sortTableRows(holds.filter((h) => h.active), (row) => ({
            student: row.studentLabel, reason: row.reason, placed: row.placedAt,
          } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((h) => <tr key={h.id}>
            <td><strong>{h.studentLabel}</strong></td><td>{h.reason}</td><td>{new Date(h.placedAt).toLocaleString()}</td>
            <td><Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.releaseFinancialHold(h.id, 'Cleared by finance').then(() => { toast.success('Hold released.'); refresh() })}><Unlock size={13} /> Release hold</Button></td>
          </tr>)}</tbody>
        </table></div>}
      </Card>
      <ModuleAnalyticsPanel reportType="FINANCE" requiredPermission="finance.view" />
    </>}

    {!loading && !error && tab === 'assessments' && <>
      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Standardized fee categories</h4><p>{feeCategories.length} configured categories</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.createFeeCategory({
              code: String(form.get('code')).trim(),
              name: String(form.get('name')).trim(),
              description: String(form.get('description')).trim() || undefined,
              compulsory: form.get('compulsory') === 'on',
              recurring: form.get('recurring') === 'on',
            }).then(() => { toast.success('Fee category created.'); e.currentTarget.reset(); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not create category.'))
          }}>
            <label>Code<input name="code" placeholder="e.g. TUITION, ICT, EXAM" required /></label>
            <label>Name<input name="name" placeholder="Academic Tuition" required /></label>
            <label className="modal-form-wide">Description<input name="description" maxLength={300} /></label>
            <label className="settings-inline-toggle"><input name="compulsory" type="checkbox" defaultChecked /> Compulsory</label>
            <label className="settings-inline-toggle"><input name="recurring" type="checkbox" defaultChecked /> Recurring per period</label>
            <div className="modal-form-wide"><Button type="submit">Add fee category</Button></div>
          </form>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Generate student fee assessment</h4><p>Auto-calculates from active fee schedules, scholarships, and prior balance.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.generateFeeAssessment({
              studentId: String(form.get('studentId')),
              academicPeriodId: String(form.get('academicPeriodId')),
            }).then((a) => { toast.success(`Assessed: ${a.currency} ${a.totalAssessed.toLocaleString()}`); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not generate assessment.'))
          }}>
            <StudentSearchSelect label="Student" name="studentId" required />
            <label>Academic period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <div className="modal-form-wide"><Button type="submit">Auto-generate fee assessment</Button></div>
          </form>
        </Card>
      </div>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Student fee assessments ({feeAssessments.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Period" sortKey="period" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Programme" sortKey="programme" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Tuition</th><th>Compulsory</th><th>Prev bal</th><th>Scholarship</th><SortableTableHeader label="Total assessed" sortKey="total" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>{feeAssessments.length ? sortLifecycleRows(feeAssessments, sortKey, sortDirection, (row) => ({
            student: row.studentLabel, period: row.periodLabel, programme: row.programmeLabel, total: row.totalAssessed,
          })).map((a) => <tr key={a.id}>
            <td><strong>{a.studentLabel}</strong></td><td>{a.periodLabel}</td><td>{a.programmeLabel}</td>
            <td>{a.currency} {a.tuitionAmount.toLocaleString()}</td><td>{a.compulsoryAmount.toLocaleString()}</td>
            <td>{a.previousBalance.toLocaleString()}</td><td>-{a.discountOrScholarship.toLocaleString()}</td>
            <td><strong>{a.currency} {a.totalAssessed.toLocaleString()}</strong></td>
            <td><Button type="button" size="sm" variant="outline" onClick={() => setDetailRecord({ title: 'Fee assessment', subtitle: `${a.studentLabel} · ${a.periodLabel}`, rows: [['Student', a.studentLabel], ['Academic period', a.periodLabel], ['Programme', a.programmeLabel], ['Currency', a.currency], ['Tuition', a.tuitionAmount.toLocaleString()], ['Compulsory fees', a.compulsoryAmount.toLocaleString()], ['Previous balance', a.previousBalance.toLocaleString()], ['Discount / scholarship', a.discountOrScholarship.toLocaleString()], ['Total assessed', a.totalAssessed.toLocaleString()]] })}><Eye size={13} /> View</Button></td>
          </tr>) : <TableEmptyRow colSpan={9} message="No student fee assessments generated yet." />}</tbody>
        </table></div>
      </Card>
    </>}

    {!loading && !error && tab === 'enrolment' && <>
      <Card className="live-table-card">
        <div className="table-card-head">
          <div><h4>Central registration is managed separately</h4><p>Accepted applicants, identity and document review, conditional-offer checks, finance validation, and student activation are handled by Registry.</p></div>
          <Link className="ui-button ui-button-primary" to="/central-registration"><ShieldCheck size={14} />Open central registration</Link>
        </div>
      </Card>
      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Generate Proof of Enrolment</h4><p>Requires a VERIFIED enrolment checklist.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.generateProofOfEnrolment(String(form.get('studentId')))
              .then((p) => { toast.success(`Issued ${p.documentNumber}`); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not generate Proof of Enrolment.'))
          }}>
            <StudentSearchSelect label="Student" name="studentId" required />
            <div className="modal-form-wide"><Button type="submit">Issue Proof of Enrolment</Button></div>
          </form>
        </Card>
      </div>

      <Card className="live-table-card">
        <div className="table-card-head">
          <div><h4>Verified enrolment records ({verifications.filter((v) => v.status === 'VERIFIED').length})</h4><p>Central registration is finalized by the Registry workspace before Proof of Enrolment is issued.</p></div>
        </div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Application" sortKey="application" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Entry period" sortKey="period" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Verified at" sortKey="verifiedAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>{verifications.filter((v) => v.status === 'VERIFIED').length ? sortLifecycleRows(verifications.filter((v) => v.status === 'VERIFIED'), sortKey, sortDirection, (row) => ({
            student: row.studentLabel, application: row.applicationReference, period: row.academicPeriodLabel ?? '', verifiedAt: row.verifiedAt,
          })).map((v) => <tr key={v.id}>
            <td><strong>{v.studentLabel}</strong></td><td>{v.applicationReference ?? 'Legacy enrolment'}</td>
            <td>{v.academicPeriodLabel ?? maskDatabaseId(v.academicPeriodId)}</td><td>{v.verifiedAt ? new Date(v.verifiedAt).toLocaleString() : '—'}</td>
            <td><Button type="button" size="sm" variant="outline" onClick={() => setDetailRecord({ title: 'Enrolment verification', subtitle: v.studentLabel, rows: [['Student', v.studentLabel], ['Application reference', v.applicationReference ?? 'Legacy enrolment'], ['Academic period', v.academicPeriodLabel ?? maskDatabaseId(v.academicPeriodId)], ['Status', v.status], ['Verified at', v.verifiedAt ? new Date(v.verifiedAt).toLocaleString() : '—']] })}><Eye size={13} /> View</Button></td>
          </tr>) : <TableEmptyRow colSpan={5} message="No verified enrolment records yet." />}</tbody>
        </table></div>
      </Card>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Issued Proofs of Enrolment ({proofs.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Document #" sortKey="document" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Verification code</th><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Version" sortKey="version" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Issued" sortKey="issuedAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>{proofs.length ? sortLifecycleRows(proofs, sortKey, sortDirection, (row) => ({
            document: row.documentNumber, student: row.studentLabel, version: row.versionNumber, status: row.status, issuedAt: row.issuedAt,
          })).map((p) => <tr key={p.id}>
            <td className="reference-code">{p.documentNumber}</td><td><code>{p.verificationCode}</code></td>
            <td><strong>{p.studentLabel}</strong></td><td>v{p.versionNumber}</td>
            <td><Badge tone={p.status === 'REVOKED' ? 'danger' : 'success'}>{p.status}</Badge></td>
            <td>{new Date(p.issuedAt).toLocaleString()}</td>
            <td><TableRowActions actions={[
              { label: 'View Proof of Enrolment', icon: Eye, onClick: () => setDetailRecord({ title: 'Proof of Enrolment', subtitle: p.documentNumber, rows: [['Document #', p.documentNumber], ['Verification code', p.verificationCode], ['Student', p.studentLabel], ['Version', `v${p.versionNumber}`], ['Status', p.status], ['Issued at', new Date(p.issuedAt).toLocaleString()]] }) },
              ...(p.status !== 'REVOKED' ? [{ label: 'Revoke Proof of Enrolment', icon: Ban, tone: 'danger' as const, confirmMessage: `Revoke Proof of Enrolment ${p.documentNumber}?`, onClick: () => void admissionsApi.revokeProofOfEnrolment(p.id, 'Revoked by Registry').then(() => { toast.success('Proof of Enrolment revoked.'); refresh() }) }] : []),
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={7} message="No Proofs of Enrolment issued yet." />}</tbody>
        </table></div>
      </Card>
    </>}

    {!loading && !error && tab === 'registration' && <>
      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Configure registration requirements</h4><p>Per-period deadline, enrolment verification, and financial clearance rules.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.saveRegistrationRequirement({
              academicPeriodId: String(form.get('academicPeriodId')),
              requireActiveStudent: form.get('requireActiveStudent') === 'on',
              requireEnrolmentVerified: form.get('requireEnrolmentVerified') === 'on',
              requireFinancialClearance: form.get('requireFinancialClearance') === 'on',
              lateRegistrationAllowed: form.get('lateRegistrationAllowed') === 'on',
              registrationDeadline: String(form.get('registrationDeadline')) || undefined,
            }).then(() => { toast.success('Registration requirements saved.'); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not save requirements.'))
          }}>
            <label>Academic period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <label>Registration deadline<input name="registrationDeadline" type="date" /></label>
            <label className="settings-inline-toggle"><input name="requireActiveStudent" type="checkbox" defaultChecked /> Require active student</label>
            <label className="settings-inline-toggle"><input name="requireEnrolmentVerified" type="checkbox" /> Require enrolment verified</label>
            <label className="settings-inline-toggle"><input name="requireFinancialClearance" type="checkbox" defaultChecked /> Require financial clearance</label>
            <label className="settings-inline-toggle"><input name="lateRegistrationAllowed" type="checkbox" /> Allow late registration</label>
            <div className="modal-form-wide"><Button type="submit">Save registration rules</Button></div>
          </form>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Confirm semester registration</h4><p>Validates configured requirements before issuing a confirmation reference.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.registerSemester({
              studentId: String(form.get('studentId')),
              academicPeriodId: String(form.get('academicPeriodId')),
            }).then((res) => { toast.success(`Registered: ${res.confirmationReference}`); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Semester registration failed.'))
          }}>
            <StudentSearchSelect label="Student" name="studentId" required />
            <label>Academic period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <div className="modal-form-wide"><Button type="submit">Confirm semester registration</Button></div>
          </form>
        </Card>
      </div>

      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Configure registration period window</h4><p>Explicit open/close dates enforced during semester registration.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.saveRegistrationPeriod({
              academicPeriodId: String(form.get('academicPeriodId')),
              opensOn: String(form.get('opensOn')),
              closesOn: String(form.get('closesOn')),
              lateClosesOn: String(form.get('lateClosesOn')) || undefined,
              active: form.get('active') === 'on',
              notes: String(form.get('notes')).trim() || undefined,
            }).then(() => { toast.success('Registration period saved.'); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not save period.'))
          }}>
            <label>Academic period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <label>Opens on<input name="opensOn" type="date" required /></label>
            <label>Closes on<input name="closesOn" type="date" required /></label>
            <label>Late closes on<input name="lateClosesOn" type="date" /></label>
            <label className="settings-inline-toggle"><input name="active" type="checkbox" defaultChecked /> Active window</label>
            <label className="modal-form-wide">Notes<input name="notes" maxLength={500} /></label>
            <div className="modal-form-wide"><Button type="submit">Save registration period</Button></div>
          </form>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Registration periods ({regPeriods.length})</h4><p>Active registration windows and bulk confirmation.</p></div></div>
          <div className="table-responsive"><table className="data-table live-data-table">
            <thead><tr><SortableTableHeader label="Period" sortKey="period" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Opens" sortKey="opensOn" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Closes" sortKey="closesOn" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
            <tbody>{regPeriods.length ? sortLifecycleRows(regPeriods, sortKey, sortDirection, (row) => ({
              period: row.periodLabel, opensOn: row.opensOn, closesOn: row.closesOn, status: row.active ? 'Active' : 'Closed',
            })).map((rp) => <tr key={rp.id}>
              <td><strong>{rp.periodLabel}</strong></td>
              <td>{rp.opensOn} → {rp.closesOn}{rp.lateClosesOn ? ` (Late: ${rp.lateClosesOn})` : ''}</td>
              <td><Badge tone={rp.active ? 'success' : 'neutral'}>{rp.active ? 'ACTIVE' : 'CLOSED'}</Badge></td>
              <td><TableRowActions actions={[
                { label: 'View registration period', icon: Eye, onClick: () => setDetailRecord({ title: 'Registration period', subtitle: rp.periodLabel, rows: [['Period', rp.periodLabel], ['Opens on', rp.opensOn], ['Closes on', rp.closesOn], ['Late closes on', rp.lateClosesOn ?? '—'], ['Status', rp.active ? 'ACTIVE' : 'CLOSED']] }) },
                { label: rp.active ? 'Close registration window' : 'Open registration window', icon: Power, tone: rp.active ? 'warning' : 'success', onClick: () => void admissionsApi.toggleRegistrationPeriod(rp.id).then(() => { toast.success('Window toggled.'); refresh() }) },
                { label: 'Bulk confirm registrations', icon: CheckCircle2, tone: 'success', onClick: () => void admissionsApi.bulkGenerateDocuments({ documentType: 'REGISTRATION_CONFIRMATION', academicPeriodId: rp.academicPeriodId }).then((r) => { toast.success(`Bulk registrations: ${r.generatedCount} confirmed, ${r.skippedCount} skipped.`); refresh() }).catch((err) => toast.error(err instanceof Error ? err.message : 'Bulk registration failed.')) },
                { label: 'Download skip report (CSV)', icon: Download, tone: 'info', onClick: () => void admissionsApi.downloadBulkDocumentsCsv({ documentType: 'REGISTRATION_CONFIRMATION', academicPeriodId: rp.academicPeriodId }).then((blob) => { const url = URL.createObjectURL(blob); const anchor = document.createElement('a'); anchor.href = url; anchor.download = `bulk-document-skips-${rp.academicPeriodId}.csv`; anchor.click(); URL.revokeObjectURL(url); toast.success('Skip report downloaded.') }).catch((err) => toast.error(err instanceof Error ? err.message : 'Skip report download failed.')) },
              ]} /></td>
            </tr>) : <TableEmptyRow colSpan={4} message="No registration windows configured yet." />}</tbody>
          </table></div>
        </Card>
      </div>

      {regRequirements.length > 0 && <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Configured period registration rules ({regRequirements.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Period" sortKey="period" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Enrolment check</th><th>Finance check</th><th>Late reg</th><SortableTableHeader label="Deadline" sortKey="deadline" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /></tr></thead>
          <tbody>{sortLifecycleRows(regRequirements, sortKey, sortDirection, (row) => ({
            period: row.periodLabel, deadline: row.registrationDeadline,
          })).map((r) => <tr key={r.id}>
            <td><strong>{r.periodLabel}</strong></td><td>{r.requireEnrolmentVerified ? 'Required' : 'Optional'}</td>
            <td>{r.requireFinancialClearance ? 'Required' : 'Optional'}</td><td>{r.lateRegistrationAllowed ? 'Allowed' : 'No'}</td>
            <td>{r.registrationDeadline ?? '—'}</td>
          </tr>)}</tbody>
        </table></div>
      </Card>}

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Semester registrations ({semRegs.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Confirmation #" sortKey="reference" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Period" sortKey="period" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Programme" sortKey="programme" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Year" sortKey="year" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Financial status</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>{semRegs.length ? sortLifecycleRows(semRegs, sortKey, sortDirection, (row) => ({
            reference: row.confirmationReference, student: row.studentLabel, period: row.periodLabel,
            programme: row.programmeLabel, year: row.yearOfStudy, status: row.status,
          })).map((r) => <tr key={r.id}>
            <td className="reference-code">{r.confirmationReference}</td><td><strong>{r.studentLabel}</strong></td>
            <td>{r.periodLabel}</td><td>{r.programmeLabel}</td><td>Year {r.yearOfStudy}</td>
            <td><Badge tone="success">{r.financialStatus}</Badge></td><td><Badge tone="info">{r.status}</Badge></td>
            <td><Button type="button" size="sm" variant="outline" onClick={() => setDetailRecord({ title: 'Semester registration', subtitle: r.confirmationReference, rows: [['Confirmation #', r.confirmationReference], ['Student', r.studentLabel], ['Period', r.periodLabel], ['Programme', r.programmeLabel], ['Year of study', `Year ${r.yearOfStudy}`], ['Financial status', r.financialStatus], ['Status', r.status]] })}><Eye size={13} /> View</Button></td>
          </tr>) : <TableEmptyRow colSpan={8} message="No semester registrations confirmed yet." />}</tbody>
        </table></div>
      </Card>
      <ModuleAnalyticsPanel reportType="REGISTRATION" requiredPermission="registration.view" />
    </>}

    {!loading && !error && tab === 'permits' && <>
      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Create examination session & bulk permits</h4><p>{sessions.length} sessions</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.createExamSession({
              academicPeriodId: String(form.get('academicPeriodId')),
              code: String(form.get('code')).trim(),
              title: String(form.get('title')).trim(),
              startsOn: String(form.get('startsOn')),
              endsOn: String(form.get('endsOn')),
            }).then(() => { toast.success('Examination session created.'); e.currentTarget.reset(); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not create session.'))
          }}>
            <label>Academic period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <label>Session code<input name="code" placeholder="e.g. SEM1-2026" required /></label>
            <label className="modal-form-wide">Title<input name="title" placeholder="End of Semester I Examinations" required /></label>
            <label>Starts on<input name="startsOn" type="date" required /></label>
            <label>Ends on<input name="endsOn" type="date" required /></label>
            <div className="modal-form-wide"><Button type="submit">Create session</Button></div>
          </form>
          <div className="modal-form-grid governance-inline-panel">
            <label>Bulk generate for session<select value={bulkSessionId} onChange={(e) => setBulkSessionId(e.target.value)}>
              <option value="">Select session</option>
              {sessions.map((s) => <option key={s.id} value={s.id}>{s.code} · {s.title}</option>)}
            </select></label>
            <div className="toolbar-actions"><Button type="button" variant="outline" disabled={!bulkSessionId} onClick={() => void admissionsApi.bulkGenerateExamPermits(bulkSessionId).then((r) => { toast.success(`Evaluated ${r.evaluatedCount}: ${r.generatedCount} issued, ${r.ineligibleCount} ineligible.`); refresh() })}>Bulk generate permits</Button></div>
          </div>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Generate permit or verify any document</h4><p>Verifies Proof of Enrolment (POE-), Registration (REG-), or Exam Permits (PRM-/VRF-).</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.generateExamPermit({
              sessionId: String(form.get('sessionId')),
              studentId: String(form.get('studentId')),
            }).then((p) => { toast.success(`${p.permitNumber}: ${p.eligibilityStatus}`); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Permit check failed.'))
          }}>
            <label>Examination session<select name="sessionId" required><option value="">Select session</option>{sessions.map((s) => <option key={s.id} value={s.id}>{s.code} · {s.title}</option>)}</select></label>
            <StudentSearchSelect label="Student" name="studentId" required />
            <div className="modal-form-wide"><Button type="submit">Evaluate & generate permit</Button></div>
          </form>
          <div className="modal-form-grid governance-inline-panel">
            <label>Verify document / QR code<input value={verifyInput} onChange={(e) => setVerifyInput(e.target.value)} placeholder="POE-..., REG-..., PRM-..., or VRF-..." /></label>
            <div className="toolbar-actions">
              <Button type="button" size="sm" variant="outline" onClick={() => {
                if (!verifyInput.trim()) return
                void admissionsApi.verifyLifecycleDocument(verifyInput.trim()).then(setVerification)
              }}>Verify document</Button>
              <Button type="button" size="sm" onClick={() => {
                if (!verifyInput.trim()) return
                void admissionsApi.checkInExamPermit({ code: verifyInput.trim() })
                  .then((res) => { if (res.allowed) toast.success(`${res.permitNumber}: ${res.message}`); else toast.error(res.message) })
                  .catch((err) => toast.error(err instanceof Error ? err.message : 'Exam check-in failed.'))
              }}>Venue check-in</Button>
            </div>
          </div>
          {verification && <div className="settings-footnote"><Badge tone={verification.valid ? 'success' : 'danger'}>{verification.documentType} · {verification.status}</Badge><span>{verification.message} {verification.holderNumber ? `· Student ${verification.holderNumber}` : ''}</span></div>}
        </Card>
      </div>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Examination permits ({permits.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Permit #" sortKey="permit" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Verification</th><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Session" sortKey="session" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Academic" sortKey="academic" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Financial" sortKey="financial" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>{permits.length ? sortLifecycleRows(permits, sortKey, sortDirection, (row) => ({
            permit: row.permitNumber, student: row.studentLabel, session: row.sessionTitle,
            academic: row.academicStatus, financial: row.financialStatus, status: row.eligibilityStatus,
          })).map((p) => <tr key={p.id}>
            <td className="reference-code">{p.permitNumber}</td><td><code>{p.verificationCode}</code></td>
            <td><strong>{p.studentLabel}</strong></td><td>{p.sessionTitle}</td>
            <td>{p.academicStatus}</td><td>{p.financialStatus}</td>
            <td><Badge tone={p.eligibilityStatus === 'PERMIT_GENERATED' ? 'success' : p.eligibilityStatus === 'PERMIT_REVOKED' ? 'danger' : 'warning'}>{p.eligibilityStatus}</Badge>{p.reason && <small>{p.reason}</small>}</td>
            <td><TableRowActions actions={[
              { label: 'View examination permit', icon: Eye, onClick: () => setDetailRecord({ title: 'Examination permit', subtitle: p.permitNumber, rows: [['Permit #', p.permitNumber], ['Verification code', p.verificationCode], ['Student', p.studentLabel], ['Session', p.sessionTitle], ['Academic status', p.academicStatus], ['Financial status', p.financialStatus], ['Status', p.eligibilityStatus], ['Reason', p.reason ?? '—']] }) },
              ...(p.eligibilityStatus === 'PERMIT_GENERATED' ? [{ label: 'Revoke examination permit', icon: Ban, tone: 'danger' as const, confirmMessage: `Revoke permit ${p.permitNumber}?`, onClick: () => void admissionsApi.revokeExamPermit(p.id, 'Revoked by Examination Office').then(() => { toast.success('Permit revoked.'); refresh() }) }] : []),
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={8} message="No examination permits generated yet." />}</tbody>
        </table></div>
      </Card>
    </>}
    {detailRecord && (
      <ModalShell
        title={detailRecord.title}
        description={detailRecord.subtitle}
        onClose={() => setDetailRecord(null)}
        footer={<Button type="button" variant="outline" onClick={() => setDetailRecord(null)}>Close</Button>}
      >
        <div className="detail-grid">
          {detailRecord.rows.map(([label, value]) => (
            <div key={label} className="detail-item">
              <span>{label}</span>
              <strong>{value}</strong>
            </div>
          ))}
        </div>
      </ModalShell>
    )}
  </>
}
