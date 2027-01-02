import { useEffect, useState } from 'react'
import { Copy } from 'lucide-react'
import toast from 'react-hot-toast'
import { confirmAction } from '../../lib/alerts'
import {
  admissionsApi,
  type ApiConfigurationBaseline,
  type ApiConfigurationBaselineRequest,
  type ApiCurrentUser,
  type ApiInstitutionalPolicy,
  type ApiInstitutionalRules,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, EmptyNotice, TableSkeleton } from '../shared/ui'

async function copyToClipboard(value: string, label: string) {
  try {
    await navigator.clipboard.writeText(value)
    toast.success(`Copied ${label}`)
  } catch {
    toast.error(`Could not copy ${label}.`)
  }
}

const checkLabels: Record<string, string> = {
  'document-storage': 'Document storage configuration',
  smtp: 'SMTP configuration',
  sms: 'SMS integration',
  'jwt-secret': 'JWT signing secret configuration',
  'database-credential': 'Database credential presence',
  'smtp-credential': 'SMTP credential presence',
  backup: 'Backup provider configuration',
}

function messageOf(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

export function ConfigurationBaselinePage() {
  const { can } = useAppContext()
  const canRead = can('administration.read') || can('administration.manage')
  const canManage = can('administration.manage')
  const [baseline, setBaseline] = useState<ApiConfigurationBaseline | null>(null)
  const [requests, setRequests] = useState<ApiConfigurationBaselineRequest[]>([])
  const [currentUser, setCurrentUser] = useState<ApiCurrentUser | null>(null)
  const [rules, setRules] = useState<ApiInstitutionalRules | null>(null)
  const [policies, setPolicies] = useState<ApiInstitutionalPolicy[]>([])
  const [reason, setReason] = useState('')
  const [decisionReason, setDecisionReason] = useState('')
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    if (!canRead) return
    let active = true
    setLoading(true)
    setError('')
    const requestList = canManage ? admissionsApi.configurationBaselineRequests() : Promise.resolve([])
    const user = canManage ? admissionsApi.currentUser() : Promise.resolve(null)
    void Promise.all([
      admissionsApi.configurationBaseline(),
      requestList,
      user,
      admissionsApi.institutionalRules().catch(() => null),
      admissionsApi.institutionalPolicies().catch(() => [] as ApiInstitutionalPolicy[]),
    ])
      .then(([snapshot, baselineRequests, identity, instRules, instPolicies]) => {
        if (!active) return
        setBaseline(snapshot)
        setRequests(baselineRequests)
        setCurrentUser(identity)
        setRules(instRules)
        setPolicies(instPolicies)
      })
      .catch((failure: unknown) => {
        if (!active) return
        const detail = messageOf(failure, 'Configuration baseline information could not be loaded.')
        setError(detail)
        toast.error(detail)
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [canRead, canManage, reloadKey])

  const createRequest = async () => {
    if (!reason.trim()) {
      setError('Enter why this deployment baseline is being proposed.')
      return
    }
    setBusy(true)
    setError('')
    try {
      await admissionsApi.requestConfigurationBaseline(reason.trim())
      setReason('')
      setReloadKey((key) => key + 1)
      toast.success('Baseline approval requested.')
    } catch (failure) {
      const detail = messageOf(failure, 'Baseline approval could not be requested.')
      setError(detail)
      toast.error(detail)
    } finally {
      setBusy(false)
    }
  }

  const decide = async (item: ApiConfigurationBaselineRequest, approved: boolean) => {
    if (!decisionReason.trim()) {
      setError('Enter a reason for the baseline decision.')
      return
    }
    if (approved) {
      const ok = await confirmAction({
        title: 'Approve configuration baseline?',
        text: 'Make this captured configuration snapshot the approved deployment baseline?',
        confirmText: 'Approve baseline',
        tone: 'primary',
      })
      if (!ok) return
    }
    setBusy(true)
    setError('')
    try {
      await admissionsApi.decideConfigurationBaseline(item.id, approved, decisionReason.trim())
      setDecisionReason('')
      setReloadKey((key) => key + 1)
      toast.success(approved ? 'Configuration baseline approved.' : 'Configuration baseline rejected.')
    } catch (failure) {
      const detail = messageOf(failure, 'Baseline decision could not be saved.')
      setError(detail)
      toast.error(detail)
    } finally {
      setBusy(false)
    }
  }

  if (!canRead) return <Card className="permission-empty" role="alert">
    <h2>Permission required</h2><p>Your role cannot review configuration baselines.</p>
  </Card>

  return <div className="system-admin-workspace">
    <div className="system-admin-actions-only">
      <Button type="button" variant="outline" disabled={loading} onClick={() => setReloadKey((key) => key + 1)}>Refresh</Button>
    </div>
    <div className="retention-safety-note" role="note">
      Only configuration status values are stored; secrets and credential values are never included. Connectivity checks are excluded from this comparison.
    </div>
    {error && <p className="system-admin-error" role="alert">{error}</p>}
    {loading || !baseline ? <TableSkeleton rows={5} columns={3} label="Loading configuration baseline" /> : <>
      <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Approved baseline comparison</h2>
          <p>Checked {new Date(baseline.checkedAt).toLocaleString()}</p></div>
          {baseline.baselineAvailable && <Badge tone={baseline.drifts.length ? 'warning' : 'success'}>
            {baseline.drifts.length ? `${baseline.drifts.length} drift${baseline.drifts.length === 1 ? '' : 's'}` : 'No drift detected'}
          </Badge>}
        </div>
        {!baseline.baselineAvailable ? <EmptyNotice>No approved deployment baseline is available.</EmptyNotice> : <>
          <p className="system-admin-muted">Approved {baseline.approvedAt ? new Date(baseline.approvedAt).toLocaleString() : '—'}
            {baseline.approvedBy ? ` by ${baseline.approvedBy}` : ''}{baseline.approvalReason ? ` · ${baseline.approvalReason}` : ''}</p>
          <div className="table-responsive"><table className="data-table">
            <thead><tr><th>Configuration check</th><th>Approved</th><th>Current</th><th>Comparison</th></tr></thead>
            <tbody>{Array.from(new Set([
              ...Object.keys(baseline.approvedSnapshot),
              ...Object.keys(baseline.currentSnapshot),
            ])).map((key) => {
              const approved = baseline.approvedSnapshot[key] ?? 'Not recorded'
              const status = baseline.currentSnapshot[key] ?? 'Not reported'
              const drifted = approved !== status
              return <tr key={key}><td>{checkLabels[key] ?? key}</td><td>{approved}</td><td>{status}</td>
                <td><Badge tone={drifted ? 'warning' : 'success'}>{drifted ? 'Drift' : 'Matches'}</Badge></td></tr>
            })}</tbody>
          </table></div>
        </>}
      </Card>
      {canManage && rules && <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Institutional academic & lifecycle rules</h2>
          <p>Configurable progression thresholds, credit limits, retake policy, deferment limits, and self-service profile rules.</p></div></div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.updateInstitutionalRules({
            minProbationGpa: Number(form.get('minProbationGpa')),
            maxConsecutiveProbations: Number(form.get('maxConsecutiveProbations')),
            maxCreditsPerSemester: Number(form.get('maxCreditsPerSemester')),
            retakeFeeAmount: Number(form.get('retakeFeeAmount')),
            lateRegistrationFeeAmount: Number(form.get('lateRegistrationFeeAmount')),
            retakeGradePolicy: String(form.get('retakeGradePolicy')),
            defermentMaxSemesters: Number(form.get('defermentMaxSemesters')),
            allowSelfProfileUpdate: form.get('allowSelfProfileUpdate') === 'on',
          }).then((saved) => { setRules(saved); toast.success('Institutional rules saved.') })
            .catch((err) => toast.error(messageOf(err, 'Could not save institutional rules.')))
        }}>
          <label>Minimum probation GPA<input name="minProbationGpa" type="number" step="0.01" min="0" max="5" defaultValue={rules.minProbationGpa} required /></label>
          <label>Max consecutive probations<input name="maxConsecutiveProbations" type="number" min="1" max="6" defaultValue={rules.maxConsecutiveProbations} required /></label>
          <label>Max credits per semester<input name="maxCreditsPerSemester" type="number" min="1" max="60" defaultValue={rules.maxCreditsPerSemester} required /></label>
          <label>Default retake fee<input name="retakeFeeAmount" type="number" step="0.01" min="0" defaultValue={rules.retakeFeeAmount} required /></label>
          <label>Late registration fee<input name="lateRegistrationFeeAmount" type="number" step="0.01" min="0" defaultValue={rules.lateRegistrationFeeAmount ?? 50000} required /></label>
          <label>Retake grade policy<select name="retakeGradePolicy" defaultValue={rules.retakeGradePolicy}><option value="REPLACE">Replace original grade</option><option value="AVERAGE">Average attempts</option><option value="CAP_PASS">Cap at pass mark</option></select></label>
          <label>Max deferment semesters<input name="defermentMaxSemesters" type="number" min="1" max="8" defaultValue={rules.defermentMaxSemesters} required /></label>
          <label className="settings-inline-toggle"><input name="allowSelfProfileUpdate" type="checkbox" defaultChecked={rules.allowSelfProfileUpdate} /> Allow student profile update requests</label>
          <div className="modal-form-wide"><Button type="submit">Save institutional rules</Button></div>
        </form>
      </Card>}

      {canManage && <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Institutional policies ({policies.length})</h2>
          <p>Manage and publish official institutional policies and governance regulations.</p></div></div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.createInstitutionalPolicy({
            policyCode: String(form.get('policyCode')).trim(),
            title: String(form.get('title')).trim(),
            category: String(form.get('category')).trim(),
            versionNumber: Number(form.get('versionNumber')),
            effectiveDate: String(form.get('effectiveDate')) || undefined,
            summary: String(form.get('summary')).trim(),
          }).then(() => { toast.success('Policy created.'); setReloadKey((k) => k + 1) })
            .catch((err) => toast.error(messageOf(err, 'Could not create policy.')))
        }}>
          <label>Policy code<input name="policyCode" required placeholder="e.g. POL-ACAD-01" /></label>
          <label>Title<input name="title" required placeholder="Academic Progression & Probation Policy" /></label>
          <label>Category<input name="category" required defaultValue="Academic" /></label>
          <label>Version<input name="versionNumber" type="number" min="1" defaultValue="1" required /></label>
          <label>Effective date<input name="effectiveDate" type="date" /></label>
          <label className="modal-form-wide">Summary<input name="summary" required maxLength={1200} /></label>
          <div className="modal-form-wide"><Button type="submit">Create policy</Button></div>
        </form>
        {policies.length > 0 && <div className="table-responsive"><table className="data-table">
          <thead><tr><th>Code</th><th>Title</th><th>Category</th><th>Version</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>{policies.map((p) => <tr key={p.id}>
            <td className="reference-code"><span className="copyable-id"><span>{p.policyCode}</span><button type="button" className="copyable-id-btn" title={`Copy ${p.policyCode}`} aria-label={`Copy ${p.policyCode}`} onClick={() => void copyToClipboard(p.policyCode, p.policyCode)}><Copy size={12} /></button></span></td><td><strong>{p.title}</strong></td><td>{p.category}</td><td>v{p.versionNumber}</td>
            <td><Badge tone={p.status === 'PUBLISHED' ? 'success' : p.status === 'ARCHIVED' ? 'neutral' : 'warning'}>{p.status}</Badge></td>
            <td>{p.status !== 'PUBLISHED' && <Button type="button" size="sm" onClick={() => void admissionsApi.updateInstitutionalPolicyStatus(p.id, 'PUBLISHED').then(() => { toast.success('Policy published.'); setReloadKey((k) => k + 1) })}>Publish</Button>}</td>
          </tr>)}</tbody>
        </table></div>}
      </Card>}

      {canManage && <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Propose a baseline</h2>
          <p>Captures current redacted statuses. A different administrator must approve it before it becomes active.</p></div></div>
        <label className="baseline-reason-field">Deployment/change rationale
          <textarea value={reason} onChange={(event) => setReason(event.target.value)} maxLength={500}
            rows={2} placeholder="Identify the approved deployment/configuration change" />
        </label>
        <Button type="button" disabled={busy || !reason.trim()} onClick={() => void createRequest()}>
          Propose current configuration
        </Button>
      </Card>}
      {canManage && rules && <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Institutional academic & lifecycle rules</h2>
          <p>Configurable progression thresholds, credit limits, retake policy, deferment limits, and self-service profile rules.</p></div></div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.updateInstitutionalRules({
            minProbationGpa: Number(form.get('minProbationGpa')),
            maxConsecutiveProbations: Number(form.get('maxConsecutiveProbations')),
            maxCreditsPerSemester: Number(form.get('maxCreditsPerSemester')),
            retakeFeeAmount: Number(form.get('retakeFeeAmount')),
            lateRegistrationFeeAmount: Number(form.get('lateRegistrationFeeAmount')),
            retakeGradePolicy: String(form.get('retakeGradePolicy')),
            defermentMaxSemesters: Number(form.get('defermentMaxSemesters')),
            allowSelfProfileUpdate: form.get('allowSelfProfileUpdate') === 'on',
          }).then((saved) => { setRules(saved); toast.success('Institutional rules saved.') })
            .catch((err) => toast.error(messageOf(err, 'Could not save institutional rules.')))
        }}>
          <label>Minimum probation GPA<input name="minProbationGpa" type="number" step="0.01" min="0" max="5" defaultValue={rules.minProbationGpa} required /></label>
          <label>Max consecutive probations<input name="maxConsecutiveProbations" type="number" min="1" max="6" defaultValue={rules.maxConsecutiveProbations} required /></label>
          <label>Max credits per semester<input name="maxCreditsPerSemester" type="number" min="1" max="60" defaultValue={rules.maxCreditsPerSemester} required /></label>
          <label>Default retake fee<input name="retakeFeeAmount" type="number" step="0.01" min="0" defaultValue={rules.retakeFeeAmount} required /></label>
          <label>Late registration fee<input name="lateRegistrationFeeAmount" type="number" step="0.01" min="0" defaultValue={rules.lateRegistrationFeeAmount ?? 50000} required /></label>
          <label>Retake grade policy<select name="retakeGradePolicy" defaultValue={rules.retakeGradePolicy}><option value="REPLACE">Replace original grade</option><option value="AVERAGE">Average attempts</option><option value="CAP_PASS">Cap at pass mark</option></select></label>
          <label>Max deferment semesters<input name="defermentMaxSemesters" type="number" min="1" max="8" defaultValue={rules.defermentMaxSemesters} required /></label>
          <label className="settings-inline-toggle"><input name="allowSelfProfileUpdate" type="checkbox" defaultChecked={rules.allowSelfProfileUpdate} /> Allow student profile update requests</label>
          <div className="modal-form-wide"><Button type="submit">Save institutional rules</Button></div>
        </form>
      </Card>}

      {canManage && <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Institutional policies ({policies.length})</h2>
          <p>Manage and publish official institutional policies and governance regulations.</p></div></div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.createInstitutionalPolicy({
            policyCode: String(form.get('policyCode')).trim(),
            title: String(form.get('title')).trim(),
            category: String(form.get('category')).trim(),
            versionNumber: Number(form.get('versionNumber')),
            effectiveDate: String(form.get('effectiveDate')) || undefined,
            summary: String(form.get('summary')).trim(),
          }).then(() => { toast.success('Policy created.'); setReloadKey((k) => k + 1) })
            .catch((err) => toast.error(messageOf(err, 'Could not create policy.')))
        }}>
          <label>Policy code<input name="policyCode" required placeholder="e.g. POL-ACAD-01" /></label>
          <label>Title<input name="title" required placeholder="Academic Progression & Probation Policy" /></label>
          <label>Category<input name="category" required defaultValue="Academic" /></label>
          <label>Version<input name="versionNumber" type="number" min="1" defaultValue="1" required /></label>
          <label>Effective date<input name="effectiveDate" type="date" /></label>
          <label className="modal-form-wide">Summary<input name="summary" required maxLength={1200} /></label>
          <div className="modal-form-wide"><Button type="submit">Create policy</Button></div>
        </form>
        {policies.length > 0 && <div className="table-responsive"><table className="data-table">
          <thead><tr><th>Code</th><th>Title</th><th>Category</th><th>Version</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>{policies.map((p) => <tr key={p.id}>
            <td className="reference-code"><span className="copyable-id"><span>{p.policyCode}</span><button type="button" className="copyable-id-btn" title={`Copy ${p.policyCode}`} aria-label={`Copy ${p.policyCode}`} onClick={() => void copyToClipboard(p.policyCode, p.policyCode)}><Copy size={12} /></button></span></td><td><strong>{p.title}</strong></td><td>{p.category}</td><td>v{p.versionNumber}</td>
            <td><Badge tone={p.status === 'PUBLISHED' ? 'success' : p.status === 'ARCHIVED' ? 'neutral' : 'warning'}>{p.status}</Badge></td>
            <td>{p.status !== 'PUBLISHED' && <Button type="button" size="sm" onClick={() => void admissionsApi.updateInstitutionalPolicyStatus(p.id, 'PUBLISHED').then(() => { toast.success('Policy published.'); setReloadKey((k) => k + 1) })}>Publish</Button>}</td>
          </tr>)}</tbody>
        </table></div>}
      </Card>}

      {canManage && <Card className="system-admin-panel">
        <div className="card-header"><div><h2>Baseline approval history</h2><p>Only approved snapshots become active.</p></div></div>
        <label className="baseline-reason-field">Decision reason
          <input value={decisionReason} onChange={(event) => setDecisionReason(event.target.value)}
            maxLength={500} placeholder="Required for approval or rejection" />
        </label>
        {requests.length ? <div className="table-responsive"><table className="data-table">
          <thead><tr><th>Proposal</th><th>Status</th><th>Decision</th></tr></thead>
          <tbody>{requests.map((item) => {
            const canDecide = item.status === 'PENDING' && currentUser?.id !== item.requestedBy
            return <tr key={item.id}>
              <td><strong>{item.reason}</strong><small>Requested {new Date(item.requestedAt).toLocaleString()} by {item.requestedBy}</small>
                {item.decisionReason && <small>Decision note: {item.decisionReason}</small>}</td>
              <td><Badge tone={item.status === 'APPROVED' ? 'success' : item.status === 'REJECTED' ? 'danger' : 'warning'}>{item.status}</Badge></td>
              <td>{canDecide
                ? <div className="system-admin-table-actions">
                  <Button type="button" size="sm" disabled={busy || !decisionReason.trim()}
                    onClick={() => void decide(item, true)}>Approve</Button>
                  <Button type="button" size="sm" variant="outline" disabled={busy || !decisionReason.trim()}
                    onClick={() => void decide(item, false)}>Reject</Button>
                </div>
                : item.status === 'PENDING' ? <span className="system-admin-muted">Awaiting another administrator</span> : '—'}</td>
            </tr>
          })}</tbody>
        </table></div> : <EmptyNotice>No baseline approval requests have been submitted.</EmptyNotice>}
      </Card>}
    </>}
  </div>
}
