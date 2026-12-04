import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { Link } from 'react-router-dom'
import { CalendarDays, MapPin, UserRound } from 'lucide-react'
import { admissionsApi, type ApiOffering, type ApiRoom, type ApiTeachingSession } from '../admissions-api'
import { EntitySearchSelect, StudentSearchSelect } from './EntitySearchSelect'
import { Badge, Button, Card, ErrorState, TableEmptyRow, TableSkeleton } from './ui'
import { ModalShell } from './ModuleWorkspace'

export function LiveTimetabling({ path }: { path: string }) {
  const page = path.split('/').pop()
  const isSchedules = page === 'schedules'
  const isVenues = page === 'venues'
  const isLecturerAllocation = page === 'lecturer-allocation'
  const isConflicts = page === 'conflicts'
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [rooms, setRooms] = useState<ApiRoom[]>([])
  const [offerings, setOfferings] = useState<ApiOffering[]>([])
  const [courses, setCourses] = useState<Awaited<ReturnType<typeof admissionsApi.academicCourses>>>([])
  const [programmes, setProgrammes] = useState<Awaited<ReturnType<typeof admissionsApi.academicProgrammes>>>([])
  const [sessions, setSessions] = useState<ApiTeachingSession[]>([])
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10))
  const [refreshKey, setRefreshKey] = useState(0)
  const [correctionDecisionNote, setCorrectionDecisionNote] = useState('')
  const [staff, setStaff] = useState<Awaited<ReturnType<typeof admissionsApi.staff>>['content']>([])
  const [dialog, setDialog] = useState<'room' | 'session' | 'lecturer' | null>(null)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    setRooms([])
    setOfferings([])
    setCourses([])
    setProgrammes([])
    setSessions([])
    setStaff([])
    void (async () => {
      try {
        const needsOfferings = isSchedules || isLecturerAllocation || isConflicts
        const [roomRows, periodRows, courseRows, programmeRows] = await Promise.all([
          admissionsApi.teachingRooms(),
          needsOfferings ? admissionsApi.academicPeriods() : Promise.resolve([]),
          needsOfferings ? admissionsApi.academicCourses() : Promise.resolve([]),
          needsOfferings ? admissionsApi.academicProgrammes() : Promise.resolve([]),
        ])
        if (!active) return
        setRooms(roomRows)
        setCourses(courseRows)
        setProgrammes(programmeRows)
        const selected = periodRows.find((row) => row.active)?.id ?? periodRows[0]?.id ?? ''
        if (selected && needsOfferings) {
          const offeringRows = await admissionsApi.teachingOfferings(selected)
          if (!active) return
          setOfferings(offeringRows)
        }
        if (isLecturerAllocation || isSchedules || isConflicts) {
          const staffRows = await admissionsApi.staff('', 0, 100)
          if (!active) return
          setStaff(staffRows.content)
        }
        if (isSchedules || isConflicts) {
          const sessionRows = await admissionsApi.teachingSessions(date)
          if (!active) return
          setSessions(sessionRows)
        }
      } catch (reason) {
        if (active) setError(reason instanceof Error ? reason.message : 'Teaching data could not be loaded')
      } finally {
        if (active) setLoading(false)
      }
    })()
    return () => { active = false }
  }, [date, isConflicts, isLecturerAllocation, isSchedules, path, refreshKey])

  const offeringOptions = offerings.map((row) => {
    const course = courses.find((item) => item.id === row.courseUnitId)
    const programme = programmes.find((item) => item.id === row.programmeId)
    return {
      value: row.id,
      label: course ? `${course.code} — ${course.title}` : 'Course offering',
      detail: [programme?.code, row.cohort, `Capacity ${row.capacity}`].filter(Boolean).join(' · '),
    }
  })

  const createRoom = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    try {
      await admissionsApi.createTeachingRoom({ code: String(form.get('code')).trim(), name: String(form.get('name')).trim(), location: String(form.get('location')).trim(), capacity: Number(form.get('capacity')), active: true })
      toast.success('Room created')
      formElement.reset()
      setDialog(null)
      setRefreshKey((value) => value + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Room could not be created') }
  }

  const createSession = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.createTeachingSession({ offeringId: String(form.get('offeringId')), roomId: String(form.get('roomId')), lecturerId: String(form.get('lecturerId')).trim() || undefined, sessionDate: String(form.get('sessionDate')), startsAt: String(form.get('startsAt')), endsAt: String(form.get('endsAt')), sessionType: String(form.get('sessionType')) as ApiTeachingSession['sessionType'] })
      toast.success('Teaching session scheduled')
      setDialog(null)
      setRefreshKey((value) => value + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Session could not be scheduled') }
  }

  const assignLecturer = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.assignLecturer(String(form.get('offeringId')), String(form.get('staffAccountId')))
      toast.success('Lecturer assigned')
      setDialog(null)
      setRefreshKey((value) => value + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Lecturer could not be assigned') }
  }

  if (error) return <ErrorState title="Timetabling unavailable" description={error} onRetry={() => setRefreshKey((value) => value + 1)} />
  return <section className="live-academic-page">
    <h2>{isVenues ? 'Rooms & venues' : isSchedules ? 'Weekly schedules' : isLecturerAllocation ? 'Lecturer allocation' : 'Conflict resolution'}</h2>
    {isVenues && <>
      <Button onClick={() => setDialog('room')}><MapPin size={14} /> Add room</Button>
      {dialog === 'room' && <ModalShell title="Add teaching room" description="Add a venue with a code, location, and seating capacity." icon={<MapPin size={20} />} onClose={() => setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={() => setDialog(null)}>Cancel</Button><Button type="submit" form="create-room-form">Create room</Button></>}>
        <form id="create-room-form" onSubmit={createRoom}><div className="live-form-grid">
          <label className="live-field"><span>Code</span><input name="code" required maxLength={24} /></label>
          <label className="live-field"><span>Name</span><input name="name" required maxLength={150} /></label>
          <label className="live-field"><span>Location</span><input name="location" maxLength={200} /></label>
          <label className="live-field"><span>Capacity</span><input name="capacity" type="number" min="1" required /></label>
        </div></form>
      </ModalShell>}
    </>
    }
    {loading ? <TableSkeleton rows={5} columns={5} label="Loading teaching operations" /> : <>
      {isVenues && <Card className="live-table-card"><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Room</th><th>Location</th><th>Capacity</th><th>Status</th></tr></thead><tbody>{rooms.length === 0 ? <TableEmptyRow colSpan={4} message="No rooms configured." /> : rooms.map((room) => <tr key={room.id}><td><strong>{room.name}</strong><small>{room.code}</small></td><td>{room.location ?? '—'}</td><td>{room.capacity}</td><td><Badge tone={room.active ? 'success' : 'neutral'}>{room.active ? 'Active' : 'Inactive'}</Badge></td></tr>)}</tbody></table></div></Card>}
      {(isSchedules || isConflicts) && <>
        <Button onClick={() => setDialog('session')}><CalendarDays size={14} /> {isConflicts ? 'Schedule session' : 'Add session'}</Button>
        {dialog === 'session' && <ModalShell title={isConflicts ? 'Schedule around conflicts' : 'Schedule teaching session'} description="Choose an offering, venue, date, and time. TIMS checks for room and lecturer conflicts when you submit." icon={<CalendarDays size={20} />} onClose={() => setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={() => setDialog(null)}>Cancel</Button><Button type="submit" form="create-session-form">Schedule session</Button></>}>
          <form id="create-session-form" onSubmit={createSession}><div className="live-form-grid">
            <EntitySearchSelect label="Offering" name="offeringId" options={offeringOptions} required />
            <EntitySearchSelect label="Room" name="roomId" options={rooms.filter((row) => row.active).map((row) => ({ value: row.id, label: `${row.name} (${row.code})`, detail: `${row.capacity} seats${row.location ? ` · ${row.location}` : ''}` }))} required />
            <EntitySearchSelect label="Session lecturer (optional)" name="lecturerId" options={staff.map((row) => ({ value: row.id, label: `${row.firstName} ${row.lastName}`, detail: row.employeeNumber }))} placeholder="Search staff members" />
            <label className="live-field"><span>Date</span><input name="sessionDate" type="date" value={date} onChange={(event) => setDate(event.target.value)} required /></label>
            <label className="live-field"><span>Starts</span><input name="startsAt" type="time" required /></label>
            <label className="live-field"><span>Ends</span><input name="endsAt" type="time" required /></label>
            <label className="live-field"><span>Type</span><select name="sessionType"><option value="LECTURE">Lecture</option><option value="TUTORIAL">Tutorial</option><option value="LAB">Lab</option><option value="SEMINAR">Seminar</option></select></label>
          </div></form>
        </ModalShell>}
      </>
      }
      {(isSchedules || isConflicts) && <Card className="live-table-card"><div className="live-form-heading"><strong>{isConflicts ? 'Sessions to review' : 'Sessions for'}</strong><input type="date" value={date} onChange={(event) => setDate(event.target.value)} aria-label="Session date" /></div>{isConflicts && <p>The server checks room and lecturer conflicts when a session is submitted. The current API does not expose a separate unresolved-conflicts queue.</p>}<div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Offering</th><th>Room</th><th>Time</th><th>Type</th><th>Status</th></tr></thead><tbody>{sessions.length === 0 ? <TableEmptyRow colSpan={5} message="No sessions scheduled for this date." /> : sessions.map((row) => <tr key={row.id}><td>{offeringOptions.find((option) => option.value === row.offeringId)?.label ?? 'Offering'}</td><td>{rooms.find((room) => room.id === row.roomId)?.name ?? 'Room'}</td><td>{row.startsAt}–{row.endsAt}</td><td>{row.sessionType}</td><td><Badge tone={row.status === 'SCHEDULED' ? 'success' : 'neutral'}>{row.status}</Badge></td></tr>)}</tbody></table></div></Card>}
      {isLecturerAllocation && <>
        <Button onClick={() => setDialog('lecturer')}><UserRound size={14} /> Assign lecturer</Button>
        {dialog === 'lecturer' && <ModalShell title="Assign lecturer" description="Assign a staff member to a course offering for the active academic period." icon={<UserRound size={20} />} onClose={() => setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={() => setDialog(null)}>Cancel</Button><Button type="submit" form="assign-lecturer-form">Assign lecturer</Button></>}>
          <form id="assign-lecturer-form" onSubmit={assignLecturer}><div className="live-form-grid">
            <EntitySearchSelect label="Offering" name="offeringId" options={offeringOptions} required />
            <EntitySearchSelect label="Staff member" name="staffAccountId" options={staff.map((row) => ({ value: row.id, label: `${row.firstName} ${row.lastName}`, detail: row.employeeNumber }))} required />
          </div></form>
        </ModalShell>}
      </>}
      {isLecturerAllocation && <Card className="live-table-card"><div className="live-form-heading"><strong>Current offering assignments</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Offering</th><th>Programme</th><th>Cohort</th><th>Assigned staff</th><th>Status</th></tr></thead><tbody>{offerings.length === 0 ? <TableEmptyRow colSpan={5} message="No course offerings in the active academic period." /> : offerings.map((row) => {
        const assignedStaff = staff.find((member) => member.id === row.assignedStaffId)
        return <tr key={row.id}><td>{offeringOptions.find((option) => option.value === row.id)?.label ?? 'Course offering'}</td><td>{programmes.find((programme) => programme.id === row.programmeId)?.name ?? 'Programme'}</td><td>{row.cohort ?? '—'}</td><td>{assignedStaff ? `${assignedStaff.firstName} ${assignedStaff.lastName}` : row.assignedStaffId ? 'Assigned staff member' : 'Unassigned'}</td><td><Badge tone={row.active ? 'success' : 'neutral'}>{row.active ? 'Active' : 'Inactive'}</Badge></td></tr>
      })}</tbody></table></div></Card>}
    </>}
  </section>
}

export function LiveAttendance({ path }: { path: string }) {
  const page = path.split('/').pop()
  const isSessions = page === 'sessions'
  const isAlerts = page === 'alerts'
  const isCorrections = page === 'corrections'
  const isReports = page === 'reports'
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10))
  const [sessions, setSessions] = useState<ApiTeachingSession[]>([])
  const [rooms, setRooms] = useState<ApiRoom[]>([])
  const [sessionId, setSessionId] = useState('')
  const [records, setRecords] = useState<Awaited<ReturnType<typeof admissionsApi.sessionAttendance>>>([])
  const [corrections, setCorrections] = useState<Awaited<ReturnType<typeof admissionsApi.attendanceCorrections>>>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void (async () => {
      try {
        const [sessionRows, correctionRows, roomRows] = await Promise.all([
          isCorrections ? Promise.resolve([]) : admissionsApi.teachingSessions(date),
          isCorrections ? admissionsApi.attendanceCorrections() : Promise.resolve([]),
          isCorrections ? Promise.resolve([]) : admissionsApi.teachingRooms(),
        ])
        if (!active) return
        setSessions(sessionRows)
        setRooms(roomRows)
        setCorrections(correctionRows)
        const selected = sessionRows.some((row) => row.id === sessionId) ? sessionId : sessionRows[0]?.id || ''
        setSessionId(selected)
        setRecords(selected && !isCorrections ? await admissionsApi.sessionAttendance(selected) : [])
      } catch (reason) { if (active) setError(reason instanceof Error ? reason.message : 'Attendance data could not be loaded') }
      finally { if (active) setLoading(false) }
    })()
    return () => { active = false }
  }, [date, isCorrections, path, sessionId, refreshKey])

  const record = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    if (!sessionId) { toast.error('Select a teaching session'); return }
    try {
      await admissionsApi.recordAttendance(sessionId, String(form.get('studentId')), String(form.get('status')) as 'PRESENT' | 'ABSENT' | 'EXCUSED' | 'LATE')
      toast.success('Attendance recorded')
      setRefreshKey((value) => value + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Attendance could not be recorded') }
  }
  const decide = async (id: string, approved: boolean) => {
    if (!correctionDecisionNote.trim()) { toast.error('Enter a correction decision reason'); return }
    try {
      await admissionsApi.decideAttendanceCorrection(id, approved, correctionDecisionNote.trim())
      toast.success(approved ? 'Correction approved' : 'Correction rejected')
      setCorrectionDecisionNote('')
      setRefreshKey((value) => value + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Correction could not be reviewed') }
  }
  const reportCounts = records.reduce((counts, row) => {
    counts[row.status] += 1
    return counts
  }, { PRESENT: 0, ABSENT: 0, EXCUSED: 0, LATE: 0 })
  const sessionOptions = sessions.map((row) => ({
    value: row.id,
    label: `${row.startsAt}–${row.endsAt} · ${row.sessionType}`,
    detail: `${rooms.find((room) => room.id === row.roomId)?.name ?? 'Room'} · ${row.sessionDate}`,
  }))
  if (error) return <ErrorState title="Attendance unavailable" description={error} onRetry={() => setRefreshKey((value) => value + 1)} />
  return <section className="live-academic-page">
    <h2>{isSessions ? 'Sessions & registers' : isAlerts ? 'Attendance alerts' : isCorrections ? 'Correction requests' : 'Session attendance report'}</h2>
    {!isCorrections && <Card className="live-form-card"><div className="live-form-heading"><strong>Select session date</strong></div><input type="date" value={date} onChange={(event) => { setDate(event.target.value); setSessionId('') }} /></Card>}
    {loading ? <TableSkeleton rows={5} columns={5} label="Loading attendance" /> : <>
      {isSessions && <Card className="live-form-card"><form onSubmit={record}><div className="live-form-heading"><strong>Record attendance</strong></div><div className="live-form-grid">
        <EntitySearchSelect label="Teaching session" name="sessionSelection" value={sessionId} options={sessionOptions} onChange={setSessionId} required />
        <StudentSearchSelect label="Student" name="studentId" required />
        <label className="live-field"><span>Status</span><select name="status"><option>PRESENT</option><option>ABSENT</option><option>EXCUSED</option><option>LATE</option></select></label>
      </div><Button type="submit">Save attendance</Button></form></Card>}
      {isSessions && <Card className="live-table-card"><div className="live-form-heading"><strong>Session register</strong><EntitySearchSelect label="Teaching session" name="registerSession" value={sessionId} options={sessionOptions} onChange={setSessionId} /></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Student</th><th>Status</th></tr></thead><tbody>{records.length === 0 ? <TableEmptyRow colSpan={2} message="No attendance records for this session." /> : records.map((row) => <tr key={row.id}><td>{row.studentId}</td><td><Badge tone={row.status === 'PRESENT' || row.status === 'LATE' ? 'success' : 'warning'}>{row.status}</Badge></td></tr>)}</tbody></table></div></Card>}
      {isAlerts && <Card className="live-table-card"><div className="live-form-heading"><strong>Absence and lateness follow-up</strong><EntitySearchSelect label="Teaching session" name="alertSession" value={sessionId} options={sessionOptions} onChange={setSessionId} /></div><p>Alerts are limited to absences and late arrivals in the selected session; cohort-level threshold alerts are not available from the current API.</p><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Student</th><th>Status</th></tr></thead><tbody>{records.filter((row) => row.status === 'ABSENT' || row.status === 'LATE').length === 0 ? <TableEmptyRow colSpan={2} message="No absences or late arrivals in this session." /> : records.filter((row) => row.status === 'ABSENT' || row.status === 'LATE').map((row) => <tr key={row.id}><td>{row.studentId}</td><td><Badge tone="warning">{row.status}</Badge></td></tr>)}</tbody></table></div></Card>}
      {isReports && <Card className="live-table-card"><div className="live-form-heading"><strong>Attendance totals for selected session</strong><EntitySearchSelect label="Teaching session" name="reportSession" value={sessionId} options={sessionOptions} onChange={setSessionId} /></div><p>This report summarizes the selected session only; cross-course and period trend data is not available from the current API.</p><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Status</th><th>Students</th></tr></thead><tbody>{Object.entries(reportCounts).map(([status, count]) => <tr key={status}><td>{status}</td><td>{count}</td></tr>)}</tbody></table></div></Card>}
      {isCorrections && <Card className="live-table-card"><div className="live-form-heading"><strong>Attendance correction decisions</strong></div><label className="live-field decision-reason-form"><span>Decision reason (required)</span><textarea value={correctionDecisionNote} onChange={(event)=>setCorrectionDecisionNote(event.target.value)} maxLength={500} required placeholder="Explain approval or rejection and the next step"/></label><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Record</th><th>Requested status</th><th>Request reason</th><th>Outcome / review</th><th>Action</th></tr></thead><tbody>{corrections.length === 0 ? <TableEmptyRow colSpan={5} message="No attendance corrections." /> : corrections.map((row) => <tr key={row.id}><td>{row.attendanceRecordId}</td><td>{row.requestedStatus}</td><td>{row.reason}</td><td><Badge tone={row.status==='APPROVED'?'success':row.status==='REJECTED'?'warning':'neutral'}>{row.status}</Badge>{row.reviewedAt&&<small>{row.reviewedBy ?? 'Reviewer'} · {new Date(row.reviewedAt).toLocaleString()}</small>}{row.reviewNote&&<small>{row.reviewNote}</small>}{row.status==='APPROVED'&&<small>Next: register updated.</small>}{row.status==='REJECTED'&&<small>Next: existing attendance remains unchanged.</small>}{row.status==='PENDING'&&<small>Next: awaiting decision.</small>}</td><td>{row.status==='PENDING'&&<><Button size="sm" onClick={() => void decide(row.id, true)}>Approve</Button>{' '}<Button size="sm" variant="outline" onClick={() => void decide(row.id, false)}>Reject</Button></>}</td></tr>)}</tbody></table></div></Card>}
    </>}
  </section>
}

export function LiveRegistrationControls({ path }: { path: string }) {
  const page = path.split('/').pop()
  const isCourseRegistration = page === 'course-registration'
  const isApprovals = page === 'approvals'
  const isAddDrop = page === 'add-drop'
  const isCreditLoad = page === 'credit-load'
  const [periods, setPeriods] = useState<Awaited<ReturnType<typeof admissionsApi.academicPeriods>>>([])
  const [periodId, setPeriodId] = useState('')
  const [courses, setCourses] = useState<Awaited<ReturnType<typeof admissionsApi.academicCourses>>>([])
  const [offerings, setOfferings] = useState<ApiOffering[]>([])
  const [courseUnitId, setCourseUnitId] = useState('')
  const [offeringId, setOfferingId] = useState('')
  const [studentId, setStudentId] = useState('')
  const [registrations, setRegistrations] = useState<Awaited<ReturnType<typeof admissionsApi.studentRegistrations>>>([])
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [hasLoaded, setHasLoaded] = useState(false)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    setStudentId('')
    setRegistrations([])
    setHasLoaded(false)
    setCourses([])
    setOfferings([])
    setCourseUnitId('')
    setOfferingId('')
    void (async () => {
      try {
        const periodRows = isCreditLoad ? [] : await admissionsApi.academicPeriods()
        if (!active) return
        setPeriods(periodRows)
        const selected = periodRows.find((row) => row.active)?.id ?? periodRows[0]?.id ?? ''
        setPeriodId(selected)
        if (isCourseRegistration) {
          const [courseRows, offeringRows] = await Promise.all([
            admissionsApi.academicCourses(),
            selected ? admissionsApi.teachingOfferings(selected) : Promise.resolve([]),
          ])
          if (!active) return
          setCourses(courseRows)
          setOfferings(offeringRows)
        }
      } catch (reason) {
        if (active) setError(reason instanceof Error ? reason.message : 'Registration data could not be loaded')
      } finally {
        if (active) setLoading(false)
      }
    })()
    return () => { active = false }
  }, [isCourseRegistration, path])

  const register = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.registerCourse({ studentId: String(form.get('studentId')), courseUnitId: String(form.get('courseUnitId')), academicPeriodId: periodId, offeringId: String(form.get('offeringId')).trim() || undefined })
      toast.success('Course registered')
      setStudentId(String(form.get('studentId')))
      setRegistrations(await admissionsApi.studentRegistrations(String(form.get('studentId')), periodId))
      setHasLoaded(true)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Registration failed') }
  }
  const load = async () => {
    if (!studentId || !periodId) return
    setLoading(true)
    setError('')
    setHasLoaded(false)
    try {
      setRegistrations(await admissionsApi.studentRegistrations(studentId, periodId))
      setHasLoaded(true)
    }
    catch (reason) { setError(reason instanceof Error ? reason.message : 'Registrations could not be loaded') }
    finally { setLoading(false) }
  }
  const drop = async (id: string) => {
    try { await admissionsApi.requestCourseDrop(id); toast.success('Drop request submitted'); await load() }
    catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Drop request failed') }
  }
  const approveDrop = async (id: string) => {
    try { await admissionsApi.approveCourseDrop(id); toast.success('Course drop approved'); await load() }
    catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Course drop could not be approved') }
  }

  const titles: Record<string, string> = {
    'course-registration': 'Course registration',
    approvals: 'Course drop approvals',
    'add-drop': 'Add/drop requests',
    'credit-load': 'Credit-load compliance',
  }
  const courseOptions = courses.map((row) => ({ value: row.id, label: `${row.code} — ${row.title}`, detail: `${row.creditUnits} credit units` }))
  const offeringOptions = offerings.filter((row) => !courseUnitId || row.courseUnitId === courseUnitId).map((row) => ({
    value: row.id,
    label: courses.find((course) => course.id === row.courseUnitId)?.code ?? 'Course offering',
    detail: [courses.find((course) => course.id === row.courseUnitId)?.title, row.cohort, `Capacity ${row.capacity}`].filter(Boolean).join(' · '),
  }))
  const courseName = (id: string) => courses.find((row) => row.id === id)?.code ?? 'Course'
  const periodName = (id: string) => periods.find((row) => row.id === id) ? `${periods.find((row) => row.id === id)?.academicYear} · ${periods.find((row) => row.id === id)?.semester.replace('_', ' ')}` : 'Academic period'

  return <section className="live-academic-page">
    <h2>{titles[page ?? ''] ?? 'Registration workflow'}</h2>
    {error && <ErrorState title="Registration controls unavailable" description={error} />}
    {isCreditLoad && <Card className="live-form-card">
      <h3>Server validation is active</h3>
      <p>The registration service enforces a 30-credit maximum when a course is added. A student-level compliance report is not available from the current API.</p>
      <Link className="ui-button ui-button-outline" to="/registration/course-registration">Go to course registration</Link>
    </Card>}
    {isCourseRegistration && <Card className="live-form-card"><form onSubmit={register}><div className="live-form-heading"><strong>Register course</strong></div><div className="live-form-grid">
      <StudentSearchSelect key={path} label="Student" name="studentId" onSelect={(student) => setStudentId(student?.id ?? '')} required />
      <label className="live-field"><span>Academic period</span><select value={periodId} onChange={async (event) => {
        const selected = event.target.value
        setPeriodId(selected)
        setOfferingId('')
        try { setOfferings(await admissionsApi.teachingOfferings(selected)) }
        catch (reason) { setError(reason instanceof Error ? reason.message : 'Course offerings could not be loaded') }
      }}>{periods.map((row) => <option value={row.id} key={row.id}>{row.academicYear} · {row.semester}</option>)}</select></label>
      <EntitySearchSelect label="Course unit" name="courseUnitId" value={courseUnitId} options={courseOptions} onChange={(value) => { setCourseUnitId(value); setOfferingId('') }} required />
      <EntitySearchSelect label="Offering (optional)" name="offeringId" value={offeringId} options={offeringOptions} onChange={setOfferingId} placeholder="Search course offerings" />
    </div><Button type="submit" disabled={loading || !periodId}>Register course</Button></form></Card>}
    {isCourseRegistration && <Card className="live-form-card"><div className="live-form-heading"><strong>Existing registrations</strong></div><p>Load the selected student’s registrations for the chosen academic period.</p><Button variant="outline" disabled={loading || !studentId || !periodId} onClick={() => void load()}>Load registrations</Button></Card>}
    {(isAddDrop || isApprovals) && <>
      <Card className="live-form-card">{isApprovals && <p>Drop approvals are looked up by student and academic period; the current API does not expose a tenant-wide approval queue.</p>}<div className="live-form-grid">
        <StudentSearchSelect key={path} label="Student" name="studentId" onSelect={(student) => { setStudentId(student?.id ?? ''); setHasLoaded(false) }} />
        <label className="live-field"><span>Academic period</span><select value={periodId} onChange={(event) => { setPeriodId(event.target.value); setHasLoaded(false) }}>{periods.map((row) => <option value={row.id} key={row.id}>{row.academicYear} · {row.semester}</option>)}</select></label>
      </div><Button variant="outline" disabled={loading || !studentId || !periodId} onClick={() => void load()}>Load {isApprovals ? 'drop requests' : 'registrations'}</Button></Card>
      <Card className="live-table-card"><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Course</th><th>Period</th><th>Status</th><th>Action</th></tr></thead><tbody>
        {(isApprovals ? registrations.filter((row) => row.status === 'PENDING_DROP') : registrations).length === 0
          ? <TableEmptyRow colSpan={4} message={loading ? 'Loading registration records…' : !hasLoaded ? 'Select a student and academic period, then load records.' : isApprovals ? 'No pending course-drop approvals for this student and period.' : 'No registered courses for this student and period.'} />
          : (isApprovals ? registrations.filter((row) => row.status === 'PENDING_DROP') : registrations).map((row) => <tr key={row.id}>
            <td>{courseName(row.courseUnitId)}</td><td>{periodName(row.academicPeriodId)}</td><td><Badge tone={row.status === 'REGISTERED' ? 'success' : 'neutral'}>{row.status}</Badge></td>
            <td>{isApprovals
              ? <Button size="sm" onClick={() => void approveDrop(row.id)}>Approve drop</Button>
              : row.status === 'REGISTERED' && <Button size="sm" variant="outline" onClick={() => void drop(row.id)}>Request drop</Button>}</td>
          </tr>)}
      </tbody></table></div></Card>
    </>}
    {isCourseRegistration && <Card className="live-table-card"><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Course</th><th>Period</th><th>Status</th><th>Action</th></tr></thead><tbody>{registrations.length === 0 ? <TableEmptyRow colSpan={4} message="No registered courses loaded." /> : registrations.map((row) => <tr key={row.id}><td>{courseName(row.courseUnitId)}</td><td>{periodName(row.academicPeriodId)}</td><td><Badge tone={row.status === 'REGISTERED' ? 'success' : 'neutral'}>{row.status}</Badge></td><td>{row.status === 'REGISTERED' && <Button size="sm" variant="outline" onClick={() => void drop(row.id)}>Request drop</Button>}</td></tr>)}</tbody></table></div></Card>}
  </section>
}
