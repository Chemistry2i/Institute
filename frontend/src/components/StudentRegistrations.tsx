import { useEffect, useState } from 'react'
import { BookOpen, ClipboardList } from 'lucide-react'
import { admissionsApi, type ApiStudentRegistrationHistory } from '../admissions-api'
import { Badge, Button, Card, EmptyState, Skeleton } from './ui'

const statusDetails: Record<ApiStudentRegistrationHistory['status'], {
  label: string
  tone: 'success' | 'warning' | 'neutral'
}> = {
  REGISTERED: { label: 'Registered', tone: 'success' },
  PENDING_ADD: { label: 'Pending add', tone: 'warning' },
  PENDING_DROP: { label: 'Pending drop', tone: 'warning' },
  DROPPED: { label: 'Dropped', tone: 'neutral' },
}

function semesterLabel(semester: ApiStudentRegistrationHistory['semester']) {
  return semester.replaceAll('_', ' ').toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase())
}

export function StudentRegistrationsPage() {
  const [registrations, setRegistrations] = useState<ApiStudentRegistrationHistory[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.myRegistrationHistory()
      .then((response) => { if (active) setRegistrations(response) })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Your course registrations could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading course registrations">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><BookOpen size={24} /></div>
      <h2>Course registrations unavailable</h2>
      <p>{error}</p>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
    </Card>
  }

  const orderedRegistrations = [...registrations].sort((left, right) =>
    right.academicYear.localeCompare(left.academicYear)
    || right.semester.localeCompare(left.semester)
    || left.courseCode.localeCompare(right.courseCode),
  )

  return <>
    <Card className="settings-card">
      <div className="settings-card-heading">
        <div><div className="eyebrow">My studies</div><h2>Course registration history</h2>
          <p>Review course registrations and their current status across academic periods.</p>
        </div>
        <span className="settings-preview-mark"><BookOpen size={18} /></span>
      </div>
      <div className="settings-footnote">
        <ClipboardList size={15} aria-hidden="true" />
        <span>This view is read-only. Student-initiated course adds and drops are not available through the current self-service API.</span>
      </div>
    </Card>
    <Card className="module-table-card">
      <div className="table-card-head">
        <div><h2>My registrations</h2><p>{registrations.length} course registration{registrations.length === 1 ? '' : 's'}</p></div>
      </div>
      {orderedRegistrations.length ? <div className="table-responsive">
        <table className="data-table" aria-label="Your course registrations">
          <thead><tr><th>Course</th><th>Academic period</th><th>Credits</th><th>Status</th></tr></thead>
          <tbody>{orderedRegistrations.map((registration) => {
            const status = statusDetails[registration.status]
            return <tr key={registration.id}>
              <td><div className="table-person"><span className="table-avatar"><BookOpen size={14} /></span>
                <div><strong>{registration.courseCode}</strong><small>{registration.courseTitle}</small></div>
              </div></td>
              <td>{registration.academicYear} · {semesterLabel(registration.semester)}</td>
              <td>{registration.creditUnits}</td>
              <td><Badge tone={status.tone}>{status.label}</Badge></td>
            </tr>
          })}</tbody>
        </table>
      </div> : <EmptyState title="No course registrations yet"
        description="There are no course registration records linked to your student account." />}
    </Card>
  </>
}
