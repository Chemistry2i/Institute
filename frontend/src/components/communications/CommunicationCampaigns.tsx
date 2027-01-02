import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { CalendarClock, Check, Megaphone, Pencil, RefreshCw, Send, ShieldCheck, X } from 'lucide-react'
import toast from 'react-hot-toast'
import { confirmAction, promptInput } from '../../lib/alerts'
import {
  admissionsApi,
  type ApiCommunicationAudienceOption,
  type ApiCommunicationAudienceType,
  type ApiCommunicationCampaign,
  type ApiNotificationTemplate,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ContentSkeleton, EmptyState, ErrorState, SortableTableHeader, sortTableRows, type TableSortDirection } from '../shared/ui'

const automaticVariables = new Set(['firstName', 'lastName', 'email'])

function localDateTime(value: Date) {
  const adjusted = new Date(value.getTime() - value.getTimezoneOffset() * 60000)
  return adjusted.toISOString().slice(0, 16)
}

function statusTone(status: ApiCommunicationCampaign['status']) {
  if (status === 'DISPATCHED') return 'success'
  if (status === 'REJECTED' || status === 'CANCELLED') return 'danger'
  if (status === 'PENDING_APPROVAL' || status === 'SCHEDULED') return 'warning'
  return status === 'APPROVED' ? 'info' : 'neutral'
}

export function CommunicationCampaigns({ templates }: { templates: ApiNotificationTemplate[] }) {
  const { can } = useAppContext()
  const canWrite = can('communications.write')
  const canApprove = can('communications.approve')
  const [campaigns, setCampaigns] = useState<ApiCommunicationCampaign[]>([])
  const [audiences, setAudiences] = useState<ApiCommunicationAudienceOption[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [saving, setSaving] = useState(false)
  const [busyId, setBusyId] = useState('')
  const [editing, setEditing] = useState<ApiCommunicationCampaign | null>(null)
  const [name, setName] = useState('')
  const [templateId, setTemplateId] = useState('')
  const [audienceType, setAudienceType] = useState<ApiCommunicationAudienceType>('ALL_ACTIVE')
  const [audienceRole, setAudienceRole] = useState('')
  const [variables, setVariables] = useState<Record<string, string>>({})
  const [scheduleValues, setScheduleValues] = useState<Record<string, string>>({})
  const [sortKey, setSortKey] = useState<'name' | 'audience' | 'status' | 'delivery' | 'scheduledAt'>('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.communicationCampaigns(),
      admissionsApi.communicationCampaignAudiences(),
    ]).then(([campaignRows, audienceResult]) => {
      if (!active) return
      setCampaigns(campaignRows)
      setAudiences(audienceResult.options)
    }).catch((failure: unknown) => {
      if (active) setError(failure instanceof Error ? failure.message : 'Campaign records could not be loaded.')
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const activeTemplates = templates.filter((template) => template.active || template.id === templateId)
  const selectedTemplate = activeTemplates.find((template) => template.id === templateId) ?? null
  const manualVariables = useMemo(() =>
    selectedTemplate?.allowedVariables.filter((variable) => !automaticVariables.has(variable)) ?? [],
  [selectedTemplate])
  const selectedAudience = audiences.find((option) => option.type === audienceType
    && (audienceType === 'ALL_ACTIVE' || option.roleName === audienceRole))
  const canSave = canWrite && name.trim() && templateId && selectedAudience
    && manualVariables.every((variable) => (variables[variable] ?? '').trim())
  const sortedCampaigns = sortTableRows(campaigns, (campaign) => {
    if (sortKey === 'audience') return campaign.audienceRole ?? campaign.audienceType
    if (sortKey === 'delivery') return campaign.pendingDeliveries
    if (sortKey === 'scheduledAt') return campaign.scheduledAt ?? campaign.dispatchedAt ?? campaign.createdAt
    return campaign[sortKey]
  }, sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }

  const clearForm = () => {
    setEditing(null)
    setName('')
    setTemplateId('')
    setAudienceType('ALL_ACTIVE')
    setAudienceRole('')
    setVariables({})
  }

  const edit = (campaign: ApiCommunicationCampaign) => {
    setEditing(campaign)
    setName(campaign.name)
    setTemplateId(campaign.templateId)
    setAudienceType(campaign.audienceType)
    setAudienceRole(campaign.audienceRole ?? '')
    setVariables(campaign.variables)
  }

  const saveDraft = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!selectedAudience) return
    setSaving(true)
    try {
      const payload = {
        name: name.trim(), templateId, audienceType,
        audienceRole: audienceType === 'ROLE' ? audienceRole : null,
        variables,
      }
      const result = editing
        ? await admissionsApi.updateCommunicationCampaign(editing.id, payload)
        : await admissionsApi.createCommunicationCampaign(payload)
      setCampaigns((current) => editing
        ? current.map((campaign) => campaign.id === result.id ? result : campaign)
        : [result, ...current])
      clearForm()
      toast.success(editing ? 'Campaign draft updated.' : 'Campaign draft created.')
    } catch (failure) {
      toast.error(failure instanceof Error ? failure.message : 'Campaign draft could not be saved.')
    } finally {
      setSaving(false)
    }
  }

  const updateCampaign = async (id: string, action: () => Promise<ApiCommunicationCampaign>, success: string) => {
    setBusyId(id)
    try {
      const updated = await action()
      setCampaigns((current) => current.map((campaign) => campaign.id === updated.id ? updated : campaign))
      if (editing?.id === id && updated.status !== 'DRAFT' && updated.status !== 'REJECTED') clearForm()
      toast.success(success)
    } catch (failure) {
      toast.error(failure instanceof Error ? failure.message : 'Campaign action could not be completed.')
    } finally {
      setBusyId('')
    }
  }

  const submitForApproval = (campaign: ApiCommunicationCampaign) =>
    updateCampaign(campaign.id, () => admissionsApi.submitCommunicationCampaign(campaign.id),
      'Campaign submitted for independent approval.')

  const decide = async (campaign: ApiCommunicationCampaign, approved: boolean) => {
    const note = await promptInput({
      title: approved ? 'Approve campaign' : 'Reject campaign',
      label: approved ? 'Approval note (optional)' : 'Rejection reason',
      placeholder: approved ? 'Optional note' : 'e.g. Update target audience or message copy',
      confirmText: approved ? 'Approve' : 'Reject',
      required: !approved,
      tone: approved ? 'primary' : 'danger',
      multiline: true,
    })
    if (note === null) return
    void updateCampaign(campaign.id,
      () => admissionsApi.decideCommunicationCampaign(campaign.id, approved, note),
      approved ? 'Campaign approved.' : 'Campaign returned for revision.')
  }

  const dispatch = async (campaign: ApiCommunicationCampaign) => {
    const ok = await confirmAction({
      title: 'Queue communication campaign?',
      text: `Queue this campaign for up to ${campaign.estimatedAudience} active accounts? Email preferences will be honored.`,
      confirmText: 'Queue campaign',
      tone: 'warning',
    })
    if (!ok) return
    void updateCampaign(campaign.id, () => admissionsApi.dispatchCommunicationCampaign(campaign.id),
      'Campaign queued for eligible recipients.')
  }

  const schedule = (campaign: ApiCommunicationCampaign) => {
    const value = scheduleValues[campaign.id]
    if (!value) {
      toast.error('Choose a future send time.')
      return
    }
    void updateCampaign(campaign.id,
      () => admissionsApi.scheduleCommunicationCampaign(campaign.id, new Date(value).toISOString()),
      'Campaign scheduled.')
  }

  if (loading) return <Card><ContentSkeleton label="Loading communication campaigns" /></Card>
  if (error) return <ErrorState title="Campaigns unavailable" description={error}
    onRetry={() => setReloadKey((key) => key + 1)} />

  return <div className="communication-campaign-workspace">
    {canWrite && <Card className="live-form-card">
      <div className="live-form-heading"><strong>{editing ? 'Edit campaign draft' : 'Create communication campaign'}</strong>
        {editing && <Button type="button" size="sm" variant="ghost" onClick={clearForm}><X size={14} />Cancel edit</Button>}
      </div>
      <p className="communication-campaign-help">Campaign content is snapshot from the selected template, independently approved, and sent only to active accounts that allow email for its category.</p>
      <form className="communication-campaign-form" onSubmit={(event) => void saveDraft(event)}>
        <label>Campaign name<input maxLength={140} required value={name} onChange={(event) => setName(event.target.value)} /></label>
        <label>Message template<select required value={templateId} onChange={(event) => {
          setTemplateId(event.target.value)
          setVariables({})
        }}>
          <option value="">Select an active template</option>
          {activeTemplates.map((template) => <option key={template.id} value={template.id}>{template.name} · {template.category}</option>)}
        </select></label>
        <label>Audience<select value={audienceType} onChange={(event) => {
          const next = event.target.value as ApiCommunicationAudienceType
          setAudienceType(next)
          if (next === 'ROLE') setAudienceRole(audiences.find((option) => option.type === 'ROLE')?.roleName ?? '')
        }}>
          {audiences.filter((option) => option.type === 'ALL_ACTIVE').map((option) =>
            <option key={option.type} value={option.type}>{option.label} · {option.activeRecipients}</option>)}
          <option value="ROLE">Accounts with a role…</option>
        </select></label>
        {audienceType === 'ROLE' && <label>Role<select required value={audienceRole}
          onChange={(event) => setAudienceRole(event.target.value)}>
          <option value="">Select a role audience</option>
          {audiences.filter((option) => option.type === 'ROLE').map((option) =>
            <option key={option.roleName} value={option.roleName ?? ''}>{option.label} · {option.activeRecipients}</option>)}
        </select></label>}
        {manualVariables.map((variable) => <label key={variable}>{variable}<input required value={variables[variable] ?? ''}
          onChange={(event) => setVariables((current) => ({ ...current, [variable]: event.target.value }))} /></label>)}
        {selectedTemplate && <div className="communication-campaign-preview">
          <strong>Message preview</strong><span>Subject: {selectedTemplate.subjectTemplate}</span>
          <p>{selectedTemplate.bodyTemplate}</p>
        </div>}
        {selectedAudience && <p className="communication-campaign-audience">{selectedAudience.activeRecipients} active account(s) currently match this audience. Final delivery skips accounts that have disabled email for this category.</p>}
        <div className="settings-actions">
          <Button type="submit" loading={saving} disabled={!canSave}><Megaphone size={14} />{editing ? 'Save draft' : 'Create draft'}</Button>
        </div>
      </form>
    </Card>}

    <Card className="module-table-card">
      <div className="card-header"><div><h2>Campaign register</h2><p>Drafts require a separate approver before dispatch or scheduling.</p></div>
        <Button type="button" variant="outline" size="sm" onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14} />Refresh</Button>
      </div>
      {campaigns.length ? <div className="table-responsive"><table className="data-table communication-campaign-table">
        <thead><tr>
          <SortableTableHeader label="Campaign" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Audience" sortKey="audience" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Delivery" sortKey="delivery" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Schedule / decision" sortKey="scheduledAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <th>Actions</th></tr></thead>
        <tbody>{sortedCampaigns.map((campaign) => <tr key={campaign.id}>
          <td><strong>{campaign.name}</strong><small>{campaign.reference} · {campaign.category} · {new Date(campaign.createdAt).toLocaleString()}</small></td>
          <td>{campaign.audienceType === 'ALL_ACTIVE' ? 'All active accounts' : campaign.audienceRole?.replace(/_/g, ' ')}
            <small>{campaign.estimatedAudience} currently match · {campaign.recipientCount} queued</small></td>
          <td><Badge tone={statusTone(campaign.status)}>{campaign.status.replace(/_/g, ' ')}</Badge></td>
          <td><span>{campaign.pendingDeliveries} pending · {campaign.sentDeliveries} accepted</span>
            <small>{campaign.failedDeliveries} failed · {campaign.deliveredDeliveries} confirmed</small></td>
          <td>{campaign.scheduledAt ? new Date(campaign.scheduledAt).toLocaleString()
            : campaign.decisionNote || (campaign.dispatchedAt ? new Date(campaign.dispatchedAt).toLocaleString() : '—')}</td>
          <td><div className="communication-campaign-actions">
            {canWrite && (campaign.status === 'DRAFT' || campaign.status === 'REJECTED') && <>
              <Button type="button" size="sm" variant="ghost" onClick={() => edit(campaign)}><Pencil size={13} />Edit</Button>
              <Button type="button" size="sm" variant="outline" disabled={busyId === campaign.id}
                onClick={() => void submitForApproval(campaign)}><Send size={13} />Submit</Button>
            </>}
            {canApprove && campaign.status === 'PENDING_APPROVAL' && <>
              <Button type="button" size="sm" variant="outline" disabled={busyId === campaign.id}
                onClick={() => decide(campaign, true)}><Check size={13} />Approve</Button>
              <Button type="button" size="sm" variant="danger" disabled={busyId === campaign.id}
                onClick={() => decide(campaign, false)}>Reject</Button>
            </>}
            {canWrite && campaign.status === 'APPROVED' && <>
              <Button type="button" size="sm" variant="outline" disabled={busyId === campaign.id}
                onClick={() => dispatch(campaign)}><Send size={13} />Send now</Button>
              <div className="communication-campaign-schedule">
                <input aria-label={`Schedule ${campaign.name}`} type="datetime-local"
                  min={localDateTime(new Date(Date.now() + 60000))} value={scheduleValues[campaign.id] ?? ''}
                  onChange={(event) => setScheduleValues((current) => ({ ...current, [campaign.id]: event.target.value }))} />
                <Button type="button" size="sm" variant="ghost" disabled={busyId === campaign.id}
                  onClick={() => schedule(campaign)}><CalendarClock size={13} />Schedule</Button>
              </div>
            </>}
            {canWrite && campaign.status === 'SCHEDULED' && <Button type="button" size="sm" variant="outline"
              disabled={busyId === campaign.id} onClick={() => void updateCampaign(campaign.id,
                () => admissionsApi.cancelCommunicationCampaign(campaign.id), 'Scheduled campaign cancelled.')}>
              <X size={13} />Cancel schedule</Button>}
            {campaign.status === 'DISPATCHED' && <a className="communication-campaign-link" href="/communications/delivery">
              <ShieldCheck size={13} />Delivery logs</a>}
          </div></td>
        </tr>)}</tbody>
      </table></div> : <EmptyState title="No campaigns yet" description="Create a campaign draft from a template, choose its audience, and submit it for approval." />}
    </Card>
  </div>
}
