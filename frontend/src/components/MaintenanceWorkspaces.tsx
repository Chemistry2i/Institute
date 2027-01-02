import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { confirmAction } from '../lib/alerts'
import { admissionsApi, type ApiMaintenanceNotice, type ApiMaintenanceWindow } from '../admissions-api'
import { useAppContext } from '../app-context'
import { Badge, Button, Card, EmptyNotice, SortableTableHeader, TableSkeleton, sortTableRows, type TableSortDirection } from './ui'

function messageOf(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

export function MaintenanceWindowsPage() {
  const { can } = useAppContext()
  const canManage = can('administration.manage')
  const [windows, setWindows] = useState<ApiMaintenanceWindow[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [busy, setBusy] = useState(false)
  const [title, setTitle] = useState('')
  const [message, setMessage] = useState('')
  const [startsAt, setStartsAt] = useState('')
  const [endsAt, setEndsAt] = useState('')
  const [published, setPublished] = useState(true)
  const [cancelReason, setCancelReason] = useState('')
  const [sortKey, setSortKey] = useState<'title' | 'startsAt' | 'status'>('title')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.maintenanceWindows()
      .then((result) => { if (active) setWindows(result) })
      .catch((failure: unknown) => {
        if (!active) return
        const detail = messageOf(failure, 'Maintenance windows could not be loaded.')
        setError(detail)
        toast.error(detail)
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const createWindow = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const start = new Date(startsAt)
    const end = new Date(endsAt)
    if (!Number.isFinite(start.getTime()) || !Number.isFinite(end.getTime()) || end <= start) {
      setError('Choose a valid end time after the start time.')
      return
    }
    setBusy(true)
    setError('')
    try {
      await admissionsApi.createMaintenanceWindow({
        title: title.trim(), message: message.trim(), startsAt: start.toISOString(),
        endsAt: end.toISOString(), published,
      })
      setTitle('')
      setMessage('')
      setStartsAt('')
      setEndsAt('')
      setReloadKey((key) => key + 1)
      toast.success('Maintenance window scheduled.')
    } catch (failure) {
      const detail = messageOf(failure, 'Maintenance window could not be scheduled.')
      setError(detail)
      toast.error(detail)
    } finally {
      setBusy(false)
    }
  }

  const cancelWindow = async (item: ApiMaintenanceWindow) => {
    if (!cancelReason.trim()) {
      setError('Enter a cancellation reason before cancelling a window.')
      return
    }
    const sortedWindows = sortTableRows(windows, (item) => {
      if (sortKey === 'status') {
        const currentTime = Date.now()
        const active = !item.cancelledAt && new Date(item.startsAt).getTime() <= currentTime
          && new Date(item.endsAt).getTime() > currentTime
        const upcoming = !item.cancelledAt && new Date(item.startsAt).getTime() > currentTime
        return item.cancelledAt ? 'Cancelled' : active ? 'In progress' : upcoming ? 'Scheduled' : 'Completed'
      }
      return item[sortKey]
    }, sortDirection)
    const sortBy = (key: string) => {
      const nextKey = key as typeof sortKey
      if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
      else { setSortKey(nextKey); setSortDirection('ascending') }
    }
    const ok = await confirmAction({
      title: `Cancel "${item.title}"?`,
      text: 'This scheduled maintenance window will be cancelled.',
      confirmText: 'Cancel window',
      tone: 'danger',
    })
    if (!ok) return
    setBusy(true)
    setError('')
    try {
      await admissionsApi.cancelMaintenanceWindow(item.id, cancelReason.trim())
      setReloadKey((key) => key + 1)
      toast.success('Maintenance window cancelled.')
    } catch (failure) {
      const detail = messageOf(failure, 'Maintenance window could not be cancelled.')
      setError(detail)
      toast.error(detail)
    } finally {
      setBusy(false)
    }
  }

  return <div className="system-admin-workspace">
    <div className="system-admin-actions-only">
      <Button type="button" variant="outline" disabled={loading} onClick={() => setReloadKey((key) => key + 1)}>Refresh</Button>
    </div>
    {error && <p className="system-admin-error" role="alert">{error}</p>}
    {canManage && <Card className="system-admin-panel">
      <div className="card-header"><div><h2>Schedule a notice</h2><p>Times are entered in your browser timezone and stored as UTC.</p></div></div>
      <form className="maintenance-window-form" onSubmit={(event) => void createWindow(event)}>
        <label>Title<input value={title} onChange={(event) => setTitle(event.target.value)} maxLength={120} required /></label>
        <label>Notice<textarea value={message} onChange={(event) => setMessage(event.target.value)} maxLength={1000} rows={3} required /></label>
        <label>Starts<input type="datetime-local" value={startsAt} onChange={(event) => setStartsAt(event.target.value)} required /></label>
        <label>Ends<input type="datetime-local" value={endsAt} onChange={(event) => setEndsAt(event.target.value)} required /></label>
        <label className="maintenance-publish-toggle"><input type="checkbox" checked={published} onChange={(event) => setPublished(event.target.checked)} /> Publish notice to signed-in users</label>
        <Button type="submit" disabled={busy}>{busy ? 'Saving…' : 'Schedule notice'}</Button>
      </form>
      <label className="system-admin-session-reason">Cancellation reason
        <input value={cancelReason} onChange={(event) => setCancelReason(event.target.value)}
          maxLength={500} placeholder="Required when cancelling a window" /></label>
    </Card>}
    <Card className="system-admin-panel">
      <div className="card-header"><div><h2>Maintenance schedule</h2><p>Latest 100 scheduled windows.</p></div></div>
      {loading ? <TableSkeleton rows={5} columns={canManage ? 4 : 3} label="Loading maintenance windows" />
        : windows.length ? <div className="table-responsive"><table className="data-table">
          <thead><tr>
            <SortableTableHeader label="Window" sortKey="title" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <SortableTableHeader label="Schedule" sortKey="startsAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            {canManage && <th>Action</th>}</tr></thead>
          <tbody>{sortedWindows.map((item) => {
            const currentTime = Date.now()
            const active = !item.cancelledAt && new Date(item.startsAt).getTime() <= currentTime
              && new Date(item.endsAt).getTime() > currentTime
            const upcoming = !item.cancelledAt && new Date(item.startsAt).getTime() > currentTime
            const status = item.cancelledAt ? 'Cancelled' : active ? 'In progress' : upcoming ? 'Scheduled' : 'Completed'
            return <tr key={item.id}>
              <td><strong>{item.title}</strong><small>{item.message}</small></td>
              <td>{new Date(item.startsAt).toLocaleString()} – {new Date(item.endsAt).toLocaleString()}</td>
              <td><Badge tone={active ? 'warning' : item.cancelledAt ? 'neutral' : 'info'}>{status}{!item.published && ' · draft'}</Badge></td>
              {canManage && <td><Button type="button" size="sm" variant="outline" disabled={busy || Boolean(item.cancelledAt) || (!upcoming && !active)}
                onClick={() => void cancelWindow(item)}>Cancel</Button></td>}
            </tr>
          })}</tbody>
        </table></div> : <EmptyNotice>No maintenance windows are scheduled.</EmptyNotice>}
    </Card>
  </div>
}

export function MaintenanceNoticeBanner() {
  const [notices, setNotices] = useState<ApiMaintenanceNotice[]>([])
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    const refresh = () => {
      void admissionsApi.currentMaintenanceNotices()
        .then((result) => {
          if (!active) return
          setNotices(result)
          setError('')
        })
        .catch((error: unknown) => {
          if (active) setError(messageOf(error, 'Maintenance notices could not be loaded.'))
        })
    }
    refresh()
    const timer = window.setInterval(refresh, 60_000)
    return () => { active = false; window.clearInterval(timer) }
  }, [])

  if (!notices.length && !error) return null
  return <div className="maintenance-notice-list" aria-label="Maintenance notices">
    {error && <section className="maintenance-notice maintenance-notice-error" role="alert">
      Current maintenance notices could not be refreshed: {error}
    </section>}
    {notices.map((notice) => <section key={notice.id} className="maintenance-notice" role="status">
      <Badge tone="warning">Scheduled maintenance</Badge>
      <div><strong>{notice.title}</strong><p>{notice.message}</p>
        <small>{new Date(notice.startsAt).toLocaleString()} – {new Date(notice.endsAt).toLocaleString()}</small></div>
    </section>)}
  </div>
}
