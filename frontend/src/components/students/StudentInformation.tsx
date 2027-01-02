import { useEffect, useRef, useState, type ChangeEvent, type FormEvent, type ReactNode } from 'react'
import { ArrowRightLeft, BadgeCheck, Building2, CalendarDays, Check, CircleAlert, CircleCheck, CirclePause, ClipboardCheck, Download, Eye, FileText, Filter, GraduationCap, Mail, MapPin, Phone, Plus, Search, ShieldCheck, Upload, UserRound, UsersRound, X } from 'lucide-react'
import { AnimatePresence, motion } from 'framer-motion'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiAcademicProgramme, type ApiCampus, type ApiStudent, type ApiStudentDocument, type ApiStudentDocumentStatus, type ApiStudentLifecycleRequest, type ApiStudentProfile, type ApiStudentStatusHistory } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { type StudentProfileData, type StudentRecord } from '../../data'
import { downloadCsv } from '../../csv'
import { promptInput } from '../../lib/alerts'
import { maskDatabaseId } from '../../lib/formatters'
import { Badge, Button, Card, EmptyNotice, KpiCard, SortableTableHeader, TableEmptyRow, TablePagination, TableRowActions, TableSkeleton, ToolbarSearch, sortTableRows, type TableSortDirection } from '../shared/ui'
import { ModalShell, useModalAccessibility } from '../shared/ModuleWorkspace'
import { DocumentPreviewModal } from '../shared/DocumentPreviewModal'
import { ImportFilePicker, readFileTextWithProgress, type ImportProgress } from '../shared/ImportFilePicker'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'

type LifecycleSortKey = 'id' | 'studentName' | 'type' | 'status' | 'requestedAt'
type DocumentSortKey = 'name' | 'status' | 'uploadedAt'
const lifecycleSortKeys: LifecycleSortKey[] = ['id', 'studentName', 'type', 'requestedAt', 'status']
const documentSortKeys: DocumentSortKey[] = ['name', 'status', 'uploadedAt']
const lifecycleTypeLabels: Record<ApiStudentLifecycleRequest['type'], string> = {
  DEFERMENT: 'Deferment',
  LEAVE_OF_ABSENCE: 'Leave of absence',
  PROGRAMME_TRANSFER: 'Programme transfer',
  WITHDRAWAL: 'Withdrawal',
  REINSTATEMENT: 'Reinstatement',
  COMPLETION: 'Completion',
  GRADUATION: 'Graduation',
}

function isLifecycleSortKey(key: string): key is LifecycleSortKey { return lifecycleSortKeys.some((sortKey) => sortKey === key) }
function isDocumentSortKey(key: string): key is DocumentSortKey { return documentSortKeys.some((sortKey) => sortKey === key) }

export function StudentPlacementPage() {
  const { can } = useAppContext()
  const [students, setStudents] = useState<ApiStudent[]>([])
  const [programmes, setProgrammes] = useState<ApiAcademicProgramme[]>([])
  const [campuses, setCampuses] = useState<ApiCampus[]>([])
  const [search, setSearch] = useState('')
  const [searchTerm, setSearchTerm] = useState('')
  const [selectedPlacementIds, setSelectedPlacementIds] = useState<string[]>([])
  const [page, setPage] = useState(0)
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [catalogsLoading, setCatalogsLoading] = useState(true)
  const [error, setError] = useState('')
  const [catalogError, setCatalogError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [catalogReloadKey, setCatalogReloadKey] = useState(0)
  const [assignmentStudent, setAssignmentStudent] = useState<ApiStudent | null>(null)
  const [assignmentCampusId, setAssignmentCampusId] = useState('')
  const [savingAssignment, setSavingAssignment] = useState(false)
  const pageSize = 25

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setPage(0)
      setSearchTerm(search.trim())
    }, 250)
    return () => window.clearTimeout(timer)
  }, [search])

  useEffect(() => {
    setSelectedPlacementIds([])
  }, [page, searchTerm])

  useEffect(() => {
    if (!can('students.view')) {
      setCatalogsLoading(false)
      return
    }
    let active = true
    setCatalogsLoading(true)
    setCatalogError('')
    void Promise.allSettled([admissionsApi.academicProgrammes(), admissionsApi.campuses()])
      .then(([programmeResult, campusResult]) => {
        if (!active) return
        const failures: string[] = []
        if (programmeResult.status === 'fulfilled') setProgrammes(programmeResult.value)
        else failures.push(programmeResult.reason instanceof Error ? programmeResult.reason.message : 'Programme options could not be loaded.')
        if (campusResult.status === 'fulfilled') setCampuses(campusResult.value)
        else failures.push(campusResult.reason instanceof Error ? campusResult.reason.message : 'Campus options could not be loaded.')
        setCatalogError(failures.join(' '))
      })
      .finally(() => { if (active) setCatalogsLoading(false) })
    return () => { active = false }
  }, [can, catalogReloadKey])

  useEffect(() => {
    if (!can('students.view')) {
      setLoading(false)
      return
    }
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.students(searchTerm, '', page, pageSize, 'studentNumber,asc')
      .then((result) => {
        if (!active) return
        setStudents(result.content)
        setTotal(result.totalElements)
      })
      .catch((failure: unknown) => {
        if (!active) return
        setStudents([])
        setTotal(0)
        setError(failure instanceof Error ? failure.message : 'Student placement records could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, page, pageSize, reloadKey, searchTerm])

  if (!can('students.view')) return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to student placement and status workflows.</p></Card>

  const programmeById = new Map(programmes.map((programme) => [programme.id, programme]))
  const campusById = new Map(campuses.map((campus) => [campus.id, campus]))
  const activeCampuses = campuses.filter((campus) => campus.active)
  const assignedCount = students.filter((student) => student.campusId && campusById.has(student.campusId)).length
  const assignCampus = async () => {
    if (!assignmentStudent || !assignmentCampusId || savingAssignment) return
    setSavingAssignment(true)
    try {
      const updated = await admissionsApi.assignStudentCampus(assignmentStudent.id, assignmentCampusId)
      setStudents((current) => current.map((student) => student.id === updated.id ? updated : student))
      toast.success(`${assignmentStudent.firstName} ${assignmentStudent.lastName}'s campus assignment was saved.`)
      setAssignmentStudent(null)
    } catch (failure) {
      toast.error(failure instanceof Error ? failure.message : 'The campus assignment could not be saved.')
    } finally {
      setSavingAssignment(false)
    }
  }
  const selectedPlacements = students.filter((student) => selectedPlacementIds.includes(student.id))
  const allPlacementsSelected = students.length > 0 && students.every((student) => selectedPlacementIds.includes(student.id))
  const togglePlacementSelection = (id: string) => setSelectedPlacementIds((current) =>
    current.includes(id) ? current.filter((selectedId) => selectedId !== id) : [...current, id])
  const toggleAllPlacements = () => setSelectedPlacementIds(allPlacementsSelected
    ? [] : students.map((student) => student.id))
  const exportPlacements = (selectedOnly = false) => {
    const records = selectedOnly ? selectedPlacements : students
    downloadCsv('student-placement.csv', ['Student number', 'Name', 'Programme', 'Faculty / school', 'Campus', 'Admission year', 'Status'],
      records.map((student) => {
        const programme = programmeById.get(student.programmeId)
        const campus = student.campusId ? campusById.get(student.campusId) : null
        return [student.studentNumber, `${student.firstName} ${student.lastName}`, programme?.name ?? 'Programme unavailable',
          programme?.faculty ?? 'Academic unit unavailable', campus?.name ?? 'Not assigned', student.admissionYear,
          student.status.replace(/_/g, ' ')]
      }))
    toast.success(`${records.length} ${selectedOnly ? 'selected ' : ''}placement records from this page exported.`)
  }

  return <>
    <section className="stats-grid student-kpi-grid" aria-label="Student placement summary">
      <KpiCard label="Students" value={`${total}`} detail="Institution records matching this view" tone="blue" icon={UsersRound} />
      <KpiCard label="Campus assigned" value={`${assignedCount}`} detail={`On this page of ${students.length} records`} tone="teal" icon={MapPin} />
      <KpiCard label="Needs campus" value={`${students.length - assignedCount}`} detail={`On this page of ${students.length} records`} tone="amber" icon={CirclePause} />
    </section>

    <div className="staff-directory-controls">
      <ToolbarSearch value={search} onChange={setSearch} placeholder="Search student number or name" ariaLabel="Search placement records" />
      <div className="staff-directory-actions">
        <Button type="button" variant="outline" size="sm" exportFormat="csv" onClick={() => exportPlacements()} disabled={!students.length}><Download size={14} />Export this page</Button>
        <Button type="button" variant="outline" size="sm" onClick={() => setCatalogReloadKey((key) => key + 1)} disabled={catalogsLoading}>Refresh campus options</Button>
      </div>
    </div>
    {selectedPlacements.length > 0 && <div className="bulk-selection-toolbar" aria-live="polite">
      <span>{selectedPlacements.length} selected on this page</span>
      <Button type="button" variant="outline" size="sm" exportFormat="csv" onClick={() => exportPlacements(true)}><Download size={14} />Export selected</Button>
      <Button type="button" variant="ghost" size="sm" onClick={() => setSelectedPlacementIds([])}>Clear</Button>
    </div>}

    <Card className="module-table-card student-directory-card">
      <div className="table-card-head">
        <div className="module-title"><div className="module-title-icon module-icon-teal"><MapPin size={19} /></div><div><h4>Student placement</h4><p>{total} server records · showing {students.length} on this page</p></div></div>
        <span className="student-directory-hint">Programme changes require the lifecycle approval workflow</span>
      </div>
      {catalogError && <div className="application-error" role="alert">{catalogError}</div>}
      {error && <div className="application-error" role="alert">{error} <Button type="button" variant="outline" size="sm" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button></div>}
      {loading ? <TableSkeleton rows={5} columns={8} label="Loading student placement records" /> : <div className="table-responsive" role="region" aria-label="Student placement records" tabIndex={0}>
        <table className="data-table student-table">
          <caption className="visually-hidden">Student placement records</caption>
          <thead>
            <tr>
              <th scope="col" className="bulk-select-cell"><input type="checkbox" checked={allPlacementsSelected} onChange={toggleAllPlacements} aria-label="Select all students on this page" /></th><th scope="col">Student</th><th scope="col">Programme</th><th scope="col">Faculty / school</th>
              <th scope="col">Campus</th><th scope="col">Admission year</th><th scope="col">Status</th>
              <th scope="col" aria-label="Actions" />
            </tr>
          </thead>
          <tbody>
            {students.length > 0 ? students.map((student) => {
              const programme = programmeById.get(student.programmeId)
              const campus = student.campusId ? campusById.get(student.campusId) : null
              const name = `${student.firstName} ${student.lastName}`.trim()
              return <tr key={student.id}>
                <td className="bulk-select-cell"><input type="checkbox" checked={selectedPlacementIds.includes(student.id)} onChange={() => togglePlacementSelection(student.id)} aria-label={`Select ${name}`} /></td><td><div className="table-person"><span className="table-avatar table-avatar-photo">{name.split(' ').map((word) => word[0]).join('').slice(0, 2)}</span><div><strong>{name}</strong><small>{student.studentNumber}</small></div></div></td>
                <td>{programme?.name ?? 'Programme unavailable'}</td>
                <td>{programme?.faculty ?? 'Academic unit unavailable'}</td>
                <td>{campus ? `${campus.name}${campus.active ? '' : ' (inactive)'}` : student.campusId ? 'Campus unavailable' : 'Not assigned'}</td>
                <td>{student.admissionYear}</td>
                <td><StudentStatusBadge status={student.status.replace(/_/g, ' ').toLowerCase()} /></td>
                <td>{can('students.manage') && <Button type="button" size="sm" variant="outline" disabled={!activeCampuses.length || catalogsLoading}
                  onClick={() => { setAssignmentStudent(student); setAssignmentCampusId(student.campusId ?? '') }}>
                  <MapPin size={13} />Assign campus
                </Button>}</td>
              </tr>
            }) : !error && <TableEmptyRow colSpan={8} message="No placement records found." />}
          </tbody>
        </table>
      </div>
      }
      {total > 0 && <TablePagination page={page} pageSize={pageSize} total={total}
        onPageChange={setPage} label="Student placement pages" />}
      {!activeCampuses.length && !catalogsLoading && !catalogError && can('students.manage')
        && <p className="student-directory-hint">Create or activate a campus before assigning students.</p>}
    </Card>

    {assignmentStudent && <ModalShell title="Assign student campus"
      description={`Choose an active campus for ${assignmentStudent.firstName} ${assignmentStudent.lastName}. Programme and faculty placement remain governed by the academic lifecycle.`}
      onClose={() => setAssignmentStudent(null)}
      footer={<><Button variant="ghost" type="button" onClick={() => setAssignmentStudent(null)} disabled={savingAssignment}>Cancel</Button>
        <Button type="button" onClick={() => void assignCampus()} loading={savingAssignment} disabled={!assignmentCampusId || savingAssignment}>Save campus</Button></>}>
      <label className="modal-form-wide">Campus<select value={assignmentCampusId} onChange={(event) => setAssignmentCampusId(event.target.value)} required>
        <option value="" disabled>Select an active campus</option>
        {activeCampuses.map((campus) => <option key={campus.id} value={campus.id}>{campus.code} · {campus.name}</option>)}
      </select></label>
    </ModalShell>}
  </>
}

export function StudentLifecyclePage() {
  const { can } = useAppContext()
  const [search, setSearch] = useState('')
  const [sortKey, setSortKey] = useState<LifecycleSortKey>('requestedAt')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('descending')
  const [requests, setRequests] = useState<ApiStudentLifecycleRequest[]>([])
  const [selectedRequestIds, setSelectedRequestIds] = useState<string[]>([])
  const [programmes, setProgrammes] = useState<ApiAcademicProgramme[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const [requestModalOpen, setRequestModalOpen] = useState(false)
  const [requestSubmitting, setRequestSubmitting] = useState(false)
  const [profileModalOpen, setProfileModalOpen] = useState(false)
  const [profileStudentNumber, setProfileStudentNumber] = useState('')
  const [profile, setProfile] = useState<ApiStudentProfile | null>(null)
  const [history, setHistory] = useState<ApiStudentStatusHistory[]>([])
  const [profileLoading, setProfileLoading] = useState(false)
  const [profileSaving, setProfileSaving] = useState(false)
  const [requestType, setRequestType] = useState<ApiStudentLifecycleRequest['type']>('DEFERMENT')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void Promise.allSettled([admissionsApi.studentLifecycleRequests(), admissionsApi.academicProgrammes()])
      .then(([requestResult, programmeResult]) => {
        if (!active) return
        const failures: string[] = []
        if (requestResult.status === 'fulfilled') setRequests(requestResult.value)
        else failures.push(requestResult.reason instanceof Error ? requestResult.reason.message : 'Student lifecycle records could not be loaded.')
        if (programmeResult.status === 'fulfilled') setProgrammes(programmeResult.value.filter((programme) => programme.active))
        else failures.push(programmeResult.reason instanceof Error ? programmeResult.reason.message : 'Active programmes could not be loaded.')
        setError(failures.join(' '))
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [refreshKey])

  useEffect(() => {
    setSelectedRequestIds([])
  }, [search])

  const matchingCases = requests.filter((entry) => `${entry.id} ${entry.studentNumber} ${entry.studentName} ${entry.type} ${entry.status}`
    .toLowerCase().includes(search.trim().toLowerCase()))
  const filteredCases = sortTableRows(matchingCases,
    (entry) => sortKey === 'requestedAt' ? Date.parse(entry.requestedAt) : entry[sortKey], sortDirection)

  if (!can('students.view')) return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to lifecycle management and approvals.</p></Card>

  const refresh = () => setRefreshKey((current) => current + 1)
  const closeRequestModal = () => {
    setRequestModalOpen(false)
    setRequestType('DEFERMENT')
  }
  const closeProfileModal = () => {
    setProfileModalOpen(false)
    setProfileStudentNumber('')
    setProfile(null)
    setHistory([])
  }
  const createRequest = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const type = String(form.get('type')) as ApiStudentLifecycleRequest['type']
    setRequestSubmitting(true)
    try {
      await admissionsApi.createStudentLifecycleRequest({
        studentNumber: String(form.get('studentNumber')).trim(),
        type,
        targetProgrammeId: type === 'PROGRAMME_TRANSFER' ? String(form.get('targetProgrammeId')).trim() || undefined : undefined,
        effectiveOn: String(form.get('effectiveOn')),
        reason: String(form.get('reason')).trim(),
        idempotencyKey: crypto.randomUUID(),
      })
      toast.success('Lifecycle request submitted for approval.')
      formElement.reset()
      setRequestType('DEFERMENT')
      setRequestModalOpen(false)
      refresh()
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'Lifecycle request could not be submitted.')
    } finally {
      setRequestSubmitting(false)
    }
  }
  const decideRequest = async (id: string, approved: boolean) => {
    const decisionNote = await promptInput({
      title: approved ? 'Approve lifecycle request' : 'Reject lifecycle request',
      label: approved ? 'Decision note (optional)' : 'Reason for rejection',
      placeholder: approved ? 'Optional note for the student record' : 'Explain why this request is rejected',
      confirmText: approved ? 'Approve' : 'Reject',
      tone: approved ? 'primary' : 'danger',
      multiline: true,
    })
    if (decisionNote === null) return
    if (!approved && !decisionNote.trim()) {
      toast.error('A reason is required when rejecting a lifecycle request.')
      return
    }
    try {
      await admissionsApi.decideStudentLifecycleRequest(id, approved, decisionNote.trim())
      toast.success(approved ? 'Lifecycle request approved.' : 'Lifecycle request rejected.')
      refresh()
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'Lifecycle decision could not be saved.')
    }
  }
  const selectedCases = filteredCases.filter((entry) => selectedRequestIds.includes(entry.id))
  const allFilteredCasesSelected = filteredCases.length > 0
    && filteredCases.every((entry) => selectedRequestIds.includes(entry.id))
  const toggleRequestSelection = (id: string) => setSelectedRequestIds((current) =>
    current.includes(id) ? current.filter((selectedId) => selectedId !== id) : [...current, id])
  const toggleAllRequests = () => setSelectedRequestIds(allFilteredCasesSelected
    ? [] : filteredCases.map((entry) => entry.id))
  const exportCases = (selectedOnly = false) => {
    const records = selectedOnly ? selectedCases : filteredCases
    downloadCsv('student-lifecycle.csv', ['Case', 'Student number', 'Student', 'Type', 'Status', 'Effective date', 'Submitted', 'Reason', 'Decision'],
      records.map((entry) => [entry.id, entry.studentNumber, entry.studentName, entry.type, entry.status, entry.effectiveOn, entry.requestedAt, entry.reason, entry.decisionNote ?? '']))
    toast.success(`${records.length} ${selectedOnly ? 'selected ' : ''}lifecycle records exported as CSV.`)
  }
  const sortBy = (key: string) => {
    if (!isLifecycleSortKey(key)) return
    if (sortKey === key) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else {
      setSortKey(key)
      setSortDirection('ascending')
    }
  }
  const loadStudentProfile = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setProfileLoading(true)
    setProfile(null)
    setHistory([])
    try {
      const number = profileStudentNumber.trim().toLowerCase()
      const matches = await admissionsApi.students(profileStudentNumber.trim(), '', 0, 20, 'studentNumber,asc')
      const student = matches.content.find((entry) => entry.studentNumber.toLowerCase() === number)
      if (!student) throw new Error('Student number was not found.')
      const [profileRow, historyRows] = await Promise.all([
        admissionsApi.studentProfile(student.id),
        admissionsApi.studentStatusHistory(student.id),
      ])
      setProfile(profileRow)
      setHistory(historyRows)
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'Student profile could not be loaded.')
    } finally {
      setProfileLoading(false)
    }
  }
  const saveStudentProfile = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!profile) return
    const form = new FormData(event.currentTarget)
    const optional = (key: string) => String(form.get(key) ?? '').trim() || null
    setProfileSaving(true)
    try {
      const updated = await admissionsApi.updateStudentProfile(profile.studentId, {
        phone: optional('phone'),
        dateOfBirth: optional('dateOfBirth'),
        gender: optional('gender'),
        address: optional('address'),
        nextOfKinName: optional('nextOfKinName'),
        nextOfKinRelationship: optional('nextOfKinRelationship'),
        nextOfKinPhone: optional('nextOfKinPhone'),
        nextOfKinEmail: optional('nextOfKinEmail'),
      })
      setProfile(updated)
      toast.success('Student contact profile saved.')
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'Student profile could not be saved.')
    } finally {
      setProfileSaving(false)
    }
  }
  const today = new Date()
  const todayValue = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`
  const statusLabel = (status: ApiStudentLifecycleRequest['status']) => status.toLowerCase()

  return <>
    <section className="stats-grid student-kpi-grid" aria-label="Lifecycle summary">
      <KpiCard label="Open cases" value={`${requests.filter((item) => item.status === 'PENDING').length}`} detail="Awaiting decision" tone="blue" icon={ArrowRightLeft} />
      <KpiCard label="Approved" value={`${requests.filter((item) => item.status === 'APPROVED').length}`} detail="Applied to student records" tone="teal" icon={Check} />
      <KpiCard label="Rejected" value={`${requests.filter((item) => item.status === 'REJECTED').length}`} detail="Decision recorded" tone="amber" icon={CircleAlert} />
      <KpiCard label="Total cases" value={`${requests.length}`} detail="Institution lifecycle history" tone="purple" icon={CalendarDays} />
    </section>

    <div className="staff-directory-controls">
      <ToolbarSearch value={search} onChange={setSearch} placeholder="Search cases, students, type, or approver" ariaLabel="Search lifecycle cases" />
      <div className="staff-directory-actions">
        {can('students.manage') && <Button type="button" size="sm" onClick={() => { setRequestType('DEFERMENT'); setRequestModalOpen(true) }}><Plus size={14} />New lifecycle request</Button>}
        <Button type="button" variant="outline" size="sm" onClick={() => { setProfileStudentNumber(''); setProfile(null); setHistory([]); setProfileModalOpen(true) }}><UserRound size={14} />Student contact profile</Button>
        <Button type="button" variant="outline" size="sm" exportFormat="csv" onClick={() => exportCases()}><Download size={14} />Export CSV</Button>
      </div>
    </div>
    {selectedCases.length > 0 && <div className="bulk-selection-toolbar" aria-live="polite">
      <span>{selectedCases.length} selected</span>
      <Button type="button" variant="outline" size="sm" exportFormat="csv" onClick={() => exportCases(true)}><Download size={14} />Export selected</Button>
      <Button type="button" variant="ghost" size="sm" onClick={() => setSelectedRequestIds([])}>Clear</Button>
    </div>}

    <Card className="module-table-card student-directory-card">
      <div className="table-card-head">
        <div className="module-title"><div className="module-title-icon module-icon-teal"><ArrowRightLeft size={19} /></div><div><h4>Lifecycle requests</h4><p>{filteredCases.length} of {requests.length} requests</p></div></div>
        <span className="student-directory-hint">Tenant-scoped records</span>
      </div>
      {error && <div role="alert" className="application-error">{error} <Button type="button" variant="outline" size="sm" onClick={refresh}>Retry</Button></div>}
      {loading ? <TableSkeleton rows={5} columns={7} label="Loading lifecycle requests" /> :
      <div className="table-responsive" role="region" aria-label="Student lifecycle requests" tabIndex={0}>
        <table className="data-table student-table">
          <caption className="visually-hidden">Student lifecycle requests</caption>
          <thead>
            <tr><th scope="col" className="bulk-select-cell"><input type="checkbox" checked={allFilteredCasesSelected} onChange={toggleAllRequests} aria-label="Select all filtered lifecycle requests" /></th><SortableTableHeader label="Case" sortKey="id" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Student" sortKey="studentName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Type" sortKey="type" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Submitted" sortKey="requestedAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th scope="col">Reason / decision</th><th scope="col" aria-label="Actions" /></tr>
          </thead>
          <tbody>{filteredCases.length > 0 ? filteredCases.map((entry) => <tr key={entry.id}><td className="bulk-select-cell"><input type="checkbox" checked={selectedRequestIds.includes(entry.id)} onChange={() => toggleRequestSelection(entry.id)} aria-label={`Select lifecycle request ${maskDatabaseId(entry.id)}`} /></td><td className="reference-code">{maskDatabaseId(entry.id)}</td><td><strong>{entry.studentName}</strong><small>{entry.studentNumber}</small></td><td>{lifecycleTypeLabels[entry.type]}</td><td>{new Date(entry.requestedAt).toLocaleString()}</td><td><Badge tone={entry.status === 'APPROVED' ? 'success' : entry.status === 'REJECTED' ? 'warning' : 'info'}>{statusLabel(entry.status)}</Badge></td><td><strong>{entry.reason}</strong>{entry.targetProgrammeId&&<small>Target programme ID: {maskDatabaseId(entry.targetProgrammeId)}</small>}{entry.decisionNote&&<small>Decision: {entry.decisionNote}</small>}</td><td>{entry.status==='PENDING'&&can('students.lifecycle.approve')&&<TableRowActions actions={[
  { label: 'Approve lifecycle request', icon: Check, tone: 'success', onClick: () => void decideRequest(entry.id, true) },
  { label: 'Reject lifecycle request', icon: X, tone: 'danger', onClick: () => void decideRequest(entry.id, false) },
]} />}</td></tr>) : <TableEmptyRow colSpan={8} message="No lifecycle requests found." />}</tbody>
        </table>
      </div>
      }
    </Card>

    <AnimatePresence>
      {requestModalOpen && <ModalShell className="student-lifecycle-modal" title="New lifecycle request"
        description="Submit a student status or programme change for authorized review."
        icon={<ArrowRightLeft size={20} />} onClose={closeRequestModal}
        footer={<><Button type="button" variant="ghost" disabled={requestSubmitting} onClick={closeRequestModal}>Cancel</Button>
          <Button type="submit" form="student-lifecycle-request-form" loading={requestSubmitting} disabled={requestSubmitting || loading}><Check size={14} />Submit for approval</Button></>}>
        <form id="student-lifecycle-request-form" className="modal-form-grid" onSubmit={(event) => void createRequest(event)}>
          <label>Student number<input name="studentNumber" autoFocus maxLength={30} required /></label>
          <label>Request type<select name="type" required value={requestType} onChange={(event) => setRequestType(event.target.value as ApiStudentLifecycleRequest['type'])}>
            <option value="DEFERMENT">Deferment</option><option value="LEAVE_OF_ABSENCE">Leave of absence</option><option value="PROGRAMME_TRANSFER">Programme transfer</option>
            <option value="WITHDRAWAL">Withdrawal</option><option value="REINSTATEMENT">Reinstatement</option><option value="COMPLETION">Completion</option><option value="GRADUATION">Graduation</option>
          </select></label>
          {requestType === 'PROGRAMME_TRANSFER' && <label>Target programme<select name="targetProgrammeId" required defaultValue=""><option value="" disabled>Select programme</option>{programmes.map((programme) => <option value={programme.id} key={programme.id}>{programme.code} — {programme.name}</option>)}</select></label>}
          <label>Effective date<input name="effectiveOn" type="date" defaultValue={todayValue} max={todayValue} required /></label>
          <label className="modal-form-wide">Reason<textarea name="reason" maxLength={1000} rows={3} required /></label>
        </form>
      </ModalShell>}
      {profileModalOpen && <ModalShell className="student-lifecycle-modal" title="Student contact profile"
        description="Find a student to review their contact details and status history."
        icon={<UserRound size={20} />} onClose={closeProfileModal}
        footer={<><Button type="button" variant="ghost" disabled={profileLoading || profileSaving} onClick={closeProfileModal}>Close</Button>
          {profile && can('students.manage') && <Button type="submit" form="student-contact-profile-form" loading={profileSaving} disabled={profileSaving}><Check size={14} />Save contact profile</Button>}</>}>
        <form id="student-profile-lookup-form" className="student-lifecycle-profile-search" onSubmit={(event) => void loadStudentProfile(event)}>
          <label className="live-field"><span>Student number</span><input value={profileStudentNumber} onChange={(event) => { setProfileStudentNumber(event.target.value); setProfile(null); setHistory([]) }} autoFocus required maxLength={30} /></label>
          <Button type="submit" variant="outline" loading={profileLoading}><Search size={14} />Load profile</Button>
        </form>
        {profile && can('students.manage') && <form key={profile.studentId} id="student-contact-profile-form" className="modal-form-grid student-contact-profile-form" onSubmit={(event) => void saveStudentProfile(event)}>
          <label>Student<input value={`${profile.firstName} ${profile.lastName} · ${profile.studentNumber}`} readOnly /></label>
          <label>Institutional email<input value={profile.email} readOnly /></label>
          <label>Phone<PhoneNumberInput name="phone" defaultValue={profile.phone ?? ''} /></label>
          <label>Date of birth<input name="dateOfBirth" type="date" defaultValue={profile.dateOfBirth ?? ''} max={todayValue} /></label>
          <label>Gender<input name="gender" defaultValue={profile.gender ?? ''} maxLength={40} /></label>
          <label>Address<input name="address" defaultValue={profile.address ?? ''} maxLength={300} /></label>
          <label>Next of kin<input name="nextOfKinName" defaultValue={profile.nextOfKinName ?? ''} maxLength={250} /></label>
          <label>Relationship<input name="nextOfKinRelationship" defaultValue={profile.nextOfKinRelationship ?? ''} maxLength={40} /></label>
          <label>Next-of-kin phone<PhoneNumberInput name="nextOfKinPhone" defaultValue={profile.nextOfKinPhone ?? ''} /></label>
          <label>Next-of-kin email<input name="nextOfKinEmail" type="email" defaultValue={profile.nextOfKinEmail ?? ''} maxLength={180} /></label>
        </form>}
        {profile && <div className="student-profile-content"><section className="student-profile-section"><div className="student-section-heading"><CalendarDays size={16} /><h3>Status history</h3></div>{history.length ? <ol className="student-status-timeline">{history.map((entry) => <li key={entry.id}><span className="student-timeline-marker" /><div><div className="student-timeline-meta"><StudentStatusBadge status={entry.newStatus.replace(/_/g, ' ')} /><time>{new Date(entry.changedAt).toLocaleString()}</time></div><p>{entry.previousStatus && entry.previousStatus !== entry.newStatus ? `${entry.previousStatus} → ` : ''}{entry.newStatus}: {entry.reason}</p></div></li>)}</ol> : <EmptyNotice>No status history is available.</EmptyNotice>}</section></div>}
      </ModalShell>}
    </AnimatePresence>
  </>
}

export function StudentDocumentsPage() {
  const { can } = useAppContext()
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState<ApiStudentDocumentStatus | ''>('')
  const [sortKey, setSortKey] = useState<DocumentSortKey>('uploadedAt')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('descending')
  const [documents, setDocuments] = useState<ApiStudentDocument[]>([])
  const [total, setTotal] = useState(0)
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(25)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const [uploading, setUploading] = useState(false)
  const [uploadDialogOpen, setUploadDialogOpen] = useState(false)
  const [selected, setSelected] = useState<ApiStudentDocument | null>(null)
  const [selectedDocumentIds, setSelectedDocumentIds] = useState<string[]>([])
  const [preview, setPreview] = useState<{ fileName: string; contentType: string; file: Blob } | null>(null)

  useEffect(() => {
    if (!can('students.view')) {
      setLoading(false)
      return
    }
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.studentDocuments(search, statusFilter, page, pageSize,
      `${sortKey},${sortDirection === 'ascending' ? 'asc' : 'desc'}`)
      .then((result) => {
        if (!active) return
        setDocuments(result.content)
        setTotal(result.totalElements)
      })
      .catch((reason) => {
        if (!active) return
        setDocuments([])
        setTotal(0)
        setError(reason instanceof Error ? reason.message : 'Student documents could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, search, statusFilter, page, pageSize, sortKey, sortDirection, refreshKey])

  useEffect(() => {
    setSelectedDocumentIds([])
  }, [page, pageSize, refreshKey, search, sortDirection, sortKey, statusFilter])

  if (!can('students.view')) return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to document verification workflows.</p></Card>

  const refresh = () => setRefreshKey((current) => current + 1)
  const uploadDocument = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const file = form.get('file')
    if (!(file instanceof File) || file.size === 0) {
      toast.error('Choose a document file to upload.')
      return
    }
    if (file.size > 10_000_000) {
      toast.error('Documents must be no larger than 10 MB.')
      return
    }
    setUploading(true)
    try {
      await admissionsApi.uploadStudentDocument(
        String(form.get('studentNumber')).trim(),
        String(form.get('name')).trim(),
        file,
      )
      toast.success('Student document uploaded and added to the verification queue.')
      formElement.reset()
      setUploadDialogOpen(false)
      setPage(0)
      refresh()
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'The student document could not be uploaded.')
    } finally {
      setUploading(false)
    }
  }
  const reviewDocument = async (id: string, status: ApiStudentDocumentStatus, note: string) => {
    try {
      await admissionsApi.reviewStudentDocument(id, status, note)
      toast.success(status === 'VERIFIED' ? 'Student document verified.' : 'Student document rejected.')
      setSelected(null)
      refresh()
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'The student document review could not be saved.')
      throw reason
    }
  }
  const downloadDocument = async (document: ApiStudentDocument) => {
    try {
      const file = await admissionsApi.downloadStudentDocument(document.id)
      const url = URL.createObjectURL(file)
      const link = window.document.createElement('a')
      link.href = url
      link.download = document.fileName
      window.document.body.appendChild(link)
      link.click()
      link.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 0)
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'The student document could not be downloaded.')
    }
  }
  const previewDocument = async (document: ApiStudentDocument) => {
    try {
      const file = await admissionsApi.downloadStudentDocument(document.id)
      setPreview({ fileName: document.fileName, contentType: document.contentType, file })
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'The student document could not be previewed.')
    }
  }
  const selectedDocuments = documents.filter((item) => selectedDocumentIds.includes(item.id))
  const allDocumentsSelected = documents.length > 0
    && documents.every((item) => selectedDocumentIds.includes(item.id))
  const toggleDocumentSelection = (id: string) => setSelectedDocumentIds((current) =>
    current.includes(id) ? current.filter((selectedId) => selectedId !== id) : [...current, id])
  const toggleAllDocuments = () => setSelectedDocumentIds(allDocumentsSelected
    ? [] : documents.map((item) => item.id))
  const exportDocuments = (selectedOnly = false) => {
    const records = selectedOnly ? selectedDocuments : documents
    downloadCsv('student-documents.csv', ['Student number', 'Student', 'Document', 'File', 'Uploaded', 'Status', 'Review note'],
      records.map((item) => [item.studentNumber, item.studentName, item.name, item.fileName,
        item.uploadedAt, item.status, item.reviewNote ?? '']))
    toast.success(`${records.length} ${selectedOnly ? 'selected ' : ''}document records on this page exported as CSV.`)
  }
  const sortBy = (key: string) => {
    if (!isDocumentSortKey(key)) return
    if (sortKey === key) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else {
      setSortKey(key)
      setSortDirection(key === 'uploadedAt' ? 'descending' : 'ascending')
    }
    setPage(0)
  }

  return <div className="student-documents-page">
    <div className="staff-directory-controls">
      <ToolbarSearch value={search} onChange={setSearch} placeholder="Search student, document, or file" ariaLabel="Search documents" />
      <select className="live-field" value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value as ApiStudentDocumentStatus | ''); setPage(0) }} aria-label="Filter documents by status"><option value="">All statuses</option><option value="RECEIVED">Received</option><option value="VERIFIED">Verified</option><option value="REJECTED">Rejected</option></select>
      <div className="staff-directory-actions">
        <Button type="button" variant="outline" size="sm" disabled={loading || documents.length === 0}
          exportFormat="csv" onClick={() => exportDocuments()}><Download size={14} />Export CSV</Button>
        {can('students.manage') && <Button type="button" onClick={() => setUploadDialogOpen(true)}><Upload size={14} />Upload document</Button>}
      </div>
    </div>
    {selectedDocuments.length > 0 && <div className="bulk-selection-toolbar" aria-live="polite">
      <span>{selectedDocuments.length} selected on this page</span>
      <Button type="button" variant="outline" size="sm" exportFormat="csv" onClick={() => exportDocuments(true)}><Download size={14} />Export selected</Button>
      <Button type="button" variant="ghost" size="sm" onClick={() => setSelectedDocumentIds([])}>Clear</Button>
    </div>}

    <Card className="module-table-card student-directory-card">
      <div className="table-card-head">
        <div className="module-title"><div className="module-title-icon module-icon-teal"><FileText size={19} /></div><div><h4>Documents & verification</h4><p>{total} document records</p></div></div>
        <span className="student-directory-hint">Tenant-scoped verification queue</span>
      </div>
      {error && <div role="alert" className="application-error">{error} <Button type="button" variant="outline" size="sm" onClick={refresh}>Retry</Button></div>}
      {loading ? <TableSkeleton rows={5} columns={9} label="Loading student documents" /> :
      <div className="table-responsive" role="region" aria-label="Student documents" tabIndex={0}>
        <table className="data-table student-table">
          <caption className="visually-hidden">Student documents and verification status</caption>
          <thead>
            <tr><th scope="col" className="bulk-select-cell"><input type="checkbox" checked={allDocumentsSelected} onChange={toggleAllDocuments} aria-label="Select all student documents on this page" /></th><th scope="col">Student number</th><th scope="col">Student</th><SortableTableHeader label="Document" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th scope="col">File</th><SortableTableHeader label="Uploaded" sortKey="uploadedAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th scope="col">Review note</th><th scope="col" aria-label="Actions" /></tr>
          </thead>
          <tbody>{documents.length > 0 ? documents.map((item) => <tr key={item.id}>
            <td className="bulk-select-cell"><input type="checkbox" checked={selectedDocumentIds.includes(item.id)} onChange={() => toggleDocumentSelection(item.id)} aria-label={`Select ${item.name} for ${item.studentName}`} /></td><td className="reference-code">{item.studentNumber}</td><td>{item.studentName}</td><td>{item.name}</td><td>{item.fileName}</td>
            <td>{new Date(item.uploadedAt).toLocaleString()}</td>
            <td><Badge tone={item.status === 'VERIFIED' ? 'success' : item.status === 'REJECTED' ? 'warning' : 'info'}>{item.status.toLowerCase()}</Badge></td>
            <td>{item.reviewNote ?? '—'}</td>
            <td><TableRowActions actions={[
              { label: 'Preview document', icon: Eye, onClick: () => void previewDocument(item) },
              { label: 'Download document', icon: Download, onClick: () => void downloadDocument(item) },
              ...(item.status === 'RECEIVED' && can('students.documents.verify') ? [{ label: 'Review document', icon: ShieldCheck, tone: 'success' as const, onClick: () => setSelected(item) }] : []),
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={9} message="No student documents found." />}
          </tbody>
        </table>
      </div>
      }
      {total > 0 && <TablePagination page={page} pageSize={pageSize} total={total} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Student document pages" />}
    </Card>

    {preview && <DocumentPreviewModal title="Student document preview" fileName={preview.fileName}
      contentType={preview.contentType} file={preview.file} onClose={() => setPreview(null)} />}
    {selected && <StudentDocumentReviewModal document={selected} onClose={() => setSelected(null)} onReview={reviewDocument} />}
    {uploadDialogOpen && can('students.manage') && <StudentDocumentUploadModal
      uploading={uploading}
      onClose={() => { if (!uploading) setUploadDialogOpen(false) }}
      onSubmit={uploadDocument}
    />}
  </div>
}

function StudentDocumentUploadModal({ uploading, onClose, onSubmit }: {
  uploading: boolean
  onClose: () => void
  onSubmit: (event: FormEvent<HTMLFormElement>) => Promise<void>
}) {
  return <ModalShell className="student-document-upload-modal" title="Upload student document"
    description="Add a document to the institution's verification queue."
    onClose={onClose}
    footer={<><Button type="button" variant="ghost" disabled={uploading} onClick={onClose}>Cancel</Button>
      <Button type="submit" form="student-document-upload-form" loading={uploading}>
        <Upload size={14} />Upload document
      </Button></>}>
    <form id="student-document-upload-form" className="student-document-upload-form"
      onSubmit={(event) => void onSubmit(event)}>
      <label className="live-field"><span>Student number</span>
        <input name="studentNumber" autoFocus maxLength={30} required />
      </label>
      <label className="live-field"><span>Document name</span>
        <input name="name" maxLength={100} placeholder="e.g. Academic transcript" required />
      </label>
      <label className="live-field student-document-upload-file">
        <span>Document file</span>
        <input name="file" type="file" accept=".pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png" required />
        <small>PDF, JPG, JPEG, or PNG · Maximum 10 MB</small>
      </label>
    </form>
  </ModalShell>
}

function StudentDocumentReviewModal({ document, onClose, onReview }: {
  document: ApiStudentDocument
  onClose: () => void
  onReview: (id: string, status: ApiStudentDocumentStatus, note: string) => Promise<void>
}) {
  const [status, setStatus] = useState<ApiStudentDocumentStatus>('VERIFIED')
  const [saving, setSaving] = useState(false)
  const [note, setNote] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (status === 'REJECTED' && !note.trim()) {
      toast.error('A reason is required when rejecting a student document.')
      return
    }
    setSaving(true)
    try {
      await onReview(document.id, status, note.trim())
    } catch {
      return
    } finally {
      setSaving(false)
    }
  }
  return <ModalShell title="Review student document" description={`${document.studentName} · ${document.name}`} onClose={onClose} footer={<><Button variant="ghost" type="button" onClick={onClose}>Cancel</Button><Button type="submit" form="student-document-review-form" loading={saving}>Save review</Button></>}>
    <form className="modal-form-grid" id="student-document-review-form" onSubmit={(event) => void submit(event)}>
      <label>Decision<select value={status} onChange={(event) => setStatus(event.target.value as ApiStudentDocumentStatus)}><option value="VERIFIED">Verify</option><option value="REJECTED">Reject</option></select></label>
      <label className="modal-form-wide">Review note<textarea value={note} onChange={(event) => setNote(event.target.value)} maxLength={1000} rows={4} required={status === 'REJECTED'} /></label>
      <p className="modal-info modal-form-wide">Uploaded {new Date(document.uploadedAt).toLocaleString()} · {document.fileName}</p>
    </form>
  </ModalShell>
}

function StudentStatusBadge({ status }: { status: StudentRecord['status'] | string }) {
  const tone = status === 'Active' || status === 'Approved' ? 'success' : status === 'Graduating' || status === 'Verified' || status === 'In review' ? 'info' : status === 'On hold' || status === 'Rejected' ? 'warning' : 'neutral'
  return <Badge tone={tone}>{status}</Badge>
}

function DocumentStatus({ status }: { status: StudentProfileData['documents'][number]['status'] }) {
  const tone = status === 'Verified' ? 'success' : status === 'Received' ? 'info' : 'warning'
  const Icon = status === 'Verified' ? BadgeCheck : status === 'Received' ? Check : CircleAlert
  return <span className={`student-document-status student-document-status-${status.toLowerCase()}`}><Icon size={13} />{status}</span>
}