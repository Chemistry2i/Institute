import { useEffect, useState, type FormEvent } from 'react'
import { BookOpen, ClipboardList } from 'lucide-react'
import { admissionsApi, type ApiCourseRegistrationSlip, type ApiStudentRegistrationHistory, type ApiStudentRegistrationOption } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, EmptyNotice, EmptyState, Skeleton } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'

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
  return semester.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase())
}

export function StudentRegistrationsPage() {
  const { can } = useAppContext()
  const [registrations, setRegistrations] = useState<ApiStudentRegistrationHistory[]>([])
  const [options, setOptions] = useState<ApiStudentRegistrationOption[]>([])
  const [slips, setSlips] = useState<ApiCourseRegistrationSlip[]>([])
  const [selectedOfferingId, setSelectedOfferingId] = useState('')
  const [loading, setLoading] = useState(true)
  const [adding, setAdding] = useState(false)
  const [droppingId, setDroppingId] = useState('')
  const [addModalOpen, setAddModalOpen] = useState(false)
  const [dropTarget, setDropTarget] = useState<ApiStudentRegistrationHistory | null>(null)
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')
  const [success, setSuccess] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.myRegistrationHistory(),
      admissionsApi.myRegistrationOptions(),
      admissionsApi.myRegistrationSlips(),
    ]).then(([history, availableOptions, registrationSlips]) => {
        if (!active) return
        setRegistrations(history)
        setOptions(availableOptions)
        setSlips(registrationSlips)
      })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Your course registrations could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const addCourse = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!selectedOfferingId || adding) return
    setAdding(true)
    setActionError('')
    setSuccess('')
    try {
      await admissionsApi.addMyRegistration(selectedOfferingId)
      setSelectedOfferingId('')
      setSuccess('Course added to your registration.')
      setAddModalOpen(false)
      setReloadKey((key) => key + 1)
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'The course could not be added.')
    } finally {
      setAdding(false)
    }
  }

  const requestDrop = async (registration: ApiStudentRegistrationHistory) => {
    if (droppingId) return
    setDroppingId(registration.id)
    setActionError('')
    setSuccess('')
    try {
      await admissionsApi.requestMyRegistrationDrop(registration.id)
      setSuccess('Your course drop request was sent for staff review.')
      setDropTarget(null)
      setReloadKey((key) => key + 1)
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'The course drop request could not be submitted.')
    } finally {
      setDroppingId('')
    }
  }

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
          <p>Add courses during an open registration period and request staff review to drop a registered course.</p>
        </div>
        <div className="settings-card-heading-actions">
          {can('student:self:registration:write') && options.length > 0 && <Button type="button" onClick={() => { setActionError(''); setAddModalOpen(true) }}>Add course</Button>}
          <span className="settings-preview-mark"><BookOpen size={18} /></span>
        </div>
      </div>
      {can('student:self:registration:write') && options.length === 0 && <EmptyNotice>No available offerings match your published programme Year/semester curriculum or the registration, financial clearance, prerequisite, capacity, and credit-load rules.</EmptyNotice>}
      {!can('student:self:registration:write') && <div className="settings-footnote">
        <ClipboardList size={15} aria-hidden="true" />
        <span>Your role can view registrations but cannot submit add or drop requests.</span>
      </div>}
    </Card>
    {success && <p className="settings-form-message" role="status">{success}</p>}
    <Card className="module-table-card">
      <div className="table-card-head">
        <div><h4>My registrations</h4><p>{registrations.length} course registration{registrations.length === 1 ? '' : 's'}</p></div>
      </div>
      {orderedRegistrations.length ? <div className="table-responsive">
        <table className="data-table" aria-label="Your course registrations">
          <thead><tr><th>Course</th><th>Academic period</th><th>Credits</th><th>Status</th>
            {can('student:self:registration:write') && <th>Action</th>}</tr></thead>
          <tbody>{orderedRegistrations.map((registration) => {
            const status = statusDetails[registration.status]
            return <tr key={registration.id}>
              <td><div className="table-person"><span className="table-avatar"><BookOpen size={14} /></span>
                <div><strong>{registration.courseCode}</strong><small>{registration.courseTitle}</small></div>
              </div></td>
              <td>{registration.academicYear} · {semesterLabel(registration.semester)}</td>
              <td>{registration.creditUnits}</td>
              <td><Badge tone={status.tone}>{status.label}</Badge></td>
              {can('student:self:registration:write') && <td>
                {registration.status === 'REGISTERED'
                  ? <Button type="button" size="sm" variant="outline" loading={droppingId === registration.id}
                      disabled={Boolean(droppingId)} onClick={() => { setActionError(''); setDropTarget(registration) }}>
                      Request drop
                    </Button>
                  : registration.status === 'PENDING_DROP' ? 'Drop awaiting review' : '—'}
              </td>}
            </tr>
          })}</tbody>
        </table>
      </div> : <EmptyState title="No course registrations yet"
        description="There are no course registration records linked to your student account." />}
      {actionError && !can('student:self:registration:write') && <p className="settings-form-message settings-form-error" role="alert">{actionError}</p>}
      {success && !can('student:self:registration:write') && <p className="settings-form-message" role="status">{success}</p>}
    </Card>
    {addModalOpen && <ModalShell
      title="Add a course"
      description="Choose an open course offering to add to your registration."
      icon={<BookOpen size={20} />}
      onClose={() => { if (!adding) setAddModalOpen(false) }}
      footer={<>
        <Button type="button" variant="ghost" disabled={adding} onClick={() => setAddModalOpen(false)}>Cancel</Button>
        <Button type="submit" form="student-add-registration-form" loading={adding} disabled={!selectedOfferingId}>Add course</Button>
      </>}
    >
      <form id="student-add-registration-form" onSubmit={(event) => void addCourse(event)}>
        {options.length ? <div className="live-form-grid">
          <label className="live-field"><span>Available course offering</span>
            <select value={selectedOfferingId} onChange={(event) => setSelectedOfferingId(event.target.value)} required>
              <option value="" disabled>Select a course</option>
              {options.map((option) => <option key={option.offeringId} value={option.offeringId}>
                {option.courseCode} · {option.courseTitle} · Year {option.yearOfStudy} · {option.academicYear} {semesterLabel(option.semester)}
                {option.cohort ? ` · ${option.cohort}` : ''}
              </option>)}
            </select>
          </label>
          <p className="settings-footnote">Eligibility, prerequisites, credit load, and capacity are checked by the registration service. Drop requests require staff review.</p>
        </div> : <EmptyNotice>No courses currently meet your programme, registration window, financial clearance, prerequisite, and credit-load rules.</EmptyNotice>}
        {actionError && <p className="settings-form-message settings-form-error" role="alert">{actionError}</p>}
      </form>
    </ModalShell>}
    {dropTarget && <ModalShell
      title="Request course drop"
      description="This request will remain pending until reviewed by staff."
      icon={<ClipboardList size={20} />}
      onClose={() => { if (!droppingId) setDropTarget(null) }}
      footer={<>
        <Button type="button" variant="ghost" disabled={Boolean(droppingId)} onClick={() => setDropTarget(null)}>Cancel</Button>
        <Button type="button" loading={droppingId === dropTarget.id} disabled={Boolean(droppingId)} onClick={() => void requestDrop(dropTarget)}>Submit drop request</Button>
      </>}
    >
      <dl className="registration-action-details">
        <div><dt>Course</dt><dd>{dropTarget.courseCode} · {dropTarget.courseTitle}</dd></div>
        <div><dt>Academic period</dt><dd>{dropTarget.academicYear} · {semesterLabel(dropTarget.semester)}</dd></div>
        <div><dt>Credits</dt><dd>{dropTarget.creditUnits}</dd></div>
      </dl>
      {actionError && <p className="settings-form-message settings-form-error" role="alert">{actionError}</p>}
    </ModalShell>}
    <Card className="settings-card registration-slips-card">
      <div className="settings-card-heading">
        <div><div className="eyebrow">Official records</div><h2>Course registration slips</h2>
          <p>Scan the QR code to verify each current registration slip.</p>
        </div>
        <span className="settings-preview-mark"><ClipboardList size={18} /></span>
      </div>
      {slips.length ? <div className="registration-slip-list">
        {slips.map((slip) => <article className="registration-slip-item" key={slip.id}>
          <img src={slip.qrCodeDataUri} width="120" height="120" alt={`Verification QR code for ${slip.courseCode}`} />
          <div><strong>{slip.courseCode} · {slip.courseName}</strong>
            <p>{slip.documentNumber} · Version {slip.versionNumber}</p>
            <p>Issued {new Date(slip.issuedAt).toLocaleDateString()}</p>
            <code>{slip.verificationCode}</code>
          </div>
        </article>)}
      </div> : <EmptyNotice>No current registration slips are available.</EmptyNotice>}
    </Card>
  </>
}
