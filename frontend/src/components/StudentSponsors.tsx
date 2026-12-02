import { useEffect, useState, type FormEvent } from 'react'
import { Award, CreditCard, GraduationCap, ReceiptText, ShieldCheck, UsersRound } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import {
  admissionsApi,
  type ApiSponsorAcademicSummary,
  type ApiSponsorConsentStatus,
  type ApiSponsorContributionLedger,
  type ApiSponsorFinanceSummary,
  type ApiSponsorRelationship,
  type ApiSponsorRelationshipType,
  type ApiSponsoredStudent,
} from '../admissions-api'
import { Badge, Button, Card, EmptyState, KpiCard, Skeleton } from './ui'

type SponsorDecision = 'DECLINE' | 'REVOKE'

const relationshipLabels: Record<ApiSponsorRelationshipType, string> = {
  PARENT: 'Parent',
  GUARDIAN: 'Guardian',
  SPONSOR: 'Sponsor',
  OTHER: 'Other',
}

const statusDetails: Record<ApiSponsorConsentStatus, {
  label: string
  tone: 'success' | 'warning' | 'neutral'
}> = {
  PENDING: { label: 'Pending consent', tone: 'warning' },
  CONSENTED: { label: 'Consented', tone: 'success' },
  DECLINED: { label: 'Declined', tone: 'neutral' },
  REVOKED: { label: 'Revoked', tone: 'neutral' },
}

const registrationStatusDetails: Record<ApiSponsorAcademicSummary['registrationHistory'][number]['status'], {
  label: string
  tone: 'success' | 'warning' | 'neutral'
}> = {
  REGISTERED: { label: 'Registered', tone: 'success' },
  PENDING_ADD: { label: 'Pending add', tone: 'warning' },
  PENDING_DROP: { label: 'Pending drop', tone: 'warning' },
  DROPPED: { label: 'Dropped', tone: 'neutral' },
}

function isSponsorRelationshipType(value: string): value is ApiSponsorRelationshipType {
  return Object.prototype.hasOwnProperty.call(relationshipLabels, value)
}

function formatDate(value: string | null) {
  if (!value) return '—'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? '—' : new Intl.DateTimeFormat(undefined, { dateStyle: 'medium' }).format(date)
}

export function StudentSponsorRelationshipsPage() {
  const [relationships, setRelationships] = useState<ApiSponsorRelationship[]>([])
  const [sponsorEmail, setSponsorEmail] = useState('')
  const [relationshipType, setRelationshipType] = useState<ApiSponsorRelationshipType>('PARENT')
  const [requestReason, setRequestReason] = useState('')
  const [decisionTarget, setDecisionTarget] = useState<{ id: string; decision: SponsorDecision } | null>(null)
  const [decisionReason, setDecisionReason] = useState('')
  const [loading, setLoading] = useState(true)
  const [requesting, setRequesting] = useState(false)
  const [busyId, setBusyId] = useState('')
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')
  const [success, setSuccess] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.mySponsorRelationships()
      .then((items) => { if (active) setRelationships(items) })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Sponsor relationships could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const requestSponsor = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (requesting) return
    setRequesting(true)
    setActionError('')
    setSuccess('')
    try {
      await admissionsApi.requestMySponsorRelationship({
        sponsorEmail: sponsorEmail.trim(),
        relationshipType,
        reason: requestReason.trim(),
      })
      setSponsorEmail('')
      setRequestReason('')
      setSuccess('Sponsor relationship request created. Review and record your consent below.')
      setReloadKey((key) => key + 1)
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'The sponsor request could not be created.')
    } finally {
      setRequesting(false)
    }
  }

  const consent = async (relationshipId: string) => {
    if (busyId) return
    setBusyId(relationshipId)
    setActionError('')
    setSuccess('')
    try {
      await admissionsApi.decideMySponsorRelationship(relationshipId, 'CONSENT')
      setSuccess('Consent recorded. The sponsor can now see this linked student.')
      setReloadKey((key) => key + 1)
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'Consent could not be recorded.')
    } finally {
      setBusyId('')
    }
  }

  const submitDecision = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!decisionTarget || busyId) return
    setBusyId(decisionTarget.id)
    setActionError('')
    setSuccess('')
    try {
      await admissionsApi.decideMySponsorRelationship(
        decisionTarget.id,
        decisionTarget.decision,
        decisionReason.trim(),
      )
      setSuccess(decisionTarget.decision === 'DECLINE'
        ? 'The sponsor request was declined.'
        : 'Sponsor access was revoked.')
      setDecisionTarget(null)
      setDecisionReason('')
      setReloadKey((key) => key + 1)
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'The consent decision could not be recorded.')
    } finally {
      setBusyId('')
    }
  }

  const openDecision = (id: string, decision: SponsorDecision) => {
    setDecisionTarget({ id, decision })
    setDecisionReason('')
    setActionError('')
    setSuccess('')
  }

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading sponsor relationships">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><UsersRound size={24} /></div>
      <h2>Sponsor relationships unavailable</h2>
      <p>{error}</p>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
    </Card>
  }

  return <>
    <Card className="settings-card">
      <div className="settings-card-heading">
        <div><div className="eyebrow">My account</div><h2>Sponsor relationships</h2>
          <p>Request a link to an active, verified account. You control whether the sponsor can view your linked-student identity.</p>
        </div>
        <span className="settings-preview-mark"><ShieldCheck size={18} /></span>
      </div>
      <form className="live-form-grid" onSubmit={(event) => void requestSponsor(event)}>
        <label className="live-field"><span>Sponsor account email</span>
          <input type="email" name="sponsorEmail" autoComplete="email" maxLength={180} required
            value={sponsorEmail} onChange={(event) => setSponsorEmail(event.target.value)} />
        </label>
        <label className="live-field"><span>Relationship</span>
          <select value={relationshipType} onChange={(event) => {
            if (isSponsorRelationshipType(event.target.value)) setRelationshipType(event.target.value)
          }}>
            {Object.entries(relationshipLabels).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
        </label>
        <label className="live-field live-field-full"><span>Reason for the request</span>
          <textarea maxLength={1000} required value={requestReason}
            onChange={(event) => setRequestReason(event.target.value)} />
        </label>
        <div className="settings-actions">
          <Button type="submit" loading={requesting} loadingLabel="Sending request">Request sponsor link</Button>
        </div>
      </form>
      {actionError && <div className="settings-form-message settings-form-error" role="alert">{actionError}</div>}
      {success && <div className="settings-form-message settings-form-success" role="status">{success}</div>}
    </Card>

    <Card className="module-table-card">
      <div className="card-header"><div><h2>Relationship history</h2><p>Consent, decline, and revocation are recorded against your account.</p></div></div>
      {relationships.length ? <div className="table-responsive">
        <table className="data-table">
          <thead><tr><th>Sponsor</th><th>Relationship</th><th>Requested</th><th>Consented</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>{relationships.map((relationship) => {
            const status = statusDetails[relationship.status]
            const editing = decisionTarget?.id === relationship.id
            return <tr key={relationship.id}>
              <td><strong>{relationship.sponsorName || relationship.sponsorEmail}</strong><small>{relationship.sponsorEmail}</small></td>
              <td>{relationshipLabels[relationship.relationshipType]}</td>
              <td>{formatDate(relationship.requestedAt)}</td>
              <td>{formatDate(relationship.consentedAt)}</td>
              <td><Badge tone={status.tone}>{status.label}</Badge></td>
              <td>
                {relationship.status === 'PENDING' && <div className="settings-actions">
                  <Button type="button" size="sm" loading={busyId === relationship.id} onClick={() => void consent(relationship.id)}>Consent</Button>
                  <Button type="button" size="sm" variant="outline" onClick={() => openDecision(relationship.id, 'DECLINE')}>Decline</Button>
                </div>}
                {relationship.status === 'CONSENTED' && <Button type="button" size="sm" variant="danger"
                  onClick={() => openDecision(relationship.id, 'REVOKE')}>Revoke access</Button>}
                {editing && <form className="decision-reason-form" onSubmit={(event) => void submitDecision(event)}>
                  <label className="live-field"><span>{decisionTarget.decision === 'DECLINE' ? 'Reason for declining' : 'Reason for revoking access'}</span>
                    <textarea maxLength={1000} required value={decisionReason}
                      onChange={(event) => setDecisionReason(event.target.value)} />
                  </label>
                  <div className="settings-actions">
                    <Button type="submit" size="sm" variant="danger" loading={busyId === relationship.id}>
                      Confirm {decisionTarget.decision === 'DECLINE' ? 'decline' : 'revocation'}
                    </Button>
                    <Button type="button" size="sm" variant="ghost" onClick={() => setDecisionTarget(null)}>Cancel</Button>
                  </div>
                </form>}
              </td>
            </tr>
          })}</tbody>
        </table>
      </div> : <div className="dashboard-empty-state">No sponsor relationships yet. Create a request above to get started.</div>}
    </Card>
  </>
}

export function SponsorStudentsPage() {
  const [students, setStudents] = useState<ApiSponsoredStudent[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.mySponsoredStudents()
      .then((items) => { if (active) setStudents(items) })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Linked students could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading linked students">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><UsersRound size={24} /></div>
      <h2>Linked students unavailable</h2>
      <p>{error}</p>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
    </Card>
  }

  return <Card className="module-table-card">
    <div className="card-header"><div><h2>Students who consented to share</h2>
      <p>This view contains only active relationships where the student has recorded consent. Students manage requests and can revoke access at any time.</p>
    </div></div>
    {students.length ? <div className="table-responsive">
      <table className="data-table">
        <thead><tr><th>Student</th><th>Student number</th><th>Relationship</th><th>Consent recorded</th><th>Status</th><th>Academic record</th><th>Finance</th><th>My contributions</th></tr></thead>
        <tbody>{students.map((student) => <tr key={student.relationshipId}>
          <td><strong>{student.firstName} {student.lastName}</strong></td>
          <td>{student.studentNumber}</td>
          <td>{relationshipLabels[student.relationshipType]}</td>
          <td>{formatDate(student.consentedAt)}</td>
          <td><Badge tone="success">Consented</Badge></td>
          <td><Link className="ui-button ui-button-outline ui-button-sm"
            to={`/sponsor/students/${encodeURIComponent(student.studentId)}/academic-summary`}>
            <GraduationCap size={14} /> View summary
          </Link></td>
          <td><Link className="ui-button ui-button-outline ui-button-sm"
            to={`/sponsor/students/${encodeURIComponent(student.studentId)}/finance-summary`}>
            <CreditCard size={14} /> View finance
          </Link></td>
          <td><Link className="ui-button ui-button-outline ui-button-sm"
            to={`/sponsor/students/${encodeURIComponent(student.studentId)}/sponsorship-ledger`}>
            <ReceiptText size={14} /> View contributions
          </Link></td>
        </tr>)}</tbody>
      </table>
    </div> : <div className="dashboard-empty-state">No students have an active consented relationship with this account. A student must initiate the request and record consent before their information appears here.</div>}
  </Card>
}

function semesterLabel(semester: ApiSponsorAcademicSummary['transcript']['publishedResults'][number]['semester']) {
  return semester.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase())
}

export function SponsorStudentAcademicSummaryPage() {
  const { studentId = '' } = useParams()
  const [summary, setSummary] = useState<ApiSponsorAcademicSummary | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.sponsoredStudentAcademicSummary(studentId)
      .then((response) => { if (active) setSummary(response) })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'The student academic summary could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [studentId, reloadKey])

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading student academic summary">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error || !summary) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><GraduationCap size={24} /></div>
      <h2>Academic summary unavailable</h2>
      <p>{error || 'The student academic summary could not be loaded.'}</p>
      <div className="settings-actions">
        <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
        <Link className="ui-button ui-button-ghost" to="/sponsor/students">Back to linked students</Link>
      </div>
    </Card>
  }

  const hasResults = summary.transcript.publishedResults.length > 0
  const results = [...summary.transcript.publishedResults].sort((left, right) =>
    right.academicYear.localeCompare(left.academicYear)
    || right.semester.localeCompare(left.semester)
    || left.courseCode.localeCompare(right.courseCode),
  )
  const registrations = [...summary.registrationHistory].sort((left, right) =>
    right.academicYear.localeCompare(left.academicYear)
    || right.semester.localeCompare(left.semester)
    || left.courseCode.localeCompare(right.courseCode),
  )

  return <>
    <div className="settings-actions sponsor-summary-back">
      <Link className="ui-button ui-button-ghost" to="/sponsor/students">Back to linked students</Link>
    </div>
    <Card className="settings-card">
      <div className="settings-card-heading">
        <div><div className="eyebrow">Consented academic record</div>
          <h2>{summary.firstName} {summary.lastName}</h2>
          <p>{summary.studentNumber} · {relationshipLabels[summary.relationshipType]} · Consent recorded {formatDate(summary.consentedAt)}</p>
        </div>
        <span className="settings-preview-mark"><ShieldCheck size={18} /></span>
      </div>
    </Card>
    <section className="stats-grid">
      <KpiCard label="GPA" value={hasResults ? summary.transcript.gpa.toFixed(2) : '—'}
        detail={hasResults ? 'Grade point average' : 'No results published'}
        tone="blue" icon={Award} />
      <KpiCard label="CGPA" value={hasResults ? summary.transcript.cgpa.toFixed(2) : '—'}
        detail={hasResults ? 'Cumulative grade point average' : 'No results published'}
        tone="teal" icon={GraduationCap} />
      <KpiCard label="Published results" value={`${summary.transcript.publishedResults.length}`}
        detail="Official results only" tone="purple" icon={Award} />
      <KpiCard label="Progression" value={hasResults ? summary.transcript.progression.replace(/_/g, ' ') : '—'}
        detail={hasResults ? 'Based on published results' : 'Awaiting published results'}
        tone="amber" icon={GraduationCap} />
    </section>
    <Card className="module-table-card">
      <div className="card-header"><div><h2>Registration history</h2><p>Course registrations and their current recorded statuses.</p></div></div>
      {registrations.length ? <div className="table-responsive">
        <table className="data-table">
          <thead><tr><th>Academic period</th><th>Course</th><th>Credits</th><th>Status</th></tr></thead>
          <tbody>{registrations.map((registration) => {
            const status = registrationStatusDetails[registration.status]
            return <tr key={registration.id}>
              <td>{registration.academicYear} · {semesterLabel(registration.semester)}</td>
              <td><div className="table-person"><span className="table-avatar"><GraduationCap size={14} /></span>
                <div><strong>{registration.courseCode}</strong><small>{registration.courseTitle}</small></div>
              </div></td>
              <td>{registration.creditUnits}</td>
              <td><Badge tone={status.tone}>{status.label}</Badge></td>
            </tr>
          })}</tbody>
        </table>
      </div> : <div className="dashboard-empty-state">No course registration history is available.</div>}
    </Card>
    <Card className="module-table-card">
      <div className="card-header"><div><h2>Published transcript</h2><p>Only officially published results are included.</p></div></div>
      {results.length ? <div className="table-responsive">
        <table className="data-table">
          <thead><tr><th>Academic period</th><th>Course</th><th>Grade</th><th>Total score</th><th>Grade points</th><th>Outcome</th></tr></thead>
          <tbody>{results.map((result) => <tr key={result.id}>
            <td>{result.academicYear} · {semesterLabel(result.semester)}</td>
            <td><div className="table-person"><span className="table-avatar"><GraduationCap size={14} /></span>
              <div><strong>{result.courseCode}</strong><small>{result.courseTitle}</small></div>
            </div></td>
            <td><strong>{result.grade}</strong></td>
            <td>{result.totalScore.toFixed(2)}</td>
            <td>{result.gradePoints?.toFixed(2) ?? '—'}</td>
            <td><Badge tone={result.passStatus ? 'success' : 'danger'}>{result.passStatus ? 'Pass' : 'Fail'}</Badge></td>
          </tr>)}</tbody>
        </table>
      </div> : <div className="dashboard-empty-state">No published results are available.</div>}
    </Card>
  </>
}

export function SponsorStudentFinanceSummaryPage() {
  const { studentId = '' } = useParams()
  const [currency, setCurrency] = useState('UGX')
  const [currencyInput, setCurrencyInput] = useState('UGX')
  const [summary, setSummary] = useState<ApiSponsorFinanceSummary | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.sponsoredStudentFinanceSummary(studentId, currency)
      .then((response) => { if (active) setSummary(response) })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Student finance records could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [studentId, currency, reloadKey])

  const loadStatement = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setCurrency(currencyInput.trim().toUpperCase())
    setReloadKey((key) => key + 1)
  }

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading student finance summary">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error || !summary) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><CreditCard size={24} /></div>
      <h2>Student finance records unavailable</h2>
      <p>{error || 'The student finance records could not be loaded.'}</p>
      <div className="settings-actions">
        <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
        <Link className="ui-button ui-button-ghost" to="/sponsor/students">Back to linked students</Link>
      </div>
    </Card>
  }

  const entries = [...summary.statement.entries].sort((left, right) =>
    right.postedAt.localeCompare(left.postedAt),
  )
  const receipts = [...summary.receipts].sort((left, right) =>
    right.receivedAt.localeCompare(left.receivedAt),
  )

  return <>
    <div className="settings-actions sponsor-summary-back">
      <Link className="ui-button ui-button-ghost" to="/sponsor/students">Back to linked students</Link>
    </div>
    <Card className="settings-card">
      <div className="settings-card-heading">
        <div><div className="eyebrow">Consented finance records</div>
          <h2>{summary.firstName} {summary.lastName}</h2>
          <p>{summary.studentNumber} · {relationshipLabels[summary.relationshipType]} · Read-only access</p>
        </div>
        <span className="settings-preview-mark"><CreditCard size={18} /></span>
      </div>
      <form className="settings-actions" onSubmit={loadStatement}>
        <label className="live-field"><span>Statement currency</span>
          <input value={currencyInput} onChange={(event) => setCurrencyInput(event.target.value.toUpperCase())}
            maxLength={3} pattern="[A-Z]{3}" required aria-label="Statement currency" />
        </label>
        <Button type="submit" variant="outline">Refresh statement</Button>
      </form>
    </Card>
    <section className="stats-grid">
      <KpiCard label={`Account balance · ${summary.statement.currency}`}
        value={`${summary.statement.balance.toLocaleString()} ${summary.statement.currency}`}
        detail="Positive balances are amounts due; negative balances are credits."
        tone="blue" icon={CreditCard} />
      <KpiCard label="Payment receipts" value={`${receipts.length}`}
        detail="Recorded payments linked to this student account"
        tone="teal" icon={ReceiptText} />
    </section>
    <Card className="module-table-card">
      <div className="card-header"><div><h2>Account activity</h2><p>Posted entries in {summary.statement.currency}.</p></div></div>
      {entries.length ? <div className="table-responsive">
        <table className="data-table" aria-label="Consented student finance statement">
          <thead><tr><th>Posted</th><th>Type</th><th>Description</th><th>Amount</th></tr></thead>
          <tbody>{entries.map((entry) => <tr key={entry.id}>
            <td><time dateTime={entry.postedAt}>{new Date(entry.postedAt).toLocaleString()}</time></td>
            <td><Badge tone={entry.entryType === 'DEBIT' ? 'warning' : 'success'}>{entry.entryType}</Badge></td>
            <td>{entry.description}</td>
            <td>{entry.amount.toLocaleString()} {entry.currency}</td>
          </tr>)}</tbody>
        </table>
      </div> : <EmptyState title="No account activity yet"
        description={`There are no posted ledger entries in ${summary.statement.currency}.`} />}
    </Card>
    <Card className="module-table-card">
      <div className="card-header"><div><h2>Payment history</h2><p>Receipts recorded against this student account.</p></div></div>
      {receipts.length ? <div className="table-responsive">
        <table className="data-table" aria-label="Consented student payment history">
          <thead><tr><th>Reference</th><th>Received</th><th>Method</th><th>Amount</th><th>Unapplied</th><th>Status</th></tr></thead>
          <tbody>{receipts.map((receipt) => <tr key={receipt.id}>
            <td><strong>{receipt.paymentReference}</strong></td>
            <td><time dateTime={receipt.receivedAt}>{new Date(receipt.receivedAt).toLocaleString()}</time></td>
            <td>{receipt.paymentMethod}</td>
            <td>{receipt.amount.toLocaleString()} {receipt.currency}</td>
            <td>{receipt.unappliedAmount.toLocaleString()} {receipt.currency}</td>
            <td><Badge tone={receipt.reversed ? 'danger' : 'success'}>{receipt.reversed ? 'Reversed' : 'Recorded'}</Badge></td>
          </tr>)}</tbody>
        </table>
      </div> : <EmptyState title="No payment receipts yet"
        description="Recorded payments linked to this student account will appear here." />}
    </Card>
  </>
}

export function SponsorStudentContributionLedgerPage() {
  const { studentId = '' } = useParams()
  const [ledger, setLedger] = useState<ApiSponsorContributionLedger | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.sponsoredStudentContributionLedger(studentId)
      .then((response) => { if (active) setLedger(response) })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Sponsor contributions could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [studentId, reloadKey])

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading sponsor contribution ledger">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error || !ledger) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><ReceiptText size={24} /></div>
      <h2>Sponsorship ledger unavailable</h2>
      <p>{error || 'Sponsor contributions could not be loaded.'}</p>
      <div className="settings-actions">
        <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
        <Link className="ui-button ui-button-ghost" to="/sponsor/students">Back to linked students</Link>
      </div>
    </Card>
  }

  const contributions = [...ledger.contributions].sort((left, right) =>
    right.receivedAt.localeCompare(left.receivedAt),
  )

  return <>
    <div className="settings-actions sponsor-summary-back">
      <Link className="ui-button ui-button-ghost" to="/sponsor/students">Back to linked students</Link>
    </div>
    <Card className="settings-card">
      <div className="settings-card-heading">
        <div><div className="eyebrow">Sponsor-attributed receipts</div>
          <h2>{ledger.firstName} {ledger.lastName}</h2>
          <p>{ledger.studentNumber} · {relationshipLabels[ledger.relationshipType]} · Active consent recorded {formatDate(ledger.consentedAt)}</p>
        </div>
        <span className="settings-preview-mark"><ReceiptText size={18} /></span>
      </div>
    </Card>
    <Card className="module-table-card">
      <div className="card-header"><div><h2>My contributions</h2>
        <p>Only payments recorded by finance staff with your sponsor account as payer are shown. Other student payments are not included.</p>
      </div></div>
      {contributions.length ? <div className="table-responsive">
        <table className="data-table" aria-label="Sponsor-attributed payment receipts">
          <thead><tr><th>Reference</th><th>Received</th><th>Method</th><th>Amount</th><th>Unapplied</th><th>Status</th></tr></thead>
          <tbody>{contributions.map((receipt) => <tr key={receipt.id}>
            <td><strong>{receipt.paymentReference}</strong></td>
            <td><time dateTime={receipt.receivedAt}>{new Date(receipt.receivedAt).toLocaleString()}</time></td>
            <td>{receipt.paymentMethod}</td>
            <td>{receipt.amount.toLocaleString()} {receipt.currency}</td>
            <td>{receipt.unappliedAmount.toLocaleString()} {receipt.currency}</td>
            <td><Badge tone={receipt.reversed ? 'danger' : 'success'}>{receipt.reversed ? 'Reversed' : 'Recorded'}</Badge></td>
          </tr>)}</tbody>
        </table>
      </div> : <EmptyState title="No sponsor contributions recorded"
        description="Finance staff can attribute a payment to your sponsor account when recording or importing the receipt." />}
    </Card>
  </>
}
