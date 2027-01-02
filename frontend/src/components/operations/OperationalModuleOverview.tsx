import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { promptInput } from '../../lib/alerts'
import { maskDatabaseId } from '../../lib/formatters'
import { ModalShell } from '../shared/ModuleWorkspace'
import { Activity, AlertTriangle, BookOpen, CalendarDays, Check, ClipboardList, CreditCard, DoorOpen, FileWarning, GraduationCap, RotateCcw, Send, UsersRound, X } from 'lucide-react'
import { admissionsApi, type ApiAttendance, type ApiExaminationDashboardSummary, type ApiRegistrationDashboardSummary, type ApiTeachingSession } from '../../admissions-api'
import { Badge, Button, Card, ErrorState, KpiCard, OverviewSkeleton, TableRowActions } from '../shared/ui'
import { ModuleAnalyticsPanel } from '../shared/ModuleAnalyticsPanel'

type Props = { path: string }

export function OperationalModuleOverview({ path }: Props) {
  if (path === '/registration') return <RegistrationOverview />
  if (path === '/examinations') return <ExaminationOverview />
  if (path === '/timetabling') return <TimetablingOverview />
  if (path === '/attendance') return <AttendanceOverview />
  return null
}

function RegistrationOverview() {
  const [summary, setSummary] = useState<ApiRegistrationDashboardSummary | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.registrationDashboardSummary()
      .then((result) => { if (active) setSummary(result) })
      .catch((reason: unknown) => {
        if (active) setError(reason instanceof Error ? reason.message : 'Registration summary could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  if (loading) return <OverviewSkeleton label="Loading registration overview" />
  if (error) return <ErrorState title="Registration summary unavailable" description={error}
    onRetry={() => setReloadKey((key) => key + 1)} />
  if (!summary) return null

  return <section aria-label="Registration overview">
    <div className="stats-grid module-kpi-strip">
      <KpiCard label="Active academic periods" value={`${summary.activePeriods}`} detail="Open periods for registration" tone="blue" icon={CalendarDays} />
      <KpiCard label="Registered courses" value={`${summary.registeredCourses}`} detail="Current course registrations" tone="teal" icon={BookOpen} />
      <KpiCard label="Course adds awaiting review" value={`${summary.pendingAdds}`} detail="Pending registration requests" tone="amber" icon={ClipboardList} />
      <KpiCard label="Course drops awaiting review" value={`${summary.pendingDrops}`} detail="Pending registration requests" tone="purple" icon={AlertTriangle} />
    </div>
    <Card className="module-table-card">
      <div className="table-card-head"><div><h4>Registration attention</h4><p>Live requests requiring a registrar decision.</p></div></div>
      {summary.pendingAdds + summary.pendingDrops
        ? <p>{summary.pendingAdds} course add(s) and {summary.pendingDrops} course drop(s) are awaiting review.</p>
        : <p>No course add or drop requests are awaiting review.</p>}
    </Card>
    <ModuleAnalyticsPanel reportType="REGISTRATION" requiredPermission="registration.view" />
  </section>
}

function ExaminationOverview() {
  const [summary, setSummary] = useState<ApiExaminationDashboardSummary | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.examinationDashboardSummary()
      .then((result) => { if (active) setSummary(result) })
      .catch((reason: unknown) => {
        if (active) setError(reason instanceof Error ? reason.message : 'Examination summary could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  if (loading) return <OverviewSkeleton label="Loading examination overview" />
  if (error) return <ErrorState title="Examination summary unavailable" description={error}
    onRetry={() => setReloadKey((key) => key + 1)} />
  if (!summary) return null

  const components = totalStatuses(summary.components)
  const marksToReview = countStatus(summary.marks, 'SUBMITTED') + countStatus(summary.marks, 'REJECTED')
  const resultsToReview = ['SUBMITTED', 'MODERATED'].reduce((total, status) => total + countStatus(summary.results, status), 0)
  const corrections = countStatus(summary.corrections, 'PENDING')
  const publishedTotal = summary.publishedPassedResults + summary.publishedFailedResults
  const passRate = publishedTotal > 0
    ? `${Math.round(summary.publishedPassedResults / publishedTotal * 100)}%`
    : '—'
  return <section aria-label="Examination overview">
    <div className="stats-grid module-kpi-strip">
      <KpiCard label="Assessment components" value={`${components}`} detail={`${countStatus(summary.components, 'DRAFT')} drafts · ${countStatus(summary.components, 'PUBLISHED')} published`} tone="blue" icon={ClipboardList} />
      <KpiCard label="Marks needing attention" value={`${marksToReview}`} detail={`${countStatus(summary.marks, 'SUBMITTED')} submitted · ${countStatus(summary.marks, 'REJECTED')} returned`} tone="amber" icon={FileWarning} />
      <KpiCard label="Results in review" value={`${resultsToReview}`} detail={`${countStatus(summary.results, 'PUBLISHED')} published`} tone="teal" icon={GraduationCap} />
      <KpiCard label="Published pass rate" value={passRate} detail={`${summary.publishedPassedResults} passed · ${summary.publishedFailedResults} failed`} tone={publishedTotal > 0 && summary.publishedFailedResults > 0 ? 'amber' : 'teal'} icon={GraduationCap} />
      <KpiCard label="Progression eligible" value={`${summary.progressionEligibleStudents}`} detail={`${summary.progressionIneligibleStudents} not eligible · ${summary.progressionEligibleStudents + summary.progressionIneligibleStudents} students with published results · current all-results rule`} tone="blue" icon={GraduationCap} />
      <KpiCard label="Corrections awaiting decision" value={`${corrections}`} detail={`${totalStatuses(summary.corrections)} correction requests`} tone="purple" icon={AlertTriangle} />
    </div>
    <Card className="module-table-card">
      <div className="table-card-head"><div><h4>Examination workflow status</h4><p>Institution-wide records grouped by their current server-side workflow state.</p></div></div>
      <div className="internship-status-list">
        <StatusGroup label="Assessment components" statuses={summary.components} />
        <StatusGroup label="Marks" statuses={summary.marks} />
        <StatusGroup label="Course results" statuses={summary.results} />
        <StatusGroup label="Result corrections" statuses={summary.corrections} />
      </div>
    </Card>
    <ModuleAnalyticsPanel reportType="ACADEMIC_OUTCOMES" requiredPermission="examinations.view" />
    <Check5ExaminationOpsPanel />
  </section>
}

function Check5ExaminationOpsPanel() {
  const [venueModalOpen, setVenueModalOpen] = useState(false)
  const [savingVenue, setSavingVenue] = useState(false)
  const [papers, setPapers] = useState<Awaited<ReturnType<typeof admissionsApi.examPaperVersions>>>([])
  const [moderations, setModerations] = useState<Awaited<ReturnType<typeof admissionsApi.examModerations>>>([])
  const [invigilations, setInvigilations] = useState<Awaited<ReturnType<typeof admissionsApi.invigilationAssignments>>>([])
  const [venues, setVenues] = useState<Awaited<ReturnType<typeof admissionsApi.examVenues>>>([])
  const [periods, setPeriods] = useState<Awaited<ReturnType<typeof admissionsApi.academicPeriods>>>([])
  const [senatePeriodId, setSenatePeriodId] = useState('')
  const [claims, setClaims] = useState<Awaited<ReturnType<typeof admissionsApi.invigilationClaims>>>([])
  const [claimAssignmentId, setClaimAssignmentId] = useState('')
  const [claimSessions, setClaimSessions] = useState('1')
  const [claimAmount, setClaimAmount] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    void Promise.all([
      admissionsApi.examPaperVersions().catch(() => []),
      admissionsApi.examModerations().catch(() => []),
      admissionsApi.invigilationAssignments().catch(() => []),
      admissionsApi.examVenues().catch(() => []),
      admissionsApi.academicPeriods().catch(() => []),
      admissionsApi.invigilationClaims().catch(() => []),
    ]).then(([p, m, i, v, per, cl]) => {
      if (!active) return
      setPapers(p); setModerations(m); setInvigilations(i); setVenues(v); setPeriods(per); setClaims(cl)
      if (!senatePeriodId && per.length > 0) setSenatePeriodId((per.find((x) => x.active) ?? per[0]).id)
    })
    return () => { active = false }
  }, [reloadKey, senatePeriodId])

  const refresh = () => setReloadKey((k) => k + 1)

  return <>
    <div className="table-filter-row">
        <div className="student-row-actions">
          {periods.length > 0 && (
            <select aria-label="Senate pack period" value={senatePeriodId} onChange={(e) => setSenatePeriodId(e.target.value)} style={{ height: 34, padding: '0 10px', borderRadius: 8, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--ink)' }}>
              {periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester}</option>)}
            </select>
          )}
          <Button type="button" size="sm" variant="outline" exportFormat="csv" disabled={!senatePeriodId} onClick={() => void admissionsApi.downloadSenatePackCsv(senatePeriodId).then((blob) => {
            const url = URL.createObjectURL(blob); const a = document.createElement('a'); a.href = url; a.download = 'senate-pack.csv'; a.click(); URL.revokeObjectURL(url); toast.success('Senate marksheet pack CSV downloaded.')
          }).catch((err) => toast.error(err instanceof Error ? err.message : 'Senate pack download failed.'))}>Senate Pack CSV</Button>
          <Button type="button" size="sm" onClick={() => setVenueModalOpen(true)}>Add exam venue</Button>
        </div>
    </div>
    <Card className="module-table-card" style={{ marginTop: 16 }}>
      <div className="table-card-head">
        <div>
          <h4>Senate marksheet pack &amp; examination venues ({venues.length})</h4>
          <p>Download Senate CSV packs by academic period and manage official examination halls.</p>
        </div>
      </div>
      {venues.length > 0 && <div className="table-responsive"><table className="data-table">
        <thead><tr><th>Code</th><th>Venue name</th><th>Capacity</th><th>Status</th><th>Action</th></tr></thead>
        <tbody>{venues.map((v) => <tr key={v.id}>
          <td className="reference-code">{v.code}</td><td><strong>{v.name}</strong></td><td>{v.seatingCapacity}</td>
          <td><Badge tone={v.active ? 'success' : 'neutral'}>{v.active ? 'Active' : 'Inactive'}</Badge></td>
          <td><Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.toggleExamVenue(v.id).then(() => { toast.success('Venue toggled.'); refresh() })}>{v.active ? 'Deactivate' : 'Activate'}</Button></td>
        </tr>)}</tbody>
      </table></div>}
    </Card>
    <Card className="module-table-card" style={{ marginTop: 16 }}>
      <div className="table-card-head">
        <div>
          <h4>Examination operations: paper versions ({papers.length}) · moderations ({moderations.length}) · invigilation ({invigilations.length})</h4>
          <p>Submit/approve exam paper versions, record moderation decisions, and track invigilation assignments.</p>
        </div>
        <Button type="button" size="sm" variant="outline" onClick={refresh}>Refresh</Button>
      </div>
      <div className="table-responsive"><table className="data-table">
        <thead><tr><th>Type</th><th>Title / Reference</th><th>Details</th><th>Status</th><th>Decision</th></tr></thead>
        <tbody>
          {papers.map((pv) => <tr key={`pv-${pv.id}`}>
            <td><Badge tone="info">PAPER v{pv.versionNumber}</Badge></td>
            <td><strong>{pv.title}</strong></td><td>Course {maskDatabaseId(pv.courseUnitId)}</td>
            <td><Badge tone={pv.status === 'APPROVED' ? 'success' : pv.status === 'REJECTED' ? 'danger' : 'warning'}>{pv.status}</Badge></td>
            <td><TableRowActions actions={[
              ...(pv.status === 'DRAFT' ? [{ label: 'Submit paper version', icon: Send, tone: 'info' as const, onClick: () => void admissionsApi.decideExamPaperVersion(pv.id, 'submit').then(() => { toast.success('Paper submitted.'); refresh() }) }] : []),
              ...(pv.status === 'SUBMITTED' ? [
                { label: 'Approve paper version', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.decideExamPaperVersion(pv.id, 'approve').then(() => { toast.success('Paper approved.'); refresh() }) },
                { label: 'Reject paper version', icon: X, tone: 'danger' as const, onClick: () => void admissionsApi.decideExamPaperVersion(pv.id, 'reject').then(() => { toast.success('Paper rejected.'); refresh() }) },
              ] : []),
            ]} /></td>
          </tr>)}
          {moderations.map((m) => <tr key={`mod-${m.id}`}>
            <td><Badge tone="purple">MODERATION</Badge></td>
            <td><strong>{m.moderatorName}</strong></td><td>Paper {maskDatabaseId(m.paperVersionId)}</td>
            <td><Badge tone={m.status === 'APPROVED' ? 'success' : m.status === 'REJECTED' ? 'danger' : 'warning'}>{m.status}</Badge></td>
            <td>{m.status === 'PENDING' && <TableRowActions actions={[
              { label: 'Approve moderation', icon: Check, tone: 'success', onClick: () => void admissionsApi.decideExamModeration(m.id, { status: 'APPROVED', comments: 'Moderated and cleared' }).then(() => { toast.success('Moderation approved.'); refresh() }) },
              { label: 'Return moderation for revision', icon: RotateCcw, tone: 'warning', onClick: () => void admissionsApi.decideExamModeration(m.id, { status: 'REJECTED', comments: 'Revisions required' }).then(() => { toast.success('Moderation returned.'); refresh() }) },
            ]} />}</td>
          </tr>)}
          {invigilations.map((inv) => <tr key={`inv-${inv.id}`}>
            <td><Badge tone="info">INVIGILATION</Badge></td>
            <td><strong>{inv.venue}</strong></td><td>Staff {maskDatabaseId(inv.staffId)}</td>
            <td><Badge tone="info">{inv.status}</Badge></td><td>—</td>
          </tr>)}
          {papers.length === 0 && moderations.length === 0 && invigilations.length === 0 && (
            <tr><td colSpan={5} style={{ textAlign: 'center', color: 'var(--muted)', padding: 16 }}>No examination paper versions, moderations, or invigilation assignments recorded yet.</td></tr>
          )}
        </tbody>
      </table></div>
    </Card>
    <Card className="module-table-card" style={{ marginTop: 16 }}>
      <div className="table-card-head">
        <div>
          <h4>Invigilation allowances ({claims.length})</h4>
          <p>Staff submit allowance claims for completed invigilation duties; approved claims are paid through payroll.</p>
        </div>
        <form className="student-row-actions" onSubmit={(event) => {
          event.preventDefault()
          void admissionsApi.createInvigilationClaim({ invigilationAssignmentId: claimAssignmentId, sessionsClaimed: Number(claimSessions), amount: Number(claimAmount) })
            .then(() => { toast.success('Invigilation claim submitted.'); setClaimAmount(''); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Claim could not be submitted.'))
        }}>
          <select aria-label="Invigilation assignment" required value={claimAssignmentId} onChange={(e) => setClaimAssignmentId(e.target.value)} style={{ height: 34, padding: '0 10px', borderRadius: 8, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--ink)' }}>
            <option value="">Select assignment</option>
            {invigilations.map((inv) => <option key={inv.id} value={inv.id}>{inv.venue} · staff {maskDatabaseId(inv.staffId)}</option>)}
          </select>
          <input aria-label="Sessions invigilated" type="number" min="1" required value={claimSessions} onChange={(e) => setClaimSessions(e.target.value)} style={{ width: 90, height: 34, padding: '0 10px', borderRadius: 8, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--ink)' }} />
          <input aria-label="Claim amount" type="number" min="1" step="0.01" required value={claimAmount} onChange={(e) => setClaimAmount(e.target.value)} placeholder="Amount" style={{ width: 130, height: 34, padding: '0 10px', borderRadius: 8, border: '1px solid var(--border)', background: 'var(--surface)', color: 'var(--ink)' }} />
          <Button type="submit" size="sm">Submit claim</Button>
        </form>
      </div>
      {claims.length > 0 ? <div className="table-responsive"><table className="data-table">
        <thead><tr><th>Reference</th><th>Assignment</th><th>Sessions</th><th>Amount</th><th>Status</th><th>Decision</th></tr></thead>
        <tbody>{claims.map((c) => <tr key={c.id}>
          <td className="reference-code">{c.claimReference}</td>
          <td>Assignment {maskDatabaseId(c.invigilationAssignmentId)}</td>
          <td>{c.sessionsClaimed}</td>
          <td>{c.amount.toLocaleString()}</td>
          <td><Badge tone={c.status === 'PAID' ? 'success' : c.status === 'APPROVED' ? 'info' : c.status === 'REJECTED' ? 'danger' : 'warning'}>{c.status}</Badge></td>
          <td><TableRowActions actions={[
            ...(c.status === 'SUBMITTED' ? [
              { label: 'Approve claim', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.decideInvigilationClaim(c.id, { approved: true }).then(() => { toast.success('Claim approved.'); refresh() }).catch((err) => toast.error(err instanceof Error ? err.message : 'Decision failed.')) },
              { label: 'Reject claim', icon: X, tone: 'danger' as const, onClick: () => void admissionsApi.decideInvigilationClaim(c.id, { approved: false }).then(() => { toast.success('Claim rejected.'); refresh() }).catch((err) => toast.error(err instanceof Error ? err.message : 'Decision failed.')) },
            ] : []),
            ...(c.status === 'APPROVED' ? [{ label: 'Mark claim paid', icon: CreditCard, tone: 'success' as const, onClick: () => {
              void promptInput({
                title: 'Record invigilation payout',
                label: 'Payment or bank transfer reference',
                placeholder: 'e.g. EFT-2026-00912',
                confirmText: 'Mark paid',
                tone: 'primary',
              }).then((reference) => {
                if (!reference?.trim()) return
                void admissionsApi.payInvigilationClaim(c.id, reference.trim()).then(() => { toast.success('Claim marked paid.'); refresh() }).catch((err) => toast.error(err instanceof Error ? err.message : 'Payment failed.'))
              })
            } }] : []),
          ]} /></td>
        </tr>)}</tbody>
      </table></div> : <p style={{ color: 'var(--muted)', padding: 16 }}>No invigilation allowance claims recorded yet.</p>}
    </Card>
    {venueModalOpen && (
      <ModalShell
        title="Add examination venue"
        description="Register an official examination hall with its seating capacity."
        onClose={() => !savingVenue && setVenueModalOpen(false)}
        footer={
          <>
            <Button type="button" variant="ghost" disabled={savingVenue} onClick={() => setVenueModalOpen(false)}>Cancel</Button>
            <Button type="submit" form="add-exam-venue-form" loading={savingVenue}>Add venue</Button>
          </>
        }
      >
        <form
          id="add-exam-venue-form"
          className="modal-form-grid"
          onSubmit={(event: FormEvent<HTMLFormElement>) => {
            event.preventDefault()
            const form = new FormData(event.currentTarget)
            const code = String(form.get('code') ?? '').trim()
            const name = String(form.get('name') ?? '').trim()
            const cap = Number(form.get('seatingCapacity') ?? 0)
            if (!code || !name || !Number.isFinite(cap) || cap < 1) {
              toast.error('Provide a valid code, name, and positive seating capacity.')
              return
            }
            setSavingVenue(true)
            void admissionsApi.createExamVenue({ code, name, seatingCapacity: cap })
              .then(() => {
                toast.success('Exam venue added.')
                setVenueModalOpen(false)
                refresh()
              })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not add venue.'))
              .finally(() => setSavingVenue(false))
          }}
        >
          <label>Venue code<input name="code" required maxLength={30} placeholder="e.g. HALL-A" /></label>
          <label>Seating capacity<input name="seatingCapacity" type="number" min="1" defaultValue="150" required /></label>
          <label className="modal-form-wide">Venue name<input name="name" required maxLength={150} placeholder="e.g. Main Examination Hall" /></label>
        </form>
      </ModalShell>
    )}
  </>
}

function StatusGroup({ label, statuses }: { label: string; statuses: Array<{ status: string; count: number }> }) {
  return <div className="internship-status-row">
    <strong>{label}</strong>
    <span>{statuses.length ? statuses.map((item) => `${item.status.replace(/_/g, ' ').toLowerCase()}: ${item.count}`).join(' · ') : 'No records'}</span>
  </div>
}

function totalStatuses(statuses: Array<{ count: number }>) {
  return statuses.reduce((total, item) => total + item.count, 0)
}

function countStatus(statuses: Array<{ status: string; count: number }>, status: string) {
  return statuses.find((item) => item.status === status)?.count ?? 0
}

function TimetablingOverview() {
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10))
  const [rooms, setRooms] = useState<Awaited<ReturnType<typeof admissionsApi.teachingRooms>>>([])
  const [offerings, setOfferings] = useState<Awaited<ReturnType<typeof admissionsApi.teachingOfferings>>>([])
  const [sessions, setSessions] = useState<ApiTeachingSession[]>([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void (async () => {
      try {
        const [roomRows, periods, sessionRows] = await Promise.all([
          admissionsApi.teachingRooms(),
          admissionsApi.academicPeriods(),
          admissionsApi.teachingSessions(date),
        ])
        const activePeriod = periods.find((period) => period.active) ?? periods[0]
        const offeringRows = activePeriod ? await admissionsApi.teachingOfferings(activePeriod.id) : []
        if (!active) return
        setRooms(roomRows)
        setOfferings(offeringRows)
        setSessions(sessionRows)
      } catch (reason) {
        if (active) setError(reason instanceof Error ? reason.message : 'Timetabling overview could not be loaded.')
      } finally {
        if (active) setLoading(false)
      }
    })()
    return () => { active = false }
  }, [date, reloadKey])

  const conflictIds = findSessionConflicts(sessions)
  const scheduledSessions = sessions.filter((session) => session.status === 'SCHEDULED')
  if (loading) return <OverviewSkeleton label="Loading timetabling overview" />
  if (error) return <ErrorState title="Timetabling overview unavailable" description={error}
    onRetry={() => setReloadKey((key) => key + 1)} />

  return <section aria-label="Timetabling overview">
    <div className="module-toolbar">
      <div><h2>Teaching schedule overview</h2><p>Offerings cover the active academic period; sessions and conflicts are for the selected date.</p></div>
      <label className="live-field">Schedule date<input type="date" value={date} onChange={(event) => setDate(event.target.value)} /></label>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Refresh</Button>
    </div>
    <div className="stats-grid module-kpi-strip">
      <KpiCard label="Active teaching rooms" value={`${rooms.filter((room) => room.active).length}`} detail={`${rooms.length} rooms configured`} tone="blue" icon={DoorOpen} />
      <KpiCard label="Active-period offerings" value={`${offerings.filter((offering) => offering.active).length}`} detail={`${offerings.filter((offering) => offering.active && !offering.assignedStaffId).length} without a lecturer`} tone="teal" icon={BookOpen} />
      <KpiCard label="Sessions on selected date" value={`${scheduledSessions.length}`} detail={`${sessions.length} scheduled or completed records`} tone="purple" icon={CalendarDays} />
      <KpiCard label="Schedule conflicts" value={`${conflictIds.size}`} detail="Room or lecturer overlaps on selected date" tone={conflictIds.size ? 'amber' : 'teal'} icon={AlertTriangle} />
    </div>
    <Card className="module-table-card">
      <div className="table-card-head"><div><h4>Selected-date schedule</h4><p>{date}</p></div></div>
      {scheduledSessions.length ? <div className="table-responsive"><table className="data-table">
        <thead><tr><th>Time</th><th>Session</th><th>Venue</th><th>Lecturer</th><th>Status</th></tr></thead>
        <tbody>{scheduledSessions.slice(0, 8).map((session) => <tr key={session.id}>
          <td>{session.startsAt}–{session.endsAt}</td><td>{session.sessionType.replace(/_/g, ' ')}</td>
          <td>{rooms.find((room) => room.id === session.roomId)?.name ?? 'Room'}</td>
          <td>{session.lecturerId ? 'Assigned' : <Badge tone="warning">Unassigned</Badge>}</td>
          <td><Badge tone={conflictIds.has(session.id) ? 'warning' : 'success'}>{conflictIds.has(session.id) ? 'Conflict' : session.status}</Badge></td>
        </tr>)}</tbody>
      </table></div> : <p>No teaching sessions are scheduled for this date.</p>}
    </Card>
  </section>
}

function findSessionConflicts(sessions: ApiTeachingSession[]) {
  const conflicts = new Set<string>()
  for (let left = 0; left < sessions.length; left += 1) {
    for (let right = left + 1; right < sessions.length; right += 1) {
      const a = sessions[left]
      const b = sessions[right]
      if (a.status !== 'SCHEDULED' || b.status !== 'SCHEDULED') continue
      if (a.startsAt < b.endsAt && b.startsAt < a.endsAt
        && (a.roomId === b.roomId || (a.lecturerId && a.lecturerId === b.lecturerId))) {
        conflicts.add(a.id)
        conflicts.add(b.id)
      }
    }
  }
  return conflicts
}

function AttendanceOverview() {
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10))
  const [sessions, setSessions] = useState<ApiTeachingSession[]>([])
  const [records, setRecords] = useState<ApiAttendance[]>([])
  const [pendingCorrections, setPendingCorrections] = useState(0)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void (async () => {
      try {
        const [sessionRows, corrections] = await Promise.all([
          admissionsApi.teachingSessions(date),
          admissionsApi.attendanceCorrections(),
        ])
        const attendanceBySession = await Promise.all(sessionRows.map((session) => admissionsApi.sessionAttendance(session.id)))
        if (!active) return
        setSessions(sessionRows)
        setRecords(attendanceBySession.flat())
        setPendingCorrections(corrections.filter((correction) => correction.status === 'PENDING').length)
      } catch (reason) {
        if (active) setError(reason instanceof Error ? reason.message : 'Attendance overview could not be loaded.')
      } finally {
        if (active) setLoading(false)
      }
    })()
    return () => { active = false }
  }, [date, reloadKey])

  const present = records.filter((record) => record.status === 'PRESENT').length
  const concerns = records.filter((record) => record.status === 'ABSENT' || record.status === 'LATE').length
  const counted = records.filter((record) => record.status !== 'EXCUSED').length
  const attendanceRate = counted > 0 ? `${Math.round(present / counted * 100)}%` : '—'
  if (loading) return <OverviewSkeleton label="Loading attendance overview" />
  if (error) return <ErrorState title="Attendance overview unavailable" description={error}
    onRetry={() => setReloadKey((key) => key + 1)} />

  return <section aria-label="Attendance overview">
    <div className="module-toolbar">
      <div><h2>Attendance overview</h2><p>Counts reflect records attached to sessions scheduled on the selected date.</p></div>
      <label className="live-field">Session date<input type="date" value={date} onChange={(event) => setDate(event.target.value)} /></label>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Refresh</Button>
    </div>
    <div className="stats-grid module-kpi-strip">
      <KpiCard label="Sessions today" value={`${sessions.length}`} detail="Teaching sessions on selected date" tone="blue" icon={CalendarDays} />
      <KpiCard label="Attendance records" value={`${records.length}`} detail={`${present} marked present`} tone="teal" icon={UsersRound} />
      <KpiCard label="Attendance rate" value={attendanceRate} detail="Present ÷ non-excused records" tone="blue" icon={Activity} />
      <KpiCard label="Absences and late records" value={`${concerns}`} detail="Recorded for selected-date sessions" tone={concerns ? 'amber' : 'teal'} icon={Activity} />
      <KpiCard label="Pending corrections" value={`${pendingCorrections}`} detail="Institution-wide requests awaiting decision" tone="purple" icon={ClipboardList} />
    </div>
    <Card className="module-table-card">
      <div className="table-card-head"><div><h4>Attendance by status</h4><p>Recorded attendance for the selected date only.</p></div></div>
      <div className="internship-status-list">
        {(['PRESENT', 'ABSENT', 'LATE', 'EXCUSED'] as const).map((status) =>
          <div className="internship-status-row" key={status}><strong>{status.replace(/_/g, ' ')}</strong>
            <span>{records.filter((record) => record.status === status).length}</span></div>)}
      </div>
    </Card>
    <ModuleAnalyticsPanel reportType="ATTENDANCE" requiredPermission="attendance.view" />
  </section>
}
