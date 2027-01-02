import { useEffect, useState } from 'react'
import { ArrowRight, ClipboardList, FileText, GraduationCap, PauseCircle, RefreshCw, ShieldCheck, UserRound, UsersRound } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAppContext } from '../../app-context'
import { admissionsApi, type ApiStudentOverview, type ApiStudentStatus } from '../../admissions-api'
import { studentManagementItems } from '../../data'
import { Button, Card, EmptyNotice, ErrorState, KpiCard, OverviewSkeleton } from '../shared/ui'

const studentStatuses: Array<{ value: ApiStudentStatus; label: string }> = [
  { value: 'PENDING_REGISTRATION', label: 'Pending registration' },
  { value: 'ACTIVE', label: 'Active' },
  { value: 'ON_HOLD', label: 'On hold' },
  { value: 'GRADUATING', label: 'Graduating' },
  { value: 'GRADUATED', label: 'Graduated' },
  { value: 'WITHDRAWN', label: 'Withdrawn' },
]

export function StudentManagementOverview() {
  const { can } = useAppContext()
  const [overview, setOverview] = useState<ApiStudentOverview | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    if (!can('students.view')) return
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.studentOverview()
      .then((result) => { if (active) setOverview(result) })
      .catch((caught: unknown) => {
        if (active) setError(caught instanceof Error ? caught.message : 'Student overview could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, reloadKey])

  if (!can('students.view')) return <Card className="permission-empty">
    <h2>Permission required</h2><p>Your role does not have access to student records.</p>
  </Card>

  const statusCounts = new Map((overview?.statusCounts ?? []).map(({ status, total }) => [status, total]))
  const countFor = (status: ApiStudentStatus) => statusCounts.get(status) ?? 0

  return <div className="student-management-overview module-workspace">
    <div className="module-toolbar student-overview-toolbar">
      <div><h2>Live student record summary</h2>
        <p>Counts and status distribution from this institution’s student records.</p></div>
      <Button type="button" variant="outline" size="sm" disabled={loading}
        onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14} /> Refresh</Button>
    </div>

    {loading ? <OverviewSkeleton label="Loading student overview" /> : error ? <ErrorState title="Student overview unavailable" description={error}
      onRetry={() => setReloadKey((key) => key + 1)} /> : overview && <>
      <section className="stats-grid module-kpi-strip student-overview-kpis" aria-label="Live student totals">
        <KpiCard label="Total student records" value={overview.totalStudents.toLocaleString()}
          detail="All recorded student statuses" tone="blue" icon={UsersRound} />
        <KpiCard label="Active students" value={countFor('ACTIVE').toLocaleString()}
          detail="Currently active records" tone="teal" icon={ShieldCheck} />
        <KpiCard label="On hold" value={countFor('ON_HOLD').toLocaleString()}
          detail="Require follow-up" tone="amber" icon={PauseCircle} />
        <KpiCard label="Graduating" value={countFor('GRADUATING').toLocaleString()}
          detail={`${countFor('GRADUATED').toLocaleString()} already graduated`} tone="purple" icon={GraduationCap} />
        <KpiCard label="Unlinked student accounts" value={overview.unlinkedAccounts.toLocaleString()}
          detail="Student records without a login account" tone={overview.unlinkedAccounts ? 'amber' : 'teal'} icon={UserRound} />
        <KpiCard label="Documents awaiting review" value={overview.pendingDocumentReviews.toLocaleString()}
          detail="Uploaded student documents awaiting verification" tone={overview.pendingDocumentReviews ? 'amber' : 'teal'} icon={FileText} />
        {/* <KpiCard label="Lifecycle requests pending" value={overview.pendingLifecycleRequests.toLocaleString()}
          detail="Deferment, withdrawal, transfer, and related requests" tone={overview.pendingLifecycleRequests ? 'amber' : 'teal'} icon={ClipboardList} /> */}
      </section>

      <div className="student-overview-panels">
        <Card className="module-table-card student-overview-panel">
          <div className="table-card-head"><div><h4>Student status distribution</h4>
            <p>Current totals grouped by each student record’s status.</p></div></div>
          {overview.totalStudents > 0 ? <div className="student-overview-status-list">
            {studentStatuses.map(({ value, label }) => {
              const total = countFor(value)
              const percentage = overview.totalStudents > 0 ? total / overview.totalStudents * 100 : 0
              return <div className="student-overview-status-row" key={value}>
                <span>{label}</span>
                <div className="student-overview-status-track" role="progressbar"
                  aria-label={`${label} student records`} aria-valuemin={0}
                  aria-valuemax={overview.totalStudents} aria-valuenow={total}>
                  <span style={{ width: `${percentage}%` }} />
                </div>
                <strong>{total.toLocaleString()}</strong>
              </div>
            })}
          </div> : <EmptyNotice>Student status totals will appear after student records are added.</EmptyNotice>}
        </Card>

        <Card className="student-overview-panel">
          <div className="table-card-head"><div><h4>Student work areas</h4>
            <p>Open the live directory or manage student services.</p></div></div>
          <div className="student-overview-links">
            {studentManagementItems.filter((item) => item.href !== '/students').map((item) => {
              const AreaIcon = item.icon
              return <Link className="student-overview-link" to={item.href} key={item.href}>
                <span className="student-overview-link-icon"><AreaIcon size={16} /></span>
                <span><strong>{item.label}</strong><small>{item.description}</small></span>
                <ArrowRight size={15} />
              </Link>
            })}
          </div>
        </Card>
      </div>
    </>}
  </div>
}
