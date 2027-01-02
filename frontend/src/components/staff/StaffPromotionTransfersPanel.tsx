import { useEffect, useState, type FormEvent } from 'react'
import { ArrowRight, RefreshCw } from 'lucide-react'
import toast from 'react-hot-toast'
import { promptInput } from '../../lib/alerts'
import { admissionsApi, type ApiStaffPromotionTransfer } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, TableEmptyRow } from '../shared/ui'

function errorText(error: unknown) {
  return error instanceof Error ? error.message : 'Promotion/transfer records could not be loaded.'
}

function statusTone(status: string) {
  if (status === 'IMPLEMENTED') return 'success' as const
  if (status === 'REJECTED') return 'danger' as const
  if (status === 'APPROVED') return 'info' as const
  return 'warning' as const
}

export function StaffPromotionTransfersPanel() {
  const { can } = useAppContext()
  const canWrite = can('staff.manage') || can('administration.manage')
  const [rows, setRows] = useState<ApiStaffPromotionTransfer[]>([])
  const [statusFilter, setStatusFilter] = useState('')
  const [busy, setBusy] = useState(false)
  const [busyId, setBusyId] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    void admissionsApi.staffPromotionTransfers(statusFilter || undefined).then(setRows).catch((err) => toast.error(errorText(err)))
  }, [statusFilter, reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)

  const createRequest = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const formElement = e.currentTarget
    const form = new FormData(formElement)
    const optional = (name: string) => String(form.get(name) || '').trim() || undefined
    setBusy(true)
    try {
      await admissionsApi.createStaffPromotionTransfer({
        staffAccountId: optional('staffAccountId'),
        staffName: String(form.get('staffName')).trim(),
        staffNumber: String(form.get('staffNumber')).trim(),
        actionType: String(form.get('actionType')),
        fromDesignation: String(form.get('fromDesignation')).trim(),
        toDesignation: String(form.get('toDesignation')).trim(),
        fromUnitName: optional('fromUnitName'),
        toUnitName: optional('toUnitName'),
        toUnitId: optional('toUnitId'),
        fromSalaryGrade: optional('fromSalaryGrade'),
        toSalaryGrade: optional('toSalaryGrade'),
        effectiveDate: optional('effectiveDate'),
        reason: String(form.get('reason')).trim(),
      })
      toast.success('Promotion/transfer request submitted.')
      formElement.reset()
      refresh()
    } catch (err) {
      toast.error(errorText(err))
    } finally { setBusy(false) }
  }

  const act = async (row: ApiStaffPromotionTransfer, action: 'endorse' | 'approve' | 'reject' | 'implement') => {
    setBusyId(row.id)
    try {
      if (action === 'endorse') await admissionsApi.endorseStaffPromotionTransfer(row.id)
      if (action === 'approve') await admissionsApi.approveStaffPromotionTransfer(row.id)
      if (action === 'implement') await admissionsApi.implementStaffPromotionTransfer(row.id)
      if (action === 'reject') {
        const notes = await promptInput({
          title: `Reject request for ${row.staffName}`,
          label: 'Rejection reason (optional)',
          placeholder: 'Provide context for the rejection',
          confirmText: 'Reject request',
          tone: 'danger',
          multiline: true,
        })
        if (notes === null) return
        await admissionsApi.rejectStaffPromotionTransfer(row.id, notes.trim() || undefined)
      }
      toast.success(`Request ${action === 'implement' ? 'implemented' : `${action}d`}.`)
      refresh()
    } catch (err) {
      toast.error(errorText(err))
    } finally { setBusyId('') }
  }

  return <div className="module-workspace">
    <Card className="module-table-card">
      <div className="table-card-head">
        <div><h4>Staff promotions & transfers ({rows.length})</h4><p>Submit, endorse, approve, and implement staff movement requests. Implementing updates the staff profile designation and unit.</p></div>
        <div className="toolbar-actions">
          <select aria-label="Filter by status" value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="">All statuses</option>
            {['SUBMITTED', 'ENDORSED', 'APPROVED', 'IMPLEMENTED', 'REJECTED'].map((s) => <option key={s} value={s}>{s}</option>)}
          </select>
          <Button type="button" size="sm" variant="outline" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
        </div>
      </div>
      {canWrite && <form className="modal-form-grid" onSubmit={(e) => void createRequest(e)}>
        <label>Staff name<input name="staffName" required maxLength={160} /></label>
        <label>Staff number<input name="staffNumber" required maxLength={60} /></label>
        <label>Action<select name="actionType" defaultValue="PROMOTION"><option value="PROMOTION">Promotion</option><option value="TRANSFER">Transfer</option></select></label>
        <label>Linked staff account ID (optional)<input name="staffAccountId" maxLength={36} placeholder="Required to auto-update the staff profile" /></label>
        <label>From designation<input name="fromDesignation" required maxLength={160} /></label>
        <label>To designation<input name="toDesignation" required maxLength={160} /></label>
        <label>From unit name<input name="fromUnitName" maxLength={160} /></label>
        <label>To unit name<input name="toUnitName" maxLength={160} /></label>
        <label>To unit ID (optional)<input name="toUnitId" maxLength={36} /></label>
        <label>Effective date<input name="effectiveDate" type="date" /></label>
        <label>From salary grade<input name="fromSalaryGrade" maxLength={60} /></label>
        <label>To salary grade<input name="toSalaryGrade" maxLength={60} /></label>
        <label className="modal-form-wide">Reason<textarea name="reason" rows={2} required maxLength={600} /></label>
        <div className="modal-form-wide"><Button type="submit" loading={busy}>Submit request</Button></div>
      </form>}
      <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr><th>Staff</th><th>Action</th><th>Movement</th><th>Status</th><th>Decision trail</th><th>Actions</th></tr></thead>
        <tbody>{rows.length ? rows.map((r) => <tr key={r.id}>
          <td><strong>{r.staffName}</strong><small>{r.staffNumber}{r.effectiveDate ? ` · effective ${r.effectiveDate}` : ''}</small></td>
          <td><Badge tone={r.actionType === 'PROMOTION' ? 'purple' : 'info'}>{r.actionType}</Badge></td>
          <td>{r.fromDesignation} <ArrowRight size={12} /> {r.toDesignation}{r.toUnitName ? <small>{r.toUnitName}</small> : null}</td>
          <td><Badge tone={statusTone(r.status)}>{r.status}</Badge></td>
          <td><small>Endorsed: {r.endorsedBy ?? '—'}<br />Approved: {r.approvedBy ?? '—'}{r.implementedAt ? <><br />Implemented: {new Date(r.implementedAt).toLocaleString()}</> : null}{r.decisionNotes ? <><br />Notes: {r.decisionNotes}</> : null}</small></td>
          <td>{canWrite && <div className="toolbar-actions">
            {r.status === 'SUBMITTED' && <Button type="button" size="sm" variant="outline" loading={busyId === r.id} onClick={() => void act(r, 'endorse')}>Endorse</Button>}
            {r.status === 'ENDORSED' && <Button type="button" size="sm" variant="outline" loading={busyId === r.id} onClick={() => void act(r, 'approve')}>Approve</Button>}
            {(r.status === 'SUBMITTED' || r.status === 'ENDORSED') && <Button type="button" size="sm" variant="ghost" loading={busyId === r.id} onClick={() => void act(r, 'reject')}>Reject</Button>}
            {r.status === 'APPROVED' && <Button type="button" size="sm" loading={busyId === r.id} onClick={() => void act(r, 'implement')}>Implement</Button>}
          </div>}</td>
        </tr>) : <TableEmptyRow colSpan={6} message="No promotion or transfer requests found." />}</tbody>
      </table></div>
    </Card>
  </div>
}
