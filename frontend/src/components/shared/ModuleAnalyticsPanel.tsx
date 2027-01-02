import { useEffect, useState, type FormEvent } from 'react'
import { BarChart3, RefreshCw, ShieldCheck, UsersRound } from 'lucide-react'
import { admissionsApi, type ApiReportData, type ApiReportFilter, type ApiReportOptions, type ApiReportType } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import type { Permission } from '../../data'
import { Badge, Button, Card, EmptyNotice, ErrorState, KpiCard, OverviewSkeleton } from './ui'

const emptyFilters: ApiReportFilter = {
  academicPeriodId: null,
  programmeId: null,
  currency: null,
  intake: null,
  from: null,
  to: null,
}

const reportLabels: Record<ApiReportType, string> = {
  FINANCE: 'Finance',
  ACADEMIC_OUTCOMES: 'Academic outcomes',
  REGISTRATION: 'Registration',
  ATTENDANCE: 'Attendance',
  ADMISSIONS: 'Admissions',
  STAFF_WORKLOAD: 'Staff and workload',
  LIBRARY_CLEARANCE: 'Library and clearance',
}

export function ModuleAnalyticsPanel({ reportType, requiredPermission }: {
  reportType: ApiReportType
  requiredPermission?: Permission
}) {
  const { can } = useAppContext()
  const canView = can('reports.view') && (!requiredPermission || can(requiredPermission))
  const [options, setOptions] = useState<ApiReportOptions | null>(null)
  const [filters, setFilters] = useState<ApiReportFilter>(emptyFilters)
  const [appliedFilters, setAppliedFilters] = useState<ApiReportFilter>(emptyFilters)
  const [data, setData] = useState<ApiReportData | null>(null)
  const [optionsError, setOptionsError] = useState('')
  const [reportError, setReportError] = useState('')
  const [optionsLoading, setOptionsLoading] = useState(true)
  const [reportLoading, setReportLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)
  const typeLabel = reportLabels[reportType]
  const supportsAcademicScope = ['ACADEMIC_OUTCOMES', 'REGISTRATION', 'ATTENDANCE', 'STAFF_WORKLOAD'].includes(reportType)
  const supportsProgramme = ['ACADEMIC_OUTCOMES', 'REGISTRATION', 'ATTENDANCE', 'ADMISSIONS'].includes(reportType)
  const supportsDates = ['FINANCE', 'ACADEMIC_OUTCOMES', 'ATTENDANCE', 'ADMISSIONS', 'STAFF_WORKLOAD', 'LIBRARY_CLEARANCE'].includes(reportType)

  useEffect(() => {
    let active = true
    if (!canView) {
      setOptionsLoading(false)
      setReportLoading(false)
      setOptions(null)
      setData(null)
      setOptionsError('')
      setReportError('')
      return () => { active = false }
    }
    setOptionsLoading(true)
    setOptionsError('')
    void admissionsApi.reportOptions()
      .then((result) => { if (active) setOptions(result) })
      .catch((reason: unknown) => {
        if (active) setOptionsError(reason instanceof Error ? reason.message : 'Analytics filters could not be loaded.')
      })
      .finally(() => { if (active) setOptionsLoading(false) })
    return () => { active = false }
  }, [canView, reloadKey])

  useEffect(() => {
    let active = true
    if (!canView) return () => { active = false }
    setReportLoading(true)
    setReportError('')
    void admissionsApi.reportData(reportType, appliedFilters)
      .then((result) => { if (active) setData(result) })
      .catch((reason: unknown) => {
        if (active) {
          setData(null)
          setReportError(reason instanceof Error ? reason.message : `${typeLabel} analytics could not be loaded.`)
        }
      })
      .finally(() => { if (active) setReportLoading(false) })
    return () => { active = false }
  }, [appliedFilters, canView, reloadKey, reportType, typeLabel])

  if (!canView) return null

  const changeFilter = (key: keyof ApiReportFilter, value: string) => {
    setFilters((current) => ({ ...current, [key]: value || null }))
  }
  const applyFilters = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setAppliedFilters({ ...filters })
  }
  const clearFilters = () => {
    setFilters(emptyFilters)
    setAppliedFilters(emptyFilters)
  }
  const maxCount = Math.max(1, ...(data?.rows.map((row) => row.count) ?? []))
  const amountLabel = reportType === 'FINANCE' ? `Amount (${data?.currency ?? options?.defaultCurrency ?? ''})`
    : reportType === 'STAFF_WORKLOAD' ? 'Planned workload hours' : null

  return <section className="module-analytics-panel" aria-label={`${typeLabel} analytics`}>
    <Card className="module-analytics-card">
      <div className="card-header">
        <div><h2>{typeLabel} analytics</h2><p>Filter tenant-scoped records and compare current category totals.</p></div>
        <div className="module-summary-actions">
          <Badge tone={optionsLoading || reportLoading ? 'neutral' : reportError ? 'danger' : optionsError ? 'warning' : 'success'}>
            {optionsLoading || reportLoading ? 'Refreshing' : reportError ? 'Unavailable' : optionsError ? 'Filters unavailable' : `Updated ${data ? new Date(data.generatedAt).toLocaleTimeString() : ''}`}
          </Badge>
          <Button type="button" size="sm" variant="outline" disabled={optionsLoading || reportLoading}
            onClick={() => setReloadKey((key) => key + 1)} aria-label={`Refresh ${typeLabel} analytics`}>
            <RefreshCw size={14} /> Refresh
          </Button>
        </div>
      </div>
      <form className="reports-filter-form module-analytics-filters" onSubmit={applyFilters}>
        {supportsAcademicScope && <label>Academic period
          <select value={filters.academicPeriodId ?? ''} onChange={(event) => changeFilter('academicPeriodId', event.target.value)}>
            <option value="">All periods</option>
            {options?.academicPeriods.map((period) => <option value={period.id} key={period.id}>{period.label}{period.active ? ' · Active' : ''}</option>)}
          </select>
        </label>}
        {supportsProgramme && <label>Programme
          <select value={filters.programmeId ?? ''} onChange={(event) => changeFilter('programmeId', event.target.value)}>
            <option value="">All programmes</option>
            {options?.programmes.map((programme) => <option value={programme.id} key={programme.id}>{programme.code} · {programme.name}</option>)}
          </select>
        </label>}
        {reportType === 'FINANCE' && <label>Currency
          <select value={filters.currency ?? options?.defaultCurrency ?? ''} onChange={(event) => changeFilter('currency', event.target.value)}>
            {(options?.currencies ?? []).map((currency) => <option value={currency} key={currency}>{currency}</option>)}
          </select>
        </label>}
        {reportType === 'ADMISSIONS' && <label>Admission period
          <select value={filters.intake ?? ''} onChange={(event) => changeFilter('intake', event.target.value)}>
            <option value="">All admission periods</option>
            {options?.admissionPeriods.map((intake) => <option value={intake} key={intake}>{intake}</option>)}
          </select>
        </label>}
        {supportsDates && <>
          <label>From<input type="date" value={filters.from ?? ''} onChange={(event) => changeFilter('from', event.target.value)} /></label>
          <label>To<input type="date" value={filters.to ?? ''} onChange={(event) => changeFilter('to', event.target.value)} /></label>
        </>}
        <div className="reports-filter-actions">
          <Button type="submit" disabled={reportLoading}>Apply filters</Button>
          <Button type="button" variant="ghost" disabled={reportLoading} onClick={clearFilters}>Clear</Button>
        </div>
      </form>
      {optionsError && <p className="reports-inline-error" role="alert">Analytics filters unavailable: {optionsError}</p>}
      {reportLoading ? <OverviewSkeleton label={`Loading ${typeLabel.toLowerCase()} analytics`} />
        : reportError ? <ErrorState title={`${typeLabel} analytics unavailable`} description={reportError}
          onRetry={() => setReloadKey((key) => key + 1)} />
          : data ? <>
            <div className="stats-grid module-kpi-strip module-analytics-kpis">
              <KpiCard label="Source records" value={data.sourceCount.toLocaleString()} detail="Matching source records" tone="blue" icon={UsersRound} />
              <KpiCard label="Categorized records" value={data.reportedCount.toLocaleString()} detail={`${data.rows.length} current status or category groups`} tone="teal" icon={BarChart3} />
              {reportType === 'ADMISSIONS' && (() => {
                const enrolled = data.rows.find((row) => row.label === 'ENROLLED')?.count ?? 0
                const conversion = data.sourceCount ? Math.round(enrolled / data.sourceCount * 100) : null
                return <KpiCard label="Application conversion" value={conversion === null ? '—' : `${conversion}%`}
                  detail={`${enrolled.toLocaleString()} currently enrolled of ${data.sourceCount.toLocaleString()} filtered applications`} tone="purple" icon={UsersRound} />
              })()}
              {reportType === 'ATTENDANCE' && (() => {
                const present = data.rows.find((row) => row.label === 'PRESENT')?.count ?? 0
                const excused = data.rows.find((row) => row.label === 'EXCUSED')?.count ?? 0
                const counted = Math.max(0, data.sourceCount - excused)
                return <KpiCard label="Attendance rate" value={counted ? `${Math.round(present / counted * 100)}%` : '—'}
                  detail={`${present.toLocaleString()} present · excused records excluded`} tone="blue" icon={UsersRound} />
              })()}
              {reportType === 'REGISTRATION' && <KpiCard label="Registered courses"
                value={(data.rows.find((row) => row.label === 'REGISTERED')?.count ?? 0).toLocaleString()}
                detail="Course registrations in the selected scope" tone="blue" icon={UsersRound} />}
              {reportType === 'LIBRARY_CLEARANCE' && <KpiCard label="Overdue loans"
                value={(data.rows.find((row) => row.label === 'OVERDUE')?.count ?? 0).toLocaleString()}
                detail="Loans currently past their due date" tone="amber" icon={ShieldCheck} />}
              {reportType === 'ACADEMIC_OUTCOMES' && <>
                <KpiCard label="Passed" value={data.passed.toLocaleString()} detail="Published results" tone="teal" icon={ShieldCheck} />
                <KpiCard label="Failed" value={data.failed.toLocaleString()} detail="Published results" tone="amber" icon={ShieldCheck} />
              </>}
              {reportType === 'FINANCE' && <>
                <KpiCard label="Invoice total" value={`${data.currency} ${data.amountTotal.toLocaleString()}`} detail="Filtered invoice amount" tone="purple" icon={BarChart3} />
                <KpiCard label="Ledger balance" value={`${data.currency} ${data.ledgerBalance.toLocaleString()}`} detail="Current balance in selected currency" tone="blue" icon={BarChart3} />
              </>}
              {reportType === 'STAFF_WORKLOAD' && <KpiCard label="Planned workload hours" value={data.amountTotal.toLocaleString()} detail="Across filtered assignments" tone="purple" icon={BarChart3} />}
              <KpiCard label="Source reconciliation" value={data.reconciled ? 'Matched' : 'Mismatch'}
                detail={`${data.sourceCount.toLocaleString()} source · ${data.reportedCount.toLocaleString()} categorized`} tone={data.reconciled ? 'teal' : 'amber'} icon={ShieldCheck} />
            </div>
            <div className="module-analytics-chart" role="img"
              aria-label={`${typeLabel} category totals: ${data.rows.map((row) => `${row.label.replace(/_/g, ' ')} ${row.count}`).join('; ') || 'no matching records'}`}>
              {data.rows.length ? data.rows.map((row) => <div className="module-analytics-row" key={row.label}>
                <span>{row.label.replace(/_/g, ' ')}</span>
                <span className="module-analytics-track"><span style={{ width: `${row.count / maxCount * 100}%` }} /></span>
                <strong>{row.count.toLocaleString()}</strong>
                {amountLabel && <small>{row.amount?.toLocaleString() ?? '—'}{reportType === 'FINANCE' ? ` ${data.currency}` : ' hrs'}</small>}
              </div>) : <EmptyNotice>No records match these filters.</EmptyNotice>}
            </div>
            {reportType === 'ACADEMIC_OUTCOMES' && data.gradeDistribution.length > 0 && <>
              <h3>Published grade distribution</h3>
              <div className="module-analytics-chart" role="img"
                aria-label={`Published grade distribution: ${data.gradeDistribution.map((row) => `${row.label} ${row.count}`).join('; ')}`}>
                {data.gradeDistribution.map((row) => <div className="module-analytics-row" key={row.label}>
                  <span>{row.label}</span>
                  <span className="module-analytics-track"><span style={{ width: `${row.count / Math.max(1, ...data.gradeDistribution.map((item) => item.count)) * 100}%` }} /></span>
                  <strong>{row.count.toLocaleString()}</strong>
                </div>)}
              </div>
              <details className="dashboard-chart-data"><summary>View published grade distribution as a table</summary>
                <div className="table-responsive"><table className="data-table">
                  <caption>Published grade distribution for {data.institutionName}</caption>
                  <thead><tr><th>Grade</th><th>Results</th></tr></thead>
                  <tbody>{data.gradeDistribution.map((row) => <tr key={row.label}><th scope="row">{row.label}</th><td>{row.count.toLocaleString()}</td></tr>)}</tbody>
                </table></div>
              </details>
            </>}
            <details className="dashboard-chart-data"><summary>View {typeLabel.toLowerCase()} categories as a table</summary>
              <div className="table-responsive"><table className="data-table">
                <caption>{data.title} for {data.institutionName}</caption>
                <thead><tr><th>Category</th><th>Records</th>{amountLabel && <th>{amountLabel}</th>}</tr></thead>
                <tbody>{data.rows.map((row) => <tr key={row.label}><th scope="row">{row.label.replace(/_/g, ' ')}</th><td>{row.count.toLocaleString()}</td>{amountLabel && <td>{row.amount?.toLocaleString() ?? '—'}</td>}</tr>)}</tbody>
              </table></div>
            </details>
          </> : <EmptyNotice>{optionsError ? 'Analytics are waiting for filter options.' : 'No analytics are available.'}</EmptyNotice>}
    </Card>
  </section>
}
