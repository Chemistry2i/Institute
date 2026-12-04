import { useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiCurrentUser,
  type ApiRetentionApproval,
  type ApiRetentionPolicy,
  type ApiRetentionPreview,
} from '../admissions-api'
import { useAppContext } from '../app-context'
import { Badge, Button, Card, EmptyNotice, TableSkeleton } from './ui'

function messageOf(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

export function RetentionOperationsPage() {
  const { can } = useAppContext()
  const canManage = can('administration.manage')
  const [policy, setPolicy] = useState<ApiRetentionPolicy | null>(null)
  const [approvals, setApprovals] = useState<ApiRetentionApproval[]>([])
  const [currentUser, setCurrentUser] = useState<ApiCurrentUser | null>(null)
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [retentionDays, setRetentionDays] = useState('')
  const [enabled, setEnabled] = useState(false)
  const [policyReason, setPolicyReason] = useState('')
  const [requestReason, setRequestReason] = useState('')
  const [decisionReason, setDecisionReason] = useState('')
  const [preview, setPreview] = useState<ApiRetentionPreview | null>(null)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.retentionPolicies(),
      admissionsApi.retentionApprovals(),
      admissionsApi.currentUser(),
    ]).then(([policies, requests, user]) => {
      if (!active) return
      const currentPolicy = policies[0] ?? null
      setPolicy(currentPolicy)
      setApprovals(requests)
      setCurrentUser(user)
      if (currentPolicy) {
        setRetentionDays(String(currentPolicy.retentionDays))
        setEnabled(currentPolicy.enabled)
        setPolicyReason(currentPolicy.reason)
      }
    }).catch((failure: unknown) => {
      if (!active) return
      const detail = messageOf(failure, 'Retention controls could not be loaded.')
      setError(detail)
      toast.error(detail)
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const savePolicy = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const days = Number(retentionDays)
    if (!Number.isInteger(days) || days < 1 || days > 36500) {
      setError('Retention must be a whole number between 1 and 36,500 days.')
      return
    }
    setBusy(true)
    setError('')
    try {
      const payload = { retentionDays: days, enabled, reason: policyReason.trim() }
      if (policy) await admissionsApi.updateRetentionPolicy(policy.id, payload)
      else await admissionsApi.createRetentionPolicy(payload)
      setPreview(null)
      setReloadKey((key) => key + 1)
      toast.success('Retention policy saved.')
    } catch (failure) {
      const detail = messageOf(failure, 'Retention policy could not be saved.')
      setError(detail)
      toast.error(detail)
    } finally {
      setBusy(false)
    }
  }

  const runPreview = async () => {
    if (!policy) return
    setBusy(true)
    setError('')
    try {
      setPreview(await admissionsApi.previewRetentionPolicy(policy.id))
    } catch (failure) {
      const detail = messageOf(failure, 'Retention dry-run could not be completed.')
      setError(detail)
      toast.error(detail)
    } finally {
      setBusy(false)
    }
  }

  const requestApproval = async () => {
    if (!policy) return
    if (!requestReason.trim()) {
      setError('Enter why this retention review requires approval.')
      return
    }
    setBusy(true)
    setError('')
    try {
      await admissionsApi.requestRetentionApproval(policy.id, requestReason.trim())
      setRequestReason('')
      setReloadKey((key) => key + 1)
      toast.success('Independent retention approval requested.')
    } catch (failure) {
      const detail = messageOf(failure, 'Retention approval could not be requested.')
      setError(detail)
      toast.error(detail)
    } finally {
      setBusy(false)
    }
  }

  const decideApproval = async (item: ApiRetentionApproval, approved: boolean) => {
    if (!decisionReason.trim()) {
      setError('Enter a reason for the approval decision.')
      return
    }
    setBusy(true)
    setError('')
    try {
      await admissionsApi.decideRetentionApproval(item.id, approved, decisionReason.trim())
      setDecisionReason('')
      setReloadKey((key) => key + 1)
      toast.success(approved ? 'Retention review approved. No data was deleted.' : 'Retention review rejected.')
    } catch (failure) {
      const detail = messageOf(failure, 'Retention approval decision could not be saved.')
      setError(detail)
      toast.error(detail)
    } finally {
      setBusy(false)
    }
  }

  return <div className="system-admin-workspace">
    <div className="admissions-page-heading system-admin-heading">
      <div><div className="eyebrow">Platform governance</div><h2>Data retention review</h2>
        <p>Configure audit-event retention and review a dry-run candidate count. This workflow does not delete data.</p></div>
      <Button type="button" variant="outline" disabled={loading} onClick={() => setReloadKey((key) => key + 1)}>Refresh</Button>
    </div>
    <div className="retention-safety-note" role="note">
      Deletion and automated cleanup are not enabled. Approval records an independent review only; it does not authorize or execute deletion.
    </div>
    {error && <p className="system-admin-error" role="alert">{error}</p>}
    {loading ? <TableSkeleton rows={3} columns={3} label="Loading retention controls" /> : <>
      {canManage && <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Audit-event retention policy</h2>
          <p>No retention period is preselected. Choose a policy based on your institution's requirements.</p></div>
          <Badge tone={enabled ? 'success' : 'neutral'}>{enabled ? 'Enabled' : 'Disabled'}</Badge>
        </div>
        <form className="retention-policy-form" onSubmit={(event) => void savePolicy(event)}>
          <label>Retain records for (days)
            <input type="number" min={1} max={36500} step={1} value={retentionDays}
              onChange={(event) => setRetentionDays(event.target.value)} required />
          </label>
          <label className="maintenance-publish-toggle">
            <input type="checkbox" checked={enabled} onChange={(event) => setEnabled(event.target.checked)} />
            Enable for review
          </label>
          <label className="retention-reason-field">Policy rationale
            <textarea value={policyReason} onChange={(event) => setPolicyReason(event.target.value)}
              maxLength={500} rows={2} required />
          </label>
          <div className="system-admin-table-actions">
            <Button type="submit" disabled={busy}>{busy ? 'Saving…' : policy ? 'Save policy' : 'Create policy'}</Button>
            <Button type="button" variant="outline" disabled={busy || !policy} onClick={() => void runPreview()}>Run dry-run</Button>
          </div>
        </form>
        {preview && <div className="retention-preview" role="status">
          <strong>Dry-run result: {preview.candidateCount.toLocaleString()} candidate audit event(s)</strong>
          <span>Generated {new Date(preview.generatedAt).toLocaleString()} · cutoff {new Date(preview.cutoffAt).toLocaleString()}</span>
          <p>{preview.disclosure}</p>
        </div>}
        {policy?.enabled && <div className="retention-approval-request">
          <label>Approval request rationale
            <input value={requestReason} onChange={(event) => setRequestReason(event.target.value)}
              maxLength={500} placeholder="Why is independent review required?" />
          </label>
          <Button type="button" variant="outline" disabled={busy} onClick={() => void requestApproval()}>
            Request independent approval
          </Button>
        </div>}
      </Card>}
      <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Approval history</h2><p>Approvals are review records only; no retention action is run.</p></div></div>
        {approvals.length ? <div className="table-responsive"><table className="data-table">
          <thead><tr><th>Request</th><th>Dry-run snapshot</th><th>Status</th>{canManage && <th>Decision</th>}</tr></thead>
          <tbody>{approvals.map((item) => {
            const canDecide = canManage && item.status === 'PENDING' && currentUser?.id !== item.requestedBy
            return <tr key={item.id}>
              <td><strong>{new Date(item.requestedAt).toLocaleString()}</strong><small>Requester {item.requestedBy}</small>
                {item.requestReason && <small>Request note: {item.requestReason}</small>}
                {item.decisionReason && <small>Decision note: {item.decisionReason}</small>}</td>
              <td>{item.candidateCount.toLocaleString()} audit events before {new Date(item.cutoffAt).toLocaleString()}
                <small>Policy snapshot: {item.retentionDaysSnapshot} days</small></td>
              <td><Badge tone={item.status === 'APPROVED' ? 'success' : item.status === 'REJECTED' ? 'danger' : 'warning'}>{item.status}</Badge></td>
              {canManage && <td>{canDecide
                ? <div className="retention-decision-actions">
                  <Button type="button" size="sm" disabled={busy} onClick={() => void decideApproval(item, true)}>Approve review</Button>
                  <Button type="button" size="sm" variant="outline" disabled={busy} onClick={() => void decideApproval(item, false)}>Reject</Button>
                </div>
                : item.status === 'PENDING' && item.requestedBy === currentUser?.id
                  ? <span className="system-admin-muted">Awaiting another administrator</span> : '—'}</td>}
            </tr>
          })}</tbody>
        </table></div> : <EmptyNotice>No retention approval requests have been submitted.</EmptyNotice>}
      </Card>
    </>}
  </div>
}
