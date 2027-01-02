import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { promptInput } from '../../lib/alerts'
import { maskDatabaseId } from '../../lib/formatters'
import { CalendarDays, CheckCircle2, CircleAlert, MapPin, RefreshCw, Search, UserRound, UsersRound, X } from 'lucide-react'
import { admissionsApi, type ApiAcademicPeriod, type ApiCourseRegistration, type ApiOffering, type ApiRoom, type ApiTeachingSession } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { downloadCsv } from '../../csv'
import { EntitySearchSelect, StudentSearchSelect } from '../shared/EntitySearchSelect'
import { Badge, Button, Card, EmptyState, ErrorState, ExportMenu, KpiCard, SortableTableHeader, TableEmptyRow, TablePagination, TableSkeleton, ToolbarSearch, sortTableRows, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'

function downloadJson(filename: string, value: unknown) {
  const url = URL.createObjectURL(new Blob([JSON.stringify(value, null, 2)], { type: 'application/json' }))
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 0)
}

export function ScopedTeachingOverview() {
  const { can } = useAppContext()
  const [periods, setPeriods] = useState<ApiAcademicPeriod[]>([])
  const [periodId, setPeriodId] = useState('')
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10))
  const [offerings, setOfferings] = useState<ApiOffering[]>([])
  const [courses, setCourses] = useState<Awaited<ReturnType<typeof admissionsApi.academicCourses>>>([])
  const [programmes, setProgrammes] = useState<Awaited<ReturnType<typeof admissionsApi.academicProgrammes>>>([])
  const [sessions, setSessions] = useState<ApiTeachingSession[]>([])
  const [workloads, setWorkloads] = useState<Array<{ lecturerId: string; scheduledContactHours: number; contractualHours: number | null; allocationStatus: string }>>([])
  const [staff, setStaff] = useState<Awaited<ReturnType<typeof admissionsApi.staff>>['content']>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reload, setReload] = useState(0)
  const [search, setSearch] = useState('')
  const [sessionStatusFilter, setSessionStatusFilter] = useState('ALL')
  const [sessionPage, setSessionPage] = useState(0)
  const [workloadPage, setWorkloadPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)

  useEffect(() => {
    if (!can('teaching:scope:read')) return
    let active = true
    setLoading(true)
    setError('')
    void (async () => {
      try {
        const periodRows = await admissionsApi.academicPeriods()
        const selectedPeriodId = periodId || periodRows.find((period) => period.active)?.id || periodRows[0]?.id || ''
        if (!active) return
        setPeriods(periodRows)
        setPeriodId(selectedPeriodId)
        if (!selectedPeriodId) {
          setOfferings([])
          setSessions([])
          setWorkloads([])
          setCourses([])
          setProgrammes([])
          setStaff([])
          return
        }
        const [offeringRows, courseRows, programmeRows, sessionRows, workloadRows, staffRows] = await Promise.all([
          admissionsApi.teachingOfferings(selectedPeriodId),
          admissionsApi.academicCourses(),
          admissionsApi.academicProgrammes(),
          admissionsApi.teachingSessions(date),
          admissionsApi.lecturerWorkload(selectedPeriodId),
          admissionsApi.staff('', 0, 100, { employmentStatus: 'ACTIVE', roleName: 'LECTURER' }),
        ])
        if (!active) return
        setOfferings(offeringRows)
        setCourses(courseRows)
        setProgrammes(programmeRows)
        setSessions(sessionRows)
        setWorkloads(workloadRows)
        setStaff(staffRows.content)
      } catch (reason) {
        if (active) setError(reason instanceof Error ? reason.message : 'Scoped teaching data could not be loaded.')
      } finally {
        if (active) setLoading(false)
      }
    })()
    return () => { active = false }
  }, [can, date, periodId, reload])

  if (!can('teaching:scope:read')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Scoped timetable access is not assigned to your role.</p></Card>
  }

  const courseById = new Map(courses.map((course) => [course.id, course]))
  const programmeById = new Map(programmes.map((programme) => [programme.id, programme]))
  const offeringById = new Map(offerings.map((offering) => [offering.id, offering]))
  const staffById = new Map(staff.map((person) => [person.id, `${person.firstName} ${person.lastName}`.trim()]))
  const query = search.trim().toLowerCase()
  const filteredSessions = sessions.filter((session) => {
    const offering = offeringById.get(session.offeringId)
    const course = offering ? courseById.get(offering.courseUnitId) : undefined
    const programme = offering ? programmeById.get(offering.programmeId) : undefined
    const lecturer = session.lecturerId ? staffById.get(session.lecturerId) ?? session.lecturerId : 'Unassigned'
    return (!query || `${course?.code ?? ''} ${course?.title ?? ''} ${programme?.name ?? ''} ${lecturer} ${session.status}`.toLowerCase().includes(query))
      && (sessionStatusFilter === 'ALL' || session.status === sessionStatusFilter)
  })
  const filteredWorkloads = workloads.filter((row) =>
    !query || `${staffById.get(row.lecturerId) ?? row.lecturerId} ${row.allocationStatus}`.toLowerCase().includes(query))
  const visibleSessions = filteredSessions.slice(sessionPage * pageSize, (sessionPage + 1) * pageSize)
  const visibleWorkloads = filteredWorkloads.slice(workloadPage * pageSize, (workloadPage + 1) * pageSize)
  const clearFilters = () => {
    setSearch('')
    setSessionStatusFilter('ALL')
    setSessionPage(0)
    setWorkloadPage(0)
  }
  const exportScopedData = (format: 'csv' | 'json') => {
    const records = [
      ...filteredSessions.map((session) => {
        const offering = offeringById.get(session.offeringId)
        const course = offering ? courseById.get(offering.courseUnitId) : undefined
        const programme = offering ? programmeById.get(offering.programmeId) : undefined
        return {
          recordType: 'SESSION',
          date,
          lecturer: session.lecturerId ? staffById.get(session.lecturerId) ?? session.lecturerId : 'Unassigned',
          course: course ? `${course.code} · ${course.title}` : 'Course offering',
          programme: programme?.name ?? '',
          details: `${session.startsAt}–${session.endsAt}`,
          status: session.status,
          scheduledHours: '',
          contractualHours: '',
        }
      }),
      ...filteredWorkloads.map((row) => ({
        recordType: 'WORKLOAD',
        date,
        lecturer: staffById.get(row.lecturerId) ?? row.lecturerId,
        course: '',
        programme: '',
        details: row.allocationStatus,
        status: row.allocationStatus,
        scheduledHours: row.scheduledContactHours,
        contractualHours: row.contractualHours ?? '',
      })),
    ]
    if (format === 'json') {
      downloadJson('scoped-workload.json', records)
      return
    }
    downloadCsv('scoped-workload.csv', ['Record type', 'Date', 'Lecturer', 'Course', 'Programme', 'Details', 'Status', 'Scheduled hours', 'Contractual hours'],
      records.map((record) => [record.recordType, record.date, record.lecturer, record.course, record.programme, record.details, record.status, record.scheduledHours, record.contractualHours]))
  }

  return <div className="module-page-content">
    <div className="staff-directory-controls academic-module-toolbar workload-controls">
      <div className="academic-list-filters">
        <ToolbarSearch value={search} onChange={(value) => { setSearch(value); setSessionPage(0); setWorkloadPage(0) }}
          placeholder="Search lecturer, course, or programme" ariaLabel="Search scoped timetable and workload" />
        <label className="live-field"><span>Academic period</span><select value={periodId} onChange={(event) => {
          setPeriodId(event.target.value)
          setSessionPage(0)
          setWorkloadPage(0)
        }}>
        {periods.map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester.replace(/_/g, ' ')}</option>)}
        </select></label>
        <label className="live-field"><span>Session date</span><input type="date" value={date} onChange={(event) => {
          setDate(event.target.value)
          setSessionPage(0)
        }} /></label>
        <label className="live-field"><span>Session status</span><select value={sessionStatusFilter} onChange={(event) => {
          setSessionStatusFilter(event.target.value)
          setSessionPage(0)
        }}>
          <option value="ALL">All statuses</option>
          <option value="SCHEDULED">Scheduled</option>
          <option value="COMPLETED">Completed</option>
          <option value="CANCELLED">Cancelled</option>
        </select></label>
        {(search || sessionStatusFilter !== 'ALL') && <Button type="button" variant="ghost" size="sm" onClick={clearFilters}><X size={13} />Clear filters</Button>}
      </div>
      <div className="staff-directory-actions">
        <ExportMenu label="Export" disabled={loading || (!filteredSessions.length && !filteredWorkloads.length)} onExport={exportScopedData} />
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={() => setReload((current) => current + 1)}><RefreshCw size={14} />Refresh</Button>
      </div>
    </div>
    <p className="settings-footnote">Sessions and workload are limited to programmes in your active Dean or HOD appointment.</p>
    {error && <ErrorState title="Scoped teaching data unavailable" description={error} onRetry={() => setReload((current) => current + 1)} />}
    {error ? null : loading ? <TableSkeleton rows={5} columns={5} label="Loading scoped timetable and workload" /> : <>
      {filteredSessions.length === 0
        ? <EmptyState title={sessions.length ? 'No sessions match these filters' : 'No scoped sessions for this date'}
          description={sessions.length ? 'Try another search or status, or clear the current filters.' : 'Sessions scheduled within your academic leadership scope will appear here.'}
          actionLabel="Clear filters" onAction={sessions.length && (search || sessionStatusFilter !== 'ALL') ? clearFilters : undefined} icon={CalendarDays} />
        : <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Sessions on {date}</h4><p>{filteredSessions.length} matching · {sessions.length} total</p></div></div>
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Time</th><th>Course</th><th>Programme</th><th>Lecturer</th><th>Status</th></tr></thead>
            <tbody>{visibleSessions.map((session) => {
              const offering = offeringById.get(session.offeringId)
              const course = offering ? courseById.get(offering.courseUnitId) : undefined
              const programme = offering ? programmeById.get(offering.programmeId) : undefined
              return <tr key={session.id}><td>{session.startsAt}–{session.endsAt}</td>
                <td>{course ? `${course.code} · ${course.title}` : 'Course offering'}</td>
                <td>{programme?.name ?? 'Programme'}</td>
                <td>{session.lecturerId ? staffById.get(session.lecturerId) ?? maskDatabaseId(session.lecturerId) : 'Unassigned'}</td>
                <td><Badge tone={session.status === 'CANCELLED' ? 'danger' : 'info'}>{session.status.replace(/_/g, ' ')}</Badge></td></tr>
            })}</tbody></table></div>
          <TablePagination page={sessionPage} pageSize={pageSize} total={filteredSessions.length} pageSizeOptions={[10, 25, 50]}
            onPageChange={setSessionPage} onPageSizeChange={(size) => { setPageSize(size); setSessionPage(0); setWorkloadPage(0) }} label="Scoped sessions pages" />
        </Card>}
      {filteredWorkloads.length === 0
        ? <EmptyState title={workloads.length ? 'No workload matches this search' : 'No lecturer workload recorded'}
          description={workloads.length ? 'Try a different lecturer or allocation status.' : 'Lecturer workload in your active academic scope will appear here.'}
          actionLabel="Clear search" onAction={workloads.length && search ? clearFilters : undefined} icon={UsersRound} />
        : <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Lecturer workload</h4><p>{filteredWorkloads.length} matching · {workloads.length} total for this period</p></div></div>
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Lecturer</th><th>Scheduled hours</th><th>Contractual target</th><th>Allocation</th></tr></thead>
            <tbody>{visibleWorkloads.map((row) => <tr key={row.lecturerId}>
              <td>{staffById.get(row.lecturerId) ?? maskDatabaseId(row.lecturerId)}</td>
              <td>{row.scheduledContactHours.toFixed(2)}</td>
              <td>{row.contractualHours == null ? 'Not set' : row.contractualHours.toFixed(2)}</td>
              <td><Badge tone={row.allocationStatus === 'OVER_ALLOCATED' ? 'warning' : row.allocationStatus === 'UNDER_ALLOCATED' ? 'info' : 'success'}>{row.allocationStatus.replace(/_/g, ' ')}</Badge></td>
            </tr>)}</tbody></table></div>
          <TablePagination page={workloadPage} pageSize={pageSize} total={filteredWorkloads.length} pageSizeOptions={[10, 25, 50]}
            onPageChange={setWorkloadPage} onPageSizeChange={(size) => { setPageSize(size); setSessionPage(0); setWorkloadPage(0) }} label="Scoped workload pages" />
        </Card>}
    </>}
  </div>
}

export function LiveTimetabling({ path }: { path: string }) {
  const { can } = useAppContext()
  const canAssignLecturers = can('teaching:assignment:manage')
  const pathPage = path.split('/').pop()
  const isSchedules = pathPage === 'schedules'
  const isVenues = pathPage === 'venues'
  const isLecturerAllocation = pathPage === 'lecturer-allocation'
  const isConflicts = pathPage === 'conflicts'
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [rooms, setRooms] = useState<ApiRoom[]>([])
  const [periods, setPeriods] = useState<Awaited<ReturnType<typeof admissionsApi.academicPeriods>>>([])
  const [offerings, setOfferings] = useState<ApiOffering[]>([])
  const [courses, setCourses] = useState<Awaited<ReturnType<typeof admissionsApi.academicCourses>>>([])
  const [programmes, setProgrammes] = useState<Awaited<ReturnType<typeof admissionsApi.academicProgrammes>>>([])
  const [sessions, setSessions] = useState<ApiTeachingSession[]>([])
  const [date, setDate] = useState(new Date().toISOString().slice(0, 10))
  const [refreshKey, setRefreshKey] = useState(0)
  const [staff, setStaff] = useState<Awaited<ReturnType<typeof admissionsApi.staff>>['content']>([])
  const [roomUtils, setRoomUtils] = useState<Array<{ roomId: string; roomCode: string; capacity: number; scheduledSessions: number; scheduledSeats: number; registeredStudentSeats: number; seatUtilizationPercent: number }>>([])
  const [workloads, setWorkloads] = useState<Array<{ lecturerId: string; scheduledContactHours: number; contractualHours: number | null; allocationStatus: string }>>([])
  const [activePeriodId, setActivePeriodId] = useState('')
  const [dialog, setDialog] = useState<'room' | 'bulk-rooms' | 'session' | 'build-timetable' | 'add-period' | 'lecturer' | null>(null)
  const [scheduleViewMode, setScheduleViewMode] = useState<'table' | 'grid'>('grid')
  const [bulkWingPrefix, setBulkWingPrefix] = useState('')
  const [bulkSeparator, setBulkSeparator] = useState('')
  const [bulkStart, setBulkStart] = useState(1)
  const [bulkEnd, setBulkEnd] = useState(50)
  const [bulkZeroPad, setBulkZeroPad] = useState(0)
  const [listQuery, setListQuery] = useState('')
  const [roomStatusFilter, setRoomStatusFilter] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL')
  const [sessionTypeFilter, setSessionTypeFilter] = useState<'ALL' | ApiTeachingSession['sessionType']>('ALL')
  const [sessionStatusFilter, setSessionStatusFilter] = useState<'ALL' | ApiTeachingSession['status']>('ALL')
  const [sessionRoomFilter, setSessionRoomFilter] = useState('')
  const [conflictsOnly, setConflictsOnly] = useState(false)
  const [programmeFilter, setProgrammeFilter] = useState('')
  const [allocationFilter, setAllocationFilter] = useState<'ALL' | 'ASSIGNED' | 'UNASSIGNED'>('ALL')
  const [sortKey, setSortKey] = useState('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)

  useEffect(() => {
    setListQuery('')
    setRoomStatusFilter('ALL')
    setSessionTypeFilter('ALL')
    setSessionStatusFilter('ALL')
    setSessionRoomFilter('')
    setConflictsOnly(false)
    setProgrammeFilter('')
    setAllocationFilter('ALL')
    setPage(0)
  }, [path])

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
        const needsOfferings = isSchedules || isLecturerAllocation || isConflicts || isVenues
        const [roomRows, periodRows, courseRows, programmeRows] = await Promise.all([
          isLecturerAllocation ? Promise.resolve([]) : admissionsApi.teachingRooms(),
          needsOfferings ? admissionsApi.academicPeriods() : Promise.resolve([]),
          needsOfferings ? admissionsApi.academicCourses() : Promise.resolve([]),
          needsOfferings ? admissionsApi.academicProgrammes() : Promise.resolve([]),
        ])
        if (!active) return
        setRooms(roomRows)
        setPeriods(periodRows)
        setCourses(courseRows)
        setProgrammes(programmeRows)
        const selected = activePeriodId || (periodRows.find((row) => row.active)?.id ?? periodRows[0]?.id ?? '')
        setActivePeriodId(selected)
        if (selected && needsOfferings) {
          const [offeringRows, utilRows, workloadRows] = await Promise.all([
            admissionsApi.teachingOfferings(selected),
            isVenues ? admissionsApi.roomUtilization(selected).catch(() => []) : Promise.resolve([]),
            isLecturerAllocation && can('timetabling.view') ? admissionsApi.lecturerWorkload(selected).catch(() => []) : Promise.resolve([]),
          ])
          if (!active) return
          setOfferings(offeringRows)
          setRoomUtils(utilRows)
          setWorkloads(workloadRows)
        }
        if (isLecturerAllocation || isSchedules || isConflicts) {
          const staffRows = await admissionsApi.staff('', 0, 100, isLecturerAllocation
            ? { employmentStatus: 'ACTIVE', roleName: 'LECTURER' }
            : undefined)
          if (!active) return
          setStaff(isLecturerAllocation
            ? staffRows.content.filter((row) => row.accountActive && row.emailVerified && row.roles.includes('LECTURER'))
            : staffRows.content)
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
  }, [activePeriodId, can, date, isConflicts, isLecturerAllocation, isSchedules, isVenues, path, refreshKey])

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

  const bulkCreateRooms = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      const res = await admissionsApi.bulkCreateTeachingRooms({
        wingPrefix: bulkWingPrefix.trim(),
        separator: bulkSeparator,
        startNumber: bulkStart,
        endNumber: bulkEnd,
        zeroPad: bulkZeroPad,
        namePrefix: String(form.get('namePrefix') || '').trim() || undefined,
        location: String(form.get('location') || '').trim() || undefined,
        capacity: Number(form.get('capacity')),
        active: true,
      })
      toast.success(`Created ${res.createdCount} room(s)${res.skippedCount > 0 ? ` (${res.skippedCount} existing skipped)` : ''}.`)
      setDialog(null)
      setRefreshKey((value) => value + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Bulk room generation failed') }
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

  const toggleSort = (key: string) => {
    if (sortKey === key) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key); setSortDirection('ascending') }
    setPage(0)
  }

  const normalizedQuery = listQuery.trim().toLowerCase()
  const filteredRooms = rooms.filter((room) =>
    (!normalizedQuery || `${room.name} ${room.code} ${room.location ?? ''}`.toLowerCase().includes(normalizedQuery)) &&
    (roomStatusFilter === 'ALL' || (roomStatusFilter === 'ACTIVE' ? room.active : !room.active)))
  const sortedRooms = sortTableRows(filteredRooms, (room) => sortKey === 'capacity' ? room.capacity : sortKey === 'location' ? (room.location ?? '') : room.name, sortDirection)
  const visibleRooms = sortedRooms.slice(page * pageSize, (page + 1) * pageSize)

  const conflictSessionIds = new Set<string>()
  for (let i = 0; i < sessions.length; i += 1) {
    for (let j = i + 1; j < sessions.length; j += 1) {
      const a = sessions[i]
      const b = sessions[j]
      if (a.status !== 'SCHEDULED' || b.status !== 'SCHEDULED') continue
      if (a.startsAt < b.endsAt && b.startsAt < a.endsAt) {
        if (a.roomId === b.roomId || (a.lecturerId && a.lecturerId === b.lecturerId)) {
          conflictSessionIds.add(a.id)
          conflictSessionIds.add(b.id)
        }
      }
    }
  }
  const filteredSessions = sessions.filter((row) => {
    const offeringLabel = offeringOptions.find((option) => option.value === row.offeringId)?.label ?? 'Offering'
    const roomLabel = rooms.find((room) => room.id === row.roomId)?.name ?? 'Room'
    if (normalizedQuery && !`${offeringLabel} ${roomLabel} ${row.sessionType} ${row.status}`.toLowerCase().includes(normalizedQuery)) return false
    if (sessionRoomFilter && row.roomId !== sessionRoomFilter) return false
    if (sessionTypeFilter !== 'ALL' && row.sessionType !== sessionTypeFilter) return false
    if (sessionStatusFilter !== 'ALL' && row.status !== sessionStatusFilter) return false
    if ((isConflicts && conflictsOnly) && !conflictSessionIds.has(row.id)) return false
    return true
  })
  const sortedSessions = sortTableRows(filteredSessions, (row) => sortKey === 'sessionType' ? row.sessionType : sortKey === 'status' ? row.status : row.startsAt, sortDirection)
  const visibleSessions = sortedSessions.slice(page * pageSize, (page + 1) * pageSize)

  const filteredOfferings = offerings.filter((row) => {
    const offeringLabel = offeringOptions.find((option) => option.value === row.id)?.label ?? 'Course offering'
    const programmeName = programmes.find((programme) => programme.id === row.programmeId)?.name ?? ''
    if (normalizedQuery && !`${offeringLabel} ${programmeName} ${row.cohort ?? ''}`.toLowerCase().includes(normalizedQuery)) return false
    if (programmeFilter && row.programmeId !== programmeFilter) return false
    if (allocationFilter === 'ASSIGNED' && !row.assignedStaffId) return false
    if (allocationFilter === 'UNASSIGNED' && row.assignedStaffId) return false
    return true
  })
  const sortedOfferings = sortTableRows(filteredOfferings, (row) => offeringOptions.find((option) => option.value === row.id)?.label ?? '', sortDirection)
  const visibleOfferings = sortedOfferings.slice(page * pageSize, (page + 1) * pageSize)

  const exportTimetablingData = (format: 'csv' | 'json') => {
    if (isVenues) {
      const records = sortedRooms.map((room) => ({
        code: room.code,
        name: room.name,
        location: room.location ?? '',
        capacity: room.capacity,
        status: room.active ? 'ACTIVE' : 'INACTIVE',
      }))
      if (format === 'json') downloadJson('teaching-venues.json', records)
      else downloadCsv('teaching-venues.csv', ['Code', 'Name', 'Location', 'Capacity', 'Status'],
        records.map((room) => [room.code, room.name, room.location, room.capacity, room.status]))
      return
    }
    if (isLecturerAllocation) {
      const records = sortedOfferings.map((row) => {
        const member = staff.find((item) => item.id === row.assignedStaffId)
        return {
          offering: offeringOptions.find((option) => option.value === row.id)?.label ?? 'Course offering',
          programme: programmes.find((programme) => programme.id === row.programmeId)?.name ?? '',
          cohort: row.cohort ?? '',
          lecturer: member ? `${member.firstName} ${member.lastName}`.trim()
            : row.assignedStaffId ? 'Assigned staff member' : 'Unassigned',
          status: row.active ? 'ACTIVE' : 'INACTIVE',
        }
      })
      if (format === 'json') downloadJson('lecturer-allocations.json', records)
      else downloadCsv('lecturer-allocations.csv', ['Offering', 'Programme', 'Cohort', 'Lecturer', 'Status'],
        records.map((row) => [row.offering, row.programme, row.cohort, row.lecturer, row.status]))
      return
    }
    const records = sortedSessions.map((session) => ({
      date: session.sessionDate,
      time: `${session.startsAt}–${session.endsAt}`,
      offering: offeringOptions.find((option) => option.value === session.offeringId)?.label ?? 'Course offering',
      room: rooms.find((room) => room.id === session.roomId)?.name ?? 'Room',
      type: session.sessionType,
      status: session.status,
      overlapping: conflictSessionIds.has(session.id),
    }))
    if (format === 'json') downloadJson('teaching-sessions.json', records)
    else downloadCsv('teaching-sessions.csv', ['Date', 'Time', 'Offering', 'Room', 'Type', 'Status', 'Overlapping'],
      records.map((row) => [row.date, row.time, row.offering, row.room, row.type, row.status, row.overlapping]))
  }

  const clearTimetablingFilters = () => {
    setListQuery('')
    setRoomStatusFilter('ALL')
    setSessionTypeFilter('ALL')
    setSessionStatusFilter('ALL')
    setSessionRoomFilter('')
    setConflictsOnly(false)
    setProgrammeFilter('')
    setAllocationFilter('ALL')
    setPage(0)
  }

  if (error) return <ErrorState title="Timetabling unavailable" description={error} onRetry={() => setRefreshKey((value) => value + 1)} />
  return <section className="live-academic-page">
    {isVenues && <div className="staff-directory-controls academic-module-toolbar timetabling-toolbar">
      <div className="academic-list-filters">
        <ToolbarSearch value={listQuery} onChange={(value) => { setListQuery(value); setPage(0) }}
          placeholder="Search room, code, or location" ariaLabel="Search teaching venues" />
        <label className="live-field"><span>Academic period</span><select value={activePeriodId} onChange={(event) => { setActivePeriodId(event.target.value); setPage(0) }}>
          {periods.map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester.replace(/_/g, ' ')}{period.active ? ' (Active)' : ''}</option>)}
        </select></label>
        <label className="live-field"><span>Status</span><select value={roomStatusFilter} onChange={(event) => {
          setRoomStatusFilter(event.target.value as typeof roomStatusFilter)
          setPage(0)
        }}><option value="ALL">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label>
      </div>
      <div className="staff-directory-actions">
        <ExportMenu label={`Export (${sortedRooms.length})`} disabled={loading || !sortedRooms.length} onExport={exportTimetablingData} />
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={() => setRefreshKey((value) => value + 1)}><RefreshCw size={14} />Refresh</Button>
        <Button type="button" size="sm" onClick={() => setDialog('room')}><MapPin size={14} />Add room</Button>
        <Button type="button" variant="outline" size="sm" onClick={() => setDialog('bulk-rooms')}><MapPin size={14} />Bulk generate</Button>
      </div>
    </div>}
    {(isSchedules || isConflicts) && <div className="staff-directory-controls academic-module-toolbar timetabling-toolbar">
      <div className="academic-list-filters">
        <ToolbarSearch value={listQuery} onChange={(value) => { setListQuery(value); setPage(0) }}
          placeholder="Search offering, room, or type" ariaLabel="Search teaching sessions" />
        <label className="live-field"><span>Academic period</span><select aria-label="Academic period" value={activePeriodId} onChange={(event) => { setActivePeriodId(event.target.value); setPage(0) }}>
          {periods.map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester.replace(/_/g, ' ')}{period.active ? ' (Active)' : ''}</option>)}
        </select></label>
        <label className="live-field"><span>Session date</span><input type="date" value={date} onChange={(event) => { setDate(event.target.value); setPage(0) }} /></label>
        <label className="live-field"><span>Room</span><select value={sessionRoomFilter} onChange={(event) => { setSessionRoomFilter(event.target.value); setPage(0) }}>
          <option value="">All rooms</option>{rooms.map((room) => <option key={room.id} value={room.id}>{room.name} ({room.code})</option>)}
        </select></label>
        <label className="live-field"><span>Type</span><select value={sessionTypeFilter} onChange={(event) => { setSessionTypeFilter(event.target.value as typeof sessionTypeFilter); setPage(0) }}>
          <option value="ALL">All types</option><option value="LECTURE">Lecture</option><option value="TUTORIAL">Tutorial</option><option value="LAB">Lab</option><option value="SEMINAR">Seminar</option>
        </select></label>
        <label className="live-field"><span>Status</span><select value={sessionStatusFilter} onChange={(event) => { setSessionStatusFilter(event.target.value as typeof sessionStatusFilter); setPage(0) }}>
          <option value="ALL">All statuses</option><option value="SCHEDULED">Scheduled</option><option value="COMPLETED">Completed</option><option value="CANCELLED">Cancelled</option>
        </select></label>
        {isConflicts && <label className="live-checkbox"><input type="checkbox" checked={conflictsOnly} onChange={(event) => { setConflictsOnly(event.target.checked); setPage(0) }} />Overlapping only</label>}
        {(listQuery || sessionRoomFilter || sessionTypeFilter !== 'ALL' || sessionStatusFilter !== 'ALL' || conflictsOnly) && <Button type="button" variant="ghost" size="sm" onClick={clearTimetablingFilters}><X size={13} />Clear filters</Button>}
      </div>
      <div className="staff-directory-actions">
        <ExportMenu label={`Export (${sortedSessions.length})`} disabled={loading || !sortedSessions.length} onExport={exportTimetablingData} />
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={() => setRefreshKey((value) => value + 1)}><RefreshCw size={14} />Refresh</Button>
        <Button type="button" size="sm" onClick={() => setDialog('build-timetable')}><CalendarDays size={14} />Build timetable</Button>
        <Button type="button" variant="outline" size="sm" onClick={() => setDialog('session')}><CalendarDays size={14} />Add session</Button>
        <Button type="button" variant="outline" size="sm" onClick={() => setDialog('add-period')}><CalendarDays size={14} />Add period</Button>
        {activePeriodId && !periods.find((period) => period.id === activePeriodId)?.active && (
          <Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.activateAcademicPeriod(activePeriodId).then(() => {
            toast.success('Academic period activated.')
            setRefreshKey((value) => value + 1)
          })}><CheckCircle2 size={14} />Set active</Button>
        )}
      </div>
    </div>}
    {isLecturerAllocation && <div className="staff-directory-controls academic-module-toolbar timetabling-toolbar">
      <div className="academic-list-filters">
        <ToolbarSearch value={listQuery} onChange={(value) => { setListQuery(value); setPage(0) }}
          placeholder="Search course, programme, or cohort" ariaLabel="Search lecturer allocations" />
        <label className="live-field"><span>Academic period</span><select value={activePeriodId} onChange={(event) => { setActivePeriodId(event.target.value); setPage(0) }}>
          {periods.map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester.replace(/_/g, ' ')}{period.active ? ' (Active)' : ''}</option>)}
        </select></label>
        <label className="live-field"><span>Programme</span><select value={programmeFilter} onChange={(event) => { setProgrammeFilter(event.target.value); setPage(0) }}>
          <option value="">All programmes</option>{programmes.map((programme) => <option key={programme.id} value={programme.id}>{programme.code} · {programme.name}</option>)}
        </select></label>
        <label className="live-field"><span>Assignment</span><select value={allocationFilter} onChange={(event) => { setAllocationFilter(event.target.value as typeof allocationFilter); setPage(0) }}>
          <option value="ALL">All offerings</option><option value="ASSIGNED">Assigned</option><option value="UNASSIGNED">Unassigned</option>
        </select></label>
        {(listQuery || programmeFilter || allocationFilter !== 'ALL') && <Button type="button" variant="ghost" size="sm" onClick={clearTimetablingFilters}><X size={13} />Clear filters</Button>}
      </div>
      <div className="staff-directory-actions">
        <ExportMenu label={`Export (${sortedOfferings.length})`} disabled={loading || !sortedOfferings.length} onExport={exportTimetablingData} />
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={() => setRefreshKey((value) => value + 1)}><RefreshCw size={14} />Refresh</Button>
        {canAssignLecturers && <Button type="button" size="sm" onClick={() => setDialog('lecturer')}><UserRound size={14} />Assign lecturer</Button>}
      </div>
    </div>}
    {isVenues && <>
      {dialog === 'room' && <ModalShell title="Add teaching room" description="Add a venue with a code, location, and seating capacity." icon={<MapPin size={20} />} onClose={() => setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={() => setDialog(null)}>Cancel</Button><Button type="submit" form="create-room-form">Create room</Button></>}>
        <form id="create-room-form" onSubmit={createRoom}><div className="live-form-grid">
          <label className="live-field"><span>Code</span><input name="code" required maxLength={24} /></label>
          <label className="live-field"><span>Name</span><input name="name" required maxLength={150} /></label>
          <label className="live-field"><span>Location</span><input name="location" maxLength={200} /></label>
          <label className="live-field"><span>Capacity</span><input name="capacity" type="number" min="1" required /></label>
        </div></form>
      </ModalShell>}
      {dialog === 'bulk-rooms' && (() => {
        const formatCode = (n: number) => {
          const num = bulkZeroPad > 0 ? String(n).padStart(bulkZeroPad, '0') : String(n)
          const p = bulkWingPrefix.trim()
          return p ? `${p}${bulkSeparator}${num}` : num
        }
        const count = bulkEnd >= bulkStart ? bulkEnd - bulkStart + 1 : 0
        const preview = count > 0
          ? [formatCode(bulkStart), count > 1 ? formatCode(bulkStart + 1) : null, count > 2 ? formatCode(bulkStart + 2) : null, count > 3 ? `… ${formatCode(bulkEnd)}` : null].filter(Boolean).join(', ')
          : 'Invalid range'
        return <ModalShell title="Bulk generate teaching rooms" description="Generate a numbered range of rooms (e.g. 1–1000 or Wing A1–A100) in one batch. Existing room codes are skipped automatically." icon={<MapPin size={20} />} onClose={() => setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={() => setDialog(null)}>Cancel</Button><Button type="submit" form="bulk-create-rooms-form" disabled={count < 1 || count > 2000}>Generate {count > 0 ? `${count} room(s)` : ''}</Button></>}>
          <form id="bulk-create-rooms-form" onSubmit={bulkCreateRooms}><div className="live-form-grid">
            <label className="live-field"><span>Wing / Prefix <small>(optional)</small></span><input value={bulkWingPrefix} onChange={(e) => setBulkWingPrefix(e.target.value)} maxLength={20} placeholder="e.g. A, B, LT (or blank)" /></label>
            <label className="live-field"><span>Separator</span><select value={bulkSeparator} onChange={(e) => setBulkSeparator(e.target.value)}><option value="">None (A1)</option><option value="-">Hyphen (A-1)</option><option value=" ">Space (A 1)</option></select></label>
            <label className="live-field"><span>Start number</span><input type="number" min={0} max={100000} required value={bulkStart} onChange={(e) => setBulkStart(Number(e.target.value))} /></label>
            <label className="live-field"><span>End number</span><input type="number" min={0} max={100000} required value={bulkEnd} onChange={(e) => setBulkEnd(Number(e.target.value))} /></label>
            <label className="live-field"><span>Zero-padding</span><select value={bulkZeroPad} onChange={(e) => setBulkZeroPad(Number(e.target.value))}><option value={0}>None (1, 2, 10)</option><option value={2}>2 digits (01, 02)</option><option value={3}>3 digits (001, 002)</option><option value={4}>4 digits (0001, 0002)</option></select></label>
            <label className="live-field"><span>Name prefix <small>(optional)</small></span><input name="namePrefix" maxLength={80} defaultValue="Room" placeholder="e.g. Room, Lab, Hall" /></label>
            <label className="live-field"><span>Location <small>(optional)</small></span><input name="location" maxLength={200} placeholder="e.g. Main Campus · Wing A" /></label>
            <label className="live-field"><span>Capacity</span><input name="capacity" type="number" min="1" required defaultValue={60} /></label>
            <div className="modal-form-wide"><small>Preview ({count} rooms, max 2,000 per batch): <strong>{preview}</strong></small></div>
          </div></form>
        </ModalShell>
      })()}
    </>
    }
    {loading ? <TableSkeleton rows={5} columns={5} label="Loading teaching operations" /> : <>
      {isVenues && (rooms.length === 0
        ? <EmptyState title="No teaching rooms configured" description="Add a room to start planning sessions and checking venue utilization."
          actionLabel="Add room" onAction={() => setDialog('room')} icon={MapPin} />
        : <Card className="live-table-card">
          <div className="live-form-heading"><strong>Teaching venues</strong><small>{sortedRooms.length} matching · {rooms.length} total</small></div>
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Room" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Location" sortKey="location" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Capacity" sortKey="capacity" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><th>Status</th></tr></thead><tbody>{visibleRooms.length === 0 ? <TableEmptyRow colSpan={4} message="No rooms match these filters." actionLabel="Clear filters" onAction={clearTimetablingFilters} /> : visibleRooms.map((room) => <tr key={room.id}><td><strong>{room.name}</strong><small>{room.code}</small></td><td>{room.location ?? '—'}</td><td>{room.capacity}</td><td><Badge tone={room.active ? 'success' : 'neutral'}>{room.active ? 'Active' : 'Inactive'}</Badge></td></tr>)}</tbody></table></div>
          {sortedRooms.length > 0 && <TablePagination page={page} pageSize={pageSize} total={sortedRooms.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Teaching venues pages" />}
        </Card>)}
      {isVenues && roomUtils.length > 0 && <Card className="live-table-card">
        <div className="live-form-heading"><strong>Room utilization analytics</strong><small>Scheduled vs registered seat occupancy for the active period</small></div>
        <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Room</th><th>Capacity</th><th>Sessions</th><th>Scheduled seats</th><th>Registered seats</th><th>Utilization</th></tr></thead><tbody>
          {roomUtils.map((u) => <tr key={u.roomId}><td><strong>{u.roomCode}</strong></td><td>{u.capacity}</td><td>{u.scheduledSessions}</td><td>{u.scheduledSeats}</td><td>{u.registeredStudentSeats}</td><td><Badge tone={u.seatUtilizationPercent > 90 ? 'warning' : 'success'}>{u.seatUtilizationPercent.toFixed(1)}%</Badge></td></tr>)}
        </tbody></table></div>
      </Card>}
      {(isSchedules || isConflicts) && <>
        {dialog === 'build-timetable' && <ModalShell title="Build clash-free timetable" description="Auto-schedule unscheduled offerings into available rooms and time slots for the selected period." icon={<CalendarDays size={20} />} onClose={() => setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={() => setDialog(null)}>Cancel</Button><Button type="submit" form="build-timetable-form">Build timetable</Button></>}>
          <form id="build-timetable-form" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.solveTimetable({
              academicPeriodId: String(form.get('academicPeriodId')),
              date: String(form.get('date')),
              startsAt: String(form.get('startsAt')),
              endsAt: String(form.get('endsAt')),
              sessionType: String(form.get('sessionType') || 'LECTURE'),
            }).then((res) => {
              toast.success(`Built ${res.createdSessions} session(s)${res.conflictOfferingIds.length ? ` (${res.conflictOfferingIds.length} skipped due to conflicts)` : ''}.`)
              setDate(String(form.get('date')))
              setDialog(null)
              setRefreshKey((v) => v + 1)
            }).catch((err) => toast.error(err instanceof Error ? err.message : 'Timetable build failed'))
          }}><div className="live-form-grid">
            <label className="live-field"><span>Academic period</span><select name="academicPeriodId" required defaultValue={activePeriodId}>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester}</option>)}</select></label>
            <label className="live-field"><span>Session date</span><input name="date" type="date" defaultValue={date} required /></label>
            <label className="live-field"><span>Starts at</span><input name="startsAt" type="time" defaultValue="08:00" required /></label>
            <label className="live-field"><span>Ends at</span><input name="endsAt" type="time" defaultValue="10:00" required /></label>
            <label className="live-field"><span>Session type</span><select name="sessionType" defaultValue="LECTURE"><option value="LECTURE">Lecture</option><option value="TUTORIAL">Tutorial</option><option value="LAB">Lab</option><option value="SEMINAR">Seminar</option></select></label>
          </div></form>
        </ModalShell>}
        {dialog === 'add-period' && <ModalShell title="Add academic period" description="Create a new semester or term period for timetabling and registration." icon={<CalendarDays size={20} />} onClose={() => setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={() => setDialog(null)}>Cancel</Button><Button type="submit" form="add-timetable-period-form">Create period</Button></>}>
          <form id="add-timetable-period-form" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.createAcademicPeriod({
              academicYear: String(form.get('academicYear')).trim(),
              semester: String(form.get('semester')) as 'SEMESTER_ONE' | 'SEMESTER_TWO' | 'SUMMER',
              startsOn: String(form.get('startsOn')),
              endsOn: String(form.get('endsOn')),
              active: form.get('active') === 'on',
            }).then((created) => {
              toast.success('Academic period created.')
              setActivePeriodId(created.id)
              setDialog(null)
              setRefreshKey((v) => v + 1)
            }).catch((err) => toast.error(err instanceof Error ? err.message : 'Could not create period'))
          }}><div className="live-form-grid">
            <label className="live-field"><span>Academic year</span><input name="academicYear" required placeholder="e.g. 2026/2027" defaultValue="2026/2027" /></label>
            <label className="live-field"><span>Semester</span><select name="semester" defaultValue="SEMESTER_ONE"><option value="SEMESTER_ONE">Semester 1</option><option value="SEMESTER_TWO">Semester 2</option><option value="SUMMER">Summer</option></select></label>
            <label className="live-field"><span>Starts on</span><input name="startsOn" type="date" required /></label>
            <label className="live-field"><span>Ends on</span><input name="endsOn" type="date" required /></label>
            <label className="live-checkbox"><input type="checkbox" name="active" defaultChecked /> Set as active period</label>
          </div></form>
        </ModalShell>}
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
      {(isSchedules || isConflicts) && (sortedSessions.length === 0
        ? <EmptyState title={sessions.length ? 'No sessions match these filters' : 'No sessions scheduled'}
          description={sessions.length ? 'Try another search, room, session type, or status.' : 'Build a timetable or add a session to populate this schedule.'}
          actionLabel="Clear filters" onAction={sessions.length ? clearTimetablingFilters : undefined} icon={CalendarDays} />
        : <Card className="live-table-card">
          <div className="live-form-heading">
            <div><strong>{isConflicts ? `Sessions to review (${conflictSessionIds.size} overlapping)` : 'Teaching timetable'}</strong><small>{sortedSessions.length} matching · {sessions.length} total</small></div>
            <div className="student-row-actions">
              <Button type="button" size="sm" variant={scheduleViewMode === 'grid' ? 'primary' : 'outline'} onClick={() => setScheduleViewMode('grid')}>Grid view</Button>
              <Button type="button" size="sm" variant={scheduleViewMode === 'table' ? 'primary' : 'outline'} onClick={() => setScheduleViewMode('table')}>Table view</Button>
            </div>
          </div>
          {isConflicts && <p>The server checks room and lecturer conflicts on submission. Detected time overlaps on {date}: {conflictSessionIds.size} session(s).</p>}
          {scheduleViewMode === 'grid' ? (() => {
          const slots = [...new Set(sortedSessions.map((s) => `${s.startsAt}–${s.endsAt}`))].sort()
          const activeRooms = rooms.filter((r) => sortedSessions.some((s) => s.roomId === r.id))
          if (slots.length === 0 || activeRooms.length === 0) {
            return <EmptyState title="Schedule grid unavailable" description="No visible rooms have sessions in this schedule. Review room assignments or switch to table view." icon={CalendarDays} />
          }
          return (
            <div className="table-responsive">
              <table className="data-table live-data-table">
                <thead><tr><th>Time slot</th>{activeRooms.map((r) => <th key={r.id}>{r.code} · {r.name}</th>)}</tr></thead>
                <tbody>
                  {slots.map((slot) => (
                    <tr key={slot}>
                      <td><strong>{slot}</strong></td>
                      {activeRooms.map((r) => {
                        const cellSessions = sortedSessions.filter((s) => `${s.startsAt}–${s.endsAt}` === slot && s.roomId === r.id)
                        return (
                          <td key={r.id}>
                            {cellSessions.length ? cellSessions.map((s) => (
                              <div key={s.id} style={{ padding: '6px 8px', borderRadius: 8, marginBottom: 4, background: conflictSessionIds.has(s.id) ? 'color-mix(in srgb, var(--warning) 14%, var(--surface))' : 'color-mix(in srgb, var(--primary) 8%, var(--surface))', border: '1px solid var(--border)' }}>
                                <strong style={{ display: 'block', fontSize: 11 }}>{offeringOptions.find((o) => o.value === s.offeringId)?.label ?? 'Offering'}</strong>
                                <small>{s.sessionType} · {s.status}{conflictSessionIds.has(s.id) ? ' · Overlap' : ''}</small>
                              </div>
                            )) : <span style={{ color: 'var(--muted)' }}>—</span>}
                          </td>
                        )
                      })}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )
        })() : (
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Offering</th><th>Room</th><SortableTableHeader label="Time" sortKey="startsAt" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Type" sortKey="sessionType" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /></tr></thead><tbody>{visibleSessions.length === 0 ? <TableEmptyRow colSpan={5} message="No sessions to show on this page." /> : visibleSessions.map((row) => <tr key={row.id}><td>{offeringOptions.find((option) => option.value === row.offeringId)?.label ?? 'Offering'}</td><td>{rooms.find((room) => room.id === row.roomId)?.name ?? 'Room'}</td><td>{row.startsAt}–{row.endsAt}</td><td>{row.sessionType}</td><td><Badge tone={conflictSessionIds.has(row.id) ? 'warning' : row.status === 'SCHEDULED' ? 'success' : 'neutral'}>{conflictSessionIds.has(row.id) ? `${row.status} · Overlap` : row.status}</Badge></td></tr>)}</tbody></table></div>
          )}
          {scheduleViewMode === 'table' && sortedSessions.length > 0 && <TablePagination page={page} pageSize={pageSize} total={sortedSessions.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Teaching session pages" />}
        </Card>)}
      {isLecturerAllocation && <>
        {dialog === 'lecturer' && <ModalShell title="Assign lecturer" description="Assign a staff member to a course offering for the active academic period." icon={<UserRound size={20} />} onClose={() => setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={() => setDialog(null)}>Cancel</Button><Button type="submit" form="assign-lecturer-form">Assign lecturer</Button></>}>
          <form id="assign-lecturer-form" onSubmit={assignLecturer}><div className="live-form-grid">
            <EntitySearchSelect label="Offering" name="offeringId" options={offeringOptions} required />
            <EntitySearchSelect label="Staff member" name="staffAccountId" options={staff.map((row) => ({ value: row.id, label: `${row.firstName} ${row.lastName}`, detail: row.employeeNumber }))} required />
          </div></form>
        </ModalShell>}
      </>}
      {isLecturerAllocation && (offerings.length === 0
        ? <EmptyState title="No course offerings for this period" description="Course offerings will appear here when they are available for the selected academic period."
          actionLabel="Refresh" onAction={() => setRefreshKey((value) => value + 1)} icon={UserRound} />
        : <Card className="live-table-card">
          <div className="live-form-heading"><strong>Current offering assignments</strong><small>{sortedOfferings.length} matching · {offerings.length} total ({offerings.filter((row) => !row.assignedStaffId).length} unassigned)</small></div>
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Offering" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><th>Programme</th><th>Cohort</th><th>Assigned staff</th><th>Status</th></tr></thead><tbody>{visibleOfferings.length === 0 ? <TableEmptyRow colSpan={5} message="No offerings match these filters." actionLabel="Clear filters" onAction={clearTimetablingFilters} /> : visibleOfferings.map((row) => {
            const assignedStaff = staff.find((member) => member.id === row.assignedStaffId)
            return <tr key={row.id}><td>{offeringOptions.find((option) => option.value === row.id)?.label ?? 'Course offering'}</td><td>{programmes.find((programme) => programme.id === row.programmeId)?.name ?? 'Programme'}</td><td>{row.cohort ?? '—'}</td><td>{assignedStaff ? `${assignedStaff.firstName} ${assignedStaff.lastName}` : row.assignedStaffId ? 'Assigned staff member' : 'Unassigned'}</td><td><Badge tone={row.active ? 'success' : 'neutral'}>{row.active ? 'Active' : 'Inactive'}</Badge></td></tr>
          })}</tbody></table></div>
          {sortedOfferings.length > 0 && <TablePagination page={page} pageSize={pageSize} total={sortedOfferings.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Lecturer allocation pages" />}
        </Card>)}
      {isLecturerAllocation && offerings.length > 0 && (workloads.length === 0
        ? <EmptyState title="No workload records" description="Workload totals will appear after teaching sessions have been scheduled."
          actionLabel="Refresh" onAction={() => setRefreshKey((value) => value + 1)} icon={UsersRound} />
        : <Card className="live-table-card">
          <div className="live-form-heading"><strong>Lecturer workload vs contractual target</strong><small>Scheduled contact hours for the active period</small></div>
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Lecturer</th><th>Scheduled hours</th><th>Contractual target</th><th>Status</th><th>Action</th></tr></thead><tbody>
          {workloads.map((w) => {
            const member = staff.find((s) => s.id === w.lecturerId)
            return <tr key={w.lecturerId}>
              <td><strong>{member ? `${member.firstName} ${member.lastName}` : w.lecturerId}</strong></td>
              <td>{w.scheduledContactHours.toFixed(1)} hrs</td>
              <td>{w.contractualHours != null ? `${w.contractualHours} hrs` : 'Not set'}</td>
              <td><Badge tone={w.allocationStatus === 'OVERLOADED' ? 'danger' : w.allocationStatus === 'UNDERLOADED' ? 'warning' : 'success'}>{w.allocationStatus}</Badge></td>
              <td>{activePeriodId && <Button type="button" size="sm" variant="outline" onClick={() => {
                void promptInput({
                  title: 'Set contractual target hours',
                  label: 'Target contact hours per period',
                  defaultValue: String(w.contractualHours ?? 12),
                  confirmText: 'Save target',
                  tone: 'primary',
                }).then((input) => {
                  if (!input) return
                  const hours = Number(input)
                  if (!Number.isFinite(hours) || hours <= 0) {
                    toast.error('Enter a valid positive number of hours.')
                    return
                  }
                  void admissionsApi.setContractualWorkload({ academicPeriodId: activePeriodId, lecturerId: w.lecturerId, contractualHours: hours })
                    .then(() => { toast.success('Contractual workload updated.'); setRefreshKey((v) => v + 1) })
                    .catch((err) => toast.error(err instanceof Error ? err.message : 'Update failed'))
                })
              }}>Set target</Button>}</td>
            </tr>
          })}
          </tbody></table></div>
        </Card>)}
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
  const [correctionDecisionNote, setCorrectionDecisionNote] = useState('')
  const [listQuery, setListQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [pageNumber, setPageNumber] = useState(0)
  const [pageSize, setPageSize] = useState(10)

  useEffect(() => {
    setListQuery('')
    setStatusFilter(isCorrections ? 'PENDING' : 'ALL')
    setPageNumber(0)
  }, [isCorrections, path])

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
  const normalizedQuery = listQuery.trim().toLowerCase()
  const filteredRecords = records.filter((row) =>
    (!normalizedQuery || `${row.studentId} ${row.status}`.toLowerCase().includes(normalizedQuery)) &&
    (statusFilter === 'ALL' || row.status === statusFilter))
  const visibleRecords = filteredRecords.slice(pageNumber * pageSize, (pageNumber + 1) * pageSize)
  const alertRecords = records.filter((row) => (row.status === 'ABSENT' || row.status === 'LATE') &&
    (!normalizedQuery || `${row.studentId} ${row.status}`.toLowerCase().includes(normalizedQuery)) &&
    (statusFilter === 'ALL' || row.status === statusFilter))
  const visibleAlerts = alertRecords.slice(pageNumber * pageSize, (pageNumber + 1) * pageSize)
  const filteredCorrections = corrections.filter((row) =>
    (!normalizedQuery || `${row.attendanceRecordId} ${row.requestedStatus} ${row.reason} ${row.reviewNote ?? ''}`.toLowerCase().includes(normalizedQuery)) &&
    (statusFilter === 'ALL' || row.status === statusFilter))
  const visibleCorrections = filteredCorrections.slice(pageNumber * pageSize, (pageNumber + 1) * pageSize)
  const pendingCorrectionCount = corrections.filter((row) => row.status === 'PENDING').length
  if (error) return <ErrorState title="Attendance unavailable" description={error} onRetry={() => setRefreshKey((value) => value + 1)} />
  return <section className="live-academic-page">
    {!isCorrections && <Card className="live-form-card"><div className="live-form-heading"><strong>Select session date</strong></div><input type="date" value={date} onChange={(event) => { setDate(event.target.value); setSessionId('') }} /></Card>}
    {loading ? <TableSkeleton rows={5} columns={5} label="Loading attendance" /> : <>
      {isSessions && <Card className="live-form-card"><form onSubmit={record}><div className="live-form-heading"><strong>Record attendance</strong></div><div className="live-form-grid">
        <EntitySearchSelect label="Teaching session" name="sessionSelection" value={sessionId} options={sessionOptions} onChange={setSessionId} required />
        <StudentSearchSelect label="Student" name="studentId" required />
        <label className="live-field"><span>Status</span><select name="status"><option>PRESENT</option><option>ABSENT</option><option>EXCUSED</option><option>LATE</option></select></label>
      </div><Button type="submit">Save attendance</Button></form></Card>}
      {isSessions && <><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search register</span><input type="search" value={listQuery} onChange={(event) => { setListQuery(event.target.value); setPageNumber(0) }} placeholder="Student ID or status" /></label>
<label className="live-field"><span>Status</span><select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value); setPageNumber(0) }}><option value="ALL">All statuses</option><option value="PRESENT">Present</option><option value="ABSENT">Absent</option><option value="EXCUSED">Excused</option><option value="LATE">Late</option></select></label>
</div>
<EntitySearchSelect label="Teaching session" name="registerSession" value={sessionId} options={sessionOptions} onChange={(value) => { setSessionId(value); setPageNumber(0) }} />
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Session register</strong><small>{filteredRecords.length} matching · {records.length} total</small></div>
        <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Student</th><th>Status</th></tr></thead><tbody>{records.length === 0 ? <TableEmptyRow colSpan={2} message="No attendance records for this session." /> : visibleRecords.length === 0 ? <TableEmptyRow colSpan={2} message="No attendance records match these filters." actionLabel="Clear filters" onAction={() => { setListQuery(''); setStatusFilter('ALL'); setPageNumber(0) }} /> : visibleRecords.map((row) => <tr key={row.id}><td>{maskDatabaseId(row.studentId)}</td><td><Badge tone={row.status === 'PRESENT' || row.status === 'LATE' ? 'success' : 'warning'}>{row.status}</Badge></td></tr>)}</tbody></table></div>
        {filteredRecords.length > 0 && <TablePagination page={pageNumber} pageSize={pageSize} total={filteredRecords.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPageNumber} onPageSizeChange={(size) => { setPageSize(size); setPageNumber(0) }} label="Session register pages" />}
      </Card></>}
      {isAlerts && <><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search flagged students</span><input type="search" value={listQuery} onChange={(event) => { setListQuery(event.target.value); setPageNumber(0) }} placeholder="Student ID" /></label>
<label className="live-field"><span>Alert type</span><select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value); setPageNumber(0) }}><option value="ALL">Absent & Late</option><option value="ABSENT">Absent only</option><option value="LATE">Late only</option></select></label>
</div>
<EntitySearchSelect label="Teaching session" name="alertSession" value={sessionId} options={sessionOptions} onChange={(value) => { setSessionId(value); setPageNumber(0) }} />
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Absence and lateness follow-up</strong><small>{alertRecords.length} matching · {records.filter((row) => row.status === 'ABSENT' || row.status === 'LATE').length} flagged</small></div><p>Alerts are limited to absences and late arrivals in the selected session; cohort-level threshold alerts are not available from the current API.</p>
        <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Student</th><th>Status</th></tr></thead><tbody>{alertRecords.length === 0 ? <TableEmptyRow colSpan={2} message="No absences or late arrivals match these filters." /> : visibleAlerts.map((row) => <tr key={row.id}><td>{maskDatabaseId(row.studentId)}</td><td><Badge tone="warning">{row.status}</Badge></td></tr>)}</tbody></table></div>
        {alertRecords.length > 0 && <TablePagination page={pageNumber} pageSize={pageSize} total={alertRecords.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPageNumber} onPageSizeChange={(size) => { setPageSize(size); setPageNumber(0) }} label="Attendance alert pages" />}
      </Card></>}
      {isReports && <><div className="table-filter-row">
<EntitySearchSelect label="Teaching session" name="reportSession" value={sessionId} options={sessionOptions} onChange={setSessionId} />
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Attendance totals for selected session</strong></div><p>This report summarizes the selected session only; cross-course and period trend data is not available from the current API.</p><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Status</th><th>Students</th></tr></thead><tbody>{Object.entries(reportCounts).map(([status, count]) => <tr key={status}><td>{status}</td><td>{count}</td></tr>)}</tbody></table></div></Card></>}
      {isCorrections && <><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search corrections</span><input type="search" value={listQuery} onChange={(event) => { setListQuery(event.target.value); setPageNumber(0) }} placeholder="Record ID, reason, or note" /></label>
<label className="live-field"><span>Queue status</span><select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value); setPageNumber(0) }}><option value="ALL">All statuses ({corrections.length})</option><option value="PENDING">Pending ({pendingCorrectionCount})</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option></select></label>
</div>
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Attendance correction decisions</strong><small>{filteredCorrections.length} matching · {corrections.length} total ({pendingCorrectionCount} pending)</small></div>
        <label className="live-field decision-reason-form"><span>Decision reason (required)</span><textarea value={correctionDecisionNote} onChange={(event)=>setCorrectionDecisionNote(event.target.value)} maxLength={500} required placeholder="Explain approval or rejection and the next step"/></label><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Record</th><th>Requested status</th><th>Request reason</th><th>Outcome / review</th><th>Action</th></tr></thead><tbody>{corrections.length === 0 ? <TableEmptyRow colSpan={5} message="No attendance corrections." /> : visibleCorrections.length === 0 ? <TableEmptyRow colSpan={5} message="No corrections match these filters." actionLabel="Show all" onAction={() => { setListQuery(''); setStatusFilter('ALL'); setPageNumber(0) }} /> : visibleCorrections.map((row) => <tr key={row.id}><td>{maskDatabaseId(row.attendanceRecordId)}</td><td>{row.requestedStatus}</td><td>{row.reason}</td><td><Badge tone={row.status==='APPROVED'?'success':row.status==='REJECTED'?'warning':'neutral'}>{row.status}</Badge>{row.reviewedAt&&<small>{maskDatabaseId(row.reviewedBy ?? 'Reviewer')} · {new Date(row.reviewedAt).toLocaleString()}</small>}{row.reviewNote&&<small>{row.reviewNote}</small>}{row.status==='APPROVED'&&<small>Next: register updated.</small>}{row.status==='REJECTED'&&<small>Next: existing attendance remains unchanged.</small>}{row.status==='PENDING'&&<small>Next: awaiting decision.</small>}</td><td>{row.status==='PENDING'&&<><Button size="sm" onClick={() => void decide(row.id, true)}>Approve</Button>{' '}<Button size="sm" variant="outline" onClick={() => void decide(row.id, false)}>Reject</Button></>}</td></tr>)}</tbody></table></div>
        {filteredCorrections.length > 0 && <TablePagination page={pageNumber} pageSize={pageSize} total={filteredCorrections.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPageNumber} onPageSizeChange={(size) => { setPageSize(size); setPageNumber(0) }} label="Attendance correction pages" />}
      </Card></>}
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
  const [registerModalOpen, setRegisterModalOpen] = useState(false)
  const [registering, setRegistering] = useState(false)
  const [registrationAction, setRegistrationAction] = useState<{ type: 'approve' | 'drop'; registration: ApiCourseRegistration } | null>(null)
  const [registrationActionBusy, setRegistrationActionBusy] = useState(false)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [hasLoaded, setHasLoaded] = useState(false)
  const [regQuery, setRegQuery] = useState('')
  const [creditLoadQuery, setCreditLoadQuery] = useState('')
  const [creditLoadFilter, setCreditLoadFilter] = useState<'ALL' | 'WITHIN' | 'OVER' | 'REVIEW'>('ALL')
  const [regStatusFilter, setRegStatusFilter] = useState<'ALL' | 'REGISTERED' | 'PENDING_DROP' | 'DROPPED'>('ALL')
  const [regPage, setRegPage] = useState(0)
  const [regPageSize, setRegPageSize] = useState(10)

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
    setRegQuery('')
    setCreditLoadQuery('')
    setCreditLoadFilter('ALL')
    setRegStatusFilter(isApprovals ? 'PENDING_DROP' : 'ALL')
    setRegPage(0)
    void (async () => {
      try {
        const periodRows = await admissionsApi.academicPeriods()
        if (!active) return
        setPeriods(periodRows)
        const selected = periodRows.find((row) => row.active)?.id ?? periodRows[0]?.id ?? ''
        setPeriodId(selected)
        if (isCourseRegistration || isAddDrop || isApprovals || isCreditLoad) {
          const [courseRows, offeringRows, periodQueueRows] = await Promise.all([
            admissionsApi.academicCourses(),
            selected && isCourseRegistration ? admissionsApi.teachingOfferings(selected) : Promise.resolve([]),
            selected && (isAddDrop || isApprovals || isCreditLoad)
              ? admissionsApi.periodRegistrations(selected, isApprovals ? 'PENDING_DROP' : undefined)
              : Promise.resolve([]),
          ])
          if (!active) return
          setCourses(courseRows)
          setOfferings(offeringRows)
          if (isAddDrop || isApprovals || isCreditLoad) {
            setRegistrations(periodQueueRows)
            setHasLoaded(true)
          }
        }
      } catch (reason) {
        if (active) setError(reason instanceof Error ? reason.message : 'Registration data could not be loaded')
      } finally {
        if (active) setLoading(false)
      }
    })()
    return () => { active = false }
  }, [isAddDrop, isApprovals, isCourseRegistration, isCreditLoad, path])

  const register = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const targetStudentId = String(form.get('studentId'))
    setRegistering(true)
    try {
      await admissionsApi.registerCourse({
        studentId: targetStudentId,
        courseUnitId: String(form.get('courseUnitId')),
        academicPeriodId: periodId,
        offeringId: String(form.get('offeringId')).trim() || undefined,
      })
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'Registration failed')
      setRegistering(false)
      return
    }

    toast.success('Course registered')
    formElement.reset()
    setRegisterModalOpen(false)
    setStudentId(targetStudentId)
    setCourseUnitId('')
    setOfferingId('')
    setRegistrations([])
    setHasLoaded(false)
    try {
      setRegistrations(await admissionsApi.studentRegistrations(targetStudentId, periodId))
      setHasLoaded(true)
    } catch (reason) {
      toast.error(reason instanceof Error ? `Course registered, but registrations could not be refreshed: ${reason.message}` : 'Course registered, but registrations could not be refreshed.')
    } finally { setRegistering(false) }
  }
  const load = async (targetPeriodId = periodId, targetStudentId = studentId) => {
    if (!targetPeriodId) return
    setLoading(true)
    setError('')
    setHasLoaded(false)
    try {
      const nextRows = targetStudentId
        ? await admissionsApi.studentRegistrations(targetStudentId, targetPeriodId)
        : await admissionsApi.periodRegistrations(targetPeriodId, isApprovals ? 'PENDING_DROP' : undefined)
      setRegistrations(nextRows)
      setRegPage(0)
      setHasLoaded(true)
    }
    catch (reason) { setError(reason instanceof Error ? reason.message : 'Registrations could not be loaded') }
    finally { setLoading(false) }
  }
  const drop = async (id: string) => {
    try { await admissionsApi.requestCourseDrop(id); toast.success('Drop request submitted'); await load(); return true }
    catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Drop request failed'); return false }
  }
  const approveDrop = async (id: string) => {
    try { await admissionsApi.approveCourseDrop(id); toast.success('Course drop approved'); await load(); return true }
    catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Course drop could not be approved'); return false }
  }
  const confirmRegistrationAction = async () => {
    if (!registrationAction) return
    setRegistrationActionBusy(true)
    try {
      const completed = registrationAction.type === 'approve'
        ? await approveDrop(registrationAction.registration.id)
        : await drop(registrationAction.registration.id)
      if (completed) setRegistrationAction(null)
    } finally { setRegistrationActionBusy(false) }
  }

  const courseOptions = courses.map((row) => ({ value: row.id, label: `${row.code} — ${row.title}`, detail: `${row.creditUnits} credit units` }))
  const offeringOptions = offerings.filter((row) => !courseUnitId || row.courseUnitId === courseUnitId).map((row) => ({
    value: row.id,
    label: courses.find((course) => course.id === row.courseUnitId)?.code ?? 'Course offering',
    detail: [courses.find((course) => course.id === row.courseUnitId)?.title, row.cohort, `Capacity ${row.capacity}`].filter(Boolean).join(' · '),
  }))
  const courseName = (id: string) => {
    const found = courses.find((row) => row.id === id)
    return found ? `${found.code} — ${found.title}` : 'Course'
  }
  const periodName = (id: string) => periods.find((row) => row.id === id) ? `${periods.find((row) => row.id === id)?.academicYear} · ${periods.find((row) => row.id === id)?.semester.replace('_', ' ')}` : 'Academic period'
  const filteredRegistrations = registrations.filter((row) => {
    if (isApprovals && row.status !== 'PENDING_DROP') return false
    if (!isApprovals && regStatusFilter !== 'ALL' && row.status !== regStatusFilter) return false
    if (regQuery.trim() && !`${courseName(row.courseUnitId)} ${row.studentId} ${row.status}`.toLowerCase().includes(regQuery.trim().toLowerCase())) return false
    return true
  })
  const visibleRegistrations = filteredRegistrations.slice(regPage * regPageSize, (regPage + 1) * regPageSize)
  const courseCredits = new Map(courses.map((course): [string, number] => [course.id, course.creditUnits]))
  const creditLoadByStudent = new Map<string, { creditUnits: number; activeCourses: number; pendingDrops: number; unknownCredits: number }>()
  registrations.forEach((registration) => {
    if (registration.status !== 'REGISTERED' && registration.status !== 'PENDING_DROP') return
    const summary = creditLoadByStudent.get(registration.studentId) ?? { creditUnits: 0, activeCourses: 0, pendingDrops: 0, unknownCredits: 0 }
    summary.activeCourses += 1
    if (registration.status === 'PENDING_DROP') summary.pendingDrops += 1
    const credits = courseCredits.get(registration.courseUnitId)
    if (credits === undefined) summary.unknownCredits += 1
    else summary.creditUnits += credits
    creditLoadByStudent.set(registration.studentId, summary)
  })
  const creditLoadRows = Array.from(creditLoadByStudent, ([studentId, summary]) => ({
    studentId,
    ...summary,
    compliance: summary.creditUnits > 30 ? 'OVER' as const : summary.unknownCredits > 0 ? 'REVIEW' as const : 'WITHIN' as const,
  })).sort((left, right) => left.studentId.localeCompare(right.studentId))
  const filteredCreditLoadRows = creditLoadRows.filter((row) => {
    if (creditLoadFilter !== 'ALL' && row.compliance !== creditLoadFilter) return false
    return !creditLoadQuery.trim() || row.studentId.toLowerCase().includes(creditLoadQuery.trim().toLowerCase())
  })
  const visibleCreditLoadRows = filteredCreditLoadRows.slice(regPage * regPageSize, (regPage + 1) * regPageSize)
  const overCapCount = creditLoadRows.filter((row) => row.compliance === 'OVER').length
  const reviewCount = creditLoadRows.filter((row) => row.compliance === 'REVIEW').length
  const withinCapCount = creditLoadRows.filter((row) => row.compliance === 'WITHIN').length

  return <section className="live-academic-page">
    {error && <ErrorState title="Registration controls unavailable" description={error} />}
    {isCreditLoad && <>
      <div className="live-form-heading">
        <div><strong>Credit-load compliance</strong><small>Review active student registrations against the available 30-credit maximum.</small></div>
        <Badge tone="info">30-credit cap</Badge>
      </div>
      <div className="stats-grid">
        <KpiCard label="Students assessed" value={hasLoaded ? String(creditLoadRows.length) : '—'} detail={hasLoaded ? `Active in ${periodName(periodId)}` : error ? 'Report could not be loaded' : 'Loading period registrations'} icon={UsersRound} tone="blue" />
        <KpiCard label="Within cap" value={hasLoaded ? String(withinCapCount) : '—'} detail="Known credits at or below 30" icon={CheckCircle2} tone="teal" />
        <KpiCard label="Over cap" value={hasLoaded ? String(overCapCount) : '—'} detail="Known credits greater than 30" icon={CircleAlert} tone="amber" />
        <KpiCard label="Needs review" value={hasLoaded ? String(reviewCount) : '—'} detail="One or more course credit values unavailable" icon={CircleAlert} tone="purple" />
      </div>
      <Card className="live-form-card">
        <div className="live-form-grid">
          <label className="live-field"><span>Academic period</span><select value={periodId} onChange={(event) => {
            const nextPeriod = event.target.value
            setPeriodId(nextPeriod)
            setRegPage(0)
            void load(nextPeriod, '')
          }}><option value="" disabled>Select an academic period</option>{periods.map((row) => <option value={row.id} key={row.id}>{row.academicYear} · {row.semester.replace('_', ' ')}</option>)}</select></label>
          <label className="live-field"><span>Search student</span><span className="live-search"><Search size={15} aria-hidden="true" /><input type="search" value={creditLoadQuery} onChange={(event) => { setCreditLoadQuery(event.target.value); setRegPage(0) }} placeholder="Student ID" /></span></label>
          <label className="live-field"><span>Compliance status</span><select value={creditLoadFilter} onChange={(event) => { setCreditLoadFilter(event.target.value as typeof creditLoadFilter); setRegPage(0) }}><option value="ALL">All students</option><option value="WITHIN">Within cap</option><option value="OVER">Over cap</option><option value="REVIEW">Needs review</option></select></label>
          <div className="live-field"><span aria-hidden="true">&nbsp;</span><Button type="button" variant="outline" disabled={loading || !periodId} onClick={() => void load(periodId, '')}><RefreshCw size={14} /> Refresh report</Button></div>
        </div>
      </Card>
      <Card className="live-table-card">
        <div className="table-responsive"><table className="data-table live-data-table" aria-label="Credit-load compliance by student">
          <thead><tr><th>Student</th><th>Active courses</th><th>Known credit units</th><th>Compliance</th></tr></thead>
          <tbody>{loading || error || visibleCreditLoadRows.length === 0
            ? <TableEmptyRow colSpan={4} message={error ? 'Credit-load registrations could not be loaded.' : loading ? 'Loading credit-load report…' : !hasLoaded ? 'Select an academic period to load registrations.' : 'No students match this report filter.'} />
            : visibleCreditLoadRows.map((row) => <tr key={row.studentId}>
              <td>{maskDatabaseId(row.studentId)}</td>
              <td>{row.activeCourses}{row.pendingDrops > 0 && <small className="registration-credit-note">{row.pendingDrops} pending drop{row.pendingDrops === 1 ? '' : 's'} still count until approved</small>}</td>
              <td>{row.creditUnits}{row.unknownCredits > 0 && <small className="registration-credit-note">{row.unknownCredits} course{row.unknownCredits === 1 ? '' : 's'} missing credit data</small>}</td>
              <td><Badge tone={row.compliance === 'WITHIN' ? 'success' : row.compliance === 'OVER' ? 'danger' : 'warning'}>{row.compliance === 'WITHIN' ? 'Within cap' : row.compliance === 'OVER' ? 'Over 30 credits' : 'Needs review'}</Badge></td>
            </tr>)}
          </tbody>
        </table></div>
        {filteredCreditLoadRows.length > 0 && <TablePagination page={regPage} pageSize={regPageSize} total={filteredCreditLoadRows.length} pageSizeOptions={[10, 25, 50]} onPageChange={setRegPage} onPageSizeChange={(size) => { setRegPageSize(size); setRegPage(0) }} label="Credit-load report pages" />}
      </Card>
      <p className="settings-footnote">Pending drops remain in the active load until approved. Pending additions are excluded, and students with missing course credit data are marked for review. The 30-credit cap is the only limit exposed by the current registration data.</p>
    </>}
    {isCourseRegistration && <Card className="live-form-card">
      <div className="live-form-heading">
        <div><strong>Register a course</strong><small>Select the student, academic period, and course offering to create a registration.</small></div>
        <Button type="button" disabled={loading || !periodId} onClick={() => setRegisterModalOpen(true)}>Register course</Button>
      </div>
    </Card>}
    {isCourseRegistration && <Card className="live-form-card"><div className="live-form-heading"><strong>Existing registrations</strong></div><p>Load the selected student’s registrations for the chosen academic period.</p><Button variant="outline" disabled={loading || !studentId || !periodId} onClick={() => void load()}>Load registrations</Button></Card>}
    {(isAddDrop || isApprovals) && <>
      <Card className="live-form-card"><div className="live-form-heading"><strong>{isApprovals ? 'Pending drop queue' : 'Period registrations & drop requests'}</strong><small>{filteredRegistrations.length} matching · {registrations.length} loaded</small></div><div className="live-form-grid">
        <StudentSearchSelect key={path} label="Filter by student (optional)" name="studentId" onSelect={(student) => { const nextId = student?.id ?? ''; setStudentId(nextId); void load(periodId, nextId) }} />
        <label className="live-field"><span>Academic period</span><select value={periodId} onChange={(event) => { const nextPeriod = event.target.value; setPeriodId(nextPeriod); void load(nextPeriod, studentId) }}>{periods.map((row) => <option value={row.id} key={row.id}>{row.academicYear} · {row.semester}</option>)}</select></label>
        <label className="live-field"><span>Search</span><input type="search" value={regQuery} onChange={(event) => { setRegQuery(event.target.value); setRegPage(0) }} placeholder="Course code, title, or student ID" /></label>
        {!isApprovals && <label className="live-field"><span>Status</span><select value={regStatusFilter} onChange={(event) => { setRegStatusFilter(event.target.value as typeof regStatusFilter); setRegPage(0) }}><option value="ALL">All statuses</option><option value="REGISTERED">Registered</option><option value="PENDING_DROP">Pending drop</option><option value="DROPPED">Dropped</option></select></label>}
      </div><Button variant="outline" disabled={loading || !periodId} onClick={() => void load()}>Refresh {isApprovals ? 'drop queue' : 'registrations'}</Button></Card>
      <Card className="live-table-card"><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Course</th><th>Student</th><th>Period</th><th>Status</th><th>Action</th></tr></thead><tbody>
        {filteredRegistrations.length === 0
          ? <TableEmptyRow colSpan={5} message={loading ? 'Loading registration records…' : !hasLoaded ? 'Select an academic period to load records.' : isApprovals ? 'No pending course-drop approvals for this filter.' : 'No registrations match these filters.'} />
          : visibleRegistrations.map((row) => <tr key={row.id}>
            <td>{courseName(row.courseUnitId)}</td><td>{maskDatabaseId(row.studentId)}</td><td>{periodName(row.academicPeriodId)}</td><td><Badge tone={row.status === 'REGISTERED' ? 'success' : row.status === 'PENDING_DROP' ? 'warning' : 'neutral'}>{row.status}</Badge></td>
            <td>{isApprovals
              ? <Button size="sm" onClick={() => setRegistrationAction({ type: 'approve', registration: row })}>Approve drop</Button>
              : row.status === 'REGISTERED' && <Button size="sm" variant="outline" onClick={() => setRegistrationAction({ type: 'drop', registration: row })}>Request drop</Button>}</td>
          </tr>)}
      </tbody></table></div>
      {filteredRegistrations.length > 0 && <TablePagination page={regPage} pageSize={regPageSize} total={filteredRegistrations.length} pageSizeOptions={[10, 25, 50]} onPageChange={setRegPage} onPageSizeChange={(size) => { setRegPageSize(size); setRegPage(0) }} label="Registration queue pages" />}
      </Card>
    </>}
    {isCourseRegistration && <Card className="live-table-card">
      <div className="live-form-heading"><strong>Student registrations</strong><small>{filteredRegistrations.length} matching · {registrations.length} total</small></div>
      <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Course</th><th>Period</th><th>Status</th><th>Action</th></tr></thead><tbody>{filteredRegistrations.length === 0 ? <TableEmptyRow colSpan={4} message="No registered courses loaded." /> : visibleRegistrations.map((row) => <tr key={row.id}><td>{courseName(row.courseUnitId)}</td><td>{periodName(row.academicPeriodId)}</td><td><Badge tone={row.status === 'REGISTERED' ? 'success' : 'neutral'}>{row.status}</Badge></td><td>{row.status === 'REGISTERED' && <Button size="sm" variant="outline" onClick={() => setRegistrationAction({ type: 'drop', registration: row })}>Request drop</Button>}</td></tr>)}</tbody></table></div>
      {filteredRegistrations.length > 0 && <TablePagination page={regPage} pageSize={regPageSize} total={filteredRegistrations.length} pageSizeOptions={[10, 25, 50]} onPageChange={setRegPage} onPageSizeChange={(size) => { setRegPageSize(size); setRegPage(0) }} label="Student registration pages" />}
    </Card>}
    {isCourseRegistration && registerModalOpen && <ModalShell
      title="Register a course"
      description="Select the student, academic period, and course offering to create a registration."
      icon={<CalendarDays size={20} />}
      onClose={() => { if (!registering) setRegisterModalOpen(false) }}
      footer={<>
        <Button type="button" variant="ghost" disabled={registering} onClick={() => setRegisterModalOpen(false)}>Cancel</Button>
        <Button type="submit" form="registration-register-course-form" loading={registering} disabled={loading || !periodId}>Register course</Button>
      </>}
    >
      <form id="registration-register-course-form" onSubmit={(event) => void register(event)}>
        <div className="live-form-grid">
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
        </div>
      </form>
    </ModalShell>}
    {registrationAction && <ModalShell
      title={registrationAction.type === 'approve' ? 'Approve course drop' : 'Request course drop'}
      description={registrationAction.type === 'approve' ? 'Confirm approval of this student course-drop request.' : 'Send this course-drop request for staff review.'}
      onClose={() => { if (!registrationActionBusy) setRegistrationAction(null) }}
      footer={<>
        <Button type="button" variant="ghost" disabled={registrationActionBusy} onClick={() => setRegistrationAction(null)}>Cancel</Button>
        <Button type="button" loading={registrationActionBusy} onClick={() => void confirmRegistrationAction()}>{registrationAction.type === 'approve' ? 'Approve drop' : 'Request drop'}</Button>
      </>}
    >
      <dl className="registration-action-details">
        <div><dt>Course</dt><dd>{courseName(registrationAction.registration.courseUnitId)}</dd></div>
        <div><dt>Student</dt><dd>{registrationAction.registration.studentId}</dd></div>
        <div><dt>Academic period</dt><dd>{periodName(registrationAction.registration.academicPeriodId)}</dd></div>
        <div><dt>Current status</dt><dd>{registrationAction.registration.status.replace(/_/g, ' ')}</dd></div>
      </dl>
    </ModalShell>}
  </section>
}
