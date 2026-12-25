import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { createPortal } from 'react-dom'
import { useLocation, useNavigate } from 'react-router-dom'
import { Copy, CreditCard, Download, Eye, FileSpreadsheet, FileText, History, KeyRound, Link2, MoreHorizontal, Pencil, Plus, ShieldCheck, Trash2, Unlink, UserRound, UsersRound } from 'lucide-react'
import toast from 'react-hot-toast'
import { confirmAction, promptInput } from '../lib/alerts'
import { useAppContext } from '../app-context'
import defaultAvatar from '../assets/avatar.jpeg'
import { admissionsApi, type ApiCampus, type ApiProgramme, type ApiStudent, type ApiStudentAccountCandidate, type ApiStudentImportBatch, type ApiStudentProfile, type ApiStudentStatus, type ApiStudentStatusHistory } from '../admissions-api'
import { downloadCsv } from '../csv'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ExportMenu, KpiCard, OverviewSkeleton, SortableTableHeader, TableEmptyRow, TablePagination, TableRowActions, TableSkeleton, ToolbarSearch } from './ui'
import { ModalShell } from './ModuleWorkspace'
import { ImportFilePicker, type ImportProgress } from './ImportFilePicker'

const studentStatuses: Array<{ value: ApiStudentStatus; label: string }> = [
  { value: 'PENDING_REGISTRATION', label: 'Pending registration' },
  { value: 'ACTIVE', label: 'Active' },
  { value: 'ON_HOLD', label: 'On hold' },
  { value: 'GRADUATING', label: 'Graduating' },
  { value: 'GRADUATED', label: 'Graduated' },
  { value: 'WITHDRAWN', label: 'Withdrawn' },
]
const editableStudentStatuses: Array<{ value: ApiStudentStatus; label: string }> = studentStatuses
  .filter((status) => status.value === 'ACTIVE' || status.value === 'ON_HOLD')
const bulkStudentStatuses = editableStudentStatuses.filter((status) => status.value === 'ON_HOLD')

const importHeaders = ['studentNumber', 'firstName', 'lastName', 'email', 'programmeCode', 'admissionYear']

function statusLabel(status: ApiStudentStatus) {
  return studentStatuses.find((option) => option.value === status)?.label ?? status
}

function studentName(student: ApiStudent) {
  return `${student.firstName} ${student.lastName}`.trim()
}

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

export function LiveStudentDirectory() {
  const { can } = useAppContext()
  const location = useLocation()
  const navigate = useNavigate()
  const [students, setStudents] = useState<ApiStudent[]>([])
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [campuses, setCampuses] = useState<ApiCampus[]>([])
  const [search, setSearch] = useState(() => new URLSearchParams(location.search).get('search') ?? '')
  const [searchTerm, setSearchTerm] = useState(() => new URLSearchParams(location.search).get('search') ?? '')
  const [statusFilter, setStatusFilter] = useState<ApiStudentStatus | ''>('')
  const [programmeFilter, setProgrammeFilter] = useState('')
  const [campusFilter, setCampusFilter] = useState('')
  const [admissionYearFilter, setAdmissionYearFilter] = useState('')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(25)
  const [total, setTotal] = useState(0)
  const [sortKey, setSortKey] = useState('studentNumber')
  const [sortDirection, setSortDirection] = useState<'asc' | 'desc'>('asc')
  const [selectedIds, setSelectedIds] = useState<string[]>([])
  const [bulkStatus, setBulkStatus] = useState<ApiStudentStatus | ''>('')
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [createOpen, setCreateOpen] = useState(false)
  const [creating, setCreating] = useState(false)
  const [linkingStudent, setLinkingStudent] = useState<ApiStudent | null>(null)
  const [quickViewStudent, setQuickViewStudent] = useState<ApiStudent | null>(null)
  const [quickEditStudent, setQuickEditStudent] = useState<ApiStudent | null>(null)
  const [accountCandidate, setAccountCandidate] = useState<ApiStudentAccountCandidate | null>(null)
  const [accountCandidateLoading, setAccountCandidateLoading] = useState(false)
  const [accountCandidateError, setAccountCandidateError] = useState('')
  const [linkingAccount, setLinkingAccount] = useState(false)
  const [importPreview, setImportPreview] = useState<ApiStudentImportBatch | null>(null)
  const [importHistory, setImportHistory] = useState<ApiStudentImportBatch[]>([])
  const [importing, setImporting] = useState(false)
  const [importModalOpen, setImportModalOpen] = useState(false)
  const [importFile, setImportFile] = useState<File | null>(null)
  const [importProgress, setImportProgress] = useState<ImportProgress | null>(null)
  const [exporting, setExporting] = useState(false)
  const [moreActionsStudent, setMoreActionsStudent] = useState<ApiStudent | null>(null)
  const [moreActionsOpen, setMoreActionsOpen] = useState(false)

  const programmeNames = useMemo(() => new Map(programmes.map((programme) => [programme.id, programme.name])), [programmes])
  const allSelected = students.length > 0 && students.every((student) => selectedIds.includes(student.id))

  useEffect(() => {
    const urlSearch = new URLSearchParams(location.search).get('search') ?? ''
    setSearch(urlSearch)
    setSearchTerm(urlSearch)
    setPage(0)
  }, [location.search])

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setPage(0)
      setSelectedIds([])
      setSearchTerm(search.trim())
    }, 250)
    return () => window.clearTimeout(timer)
  }, [search])

  useEffect(() => {
    let active = true
    setLoading(true)
    setLoadError('')
    admissionsApi.students(searchTerm, statusFilter, page, pageSize, `${sortKey},${sortDirection}`, {
      programmeId: programmeFilter || undefined,
      campusId: campusFilter || undefined,
      admissionYear: admissionYearFilter ? Number(admissionYearFilter) : undefined,
    })
      .then((response) => {
        if (!active) return
        setStudents(response.content)
        setTotal(response.totalElements)
      })
      .catch((error: unknown) => {
        if (!active) return
        setStudents([])
        setTotal(0)
        setLoadError(error instanceof Error ? error.message : 'Student records could not be loaded.')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [admissionYearFilter, campusFilter, page, pageSize, programmeFilter, reloadKey, searchTerm, sortDirection, sortKey, statusFilter])

  useEffect(() => {
    let active = true
    admissionsApi.catalog().then(({ programmes: results }) => {
      if (active) setProgrammes(results)
    }).catch((error: unknown) => {
      if (active) toast.error(error instanceof Error ? `Programmes unavailable: ${error.message}` : 'Programmes could not be loaded.')
    })
    admissionsApi.campuses().then((results) => {
      if (active) setCampuses(results.filter((campus) => campus.active))
    }).catch((error: unknown) => {
      if (active) toast.error(error instanceof Error ? `Campuses unavailable: ${error.message}` : 'Campuses could not be loaded.')
    })
    return () => { active = false }
  }, [])

  useEffect(() => {
    if (!can('students.view')) return
    void admissionsApi.studentImportBatches()
      .then((batches) => setImportHistory(batches))
      .catch((error) => toast.error(error instanceof Error ? error.message : 'Import history could not be loaded.'))
  }, [reloadKey, can])

  if (!can('students.view')) return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to student records.</p></Card>

  const refresh = () => setReloadKey((current) => current + 1)
  const toggleStudent = (id: string) => setSelectedIds((current) => current.includes(id)
    ? current.filter((selectedId) => selectedId !== id)
    : [...current, id])
  const togglePage = () => setSelectedIds(allSelected ? [] : students.map((student) => student.id))
  const sortBy = (key: string) => {
    if (!['studentNumber', 'firstName', 'admissionYear', 'status'].includes(key)) return
    setSelectedIds([])
    if (sortKey === key) setSortDirection((current) => current === 'asc' ? 'desc' : 'asc')
    else {
      setSortKey(key)
      setSortDirection('asc')
    }
    setPage(0)
  }

  const exportStudents = async (format: 'csv' | 'json', selectedOnly = false) => {
    if (exporting) return
    setExporting(true)
    const filters = {
      programmeId: programmeFilter || undefined,
      campusId: campusFilter || undefined,
      admissionYear: admissionYearFilter ? Number(admissionYearFilter) : undefined,
    }
    try {
      let exported = students.filter((student) => !selectedOnly || selectedIds.includes(student.id))
      if (!selectedOnly) {
        const firstPage = await admissionsApi.students(searchTerm, statusFilter, 0, 200, `${sortKey},${sortDirection}`, filters)
        exported = [...firstPage.content]
        for (let nextPage = 1; nextPage < firstPage.totalPages; nextPage += 1) {
          const response = await admissionsApi.students(searchTerm, statusFilter, nextPage, 200, `${sortKey},${sortDirection}`, filters)
          exported.push(...response.content)
        }
      }
      const rows = exported.map((student) => ({
        studentNumber: student.studentNumber,
        firstName: student.firstName,
        lastName: student.lastName,
        email: student.email,
        programme: programmeNames.get(student.programmeId) ?? student.programmeId,
        programmeId: student.programmeId,
        admissionYear: student.admissionYear,
        status: student.status,
      }))
      if (format === 'csv') {
        downloadCsv('student-directory.csv',
          ['Student number', 'First name', 'Last name', 'Email', 'Programme', 'Programme ID', 'Admission year', 'Status'],
          rows.map((student) => [student.studentNumber, student.firstName, student.lastName, student.email, student.programme, student.programmeId, student.admissionYear, statusLabel(student.status)]))
      } else {
        downloadJson('student-directory.json', { exportedAt: new Date().toISOString(), filters: { query: searchTerm, status: statusFilter || null, ...filters }, students: rows })
      }
      toast.success(`${rows.length} ${selectedOnly ? 'selected ' : ''}student records exported.`)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Student export failed.')
    } finally {
      setExporting(false)
    }
  }

  const downloadImportTemplate = () => {
    downloadCsv('student-import-template.csv', importHeaders, [])
  }

  const prepareImport = async (file: File) => {
    if (!file) return
    setImporting(true)
    setImportProgress({ percentage: 0, label: 'Uploading student file' })
    try {
      if (file.size > 2_000_000) throw new Error('Import files must be smaller than 2 MB.')
      const batch = await admissionsApi.previewStudentImport(file, crypto.randomUUID(), (percentage) => setImportProgress({
        percentage,
        label: percentage >= 100 ? 'Validation complete' : percentage >= 95 ? 'Validating rows on the server' : 'Uploading student file',
        detail: percentage >= 95 && percentage < 100 ? 'The file is uploaded; the server is checking each row.' : undefined,
      }))
      setImportPreview(batch)
      setImportHistory((current) => [batch, ...current.filter((item) => item.id !== batch.id)])
      setImportModalOpen(false)
      setImportFile(null)
      setImportProgress(null)
    } catch (error) {
      setImportProgress(null)
      toast.error(error instanceof Error ? error.message : 'The CSV file could not be read.')
      setImportPreview(null)
    } finally {
      setImporting(false)
    }
  }

  const commitImport = async () => {
    if (!importPreview || importing) return
    setImporting(true)
    try {
      const result = await admissionsApi.commitStudentImport(importPreview.id)
      setImportPreview(result)
      setImportHistory((current) => [result, ...current.filter((item) => item.id !== result.id)])
      if (result.createdRows) refresh()
      if (result.failedRows || result.rejectedRows) {
        toast.error(`${result.createdRows} imported; ${result.rejectedRows + result.failedRows} row(s) need attention.`)
      } else {
        toast.success(`${result.createdRows} students imported.`)
      }
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The student import could not be committed.')
    } finally {
      setImporting(false)
    }
  }

  const updateStudentStatus = async (student: ApiStudent, status: ApiStudentStatus) => {
    if (status === student.status) return
    if (!editableStudentStatuses.some((option) => option.value === status)) {
      toast.error('Graduation, withdrawal, completion, deferment, and transfer require an approved lifecycle request.')
      return
    }
    if (student.status === 'ON_HOLD' && status === 'ACTIVE') {
      toast.error('Reinstatement from a hold requires an approved lifecycle request.')
      return
    }
    const reason = await promptInput({
      title: `Change ${studentName(student)}'s status`,
      label: 'Reason for status change',
      placeholder: 'e.g. Academic hold or administrative review',
      confirmText: 'Update status',
      tone: 'warning',
      multiline: true,
    })
    if (!reason) return
    try {
      await admissionsApi.changeStudentStatus(student.id, status, reason)
      toast.success(`${studentName(student)} moved to ${statusLabel(status)}.`)
      refresh()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Student status could not be updated.')
    }
  }

  const openAccountLink = async (student: ApiStudent) => {
    setLinkingStudent(student)
    setAccountCandidate(null)
    setAccountCandidateError('')
    if (student.accountLinked) return
    setAccountCandidateLoading(true)
    try {
      const candidates = await admissionsApi.studentAccountCandidates(student.id)
      if (candidates.length > 1) throw new Error('More than one account matched this student; contact an administrator.')
      setAccountCandidate(candidates[0] ?? null)
    } catch (error) {
      setAccountCandidateError(error instanceof Error ? error.message : 'Account candidates could not be loaded.')
    } finally {
      setAccountCandidateLoading(false)
    }
  }

  const linkStudentAccount = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!linkingStudent || !accountCandidate || linkingAccount) return
    const form = new FormData(event.currentTarget)
    const reason = String(form.get('reason') ?? '').trim()
    if (!reason) return
    setLinkingAccount(true)
    try {
      await admissionsApi.linkStudentAccount(linkingStudent.id, accountCandidate.id, reason)
      toast.success(`Verified account linked to ${studentName(linkingStudent)}.`)
      setLinkingStudent(null)
      refresh()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Student account could not be linked.')
    } finally {
      setLinkingAccount(false)
    }
  }

  const unlinkStudentAccount = async (student: ApiStudent) => {
    const reason = await promptInput({
      title: `Unlink account for ${studentName(student)}`,
      label: 'Reason for unlinking',
      placeholder: 'e.g. Incorrect email linked',
      confirmText: 'Continue',
      tone: 'warning',
      multiline: true,
    })
    if (!reason) return
    const ok = await confirmAction({
      title: 'Confirm account unlink',
      text: `Unlink the verified account ${student.email} from ${studentName(student)}?`,
      confirmText: 'Unlink account',
      tone: 'danger',
    })
    if (!ok) return
    try {
      await admissionsApi.unlinkStudentAccount(student.id, reason)
      toast.success(`Account unlinked from ${studentName(student)}.`)
      refresh()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Student account could not be unlinked.')
    }
  }

  const updateSelectedStatus = async () => {
    if (!bulkStatus || selectedIds.length === 0) return
    if (!bulkStudentStatuses.some((option) => option.value === bulkStatus)) return
    const reason = await promptInput({
      title: `Update status for ${selectedIds.length} students`,
      label: 'Reason for status change',
      placeholder: 'e.g. End-of-semester administrative hold',
      confirmText: 'Apply status',
      tone: 'warning',
      multiline: true,
    })
    if (!reason) return
    const selected = students.filter((student) => selectedIds.includes(student.id))
    const failures: string[] = []
    let updated = 0
    for (const student of selected) {
      try {
        await admissionsApi.changeStudentStatus(student.id, bulkStatus, reason)
        updated += 1
      } catch (error) {
        failures.push(`${student.studentNumber}: ${error instanceof Error ? error.message : 'Update failed'}`)
      }
    }
    setSelectedIds([])
    setBulkStatus('')
    refresh()
    if (failures.length) toast.error(`${updated} updated; ${failures.length} failed: ${failures.slice(0, 2).join(', ')}`)
    else toast.success(`${updated} student statuses updated.`)
  }

  const createStudent = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (creating) return
    const values = new FormData(event.currentTarget)
    setCreating(true)
    try {
      await admissionsApi.createStudent({
        studentNumber: String(values.get('studentNumber')).trim(),
        firstName: String(values.get('firstName')).trim(),
        lastName: String(values.get('lastName')).trim(),
        email: String(values.get('email')).trim(),
        programmeId: String(values.get('programmeId')),
        admissionYear: Number(values.get('admissionYear')),
      })
      toast.success('Student record created.')
      setCreateOpen(false)
      refresh()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Student record could not be created.')
    } finally {
      setCreating(false)
    }
  }

  const activeOnPage = students.filter((student) => student.status === 'ACTIVE').length
  const holdOnPage = students.filter((student) => student.status === 'ON_HOLD').length

  const headerActionSlot = typeof document !== 'undefined' ? document.getElementById('page-header-actions') : null
  const copyStudentNumber = async (studentNumber: string) => {
    try {
      await navigator.clipboard.writeText(studentNumber)
      toast.success(`Copied ${studentNumber}`)
    } catch {
      toast.error('Could not copy student number.')
    }
  }

  return <>
    {headerActionSlot && createPortal(
      <>
        <Button type="button" variant="outline" size="sm" onClick={() => setImportModalOpen(true)}>Import CSV</Button>
      </>,
      headerActionSlot,
    )}
    <section className="stats-grid student-kpi-grid" aria-label="Live student record summary">
      <KpiCard label="Matching students" value={`${total}`} detail="Live server results" tone="blue" icon={UsersRound} />
      <KpiCard label="Active on page" value={`${activeOnPage}`} detail="Current result page" tone="teal" icon={UsersRound} />
      <KpiCard label="On hold on page" value={`${holdOnPage}`} detail="Current result page" tone="amber" icon={ShieldCheck} />
      <KpiCard label="Page" value={`${page + 1}`} detail={`of ${Math.max(1, Math.ceil(total / pageSize))}`} tone="purple" icon={FileSpreadsheet} />
    </section>

    <div className="staff-directory-controls">
      <ToolbarSearch value={search} onChange={setSearch} placeholder="Search name, student number, or email" ariaLabel="Search live student records" />
      <select className="live-field" value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value as ApiStudentStatus | ''); setPage(0); setSelectedIds([]) }} aria-label="Filter by student status"><option value="">All statuses</option>{studentStatuses.map((status) => <option key={status.value} value={status.value}>{status.label}</option>)}</select>
      <select className="live-field" value={programmeFilter} onChange={(event) => { setProgrammeFilter(event.target.value); setPage(0); setSelectedIds([]) }} aria-label="Filter by programme"><option value="">All programmes</option>{programmes.map((programme) => <option key={programme.id} value={programme.id}>{programme.code} · {programme.name}</option>)}</select>
      <select className="live-field" value={campusFilter} onChange={(event) => { setCampusFilter(event.target.value); setPage(0); setSelectedIds([]) }} aria-label="Filter by campus"><option value="">All campuses</option>{campuses.map((campus) => <option key={campus.id} value={campus.id}>{campus.name}</option>)}</select>
      <input className="live-field" type="number" min="1900" max={new Date().getFullYear() + 1} step="1" value={admissionYearFilter} onChange={(event) => { setAdmissionYearFilter(event.target.value); setPage(0); setSelectedIds([]) }} placeholder="Admission year" aria-label="Filter by admission year" />
      {(statusFilter || programmeFilter || campusFilter || admissionYearFilter) && <Button type="button" variant="ghost" size="sm" onClick={() => { setStatusFilter(''); setProgrammeFilter(''); setCampusFilter(''); setAdmissionYearFilter(''); setPage(0); setSelectedIds([]) }}>Clear filters</Button>}
      <div className="staff-directory-actions">
        <ExportMenu label={`Export (${total})`} disabled={loading || search.trim() !== searchTerm || total === 0} loading={exporting} onExport={(format) => void exportStudents(format)} />
        <Button type="button" size="sm" disabled={!programmes.length} onClick={() => setCreateOpen(true)}><Plus size={14} />Add student</Button>
      </div>
    </div>

    {selectedIds.length > 0 && <div className="bulk-selection-toolbar" aria-live="polite">
      <span>{selectedIds.length} selected on this page</span>
      <label className="bulk-status-action"><span>Set status</span><select value={bulkStatus} onChange={(event) => setBulkStatus(event.target.value as ApiStudentStatus | '')}><option value="">Choose status</option>{bulkStudentStatuses.map((status) => <option key={status.value} value={status.value}>{status.label}</option>)}</select></label>
      <Button type="button" variant="outline" size="sm" disabled={!bulkStatus} onClick={() => void updateSelectedStatus()}>Apply</Button>
      <Button type="button" variant="outline" size="sm" exportFormat="csv" disabled={exporting} onClick={() => void exportStudents('csv', true)}><Download size={14} />Export selected ({selectedIds.length})</Button>
      <Button type="button" variant="ghost" size="sm" onClick={() => setSelectedIds([])}>Clear</Button>
    </div>}

    {loadError && <Card className="permission-empty" role="alert"><h2>Student records unavailable</h2><p>{loadError}</p><Button type="button" variant="outline" onClick={refresh}>Retry</Button></Card>}
    {loading && <TableSkeleton rows={6} columns={9} label="Loading live student records" />}
    {!loading && !loadError && <Card className="module-table-card student-directory-card">
      <div className="table-card-head"><div className="module-title"><div className="module-title-icon module-icon-teal"><UsersRound size={19} /></div><div><h2>Student directory</h2><p>{total} matching server records</p></div></div><span className="student-directory-hint">Connected to TIMS student records</span></div>
      <div className="table-responsive" role="region" aria-label="Live student directory" tabIndex={0}><table className="data-table student-table">
        <caption className="visually-hidden">Live student directory</caption>
        <thead><tr>
          <th scope="col" className="bulk-select-cell"><input type="checkbox" checked={allSelected} onChange={togglePage} aria-label="Select all students on this page" /></th>
          <th scope="col">Avatar</th>
          <SortableTableHeader label="Student number" sortKey="studentNumber" activeSortKey={sortKey} direction={sortDirection === 'asc' ? 'ascending' : 'descending'} onSort={sortBy} />
          <SortableTableHeader label="Student" sortKey="firstName" activeSortKey={sortKey} direction={sortDirection === 'asc' ? 'ascending' : 'descending'} onSort={sortBy} />
          <th scope="col">Email</th><th scope="col">Programme</th>
          <SortableTableHeader label="Admission year" sortKey="admissionYear" activeSortKey={sortKey} direction={sortDirection === 'asc' ? 'ascending' : 'descending'} onSort={sortBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection === 'asc' ? 'ascending' : 'descending'} onSort={sortBy} />
          <th scope="col">Actions</th>
        </tr></thead>
        <tbody>{students.length ? students.map((student) => <tr key={student.id}>
          <td className="bulk-select-cell"><input type="checkbox" checked={selectedIds.includes(student.id)} onChange={() => toggleStudent(student.id)} aria-label={`Select ${studentName(student)}`} /></td>
          <td><img className="table-user-avatar" src={defaultAvatar} alt={studentName(student)} /></td>
          <td className="reference-code"><span className="copyable-id"><span>{student.studentNumber}</span><button type="button" className="copyable-id-btn" title={`Copy ${student.studentNumber}`} aria-label={`Copy student number ${student.studentNumber}`} onClick={() => void copyStudentNumber(student.studentNumber)}><Copy size={12} /></button></span></td>
          <td><strong>{studentName(student)}</strong></td>
          <td>{student.email}</td>
          <td>{programmeNames.get(student.programmeId) ?? 'Programme unavailable'}</td>
          <td>{student.admissionYear}</td>
          <td><label className="live-student-status"><span className="visually-hidden">Status for {studentName(student)}</span><select value={student.status} disabled={student.status === 'ON_HOLD' || !editableStudentStatuses.some((status) => status.value === student.status)} onChange={(event) => void updateStudentStatus(student, event.target.value as ApiStudentStatus)}>{studentStatuses.map((status) => <option key={status.value} value={status.value} disabled={!editableStudentStatuses.some((editable) => editable.value === status.value) || (student.status === 'ON_HOLD' && status.value === 'ACTIVE')}>{status.label}</option>)}</select></label></td>
          <td><TableRowActions actions={[
            { label: 'View profile', icon: Eye, onClick: () => setQuickViewStudent(student) },
            ...(can('students.manage') ? [{ label: 'Edit profile', icon: Pencil, onClick: () => setQuickEditStudent(student) }] : []),
            ...(can('students.manage') ? [
              student.accountLinked
                ? { label: 'Unlink account', icon: Unlink, onClick: () => void unlinkStudentAccount(student) }
                : { label: 'Link account', icon: Link2, onClick: () => void openAccountLink(student) },
            ] : []),
            { label: 'More actions', icon: MoreHorizontal, tone: 'info', onClick: () => { setMoreActionsStudent(student); setMoreActionsOpen(true) } },
          ]} /></td>
        </tr>) : <TableEmptyRow colSpan={9}
          message="No student records found." description="Try another search or clear the status filter." />}</tbody>
      </table></div>
      {total > 0 && <TablePagination page={page} pageSize={pageSize} total={total} onPageChange={(nextPage) => { setPage(nextPage); setSelectedIds([]) }} onPageSizeChange={(size) => { setPageSize(size); setPage(0); setSelectedIds([]) }} label="Student directory pages" />}
    </Card>}

    {quickViewStudent && <StudentQuickViewDrawer
      student={quickViewStudent}
      programmeName={programmeNames.get(quickViewStudent.programmeId) ?? 'Programme unavailable'}
      campusName={campuses.find((c) => c.id === quickViewStudent.campusId)?.name ?? 'Not assigned'}
      canManage={can('students.manage')}
      onClose={() => setQuickViewStudent(null)}
      onEdit={() => { const s = quickViewStudent; setQuickViewStudent(null); setQuickEditStudent(s) }}
    />}
    {quickEditStudent && <StudentEditDrawer
      student={quickEditStudent}
      campuses={campuses}
      onClose={() => setQuickEditStudent(null)}
      onSaved={() => { setQuickEditStudent(null); refresh() }}
    />}

    {linkingStudent && <ModalShell title="Link student account" description="Only an active, verified account in this institution with the exact student email can be linked." onClose={() => !linkingAccount && setLinkingStudent(null)} footer={<><Button type="button" variant="ghost" disabled={linkingAccount} onClick={() => setLinkingStudent(null)}>Cancel</Button>{accountCandidate && <Button type="submit" form="student-account-link-form" loading={linkingAccount} disabled={linkingAccount}>{linkingAccount ? 'Linking…' : 'Confirm account link'}</Button>}</>}>
      <p><strong>{studentName(linkingStudent)}</strong> · {linkingStudent.studentNumber} · {linkingStudent.email}</p>
      {accountCandidateLoading && <ContentSkeleton compact label="Checking for a verified matching account" />}
      {accountCandidateError && <p role="alert">{accountCandidateError}</p>}
      {!accountCandidateLoading && !accountCandidateError && !accountCandidate && <EmptyNotice>No active, verified account with this exact email was found in the institution. Create or verify the account first.</EmptyNotice>}
      {accountCandidate && <>
        <div className="settings-muted-copy"><strong>Matching verified account</strong><p>{accountCandidate.firstName} {accountCandidate.lastName} · {accountCandidate.email}</p></div>
        <form id="student-account-link-form" className="modal-form-grid" onSubmit={(event) => void linkStudentAccount(event)}>
          <label>Reason for linking<input name="reason" maxLength={1000} required /></label>
        </form>
      </>}
    </ModalShell>}

    {createOpen && <ModalShell title="Add student" description="Create a student record in the TIMS backend." onClose={() => !creating && setCreateOpen(false)} footer={<><Button type="button" variant="ghost" disabled={creating} onClick={() => setCreateOpen(false)}>Cancel</Button><Button type="submit" form="live-student-create-form" loading={creating} disabled={creating}>{creating ? 'Creating…' : 'Create student'}</Button></>}>
      <form id="live-student-create-form" className="modal-form-grid" onSubmit={(event) => void createStudent(event)}>
        <label>Student number<input name="studentNumber" maxLength={30} required /></label>
        <label>First name<input name="firstName" maxLength={80} required /></label>
        <label>Last name<input name="lastName" maxLength={80} required /></label>
        <label>Email<input name="email" type="email" required /></label>
        <label>Programme<select name="programmeId" required defaultValue=""><option value="" disabled>Select a programme</option>{programmes.map((programme) => <option key={programme.id} value={programme.id}>{programme.name} ({programme.code})</option>)}</select></label>
        <label>Admission year<input name="admissionYear" type="number" min="1900" max={new Date().getFullYear() + 1} defaultValue={new Date().getFullYear()} required /></label>
      </form>
    </ModalShell>}

    {importModalOpen && <ModalShell title="Import student records" description="Download the CSV template and upload a completed file. The server validates every row before import." onClose={() => { if (!importing) { setImportModalOpen(false); setImportFile(null); setImportProgress(null) } }} footer={<>
      <Button type="button" variant="ghost" disabled={importing} onClick={() => { setImportModalOpen(false); setImportFile(null); setImportProgress(null) }}>Cancel</Button>
      <Button type="button" disabled={!importFile || importing} loading={importing} onClick={() => importFile && void prepareImport(importFile)}>Validate file</Button>
    </>}>
      <ImportFilePicker accept=".csv,text/csv" file={importFile} onFileChange={file=>{setImportFile(file);setImportProgress(null)}}
        templateFileName="student-import-template.csv" onDownloadTemplate={downloadImportTemplate}
        progress={importProgress} disabled={importing}/>
    </ModalShell>}

    {importPreview && <ModalShell title="Import student CSV" description="Review validation before creating records. The server stores this batch and processes rows independently." onClose={() => !importing && setImportPreview(null)} footer={<>
      <Button type="button" variant="ghost" disabled={importing} onClick={() => setImportPreview(null)}>Close</Button>
      {importPreview.status === 'PREVIEWED' && <Button type="button" disabled={!importPreview.validRows || importing} onClick={() => void commitImport()}>{importing ? 'Importing…' : `Import ${importPreview.validRows} valid students`}</Button>}
      {(importPreview.status === 'FAILED' || importPreview.status === 'PARTIALLY_IMPORTED') && importPreview.failedRows > 0 && <Button type="button" disabled={importing} onClick={() => void commitImport()}>{importing ? 'Retrying…' : `Retry ${importPreview.failedRows} failed rows`}</Button>}
    </>}>
      <p role="status">{importPreview.createdRows} student records created; {importPreview.validRows} valid; {importPreview.rejectedRows} rejected; {importPreview.failedRows} failed.</p>
      <p>{importPreview.sourceFileName} · Batch {importPreview.id.slice(0, 8)} · {importPreview.status.toLowerCase()}</p>
      {importPreview.items.filter((item) => item.status !== 'PENDING' && item.status !== 'CREATED').length > 0 && <div className="import-validation-errors" role="alert"><strong>Rows requiring attention</strong><ul>{importPreview.items.filter((item) => item.status !== 'PENDING' && item.status !== 'CREATED').slice(0, 30).map((item) => <li key={item.id}>Row {item.rowNumber}: {item.errorMessage ?? item.status}</li>)}</ul></div>}
      {importPreview.items.filter((item) => item.status === 'PENDING' || item.status === 'CREATED').length > 0 && <div className="table-responsive"><table className="data-table"><thead><tr><th>Row</th><th>Student number</th><th>Name</th><th>Email</th><th>Programme</th><th>Year</th><th>Status</th></tr></thead><tbody>{importPreview.items.filter((item) => item.status === 'PENDING' || item.status === 'CREATED').slice(0, 8).map((item) => <tr key={item.id}><td>{item.rowNumber}</td><td>{item.studentNumber}</td><td>{item.firstName} {item.lastName}</td><td>{item.email}</td><td>{item.programmeCode}</td><td>{item.admissionYear}</td><td>{item.status.toLowerCase()}</td></tr>)}</tbody></table>{importPreview.items.filter((item) => item.status === 'PENDING' || item.status === 'CREATED').length > 8 && <small>Showing the first 8 processable rows.</small>}</div>}
      {importPreview.status === 'PREVIEWED' && <p className="settings-muted-copy">The importer requires studentNumber, firstName, lastName, email, programmeCode, and admissionYear columns. Use the downloadable CSV template.</p>}
      {importHistory.length > 0 && <div className="settings-muted-copy"><strong>Recent import batches</strong><ul>{importHistory.slice(0, 5).map((batch) => <li key={batch.id}>{batch.sourceFileName}: {batch.status.toLowerCase()} — {batch.createdRows} created, {batch.rejectedRows} rejected, {batch.failedRows} failed</li>)}</ul></div>}
    </ModalShell>}

    {moreActionsOpen && moreActionsStudent && <ModalShell title="More actions" description={`Additional actions for ${studentName(moreActionsStudent)}.`} icon={<MoreHorizontal size={20} />} onClose={() => { setMoreActionsOpen(false); setMoreActionsStudent(null) }} footer={<Button type="button" variant="ghost" onClick={() => { setMoreActionsOpen(false); setMoreActionsStudent(null) }}>Close</Button>}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
        {moreActionsStudent.status !== 'ON_HOLD' && editableStudentStatuses.some((s) => s.value === moreActionsStudent.status) && can('students.manage') && (
          <Button type="button" size="sm" onClick={() => { setMoreActionsOpen(false); setMoreActionsStudent(null); void updateStudentStatus(moreActionsStudent, moreActionsStudent.status === 'ACTIVE' ? 'ON_HOLD' : 'ACTIVE') }}>
            {moreActionsStudent.status === 'ACTIVE' ? 'Place on hold' : 'Set active'}
          </Button>
        )}
        <Button type="button" size="sm" onClick={() => { setMoreActionsOpen(false); setMoreActionsStudent(null); void navigate(`/academic?search=${encodeURIComponent(moreActionsStudent.studentNumber)}`) }}>
          Results & registrations
        </Button>
        <Button type="button" size="sm" onClick={() => { setMoreActionsOpen(false); setMoreActionsStudent(null); void navigate(`/finance?search=${encodeURIComponent(moreActionsStudent.studentNumber)}`) }}>
          Financial clearance
        </Button>
        <Button type="button" size="sm" onClick={() => { setMoreActionsOpen(false); setMoreActionsStudent(null); void navigate(`/students/sponsors?search=${encodeURIComponent(moreActionsStudent.studentNumber)}`) }}>
          View sponsors
        </Button>
        {can('students.manage') && (
          <Button type="button" size="sm" onClick={() => { setMoreActionsOpen(false); setMoreActionsStudent(null); void navigate(`/settings?search=${encodeURIComponent(moreActionsStudent.email)}`) }}>
            Reset password / credentials
          </Button>
        )}
        <Button type="button" size="sm" onClick={() => { setMoreActionsOpen(false); setMoreActionsStudent(null); void copyStudentNumber(moreActionsStudent.studentNumber) }}>
          Copy student number
        </Button>
        {can('students.manage') && !['WITHDRAWN', 'GRADUATED'].includes(moreActionsStudent.status) && (
          <Button type="button" size="sm" variant="outline" tone="danger" onClick={() => {
            void confirmAction({
              title: `Withdraw ${studentName(moreActionsStudent)}?`,
              text: 'Withdrawal is governed by an approved lifecycle request and creates an audit trail. Open the lifecycle requests workflow to proceed?',
              confirmText: 'Open lifecycle requests',
              tone: 'warning',
            }).then((confirmed) => {
              if (confirmed) { setMoreActionsOpen(false); setMoreActionsStudent(null); void navigate(`/students/lifecycle?search=${encodeURIComponent(moreActionsStudent.studentNumber)}`) }
            })
          }}>
            Withdraw student
          </Button>
        )}
      </div>
    </ModalShell>}
  </>
}

function StudentQuickViewDrawer({ student, programmeName, campusName, canManage, onClose, onEdit }: {
  student: ApiStudent
  programmeName: string
  campusName: string
  canManage: boolean
  onClose: () => void
  onEdit: () => void
}) {
  const [profile, setProfile] = useState<ApiStudentProfile | null>(null)
  const [history, setHistory] = useState<ApiStudentStatusHistory[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.studentProfile(student.id),
      admissionsApi.studentStatusHistory(student.id).catch(() => [] as ApiStudentStatusHistory[]),
    ]).then(([p, h]) => {
      if (!active) return
      setProfile(p)
      setHistory(h)
    }).catch((err) => {
      if (active) setError(err instanceof Error ? err.message : 'Student profile could not be loaded.')
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [student.id])

  const fullName = `${student.firstName} ${student.lastName}`.trim()
  return <ModalShell
    variant="drawer"
    className="staff-details-drawer"
    title={fullName}
    description={`${student.studentNumber} · ${programmeName}`}
    icon={<UserRound size={20} />}
    onClose={onClose}
    footer={<>
      <Button type="button" variant="ghost" onClick={onClose}>Close</Button>
      {canManage && <Button type="button" onClick={onEdit}><Pencil size={14} />Edit student</Button>}
    </>}
  >
    {loading ? <OverviewSkeleton label="Loading student profile" /> : error ? <Card className="permission-empty"><p>{error}</p></Card> : (
      <div className="application-details">
        <section className="application-details-hero">
          <img className="table-user-avatar" style={{ width: 52, height: 52 }} src={defaultAvatar} alt={fullName} />
          <div className="application-details-hero-copy">
            <h3>{fullName}</h3>
            <span>{student.email}{profile?.phone ? ` · ${profile.phone}` : ''}</span>
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 4 }}>
              <Badge tone={student.status === 'ACTIVE' ? 'success' : student.status === 'ON_HOLD' ? 'warning' : 'neutral'}>{statusLabel(student.status)}</Badge>
              <Badge tone={student.accountLinked ? 'success' : 'neutral'}>{student.accountLinked ? 'Account linked' : 'No linked account'}</Badge>
              <span className="application-details-reference">{student.studentNumber}</span>
            </div>
          </div>
        </section>

        <section className="application-details-section">
          <div className="student-section-heading"><UsersRound size={15} /><h3>Academic &amp; personal details</h3></div>
          <dl className="application-details-grid">
            <div className="application-detail-field"><dt>Student number</dt><dd>{student.studentNumber}</dd></div>
            <div className="application-detail-field"><dt>Programme</dt><dd>{programmeName}</dd></div>
            <div className="application-detail-field"><dt>Campus</dt><dd>{campusName}</dd></div>
            <div className="application-detail-field"><dt>Admission year</dt><dd>{student.admissionYear}</dd></div>
            <div className="application-detail-field"><dt>Phone</dt><dd>{profile?.phone || 'Not provided'}</dd></div>
            <div className="application-detail-field"><dt>Date of birth</dt><dd>{profile?.dateOfBirth || 'Not provided'}</dd></div>
            <div className="application-detail-field"><dt>Gender</dt><dd>{profile?.gender || 'Not provided'}</dd></div>
            <div className="application-detail-field"><dt>Address</dt><dd>{profile?.address || 'Not provided'}</dd></div>
          </dl>
        </section>

        <section className="application-details-section">
          <div className="student-section-heading"><ShieldCheck size={15} /><h3>Next of kin / emergency contact</h3></div>
          <dl className="application-details-grid">
            <div className="application-detail-field"><dt>Name</dt><dd>{profile?.nextOfKinName || 'Not provided'}</dd></div>
            <div className="application-detail-field"><dt>Relationship</dt><dd>{profile?.nextOfKinRelationship || 'Not provided'}</dd></div>
            <div className="application-detail-field"><dt>Phone</dt><dd>{profile?.nextOfKinPhone || 'Not provided'}</dd></div>
            <div className="application-detail-field"><dt>Email</dt><dd>{profile?.nextOfKinEmail || 'Not provided'}</dd></div>
          </dl>
        </section>

        {history.length > 0 && (
          <section className="application-details-section">
            <div className="student-section-heading"><FileSpreadsheet size={15} /><h3>Status history ({history.length})</h3></div>
            <ol className="admissions-history">
              {history.slice(0, 6).map((h) => (
                <li key={h.id}><strong>{h.newStatus}</strong> — {h.reason} <small>({new Date(h.changedAt).toLocaleDateString()})</small></li>
              ))}
            </ol>
          </section>
        )}
      </div>
    )}
  </ModalShell>
}

function StudentEditDrawer({ student, campuses, onClose, onSaved }: {
  student: ApiStudent
  campuses: ApiCampus[]
  onClose: () => void
  onSaved: () => void
}) {
  const [profile, setProfile] = useState<ApiStudentProfile | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [campusId, setCampusId] = useState(student.campusId ?? '')

  useEffect(() => {
    let active = true
    setLoading(true)
    void admissionsApi.studentProfile(student.id).then((res) => {
      if (active) setProfile(res)
    }).catch((err) => {
      toast.error(err instanceof Error ? err.message : 'Student profile could not be loaded.')
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [student.id])

  const save = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSaving(true)
    try {
      await admissionsApi.updateStudentProfile(student.id, {
        phone: String(form.get('phone')).trim() || null,
        dateOfBirth: String(form.get('dateOfBirth')) || null,
        gender: String(form.get('gender')).trim() || null,
        address: String(form.get('address')).trim() || null,
        nextOfKinName: String(form.get('nextOfKinName')).trim() || null,
        nextOfKinRelationship: String(form.get('nextOfKinRelationship')).trim() || null,
        nextOfKinPhone: String(form.get('nextOfKinPhone')).trim() || null,
        nextOfKinEmail: String(form.get('nextOfKinEmail')).trim() || null,
      })
      if (campusId !== (student.campusId ?? '') && campusId) {
        await admissionsApi.assignStudentCampus(student.id, campusId)
      }
      toast.success('Student profile updated.')
      onSaved()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Student profile could not be updated.')
    } finally {
      setSaving(false)
    }
  }

  return <ModalShell
    variant="drawer"
    className="staff-details-drawer"
    title={`Edit ${studentName(student)}`}
    description={`${student.studentNumber} · Update contact, personal, campus placement, and next-of-kin details.`}
    icon={<Pencil size={20} />}
    onClose={onClose}
    footer={<>
      <Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="edit-student-drawer-form" loading={saving} disabled={loading}>Save changes</Button>
    </>}
  >
    {loading ? <ContentSkeleton label="Loading student profile" /> : (
      <form id="edit-student-drawer-form" className="modal-form-grid" onSubmit={(event) => void save(event)}>
        <div className="modal-form-wide" style={{ borderBottom: '1px solid var(--border)', paddingBottom: 6 }}>
          <strong>Personal &amp; contact</strong>
        </div>
        <label>Student number<input value={student.studentNumber} readOnly disabled /></label>
        <label>Institutional email<input value={student.email} readOnly disabled /></label>
        <label>Phone<input name="phone" defaultValue={profile?.phone ?? ''} maxLength={40} placeholder="e.g. +256 700 123 456" /></label>
        <label>Date of birth<input name="dateOfBirth" type="date" defaultValue={profile?.dateOfBirth ?? ''} /></label>
        <label>Gender<select name="gender" defaultValue={profile?.gender ?? ''}>
          <option value="">Not specified</option>
          <option value="Female">Female</option>
          <option value="Male">Male</option>
          <option value="Other">Other</option>
        </select></label>
        <label>Campus placement<select value={campusId} onChange={(e) => setCampusId(e.target.value)}>
          <option value="">Not assigned</option>
          {campuses.map((c) => <option key={c.id} value={c.id}>{c.name} ({c.code})</option>)}
        </select></label>
        <label className="modal-form-wide">Address<input name="address" defaultValue={profile?.address ?? ''} maxLength={250} placeholder="e.g. Plot 14, Makerere Hill Road, Kampala" /></label>

        <div className="modal-form-wide" style={{ borderBottom: '1px solid var(--border)', paddingBottom: 6, marginTop: 6 }}>
          <strong>Next of kin / emergency contact</strong>
        </div>
        <label>Full name<input name="nextOfKinName" defaultValue={profile?.nextOfKinName ?? ''} maxLength={120} placeholder="e.g. Sarah Namukasa" /></label>
        <label>Relationship<input name="nextOfKinRelationship" defaultValue={profile?.nextOfKinRelationship ?? ''} maxLength={60} placeholder="e.g. Mother / Guardian" /></label>
        <label>Phone<input name="nextOfKinPhone" defaultValue={profile?.nextOfKinPhone ?? ''} maxLength={40} placeholder="e.g. +256 700 987 654" /></label>
        <label>Email<input name="nextOfKinEmail" type="email" defaultValue={profile?.nextOfKinEmail ?? ''} maxLength={180} placeholder="e.g. sarah.namukasa@example.com" /></label>
      </form>
    )}
  </ModalShell>
}
