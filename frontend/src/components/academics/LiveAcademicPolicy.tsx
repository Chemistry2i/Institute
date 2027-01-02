import { useEffect, useState, type FormEvent } from 'react'
import { createPortal } from 'react-dom'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'

async function copyToClipboard(value: string, label: string) {
  try {
    await navigator.clipboard.writeText(value)
    toast.success(`Copied ${label}`)
  } catch {
    toast.error(`Could not copy ${label}.`)
  }
}
import { Building2, Check, Copy, Download, Eye, ListTree, Plus, Pencil, Power, RefreshCw, Search, ShieldCheck, Trash2, X } from 'lucide-react'
import { useAppContext } from '../../app-context'
import { downloadCsv } from '../../csv'
import {
  admissionsApi,
  type ApiAcademicProgramme,
  type ApiAcademicCourse,
  type ApiAcademicUnit,
  type ApiCampus,
  type ApiInstitutionAcademicOverview,
  type ApiCurriculum,
  type ApiGradingScale,
} from '../../admissions-api'
import { Badge, Button, Card, ErrorState, SortableTableHeader, sortTableRows, TableEmptyRow, TableRowActions, TableSkeleton, TablePagination, ToolbarSearch, type TableSortDirection } from '../shared/ui'
import { EntitySearchSelect } from '../shared/EntitySearchSelect'
import { ModalShell } from '../shared/ModuleWorkspace'
import { AcademicRecordViewModal } from './LiveAcademicStructure'
import { AcademicListToolbar, importAcademicRecords, optionalActive, optionalText, requiredNumber, requiredText } from './AcademicListToolbar'
import type { ImportProgress } from '../shared/ImportFilePicker'

const tabs = [
  { label: 'Institutions & campuses', href: '/academics/institutions', icon: Building2 },
  { label: 'Curricula', href: '/academics/curricula', icon: ListTree },
  { label: 'Grading', href: '/academics/grading', icon: ShieldCheck },
]
type GradeBandDraft = { id: number; grade: string; minimumScore: string; maximumScore: string; gradePoints: string; passGrade: boolean }
const scoreOptions = [...new Set([
  ...Array.from({ length: 101 }, (_, score) => String(score)),
  ...Array.from({ length: 51 }, (_, index) => (index / 10).toFixed(1)),
])].sort((left, right) => Number(left) - Number(right))
const gradingBandGrades = ['A+', 'A', 'A-', 'B+', 'B', 'B-', 'C+', 'C', 'C-', 'D+', 'D', 'D-', 'E', 'F', 'O', 'P', 'Pass', 'Fail', '1', '2', '3', '4', '5', '6', '7', '8', '9']

export function LiveAcademicPolicy({ path }: { path: string }) {
  const { can } = useAppContext()
  const [refreshKey, setRefreshKey] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [campuses, setCampuses] = useState<ApiCampus[]>([])
  const [units, setUnits] = useState<ApiAcademicUnit[]>([])
  const [programmes, setProgrammes] = useState<ApiAcademicProgramme[]>([])
  const [courses, setCourses] = useState<ApiAcademicCourse[]>([])
  const [curricula, setCurricula] = useState<ApiCurriculum[]>([])
  const [grading, setGrading] = useState<ApiGradingScale[]>([])

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void (async () => {
      try {
        if (path === '/academics/institutions') {
          const [campusRows, unitRows, programmeRows] = await Promise.all([
            admissionsApi.campuses(),
            admissionsApi.academicUnits(),
            admissionsApi.academicProgrammes(),
          ])
          if (active) {
            setCampuses(campusRows)
            setUnits(unitRows)
            setProgrammes(programmeRows)
          }
        } else if (path === '/academics/curricula') {
          const [programmeRows, courseRows, curriculumRows] = await Promise.all([
            admissionsApi.academicProgrammes(),
            admissionsApi.academicCourses(),
            admissionsApi.curricula(),
          ])
          if (active) {
            setProgrammes(programmeRows)
            setCourses(courseRows)
            setCurricula(curriculumRows)
          }
        } else if (path === '/academics/grading') {
          setGrading(await admissionsApi.gradingScales())
        }
      } catch (reason) {
        if (active) setError(reason instanceof Error ? reason.message : 'Academic policy data could not be loaded.')
      } finally {
        if (active) setLoading(false)
      }
    })()
    return () => { active = false }
  }, [path, refreshKey])

  if (!can('academics.view')) return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have access to academic policy.</p></Card>
  const refresh = () => setRefreshKey((value) => value + 1)
  return <section className="live-academic-page">
    <div className="live-module-tabbar">
      <nav className="live-module-tabs" aria-label="Academic policy workflows">
        {tabs.map(({ label, href, icon: Icon }) => <Link key={href} to={href} className={path === href ? 'live-module-tab active' : 'live-module-tab'}><Icon size={15} />{label}</Link>)}
      </nav>
      <Button variant="outline" size="sm" onClick={refresh}><RefreshCw size={15} /> Refresh</Button>
    </div>
    {error ? <ErrorState title="Academic policy could not be loaded" description={error} onRetry={refresh} /> :
      path === '/academics/institutions' ? <CampusPage campuses={campuses} units={units} programmes={programmes} loading={loading} onChanged={refresh} /> :
        path === '/academics/curricula' ? <CurriculumPage programmes={programmes} courses={courses} curricula={curricula} loading={loading} onChanged={refresh} /> :
          <GradingPage scales={grading} loading={loading} onChanged={refresh} />}
  </section>
}

function CampusPage({ campuses, units, programmes, loading, onChanged }: {
  campuses: ApiCampus[]
  units: ApiAcademicUnit[]
  programmes: ApiAcademicProgramme[]
  loading: boolean
  onChanged: () => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [createOpen, setCreateOpen] = useState(false)
  const [editOpen, setEditOpen] = useState(false)
  const [viewCampusId, setViewCampusId] = useState<string | null>(null)
  const [institutionOverview, setInstitutionOverview] = useState<ApiInstitutionAcademicOverview | null>(null)
  const [overviewLoading, setOverviewLoading] = useState(false)
  const [editingCampus, setEditingCampus] = useState<ApiCampus | null>(null)
  const [query, setQuery] = useState('')
  const [status, setStatus] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const [sortKey, setSortKey] = useState('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true); setError('')
    try {
      if (editingCampus) {
        await admissionsApi.updateCampus(editingCampus.id, {
          code: String(form.get('code')).trim(),
          name: String(form.get('name')).trim(),
          location: String(form.get('location')).trim() || undefined,
          active: editingCampus.active,
        })
      } else {
        await admissionsApi.createCampus({
          code: String(form.get('code')).trim(),
          name: String(form.get('name')).trim(),
          location: String(form.get('location')).trim() || undefined,
          active: true,
        })
      }
      formElement.reset()
      setEditingCampus(null)
      setCreateOpen(false)
      setEditOpen(false)
      toast.success(editingCampus ? 'Campus updated.' : 'Campus created.')
      onChanged()
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Campus could not be saved.') }
    finally { setBusy(false) }
  }
  const filtered = campuses.filter((campus) =>
    (!query.trim() || `${campus.code} ${campus.name} ${campus.location ?? ''}`.toLowerCase().includes(query.trim().toLowerCase())) &&
    (status === 'ALL' || (status === 'ACTIVE' ? campus.active : !campus.active)))
  const sorted = sortTableRows(filtered, (campus) => sortKey === 'active'
    ? campus.active ? 'Active' : 'Inactive'
    : campus[sortKey as 'code' | 'name' | 'location'] ?? '', sortDirection)
  const activePage = Math.min(page, Math.max(0, Math.ceil(sorted.length / pageSize) - 1))
  const visible = sorted.slice(activePage * pageSize, (activePage + 1) * pageSize)
  const sortBy = (key: string) => {
    if (key === sortKey) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key); setSortDirection('ascending') }
    setPage(0)
  }
  const importCampuses = (records: readonly unknown[], onProgress?: (progress: ImportProgress) => void) => importAcademicRecords(records, 'campuses', (record) => {
    const location = optionalText(record, 'location')
    return {
      code: requiredText(record, 'code', 'Campus code'),
      name: requiredText(record, 'name', 'Campus name'),
      ...(location ? { location } : {}),
      active: optionalActive(record),
    }
  }, (payload) => admissionsApi.createCampus(payload), onProgress, (payload) => payload.code)
  const editCampus = (campus: ApiCampus) => {
    setEditingCampus(campus)
    setError('')
    setEditOpen(true)
  }
  const changeCampusStatus = async (campus: ApiCampus) => {
    setBusy(true)
    try {
      await admissionsApi.updateCampus(campus.id, {
        code: campus.code,
        name: campus.name,
        location: campus.location ?? undefined,
        active: !campus.active,
      })
      toast.success(`${campus.name} ${campus.active ? 'deactivated' : 'activated'}.`)
      onChanged()
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Campus status could not be changed.') }
    finally { setBusy(false) }
  }
  const closeView = () => setViewCampusId(null)
  const openInstitutionOverview = async () => {
    setOverviewLoading(true)
    try {
      setInstitutionOverview(await admissionsApi.academicInstitutionOverview())
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'Institution overview could not be loaded.')
    } finally {
      setOverviewLoading(false)
    }
  }
  return <>
    <div className="staff-directory-controls admissions-workflow-toolbar">
      <ToolbarSearch value={query} onChange={(value) => { setQuery(value); setPage(0) }} placeholder="Name, code, or location" ariaLabel="Search campuses" />
      <select className="live-field" value={status} onChange={(event) => { setStatus(event.target.value as typeof status); setPage(0) }} aria-label="Filter by status"><option value="ALL">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select>
      {(status !== 'ALL' || query) && <Button type="button" variant="ghost" size="sm" onClick={() => { setStatus('ALL'); setQuery(''); setPage(0) }}><X size={13} />Clear filters</Button>}
      <div className="staff-directory-actions">
        <Button type="button" variant="outline" size="sm" loading={overviewLoading} disabled={overviewLoading} onClick={() => void openInstitutionOverview()}><Eye size={14} />View institution</Button>
        <Button type="button" variant="outline" size="sm" exportFormat="csv" disabled={loading || visible.length === 0} onClick={() => {
          downloadCsv(
            'campuses.csv',
            ['Code', 'Name', 'Location', 'Status'],
            visible.map((c) => [c.code, c.name, c.location ?? '', c.active ? 'Active' : 'Inactive']),
          )
          toast.success(`Exported ${visible.length} campus record(s).`)
        }}><Download size={14} /> Export CSV</Button>
        <Button type="button" size="sm" onClick={() => { setEditingCampus(null); setError(''); setCreateOpen(true) }}><Plus size={14} />Add campus</Button>
      </div>
    </div>
    {createOpen && <ModalShell title="Add campus" description="Create an institution campus for academic and student operations." icon={<Building2 size={20} />} onClose={() => setCreateOpen(false)} footer={<><Button type="button" variant="ghost" onClick={() => setCreateOpen(false)}>Cancel</Button><Button type="submit" form="create-campus-form" loading={busy} disabled={busy}>{editingCampus ? 'Save changes' : 'Create campus'}</Button></>}>
      <form id="create-campus-form" onSubmit={submit}><div className="live-form-grid">
        <label className="live-field"><span>Campus code</span><input name="code" required maxLength={24} defaultValue={editingCampus?.code ?? ''} readOnly={Boolean(editingCampus)} /></label>
        <label className="live-field"><span>Campus name</span><input name="name" required maxLength={150} defaultValue={editingCampus?.name ?? ''} /></label>
        <label className="live-field"><span>Location</span><input name="location" maxLength={200} defaultValue={editingCampus?.location ?? ''} /></label>
      </div>{error && <p className="live-form-error" role="alert">{error}</p>}</form>
    </ModalShell>}
    {editOpen && <ModalShell title="Edit campus" description="Update this institution campus details." icon={<Building2 size={20} />} onClose={() => setEditOpen(false)} footer={<><Button type="button" variant="ghost" onClick={() => setEditOpen(false)}>Cancel</Button><Button type="submit" form="create-campus-form" loading={busy} disabled={busy}>Save changes</Button></>}>
      <form id="create-campus-form" onSubmit={submit}><div className="live-form-grid">
        <label className="live-field"><span>Campus code</span><input name="code" required maxLength={24} defaultValue={editingCampus?.code ?? ''} readOnly /></label>
        <label className="live-field"><span>Campus name</span><input name="name" required maxLength={150} defaultValue={editingCampus?.name ?? ''} /></label>
        <label className="live-field"><span>Location</span><input name="location" maxLength={200} defaultValue={editingCampus?.location ?? ''} /></label>
      </div>{error && <p className="live-form-error" role="alert">{error}</p>}</form>
    </ModalShell>}
    {viewCampusId && <AcademicRecordViewModal recordType="campus" record={campuses.find((c) => c.id === viewCampusId)!} campuses={campuses} units={units} programmes={programmes} onClose={closeView} />}
    {institutionOverview && <AcademicRecordViewModal recordType="institution" record={institutionOverview} campuses={campuses} units={units} programmes={programmes} onClose={() => setInstitutionOverview(null)} />}
    {loading ? <TableSkeleton rows={4} columns={5} label="Loading campuses" /> : <Card className="live-table-card">
      <div className="table-card-head">
        <div><h4>Campuses</h4><p>{visible.length} matching · {campuses.length} total</p></div>
      </div>
      <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th scope="col" className="bulk-select-cell"><input type="checkbox" checked={false} onChange={() => {}} aria-label="Select all" /></th><SortableTableHeader label="Code" sortKey="code" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Campus" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Location" sortKey="location" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="active" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead><tbody>{campuses.length === 0 ? <TableEmptyRow colSpan={6} message="No campuses have been configured." /> : visible.length === 0 ? <TableEmptyRow colSpan={6} message="No campuses match these filters." /> : visible.map((campus) => <tr key={campus.id}><td className="bulk-select-cell"><input type="checkbox" aria-label={`Select ${campus.name}`} /></td><td><span className="copyable-id"><span>{campus.code}</span><button type="button" className="copyable-id-btn" title={`Copy ${campus.code}`} aria-label={`Copy ${campus.code}`} onClick={() => void copyToClipboard(campus.code, campus.code)}><Copy size={12} /></button></span></td><td>{campus.name}</td><td>{campus.location || '—'}</td><td><Badge tone={campus.active ? 'success' : 'neutral'}>{campus.active ? 'Active' : 'Inactive'}</Badge></td><td><TableRowActions actions={[{ label: 'View', icon: Eye, onClick: () => { setViewCampusId(campus.id) } }, { label: 'Edit', icon: Pencil, tone: 'info', onClick: () => editCampus(campus) }, { label: campus.active ? 'Deactivate' : 'Activate', icon: Power, tone: campus.active ? 'warning' : 'success', disabled: busy, confirmMessage: `Are you sure you want to ${campus.active ? 'deactivate' : 'activate'} ${campus.name}?`, onClick: () => void changeCampusStatus(campus) }]} /></td></tr>)}</tbody></table></div>
      <TablePagination page={activePage} pageSize={pageSize} total={sorted.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPage} onPageSizeChange={(value) => { setPageSize(value); setPage(0) }} label="Campuses pages" />
      </Card>}
  </>
}

function CurriculumPage({ programmes, courses, curricula, loading, onChanged }: {
  programmes: ApiAcademicProgramme[]
  courses: ApiAcademicCourse[]
  curricula: ApiCurriculum[]
  loading: boolean
  onChanged: () => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [createOpen, setCreateOpen] = useState(false)
  const [viewCurriculumId, setViewCurriculumId] = useState<string | null>(null)
  const [programmeId, setProgrammeId] = useState('')
  const [courseSearch, setCourseSearch] = useState('')
  const [selectedCourseIds, setSelectedCourseIds] = useState<string[]>([])
  const [listQuery, setListQuery] = useState('')
  const [listStatus, setListStatus] = useState('ALL')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const [sortKey, setSortKey] = useState('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    if (!selectedCourseIds.length) { setError('Select at least one course unit.'); return }
    setBusy(true); setError('')
    try {
      await admissionsApi.createCurriculum({
        code: String(form.get('code')).trim(),
        name: String(form.get('name')).trim(),
        programmeId: String(form.get('programmeId')),
        academicYear: String(form.get('academicYear')).trim(),
        items: selectedCourseIds.map((courseUnitId) => ({
          courseUnitId,
          yearLevel: Number(form.get('yearLevel')),
          semester: String(form.get('semester')) as 'SEMESTER_ONE' | 'SEMESTER_TWO' | 'SUMMER',
          requirementType: String(form.get('requirementType')) as 'REQUIRED' | 'ELECTIVE',
        })),
      })
      formElement.reset()
      setProgrammeId('')
      setCourseSearch('')
      setSelectedCourseIds([])
      toast.success('Curriculum draft created.')
      setCreateOpen(false)
      onChanged()
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Curriculum could not be created.') }
    finally { setBusy(false) }
  }
  const publish = async (id: string) => {
    setBusy(true)
    try { await admissionsApi.publishCurriculum(id); toast.success('Curriculum published and locked.'); onChanged() }
    catch (reason) { setError(reason instanceof Error ? reason.message : 'Curriculum could not be published.') }
    finally { setBusy(false) }
  }
  const matchingCourses = courses.filter((course) =>
    (!programmeId || course.programmeId === programmeId) &&
    `${course.code} ${course.title}`.toLocaleLowerCase().includes(courseSearch.trim().toLocaleLowerCase()))
  const selectedProgramme = programmes.find((programme) => programme.id === programmeId)
  const filteredCurricula = curricula.filter((curriculum) =>
    (!listQuery.trim() || `${curriculum.code} ${curriculum.name} ${curriculum.programmeCode} ${curriculum.programmeName} ${curriculum.academicYear}`.toLowerCase().includes(listQuery.trim().toLowerCase())) &&
    (listStatus === 'ALL' || curriculum.status === listStatus))
  const sortedCurricula = sortTableRows(filteredCurricula, (curriculum) =>
    curriculum[sortKey as 'code' | 'name' | 'programmeCode' | 'programmeName' | 'academicYear' | 'status'], sortDirection)
  const activePage = Math.min(page, Math.max(0, Math.ceil(sortedCurricula.length / pageSize) - 1))
  const visibleCurricula = sortedCurricula.slice(activePage * pageSize, (activePage + 1) * pageSize)
  const sortBy = (key: string) => {
    if (key === sortKey) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key); setSortDirection('ascending') }
    setPage(0)
  }
  const importCurricula = (records: readonly unknown[], onProgress?: (progress: ImportProgress) => void) => importAcademicRecords(records, 'curricula', (record) => {
    if (!Array.isArray(record.items) || record.items.length === 0) throw new Error('At least one curriculum course item is required.')
    const items = record.items.map((item, index) => {
      if (!item || typeof item !== 'object' || Array.isArray(item)) throw new Error(`Course item ${index + 1} must be an object.`)
      const itemRecord = item as Record<string, unknown>
      const semester = itemRecord.semester
      if (semester !== 'SEMESTER_ONE' && semester !== 'SEMESTER_TWO' && semester !== 'SUMMER') {
        throw new Error(`Course item ${index + 1} has an invalid semester.`)
      }
      const validSemester: 'SEMESTER_ONE' | 'SEMESTER_TWO' | 'SUMMER' = semester
      const requirementType = itemRecord.requirementType
      if (requirementType !== 'REQUIRED' && requirementType !== 'ELECTIVE') {
        throw new Error(`Course item ${index + 1} must be REQUIRED or ELECTIVE.`)
      }
      const validRequirementType: 'REQUIRED' | 'ELECTIVE' = requirementType
      return {
        courseUnitId: requiredText(itemRecord, 'courseUnitId', `Course item ${index + 1} course unit ID`),
        yearLevel: requiredNumber(itemRecord, 'yearLevel', `Course item ${index + 1} year level`, 1),
        semester: validSemester,
        requirementType: validRequirementType,
      }
    })
    return {
      code: requiredText(record, 'code', 'Curriculum code'),
      name: requiredText(record, 'name', 'Curriculum name'),
      programmeId: requiredText(record, 'programmeId', 'Programme ID'),
      academicYear: requiredText(record, 'academicYear', 'Academic year'),
      items,
    }
  }, (payload) => admissionsApi.createCurriculum(payload), onProgress, (payload) => payload.code)
  return <>
    <AcademicListToolbar
      label="Curricula"
      filename="academic-curricula"
      records={filteredCurricula}
      columns={[
        { header: 'Code', value: (curriculum) => curriculum.code },
        { header: 'Name', value: (curriculum) => curriculum.name },
        { header: 'Programme code', value: (curriculum) => curriculum.programmeCode },
        { header: 'Programme', value: (curriculum) => curriculum.programmeName },
        { header: 'Academic year', value: (curriculum) => curriculum.academicYear },
        { header: 'Status', value: (curriculum) => curriculum.status },
        { header: 'Course items', value: (curriculum) => curriculum.items },
      ]}
      filters={<>
        <ToolbarSearch value={listQuery} onChange={(value) => { setListQuery(value); setPage(0) }} placeholder="Name, code, programme, or year" ariaLabel="Search curricula" />
        <label className="live-field"><span>Status</span><select value={listStatus} onChange={(event) => { setListStatus(event.target.value); setPage(0) }} aria-label="Filter curricula by status"><option value="ALL">All statuses</option><option value="DRAFT">Draft</option><option value="UNDER_REVIEW">Under review</option><option value="PUBLISHED">Published</option><option value="ARCHIVED">Archived</option></select></label>
        {(listStatus !== 'ALL' || listQuery) && <Button type="button" variant="ghost" size="sm" onClick={() => { setListStatus('ALL'); setListQuery(''); setPage(0) }}><X size={13} />Clear filters</Button>}
      </>}
      createAction={<Button size="sm" onClick={() => { setError(''); setCreateOpen(true) }}><Plus size={14} /> Create curriculum</Button>}
      onImport={importCurricula}
      onImported={onChanged}
    />
    {createOpen && <ModalShell title="Create curriculum draft" description="Define a curriculum version, select its programme and course units, and save it as a draft." icon={<ListTree size={20} />} onClose={() => setCreateOpen(false)} footer={<><Button type="button" variant="ghost" onClick={() => setCreateOpen(false)}>Cancel</Button><Button type="submit" form="create-curriculum-form" loading={busy}>Create draft</Button></>}>
      <form id="create-curriculum-form" onSubmit={submit}><div className="live-form-grid">
      <label className="live-field"><span>Code</span><input name="code" required maxLength={24} /></label>
      <label className="live-field"><span>Name / version</span><input name="name" required maxLength={150} /></label>
      <EntitySearchSelect label="Programme" name="programmeId" value={programmeId} options={programmes.map((programme) => ({ value: programme.id, label: `${programme.code} — ${programme.name}`, detail: `${programme.durationYears} years` }))} onChange={(value) => { setProgrammeId(value); setSelectedCourseIds([]) }} required emptyMessage="No programmes are available." />
      <label className="live-field"><span>Academic year</span><input name="academicYear" required maxLength={9} placeholder="2026/27" /></label>
      <label className="live-field"><span>Year level</span><select name="yearLevel" defaultValue="" required disabled={!selectedProgramme}><option value="" disabled>Select year</option>{Array.from({ length: selectedProgramme?.durationYears ?? 0 }, (_, index) => index + 1).map((year) => <option key={year} value={year}>Year {year}</option>)}</select></label>
      <label className="live-field"><span>Semester</span><select name="semester"><option value="SEMESTER_ONE">Semester I</option><option value="SEMESTER_TWO">Semester II</option><option value="SUMMER">Summer</option></select></label>
      <label className="live-field"><span>Requirement</span><select name="requirementType"><option value="REQUIRED">Required</option><option value="ELECTIVE">Elective</option></select></label>
      <div className="live-field live-field-full curriculum-course-picker">
        <label htmlFor="curriculum-course-search">Search course units</label>
        <input id="curriculum-course-search" type="search" value={courseSearch} onChange={(event) => setCourseSearch(event.target.value)} placeholder="Search by course code or title" />
        <fieldset className="curriculum-course-options" aria-label="Select curriculum course units">
          <legend>{selectedCourseIds.length} course unit{selectedCourseIds.length === 1 ? '' : 's'} selected</legend>
          {matchingCourses.length ? matchingCourses.map((course) => <label className="curriculum-course-option" key={course.id}>
            <input type="checkbox" checked={selectedCourseIds.includes(course.id)} onChange={(event) => setSelectedCourseIds((current) => event.target.checked ? [...current, course.id] : current.filter((id) => id !== course.id))} />
            <span><strong>{course.code} — {course.title}</strong><small>{course.creditUnits} credit units</small></span>
          </label>) : <p>No course units match the search.</p>}
        </fieldset>
      </div>
    </div>{error && <p className="live-form-error" role="alert">{error}</p>}</form>
    </ModalShell>}
    {viewCurriculumId && <AcademicRecordViewModal recordType="curriculum" record={curricula.find((c) => c.id === viewCurriculumId)!} onClose={() => setViewCurriculumId(null)} />}
    {loading ? <TableSkeleton rows={5} columns={9} label="Loading curricula" /> : <Card className="live-table-card">
      <div className="table-card-head">
        <div><h4>Curricula</h4><p>{filteredCurricula.length} matching · {curricula.length} total</p></div>
      </div>
      <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Code" sortKey="code" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Curriculum" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Programme code" sortKey="programmeCode" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Programme" sortKey="programmeName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Academic year" sortKey="academicYear" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Courses</th><th>Credits</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead><tbody>{curricula.length === 0 ? <TableEmptyRow colSpan={9} message="No curricula have been created." /> : visibleCurricula.length === 0 ? <TableEmptyRow colSpan={9} message="No curricula match these filters." /> : visibleCurricula.map((curriculum) => <tr key={curriculum.id}><td><span className="copyable-id"><span>{curriculum.code}</span><button type="button" className="copyable-id-btn" title={`Copy ${curriculum.code}`} aria-label={`Copy ${curriculum.code}`} onClick={() => void copyToClipboard(curriculum.code, curriculum.code)}><Copy size={12} /></button></span></td><td>{curriculum.name}</td><td>{curriculum.programmeCode}</td><td>{curriculum.programmeName}</td><td>{curriculum.academicYear}</td><td>{curriculum.items?.length ?? 0}</td><td>{curriculum.totalCredits}</td><td><Badge tone={curriculum.status === 'PUBLISHED' ? 'success' : 'neutral'}>{curriculum.status}</Badge></td><td><TableRowActions actions={[{ label: 'View curriculum', icon: Eye, onClick: () => setViewCurriculumId(curriculum.id) }, ...(curriculum.status === 'DRAFT' ? [{ label: 'Publish curriculum', icon: Check, tone: 'success' as const, disabled: busy, confirmMessage: `Publish ${curriculum.name}? Once published, it is locked for registrations.`, onClick: () => void publish(curriculum.id) }] : [])]} /></td></tr>)}</tbody></table></div>
      <TablePagination page={activePage} pageSize={pageSize} total={sortedCurricula.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPage} onPageSizeChange={(value) => { setPageSize(value); setPage(0) }} label="Curricula pages" />
    </Card>}
  </>
}

function GradingPage({ scales, loading, onChanged }: { scales: ApiGradingScale[]; loading: boolean; onChanged: () => void }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [query, setQuery] = useState('')
  const [status, setStatus] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const [sortKey, setSortKey] = useState('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const [createOpen, setCreateOpen] = useState(false)
  const [editingScale, setEditingScale] = useState<ApiGradingScale | null>(null)
  const [viewScaleId, setViewScaleId] = useState<string | null>(null)
  const [bands, setBands] = useState<GradeBandDraft[]>([{ id: 0, grade: '', minimumScore: '', maximumScore: '', gradePoints: '', passGrade: true }])
  const [nextBandId, setNextBandId] = useState(1)
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    if (!bands.length || bands.some((band) => !band.grade || band.minimumScore === '' || band.maximumScore === '')) {
      setError('Complete the grade, minimum, and maximum for every grade band.')
      return
    }
    if (bands.some((band) => Number(band.minimumScore) > Number(band.maximumScore))) {
      setError('Each grade band minimum must be less than or equal to its maximum.')
      return
    }
    const gradeBands = bands.map((band) => ({
      grade: band.grade,
      minimumScore: Number(band.minimumScore),
      maximumScore: Number(band.maximumScore),
      gradePoints: band.gradePoints ? Number(band.gradePoints) : null,
      passGrade: band.passGrade,
    }))
    setBusy(true); setError('')
    try {
      if (editingScale) {
        await admissionsApi.updateGradingScale(editingScale.id, {
          code: String(form.get('code')).trim(),
          name: String(form.get('name')).trim(),
          awardLevel: String(form.get('awardLevel')),
          scaleType: String(form.get('scaleType')),
          minimumScore: Number(form.get('minimumScore')),
          maximumScore: Number(form.get('maximumScore')),
          passMark: Number(form.get('passMark')),
          effectiveFrom: String(form.get('effectiveFrom')),
          bands: gradeBands,
        })
        toast.success('Grading scale updated.')
      } else {
        await admissionsApi.createGradingScale({
          code: String(form.get('code')).trim(),
          name: String(form.get('name')).trim(),
          awardLevel: String(form.get('awardLevel')),
          scaleType: String(form.get('scaleType')),
          minimumScore: Number(form.get('minimumScore')),
          maximumScore: Number(form.get('maximumScore')),
          passMark: Number(form.get('passMark')),
          effectiveFrom: String(form.get('effectiveFrom')),
          bands: gradeBands,
        })
        formElement.reset()
        toast.success('Grading scale created.')
      }
      setBands([{ id: 0, grade: '', minimumScore: '', maximumScore: '', gradePoints: '', passGrade: true }])
      setNextBandId(1)
      setCreateOpen(false)
      setEditingScale(null)
      onChanged()
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Grading scale could not be saved.') }
    finally { setBusy(false) }
  }
  const filtered = scales.filter((scale) =>
    (!query.trim() || `${scale.code} ${scale.name} ${scale.awardLevel} ${scale.scaleType}`.toLowerCase().includes(query.trim().toLowerCase())) &&
    (status === 'ALL' || (status === 'ACTIVE' ? scale.active : !scale.active)))
  const sorted = sortTableRows(filtered, (scale) => sortKey === 'active'
    ? scale.active ? 'Active' : 'Inactive'
    : scale[sortKey as 'code' | 'name' | 'awardLevel' | 'scaleType' | 'effectiveFrom'], sortDirection)
  const activePage = Math.min(page, Math.max(0, Math.ceil(sorted.length / pageSize) - 1))
  const visible = sorted.slice(activePage * pageSize, (activePage + 1) * pageSize)
  const sortBy = (key: string) => {
    if (key === sortKey) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key); setSortDirection('ascending') }
    setPage(0)
  }
  const importGradingScales = (records: readonly unknown[], onProgress?: (progress: ImportProgress) => void) => importAcademicRecords(records, 'grading scales', (record) => {
    if (!Array.isArray(record.bands) || record.bands.length === 0) throw new Error('At least one grade band is required.')
    const bands = record.bands.map((band, index) => {
      if (!band || typeof band !== 'object' || Array.isArray(band)) throw new Error(`Grade band ${index + 1} must be an object.`)
      const bandRecord = band as Record<string, unknown>
      const passGrade = bandRecord.passGrade
      if (typeof passGrade !== 'boolean' && passGrade !== 'true' && passGrade !== 'false') {
        throw new Error(`Grade band ${index + 1} passGrade must be true or false.`)
      }
      const gradePointsValue = bandRecord.gradePoints
      const gradePoints = gradePointsValue === undefined || gradePointsValue === null || gradePointsValue === ''
        ? null
        : requiredNumber({ gradePoints: gradePointsValue }, 'gradePoints', `Grade band ${index + 1} grade points`)
      return {
        grade: requiredText(bandRecord, 'grade', `Grade band ${index + 1} grade`),
        minimumScore: requiredNumber(bandRecord, 'minimumScore', `Grade band ${index + 1} minimum score`),
        maximumScore: requiredNumber(bandRecord, 'maximumScore', `Grade band ${index + 1} maximum score`),
        gradePoints,
        passGrade: passGrade === true || passGrade === 'true',
      }
    })
    return {
      code: requiredText(record, 'code', 'Grading scale code'),
      name: requiredText(record, 'name', 'Grading scale name'),
      awardLevel: requiredText(record, 'awardLevel', 'Award level'),
      scaleType: requiredText(record, 'scaleType', 'Scale type'),
      minimumScore: requiredNumber(record, 'minimumScore', 'Minimum score'),
      maximumScore: requiredNumber(record, 'maximumScore', 'Maximum score'),
      passMark: requiredNumber(record, 'passMark', 'Pass mark'),
      effectiveFrom: requiredText(record, 'effectiveFrom', 'Effective from date'),
      bands,
    }
  }, (payload) => admissionsApi.createGradingScale(payload), onProgress, (payload) => payload.code)
  return <>
    <div className="staff-directory-controls admissions-workflow-toolbar">
      <ToolbarSearch value={query} onChange={(value) => { setQuery(value); setPage(0) }} placeholder="Search name, code, award level, or scale type" ariaLabel="Search grading scales" />
      <select className="live-field" value={status} onChange={(event) => { setStatus(event.target.value as typeof status); setPage(0) }} aria-label="Filter by status">
        <option value="ALL">All statuses</option>
        <option value="ACTIVE">Active</option>
        <option value="INACTIVE">Inactive</option>
      </select>
      {(status !== 'ALL' || query) && <Button type="button" variant="ghost" size="sm" onClick={() => { setStatus('ALL'); setQuery(''); setPage(0) }}><X size={13} />Clear filters</Button>}
      <div className="staff-directory-actions">
        <Button type="button" variant="outline" size="sm" exportFormat="csv" disabled={loading || filtered.length === 0} onClick={() => {
          downloadCsv(
            'academic-grading-scales.csv',
            ['Code', 'Name', 'Award level', 'Scale type', 'Minimum', 'Maximum', 'Pass mark', 'Effective from', 'Bands', 'Status'],
            filtered.map((scale) => [scale.code, scale.name, scale.awardLevel, scale.scaleType, scale.minimumScore, scale.maximumScore, scale.passMark, scale.effectiveFrom, scale.bands?.length ?? 0, scale.active ? 'Active' : 'Inactive']),
          )
          toast.success(`Exported ${filtered.length} grading scale(s).`)
        }}><Download size={14} /> Export CSV</Button>
        <Button type="button" size="sm" onClick={() => { setError(''); setEditingScale(null); setBands([{ id: 0, grade: '', minimumScore: '', maximumScore: '', gradePoints: '', passGrade: true }]); setNextBandId(1); setCreateOpen(true) }}>
          <Plus size={14} /> Create grading scale
        </Button>
      </div>
    </div>
    {createOpen && <ModalShell title={editingScale ? 'Edit grading scale' : 'Create grading scale'} description="Define a grading scale and the score bands used by result calculations." icon={<ShieldCheck size={20} />} onClose={() => { setCreateOpen(false); setEditingScale(null) }} footer={<><Button type="button" variant="ghost" onClick={() => { setCreateOpen(false); setEditingScale(null) }}>Cancel</Button><Button type="submit" form="create-grading-scale-form" loading={busy}>{editingScale ? 'Save changes' : 'Create scale'}</Button></>}>

      <form id="create-grading-scale-form" onSubmit={submit} key={editingScale?.id ?? 'create'}><div className="live-form-grid">
      <label className="live-field"><span>Code</span><input name="code" required maxLength={24} placeholder="e.g. GRS-001" defaultValue={editingScale?.code ?? ""} disabled={!!editingScale} /></label>
      <label className="live-field"><span>Name</span><input name="name" required maxLength={150} placeholder="e.g. University Percentage Scale" defaultValue={editingScale?.name ?? ""} /></label>
      <label className="live-field"><span>Award level</span><select name="awardLevel" defaultValue={editingScale?.awardLevel ?? "Bachelor"}><option>Bachelor</option><option>Diploma</option><option>Certificate</option><option>Master</option><option>Doctorate</option></select></label>
      <label className="live-field"><span>Scale type</span><select name="scaleType" defaultValue={editingScale?.scaleType ?? "Percentage"}><option>Percentage</option><option>Letter grade</option><option>Grade point average</option><option>Pass / fail</option></select></label>
      <label className="live-field"><span>Minimum</span><input name="minimumScore" type="number" min="0" step="0.001" required placeholder="e.g. 0" defaultValue={editingScale?.minimumScore ?? ""} /></label>
      <label className="live-field"><span>Maximum</span><input name="maximumScore" type="number" min="0" step="0.001" required placeholder="e.g. 100" defaultValue={editingScale?.maximumScore ?? ""} /></label>
      <label className="live-field"><span>Pass mark</span><input name="passMark" type="number" min="0" step="0.001" required placeholder="e.g. 50" defaultValue={editingScale?.passMark ?? ""} /></label>
      <label className="live-field"><span>Effective from</span><input name="effectiveFrom" type="date" required placeholder="YYYY-MM-DD" defaultValue={editingScale?.effectiveFrom ?? ""} /></label>
      <section className="live-field live-field-full grading-band-editor" aria-label="Grade bands">
        <div className="grading-band-heading"><span><strong>Grade bands</strong><small>Add the score range and grade awarded for each band.</small></span><Button type="button" size="sm" variant="outline" onClick={() => { setBands((current) => [...current, { id: nextBandId, grade: '', minimumScore: '', maximumScore: '', gradePoints: '', passGrade: true }]); setNextBandId((id) => id + 1) }}><Plus size={13} />Add grade</Button></div>
        <div className="grading-band-list">{bands.map((band, index) => <div className="grading-band-row" key={band.id}>
            <label className="live-field"><span>Grade</span><select value={band.grade} onChange={(event) => setBands((current) => current.map((item) => item.id === band.id ? { ...item, grade: event.target.value } : item))} required><option value="">Select grade (e.g. A+, B-, C+)</option>{gradingBandGrades.map((grade) => <option value={grade} key={grade}>{grade}</option>)}</select></label>
            <label className="live-field"><span>Minimum score</span><input type="number" min="0" step="0.001" value={band.minimumScore} onChange={(event) => setBands((current) => current.map((item) => item.id === band.id ? { ...item, minimumScore: event.target.value } : item))} required placeholder="e.g. 80" /></label>
            <label className="live-field"><span>Maximum score</span><input type="number" min="0" step="0.001" value={band.maximumScore} onChange={(event) => setBands((current) => current.map((item) => item.id === band.id ? { ...item, maximumScore: event.target.value } : item))} required placeholder="e.g. 100" /></label>
            <label className="live-field"><span>Grade points (optional)</span><input type="number" min="0" step="0.001" value={band.gradePoints} onChange={(event) => setBands((current) => current.map((item) => item.id === band.id ? { ...item, gradePoints: event.target.value } : item))} placeholder="e.g. 5.0" /></label>
          <label className="grading-band-pass"><input type="checkbox" checked={band.passGrade} onChange={(event) => setBands((current) => current.map((item) => item.id === band.id ? { ...item, passGrade: event.target.checked } : item))} />Passing grade</label>
          <Button type="button" variant="ghost" size="sm" aria-label={`Remove grade band ${index + 1}`} disabled={bands.length === 1} onClick={() => setBands((current) => current.filter((item) => item.id !== band.id))}><Trash2 size={14} /></Button>
        </div>)}</div>
      </section>
    </div>{error && <p className="live-form-error" role="alert">{error}</p>}</form>
    </ModalShell>}
    {viewScaleId && <AcademicRecordViewModal recordType="scale" record={scales.find((s) => s.id === viewScaleId)!} onClose={() => setViewScaleId(null)} />}
    {loading ? <TableSkeleton rows={5} columns={9} label="Loading grading scales" /> : <Card className="live-table-card">
      <div className="table-card-head">
        <div><h4>Grading scales</h4><p>{filtered.length} matching · {scales.length} total</p></div>
      </div>
      <div className="table-responsive" role="region" aria-label="Grading scales directory" tabIndex={0}><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Code" sortKey="code" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Scale" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Award level" sortKey="awardLevel" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Type" sortKey="scaleType" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Range</th><th>Bands</th><SortableTableHeader label="Effective" sortKey="effectiveFrom" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="active" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead><tbody>{scales.length === 0 ? <TableEmptyRow colSpan={9} message="No grading scales have been created." /> : visible.length === 0 ? <TableEmptyRow colSpan={9} message="No grading scales match these filters." /> : visible.map((scale) => <tr key={scale.id}><td><span className="copyable-id"><span>{scale.code}</span><button type="button" className="copyable-id-btn" title={`Copy ${scale.code}`} aria-label={`Copy ${scale.code}`} onClick={() => void copyToClipboard(scale.code, scale.code)}><Copy size={12} /></button></span></td><td><strong>{scale.name}</strong></td><td>{scale.awardLevel}</td><td>{scale.scaleType}</td><td>{scale.minimumScore}–{scale.maximumScore} (pass {scale.passMark})</td><td>{scale.bands?.length ?? 0}</td><td>{scale.effectiveFrom}</td><td><Badge tone={scale.active ? 'success' : 'neutral'}>{scale.active ? 'Active' : 'Inactive'}</Badge></td><td>    <TableRowActions actions={[
      { label: 'View grading scale', icon: Eye, onClick: () => setViewScaleId(scale.id) },
      { label: 'Edit grading scale', icon: Pencil, tone: 'info', onClick: () => {
        const s = scale
        setBands(s.bands.map((band, index) => ({ id: index, grade: band.grade, minimumScore: String(band.minimumScore), maximumScore: String(band.maximumScore), gradePoints: band.gradePoints != null ? String(band.gradePoints) : '', passGrade: band.passGrade })))
        setNextBandId(s.bands.length + 1)
        setEditingScale(s)
        setError('')
        setCreateOpen(true)
      } },
      { label: scale.active ? 'Deactivate grading scale' : 'Activate grading scale', icon: scale.active ? Power : ShieldCheck, tone: scale.active ? 'warning' : 'success', onClick: () => void admissionsApi.changeGradingScaleStatus(scale.id, !scale.active).then(() => { toast.success(scale.active ? 'Grading scale deactivated.' : 'Grading scale activated.'); onChanged() }).catch((e) => toast.error(e instanceof Error ? e.message : 'Status change failed.')) },
    ]} /></td></tr>)}</tbody></table></div>
      {filtered.length > 0 && <TablePagination page={activePage} pageSize={pageSize} total={filtered.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPage} onPageSizeChange={(value) => { setPageSize(value); setPage(0) }} label="Grading scales pages" />}
    </Card>}
  </>
}
