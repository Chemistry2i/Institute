import { useEffect, useState } from 'react'
import { Activity, ArrowRight, Database, FileSpreadsheet, RefreshCw, ShieldCheck, Upload } from 'lucide-react'
import toast from 'react-hot-toast'
import { Link } from 'react-router-dom'
import { admissionsApi, type ApiAuditEvent, type ApiBackgroundJob, type ApiInstitutionReport, type ApiIntegrationProbe, type ApiNotificationSchedule, type ApiOperationalSummary, type ApiStudentImportBatch, type ApiSystemHealth, type ApiSystemIntegration } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { downloadCsv } from '../../csv'
import { maskDatabaseId } from '../../lib/formatters'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, EmptyState, ErrorState, KpiCard, KpiSkeleton, TableEmptyRow, TableSkeleton } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'
import { ImportFilePicker, type ImportProgress } from '../shared/ImportFilePicker'

type Resource<T> = {
  data: T | null
  error: string
  loading: boolean
}

function resource<T>(): Resource<T> {
  return { data: null, error: '', loading: true }
}

function errorMessage(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function healthTone(status: string) {
  if (status === 'UP' || status === 'CONFIGURED') return 'success'
  if (status === 'DOWN' || status === 'OUT_OF_SERVICE') return 'danger'
  return 'warning'
}

function HealthDetails({ health }: { health: ApiSystemHealth }) {
  return <div className="system-health-details">
    <div className="system-health-status">
      <Badge tone={healthTone(health.status)}>{health.status}</Badge>
      <span>Overall system status</span>
    </div>
    {health.checks.length ? <div className="system-health-components">
      {health.checks.map((check) => <div key={check.key}>
        <span><strong>{check.label}</strong><small>{check.detail}</small></span>
        <Badge tone={healthTone(check.status)}>{check.status.replace(/_/g, ' ')}</Badge>
      </div>)}
    </div> : <p className="system-admin-muted">No dependency checks are configured.</p>}
  </div>
}

function AdminPageActions({ onRefresh, loading }: {
  onRefresh: () => void
  loading: boolean
}) {
  return <div className="system-admin-actions-only">
    <Button type="button" variant="outline" onClick={onRefresh} disabled={loading}><RefreshCw size={14} />Refresh</Button>
  </div>
}

function AdminPermissionRequired() {
  return <Card className="permission-empty" role="alert"><h2>Permission required</h2>
    <p>Your role does not have access to system administration.</p></Card>
}

export function SystemAdministrationOverview() {
  const { can } = useAppContext()
  const canReports = can('reports.view')
  const canAudit = can('audit.read') || can('administration.read')
  const canManage = can('administration.manage') || can('administration.read')
  const [reloadKey, setReloadKey] = useState(0)
  const [health, setHealth] = useState<Resource<ApiSystemHealth>>(() => resource<ApiSystemHealth>())
  const [reports, setReports] = useState<Resource<{ totals: ApiInstitutionReport; operational: ApiOperationalSummary[] }>>(
    () => resource<{ totals: ApiInstitutionReport; operational: ApiOperationalSummary[] }>())
  const [audit, setAudit] = useState<Resource<ApiAuditEvent[]>>(() => resource<ApiAuditEvent[]>())

  useEffect(() => {
    let active = true
    if (!canManage) {
      setHealth({ data: null, error: 'System administration permission is required.', loading: false })
      return () => { active = false }
    }
    setHealth(resource<ApiSystemHealth>())
    void admissionsApi.systemHealth().then((data) => {
      if (active) setHealth({ data, error: '', loading: false })
    }).catch((error: unknown) => {
      if (active) setHealth({ data: null, error: errorMessage(error, 'System health could not be loaded.'), loading: false })
    })
    return () => { active = false }
  }, [reloadKey, canManage])

  useEffect(() => {
    let active = true
    if (!canManage || !canReports) {
      setReports({ data: null, error: 'Reports permission is required for institution-wide operational totals.', loading: false })
      return () => { active = false }
    }
    setReports(resource<{ totals: ApiInstitutionReport; operational: ApiOperationalSummary[] }>())
    void Promise.all([admissionsApi.institutionalReport(), admissionsApi.operationalSummaries()])
      .then(([totals, operational]) => {
        if (active) setReports({ data: { totals, operational }, error: '', loading: false })
      }).catch((error: unknown) => {
        if (active) setReports({ data: null, error: errorMessage(error, 'Institution totals could not be loaded.'), loading: false })
      })
    return () => { active = false }
  }, [reloadKey, canManage, canReports])

  useEffect(() => {
    let active = true
    if (!canManage || !canAudit) {
      setAudit({ data: null, error: 'Audit read permission is required to show recent activity.', loading: false })
      return () => { active = false }
    }
    setAudit(resource<ApiAuditEvent[]>())
    void admissionsApi.auditEvents('', 0, 8).then((result) => {
      if (active) setAudit({ data: result.content, error: '', loading: false })
    }).catch((error: unknown) => {
      if (active) setAudit({ data: null, error: errorMessage(error, 'Recent audit events could not be loaded.'), loading: false })
    })
    return () => { active = false }
  }, [reloadKey, canManage, canAudit])

  const loading = health.loading || reports.loading || audit.loading
  const attentionCount = reports.data?.operational.reduce((sum, item) => sum + item.needsAttention, 0)
  const operationalModules = (reports.data?.operational ?? [])
    .filter((item) => item.total > 0 || item.needsAttention > 0)
    .slice(0, 7)

  if (!canManage) return <AdminPermissionRequired />

  return <div className="system-admin-workspace">
    <AdminPageActions onRefresh={() => setReloadKey((key) => key + 1)} loading={loading} />

    <section className="system-admin-kpis" role={loading ? 'status' : undefined}
      aria-label={loading ? 'Loading system overview' : undefined} aria-busy={loading}>
      {health.loading ? <KpiSkeleton /> : <KpiCard label="Application status" value={health.data?.status ?? 'Unavailable'}
        detail="Live health endpoint" tone={health.data?.status === 'UP' ? 'teal' : 'amber'} icon={Activity} />}
      {reports.loading ? <KpiSkeleton /> : <KpiCard label="Active students" value={reports.data ? `${reports.data.totals.activeStudents}` : '—'}
        detail="Institution report" tone="blue" icon={Database} />}
      {reports.loading ? <KpiSkeleton /> : <KpiCard label="Queued notifications" value={reports.data ? `${reports.data.totals.queuedNotifications}` : '—'}
        detail="Durable delivery queue" tone="purple" icon={Activity} />}
      {reports.loading ? <KpiSkeleton /> : <KpiCard label="Operational attention" value={attentionCount === undefined ? '—' : `${attentionCount}`}
        detail="Live operational records" tone="amber" icon={ShieldCheck} />}
    </section>

    <div className="system-admin-grid">
      <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Application health</h2><p>Current status from the server health endpoint.</p></div>
          <Link className="system-admin-link" to="/administration/system-health">Details <ArrowRight size={14} /></Link>
        </div>
        {health.loading ? <ContentSkeleton compact label="Checking application health" />
          : health.error ? <p className="system-admin-error" role="alert">{health.error}</p>
            : health.data && <HealthDetails health={health.data} />}
      </Card>

      <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Operational records</h2><p>Server-backed operational summaries.</p></div></div>
        {reports.loading ? <ContentSkeleton label="Loading institution totals" />
          : reports.error ? <p className="system-admin-error" role="alert">{reports.error}</p>
            : operationalModules.length ? <div className="system-admin-module-list">{operationalModules
              .map((item) => <div key={item.module}><span>{item.module.replace(/_/g, ' ')}</span>
                <strong>{item.total}</strong><small>{item.needsAttention} need attention</small></div>)}
            </div> : <EmptyNotice>No generic operational records are currently recorded.</EmptyNotice>}
      </Card>

      <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Recent privileged activity</h2><p>Latest tenant audit events.</p></div>
          <Link className="system-admin-link" to="/administration/audit-log">Audit log <ArrowRight size={14} /></Link>
        </div>
        {audit.loading ? <ContentSkeleton label="Loading audit activity" />
          : audit.error ? <p className="system-admin-error" role="alert">{audit.error}</p>
            : audit.data?.length ? <div className="system-admin-audit-list">{audit.data.map((event) => <div key={event.id}>
              <span><strong>{event.action.replace(/_/g, ' ')}</strong><small>{event.resource} · {event.actorName || 'Unknown user'}</small></span>
              <time dateTime={event.occurredAt}>{new Date(event.occurredAt).toLocaleString()}</time>
            </div>)}</div> : <EmptyState title="No audit events" description="The audit log has no events to display." />}
      </Card>

      <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Data operations</h2><p>Validate and reconcile institutional imports.</p></div>
          <Link className="system-admin-link" to="/administration/imports">Open workspace <ArrowRight size={14} /></Link>
        </div>
        <div className="system-admin-workload-note">Student CSV import batches, row-level validation, and retryable failures are available in the dedicated data operations workspace.</div>
      </Card>
    </div>
  </div>
}

export function SystemHealthWorkspace() {
  const { can } = useAppContext()
  const canRead = can('administration.read') || can('administration.manage')
  const [health, setHealth] = useState<Resource<ApiSystemHealth>>(() => resource<ApiSystemHealth>())
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    if (!canRead) {
      setHealth({ data: null, error: 'System administration permission is required.', loading: false })
      return () => { active = false }
    }
    setHealth(resource<ApiSystemHealth>())
    void admissionsApi.systemHealth().then((data) => {
      if (active) setHealth({ data, error: '', loading: false })
    }).catch((error: unknown) => {
      if (active) setHealth({ data: null, error: errorMessage(error, 'System health could not be loaded.'), loading: false })
    })
    return () => { active = false }
  }, [reloadKey, canRead])

  if (!canRead) return <AdminPermissionRequired />

  return <div className="system-admin-workspace">
    <AdminPageActions onRefresh={() => setReloadKey((key) => key + 1)} loading={health.loading} />
    <Card className="system-admin-panel system-health-panel">
      {health.loading ? <ContentSkeleton label="Checking application health" />
        : health.error ? <ErrorState title="Health status unavailable" description={health.error}
          onRetry={() => setReloadKey((key) => key + 1)} />
          : health.data && <><HealthDetails health={health.data} />
                <p className="system-admin-muted">Last checked {new Date(health.data.checkedAt).toLocaleString()}. Secrets are never returned; SMTP/SMS and cloud-provider status indicates configuration only, not connectivity.</p>
          </>}
    </Card>
  </div>
}

export function SystemJobsWorkspace() {
  const { can } = useAppContext()
  const canManage = can('administration.manage')
  const canReadAdmin = can('administration.read')
  const canReports = can('reports.view')
  const canCommunications = can('communications.read')
  const [reloadKey, setReloadKey] = useState(0)
  const [report, setReport] = useState<Resource<ApiInstitutionReport>>(() => resource<ApiInstitutionReport>())
  const [schedules, setSchedules] = useState<Resource<ApiNotificationSchedule[]>>(() => resource<ApiNotificationSchedule[]>())
  const [integrations, setIntegrations] = useState<Resource<ApiSystemIntegration[]>>(() => resource<ApiSystemIntegration[]>())
  const [integrationProbes, setIntegrationProbes] = useState<Record<string, ApiIntegrationProbe>>({})
  const [probingIntegration, setProbingIntegration] = useState('')
  const [jobs, setJobs] = useState<Resource<ApiBackgroundJob[]>>(() => resource<ApiBackgroundJob[]>())

  useEffect(() => {
    let active = true
    if (!canManage || !canReports) {
      setReport({ data: null, error: 'Reports permission is required to view queue totals.', loading: false })
      return () => { active = false }
    }
    setReport(resource<ApiInstitutionReport>())
    void admissionsApi.institutionalReport().then((data) => {
      if (active) setReport({ data, error: '', loading: false })
    }).catch((error: unknown) => {
      if (active) setReport({ data: null, error: errorMessage(error, 'Notification queue totals could not be loaded.'), loading: false })
    })
    return () => { active = false }
  }, [reloadKey, canManage, canReports])

  useEffect(() => {
    let active = true
    if (!canManage || !canCommunications) {
      setSchedules({ data: null, error: 'Communications read permission is required to view notification schedules.', loading: false })
      return () => { active = false }
    }
    setSchedules(resource<ApiNotificationSchedule[]>())
    void admissionsApi.notificationSchedules().then((data) => {
      if (active) setSchedules({ data, error: '', loading: false })
    }).catch((error: unknown) => {
      if (active) setSchedules({ data: null, error: errorMessage(error, 'Notification schedules could not be loaded.'), loading: false })
    })
    return () => { active = false }
  }, [reloadKey, canManage, canCommunications])

  useEffect(() => {
    let active = true
    if (!canManage || !canReadAdmin) {
      setIntegrations({ data: null, error: 'System administration read permission is required.', loading: false })
      return () => { active = false }
    }
    setIntegrations(resource<ApiSystemIntegration[]>())
    void admissionsApi.systemIntegrations().then((data) => {
      if (active) setIntegrations({ data, error: '', loading: false })
    }).catch((error: unknown) => {
      if (active) setIntegrations({ data: null, error: errorMessage(error, 'Integration configuration could not be loaded.'), loading: false })
    })
    return () => { active = false }
  }, [reloadKey, canManage, canReadAdmin])

  useEffect(() => {
    let active = true
    if (!canManage || !canReadAdmin) {
      setJobs({ data: null, error: 'System administration read permission is required.', loading: false })
      return () => { active = false }
    }
    setJobs(resource<ApiBackgroundJob[]>())
    void admissionsApi.backgroundJobs().then((data) => {
      if (active) setJobs({ data, error: '', loading: false })
    }).catch((error: unknown) => {
      if (active) setJobs({ data: null, error: errorMessage(error, 'Background jobs could not be loaded.'), loading: false })
    })
    return () => { active = false }
  }, [reloadKey, canManage, canReadAdmin])

  const loading = report.loading || schedules.loading || integrations.loading || jobs.loading
  const activeSchedules = schedules.data?.filter((schedule) => schedule.active) ?? []
  const nextRuns = [...activeSchedules].sort((left, right) => left.nextRunAt.localeCompare(right.nextRunAt)).slice(0, 8)

  const cancelJob = async (job: ApiBackgroundJob) => {
    try {
      const updated = await admissionsApi.cancelBackgroundJob(job.id)
      setJobs((current) => ({ ...current, data: (current.data ?? []).map((item) => item.id === updated.id ? updated : item) }))
      toast.success('Background job cancelled.')
    } catch (error) {
      toast.error(errorMessage(error, 'The background job could not be cancelled.'))
    }
  }

  const retryJob = async (job: ApiBackgroundJob) => {
    try {
      const updated = await admissionsApi.retryBackgroundJob(job.id)
      setJobs((current) => ({ ...current, data: (current.data ?? []).map((item) => item.id === updated.id ? updated : item) }))
      toast.success('Background job queued for retry.')
    } catch (error) {
      toast.error(errorMessage(error, 'The background job could not be retried.'))
    }
  }

  const probeIntegration = async (integration: ApiSystemIntegration) => {
    setProbingIntegration(integration.id)
    try {
      const result = await admissionsApi.probeSystemIntegration(integration.id)
      setIntegrationProbes((current) => ({ ...current, [integration.id]: result }))
      toast.success(`${integration.name}: ${result.status.replace(/_/g, ' ').toLowerCase()}.`)
    } catch (error) {
      toast.error(errorMessage(error, `${integration.name} connection test failed.`))
    } finally {
      setProbingIntegration('')
    }
  }

  if (!canManage) return <AdminPermissionRequired />

  return <div className="system-admin-workspace">
    <AdminPageActions onRefresh={() => setReloadKey((key) => key + 1)} loading={loading} />
    <section className="system-admin-kpis system-admin-kpis-compact" role={loading ? 'status' : undefined}
      aria-label={loading ? 'Loading notification workload summary' : undefined} aria-busy={loading}>
      {report.loading ? <KpiSkeleton /> : <KpiCard label="Queued" value={report.data ? `${report.data.queuedNotifications}` : '—'}
        detail="Notifications awaiting delivery" tone="blue" icon={Activity} />}
      {report.loading ? <KpiSkeleton /> : <KpiCard label="Failed" value={report.data ? `${report.data.failedNotifications}` : '—'}
        detail="Review recipient delivery history" tone="amber" icon={ShieldCheck} />}
      {report.loading ? <KpiSkeleton /> : <KpiCard label="Sent" value={report.data ? `${report.data.sentNotifications}` : '—'}
        detail="Accepted by delivery provider" tone="teal" icon={Database} />}
      {schedules.loading ? <KpiSkeleton /> : <KpiCard label="Active schedules" value={schedules.data ? `${activeSchedules.length}` : '—'}
        detail="One-time and recurring" tone="purple" icon={RefreshCw} />}
    </section>
    <div className="system-admin-grid">
      <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Notification workloads</h2><p>Live queue totals and scheduled notification runs.</p></div>
          <Link className="system-admin-link" to="/communications/delivery">Delivery logs <ArrowRight size={14} /></Link>
        </div>
        {report.error && <p className="system-admin-error" role="alert">{report.error}</p>}
        {schedules.error && <p className="system-admin-error" role="alert">{schedules.error}</p>}
        {report.loading || schedules.loading ? <ContentSkeleton compact label="Loading workload state" />
          : <div className="system-admin-workload-note">Queue counts are institution-wide. Schedule records show configured runs, not a separate scheduler execution log.</div>}
      </Card>
      <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Upcoming schedules</h2><p>Next active notifications by planned run time.</p></div>
          <Link className="system-admin-link" to="/communications/campaigns">Manage schedules <ArrowRight size={14} /></Link>
        </div>
        {schedules.loading ? <ContentSkeleton label="Loading schedules" />
          : schedules.error ? <p className="system-admin-error" role="alert">{schedules.error}</p>
            : nextRuns.length ? <div className="system-admin-import-list">{nextRuns.map((schedule) => <div key={schedule.id}>
              <span><strong>{schedule.frequency} notification</strong><small>{schedule.emailEnabled ? 'Email' : ''}{schedule.emailEnabled && schedule.smsEnabled ? ' · ' : ''}{schedule.smsEnabled ? 'SMS' : ''} · next {new Date(schedule.nextRunAt).toLocaleString()}</small></span>
              <Badge tone="info">Active</Badge>
            </div>)}</div> : <EmptyState title="No active schedules" description="There are no recurring or pending notification schedules." />}
      </Card>
      <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Delivery integrations</h2><p>Run bounded connection checks without sending notifications.</p></div></div>
        {integrations.loading ? <ContentSkeleton label="Loading integration configuration" />
          : integrations.error ? <p className="system-admin-error" role="alert">{integrations.error}</p>
            : <div className="system-admin-import-list">{integrations.data?.length ? integrations.data.map((integration) => {
              const probe = integrationProbes[integration.id]
              return <div key={integration.id}>
                <span><strong>{integration.name}</strong><small>{integration.channel} channel · {integration.configurationStatus.replace(/_/g, ' ').toLowerCase()}</small>
                  {probe && <small aria-live="polite">{probe.status.replace(/_/g, ' ')} · {probe.detail} · checked {new Date(probe.checkedAt).toLocaleString()} · {probe.durationMillis} ms</small>}
                </span>
                <div className="system-admin-table-actions">
                  {probe && <Badge tone={healthTone(probe.status)}>{probe.status.replace(/_/g, ' ')}</Badge>}
                  {integration.probeSupported
                    ? <Button type="button" size="sm" variant="outline" disabled={probingIntegration === integration.id}
                      onClick={() => void probeIntegration(integration)}>{probingIntegration === integration.id ? 'Testing…' : 'Test connection'}</Button>
                    : <Badge tone="warning">Inbound only</Badge>}
                </div>
              </div>
            }) : <EmptyNotice>No delivery integrations are configured.</EmptyNotice>}</div>}
      </Card>
      <Card className="system-admin-panel">
        <div className="card-header">
          <div><h2>Background jobs</h2><p>Durable execution history, retries, and cancellation state.</p></div>
          {canManage && <Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.claimDueBackgroundJobs().then((count) => { toast.success(`Claimed ${count} due job(s).`); setReloadKey((k) => k + 1) }).catch((err) => toast.error(err instanceof Error ? err.message : 'Claim failed.'))}>Claim due jobs</Button>}
        </div>
        {jobs.loading ? <ContentSkeleton label="Loading background jobs" />
          : jobs.error ? <p className="system-admin-error" role="alert">{jobs.error}</p>
            : jobs.data?.length ? <div className="table-responsive"><table className="data-table">
              <thead><tr><th>Job</th><th>State</th><th>Attempts</th><th>Next retry</th><th>Action</th></tr></thead>
              <tbody>{jobs.data.slice(0, 12).map((job) => <tr key={job.id}>
                <td><strong>{job.jobType.replace(/_/g, ' ')}</strong><small>{maskDatabaseId(job.referenceId ?? 'No reference')}</small></td>
                <td><Badge tone={job.status === 'SUCCEEDED' ? 'success' : job.status === 'FAILED' || job.status === 'DEAD_LETTER' ? 'danger' : job.status === 'RUNNING' ? 'info' : 'warning'}>{job.status.replace(/_/g, ' ')}</Badge></td>
                <td>{job.attemptCount} / {job.maxAttempts}</td>
                <td>{job.nextRetryAt ? new Date(job.nextRetryAt).toLocaleString() : '—'}</td>
                <td><div className="system-admin-table-actions">
                  {canManage && (job.status === 'FAILED' || job.status === 'DEAD_LETTER' || job.status === 'CANCELLED') &&
                    <Button type="button" size="sm" variant="outline" onClick={() => void retryJob(job)}>Retry</Button>}
                  {canManage && job.status !== 'SUCCEEDED' && job.status !== 'CANCELLED' && job.status !== 'DEAD_LETTER' &&
                    <Button type="button" size="sm" variant="ghost" onClick={() => void cancelJob(job)}>Cancel</Button>}
                </div></td>
              </tr>)}</tbody>
            </table></div> : <EmptyState title="No background jobs" description="Jobs are recorded as tenant operations begin execution." />}
      </Card>
    </div>
  </div>
}

export function SystemDataOperationsWorkspace() {
  const { can } = useAppContext()
  const canManage = can('administration.manage')
  const canRead = can('students.view')
  const canWrite = can('students.manage')
  const canAudit = can('audit.read') || can('administration.read')
  const [batches, setBatches] = useState<ApiStudentImportBatch[]>([])
  const [batchError, setBatchError] = useState('')
  const [loading, setLoading] = useState(canRead)
  const [reloadKey, setReloadKey] = useState(0)
  const [preview, setPreview] = useState<ApiStudentImportBatch | null>(null)
  const [busy, setBusy] = useState(false)
  const [importModalOpen, setImportModalOpen] = useState(false)
  const [importFile, setImportFile] = useState<File | null>(null)
  const [importProgress, setImportProgress] = useState<ImportProgress | null>(null)
  const [timeline, setTimeline] = useState<Resource<ApiAuditEvent[]>>(() => resource<ApiAuditEvent[]>())

  useEffect(() => {
    if (!canManage || !canRead) {
      setLoading(false)
      return
    }
    let active = true
    setLoading(true)
    setBatchError('')
    void admissionsApi.studentImportBatches().then((data) => {
      if (active) setBatches(data)
    }).catch((error: unknown) => {
      if (active) setBatchError(errorMessage(error, 'Import history could not be loaded.'))
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey, canManage, canRead])

  useEffect(() => {
    let active = true
    if (!canManage || !canAudit) {
      setTimeline({ data: null, error: 'Audit read permission is required.', loading: false })
      return () => { active = false }
    }
    setTimeline(resource<ApiAuditEvent[]>())
    void Promise.all([
      admissionsApi.auditEvents('STUDENT_IMPORT', 0, 12),
      admissionsApi.auditEvents('NOTIFICATION', 0, 12),
    ]).then(([imports, notifications]) => {
      if (!active) return
      const combined = [...imports.content, ...notifications.content]
        .sort((left, right) => right.occurredAt.localeCompare(left.occurredAt))
        .slice(0, 20)
      setTimeline({ data: combined, error: '', loading: false })
    }).catch((error: unknown) => {
      if (active) setTimeline({ data: null, error: errorMessage(error, 'Import and notification audit history could not be loaded.'), loading: false })
    })
    return () => { active = false }
  }, [reloadKey, canManage, canAudit])

  const previewFile = async (file: File) => {
    if (!file) return
    setBusy(true)
    setImportProgress({ percentage: 0, label: 'Uploading student file' })
    try {
      if (file.size > 2_000_000) throw new Error('Import files must be smaller than 2 MB.')
      const batch = await admissionsApi.previewStudentImport(file, crypto.randomUUID(), (percentage) => setImportProgress({
        percentage,
        label: percentage >= 100 ? 'Validation complete' : percentage >= 95 ? 'Validating rows on the server' : 'Uploading student file',
        detail: percentage >= 95 && percentage < 100 ? 'The file is uploaded; the server is checking each row.' : undefined,
      }))
      setPreview(batch)
      setBatches((current) => [batch, ...current.filter((item) => item.id !== batch.id)])
      setImportModalOpen(false)
      setImportFile(null)
      setImportProgress(null)
      toast.success('Import batch validated. Review the row results before committing.')
    } catch (error) {
      setImportProgress(null)
      toast.error(errorMessage(error, 'The CSV file could not be previewed.'))
    } finally {
      setBusy(false)
    }
  }

  const commitBatch = async (batch: ApiStudentImportBatch) => {
    if (busy) return
    setBusy(true)
    try {
      const updated = await admissionsApi.commitStudentImport(batch.id)
      setPreview(updated)
      setBatches((current) => [updated, ...current.filter((item) => item.id !== updated.id)])
      if (updated.failedRows || updated.rejectedRows) {
        toast.error(`${updated.createdRows} imported; ${updated.skippedRows} duplicates skipped; ${updated.rejectedRows + updated.failedRows} row(s) need attention.`)
      } else {
        toast.success(`${updated.createdRows} students imported; ${updated.skippedRows} duplicates skipped.`)
      }
    } catch (error) {
      toast.error(errorMessage(error, 'The import batch could not be processed.'))
    } finally {
      setBusy(false)
    }
  }

  const downloadTemplate = () => downloadCsv('student-import-template.csv',
    ['studentNumber', 'firstName', 'lastName', 'email', 'programmeCode', 'admissionYear'], [])
  const downloadSample = () => downloadCsv('student-import-sample.csv',
    ['studentNumber', 'firstName', 'lastName', 'email', 'programmeCode', 'admissionYear'], [[
      'SAMPLE-2027-002', 'Daniel', 'Sample', 'daniel.sample@example.org', 'SAMPLE-PROGRAMME', '2027',
    ]])
  const downloadRows = async (batch: ApiStudentImportBatch) => {
    try {
      const blob = await admissionsApi.studentImportRowsExport(batch.id)
      const url = URL.createObjectURL(blob)
      const anchor = document.createElement('a')
      anchor.href = url
      anchor.download = `student-import-${batch.id}-rows.csv`
      document.body.appendChild(anchor)
      anchor.click()
      anchor.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (error) {
      toast.error(errorMessage(error, 'The import rows could not be exported.'))
    }
  }
  const reconcileBatch = async (batch: ApiStudentImportBatch) => {
    if (busy) return
    setBusy(true)
    try {
      const updated = await admissionsApi.reconcileStudentImport(batch.id)
      setPreview(updated)
      setBatches((current) => [updated, ...current.filter((item) => item.id !== updated.id)])
      setReloadKey((key) => key + 1)
      toast.success('Import batch reconciled from row-level records.')
    } catch (error) {
      toast.error(errorMessage(error, 'The import batch could not be reconciled.'))
    } finally {
      setBusy(false)
    }
  }
  const retryable = (batch: ApiStudentImportBatch) =>
    (batch.status === 'FAILED' || batch.status === 'PARTIALLY_IMPORTED') && batch.failedRows > 0

  if (!canManage) return <AdminPermissionRequired />

  return <div className="system-admin-workspace">
    <AdminPageActions onRefresh={() => setReloadKey((key) => key + 1)} loading={loading || busy} />
    {canWrite && <Card className="system-admin-import-tool">
      <div><FileSpreadsheet size={22} /><span><strong>Student CSV import</strong><small>Up to 500 records per batch; rows are validated before they are created.</small></span></div>
      <div className="system-admin-import-actions">
        <Link className="system-admin-link" to="/students">Student records & exports <ArrowRight size={14} /></Link>
        <Button type="button" variant="outline" disabled={busy} onClick={() => setImportModalOpen(true)}><Upload size={14} /> Import CSV</Button>
      </div>
    </Card>}
    {!canRead && <Card className="permission-empty" role="alert"><h2>Read permission required</h2>
      <p>Student record access is needed to list and review import batches.</p></Card>}
    {batchError && <ErrorState title="Import history unavailable" description={batchError}
      onRetry={() => setReloadKey((key) => key + 1)} />}
    {importModalOpen && <ModalShell title="Import student records" description="Download the CSV template and upload a completed file. The server validates each row before import." onClose={() => { if (!busy) { setImportModalOpen(false); setImportFile(null); setImportProgress(null) } }} footer={<>
      <Button type="button" variant="ghost" disabled={busy} onClick={() => { setImportModalOpen(false); setImportFile(null); setImportProgress(null) }}>Cancel</Button>
      <Button type="button" disabled={!importFile || busy} loading={busy} onClick={() => importFile && void previewFile(importFile)}>Validate file</Button>
    </>}>
      <ImportFilePicker accept=".csv,text/csv" file={importFile} onFileChange={file=>{setImportFile(file);setImportProgress(null)}}
        templateFileName="student-import-template.csv" onDownloadTemplate={downloadTemplate}
        sampleFileName="student-import-sample.csv" onDownloadSample={downloadSample}
        progress={importProgress} disabled={busy}/>
    </ModalShell>}
    {preview && <Card className="system-admin-panel system-import-preview">
      <div className="card-header"><div><h2>Batch review · {preview.sourceFileName}</h2>
        <p>{preview.totalRows} rows · {preview.validRows} ready · {preview.skippedRows} duplicates skipped · {preview.rejectedRows} rejected · {preview.failedRows} failed</p></div>
        <Badge tone={preview.status === 'COMPLETED' ? 'success' : preview.status === 'FAILED' ? 'danger' : 'warning'}>{preview.status.replace(/_/g, ' ')}</Badge>
      </div>
      {canWrite && preview.status === 'PREVIEWED' && <Button type="button" disabled={!preview.validRows || busy}
        onClick={() => void commitBatch(preview)}>Import {preview.validRows} valid rows</Button>}
      {canWrite && retryable(preview) && <Button type="button" disabled={busy} onClick={() => void commitBatch(preview)}>
        Retry {preview.failedRows} failed rows</Button>}
      <div className="system-admin-table-actions">
        <Button type="button" variant="outline" exportFormat="csv" disabled={busy} onClick={() => void downloadRows(preview)}>Export row-level CSV</Button>
        {canWrite && <Button type="button" variant="ghost" disabled={busy} onClick={() => void reconcileBatch(preview)}>Reconcile counts</Button>}
      </div>
      {preview.items.some((item) => item.status === 'SKIPPED' || item.status === 'REJECTED' || item.status === 'FAILED') && <div className="system-import-errors" role="alert">
        <strong>Duplicate rows skipped or rows requiring attention</strong>
        <ul>{preview.items.filter((item) => item.status === 'SKIPPED' || item.status === 'REJECTED' || item.status === 'FAILED').slice(0, 30)
          .map((item) => <li key={item.id}>Row {item.rowNumber}: {item.errorMessage ?? item.status}</li>)}</ul>
      </div>}
      <div className="table-responsive"><table className="data-table"><thead><tr>
        <th>Row</th><th>Student number</th><th>Name</th><th>Email</th><th>Programme</th><th>Year</th><th>Status</th>
      </tr></thead><tbody>{preview.items.slice(0, 25).length ? preview.items.slice(0, 25).map((item) => <tr key={item.id}>
        <td>{item.rowNumber}</td><td>{item.studentNumber ?? '—'}</td>
        <td>{[item.firstName, item.lastName].filter(Boolean).join(' ') || '—'}</td>
        <td>{item.email ?? '—'}</td><td>{item.programmeCode ?? '—'}</td>
        <td>{item.admissionYear ?? '—'}</td><td>{item.status.replace(/_/g, ' ')}</td>
      </tr>) : <TableEmptyRow colSpan={7} message="No import rows are available in this batch." />}</tbody></table></div>
      {preview.items.length > 25 && <p className="system-admin-muted">Showing the first 25 of {preview.items.length} rows.</p>}
    </Card>}
    <Card className="system-admin-panel">
      <div className="card-header"><div><h2>Import batch history</h2><p>{batches.length} server-recorded batch(es).</p></div></div>
      {loading ? <TableSkeleton rows={5} columns={6} label="Loading import batches" />
        : !canRead ? null
          : batches.length ? <div className="table-responsive"><table className="data-table">
            <thead><tr><th>Source</th><th>Created</th><th>Rows</th><th>Results</th><th>Status</th><th>Action</th></tr></thead>
            <tbody>{batches.map((batch) => <tr key={batch.id}>
              <td><strong>{batch.sourceFileName}</strong><small>{maskDatabaseId(batch.id)}</small></td>
              <td>{new Date(batch.createdAt).toLocaleString()}</td>
              <td>{batch.totalRows}</td>
              <td>{batch.createdRows} imported · {batch.skippedRows} duplicates skipped · {batch.rejectedRows} rejected · {batch.failedRows} failed</td>
              <td><Badge tone={batch.status === 'COMPLETED' ? 'success' : batch.status === 'FAILED' ? 'danger' : 'warning'}>{batch.status.replace(/_/g, ' ')}</Badge></td>
              <td><div className="system-admin-table-actions">
                <Button type="button" size="sm" variant="outline" onClick={() => setPreview(batch)}>Review</Button>
                <Button type="button" size="sm" variant="ghost" exportFormat="csv" onClick={() => void downloadRows(batch)}>Export rows</Button>
                {canWrite && retryable(batch) && <Button type="button" size="sm" variant="ghost" disabled={busy}
                  onClick={() => void commitBatch(batch)}>Retry</Button>}
              </div></td>
            </tr>)}</tbody>
          </table></div> : <EmptyState title="No import batches" description="Choose a student CSV file above to validate and create the first batch." />}
    </Card>
    <Card className="system-admin-panel">
      <div className="card-header"><div><h2>Import and notification audit timeline</h2>
        <p>Combined tenant audit events for import and delivery operations.</p></div></div>
      {timeline.loading ? <ContentSkeleton label="Loading operation audit timeline" />
        : timeline.error ? <p className="system-admin-error" role="alert">{timeline.error}</p>
          : timeline.data?.length ? <div className="system-admin-audit-list">{timeline.data.map((event) =>
            <div key={event.id}>
              <span><strong>{event.action.replace(/_/g, ' ')}</strong>
                <small>{event.resource} · {maskDatabaseId(event.resourceId)} · {event.actorName}</small></span>
              <time dateTime={event.occurredAt}>{new Date(event.occurredAt).toLocaleString()}</time>
            </div>)}</div>
            : <EmptyState title="No operation audit events" description="Import previews, commits, retries, and notification actions will appear here." />}
    </Card>
  </div>
}
