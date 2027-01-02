import { useEffect, useState, type FormEvent } from 'react'
import { createPortal } from 'react-dom'
import { Link } from 'react-router-dom'
import toast from 'react-hot-toast'
import { BookOpenText, Building2, CalendarDays, Copy, Eye, GraduationCap, Pencil, Plus, Power, RefreshCw, X } from 'lucide-react'
import { useAppContext } from '../../app-context'
import { maskDatabaseId } from '../../lib/formatters'
import {
  admissionsApi,
  type ApiAcademicCourse,
  type ApiAcademicRecordStudentCount,
  type ApiAcademicPeriod,
  type ApiAcademicProgramme,
  type ApiAcademicUnit,
  type ApiAcademicUnitType,
  type ApiStaffLeadershipCampus,
} from '../../admissions-api'
import { Badge, Button, Card, ErrorState, SortableTableHeader, TableEmptyRow, TablePagination, TableRowActions, TableSkeleton, ToolbarSearch, sortTableRows, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'
import { AcademicListToolbar, importAcademicRecords, optionalActive, optionalText, requiredNumber, requiredText } from './AcademicListToolbar'
import type { ImportProgress } from '../shared/ImportFilePicker'

async function copyToClipboard(value: string, label: string) {
  try {
    await navigator.clipboard.writeText(value)
    toast.success(`Copied ${label}`)
  } catch {
    toast.error(`Could not copy ${label}.`)
  }
}

const academicTabs = [
  { label: 'Faculties & schools', href: '/academics/faculties', icon: Building2 },
  { label: 'Departments', href: '/academics/departments', icon: Building2 },
  { label: 'Programmes', href: '/academics/programmes', icon: GraduationCap },
  { label: 'Course units', href: '/academics/courses', icon: BookOpenText },
  { label: 'Calendar', href: '/academics/calendar', icon: CalendarDays },
]

function effectiveCampusId(unit: ApiAcademicUnit, unitsById: Map<string, ApiAcademicUnit>, visited = new Set<string>()): string | null {
  if (unit.campusId) return unit.campusId
  if (!unit.parentUnitId || visited.has(unit.id)) return null
  visited.add(unit.id)
  const parent = unitsById.get(unit.parentUnitId)
  return parent ? effectiveCampusId(parent, unitsById, visited) : null
}

function campusLabel(unit: ApiAcademicUnit, unitsById: Map<string, ApiAcademicUnit>, campuses: Array<{ id: string; name: string }>) {
  const campusId = effectiveCampusId(unit, unitsById)
  return campusId === null ? 'All campuses' : campuses.find((campus) => campus.id === campusId)?.name ?? 'Campus unavailable'
}

type Props = { path: string }

export function LiveAcademicStructure({ path }: Props) {
  const { can } = useAppContext()
  const [refreshKey, setRefreshKey] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [units, setUnits] = useState<ApiAcademicUnit[]>([])
  const [campuses, setCampuses] = useState<ApiStaffLeadershipCampus[]>([])
  const [programmes, setProgrammes] = useState<ApiAcademicProgramme[]>([])
  const [courses, setCourses] = useState<ApiAcademicCourse[]>([])
  const [periods, setPeriods] = useState<ApiAcademicPeriod[]>([])
  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    const load = async () => {
      try {
        if (path === '/academics/faculties' || path === '/academics/departments') {
          const [unitRows, campusRows, programmeRows] = await Promise.all([
            admissionsApi.academicUnits(),
            admissionsApi.staffLeadershipCampuses().catch(() => [] as ApiStaffLeadershipCampus[]),
            admissionsApi.academicProgrammes(),
          ])
          if (active) { setUnits(unitRows); setCampuses(campusRows); setProgrammes(programmeRows) }
        } else if (path === '/academics/programmes') {
          const [unitRows, programmeRows] = await Promise.all([
            admissionsApi.academicUnits(), admissionsApi.academicProgrammes(),
          ])
          if (active) { setUnits(unitRows); setProgrammes(programmeRows) }
        } else if (path === '/academics/courses') {
          const [unitRows, programmeRows, courseRows] = await Promise.all([
            admissionsApi.academicUnits(),
            admissionsApi.academicProgrammes(),
            admissionsApi.academicCourses(),
          ])
          if (active) { setUnits(unitRows); setProgrammes(programmeRows); setCourses(courseRows) }
        } else if (path === '/academics/calendar') {
          const result = await admissionsApi.academicPeriods()
          if (active) setPeriods(result)
        }
      } catch (reason) {
        if (active) setError(messageOf(reason))
      } finally {
        if (active) setLoading(false)
      }
    }
    void load()
    return () => { active = false }
  }, [path, refreshKey])

  const refresh = () => setRefreshKey((value) => value + 1)
  if (!can('academics.view')) return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have access to academic structure.</p></Card>

  return <section className="live-academic-page">
    <div className="live-module-tabbar">
      <nav className="live-module-tabs" aria-label="Academic structure workflows">
        {academicTabs.map(({ label, href, icon: Icon }) => <Link key={href} to={href} className={path === href ? 'live-module-tab active' : 'live-module-tab'}><Icon size={15} />{label}</Link>)}
      </nav>
      <Button variant="outline" size="sm" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
    </div>
    {error ? <ErrorState title="Academic data could not be loaded" description={error} onRetry={refresh} /> :
      path === '/academics/faculties' ? <UnitPage kind="faculty" units={units} campuses={campuses} programmes={programmes} loading={loading} onChanged={refresh} /> :
        path === '/academics/departments' ? <UnitPage kind="department" units={units} campuses={campuses} programmes={programmes} loading={loading} onChanged={refresh} /> :
          path === '/academics/programmes' ? <ProgrammePage units={units} programmes={programmes} loading={loading} onChanged={refresh} /> :
            path === '/academics/courses' ? <CoursePage units={units} programmes={programmes} courses={courses} loading={loading} onChanged={refresh} /> :
              path === '/academics/calendar' ? <PeriodPage periods={periods} loading={loading} onChanged={refresh} /> : null}
  </section>
}

function UnitPage({ kind, units, campuses, programmes, loading, onChanged }: {
  kind: 'faculty' | 'department'
  units: ApiAcademicUnit[]
  campuses: ApiStaffLeadershipCampus[]
  programmes: ApiAcademicProgramme[]
  loading: boolean
  onChanged: () => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [unitType, setUnitType] = useState<'FACULTY' | 'SCHOOL'>('FACULTY')
  const [dialogOpen, setDialogOpen] = useState(false)
  const [editingUnit, setEditingUnit] = useState<ApiAcademicUnit | null>(null)
  const [viewUnitId, setViewUnitId] = useState<string | null>(null)
  const [query, setQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL')
  const [sortKey, setSortKey] = useState<'code' | 'name' | 'type' | 'parent' | 'status'>('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const parents = units.filter((unit) => (unit.active || unit.id === editingUnit?.parentUnitId)
    && (unit.type === 'FACULTY' || unit.type === 'SCHOOL'))
  const parentOptions = editingUnit?.type === 'SCHOOL'
    ? units.filter((unit) => unit.type === 'FACULTY' && (unit.active || unit.id === editingUnit.parentUnitId))
    : parents
  const rows = kind === 'faculty'
    ? units.filter((unit) => unit.type === 'FACULTY' || unit.type === 'SCHOOL')
    : units.filter((unit) => unit.type === 'DEPARTMENT')
  const unitsById = new Map(units.map((unit) => [unit.id, unit]))
  const filteredRows = rows.filter((unit) =>
    (!query.trim() || `${unit.name} ${unit.code} ${unit.parentName ?? ''} ${unit.deanName ?? ''} ${unit.hodName ?? ''}`.toLowerCase().includes(query.trim().toLowerCase())) &&
    (statusFilter === 'ALL' || (statusFilter === 'ACTIVE' ? unit.active : !unit.active)))
  const sortedRows = sortTableRows(filteredRows, (unit) => sortKey === 'parent' ? unit.parentName : sortKey === 'status' ? (unit.active ? 'Active' : 'Inactive') : unit[sortKey], sortDirection)
  const activePage = Math.min(page, Math.max(0, Math.ceil(sortedRows.length / pageSize) - 1))
  const visibleRows = sortedRows.slice(activePage * pageSize, (activePage + 1) * pageSize)
  const toggleSort = (key: string) => {
    const next = key as typeof sortKey
    if (sortKey === next) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(next); setSortDirection('ascending') }
  }

  const closeDialog = () => {
    setDialogOpen(false)
    setEditingUnit(null)
  }
  const closeView = () => setViewUnitId(null)

  const editUnit = (unit: ApiAcademicUnit) => {
    setEditingUnit(unit)
    setUnitType(unit.type === 'SCHOOL' ? 'SCHOOL' : 'FACULTY')
    setError('')
    setDialogOpen(true)
  }

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const type = editingUnit?.type ?? (kind === 'department' ? 'DEPARTMENT' : String(form.get('type')) as 'FACULTY' | 'SCHOOL')
    const parentUnitId = type === 'FACULTY' ? undefined : String(form.get('parentUnitId') || '')
    const campusId = String(form.get('campusId') || '').trim() || undefined
    setBusy(true)
    setError('')
    try {
      if (editingUnit) {
        await admissionsApi.updateAcademicUnit(editingUnit.id, {
          name: String(form.get('name')).trim(),
          ...(parentUnitId ? { parentUnitId } : {}),
          ...(campusId ? { campusId } : {}),
        })
      } else {
        await admissionsApi.createAcademicUnit({
          type,
          code: String(form.get('code')).trim(),
          name: String(form.get('name')).trim(),
          ...(parentUnitId ? { parentUnitId } : {}),
          ...(campusId ? { campusId } : {}),
        })
      }
      formElement.reset()
      setUnitType('FACULTY')
      toast.success(editingUnit ? `${editingUnit.name} updated.` : `${type === 'DEPARTMENT' ? 'Department' : type.toLowerCase()} created.`)
      closeDialog()
      onChanged()
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }

  const changeStatus = async (unit: ApiAcademicUnit) => {
    setBusy(true)
    setError('')
    try {
      await admissionsApi.changeAcademicUnitStatus(unit.id, !unit.active)
      toast.success(`${unit.name} ${unit.active ? 'deactivated' : 'activated'}.`)
      onChanged()
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const importUnits = (records: readonly unknown[], onProgress?: (progress: ImportProgress) => void) => importAcademicRecords(records, kind === 'department' ? 'departments' : 'academic units', (record) => {
    let type: ApiAcademicUnitType
    if (kind === 'department') type = 'DEPARTMENT'
    else if (record.type === undefined || record.type === 'FACULTY') type = 'FACULTY'
    else if (record.type === 'SCHOOL') type = 'SCHOOL'
    else throw new Error('Type must be FACULTY or SCHOOL.')
    const parentUnitId = optionalText(record, 'parentUnitId')
    if (type === 'SCHOOL' && !parentUnitId) throw new Error('Parent faculty ID is required for a school.')
    return {
      type,
      code: requiredText(record, 'code', 'Code'),
      name: requiredText(record, 'name', 'Name'),
      ...(parentUnitId ? { parentUnitId } : {}),
    }
  }, (payload) => admissionsApi.createAcademicUnit(payload), onProgress,
  (payload) => `${payload.type}:${payload.code}`)
  return <>
    <AcademicListToolbar
      label={kind === 'department' ? 'Departments' : 'Faculties and schools'}
      filename={kind === 'department' ? 'academic-departments' : 'academic-faculties-and-schools'}
      records={filteredRows}
      columns={[
        { header: 'Code', value: (unit) => unit.code },
        { header: 'Name', value: (unit) => unit.name },
        { header: 'Type', value: (unit) => unit.type },
        { header: 'Parent unit', value: (unit) => unit.parentName },
        { header: 'Campus', value: (unit) => campusLabel(unit, unitsById, campuses) },
        { header: kind === 'department' ? 'Head of Department' : 'Dean', value: (unit) => kind === 'department' ? unit.hodName : unit.deanName },
        { header: 'Status', value: (unit) => unit.active ? 'Active' : 'Inactive' },
      ]}
      filters={<>
        <ToolbarSearch value={query} onChange={(value) => { setQuery(value); setPage(0) }} placeholder="Name, code, or parent unit" ariaLabel="Search units" />
        <label className="live-field"><span>Status</span><select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value as typeof statusFilter); setPage(0) }} aria-label="Filter units by status"><option value="ALL">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label>
        {(statusFilter !== 'ALL' || query) && <Button type="button" variant="ghost" size="sm" onClick={() => { setStatusFilter('ALL'); setQuery(''); setPage(0) }}><X size={13} />Clear filters</Button>}
      </>}
      createAction={<Button type="button" size="sm" onClick={() => { setEditingUnit(null); setError(''); setUnitType('FACULTY'); setDialogOpen(true) }}><Plus size={14} />Add {kind === 'department' ? 'department' : 'faculty or school'}</Button>}
      onImport={importUnits}
      onImported={onChanged}
    />
    {dialogOpen && <ModalShell title={editingUnit ? `Edit ${editingUnit.type.toLowerCase()}` : `Add ${kind === 'department' ? 'department' : 'faculty or school'}`} description={editingUnit ? 'Update this academic unit’s name and parent.' : "Add an academic unit to the institution's organisational structure."} icon={<Building2 size={20} />} onClose={closeDialog} footer={<><Button type="button" variant="ghost" onClick={closeDialog}>Cancel</Button><Button type="submit" form="create-academic-unit" loading={busy} disabled={editingUnit?.type === 'SCHOOL' && parents.length === 0}>{editingUnit ? 'Save changes' : 'Create unit'}</Button></>}>
      <form id="create-academic-unit" onSubmit={submit}>
        <div className="live-form-grid">
          {!editingUnit && kind === 'faculty' && <label className="live-field"><span>Unit type</span><select name="type" value={unitType} onChange={(event) => setUnitType(event.target.value as 'FACULTY' | 'SCHOOL')}><option value="FACULTY">Faculty</option><option value="SCHOOL">School</option></select></label>}
          {!editingUnit && <label className="live-field"><span>Code</span><input name="code" required maxLength={24} /></label>}
          {editingUnit && <label className="live-field"><span>Code</span><input value={editingUnit.code} readOnly /></label>}
          <label className="live-field"><span>Name</span><input name="name" required maxLength={120} placeholder={kind === 'department' ? 'e.g. Administration' : 'e.g. School of Computing'} defaultValue={editingUnit?.name ?? ''} /></label>
          {(kind === 'department' || editingUnit?.type === 'SCHOOL') && <label className="live-field"><span>{editingUnit?.type === 'SCHOOL' ? 'Parent faculty' : 'Faculty or school'}{kind === 'department' && editingUnit?.type !== 'SCHOOL' && <small> (optional)</small>}</span><select name="parentUnitId" required={editingUnit?.type === 'SCHOOL'} defaultValue={editingUnit?.parentUnitId ?? ''}><option value="" disabled={editingUnit?.type === 'SCHOOL'}>{kind === 'department' && editingUnit?.type !== 'SCHOOL' ? 'No parent (e.g. administration)' : 'Select a parent unit'}</option>{parentOptions.map((unit) => <option value={unit.id} key={unit.id}>{unit.type === 'SCHOOL' && unit.parentName ? `${unit.parentName} · ` : ''}{unit.name} ({unit.type.toLowerCase()})</option>)}</select></label>}
          {!editingUnit && kind === 'faculty' && <label className="live-field"><span>Parent faculty <small>(required for a school)</small></span><select name="parentUnitId" required={unitType === 'SCHOOL'} defaultValue=""><option value="">{unitType === 'SCHOOL' ? 'Select a parent faculty' : 'Not applicable'}</option>{units.filter((unit) => unit.type === 'FACULTY' && unit.active).map((unit) => <option value={unit.id} key={unit.id}>{unit.name}</option>)}</select></label>}
          <label className="live-field"><span>Campus <small>(optional)</small></span><select name="campusId" defaultValue={editingUnit?.campusId ?? ''}><option value="">All campuses / inherit parent</option>{campuses.map((c) => <option key={c.id} value={c.id}>{c.name} ({c.code})</option>)}</select></label>
        </div>
        {kind === 'department' && parents.length === 0 && <p className="live-form-hint">A faculty or school is optional for departments such as Administration.</p>}
        {error && <p className="live-form-error" role="alert">{error}</p>}
      </form>
    </ModalShell>}
    {viewUnitId && <AcademicRecordViewModal recordType={kind === 'department' ? 'department' : 'unit'} record={units.find((u) => u.id === viewUnitId)!} campuses={campuses} units={units} programmes={programmes} onClose={closeView} />}
    {error && !dialogOpen && !viewUnitId && <p className="live-form-error" role="alert">{error}</p>}
    {loading ? <TableSkeleton rows={5} columns={7} label="Loading academic units" /> :
      <Card className="live-table-card">
        <div className="table-card-head">
          <div><h4>{kind === 'department' ? 'Departments' : 'Faculties & schools'}</h4><p>{visibleRows.length} matching · {rows.length} total</p></div>
        </div>
        <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr><th scope="col" className="bulk-select-cell"><input type="checkbox" checked={false} onChange={() => {}} aria-label="Select all" /></th><SortableTableHeader label="Code" sortKey="code" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Name" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Type" sortKey="type" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Parent" sortKey="parent" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><th>Campus</th>{kind === 'department' ? <th>Head of Department</th> : <th>Dean</th>}<th>Programme count</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><th>Action</th></tr></thead>
        <tbody>{rows.length === 0 ? <TableEmptyRow colSpan={10} message={`No ${kind === 'department' ? 'departments' : 'faculties or schools'} are configured yet.`} /> :
          visibleRows.length === 0 ? <TableEmptyRow colSpan={10} message="No academic units match these filters." actionLabel="Clear filters" onAction={() => { setQuery(''); setStatusFilter('ALL'); setPage(0) }} /> :
          visibleRows.map((unit) => {
            const directChildIds = units.filter((candidate) => candidate.parentUnitId === unit.id).map((candidate) => candidate.id)
            const programmeCount = kind === 'department'
              ? programmes.filter((programme) => programme.departmentId === unit.id).length
              : programmes.filter((programme) => programme.faculty === unit.name
                || units.some((candidate) => candidate.id === programme.departmentId
                  && (candidate.parentUnitId === unit.id || directChildIds.includes(candidate.parentUnitId ?? '')))).length
            return <tr key={unit.id}><td className="bulk-select-cell"><input type="checkbox" aria-label={`Select ${unit.name}`} /></td><td><span className="copyable-id"><span>{unit.code}</span><button type="button" className="copyable-id-btn" title={`Copy ${unit.code}`} aria-label={`Copy ${unit.code}`} onClick={() => void copyToClipboard(unit.code, unit.code)}><Copy size={12} /></button></span></td><td>{unit.name}</td><td>{unit.type.toLowerCase()}</td><td>{unit.parentName ?? '—'}</td><td>{campusLabel(unit, unitsById, campuses)}</td><td>{kind === 'department' ? unit.hodName ?? 'Unassigned' : unit.deanName ?? 'Unassigned'}</td><td>{programmeCount}</td><td><Badge tone={unit.active ? 'success' : 'neutral'}>{unit.active ? 'Active' : 'Inactive'}</Badge></td><td><TableRowActions actions={[{ label: 'View', icon: Eye, onClick: () => { setViewUnitId(unit.id) } }, { label: 'Edit', icon: Pencil, tone: 'info', onClick: () => editUnit(unit) }, { label: unit.active ? 'Deactivate' : 'Activate', icon: Power, tone: unit.active ? 'warning' : 'success', disabled: busy, confirmMessage: `Are you sure you want to ${unit.active ? 'deactivate' : 'activate'} ${unit.name}?`, onClick: () => void changeStatus(unit) }]} /></td></tr>
          })}</tbody>
      </table></div>
      <TablePagination page={activePage} pageSize={pageSize} total={sortedRows.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPage} onPageSizeChange={(value) => { setPageSize(value); setPage(0) }} label="Academic units pages" />
      </Card>}
  </>}

function ProgrammePage({ units, programmes, loading, onChanged }: {
  units: ApiAcademicUnit[]
  programmes: ApiAcademicProgramme[]
  loading: boolean
  onChanged: () => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [dialogOpen, setDialogOpen] = useState(false)
  const [editingProgramme, setEditingProgramme] = useState<ApiAcademicProgramme | null>(null)
  const [viewProgrammeId, setViewProgrammeId] = useState<string | null>(null)
  const [query, setQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL')
  const [sortKey, setSortKey] = useState<'name' | 'faculty' | 'durationYears' | 'totalCredits'>('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const departments = units.filter((unit) => unit.type === 'DEPARTMENT' && unit.active)
  const filteredProgrammes = programmes.filter((programme) =>
    (!query.trim() || `${programme.code} ${programme.name} ${programme.faculty}`.toLowerCase().includes(query.trim().toLowerCase())) &&
    (statusFilter === 'ALL' || (statusFilter === 'ACTIVE' ? programme.active : !programme.active)))
  const sortedProgrammes = sortTableRows(filteredProgrammes, (programme) => programme[sortKey], sortDirection)
  const activePage = Math.min(page, Math.max(0, Math.ceil(sortedProgrammes.length / pageSize) - 1))
  const visibleProgrammes = sortedProgrammes.slice(activePage * pageSize, (activePage + 1) * pageSize)
  const toggleSort = (key: string) => {
    const next = key as typeof sortKey
    if (sortKey === next) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(next); setSortDirection('ascending') }
  }
  const closeDialog = () => { setDialogOpen(false); setEditingProgramme(null) }
  const closeView = () => setViewProgrammeId(null)

  const create = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true); setError('')
    try {
      const payload = {
        code: String(form.get('code')).trim(), name: String(form.get('name')).trim(),
        departmentId: String(form.get('departmentId')), durationYears: Number(form.get('durationYears')),
        totalCredits: Number(form.get('totalCredits')),
      }
      if (editingProgramme) await admissionsApi.updateAcademicProgramme(editingProgramme.id, payload)
      else await admissionsApi.createAcademicProgramme(payload)
      formElement.reset()
      toast.success(editingProgramme ? 'Programme updated.' : 'Programme created and assigned to its department.')
      setEditingProgramme(null)
      setDialogOpen(false)
      onChanged()
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const editProgramme = (programme: ApiAcademicProgramme) => {
    setEditingProgramme(programme)
    setError('')
    setDialogOpen(true)
  }
  const changeProgrammeStatus = async (programme: ApiAcademicProgramme) => {
    try {
      await admissionsApi.changeAcademicProgrammeStatus(programme.id, !programme.active)
      toast.success(`${programme.code} ${programme.active ? 'deactivated' : 'activated'}.`)
      onChanged()
    } catch (reason) { toast.error(messageOf(reason)) }
  }
  const importProgrammes = (records: readonly unknown[], onProgress?: (progress: ImportProgress) => void) => importAcademicRecords(records, 'programmes', (record) => {
    const faculty = optionalText(record, 'faculty')
    return {
      code: requiredText(record, 'code', 'Programme code'),
      name: requiredText(record, 'name', 'Programme name'),
      departmentId: requiredText(record, 'departmentId', 'Department ID'),
      durationYears: requiredNumber(record, 'durationYears', 'Duration', 1),
      totalCredits: requiredNumber(record, 'totalCredits', 'Total credits', 1),
      ...(faculty ? { faculty } : {}),
    }
  }, (payload) => admissionsApi.createAcademicProgramme(payload), onProgress, (payload) => payload.code)
  return <>
    <AcademicListToolbar
      label="Programmes"
      filename="academic-programmes"
      records={filteredProgrammes}
      columns={[
        { header: 'Code', value: (programme) => programme.code },
        { header: 'Name', value: (programme) => programme.name },
        { header: 'Faculty', value: (programme) => programme.faculty },
        { header: 'Duration (years)', value: (programme) => programme.durationYears },
        { header: 'Credits', value: (programme) => programme.totalCredits },
        { header: 'Status', value: (programme) => programme.active ? 'Active' : 'Inactive' },
      ]}
      filters={<>
        <ToolbarSearch value={query} onChange={(value) => { setQuery(value); setPage(0) }} placeholder="Code, name, or faculty" ariaLabel="Search programmes" />
        <label className="live-field"><span>Status</span><select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value as typeof statusFilter); setPage(0) }} aria-label="Filter programmes by status"><option value="ALL">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label>
        {(statusFilter !== 'ALL' || query) && <Button type="button" variant="ghost" size="sm" onClick={() => { setStatusFilter('ALL'); setQuery(''); setPage(0) }}><X size={13} />Clear filters</Button>}
      </>}
      createAction={<Button type="button" size="sm" onClick={() => { setEditingProgramme(null); setError(''); setDialogOpen(true) }}><Plus size={14} />Add programme</Button>}
      onImport={importProgrammes}
      onImported={onChanged}
    />
    {dialogOpen && <ModalShell title={editingProgramme ? 'Edit programme' : 'Add programme'} description="Maintain the programme details and its active department." icon={<GraduationCap size={20} />} onClose={closeDialog} footer={<><Button type="button" variant="ghost" onClick={closeDialog}>Cancel</Button><Button type="submit" form="create-academic-programme" loading={busy} disabled={departments.length === 0}>{editingProgramme ? 'Save changes' : 'Create programme'}</Button></>}>
      <form id="create-academic-programme" onSubmit={create}>
      <div className="live-form-grid">
        <label className="live-field"><span>Programme code</span><input name="code" required maxLength={20} defaultValue={editingProgramme?.code ?? ''} readOnly={Boolean(editingProgramme)} /></label>
        <label className="live-field"><span>Programme name</span><input name="name" required maxLength={150} defaultValue={editingProgramme?.name ?? ''} /></label>
        <label className="live-field"><span>Department</span><select name="departmentId" required defaultValue={editingProgramme?.departmentId ?? ''}><option value="" disabled>Select a department</option>{departments.map((unit) => <option value={unit.id} key={unit.id}>{unit.name}{unit.parentName ? ` · ${unit.parentName}` : ''}</option>)}</select></label>
        <label className="live-field"><span>Duration (years)</span><input name="durationYears" type="number" min="1" required defaultValue={editingProgramme?.durationYears ?? ''} /></label>
        <label className="live-field"><span>Total credits</span><input name="totalCredits" type="number" min="1" required defaultValue={editingProgramme?.totalCredits ?? ''} /></label>
      </div>
      {departments.length === 0 && <p className="live-form-hint">Create an active department before adding a programme.</p>}
      {error && <p className="live-form-error" role="alert">{error}</p>}
    </form></ModalShell>}
    {viewProgrammeId && <AcademicRecordViewModal recordType="programme" record={programmes.find((p) => p.id === viewProgrammeId)!} units={units} onClose={closeView} />}
    {error && !dialogOpen && !viewProgrammeId && <p className="live-form-error" role="alert">{error}</p>}
    {loading ? <TableSkeleton rows={5} columns={8} label="Loading programmes" /> :
      <Card className="live-table-card">
        <div className="table-card-head">
          <div><h4>Programmes</h4><p>{visibleProgrammes.length} matching · {programmes.length} total</p></div>
        </div>
        <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr><th scope="col" className="bulk-select-cell"><input type="checkbox" checked={false} onChange={() => {}} aria-label="Select all" /></th><th>Code</th><SortableTableHeader label="Programme" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Faculty" sortKey="faculty" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><th>Department</th><SortableTableHeader label="Duration" sortKey="durationYears" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Credits" sortKey="totalCredits" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><th>Status</th><th>Action</th></tr></thead>
        <tbody>{programmes.length === 0 ? <TableEmptyRow colSpan={9} message="No academic programmes have been created." /> :
          visibleProgrammes.length === 0 ? <TableEmptyRow colSpan={9} message="No programmes match these filters." actionLabel="Clear filters" onAction={() => { setQuery(''); setStatusFilter('ALL'); setPage(0) }} /> :
          visibleProgrammes.map((programme) => <ProgrammeRow key={programme.id} programme={programme} departments={departments} onChanged={onChanged} onEdit={editProgramme} onStatus={changeProgrammeStatus} onView={() => setViewProgrammeId(programme.id)} />)}</tbody>
      </table></div>
      <TablePagination page={activePage} pageSize={pageSize} total={sortedProgrammes.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPage} onPageSizeChange={(value) => { setPageSize(value); setPage(0) }} label="Programmes pages" />
      </Card>}
  </>}

function ProgrammeRow({ programme, departments, onChanged, onEdit, onStatus, onView }: {
  programme: ApiAcademicProgramme
  departments: ApiAcademicUnit[]
  onChanged: () => void
  onEdit: (programme: ApiAcademicProgramme) => void
  onStatus: (programme: ApiAcademicProgramme) => void
  onView: () => void
}) {
  const [departmentId, setDepartmentId] = useState(programme.departmentId ?? '')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const assign = async () => {
    if (!departmentId) return
    setBusy(true); setError('')
    try {
      await admissionsApi.updateAcademicProgramme(programme.id, {
        code: programme.code, name: programme.name, faculty: programme.faculty, departmentId,
        durationYears: programme.durationYears, totalCredits: programme.totalCredits,
      })
      toast.success(`${programme.code} assigned to a department.`)
      onChanged()
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  return <tr>
    <td className="bulk-select-cell"><input type="checkbox" aria-label={`Select ${programme.name}`} /></td>
    <td><span className="copyable-id"><span>{programme.code}</span><button type="button" className="copyable-id-btn" title={`Copy ${programme.code}`} aria-label={`Copy ${programme.code}`} onClick={() => void copyToClipboard(programme.code, programme.code)}><Copy size={12} /></button></span></td>
    <td>{programme.name}</td>
    <td>{programme.faculty}</td>
    <td><div className="academic-assignment-control"><select aria-label={`Department for ${programme.code}`} value={departmentId} onChange={(event) => setDepartmentId(event.target.value)}><option value="">Select department</option>{departments.map((unit) => <option value={unit.id} key={unit.id}>{unit.name}</option>)}</select>{departmentId !== programme.departmentId && <Button size="sm" variant="outline" loading={busy} onClick={() => void assign()}>Save</Button>}</div>{error && <small className="live-form-error">{error}</small>}</td>
    <td>{programme.durationYears} years</td><td>{programme.totalCredits}</td><td><Badge tone={programme.active ? 'success' : 'neutral'}>{programme.active ? 'Active' : 'Inactive'}</Badge></td>
    <td><TableRowActions actions={[{ label: 'View', icon: Eye, onClick: onView }, { label: 'Edit programme', icon: Pencil, tone: 'info', onClick: () => onEdit(programme) }, { label: programme.active ? 'Deactivate' : 'Activate', icon: Power, tone: programme.active ? 'warning' : 'success', confirmMessage: `Are you sure you want to ${programme.active ? 'deactivate' : 'activate'} ${programme.name}?`, onClick: () => onStatus(programme) }]} /></td>
  </tr>
}

function CoursePage({ units, programmes, courses, loading, onChanged }: {
  units: ApiAcademicUnit[]
  programmes: ApiAcademicProgramme[]
  courses: ApiAcademicCourse[]
  loading: boolean
  onChanged: () => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [dialogOpen, setDialogOpen] = useState(false)
  const [editingCourse, setEditingCourse] = useState<ApiAcademicCourse | null>(null)
  const [viewCourseId, setViewCourseId] = useState<string | null>(null)
  const [query, setQuery] = useState('')
  const [programmeFilter, setProgrammeFilter] = useState('')
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL')
  const [sortKey, setSortKey] = useState<'title' | 'creditUnits'>('title')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const activeProgrammes = programmes.filter((programme) => programme.active)
  const create = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true); setError('')
    try {
      const payload = {
        code: String(form.get('code')).trim(), title: String(form.get('title')).trim(),
        creditUnits: Number(form.get('creditUnits')), programmeId: String(form.get('programmeId')),
      }
      if (editingCourse) await admissionsApi.updateAcademicCourse(editingCourse.id, payload)
      else await admissionsApi.createAcademicCourse(payload)
      formElement.reset()
      toast.success(editingCourse ? 'Course unit updated.' : 'Course unit created.')
      setEditingCourse(null)
      setDialogOpen(false)
      onChanged()
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const editCourse = (course: ApiAcademicCourse) => {
    setEditingCourse(course)
    setError('')
    setDialogOpen(true)
  }
  const changeCourseStatus = async (course: ApiAcademicCourse) => {
    try {
      await admissionsApi.changeAcademicCourseStatus(course.id, !course.active)
      toast.success(`${course.code} ${course.active ? 'deactivated' : 'activated'}.`)
      onChanged()
    } catch (reason) { toast.error(messageOf(reason)) }
  }
  const programmeForCourse = (id: string) => programmes.find((programme) => programme.id === id)
  const departmentName = (id: string | null | undefined) => units.find((unit) => unit.id === id)?.name ?? 'Not assigned'
  const filteredCourses = courses.filter((course) =>
    (!query.trim() || `${course.code} ${course.title} ${programmeForCourse(course.programmeId)?.code ?? ''} ${programmeForCourse(course.programmeId)?.name ?? ''} ${programmeForCourse(course.programmeId)?.faculty ?? ''} ${departmentName(programmeForCourse(course.programmeId)?.departmentId)}`.toLowerCase().includes(query.trim().toLowerCase())) &&
    (!programmeFilter || course.programmeId === programmeFilter) &&
    (statusFilter === 'ALL' || (statusFilter === 'ACTIVE' ? course.active : !course.active)))
  const sortedCourses = sortTableRows(filteredCourses, (course) => course[sortKey], sortDirection)
  const activePage = Math.min(page, Math.max(0, Math.ceil(sortedCourses.length / pageSize) - 1))
  const visibleCourses = sortedCourses.slice(activePage * pageSize, (activePage + 1) * pageSize)
  const toggleSort = (key: string) => {
    const next = key as typeof sortKey
    if (sortKey === next) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(next); setSortDirection('ascending') }
  }
  const closeDialog = () => { setDialogOpen(false); setEditingCourse(null) }
  const closeView = () => setViewCourseId(null)

  const importCourses = (records: readonly unknown[], onProgress?: (progress: ImportProgress) => void) => importAcademicRecords(records, 'course units', (record) => ({
    code: requiredText(record, 'code', 'Course code'),
    title: requiredText(record, 'title', 'Course title'),
    creditUnits: requiredNumber(record, 'creditUnits', 'Credit units', 1),
    programmeId: requiredText(record, 'programmeId', 'Programme ID'),
  }), (payload) => admissionsApi.createAcademicCourse(payload), onProgress, (payload) => payload.code)
  return <>
    <AcademicListToolbar
      label="Course units"
      filename="academic-course-units"
      records={filteredCourses}
      columns={[
        { header: 'Code', value: (course) => course.code },
        { header: 'Title', value: (course) => course.title },
        { header: 'Programme', value: (course) => {
          const programme = programmeForCourse(course.programmeId)
          return programme ? `${programme.code} · ${programme.name}` : ''
        } },
        { header: 'Faculty', value: (course) => programmeForCourse(course.programmeId)?.faculty ?? '' },
        { header: 'Credits', value: (course) => course.creditUnits },
        { header: 'Status', value: (course) => course.active ? 'Active' : 'Inactive' },
      ]}
      filters={<>
        <ToolbarSearch value={query} onChange={(value) => { setQuery(value); setPage(0) }} placeholder="Code, title, or programme" ariaLabel="Search courses" />
        <label className="live-field"><span>Programme</span><select value={programmeFilter} onChange={(event) => { setProgrammeFilter(event.target.value); setPage(0) }} aria-label="Filter courses by programme"><option value="">All programmes</option>{programmes.map((programme) => <option value={programme.id} key={programme.id}>{programme.code} · {programme.name}</option>)}</select></label>
        <label className="live-field"><span>Status</span><select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value as typeof statusFilter); setPage(0) }} aria-label="Filter courses by status"><option value="ALL">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label>
        {(statusFilter !== 'ALL' || query || programmeFilter) && <Button type="button" variant="ghost" size="sm" onClick={() => { setStatusFilter('ALL'); setQuery(''); setProgrammeFilter(''); setPage(0) }}><X size={13} />Clear filters</Button>}
      </>}
      createAction={<Button type="button" size="sm" onClick={() => { setEditingCourse(null); setError(''); setDialogOpen(true) }}><Plus size={14} />Add course unit</Button>}
      onImport={importCourses}
      onImported={onChanged}
    />
    {dialogOpen && <ModalShell title={editingCourse ? 'Edit course unit' : 'Add course unit'} description="Maintain the course unit details and programme." icon={<BookOpenText size={20} />} onClose={closeDialog} footer={<><Button type="button" variant="ghost" onClick={closeDialog}>Cancel</Button><Button type="submit" form="create-academic-course" loading={busy} disabled={activeProgrammes.length === 0}>{editingCourse ? 'Save changes' : 'Create course unit'}</Button></>}>
      <form id="create-academic-course" onSubmit={create}>
      <div className="live-form-grid">
        <label className="live-field"><span>Course code</span><input name="code" required maxLength={20} defaultValue={editingCourse?.code ?? ''} readOnly={Boolean(editingCourse)} /></label>
        <label className="live-field"><span>Course title</span><input name="title" required maxLength={150} defaultValue={editingCourse?.title ?? ''} /></label>
        <label className="live-field"><span>Credit units</span><input name="creditUnits" type="number" min="1" required defaultValue={editingCourse?.creditUnits ?? ''} /></label>
        <label className="live-field"><span>Programme</span><select name="programmeId" required defaultValue={editingCourse?.programmeId ?? ''}><option value="" disabled>Select a programme</option>{activeProgrammes.map((programme) => <option value={programme.id} key={programme.id}>{programme.code} · {programme.name}</option>)}</select></label>
      </div>
      {activeProgrammes.length === 0 && <p className="live-form-hint">Create or activate a programme before adding course units.</p>}
      {error && <p className="live-form-error" role="alert">{error}</p>}
    </form></ModalShell>}
    {viewCourseId && <AcademicRecordViewModal recordType="course" record={courses.find((c) => c.id === viewCourseId)!} programmes={programmes} units={units} courses={courses} onClose={closeView} />}
    {error && !dialogOpen && !viewCourseId && <p className="live-form-error" role="alert">{error}</p>}
    {loading ? <TableSkeleton rows={5} columns={9} label="Loading course units" /> :
      <Card className="live-table-card">
        <div className="table-card-head">
          <div><h4>Course units</h4><p>{visibleCourses.length} matching · {courses.length} total</p></div>
        </div>
        <div className="table-responsive"><table className="data-table live-data-table course-unit-table">
        <thead><tr><th scope="col" className="bulk-select-cell"><input type="checkbox" checked={false} onChange={() => {}} aria-label="Select all" /></th><th>Code</th><SortableTableHeader label="Course unit" sortKey="title" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><th>Programme code</th><th>Programme</th><th>Faculty</th><th>Department</th><SortableTableHeader label="Credits" sortKey="creditUnits" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><th>Status</th><th>Action</th></tr></thead>
        <tbody>{courses.length === 0 ? <TableEmptyRow colSpan={10} message="No course units have been created." /> :
          visibleCourses.length === 0 ? <TableEmptyRow colSpan={10} message="No course units match these filters." actionLabel="Clear filters" onAction={() => { setQuery(''); setProgrammeFilter(''); setStatusFilter('ALL'); setPage(0) }} /> :
          visibleCourses.map((course) => {
            const programme = programmeForCourse(course.programmeId)
            return <tr key={course.id}><td className="bulk-select-cell"><input type="checkbox" aria-label={`Select ${course.title}`} /></td><td><span className="copyable-id"><span>{course.code}</span><button type="button" className="copyable-id-btn" title={`Copy ${course.code}`} aria-label={`Copy ${course.code}`} onClick={() => void copyToClipboard(course.code, course.code)}><Copy size={12} /></button></span></td><td>{course.title}</td><td>{programme?.code ?? '—'}</td><td>{programme?.name ?? 'Unknown programme'}</td><td>{programme?.faculty || 'Not assigned'}</td><td>{departmentName(programme?.departmentId)}</td><td>{course.creditUnits}</td><td><Badge tone={course.active ? 'success' : 'neutral'}>{course.active ? 'Active' : 'Inactive'}</Badge></td><td><TableRowActions actions={[{ label: 'View', icon: Eye, onClick: () => { setViewCourseId(course.id) } }, { label: 'Edit course unit', icon: Pencil, tone: 'info', onClick: () => editCourse(course) }, { label: course.active ? 'Deactivate' : 'Activate', icon: Power, tone: course.active ? 'warning' : 'success', confirmMessage: `Are you sure you want to ${course.active ? 'deactivate' : 'activate'} ${course.title}?`, onClick: () => void changeCourseStatus(course) }]} /></td></tr>
          })}</tbody>
      </table></div>
      <TablePagination page={activePage} pageSize={pageSize} total={sortedCourses.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPage} onPageSizeChange={(value) => { setPageSize(value); setPage(0) }} label="Course units pages" />
      </Card>}
  </>
}

function PeriodPage({ periods, loading, onChanged }: { periods: ApiAcademicPeriod[]; loading: boolean; onChanged: () => void }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [dialogOpen, setDialogOpen] = useState(false)
  const [viewPeriodId, setViewPeriodId] = useState<string | null>(null)
  const [query, setQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL')
  const [sortKey, setSortKey] = useState<'academicYear' | 'semester' | 'startsOn' | 'endsOn'>('academicYear')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)

  const filteredPeriods = periods.filter((period) =>
    (!query.trim() || `${period.academicYear} ${period.semester}`.toLowerCase().includes(query.trim().toLowerCase())) &&
    (statusFilter === 'ALL' || (statusFilter === 'ACTIVE' ? period.active : !period.active)))
  const sortedPeriods = sortTableRows(filteredPeriods, (period) => period[sortKey], sortDirection)
  const activePage = Math.min(page, Math.max(0, Math.ceil(sortedPeriods.length / pageSize) - 1))
  const visiblePeriods = sortedPeriods.slice(activePage * pageSize, (activePage + 1) * pageSize)

  const toggleSort = (key: string) => {
    const next = key as typeof sortKey
    if (sortKey === next) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(next); setSortDirection('ascending') }
    setPage(0)
  }

  const create = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setBusy(true); setError('')
    try {
      await admissionsApi.createAcademicPeriod({
        academicYear: String(form.get('academicYear')).trim(),
        semester: String(form.get('semester')) as ApiAcademicPeriod['semester'],
        startsOn: String(form.get('startsOn')), endsOn: String(form.get('endsOn')),
        active: form.get('active') === 'on',
      })
      formElement.reset()
      toast.success('Academic period created.')
      setDialogOpen(false)
      onChanged()
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const activate = async (period: ApiAcademicPeriod) => {
    setBusy(true); setError('')
    try {
      await admissionsApi.activateAcademicPeriod(period.id)
      toast.success(`${period.academicYear} ${semesterLabel(period.semester)} is now active.`)
      onChanged()
    } catch (reason) { setError(messageOf(reason)) } finally { setBusy(false) }
  }
  const importPeriods = (records: readonly unknown[], onProgress?: (progress: ImportProgress) => void) => importAcademicRecords(records, 'academic periods', (record) => {
    const semester = record.semester
    if (semester !== 'SEMESTER_ONE' && semester !== 'SEMESTER_TWO' && semester !== 'SUMMER') {
      throw new Error('Semester must be SEMESTER_ONE, SEMESTER_TWO, or SUMMER.')
    }
    const validSemester: ApiAcademicPeriod['semester'] = semester
    const registrationOpensOn = optionalText(record, 'registrationOpensOn')
    const registrationClosesOn = optionalText(record, 'registrationClosesOn')
    return {
      academicYear: requiredText(record, 'academicYear', 'Academic year'),
      semester: validSemester,
      startsOn: requiredText(record, 'startsOn', 'Start date'),
      endsOn: requiredText(record, 'endsOn', 'End date'),
      active: optionalActive(record),
      ...(registrationOpensOn ? { registrationOpensOn } : {}),
      ...(registrationClosesOn ? { registrationClosesOn } : {}),
    }
  }, (payload) => admissionsApi.createAcademicPeriod(payload), onProgress,
  (payload) => `${payload.academicYear}:${payload.semester}`)
  return <>
    <AcademicListToolbar
      label="Academic periods"
      filename="academic-periods"
      records={filteredPeriods}
      columns={[
        { header: 'Academic year', value: (period) => period.academicYear },
        { header: 'Semester', value: (period) => semesterLabel(period.semester) },
        { header: 'Starts on', value: (period) => period.startsOn },
        { header: 'Ends on', value: (period) => period.endsOn },
        { header: 'Registration opens', value: (period) => period.registrationOpensOn },
        { header: 'Registration closes', value: (period) => period.registrationClosesOn },
        { header: 'Status', value: (period) => period.active ? 'Active' : 'Inactive' },
      ]}
      filters={<>
        <ToolbarSearch value={query} onChange={(value) => { setQuery(value); setPage(0) }} placeholder="Search academic year or semester" ariaLabel="Search periods" />
        <label className="live-field"><span>Status</span><select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value as typeof statusFilter); setPage(0) }} aria-label="Filter periods by status"><option value="ALL">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label>
        {(statusFilter !== 'ALL' || query) && <Button type="button" variant="ghost" size="sm" onClick={() => { setStatusFilter('ALL'); setQuery(''); setPage(0) }}><X size={13} />Clear filters</Button>}
      </>}
      createAction={<Button type="button" size="sm" onClick={() => { setError(''); setDialogOpen(true) }}><Plus size={14} />Add academic period</Button>}
      onImport={importPeriods}
      onImported={onChanged}
    />
    {dialogOpen && <ModalShell title="Add academic period" description="Set the dates and semester for a new academic period. You can optionally activate it when created." icon={<CalendarDays size={20} />} onClose={() => setDialogOpen(false)} footer={<><Button type="button" variant="ghost" onClick={() => setDialogOpen(false)}>Cancel</Button><Button type="submit" form="create-academic-period" loading={busy}>Create period</Button></>}>
      <form id="create-academic-period" onSubmit={create}>
      <div className="live-form-grid">
        <label className="live-field"><span>Academic year</span><input name="academicYear" required minLength={4} maxLength={9} placeholder="2025/2026" /></label>
        <label className="live-field"><span>Semester</span><select name="semester" defaultValue="SEMESTER_ONE"><option value="SEMESTER_ONE">Semester one</option><option value="SEMESTER_TWO">Semester two</option><option value="SUMMER">Summer</option></select></label>
        <label className="live-field"><span>Starts on</span><input name="startsOn" type="date" required /></label>
        <label className="live-field"><span>Ends on</span><input name="endsOn" type="date" required /></label>
      </div>
      <label className="live-checkbox"><input type="checkbox" name="active" defaultChecked /> Set this as the active academic period</label>
      {error && <p className="live-form-error" role="alert">{error}</p>}
    </form></ModalShell>}
    {viewPeriodId && <AcademicRecordViewModal recordType="period" record={periods.find((p) => p.id === viewPeriodId)!} onClose={() => setViewPeriodId(null)} />}
    {error && !dialogOpen && <p className="live-form-error" role="alert">{error}</p>}
    {loading ? <TableSkeleton rows={5} columns={8} label="Loading academic periods" /> :
      <Card className="live-table-card">
        <div className="table-card-head">
          <div><h4>Academic years &amp; periods</h4><p>{filteredPeriods.length} matching · {periods.length} total</p></div>
        </div>
        <div className="table-responsive" role="region" aria-label="Academic calendar directory" tabIndex={0}><table className="data-table live-data-table">
        <thead><tr><th scope="col" className="bulk-select-cell"><input type="checkbox" checked={false} onChange={() => {}} aria-label="Select all" /></th><SortableTableHeader label="Academic year" sortKey="academicYear" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Semester" sortKey="semester" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Starts on" sortKey="startsOn" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><SortableTableHeader label="Ends on" sortKey="endsOn" activeSortKey={sortKey} direction={sortDirection} onSort={toggleSort} /><th>Registration window</th><th>Status</th><th>Action</th></tr></thead>
        <tbody>{periods.length === 0 ? <TableEmptyRow colSpan={8} message="No academic periods have been configured." /> :
          visiblePeriods.length === 0 ? <TableEmptyRow colSpan={8} message="No academic periods match these filters." actionLabel="Clear filters" onAction={() => { setQuery(''); setStatusFilter('ALL'); setSortKey('academicYear'); setSortDirection('ascending'); setPage(0) }} /> :
          visiblePeriods.map((period) => <tr key={period.id}><td className="bulk-select-cell"><input type="checkbox" aria-label={`Select ${period.academicYear}`} /></td><td><strong>{period.academicYear}</strong></td><td>{semesterLabel(period.semester)}</td><td>{period.startsOn}</td><td>{period.endsOn}</td><td>{period.registrationOpensOn && period.registrationClosesOn ? `${period.registrationOpensOn} → ${period.registrationClosesOn}` : 'Uses period dates'}</td><td><Badge tone={period.active ? 'success' : 'neutral'}>{period.active ? 'Active' : 'Inactive'}</Badge></td><td><TableRowActions actions={[{ label: 'View period', icon: Eye, onClick: () => setViewPeriodId(period.id) }, ...(!period.active ? [{ label: 'Make active', icon: Power, tone: 'success' as const, disabled: busy, confirmMessage: `Activate ${period.academicYear} ${semesterLabel(period.semester)}?`, onClick: () => void activate(period) }] : [])]} /></td></tr>)}</tbody>
      </table></div>
      <TablePagination page={activePage} pageSize={pageSize} total={sortedPeriods.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPage} onPageSizeChange={(value) => { setPageSize(value); setPage(0) }} label="Academic periods pages" />
      </Card>}
  </>
}

function semesterLabel(semester: ApiAcademicPeriod['semester']) {
  return semester === 'SUMMER' ? 'Summer' : semester === 'SEMESTER_ONE' ? 'Semester one' : 'Semester two'
}

function messageOf(reason: unknown) {
  return reason instanceof Error ? reason.message : 'The academic workflow could not be completed.'
}

type AcademicRecordViewModalProps = {
  recordType: 'unit' | 'department' | 'programme' | 'course' | 'campus' | 'institution' | 'period' | 'curriculum' | 'scale'
  record: any
  campuses?: Array<{ id: string; code: string; name: string; location?: string | null; active?: boolean }>
  units?: ApiAcademicUnit[]
  programmes?: ApiAcademicProgramme[]
  courses?: ApiAcademicCourse[]
  onClose: () => void
}

function CoursePrerequisiteDetails({ courseId, courses }: { courseId: string; courses: ApiAcademicCourse[] }) {
  const [prerequisiteIds, setPrerequisiteIds] = useState<string[] | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.coursePrerequisites(courseId)
      .then((result) => {
        if (active) setPrerequisiteIds(result.prerequisiteCourseIds)
      })
      .catch((reason: unknown) => {
        if (active) setError(messageOf(reason))
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [courseId])

  return <section className="application-details-section">
    <div className="student-section-heading"><BookOpenText size={15} /><h3>Prerequisites</h3></div>
    {loading ? <p className="settings-muted-copy">Loading prerequisite records…</p> :
      error ? <ErrorState title="Prerequisites unavailable" description={error} /> :
        prerequisiteIds?.length ? <ul className="admissions-history">
          {prerequisiteIds.map((id) => {
            const prerequisite = courses.find((course) => course.id === id)
            return <li key={id}>
              <strong>{prerequisite ? `${prerequisite.code} · ${prerequisite.title}` : 'Course record unavailable'}</strong>
              {prerequisite
                ? <small> · {prerequisite.creditUnits} credit units · {prerequisite.active ? 'Active' : 'Inactive'}</small>
                : <small> · Course ID {maskDatabaseId(id)}</small>}
            </li>
          })}
        </ul> : <p className="settings-muted-copy">No prerequisites are recorded for this course unit.</p>}
  </section>
}

export function AcademicRecordViewModal({ recordType, record, campuses, units, programmes, courses, onClose }: AcademicRecordViewModalProps) {
  const studentCountType = recordType === 'campus' ? 'CAMPUS'
    : recordType === 'unit' ? 'UNIT'
      : recordType === 'department' ? 'DEPARTMENT'
        : recordType === 'programme' ? 'PROGRAMME' : null
  const recordId = record?.id ?? ''
  const [studentCount, setStudentCount] = useState<ApiAcademicRecordStudentCount | null>(null)
  const [studentCountLoading, setStudentCountLoading] = useState(false)
  const [studentCountError, setStudentCountError] = useState('')
  const [programmeCourses, setProgrammeCourses] = useState<ApiAcademicCourse[]>([])
  const [programmeCoursesLoading, setProgrammeCoursesLoading] = useState(false)
  const [programmeCoursesError, setProgrammeCoursesError] = useState('')

  useEffect(() => {
    if (!studentCountType || !recordId) {
      setStudentCount(null)
      setStudentCountError('')
      setStudentCountLoading(false)
      return
    }
    let active = true
    setStudentCount(null)
    setStudentCountError('')
    setStudentCountLoading(true)
    void admissionsApi.academicRecordStudentCount(studentCountType, recordId).then((result) => {
      if (active) setStudentCount(result)
    }).catch((reason) => {
      if (active) setStudentCountError(messageOf(reason))
    }).finally(() => {
      if (active) setStudentCountLoading(false)
    })
    return () => { active = false }
  }, [recordId, studentCountType])

  useEffect(() => {
    if (recordType !== 'programme' || !recordId) {
      setProgrammeCourses([])
      setProgrammeCoursesError('')
      setProgrammeCoursesLoading(false)
      return
    }
    let active = true
    setProgrammeCourses([])
    setProgrammeCoursesError('')
    setProgrammeCoursesLoading(true)
    void admissionsApi.academicCourses(recordId).then((result) => {
      if (active) setProgrammeCourses(result)
    }).catch((reason) => {
      if (active) setProgrammeCoursesError(messageOf(reason))
    }).finally(() => {
      if (active) setProgrammeCoursesLoading(false)
    })
    return () => { active = false }
  }, [recordId, recordType])

  if (!record) return null
  const closeModal = () => onClose()
  let details: Array<{ label: string; value: string }> = []
  let title = ''
  let subtitle = ''
  let badgeText = record.active === false ? 'Inactive' : record.active === true ? 'Active' : 'Overview'
  let badgeTone: 'success' | 'neutral' | 'info' | 'warning' = record.active === false ? 'neutral' : record.active === true ? 'success' : 'info'
  let icon: React.ReactNode = <Building2 size={20} />
  const childUnits = units?.filter((unit) => unit.parentUnitId === record.id) ?? []
  const childUnitIds = childUnits.map((unit) => unit.id)
  const descendantUnitIds = new Set([
    record.id,
    ...childUnits.map((unit) => unit.id),
    ...(units?.filter((unit) => unit.parentUnitId && childUnitIds.includes(unit.parentUnitId)).map((unit) => unit.id) ?? []),
  ])
  const unitById = new Map((units ?? []).map((unit) => [unit.id, unit]))
  const campusUnitIds = new Set((units ?? []).filter((unit) => {
    const assignedCampusId = effectiveCampusId(unit, unitById)
    return assignedCampusId === null || assignedCampusId === record.id
  }).map((unit) => unit.id))
  const campusFacultyNames = new Set((units ?? [])
    .filter((unit) => campusUnitIds.has(unit.id) && unit.type !== 'DEPARTMENT')
    .map((unit) => unit.name.trim().toLowerCase()))
  const relatedUnits = recordType === 'campus'
    ? units?.filter((unit) => campusUnitIds.has(unit.id)) ?? []
    : recordType === 'institution'
      ? units ?? []
    : recordType === 'unit' || recordType === 'department'
      ? units?.filter((unit) => unit.id !== record.id && descendantUnitIds.has(unit.id)) ?? []
      : []
  const relatedProgrammes = recordType === 'department'
    ? programmes?.filter((programme) => programme.departmentId === record.id) ?? []
    : recordType === 'unit'
      ? programmes?.filter((programme) =>
          programme.faculty === record.name
          || (programme.departmentId !== null
            && units?.some((unit) => unit.id === programme.departmentId && descendantUnitIds.has(unit.id))) === true
        ) ?? []
      : recordType === 'campus'
        ? programmes?.filter((programme) => programme.departmentId !== null
          ? campusUnitIds.has(programme.departmentId)
          : campusFacultyNames.has(programme.faculty.trim().toLowerCase())) ?? []
        : recordType === 'institution'
          ? programmes ?? []
        : []
  const relatedCourses = recordType === 'programme'
    ? courses?.filter((course) => course.programmeId === record.id) ?? programmeCourses
    : []

  if (recordType === 'unit' || recordType === 'department') {
    title = record.name ?? (recordType === 'department' ? 'Department' : 'Academic Unit')
    subtitle = `${record.code} · ${record.type?.toLowerCase?.() ?? recordType}`
    icon = <Building2 size={20} />
    const campusId = unitById.has(record.id)
      ? effectiveCampusId(unitById.get(record.id)!, unitById)
      : record.campusId ?? null
    const campusName = campusId === null
      ? 'All campuses'
      : campuses?.find((campus) => campus.id === campusId)?.name ?? 'Campus unavailable'
    const parentName = record.parentName ?? 'None'
    const headName = recordType === 'department' ? record.hodName : record.deanName
    details = [
      { label: 'Unit code', value: record.code },
      { label: 'Unit name', value: record.name },
      { label: 'Unit type', value: record.type.toLowerCase() },
      { label: 'Parent unit', value: parentName },
      { label: 'Campus', value: campusName },
      { label: recordType === 'department' ? 'Head of Department' : 'Dean', value: headName ?? 'Unassigned' },
      { label: 'Status', value: record.active ? 'Active' : 'Inactive' },
    ]
  } else if (recordType === 'campus') {
    title = record.name ?? 'Campus'
    subtitle = `${record.code} · Institution campus`
    icon = <Building2 size={20} />
    details = [
      { label: 'Campus code', value: record.code },
      { label: 'Campus name', value: record.name },
      { label: 'Location', value: record.location || 'Not specified' },
      { label: 'Status', value: record.active ? 'Active' : 'Inactive' },
    ]
  } else if (recordType === 'institution') {
    title = record.institutionName
    subtitle = `${record.institutionCode} · Institution-wide academic overview`
    icon = <Building2 size={20} />
    details = [
      { label: 'Institution', value: record.institutionName },
      { label: 'Institution code', value: record.institutionCode },
      { label: 'Total students', value: record.students.toLocaleString() },
      { label: 'Campuses', value: record.campuses.toLocaleString() },
      { label: 'Faculties and schools', value: record.faculties.toLocaleString() },
      { label: 'Departments', value: record.departments.toLocaleString() },
      { label: 'Programmes', value: record.programmes.toLocaleString() },
      { label: 'Course units', value: record.courseUnits.toLocaleString() },
    ]
  } else if (recordType === 'programme') {
    title = record.name ?? 'Programme'
    subtitle = `${record.code} · ${record.faculty}`
    icon = <GraduationCap size={20} />
    const deptName = units?.find((u) => u.id === record.departmentId)?.name ?? 'Unassigned'
    details = [
      { label: 'Programme code', value: record.code },
      { label: 'Programme name', value: record.name },
      { label: 'Faculty / School', value: record.faculty },
      { label: 'Department', value: deptName },
      { label: 'Duration', value: `${record.durationYears} years` },
      { label: 'Total credits', value: String(record.totalCredits) },
      { label: 'Status', value: record.active ? 'Active' : 'Inactive' },
    ]
  } else if (recordType === 'course') {
    title = record.title ?? 'Course Unit'
    subtitle = `${record.code} · ${record.creditUnits} credit units`
    icon = <BookOpenText size={20} />
    const programme = programmes?.find((p) => p.id === record.programmeId)
    const deptName = units?.find((u) => u.id === programme?.departmentId)?.name ?? 'Not assigned'
    details = [
      { label: 'Course code', value: record.code },
      { label: 'Course title', value: record.title },
      { label: 'Programme', value: programme ? `${programme.code} · ${programme.name}` : 'Unknown' },
      { label: 'Faculty / School', value: programme?.faculty ?? 'Not assigned' },
      { label: 'Department', value: deptName },
      { label: 'Credit units', value: String(record.creditUnits) },
      { label: 'Status', value: record.active ? 'Active' : 'Inactive' },
    ]
  } else if (recordType === 'period') {
    title = `${record.academicYear} · ${semesterLabel(record.semester)}`
    subtitle = `${record.startsOn} to ${record.endsOn}`
    icon = <CalendarDays size={20} />
    details = [
      { label: 'Academic year', value: record.academicYear },
      { label: 'Semester', value: semesterLabel(record.semester) },
      { label: 'Starts on', value: record.startsOn },
      { label: 'Ends on', value: record.endsOn },
      { label: 'Registration opens', value: record.registrationOpensOn || 'Same as start date' },
      { label: 'Registration closes', value: record.registrationClosesOn || 'Same as end date' },
      { label: 'Status', value: record.active ? 'Active' : 'Inactive' },
    ]
  } else if (recordType === 'curriculum') {
    title = record.name ?? 'Curriculum'
    subtitle = `${record.code} · ${record.programmeCode} (${record.academicYear})`
    badgeText = record.status
    badgeTone = record.status === 'PUBLISHED' ? 'success' : 'warning'
    icon = <GraduationCap size={20} />
    details = [
      { label: 'Curriculum code', value: record.code },
      { label: 'Curriculum name', value: record.name },
      { label: 'Programme', value: `${record.programmeCode} · ${record.programmeName}` },
      { label: 'Academic year', value: record.academicYear },
      { label: 'Total credits', value: String(record.totalCredits) },
      { label: 'Course units', value: String(record.items?.length ?? 0) },
      { label: 'Status', value: record.status },
      { label: 'Locked at', value: record.lockedAt ? new Date(record.lockedAt).toLocaleString() : 'Not locked' },
    ]
  } else if (recordType === 'scale') {
    title = record.name ?? 'Grading Scale'
    subtitle = `${record.code} · ${record.awardLevel} (${record.scaleType})`
    icon = <GraduationCap size={20} />
    details = [
      { label: 'Scale code', value: record.code },
      { label: 'Scale name', value: record.name },
      { label: 'Award level', value: record.awardLevel },
      { label: 'Scale type', value: record.scaleType },
      { label: 'Score range', value: `${record.minimumScore} – ${record.maximumScore}` },
      { label: 'Pass mark', value: String(record.passMark) },
      { label: 'Effective from', value: record.effectiveFrom },
      { label: 'Effective to', value: record.effectiveTo ?? 'Open-ended' },
      { label: 'Status', value: record.active ? 'Active' : 'Inactive' },
    ]
  }

  return <ModalShell variant="drawer" className="staff-details-drawer" title={title} description={subtitle} icon={icon} onClose={closeModal} footer={<Button type="button" variant="ghost" onClick={closeModal}>Close</Button>}>
    <div className="application-details">
      <section className="application-details-hero">
        <span className="application-details-avatar" style={{ background: 'color-mix(in srgb, var(--primary) 12%, var(--surface))', color: 'var(--primary)' }}>{icon}</span>
        <div className="application-details-hero-copy">
          <h3>{title}</h3>
          <span>{subtitle}</span>
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 4 }}>
            <Badge tone={badgeTone}>{badgeText}</Badge>
            {record.code && <span className="application-details-reference">{record.code}</span>}
          </div>
        </div>
      </section>

      <section className="application-details-section">
        <div className="student-section-heading">{icon}<h3>Configuration &amp; attributes</h3></div>
        <dl className="application-details-grid">
          {details.map((item, index) => <div key={index} className="application-detail-field"><dt>{item.label}</dt><dd>{item.value}</dd></div>)}
        </dl>
      </section>

      {studentCountType && <section className="application-details-section">
        <div className="student-section-heading"><GraduationCap size={15} /><h3>Student headcount</h3></div>
        {studentCountLoading ? <p className="settings-muted-copy" role="status">Loading students in this scope…</p>
          : studentCountError ? <p className="live-form-error" role="alert">{studentCountError}</p>
            : <dl className="application-details-grid">
              <div className="application-detail-field"><dt>Total students</dt><dd>{studentCount?.studentCount.toLocaleString() ?? '—'}</dd></div>
            </dl>}
      </section>}

      {recordType === 'course' && <CoursePrerequisiteDetails courseId={record.id} courses={courses ?? []} />}

      {recordType === 'programme' && <section className="application-details-section">
        <div className="student-section-heading"><BookOpenText size={15} /><h3>Course units ({relatedCourses.length})</h3></div>
        {programmeCoursesLoading ? <p className="settings-muted-copy" role="status">Loading programme course units…</p>
          : programmeCoursesError ? <p className="live-form-error" role="alert">{programmeCoursesError}</p>
            : relatedCourses.length ? <div className="application-results-table-wrap" role="region" aria-label="Programme course units" tabIndex={0}>
          <table className="application-results-table">
            <thead><tr><th>Code</th><th>Course unit</th><th>Credits</th><th>Status</th></tr></thead>
            <tbody>{relatedCourses.map((course) => <tr key={course.id}>
              <td className="reference-code">{course.code}</td><td>{course.title}</td><td>{course.creditUnits}</td>
              <td><Badge tone={course.active ? 'success' : 'neutral'}>{course.active ? 'Active' : 'Inactive'}</Badge></td>
            </tr>)}</tbody>
          </table>
          </div> : <p className="settings-muted-copy">No course units are currently assigned to this programme.</p>}
      </section>}

      {(recordType === 'institution' || recordType === 'campus' || recordType === 'unit' || recordType === 'department') && (
        <section className="application-details-section">
          {recordType === 'institution' && <>
            <div className="student-section-heading"><Building2 size={15} /><h3>Campuses ({campuses?.length ?? 0})</h3></div>
            {campuses?.length ? <div className="application-results-table-wrap" role="region" aria-label="Institution campuses" tabIndex={0}>
              <table className="application-results-table">
                <thead><tr><th>Code</th><th>Campus</th><th>Location</th><th>Status</th></tr></thead>
                <tbody>{campuses.map((campus) => <tr key={campus.id}>
                  <td className="reference-code">{campus.code}</td><td>{campus.name}</td>
                  <td>{campus.location || '—'}</td><td>{campus.active === undefined ? '—' : campus.active ? 'Active' : 'Inactive'}</td>
                </tr>)}</tbody>
              </table>
            </div> : <p className="settings-muted-copy">No campuses are configured.</p>}
          </>}
          <div className="student-section-heading"><Building2 size={15} /><h3>{recordType === 'institution' ? 'Academic units' : recordType === 'campus' ? 'Academic units on this campus' : 'Child academic units'} ({relatedUnits.length})</h3></div>
          {relatedUnits.length > 0 ? <div className="application-results-table-wrap" role="region" aria-label="Related academic units" tabIndex={0}>
            <table className="application-results-table">
              <thead><tr><th>Code</th><th>Academic unit</th><th>Type</th><th>Parent</th><th>Campus</th><th>Status</th></tr></thead>
              <tbody>{relatedUnits.map((unit) => <tr key={unit.id}>
                <td className="reference-code">{unit.code}</td>
                <td>{unit.name}</td>
                <td>{unit.type.toLowerCase()}</td>
                <td>{unit.parentName ?? '—'}</td>
                <td>{campusLabel(unit, unitById, campuses ?? [])}</td>
                <td><Badge tone={unit.active ? 'success' : 'neutral'}>{unit.active ? 'Active' : 'Inactive'}</Badge></td>
              </tr>)}</tbody>
            </table>
          </div> : <p className="settings-muted-copy">No academic units are currently linked.</p>}
          {recordType === 'institution' || recordType === 'campus' || recordType === 'unit' || recordType === 'department' ? <>
            <div className="student-section-heading" style={{ marginTop: 16 }}><GraduationCap size={15} /><h3>Associated programmes ({relatedProgrammes.length})</h3></div>
            {relatedProgrammes.length > 0 ? <div className="application-results-table-wrap" role="region" aria-label="Associated programmes" tabIndex={0}>
              <table className="application-results-table">
                <thead><tr><th>Code</th><th>Programme</th><th>Faculty / school</th><th>Department</th><th>Duration</th><th>Status</th></tr></thead>
                <tbody>{relatedProgrammes.map((programme) => <tr key={programme.id}>
                  <td className="reference-code">{programme.code}</td>
                  <td>{programme.name}</td>
                  <td>{programme.faculty || '—'}</td>
                  <td>{programme.departmentId ? unitById.get(programme.departmentId)?.name ?? '—' : '—'}</td>
                  <td>{programme.durationYears} years</td>
                  <td><Badge tone={programme.active ? 'success' : 'neutral'}>{programme.active ? 'Active' : 'Inactive'}</Badge></td>
                </tr>)}</tbody>
              </table>
            </div> : <p className="settings-muted-copy">No programmes are currently associated.</p>}
          </> : null}
        </section>
      )}

      {recordType === 'curriculum' && Array.isArray(record.items) && record.items.length > 0 && (
        <section className="application-details-section">
          <div className="student-section-heading"><BookOpenText size={15} /><h3>Curriculum course units ({record.items.length})</h3></div>
          <div className="application-results-table-wrap" role="region" aria-label="Curriculum course units" tabIndex={0}>
            <table className="application-results-table">
              <thead><tr><th>Code</th><th>Course title</th><th>Credits</th><th>Year / Semester</th><th>Requirement</th></tr></thead>
              <tbody>{record.items.map((item: any) => <tr key={item.id ?? item.courseCode}>
                <td className="reference-code">{item.courseCode}</td>
                <td>{item.courseTitle}</td>
                <td>{item.creditUnits}</td>
                <td>Year {item.yearLevel} · {String(item.semester ?? '').replace(/_/g, ' ')}</td>
                <td><Badge tone={item.requirementType === 'REQUIRED' ? 'info' : 'neutral'}>{item.requirementType}</Badge></td>
              </tr>)}</tbody>
            </table>
          </div>
        </section>
      )}

      {recordType === 'scale' && Array.isArray(record.bands) && record.bands.length > 0 && (
        <section className="application-details-section">
          <div className="student-section-heading"><GraduationCap size={15} /><h3>Grade bands ({record.bands.length})</h3></div>
          <div className="application-results-table-wrap" role="region" aria-label="Grade bands" tabIndex={0}>
            <table className="application-results-table">
              <thead><tr><th>Grade</th><th>Score range</th><th>Grade points</th><th>Outcome</th></tr></thead>
              <tbody>{record.bands.map((band: any, idx: number) => <tr key={band.id ?? idx}>
                <td><strong>{band.grade}</strong></td>
                <td>{band.minimumScore} – {band.maximumScore}</td>
                <td>{band.gradePoints ?? '—'}</td>
                <td><Badge tone={band.passGrade ? 'success' : 'danger'}>{band.passGrade ? 'Pass' : 'Fail'}</Badge></td>
              </tr>)}</tbody>
            </table>
          </div>
        </section>
      )}
    </div>
  </ModalShell>
}
