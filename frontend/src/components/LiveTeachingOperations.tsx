import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiOffering, type ApiRoom, type ApiTeachingSession, type ApiTutorAssignment } from '../admissions-api'
import { Badge, Button, Card, ErrorState, TableEmptyRow, TableSkeleton } from './ui'

export function LiveTimetabling({ path }: { path: string }) {
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [rooms, setRooms] = useState<ApiRoom[]>([])
  const [periodId, setPeriodId] = useState('')
  const [offerings, setOfferings] = useState<ApiOffering[]>([])
  const [sessions, setSessions] = useState<ApiTeachingSession[]>([])
  const [courses, setCourses] = useState<Awaited<ReturnType<typeof admissionsApi.academicCourses>>>([])
  const [programmes, setProgrammes] = useState<Awaited<ReturnType<typeof admissionsApi.academicProgrammes>>>([])
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10))
  const [refreshKey, setRefreshKey] = useState(0)
  const [staff, setStaff] = useState<Awaited<ReturnType<typeof admissionsApi.staff>>['content']>([])
  const [tutors, setTutors] = useState<ApiTutorAssignment[]>([])

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void (async () => {
      try {
        const [roomRows, periodRows, courseRows, programmeRows, staffRows, tutorRows] = await Promise.all([
          admissionsApi.teachingRooms(), admissionsApi.academicPeriods(),
          admissionsApi.academicCourses(), admissionsApi.academicProgrammes(),
          admissionsApi.staff('', 0, 100), admissionsApi.tutorAssignmentAdministration(),
        ])
        if (!active) return
        setRooms(roomRows)
        setCourses(courseRows)
        setProgrammes(programmeRows)
        setStaff(staffRows.content)
        setTutors(tutorRows)
        const selected = periodRows.find((row) => row.active)?.id ?? periodRows[0]?.id ?? ''
        setPeriodId(selected)
        if (selected) setOfferings(await admissionsApi.teachingOfferings(selected))
        setSessions(await admissionsApi.teachingSessions(date))
      } catch (reason) {
        if (active) setError(reason instanceof Error ? reason.message : 'Teaching data could not be loaded')
      } finally {
        if (active) setLoading(false)
      }
    })()
    return () => { active = false }
  }, [date, refreshKey])

  const createRoom = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.createTeachingRoom({ code: String(form.get('code')).trim(), name: String(form.get('name')).trim(), location: String(form.get('location')).trim(), capacity: Number(form.get('capacity')), active: true })
      toast.success('Room created')
      ;(event.currentTarget as HTMLFormElement).reset()
      setRefreshKey((value) => value + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Room could not be created') }
  }

  const createOffering = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    if (!periodId) { toast.error('No active academic period is configured'); return }
    try {
      await admissionsApi.createTeachingOffering({ courseUnitId: String(form.get('courseUnitId')), academicPeriodId: periodId, programmeId: String(form.get('programmeId')), cohort: String(form.get('cohort')).trim() || undefined, capacity: Number(form.get('capacity')), assignedStaffId: String(form.get('assignedStaffId')).trim() || undefined })
      toast.success('Course offering created')
      setRefreshKey((value) => value + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Offering could not be created') }
  }

  const createSession = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.createTeachingSession({ offeringId: String(form.get('offeringId')), roomId: String(form.get('roomId')), lecturerId: String(form.get('lecturerId')).trim() || undefined, sessionDate: String(form.get('sessionDate')), startsAt: String(form.get('startsAt')), endsAt: String(form.get('endsAt')), sessionType: String(form.get('sessionType')) as ApiTeachingSession['sessionType'] })
      toast.success('Teaching session scheduled')
      setRefreshKey((value) => value + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Session could not be scheduled') }
  }

  if (error) return <ErrorState title="Timetabling unavailable" description={error} onRetry={() => setRefreshKey((value) => value + 1)} />
  return <section className="live-academic-page">
    <Card className="live-form-card"><form onSubmit={createRoom}><div className="live-form-heading"><strong>Add room</strong></div><div className="live-form-grid">
      <label className="live-field"><span>Code</span><input name="code" required maxLength={24} /></label>
      <label className="live-field"><span>Name</span><input name="name" required maxLength={150} /></label>
      <label className="live-field"><span>Location</span><input name="location" maxLength={200} /></label>
      <label className="live-field"><span>Capacity</span><input name="capacity" type="number" min="1" required /></label>
    </div><Button type="submit">Create room</Button></form></Card>
    <Card className="live-form-card"><form onSubmit={createOffering}><div className="live-form-heading"><strong>Create course offering</strong></div><div className="live-form-grid">
      <label className="live-field"><span>Course unit</span><select name="courseUnitId" required defaultValue=""><option value="" disabled>Select course</option>{courses.map((row) => <option value={row.id} key={row.id}>{row.code} — {row.title}</option>)}</select></label>
      <label className="live-field"><span>Programme</span><select name="programmeId" required defaultValue=""><option value="" disabled>Select programme</option>{programmes.map((row) => <option value={row.id} key={row.id}>{row.code} — {row.name}</option>)}</select></label>
      <label className="live-field"><span>Cohort / group</span><input name="cohort" maxLength={100} /></label>
      <label className="live-field"><span>Capacity</span><input name="capacity" type="number" min="1" required /></label>
      <label className="live-field"><span>Assigned staff ID</span><input name="assignedStaffId" /></label>
    </div><Button type="submit" disabled={!periodId}>Create offering</Button></form></Card>
    {loading ? <TableSkeleton rows={5} columns={5} label="Loading teaching operations" /> : <>
      <Card className="live-table-card"><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Room</th><th>Location</th><th>Capacity</th><th>Status</th></tr></thead><tbody>{rooms.length === 0 ? <TableEmptyRow colSpan={4} message="No rooms configured." /> : rooms.map((room) => <tr key={room.id}><td><strong>{room.name}</strong><small>{room.code}</small></td><td>{room.location ?? '—'}</td><td>{room.capacity}</td><td><Badge tone={room.active ? 'success' : 'neutral'}>{room.active ? 'Active' : 'Inactive'}</Badge></td></tr>)}</tbody></table></div></Card>
      <Card className="live-form-card"><form onSubmit={createSession}><div className="live-form-heading"><strong>Schedule teaching session</strong></div><div className="live-form-grid">
        <label className="live-field"><span>Offering</span><select name="offeringId" required defaultValue=""><option value="" disabled>Select offering</option>{offerings.map((row) => <option value={row.id} key={row.id}>{row.courseUnitId}{row.cohort ? ` · ${row.cohort}` : ''}</option>)}</select></label>
        <label className="live-field"><span>Room</span><select name="roomId" required defaultValue=""><option value="" disabled>Select room</option>{rooms.filter((row) => row.active).map((row) => <option value={row.id} key={row.id}>{row.name} ({row.capacity})</option>)}</select></label>
        <label className="live-field"><span>Lecturer ID</span><input name="lecturerId" placeholder="Optional account UUID" /></label>
        <label className="live-field"><span>Date</span><input name="sessionDate" type="date" defaultValue={date} required /></label>
        <label className="live-field"><span>Starts</span><input name="startsAt" type="time" required /></label>
        <label className="live-field"><span>Ends</span><input name="endsAt" type="time" required /></label>
        <label className="live-field"><span>Type</span><select name="sessionType"><option value="LECTURE">Lecture</option><option value="TUTORIAL">Tutorial</option><option value="LAB">Lab</option><option value="SEMINAR">Seminar</option></select></label>
      </div><Button type="submit">Schedule session</Button></form></Card>
      <Card className="live-table-card"><div className="live-form-heading"><strong>Sessions for</strong><input type="date" value={date} onChange={(event) => setDate(event.target.value)} aria-label="Session date" /></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Offering</th><th>Room</th><th>Time</th><th>Type</th><th>Status</th></tr></thead><tbody>{sessions.length === 0 ? <TableEmptyRow colSpan={5} message="No sessions scheduled for this date." /> : sessions.map((row) => <tr key={row.id}><td>{row.offeringId}</td><td>{row.roomId}</td><td>{row.startsAt}–{row.endsAt}</td><td>{row.sessionType}</td><td><Badge tone={row.status === 'SCHEDULED' ? 'success' : 'neutral'}>{row.status}</Badge></td></tr>)}</tbody></table></div></Card>
      <Card className="live-form-card">
        <form onSubmit={async (event) => {
          event.preventDefault()
          const form = new FormData(event.currentTarget)
          try {
            await admissionsApi.assignLecturer(String(form.get('offeringId')), String(form.get('staffAccountId')))
            toast.success('Lecturer assigned')
            setRefreshKey((value) => value + 1)
          } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Lecturer could not be assigned') }
        }}>
          <div className="live-form-heading"><strong>Assign lecturer to offering</strong></div>
          <div className="live-form-grid">
            <label className="live-field"><span>Offering</span><select name="offeringId" required><option value="" disabled>Select offering</option>{offerings.map((row) => <option value={row.id} key={row.id}>{row.courseUnitId}{row.cohort ? ` · ${row.cohort}` : ''}</option>)}</select></label>
            <label className="live-field"><span>Staff account</span><select name="staffAccountId" required><option value="" disabled>Select staff</option>{staff.map((row) => <option value={row.id} key={row.id}>{row.firstName} {row.lastName} · {row.employeeNumber}</option>)}</select></label>
          </div>
          <Button type="submit">Assign lecturer</Button>
        </form>
      </Card>
      <Card className="live-form-card">
        <form onSubmit={async (event) => {
          event.preventDefault()
          const form = new FormData(event.currentTarget)
          try {
            await admissionsApi.assignTutor({
              groupCode: String(form.get('groupCode')).trim(),
              groupName: String(form.get('groupName')).trim(),
              tutorAccountId: String(form.get('tutorAccountId')),
              studentId: String(form.get('studentId')),
              reason: String(form.get('reason')).trim(),
            })
            toast.success('Tutor assignment created')
            setRefreshKey((value) => value + 1)
          } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Tutor could not be assigned') }
        }}>
          <div className="live-form-heading"><strong>Assign tutor group membership</strong></div>
          <div className="live-form-grid">
            <label className="live-field"><span>Group code</span><input name="groupCode" required maxLength={40} /></label>
            <label className="live-field"><span>Group name</span><input name="groupName" required maxLength={100} /></label>
            <label className="live-field"><span>Tutor</span><select name="tutorAccountId" required><option value="" disabled>Select tutor</option>{staff.map((row) => <option value={row.id} key={row.id}>{row.firstName} {row.lastName}</option>)}</select></label>
            <label className="live-field"><span>Student ID</span><input name="studentId" required placeholder="Student account record UUID" /></label>
            <label className="live-field"><span>Reason</span><input name="reason" required maxLength={1000} /></label>
          </div>
          <Button type="submit">Assign tutor</Button>
        </form>
      </Card>
    </>}
  </section>
}

export function LiveAttendance({ path }: { path: string }) {
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10))
  const [sessions, setSessions] = useState<ApiTeachingSession[]>([])
  const [sessionId, setSessionId] = useState('')
  const [records, setRecords] = useState<Awaited<ReturnType<typeof admissionsApi.sessionAttendance>>>([])
  const [corrections, setCorrections] = useState<Awaited<ReturnType<typeof admissionsApi.attendanceCorrections>>>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    void (async () => {
      try {
        const [sessionRows, correctionRows] = await Promise.all([admissionsApi.teachingSessions(date), admissionsApi.attendanceCorrections()])
        if (!active) return
        setSessions(sessionRows)
        setCorrections(correctionRows)
        const selected = sessionId || sessionRows[0]?.id || ''
        setSessionId(selected)
        setRecords(selected ? await admissionsApi.sessionAttendance(selected) : [])
      } catch (reason) { if (active) setError(reason instanceof Error ? reason.message : 'Attendance data could not be loaded') }
      finally { if (active) setLoading(false) }
    })()
    return () => { active = false }
  }, [date, sessionId, refreshKey])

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
    try {
      await admissionsApi.decideAttendanceCorrection(id, approved, 'Reviewed from attendance workspace')
      toast.success(approved ? 'Correction approved' : 'Correction rejected')
      setRefreshKey((value) => value + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Correction could not be reviewed') }
  }
  if (error) return <ErrorState title="Attendance unavailable" description={error} onRetry={() => setRefreshKey((value) => value + 1)} />
  return <section className="live-academic-page">
    <Card className="live-form-card"><div className="live-form-heading"><strong>Select session date</strong></div><input type="date" value={date} onChange={(event) => { setDate(event.target.value); setSessionId('') }} /></Card>
    {loading ? <TableSkeleton rows={5} columns={5} label="Loading attendance" /> : <>
      <Card className="live-form-card"><form onSubmit={record}><div className="live-form-heading"><strong>Record attendance</strong></div><div className="live-form-grid">
        <label className="live-field"><span>Teaching session</span><select value={sessionId} onChange={(event) => setSessionId(event.target.value)} required><option value="" disabled>Select session</option>{sessions.map((row) => <option value={row.id} key={row.id}>{row.startsAt}–{row.endsAt} · {row.sessionType}</option>)}</select></label>
        <label className="live-field"><span>Student ID</span><input name="studentId" required placeholder="Student UUID" /></label>
        <label className="live-field"><span>Status</span><select name="status"><option>PRESENT</option><option>ABSENT</option><option>EXCUSED</option><option>LATE</option></select></label>
      </div><Button type="submit">Save attendance</Button></form></Card>
      <Card className="live-table-card"><div className="live-form-heading"><strong>Session register</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Student</th><th>Status</th></tr></thead><tbody>{records.length === 0 ? <TableEmptyRow colSpan={2} message="No attendance records." /> : records.map((row) => <tr key={row.id}><td>{row.studentId}</td><td><Badge tone={row.status === 'PRESENT' || row.status === 'LATE' ? 'success' : 'warning'}>{row.status}</Badge></td></tr>)}</tbody></table></div></Card>
      <Card className="live-table-card"><div className="live-form-heading"><strong>Pending corrections</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Record</th><th>Requested status</th><th>Reason</th><th>Action</th></tr></thead><tbody>{corrections.length === 0 ? <TableEmptyRow colSpan={4} message="No pending corrections." /> : corrections.map((row) => <tr key={row.id}><td>{row.attendanceRecordId}</td><td>{row.requestedStatus}</td><td>{row.reason}</td><td><Button size="sm" onClick={() => void decide(row.id, true)}>Approve</Button>{' '}<Button size="sm" variant="outline" onClick={() => void decide(row.id, false)}>Reject</Button></td></tr>)}</tbody></table></div></Card>
    </>}
  </section>
}

export function LiveRegistrationControls() {
  const [periods, setPeriods] = useState<Awaited<ReturnType<typeof admissionsApi.academicPeriods>>>([])
  const [periodId, setPeriodId] = useState('')
  const [courses, setCourses] = useState<Awaited<ReturnType<typeof admissionsApi.academicCourses>>>([])
  const [offerings, setOfferings] = useState<ApiOffering[]>([])
  const [studentId, setStudentId] = useState('')
  const [registrations, setRegistrations] = useState<Awaited<ReturnType<typeof admissionsApi.studentRegistrations>>>([])
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    void (async () => {
      try {
        const [periodRows, courseRows] = await Promise.all([admissionsApi.academicPeriods(), admissionsApi.academicCourses()])
        if (!active) return
        setPeriods(periodRows)
        setCourses(courseRows)
        const selected = periodRows.find((row) => row.active)?.id ?? periodRows[0]?.id ?? ''
        setPeriodId(selected)
        if (selected) setOfferings(await admissionsApi.teachingOfferings(selected))
      } catch (reason) { if (active) setError(reason instanceof Error ? reason.message : 'Registration data could not be loaded') }
    })()
    return () => { active = false }
  }, [])

  const register = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.registerCourse({ studentId: String(form.get('studentId')), courseUnitId: String(form.get('courseUnitId')), academicPeriodId: periodId, offeringId: String(form.get('offeringId')).trim() || undefined })
      toast.success('Course registered')
      setStudentId(String(form.get('studentId')))
      setRegistrations(await admissionsApi.studentRegistrations(String(form.get('studentId')), periodId))
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Registration failed') }
  }
  const load = async () => {
    if (!studentId || !periodId) return
    try { setRegistrations(await admissionsApi.studentRegistrations(studentId, periodId)) }
    catch (reason) { setError(reason instanceof Error ? reason.message : 'Registrations could not be loaded') }
  }
  const drop = async (id: string) => {
    try { await admissionsApi.requestCourseDrop(id); toast.success('Drop request submitted'); await load() }
    catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Drop request failed') }
  }
  return <section className="live-academic-page">
    {error && <ErrorState title="Registration controls unavailable" description={error} />}
    <Card className="live-form-card"><form onSubmit={register}><div className="live-form-heading"><strong>Register course</strong></div><div className="live-form-grid">
      <label className="live-field"><span>Student ID</span><input name="studentId" required placeholder="Student UUID" /></label>
      <label className="live-field"><span>Academic period</span><select value={periodId} onChange={(event) => setPeriodId(event.target.value)}>{periods.map((row) => <option value={row.id} key={row.id}>{row.academicYear} · {row.semester}</option>)}</select></label>
      <label className="live-field"><span>Course unit</span><select name="courseUnitId" required defaultValue=""><option value="" disabled>Select course</option>{courses.map((row) => <option value={row.id} key={row.id}>{row.code} — {row.title}</option>)}</select></label>
      <label className="live-field"><span>Offering</span><select name="offeringId"><option value="">No selected offering</option>{offerings.map((row) => <option value={row.id} key={row.id}>{row.courseUnitId}{row.cohort ? ` · ${row.cohort}` : ''}</option>)}</select></label>
    </div><Button type="submit">Register course</Button></form></Card>
    <Card className="live-form-card"><div className="live-form-grid"><label className="live-field"><span>Student ID</span><input value={studentId} onChange={(event) => setStudentId(event.target.value)} placeholder="Student UUID" /></label></div><Button variant="outline" onClick={() => void load()}>Load registrations</Button></Card>
    <Card className="live-table-card"><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Course</th><th>Period</th><th>Status</th><th>Action</th></tr></thead><tbody>{registrations.length === 0 ? <TableEmptyRow colSpan={4} message="No registered courses." /> : registrations.map((row) => <tr key={row.id}><td>{row.courseUnitId}</td><td>{row.academicPeriodId}</td><td><Badge tone={row.status === 'REGISTERED' ? 'success' : 'neutral'}>{row.status}</Badge></td><td>{row.status === 'REGISTERED' && <Button size="sm" variant="outline" onClick={() => void drop(row.id)}>Request drop</Button>}</td></tr>)}</tbody></table></div></Card>
  </section>
}
