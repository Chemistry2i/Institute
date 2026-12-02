import { useEffect, useMemo, useState, type ChangeEvent, type FormEvent } from 'react'
import { Download, FileSpreadsheet, Plus, Search, ShieldCheck, Upload, UsersRound } from 'lucide-react'
import toast from 'react-hot-toast'
import { useAppContext } from '../app-context'
import { admissionsApi, type ApiProgramme, type ApiStudent, type ApiStudentStatus } from '../admissions-api'
import { downloadCsv } from '../csv'
import { Button, Card, KpiCard, SortableTableHeader, TablePagination, TableSkeleton } from './ui'
import { ModalShell } from './ModuleWorkspace'

const studentStatuses: Array<{ value: ApiStudentStatus; label: string }> = [
  { value: 'ACTIVE', label: 'Active' },
  { value: 'ON_HOLD', label: 'On hold' },
  { value: 'GRADUATING', label: 'Graduating' },
  { value: 'GRADUATED', label: 'Graduated' },
  { value: 'WITHDRAWN', label: 'Withdrawn' },
]
const editableStudentStatuses: Array<{ value: ApiStudentStatus; label: string }> = studentStatuses
  .filter((status) => status.value === 'ACTIVE' || status.value === 'ON_HOLD')
const bulkStudentStatuses = editableStudentStatuses.filter((status) => status.value === 'ON_HOLD')

type ImportStudent = {
  studentNumber: string
  firstName: string
  lastName: string
  email: string
  programmeId: string
  programmeCode: string
  admissionYear: number
  rowNumber: number
}

type ImportPreview = {
  valid: ImportStudent[]
  errors: string[]
  result?: { created: number; errors: string[] }
}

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

function parseCsv(text: string) {
  const rows: string[][] = []
  let row: string[] = []
  let cell = ''
  let quoted = false
  const input = text.replace(/^\uFEFF/, '')

  for (let index = 0; index < input.length; index += 1) {
    const character = input[index]
    if (quoted) {
      if (character === '"' && input[index + 1] === '"') {
        cell += '"'
        index += 1
      } else if (character === '"') {
        quoted = false
      } else {
        cell += character
      }
    } else if (character === '"' && cell.length === 0) {
      quoted = true
    } else if (character === ',') {
      row.push(cell)
      cell = ''
    } else if (character === '\n' || character === '\r') {
      if (character === '\r' && input[index + 1] === '\n') index += 1
      row.push(cell)
      if (row.some((value) => value.trim())) rows.push(row)
      row = []
      cell = ''
    } else {
      cell += character
    }
  }
  if (quoted) throw new Error('The CSV file contains an unclosed quoted field.')
  row.push(cell)
  if (row.some((value) => value.trim())) rows.push(row)
  return rows
}

export function LiveStudentDirectory() {
  const { can } = useAppContext()
  const [students, setStudents] = useState<ApiStudent[]>([])
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [search, setSearch] = useState('')
  const [searchTerm, setSearchTerm] = useState('')
  const [statusFilter, setStatusFilter] = useState<ApiStudentStatus | ''>('')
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
  const [importPreview, setImportPreview] = useState<ImportPreview | null>(null)
  const [importing, setImporting] = useState(false)
  const [exporting, setExporting] = useState(false)

  const programmeNames = useMemo(() => new Map(programmes.map((programme) => [programme.id, programme.name])), [programmes])
  const allSelected = students.length > 0 && students.every((student) => selectedIds.includes(student.id))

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
    admissionsApi.students(searchTerm, statusFilter, page, pageSize, `${sortKey},${sortDirection}`)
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
  }, [page, pageSize, reloadKey, searchTerm, sortDirection, sortKey, statusFilter])

  useEffect(() => {
    let active = true
    admissionsApi.catalog().then(({ programmes: results }) => {
      if (active) setProgrammes(results)
    }).catch((error: unknown) => {
      if (active) toast.error(error instanceof Error ? `Programmes unavailable: ${error.message}` : 'Programmes could not be loaded.')
    })
    return () => { active = false }
  }, [])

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
    try {
      let exported = students.filter((student) => !selectedOnly || selectedIds.includes(student.id))
      if (!selectedOnly) {
        const firstPage = await admissionsApi.students(searchTerm, statusFilter, 0, 200, `${sortKey},${sortDirection}`)
        exported = [...firstPage.content]
        for (let nextPage = 1; nextPage < firstPage.totalPages; nextPage += 1) {
          const response = await admissionsApi.students(searchTerm, statusFilter, nextPage, 200, `${sortKey},${sortDirection}`)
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
        downloadJson('student-directory.json', { exportedAt: new Date().toISOString(), filters: { query: searchTerm, status: statusFilter || null }, students: rows })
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

  const prepareImport = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    if (!file) return
    try {
      if (file.size > 2_000_000) throw new Error('Import files must be smaller than 2 MB.')
      const rows = parseCsv(await file.text())
      if (rows.length < 2) throw new Error('The CSV must include a header and at least one student row.')
      if (rows.length > 501) throw new Error('Import no more than 500 students per batch.')
      const headers = rows[0].map((header) => header.trim().toLowerCase())
      const columnIndexes = importHeaders.map((header) => headers.indexOf(header.toLowerCase()))
      const missingHeaders = importHeaders.filter((_, index) => columnIndexes[index] < 0)
      if (missingHeaders.length) throw new Error(`Missing required columns: ${missingHeaders.join(', ')}.`)
      if (!programmes.length) throw new Error('Programme records must load before importing students.')

      const programmesByCode = new Map(programmes.map((programme) => [programme.code.toLowerCase(), programme]))
      const seenNumbers = new Set<string>()
      const seenEmails = new Set<string>()
      const valid: ImportStudent[] = []
      const errors: string[] = []
      rows.slice(1).forEach((row, index) => {
        const rowNumber = index + 2
        const value = (header: string) => row[columnIndexes[importHeaders.indexOf(header)]]?.trim() ?? ''
        const studentNumber = value('studentNumber')
        const firstName = value('firstName')
        const lastName = value('lastName')
        const email = value('email')
        const programmeCode = value('programmeCode')
        const admissionYearText = value('admissionYear')
        const programme = programmesByCode.get(programmeCode.toLowerCase())
        const admissionYear = Number(admissionYearText)
        const rowErrors: string[] = []
        if (!studentNumber || !firstName || !lastName || !email || !programmeCode || !admissionYearText) rowErrors.push('required values are missing')
        if (email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) rowErrors.push('email is invalid')
        if (admissionYearText && (!Number.isInteger(admissionYear) || admissionYear < 1900 || admissionYear > new Date().getFullYear() + 1)) rowErrors.push('admission year is invalid')
        if (!programme) rowErrors.push(`programme code "${programmeCode}" was not found`)
        if (studentNumber && seenNumbers.has(studentNumber.toLowerCase())) rowErrors.push('student number is duplicated in this file')
        if (email && seenEmails.has(email.toLowerCase())) rowErrors.push('email is duplicated in this file')
        if (studentNumber) seenNumbers.add(studentNumber.toLowerCase())
        if (email) seenEmails.add(email.toLowerCase())
        if (rowErrors.length) {
          errors.push(`Row ${rowNumber}: ${rowErrors.join('; ')}.`)
          return
        }
        valid.push({ studentNumber, firstName, lastName, email, programmeId: programme!.id, programmeCode, admissionYear, rowNumber })
      })
      setImportPreview({ valid, errors })
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The CSV file could not be read.')
      setImportPreview(null)
    } finally {
      event.target.value = ''
    }
  }

  const commitImport = async () => {
    if (!importPreview?.valid.length || importing) return
    setImporting(true)
    let created = 0
    const errors = [...importPreview.errors]
    for (const student of importPreview.valid) {
      try {
        await admissionsApi.createStudent({
          studentNumber: student.studentNumber,
          firstName: student.firstName,
          lastName: student.lastName,
          email: student.email,
          programmeId: student.programmeId,
          admissionYear: student.admissionYear,
        })
        created += 1
      } catch (error) {
        errors.push(`Row ${student.rowNumber} (${student.studentNumber}): ${error instanceof Error ? error.message : 'Could not create record.'}`)
      }
    }
    setImporting(false)
    setImportPreview({ ...importPreview, result: { created, errors } })
    if (created) refresh()
    if (errors.length) toast.error(`${created} students imported; ${errors.length} row(s) need attention.`)
    else toast.success(`${created} students imported.`)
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
    const reason = window.prompt(`Reason for changing ${studentName(student)}'s status:`)?.trim()
    if (!reason) return
    try {
      await admissionsApi.changeStudentStatus(student.id, status, reason)
      toast.success(`${studentName(student)} moved to ${statusLabel(status)}.`)
      refresh()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Student status could not be updated.')
    }
  }

  const updateSelectedStatus = async () => {
    if (!bulkStatus || selectedIds.length === 0) return
    if (!bulkStudentStatuses.some((option) => option.value === bulkStatus)) return
    const reason = window.prompt('Reason for this status change:')?.trim()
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

  return <>
    <section className="stats-grid student-kpi-grid" aria-label="Live student record summary">
      <KpiCard label="Matching students" value={`${total}`} detail="Live server results" tone="blue" icon={UsersRound} />
      <KpiCard label="Active on page" value={`${activeOnPage}`} detail="Current result page" tone="teal" icon={UsersRound} />
      <KpiCard label="On hold on page" value={`${holdOnPage}`} detail="Current result page" tone="amber" icon={ShieldCheck} />
      <KpiCard label="Page" value={`${page + 1}`} detail={`of ${Math.max(1, Math.ceil(total / pageSize))}`} tone="purple" icon={FileSpreadsheet} />
    </section>

    <div className="module-toolbar student-toolbar">
      <label className="toolbar-search"><Search size={16} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search name, student number, or email" aria-label="Search live student records" /></label>
      <label className="student-status-filter"><span className="visually-hidden">Filter by status</span><select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value as ApiStudentStatus | ''); setPage(0); setSelectedIds([]) }} aria-label="Filter by student status"><option value="">All statuses</option>{studentStatuses.map((status) => <option key={status.value} value={status.value}>{status.label}</option>)}</select></label>
      <div className="toolbar-actions">
        <Button type="button" variant="outline" size="sm" onClick={downloadImportTemplate}><Download size={14} />CSV template</Button>
        <label className="ui-button ui-button-outline ui-button-sm live-student-import"><Upload size={14} />Import CSV<input type="file" accept=".csv,text/csv" onChange={(event) => void prepareImport(event)} aria-label="Import student CSV" /></label>
        <Button type="button" variant="outline" size="sm" disabled={loading || exporting || search.trim() !== searchTerm || total === 0} onClick={() => void exportStudents('csv')}><Download size={14} />{exporting ? 'Exporting…' : 'Export all CSV'}</Button>
        <Button type="button" variant="outline" size="sm" disabled={loading || exporting || search.trim() !== searchTerm || total === 0} onClick={() => void exportStudents('json')}><Download size={14} />{exporting ? 'Exporting…' : 'Export all JSON'}</Button>
        <Button type="button" size="sm" disabled={!programmes.length} onClick={() => setCreateOpen(true)}><Plus size={14} />Add student</Button>
      </div>
    </div>

    {selectedIds.length > 0 && <div className="bulk-selection-toolbar" aria-live="polite">
      <span>{selectedIds.length} selected on this page</span>
      <label className="bulk-status-action"><span>Set status</span><select value={bulkStatus} onChange={(event) => setBulkStatus(event.target.value as ApiStudentStatus | '')}><option value="">Choose status</option>{bulkStudentStatuses.map((status) => <option key={status.value} value={status.value}>{status.label}</option>)}</select></label>
      <Button type="button" variant="outline" size="sm" disabled={!bulkStatus} onClick={() => void updateSelectedStatus()}>Apply</Button>
      <Button type="button" variant="outline" size="sm" disabled={exporting} onClick={() => void exportStudents('csv', true)}><Download size={14} />Export selected</Button>
      <Button type="button" variant="ghost" size="sm" onClick={() => setSelectedIds([])}>Clear</Button>
    </div>}

    {loadError && <Card className="permission-empty" role="alert"><h2>Student records unavailable</h2><p>{loadError}</p><Button type="button" variant="outline" onClick={refresh}>Retry</Button></Card>}
    {loading && <TableSkeleton rows={6} columns={7} label="Loading live student records" />}
    {!loading && !loadError && <Card className="module-table-card student-directory-card">
      <div className="table-card-head"><div className="module-title"><div className="module-title-icon module-icon-teal"><UsersRound size={19} /></div><div><h2>Student directory</h2><p>{total} matching server records</p></div></div><span className="student-directory-hint">Connected to TIMS student records</span></div>
      <div className="table-responsive" role="region" aria-label="Live student directory" tabIndex={0}><table className="data-table student-table">
        <caption className="visually-hidden">Live student directory</caption>
        <thead><tr>
          <th scope="col" className="bulk-select-cell"><input type="checkbox" checked={allSelected} onChange={togglePage} aria-label="Select all students on this page" /></th>
          <SortableTableHeader label="Student number" sortKey="studentNumber" activeSortKey={sortKey} direction={sortDirection === 'asc' ? 'ascending' : 'descending'} onSort={sortBy} />
          <SortableTableHeader label="Student" sortKey="firstName" activeSortKey={sortKey} direction={sortDirection === 'asc' ? 'ascending' : 'descending'} onSort={sortBy} />
          <th scope="col">Email</th><th scope="col">Programme</th>
          <SortableTableHeader label="Admission year" sortKey="admissionYear" activeSortKey={sortKey} direction={sortDirection === 'asc' ? 'ascending' : 'descending'} onSort={sortBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection === 'asc' ? 'ascending' : 'descending'} onSort={sortBy} />
        </tr></thead>
        <tbody>{students.length ? students.map((student) => <tr key={student.id}>
          <td className="bulk-select-cell"><input type="checkbox" checked={selectedIds.includes(student.id)} onChange={() => toggleStudent(student.id)} aria-label={`Select ${studentName(student)}`} /></td>
          <td className="reference-code">{student.studentNumber}</td>
          <td><strong>{studentName(student)}</strong></td>
          <td>{student.email}</td>
          <td>{programmeNames.get(student.programmeId) ?? 'Programme unavailable'}</td>
          <td>{student.admissionYear}</td>
          <td><label className="live-student-status"><span className="visually-hidden">Status for {studentName(student)}</span><select value={student.status} disabled={student.status === 'ON_HOLD' || !editableStudentStatuses.some((status) => status.value === student.status)} onChange={(event) => void updateStudentStatus(student, event.target.value as ApiStudentStatus)}>{studentStatuses.map((status) => <option key={status.value} value={status.value} disabled={!editableStudentStatuses.some((editable) => editable.value === status.value) || (student.status === 'ON_HOLD' && status.value === 'ACTIVE')}>{status.label}</option>)}</select></label></td>
        </tr>) : <tr><td colSpan={7}><div className="table-empty-state"><strong>No student records found.</strong><span>Try another search or clear the status filter.</span></div></td></tr>}</tbody>
      </table></div>
      {total > 0 && <TablePagination page={page} pageSize={pageSize} total={total} onPageChange={(nextPage) => { setPage(nextPage); setSelectedIds([]) }} onPageSizeChange={(size) => { setPageSize(size); setPage(0); setSelectedIds([]) }} label="Student directory pages" />}
    </Card>}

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

    {importPreview && <ModalShell title="Import student CSV" description="Review validation before creating records. The backend saves valid rows individually; completed rows are not rolled back if a later row fails." onClose={() => !importing && setImportPreview(null)} footer={<><Button type="button" variant="ghost" disabled={importing} onClick={() => setImportPreview(null)}>Close</Button>{!importPreview.result && <Button type="button" disabled={!importPreview.valid.length || importing} onClick={() => void commitImport()}>{importing ? 'Importing…' : `Import ${importPreview.valid.length} valid students`}</Button>}</>}>
      {importPreview.result && <p role="status">{importPreview.result.created} student records created.</p>}
      <p>{importPreview.valid.length} valid row(s) ready; {importPreview.errors.length} row(s) need correction.</p>
      {importPreview.errors.length > 0 && <div className="import-validation-errors" role="alert"><strong>Rows requiring attention</strong><ul>{importPreview.errors.map((error) => <li key={error}>{error}</li>)}</ul></div>}
      {importPreview.valid.length > 0 && <div className="table-responsive"><table className="data-table"><thead><tr><th>Row</th><th>Student number</th><th>Name</th><th>Programme</th><th>Year</th></tr></thead><tbody>{importPreview.valid.slice(0, 8).map((student) => <tr key={student.rowNumber}><td>{student.rowNumber}</td><td>{student.studentNumber}</td><td>{student.firstName} {student.lastName}</td><td>{student.programmeCode}</td><td>{student.admissionYear}</td></tr>)}</tbody></table>{importPreview.valid.length > 8 && <small>Showing the first 8 valid rows.</small>}</div>}
      {!importPreview.result && <p className="settings-muted-copy">The importer requires studentNumber, firstName, lastName, email, programmeCode, and admissionYear columns. Use the downloadable CSV template.</p>}
      {importPreview.result?.errors.length ? <div className="import-validation-errors" role="alert"><strong>Import results</strong><ul>{importPreview.result.errors.map((error) => <li key={error}>{error}</li>)}</ul></div> : null}
    </ModalShell>}
  </>
}
