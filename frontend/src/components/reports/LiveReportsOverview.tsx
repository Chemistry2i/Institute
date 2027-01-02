import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, BarChart3, CalendarClock, Download, FileSpreadsheet, FileText, Play, RefreshCw, RotateCcw, Search, ShieldCheck, Trash2, UsersRound } from 'lucide-react'
import { AnimatePresence } from 'framer-motion'
import { createBrandedPdf } from '../../pdf-branding'
import * as XLSX from 'xlsx'
import toast from 'react-hot-toast'
import { useAppContext } from '../../app-context'
import {
  admissionsApi,
  type ApiAdmissionsSummary,
  type ApiInstitutionReport,
  type ApiNotification,
  type ApiOperationalSummary,
  type ApiPage,
  type ApiReportData,
  type ApiReportDrilldownRecord,
  type ApiReportFilter,
  type ApiReportFormat,
  type ApiReportFrequency,
  type ApiReportOptions,
  type ApiReportSchedule,
  type ApiReportType,
} from '../../admissions-api'
import { downloadCsv, normalizeExportCell } from '../../csv'
import { Badge, Button, Card, EmptyNotice, KpiCard, OverviewSkeleton, TableEmptyRow, TablePagination, TableSkeleton } from '../shared/ui'
import { reportsItems } from '../../data'
import { ModalShell } from '../shared/ModuleWorkspace'

const reportTypes: Array<{ value: ApiReportType; label: string }> = [
  { value: 'FINANCE', label: 'Finance totals' },
  { value: 'ACADEMIC_OUTCOMES', label: 'Academic outcomes' },
  { value: 'REGISTRATION', label: 'Registration' },
  { value: 'ATTENDANCE', label: 'Attendance' },
  { value: 'ADMISSIONS', label: 'Admissions' },
  { value: 'STAFF_WORKLOAD', label: 'Staff and workload' },
  { value: 'LIBRARY_CLEARANCE', label: 'Library and clearance' },
]
const reportTypesBySection: Record<string, ApiReportType[]> = {
  '/reports': reportTypes.map((item) => item.value),
  '/reports/institutional': ['ADMISSIONS'],
  '/reports/academic-performance': ['ACADEMIC_OUTCOMES', 'REGISTRATION', 'ATTENDANCE'],
  '/reports/finance-analytics': ['FINANCE'],
  '/reports/operations': ['STAFF_WORKLOAD', 'LIBRARY_CLEARANCE'],
}
const defaultReportTypeBySection: Record<string, ApiReportType> = {
  '/reports': 'FINANCE',
  '/reports/institutional': 'ADMISSIONS',
  '/reports/academic-performance': 'ACADEMIC_OUTCOMES',
  '/reports/finance-analytics': 'FINANCE',
  '/reports/operations': 'STAFF_WORKLOAD',
}
const emptyReportFilters: ApiReportFilter = {
  academicPeriodId: null,
  programmeId: null,
  currency: null,
  intake: null,
  from: null,
  to: null,
}

const moduleLabels: Record<string, string> = {
  ADMISSIONS: 'Admissions',
  EXAMINATIONS: 'Examinations',
  FINANCE: 'Finance',
  LIBRARY: 'Library',
  HUMAN_RESOURCES: 'Staff & HR',
  ACCOMMODATION: 'Accommodation',
  WELFARE: 'Student welfare',
  COMMUNICATIONS: 'Communications',
}

export function LiveReportsOverview({ path = '/reports' }: { path?: string }) {
  const { can } = useAppContext()
  const activeSection = reportsItems.find((item) => item.href === path) ?? reportsItems[0]
  const availableReportTypes = reportTypesBySection[activeSection.href] ?? reportTypesBySection['/reports']
  const [admissions, setAdmissions] = useState<ApiAdmissionsSummary | null>(null)
  const [operations, setOperations] = useState<ApiOperationalSummary[] | null>(null)
  const [errors, setErrors] = useState<string[]>([])
  const [loading, setLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)
  const [institutional, setInstitutional] = useState<ApiInstitutionReport | null>(null)
  const [notifications, setNotifications] = useState<ApiNotification[]>([])
  const [reportOptions, setReportOptions] = useState<ApiReportOptions | null>(null)
  const [reportOptionsError, setReportOptionsError] = useState('')
  const [reportType, setReportType] = useState<ApiReportType>(() => defaultReportTypeBySection[activeSection.href] ?? 'FINANCE')
  const [reportFilters, setReportFilters] = useState<ApiReportFilter>(emptyReportFilters)
  const [appliedFilters, setAppliedFilters] = useState<ApiReportFilter>(emptyReportFilters)
  const [reportData, setReportData] = useState<ApiReportData | null>(null)
  const [reportLoading, setReportLoading] = useState(true)
  const [reportError, setReportError] = useState('')
  const [reportReload, setReportReload] = useState(0)
  const [schedules, setSchedules] = useState<ApiReportSchedule[]>([])
  const [scheduleError, setScheduleError] = useState('')
  const [scheduleLoading, setScheduleLoading] = useState(true)
  const [scheduleSaving, setScheduleSaving] = useState(false)
  const [scheduleModalOpen, setScheduleModalOpen] = useState(false)
  const [scheduleBusyId, setScheduleBusyId] = useState<string | null>(null)
  const [scheduleSearch, setScheduleSearch] = useState('')
  const [scheduleStatusFilter, setScheduleStatusFilter] = useState('')
  const [schedulePage, setSchedulePage] = useState(0)
  const [schedulePageSize, setSchedulePageSize] = useState(5)
  const [drilldownOpen, setDrilldownOpen] = useState(false)
  const [drilldownCategory, setDrilldownCategory] = useState('')
  const [drilldownQuery, setDrilldownQuery] = useState('')
  const [drilldownPage, setDrilldownPage] = useState(0)
  const [drilldownPageSize, setDrilldownPageSize] = useState(25)
  const [drilldownData, setDrilldownData] = useState<ApiPage<ApiReportDrilldownRecord> | null>(null)
  const [drilldownLoading, setDrilldownLoading] = useState(false)
  const [drilldownError, setDrilldownError] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    setErrors([])
    Promise.allSettled([
      admissionsApi.summary(),
      admissionsApi.operationalSummaries(),
      admissionsApi.institutionalReport(),
      admissionsApi.notifications(),
    ])
      .then(([admissionsResult, operationsResult, institutionalResult, notificationsResult]) => {
        if (!active) return
        const nextErrors: string[] = []
        if (admissionsResult.status === 'fulfilled') setAdmissions(admissionsResult.value)
        else {
          setAdmissions(null)
          nextErrors.push(admissionsResult.reason instanceof Error ? admissionsResult.reason.message : 'Admissions report could not be loaded.')
        }
        if (operationsResult.status === 'fulfilled') setOperations(operationsResult.value)
        else {
          setOperations(null)
          nextErrors.push(operationsResult.reason instanceof Error ? operationsResult.reason.message : 'Operational report could not be loaded.')
        }
        if (institutionalResult.status === 'fulfilled') setInstitutional(institutionalResult.value)
        else nextErrors.push(institutionalResult.reason instanceof Error ? institutionalResult.reason.message : 'Institutional report could not be loaded.')
        if (notificationsResult.status === 'fulfilled') setNotifications(notificationsResult.value)
        else nextErrors.push(notificationsResult.reason instanceof Error ? notificationsResult.reason.message : 'Notifications could not be loaded.')
        setErrors(nextErrors)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [reloadKey])

  useEffect(() => {
    setReportType(defaultReportTypeBySection[activeSection.href] ?? 'FINANCE')
    setReportFilters(emptyReportFilters)
    setAppliedFilters(emptyReportFilters)
    setDrilldownOpen(false)
    setDrilldownCategory('')
    setScheduleModalOpen(false)
  }, [activeSection.href])

  useEffect(() => {
    let active = true
    Promise.allSettled([admissionsApi.reportOptions(), admissionsApi.reportSchedules()])
      .then(([optionsResult, schedulesResult]) => {
        if (!active) return
        if (optionsResult.status === 'fulfilled') {
          setReportOptions(optionsResult.value)
          setReportOptionsError('')
        } else {
          setReportOptionsError(optionsResult.reason instanceof Error
            ? optionsResult.reason.message : 'Report filters could not be loaded.')
        }
        if (schedulesResult.status === 'fulfilled') {
          setSchedules(schedulesResult.value)
          setScheduleError('')
        } else {
          setScheduleError(schedulesResult.reason instanceof Error
            ? schedulesResult.reason.message : 'Scheduled reports could not be loaded.')
        }
        setScheduleLoading(false)
      })
    return () => { active = false }
  }, [reloadKey])

  useEffect(() => {
    let active = true
    setReportLoading(true)
    setReportError('')
    admissionsApi.reportData(reportType, appliedFilters)
      .then((result) => {
        if (active) setReportData(result)
      })
      .catch((error: unknown) => {
        if (active) {
          setReportData(null)
          setReportError(error instanceof Error ? error.message : 'Report could not be loaded.')
        }
      })
      .finally(() => {
        if (active) setReportLoading(false)
      })
    return () => { active = false }
  }, [reportType, appliedFilters, reportReload])

  useEffect(() => {
    if (!drilldownOpen) return
    let active = true
    setDrilldownLoading(true)
    setDrilldownError('')
    admissionsApi.reportDrilldown(reportType, appliedFilters, {
      category: drilldownCategory || undefined,
      query: drilldownQuery || undefined,
      page: drilldownPage,
      size: drilldownPageSize,
    })
      .then((result) => {
        if (active) setDrilldownData(result)
      })
      .catch((error: unknown) => {
        if (active) {
          setDrilldownData(null)
          setDrilldownError(error instanceof Error ? error.message : 'Drill-down records could not be loaded.')
        }
      })
      .finally(() => {
        if (active) setDrilldownLoading(false)
      })
    return () => { active = false }
  }, [drilldownOpen, reportType, appliedFilters, drilldownCategory, drilldownQuery, drilldownPage, drilldownPageSize, reportReload])

  if (!can('reports.view')) return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to institutional reports.</p></Card>

  const totalOperational = operations?.reduce((total, item) => total + item.total, 0) ?? 0
  const totalAttention = operations?.reduce((total, item) => total + item.needsAttention, 0) ?? 0
  const totalApproved = operations?.reduce((total, item) => total + item.approvedOrPublished, 0) ?? 0

  const exportSummary = () => {
    const rows: Array<readonly unknown[]> = [['Admissions stage', '', '']]
    rows.push(...(admissions?.stages.map((item) => [item.stage, item.count, 'Applications']) ?? []))
    rows.push(['Admissions intake', '', ''])
    rows.push(...(admissions?.intakes.map((item) => [item.intake, item.count, 'Applications']) ?? []))
    rows.push(['Operational module', 'Total records', 'Needs attention / approved or published'])
    rows.push(...(operations?.map((item) => [
      moduleLabels[item.module] ?? item.module,
      item.total,
      `${item.needsAttention} / ${item.approvedOrPublished}`,
    ]) ?? []))
    downloadCsv('tims-live-report-summary.csv', ['Category', 'Value', 'Measure'], rows)
    toast.success('Live report summary exported.')
  }

  const createNotification = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      const result = await admissionsApi.createNotification({
        recipient: String(form.get('recipient')).trim(),
        channels: ['EMAIL'],
        subject: String(form.get('subject')).trim(),
        body: String(form.get('body')).trim(),
      })
      setNotifications((current) => [result, ...current])
      event.currentTarget.reset()
      toast.success('Notification queued.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Notification could not be queued.')
    }
  }

  const retryNotification = async (id: string) => {
    try {
      const result = await admissionsApi.retryNotification(id)
      setNotifications((current) => current.map((item) => item.id === id ? result : item))
      toast.success('Notification retry queued.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Notification retry could not be queued.')
    }
  }

  const changeFilter = (key: keyof ApiReportFilter, value: string) => {
    setReportFilters((current) => ({ ...current, [key]: value || null }))
  }

  const applyFilters = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setAppliedFilters({ ...reportFilters })
  }

  const reportFilename = () => `${reportType.toLowerCase().replace(/_/g, '-')}-report`
  const filterDescription = (filters: ApiReportFilter) => {
    const period = reportOptions?.academicPeriods.find((item) => item.id === filters.academicPeriodId)?.label
    const programme = reportOptions?.programmes.find((item) => item.id === filters.programmeId)
    const values = [
      period,
      programme ? `${programme.code} · ${programme.name}` : null,
      filters.currency,
      filters.intake,
      filters.from ? `From ${filters.from}` : null,
      filters.to ? `To ${filters.to}` : null,
    ].filter((value): value is string => Boolean(value))
    return values.length ? values.join(' · ') : 'All matching records'
  }
  const reportMeasureLabel = (data: ApiReportData) => data.type === 'FINANCE'
    ? `Amount (${data.currency})`
    : data.type === 'STAFF_WORKLOAD' ? 'Workload hours' : 'Amount'
  const exportRows = (data: ApiReportData) => [
    ['Institution', data.institutionName],
    ['Report', data.title],
    ['Filters', filterDescription(data.filters)],
    ['Generated', new Date(data.generatedAt).toLocaleString()],
    ['Source records', data.sourceCount],
    ['Reported records', data.reportedCount],
    ...(data.type === 'FINANCE' ? [['Source invoice amount', data.sourceAmountTotal]] : []),
    ...(data.type === 'FINANCE' ? [['Ledger balance', data.ledgerBalance]] : []),
    ...(data.type === 'STAFF_WORKLOAD' ? [['Source workload hours', data.sourceAmountTotal]] : []),
    ...(data.type === 'STAFF_WORKLOAD' ? [['Workload hours total', data.amountTotal]] : []),
    ['Reconciled', data.reconciled ? 'Yes' : 'No'],
    [],
    ['Status / category', 'Records', reportMeasureLabel(data)],
    ...data.rows.map((row) => [row.label, row.count, row.amount ?? 'N/A']),
    ...(data.gradeDistribution.length ? [[], ['Published grade distribution'], ...data.gradeDistribution.map((row) => [row.label, row.count, 'N/A'])] : []),
  ]

  const exportReportCsv = () => {
    if (!reportData) return
    downloadCsv(`${reportFilename()}.csv`, ['Institution / report', 'Value', 'Amount'], exportRows(reportData))
    toast.success('Report exported as CSV.')
  }

  const exportReportXlsx = () => {
    if (!reportData) return
    const workbook = XLSX.utils.book_new()
    const rows = exportRows(reportData).map((row) => row.map((cell) => {
      const normalized = normalizeExportCell(cell)
      return typeof normalized === 'string' && /^[\u0000-\u0020]*[=+\-@]/.test(normalized) ? `'${normalized}` : normalized
    }))
    const sheet = XLSX.utils.aoa_to_sheet(rows)
    XLSX.utils.book_append_sheet(workbook, sheet, 'Report')
    XLSX.writeFile(workbook, `${reportFilename()}.xlsx`)
    toast.success('Report exported as Excel.')
  }

  const exportReportPdf = () => {
    if (!reportData) return
    const { doc, startY, maxY, addBrandedPage, finalize } = createBrandedPdf({
      title: reportData.title,
      subtitle: `Filters: ${filterDescription(reportData.filters)}`,
      institutionName: reportData.institutionName,
    })
    let y = startY
    doc.setFontSize(10)
    const lines = [
      `Generated: ${new Date(reportData.generatedAt).toLocaleString()}`,
      `Source records: ${reportData.sourceCount} · Reported: ${reportData.reportedCount} · Reconciliation: ${reportData.reconciled ? 'Matched' : 'Mismatch'}`,
      ...(reportType === 'FINANCE' ? [`Invoice total: ${reportData.currency} ${reportData.amountTotal}`, `Ledger balance: ${reportData.currency} ${reportData.ledgerBalance}`] : []),
      ...(reportType === 'STAFF_WORKLOAD' ? [`Workload hours: ${reportData.amountTotal} · Source total: ${reportData.sourceAmountTotal}`] : []),
      '',
      `Category                                      Records                 ${reportMeasureLabel(reportData)}`,
      ...reportData.rows.map((row) => `${row.label}                                      ${row.count}                 ${normalizeExportCell(row.amount)}`),
    ]
    for (const line of lines) {
      const wrapped = doc.splitTextToSize(line, 180) as string[]
      if (y + wrapped.length * 6 > maxY) {
        y = addBrandedPage()
      }
      doc.text(wrapped, 14, y)
      y += wrapped.length * 6
    }
    finalize(`${reportFilename()}.pdf`)
    toast.success('Report exported as PDF.')
  }

  const createReportSchedule = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const recipients = String(form.get('recipients') ?? '').split(/[;,\n]/).map((value) => value.trim()).filter(Boolean)
    const startsAtValue = String(form.get('startsAt') ?? '')
    if (!recipients.length || !startsAtValue) {
      toast.error('Enter at least one recipient and the first delivery time.')
      return
    }
    setScheduleSaving(true)
    try {
      const created = await admissionsApi.createReportSchedule({
        reportType,
        filters: appliedFilters,
        recipients,
        frequency: String(form.get('frequency')) as ApiReportFrequency,
        format: String(form.get('format')) as ApiReportFormat,
        startsAt: startsAtValue,
      })
      setSchedules((current) => [...current, created].sort((a, b) => a.nextRunAt.localeCompare(b.nextRunAt)))
      formElement.reset()
      setScheduleError('')
      setScheduleModalOpen(false)
      toast.success('Scheduled report created.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Scheduled report could not be created.')
    } finally {
      setScheduleSaving(false)
    }
  }

  const cancelReportSchedule = async (id: string) => {
    setScheduleBusyId(id)
    try {
      const updated = await admissionsApi.cancelReportSchedule(id)
      setSchedules((current) => current.map((item) => item.id === id ? updated : item))
      toast.success('Scheduled report cancelled.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Scheduled report could not be cancelled.')
    } finally {
      setScheduleBusyId(null)
    }
  }

  const runReportScheduleNow = async (id: string) => {
    setScheduleBusyId(id)
    try {
      const updated = await admissionsApi.runReportScheduleNow(id)
      setSchedules((current) => current.map((item) => item.id === id ? updated : item))
      if (updated.lastError) toast.error(`Delivery failed: ${updated.lastError}`)
      else toast.success('Scheduled report delivered.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Scheduled report run failed.')
    } finally {
      setScheduleBusyId(null)
    }
  }

  const resumeReportSchedule = async (id: string) => {
    setScheduleBusyId(id)
    try {
      const updated = await admissionsApi.resumeReportSchedule(id)
      setSchedules((current) => current.map((item) => item.id === id ? updated : item))
      toast.success('Scheduled report resumed.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Scheduled report could not be resumed.')
    } finally {
      setScheduleBusyId(null)
    }
  }

  const openDrilldown = (category = '') => {
    setDrilldownCategory(category)
    setDrilldownPage(0)
    setDrilldownOpen(true)
  }

  const exportDrilldownCsv = () => {
    if (!drilldownData?.content.length) return
    downloadCsv(
      `${reportFilename()}-drilldown.csv`,
      ['Category', 'Reference', 'Title', 'Details', 'Amount', 'Date'],
      drilldownData.content.map((row) => [
        row.category,
        row.reference,
        row.title,
        row.secondary,
        row.amount ?? '',
        row.occurredAt,
      ]),
    )
    toast.success('Drill-down records exported as CSV.')
  }

  const filteredSchedules = schedules.filter((schedule) => {
    const q = scheduleSearch.trim().toLowerCase()
    const typeText = (reportTypes.find((item) => item.value === schedule.reportType)?.label ?? schedule.reportType).toLowerCase()
    const matchesQuery = !q
      || typeText.includes(q)
      || schedule.recipients.some((recipient) => recipient.toLowerCase().includes(q))
      || (schedule.lastError ?? '').toLowerCase().includes(q)
    const statusKey = !schedule.active
      ? (schedule.lastError ? 'PAUSED' : 'CANCELLED')
      : (schedule.lastError ? 'FAILED' : 'ACTIVE')
    const matchesStatus = !scheduleStatusFilter || statusKey === scheduleStatusFilter
    return matchesQuery && matchesStatus
  })
  const pagedSchedules = filteredSchedules.slice(schedulePage * schedulePageSize, schedulePage * schedulePageSize + schedulePageSize)

  const supportsPeriod = reportType !== 'ADMISSIONS' && reportType !== 'LIBRARY_CLEARANCE'
  const supportsProgramme = ['ACADEMIC_OUTCOMES', 'REGISTRATION', 'ATTENDANCE', 'ADMISSIONS'].includes(reportType)
  const supportsDates = reportType !== 'REGISTRATION'
  const typeLabel = reportTypes.find((item) => item.value === reportType)?.label ?? reportType
  const formatScheduleDate = (value: string) => new Intl.DateTimeFormat(undefined, {
    dateStyle: 'medium',
    timeStyle: 'short',
    timeZone: reportOptions?.institutionTimezone,
  }).format(new Date(value))

  return <>
    <div className="reports-page">
      <div className="reports-page-toolbar">
        <Badge tone="success">Tenant-locked · Live data</Badge>
        <div className="reports-heading-actions">
          {activeSection.href === '/reports' && <Button type="button" variant="outline" exportFormat="csv" disabled={loading || (!admissions && !operations)} onClick={exportSummary}><Download size={14} />Export overview CSV</Button>}
          <Button type="button" variant="outline" onClick={() => setReloadKey((current) => current + 1)}><RefreshCw size={14} />Refresh</Button>
        </div>
      </div>
      <nav className="live-module-tabs reports-module-tabs" aria-label="Reports sections">
        {reportsItems.map(({ label, href, icon: Icon }) => <Link key={href} to={href}
          aria-current={activeSection.href === href ? 'page' : undefined}
          className={activeSection.href === href ? 'live-module-tab active' : 'live-module-tab'}>
          <Icon size={15} />{label}
        </Link>)}
      </nav>

      {activeSection.href === '/reports/institutional' && !loading && institutional && <section className="stats-grid module-kpi-strip reports-section-kpis" aria-label="Institutional performance">
        <KpiCard label="Students" value={`${institutional.students}`} detail={`${institutional.activeStudents} active students`} tone="blue" icon={UsersRound} />
        <KpiCard label="Registered students" value={`${institutional.registeredStudents}`} detail="Current academic registrations" tone="teal" icon={ShieldCheck} />
        <KpiCard label="Applications" value={`${institutional.applications}`} detail="Recorded admissions applications" tone="purple" icon={FileText} />
        <KpiCard label="Published results" value={`${institutional.publishedResults}`} detail="Results available to students" tone="amber" icon={BarChart3} />
      </section>}
      {activeSection.href === '/reports' && !loading && <section className="stats-grid module-kpi-strip reports-section-kpis" aria-label="Live report metrics">
        <KpiCard label="Applications" value={`${admissions?.totalApplications ?? '—'}`} detail="All recorded admission periods" tone="blue" icon={UsersRound} />
        <KpiCard label="Students" value={`${institutional?.students ?? '—'}`} detail={`${institutional?.activeStudents ?? 0} active`} tone="teal" icon={UsersRound} />
        <KpiCard label="Operational records" value={`${totalOperational}`} detail="Across connected record modules" tone="teal" icon={BarChart3} />
        <KpiCard label="Needs attention" value={`${totalAttention}`} detail="Operational records marked for review" tone="amber" icon={ShieldCheck} />
        <KpiCard label="Approved / published" value={`${totalApproved}`} detail="Operational records only" tone="purple" icon={RefreshCw} />
      </section>}

    <section className="reports-workspace" aria-label="Institutional reporting">
      <Card className="reports-builder-card">
        <div className="card-header">
          <div><h2>Report builder</h2><p>Choose filters to review matching totals, reconcile source records, or export the result.</p></div>
          <Badge tone="info">{reportOptions?.institutionName ?? 'Current institution'}</Badge>
        </div>
          <div className="reports-builder-toolbar">
          <label>Report
            <select value={reportType} onChange={(event) => {
              setReportType(event.target.value as ApiReportType)
              setReportFilters(emptyReportFilters)
              setAppliedFilters(emptyReportFilters)
              setDrilldownCategory('')
              setDrilldownPage(0)
            }}>
              {reportTypes.filter((item) => availableReportTypes.includes(item.value)).map((item) => <option value={item.value} key={item.value}>{item.label}</option>)}
            </select>
          </label>
          <div className="toolbar-actions">
            <Button type="button" variant="outline" disabled={!reportData || reportLoading} onClick={() => openDrilldown('')}><Search size={14} />Inspect records</Button>
            <Button type="button" variant="outline" exportFormat="csv" disabled={!reportData || reportLoading} onClick={exportReportCsv} title="Export filtered report as CSV"><Download size={14} />Filtered CSV</Button>
            <Button type="button" variant="outline" exportFormat="excel" disabled={!reportData || reportLoading} onClick={exportReportXlsx} title="Export filtered report as Excel"><FileSpreadsheet size={14} />Filtered XLSX</Button>
            <Button type="button" variant="outline" exportFormat="pdf" disabled={!reportData || reportLoading} onClick={exportReportPdf} title="Export filtered report as PDF"><FileText size={14} />Filtered PDF</Button>
            <Button type="button" variant="outline" disabled={reportLoading} onClick={() => setReportReload((current) => current + 1)}><RefreshCw size={14} />Refresh</Button>
          </div>
        </div>
        <form className="reports-filter-form" onSubmit={applyFilters}>
          {supportsPeriod && <label>Academic period
            <select value={reportFilters.academicPeriodId ?? ''} onChange={(event) => changeFilter('academicPeriodId', event.target.value)}>
              <option value="">All periods</option>
              {reportOptions?.academicPeriods.map((period) => <option value={period.id} key={period.id}>{period.label}{period.active ? ' · Active' : ''}</option>)}
            </select>
          </label>}
          {supportsProgramme && <label>Programme
            <select value={reportFilters.programmeId ?? ''} onChange={(event) => changeFilter('programmeId', event.target.value)}>
              <option value="">All programmes</option>
              {reportOptions?.programmes.map((programme) => <option value={programme.id} key={programme.id}>{programme.code} · {programme.name}</option>)}
            </select>
          </label>}
          {reportType === 'FINANCE' && <label>Currency
            <select value={reportFilters.currency ?? reportOptions?.defaultCurrency ?? ''} onChange={(event) => changeFilter('currency', event.target.value)}>
              {(reportOptions?.currencies ?? []).map((currency) => <option value={currency} key={currency}>{currency}</option>)}
            </select>
          </label>}
          {reportType === 'ADMISSIONS' && <label>Admission period / intake
            <select value={reportFilters.intake ?? ''} onChange={(event) => changeFilter('intake', event.target.value)}>
              <option value="">All admission periods</option>
              {reportOptions?.admissionPeriods.map((intake) => <option value={intake} key={intake}>{intake}</option>)}
            </select>
          </label>}
          {supportsDates && <>
            <label>From<input type="date" value={reportFilters.from ?? ''} onChange={(event) => changeFilter('from', event.target.value)} /></label>
            <label>To<input type="date" value={reportFilters.to ?? ''} onChange={(event) => changeFilter('to', event.target.value)} /></label>
          </>}
          <div className="reports-filter-actions">
            <Button type="submit">Apply filters</Button>
            <Button type="button" variant="ghost" onClick={() => {
              setReportFilters(emptyReportFilters)
              setAppliedFilters(emptyReportFilters)
            }}>Clear</Button>
          </div>
        </form>
        {reportOptionsError && <p className="reports-inline-error" role="alert">{reportOptionsError}</p>}
        <div className="reports-live-status" role="status" aria-live="polite">
          {reportLoading ? `Loading ${typeLabel.toLowerCase()} report…` : reportError ? `Report failed: ${reportError}` : reportData ? `${typeLabel} report refreshed at ${new Date(reportData.generatedAt).toLocaleString()}.` : ''}
        </div>
        {reportLoading ? <OverviewSkeleton label={`Loading ${typeLabel.toLowerCase()} report`} /> : reportError ? (
          <EmptyNotice>Report unavailable: {reportError}</EmptyNotice>
        ) : reportData && <>
          <div className="reports-summary-grid" aria-label="Report reconciliation summary">
            <KpiCard label="Source records" value={String(reportData.sourceCount)} detail="Matching source rows" tone="blue" icon={UsersRound} />
            <KpiCard label="Reported records" value={String(reportData.reportedCount)} detail="Included in this report" tone="teal" icon={BarChart3} />
            {reportType === 'FINANCE' && <KpiCard label="Invoice total" value={`${reportData.currency} ${reportData.amountTotal.toLocaleString()}`} detail="Across the selected invoice states" tone="purple" icon={BarChart3} />}
            {reportType === 'FINANCE' && <KpiCard label="Ledger balance" value={`${reportData.currency} ${reportData.ledgerBalance.toLocaleString()}`} detail="Current balance in this currency" tone="blue" icon={BarChart3} />}
            {reportType === 'STAFF_WORKLOAD' && <KpiCard label="Workload hours" value={reportData.amountTotal.toLocaleString()} detail="Across the filtered assignments" tone="purple" icon={BarChart3} />}
            {reportType === 'ACADEMIC_OUTCOMES' && <>
              <KpiCard label="Passed" value={String(reportData.passed)} detail="Published results" tone="teal" icon={ShieldCheck} />
              <KpiCard label="Failed" value={String(reportData.failed)} detail="Published results" tone="amber" icon={ShieldCheck} />
            </>}
            <KpiCard label="Source reconciliation" value={reportData.reconciled ? 'Matched' : 'Mismatch'} detail={`${reportData.sourceCount} source · ${reportData.reportedCount} reported`} tone={reportData.reconciled ? 'teal' : 'amber'} icon={ShieldCheck} />
          </div>
          {reportType === 'ACADEMIC_OUTCOMES' && <div className="reports-grade-distribution">
            <h3>Published grade distribution</h3>
            {reportData.gradeDistribution.length ? <div className="reports-data-table-wrap"><table className="reports-data-table">
              <caption>Published results grouped by grade</caption>
              <thead><tr><th scope="col">Grade</th><th scope="col">Results</th></tr></thead>
              <tbody>{reportData.gradeDistribution.map((row) => <tr key={row.label}><th scope="row">{row.label}</th><td>{row.count.toLocaleString()}</td></tr>)}</tbody>
              <tfoot><tr><th scope="row">Published total</th><td>{reportData.gradeDistribution.reduce((total, row) => total + row.count, 0).toLocaleString()}</td></tr></tfoot>
            </table></div> : <EmptyNotice>No published grade outcomes match these filters.</EmptyNotice>}
          </div>}
          <div className="reports-data-table-wrap">
            <table className="reports-data-table">
              <caption>{reportData.title} — {reportData.institutionName}</caption>
              <thead><tr><th scope="col">Status / category</th><th scope="col">Records</th>{reportType === 'FINANCE' || reportType === 'STAFF_WORKLOAD' ? <th scope="col">{reportType === 'FINANCE' ? `Amount (${reportData.currency})` : 'Workload hours'}</th> : null}<th scope="col">Drill-down</th></tr></thead>
              <tbody>
                {reportData.rows.map((row) => <tr key={row.label}><th scope="row">{row.label.replace(/_/g, ' ')}</th><td>{row.count.toLocaleString()}</td>{reportType === 'FINANCE' || reportType === 'STAFF_WORKLOAD' ? <td>{row.amount?.toLocaleString() ?? '—'}</td> : null}<td><Button type="button" size="sm" variant="outline" onClick={() => openDrilldown(row.label)}>View {row.count.toLocaleString()}</Button></td></tr>)}
                {!reportData.rows.length && <tr><td colSpan={reportType === 'FINANCE' || reportType === 'STAFF_WORKLOAD' ? 4 : 3}><EmptyNotice>No report records match these filters.</EmptyNotice></td></tr>}
              </tbody>
              <tfoot><tr><th scope="row">Total source records</th><td>{reportData.sourceCount.toLocaleString()}</td>{reportType === 'FINANCE' || reportType === 'STAFF_WORKLOAD' ? <td>{reportData.amountTotal.toLocaleString()}</td> : null}<td><Button type="button" size="sm" variant="ghost" onClick={() => openDrilldown('')}>All records</Button></td></tr></tfoot>
            </table>
          </div>
          {drilldownOpen && <><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search records</span><input value={drilldownQuery} onChange={(event) => { setDrilldownQuery(event.target.value); setDrilldownPage(0) }} placeholder="Search reference, title, or details" /></label>
</div>
<Button type="button" size="sm" variant="outline" exportFormat="csv" disabled={!drilldownData?.content.length} onClick={exportDrilldownCsv}><Download size={13} />Export current page CSV ({drilldownData?.content.length ?? 0})</Button>
</div><div className="live-table-card">
            <div className="table-card-head">
              <div>
                <h4>Record-level drill-down {drilldownCategory ? `· ${drilldownCategory.replace(/_/g, ' ')}` : '· All categories'}</h4>
                <p>{drilldownData ? `${drilldownData.totalElements.toLocaleString()} matching records` : 'Loading matching records…'}</p>
              </div>
              <div className="toolbar-actions">
                {drilldownCategory && <Button type="button" size="sm" variant="ghost" onClick={() => { setDrilldownCategory(''); setDrilldownPage(0) }}>All categories</Button>}
                
                <Button type="button" size="sm" variant="ghost" onClick={() => setDrilldownOpen(false)}>Close</Button>
              </div>
            </div>
            {drilldownLoading ? <TableSkeleton rows={4} columns={6} label="Loading drill-down records" /> : drilldownError ? <p className="reports-inline-error" role="alert">{drilldownError}</p> :
              <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Category</th><th>Reference</th><th>Title</th><th>Details</th><th>Amount / score</th><th>Date</th></tr></thead><tbody>
                {drilldownData?.content.length ? drilldownData.content.map((record) => <tr key={record.id}>
                  <td><Badge tone="neutral">{record.category.replace(/_/g, ' ').toLowerCase()}</Badge></td>
                  <td className="reference-code">{record.reference}</td>
                  <td>{record.title}</td>
                  <td>{record.secondary || '—'}</td>
                  <td>{record.amount != null ? record.amount.toLocaleString() : '—'}</td>
                  <td>{record.occurredAt || '—'}</td>
                </tr>) : <TableEmptyRow colSpan={6} message="No records match this drill-down filter." />}
              </tbody></table></div>}
            {drilldownData && drilldownData.totalElements > 0 && <TablePagination page={drilldownPage} pageSize={drilldownPageSize} total={drilldownData.totalElements} pageSizeOptions={[10, 25, 50, 100]} onPageChange={setDrilldownPage} onPageSizeChange={(size) => { setDrilldownPageSize(size); setDrilldownPage(0) }} label="Drill-down pages" />}
          </div></>}
        </>}
      </Card>

      <div className="reports-schedule-grid">
        <Card className="reports-schedule-card">
          <div className="card-header"><div><h2>Schedule delivery</h2><p>Email this report and its active filters on a recurring schedule.</p></div><CalendarClock size={18} className="header-icon" /></div>
          <div className="reports-schedule-launch">
            <div className="reports-schedule-summary"><strong>{typeLabel} report</strong><span>{filterDescription(appliedFilters)}</span></div>
            <Button type="button" disabled={scheduleSaving || !reportData} onClick={() => setScheduleModalOpen(true)}><CalendarClock size={14} />Create schedule</Button>
            {!reportData && <small>Generate a report before scheduling its delivery.</small>}
          </div>
        </Card>
        <div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search schedules</span><input value={scheduleSearch} onChange={(event) => { setScheduleSearch(event.target.value); setSchedulePage(0) }} placeholder="Search report type, recipient, or error" /></label>
<label className="live-field"><span>Delivery state</span><select value={scheduleStatusFilter} onChange={(event) => { setScheduleStatusFilter(event.target.value); setSchedulePage(0) }}><option value="">All states</option><option value="ACTIVE">Active</option><option value="FAILED">Active (retrying after error)</option><option value="PAUSED">Paused (error)</option><option value="CANCELLED">Cancelled</option></select></label>
</div>
</div>
<Card className="reports-schedule-card">
          <div className="card-header"><div><h2>Scheduled reports</h2><p>{filteredSchedules.length} matching of {schedules.length} schedules ({schedules.filter((item) => item.active).length} active) · Institution timezone: {reportOptions?.institutionTimezone ?? '—'}</p></div><Button type="button" variant="outline" size="sm" onClick={() => setReloadKey((current) => current + 1)}><RefreshCw size={13} />Refresh</Button></div>
          {scheduleError && <p className="reports-inline-error" role="alert">{scheduleError}</p>}
          {scheduleLoading ? <OverviewSkeleton label="Loading scheduled reports" /> : pagedSchedules.length ? <>
            {pagedSchedules.map((schedule) => <div className="reports-schedule-row" key={schedule.id}>
              <div>
                <strong>{reportTypes.find((item) => item.value === schedule.reportType)?.label ?? schedule.reportType}</strong>{' '}
                <Badge tone={!schedule.active ? (schedule.lastError ? 'warning' : 'neutral') : schedule.lastError ? 'danger' : schedule.lastRunAt ? 'success' : 'info'}>
                  {!schedule.active ? (schedule.lastError ? 'Paused' : 'Cancelled') : schedule.lastError ? 'Retrying' : schedule.lastRunAt ? 'Delivered' : 'Scheduled'}
                </Badge>
                <small>{schedule.frequency.toLowerCase()} · {schedule.format} · {filterDescription(schedule.filters)}</small>
                <small>{schedule.recipients.join(', ')}</small>
                <small>Next: {formatScheduleDate(schedule.nextRunAt)} {schedule.lastRunAt ? `· Last sent ${formatScheduleDate(schedule.lastRunAt)}` : '· Not yet delivered'}</small>
                {schedule.lastError && <small className="reports-inline-error">Last error: {schedule.lastError}</small>}
              </div>
              <div className="toolbar-actions">
                <Button type="button" size="sm" variant="outline" disabled={scheduleBusyId === schedule.id} onClick={() => void runReportScheduleNow(schedule.id)}><Play size={13} />{schedule.lastError ? 'Retry now' : 'Run now'}</Button>
                {schedule.active ? <Button type="button" size="sm" variant="outline" disabled={scheduleBusyId === schedule.id} onClick={() => void cancelReportSchedule(schedule.id)} aria-label={`Cancel ${schedule.reportType.toLowerCase().replace(/_/g, ' ')} report schedule`}><Trash2 size={13} />Cancel</Button> : <Button type="button" size="sm" variant="outline" disabled={scheduleBusyId === schedule.id} onClick={() => void resumeReportSchedule(schedule.id)}><RotateCcw size={13} />Resume</Button>}
              </div>
            </div>)}
            <TablePagination page={schedulePage} pageSize={schedulePageSize} total={filteredSchedules.length} pageSizeOptions={[5, 10, 25]} onPageChange={setSchedulePage} onPageSizeChange={(size) => { setSchedulePageSize(size); setSchedulePage(0) }} label="Scheduled report pages" />
          </> : <EmptyNotice>{schedules.length ? 'No scheduled reports match the current filter.' : 'Create a schedule to email a filtered CSV or PDF report.'}</EmptyNotice>}
        </Card>
      </div>
    </section>

    <AnimatePresence>
      {scheduleModalOpen && <ModalShell className="reports-schedule-modal" title="Schedule report delivery"
        description="Set the recipients, delivery frequency, attachment format, and first delivery time."
        icon={<CalendarClock size={20} />}
        onClose={() => { if (!scheduleSaving) setScheduleModalOpen(false) }}
        footer={<>
          <Button type="button" variant="ghost" disabled={scheduleSaving} onClick={() => setScheduleModalOpen(false)}>Cancel</Button>
          <Button type="submit" form="create-report-schedule" loading={scheduleSaving} disabled={!reportData || scheduleSaving}>
            <CalendarClock size={14} />Schedule report
          </Button>
        </>}>
        <form id="create-report-schedule" className="reports-schedule-form" onSubmit={(event) => void createReportSchedule(event)}>
          <div className="reports-schedule-modal-summary">
            <strong>{typeLabel} report</strong>
            <span>{filterDescription(appliedFilters)}</span>
          </div>
          <div className="live-form-grid reports-schedule-modal-fields">
            <label className="live-field"><span>Recipient emails</span><input name="recipients" type="text" placeholder="person@example.edu, team@example.edu" required /></label>
            <label className="live-field"><span>Frequency</span><select name="frequency" defaultValue="WEEKLY"><option value="DAILY">Daily</option><option value="WEEKLY">Weekly</option><option value="MONTHLY">Monthly</option></select></label>
            <label className="live-field"><span>Attachment format</span><select name="format" defaultValue="CSV"><option value="CSV">CSV</option><option value="PDF">PDF</option></select></label>
            <label className="live-field"><span>First delivery (institution time)</span><input name="startsAt" type="datetime-local" required /></label>
          </div>
          <p className="reports-schedule-modal-hint">Separate recipients with commas or semicolons. The current report filters will be saved with this schedule.</p>
        </form>
      </ModalShell>}
    </AnimatePresence>

    {activeSection.href === '/reports' && errors.length > 0 && <Card className="permission-empty" role="alert"><h2>Some report sources are unavailable</h2><ul>{errors.map((error) => <li key={error}>{error}</li>)}</ul><Button type="button" variant="outline" onClick={() => setReloadKey((current) => current + 1)}>Retry reports</Button></Card>}

    {activeSection.href === '/reports' && (loading ? <OverviewSkeleton label="Loading live reports overview" /> : <>
      <div className="live-report-grid">
        <Card className="admissions-report-card">
          <div className="card-header"><div><h2>Admissions by stage</h2><p>All recorded applications</p></div><Link to="/admissions/reports" className="live-report-link">Details <ArrowRight size={13} /></Link></div>
          {admissions?.stages.length ? admissions.stages.map((item) => <div className="admissions-report-row" key={item.stage}><div><strong>{item.stage.replace(/_/g, ' ')}</strong><span>{item.count}</span></div><div className="admissions-capacity-track"><span style={{ width: `${admissions.totalApplications ? item.count / admissions.totalApplications * 100 : 0}%` }} /></div></div>) : <EmptyNotice>No admissions data is available.</EmptyNotice>}
        </Card>
        <Card className="admissions-report-card">
          <div className="card-header"><div><h2>Operational records by module</h2><p>Generic workflow record counts, not full module KPIs</p></div></div>
          {operations?.length ? operations.map((item) => <div className="live-report-operation-row" key={item.module}><div><strong>{moduleLabels[item.module] ?? item.module}</strong><small>{item.needsAttention} need attention · {item.approvedOrPublished} approved/published</small></div><strong>{item.total}</strong></div>) : <EmptyNotice>No operational records are available.</EmptyNotice>}
        </Card>
      </div>

      <Card className="live-report-notice"><ShieldCheck size={17} /><span>The report builder provides tenant-scoped filters, source reconciliation, and CSV, XLSX, and PDF exports. Recurring deliveries can be sent as CSV or PDF attachments.</span></Card>

      {institutional && <section className="stats-grid module-kpi-strip" aria-label="Institutional report metrics">
        <KpiCard label="Invoices" value={`${institutional.invoices}`} detail="Posted and draft invoices" tone="blue" icon={BarChart3} />
        <KpiCard label="Overdue loans" value={`${institutional.overdueLoans}`} detail="Not returned after due date" tone="amber" icon={ShieldCheck} />
        <KpiCard label="Queued notifications" value={`${institutional.queuedNotifications}`} detail="Awaiting delivery" tone="purple" icon={RefreshCw} />
        <KpiCard label="Failed notifications" value={`${institutional.failedNotifications}`} detail="Available for retry" tone="amber" icon={ShieldCheck} />
      </section>}

      {can('communications.write') && <Card className="admissions-report-card">
        <div className="card-header"><div><h2>Queue notification</h2><p>Persist a notification and expose delivery state.</p></div></div>
        <form className="identity-fields" onSubmit={(event) => void createNotification(event)}>
          <label>Recipient<input name="recipient" type="email" maxLength={180} required /></label>
          <label>Subject<input name="subject" maxLength={150} required /></label>
          <label>Message<textarea name="body" maxLength={4000} rows={4} required /></label>
          <div><Button type="submit">Queue notification</Button></div>
        </form>
      </Card>}

      {can('communications.read') && <Card className="admissions-report-card">
        <div className="card-header"><div><h2>Notification delivery</h2><p>{notifications.length} recorded notifications</p></div></div>
        {notifications.length ? notifications.map((notification) => <div className="live-report-operation-row" key={notification.id}>
          <div><strong>{notification.subject}</strong><small>{notification.recipient} · {notification.status.toLowerCase()}
          {notification.lastError ? ` · ${notification.lastError}` : ''}</small></div>
          {notification.status === 'FAILED' && can('communications.write') && <Button type="button" size="sm" variant="outline" onClick={() => void retryNotification(notification.id)}>Retry</Button>}
        </div>) : <EmptyNotice>No notifications have been queued.</EmptyNotice>}
      </Card>}
    </>)}

    {activeSection.href === '/reports' && !loading && !admissions && !operations && <Card className="permission-empty"><h2>No live report data</h2><p>Both report sources failed. Retry after the backend is available.</p><Button type="button" variant="outline" onClick={() => setReloadKey((current) => current + 1)}>Retry</Button></Card>}
    </div>
  </>
}
