import { useEffect, useState, type FormEvent } from 'react'
import { RefreshCw, Plus } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiOperationalRecord, type ApiOperationalStatus } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ErrorState, SortableTableHeader, TableEmptyRow, TableSkeleton, sortTableRows, type TableSortDirection } from '../shared/ui'

type Props = { path: string; title: string }

const statuses: ApiOperationalStatus[] = ['DRAFT', 'UNDER_REVIEW', 'ACTIVE', 'APPROVED', 'PUBLISHED', 'NEEDS_ATTENTION', 'CLOSED', 'REJECTED']

export function LiveOperationalModule({ path, title }: Props) {
  const { can } = useAppContext()
  const [records, setRecords] = useState<ApiOperationalRecord[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [query, setQuery] = useState('')
  const [creating, setCreating] = useState(false)
  const [busyId, setBusyId] = useState('')
  const [sortKey, setSortKey] = useState<'reference' | 'title' | 'subject' | 'context' | 'status' | 'createdAt'>('reference')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedRecords = sortTableRows(records, (record) => record[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }

  const load = async () => {
    setLoading(true)
    setError('')
    try {
      const page = await admissionsApi.operationalRecords(path, query)
      setRecords(page.content)
    } catch (caught) {
      setError(caught instanceof Error ? caught.message : 'Operational records could not be loaded.')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { void load() }, [path])

  return <div className="live-workspace">
    <div className="live-toolbar">
      <div>
        <h2>{title}</h2>
        <span>Server-backed operational records</span>
      </div>
      <div className="live-toolbar-actions">
        <input value={query} onChange={(event) => setQuery(event.target.value)} onKeyDown={(event) => { if (event.key === 'Enter') void load() }} placeholder="Search records" aria-label="Search records" />
        <Button variant="outline" onClick={() => void load()} disabled={loading}><RefreshCw size={15} /> Refresh</Button>
        {can('operations:write') && <Button onClick={() => setCreating((value) => !value)}><Plus size={15} /> Add record</Button>}
      </div>
    </div>
    {creating && <Card className="live-form-card"><CreateOperationalRecord path={path} onCreated={(record) => { setRecords((current) => [record, ...current]); setCreating(false); toast.success('Operational record created.') }} /></Card>}
    {loading && <TableSkeleton rows={5} columns={can('operations:write') ? 7 : 6} label="Loading live records" />}
    {error && <ErrorState title="Could not load records" description={error} onRetry={() => void load()} />}
    {!loading && !error && <section className="live-table-card">
      <div className="table-wrapper"><table>
        <thead><tr>
          <SortableTableHeader label="Reference" sortKey="reference" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Title" sortKey="title" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Subject" sortKey="subject" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Context" sortKey="context" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Updated" sortKey="createdAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          {can('operations:write') && <th>Action</th>}</tr></thead>
        <tbody>
          {records.length === 0 ? <TableEmptyRow colSpan={can('operations:write') ? 7 : 6} message="No operational records. There are no server records for this work area yet." /> :
            sortedRecords.map((record) => <tr key={record.id}>
              <td>{record.reference}</td><td><strong>{record.title}</strong></td><td>{record.subject}</td><td>{record.context || '—'}</td>
              <td><Badge tone={record.status === 'NEEDS_ATTENTION' || record.status === 'REJECTED' ? 'danger' : record.status === 'APPROVED' || record.status === 'PUBLISHED' ? 'success' : 'neutral'}>{record.status.replace(/_/g, ' ')}</Badge></td>
              <td>{new Date(record.createdAt).toLocaleDateString()}</td>
              {can('operations:write') && <td><select
                value={record.status}
                disabled={busyId === record.id}
                aria-label={`Status for ${record.reference}`}
                onChange={async (event) => {
                  const status = event.target.value as ApiOperationalStatus
                  setBusyId(record.id)
                  try {
                    const updated = await admissionsApi.changeOperationalStatus(record.id, status)
                    setRecords((current) => current.map((item) => item.id === updated.id ? updated : item))
                    toast.success('Status updated.')
                  } catch (caught) {
                    toast.error(caught instanceof Error ? caught.message : 'Status update failed.')
                  } finally { setBusyId('') }
                }}
              >{statuses.map((status) => <option key={status} value={status}>{status.replace(/_/g, ' ')}</option>)}</select></td>}
            </tr>)}
        </tbody>
      </table></div>
    </section>}
  </div>
}

function CreateOperationalRecord({ path, onCreated }: { path: string; onCreated: (record: ApiOperationalRecord) => void }) {
  const [busy, setBusy] = useState(false)
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (busy) return
    const form = new FormData(event.currentTarget)
    setBusy(true)
    try {
      const record = await admissionsApi.createOperationalRecord(path, {
        reference: String(form.get('reference')),
        title: String(form.get('title')),
        subject: String(form.get('subject')),
        context: String(form.get('context') || ''),
        status: String(form.get('status')) as ApiOperationalStatus,
        amount: form.get('amount') ? Number(form.get('amount')) : undefined,
      })
      onCreated(record)
      event.currentTarget.reset()
    } catch (caught) {
      toast.error(caught instanceof Error ? caught.message : 'Could not create record.')
    } finally { setBusy(false) }
  }
  return <form className="live-form-grid" onSubmit={submit}>
    <label>Reference<input name="reference" required maxLength={40} /></label>
    <label>Title<input name="title" required maxLength={180} /></label>
    <label>Subject<input name="subject" required maxLength={180} /></label>
    <label>Context<input name="context" maxLength={180} /></label>
    <label>Status<select name="status" defaultValue="DRAFT">{statuses.map((status) => <option key={status} value={status}>{status.replace(/_/g, ' ')}</option>)}</select></label>
    <label>Amount (optional)<input name="amount" type="number" min="0" step="0.01" /></label>
    <Button type="submit" disabled={busy}>{busy ? 'Saving…' : 'Create record'}</Button>
  </form>
}
