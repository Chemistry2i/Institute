import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { Link, NavLink, useLocation } from 'react-router-dom'
import { BookOpen, Building2, CalendarDays, ChevronRight, CircleHelp, GraduationCap, Minus, Plus, X } from 'lucide-react'
import { admissionsApi, type ApiAcademicCourse, type ApiAcademicProgramme, type ApiAcademicUnit } from '../../admissions-api'
import { academicStructureItems, type NavigationItem } from '../../data'
import { useAppContext } from '../../app-context'
import { Button, Card, ErrorState, ExportMenu, KpiCard, KpiSkeleton, OverviewSkeleton, ToolbarSearch } from '../shared/ui'
import { LiveAcademicStructure } from './LiveAcademicStructure'
import { LiveAcademicPolicy } from './LiveAcademicPolicy'
import { SafeNavigate } from '../shared/SafeNavigate'

const areaGroups = [
  { title: 'Institution & organisation', hrefs: ['/academics/institutions', '/academics/faculties', '/academics/departments'] },
  { title: 'Academic offering', hrefs: ['/academics/programmes', '/academics/courses', '/academics/curricula'] },
  { title: 'Calendar & grading rules', hrefs: ['/academics/calendar', '/academics/grading'] },
]

type AcademicItem = typeof academicStructureItems[number]

export function AcademicStructureNav({ item, items, collapsed, open, onOpenChange, onNavigate }: {
  item: NavigationItem
  items: AcademicItem[]
  collapsed: boolean
  open: boolean
  onOpenChange: (open: boolean) => void
  onNavigate: () => void
}) {
  const location = useLocation()
  const Icon = item.icon
  const active = location.pathname.startsWith('/academics')
  const DisclosureIcon = open ? Minus : Plus

  if (collapsed) {
    return <NavLink to="/academics" onClick={onNavigate} title={item.label} aria-label={item.label} className={({ isActive }) => `nav-item ${isActive ? 'nav-item-active' : ''}`}>
      <Icon size={18} strokeWidth={1.8} />
    </NavLink>
  }

  return <div className={`academic-nav-group ${active ? 'academic-nav-group-active' : ''}`}>
    <button className={`nav-item academic-nav-trigger ${active ? 'academic-nav-trigger-active' : ''}`} type="button" aria-expanded={open} aria-controls="academic-structure-links" onClick={() => onOpenChange(!open)}>
      <Icon size={18} strokeWidth={1.8} />
      <span>{item.label}</span>
      <DisclosureIcon size={14} className="academic-nav-disclosure" aria-hidden="true" />
    </button>
    {open && <div className="academic-subnav" id="academic-structure-links">
      {items.map((subItem) => { const SubIcon = subItem.icon; return <NavLink key={subItem.href} to={subItem.href} onClick={onNavigate} className={({ isActive }) => `academic-subnav-item ${isActive ? 'academic-subnav-item-active' : ''}`}>
        <SubIcon size={14} strokeWidth={1.8} aria-hidden="true" />
        <span>{subItem.label}</span>
      </NavLink> })}
    </div>}
  </div>
}

export function AcademicStructureRoute() {
  const { pathname } = useLocation()
  if (pathname === '/academics') return <AcademicStructureOverview />
  if (['/academics/faculties', '/academics/departments', '/academics/programmes', '/academics/courses', '/academics/calendar'].includes(pathname)) {
    return <LiveAcademicStructure path={pathname} />
  }
  if (['/academics/institutions', '/academics/curricula', '/academics/grading'].includes(pathname)) {
    return <LiveAcademicPolicy path={pathname} />
  }
  return <SafeNavigate to="/academics" replace />
}

function AcademicStructureOverview() {
  const { can } = useAppContext()
  const [units, setUnits] = useState<ApiAcademicUnit[]>([])
  const [programmes, setProgrammes] = useState<ApiAcademicProgramme[]>([])
  const [courses, setCourses] = useState<ApiAcademicCourse[]>([])
  const [structureStatusFilter, setStructureStatusFilter] = useState<'ACTIVE' | 'INACTIVE' | 'ALL'>('ACTIVE')
  const [search, setSearch] = useState('')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(20)
  const [selectedIds, setSelectedIds] = useState<Set<string>>(new Set())
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [exporting, setExporting] = useState(false)

  useEffect(() => {
    if (!can('academics.view')) return
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.academicUnits(),
      admissionsApi.academicProgrammes(),
      admissionsApi.academicCourses(),
    ]).then(([unitRows, programmeRows, courseRows]) => {
      if (!active) return
      setUnits(unitRows)
      setProgrammes(programmeRows)
      setCourses(courseRows)
    }).catch((reason: unknown) => {
      if (active) setError(reason instanceof Error ? reason.message : 'Academic structure summary could not be loaded.')
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, reloadKey])

  if (!can('academics.view')) return <Card className="permission-empty"><div className="permission-empty-icon"><CircleHelp size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to academic structure.</p></Card>

  if (loading) return <OverviewSkeleton label="Loading academic structure overview" />
  if (error) return <ErrorState title="Academic structure unavailable" description={error}
    onRetry={() => setReloadKey((key) => key + 1)} />

  const activeUnits = units.filter((unit) => unit.active)
  const activeProgrammes = programmes.filter((programme) => programme.active)
  const activeCourses = courses.filter((course) => course.active)
  const matchesStructureStatus = (active: boolean) => structureStatusFilter === 'ALL'
    || (structureStatusFilter === 'ACTIVE' ? active : !active)
  const structureRows = [
    { label: 'Faculties and schools', count: units.filter((unit) => unit.type !== 'DEPARTMENT' && matchesStructureStatus(unit.active)).length },
    { label: 'Departments', count: units.filter((unit) => unit.type === 'DEPARTMENT' && matchesStructureStatus(unit.active)).length },
    { label: 'Programmes', count: programmes.filter((programme) => matchesStructureStatus(programme.active)).length },
    { label: 'Course units', count: courses.filter((course) => matchesStructureStatus(course.active)).length },
  ]
  const structureMaximum = Math.max(1, ...structureRows.map((row) => row.count))

  const lowerSearch = search.toLowerCase()
  const filteredUnits = units.filter((u) => u.name.toLowerCase().includes(lowerSearch) || u.code.toLowerCase().includes(lowerSearch))
  const filteredProgrammes = programmes.filter((p) => p.name.toLowerCase().includes(lowerSearch) || p.code.toLowerCase().includes(lowerSearch))
  const filteredCourses = courses.filter((c) => c.title.toLowerCase().includes(lowerSearch) || c.code.toLowerCase().includes(lowerSearch))
  const totalRecords = filteredUnits.length + filteredProgrammes.length + filteredCourses.length

  const toggleSelect = (id: string) => setSelectedIds((current) => {
    const next = new Set(current)
    if (next.has(id)) next.delete(id)
    else next.add(id)
    return next
  })
  const togglePageSelect = () => {
    const pageIds = new Set([...filteredUnits, ...filteredProgrammes, ...filteredCourses].slice(page * pageSize, (page + 1) * pageSize).map((r) => String(r.id)))
    if ([...pageIds].every((id) => selectedIds.has(id))) {
      pageIds.forEach((id) => selectedIds.delete(id))
    } else {
      pageIds.forEach((id) => selectedIds.add(id))
    }
    setSelectedIds(new Set(selectedIds))
  }
  const copyId = async (id: string) => {
    try {
      await navigator.clipboard.writeText(id)
      toast.success(`Copied ${id}`)
    } catch {
      toast.error('Could not copy ID.')
    }
  }
  const handleExport = async (format: 'csv' | 'json') => {
    setExporting(true)
    try {
      const data = [...filteredUnits, ...filteredProgrammes, ...filteredCourses].map((r) => ({ id: r.id, name: 'name' in r ? r.name : (r as { title: string }).title, code: r.code, type: 'unit' }))
      if (format === 'csv') {
        const headers = 'id,name,code,type\n'
        const rows = data.map((r) => `${r.id},${r.name},${r.code},${r.type}`).join('\n')
        const blob = new Blob([headers + rows], { type: 'text/csv' })
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        a.download = `academic-structure-${new Date().toISOString().slice(0, 10)}.csv`
        a.click()
        URL.revokeObjectURL(url)
      } else {
        const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' })
        const url = URL.createObjectURL(blob)
        const a = document.createElement('a')
        a.href = url
        a.download = `academic-structure-${new Date().toISOString().slice(0, 10)}.json`
        a.click()
        URL.revokeObjectURL(url)
      }
      toast.success(`Exported ${data.length} records as ${format.toUpperCase()}.`)
    } catch {
      toast.error('Export failed.')
    } finally {
      setExporting(false)
    }
  }

  return <div className="academic-overview">
    <div className="staff-directory-controls admissions-workflow-toolbar">
      <ToolbarSearch value={search} onChange={setSearch} placeholder="Search units, programmes, courses" ariaLabel="Search academic structure" />
      <select className="live-field" value={structureStatusFilter} onChange={(event) => setStructureStatusFilter(event.target.value as 'ACTIVE' | 'INACTIVE' | 'ALL')} aria-label="Filter academic structure by record status">
        <option value="ACTIVE">Active records</option>
        <option value="INACTIVE">Inactive records</option>
        <option value="ALL">All records</option>
      </select>
      {(structureStatusFilter !== 'ALL' || search) && <Button type="button" variant="ghost" size="sm" onClick={() => { setStructureStatusFilter('ALL'); setSearch(''); setPage(0) }}><X size={13} />Clear filters</Button>}
      <div className="staff-directory-actions">
        <ExportMenu label={`Export (${totalRecords})`} disabled={loading || totalRecords === 0} loading={exporting} onExport={handleExport} />
      </div>
    </div>
    <section className="stats-grid module-kpi-strip" aria-label="Academic structure totals">
      <KpiCard label="Academic units" value={`${activeUnits.length}`} detail={`${activeUnits.filter((unit) => unit.type !== 'DEPARTMENT').length} faculties or schools · ${activeUnits.filter((unit) => unit.type === 'DEPARTMENT').length} departments`} tone="blue" icon={Building2}
        active={structureStatusFilter === 'ACTIVE'} onClick={() => { setStructureStatusFilter('ACTIVE'); setPage(0) }} />
      <KpiCard label="Active programmes" value={`${activeProgrammes.length}`} detail={`${programmes.length} programme records`} tone="teal" icon={GraduationCap}
        active={structureStatusFilter === 'ACTIVE'} onClick={() => { setStructureStatusFilter('ACTIVE'); setPage(0) }} />
      <KpiCard label="Active course units" value={`${activeCourses.length}`} detail={`${courses.length} course records`} tone="purple" icon={BookOpen}
        active={structureStatusFilter === 'ACTIVE'} onClick={() => { setStructureStatusFilter('ACTIVE'); setPage(0) }} />
      <KpiCard label="Inactive academic records" value={`${units.length - activeUnits.length + programmes.length - activeProgrammes.length + courses.length - activeCourses.length}`} detail="Units, programmes, and courses" tone="amber" icon={CalendarDays}
        active={structureStatusFilter === 'INACTIVE'} onClick={() => { setStructureStatusFilter('INACTIVE'); setPage(0) }} />
    </section>
    <Card className="module-table-card">
      <div className="table-card-head">
        <div>
          <div className="module-title">
            <div className="module-title-icon module-icon-teal"><Building2 size={19} /></div>
            <div>
              <h4>Academic structure by type</h4>
              <p>Institutional units, programmes, and course units grouped by status · {totalRecords} total records</p>
            </div>
          </div>
        </div>
      </div>
      <div className="module-analytics-chart academic-structure-by-type-chart" role="img"
        aria-label={`Academic structure ${structureStatusFilter.toLowerCase()} record counts: ${structureRows.map((row) => `${row.label}, ${row.count}`).join('; ')}`}>
        {structureRows.map((row) => <div className="module-analytics-row" key={row.label}>
          <span>{row.label}</span>
          <span className="module-analytics-track"><span style={{ width: `${row.count / structureMaximum * 100}%` }} /></span>
          <strong>{row.count.toLocaleString()}</strong>
        </div>)}
      </div>
      <details className="dashboard-chart-data"><summary>View academic structure data table</summary>
        <div className="table-responsive"><table className="data-table">
          <caption>{structureStatusFilter === 'ALL' ? 'All' : structureStatusFilter === 'ACTIVE' ? 'Active' : 'Inactive'} academic structure records</caption>
          <thead><tr><th scope="col">Record type</th><th scope="col">Count</th></tr></thead>
          <tbody>{structureRows.map((row) => <tr key={row.label}><th scope="row">{row.label}</th><td>{row.count.toLocaleString()}</td></tr>)}</tbody>
        </table></div>
      </details>
    </Card>
    {selectedIds.size > 0 && <div className="bulk-selection-toolbar" aria-live="polite">
      <span>{selectedIds.size} selected</span>
      <ExportMenu label={`Export selected (${selectedIds.size})`} loading={exporting} onExport={handleExport} />
      <Button type="button" variant="ghost" size="sm" onClick={() => setSelectedIds(new Set())}>Clear</Button>
    </div>}
    <section className="academic-quick-actions" aria-label="Academic structure shortcuts">
      <div><strong>Build the academic structure</strong><span>Set up campuses and academic units, then connect programmes, course units, curricula, and policies.</span></div>
      <div className="academic-quick-action-links">
        <Link className="ui-button ui-button-outline ui-button-sm" to="/academics/institutions"><Plus size={14} />Manage campuses</Link>
        <Link className="ui-button ui-button-outline ui-button-sm" to="/academics/programmes"><Plus size={14} />Manage programmes</Link>
        <Link className="ui-button ui-button-outline ui-button-sm" to="/academics/courses"><Plus size={14} />Manage course units</Link>
        <Link className="ui-button ui-button-outline ui-button-sm" to="/academics/calendar"><CalendarDays size={14} />Manage calendar</Link>
      </div>
    </section>
    <section className="academic-hierarchy" aria-label="Academic structure hierarchy">
      {[
        { label: 'Institution', href: '/academics/institutions' },
        { label: 'Faculty or school', href: '/academics/faculties' },
        { label: 'Department', href: '/academics/departments' },
        { label: 'Programme', href: '/academics/programmes' },
        { label: 'Course units', href: '/academics/courses' },
      ].map((step, index, steps) => <div className="academic-hierarchy-step" key={step.href}>
        <Link to={step.href}>{step.label}</Link>
        {index < steps.length - 1 && <ChevronRight size={15} aria-hidden="true" />}
      </div>)}
    </section>
    {areaGroups.map((group) => <section className="academic-area-group" key={group.title}>
      <div className="academic-area-heading"><h2>{group.title}</h2><span>{group.hrefs.length} areas</span></div>
      <div className="academic-area-grid">
        {group.hrefs.map((href) => {
          const area = academicStructureItems.find((entry) => entry.href === href)
          if (!area) return null
          const AreaIcon = area.icon
          return <Link className="academic-area-link" to={area.href} key={area.href}>
            <span className="academic-area-icon"><AreaIcon size={17} /></span>
            <span className="academic-area-copy"><strong>{area.label}</strong><small>{area.description}</small></span>
            <ChevronRight size={16} className="academic-area-arrow" />
          </Link>
        })}
      </div>
    </section>)}
  </div>
}