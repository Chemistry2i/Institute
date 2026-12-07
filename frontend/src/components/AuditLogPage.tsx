import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiAuditEvent } from '../admissions-api'
import { useAppContext } from '../app-context'
import { Badge, Button, Card, TableEmptyRow, TablePagination, TableSkeleton } from './ui'

export function AuditLogPage() {
  const { can } = useAppContext()
  const [query, setQuery] = useState('')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(25)
  const [rows, setRows] = useState<ApiAuditEvent[]>([])
  const [total, setTotal] = useState(0)
  const [loading, setLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)

  const exportAudit = async () => {
    try {
      const blob = await admissionsApi.exportAuditLog(query)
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
    let active = true
    setLoading(true)
    void admissionsApi.auditEvents(query, page, pageSize)
      .then((result) => {
        if (!active) return
        setRows(result.content)
        setTotal(result.totalElements)
      })
      .catch((error) => toast.error(error instanceof Error ? error.message : 'Audit events could not be loaded.'))
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [query, page, pageSize, reloadKey, can])

  if (!can('audit.read') && !can('administration.manage')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have audit log access.</p></Card>
  }

  return <>
    <div className="module-toolbar student-toolbar">
      <label className="toolbar-search"><input value={query} onChange={(event) => { setQuery(event.target.value); setPage(0) }} placeholder="Search action, resource, or detail" /></label>
      <div className="toolbar-actions">
        {can('administration.manage') && <Button type="button" variant="outline" size="sm" exportFormat="csv" onClick={() => void exportAudit()}>Export matching CSV ({total})</Button>}
        <Button type="button" variant="outline" size="sm" onClick={() => setReloadKey((value) => value + 1)}>Refresh</Button>
      </div>
    </div>
    <Card className="module-table-card student-directory-card">
      <div className="table-card-head"><div><h2>Audit events</h2><p>{total} audit events</p></div></div>
      {loading ? <TableSkeleton rows={5} columns={5} label="Loading audit events" /> :
        <div className="table-responsive"><table className="data-table"><thead><tr><th>Time</th><th>Action</th><th>Resource</th><th>Detail</th><th>Actor</th></tr></thead>
          <tbody>{rows.length ? rows.map((event) => <tr key={event.id}>
            <td>{new Date(event.occurredAt).toLocaleString()}</td>
            <td><Badge tone="info">{event.action}</Badge></td>
            <td><strong>{event.resource}</strong><small>{event.resourceId ?? '—'}</small></td>
            <td>{event.details}</td>
            <td>{event.actorName || 'Unknown user'}</td>
          </tr>) : <TableEmptyRow colSpan={5} message="No audit events found."
            description="Audit activity will appear here as users and services perform actions." />}</tbody>
        </table></div>}
      {total > 0 && <TablePagination page={page} pageSize={pageSize} total={total} onPageChange={setPage} onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Audit log pages" />}
    </Card>
  </>
}
