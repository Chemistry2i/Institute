import { useEffect, useState, type FormEvent } from 'react'
import { Check, CreditCard, MapPin, Plus, RefreshCw, RotateCcw, X } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiProgramme } from '../admissions-api'
import { promptInput } from '../lib/alerts'
import { Badge, Button, Card, ErrorState, KpiCard, TableEmptyRow, TableRowActions, TableSkeleton } from './ui'
import { ModalShell } from './ModuleWorkspace'

type DistrictQuotaRow = {
  id: string
  intake: string
  programmeId: string
  district: string
  sponsorshipScheme: string
  seatQuota: number
  scoreBonus: number
  active: boolean
}

type AdmissionRefundRow = {
  id: string
  applicationId: string
  paymentReference: string
  amount: number
  currency: string
  reason: string
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'PAID_OUT'
  requestedBy: string | null
  reviewedBy: string | null
  decisionNote: string | null
  payoutReference: string | null
  requestedAt: string
  reviewedAt: string | null
  paidOutAt: string | null
}

function refundTone(status: AdmissionRefundRow['status']): 'success' | 'warning' | 'danger' | 'neutral' {
  if (status === 'PAID_OUT' || status === 'APPROVED') return 'success'
  if (status === 'REJECTED') return 'danger'
  return 'warning'
}

export function AdmissionsDistrictQuotasPanel({
  programmes,
  intakes,
  canManage,
}: {
  programmes: ApiProgramme[]
  intakes: string[]
  canManage: boolean
}) {
  const [rows, setRows] = useState<DistrictQuotaRow[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [modalOpen, setModalOpen] = useState(false)
  const [saving, setSaving] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)

  const refresh = () => setReloadKey((k) => k + 1)
  const programmeName = (id: string) => programmes.find((p) => p.id === id)?.name ?? id

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi
      .admissionDistrictQuotas()
      .then((data) => {
        if (active) setRows(data)
      })
      .catch((err) => {
        if (active) setError(err instanceof Error ? err.message : 'District quotas could not be loaded.')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [reloadKey])

  const submitQuota = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setSaving(true)
    try {
      await admissionsApi.upsertAdmissionDistrictQuota({
        intake: String(form.get('intake')).trim(),
        programmeId: String(form.get('programmeId')),
        district: String(form.get('district')).trim(),
        sponsorshipScheme: String(form.get('sponsorshipScheme') || 'DISTRICT_QUOTA').trim(),
        seatQuota: Number(form.get('seatQuota') || 0),
        scoreBonus: Number(form.get('scoreBonus') || 0),
        active: form.get('active') === 'on',
      })
      toast.success('District quota saved.')
      setModalOpen(false)
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not save district quota.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      <div className="staff-directory-controls" style={{ justifyContent: 'space-between' }}>
        <div>
          <strong style={{ fontSize: 15 }}>District quotas &amp; sponsorship schemes</strong>
          <div style={{ fontSize: 12.5, color: 'var(--text-muted, #64748b)' }}>
            Configure reserved seats and affirmative score adjustments per intake, programme, and district.
          </div>
        </div>
        <div className="staff-directory-actions">
          <Button type="button" variant="outline" size="sm" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
          {canManage && (
            <Button type="button" size="sm" onClick={() => setModalOpen(true)}><Plus size={14} /> Add / update quota</Button>
          )}
        </div>
      </div>

      {error && <ErrorState title="District quotas unavailable" description={error} onRetry={refresh} />}
      {loading ? <TableSkeleton rows={4} columns={6} label="Loading district quotas" /> : (
        <Card className="live-table-card">
          <div className="table-responsive">
            <table className="data-table live-data-table">
              <thead>
                <tr>
                  <th>Intake</th>
                  <th>Programme</th>
                  <th>District</th>
                  <th>Scheme</th>
                  <th>Seat quota</th>
                  <th>Score bonus</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {rows.length ? rows.map((row) => (
                  <tr key={row.id}>
                    <td>{row.intake}</td>
                    <td><strong>{programmeName(row.programmeId)}</strong></td>
                    <td><MapPin size={13} style={{ verticalAlign: 'middle', marginRight: 4 }} />{row.district}</td>
                    <td><Badge tone="neutral">{row.sponsorshipScheme.replace(/_/g, ' ')}</Badge></td>
                    <td>{row.seatQuota}</td>
                    <td>{row.scoreBonus > 0 ? `+${row.scoreBonus}` : '0'}</td>
                    <td><Badge tone={row.active ? 'success' : 'neutral'}>{row.active ? 'Active' : 'Inactive'}</Badge></td>
                  </tr>
                )) : <TableEmptyRow colSpan={7} message="No district quotas configured yet." />}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      {modalOpen && (
        <ModalShell
          title="Add or update district quota"
          description="Saves a quota rule keyed by intake, programme, district, and sponsorship scheme."
          icon={<MapPin size={20} />}
          onClose={() => !saving && setModalOpen(false)}
          footer={
            <>
              <Button type="button" variant="ghost" disabled={saving} onClick={() => setModalOpen(false)}>Cancel</Button>
              <Button type="submit" form="district-quota-form" loading={saving}>Save quota</Button>
            </>
          }
        >
          <form id="district-quota-form" className="modal-form-grid" onSubmit={(e) => void submitQuota(e)}>
            <label>Intake
              <input name="intake" list="admissions-quota-intakes" required maxLength={120} placeholder="e.g. August 2026" />
              <datalist id="admissions-quota-intakes">
                {intakes.map((intake) => <option key={intake} value={intake} />)}
              </datalist>
            </label>
            <label>Programme
              <select name="programmeId" required defaultValue="">
                <option value="" disabled>Select programme</option>
                {programmes.map((p) => <option key={p.id} value={p.id}>{p.code} · {p.name}</option>)}
              </select>
            </label>
            <label>District<input name="district" required maxLength={120} placeholder="e.g. Gulu" /></label>
            <label>Sponsorship scheme
              <select name="sponsorshipScheme" defaultValue="DISTRICT_QUOTA">
                <option value="DISTRICT_QUOTA">District Quota</option>
                <option value="GOVERNMENT">Government</option>
                <option value="SPORTS">Sports</option>
                <option value="DISABILITY">Disability Support</option>
                <option value="SCHOLARSHIP">Scholarship</option>
              </select>
            </label>
            <label>Seat quota<input name="seatQuota" type="number" min="0" defaultValue="5" required /></label>
            <label>Score bonus<input name="scoreBonus" type="number" step="0.1" min="0" max="20" defaultValue="0" /></label>
            <label className="settings-inline-toggle modal-form-wide">
              <input type="checkbox" name="active" defaultChecked /> Active quota rule
            </label>
          </form>
        </ModalShell>
      )}
    </div>
  )
}

export function AdmissionsFeeRefundsPanel({ canApprove }: { canApprove: boolean }) {
  const [rows, setRows] = useState<AdmissionRefundRow[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  const refresh = () => setReloadKey((k) => k + 1)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi
      .admissionFeeRefunds()
      .then((data) => {
        if (active) setRows(data)
      })
      .catch((err) => {
        if (active) setError(err instanceof Error ? err.message : 'Admission fee refunds could not be loaded.')
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [reloadKey])

  const decide = async (row: AdmissionRefundRow, approved: boolean) => {
    const note = await promptInput({
      title: approved ? `Approve refund (${row.paymentReference})` : `Reject refund (${row.paymentReference})`,
      label: approved ? 'Decision note (optional)' : 'Reason for rejection',
      placeholder: approved ? 'Verified payment eligibility for refund' : 'Explain why this refund was declined',
      confirmText: approved ? 'Approve refund' : 'Reject refund',
      tone: approved ? 'primary' : 'danger',
      multiline: true,
    })
    if (note === null) return
    if (!approved && !note.trim()) {
      toast.error('A reason is required when rejecting a refund.')
      return
    }
    try {
      await admissionsApi.decideAdmissionFeeRefund(row.id, approved, note.trim() || undefined)
      toast.success(approved ? 'Refund approved.' : 'Refund rejected.')
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Refund decision failed.')
    }
  }

  const recordPayout = async (row: AdmissionRefundRow) => {
    const payoutReference = await promptInput({
      title: `Record payout (${row.paymentReference})`,
      label: 'Bank transfer / disbursement reference',
      placeholder: 'e.g. EFT-2026-00412',
      confirmText: 'Mark paid out',
      tone: 'primary',
    })
    if (!payoutReference?.trim()) return
    try {
      await admissionsApi.payoutAdmissionFeeRefund(row.id, payoutReference.trim())
      toast.success('Refund payout recorded.')
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not record refund payout.')
    }
  }

  const pendingCount = rows.filter((r) => r.status === 'PENDING').length
  const approvedCount = rows.filter((r) => r.status === 'APPROVED').length
  const paidCount = rows.filter((r) => r.status === 'PAID_OUT').length

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      <section className="stats-grid module-kpi-strip">
        <KpiCard label="Total refunds" value={String(rows.length)} detail="Linked to admission fees" tone="blue" icon={RotateCcw} />
        <KpiCard label="Pending review" value={String(pendingCount)} detail="Separation of duties enforced" tone="amber" icon={RotateCcw} />
        <KpiCard label="Approved" value={String(approvedCount)} detail="Awaiting payout reference" tone="teal" icon={Check} />
        <KpiCard label="Paid out" value={String(paidCount)} detail="Completed disbursements" tone="purple" icon={CreditCard} />
      </section>

      <div className="staff-directory-controls" style={{ justifyContent: 'space-between' }}>
        <strong style={{ fontSize: 15 }}>Admission fee refund audit trail</strong>
        <Button type="button" variant="outline" size="sm" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
      </div>

      {error && <ErrorState title="Refunds unavailable" description={error} onRetry={refresh} />}
      {loading ? <TableSkeleton rows={4} columns={6} label="Loading admission fee refunds" /> : (
        <Card className="live-table-card">
          <div className="table-responsive">
            <table className="data-table live-data-table">
              <thead>
                <tr>
                  <th>Payment ref</th>
                  <th>Amount</th>
                  <th>Reason</th>
                  <th>Status</th>
                  <th>Requested</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {rows.length ? rows.map((row) => (
                  <tr key={row.id}>
                    <td className="reference-code">{row.paymentReference}</td>
                    <td><strong>{row.amount.toLocaleString()} {row.currency}</strong></td>
                    <td>
                      {row.reason}
                      {row.decisionNote && <div><small>Note: {row.decisionNote}</small></div>}
                      {row.payoutReference && <div><small>Payout: {row.payoutReference}</small></div>}
                    </td>
                    <td><Badge tone={refundTone(row.status)}>{row.status.replace(/_/g, ' ')}</Badge></td>
                    <td>{new Date(row.requestedAt).toLocaleDateString()}</td>
                    <td>
                      <TableRowActions actions={[
                        ...(row.status === 'PENDING' && canApprove ? [
                          { label: 'Approve refund', icon: Check, tone: 'success' as const, onClick: () => void decide(row, true) },
                          { label: 'Reject refund', icon: X, tone: 'danger' as const, onClick: () => void decide(row, false) },
                        ] : []),
                        ...(row.status === 'APPROVED' && canApprove ? [
                          { label: 'Record payout reference', icon: CreditCard, tone: 'success' as const, onClick: () => void recordPayout(row) },
                        ] : []),
                      ]} />
                    </td>
                  </tr>
                )) : <TableEmptyRow colSpan={6} message="No admission fee refunds requested yet." />}
              </tbody>
            </table>
          </div>
        </Card>
      )}
    </div>
  )
}
