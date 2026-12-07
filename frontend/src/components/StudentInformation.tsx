import { useEffect, useRef, useState, type ChangeEvent, type FormEvent, type ReactNode } from 'react'
import { ArrowRightLeft, BadgeCheck, Building2, CalendarDays, Check, CircleAlert, CircleCheck, CirclePause, ClipboardCheck, Download, Eye, FileText, Filter, GraduationCap, Mail, MapPin, Phone, Plus, Search, ShieldCheck, Upload, UserRound, UsersRound, X } from 'lucide-react'
import { AnimatePresence, motion } from 'framer-motion'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiAcademicProgramme, type ApiCampus, type ApiStudent, type ApiStudentDocument, type ApiStudentDocumentStatus, type ApiStudentLifecycleRequest, type ApiStudentProfile, type ApiStudentStatusHistory } from '../admissions-api'
import { useAppContext } from '../app-context'
import { type StudentProfileData, type StudentRecord } from '../data'
import { readStudentProfiles, readStudentRecords, writeStudentRecords } from '../demo-store'
import { downloadCsv } from '../csv'
import { Badge, Button, Card, EmptyNotice, KpiCard, SortableTableHeader, TableEmptyRow, TablePagination, TableRowActions, TableSkeleton, sortTableRows, type TableSortDirection } from './ui'
import { ModalShell, useModalAccessibility } from './ModuleWorkspace'
import { DocumentPreviewModal } from './DocumentPreviewModal'
import { ImportFilePicker, readFileTextWithProgress, type ImportProgress } from './ImportFilePicker'

type ProfileTab = 'overview' | 'personal' | 'documents' | 'history'
const studentSortKeys: Array<keyof StudentRecord> = ['id', 'name', 'programme', 'year', 'status', 'balance', 'lastSeen']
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

function isStudentSortKey(key: string): key is keyof StudentRecord {
  return studentSortKeys.some((sortKey) => sortKey === key)
}
function isLifecycleSortKey(key: string): key is LifecycleSortKey { return lifecycleSortKeys.some((sortKey) => sortKey === key) }
function isDocumentSortKey(key: string): key is DocumentSortKey { return documentSortKeys.some((sortKey) => sortKey === key) }

function isStudentRecord(value: unknown): value is StudentRecord {
  if (!value || typeof value !== 'object') return false
  const record = value as Partial<StudentRecord>
  return typeof record.id === 'string'
    && typeof record.name === 'string'
    && typeof record.programme === 'string'
    && typeof record.year === 'string'
    && (record.status === 'Active' || record.status === 'On hold' || record.status === 'Graduating')
    && typeof record.balance === 'string'
    && typeof record.lastSeen === 'string'
}

function createPreviewProfile(student: StudentRecord): StudentProfileData {
  return {
    campus: 'Main campus',
    faculty: 'Pending faculty assignment',
    department: 'Pending department assignment',
    semester: 'Current academic period',
    intake: 'Imported record',
    email: '',
    phone: '',
    dateOfBirth: '',
    gender: 'Not specified',
    address: '',
    nextOfKin: { name: 'Not provided', relationship: 'Not provided', phone: '', email: '' },
    statusHistory: [{ date: new Date().toLocaleDateString(), status: student.status, detail: 'Student record imported into the frontend preview.' }],
    documents: [],
  }
}

function downloadStudentJson(filename: string, value: unknown) {
  const url = URL.createObjectURL(new Blob([JSON.stringify(value, null, 2)], { type: 'application/json' }))
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 0)
}

export function StudentInformation() {
  const { can } = useAppContext()
  const [records, setRecords] = useState(readStudentRecords)
  const [profiles, setProfiles] = useState(readStudentProfiles)
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('All statuses')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const [sortKey, setSortKey] = useState<keyof StudentRecord>('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const [selectedStudent, setSelectedStudent] = useState<StudentRecord | null>(null)
  const [statusActionStudent, setStatusActionStudent] = useState<StudentRecord | null>(null)
  const [selectedStudentIds, setSelectedStudentIds] = useState<string[]>([])
  const [bulkStatus, setBulkStatus] = useState<StudentRecord['status'] | ''>('')
  const [createOpen, setCreateOpen] = useState(false)
  const selectAllRef = useRef<HTMLInputElement>(null)
  const [importModalOpen, setImportModalOpen] = useState(false)
  const [importFile, setImportFile] = useState<File | null>(null)
  const [importing, setImporting] = useState(false)
  const [importProgress, setImportProgress] = useState<ImportProgress | null>(null)

  const normalizedSearch = search.trim().toLowerCase()
  const matchingRecords = records.filter((student) => {
    const matchesSearch = `${student.id} ${student.name} ${student.programme}`.toLowerCase().includes(normalizedSearch)
    return matchesSearch && (statusFilter === 'All statuses' || student.status === statusFilter)
  })
  const visibleRecords = sortTableRows(matchingRecords, (student) => student[sortKey], sortDirection)
  const pageCount = Math.max(1, Math.ceil(visibleRecords.length / pageSize))
  const currentPage = Math.min(page, pageCount - 1)
  const pageRecords = visibleRecords.slice(currentPage * pageSize, (currentPage + 1) * pageSize)
  const countForStatus = (status: StudentRecord['status']) => records.filter((student) => student.status === status).length
  const selectedVisibleStudents = visibleRecords.filter((student) => selectedStudentIds.includes(student.id))
  const allPageStudentsSelected = pageRecords.length > 0 && pageRecords.every((student) => selectedStudentIds.includes(student.id))
  useEffect(() => {
    const selectedOnPage = pageRecords.filter((student) => selectedStudentIds.includes(student.id)).length
    if (selectAllRef.current) selectAllRef.current.indeterminate = selectedOnPage > 0 && !allPageStudentsSelected
  }, [pageRecords, selectedStudentIds, allPageStudentsSelected])
  useEffect(() => setPage(0), [search, statusFilter])
  if (!can('students.view')) return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to student records. Switch the RBAC preview role or ask an administrator to grant access.</p></Card>

  const toggleStudentSelection = (studentId: string) => setSelectedStudentIds((current) => current.includes(studentId)
    ? current.filter((selectedId) => selectedId !== studentId)
    : [...current, studentId])
  const toggleAllVisibleStudents = () => {
    const pageIds = new Set(pageRecords.map((student) => student.id))
    setSelectedStudentIds((current) => allPageStudentsSelected
      ? current.filter((studentId) => !pageIds.has(studentId))
      : [...new Set([...current, ...pageIds])])
  }
  const sortBy = (key: string) => {
    if (!isStudentSortKey(key)) return
    if (sortKey === key) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else {
      setSortKey(key)
      setSortDirection('ascending')
    }
    setPage(0)
  }
  const exportStudents = (selectedOnly: boolean) => {
    const recordsToExport = selectedOnly ? selectedVisibleStudents : visibleRecords
    downloadStudentJson('student-directory.json', { exportedAt: new Date().toISOString(), students: recordsToExport })
    toast.success(`${recordsToExport.length} student records exported.`)
  }
  const exportStudentsCsv = (selectedOnly: boolean) => {
    const recordsToExport = selectedOnly ? selectedVisibleStudents : visibleRecords
    downloadCsv('student-directory.csv', ['Student ID', 'Name', 'Programme', 'Year', 'Status', 'Account balance', 'Last activity'],
      recordsToExport.map((student) => [student.id, student.name, student.programme, student.year, student.status, student.balance, student.lastSeen]))
    toast.success(`${recordsToExport.length} student records exported as CSV.`)
  }
  const applyBulkStatus = () => {
    if (!bulkStatus || selectedVisibleStudents.length === 0) return
    const ids = new Set(selectedVisibleStudents.map((student) => student.id))
    const nextRecords = records.map((student) => ids.has(student.id) ? { ...student, status: bulkStatus } : student)
    setRecords(nextRecords)
    writeStudentRecords(nextRecords, profiles)
    setSelectedStudentIds([])
    setBulkStatus('')
    toast.success(`${ids.size} student records updated in this preview.`)
  }
  const importStudents = async (file: File) => {
    if (!file) return
    setImporting(true)
    setImportProgress({ percentage: 0, label: 'Reading student records file' })
    try {
      if (file.size > 2_000_000) throw new Error('Import files must be smaller than 2 MB.')
      const contents = await readFileTextWithProgress(file, (percentage) => setImportProgress({
        percentage: percentage * 0.6,
        label: 'Reading student records file',
      }))
      const parsed = JSON.parse(contents) as { students?: unknown } | unknown[]
      setImportProgress({ percentage: 65, label: 'Validating student records' })
      const incoming = Array.isArray(parsed) ? parsed : (parsed as { students?: unknown }).students
      if (!Array.isArray(incoming) || !incoming.every(isStudentRecord)) throw new Error('Choose a JSON array of valid student records.')
      const existing = new Set(records.map((student) => student.id.toLowerCase()))
      const newRecords = (incoming as StudentRecord[]).filter((student) => !existing.has(student.id.toLowerCase()))
      const nextRecords = [...newRecords, ...records]
      setImportProgress({ percentage: 85, label: 'Saving student records', detail: `${newRecords.length} new record(s)` })
      const nextProfiles = { ...profiles }
      for (const student of newRecords) nextProfiles[student.id] ??= createPreviewProfile(student)
      writeStudentRecords(nextRecords, nextProfiles)
      setRecords(nextRecords)
      setProfiles(nextProfiles)
      toast.success(`${newRecords.length} student records imported; duplicate IDs were skipped.`)
      setImportProgress({ percentage: 100, label: 'Import complete' })
      setImportModalOpen(false)
      setImportFile(null)
      setImportProgress(null)
    } catch (caught) {
      setImportProgress(null)
      toast.error(caught instanceof Error ? caught.message : 'The student import file could not be read.')
    } finally {
      setImporting(false)
    }
  }
  const clearFilters = () => {
    setSearch('')
    setStatusFilter('All statuses')
  }

  const addStudent = (student: StudentRecord, profile: StudentProfileData) => {
    if (records.some((record) => record.id.toLowerCase() === student.id.toLowerCase())) {
      toast.error('That student ID is already in use.')
      return false
    }
    const nextRecords = [student, ...records]
    const nextProfiles = { ...profiles, [student.id]: profile }
    writeStudentRecords(nextRecords, nextProfiles)
    setRecords(nextRecords)
    setProfiles(nextProfiles)
    toast.success('Student record added to this preview.')
    setCreateOpen(false)
    return true
  }

  const exportSingleStudent = (student: StudentRecord) => {
    const profile = profiles[student.id] ?? createPreviewProfile(student)
    downloadStudentJson(`${student.id.toLowerCase().replace(/[^a-z0-9]+/g, '-') || 'student'}-profile.json`, {
      exportedAt: new Date().toISOString(),
      student,
      profile,
    })
    toast.success(`${student.name}'s record exported.`)
  }

  const updateStudentStatus = (student: StudentRecord, status: StudentRecord['status']) => {
    const nextRecords = records.map((record) => record.id === student.id ? { ...record, status } : record)
    writeStudentRecords(nextRecords, profiles)
    setRecords(nextRecords)
    toast.success(`${student.name} moved to ${status}.`)
    setStatusActionStudent(null)
  }

  return <>
    <section className="stats-grid student-kpi-grid" aria-label="Student record summary">
      <KpiCard label="Student records" value={`${records.length}`} detail="In this preview directory" tone="blue" icon={UsersRound} />
      <KpiCard label="Active" value={`${countForStatus('Active')}`} detail="Currently enrolled" tone="teal" icon={CircleCheck} />
      <KpiCard label="On hold" value={`${countForStatus('On hold')}`} detail="Require follow-up" tone="amber" icon={CirclePause} />
      <KpiCard label="Graduating" value={`${countForStatus('Graduating')}`} detail="In completion review" tone="purple" icon={GraduationCap} />
    </section>

    <div className="module-toolbar student-toolbar">
      <label className="toolbar-search"><Search size={16} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search name, student ID, or programme" aria-label="Search student records" /></label>
      <div className="toolbar-actions">
        <label className="student-status-filter"><Filter size={15} /><select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)} aria-label="Filter by student status"><option>All statuses</option><option>Active</option><option>On hold</option><option>Graduating</option></select></label>
        <Button type="button" variant="outline" size="sm" onClick={() => setImportModalOpen(true)}><Upload size={14} /> Import records</Button>
        <Button variant="outline" size="sm" exportFormat="csv" onClick={() => exportStudentsCsv(false)}><Download size={14} /> Export CSV</Button>
        <Button variant="outline" size="sm" exportFormat="json" onClick={() => exportStudents(false)}><Download size={14} /> Export JSON</Button>
        <Button size="sm" onClick={() => setCreateOpen(true)}><Plus size={15} /> Add student</Button>
      </div>
    </div>
    {selectedVisibleStudents.length > 0 && <div className="bulk-selection-toolbar" aria-live="polite"><span>{selectedVisibleStudents.length} students selected</span><label className="bulk-status-action"><span>Set status</span><select value={bulkStatus} onChange={(event) => setBulkStatus(event.target.value as StudentRecord['status'] | '')}><option value="">Choose status</option><option>Active</option><option>On hold</option><option>Graduating</option></select></label><Button type="button" variant="outline" size="sm" disabled={!bulkStatus} onClick={applyBulkStatus}><Check size={14} /> Apply</Button><Button type="button" variant="outline" size="sm" exportFormat="csv" onClick={() => exportStudentsCsv(true)}><Download size={14} /> Export selected CSV</Button><Button type="button" variant="outline" size="sm" exportFormat="json" onClick={() => exportStudents(true)}><Download size={14} /> Export selected JSON</Button><Button type="button" variant="ghost" size="sm" onClick={() => setSelectedStudentIds([])}><X size={14} /> Clear selection</Button></div>}

    {importModalOpen && <ModalShell title="Import preview student records" description="Download a JSON template and upload valid student records into this browser-local preview." onClose={() => { if (!importing) { setImportModalOpen(false); setImportFile(null); setImportProgress(null) } }} footer={<>
      <Button type="button" variant="ghost" disabled={importing} onClick={() => { setImportModalOpen(false); setImportFile(null); setImportProgress(null) }}>Cancel</Button>
      <Button type="button" disabled={!importFile || importing} loading={importing} onClick={() => importFile && void importStudents(importFile)}>Import records</Button>
    </>}>
      <ImportFilePicker accept="application/json,.json" file={importFile} onFileChange={file=>{setImportFile(file);setImportProgress(null)}}
        templateFileName="student-records-import-template.json" onDownloadTemplate={() => downloadStudentJson('student-records-import-template.json', {
          students: [{ id: '', name: '', programme: '', year: '', status: 'Active', balance: '', lastSeen: '' }],
        })} progress={importProgress} disabled={importing}/>
    </ModalShell>}

    <Card className="module-table-card student-directory-card">
      <div className="table-card-head">
        <div className="module-title"><div className="module-title-icon module-icon-teal"><UsersRound size={19} /></div><div><h2>Student directory</h2>        <p>{visibleRecords.length} of {records.length} student records</p></div></div>
        <span className="student-directory-hint">Select rows for bulk actions</span>
      </div>
      <div className="table-responsive" role="region" aria-label="Student directory records" tabIndex={0}><table className="data-table student-table">
        <caption className="visually-hidden">Student directory records</caption>
        <thead><tr><th scope="col" className="bulk-select-cell"><input ref={selectAllRef} type="checkbox" checked={allPageStudentsSelected} onChange={toggleAllVisibleStudents} aria-label={`Select all students on page ${currentPage + 1}`} /></th><SortableTableHeader label="Student" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} className="student-primary-column" /><SortableTableHeader label="Programme" sortKey="programme" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Year" sortKey="year" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Account balance" sortKey="balance" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Last activity" sortKey="lastSeen" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th scope="col" aria-label="Actions" /></tr></thead>
        <tbody>{pageRecords.length > 0 ? pageRecords.map((student) => <tr key={student.id}>
          <td className="bulk-select-cell"><input type="checkbox" checked={selectedStudentIds.includes(student.id)} onChange={() => toggleStudentSelection(student.id)} aria-label={`Select ${student.name}`} /></td>
          <td className="student-primary-column"><div className="table-person"><span className="table-avatar table-avatar-photo">{student.name.split(' ').map((word) => word[0]).join('').slice(0, 2)}</span><div><button type="button" className="student-name-link" onClick={() => setSelectedStudent(student)}>{student.name}</button><small>{student.id}</small></div></div></td>
          <td>{student.programme}</td><td>{student.year}</td><td><StudentStatusBadge status={student.status} /></td>
          <td className={student.balance === 'UGX 0' ? 'balance-clear' : ''}>{student.balance}</td><td>{student.lastSeen}</td>
          <td><TableRowActions actions={[{ label: 'View student', icon: Eye, onClick: () => setSelectedStudent(student) }, { label: 'Change student status', icon: ShieldCheck, onClick: () => setStatusActionStudent(student) }, { label: 'Export student record', icon: Download, onClick: () => exportSingleStudent(student) }]} /></td>
        </tr>) : <TableEmptyRow colSpan={8} message="No student records found." actionLabel="Clear filters" onAction={clearFilters} />}</tbody>
      </table></div>
      {visibleRecords.length > 0 && <TablePagination page={currentPage} pageSize={pageSize} total={visibleRecords.length} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Student directory pages" />}
    </Card>

    <AnimatePresence>
      {selectedStudent && <StudentProfileDialog key={selectedStudent.id} student={selectedStudent} profile={profiles[selectedStudent.id]} onClose={() => setSelectedStudent(null)} />}
      {statusActionStudent && <StudentStatusModal key={`status-${statusActionStudent.id}`} student={statusActionStudent} currentStatus={statusActionStudent.status} onClose={() => setStatusActionStudent(null)} onSave={(status) => updateStudentStatus(statusActionStudent, status)} />}
      {createOpen && <StudentCreateModal key="create-student" onClose={() => setCreateOpen(false)} onCreate={addStudent} />}
    </AnimatePresence>
  </>
}

function StudentProfileDialog({ student, profile, onClose }: { student: StudentRecord; profile: StudentProfileData | undefined; onClose: () => void }) {
  const [tab, setTab] = useState<ProfileTab>('overview')
  const dialogRef = useRef<HTMLElement>(null)
  useModalAccessibility(dialogRef, onClose)
  if (!profile) return null

  return <motion.div className="modal-backdrop student-profile-backdrop" role="presentation" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={{ duration: 0.16 }} onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
    <motion.section ref={dialogRef} tabIndex={-1} className="student-profile-dialog" role="dialog" aria-modal="true" aria-labelledby="student-profile-title" aria-describedby="student-profile-description" initial={{ opacity: 0, y: 12, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: 8, scale: 0.98 }} transition={{ duration: 0.2, ease: 'easeOut' }}>
      <header className="student-profile-header">
        <div className="student-profile-heading"><div className="student-profile-avatar">{student.name.split(' ').map((word) => word[0]).join('').slice(0, 2)}</div><div><div className="eyebrow">Student profile</div><h2 id="student-profile-title">{student.name}</h2><p id="student-profile-description" className="modal-header-description-sr-only">{student.id} <span>·</span> {student.programme}</p></div></div>
        <button className="modal-close" onClick={onClose} aria-label="Close student profile"><X size={18} /></button>
      </header>
      <div className="student-profile-summary"><StudentStatusBadge status={student.status} /><span><GraduationCap size={14} /> {student.year}</span><span><Building2 size={14} /> {profile.campus}</span><span className={student.balance === 'UGX 0' ? 'balance-clear' : ''}>Balance: {student.balance}</span></div>
      <div className="student-profile-tabs" role="tablist" aria-label="Student profile sections">
        <button type="button" role="tab" aria-controls="student-profile-overview" aria-selected={tab === 'overview'} className={tab === 'overview' ? 'active' : ''} onClick={() => setTab('overview')}><GraduationCap size={14} />Overview</button>
        <button type="button" role="tab" aria-controls="student-profile-personal" aria-selected={tab === 'personal'} className={tab === 'personal' ? 'active' : ''} onClick={() => setTab('personal')}><UserRound size={14} />Personal</button>
        <button type="button" role="tab" aria-controls="student-profile-documents" aria-selected={tab === 'documents'} className={tab === 'documents' ? 'active' : ''} onClick={() => setTab('documents')}><FileText size={14} />Documents <span>{profile.documents.length}</span></button>
        <button type="button" role="tab" aria-controls="student-profile-history" aria-selected={tab === 'history'} className={tab === 'history' ? 'active' : ''} onClick={() => setTab('history')}><CalendarDays size={14} />History <span>{profile.statusHistory.length}</span></button>
      </div>
      {tab === 'overview' ? <div id="student-profile-overview" role="tabpanel" className="student-profile-content">
        <section className="student-profile-section"><div className="student-section-heading"><GraduationCap size={16} /><h3>Academic placement</h3></div><dl className="student-detail-grid">
          <ProfileField label="Programme">{student.programme}</ProfileField><ProfileField label="Faculty">{profile.faculty}</ProfileField><ProfileField label="Department">{profile.department}</ProfileField><ProfileField label="Campus">{profile.campus}</ProfileField><ProfileField label="Current year">{student.year}</ProfileField><ProfileField label="Academic period">{profile.semester}</ProfileField><ProfileField label="Intake">{profile.intake}</ProfileField><ProfileField label="Student status"><StudentStatusBadge status={student.status} /></ProfileField>
        </dl></section>
        {(profile.previousEducation?.length || profile.academicResults?.length) ? <section className="student-profile-section"><div className="student-section-heading"><FileText size={16} /><h3>Admission education & results</h3></div>
          {profile.previousEducation?.map((education) => <dl className="student-detail-grid student-admission-education" key={`${education.institution}-${education.qualification}`}><ProfileField label="Institution">{education.institution}</ProfileField><ProfileField label="Qualification">{education.qualification}</ProfileField><ProfileField label="Year completed">{education.completionYear}</ProfileField></dl>)}
          {(profile.secondChoiceProgramme || profile.studyMode) && <dl className="student-detail-grid student-admission-education">{profile.secondChoiceProgramme && <ProfileField label="Second-choice programme">{profile.secondChoiceProgramme}</ProfileField>}{profile.studyMode && <ProfileField label="Study mode">{profile.studyMode}</ProfileField>}</dl>}
          {profile.academicResults && profile.academicResults.length > 0 && <div className="student-admission-results">{profile.academicResults.map((result) => <div key={`${result.subject}-${result.grade}`}><strong>{result.subject}</strong><span>{result.grade}</span><small>{result.examinationBody}</small></div>)}</div>}
        </section> : null}
      </div> : tab === 'personal' ? <div id="student-profile-personal" role="tabpanel" className="student-profile-content">
        <section className="student-profile-section"><div className="student-section-heading"><UserRound size={16} /><h3>Personal & contact details</h3></div><dl className="student-detail-grid">
          <ProfileField label="First name">{profile.firstName || 'Not provided'}</ProfileField><ProfileField label="Middle name">{profile.middleName || 'Not provided'}</ProfileField><ProfileField label="Last name">{profile.lastName || 'Not provided'}</ProfileField><ProfileField label="Email"><a href={`mailto:${profile.email}`}><Mail size={13} />{profile.email}</a></ProfileField><ProfileField label="Phone"><a href={`tel:${profile.phone}`}><Phone size={13} />{profile.phone}</a></ProfileField><ProfileField label="Date of birth">{profile.dateOfBirth}</ProfileField><ProfileField label="Gender">{profile.gender}</ProfileField><ProfileField label="Nationality">{profile.nationality ?? 'Not provided'}</ProfileField><ProfileField label="District">{profile.district || 'Not provided'}</ProfileField><ProfileField label="Location"><span><MapPin size={13} />{profile.location || profile.address || 'Not provided'}</span></ProfileField>
        </dl></section>
        <section className="student-profile-section"><div className="student-section-heading"><UsersRound size={16} /><h3>Next of kin & emergency contact</h3></div><dl className="student-detail-grid">
          <ProfileField label="First name">{profile.nextOfKin.firstName || 'Not provided'}</ProfileField><ProfileField label="Middle name">{profile.nextOfKin.middleName || 'Not provided'}</ProfileField><ProfileField label="Last name">{profile.nextOfKin.lastName || 'Not provided'}</ProfileField><ProfileField label="Relationship">{profile.nextOfKin.relationship}</ProfileField><ProfileField label="Phone"><a href={`tel:${profile.nextOfKin.phone}`}><Phone size={13} />{profile.nextOfKin.phone}</a></ProfileField><ProfileField label="Email"><a href={`mailto:${profile.nextOfKin.email}`}><Mail size={13} />{profile.nextOfKin.email}</a></ProfileField>
        </dl></section>
      </div> : tab === 'documents' ? <div id="student-profile-documents" role="tabpanel" className="student-profile-content"><section className="student-profile-section student-documents-section"><div className="student-section-heading"><FileText size={16} /><h3>Student documents</h3><span>{profile.documents.length} records</span></div>      {profile.documents.length ? <div className="student-document-list">{profile.documents.map((document) => <div className="student-document-row" key={document.name}><span className="student-document-icon"><FileText size={16} /></span><span className="student-document-copy"><strong>{document.name}</strong><small>Updated {document.updated}</small></span><DocumentStatus status={document.status} /></div>)}</div> : <EmptyNotice>No student documents are recorded.</EmptyNotice>}</section></div>
        : <div id="student-profile-history" role="tabpanel" className="student-profile-content"><section className="student-profile-section"><div className="student-section-heading"><CalendarDays size={16} /><h3>Status history</h3></div>{profile.statusHistory.length ? <ol className="student-status-timeline">{profile.statusHistory.map((entry) => <li key={`${entry.date}-${entry.detail}`}><span className="student-timeline-marker" /><div><div className="student-timeline-meta"><StudentStatusBadge status={entry.status} /><time>{entry.date}</time></div><p>{entry.detail}</p></div></li>)}</ol> : <EmptyNotice>No status history is available.</EmptyNotice>}</section></div>}
      <footer className="student-profile-footer"><span>Last activity: {student.lastSeen}</span><Button variant="outline" size="sm" onClick={onClose}>Close profile</Button></footer>
    </motion.section>
  </motion.div>
}

function ProfileField({ label, children }: { label: string; children: ReactNode }) {
  return <div className="student-detail-field"><dt>{label}</dt><dd>{children}</dd></div>
}

function StudentCreateModal({ onClose, onCreate }: { onClose: () => void; onCreate: (student: StudentRecord, profile: StudentProfileData) => boolean }) {
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [catalogLoading, setCatalogLoading] = useState(true)
  const [catalogError, setCatalogError] = useState('')
  const [programmes, setProgrammes] = useState<ApiAcademicProgramme[]>([])
  const [campuses, setCampuses] = useState<ApiCampus[]>([])

  useEffect(() => {
    let active = true
    setCatalogLoading(true)
    setCatalogError('')
    void Promise.all([admissionsApi.academicProgrammes(), admissionsApi.campuses()])
      .then(([programmeRows, campusRows]) => {
        if (!active) return
        setProgrammes(programmeRows.filter((programme) => programme.active))
        setCampuses(campusRows.filter((campus) => campus.active))
      })
      .catch((error: unknown) => {
        if (!active) return
        const message = error instanceof Error ? error.message : 'Academic programme and campus options could not be loaded.'
        setCatalogError(message)
        toast.error(message)
      })
      .finally(() => { if (active) setCatalogLoading(false) })
    return () => { active = false }
  }, [])

  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setIsSubmitting(true)

    const formData = new FormData(event.currentTarget)
    const programme = programmes.find((item) => item.id === String(formData.get('programmeId')))
    const campus = campuses.find((item) => item.id === String(formData.get('campusId')))
    if (!programme || !campus) {
      toast.error('Select a programme and campus from the available records.')
      setIsSubmitting(false)
      return
    }
    const student: StudentRecord = {
      id: String(formData.get('studentId')).trim(),
      name: String(formData.get('fullName')).trim(),
      programme: `${programme.code} · ${programme.name}`,
      year: String(formData.get('year')),
      status: String(formData.get('status')) as StudentRecord['status'],
      balance: 'UGX 0',
      lastSeen: 'Not yet active',
    }
    const profile: StudentProfileData = {
      campus: campus.name,
      faculty: programme.faculty,
      department: 'To be assigned',
      semester: 'Not assigned',
      intake: 'New record',
      email: String(formData.get('email')).trim(),
      phone: String(formData.get('phone')).trim(),
      dateOfBirth: 'Not provided',
      gender: 'Not provided',
      address: 'Not provided',
      nextOfKin: { name: String(formData.get('kinName')).trim(), relationship: String(formData.get('kinRelationship')).trim(), phone: String(formData.get('kinPhone')).trim(), email: 'Not provided' },
      statusHistory: [{ date: new Date().toLocaleDateString('en-GB'), status: student.status, detail: 'Student record created in this preview' }],
      documents: [
        { name: 'Identity document', status: 'Pending', updated: 'Awaiting upload' },
        { name: 'Academic transcript', status: 'Pending', updated: 'Awaiting upload' },
      ],
    }

    const created = onCreate(student, profile)
    if (!created) {
      setIsSubmitting(false)
      return
    }

    window.setTimeout(() => {
      setIsSubmitting(false)
      onClose()
    }, 500)
  }

  return <ModalShell title="Add student record" description="Create a student profile with academic placement and emergency contact details." onClose={onClose} footer={<><Button variant="ghost" type="button" onClick={onClose}>Cancel</Button><Button type="submit" form="student-create-form" loading={isSubmitting} disabled={catalogLoading || !programmes.length || !campuses.length}><Plus size={14} /> Create student</Button></>}>
    <form className="modal-form-grid student-create-form" id="student-create-form" onSubmit={submit}>
      <label>Student ID<input name="studentId" placeholder="e.g. 25/BCS/0142" required /></label>
      <label>Full name<input name="fullName" placeholder="Student full name" required /></label>
      <label>Programme<select name="programmeId" defaultValue="" required disabled={catalogLoading || !programmes.length}><option value="" disabled>{catalogLoading ? 'Loading programmes…' : 'Select a programme'}</option>{programmes.map((programme) => <option key={programme.id} value={programme.id}>{programme.code} · {programme.name}</option>)}</select></label>
      <label>Year of study<select name="year" defaultValue="Year 1"><option>Year 1</option><option>Year 2</option><option>Year 3</option><option>Year 4</option><option>Year 5</option></select></label>
      <label>Campus<select name="campusId" defaultValue="" required disabled={catalogLoading || !campuses.length}><option value="" disabled>{catalogLoading ? 'Loading campuses…' : 'Select a campus'}</option>{campuses.map((campus) => <option key={campus.id} value={campus.id}>{campus.code} · {campus.name}</option>)}</select></label>
      <label>Student status<select name="status" defaultValue="Active"><option>Active</option><option>On hold</option><option>Graduating</option></select></label>
      <label>Email address<input name="email" type="email" placeholder="student@institution.ac.ug" required /></label>
      <label>Phone number<input name="phone" type="tel" placeholder="+256 7XX XXX XXX" required /></label>
      <label>Emergency contact name<input name="kinName" placeholder="Next of kin full name" required /></label>
      <label>Relationship<input name="kinRelationship" placeholder="e.g. Parent, guardian" required /></label>
      <label className="modal-form-wide">Emergency contact phone<input name="kinPhone" type="tel" placeholder="+256 7XX XXX XXX" required /></label>
      {catalogError && <p className="application-error modal-form-wide" role="alert">{catalogError}</p>}
      <div className="modal-info modal-form-wide"><CircleAlert size={15} /><span>New records and documents are stored in frontend preview state only.</span></div>
    </form>
  </ModalShell>
}

function StudentStatusModal({ student, currentStatus, onClose, onSave }: { student: StudentRecord; currentStatus: StudentRecord['status']; onClose: () => void; onSave: (status: StudentRecord['status']) => void }) {
  const [status, setStatus] = useState<StudentRecord['status']>(currentStatus)
  const [isSubmitting, setIsSubmitting] = useState(false)

  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setIsSubmitting(true)
    window.setTimeout(() => {
      onSave(status)
      setIsSubmitting(false)
    }, 240)
  }

  return <ModalShell title="Update student status" description={`Adjust ${student.name}'s current academic or support status in this preview.`} onClose={onClose} footer={<><Button variant="ghost" type="button" onClick={onClose}>Cancel</Button><Button type="submit" form="student-status-form" loading={isSubmitting}>Save status</Button></>}>
    <form id="student-status-form" className="modal-form-grid" onSubmit={submit}>
      <label className="modal-form-wide">Student<select value={status} onChange={(event) => setStatus(event.target.value as StudentRecord['status'])}><option>Active</option><option>On hold</option><option>Graduating</option></select></label>
      <div className="modal-info modal-form-wide"><CircleAlert size={15} /><span>This update applies to the preview record only until the API layer is connected.</span></div>
    </form>
  </ModalShell>
}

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

    <div className="module-toolbar student-toolbar">
      <label className="toolbar-search"><Search size={16} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search student number or name" aria-label="Search placement records" /></label>
      <div className="toolbar-actions">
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
        <div className="module-title"><div className="module-title-icon module-icon-teal"><MapPin size={19} /></div><div><h2>Student placement</h2><p>{total} server records · showing {students.length} on this page</p></div></div>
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
    const decisionNote = window.prompt(approved ? 'Decision note (optional):' : 'Reason for rejection:')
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

    <div className="module-toolbar student-toolbar student-lifecycle-toolbar">
      <label className="toolbar-search"><Search size={16} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search cases, students, type, or approver" aria-label="Search lifecycle cases" /></label>
      <div className="toolbar-actions">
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
        <div className="module-title"><div className="module-title-icon module-icon-teal"><ArrowRightLeft size={19} /></div><div><h2>Lifecycle requests</h2><p>{filteredCases.length} of {requests.length} requests</p></div></div>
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
          <tbody>{filteredCases.length > 0 ? filteredCases.map((entry) => <tr key={entry.id}><td className="bulk-select-cell"><input type="checkbox" checked={selectedRequestIds.includes(entry.id)} onChange={() => toggleRequestSelection(entry.id)} aria-label={`Select lifecycle request ${entry.id.slice(0, 8)}`} /></td><td className="reference-code">{entry.id.slice(0, 8)}</td><td><strong>{entry.studentName}</strong><small>{entry.studentNumber}</small></td><td>{lifecycleTypeLabels[entry.type]}</td><td>{new Date(entry.requestedAt).toLocaleString()}</td><td><Badge tone={entry.status === 'APPROVED' ? 'success' : entry.status === 'REJECTED' ? 'warning' : 'info'}>{statusLabel(entry.status)}</Badge></td><td><strong>{entry.reason}</strong>{entry.targetProgrammeId&&<small>Target programme ID: {entry.targetProgrammeId}</small>}{entry.decisionNote&&<small>Decision: {entry.decisionNote}</small>}</td><td>{entry.status==='PENDING'&&can('students.lifecycle.approve')&&<div className="student-row-actions"><Button type="button" size="sm" onClick={()=>void decideRequest(entry.id,true)}>Approve</Button><Button type="button" size="sm" variant="outline" onClick={()=>void decideRequest(entry.id,false)}>Reject</Button></div>}</td></tr>) : <TableEmptyRow colSpan={8} message="No lifecycle requests found." />}</tbody>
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
          <label>Phone<input name="phone" defaultValue={profile.phone ?? ''} maxLength={40} /></label>
          <label>Date of birth<input name="dateOfBirth" type="date" defaultValue={profile.dateOfBirth ?? ''} max={todayValue} /></label>
          <label>Gender<input name="gender" defaultValue={profile.gender ?? ''} maxLength={40} /></label>
          <label>Address<input name="address" defaultValue={profile.address ?? ''} maxLength={300} /></label>
          <label>Next of kin<input name="nextOfKinName" defaultValue={profile.nextOfKinName ?? ''} maxLength={250} /></label>
          <label>Relationship<input name="nextOfKinRelationship" defaultValue={profile.nextOfKinRelationship ?? ''} maxLength={40} /></label>
          <label>Next-of-kin phone<input name="nextOfKinPhone" defaultValue={profile.nextOfKinPhone ?? ''} maxLength={40} /></label>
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
    <div className="module-toolbar student-toolbar student-documents-toolbar">
      <label className="toolbar-search"><Search size={16} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search student, document, or file" aria-label="Search documents" /></label>
      <div className="toolbar-actions">
        <label className="student-status-filter"><span className="visually-hidden">Filter documents by status</span><select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value as ApiStudentDocumentStatus | ''); setPage(0) }} aria-label="Filter documents by status"><option value="">All statuses</option><option value="RECEIVED">Received</option><option value="VERIFIED">Verified</option><option value="REJECTED">Rejected</option></select></label>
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
        <div className="module-title"><div className="module-title-icon module-icon-teal"><FileText size={19} /></div><div><h2>Documents & verification</h2><p>{total} document records</p></div></div>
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
            <td><div className="student-row-actions"><Button type="button" size="sm" variant="outline" onClick={() => void previewDocument(item)}><Eye size={13} />Preview</Button><Button type="button" size="sm" variant="outline" onClick={() => void downloadDocument(item)}><Download size={13} />Download</Button>{item.status === 'RECEIVED' && can('students.documents.verify') && <Button type="button" size="sm" onClick={() => setSelected(item)}><ShieldCheck size={13} />Review</Button>}</div></td>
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