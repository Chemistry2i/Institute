import { useEffect, useState, type FormEvent, type KeyboardEvent, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { Award, BriefcaseBusiness, Calculator, CalendarDays, Check, Copy, CreditCard, Download, Eye, FileText, Gavel, GraduationCap, History, ListTree, Plus, Pencil, Power, RefreshCw, Send, ShieldCheck, Upload, UserRound, UsersRound, X, type LucideIcon } from 'lucide-react'
import toast from 'react-hot-toast'
import { promptInput } from '../../lib/alerts'
import { maskDatabaseId } from '../../lib/formatters'
import {
  admissionsApi,
  type ApiAcademicCourse,
  type ApiAcademicPeriod,
  type ApiAcademicProgramme,
  type ApiAcademicUnit,
  type ApiPayrollItem,
  type ApiPayrollPeriod,
  type ApiPayrollRun,
  type ApiStaff,
  type ApiStaffAccessRole,
  type ApiStaffAppraisal,
  type ApiStaffDetail,
  type ApiStaffEmploymentStatus,
  type ApiStaffImportBatch,
  type ApiStaffImportBatchSummary,
  type ApiStaffLeadershipAppointment,
  type ApiStaffLeadershipCampus,
  type ApiStaffLeadershipPosition,
  type ApiStaffLeaveRequest,
  type ApiStaffMovementRequest,
  type ApiStaffQualification,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import defaultAvatar from '../../assets/avatar.jpeg'
import { ModalShell } from '../shared/ModuleWorkspace'
import { EntitySearchSelect } from '../shared/EntitySearchSelect'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'
import { Badge, Button, Card, EmptyState, ErrorState, KpiCard, OverviewSkeleton, Skeleton, SortableTableHeader, sortTableRows, TableEmptyRow, TablePagination, TableRowActions, TableSkeleton, ToolbarSearch, type TableSortDirection } from '../shared/ui'
import { StaffHiringWorkspace } from './StaffHiringWorkspace'
import { ImportFilePicker, type ImportProgress } from '../shared/ImportFilePicker'
import { Check5OperationsModule } from '../operations/check5/Check5OperationsModule'
import { ModuleAnalyticsPanel } from '../shared/ModuleAnalyticsPanel'
import { StaffPromotionTransfersPanel } from './StaffPromotionTransfersPanel'
import { StaffDisciplinaryPanel } from './StaffDisciplinaryPanel'

type StaffSection = 'directory' | 'contracts' | 'leave' | 'workload' | 'hiring' | 'payroll' | 'appraisals' | 'training' | 'disciplinary'
type PayrollTab = 'runs' | 'periods' | 'items'
type StaffReviewTab = 'appraisals' | 'movements'
type StaffRecordDetail = { title: string; subtitle: string; rows: Array<[string, string]> }
type StaffProfileTab = 'profile' | 'leadership' | 'contracts' | 'credentials' | 'leave' | 'workload' | 'history'
type StaffRoute = { staffId?: string; section: StaffSection; profileTab?: 'contracts' | 'workload' }
const payrollTabs: PayrollTab[] = ['runs', 'periods', 'items']
const staffReviewTabs: StaffReviewTab[] = ['appraisals', 'movements']

function useSortedStaffRows<T>(rows: T[], initialKey: string, valueFor: (row: T, key: string) => string | number | null | undefined, initialDirection: TableSortDirection = 'ascending') {
  const [sortKey, setSortKey] = useState(initialKey)
  const [direction, setDirection] = useState<TableSortDirection>(initialDirection)
  const sortBy = (key: string) => {
    if (key === sortKey) setDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key); setDirection('ascending') }
  }
  return { sortKey, direction, sortBy, sorted: sortTableRows(rows, (row) => valueFor(row, sortKey), direction) }
}

function handlePayrollTabKeyDown(event: KeyboardEvent<HTMLButtonElement>, active: PayrollTab, setActive: (tab: PayrollTab) => void) {
  handleStaffTabKeyDown(event, active, payrollTabs, setActive, 'staff-payroll')
}

function handleStaffTabKeyDown<T extends string>(event: KeyboardEvent<HTMLButtonElement>, active: T, tabs: readonly T[], setActive: (tab: T) => void, idPrefix: string) {
  const index = tabs.indexOf(active)
  let nextIndex = index
  if (event.key === 'ArrowRight') nextIndex = (index + 1) % tabs.length
  else if (event.key === 'ArrowLeft') nextIndex = (index - 1 + tabs.length) % tabs.length
  else if (event.key === 'Home') nextIndex = 0
  else if (event.key === 'End') nextIndex = tabs.length - 1
  else return
  event.preventDefault()
  const next = tabs[nextIndex]
  if (!next) return
  setActive(next)
  document.getElementById(`${idPrefix}-${next}-tab`)?.focus()
}

const staffNavigation: Array<{ section: StaffSection; label: string; href: string; icon: LucideIcon }> = [
  { section: 'directory', label: 'Staff directory', href: '/staff/directory', icon: UsersRound },
  { section: 'contracts', label: 'Contracts & credentials', href: '/staff/contracts', icon: FileText },
  { section: 'leave', label: 'Leave management', href: '/staff/leave', icon: CalendarDays },
  { section: 'workload', label: 'Workload planning', href: '/staff/workload', icon: ListTree },
  { section: 'hiring', label: 'Hiring', href: '/staff/hiring', icon: Award },
  { section: 'payroll', label: 'Payroll', href: '/staff/payroll', icon: CreditCard },
  { section: 'appraisals', label: 'Appraisals', href: '/staff/appraisals', icon: ShieldCheck },
  { section: 'training', label: 'Training & development', href: '/staff/training', icon: GraduationCap },
  { section: 'disciplinary', label: 'Disciplinary', href: '/staff/disciplinary', icon: Gavel },
]

function routeFromPath(path: string, search: string): StaffRoute {
  const detail = path.match(/^\/staff\/profile\/([^/]+)\/?$/)
  if (detail) {
    const tab = new URLSearchParams(search).get('tab')
    return {
      staffId: decodeURIComponent(detail[1]),
      section: 'directory',
      profileTab: tab === 'contracts' || tab === 'workload' ? tab : undefined,
    }
  }
  const section = path.match(/^\/staff\/(directory|contracts|leave|workload|hiring|payroll|appraisals|training|disciplinary|hr-operations)\/?$/)?.[1]
  return {
    section: section === 'hr-operations' ? 'payroll' : (section as StaffSection | undefined) ?? 'directory',
  }
}

function StaffWorkspaceNav({ active }: { active: StaffSection }) {
  const { pathname } = useLocation()
  const { can } = useAppContext()
  const canReadStaff = can('staff.view') || can('staff.manage')
  const canApproveLeave = can('staff.manage') || can('approval.act')
  const canViewPayroll = can('staff.manage') || can('finance.view') || can('finance.manage')
  return <nav className="staff-workspace-nav staff-hr-primary-nav" aria-label="Staff HR sections">
    {canReadStaff && <Link to="/staff" className={pathname === '/staff' ? 'active' : ''}><UsersRound size={15} />Overview</Link>}
    {staffNavigation.map(({ section, label, href, icon: Icon }) =>
      (section !== 'payroll' || canViewPayroll) && (canReadStaff || (section === 'leave' && canApproveLeave) || section === 'payroll') &&
        <Link key={section} to={href} className={active === section ? 'active' : ''}><Icon size={15} />{label}</Link>)}
  </nav>
}

function statusLabel(status: ApiStaffEmploymentStatus) {
  return status.replace(/_/g, ' ').toLowerCase()
}

function leadershipPositionLabel(position: ApiStaffLeadershipPosition) {
  if (position === 'DEAN_OF_FACULTY') return 'Dean of Faculty / School'
  if (position === 'HEAD_OF_DEPARTMENT') return 'Head of Department'
  if (position === 'PROGRAMME_COORDINATOR') return 'Programme Coordinator'
  if (position === 'EXAMINATION_COORDINATOR') return 'Examination Coordinator'
  if (position === 'TIMETABLE_COORDINATOR') return 'Timetable Coordinator'
  return 'Dean of Students'
}

function formatDate(value: string | null | undefined) {
  return value ? new Date(`${value.slice(0, 10)}T00:00:00`).toLocaleDateString() : '—'
}

function StaffRecordDetailModal({ record, onClose }: { record: StaffRecordDetail; onClose: () => void }) {
  return <Modal title={record.title} description={record.subtitle} onClose={onClose}
    footer={<Button type="button" variant="outline" onClick={onClose}>Close</Button>}>
    <div className="detail-grid">
      {record.rows.map(([label, value]) => <div key={label} className="detail-item">
        <span>{label}</span><strong>{value}</strong>
      </div>)}
    </div>
  </Modal>
}

function errorMessage(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function StaffOverview() {
  const { can } = useAppContext()
  const canManage = can('staff.manage')
  const canReadStaff = can('staff.view') || canManage
  const canApproveLeave = canManage || can('approval.act')
  const canViewPayroll = canManage || can('finance.view') || can('finance.manage')
  const [total, setTotal] = useState<number | null>(null)
  const [active, setActive] = useState<number | null>(null)
  const [pendingLeave, setPendingLeave] = useState<number | null>(null)
  const [contractAlerts, setContractAlerts] = useState<number | null>(null)
  const [latestPayroll, setLatestPayroll] = useState<ApiPayrollRun | null>(null)
  const [activeWorkload, setActiveWorkload] = useState<{ assignments: number; hours: number } | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let activeRequest = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.staff('', 0, 1),
      admissionsApi.staff('', 0, 1, { employmentStatus: 'ACTIVE' }),
      canManage ? admissionsApi.pendingStaffLeaveRequests() : Promise.resolve(null),
      admissionsApi.staffContractAlerts(),
      canViewPayroll ? admissionsApi.payrollRuns() : Promise.resolve(null),
      canReadStaff
        ? admissionsApi.reportData('STAFF_WORKLOAD', {
          academicPeriodId: null, programmeId: null, currency: null, intake: null, from: null, to: null,
        })
        : Promise.resolve(null),
    ]).then(([staffPage, activePage, leaveRequests, alerts, payrollRuns, workloadReport]) => {
      if (!activeRequest) return
      setTotal(staffPage.totalElements)
      setActive(activePage.totalElements)
      setPendingLeave(leaveRequests?.length ?? null)
      setContractAlerts(alerts.length)
      setLatestPayroll(payrollRuns?.slice().sort((left, right) => right.createdAt.localeCompare(left.createdAt))[0] ?? null)
      const activeAssignments = workloadReport?.rows.find((row) => row.label === 'ACTIVE_ASSIGNMENT')
      setActiveWorkload(workloadReport
        ? { assignments: activeAssignments?.count ?? 0, hours: activeAssignments?.amount ?? 0 }
        : null)
    }).catch((reason: unknown) => {
      if (activeRequest) setError(errorMessage(reason, 'Staff overview could not be loaded.'))
    }).finally(() => { if (activeRequest) setLoading(false) })
    return () => { activeRequest = false }
  }, [canReadStaff, canManage, canViewPayroll, reloadKey])

  return <section className="module-workspace">
    <div className="admissions-page-actions-only">
      <Button type="button" variant="outline" disabled={loading} onClick={() => setReloadKey((key) => key + 1)}>Refresh</Button>
    </div>
    {loading ? <OverviewSkeleton label="Loading staff overview" />
      : error ? <ErrorState title="Staff overview unavailable" description={error} onRetry={() => setReloadKey((key) => key + 1)} />
        : <div className="stats-grid module-kpi-strip">
          <KpiCard label="Staff records" value={`${total ?? 0}`} detail="Institution staff directory" tone="blue" icon={UsersRound} />
          <KpiCard label="Active staff" value={`${active ?? 0}`} detail="Currently active employment records" tone="teal" icon={BriefcaseBusiness} />
          {pendingLeave !== null && <KpiCard label="Leave requests pending" value={`${pendingLeave}`} detail="Awaiting HR review" tone="amber" icon={CalendarDays} />}
          <KpiCard label="Contract reminders issued" value={`${contractAlerts ?? 0}`} detail="Expiry or probation alerts logged" tone={contractAlerts ? 'amber' : 'teal'} icon={CalendarDays} />
          {activeWorkload && <KpiCard label="Active workload assignments" value={`${activeWorkload.assignments}`}
            detail={`${activeWorkload.hours.toLocaleString()} planned hours · all periods`} tone="purple" icon={ListTree} />}
          {latestPayroll && <KpiCard label="Latest payroll run" value={latestPayroll.periodLabel}
            detail={`${latestPayroll.status} · ${latestPayroll.totalNet.toLocaleString()} ${latestPayroll.currency} net`} tone="purple" icon={CreditCard} />}
        </div>}
    <ModuleAnalyticsPanel reportType="STAFF_WORKLOAD" requiredPermission="staff.view" />
    <div className="academic-area-group">
      <div className="academic-area-heading"><h2>HR work areas</h2><span>{staffNavigation.length} areas</span></div>
      <div className="academic-area-grid">{staffNavigation.map(({ label, href, icon: Icon }) =>
        <Link className="academic-area-link" to={href} key={href}>
          <span className="academic-area-icon"><Icon size={17} /></span>
          <span className="academic-area-copy"><strong>{label}</strong><small>Open staff workflow</small></span>
        </Link>)}</div>
    </div>
  </section>
}

export function StaffManagement() {
  const { can } = useAppContext()
  const canApproveLeave = can('staff.manage') || can('approval.act')
  const location = useLocation()
  const navigate = useNavigate()
  const route = routeFromPath(location.pathname, location.search)
  const [query, setQuery] = useState(() => new URLSearchParams(location.search).get('search') ?? '')
  const [rows, setRows] = useState<ApiStaff[]>([])
  const [selectedStaffIds, setSelectedStaffIds] = useState<string[]>([])
  const allPageStaffSelected = rows.length > 0 && rows.every((staff) => selectedStaffIds.includes(staff.id))
  const toggleStaffSelection = (id: string) =>
    setSelectedStaffIds((current) => current.includes(id) ? current.filter((item) => item !== id) : [...current, id])
  const togglePageStaffSelection = () =>
    setSelectedStaffIds((current) => allPageStaffSelected
      ? current.filter((id) => !rows.some((staff) => staff.id === id))
      : [...new Set([...current, ...rows.map((staff) => staff.id)])])
  const [units, setUnits] = useState<ApiAcademicUnit[]>([])
  const [programmes, setProgrammes] = useState<ApiAcademicProgramme[]>([])
  const [campuses, setCampuses] = useState<ApiStaffLeadershipCampus[]>([])
  const [accessRoles, setAccessRoles] = useState<ApiStaffAccessRole[]>([])
  const [courses, setCourses] = useState<ApiAcademicCourse[]>([])
  const [periods, setPeriods] = useState<ApiAcademicPeriod[]>([])
  const [referencesLoading, setReferencesLoading] = useState(false)
  const [referencesReady, setReferencesReady] = useState(false)
  const [createOpen, setCreateOpen] = useState(false)
  const [quickViewStaff, setQuickViewStaff] = useState<ApiStaff | null>(null)
  const [quickEditStaff, setQuickEditStaff] = useState<ApiStaff | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(25)
  const [sortKey, setSortKey] = useState<'name' | 'email' | 'account'>('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const [total, setTotal] = useState(0)
  const [unitFilter, setUnitFilter] = useState('')
  const [employmentTypeFilter, setEmploymentTypeFilter] = useState('')
  const [employmentStatusFilter, setEmploymentStatusFilter] = useState('')
  const [roleFilter, setRoleFilter] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [importBatch, setImportBatch] = useState<ApiStaffImportBatch | null>(null)
  const [importSubmitting, setImportSubmitting] = useState(false)
  const [importModalOpen, setImportModalOpen] = useState(false)
  const [importFile, setImportFile] = useState<File | null>(null)
  const [importProgress, setImportProgress] = useState<ImportProgress | null>(null)
  const [importHistory, setImportHistory] = useState<ApiStaffImportBatchSummary[]>([])
  const [importHistoryOpen, setImportHistoryOpen] = useState(false)
  const [importHistoryLoading, setImportHistoryLoading] = useState(false)
  const [importSearch, setImportSearch] = useState('')
  const [importStatusFilter, setImportStatusFilter] = useState('')
  const [importPage, setImportPage] = useState(0)
  const [importPageSize, setImportPageSize] = useState(10)

  useEffect(() => {
    setQuery(new URLSearchParams(location.search).get('search') ?? '')
    setPage(0)
  }, [location.search])

  useEffect(() => {
    if (!can('staff.view') || location.pathname === '/staff' || route.staffId
      || !['directory', 'contracts', 'workload'].includes(route.section)) return
    let active = true
    setLoading(true)
    setLoadError(null)
    void admissionsApi.staff(query, page, pageSize, {
      academicUnitId: unitFilter || undefined,
      employmentType: employmentTypeFilter || undefined,
      employmentStatus: employmentStatusFilter || undefined,
      roleName: roleFilter || undefined,
    }, undefined, sortKey, sortDirection)
      .then((result) => {
        if (!active) return
        setRows(result.content)
        setTotal(result.totalElements)
      })
      .catch((error) => {
        if (!active) return
        const message = errorMessage(error, 'Staff records could not be loaded.')
        setLoadError(message)
        toast.error(message)
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [query, page, pageSize, unitFilter, employmentTypeFilter, employmentStatusFilter, roleFilter, reloadKey, sortKey, sortDirection, can, route.staffId, route.section, location.pathname])

  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
    setPage(0)
  }

  const loadStaffRoles = async (): Promise<ApiStaffAccessRole[]> => {
    const privilegedCodes = new Set([
      'user:write', 'institution:write', 'finance:approve', 'procurement:approve',
      'scholarships:approve', 'communications:approve', 'documents:approve',
      'student:lifecycle:approve', 'welfare:manage', 'administration:read', 'administration:manage', 'audit:read',
    ])
    try {
      const staffRoles = await admissionsApi.staffAvailableRoles()
      if (staffRoles.length > 0) return staffRoles
    } catch {
      // Fall back to /identity/roles below
    }
    try {
      const allRoles = await admissionsApi.roles()
      return allRoles
        .filter((role) => !['STUDENT', 'PARENT_SPONSOR'].includes(role.name))
        .map((role) => ({
          name: role.name,
          displayName: role.displayName,
          privileged: role.name === 'SUPER_ADMINISTRATOR' || role.permissionCodes.some((code) => privilegedCodes.has(code)),
        }))
        .sort((a, b) => a.displayName.localeCompare(b.displayName))
    } catch (error) {
      toast.error(errorMessage(error, 'Staff roles could not be loaded.'))
      return []
    }
  }

  const loadReferences = () => {
    setReferencesLoading(true)
    const canManage = can('staff.manage')
    return Promise.all([
      admissionsApi.academicUnits().catch(() => [] as ApiAcademicUnit[]),
      loadStaffRoles(),
      canManage ? admissionsApi.academicCourses().catch(() => [] as ApiAcademicCourse[]) : Promise.resolve([] as ApiAcademicCourse[]),
      canManage ? admissionsApi.academicProgrammes().catch(() => [] as ApiAcademicProgramme[]) : Promise.resolve([] as ApiAcademicProgramme[]),
      canManage ? admissionsApi.academicPeriods().catch(() => [] as ApiAcademicPeriod[]) : Promise.resolve([] as ApiAcademicPeriod[]),
      canManage ? admissionsApi.staffLeadershipCampuses().catch(() => [] as ApiStaffLeadershipCampus[]) : Promise.resolve([] as ApiStaffLeadershipCampus[]),
    ]).then(([unitRows, roleRows, courseRows, programmeRows, periodRows, campusRows]) => {
      setUnits(unitRows.filter((unit) => unit.active))
      setAccessRoles(roleRows)
      setCourses(courseRows.filter((course) => course.active))
      setProgrammes(programmeRows.filter((programme) => programme.active))
      setPeriods(periodRows.filter((period) => period.active))
      setCampuses(campusRows)
      setReferencesReady(true)
    }).catch((error) => toast.error(errorMessage(error, 'Academic selectors could not be loaded.')))
      .finally(() => setReferencesLoading(false))
  }

  useEffect(() => {
    if (!can('staff.view') || (route.section !== 'directory' && route.section !== 'hiring'
      && route.section !== 'appraisals' && !route.staffId)
      || referencesReady || referencesLoading) return
    void loadReferences()
  }, [can, referencesReady, referencesLoading, route.section, route.staffId])

  useEffect(() => {
    if (!createOpen || referencesLoading || (accessRoles.length > 0 && units.length > 0)) return
    void loadReferences()
  }, [createOpen, accessRoles.length, units.length, referencesLoading])

  const canViewPayroll = can('staff.manage') || can('finance.view') || can('finance.manage')
  if (!can('staff.view') && !(route.section === 'payroll' && canViewPayroll)
    && !(route.section === 'leave' && canApproveLeave)) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have staff directory access.</p></Card>
  }

  if (location.pathname === '/staff') return <><StaffOverview /><StaffPromotionTransfersPanel /></>

  if (route.staffId) {
    const activeSection = route.profileTab ?? 'directory'
    return <>
      <StaffWorkspaceNav active={activeSection} />
      <StaffProfilePage
        key={`${route.staffId}-${route.profileTab ?? 'profile'}`}
        staffId={route.staffId}
        units={units}
        programmes={programmes}
        campuses={campuses}
        accessRoles={accessRoles}
        courses={courses}
        periods={periods}
        referencesReady={referencesReady}
        referencesLoading={referencesLoading}
        canManage={can('staff.manage')}
        initialSection={route.profileTab ?? 'profile'}
        onBack={() => navigate(route.profileTab ? `/staff/${route.profileTab}` : '/staff/directory')}
      />
    </>
  }

  if (route.section === 'contracts' || route.section === 'workload') {
    return <>
      <StaffWorkspaceNav active={route.section} />
      <StaffRecordSubmodule
        section={route.section}
        rows={rows}
        loading={loading}
        error={loadError}
        query={query}
        page={page}
        pageSize={pageSize}
        total={total}
        onPageChange={setPage}
        onPageSizeChange={(size) => { setPageSize(size); setPage(0) }}
        onQueryChange={(value) => { setQuery(value); setPage(0) }}
        onRetry={() => setReloadKey((current) => current + 1)}
      />
    </>
  }

  if (route.section === 'leave') {
    return <>
      <StaffWorkspaceNav active="leave" />
      <LeaveApprovals canManage={canApproveLeave} />
    </>
  }

  if (route.section === 'payroll' && !canViewPayroll) {
    return <>
      <StaffWorkspaceNav active="payroll" />
      <Card className="permission-empty"><h2>Permission required</h2><p>Payroll details are available to staff managers and finance viewers.</p></Card>
    </>
  }

  if (route.section === 'payroll' || route.section === 'appraisals') {
    return <>
      <StaffWorkspaceNav active={route.section} />
      <StaffHrOperationsView canManage={can('staff.manage')} canViewPayroll={canViewPayroll} section={route.section} units={units} />
    </>
  }

  if (route.section === 'hiring') {
    return <>
      <StaffWorkspaceNav active="hiring" />
      <StaffHiringWorkspace canManage={can('staff.manage')} units={units} />
    </>
  }

  if (route.section === 'training') {
    return <>
      <StaffWorkspaceNav active="training" />
      <Check5OperationsModule staffDevelopmentOnly canManage={can('staff.manage')} initialTable="staff_training_requests" />
    </>
  }

  if (route.section === 'disciplinary') {
    return <>
      <StaffWorkspaceNav active="disciplinary" />
      <StaffDisciplinaryPanel />
    </>
  }

  const refresh = () => setReloadKey((current) => current + 1)
  const toggleStaffStatus = async (staff: ApiStaff) => {
    const target = staff.employmentStatus === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE'
    const reason = await promptInput({
      title: `${target === 'ACTIVE' ? 'Activate' : 'Deactivate'} ${staff.firstName} ${staff.lastName}`,
      label: 'Reason for status change',
      placeholder: 'e.g. Returned from leave / Contract ended',
      confirmText: target === 'ACTIVE' ? 'Activate' : 'Deactivate',
      tone: target === 'ACTIVE' ? 'primary' : 'warning',
      multiline: true,
    })
    if (!reason) return
    try {
      await admissionsApi.changeStaffStatus(staff.id, target, reason)
      toast.success(`Staff ${target === 'ACTIVE' ? 'activated' : 'deactivated'}.`)
      refresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Staff status could not be updated.'))
    }
  }
  const downloadBlob = (blob: Blob, fileName: string) => {
    const url = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = fileName
    document.body.appendChild(anchor)
    anchor.click()
    anchor.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 1000)
  }
  const downloadImportTemplate = () => {
    const template = 'employeeNumber,firstName,lastName,email,jobTitle,employmentType,startDate,roleNames,phone,academicUnitCode\n'
    downloadBlob(new Blob([template], { type: 'text/csv;charset=utf-8' }), 'staff-import-template.csv')
  }
  const downloadImportSample = () => {
    const sample = 'employeeNumber,firstName,lastName,email,jobTitle,employmentType,startDate,roleNames,phone,academicUnitCode\n' +
      'SAMPLE-EMP-001,Amina,Example,amina.example@example.org,Sample Lecturer,FULL_TIME,2027-01-15,SAMPLE_ROLE,+256700000001,SAMPLE-UNIT\n'
    downloadBlob(new Blob([sample], { type: 'text/csv;charset=utf-8' }), 'staff-import-sample.csv')
  }
  const previewImport = async (file: File) => {
    setImportSubmitting(true)
    setImportProgress({ percentage: 0, label: 'Uploading staff file' })
    try {
      const batch = await admissionsApi.previewStaffImport(file, crypto.randomUUID(), (percentage) => setImportProgress({
        percentage,
        label: percentage >= 100 ? 'Validation complete' : percentage >= 95 ? 'Validating rows on the server' : 'Uploading staff file',
        detail: percentage >= 95 && percentage < 100 ? 'The file is uploaded; the server is checking each row.' : undefined,
      }))
      setImportBatch(batch)
      setImportModalOpen(false)
      setImportFile(null)
      setImportProgress(null)
    } catch (error) {
      setImportProgress(null)
      toast.error(errorMessage(error, 'Staff import preview could not be created.'))
    } finally {
      setImportSubmitting(false)
    }
  }
  const commitImport = async (retry = false) => {
    if (!importBatch) return
    setImportSubmitting(true)
    try {
      const batch = retry
        ? await admissionsApi.retryStaffImport(importBatch.id)
        : await admissionsApi.commitStaffImport(importBatch.id)
      setImportBatch(batch)
      refresh()
      if (importHistoryOpen) {
        const jobs = await admissionsApi.staffImportBatches()
        setImportHistory(jobs)
      }
      const summary = `${batch.createdRows} staff accounts created; ${batch.skippedRows} duplicates skipped; ${batch.failedRows + batch.rejectedRows} rows need attention.`
      if (batch.failedRows || batch.rejectedRows) toast.error(summary)
      else toast.success(summary)
    } catch (error) {
      toast.error(errorMessage(error, 'Staff import could not be committed.'))
    } finally {
      setImportSubmitting(false)
    }
  }
  const loadImportHistory = async () => {
    setImportHistoryLoading(true)
    try {
      setImportHistory(await admissionsApi.staffImportBatches())
    } catch (error) {
      toast.error(errorMessage(error, 'Staff import history could not be loaded.'))
    } finally {
      setImportHistoryLoading(false)
    }
  }
  const toggleImportHistory = () => {
    const opening = !importHistoryOpen
    setImportHistoryOpen(opening)
    if (opening) void loadImportHistory()
  }
  const exportStaff = async () => {
    try {
      downloadBlob(
        await admissionsApi.exportStaffCsv(query, {
          academicUnitId: unitFilter || undefined,
          employmentType: employmentTypeFilter || undefined,
          employmentStatus: employmentStatusFilter || undefined,
          roleName: roleFilter || undefined,
        }),
        'staff-directory.csv',
      )
    } catch (error) {
      toast.error(errorMessage(error, 'Staff directory export could not be downloaded.'))
    }
  }
  const hasFilters = Boolean(query.trim() || unitFilter || employmentTypeFilter || employmentStatusFilter || roleFilter)
  const filteredImportHistory = importHistory.filter((batch) => {
    const q = importSearch.trim().toLowerCase()
    const matchesQuery = !q || batch.sourceFileName.toLowerCase().includes(q)
    const matchesStatus = !importStatusFilter || batch.status === importStatusFilter
    return matchesQuery && matchesStatus
  })
  const pagedImportHistory = filteredImportHistory.slice(importPage * importPageSize, importPage * importPageSize + importPageSize)
  const openImportBatch = async (batchId: string) => {
    try {
      setImportBatch(await admissionsApi.staffImportBatch(batchId))
    } catch (error) {
      toast.error(errorMessage(error, 'Staff import details could not be loaded.'))
    }
  }

  const copyEmployeeNumber = async (employeeNumber: string) => {
    try {
      await navigator.clipboard.writeText(employeeNumber)
      toast.success(`Copied ${employeeNumber}`)
    } catch {
      toast.error('Could not copy employee number.')
    }
  }

  return <div className="staff-hr-workspace">
    <StaffWorkspaceNav active="directory" />
    <div className="staff-directory-controls">
      <ToolbarSearch value={query} onChange={(value) => { setQuery(value); setPage(0) }} placeholder="Search name, email, employee #, or title" ariaLabel="Search staff" />
      <select className="live-field" value={unitFilter} onChange={(event) => { setUnitFilter(event.target.value); setPage(0) }} aria-label="Filter by academic unit"><option value="">All units</option>{units.map((unit) => <option key={unit.id} value={unit.id}>{unit.code} · {unit.name}</option>)}</select>
      <select className="live-field" value={employmentTypeFilter} onChange={(event) => { setEmploymentTypeFilter(event.target.value); setPage(0) }} aria-label="Filter by employment type"><option value="">All types</option><option value="FULL_TIME">Full time</option><option value="PART_TIME">Part time</option><option value="ADJUNCT">Adjunct</option><option value="CONTRACT">Contract</option><option value="VISITING">Visiting</option></select>
      <select className="live-field" value={employmentStatusFilter} onChange={(event) => { setEmploymentStatusFilter(event.target.value); setPage(0) }} aria-label="Filter by employment status"><option value="">All statuses</option><option value="ACTIVE">Active</option><option value="ON_LEAVE">On leave</option><option value="SUSPENDED">Suspended</option><option value="TERMINATED">Terminated</option></select>
      <select className="live-field" value={roleFilter} onChange={(event) => { setRoleFilter(event.target.value); setPage(0) }} aria-label="Filter by role"><option value="">All roles</option>{accessRoles.map((role) => <option key={role.name} value={role.name}>{role.displayName}</option>)}</select>
      {hasFilters && <Button type="button" size="sm" variant="ghost" onClick={() => { setQuery(''); setUnitFilter(''); setEmploymentTypeFilter(''); setEmploymentStatusFilter(''); setRoleFilter(''); setPage(0) }}>Clear filters</Button>}
      <div className="staff-directory-actions">
        <Button type="button" size="sm" variant="outline" onClick={() => setImportModalOpen(true)}><Upload size={14} />Import CSV</Button>
        <Button type="button" size="sm" variant="outline" exportFormat="csv" onClick={() => void exportStaff()}><Download size={14} /> Export CSV ({total})</Button>
        <Button type="button" size="sm" onClick={() => setCreateOpen(true)}><Plus size={14} />Add staff</Button>
      </div>
    </div>
    <Card className="module-table-card student-directory-card staff-hr-table-card">
      <div className="table-card-head">
        <div><h4>Staff records</h4><p>{loading ? <Skeleton className="staff-count-skeleton" /> : `${total} ${hasFilters ? 'matching ' : ''}staff accounts · Open a profile to manage its HR records`}</p></div>
      </div>
      {loading ? <TableSkeleton rows={5} columns={10} label="Loading staff records" /> : loadError ? <div className="application-details-empty"><p>{loadError}</p><Button type="button" variant="outline" onClick={refresh}>Retry</Button></div> :
        <div className="table-responsive"><table className="data-table"><thead><tr><th scope="col" className="bulk-select-cell"><input type="checkbox" checked={allPageStaffSelected} onChange={togglePageStaffSelection} aria-label="Select all staff on this page" /></th><th>Avatar</th><th>Employee</th><SortableTableHeader label="Name" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Job title</th><th>School / department</th><th>Employment</th><SortableTableHeader label="Account" sortKey="account" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Roles</th><th aria-label="Actions" /></tr></thead>
          <tbody>{rows.length ? rows.map((staff) => <tr key={staff.id}>
            <td className="bulk-select-cell"><input type="checkbox" checked={selectedStaffIds.includes(staff.id)} onChange={() => toggleStaffSelection(staff.id)} aria-label={`Select ${staff.firstName} ${staff.lastName}`} /></td>
            <td><img className="table-user-avatar" src={defaultAvatar} alt={`${staff.firstName} ${staff.lastName}`} /></td>
            <td className="reference-code"><span className="copyable-id"><span>{staff.employeeNumber}</span><button type="button" className="copyable-id-btn" title={`Copy ${staff.employeeNumber}`} aria-label={`Copy employee number ${staff.employeeNumber}`} onClick={() => void copyEmployeeNumber(staff.employeeNumber)}><Copy size={12} /></button></span></td>
            <td><strong>{staff.firstName} {staff.lastName}</strong><small>{staff.email}</small></td>
            <td>{staff.jobTitle}</td>
            <td>{staff.primaryAcademicUnitName ?? staff.department ?? '—'}</td>
            <td><Badge tone={staff.employmentStatus === 'ACTIVE' ? 'success' : 'warning'}>{statusLabel(staff.employmentStatus)}</Badge></td>
            <td><Badge tone={staff.accountInvitationStatus === 'ACTIVE' ? 'success' : staff.accountInvitationStatus === 'INVITATION_PENDING' ? 'warning' : 'neutral'}>
              {staff.accountInvitationStatus.replace(/_/g, ' ').toLowerCase()}
            </Badge></td>
            <td>{staff.roles.join(', ') || '—'}</td>
            <td><TableRowActions actions={[
              { label: 'View staff profile', icon: Eye, onClick: () => setQuickViewStaff(staff) },
              { label: 'Edit staff profile', icon: Pencil, tone: 'info', onClick: () => setQuickEditStaff(staff) },
              { label: 'Send email', icon: Send, tone: 'info' as const, onClick: () => { window.location.href = `mailto:${staff.email}`; } },
              { label: staff.employmentStatus === 'ACTIVE' ? 'Deactivate staff' : 'Activate staff', icon: Power, tone: 'warning', onClick: () => void toggleStaffStatus(staff) },
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={10} message="No staff records found."
            description="Try another search or filter, or add a staff profile." />}</tbody>
        </table></div>}
      {total > 0 && <TablePagination page={page} pageSize={pageSize} total={total} pageSizeOptions={[10, 25, 50, 100]} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Staff pages" />}
    </Card>
    {importHistoryOpen && <Card className="module-table-card student-directory-card staff-hr-table-card">
      <div className="table-card-head"><div><h4>Staff import jobs</h4><p>{filteredImportHistory.length} matching of {importHistory.length} durable CSV import batches</p></div><Button type="button" size="sm" variant="outline" loading={importHistoryLoading} onClick={() => void loadImportHistory()}>Refresh</Button></div>
      <div className="staff-filter-row staff-import-filters">
        <label className="live-field"><span>Search file</span><input value={importSearch} onChange={(event) => { setImportSearch(event.target.value); setImportPage(0) }} placeholder="Filter by CSV file name" /></label>
        <label className="live-field"><span>Status</span><select value={importStatusFilter} onChange={(event) => { setImportStatusFilter(event.target.value); setImportPage(0) }}><option value="">All statuses</option><option value="PREVIEWED">Previewed</option><option value="PROCESSING">Processing</option><option value="COMPLETED">Completed</option><option value="FAILED">Failed</option></select></label>
      </div>
      {importHistoryLoading ? <TableSkeleton rows={3} columns={5} label="Loading staff import jobs" /> : pagedImportHistory.length ? <>
        <div className="table-responsive"><table className="data-table"><thead><tr><th>File</th><th>Created</th><th>Status</th><th>Rows</th><th>Outcome</th></tr></thead><tbody>
          {pagedImportHistory.map((batch) => <tr key={batch.id}><td><Button type="button" size="sm" variant="outline" onClick={() => void openImportBatch(batch.id)}>{batch.sourceFileName}</Button></td><td>{new Date(batch.createdAt).toLocaleString()}</td><td><Badge tone={batch.status === 'COMPLETED' ? 'success' : batch.status === 'FAILED' ? 'danger' : 'warning'}>{batch.status.toLowerCase().replace(/_/g, ' ')}</Badge></td><td>{batch.totalRows}</td><td>{batch.createdRows} created · {batch.skippedRows} duplicates skipped · {batch.rejectedRows} rejected · {batch.failedRows} failed</td></tr>)}
        </tbody></table></div>
        <TablePagination page={importPage} pageSize={importPageSize} total={filteredImportHistory.length} pageSizeOptions={[5, 10, 25]} onPageChange={setImportPage} onPageSizeChange={(size) => { setImportPageSize(size); setImportPage(0) }} label="Import job pages" />
      </> : <p className="section-empty">{importHistory.length ? 'No import jobs match the current filter.' : 'No staff imports have been run.'}</p>}
    </Card>}
    {createOpen && <StaffCreateModal
      units={units}
      accessRoles={accessRoles}
      unitsLoading={referencesLoading}
      onClose={() => setCreateOpen(false)}
      onCreated={() => { setCreateOpen(false); refresh() }}
    />}
    {quickViewStaff && <StaffQuickViewDrawer
      staff={quickViewStaff}
      canManage={can('staff.manage')}
      onClose={() => setQuickViewStaff(null)}
      onEdit={(staff) => { setQuickViewStaff(null); setQuickEditStaff(staff) }}
      onOpenFullWorkspace={(staffId) => { setQuickViewStaff(null); navigate(`/staff/profile/${encodeURIComponent(staffId)}`) }}
    />}
    {quickEditStaff && <StaffEditDrawer
      staff={quickEditStaff}
      units={units}
      accessRoles={accessRoles}
      referencesReady={referencesReady}
      referencesLoading={referencesLoading}
      onClose={() => setQuickEditStaff(null)}
      onSaved={() => { setQuickEditStaff(null); refresh() }}
    />}
    {importModalOpen&&<Modal title="Import staff from CSV" description="Download the staff template, fill in each employee’s details and system role names, then upload it for row-by-row validation." onClose={()=>{if(!importSubmitting){setImportModalOpen(false);setImportFile(null);setImportProgress(null)}}} footer={<><Button type="button" variant="ghost" disabled={importSubmitting} onClick={()=>{setImportModalOpen(false);setImportFile(null);setImportProgress(null)}}>Cancel</Button><Button type="button" loading={importSubmitting} disabled={!importFile||importSubmitting} onClick={()=>importFile&&void previewImport(importFile)}>Validate file</Button></>}>
      <ImportFilePicker accept=".csv,text/csv" file={importFile} onFileChange={file=>{setImportFile(file);setImportProgress(null)}}
        templateFileName="staff-import-template.csv" onDownloadTemplate={downloadImportTemplate}
        sampleFileName="staff-import-sample.csv" onDownloadSample={downloadImportSample}
        progress={importProgress} disabled={importSubmitting}/>
    </Modal>}
    {importBatch && <StaffImportReview batch={importBatch} submitting={importSubmitting}
      onClose={() => setImportBatch(null)} onCommit={() => void commitImport()}
      onRetry={() => void commitImport(true)} />}
  </div>
}

function StaffImportReview({ batch, submitting, onClose, onCommit, onRetry }: {
  batch: ApiStaffImportBatch; submitting: boolean; onClose: () => void
  onCommit: () => void; onRetry: () => void
}) {
  const preview = batch.status === 'PREVIEWED'
  const canRetry = batch.failedRows > 0 && batch.status !== 'COMPLETED'
  const footer = <>
    <Button type="button" variant="ghost" onClick={onClose}>Close</Button>
    {preview && batch.validRows > 0 && <Button type="button" loading={submitting} onClick={onCommit}>Create {batch.validRows} staff accounts</Button>}
    {canRetry && <Button type="button" loading={submitting} onClick={onRetry}>Retry failed rows</Button>}
  </>
  return <Modal title={preview ? 'Review staff CSV import' : 'Staff import results'}
    description={`${batch.sourceFileName} · ${batch.totalRows} rows · ${batch.validRows} ready · ${batch.skippedRows} duplicates skipped · ${batch.rejectedRows} rejected · ${batch.failedRows} failed`}
    onClose={onClose} footer={footer}>
    <div className="staff-import-review">
      {preview && <p>Valid rows create staff accounts and send account invitations. Rejected rows are excluded; review row-level messages before continuing.</p>}
      {!preview && <p role="status" aria-live="polite">{batch.createdRows} staff accounts created. Existing successful rows are not duplicated on retry.</p>}
      <div className="table-responsive"><table className="data-table"><thead><tr><th>Row</th><th>Employee</th><th>Name</th><th>Email</th><th>Roles</th><th>Result</th></tr></thead><tbody>
        {batch.items.map((item) => <tr key={item.id}><td>{item.rowNumber}</td><td>{item.employeeNumber ?? '—'}</td>
          <td>{[item.firstName, item.lastName].filter(Boolean).join(' ') || '—'}</td><td>{item.email ?? '—'}</td>
          <td>{item.roleNames.join(', ') || '—'}</td><td><Badge tone={item.status === 'CREATED' ? 'success' : item.status === 'FAILED' || item.status === 'REJECTED' ? 'danger' : 'neutral'}>
            {item.errorMessage ?? item.status.toLowerCase()}
          </Badge></td></tr>)}
      </tbody></table></div>
    </div>
  </Modal>
}

function StaffCreateModal({ units, accessRoles, unitsLoading, onClose, onCreated }: {
  units: ApiAcademicUnit[]; accessRoles: ApiStaffAccessRole[]; unitsLoading: boolean
  onClose: () => void; onCreated: () => void
}) {
  const [submitting, setSubmitting] = useState(false)
  const [selectedUnitId, setSelectedUnitId] = useState('')
  const [employeeNumber, setEmployeeNumber] = useState('')
  const [employeeNumberAuto, setEmployeeNumberAuto] = useState(true)
  const [phone, setPhone] = useState('')

  const handleUnitChange = async (unitId: string) => {
    setSelectedUnitId(unitId)
    if (!unitId) {
      if (employeeNumberAuto) setEmployeeNumber('')
      return
    }
    const unit = units.find((item) => item.id === unitId)
    if (!unit) return
    const rawPrefix = unit.name.replace(/[^a-zA-Z0-9]/g, '').slice(0, 3).toUpperCase()
    const prefix = rawPrefix || unit.code.replace(/[^a-zA-Z0-9]/g, '').slice(0, 3).toUpperCase() || 'STF'
    if (!employeeNumberAuto && employeeNumber.trim()) return
    try {
      const existing = await admissionsApi.staff(prefix, 0, 100)
      const upperPrefix = prefix.toUpperCase()
      let maxSeq = 0
      for (const row of existing.content) {
        const num = (row.employeeNumber ?? '').trim().toUpperCase()
        if (num.startsWith(upperPrefix)) {
          const suffix = num.slice(upperPrefix.length).replace(/[^0-9]/g, '')
          const parsed = Number.parseInt(suffix, 10)
          if (!Number.isNaN(parsed) && parsed > maxSeq) maxSeq = parsed
        }
      }
      setEmployeeNumber(`${upperPrefix}${String(maxSeq + 1).padStart(3, '0')}`)
      setEmployeeNumberAuto(true)
    } catch {
      setEmployeeNumber(`${prefix}001`)
      setEmployeeNumberAuto(true)
    }
  }

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const roleNames = form.getAll('roleName').map(String).filter(Boolean)
    if (roleNames.length === 0) {
      toast.error('Select at least one system access role for this staff member.')
      return
    }
    setSubmitting(true)
    try {
      await admissionsApi.createStaff({
        employeeNumber: employeeNumber.trim(),
        firstName: String(form.get('firstName')).trim(),
        lastName: String(form.get('lastName')).trim(),
        email: String(form.get('email')).trim(),
        jobTitle: String(form.get('jobTitle')).trim(),
        employmentType: String(form.get('employmentType')).trim(),
        startDate: String(form.get('startDate')),
        phone: phone.trim() || undefined,
        roleNames,
        primaryAcademicUnitId: selectedUnitId || undefined,
      })
      toast.success('Staff profile created. An account invitation has been sent.')
      onCreated()
    } catch (error) {
      toast.error(errorMessage(error, 'Staff account could not be created.'))
    } finally {
      setSubmitting(false)
    }
  }
  return <Modal title="Add staff" description="Create a staff profile, link an existing academic unit, and assign system permissions." onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="staff-create" loading={submitting} disabled={unitsLoading || accessRoles.length === 0}>Create staff</Button></>}>
    <form className="modal-form-grid" id="staff-create" onSubmit={(event) => void submit(event)}>
      <EntitySearchSelect
        label="School / department"
        name="primaryAcademicUnitId"
        value={selectedUnitId}
        options={units.map((unit) => ({ value: unit.id, label: `${unit.type} · ${unit.name}` }))}
        onChange={(unitId) => void handleUnitChange(unitId)}
        disabled={unitsLoading}
        placeholder={unitsLoading ? 'Loading departments...' : 'Search departments...'}
        emptyMessage="No matching schools or departments."
      />
      <label>Employee number<input name="employeeNumber" maxLength={30} value={employeeNumber} onChange={(event) => { setEmployeeNumber(event.target.value); setEmployeeNumberAuto(event.target.value.trim() === '') }} placeholder="Select department to auto-generate (e.g. COM001)" required /></label>
      <label>First name<input name="firstName" maxLength={80} placeholder="e.g. Grace" required /></label>
      <label>Last name<input name="lastName" maxLength={80} placeholder="e.g. Namukasa" required /></label>
      <label>Email<input name="email" type="email" maxLength={180} placeholder="e.g. grace.namukasa@institution.edu" required /></label>
      <label>Job title<input name="jobTitle" maxLength={100} placeholder="e.g. Senior Lecturer" required /></label>
      <label>Employment type<select name="employmentType" defaultValue="FULL_TIME"><option value="FULL_TIME">Full time</option><option value="PART_TIME">Part time</option><option value="CONTRACT">Contract</option><option value="TEMPORARY">Temporary</option></select></label>
      <label>Start date<input name="startDate" type="date" required /></label>
      <label>Phone<PhoneNumberInput name="phone" value={phone} onChange={setPhone} /></label>
      <fieldset className="staff-role-picker modal-form-wide" aria-required="true" aria-describedby="staff-role-help">
        <legend>System access roles</legend>
        <p id="staff-role-help">Select one or more roles for this staff account (e.g. Lecturer + Dean combines both sets of permissions). Privileged roles require Super Administrator access or approval under Users &amp; roles.</p>
        {unitsLoading && accessRoles.length === 0
          ? <p className="staff-role-empty">Loading assignable roles...</p>
          : accessRoles.length ? <div className="staff-role-options">{accessRoles.map((role) => <label className="staff-role-option" key={role.name}>
            <input type="checkbox" name="roleName" value={role.name} />
            <span><strong>{role.displayName}</strong><small>{role.name}{role.privileged ? ' · Privileged' : ''}</small></span>
          </label>)}</div> : <p className="staff-role-empty">No assignable roles are available. Configure roles before creating a staff account.</p>}
      </fieldset>
    </form>
  </Modal>
}

function StaffQuickViewDrawer({ staff: initialStaff, canManage, onClose, onEdit, onOpenFullWorkspace }: {
  staff: ApiStaff; canManage: boolean; onClose: () => void
  onEdit: (staff: ApiStaff) => void; onOpenFullWorkspace: (staffId: string) => void
}) {
  const [detail, setDetail] = useState<ApiStaffDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const staffId = initialStaff.id

  useEffect(() => {
    let active = true
    setDetail(null)
    setLoading(true)
    setError('')
    void admissionsApi.staffDetail(staffId).then((res) => {
      if (active) setDetail(res)
    }).catch((err) => {
      if (active) setError(errorMessage(err, 'Staff details could not be loaded.'))
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [staffId, reloadKey])

  const staff = detail?.profile ?? initialStaff
  const activeAppointments = (detail?.leadershipAppointments ?? []).filter((appointment) => appointment.active)
  return <ModalShell
    variant="drawer"
    className="staff-details-drawer"
    title={`${staff.firstName} ${staff.lastName}`}
    description={`${staff.employeeNumber} · ${staff.jobTitle}`}
    icon={<UserRound size={20} />}
    onClose={onClose}
    footer={<>
      <Button type="button" variant="ghost" onClick={onClose}>Close</Button>
      <Button type="button" variant="outline" onClick={() => onOpenFullWorkspace(staffId)}>Open full HR workspace</Button>
      {canManage && <Button type="button" onClick={() => onEdit(staff)}><Pencil size={14} />Edit staff</Button>}
    </>}
  >
    <div className="application-details">
      {error && <ErrorState title="Additional HR details unavailable" description={error} onRetry={() => setReloadKey((key) => key + 1)} />}
      <section className="application-details-hero">
        <img className="table-user-avatar" style={{ width: 52, height: 52 }} src={defaultAvatar} alt={`${staff.firstName} ${staff.lastName}`} />
        <div className="application-details-hero-copy">
          <h3>{staff.firstName} {staff.lastName}</h3>
          <span>{staff.email}{staff.phone ? ` · ${staff.phone}` : ''}</span>
          <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 4 }}>
            <Badge tone={staff.employmentStatus === 'ACTIVE' ? 'success' : 'warning'}>{statusLabel(staff.employmentStatus)}</Badge>
            <Badge tone={staff.accountInvitationStatus === 'ACTIVE' ? 'success' : staff.accountInvitationStatus === 'INVITATION_PENDING' ? 'warning' : 'neutral'}>
              {staff.accountInvitationStatus.replace(/_/g, ' ').toLowerCase()}
            </Badge>
            <span className="application-details-reference">{staff.employeeNumber}</span>
          </div>
        </div>
      </section>

      <section className="application-details-section">
        <div className="student-section-heading"><BriefcaseBusiness size={15} /><h3>Identity &amp; employment</h3></div>
        <dl className="application-details-grid">
          <div className="application-detail-field"><dt>Employee number</dt><dd>{staff.employeeNumber}</dd></div>
          <div className="application-detail-field"><dt>Job title</dt><dd>{staff.jobTitle}</dd></div>
          <div className="application-detail-field"><dt>Academic unit</dt><dd>{staff.primaryAcademicUnitName ?? staff.department ?? 'Not assigned'}</dd></div>
          <div className="application-detail-field"><dt>Employment type</dt><dd>{staff.employmentType.replace(/_/g, ' ').toLowerCase()}</dd></div>
          <div className="application-detail-field"><dt>Start date</dt><dd>{formatDate(staff.startDate)}</dd></div>
          <div className="application-detail-field"><dt>End date</dt><dd>{formatDate(staff.endDate)}</dd></div>
          <div className="application-detail-field"><dt>Phone</dt><dd>{staff.phone || 'Not provided'}</dd></div>
          <div className="application-detail-field"><dt>Email verified</dt><dd>{staff.emailVerified ? 'Verified' : 'Pending verification'}</dd></div>
        </dl>
      </section>

      <section className="application-details-section">
        <div className="student-section-heading"><ShieldCheck size={15} /><h3>System access roles ({staff.roles.length})</h3></div>
        <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {(staff.roles ?? []).length ? (staff.roles ?? []).map((r) => <Badge key={r} tone="info">{r}</Badge>) : <span className="text-muted">No roles assigned</span>}
        </div>
      </section>

      <section className="application-details-section">
        <div className="student-section-heading"><ListTree size={15} /><h3>HR &amp; workload summary</h3></div>
        <dl className="application-details-grid">
          <div className="application-detail-field"><dt>Leadership appointments</dt><dd>{detail ? `${activeAppointments.length} active · ${detail.leadershipAppointments.length} total` : loading ? 'Loading…' : 'Unavailable'}</dd></div>
          <div className="application-detail-field"><dt>Contracts</dt><dd>{detail ? `${detail.contracts.filter((c) => c.status === 'ACTIVE').length} active · ${detail.contracts.length} total` : loading ? 'Loading…' : 'Unavailable'}</dd></div>
          <div className="application-detail-field"><dt>Qualifications</dt><dd>{detail ? `${detail.qualifications.filter((q) => q.verificationStatus === 'VERIFIED').length} verified · ${detail.qualifications.length} total` : loading ? 'Loading…' : 'Unavailable'}</dd></div>
          <div className="application-detail-field"><dt>Planned workload</dt><dd>{detail ? `${detail.workloadSummary.totalPlannedHours} hrs (${detail.workloadSummary.activeCourseOfferingCount} active courses)` : loading ? 'Loading…' : 'Unavailable'}</dd></div>
        </dl>
      </section>

      <section className="application-details-section">
        <div className="student-section-heading"><BriefcaseBusiness size={15} /><h3>Active leadership appointments ({activeAppointments.length})</h3></div>
        {detail && activeAppointments.length ? <div className="application-details-document-list">
            {activeAppointments.map((appointment) => {
              const scope = appointment.scopeType === 'ACADEMIC_UNIT'
                ? `${appointment.academicUnitType?.toLowerCase() ?? 'academic unit'} · ${appointment.academicUnitName ?? 'Unassigned academic unit'}`
                : appointment.scopeType === 'CAMPUS'
                  ? `Campus · ${appointment.campusName ?? 'Not assigned'}`
                  : 'Whole institution'
              return <div className="application-details-document" key={appointment.id}>
                <span className="application-details-document-copy">
                  <strong>{leadershipPositionLabel(appointment.position)}</strong>
                  <span>{scope}{appointment.acting ? ' · Acting appointment' : ''}</span>
                  <small>{formatDate(appointment.startsOn)} – {formatDate(appointment.endsOn)} · Appointed by {appointment.appointedByName ?? appointment.appointedBy} · {new Date(appointment.appointedAt).toLocaleString()}{appointment.appointmentReference ? ` · Ref ${appointment.appointmentReference}` : ''}</small>
                </span>
                <Badge tone="success">Active</Badge>
              </div>
            })}
        </div> : detail ? <p className="settings-muted-copy">No active leadership appointments are recorded.</p>
          : <p className="settings-muted-copy">{loading ? 'Loading HR details…' : 'HR details are unavailable.'}</p>}
      </section>
    </div>
  </ModalShell>
}

function StaffEditDrawer({ staff, units, accessRoles, referencesReady, referencesLoading, onClose, onSaved }: {
  staff: ApiStaff; units: ApiAcademicUnit[]; accessRoles: ApiStaffAccessRole[]
  referencesReady: boolean; referencesLoading: boolean; onClose: () => void; onSaved: () => void
}) {
  const [saving, setSaving] = useState(false)
  const [roleReason, setRoleReason] = useState('')
  const [selectedUnitId, setSelectedUnitId] = useState(staff.primaryAcademicUnitId ?? '')

  const saveProfile = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const roleNames = form.getAll('roleName').map(String).filter(Boolean)
    const rolesChanged = roleNames.slice().sort().join(',') !== staff.roles.slice().sort().join(',')
    if (rolesChanged && !roleReason.trim()) {
      toast.error('Enter a role change reason when modifying system access roles.')
      return
    }
    setSaving(true)
    try {
      await admissionsApi.updateStaff(staff.id, {
        firstName: String(form.get('firstName')).trim() || undefined,
        lastName: String(form.get('lastName')).trim() || undefined,
        employeeNumber: String(form.get('employeeNumber')).trim() || undefined,
        jobTitle: String(form.get('jobTitle')).trim(),
        department: String(form.get('department')).trim() || undefined,
        employmentType: String(form.get('employmentType')),
        startDate: String(form.get('startDate')) || undefined,
        endDate: String(form.get('endDate')) || undefined,
        phone: String(form.get('phone')).trim() || undefined,
        primaryAcademicUnitId: selectedUnitId || undefined,
        roleNames,
        roleChangeReason: roleReason.trim() || undefined,
      })
      toast.success('Staff profile updated.')
      onSaved()
    } catch (error) {
      toast.error(errorMessage(error, 'Staff profile could not be updated.'))
    } finally {
      setSaving(false)
    }
  }

  return <ModalShell
    variant="drawer"
    className="staff-details-drawer"
    title={`Edit ${staff.firstName} ${staff.lastName}`}
    description={`${staff.employeeNumber} · Update identity, employment details, department, and system access roles.`}
    icon={<Pencil size={20} />}
    onClose={onClose}
    footer={<>
      <Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="edit-staff-drawer-form" loading={saving} disabled={referencesLoading || !referencesReady}>Save changes</Button>
    </>}
  >
    <form id="edit-staff-drawer-form" className="modal-form-grid" onSubmit={(event) => void saveProfile(event)}>
      <div className="modal-form-wide" style={{ borderBottom: '1px solid var(--border)', paddingBottom: 6 }}>
        <strong>Identity &amp; contact</strong>
      </div>
      <label>First name<input name="firstName" defaultValue={staff.firstName} maxLength={80} placeholder="e.g. Grace" required /></label>
      <label>Last name<input name="lastName" defaultValue={staff.lastName} maxLength={80} placeholder="e.g. Namukasa" required /></label>
      <label>Employee number<input name="employeeNumber" defaultValue={staff.employeeNumber} maxLength={30} placeholder="e.g. COM001" required /></label>
      <label>Phone<PhoneNumberInput name="phone" defaultValue={staff.phone ?? ''} /></label>
      <label className="modal-form-wide">Institutional email<input value={staff.email} readOnly disabled /></label>

      <div className="modal-form-wide" style={{ borderBottom: '1px solid var(--border)', paddingBottom: 6, marginTop: 6 }}>
        <strong>Position &amp; employment</strong>
      </div>
      <label>Job title<input name="jobTitle" defaultValue={staff.jobTitle} maxLength={100} placeholder="e.g. Senior Lecturer" required /></label>
      <label>Employment type<select name="employmentType" defaultValue={staff.employmentType}>
        {!['FULL_TIME', 'PART_TIME', 'CONTRACT', 'TEMPORARY', 'ADJUNCT', 'VISITING'].includes(staff.employmentType) && <option value={staff.employmentType}>{staff.employmentType.replace(/_/g, ' ')}</option>}
        <option value="FULL_TIME">Full time</option>
        <option value="PART_TIME">Part time</option>
        <option value="CONTRACT">Contract</option>
        <option value="TEMPORARY">Temporary</option>
        <option value="ADJUNCT">Adjunct</option>
        <option value="VISITING">Visiting</option>
      </select></label>
      <label>School / department<select name="primaryAcademicUnitId" value={selectedUnitId} onChange={(e) => setSelectedUnitId(e.target.value)} disabled={referencesLoading || !referencesReady}>
        <option value="">Not assigned</option>
        {units.map((unit) => <option key={unit.id} value={unit.id}>{unit.type} · {unit.name}</option>)}
      </select></label>
      <label>Department label<input name="department" defaultValue={staff.department ?? ''} maxLength={100} placeholder="e.g. Computing & Informatics" disabled={Boolean(selectedUnitId)} /></label>
      <label>Start date<input name="startDate" type="date" defaultValue={staff.startDate?.slice(0, 10) ?? ''} required /></label>
      <label>End date (optional)<input name="endDate" type="date" defaultValue={staff.endDate?.slice(0, 10) ?? ''} /></label>

      <fieldset className="staff-role-picker modal-form-wide" aria-required="true" style={{ marginTop: 6 }}>
        <legend>System access roles</legend>
        <p>Select one or more roles (permissions are combined across all selected roles). Changing roles requires a reason below.</p>
        {accessRoles.length ? <div className="staff-role-options">{accessRoles.map((role) => <label className="staff-role-option" key={role.name}>
          <input type="checkbox" name="roleName" value={role.name} defaultChecked={staff.roles.includes(role.name)} />
          <span><strong>{role.displayName}</strong><small>{role.name}{role.privileged ? ' · Privileged' : ''}</small></span>
        </label>)}</div> : <p className="staff-role-empty">No roles loaded.</p>}
      </fieldset>
      {staff.roles.filter((roleName) => !accessRoles.some((role) => role.name === roleName)).map((roleName) =>
        <input key={roleName} type="hidden" name="roleName" value={roleName} />)}
      <label className="modal-form-wide">Role change reason<textarea value={roleReason} onChange={(event) => setRoleReason(event.target.value)} maxLength={500} rows={2} placeholder="Required when changing assigned roles (e.g. Promoted to Head of Department)" /></label>
    </form>
  </ModalShell>
}

function StaffProfilePage({ staffId, units, programmes, campuses, accessRoles, courses, periods, referencesReady, referencesLoading, canManage, initialSection, onBack }: {
  staffId: string; units: ApiAcademicUnit[]; programmes: ApiAcademicProgramme[]
  campuses: ApiStaffLeadershipCampus[]; accessRoles: ApiStaffAccessRole[]
  courses: ApiAcademicCourse[]; periods: ApiAcademicPeriod[]; initialSection: StaffProfileTab
  referencesReady: boolean; referencesLoading: boolean; canManage: boolean; onBack: () => void
}) {
  const [detail, setDetail] = useState<ApiStaffDetail | null>(null)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const [section, setSection] = useState<StaffProfileTab>(initialSection)
  const [recordDetail, setRecordDetail] = useState<StaffRecordDetail | null>(null)

  useEffect(() => {
    let active = true
    setLoading(true)
    setLoadError(null)
    void admissionsApi.staffDetail(staffId).then((result) => {
      if (active) setDetail(result)
    }).catch((error) => {
      if (!active) return
      const message = errorMessage(error, 'Staff profile could not be loaded.')
      setLoadError(message)
      toast.error(message)
    })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [staffId, reloadKey])

  if (loading) return <Card className="settings-card staff-profile-skeleton" role="status" aria-label="Loading staff profile" aria-busy="true">
    <div className="profile-page-skeleton">
      <Skeleton className="skeleton-profile-avatar" />
      <div><Skeleton className="skeleton-profile-heading" /><Skeleton className="skeleton-profile-line" /><Skeleton className="skeleton-profile-line" /></div>
    </div>
    <div className="staff-profile-skeleton-grid">{Array.from({ length: 4 }, (_, index) => <div className="staff-profile-skeleton-panel" key={index}>
      <Skeleton className="skeleton-profile-heading" /><Skeleton className="skeleton-profile-line" /><Skeleton className="skeleton-profile-line" />
    </div>)}</div>
  </Card>
  if (loadError) return <Card><p className="application-details-empty">{loadError}</p><Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button></Card>
  if (!detail) return <Card><p className="application-details-empty">Staff profile is unavailable.</p><Button type="button" variant="outline" onClick={onBack}>Back to directory</Button></Card>

  const refresh = () => setReloadKey((key) => key + 1)
  const staff = detail.profile
  const backLabel = initialSection === 'contracts' ? 'Contracts & credentials'
    : initialSection === 'workload' ? 'Workload planning' : 'Staff directory'
  const tabs = [
    { key: 'profile' as const, label: 'Profile', icon: UserRound },
    { key: 'leadership' as const, label: 'Leadership appointments', icon: ShieldCheck },
    { key: 'contracts' as const, label: 'Contracts', icon: FileText },
    { key: 'credentials' as const, label: 'Credentials', icon: Award },
    { key: 'leave' as const, label: 'Leave', icon: CalendarDays },
    { key: 'workload' as const, label: 'Workload', icon: BriefcaseBusiness },
    { key: 'history' as const, label: 'History', icon: History },
  ]

  return <div className="staff-profile-workspace module-workspace">
    <div className="staff-profile-back"><Button type="button" variant="ghost" onClick={onBack}>← {backLabel}</Button></div>
    <Card className="staff-profile-heading">
      <div style={{ display: 'flex', alignItems: 'center', gap: 16, minWidth: 0 }}>
        <img className="table-user-avatar" style={{ width: 58, height: 58, flexShrink: 0 }} src={defaultAvatar} alt={`${staff.firstName} ${staff.lastName}`} />
        <div style={{ minWidth: 0 }}>
          <span className="copyable-id">
            <span className="reference-code">{staff.employeeNumber}</span>
            <button type="button" className="copyable-id-btn" title={`Copy ${staff.employeeNumber}`} aria-label={`Copy ${staff.employeeNumber}`} onClick={() => { void navigator.clipboard.writeText(staff.employeeNumber); toast.success(`Copied ${staff.employeeNumber}`) }}><Copy size={12} /></button>
          </span>
          <h2>{staff.firstName} {staff.lastName}</h2>
          <p>{staff.jobTitle} · {staff.primaryAcademicUnitName ?? staff.department ?? 'No academic unit assigned'}</p>
          <p>{staff.email}{staff.phone ? ` · ${staff.phone}` : ''}</p>
        </div>
      </div>
      <div className="staff-profile-badges">
        <Badge tone={staff.employmentStatus === 'ACTIVE' ? 'success' : 'warning'}>{statusLabel(staff.employmentStatus)}</Badge>
        <Badge tone={staff.accountInvitationStatus === 'ACTIVE' ? 'success' : staff.accountInvitationStatus === 'INVITATION_PENDING' ? 'warning' : 'neutral'}>
          {staff.accountInvitationStatus.replace(/_/g, ' ').toLowerCase()}
        </Badge>
      </div>
    </Card>
    <section className="stats-grid module-kpi-strip" aria-label="Staff profile summary">
      <KpiCard label="Contracts" value={`${detail.contracts.filter((c) => c.status === 'ACTIVE').length}/${detail.contracts.length}`} detail="Active of total contracts" tone="blue" icon={FileText} />
      <KpiCard label="Credentials" value={`${detail.qualifications.filter((q) => q.verificationStatus === 'VERIFIED').length}/${detail.qualifications.length}`} detail="Verified qualifications" tone="teal" icon={Award} />
      <KpiCard label="Leave requests" value={`${detail.leaveRequests.length}`} detail={`${detail.leaveRequests.filter((l) => l.status === 'PENDING').length} pending approval`} tone="amber" icon={CalendarDays} />
      <KpiCard label="Planned workload" value={`${detail.workloadSummary.totalPlannedHours} hrs`} detail={`${detail.workloadSummary.activeCourseOfferingCount} active offerings`} tone="purple" icon={BriefcaseBusiness} />
    </section>
    <nav className="staff-profile-tabs" aria-label="Staff profile sections">
      {tabs.map(({ key, label, icon: Icon }) => <button key={key} type="button" className={section === key ? 'active' : ''} onClick={() => setSection(key)}><Icon size={15} />{label}</button>)}
    </nav>
    {section === 'profile' && <ProfileSection detail={detail} units={units} accessRoles={accessRoles} referencesReady={referencesReady} referencesLoading={referencesLoading} canManage={canManage} onRefresh={refresh} />}
    {section === 'leadership' && <LeadershipSection detail={detail} units={units} programmes={programmes} campuses={campuses} canManage={canManage} onRefresh={refresh} />}
    {section === 'contracts' && <ContractsSection detail={detail} canManage={canManage} onRefresh={refresh} onView={(record) => setRecordDetail(record)} />}
    {section === 'credentials' && <CredentialsSection detail={detail} canManage={canManage} onRefresh={refresh} />}
    {section === 'leave' && <StaffLeaveSection detail={detail} canManage={canManage} onRefresh={refresh} onView={(record) => setRecordDetail(record)} />}
    {section === 'workload' && <WorkloadSection detail={detail} units={units} courses={courses} periods={periods} referencesReady={referencesReady} referencesLoading={referencesLoading} canManage={canManage} onRefresh={refresh} onView={(record) => setRecordDetail(record)} />}
    {section === 'history' && <HistorySection detail={detail} />}
    {recordDetail && <StaffRecordDetailModal record={recordDetail} onClose={() => setRecordDetail(null)} />}
  </div>
}

function ProfileSection({ detail, units, accessRoles, referencesReady, referencesLoading, canManage, onRefresh }: {
  detail: ApiStaffDetail; units: ApiAcademicUnit[]; accessRoles: ApiStaffAccessRole[]
  referencesReady: boolean; referencesLoading: boolean; canManage: boolean; onRefresh: () => void
}) {
  const staff = detail.profile
  const [status, setStatus] = useState<ApiStaffEmploymentStatus>(staff.employmentStatus)
  const [statusReason, setStatusReason] = useState('')
  const [roleReason, setRoleReason] = useState('')
  const [saving, setSaving] = useState(false)
  const [resending, setResending] = useState(false)
  const [profileOpen, setProfileOpen] = useState(false)
  const [statusOpen, setStatusOpen] = useState(false)

  const saveProfile = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSaving(true)
    try {
      await admissionsApi.updateStaff(staff.id, {
        jobTitle: String(form.get('jobTitle')).trim(),
        employmentType: String(form.get('employmentType')),
        phone: String(form.get('phone')).trim() || undefined,
        primaryAcademicUnitId: String(form.get('primaryAcademicUnitId')) || undefined,
        roleNames: form.getAll('roleName').map(String).filter(Boolean),
        roleChangeReason: roleReason.trim() || undefined,
      })
      toast.success('Staff profile updated.')
      setProfileOpen(false)
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Staff profile could not be updated.'))
    } finally {
      setSaving(false)
    }
  }

  const changeStatus = async () => {
    if (!statusReason.trim()) {
      toast.error('A reason is required for staff status changes.')
      return
    }
    setSaving(true)
    try {
      await admissionsApi.changeStaffStatus(staff.id, status, statusReason.trim(),
        status === 'TERMINATED' ? new Date().toISOString().slice(0, 10) : undefined)
      toast.success('Staff employment status updated.')
      setStatusReason('')
      setStatusOpen(false)
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Staff status could not be updated.'))
    } finally {
      setSaving(false)
    }
  }

  const resendInvitation = async () => {
    setResending(true)
    try {
      await admissionsApi.resendStaffInvitation(staff.id)
      toast.success('A new account invitation has been sent.')
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Invitation could not be resent.'))
    } finally {
      setResending(false)
    }
  }

  return <div className="staff-profile-grid">
    <Card>
      <div className="table-card-head"><div><h4>Employment profile</h4><p>Academic affiliation is linked to an existing unit record.</p></div>{canManage&&<Button type="button" onClick={()=>setProfileOpen(true)}>Edit profile & roles</Button>}</div>
      <dl className="staff-facts">
        <div><dt>Employment type</dt><dd>{staff.employmentType.replace(/_/g, ' ').toLowerCase()}</dd></div>
        <div><dt>Start date</dt><dd>{formatDate(staff.startDate)}</dd></div>
        <div><dt>Academic unit</dt><dd>{staff.primaryAcademicUnitName ?? 'Not assigned'}</dd></div>
        <div><dt>Roles</dt><dd>{staff.roles.join(', ') || 'None'}</dd></div>
      </dl>
    </Card>
    <Card>
      <div className="table-card-head"><div><h4>Account access</h4><p>Invitation and activation status for the staff account.</p></div></div>
      <p><strong>{staff.accountInvitationStatus.replace(/_/g, ' ').toLowerCase()}</strong>{staff.emailVerified ? ' · email verified' : ' · email not verified'}</p>
      {!staff.accountActive && staff.accountInvitationStatus === 'INVITATION_PENDING' && canManage &&
        <Button type="button" variant="outline" loading={resending} onClick={() => void resendInvitation()}>Resend invitation</Button>}
    </Card>
    {canManage && <Card>
      <div className="table-card-head"><div><h4>Employment status</h4><p>Current status: {statusLabel(staff.employmentStatus)}. Every change is recorded with its reason.</p></div><Button type="button" variant="outline" onClick={()=>setStatusOpen(true)}>Change status</Button></div>
    </Card>}
    {profileOpen && <StaffEditDrawer
      staff={staff}
      units={units}
      accessRoles={accessRoles}
      referencesReady={referencesReady}
      referencesLoading={referencesLoading}
      onClose={() => setProfileOpen(false)}
      onSaved={() => { setProfileOpen(false); onRefresh() }}
    />}
    {statusOpen&&<Modal title="Change employment status" description="Every status change is recorded with its reason." onClose={()=>setStatusOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setStatusOpen(false)}>Cancel</Button><Button type="button" loading={saving} onClick={()=>void changeStatus()}>Apply status change</Button></>}>
      <div className="modal-form-grid">
        <label>New status<select value={status} onChange={(event)=>setStatus(event.target.value as ApiStaffEmploymentStatus)}><option value="ACTIVE">Active</option><option value="ON_LEAVE">On leave</option><option value="SUSPENDED">Suspended</option><option value="TERMINATED">Terminated</option></select></label>
        <label className="modal-form-wide">Reason<textarea value={statusReason} onChange={(event)=>setStatusReason(event.target.value)} maxLength={1000} rows={3} placeholder="e.g. Approved annual leave or end of fixed-term contract" required/></label>
      </div>
    </Modal>}
  </div>
}

function LeadershipSection({ detail, units, programmes, campuses, canManage, onRefresh }: {
  detail: ApiStaffDetail; units: ApiAcademicUnit[]; programmes: ApiAcademicProgramme[]; campuses: ApiStaffLeadershipCampus[]
  canManage: boolean; onRefresh: () => void
}) {
  const [position, setPosition] = useState<ApiStaffLeadershipPosition>('HEAD_OF_DEPARTMENT')
  const [scopeKind, setScopeKind] = useState<'UNIT'|'PROGRAMME'>('UNIT')
  const [saving, setSaving] = useState(false)
  const [appointmentOpen, setAppointmentOpen] = useState(false)
  const [endingAppointment, setEndingAppointment] = useState<ApiStaffLeadershipAppointment | null>(null)
  const [ending, setEnding] = useState(false)
  const staff = detail.profile
  const usesProgrammeScope = position === 'PROGRAMME_COORDINATOR'
    || ((position === 'EXAMINATION_COORDINATOR' || position === 'TIMETABLE_COORDINATOR') && scopeKind === 'PROGRAMME')
  const academicUnitOptions = units.filter((unit) => position === 'HEAD_OF_DEPARTMENT'
    ? unit.type === 'DEPARTMENT'
    : position === 'EXAMINATION_COORDINATOR' || position === 'TIMETABLE_COORDINATOR'
      ? unit.type === 'DEPARTMENT' || unit.type === 'FACULTY' || unit.type === 'SCHOOL'
      : unit.type === 'FACULTY' || unit.type === 'SCHOOL')

  const createAppointment = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const selectedPosition = String(form.get('position')) as ApiStaffLeadershipPosition
    const campusId = String(form.get('campusId') ?? '')
    const selectedScopeKind = selectedPosition === 'PROGRAMME_COORDINATOR' ? 'PROGRAMME' : scopeKind
    setSaving(true)
    try {
      await admissionsApi.appointStaffLeadership(staff.id, {
        position: selectedPosition,
        startsOn: String(form.get('startsOn')),
        acting: form.get('acting') === 'on',
        appointmentReason: String(form.get('appointmentReason')).trim(),
        appointmentReference: String(form.get('appointmentReference')).trim() || undefined,
        ...(selectedPosition === 'DEAN_OF_STUDENTS'
          ? (campusId ? { campusId } : {})
          : selectedScopeKind === 'PROGRAMME'
            ? { programmeId: String(form.get('programmeId')) }
            : { academicUnitId: String(form.get('academicUnitId')) }),
      })
      toast.success('Leadership appointment recorded. System permissions were not changed.')
      formElement.reset()
      setAppointmentOpen(false)
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Leadership appointment could not be recorded.'))
    } finally {
      setSaving(false)
    }
  }

  const endAppointment = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!endingAppointment) return
    const form = new FormData(event.currentTarget)
    setEnding(true)
    try {
      await admissionsApi.endStaffLeadershipAppointment(staff.id, endingAppointment.id, {
        endsOn: String(form.get('endsOn')),
        reason: String(form.get('reason')).trim(),
      })
      toast.success('Leadership appointment end date recorded.')
      setEndingAppointment(null)
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Leadership appointment could not be ended.'))
    } finally {
      setEnding(false)
    }
  }

  return <div className="staff-profile-grid">
    <Card>
      <div className="table-card-head"><div><h4>Appointment history</h4><p>{(detail.leadershipAppointments ?? []).length} recorded appointments. Past records remain available for audit.</p></div>{canManage&&<Button type="button" onClick={()=>setAppointmentOpen(true)}><Plus size={14}/>Record appointment</Button>}</div>
      {(detail.leadershipAppointments ?? []).length ? <div className="table-responsive"><table className="data-table">
        <thead><tr><th>Office and scope</th><th>Term</th><th>Status</th><th>Recorded by</th><th /></tr></thead>
        <tbody>{(detail.leadershipAppointments ?? []).map((appointment) => {
          const scope = appointment.scopeType === 'ACADEMIC_UNIT'
            ? `${appointment.academicUnitType?.toLowerCase()} · ${appointment.academicUnitName}`
            : appointment.scopeType === 'PROGRAMME' ? `Programme · ${appointment.programmeName}`
            : appointment.scopeType === 'CAMPUS' ? `Campus · ${appointment.campusName}` : 'Whole institution'
          const appointmentStatus = appointment.active ? 'current'
            : appointment.startsOn > new Date().toISOString().slice(0, 10) ? 'scheduled' : 'historical'
          return <tr key={appointment.id}>
            <td><strong>{leadershipPositionLabel(appointment.position)}</strong><small>{scope}{appointment.acting ? ' · Acting' : ''}</small>
              {appointment.appointmentReference && <small>Ref: {appointment.appointmentReference}</small>}</td>
            <td>{formatDate(appointment.startsOn)} – {formatDate(appointment.endsOn)}</td>
            <td><Badge tone={appointment.active ? 'success' : appointmentStatus === 'scheduled' ? 'warning' : 'neutral'}>{appointmentStatus}</Badge>
              {appointment.endReason && <small>End reason: {appointment.endReason}</small>}</td>
            <td>{appointment.appointedByName ?? appointment.appointedBy}<small>{new Date(appointment.appointedAt).toLocaleString()}</small></td>
            <td>{canManage && appointment.active && <Button type="button" size="sm" variant="outline" onClick={() => setEndingAppointment(appointment)}>End appointment</Button>}</td>
          </tr>
        })}</tbody>
      </table></div> : <Empty>No leadership appointments recorded.</Empty>}
    </Card>
    {appointmentOpen&&<Modal title="Record leadership appointment" description="This HR appointment is separate from system access. To open the Dean workspace, also assign the Dean of Faculty / School system role. A Dean appointment must be scoped to a faculty or school, not a department." onClose={()=>setAppointmentOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setAppointmentOpen(false)}>Cancel</Button><Button type="submit" form="record-leadership-appointment" loading={saving}>Record appointment</Button></>}>
      <form id="record-leadership-appointment" className="modal-form-grid" onSubmit={(event)=>void createAppointment(event)}>
        <label>Office<select name="position" value={position} onChange={(event) => setPosition(event.target.value as ApiStaffLeadershipPosition)}>
          <option value="DEAN_OF_FACULTY">Dean of Faculty / School</option>
          <option value="HEAD_OF_DEPARTMENT">Head of Department</option>
          <option value="PROGRAMME_COORDINATOR">Programme Coordinator</option>
          <option value="EXAMINATION_COORDINATOR">Examination Coordinator</option>
          <option value="TIMETABLE_COORDINATOR">Timetable Coordinator</option>
          <option value="DEAN_OF_STUDENTS">Dean of Students</option>
        </select></label>
        {(position === 'EXAMINATION_COORDINATOR' || position === 'TIMETABLE_COORDINATOR') && <label>Coordinator scope<select name="scopeKind" value={scopeKind} onChange={(event) => setScopeKind(event.target.value as 'UNIT'|'PROGRAMME')}>
          <option value="UNIT">Faculty, school, or department</option><option value="PROGRAMME">Programme</option>
        </select></label>}
        {position !== 'DEAN_OF_STUDENTS' && !usesProgrammeScope ? <label>{position === 'HEAD_OF_DEPARTMENT' ? 'Department' : 'Faculty, school, or department'}
          <select key={position} name="academicUnitId" defaultValue="" required>
            <option value="">Select an academic unit</option>
            {academicUnitOptions.map((unit) => <option key={unit.id} value={unit.id}>{unit.code} · {unit.name}</option>)}
          </select>
        </label> : usesProgrammeScope ? <label>Programme
          <select key={position} name="programmeId" defaultValue="" required>
            <option value="">Select a programme</option>
            {programmes.map((programme) => <option key={programme.id} value={programme.id}>{programme.code} · {programme.name}</option>)}
          </select>
        </label> : <label>Appointment scope
          <select name="campusId" defaultValue="">
            <option value="">Whole institution</option>
            {campuses.map((campus) => <option key={campus.id} value={campus.id}>{campus.name}</option>)}
          </select>
        </label>}
        <label>Starts on<input name="startsOn" type="date" defaultValue={new Date().toISOString().slice(0, 10)} required /></label>
        <label>Appointment reference<input name="appointmentReference" maxLength={100} placeholder="Optional letter or minute reference" /></label>
        <label className="modal-form-wide">Appointment reason<textarea name="appointmentReason" rows={2} maxLength={500} placeholder="e.g. Senate appointment for 2026–2028 term" required /></label>
        <label className="modal-form-wide settings-toggle-row"><span><strong>Acting appointment</strong><small>Mark when the appointment is temporary or acting.</small></span><input name="acting" type="checkbox" /></label>
      </form>
    </Modal>}
    {endingAppointment && <Modal title="End leadership appointment"
      description={`Record the end of ${leadershipPositionLabel(endingAppointment.position)}. The history record will be retained.`}
      onClose={() => setEndingAppointment(null)}
      footer={<><Button type="button" variant="ghost" onClick={() => setEndingAppointment(null)}>Cancel</Button>
        <Button type="submit" form="end-leadership-appointment" loading={ending}>Save end date</Button></>}>
      <form id="end-leadership-appointment" className="modal-form-grid" onSubmit={(event) => void endAppointment(event)}>
        <label>Ends on<input name="endsOn" type="date" defaultValue={new Date().toISOString().slice(0, 10)} required /></label>
        <label className="modal-form-wide">Reason<textarea name="reason" rows={3} maxLength={500} placeholder="e.g. End of scheduled term" required /></label>
      </form>
    </Modal>}
  </div>
}

function ContractsSection({ detail, canManage, onRefresh, onView }: {
  detail: ApiStaffDetail; canManage: boolean; onRefresh: () => void; onView: (record: StaffRecordDetail) => void
}) {
  const [saving, setSaving] = useState(false)
  const [contractOpen, setContractOpen] = useState(false)
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSaving(true)
    try {
      await admissionsApi.addStaffContract(detail.profile.id, {
        contractType: String(form.get('contractType')).trim(),
        reference: String(form.get('reference')).trim(),
        startsOn: String(form.get('startsOn')),
        endsOn: String(form.get('endsOn')) || undefined,
        notes: String(form.get('notes')).trim() || undefined,
      })
      toast.success('Contract recorded.')
      setContractOpen(false)
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Contract could not be saved.'))
    } finally {
      setSaving(false)
    }
  }
  const closeContract = async (id: string) => {
    try {
      await admissionsApi.closeStaffContract(id)
      toast.success('Contract closed.')
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Contract could not be closed.'))
    }
  }
  return <div className="staff-profile-grid">
    <Card><div className="table-card-head"><div><h4>Contract history</h4><p>{(detail.contracts ?? []).length} recorded contracts and renewals</p></div>{canManage&&<Button type="button" onClick={()=>setContractOpen(true)}><Plus size={14}/>Record contract</Button>}</div>
      {(detail.contracts ?? []).length ? <div className="table-responsive"><table className="data-table"><thead><tr><th>Contract</th><th>Reference</th><th>Period</th><th>Status</th><th>Actions</th></tr></thead>
        <tbody>{(detail.contracts ?? []).map((contract) => <tr key={contract.id}><td>{contract.contractType}</td><td>{contract.reference}</td><td>{formatDate(contract.startsOn)} – {formatDate(contract.endsOn)}</td><td><Badge tone={contract.status === 'ACTIVE' ? 'success' : 'neutral'}>{contract.status.toLowerCase()}</Badge></td>
            <td><div className="student-row-actions"><TableRowActions actions={[{ label: 'View contract details', icon: Eye, onClick: () => onView({
              title: 'Employment contract', subtitle: `${contract.contractType} · ${contract.reference}`, rows: [
                ['Contract type', contract.contractType], ['Reference', contract.reference],
                ['Starts on', formatDate(contract.startsOn)], ['Ends on', formatDate(contract.endsOn)],
                ['Status', contract.status], ['Notes', canManage ? contract.notes ?? '—' : 'Restricted to staff managers'],
                ['Recorded', new Date(contract.createdAt).toLocaleString()],
              ],
            }) }]} />{canManage && contract.status === 'ACTIVE' && <Button type="button" size="sm" variant="outline" onClick={() => void closeContract(contract.id)}>Close</Button>}</div></td></tr>)}</tbody></table></div> : <Empty>No contracts recorded yet.</Empty>}
    </Card>
    {contractOpen&&<Modal title="Record contract or renewal" description="Keep previous contracts for a complete employment history." onClose={()=>setContractOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setContractOpen(false)}>Cancel</Button><Button type="submit" form="record-staff-contract" loading={saving}>Save contract</Button></>}>
      <form id="record-staff-contract" className="modal-form-grid" onSubmit={(event)=>void submit(event)}>
        <label>Contract type<input name="contractType" maxLength={30} required placeholder="Permanent, fixed-term…"/></label>
        <label>Reference<input name="reference" maxLength={80} placeholder="e.g. HR-CNT-2026-014" required/></label>
        <label>Starts on<input name="startsOn" type="date" required/></label>
        <label>Ends on<input name="endsOn" type="date"/></label>
        <label className="modal-form-wide">Notes<textarea name="notes" rows={2} maxLength={1000} placeholder="Optional renewal terms or probation notes"/></label>
      </form>
    </Modal>}
  </div>
}

function CredentialsSection({ detail, canManage, onRefresh }: { detail: ApiStaffDetail; canManage: boolean; onRefresh: () => void }) {
  const [saving, setSaving] = useState(false)
  const [credentialOpen, setCredentialOpen] = useState(false)
  const [editingCredential, setEditingCredential] = useState<ApiStaffQualification | null>(null)
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSaving(true)
    try {
      const payload = {
        credential: String(form.get('credential')).trim(),
        awardingBody: String(form.get('awardingBody')).trim(),
        credentialReference: String(form.get('credentialReference')).trim() || undefined,
        awardedOn: String(form.get('awardedOn')) || undefined,
        expiresOn: String(form.get('expiresOn')) || undefined,
      }
      if (editingCredential) {
        await admissionsApi.updateStaffQualification(detail.profile.id, editingCredential.id, payload)
        toast.success('Qualification updated.')
      } else {
        await admissionsApi.addStaffQualification(detail.profile.id, payload)
        toast.success('Credential added for verification.')
      }
      setCredentialOpen(false)
      setEditingCredential(null)
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Credential could not be saved.'))
    } finally {
      setSaving(false)
    }
  }
  const decide = async (id: string, status: 'VERIFIED' | 'REJECTED', note: string) => {
    try {
      await admissionsApi.decideStaffQualification(id, status, note)
      toast.success(`Credential ${status.toLowerCase()}.`)
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Credential decision could not be saved.'))
    }
  }
  return <div className="staff-profile-grid">
    <Card><div className="table-card-head"><div><h4>Qualifications and verification</h4><p>{(detail.qualifications ?? []).length} credentials</p></div>{canManage&&<Button type="button" onClick={()=>{setEditingCredential(null);setCredentialOpen(true)}}><Plus size={14}/>Add qualification</Button>}</div>
      {(detail.qualifications ?? []).length ? <div className="table-responsive"><table className="data-table"><thead><tr><th>Credential</th><th>Awarding body</th><th>Validity</th><th>Verification</th><th /></tr></thead><tbody>
        {(detail.qualifications ?? []).map((credential) => <tr key={credential.id}><td><strong>{credential.credential}</strong><small>{credential.credentialReference ?? 'No reference'}</small></td><td>{credential.awardingBody}</td><td>{formatDate(credential.awardedOn)} – {formatDate(credential.expiresOn)}</td><td><Badge tone={credential.verificationStatus === 'VERIFIED' ? 'success' : credential.verificationStatus === 'REJECTED' ? 'danger' : 'warning'}>{credential.verificationStatus.toLowerCase()}</Badge>{credential.verificationNote && <small>{credential.verificationNote}</small>}</td><td>
          {canManage && credential.verificationStatus === 'PENDING' && <TableRowActions actions={[
            { label: 'Edit qualification', icon: Pencil, tone: 'info', onClick: () => { setEditingCredential(credential); setCredentialOpen(true) } },
            { label: 'Verify qualification', icon: Check, tone: 'success', onClick: () => void decide(credential.id, 'VERIFIED', 'Verified by authorized staff') },
            { label: 'Reject qualification', icon: X, tone: 'danger', onClick: () => { void promptInput({ title: 'Reject qualification', label: 'Rejection reason', placeholder: 'e.g. Certificate scan is illegible or expired', confirmText: 'Reject credential', tone: 'danger' }).then((note) => { if (note) void decide(credential.id, 'REJECTED', note) }) } },
          ]} />}
        </td></tr>)}</tbody></table></div> : <Empty>No qualifications recorded yet.</Empty>}
    </Card>
    {credentialOpen&&<Modal title={editingCredential ? 'Edit qualification' : 'Add qualification'} description="Only pending qualifications can be edited; verified records retain their review history." onClose={()=>{setCredentialOpen(false);setEditingCredential(null)}} footer={<><Button type="button" variant="ghost" onClick={()=>{setCredentialOpen(false);setEditingCredential(null)}}>Cancel</Button><Button type="submit" form="staff-qualification-form" loading={saving}>{editingCredential ? 'Save changes' : 'Add credential'}</Button></>}>
      <form id="staff-qualification-form" className="modal-form-grid" onSubmit={(event)=>void submit(event)}>
        <label>Credential<input name="credential" maxLength={150} required placeholder="Degree, license, certificate" defaultValue={editingCredential?.credential ?? ''}/></label>
        <label>Awarding body<input name="awardingBody" maxLength={150} placeholder="e.g. Makerere University" required defaultValue={editingCredential?.awardingBody ?? ''}/></label>
        <label>Credential reference<input name="credentialReference" maxLength={100} placeholder="e.g. CERT-2021-8842" defaultValue={editingCredential?.credentialReference ?? ''}/></label>
        <label>Awarded on<input name="awardedOn" type="date" defaultValue={editingCredential?.awardedOn ?? ''}/></label>
        <label>Expires on<input name="expiresOn" type="date" defaultValue={editingCredential?.expiresOn ?? ''}/></label>
      </form>
    </Modal>}
  </div>
}

function StaffLeaveSection({ detail, canManage, onRefresh, onView }: {
  detail: ApiStaffDetail; canManage: boolean; onRefresh: () => void; onView: (record: StaffRecordDetail) => void
}) {
  const currentYear = new Date().getFullYear()
  const [saving, setSaving] = useState(false)
  const [balanceOpen, setBalanceOpen] = useState(false)
  const [requestOpen, setRequestOpen] = useState(false)
  const [decisionNotes, setDecisionNotes] = useState<Record<string, string>>({})
  const balance = detail.leaveBalances.find((entry) => entry.leaveYear === currentYear)
  const submitBalance = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSaving(true)
    try {
      await admissionsApi.setStaffLeaveBalance(detail.profile.id, {
        leaveYear: currentYear,
        annualAllowanceDays: Number(form.get('annualAllowanceDays')),
        carryOverDays: Number(form.get('carryOverDays')),
      })
      toast.success(`Leave balance updated for ${currentYear}.`)
      setBalanceOpen(false)
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Leave balance could not be updated.'))
    } finally {
      setSaving(false)
    }
  }
  const submitRequest = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSaving(true)
    try {
      await admissionsApi.createStaffLeaveRequest(detail.profile.id, {
        leaveType: String(form.get('leaveType')),
        startsOn: String(form.get('startsOn')),
        endsOn: String(form.get('endsOn')),
        requestedDays: Number(form.get('requestedDays')),
        reason: String(form.get('reason')).trim(),
      })
      toast.success('Leave request submitted for approval.')
      setRequestOpen(false)
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Leave request could not be submitted.'))
    } finally {
      setSaving(false)
    }
  }
  const decide = async (request: ApiStaffLeaveRequest, status: 'APPROVED' | 'REJECTED') => {
    const note = decisionNotes[request.id]?.trim()
    if (!note) {
      toast.error('Enter a decision note before approving or rejecting the request.')
      return
    }
    try {
      await admissionsApi.decideStaffLeaveRequest(request.id, status, note)
      toast.success(`Leave request ${status.toLowerCase()}.`)
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Leave request decision could not be saved.'))
    }
  }
  return <div className="staff-profile-grid">
    <Card><div className="table-card-head"><div><h4>Balance summary</h4><p>Approved leave is deducted from the configured balance.</p></div>{canManage&&<Button type="button" onClick={()=>setBalanceOpen(true)}><Plus size={14}/>{currentYear} balance</Button>}</div>
      {detail.leaveBalances.length ? <div className="table-responsive"><table className="data-table"><thead><tr><th>Year</th><th>Allowance</th><th>Carry-over</th><th>Used</th><th>Available</th></tr></thead><tbody>
        {detail.leaveBalances.map((entry) => <tr key={entry.id}><td>{entry.leaveYear}</td><td>{entry.annualAllowanceDays}</td><td>{entry.carryOverDays}</td><td>{entry.usedDays}</td><td><strong>{entry.availableDays}</strong></td></tr>)}</tbody></table></div> : <Empty>No leave balances configured.</Empty>}
    </Card>
    <Card><div className="table-card-head"><div><h4>Leave request history</h4><p>{detail.leaveRequests.filter((r) => r.status === 'PENDING').length} pending · {detail.leaveRequests.filter((r) => r.status === 'APPROVED').length} approved · {detail.leaveRequests.length} total requests</p></div>{canManage&&<Button type="button" onClick={()=>setRequestOpen(true)}><Plus size={14}/>Submit request</Button>}</div>
      {detail.leaveRequests.length ? <div className="table-responsive"><table className="data-table"><thead><tr><th>Type</th><th>Dates</th><th>Days</th><th>Status</th><th>Decision note</th><th>Actions</th></tr></thead><tbody>
        {detail.leaveRequests.map((request) => <tr key={request.id}><td>{request.leaveType}</td><td>{formatDate(request.startsOn)} – {formatDate(request.endsOn)}</td><td>{request.requestedDays}</td><td><Badge tone={request.status === 'APPROVED' ? 'success' : request.status === 'REJECTED' ? 'danger' : 'warning'}>{request.status.toLowerCase()}</Badge></td><td>{request.decisionNote ?? '—'}</td><td><TableRowActions actions={[{ label: 'View leave request', icon: Eye, onClick: () => onView({
          title: 'Staff leave request', subtitle: `${request.leaveType} · ${request.staffFirstName} ${request.staffLastName}`, rows: [
            ['Leave type', request.leaveType], ['Dates', `${formatDate(request.startsOn)} – ${formatDate(request.endsOn)}`],
            ['Requested days', String(request.requestedDays)], ['Status', request.status],
            ['Reason', canManage ? request.reason : 'Restricted to staff managers'],
            ['Decision note', canManage ? request.decisionNote ?? '—' : 'Restricted to staff managers'],
            ['Requested', new Date(request.requestedAt).toLocaleString()],
            ['Decision recorded', request.decidedAt ? new Date(request.decidedAt).toLocaleString() : '—'],
            ...(canManage ? [['Decided by', request.decidedBy ?? '—'] as [string, string]] : []),
          ],
        }) }]} /></td></tr>)}</tbody></table></div> : <Empty>No leave requests recorded.</Empty>}
    </Card>
    {balanceOpen&&<Modal title={`Set ${currentYear} leave balance`} description="Set annual allowance and eligible carry-over days." onClose={()=>setBalanceOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setBalanceOpen(false)}>Cancel</Button><Button type="submit" form="set-staff-leave-balance" loading={saving}>Save balance</Button></>}>
      <form id="set-staff-leave-balance" className="modal-form-grid" onSubmit={(event)=>void submitBalance(event)}>
        <label>Annual allowance (days)<input name="annualAllowanceDays" type="number" min="0" step="0.5" defaultValue={balance?.annualAllowanceDays??21} required/></label>
        <label>Carry-over (days)<input name="carryOverDays" type="number" min="0" step="0.5" defaultValue={balance?.carryOverDays??0} required/></label>
      </form>
    </Modal>}
    {requestOpen&&<Modal title="Submit leave request" description="Requests are validated for dates, overlap, and configured balance." onClose={()=>setRequestOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setRequestOpen(false)}>Cancel</Button><Button type="submit" form="submit-staff-leave-request" loading={saving}>Submit request</Button></>}>
      <form id="submit-staff-leave-request" className="modal-form-grid" onSubmit={(event)=>void submitRequest(event)}>
        <label>Leave category<select name="leaveType"><option value="ANNUAL">Annual</option><option value="SICK">Sick</option><option value="MATERNITY">Maternity</option><option value="PATERNITY">Paternity</option><option value="COMPASSIONATE">Compassionate</option><option value="OTHER">Other</option></select></label>
        <label>Requested days<input name="requestedDays" type="number" min="0.5" step="0.5" placeholder="e.g. 5" required/></label>
        <label>Starts on<input name="startsOn" type="date" required/></label>
        <label>Ends on<input name="endsOn" type="date" required/></label>
        <label className="modal-form-wide">Reason<textarea name="reason" maxLength={1000} rows={2} placeholder="e.g. Annual family leave" required/></label>
      </form>
    </Modal>}
  </div>
}

function WorkloadSection({ detail, units, courses, periods, referencesReady, referencesLoading, canManage, onRefresh, onView }: {
  detail: ApiStaffDetail; units: ApiAcademicUnit[]; courses: ApiAcademicCourse[]; periods: ApiAcademicPeriod[]
  referencesReady: boolean; referencesLoading: boolean; canManage: boolean; onRefresh: () => void
  onView: (record: StaffRecordDetail) => void
}) {
  const [targetType, setTargetType] = useState<'unit' | 'course'>('unit')
  const [saving, setSaving] = useState(false)
  const [assignmentOpen, setAssignmentOpen] = useState(false)
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSaving(true)
    try {
      await admissionsApi.addStaffWorkload(detail.profile.id, {
        assignmentTitle: String(form.get('assignmentTitle')).trim(),
        ...(targetType === 'unit' ? { academicUnitId: String(form.get('academicUnitId')) } : { courseUnitId: String(form.get('courseUnitId')) }),
        academicPeriodId: String(form.get('academicPeriodId')) || undefined,
        workloadHours: Number(form.get('workloadHours')),
        startsOn: String(form.get('startsOn')),
        endsOn: String(form.get('endsOn')) || undefined,
      })
      toast.success('Workload assignment created.')
      setAssignmentOpen(false)
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Workload assignment could not be created.'))
    } finally {
      setSaving(false)
    }
  }
  const endAssignment = async (id: string) => {
    try {
      await admissionsApi.endStaffWorkload(id)
      toast.success('Workload assignment ended.')
      onRefresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Workload assignment could not be ended.'))
    }
  }
  return <div className="staff-profile-grid">
    <Card><div className="table-card-head"><div><h4>Planned workload</h4><p>{detail.workloadAssignments.filter((assignment) => assignment.active).length} active · {detail.workloadAssignments.filter((assignment) => !assignment.active).length} ended · {detail.workloadAssignments.length} total assignments</p></div>{canManage&&<Button type="button" disabled={!referencesReady||referencesLoading} onClick={()=>setAssignmentOpen(true)}><Plus size={14}/>Plan workload</Button>}</div>
      <div className="staff-workload-summary" aria-label="Workload summary">
        <div><span>Teaching hours</span><strong>{(detail.workloadSummary?.plannedTeachingHours ?? 0)}</strong></div>
        <div><span>Service hours</span><strong>{(detail.workloadSummary?.plannedServiceHours ?? 0)}</strong></div>
        <div><span>Total planned hours</span><strong>{(detail.workloadSummary?.totalPlannedHours ?? 0)}</strong></div>
        <div><span>Active course offerings</span><strong>{(detail.workloadSummary?.activeCourseOfferingCount ?? 0)}</strong></div>
      </div>
      {detail.workloadAssignments.length ? <div className="table-responsive"><table className="data-table"><thead><tr><th>Assignment</th><th>Academic target</th><th>Period</th><th>Hours</th><th>Dates</th><th>Status</th><th>Actions</th></tr></thead><tbody>
        {detail.workloadAssignments.map((assignment) => {
          const academicPeriod = periods.find((period) => period.id === assignment.academicPeriodId)
          return <tr key={assignment.id}><td>{assignment.assignmentTitle}</td><td>{assignment.courseCode ? `${assignment.courseCode} · ${assignment.courseTitle}` : assignment.academicUnitName ?? '—'}</td><td>{academicPeriod?.academicYear ?? '—'}</td><td>{assignment.workloadHours}</td><td>{formatDate(assignment.startsOn)} – {formatDate(assignment.endsOn)}</td><td><Badge tone={assignment.active ? 'success' : 'neutral'}>{assignment.active ? 'active' : 'ended'}</Badge></td><td><div className="student-row-actions"><TableRowActions actions={[{ label: 'View workload details', icon: Eye, onClick: () => onView({
            title: 'Staff workload assignment', subtitle: assignment.assignmentTitle, rows: [
              ['Assignment', assignment.assignmentTitle],
              ['Course unit', assignment.courseCode ? `${assignment.courseCode} · ${assignment.courseTitle}` : '—'],
              ['Academic unit', assignment.academicUnitName ?? '—'],
              ['Academic period', academicPeriod ? `${academicPeriod.academicYear} · ${academicPeriod.semester}` : '—'],
              ['Workload hours', String(assignment.workloadHours)],
              ['Dates', `${formatDate(assignment.startsOn)} – ${formatDate(assignment.endsOn)}`],
              ['Status', assignment.active ? 'Active' : 'Ended'],
              ['Assigned by', assignment.assignedBy],
              ['Recorded', new Date(assignment.createdAt).toLocaleString()],
            ],
          }) }]} />{canManage && assignment.active && <Button type="button" size="sm" variant="outline" onClick={() => void endAssignment(assignment.id)}>End</Button>}</div></td></tr>
        })}</tbody></table></div> : <Empty>No workload assignments planned.</Empty>}
    </Card>
    {assignmentOpen&&<Modal title="Plan workload" description="Choose an existing academic unit or course and period; assignments are linked to those records." onClose={()=>setAssignmentOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setAssignmentOpen(false)}>Cancel</Button><Button type="submit" form="add-staff-workload" loading={saving} disabled={!referencesReady||referencesLoading}>Add assignment</Button></>}>
      <form id="add-staff-workload" className="modal-form-grid" onSubmit={(event)=>void submit(event)}>
        <label>Assignment title<input name="assignmentTitle" maxLength={120} placeholder="e.g. CSC 2101 Data Structures Lecture" required /></label>
        <label>Workload type<select value={targetType} onChange={(event) => setTargetType(event.target.value as 'unit' | 'course')}><option value="unit">Academic unit / service</option><option value="course">Course teaching</option></select></label>
        {targetType === 'unit' ? <label>Academic unit<select name="academicUnitId" required disabled={!referencesReady || referencesLoading}><option value="">Select unit</option>{units.map((unit) => <option key={unit.id} value={unit.id}>{unit.type} · {unit.name}</option>)}</select></label> :
          <label>Course<select name="courseUnitId" required disabled={!referencesReady || referencesLoading}><option value="">Select course</option>{courses.map((course) => <option key={course.id} value={course.id}>{course.code} · {course.title}</option>)}</select></label>}
        <label>Academic period<select name="academicPeriodId" defaultValue="" disabled={!referencesReady || referencesLoading}><option value="">Not period-specific</option>{periods.map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester.replace(/_/g, ' ').toLowerCase()}</option>)}</select></label>
        <label>Hours<input name="workloadHours" type="number" min="0.01" step="0.25" placeholder="e.g. 6" required /></label>
        <label>Starts on<input name="startsOn" type="date" required /></label>
        <label>Ends on<input name="endsOn" type="date" /></label>
      </form>
    </Modal>}
    <Card><div className="table-card-head"><div><h4>Current course-offering assignments</h4><p>{detail.courseAssignments.filter((a) => a.active).length} active · {detail.courseAssignments.length} total course offerings assigned to this staff account</p></div></div>
      {detail.courseAssignments.length ? <div className="table-responsive"><table className="data-table"><thead><tr><th>Course</th><th>Academic period</th><th>Programme</th><th>Cohort</th><th>Status</th></tr></thead><tbody>
        {detail.courseAssignments.map((assignment) => <tr key={assignment.offeringId}><td><strong>{assignment.courseCode}</strong><small>{assignment.courseTitle}</small></td><td>{periods.find((period) => period.id === assignment.academicPeriodId)?.academicYear ?? '—'}</td><td>{maskDatabaseId(assignment.programmeId)}</td><td>{assignment.cohort ?? '—'}</td><td><Badge tone={assignment.active ? 'success' : 'neutral'}>{assignment.active ? 'active' : 'inactive'}</Badge></td></tr>)}</tbody></table></div> : <Empty>No existing course offerings are assigned to this staff account.</Empty>}
    </Card>
  </div>
}

function HistorySection({ detail }: { detail: ApiStaffDetail }) {
  return <div className="staff-profile-grid">
    <Card><div className="table-card-head"><div><h4>Employment status history</h4><p>Reasoned account status transitions.</p></div></div>
      {detail.statusHistory.length ? <ol className="student-status-timeline">{detail.statusHistory.map((entry) => <li key={entry.id}><span className="student-timeline-marker" /><div><strong>{statusLabel(entry.newStatus)}</strong><time>{new Date(entry.changedAt).toLocaleString()}</time><p>{entry.reason}</p></div></li>)}</ol> : <Empty>No employment status history.</Empty>}
    </Card>
    <Card><div className="table-card-head"><div><h4>Role changes</h4><p>Previous and current access roles with change reasons.</p></div></div>
      {detail.roleHistory.length ? <ol className="student-status-timeline">{detail.roleHistory.map((entry) => <li key={entry.id}><span className="student-timeline-marker" /><div><strong>{entry.newRoles.join(', ') || 'No roles'}</strong><time>{new Date(entry.changedAt).toLocaleString()}</time><p>{entry.previousRoles.join(', ') || 'No roles'} → {entry.newRoles.join(', ') || 'No roles'}<br />{entry.reason}</p></div></li>)}</ol> : <Empty>No role changes recorded.</Empty>}
    </Card>
  </div>
}

function LeaveApprovals({ canManage }: { canManage: boolean }) {
  const [requests, setRequests] = useState<ApiStaffLeaveRequest[]>([])
  const [notes, setNotes] = useState<Record<string, string>>({})
  const [search, setSearch] = useState('')
  const [leaveTypeFilter, setLeaveTypeFilter] = useState('')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const [sortKey, setSortKey] = useState('createdAt')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortBy = (key: string) => {
    if (key === sortKey) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key); setSortDirection('ascending') }
    setPage(0)
  }
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState<string | null>(null)
  const [reloadKey, setReloadKey] = useState(0)
  useEffect(() => {
    let active = true
    setLoading(true)
    setLoadError(null)
    void admissionsApi.pendingStaffLeaveRequests()
      .then((pending) => {
        if (!active) return
        setRequests(pending)
      })
      .catch((error) => {
        if (!active) return
        const message = errorMessage(error, 'Pending leave requests could not be loaded.')
        setLoadError(message)
        toast.error(message)
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const decide = async (request: ApiStaffLeaveRequest, status: 'APPROVED' | 'REJECTED') => {
    const note = notes[request.id]?.trim()
    if (!note) {
      toast.error('A decision note is required.')
      return
    }
    try {
      await admissionsApi.decideStaffLeaveRequest(request.id, status, note)
      toast.success(`Leave request ${status.toLowerCase()}.`)
      setReloadKey((key) => key + 1)
    } catch (error) {
      toast.error(errorMessage(error, 'Leave request decision could not be saved.'))
    }
  }

  const filteredRequests = requests.filter((request) => {
    const q = search.trim().toLowerCase()
    const matchesQuery = !q
      || `${request.staffFirstName} ${request.staffLastName}`.toLowerCase().includes(q)
      || request.staffEmployeeNumber.toLowerCase().includes(q)
      || request.reason.toLowerCase().includes(q)
    const matchesType = !leaveTypeFilter || request.leaveType === leaveTypeFilter
    return matchesQuery && matchesType
  })
  const sortedRequests = sortTableRows(filteredRequests, (request) => ({
    createdAt: request.requestedAt, staff: `${request.staffLastName} ${request.staffFirstName}`,
    leaveType: request.leaveType, startsOn: request.startsOn, requestedDays: request.requestedDays,
  } as Record<string, string | number | null | undefined>)[sortKey], sortDirection)
  const pagedRequests = sortedRequests.slice(page * pageSize, page * pageSize + pageSize)

  return <div className="staff-profile-workspace module-workspace staff-hr-workspace">
    {loadError && <div role="alert"><Card><p>{loadError}</p><Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button></Card></div>}
    <Card className="module-table-card student-directory-card staff-hr-table-card"><div className="table-card-head"><div><h4>Leave requests awaiting decision</h4><p>{loading ? <Skeleton className="staff-count-skeleton" /> : `${filteredRequests.length} matching of ${requests.length} requests awaiting a decision`}</p></div></div>
      <div className="staff-filter-row staff-leave-filters">
        <label className="live-field"><span>Search</span><input value={search} onChange={(event) => { setSearch(event.target.value); setPage(0) }} placeholder="Search staff name, employee #, or reason" /></label>
        <label className="live-field"><span>Leave category</span><select value={leaveTypeFilter} onChange={(event) => { setLeaveTypeFilter(event.target.value); setPage(0) }}><option value="">All categories</option><option value="ANNUAL">Annual</option><option value="SICK">Sick</option><option value="MATERNITY">Maternity</option><option value="PATERNITY">Paternity</option><option value="COMPASSIONATE">Compassionate</option><option value="OTHER">Other</option></select></label>
      </div>
      {!canManage && <p className="application-details-empty">You can review requests, but your role cannot approve or reject them.</p>}
      {loading ? <TableSkeleton rows={4} columns={6} label="Loading leave approvals" /> : loadError ? <div className="application-details-empty"><p>{loadError}</p><Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button></div> : pagedRequests.length ? <>
        <div className="table-responsive"><table className="data-table"><thead><tr><SortableTableHeader label="Staff member" sortKey="staff" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Leave" sortKey="leaveType" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Start date" sortKey="startsOn" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Days" sortKey="requestedDays" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Reason</th><th>Decision</th></tr></thead><tbody>
        {pagedRequests.map((request) => {
          return <tr key={request.id}><td><Link to={`/staff/profile/${encodeURIComponent(request.staffAccountId)}`}><strong>{request.staffFirstName} {request.staffLastName}</strong></Link><small>{request.staffEmployeeNumber}</small></td>
            <td>{request.leaveType}</td><td>{formatDate(request.startsOn)} – {formatDate(request.endsOn)}</td><td>{request.requestedDays}</td><td>{request.reason}</td>
            <td>{canManage ? <div className="staff-decision-controls"><input aria-label="Decision note" value={notes[request.id] ?? ''} onChange={(event) => setNotes((current) => ({ ...current, [request.id]: event.target.value }))} placeholder="Decision note" /><TableRowActions actions={[
              { label: 'Approve leave request', icon: Check, tone: 'success', onClick: () => void decide(request, 'APPROVED') },
              { label: 'Reject leave request', icon: X, tone: 'danger', onClick: () => void decide(request, 'REJECTED') },
            ]} /></div> : 'Awaiting decision'}</td>
          </tr>
        })}</tbody></table></div>
        <TablePagination page={page} pageSize={pageSize} total={filteredRequests.length} pageSizeOptions={[10, 25, 50]} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Pending leave pages" />
      </> : !loading && <EmptyState
        title={requests.length ? 'No matching leave requests' : 'No pending leave requests'}
        description={requests.length ? 'Try changing or clearing the search and leave category filters.' : 'There are no leave requests waiting for an HR decision.'}
        icon={CalendarDays}
      />}
    </Card>
  </div>
}

function Modal({ title, description, children, footer, onClose }: {
  title: string; description: string; children: ReactNode; footer: ReactNode; onClose: () => void
}) {
  return <ModalShell title={title} description={description} onClose={onClose} footer={footer}>{children}</ModalShell>
}

function Empty({ children }: { children: ReactNode }) {
  return <p className="application-details-empty">{children}</p>
}

function StaffRecordSubmodule({ section, rows, loading, error, query, page, pageSize, total, onPageChange, onPageSizeChange, onQueryChange, onRetry }: {
  section: 'contracts' | 'workload'
  rows: ApiStaff[]
  loading: boolean
  error: string | null
  query: string
  page: number
  pageSize: number
  total: number
  onPageChange: (page: number) => void
  onPageSizeChange: (size: number) => void
  onQueryChange: (value: string) => void
  onRetry: () => void
}) {
  const contracts = section === 'contracts'
  const title = contracts ? 'Contracts & credentials' : 'Workload planning'
  const action = contracts ? 'Manage records' : 'Plan workload'
  const tab = contracts ? 'contracts' : 'workload'

  return <div className="staff-hr-workspace">
    <Card className="module-table-card student-directory-card staff-hr-table-card">
      <div className="table-card-head">
        <div><h4>Staff records</h4><p>{total} staff members</p></div>
        <ToolbarSearch value={query} onChange={onQueryChange} placeholder="Search name, email, employee #, or title" ariaLabel="Search staff records" />
      </div>
      {loading ? <TableSkeleton rows={5} columns={5} label={`Loading ${title.toLowerCase()}`} /> : error
        ? <div className="application-details-empty"><p>{error}</p><Button type="button" variant="outline" onClick={onRetry}>Retry</Button></div>
        : <div className="table-responsive"><table className="data-table">
          <thead><tr><th>Employee</th><th>Name</th><th>Job title</th><th>School / department</th><th>Action</th></tr></thead>
          <tbody>{rows.length ? rows.map((staff) => <tr key={staff.id}>
            <td className="reference-code">{staff.employeeNumber}</td>
            <td><strong>{staff.firstName} {staff.lastName}</strong><small>{staff.email}</small></td>
            <td>{staff.jobTitle}</td>
            <td>{staff.primaryAcademicUnitName ?? staff.department ?? '—'}</td>
            <td><Link className="staff-record-open-link" to={`/staff/profile/${encodeURIComponent(staff.id)}?tab=${tab}`}>{action}</Link></td>
          </tr>) : <TableEmptyRow colSpan={5} message="No matching staff records found." />}</tbody>
        </table></div>}
      {!loading && !error && <TablePagination page={page} pageSize={pageSize} total={total}
        onPageChange={onPageChange} onPageSizeChange={onPageSizeChange} label={`${title} pages`} />}
    </Card>
  </div>
}

function StaffHrOperationsView({ canManage, canViewPayroll, section, units }: {
  canManage: boolean
  canViewPayroll: boolean
  section: 'payroll' | 'appraisals'
  units: ApiAcademicUnit[]
}) {
  const [runs, setRuns] = useState<ApiPayrollRun[]>([])
  const [payrollPeriods, setPayrollPeriods] = useState<ApiPayrollPeriod[]>([])
  const [payrollTab, setPayrollTab] = useState<PayrollTab>('runs')
  const [staffReviewTab, setStaffReviewTab] = useState<StaffReviewTab>('appraisals')
  const [selectedRunId, setSelectedRunId] = useState('')
  const [items, setItems] = useState<ApiPayrollItem[]>([])
  const [appraisals, setAppraisals] = useState<ApiStaffAppraisal[]>([])
  const [movements, setMovements] = useState<ApiStaffMovementRequest[]>([])
  const [staffDirectory, setStaffDirectory] = useState<ApiStaff[]>([])
  const [reloadKey, setReloadKey] = useState(0)
  const [payrollRunOpen, setPayrollRunOpen] = useState(false)
  const [payslipOpen, setPayslipOpen] = useState(false)
  const [appraisalOpen, setAppraisalOpen] = useState(false)
  const [movementOpen, setMovementOpen] = useState(false)
  const [movementType, setMovementType] = useState<'PROMOTION' | 'TRANSFER'>('PROMOTION')
  const [detailRecord, setDetailRecord] = useState<{ title: string; subtitle: string; rows: Array<[string, string]> } | null>(null)
  const [loadError, setLoadError] = useState('')

  const refresh = () => setReloadKey((k) => k + 1)
  const activeUnits = units.filter((unit) => unit.active)
  const runSorting = useSortedStaffRows(runs, 'payDate', (row, key) => ({
    period: row.periodLabel, payDate: row.payDate, net: row.totalNet, status: row.status,
  } as Record<string, string | number | null | undefined>)[key], 'descending')
  const periodSorting = useSortedStaffRows(payrollPeriods, 'payDate', (row, key) => ({
    period: row.periodLabel, payDate: row.payDate, status: row.status, disbursedAt: row.disbursedAt,
  } as Record<string, string | number | null | undefined>)[key], 'descending')
  const itemSorting = useSortedStaffRows(items, 'staffName', (row, key) => ({
    staffName: row.staffName, staffNumber: row.staffNumber, basicSalary: row.basicSalary,
    allowances: row.allowances, deductions: row.deductions, netPay: row.netPay,
  } as Record<string, string | number | null | undefined>)[key])
  const appraisalSorting = useSortedStaffRows(appraisals, 'createdAt', (row, key) => ({
    createdAt: row.createdAt, staffName: row.staffName, reviewPeriod: row.reviewPeriod,
    score: row.score, rating: row.rating, status: row.status,
  } as Record<string, string | number | null | undefined>)[key], 'descending')
  const movementSorting = useSortedStaffRows(movements, 'createdAt', (row, key) => ({
    createdAt: row.createdAt, staffName: row.staffName, requestType: row.requestType,
    currentRoleOrUnit: row.currentRoleOrUnit, targetRoleOrUnit: row.targetRoleOrUnit, status: row.status,
  } as Record<string, string | number | null | undefined>)[key], 'descending')

  useEffect(() => {
    let active = true
    setLoadError('')
    if (section === 'payroll') {
      setAppraisals([])
      setMovements([])
      if (!canViewPayroll) {
        setRuns([])
        setPayrollPeriods([])
        setItems([])
        setStaffDirectory([])
        setSelectedRunId('')
        return () => { active = false }
      }
      void Promise.all([
        admissionsApi.payrollRuns(),
        admissionsApi.payrollPeriods(),
        canManage ? admissionsApi.staff('', 0, 100).then((page) => page.content) : Promise.resolve([] as ApiStaff[]),
      ]).then(([payrollRuns, periods, staffRows]) => {
        if (!active) return
        setRuns(payrollRuns)
        setPayrollPeriods(periods)
        setStaffDirectory(staffRows)
        setSelectedRunId((current) => current && payrollRuns.some((run) => run.id === current)
          ? current : payrollRuns[0]?.id ?? '')
      }).catch((error: unknown) => {
        if (!active) return
        const message = errorMessage(error, 'Payroll records could not be loaded.')
        setLoadError(message)
        toast.error(message)
      })
    } else {
      setRuns([])
      setPayrollPeriods([])
      setItems([])
      setStaffDirectory([])
      setSelectedRunId('')
      void Promise.all([
        admissionsApi.staffAppraisals(),
        admissionsApi.staffMovements(),
        canManage ? admissionsApi.staff('', 0, 100).then((page) => page.content) : Promise.resolve([] as ApiStaff[]),
      ]).then(([appraisalRows, movementRows, staffRows]) => {
        if (!active) return
        setAppraisals(appraisalRows)
        setMovements(movementRows)
        setStaffDirectory(staffRows)
      }).catch((error: unknown) => {
        if (!active) return
        const message = errorMessage(error, 'Staff review records could not be loaded.')
        setLoadError(message)
        toast.error(message)
      })
    }
    return () => { active = false }
  }, [reloadKey, section, canViewPayroll, canManage])

  const staffFromForm = (form: FormData) => {
    const id = String(form.get('staffAccountId') || '')
    const match = staffDirectory.find((s) => s.accountId === id)
    if (!match) throw new Error('Select a valid staff member from the directory.')
    return { staffName: `${match.firstName} ${match.lastName}`.trim(), staffNumber: match.employeeNumber }
  }

  const createPayrollRun = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      const run = await admissionsApi.createPayrollRun({
        periodLabel: String(form.get('periodLabel')).trim(),
        payDate: String(form.get('payDate')),
        currency: String(form.get('currency')).trim() || 'UGX',
      })
      toast.success(`Payroll run ${run.periodLabel} created.`)
      setSelectedRunId(run.id)
      setPayrollRunOpen(false)
      refresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Could not create payroll run.'))
    }
  }

  const createPayslipItem = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    let picked: { staffName: string; staffNumber: string }
    try {
      picked = staffFromForm(form)
      await admissionsApi.addPayrollItem(selectedRunId, {
        ...picked,
        basicSalary: Number(form.get('basicSalary')),
        allowances: Number(form.get('allowances') || 0),
        deductions: Number(form.get('deductions') || 0),
      })
      toast.success('Payslip item added.')
      setPayslipOpen(false)
      refresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Could not add payslip item.'))
    }
  }

  const createAppraisal = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      const picked = staffFromForm(form)
      await admissionsApi.createStaffAppraisal({
        ...picked,
        reviewPeriod: String(form.get('reviewPeriod')).trim(),
        objectivesSummary: String(form.get('objectivesSummary')).trim(),
        score: Number(form.get('score')),
        rating: String(form.get('rating')).trim(),
      })
      toast.success('Appraisal recorded.')
      setAppraisalOpen(false)
      refresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Could not save appraisal.'))
    }
  }

  const createMovement = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      const requestType = movementType
      const currentAcademicUnit = units.find((unit) => unit.id === String(form.get('currentAcademicUnitId')))
      const targetAcademicUnit = units.find((unit) => unit.id === String(form.get('targetAcademicUnitId')))
      if (requestType === 'TRANSFER' && (!currentAcademicUnit || !targetAcademicUnit)) {
        throw new Error('Select both the current and target academic units.')
      }
      const picked = staffFromForm(form)
      await admissionsApi.createStaffMovement({
        ...picked,
        requestType,
        currentRoleOrUnit: currentAcademicUnit?.name ?? String(form.get('currentRoleOrUnit')).trim(),
        targetRoleOrUnit: targetAcademicUnit?.name ?? String(form.get('targetRoleOrUnit')).trim(),
        reason: String(form.get('reason')).trim(),
      })
      toast.success('Staff movement submitted.')
      setMovementOpen(false)
      refresh()
    } catch (error) {
      toast.error(errorMessage(error, 'Could not submit movement.'))
    }
  }

  useEffect(() => {
    let active = true
    if (section !== 'payroll' || !canViewPayroll || !selectedRunId) {
      setItems([])
      return () => { active = false }
    }
    void admissionsApi.payrollItems(selectedRunId).then((rows) => {
      if (active) setItems(rows)
    }).catch((error: unknown) => {
      if (!active) return
      const message = errorMessage(error, 'Payslip items could not be loaded.')
      setLoadError(message)
      toast.error(message)
    })
    return () => { active = false }
  }, [selectedRunId, reloadKey, section, canViewPayroll])

  return <div className="staff-profile-workspace module-workspace staff-hr-workspace">
    {section === 'payroll' && <>
    <div className="live-module-tabbar staff-payroll-tabbar">
      <nav className="live-module-tabs" role="tablist" aria-label="Payroll sections">
        <button type="button" role="tab" id="staff-payroll-runs-tab" aria-controls="staff-payroll-panel" aria-selected={payrollTab === 'runs'} tabIndex={payrollTab === 'runs' ? 0 : -1} className={payrollTab === 'runs' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setPayrollTab('runs')} onKeyDown={(event) => handlePayrollTabKeyDown(event, payrollTab, setPayrollTab)}><CreditCard size={15} /> Payroll runs ({runs.length})</button>
        <button type="button" role="tab" id="staff-payroll-periods-tab" aria-controls="staff-payroll-panel" aria-selected={payrollTab === 'periods'} tabIndex={payrollTab === 'periods' ? 0 : -1} className={payrollTab === 'periods' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setPayrollTab('periods')} onKeyDown={(event) => handlePayrollTabKeyDown(event, payrollTab, setPayrollTab)}><CalendarDays size={15} /> Periods & disbursement ({payrollPeriods.length})</button>
        <button type="button" role="tab" id="staff-payroll-items-tab" aria-controls="staff-payroll-panel" aria-selected={payrollTab === 'items'} tabIndex={payrollTab === 'items' ? 0 : -1} className={payrollTab === 'items' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setPayrollTab('items')} onKeyDown={(event) => handlePayrollTabKeyDown(event, payrollTab, setPayrollTab)}><ListTree size={15} /> Payslip items {selectedRunId ? `(${items.length})` : ''}</button>
      </nav>
      <Button type="button" size="sm" variant="outline" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
    </div>
    <section id="staff-payroll-panel" role="tabpanel" aria-labelledby={`staff-payroll-${payrollTab}-tab`}>
    {payrollTab === 'runs' && <Card className="module-table-card student-directory-card staff-hr-table-card">
        <div className="table-card-head"><div><h4>Payroll runs ({runs.length})</h4><p>Manage monthly payroll periods, payslip items, and approval status.</p></div>{canManage&&<Button type="button" onClick={()=>setPayrollRunOpen(true)}><Plus size={14}/>Create payroll run</Button>}</div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Period" sortKey="period" activeSortKey={runSorting.sortKey} direction={runSorting.direction} onSort={runSorting.sortBy} /><SortableTableHeader label="Pay date" sortKey="payDate" activeSortKey={runSorting.sortKey} direction={runSorting.direction} onSort={runSorting.sortBy} /><SortableTableHeader label="Net total" sortKey="net" activeSortKey={runSorting.sortKey} direction={runSorting.direction} onSort={runSorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={runSorting.sortKey} direction={runSorting.direction} onSort={runSorting.sortBy} /><th>Action</th></tr></thead>
          <tbody>{runs.length ? runSorting.sorted.map((r) => <tr key={r.id}>
            <td><strong>{r.periodLabel}</strong></td><td>{r.payDate}</td>
            <td>{r.totalNet.toLocaleString()} {r.currency}</td>
            <td><Badge tone={r.status === 'PAID' ? 'success' : r.status === 'APPROVED' ? 'info' : 'warning'}>{r.status}</Badge></td>
            <td><TableRowActions actions={[
              { label: 'View payroll run', icon: Eye, onClick: () => setDetailRecord({ title: 'Payroll run', subtitle: r.periodLabel, rows: [['Period', r.periodLabel], ['Pay date', r.payDate], ['Net total', `${r.totalNet.toLocaleString()} ${r.currency}`], ['Status', r.status]] }) },
              { label: 'View payslip items', icon: ListTree, tone: 'info', onClick: () => { setSelectedRunId(r.id); setPayrollTab('items') } },
              { label: 'Download my payslip PDF', icon: Download, onClick: () => void admissionsApi.downloadMyStaffPayslipPdf(r.id).then((blob) => {
                const url = URL.createObjectURL(blob); const a = document.createElement('a'); a.href = url; a.download = `payslip-${r.periodLabel.replace(/\s+/g, '-')}.pdf`; a.click(); URL.revokeObjectURL(url); toast.success('Payslip PDF downloaded.')
              }).catch((err) => toast.error(err instanceof Error ? err.message : 'No payslip found for your account in this run.')) },
              ...(canManage && r.status === 'DRAFT' ? [{ label: 'Approve payroll run', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.updatePayrollRunStatus(r.id, 'APPROVED').then(() => { toast.success('Payroll approved.'); refresh() }) }] : []),
              ...(canManage && r.status === 'APPROVED' ? [{ label: 'Record payroll settlement', icon: CreditCard, tone: 'success' as const, onClick: () => {
                void promptInput({ title: 'Record payroll settlement', label: 'Payment or bank transfer reference', placeholder: 'e.g. EFT-2026-12-001', confirmText: 'Record settlement' }).then((paymentReference) => {
                  if (!paymentReference) return
                  return admissionsApi.settlePayrollRun(r.id, {
                    paymentReference,
                    idempotencyKey: crypto.randomUUID(),
                    amount: r.totalNet,
                    settlementNote: '',
                  }).then(() => { toast.success('Payroll settlement recorded.'); refresh() })
                    .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not record payroll settlement.'))
                })
              } }] : []),
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={5} message="No payroll runs created yet." />}</tbody>
        </table></div>
      </Card>}
      {payrollTab === 'periods' && <Card className="module-table-card student-directory-card staff-hr-table-card">
        <div className="table-card-head"><div><h4>Payroll periods &amp; disbursement ({payrollPeriods.length})</h4><p>Period lifecycle: draft → calculated → approved → disbursed (bank payment reference recorded on disbursement).</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Period" sortKey="period" activeSortKey={periodSorting.sortKey} direction={periodSorting.direction} onSort={periodSorting.sortBy} /><SortableTableHeader label="Pay date" sortKey="payDate" activeSortKey={periodSorting.sortKey} direction={periodSorting.direction} onSort={periodSorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={periodSorting.sortKey} direction={periodSorting.direction} onSort={periodSorting.sortBy} /><SortableTableHeader label="Disbursement" sortKey="disbursedAt" activeSortKey={periodSorting.sortKey} direction={periodSorting.direction} onSort={periodSorting.sortBy} /><th>Action</th></tr></thead>
          <tbody>{payrollPeriods.length ? periodSorting.sorted.map((period) => <tr key={period.id}>
            <td><strong>{period.periodLabel}</strong><small>{period.periodStart} – {period.periodEnd}</small></td>
            <td>{period.payDate}</td>
            <td><Badge tone={period.status === 'PAID' ? 'success' : period.status === 'APPROVED' ? 'info' : 'warning'}>{period.status}</Badge></td>
            <td>{period.status === 'PAID' ? <><strong>{period.disbursementReference ?? '—'}</strong><small>{period.disbursedAt ? new Date(period.disbursedAt).toLocaleString() : ''}</small></> : 'Not disbursed'}</td>
            <td>{canManage ? <TableRowActions actions={[
              ...(period.status === 'DRAFT' ? [{ label: 'Mark period calculated', icon: Calculator, tone: 'info' as const, onClick: () => void admissionsApi.changePayrollPeriodStatus(period.id, 'CALCULATED').then(() => { toast.success('Payroll period marked as calculated.'); refresh() }).catch((err) => toast.error(err instanceof Error ? err.message : 'Status change failed.')) }] : []),
              ...(period.status === 'CALCULATED' ? [{ label: 'Approve payroll period', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.changePayrollPeriodStatus(period.id, 'APPROVED').then(() => { toast.success('Payroll period approved.'); refresh() }).catch((err) => toast.error(err instanceof Error ? err.message : 'Approval failed.')) }] : []),
              ...(period.status === 'APPROVED' ? [{ label: 'Disburse payroll period', icon: Send, tone: 'success' as const, onClick: () => {
                void promptInput({ title: 'Disburse payroll period', label: 'Bank payment / disbursement reference', placeholder: 'e.g. BANK-DISB-2026-12', confirmText: 'Disburse' }).then((reference) => {
                  if (!reference) return
                  return admissionsApi.disbursePayrollPeriod(period.id, reference).then(() => { toast.success('Payroll period disbursed.'); refresh() }).catch((err) => toast.error(err instanceof Error ? err.message : 'Disbursement failed.'))
                })
              } }] : []),
            ]} /> : '—'}</td>
          </tr>) : <TableEmptyRow colSpan={5} message="No payroll periods have been created." />}</tbody>
        </table></div>
      </Card>}
      {payrollRunOpen&&payrollTab === 'runs'&&<Modal title="Create payroll run" description="Set the payroll period, pay date, and currency." onClose={()=>setPayrollRunOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setPayrollRunOpen(false)}>Cancel</Button><Button type="submit" form="create-payroll-run">Create payroll run</Button></>}>
        <form id="create-payroll-run" className="modal-form-grid" onSubmit={(event)=>void createPayrollRun(event)}>
          <label>Period label<input name="periodLabel" required placeholder="e.g. December 2026"/></label>
          <label>Pay date<input name="payDate" type="date" required/></label>
          <label>Currency<input name="currency" defaultValue="UGX" maxLength={12}/></label>
        </form>
      </Modal>}

      {payrollTab === 'items' && <Card className="module-table-card student-directory-card staff-hr-table-card">
        <div className="table-card-head"><div><h4>Payslip items {selectedRunId ? `(${items.length})` : ''}</h4><p>Add staff earnings and deductions to the selected payroll run.</p></div><div className="staff-payroll-item-actions">
          <label>Payroll run<select value={selectedRunId} onChange={(event) => setSelectedRunId(event.target.value)}><option value="">Select run</option>{runs.map((run) => <option key={run.id} value={run.id}>{run.periodLabel} · {run.status}</option>)}</select></label>
          {canManage&&selectedRunId&&<Button type="button" onClick={()=>setPayslipOpen(true)}><Plus size={14}/>Add payslip item</Button>}
        </div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Staff" sortKey="staffName" activeSortKey={itemSorting.sortKey} direction={itemSorting.direction} onSort={itemSorting.sortBy} /><SortableTableHeader label="Basic" sortKey="basicSalary" activeSortKey={itemSorting.sortKey} direction={itemSorting.direction} onSort={itemSorting.sortBy} /><SortableTableHeader label="Allowances" sortKey="allowances" activeSortKey={itemSorting.sortKey} direction={itemSorting.direction} onSort={itemSorting.sortBy} /><SortableTableHeader label="Deductions" sortKey="deductions" activeSortKey={itemSorting.sortKey} direction={itemSorting.direction} onSort={itemSorting.sortBy} /><SortableTableHeader label="Net pay" sortKey="netPay" activeSortKey={itemSorting.sortKey} direction={itemSorting.direction} onSort={itemSorting.sortBy} /></tr></thead>
          <tbody>{items.length ? itemSorting.sorted.map((i) => <tr key={i.id}>
            <td><strong>{i.staffName}</strong><br /><small>{i.staffNumber}</small></td>
            <td>{i.basicSalary.toLocaleString()}</td><td>{i.allowances.toLocaleString()}</td>
            <td>{i.deductions.toLocaleString()}</td><td><strong>{i.netPay.toLocaleString()}</strong></td>
          </tr>) : <TableEmptyRow colSpan={5} message={selectedRunId ? 'No payslip items in this run.' : 'Select a payroll run.'} />}</tbody>
        </table></div>
      </Card>}
      {payslipOpen&&selectedRunId&&<Modal title="Add payslip item" description="Add earnings and deductions for a staff member in the selected payroll run." onClose={()=>setPayslipOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setPayslipOpen(false)}>Cancel</Button><Button type="submit" form="add-payslip-item">Add payslip item</Button></>}>
        <form id="add-payslip-item" className="modal-form-grid" onSubmit={(event)=>void createPayslipItem(event)}>
          <label className="modal-form-wide">Staff member<select name="staffAccountId" required><option value="">Select staff member</option>{staffDirectory.map((staff)=><option key={staff.accountId} value={staff.accountId}>{staff.employeeNumber} · {staff.firstName} {staff.lastName}</option>)}</select></label>
          <label>Basic salary<input name="basicSalary" type="number" step="0.01" min="0" placeholder="e.g. 2500000" required/></label>
          <label>Allowances<input name="allowances" type="number" step="0.01" min="0" defaultValue="0"/></label>
          <label>Deductions<input name="deductions" type="number" step="0.01" min="0" defaultValue="0"/></label>
        </form>
      </Modal>}
    </section>
    </>}

    {section === 'appraisals' && <>
    <div className="live-module-tabbar staff-review-tabbar">
      <nav className="live-module-tabs" role="tablist" aria-label="Staff performance sections">
        <button type="button" role="tab" id="staff-review-appraisals-tab" aria-controls="staff-review-panel" aria-selected={staffReviewTab === 'appraisals'} tabIndex={staffReviewTab === 'appraisals' ? 0 : -1} className={staffReviewTab === 'appraisals' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setStaffReviewTab('appraisals')} onKeyDown={(event) => handleStaffTabKeyDown(event, staffReviewTab, staffReviewTabs, setStaffReviewTab, 'staff-review')}><ShieldCheck size={15} /> Appraisals ({appraisals.length})</button>
        <button type="button" role="tab" id="staff-review-movements-tab" aria-controls="staff-review-panel" aria-selected={staffReviewTab === 'movements'} tabIndex={staffReviewTab === 'movements' ? 0 : -1} className={staffReviewTab === 'movements' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setStaffReviewTab('movements')} onKeyDown={(event) => handleStaffTabKeyDown(event, staffReviewTab, staffReviewTabs, setStaffReviewTab, 'staff-review')}><UsersRound size={15} /> Promotions & transfers ({movements.length})</button>
      </nav>
      <Button type="button" size="sm" variant="outline" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
    </div>
    <section id="staff-review-panel" role="tabpanel" aria-labelledby={`staff-review-${staffReviewTab}-tab`}>
      {staffReviewTab === 'appraisals' && <Card className="module-table-card student-directory-card staff-hr-table-card">
        <div className="table-card-head"><div><h4>Staff performance appraisals ({appraisals.length})</h4></div>{canManage&&<Button type="button" onClick={()=>setAppraisalOpen(true)}><Plus size={14}/>Record appraisal</Button>}</div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Staff" sortKey="staffName" activeSortKey={appraisalSorting.sortKey} direction={appraisalSorting.direction} onSort={appraisalSorting.sortBy} /><SortableTableHeader label="Period" sortKey="reviewPeriod" activeSortKey={appraisalSorting.sortKey} direction={appraisalSorting.direction} onSort={appraisalSorting.sortBy} /><SortableTableHeader label="Score & Rating" sortKey="score" activeSortKey={appraisalSorting.sortKey} direction={appraisalSorting.direction} onSort={appraisalSorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={appraisalSorting.sortKey} direction={appraisalSorting.direction} onSort={appraisalSorting.sortBy} /><th>Action</th></tr></thead>
          <tbody>{appraisals.length ? appraisalSorting.sorted.map((a) => <tr key={a.id}>
            <td><strong>{a.staffName}</strong> ({a.staffNumber})</td><td>{a.reviewPeriod}</td>
            <td>{a.score}/100 · {a.rating}</td><td><Badge tone={a.status === 'APPROVED' ? 'success' : 'warning'}>{a.status}</Badge></td>
            <td><TableRowActions actions={[
              { label: 'View appraisal', icon: Eye, onClick: () => setDetailRecord({ title: 'Staff appraisal', subtitle: `${a.staffName} (${a.staffNumber})`, rows: [['Staff', `${a.staffName} (${a.staffNumber})`], ['Review period', a.reviewPeriod], ['Objectives', a.objectivesSummary || 'No objectives recorded'], ['Score', `${a.score}/100`], ['Rating', a.rating], ['Reviewer notes', canManage ? a.reviewerNotes ?? '—' : 'Restricted to staff managers'], ['Status', a.status], ['Recorded', new Date(a.createdAt).toLocaleString()]] }) },
              ...(canManage && a.status !== 'APPROVED' ? [{ label: 'Approve appraisal', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.approveStaffAppraisal(a.id).then(() => { toast.success('Appraisal approved.'); refresh() }) }] : []),
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={5} message="No appraisals recorded yet." />}</tbody>
        </table></div>
      </Card>}

      {staffReviewTab === 'movements' && <Card className="module-table-card student-directory-card staff-hr-table-card">
        <div className="table-card-head"><div><h4>Staff promotions & transfers ({movements.length})</h4></div>{canManage&&<Button type="button" onClick={()=>setMovementOpen(true)}><Plus size={14}/>Submit movement</Button>}</div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Staff" sortKey="staffName" activeSortKey={movementSorting.sortKey} direction={movementSorting.direction} onSort={movementSorting.sortBy} /><SortableTableHeader label="Type" sortKey="requestType" activeSortKey={movementSorting.sortKey} direction={movementSorting.direction} onSort={movementSorting.sortBy} /><SortableTableHeader label="From" sortKey="currentRoleOrUnit" activeSortKey={movementSorting.sortKey} direction={movementSorting.direction} onSort={movementSorting.sortBy} /><SortableTableHeader label="To" sortKey="targetRoleOrUnit" activeSortKey={movementSorting.sortKey} direction={movementSorting.direction} onSort={movementSorting.sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={movementSorting.sortKey} direction={movementSorting.direction} onSort={movementSorting.sortBy} /><th>Action</th></tr></thead>
          <tbody>{movements.length ? movementSorting.sorted.map((m) => <tr key={m.id}>
            <td><strong>{m.staffName}</strong> ({m.staffNumber})</td><td>{m.requestType}</td>
            <td>{m.currentRoleOrUnit} → {m.targetRoleOrUnit}</td>
            <td><Badge tone={m.status === 'APPROVED' ? 'success' : m.status === 'REJECTED' ? 'danger' : 'warning'}>{m.status}</Badge></td>
            <td><TableRowActions actions={[
              { label: 'View movement request', icon: Eye, onClick: () => setDetailRecord({ title: `Staff ${m.requestType.toLowerCase()}`, subtitle: `${m.staffName} (${m.staffNumber})`, rows: [['Staff', `${m.staffName} (${m.staffNumber})`], ['Type', m.requestType], ['From', m.currentRoleOrUnit], ['To', m.targetRoleOrUnit], ['Reason', m.reason], ['Status', m.status], ['Decision notes', canManage ? m.decisionNotes ?? '—' : 'Restricted to staff managers'], ['Submitted', new Date(m.createdAt).toLocaleString()]] }) },
              ...(canManage && m.status === 'SUBMITTED' ? [
                { label: 'Approve movement', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.decideStaffMovement(m.id, { status: 'APPROVED', decisionNotes: 'Approved by HR' }).then(() => { toast.success('Approved.'); refresh() }) },
                { label: 'Reject movement', icon: X, tone: 'danger' as const, onClick: () => void admissionsApi.decideStaffMovement(m.id, { status: 'REJECTED', decisionNotes: 'Declined' }).then(() => { toast.success('Rejected.'); refresh() }) },
              ] : []),
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={5} message="No promotion or transfer requests yet." />}</tbody>
        </table></div>
      </Card>}
    </section>
    {appraisalOpen&&<Modal title="Record staff appraisal" description="Capture the staff member's performance review period, rating, and objectives." onClose={()=>setAppraisalOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setAppraisalOpen(false)}>Cancel</Button><Button type="submit" form="record-staff-appraisal">Record appraisal</Button></>}>
      <form id="record-staff-appraisal" className="modal-form-grid" onSubmit={(event)=>void createAppraisal(event)}>
        <label className="modal-form-wide">Staff member<select name="staffAccountId" required><option value="">Select staff member</option>{staffDirectory.map((staff)=><option key={staff.accountId} value={staff.accountId}>{staff.employeeNumber} · {staff.firstName} {staff.lastName}</option>)}</select></label>
        <label>Review period<input name="reviewPeriod" required defaultValue="2026 Annual"/></label>
        <label>Score (0-100)<input name="score" type="number" min="0" max="100" defaultValue="85" required/></label>
        <label>Rating<select name="rating"><option value="EXCEEDS_EXPECTATIONS">Exceeds expectations</option><option value="MEETS_EXPECTATIONS">Meets expectations</option><option value="NEEDS_IMPROVEMENT">Needs improvement</option></select></label>
        <label className="modal-form-wide">Objectives summary<input name="objectivesSummary" required maxLength={1000} placeholder="e.g. Completed syllabus delivery, supervised 4 research projects"/></label>
      </form>
    </Modal>}
    {movementOpen&&<Modal title="Submit staff promotion or transfer" description="Record the staff member, current and target role or unit, and reason for review." onClose={()=>setMovementOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setMovementOpen(false)}>Cancel</Button><Button type="submit" form="submit-staff-movement">Submit movement request</Button></>}>
      <form id="submit-staff-movement" className="modal-form-grid" onSubmit={(event)=>void createMovement(event)}>
        <label className="modal-form-wide">Staff member<select name="staffAccountId" required><option value="">Select staff member</option>{staffDirectory.map((staff)=><option key={staff.accountId} value={staff.accountId}>{staff.employeeNumber} · {staff.firstName} {staff.lastName}</option>)}</select></label>
        <label>Type<select name="requestType" value={movementType} onChange={(event) => setMovementType(event.target.value as 'PROMOTION' | 'TRANSFER')}><option value="PROMOTION">Promotion</option><option value="TRANSFER">Transfer</option></select></label>
        {movementType === 'TRANSFER' ? <>
          <label>Current academic unit<select name="currentAcademicUnitId" required disabled={!activeUnits.length}><option value="">Select unit</option>{activeUnits.map((unit) => <option key={unit.id} value={unit.id}>{unit.type} · {unit.code} · {unit.name}</option>)}</select></label>
          <label>Target academic unit<select name="targetAcademicUnitId" required disabled={!activeUnits.length}><option value="">Select unit</option>{activeUnits.map((unit) => <option key={unit.id} value={unit.id}>{unit.type} · {unit.code} · {unit.name}</option>)}</select></label>
        </> : <>
          <label>Current role<input name="currentRoleOrUnit" placeholder="e.g. Lecturer" required/></label>
          <label>Target role<input name="targetRoleOrUnit" placeholder="e.g. Senior Lecturer" required/></label>
        </>}
        <label className="modal-form-wide">Reason<input name="reason" required maxLength={600} placeholder="e.g. Promoted following annual academic board review"/></label>
      </form>
    </Modal>}
    </>}
    {detailRecord && (
      <Modal
        title={detailRecord.title}
        description={detailRecord.subtitle}
        onClose={() => setDetailRecord(null)}
        footer={<Button type="button" variant="outline" onClick={() => setDetailRecord(null)}>Close</Button>}
      >
        <div className="detail-grid">
          {detailRecord.rows.map(([label, value]) => (
            <div key={label} className="detail-item">
              <span>{label}</span>
              <strong>{value}</strong>
            </div>
          ))}
        </div>
      </Modal>
    )}
  </div>
}
