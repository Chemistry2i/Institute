import { useEffect, useState, type FormEvent } from 'react'
import Papa from 'papaparse'
import toast from 'react-hot-toast'
import { CalendarDays, ClipboardList, FileText, Plus, RefreshCw, Upload, X } from 'lucide-react'
import { admissionsApi, type ApiAcademicPeriod, type ApiAssessmentComponent, type ApiAssessmentMark, type ApiAssignedStudent, type ApiCourseResult, type ApiCourseUnit, type ApiExamPaper, type ApiExamTimetable, type ApiGradingScale, type ApiLecturerOffering, type ApiOffering, type ApiResultCorrection } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { downloadCsv } from '../../csv'
import { maskDatabaseId } from '../../lib/formatters'
import { EntitySearchSelect, StudentSearchSelect, type StudentSearchOption } from '../shared/EntitySearchSelect'
import { Badge, Button, Card, EmptyState, ErrorState, ExportMenu, SortableTableHeader, TableEmptyRow, TablePagination, TableSkeleton, ToolbarSearch, sortTableRows, type TableSortDirection } from '../shared/ui'
import { ImportFilePicker, type ImportProgress } from '../shared/ImportFilePicker'
import { ModalShell } from '../shared/ModuleWorkspace'

function examStatusTone(status:string): 'neutral'|'success'|'warning'|'danger'|'info' {
  if(['APPROVED','SCHEDULED','PUBLISHED'].includes(status))return 'success'
  if(['REJECTED','CANCELLED'].includes(status))return 'danger'
  if(['SUBMITTED','UNDER_REVIEW','MODERATED'].includes(status))return 'warning'
  return 'info'
}

export function LiveExaminations({ path }: { path:string }) {
  const { can } = useAppContext()
  if (path.endsWith('/marks-entry') && can('teaching:lecturer:self:read') && !can('examinations.manage')) {
    return <LecturerMarksEntry canWrite={can('teaching:lecturer:self:write')} />
  }
  return <ExaminationOperations path={path} />
}

type LecturerMarkImportRow = {
  rowNumber: number
  studentNumber: string
  score: number | null
  studentId: string | null
  issue: string | null
  imported?: boolean
}

function LecturerMarksEntry({ canWrite }: { canWrite: boolean }) {
  const [offerings, setOfferings] = useState<ApiLecturerOffering[]>([])
  const [roster, setRoster] = useState<ApiAssignedStudent[]>([])
  const [components, setComponents] = useState<ApiAssessmentComponent[]>([])
  const [marks, setMarks] = useState<ApiAssessmentMark[]>([])
  const [offeringId, setOfferingId] = useState('')
  const [componentId, setComponentId] = useState('')
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const [selectedStudentId, setSelectedStudentId] = useState('')
  const [score, setScore] = useState('')
  const [offeringsLoading, setOfferingsLoading] = useState(true)
  const [detailsLoading, setDetailsLoading] = useState(false)
  const [marksLoading, setMarksLoading] = useState(false)
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')
  const [recordDialogOpen, setRecordDialogOpen] = useState(false)
  const [importDialogOpen, setImportDialogOpen] = useState(false)
  const [importFile, setImportFile] = useState<File | null>(null)
  const [importRows, setImportRows] = useState<LecturerMarkImportRow[]>([])
  const [importError, setImportError] = useState('')
  const [importMessage, setImportMessage] = useState('')
  const [importProgress, setImportProgress] = useState<ImportProgress | null>(null)
  const [importing, setImporting] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0)

  useEffect(() => {
    let active = true
    setOfferingsLoading(true)
    setError('')
    void admissionsApi.lecturerExaminationOfferings()
      .then(rows => {
        if (!active) return
        setOfferings(rows)
        setOfferingId(current => rows.some(row => row.id === current) ? current : rows[0]?.id ?? '')
      })
      .catch(reason => {
        if (active) setError(reason instanceof Error ? reason.message : 'Assigned course offerings could not be loaded.')
      })
      .finally(() => { if (active) setOfferingsLoading(false) })
    return () => { active = false }
  }, [refreshKey])

  useEffect(() => {
    let active = true
    if (!offeringId) {
      setComponents([])
      setRoster([])
      setComponentId('')
      setDetailsLoading(false)
      return () => { active = false }
    }
    setDetailsLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.lecturerAssessmentComponents(offeringId),
      admissionsApi.lecturerAssessmentRoster(offeringId),
    ])
      .then(([componentRows, rosterRows]) => {
        if (!active) return
        setComponents(componentRows)
        setRoster(rosterRows)
        setComponentId(current => componentRows.some(row => row.id === current) ? current : componentRows[0]?.id ?? '')
      })
      .catch(reason => {
        if (active) setError(reason instanceof Error ? reason.message : 'Assigned assessment data could not be loaded.')
      })
      .finally(() => { if (active) setDetailsLoading(false) })
    return () => { active = false }
  }, [offeringId, refreshKey])

  useEffect(() => {
    let active = true
    if (!componentId) {
      setMarks([])
      setMarksLoading(false)
      return () => { active = false }
    }
    setMarksLoading(true)
    void admissionsApi.lecturerAssessmentMarks(componentId)
      .then(rows => { if (active) setMarks(rows) })
      .catch(reason => {
        if (active) setError(reason instanceof Error ? reason.message : 'Assessment marks could not be loaded.')
      })
      .finally(() => { if (active) setMarksLoading(false) })
    return () => { active = false }
  }, [componentId, refreshKey])

  const marksByStudentId = new Map(marks.map(mark => [mark.studentId, mark]))
  const selectedComponent = components.find(component => component.id === componentId)
  const selectedOffering = offerings.find(offering => offering.id === offeringId)
  const editableRoster = roster.filter(student => {
    const mark = marksByStudentId.get(student.id)
    return !mark || mark.status === 'DRAFT'
  })
  const filteredRoster = roster.filter(student => {
    const mark = marksByStudentId.get(student.id)
    const query = search.trim().toLowerCase()
    const matchesSearch = !query || `${student.studentNumber} ${student.firstName} ${student.lastName}`.toLowerCase().includes(query)
    const studentStatus = mark?.status ?? 'NOT_ENTERED'
    return matchesSearch && (statusFilter === 'ALL' || studentStatus === statusFilter)
  })
  const visibleRoster = filteredRoster.slice(page * pageSize, (page + 1) * pageSize)
  const loading = offeringsLoading || detailsLoading || marksLoading
  const readyImportCount = importRows.filter(row => row.studentId !== null && row.score !== null && !row.issue && !row.imported).length
  const duplicateImportCount = importRows.filter(row => row.issue?.toLowerCase().includes('duplicate') && !row.imported).length
  const invalidImportCount = importRows.filter(row => row.issue && !row.imported
    && !row.issue.toLowerCase().includes('duplicate')).length

  const openRecordDialog = (student: ApiAssignedStudent) => {
    const existing = marksByStudentId.get(student.id)
    setSelectedStudentId(student.id)
    setScore(existing ? String(existing.score) : '')
    setActionError('')
    setRecordDialogOpen(true)
  }

  const startRecordDialog = () => {
    setSelectedStudentId('')
    setScore('')
    setActionError('')
    setRecordDialogOpen(true)
  }

  const clearFilters = () => {
    setSearch('')
    setStatusFilter('ALL')
    setPage(0)
  }

  const exportMarks = (format: 'csv' | 'json') => {
    const records = filteredRoster.map(student => {
      const mark = marksByStudentId.get(student.id)
      return {
        studentNumber: student.studentNumber,
        student: `${student.firstName} ${student.lastName}`,
        score: mark?.score ?? '',
        status: mark?.status ?? 'NOT_ENTERED',
        course: selectedOffering ? `${selectedOffering.courseCode} · ${selectedOffering.courseTitle}` : '',
        component: selectedComponent?.name ?? '',
      }
    })
    if (format === 'csv') {
      downloadCsv('assigned-marks.csv', ['Student number', 'Student', 'Score', 'Status', 'Course', 'Assessment component'],
        records.map(record => [record.studentNumber, record.student, record.score, record.status, record.course, record.component]))
      toast.success(`${records.length} assigned mark record${records.length === 1 ? '' : 's'} exported.`)
      return
    }
    const url = URL.createObjectURL(new Blob([JSON.stringify(records, null, 2)], { type: 'application/json' }))
    const link = document.createElement('a')
    link.href = url
    link.download = 'assigned-marks.json'
    link.click()
    window.setTimeout(() => URL.revokeObjectURL(url), 0)
    toast.success(`${records.length} assigned mark record${records.length === 1 ? '' : 's'} exported.`)
  }

  const parseMarkImportFile = async (file: File | null) => {
    setImportFile(file)
    setImportRows([])
    setImportError('')
    setImportMessage('')
    if (!file) return
    try {
      if (!selectedComponent) throw new Error('Select an assessment component before importing marks.')
      if (file.size > 2_000_000) throw new Error('Import files must be smaller than 2 MB.')
      const parsedRows = await new Promise<Record<string, string>[]>((resolve, reject) => Papa.parse<Record<string, string>>(file, {
        header: true,
        skipEmptyLines: true,
        transformHeader: header => header.replace(/^\uFEFF/, '').trim().toLowerCase().replace(/[^a-z0-9]/g, ''),
        complete: result => result.errors.length ? reject(new Error(result.errors[0].message)) : resolve(result.data),
      }))
      if (!parsedRows.length || parsedRows.length > 500) {
        throw new Error('Choose a CSV with 1 to 500 mark rows.')
      }
      if (!Object.prototype.hasOwnProperty.call(parsedRows[0], 'studentnumber')
        || !Object.prototype.hasOwnProperty.call(parsedRows[0], 'score')) {
        throw new Error('The CSV must include Student number and Score columns.')
      }
      const rosterByNumber = new Map(roster.map(student => [student.studentNumber.trim().toLowerCase(), student]))
      const numberCounts = new Map<string, number>()
      parsedRows.forEach(record => {
        const studentNumber = String(record.studentnumber ?? '').trim().toLowerCase()
        if (studentNumber) numberCounts.set(studentNumber, (numberCounts.get(studentNumber) ?? 0) + 1)
      })
      const rows = parsedRows.map((record, index): LecturerMarkImportRow => {
        const studentNumber = String(record.studentnumber ?? '').trim()
        const normalizedNumber = studentNumber.toLowerCase()
        const student = rosterByNumber.get(normalizedNumber)
        const existingMark = student ? marksByStudentId.get(student.id) : undefined
        const rawScore = String(record.score ?? '').trim()
        const numericScore = rawScore ? Number(rawScore) : Number.NaN
        let issue: string | null = null
        if (!studentNumber) issue = 'Student number is required.'
        else if ((numberCounts.get(normalizedNumber) ?? 0) > 1) issue = 'Duplicate: student number appears more than once in the file.'
        else if (!student) issue = 'Student is not in this assigned course roster.'
        else if (existingMark) issue = `Duplicate: an existing ${existingMark.status.toLowerCase()} mark will be preserved.`
        else if (!Number.isFinite(numericScore) || numericScore < 0 || numericScore > selectedComponent.maximumScore) {
          issue = `Score must be from 0 to ${selectedComponent.maximumScore}.`
        }
        return {
          rowNumber: index + 2,
          studentNumber,
          score: Number.isFinite(numericScore) ? numericScore : null,
          studentId: student?.id ?? null,
          issue,
        }
      })
      setImportRows(rows)
    } catch (reason) {
      setImportError(reason instanceof Error ? reason.message : 'The marks CSV could not be read.')
    }
  }

  const importValidMarks = async () => {
    if (!componentId) return
    const validRows = importRows.filter((row): row is LecturerMarkImportRow & { studentId: string; score: number } =>
      row.studentId !== null && row.score !== null && !row.issue && !row.imported)
    if (!validRows.length) return
    setImporting(true)
    setImportError('')
    setImportMessage('')
    setImportProgress({ percentage: 0, label: 'Importing marks', detail: `0 of ${validRows.length} valid rows processed` })
    let imported = 0
    let skipped = 0
    const failures: string[] = []
    const importedRowNumbers = new Set<number>()
    const skippedRows = new Map<number, string>()
    for (const [index, row] of validRows.entries()) {
      try {
        const result = await admissionsApi.importLecturerAssessmentMark(componentId, row.studentId, row.score)
        if (result.imported) {
          imported += 1
          importedRowNumbers.add(row.rowNumber)
        } else {
          skipped += 1
          skippedRows.set(row.rowNumber, `Duplicate skipped: ${result.reason ?? 'an existing mark was preserved.'}`)
        }
      } catch (reason) {
        failures.push(`Row ${row.rowNumber} (${row.studentNumber}): ${reason instanceof Error ? reason.message : 'Mark was rejected.'}`)
      }
      setImportProgress({
        percentage: ((index + 1) / validRows.length) * 100,
        label: 'Importing marks',
        detail: `${index + 1} of ${validRows.length} valid rows processed`,
      })
    }
    if (importedRowNumbers.size) {
      setImportRows(rows => rows.map(row => importedRowNumbers.has(row.rowNumber) ? { ...row, imported: true } : row))
    }
    if (skippedRows.size) {
      setImportRows(rows => rows.map(row => skippedRows.has(row.rowNumber)
        ? { ...row, issue: skippedRows.get(row.rowNumber) ?? 'Duplicate skipped.' }
        : row))
    }
    const alreadySkipped = importRows.filter(row => row.issue?.toLowerCase().includes('duplicate') && !row.imported).length
    const invalidSkipped = importRows.filter(row => row.issue && !row.issue.toLowerCase().includes('duplicate') && !row.imported).length
    if (imported > 0) setRefreshKey(value => value + 1)
    if (failures.length || skipped || alreadySkipped || invalidSkipped) {
      const summary = `${imported} imported, ${skipped + alreadySkipped} duplicates skipped, ${invalidSkipped} invalid rows skipped, ${failures.length} failed.`
      setImportMessage([summary, ...failures.slice(0, 3)].join(' '))
      if (failures.length) toast.error(summary)
      else toast.success(summary)
    } else {
      toast.success(`${imported} mark${imported === 1 ? '' : 's'} imported successfully.`)
      setImportDialogOpen(false)
    }
    setImportProgress(null)
    setImporting(false)
  }

  const openImportDialog = () => {
    setImportFile(null)
    setImportRows([])
    setImportError('')
    setImportMessage('')
    setImportDialogOpen(true)
  }

  const recordMark = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!componentId || !selectedStudentId || !selectedComponent) return
    const numericScore = Number(score)
    if (!Number.isFinite(numericScore) || numericScore < 0 || numericScore > selectedComponent.maximumScore) {
      setActionError(`Enter a score from 0 to ${selectedComponent.maximumScore}.`)
      return
    }
    try {
      await admissionsApi.recordLecturerAssessmentMark(componentId, selectedStudentId, numericScore)
      setRecordDialogOpen(false)
      setActionError('')
      setRefreshKey(value => value + 1)
      toast.success('Mark saved for your assigned course.')
    } catch (reason) {
      setActionError(reason instanceof Error ? reason.message : 'Mark could not be saved.')
    }
  }

  const submitMark = async (markId: string) => {
    try {
      await admissionsApi.submitLecturerAssessmentMark(markId)
      setRefreshKey(value => value + 1)
      toast.success('Mark submitted for review.')
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'Mark could not be submitted.')
    }
  }

  return <section className="live-academic-page">
    <div className="staff-directory-controls academic-module-toolbar assigned-marks-controls">
      <div className="academic-list-filters">
        <ToolbarSearch value={search} onChange={value => { setSearch(value); setPage(0) }}
          placeholder="Search student number or name" ariaLabel="Search assigned students" />
        <label className="live-field"><span>Course offering</span>
          <select value={offeringId} onChange={event => { setOfferingId(event.target.value); setComponentId(''); setPage(0) }}>
            <option value="">Select an assigned course</option>
            {offerings.map(offering => <option key={offering.id} value={offering.id}>
              {offering.courseCode} · {offering.courseTitle} · {offering.academicYear} {offering.semester.replace(/_/g, ' ')}
              {offering.cohort ? ` · ${offering.cohort}` : ''}
            </option>)}
          </select>
        </label>
        <label className="live-field"><span>Assessment component</span>
          <select value={componentId} onChange={event => { setComponentId(event.target.value); setPage(0) }} disabled={!components.length}>
            <option value="">Select a component</option>
            {components.map(component => <option key={component.id} value={component.id}>
              {component.code} · {component.name} (max {component.maximumScore})
            </option>)}
          </select>
        </label>
        <label className="live-field"><span>Status</span>
          <select value={statusFilter} onChange={event => { setStatusFilter(event.target.value); setPage(0) }}>
            <option value="ALL">All statuses</option>
            <option value="NOT_ENTERED">Not entered</option>
            <option value="DRAFT">Draft</option>
            <option value="SUBMITTED">Submitted</option>
            <option value="APPROVED">Approved</option>
            <option value="REJECTED">Rejected</option>
          </select>
        </label>
        {(search || statusFilter !== 'ALL') && <Button type="button" variant="ghost" size="sm" onClick={clearFilters}><X size={13} />Clear filters</Button>}
      </div>
      <div className="staff-directory-actions">
        <ExportMenu label={`Export (${filteredRoster.length})`} disabled={loading || !selectedComponent || !filteredRoster.length} onExport={exportMarks} />
        <Button type="button" variant="outline" size="sm" onClick={() => setRefreshKey(value => value + 1)} disabled={loading}><RefreshCw size={14} />Refresh</Button>
        {canWrite && <Button type="button" variant="outline" size="sm" onClick={openImportDialog}
          disabled={!selectedComponent || selectedComponent.status !== 'DRAFT'}><Upload size={14} />Import marks</Button>}
        {canWrite && <Button type="button" size="sm" onClick={startRecordDialog}
          disabled={!selectedComponent || selectedComponent.status !== 'DRAFT' || editableRoster.length === 0}>
          <Plus size={14} />Record mark
        </Button>}
      </div>
    </div>
    {error && <ErrorState title="Assigned marks unavailable" description={error} onRetry={() => setRefreshKey(value => value + 1)} />}
    {error ? null : loading ? <TableSkeleton rows={6} columns={4} label="Loading assigned students and marks" /> : <>
      {selectedOffering && <p className="settings-footnote">
        {selectedOffering.courseCode} · {selectedOffering.courseTitle} — {selectedOffering.academicYear} {selectedOffering.semester.replace(/_/g, ' ')}
        {selectedComponent ? ` · ${selectedComponent.name} (maximum ${selectedComponent.maximumScore})` : ''}
      </p>}
      {selectedComponent && selectedComponent.status !== 'DRAFT' && <p className="settings-footnote">
        This component is {selectedComponent.status.toLowerCase()}; its marks are locked for entry.
      </p>}
      {!canWrite && <p className="settings-footnote">Your role can view assigned marks but cannot record or submit them.</p>}
      {!offeringId ? <EmptyState title={offerings.length ? 'Select an assigned course' : 'No course offerings assigned'}
        description={offerings.length ? 'Choose a course offering and assessment component to view or enter marks.' : 'Assigned course offerings will appear here when they are available to your account.'}
        actionLabel="Refresh" onAction={() => setRefreshKey(value => value + 1)} icon={ClipboardList} />
        : !componentId ? <EmptyState title={components.length ? 'Select an assessment component' : 'No assessment components available'}
          description={components.length ? 'Choose an assessment component to view, export, or enter student marks.' : 'Assessment components must be set up for this offering before marks can be entered.'}
          icon={ClipboardList} />
          : roster.length === 0 ? <EmptyState title="No students in this offering"
          description="There are no registered students assigned to the selected course offering." icon={ClipboardList} />
          : <Card className="live-table-card">
            <div className="live-form-heading"><strong>Assigned student roster</strong><small>{filteredRoster.length} matching · {roster.length} students · {marks.length} marks</small></div>
            <div className="table-responsive"><table className="data-table live-data-table">
              <thead><tr><th>Student number</th><th>Student</th><th>Score</th><th>Status</th><th>Action</th></tr></thead>
              <tbody>
                {visibleRoster.length ? visibleRoster.map(student => {
                  const mark = marksByStudentId.get(student.id)
                  return <tr key={student.id}>
                    <td>{student.studentNumber}</td>
                    <td>{student.firstName} {student.lastName}</td>
                    <td>{mark?.score ?? '—'}</td>
                    <td>{mark ? <Badge tone={examStatusTone(mark.status)}>{mark.status}</Badge> : <Badge tone="neutral">Not entered</Badge>}</td>
                    <td>{canWrite && selectedComponent?.status === 'DRAFT' && (!mark || mark.status === 'DRAFT') && <Button type="button" size="sm" variant="outline"
                      onClick={() => openRecordDialog(student)}>{mark ? 'Edit draft' : 'Record mark'}</Button>}
                      {canWrite && selectedComponent?.status === 'DRAFT' && mark?.status === 'DRAFT' && <Button type="button" size="sm" onClick={() => void submitMark(mark.id)}>Submit</Button>}
                    </td>
                  </tr>
                }) : <TableEmptyRow colSpan={5} message="No students match these filters."
                  description="Try another search or mark status." actionLabel="Clear filters" onAction={clearFilters} />}
              </tbody>
            </table></div>
            {filteredRoster.length > 0 && <TablePagination page={page} pageSize={pageSize} total={filteredRoster.length}
              pageSizeOptions={[10, 25, 50]} onPageChange={setPage}
              onPageSizeChange={size => { setPageSize(size); setPage(0) }} label="Assigned marks pages" />}
          </Card>}
    </>}
    {recordDialogOpen && selectedComponent && <ModalShell
      title="Record assessment mark"
      description={`Enter a mark for ${selectedComponent.name}. Submitted marks cannot be edited here.`}
      icon={<ClipboardList size={20} />}
      onClose={() => setRecordDialogOpen(false)}
      footer={<>
        <Button type="button" variant="ghost" onClick={() => setRecordDialogOpen(false)}>Cancel</Button>
        <Button type="submit" form="lecturer-record-mark">Save mark</Button>
      </>}
    >
      <form id="lecturer-record-mark" onSubmit={event => void recordMark(event)}>
        <div className="live-form-grid">
          <label className="live-field"><span>Student</span>
            <select value={selectedStudentId} onChange={event => {
              const nextStudentId = event.target.value
              setSelectedStudentId(nextStudentId)
              setScore(String(marksByStudentId.get(nextStudentId)?.score ?? ''))
            }} required>
              <option value="">Select a student</option>
              {editableRoster.map(student => <option key={student.id} value={student.id}>
                {student.studentNumber} · {student.firstName} {student.lastName}
              </option>)}
            </select>
          </label>
          <label className="live-field"><span>Score (max {selectedComponent.maximumScore})</span>
            <input type="number" min="0" max={selectedComponent.maximumScore} step="0.001" value={score}
              onChange={event => setScore(event.target.value)} required />
          </label>
        </div>
        {actionError && <p className="settings-form-message settings-form-error" role="alert">{actionError}</p>}
      </form>
    </ModalShell>}
    {importDialogOpen && selectedComponent && <ModalShell
      className="assessment-marks-import-modal"
      title="Import assigned marks"
      description={`Upload a CSV for ${selectedComponent.name}. Only unentered or draft marks in this assigned course can be imported.`}
      icon={<Upload size={20} />}
      onClose={() => { if (!importing) setImportDialogOpen(false) }}
      footer={<>
        <Button type="button" variant="ghost" disabled={importing} onClick={() => setImportDialogOpen(false)}>Cancel</Button>
        <Button type="button" loading={importing} disabled={!readyImportCount || importing} onClick={() => void importValidMarks()}>
          Import {readyImportCount} mark{readyImportCount === 1 ? '' : 's'}
        </Button>
      </>}
    >
      <ImportFilePicker
        accept=".csv,text/csv"
        file={importFile}
        onFileChange={file => void parseMarkImportFile(file)}
        templateFileName="Student number and Score columns"
        onDownloadTemplate={() => downloadCsv('assigned-marks-import-template.csv', ['Student number', 'Score'], [])}
        sampleFileName="assigned-marks-import-sample.csv"
        onDownloadSample={() => downloadCsv('assigned-marks-import-sample.csv',
          ['Student number', 'Score'], [['SAMPLE-STUDENT-001', '82']])}
        progress={importProgress}
        disabled={importing}
      />
      {importError && <p className="settings-form-message settings-form-error" role="alert">{importError}</p>}
      {importMessage && <p className="settings-form-message settings-form-error" role="alert">{importMessage}</p>}
      {importRows.length > 0 && <>
        <p className="settings-footnote">
          {readyImportCount} ready · {duplicateImportCount} duplicates skipped · {invalidImportCount} invalid · {importRows.filter(row => row.imported).length} imported
        </p>
        <div className="table-responsive assessment-marks-import-preview">
          <table className="data-table live-data-table">
            <thead><tr><th>CSV row</th><th>Student number</th><th>Score</th><th>Import status</th><th>Details</th></tr></thead>
            <tbody>{importRows.slice(0, 20).map(row => <tr key={row.rowNumber}>
              <td>{row.rowNumber}</td>
              <td>{row.studentNumber || '—'}</td>
              <td>{row.score ?? '—'}</td>
              <td>{row.imported ? <Badge tone="success">Imported</Badge>
                : row.issue ? <Badge tone="danger">Skipped</Badge>
                  : <Badge tone="info">Ready</Badge>}</td>
              <td>{row.imported ? 'Saved successfully.' : row.issue ?? 'Ready to import.'}</td>
            </tr>)}</tbody>
          </table>
        </div>
        {importRows.length > 20 && <p className="settings-footnote">Showing the first 20 of {importRows.length} rows.</p>}
      </>}
    </ModalShell>}
  </section>
}

function ExaminationOperations({ path }: { path:string }) {
  const page=path.split('/').pop()
  const isSetup=page==='assessment-setup'
  const isExamPapers=page==='exam-papers'
  const isExamTimetable=page==='exam-timetable'
  const isExamSchedule=isExamPapers||isExamTimetable
  const isMarksEntry=page==='marks-entry'
  const isModeration=page==='moderation'
  const isPublication=page==='publication'
  const [loading,setLoading]=useState(true)
  const [error,setError]=useState('')
  const [offerings,setOfferings]=useState<ApiOffering[]>([])
  const [courses,setCourses]=useState<Awaited<ReturnType<typeof admissionsApi.academicCourses>>>([])
  const [periods,setPeriods]=useState<ApiAcademicPeriod[]>([])
  const [courseUnits,setCourseUnits]=useState<ApiCourseUnit[]>([])
  const [examPapers,setExamPapers]=useState<ApiExamPaper[]>([])
  const [examTimetables,setExamTimetables]=useState<ApiExamTimetable[]>([])
  const [gradingScales,setGradingScales]=useState<ApiGradingScale[]>([])
  const [offeringId,setOfferingId]=useState('')
  const [components,setComponents]=useState<ApiAssessmentComponent[]>([])
  const [componentId,setComponentId]=useState('')
  const [marks,setMarks]=useState<ApiAssessmentMark[]>([])
  const [results,setResults]=useState<ApiCourseResult[]>([])
  const [corrections,setCorrections]=useState<ApiResultCorrection[]>([])
  const [transcript,setTranscript]=useState<Awaited<ReturnType<typeof admissionsApi.studentTranscript>>|null>(null)
  const [correctionStudent,setCorrectionStudent]=useState<StudentSearchOption|null>(null)
  const [correctionResultId,setCorrectionResultId]=useState('')
  const [refreshKey,setRefreshKey]=useState(0)
  const [moderationNote,setModerationNote]=useState('')
  const [approvalNote,setApprovalNote]=useState('')
  const [correctionDecisionNote,setCorrectionDecisionNote]=useState('')
  const [dialog,setDialog]=useState<'component'|'mark'|'calculate'|'correction'|'transcript'|'exam-paper'|'exam-timetable'|null>(null)
  const [listQuery,setListQuery]=useState('')
  const [statusFilter,setStatusFilter]=useState('ALL')
  const [passFilter,setPassFilter]=useState<'ALL'|'PASS'|'FAIL'>('ALL')
  const [correctionStatusFilter,setCorrectionStatusFilter]=useState<'ALL'|'PENDING'|'APPROVED'|'REJECTED'>('PENDING')
  const [sortKey,setSortKey]=useState('default')
  const [sortDirection,setSortDirection]=useState<TableSortDirection>('ascending')
  const [pageNumber,setPageNumber]=useState(0)
  const [pageSize,setPageSize]=useState(10)
  const [correctionPage,setCorrectionPage]=useState(0)
  const [correctionPageSize,setCorrectionPageSize]=useState(10)

  useEffect(()=>{
    setListQuery('')
    setStatusFilter('ALL')
    setPassFilter('ALL')
    setCorrectionStatusFilter('PENDING')
    setPageNumber(0)
    setCorrectionPage(0)
  },[path])

  useEffect(()=>{
    let active=true
    setLoading(true);setError('')
    void (async()=>{
      try{
        const [periodRows,courseRows,scaleRows,paperRows,timetableRows,unitRows]=await Promise.all([
          admissionsApi.academicPeriods(),
          admissionsApi.academicCourses(),
          isModeration ? admissionsApi.gradingScales() : Promise.resolve([]),
          isExamSchedule ? admissionsApi.examPapers() : Promise.resolve([] as ApiExamPaper[]),
          isExamSchedule ? admissionsApi.examTimetables() : Promise.resolve([] as ApiExamTimetable[]),
          isExamSchedule ? admissionsApi.courseUnits() : Promise.resolve([] as ApiCourseUnit[]),
        ])
        if(!active)return
        setPeriods(periodRows)
        setExamPapers(paperRows)
        setExamTimetables(timetableRows)
        setCourseUnits(unitRows)
        const selectedPeriod=periodRows.find(row=>row.active)?.id ?? periodRows[0]?.id ?? ''
        const correctionRows=isPublication?await admissionsApi.resultCorrections():[]
        if(!active)return
        setCorrections(correctionRows)
        setCourses(courseRows)
        setGradingScales(scaleRows)
        if(selectedPeriod&&!isExamSchedule){
          const offeringRows=await admissionsApi.teachingOfferings(selectedPeriod)
          if(!active)return
          setOfferings(offeringRows)
          const selectedOffering=offeringRows.some(row=>row.id===offeringId)?offeringId:offeringRows[0]?.id || ''
          setOfferingId(selectedOffering)
          if(selectedOffering){
            const [componentRows,resultRows]=await Promise.all([
              admissionsApi.examinationComponents(selectedOffering),
              isModeration||isPublication ? admissionsApi.offeringResults(selectedOffering) : Promise.resolve([]),
            ])
            if(!active)return
            setComponents(componentRows);setResults(resultRows)
            const selectedComponent=componentRows.some(row=>row.id===componentId)?componentId:componentRows[0]?.id || ''
            setComponentId(selectedComponent)
            setMarks(selectedComponent&&isMarksEntry ? await admissionsApi.assessmentMarks(selectedComponent) : [])
          }
        }
      }catch(reason){if(active)setError(reason instanceof Error?reason.message:'Examination data could not be loaded')}
      finally{if(active)setLoading(false)}
    })()
    return()=>{active=false}
  },[offeringId,componentId,isMarksEntry,isModeration,isPublication,isExamSchedule,refreshKey])

  const offeringOptions=offerings.map(row=>{
    const course=courses.find(item=>item.id===row.courseUnitId)
    return {value:row.id,label:course?`${course.code} — ${course.title}`:'Course offering',detail:[row.cohort,`Capacity ${row.capacity}`].filter(Boolean).join(' · ')}
  })
  const gradingScaleOptions=gradingScales.map(row=>({value:row.id,label:`${row.code} — ${row.name}`,detail:`${row.awardLevel} · ${row.scaleType}`}))
  const correctionResultOptions=results.filter(row=>row.studentId===correctionStudent?.id&&row.status==='PUBLISHED').map(row=>({
    value:row.id,
    label:`${correctionStudent?.firstName} ${correctionStudent?.lastName} · ${row.grade}`,
    detail:`${offeringOptions.find(option=>option.value===row.offeringId)?.label ?? 'Course result'} · ${row.status}`,
  }))

  const createComponent=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    if(!offeringId){toast.error('Select a course offering');return}
    try{
      await admissionsApi.createAssessmentComponent({offeringId,code:String(form.get('code')).trim(),name:String(form.get('name')).trim(),weight:Number(form.get('weight')),maximumScore:Number(form.get('maximumScore'))})
      toast.success('Assessment component created');setDialog(null);setRefreshKey(v=>v+1)
    }catch(reason){toast.error(reason instanceof Error?reason.message:'Assessment component could not be created')}
  }
  const recordMark=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    if(!componentId){toast.error('Select an assessment component');return}
    try{await admissionsApi.recordAssessmentMark(componentId,String(form.get('studentId')),Number(form.get('score')));toast.success('Mark recorded');setDialog(null);setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Mark could not be recorded')}
  }
  const submitMark=async(id:string)=>{try{await admissionsApi.submitAssessmentMark(id);toast.success('Mark submitted');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Mark could not be submitted')}}
  const calculate=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    try{await admissionsApi.calculateCourseResult({offeringId,studentId:String(form.get('studentId')),gradingScaleId:String(form.get('gradingScaleId'))});toast.success('Course result calculated');setDialog(null);setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Result could not be calculated')}
  }
  const moderate=async(id:string,approved:boolean)=>{
    if(!moderationNote.trim()){toast.error('Enter a moderation reason');return}
    try{await admissionsApi.moderateCourseResult(id,approved,moderationNote.trim());toast.success(approved?'Result moderated':'Result returned to lecturer');setModerationNote('');setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Moderation failed')}
  }
  const approve=async(id:string)=>{
    if(!approvalNote.trim()){toast.error('Enter an approval reason');return}
    try{await admissionsApi.approveCourseResult(id,approvalNote.trim());toast.success('Result approved');setApprovalNote('');setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Approval failed')}
  }
  const submitResult=async(id:string)=>{try{await admissionsApi.submitCourseResult(id);toast.success('Result submitted for HOD verification');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Submission failed')}}
  const hodVerify=async(id:string)=>{if(!moderationNote.trim()){toast.error('Enter a verification note');return};try{await admissionsApi.hodVerifyCourseResult(id,moderationNote.trim());toast.success('Result HOD-verified');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'HOD verification failed')}}
  const deanReview=async(id:string)=>{if(!moderationNote.trim()){toast.error('Enter a Dean review note');return};try{await admissionsApi.deanReviewCourseResult(id,moderationNote.trim());toast.success('Result Dean-reviewed');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Dean review failed')}}
  const returnResult=async(id:string)=>{if(!moderationNote.trim()){toast.error('Enter a return reason');return};try{await admissionsApi.returnCourseResultForCorrection(id,moderationNote.trim());toast.success('Result returned for correction');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Return failed')}}
  const publish=async(id:string)=>{try{await admissionsApi.publishCourseResult(id);toast.success('Result published');setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Publication failed')}}
  const decideCorrection=async(id:string,approved:boolean)=>{
    if(!correctionDecisionNote.trim()){toast.error('Enter a correction decision reason');return}
    try{await admissionsApi.decideResultCorrection(id,approved,correctionDecisionNote.trim());toast.success(approved?'Correction approved':'Correction rejected');setCorrectionDecisionNote('');setRefreshKey(v=>v+1)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Correction decision failed')}
  }
  const requestCorrection=async(event:FormEvent<HTMLFormElement>)=>{event.preventDefault();const form=new FormData(event.currentTarget);try{await admissionsApi.requestResultCorrection(String(form.get('courseResultId')),String(form.get('reason')).trim(),Number(form.get('newTotal')));toast.success('Correction request submitted');setDialog(null);setRefreshKey(v=>v+1)}catch(reason){toast.error(reason instanceof Error?reason.message:'Correction request failed')}}
  const loadTranscript=async(event:FormEvent<HTMLFormElement>)=>{event.preventDefault();const form=new FormData(event.currentTarget);try{setTranscript(await admissionsApi.studentTranscript(String(form.get('studentId'))));setDialog(null)}catch(reason){toast.error(reason instanceof Error?reason.message:'Transcript could not be loaded')}}
  const createExamPaper=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault()
    const form=new FormData(event.currentTarget)
    try{
      await admissionsApi.createExamPaper({
        academicPeriodId:String(form.get('academicPeriodId')),
        courseUnitId:String(form.get('courseUnitId')),
        title:String(form.get('title')).trim(),
        versionNumber:Number(form.get('versionNumber')),
        moderationNotes:String(form.get('moderationNotes')).trim()||undefined,
      })
      toast.success('Exam paper submitted for moderation')
      setDialog(null)
      setRefreshKey(value=>value+1)
    }catch(reason){toast.error(reason instanceof Error?reason.message:'Exam paper could not be created')}
  }
  const createExamTimetable=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault()
    const form=new FormData(event.currentTarget)
    try{
      await admissionsApi.createExamTimetable({
        academicPeriodId:String(form.get('academicPeriodId')),
        courseUnitId:String(form.get('courseUnitId')),
        examDate:String(form.get('examDate')),
        startTime:String(form.get('startTime')),
        endTime:String(form.get('endTime')),
        venue:String(form.get('venue')).trim(),
        invigilatorName:String(form.get('invigilatorName')).trim()||undefined,
      })
      toast.success('Examination session scheduled')
      setDialog(null)
      setRefreshKey(value=>value+1)
    }catch(reason){toast.error(reason instanceof Error?reason.message:'Examination session could not be scheduled')}
  }
  const toggleSort=(key:string)=>{
    if(sortKey===key)setSortDirection(current=>current==='ascending'?'descending':'ascending')
    else{setSortKey(key);setSortDirection('ascending')}
    setPageNumber(0)
  }
  const normalizedQuery=listQuery.trim().toLowerCase()
  const filteredComponents=components.filter(row=>
    (!normalizedQuery||`${row.code} ${row.name} ${row.status}`.toLowerCase().includes(normalizedQuery))&&
    (statusFilter==='ALL'||row.status===statusFilter))
  const sortedComponents=sortTableRows(filteredComponents,row=>sortKey==='weight'?row.weight:sortKey==='status'?row.status:row.name,sortDirection)
  const visibleComponents=sortedComponents.slice(pageNumber*pageSize,(pageNumber+1)*pageSize)

  const filteredMarks=marks.filter(row=>
    (!normalizedQuery||`${row.studentId} ${row.status}`.toLowerCase().includes(normalizedQuery))&&
    (statusFilter==='ALL'||row.status===statusFilter))
  const sortedMarks=sortTableRows(filteredMarks,row=>sortKey==='score'?row.score:sortKey==='status'?row.status:row.studentId,sortDirection)
  const visibleMarks=sortedMarks.slice(pageNumber*pageSize,(pageNumber+1)*pageSize)

  const workflowResults=results.filter(row=>isModeration
    ?['DRAFT','SUBMITTED','RETURNED','HOD_VERIFIED','MODERATED','DEAN_REVIEWED'].includes(row.status)
    :row.status==='APPROVED'||row.status==='PUBLISHED')
  const filteredWorkflowResults=workflowResults.filter(row=>
    (!normalizedQuery||`${row.studentId} ${row.grade} ${row.status}`.toLowerCase().includes(normalizedQuery))&&
    (statusFilter==='ALL'||row.status===statusFilter)&&
    (passFilter==='ALL'||(passFilter==='PASS'?row.passStatus:!row.passStatus)))
  const sortedWorkflowResults=sortTableRows(filteredWorkflowResults,row=>sortKey==='totalScore'?row.totalScore:sortKey==='grade'?row.grade:sortKey==='status'?row.status:row.studentId,sortDirection)
  const visibleWorkflowResults=sortedWorkflowResults.slice(pageNumber*pageSize,(pageNumber+1)*pageSize)

  const filteredCorrections=corrections.filter(row=>
    (!normalizedQuery||`${row.courseResultId} ${row.reason} ${row.reviewNote??''}`.toLowerCase().includes(normalizedQuery))&&
    (correctionStatusFilter==='ALL'||row.status===correctionStatusFilter))
  const visibleCorrections=filteredCorrections.slice(correctionPage*correctionPageSize,(correctionPage+1)*correctionPageSize)
  const pendingCorrectionsCount=corrections.filter(row=>row.status==='PENDING').length

  if(error)return <ErrorState title="Examination data unavailable" description={error} onRetry={()=>setRefreshKey(v=>v+1)} />
  return <section className="live-academic-page">
    {!isExamSchedule&&<Card className="live-form-card"><div className="live-form-grid"><EntitySearchSelect label="Course offering" name="offeringSelection" value={offeringId} options={offeringOptions} onChange={value=>{setOfferingId(value);setComponentId('');setCorrectionStudent(null);setCorrectionResultId('')}} required /></div></Card>}
    {loading?<TableSkeleton rows={6} columns={5} label="Loading examination records"/>:<>
      {isSetup&&<>
        <Button onClick={()=>setDialog('component')}><Plus size={14}/>Add assessment component</Button>
        {dialog==='component'&&<ModalShell title="Add assessment component" description="Define a component and its contribution to the selected course offering." icon={<ClipboardList size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="create-assessment-component">Create component</Button></>}>
          <form id="create-assessment-component" onSubmit={createComponent}><div className="live-form-grid">
            <label className="live-field"><span>Code</span><input name="code" required maxLength={24}/></label><label className="live-field"><span>Name</span><input name="name" required maxLength={150}/></label><label className="live-field"><span>Weight (%)</span><input name="weight" type="number" min="0.001" max="100" step="0.001" required/></label><label className="live-field"><span>Maximum score</span><input name="maximumScore" type="number" min="0.001" step="0.001" required/></label>
          </div></form>
        </ModalShell>}
      </>}
      {isSetup&&<><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search components</span><input type="search" value={listQuery} onChange={event=>{setListQuery(event.target.value);setPageNumber(0)}} placeholder="Code or name"/></label>
<label className="live-field"><span>Status</span><select value={statusFilter} onChange={event=>{setStatusFilter(event.target.value);setPageNumber(0)}}><option value="ALL">All statuses</option><option value="DRAFT">Draft</option><option value="SUBMITTED">Submitted</option><option value="APPROVED">Approved</option><option value="PUBLISHED">Published</option></select></label>
</div>
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Assessment components</strong><small>{sortedComponents.length} matching · {components.length} total</small></div>
        <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Component" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort}/><SortableTableHeader label="Weight" sortKey="weight" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort}/><th>Maximum</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort}/><th>Action</th></tr></thead><tbody>{components.length===0?<TableEmptyRow colSpan={5} message="No assessment components configured."/>:visibleComponents.length===0?<TableEmptyRow colSpan={5} message="No components match these filters." actionLabel="Clear filters" onAction={()=>{setListQuery('');setStatusFilter('ALL');setPageNumber(0)}}/>:visibleComponents.map(row=><tr key={row.id}><td><strong>{row.name}</strong><small>{row.code}</small></td><td>{row.weight}%</td><td>{row.maximumScore}</td><td><Badge tone={row.status==='SUBMITTED'||row.status==='APPROVED'?'success':'neutral'}>{row.status}</Badge></td><td>{row.status==='DRAFT'&&<Button size="sm" variant="outline" onClick={()=>void admissionsApi.submitAssessmentComponent(row.id).then(()=>setRefreshKey(v=>v+1)).catch(reason=>toast.error(reason instanceof Error?reason.message:'Submission failed'))}>Submit</Button>}</td></tr>)}</tbody></table></div>
        {sortedComponents.length>0&&<TablePagination page={pageNumber} pageSize={pageSize} total={sortedComponents.length} pageSizeOptions={[10,25,50]} onPageChange={setPageNumber} onPageSizeChange={size=>{setPageSize(size);setPageNumber(0)}} label="Assessment components pages"/>}
      </Card></>}
      {isExamSchedule&&<>
        <div className="live-module-action-row">
          {isExamPapers&&<Button onClick={()=>setDialog('exam-paper')}><Plus size={14}/>Add exam paper</Button>}
          {isExamTimetable&&<Button onClick={()=>setDialog('exam-timetable')}><Plus size={14}/>Schedule examination</Button>}
        </div>
        {dialog==='exam-paper'&&<ModalShell title="Add exam paper" description="Record an exam paper and send it for moderation." icon={<FileText size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="create-exam-paper">Save exam paper</Button></>}>
          <form id="create-exam-paper" onSubmit={createExamPaper}><div className="live-form-grid">
            <label className="live-field"><span>Academic period</span><select name="academicPeriodId" required><option value="">Select period</option>{periods.map(row=><option key={row.id} value={row.id}>{row.academicYear} · {row.semester.replace(/_/g,' ')}</option>)}</select></label>
            <label className="live-field"><span>Course unit</span><select name="courseUnitId" required><option value="">Select course</option>{courseUnits.map(row=><option key={row.id} value={row.id}>{row.code} · {row.title}</option>)}</select></label>
            <label className="live-field"><span>Paper title</span><input name="title" required maxLength={200} placeholder="e.g. Final written examination"/></label>
            <label className="live-field"><span>Version</span><input name="versionNumber" type="number" min="1" defaultValue="1" required/></label>
            <label className="live-field live-form-wide"><span>Moderation notes</span><textarea name="moderationNotes" maxLength={600}/></label>
          </div></form>
        </ModalShell>}
        {dialog==='exam-timetable'&&<ModalShell title="Schedule examination" description="Set the course, date, time, and venue for an exam session." icon={<CalendarDays size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="create-exam-timetable">Schedule examination</Button></>}>
          <form id="create-exam-timetable" onSubmit={createExamTimetable}><div className="live-form-grid">
            <label className="live-field"><span>Academic period</span><select name="academicPeriodId" required><option value="">Select period</option>{periods.map(row=><option key={row.id} value={row.id}>{row.academicYear} · {row.semester.replace(/_/g,' ')}</option>)}</select></label>
            <label className="live-field"><span>Course unit</span><select name="courseUnitId" required><option value="">Select course</option>{courseUnits.map(row=><option key={row.id} value={row.id}>{row.code} · {row.title}</option>)}</select></label>
            <label className="live-field"><span>Date</span><input name="examDate" type="date" required/></label>
            <label className="live-field"><span>Venue</span><input name="venue" required maxLength={180} placeholder="Main Hall"/></label>
            <label className="live-field"><span>Start time</span><input name="startTime" type="time" required defaultValue="09:00"/></label>
            <label className="live-field"><span>End time</span><input name="endTime" type="time" required defaultValue="12:00"/></label>
            <label className="live-field live-form-wide"><span>Invigilator</span><input name="invigilatorName" maxLength={180} placeholder="Optional"/></label>
          </div></form>
        </ModalShell>}
        {isExamPapers&&<Card className="live-table-card">
          <div className="live-form-heading"><strong>Exam papers</strong><small>{examPapers.length} total</small></div>
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Course</th><th>Period</th><th>Paper</th><th>Version</th><th>Status</th><th>Action</th></tr></thead><tbody>
            {examPapers.length===0?<TableEmptyRow colSpan={6} message="No exam papers have been added for moderation."/>:examPapers.map(row=><tr key={row.id}>
              <td><strong>{row.courseLabel}</strong></td><td>{row.periodLabel}</td><td>{row.title}</td><td>{row.versionNumber}</td>
              <td><Badge tone={examStatusTone(row.status)}>{row.status}</Badge></td>
              <td>{row.status!=='APPROVED'&&<Button size="sm" onClick={()=>void admissionsApi.moderateExamPaper(row.id,{status:'APPROVED',moderationNotes:'Moderated and approved'}).then(()=>{toast.success('Exam paper approved');setRefreshKey(value=>value+1)}).catch(reason=>toast.error(reason instanceof Error?reason.message:'Exam paper approval failed'))}>Approve</Button>}</td>
            </tr>)}
          </tbody></table></div>
        </Card>}
        {isExamTimetable&&<Card className="live-table-card">
          <div className="live-form-heading"><strong>Examination timetable</strong><small>{examTimetables.length} scheduled</small></div>
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Course</th><th>Period</th><th>Date & time</th><th>Venue</th><th>Invigilator</th><th>Status</th></tr></thead><tbody>
            {examTimetables.length===0?<TableEmptyRow colSpan={6} message="No examination sessions have been scheduled."/>:examTimetables.map(row=><tr key={row.id}>
              <td><strong>{row.courseLabel}</strong></td><td>{row.periodLabel}</td><td>{row.examDate} · {row.startTime}–{row.endTime}</td>
              <td>{row.venue}</td><td>{row.invigilatorName||'—'}</td><td><Badge tone={examStatusTone(row.status)}>{row.status}</Badge></td>
            </tr>)}
          </tbody></table></div>
        </Card>}
      </>}
      {isMarksEntry&&<>
      <Button onClick={()=>setDialog('mark')} disabled={!components.length}><Plus size={14}/>Record mark</Button>
      {dialog==='mark'&&<ModalShell title="Record assessment mark" description="Enter a student's score for an assessment component. The mark starts as a draft until submitted." icon={<ClipboardList size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="record-assessment-mark">Save mark</Button></>}>
        <form id="record-assessment-mark" onSubmit={recordMark}><div className="live-form-grid">
          <label className="live-field"><span>Component</span><select value={componentId} onChange={event=>setComponentId(event.target.value)}><option value="" disabled>Select component</option>{components.map(row=><option value={row.id} key={row.id}>{row.code} — {row.name}</option>)}</select></label><StudentSearchSelect key={`marks-${offeringId}`} label="Student" name="studentId" required/><label className="live-field"><span>Score</span><input name="score" type="number" min="0" step="0.001" required/></label>
        </div></form>
      </ModalShell>}
      <div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search marks</span><input type="search" value={listQuery} onChange={event=>{setListQuery(event.target.value);setPageNumber(0)}} placeholder="Student ID or status"/></label>
<label className="live-field"><span>Status</span><select value={statusFilter} onChange={event=>{setStatusFilter(event.target.value);setPageNumber(0)}}><option value="ALL">All statuses</option><option value="DRAFT">Draft</option><option value="SUBMITTED">Submitted</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option></select></label>
</div>
</div>
<Card className="live-table-card"><div className="live-form-heading"><strong>Recorded marks</strong><small>{sortedMarks.length} matching · {marks.length} total</small></div>
        <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Student" sortKey="studentId" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort}/><SortableTableHeader label="Score" sortKey="score" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort}/><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort}/><th>Action</th></tr></thead><tbody>{marks.length===0?<TableEmptyRow colSpan={4} message="No marks recorded."/>:visibleMarks.length===0?<TableEmptyRow colSpan={4} message="No marks match these filters." actionLabel="Clear filters" onAction={()=>{setListQuery('');setStatusFilter('ALL');setPageNumber(0)}}/>:visibleMarks.map(row=><tr key={row.id}><td>{maskDatabaseId(row.studentId)}</td><td>{row.score}</td><td><Badge tone={row.status==='SUBMITTED'||row.status==='APPROVED'?'success':'neutral'}>{row.status}</Badge></td><td>{row.status==='DRAFT'&&<Button size="sm" variant="outline" onClick={()=>void submitMark(row.id)}>Submit</Button>}</td></tr>)}</tbody></table></div>
        {sortedMarks.length>0&&<TablePagination page={pageNumber} pageSize={pageSize} total={sortedMarks.length} pageSizeOptions={[10,25,50]} onPageChange={setPageNumber} onPageSizeChange={size=>{setPageSize(size);setPageNumber(0)}} label="Assessment marks pages"/>}
      </Card></>}
      {isModeration&&<>
        <Button onClick={()=>setDialog('calculate')}><Plus size={14}/>Calculate course result</Button>
        {dialog==='calculate'&&<ModalShell title="Calculate course result" description="Calculate a student's result from submitted marks using the selected grading scale." icon={<ClipboardList size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="calculate-course-result">Calculate result</Button></>}>
          <form id="calculate-course-result" onSubmit={calculate}><div className="live-form-grid"><StudentSearchSelect key={`result-${offeringId}`} label="Student" name="studentId" required/><EntitySearchSelect label="Grading scale" name="gradingScaleId" options={gradingScaleOptions} required emptyMessage="No grading scales are available."/></div></form>
        </ModalShell>}
      </>}
      {(isModeration||isPublication)&&<><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search results</span><input type="search" value={listQuery} onChange={event=>{setListQuery(event.target.value);setPageNumber(0)}} placeholder="Student ID, grade, or status"/></label>
<label className="live-field"><span>Stage</span><select value={statusFilter} onChange={event=>{setStatusFilter(event.target.value);setPageNumber(0)}}><option value="ALL">All stages</option>{isModeration?<><option value="DRAFT">Draft</option><option value="SUBMITTED">Submitted</option><option value="RETURNED">Returned</option><option value="HOD_VERIFIED">HOD verified</option><option value="MODERATED">Moderated</option><option value="DEAN_REVIEWED">Dean reviewed</option></>:<><option value="APPROVED">Approved</option><option value="PUBLISHED">Published</option></>}</select></label>
<label className="live-field"><span>Outcome</span><select value={passFilter} onChange={event=>{setPassFilter(event.target.value as typeof passFilter);setPageNumber(0)}}><option value="ALL">Pass & Fail</option><option value="PASS">Pass only</option><option value="FAIL">Fail only</option></select></label>
</div>
</div><Card className="live-table-card"><div className="live-form-heading"><strong>{isModeration?'Moderation queue':'Results ready for publication'}</strong><small>{sortedWorkflowResults.length} matching · {workflowResults.length} total</small></div>
        {isModeration&&<label className="live-field decision-reason-form"><span>Moderation / approval reason (required)</span><textarea value={moderationNote} onChange={event=>setModerationNote(event.target.value)} maxLength={500} required placeholder="Explain moderation outcome or the next action"/></label>}
        {isModeration&&<label className="live-field decision-reason-form"><span>Approval reason (required for moderated results)</span><textarea value={approvalNote} onChange={event=>setApprovalNote(event.target.value)} maxLength={500} required placeholder="Explain why the result is approved"/></label>}
        <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Student" sortKey="studentId" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort}/><th>Coursework</th><th>Exam</th><SortableTableHeader label="Final mark" sortKey="totalScore" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort}/><SortableTableHeader label="Grade" sortKey="grade" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort}/><th>Pass</th><SortableTableHeader label="Status / review" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort}/><th>Actions</th></tr></thead><tbody>{workflowResults.length===0?<TableEmptyRow colSpan={8} message={isModeration?'No results awaiting moderation or approval.':'No approved results are ready for publication.'}/>:visibleWorkflowResults.length===0?<TableEmptyRow colSpan={8} message="No results match these filters." actionLabel="Clear filters" onAction={()=>{setListQuery('');setStatusFilter('ALL');setPassFilter('ALL');setPageNumber(0)}}/>:visibleWorkflowResults.map(row=><tr key={row.id}><td>{maskDatabaseId(row.studentId)}</td><td>{row.courseworkMark ?? '—'}</td><td>{row.examMark ?? '—'}</td><td><strong>{row.totalScore}</strong></td><td>{row.grade}</td><td><Badge tone={row.passStatus?'success':'warning'}>{row.passStatus?'Pass':'Fail'}</Badge></td><td><strong>{row.status}</strong>{row.moderatedAt&&<small>{row.moderationApproved?'Moderated':'Returned'} by {maskDatabaseId(row.moderatedBy ?? 'reviewer')} · {new Date(row.moderatedAt).toLocaleString()}</small>}{row.moderationNote&&<small>{row.moderationNote}</small>}{row.approvedAt&&<small>Approved by {maskDatabaseId(row.approvedBy ?? 'reviewer')} · {new Date(row.approvedAt).toLocaleString()}</small>}</td><td>{(row.status==='DRAFT'||row.status==='RETURNED')&&<><Button size="sm" variant="outline" onClick={()=>void submitResult(row.id)}>Submit</Button>{' '}<Button size="sm" onClick={()=>void moderate(row.id,true)}>Moderate</Button></>}{row.status==='SUBMITTED'&&<><Button size="sm" onClick={()=>void hodVerify(row.id)}>HOD Verify</Button>{' '}<Button size="sm" variant="outline" onClick={()=>void returnResult(row.id)}>Return</Button></>}{(row.status==='HOD_VERIFIED'||row.status==='MODERATED')&&<><Button size="sm" variant="outline" onClick={()=>void deanReview(row.id)}>Dean Review</Button>{' '}<Button size="sm" onClick={()=>void approve(row.id)}>Approve</Button>{' '}<Button size="sm" variant="ghost" onClick={()=>void returnResult(row.id)}>Return</Button></>}{row.status==='DEAN_REVIEWED'&&<><Button size="sm" onClick={()=>void approve(row.id)}>Approve</Button>{' '}<Button size="sm" variant="ghost" onClick={()=>void returnResult(row.id)}>Return</Button></>}{row.status==='APPROVED'&&<Button size="sm" onClick={()=>void publish(row.id)}>Publish</Button>}</td></tr>)}</tbody></table></div>
        {sortedWorkflowResults.length>0&&<TablePagination page={pageNumber} pageSize={pageSize} total={sortedWorkflowResults.length} pageSizeOptions={[10,25,50]} onPageChange={setPageNumber} onPageSizeChange={size=>{setPageSize(size);setPageNumber(0)}} label="Examination results pages"/>}
      </Card></>}
      {isPublication&&<><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search corrections</span><input type="search" value={listQuery} onChange={event=>{setListQuery(event.target.value);setCorrectionPage(0)}} placeholder="Result ID or reason"/></label>
<label className="live-field"><span>Queue status</span><select value={correctionStatusFilter} onChange={event=>{setCorrectionStatusFilter(event.target.value as typeof correctionStatusFilter);setCorrectionPage(0)}}><option value="ALL">All ({corrections.length})</option><option value="PENDING">Pending ({pendingCorrectionsCount})</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option></select></label>
</div>
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Result correction decisions</strong><small>{filteredCorrections.length} matching · {corrections.length} total ({pendingCorrectionsCount} pending)</small></div>
        <label className="live-field decision-reason-form"><span>Decision reason (required)</span><textarea value={correctionDecisionNote} onChange={event=>setCorrectionDecisionNote(event.target.value)} maxLength={500} required placeholder="Explain approval or rejection and the next step"/></label><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Result</th><th>Change</th><th>Request</th><th>Outcome / review</th><th>Action</th></tr></thead><tbody>{corrections.length===0?<TableEmptyRow colSpan={5} message="No result corrections."/>:visibleCorrections.length===0?<TableEmptyRow colSpan={5} message="No corrections match these filters." actionLabel="Show all" onAction={()=>{setListQuery('');setCorrectionStatusFilter('ALL');setCorrectionPage(0)}}/>:visibleCorrections.map(row=><tr key={row.id}><td>{maskDatabaseId(row.courseResultId)}</td><td>{row.previousTotal} → {row.newTotal}</td><td>{row.reason}</td><td><Badge tone={row.status==='APPROVED'?'success':row.status==='REJECTED'?'warning':'neutral'}>{row.status}</Badge>{row.reviewedAt&&<small>{maskDatabaseId(row.reviewedBy ?? 'Reviewer')} · {new Date(row.reviewedAt).toLocaleString()}</small>}{row.reviewNote&&<small>{row.reviewNote}</small>}{row.status==='APPROVED'&&<small>Next: published result is updated.</small>}{row.status==='REJECTED'&&<small>Next: original published result remains unchanged.</small>}{row.status==='PENDING'&&<small>Next: awaiting your approval.</small>}</td><td>{row.status==='PENDING'&&<><Button size="sm" onClick={()=>void decideCorrection(row.id,true)}>Approve</Button>{' '}<Button size="sm" variant="outline" onClick={()=>void decideCorrection(row.id,false)}>Reject</Button></>}</td></tr>)}</tbody></table></div>
        {filteredCorrections.length>0&&<TablePagination page={correctionPage} pageSize={correctionPageSize} total={filteredCorrections.length} pageSizeOptions={[10,25,50]} onPageChange={setCorrectionPage} onPageSizeChange={size=>{setCorrectionPageSize(size);setCorrectionPage(0)}} label="Result correction pages"/>}
      </Card></>}
      {isPublication&&<>
        <div className="live-module-action-row">
          <Button variant="outline" onClick={()=>setDialog('correction')}><FileText size={14}/>Request result correction</Button>
          <Button onClick={()=>setDialog('transcript')}><FileText size={14}/>Load transcript</Button>
        </div>
        {dialog==='correction'&&<ModalShell title="Request result correction" description="Select a published result, propose the corrected score, and provide an auditable reason." icon={<FileText size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="request-result-correction">Submit request</Button></>}>
          <form id="request-result-correction" onSubmit={requestCorrection}><div className="live-form-grid"><StudentSearchSelect key={`correction-${offeringId}`} label="Student" name="correctionStudentSelection" onSelect={student=>{setCorrectionStudent(student);setCorrectionResultId('')}} required/><EntitySearchSelect label="Published result" name="courseResultId" value={correctionResultId} options={correctionResultOptions} onChange={setCorrectionResultId} required placeholder={correctionStudent?'Search this student’s published results':'Select a student first'} emptyMessage="No published results for this student in the selected offering."/><label className="live-field"><span>New total score</span><input name="newTotal" type="number" min="0" step="0.001" required/></label><label className="live-field"><span>Reason</span><input name="reason" required maxLength={500}/></label></div></form>
        </ModalShell>}
        {dialog==='transcript'&&<ModalShell title="Load student transcript" description="Choose a student to view published results, GPA, and progression." icon={<FileText size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="load-student-transcript">Load transcript</Button></>}>
          <form id="load-student-transcript" onSubmit={loadTranscript}><div className="live-form-grid"><StudentSearchSelect label="Student" name="studentId" required/></div></form>
        </ModalShell>}
        {transcript&&<Card className="live-table-card"><div className="live-form-heading"><strong>GPA: {transcript.gpa} · CGPA: {transcript.cgpa} · {transcript.progression}</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Offering</th><th>Coursework</th><th>Exam</th><th>Final mark</th><th>Grade</th><th>Points</th></tr></thead><tbody>{transcript.publishedResults.length===0?<TableEmptyRow colSpan={6} message="No published results."/>:transcript.publishedResults.map(row=><tr key={row.id}><td>{offeringOptions.find(option=>option.value===row.offeringId)?.label ?? row.offeringId}</td><td>{row.courseworkMark ?? '—'}</td><td>{row.examMark ?? '—'}</td><td><strong>{row.totalScore}</strong></td><td>{row.grade}</td><td>{row.gradePoints ?? '—'}</td></tr>)}</tbody></table></div></Card>}
      </>}
    </>}
  </section>
}
