import { useEffect, useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { CheckCircle2, ClipboardCheck, FileCheck2, Lock, RefreshCw, ShieldCheck, Unlock } from 'lucide-react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiAcademicPeriod,
  type ApiClearancePolicy,
  type ApiExamPermit,
  type ApiExamSession,
  type ApiFinancialClearance,
  type ApiFinancialHold,
  type ApiPermitVerification,
  type ApiSemesterRegistration,
  type ApiStudentPaymentPlan,
} from '../admissions-api'
import { useAppContext } from '../app-context'
import { StudentSearchSelect } from './EntitySearchSelect'
import { Badge, Button, Card, ErrorState, TableEmptyRow, TableSkeleton } from './ui'

type LifecycleTab = 'policies' | 'registration' | 'permits'

function tabFromPath(pathname: string): LifecycleTab {
  if (pathname.startsWith('/lifecycle-clearance/registration')) return 'registration'
  if (pathname.startsWith('/lifecycle-clearance/permits')) return 'permits'
  return 'policies'
}

export function LifecycleClearancePage() {
  const { can } = useAppContext()
  const { pathname } = useLocation()
  const tab = tabFromPath(pathname)

  const [periods, setPeriods] = useState<ApiAcademicPeriod[]>([])
  const [policies, setPolicies] = useState<ApiClearancePolicy[]>([])
  const [holds, setHolds] = useState<ApiFinancialHold[]>([])
  const [plans, setPlans] = useState<ApiStudentPaymentPlan[]>([])
  const [clearances, setClearances] = useState<ApiFinancialClearance[]>([])
  const [semRegs, setSemRegs] = useState<ApiSemesterRegistration[]>([])
  const [sessions, setSessions] = useState<ApiExamSession[]>([])
  const [permits, setPermits] = useState<ApiExamPermit[]>([])
  const [verification, setVerification] = useState<ApiPermitVerification | null>(null)
  const [verifyInput, setVerifyInput] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  const refresh = () => setReloadKey((k) => k + 1)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    Promise.all([
      admissionsApi.academicPeriods().catch(() => [] as ApiAcademicPeriod[]),
      admissionsApi.clearancePolicies().catch(() => [] as ApiClearancePolicy[]),
      admissionsApi.financialHolds().catch(() => [] as ApiFinancialHold[]),
      admissionsApi.studentPaymentPlans().catch(() => [] as ApiStudentPaymentPlan[]),
      admissionsApi.financialClearances().catch(() => [] as ApiFinancialClearance[]),
      admissionsApi.semesterRegistrations().catch(() => [] as ApiSemesterRegistration[]),
      admissionsApi.examSessions().catch(() => [] as ApiExamSession[]),
      admissionsApi.examPermits().catch(() => [] as ApiExamPermit[]),
    ])
      .then(([p, pol, h, pl, cl, sr, ses, perm]) => {
        if (!active) return
        setPeriods(p)
        setPolicies(pol)
        setHolds(h)
        setPlans(pl)
        setClearances(cl)
        setSemRegs(sr)
        setSessions(ses)
        setPermits(perm)
      })
      .catch((err: unknown) => {
        if (active) setError(err instanceof Error ? err.message : 'Lifecycle clearance data could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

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
        active: true,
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
      await admissionsApi.createStudentPaymentPlan({
        studentId: String(form.get('studentId')),
        academicPeriodId: String(form.get('academicPeriodId')),
        agreedAmount: Number(form.get('agreedAmount')),
        currency: String(form.get('currency')).trim() || 'UGX',
        instalmentsCount: Number(form.get('instalmentsCount')),
        nextDueOn: String(form.get('nextDueOn')),
        notes: String(form.get('notes')).trim() || undefined,
      })
      toast.success('Payment plan approved.')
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
    <div className="admissions-page-heading">
      <div>
        <div className="eyebrow">Student lifecycle integration</div>
        <h2>Financial clearance, registration & exam permits</h2>
        <p>Configurable institutional fee thresholds, financial holds, payment plans, semester registration confirmations, and examination permits.</p>
      </div>
      <Button type="button" variant="outline" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
    </div>

    <nav className="staff-workspace-nav" aria-label="Lifecycle clearance sections">
      <Link className={tab === 'policies' ? 'active' : ''} to="/lifecycle-clearance"><ShieldCheck size={15} />Clearance policies, holds & plans</Link>
      <Link className={tab === 'registration' ? 'active' : ''} to="/lifecycle-clearance/registration"><ClipboardCheck size={15} />Semester registration confirmation</Link>
      <Link className={tab === 'permits' ? 'active' : ''} to="/lifecycle-clearance/permits"><FileCheck2 size={15} />Examination sessions & permits</Link>
    </nav>

    {error && <ErrorState title="Lifecycle clearance unavailable" description={error} onRetry={refresh} />}
    {loading && <TableSkeleton rows={5} columns={6} label="Loading clearance and permits" />}

    {!loading && !error && tab === 'policies' && <>
      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h3>Configure clearance policy</h3><p>Set per-activity payment thresholds without hardcoding rules.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void savePolicy(e)}>
            <label>Activity<select name="activityType"><option value="ENROLMENT">Initial enrolment</option><option value="REGISTRATION">Semester registration</option><option value="EXAM_PERMIT">Examination permit</option><option value="GRADUATION">Graduation clearance</option></select></label>
            <label>Min payment %<input name="minPaymentPercent" type="number" min="0" max="100" step="0.01" defaultValue="50" required /></label>
            <label className="settings-inline-toggle"><input name="allowApprovedPaymentPlan" type="checkbox" defaultChecked /> Allow approved payment plan</label>
            <label className="settings-inline-toggle"><input name="requireNoFinancialHold" type="checkbox" defaultChecked /> Require no active financial hold</label>
            <div className="modal-form-wide"><Button type="submit">Save policy</Button></div>
          </form>
          {policies.length > 0 && <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Activity</th><th>Min %</th><th>Payment plan</th><th>Hold check</th></tr></thead><tbody>
            {policies.map((p) => <tr key={p.id}><td><strong>{p.activityType}</strong></td><td>{p.minPaymentPercent}%</td><td>{p.allowApprovedPaymentPlan ? 'Allowed' : 'No'}</td><td>{p.requireNoFinancialHold ? 'Enforced' : 'Bypassed'}</td></tr>)}
          </tbody></table></div>}
        </Card>

        <Card className="live-table-card">
          <div className="table-card-head"><div><h3>Evaluate student clearance</h3><p>Live check against invoices, receipts, holds, and payment plans.</p></div></div>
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
          <div className="table-card-head"><div><h3>Place financial hold</h3><p>{holds.filter((h) => h.active).length} active holds</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void placeHold(e)}>
            <StudentSearchSelect label="Student" name="studentId" required />
            <label className="modal-form-wide">Reason<input name="reason" maxLength={500} required /></label>
            <div className="modal-form-wide"><Button type="submit"><Lock size={14} /> Place hold</Button></div>
          </form>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h3>Approve student payment plan</h3><p>{plans.length} plans</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void createPlan(e)}>
            <StudentSearchSelect label="Student" name="studentId" required />
            <label>Academic period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <label>Agreed amount<input name="agreedAmount" type="number" min="1" step="0.01" required /></label>
            <label>Currency<input name="currency" defaultValue="UGX" maxLength={3} required /></label>
            <label>Instalments<input name="instalmentsCount" type="number" min="1" defaultValue="2" required /></label>
            <label>Next due date<input name="nextDueOn" type="date" required /></label>
            <div className="modal-form-wide"><Button type="submit">Approve payment plan</Button></div>
          </form>
        </Card>
      </div>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h3>Evaluated clearances ({clearances.length}) · Active holds ({holds.filter((h) => h.active).length})</h3></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Student</th><th>Activity</th><th>Assessed</th><th>Paid</th><th>Outstanding</th><th>Status</th><th>Notes</th></tr></thead>
          <tbody>{clearances.length ? clearances.map((c) => <tr key={c.id}>
            <td><strong>{c.studentLabel}</strong></td><td>{c.activityType}</td>
            <td>{c.totalAssessed.toLocaleString()}</td><td>{c.totalPaid.toLocaleString()}</td><td>{c.outstandingBalance.toLocaleString()}</td>
            <td><Badge tone={c.eligible ? 'success' : 'danger'}>{c.status}</Badge></td><td>{c.notes ?? '—'}</td>
          </tr>) : <TableEmptyRow colSpan={7} message="No clearance evaluations recorded yet." />}</tbody>
        </table></div>
        {holds.filter((h) => h.active).length > 0 && <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Student on hold</th><th>Reason</th><th>Placed</th><th>Action</th></tr></thead>
          <tbody>{holds.filter((h) => h.active).map((h) => <tr key={h.id}>
            <td><strong>{h.studentLabel}</strong></td><td>{h.reason}</td><td>{new Date(h.placedAt).toLocaleString()}</td>
            <td><Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.releaseFinancialHold(h.id, 'Cleared by finance').then(() => { toast.success('Hold released.'); refresh() })}><Unlock size={13} /> Release hold</Button></td>
          </tr>)}</tbody>
        </table></div>}
      </Card>
    </>}

    {!loading && !error && tab === 'registration' && <>
      <Card className="live-table-card">
        <div className="table-card-head"><div><h3>Confirm semester registration</h3><p>Validates active student status and financial eligibility policy before issuing a confirmation reference.</p></div></div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.registerSemester({
            studentId: String(form.get('studentId')),
            academicPeriodId: String(form.get('academicPeriodId')),
            yearOfStudy: Number(form.get('yearOfStudy')),
          }).then((res) => { toast.success(`Registered: ${res.confirmationReference}`); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Semester registration failed.'))
        }}>
          <StudentSearchSelect label="Student" name="studentId" required />
          <label>Academic period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
          <label>Year of study<input name="yearOfStudy" type="number" min="1" max="7" defaultValue="1" required /></label>
          <div className="modal-form-wide"><Button type="submit">Confirm semester registration</Button></div>
        </form>
      </Card>
      <Card className="live-table-card">
        <div className="table-card-head"><div><h3>Semester registrations ({semRegs.length})</h3></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Confirmation #</th><th>Student</th><th>Period</th><th>Programme</th><th>Year</th><th>Financial status</th><th>Status</th></tr></thead>
          <tbody>{semRegs.length ? semRegs.map((r) => <tr key={r.id}>
            <td className="reference-code">{r.confirmationReference}</td><td><strong>{r.studentLabel}</strong></td>
            <td>{r.periodLabel}</td><td>{r.programmeLabel}</td><td>Year {r.yearOfStudy}</td>
            <td><Badge tone="success">{r.financialStatus}</Badge></td><td><Badge tone="info">{r.status}</Badge></td>
          </tr>) : <TableEmptyRow colSpan={7} message="No semester registrations confirmed yet." />}</tbody>
        </table></div>
      </Card>
    </>}

    {!loading && !error && tab === 'permits' && <>
      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h3>Create examination session</h3><p>{sessions.length} sessions</p></div></div>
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
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h3>Generate or verify examination permit</h3><p>Checks active registration and financial eligibility policy.</p></div></div>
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
            <label>Verify permit / QR code<input value={verifyInput} onChange={(e) => setVerifyInput(e.target.value)} placeholder="PRM-... or VRF-..." /></label>
            <div className="toolbar-actions"><Button type="button" size="sm" variant="outline" onClick={() => {
              if (!verifyInput.trim()) return
              void admissionsApi.verifyExamPermit(verifyInput.trim()).then(setVerification)
            }}>Verify permit</Button></div>
          </div>
          {verification && <div className="settings-footnote"><Badge tone={verification.valid ? 'success' : 'danger'}>{verification.eligibilityStatus}</Badge><span>{verification.message} {verification.studentNumber ? `· Student ${verification.studentNumber}` : ''} {verification.sessionTitle ? `· ${verification.sessionTitle}` : ''}</span></div>}
        </Card>
      </div>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h3>Examination permits ({permits.length})</h3></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Permit #</th><th>Verification</th><th>Student</th><th>Session</th><th>Academic</th><th>Financial</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>{permits.length ? permits.map((p) => <tr key={p.id}>
            <td className="reference-code">{p.permitNumber}</td><td><code>{p.verificationCode}</code></td>
            <td><strong>{p.studentLabel}</strong></td><td>{p.sessionTitle}</td>
            <td>{p.academicStatus}</td><td>{p.financialStatus}</td>
            <td><Badge tone={p.eligibilityStatus === 'PERMIT_GENERATED' ? 'success' : p.eligibilityStatus === 'PERMIT_REVOKED' ? 'danger' : 'warning'}>{p.eligibilityStatus}</Badge>{p.reason && <small>{p.reason}</small>}</td>
            <td>{p.eligibilityStatus === 'PERMIT_GENERATED' && <Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.revokeExamPermit(p.id, 'Revoked by Examination Office').then(() => { toast.success('Permit revoked.'); refresh() })}>Revoke</Button>}</td>
          </tr>) : <TableEmptyRow colSpan={8} message="No examination permits generated yet." />}</tbody>
        </table></div>
      </Card>
    </>}
  </>
}
