import { useEffect, useState, type FormEvent } from 'react'
import { Link } from 'react-router-dom'
import { ArrowRight, BarChart3, Download, RefreshCw, ShieldCheck, UsersRound } from 'lucide-react'
import toast from 'react-hot-toast'
import { useAppContext } from '../app-context'
import { admissionsApi, type ApiAdmissionsSummary, type ApiInstitutionReport, type ApiNotification, type ApiOperationalSummary } from '../admissions-api'
import { downloadCsv } from '../csv'
import { Badge, Button, Card, KpiCard, KpiSkeleton } from './ui'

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

export function LiveReportsOverview() {
  const { can } = useAppContext()
  const [admissions, setAdmissions] = useState<ApiAdmissionsSummary | null>(null)
  const [operations, setOperations] = useState<ApiOperationalSummary[] | null>(null)
  const [errors, setErrors] = useState<string[]>([])
  const [loading, setLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)
  const [institutional, setInstitutional] = useState<ApiInstitutionReport | null>(null)
  const [notifications, setNotifications] = useState<ApiNotification[]>([])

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

  return <>
    <div className="admissions-page-heading">
      <div><div className="eyebrow">Live institutional reporting</div><h2>Reports & analytics</h2><p>Current server totals for admissions and operational records. Other report areas need domain reporting APIs before they can show trusted figures.</p></div>
      <div className="toolbar-actions"><Badge tone="success">Live data</Badge><Button type="button" variant="outline" disabled={loading || (!admissions && !operations)} onClick={exportSummary}><Download size={14} />Export summary CSV</Button><Button type="button" variant="outline" onClick={() => setReloadKey((current) => current + 1)}><RefreshCw size={14} />Refresh</Button></div>
    </div>

    {errors.length > 0 && <Card className="permission-empty" role="alert"><h2>Some report sources are unavailable</h2><ul>{errors.map((error) => <li key={error}>{error}</li>)}</ul><Button type="button" variant="outline" onClick={() => setReloadKey((current) => current + 1)}>Retry reports</Button></Card>}

    {loading ? <section className="stats-grid module-kpi-strip" aria-label="Loading live reports">{Array.from({ length: 4 }, (_, index) => <KpiSkeleton key={index} />)}</section> : <>
      <section className="stats-grid module-kpi-strip" aria-label="Live report metrics">
        <KpiCard label="Applications" value={`${admissions?.totalApplications ?? '—'}`} detail="All recorded admission periods" tone="blue" icon={UsersRound} />
        <KpiCard label="Students" value={`${institutional?.students ?? '—'}`} detail={`${institutional?.activeStudents ?? 0} active`} tone="teal" icon={UsersRound} />
        <KpiCard label="Operational records" value={`${totalOperational}`} detail="Across connected record modules" tone="teal" icon={BarChart3} />
        <KpiCard label="Needs attention" value={`${totalAttention}`} detail="Operational records marked for review" tone="amber" icon={ShieldCheck} />
        <KpiCard label="Approved / published" value={`${totalApproved}`} detail="Operational records only" tone="purple" icon={RefreshCw} />
      </section>

      <div className="live-report-grid">
        <Card className="admissions-report-card">
          <div className="card-header"><div><h2>Admissions by stage</h2><p>All recorded applications</p></div><Link to="/admissions/reports" className="live-report-link">Details <ArrowRight size={13} /></Link></div>
          {admissions?.stages.length ? admissions.stages.map((item) => <div className="admissions-report-row" key={item.stage}><div><strong>{item.stage.replace(/_/g, ' ')}</strong><span>{item.count}</span></div><div className="admissions-capacity-track"><span style={{ width: `${admissions.totalApplications ? item.count / admissions.totalApplications * 100 : 0}%` }} /></div></div>) : <p>No admissions data is available.</p>}
        </Card>
        <Card className="admissions-report-card">
          <div className="card-header"><div><h2>Operational records by module</h2><p>Generic workflow record counts, not full module KPIs</p></div></div>
          {operations?.length ? operations.map((item) => <div className="live-report-operation-row" key={item.module}><div><strong>{moduleLabels[item.module] ?? item.module}</strong><small>{item.needsAttention} need attention · {item.approvedOrPublished} approved/published</small></div><strong>{item.total}</strong></div>) : <p>No operational records are available.</p>}
        </Card>
      </div>

      <Card className="live-report-notice"><ShieldCheck size={17} /><span>Finance, library circulation, attendance, academic outcomes, and scheduled reports are not included in these totals until their dedicated backend workflows are connected.</span></Card>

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
        </div>) : <p>No notifications have been queued.</p>}
      </Card>}
    </>}

    {!loading && !admissions && !operations && <Card className="permission-empty"><h2>No live report data</h2><p>Both report sources failed. Retry after the backend is available.</p><Button type="button" variant="outline" onClick={() => setReloadKey((current) => current + 1)}>Retry</Button></Card>}
  </>
}
