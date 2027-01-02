import { useEffect, useState } from 'react'
import { Eye, SlidersHorizontal } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiAuditEvent, type ApiAuditFilterOptions } from '../admissions-api'
import { useAppContext } from '../app-context'
import { ModalShell } from './ModuleWorkspace'
import { Badge, Button, Card, TableEmptyRow, TablePagination, TableRowActions, TableSkeleton, ToolbarSearch } from './ui'

type AuditFieldChange = { field: string; before: string | null; after: string | null }

function parseAuditChanges(raw: string | null): { changes: AuditFieldChange[]; invalid: boolean } {
  if (!raw) return { changes: [], invalid: false }
  try {
    const parsed: unknown = JSON.parse(raw)
    if (!Array.isArray(parsed)) return { changes: [], invalid: true }
    const changes = parsed.filter((item): item is AuditFieldChange =>
      typeof item === 'object' && item !== null
      && typeof item.field === 'string'
      && (typeof item.before === 'string' || item.before === null)
      && (typeof item.after === 'string' || item.after === null))
    return { changes, invalid: changes.length !== parsed.length }
  } catch {
    return { changes: [], invalid: true }
  }
}

function dateBoundary(value: string, nextDay = false): string | undefined {
  if (!value) return undefined
  const date = new Date(`${value}T00:00:00`)
  if (nextDay) date.setDate(date.getDate() + 1)
  return date.toISOString()
}

export function AuditLogPage() {
  const { can } = useAppContext()
  const [query, setQuery] = useState('')
  const [actorFilter, setActorFilter] = useState('')
  const [actionFilter, setActionFilter] = useState('')
  const [resourceFilter, setResourceFilter] = useState('')
  const [deviceTypeFilter, setDeviceTypeFilter] = useState('')
  const [browserFilter, setBrowserFilter] = useState('')
  const [operatingSystemFilter, setOperatingSystemFilter] = useState('')
  const [fromDate, setFromDate] = useState('')
  const [toDate, setToDate] = useState('')
  const [filterOptions, setFilterOptions] = useState<ApiAuditFilterOptions>({
    actions: [], resources: [], deviceTypes: [], browsers: [], operatingSystems: [],
  })
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(25)
  const [rows, setRows] = useState<ApiAuditEvent[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)
  const [selectedEvent, setSelectedEvent] = useState<ApiAuditEvent | null>(null)
  const [advancedFiltersOpen, setAdvancedFiltersOpen] = useState(false)

  const safeFilterOptions = {
    actions: Array.isArray(filterOptions?.actions) ? filterOptions.actions : [],
    resources: Array.isArray(filterOptions?.resources) ? filterOptions.resources : [],
    deviceTypes: Array.isArray(filterOptions?.deviceTypes) ? filterOptions.deviceTypes : [],
    browsers: Array.isArray(filterOptions?.browsers) ? filterOptions.browsers : [],
    operatingSystems: Array.isArray(filterOptions?.operatingSystems) ? filterOptions.operatingSystems : [],
  }
  const auditRows = Array.isArray(rows) ? rows : []
  const filters = {
    actor: actorFilter,
    action: actionFilter,
    resource: resourceFilter,
    deviceType: deviceTypeFilter,
    browser: browserFilter,
    operatingSystem: operatingSystemFilter,
    from: dateBoundary(fromDate),
    to: dateBoundary(toDate, true),
  }
  const activeFilterCount = [
    actorFilter, actionFilter, resourceFilter, deviceTypeFilter,
    browserFilter, operatingSystemFilter, fromDate, toDate,
  ].filter(Boolean).length
  const hasFilters = activeFilterCount > 0
  const clearFilters = () => {
    setActorFilter('')
    setActionFilter('')
    setResourceFilter('')
    setDeviceTypeFilter('')
    setBrowserFilter('')
    setOperatingSystemFilter('')
    setFromDate('')
    setToDate('')
    setPage(0)
  }

  const exportAudit = async () => {
    try {
      const blob = await admissionsApi.exportAuditLog(query, filters)
      const url = URL.createObjectURL(blob)
      const anchor = document.createElement('a')
      anchor.href = url
      anchor.download = 'tenant-audit-log.csv'
      document.body.appendChild(anchor)
      anchor.click()
      anchor.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Audit export could not be downloaded.')
    }
  }

  useEffect(() => {
    if (!can('audit.read') && !can('administration.manage')) return
    void admissionsApi.auditFilters()
      .then((options) => setFilterOptions({
        actions: Array.isArray(options?.actions) ? options.actions : [],
        resources: Array.isArray(options?.resources) ? options.resources : [],
        deviceTypes: Array.isArray(options?.deviceTypes) ? options.deviceTypes : [],
        browsers: Array.isArray(options?.browsers) ? options.browsers : [],
        operatingSystems: Array.isArray(options?.operatingSystems) ? options.operatingSystems : [],
      }))
      .catch((error) => toast.error(error instanceof Error ? error.message : 'Audit filters could not be loaded.'))
  }, [can])

  useEffect(() => {
    if (!can('audit.read') && !can('administration.manage')) return
    let active = true
    const timer = window.setTimeout(() => {
      setLoading(true)
      void admissionsApi.auditEvents(query, page, pageSize, filters)
        .then((result) => {
          if (!active) return
          if (!Array.isArray(result?.content) || !Number.isFinite(result.totalElements)) {
            throw new Error('Audit events response was incomplete.')
          }
          setRows(result.content)
          setTotal(result.totalElements)
        })
        .catch((error) => toast.error(error instanceof Error ? error.message : 'Audit events could not be loaded.'))
        .finally(() => { if (active) setLoading(false) })
    }, actorFilter ? 250 : 0)
    return () => {
      active = false
      window.clearTimeout(timer)
    }
  }, [query, actorFilter, actionFilter, resourceFilter, deviceTypeFilter, browserFilter,
    operatingSystemFilter, fromDate, toDate, page, pageSize, reloadKey, can])

  if (!can('audit.read') && !can('administration.manage')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have audit log access.</p></Card>
  }

  return <>
    <div className="staff-directory-controls">
      <ToolbarSearch value={query} onChange={(value) => { setQuery(value); setPage(0) }} placeholder="Search action, resource, client, or changes" />
      <div className="staff-directory-actions">
        {can('administration.manage') && <Button type="button" variant="outline" size="sm" exportFormat="csv" onClick={() => void exportAudit()}>Export matching CSV ({total})</Button>}
        <Button type="button" variant="outline" size="sm" aria-expanded={advancedFiltersOpen}
          aria-controls="audit-advanced-filters" onClick={() => setAdvancedFiltersOpen((open) => !open)}>
          <SlidersHorizontal size={15} /> Advanced filtering{activeFilterCount > 0 ? ` (${activeFilterCount})` : ''}
        </Button>
        <Button type="button" variant="outline" size="sm" onClick={() => setReloadKey((value) => value + 1)}>Refresh</Button>
      </div>
    </div>
    {advancedFiltersOpen && <Card className="audit-filter-card">
      <div id="audit-advanced-filters">
        <div className="table-card-head"><div><h4>Advanced filtering</h4><p>Filters apply to the audit list and matching CSV export.</p></div></div>
        <div className="staff-filter-row">
          <label className="live-field"><span>Action</span>
            <select value={actionFilter} onChange={(event) => { setActionFilter(event.target.value); setPage(0) }}>
              <option value="">All actions</option>
              {safeFilterOptions.actions.map((action) => <option key={action} value={action}>{action}</option>)}
            </select>
          </label>
          <label className="live-field"><span>Resource</span>
            <select value={resourceFilter} onChange={(event) => { setResourceFilter(event.target.value); setPage(0) }}>
              <option value="">All resources</option>
              {safeFilterOptions.resources.map((resource) => <option key={resource} value={resource}>{resource}</option>)}
            </select>
          </label>
          <label className="live-field"><span>Device</span>
            <select value={deviceTypeFilter} onChange={(event) => { setDeviceTypeFilter(event.target.value); setPage(0) }}>
              <option value="">All devices</option>
              {safeFilterOptions.deviceTypes.map((deviceType) => <option key={deviceType} value={deviceType}>{deviceType}</option>)}
            </select>
          </label>
          <label className="live-field"><span>Operating system</span>
            <select value={operatingSystemFilter} onChange={(event) => { setOperatingSystemFilter(event.target.value); setPage(0) }}>
              <option value="">All operating systems</option>
              {safeFilterOptions.operatingSystems.map((operatingSystem) => <option key={operatingSystem} value={operatingSystem}>{operatingSystem}</option>)}
            </select>
          </label>
          <label className="live-field"><span>Browser</span>
            <select value={browserFilter} onChange={(event) => { setBrowserFilter(event.target.value); setPage(0) }}>
              <option value="">All browsers</option>
              {safeFilterOptions.browsers.map((browser) => <option key={browser} value={browser}>{browser}</option>)}
            </select>
          </label>
          <label className="live-field"><span>Actor</span>
            <input type="search" value={actorFilter} onChange={(event) => { setActorFilter(event.target.value); setPage(0) }}
              placeholder="Name or email" />
          </label>
          <label className="live-field"><span>From date</span>
            <input type="date" value={fromDate} max={toDate || undefined}
              onChange={(event) => { setFromDate(event.target.value); setPage(0) }} />
          </label>
          <label className="live-field"><span>Through date</span>
            <input type="date" value={toDate} min={fromDate || undefined}
              onChange={(event) => { setToDate(event.target.value); setPage(0) }} />
          </label>
          {hasFilters && <Button type="button" size="sm" variant="ghost" onClick={clearFilters}>Clear filters</Button>}
        </div>
      </div>
    </Card>}
    <Card className="module-table-card student-directory-card">
      <div className="table-card-head"><div><h4>Audit events</h4><p>{total} events · Device details are inferred from the request; location is approximate and uses local GeoIP data when configured.</p></div></div>
      {loading ? <TableSkeleton rows={5} columns={8} label="Loading audit events" /> :
        <div className="table-responsive"><table className="data-table"><thead><tr><th>Time</th><th>Action</th><th>Resource</th><th>Detail</th><th>Actor</th><th>Client</th><th>Location</th><th>Actions</th></tr></thead>
          <tbody>{auditRows.length ? auditRows.map((event) => <tr key={event.id}>
            <td>{new Date(event.occurredAt).toLocaleString()}</td>
            <td><Badge tone="info">{event.action}</Badge></td>
            <td><strong>{event.resource}</strong><small>{event.resourceId ?? '—'}</small></td>
            <td>{event.details}</td>
            <td>{event.actorName || 'Unknown user'}</td>
            <td><strong>{event.deviceType || 'Unknown device'}</strong>
              <small>{[event.operatingSystem, event.browser].filter(Boolean).join(' · ') || 'Client details unavailable'}</small></td>
            <td>{event.location || 'Approximate location unavailable'}</td>
            <td><TableRowActions actions={[{ label: 'View audit event', icon: Eye, onClick: () => setSelectedEvent(event) }]} /></td>
          </tr>) : <TableEmptyRow colSpan={8} message="No audit events found."
            description="Audit activity will appear here as users and services perform actions." />}</tbody>
        </table></div>}
      {total > 0 && <TablePagination page={page} pageSize={pageSize} total={total} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Audit log pages" />}
    </Card>
    {selectedEvent && <ModalShell
      title={`Audit event · ${selectedEvent.action.replace(/_/g, ' ')}`}
      description={`${selectedEvent.resource}${selectedEvent.resourceId ? ` · ${selectedEvent.resourceId}` : ''}`}
      onClose={() => setSelectedEvent(null)}
      footer={<Button type="button" variant="ghost" onClick={() => setSelectedEvent(null)}>Close</Button>}
    >
      <div className="detail-list">
        {[
          ['Event ID', selectedEvent.id],
          ['Occurred', new Date(selectedEvent.occurredAt).toLocaleString()],
          ['Action', selectedEvent.action],
          ['Resource', selectedEvent.resource],
          ['Resource ID', selectedEvent.resourceId ?? '—'],
          ['Actor', selectedEvent.actorName || 'Unknown user'],
          ['Actor user ID', selectedEvent.actorUserId ?? '—'],
          ['Device', selectedEvent.deviceType || 'Unknown'],
          ['Operating system', selectedEvent.operatingSystem || 'Unknown'],
          ['Browser', selectedEvent.browser || 'Unknown'],
          ['Observed client IP', selectedEvent.clientIp || 'Unavailable'],
          ['Approximate location', selectedEvent.location || 'Unavailable; configure a local GeoIP database for coarse lookup'],
          ['Details', selectedEvent.details || '—'],
        ].map(([label, value]) => <div className="detail-row" key={label}>
          <span>{label}</span><strong>{value}</strong>
        </div>)}
      </div>
      {(() => {
        const { changes, invalid } = parseAuditChanges(selectedEvent.changesJson)
        return <section className="audit-change-section">
          <h4>Field changes</h4>
          {invalid ? <p>Change details could not be read.</p> : changes.length ? <div className="table-responsive">
            <table className="data-table"><thead><tr><th>Field</th><th>Before</th><th>After</th></tr></thead>
              <tbody>{changes.map((change) => <tr key={change.field}>
                <td>{change.field}</td><td>{change.before ?? '—'}</td><td>{change.after ?? '—'}</td>
              </tr>)}</tbody>
            </table>
          </div> : <p>No field-level changes were recorded for this event.</p>}
        </section>
      })()}
    </ModalShell>}
  </>
}
