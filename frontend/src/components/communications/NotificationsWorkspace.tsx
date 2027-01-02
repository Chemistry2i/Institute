import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { Bell, CalendarClock, CheckCircle2, FileText, RefreshCw, Send, ShieldCheck } from 'lucide-react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import toast from 'react-hot-toast'
import { maskDatabaseId } from '../../lib/formatters'
import { useAppContext } from '../../app-context'
import {
  admissionsApi,
  type ApiNotification,
  type ApiNotificationDeliveryHistory,
  type ApiNotificationSchedule,
  type ApiNotificationTemplate,
} from '../../admissions-api'
import { Badge, Button, Card, EmptyState, ErrorState, KpiCard, Skeleton, SortableTableHeader, sortTableRows, type TableSortDirection } from '../shared/ui'
import { CommunicationCampaigns } from './CommunicationCampaigns'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'

const categories: ApiNotification['category'][] = ['ACADEMIC', 'ADMISSIONS', 'FINANCE', 'DOCUMENTS', 'LIBRARY', 'SECURITY', 'GENERAL']
const automaticVariables = new Set(['firstName', 'lastName', 'email'])
const tabs = [
  { path: '/communications', label: 'Overview', icon: Bell },
  { path: '/communications/templates', label: 'Templates', icon: FileText },
  { path: '/communications/broadcasts', label: 'Campaigns', icon: Send },
  { path: '/communications/campaigns', label: 'Compose & schedule', icon: Send },
  { path: '/communications/delivery', label: 'Delivery history', icon: CalendarClock },
]

type TemplateDraft = {
  templateKey: string
  name: string
  category: ApiNotification['category']
  subjectTemplate: string
  bodyTemplate: string
  allowedVariables: string
}

const emptyTemplate: TemplateDraft = {
  templateKey: '',
  name: '',
  category: 'GENERAL',
  subjectTemplate: '',
  bodyTemplate: '',
  allowedVariables: 'firstName,lastName,email',
}

function toLocalDateTime(value: Date) {
  const local = new Date(value.getTime() - value.getTimezoneOffset() * 60000)
  return local.toISOString().slice(0, 16)
}

function templatePayload(draft: TemplateDraft) {
  return {
    templateKey: draft.templateKey.trim(),
    name: draft.name.trim(),
    category: draft.category,
    subjectTemplate: draft.subjectTemplate.trim(),
    bodyTemplate: draft.bodyTemplate.trim(),
    allowedVariables: [...new Set(draft.allowedVariables.split(',').map((value) => value.trim()).filter(Boolean))],
  }
}

function deliverySummary(notification: ApiNotification) {
  return notification.deliveries.map((delivery) => `${delivery.channel}: ${delivery.status.toLowerCase()}`).join(' · ')
}

export function NotificationsWorkspace() {
  const { can } = useAppContext()
  const canRead = can('communications.read')
  const location = useLocation()
  const navigate = useNavigate()
  const activeTab = tabs.find((tab) => tab.path === location.pathname)?.path ?? '/communications'
  const [notifications, setNotifications] = useState<ApiNotification[]>([])
  const [templates, setTemplates] = useState<ApiNotificationTemplate[]>([])
  const [schedules, setSchedules] = useState<ApiNotificationSchedule[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [saving, setSaving] = useState(false)
  const [templateDraft, setTemplateDraft] = useState<TemplateDraft>(emptyTemplate)
  const [editingTemplateId, setEditingTemplateId] = useState('')
  const [selectedTemplateId, setSelectedTemplateId] = useState('')
  const [variables, setVariables] = useState<Record<string, string>>({})
  const [channelEmail, setChannelEmail] = useState(true)
  const [channelSms, setChannelSms] = useState(false)
  const [recipientEmail, setRecipientEmail] = useState('')
  const [recipientPhone, setRecipientPhone] = useState('')
  const [frequency, setFrequency] = useState<ApiNotificationSchedule['frequency']>('ONCE')
  const [scheduleStart, setScheduleStart] = useState(toLocalDateTime(new Date(Date.now() + 3600000)))
  const [scheduleEnd, setScheduleEnd] = useState('')
  const [selectedHistory, setSelectedHistory] = useState<ApiNotificationDeliveryHistory | null>(null)
  const [deliveryFilter, setDeliveryFilter] = useState('ALL')
  const [templateSortKey, setTemplateSortKey] = useState<'name' | 'category' | 'variables' | 'active'>('name')
  const [templateSortDirection, setTemplateSortDirection] = useState<TableSortDirection>('ascending')
  const [scheduleSortKey, setScheduleSortKey] = useState<'template' | 'recipient' | 'channels' | 'frequency' | 'nextRunAt' | 'active'>('nextRunAt')
  const [scheduleSortDirection, setScheduleSortDirection] = useState<TableSortDirection>('ascending')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    if (!canRead) {
      setLoading(false)
      return () => { active = false }
    }
    void Promise.all([
      admissionsApi.notifications(),
      admissionsApi.notificationTemplates(),
      admissionsApi.notificationSchedules(),
    ]).then(([rows, templateRows, scheduleRows]) => {
      if (!active) return
      setNotifications(rows)
      setTemplates(templateRows)
      setSchedules(scheduleRows)
    }).catch((failure: unknown) => {
      if (active) setError(failure instanceof Error ? failure.message : 'Communications records could not be loaded.')
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey, canRead])

  const selectedTemplate = templates.find((template) => template.id === selectedTemplateId) ?? null
  const activeTemplates = templates.filter((template) => template.active)
  const failedCount = notifications.reduce((total, row) =>
    total + row.deliveries.filter((delivery) => delivery.status === 'FAILED').length, 0)
  const queuedCount = notifications.reduce((total, row) =>
    total + row.deliveries.filter((delivery) => delivery.status === 'QUEUE' || delivery.status === 'PROCESSING').length, 0)
  const deliveredCount = notifications.reduce((total, row) =>
    total + row.deliveries.filter((delivery) => delivery.channel === 'SMS' && delivery.status === 'DELIVERED').length, 0)

  const refresh = () => setReloadKey((key) => key + 1)

  const saveTemplate = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setSaving(true)
    try {
      const payload = templatePayload(templateDraft)
      const template = editingTemplateId
        ? await admissionsApi.updateNotificationTemplate(editingTemplateId, payload)
        : await admissionsApi.createNotificationTemplate(payload)
      setTemplates((current) => editingTemplateId
        ? current.map((row) => row.id === template.id ? template : row)
        : [...current, template].sort((a, b) => a.name.localeCompare(b.name)))
      setTemplateDraft(emptyTemplate)
      setEditingTemplateId('')
      toast.success(editingTemplateId ? 'Template updated.' : 'Template created.')
    } catch (failure) {
      toast.error(failure instanceof Error ? failure.message : 'Template could not be saved.')
    } finally {
      setSaving(false)
    }
  }

  const editTemplate = (template: ApiNotificationTemplate) => {
    setEditingTemplateId(template.id)
    setTemplateDraft({
      templateKey: template.templateKey,
      name: template.name,
      category: template.category,
      subjectTemplate: template.subjectTemplate,
      bodyTemplate: template.bodyTemplate,
      allowedVariables: template.allowedVariables.join(','),
    })
  }

  const toggleTemplate = async (template: ApiNotificationTemplate) => {
    try {
      const updated = await admissionsApi.setNotificationTemplateActive(template.id, !template.active)
      setTemplates((current) => current.map((row) => row.id === updated.id ? updated : row))
      toast.success(updated.active ? 'Template activated.' : 'Template archived.')
    } catch (failure) {
      toast.error(failure instanceof Error ? failure.message : 'Template status could not be updated.')
    }
  }

  const sendNotification = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!selectedTemplateId || (!channelEmail && !channelSms)) return
    setSaving(true)
    try {
      const item = await admissionsApi.createNotification({
        templateId: selectedTemplateId,
        recipient: recipientEmail.trim() || undefined,
        phone: recipientPhone.trim() || undefined,
        channels: [
          ...(channelEmail ? ['EMAIL' as const] : []),
          ...(channelSms ? ['SMS' as const] : []),
        ],
        variables,
      })
      setNotifications((current) => [item, ...current])
      setRecipientEmail('')
      setRecipientPhone('')
      setVariables({})
      toast.success('Notification queued for delivery.')
    } catch (failure) {
      toast.error(failure instanceof Error ? failure.message : 'Notification could not be queued.')
    } finally {
      setSaving(false)
    }
  }

  const createSchedule = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!selectedTemplateId || (!channelEmail && !channelSms)) return
    setSaving(true)
    try {
      const schedule = await admissionsApi.createNotificationSchedule({
        templateId: selectedTemplateId,
        recipient: recipientEmail.trim() || undefined,
        phone: recipientPhone.trim() || undefined,
        emailEnabled: channelEmail,
        smsEnabled: channelSms,
        variables,
        startsAt: new Date(scheduleStart).toISOString(),
        frequency,
        endsAt: frequency !== 'ONCE' && scheduleEnd ? new Date(scheduleEnd).toISOString() : undefined,
      })
      setSchedules((current) => [...current, schedule].sort((a, b) => a.nextRunAt.localeCompare(b.nextRunAt)))
      setVariables({})
      toast.success(frequency === 'ONCE' ? 'One-time notification scheduled.' : 'Recurring notification schedule created.')
    } catch (failure) {
      toast.error(failure instanceof Error ? failure.message : 'Schedule could not be created.')
    } finally {
      setSaving(false)
    }
  }

  const cancelSchedule = async (schedule: ApiNotificationSchedule) => {
    try {
      const updated = await admissionsApi.cancelNotificationSchedule(schedule.id)
      setSchedules((current) => current.map((row) => row.id === updated.id ? updated : row))
      toast.success('Schedule cancelled.')
    } catch (failure) {
      toast.error(failure instanceof Error ? failure.message : 'Schedule could not be cancelled.')
    }
  }

  const retryNotification = async (id: string) => {
    try {
      const updated = await admissionsApi.retryNotification(id)
      setNotifications((current) => current.map((row) => row.id === updated.id ? updated : row))
      toast.success('Failed channels requeued.')
    } catch (failure) {
      toast.error(failure instanceof Error ? failure.message : 'Failed notification could not be retried.')
    }
  }

  const loadHistory = async (id: string) => {
    try {
      setSelectedHistory(await admissionsApi.notificationDeliveryHistory(id))
    } catch (failure) {
      toast.error(failure instanceof Error ? failure.message : 'Delivery history could not be loaded.')
    }
  }

  const filteredNotifications = useMemo(() => notifications.filter((notification) =>
    deliveryFilter === 'ALL'
      || notification.deliveries.some((delivery) =>
        delivery.status === deliveryFilter || delivery.channel === deliveryFilter),
  ), [notifications, deliveryFilter])
  const sortedTemplates = sortTableRows(templates, (template) => {
    if (templateSortKey === 'variables') return template.allowedVariables.join(', ')
    if (templateSortKey === 'active') return template.active ? 'Active' : 'Archived'
    return template[templateSortKey]
  }, templateSortDirection)
  const sortedSchedules = sortTableRows(schedules, (schedule) => {
    if (scheduleSortKey === 'template') return templates.find((template) => template.id === schedule.templateId)?.name ?? schedule.templateId
    if (scheduleSortKey === 'recipient') return schedule.recipientEmail ?? schedule.recipientPhone
    if (scheduleSortKey === 'channels') return [schedule.emailEnabled && 'Email', schedule.smsEnabled && 'SMS'].filter(Boolean).join(' + ')
    if (scheduleSortKey === 'active') return schedule.active ? 'Active' : 'Inactive'
    return schedule[scheduleSortKey]
  }, scheduleSortDirection)
  const sortTemplatesBy = (key: string) => {
    const nextKey = key as typeof templateSortKey
    if (templateSortKey === nextKey) setTemplateSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setTemplateSortKey(nextKey); setTemplateSortDirection('ascending') }
  }
  const sortSchedulesBy = (key: string) => {
    const nextKey = key as typeof scheduleSortKey
    if (scheduleSortKey === nextKey) setScheduleSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setScheduleSortKey(nextKey); setScheduleSortDirection('ascending') }
  }

  if (!can('communications.view')) {
    return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={24} /></div>
      <h2>Permission required</h2><p>Your role does not have access to institutional communications.</p></Card>
  }

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading communications workspace">
      <Skeleton className="skeleton-profile-heading" /><Skeleton className="skeleton-profile-line" /><Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error) return <ErrorState title="Communications unavailable" description={error} onRetry={refresh} />

  const activeDeliveryTab = tabs.find((tab) => tab.path === activeTab) ?? tabs[0]
  return <>
    <div className="toolbar-actions notification-workspace-actions">
      <Button type="button" variant="outline" onClick={refresh}><RefreshCw size={14} />Refresh</Button>
    </div>
    <nav className="notification-tabs" aria-label="Communications sections">
      {tabs.map(({ path, label, icon: Icon }) => <Link key={path} to={path}
        className={`notification-tab ${activeTab === path ? 'notification-tab-active' : ''}`}>
        <Icon size={15} />{label}
      </Link>)}
    </nav>
    {!can('communications.read') && <Card className="permission-empty" role="alert">
      <h2>Read permission required</h2><p>Your role can open Communications but does not have permission to read delivery records or templates.</p>
    </Card>}
    {can('communications.read') && activeDeliveryTab.path === '/communications' && <>
      <section className="stats-grid">
        <KpiCard label="Awaiting delivery" value={`${queuedCount}`} detail="Queued or in progress" tone="blue" icon={Send} />
        <KpiCard label="Failed channels" value={`${failedCount}`} detail="Eligible for manual retry" tone="amber" icon={ShieldCheck} />
        <KpiCard label="Delivered SMS" value={`${deliveredCount}`} detail="Provider delivery confirmations" tone="teal" icon={CheckCircle2} />
        <KpiCard label="Active schedules" value={`${schedules.filter((row) => row.active).length}`} detail="One-time and recurring" tone="purple" icon={CalendarClock} />
      </section>
      <Card className="module-table-card">
        <div className="card-header"><div><h2>Recent notifications</h2><p>Latest 200 institutional messages and their delivery state.</p></div>
          {can('communications.write') && <Button type="button" onClick={() => navigate('/communications/campaigns')}><Send size={14} />Compose</Button>}
        </div>
        {notifications.length ? <NotificationDeliveryTable notifications={notifications.slice(0, 8)} canWrite={can('communications.write')}
          onRetry={retryNotification} onHistory={loadHistory} /> : <EmptyState title="No notifications yet" description="Create a message from a template to queue its delivery." />}
      </Card>
    </>}
    {can('communications.read') && activeDeliveryTab.path === '/communications/templates' && <div className="notification-workspace-grid">
      <Card className="module-table-card">
        <div className="card-header"><div><h2>Message templates</h2><p>Variables use double braces, for example {'{{firstName}}'}.</p></div></div>
        {templates.length ? <div className="table-responsive"><table className="data-table">
          <thead><tr>
            <SortableTableHeader label="Template" sortKey="name" activeSortKey={templateSortKey} direction={templateSortDirection} onSort={sortTemplatesBy} />
            <SortableTableHeader label="Category" sortKey="category" activeSortKey={templateSortKey} direction={templateSortDirection} onSort={sortTemplatesBy} />
            <SortableTableHeader label="Variables" sortKey="variables" activeSortKey={templateSortKey} direction={templateSortDirection} onSort={sortTemplatesBy} />
            <SortableTableHeader label="Status" sortKey="active" activeSortKey={templateSortKey} direction={templateSortDirection} onSort={sortTemplatesBy} />
            <th>Actions</th></tr></thead>
          <tbody>{sortedTemplates.map((template) => <tr key={template.id}>
            <td><strong>{template.name}</strong><small>{template.templateKey}</small></td>
            <td>{template.category}</td><td>{template.allowedVariables.join(', ') || 'None'}</td>
            <td><Badge tone={template.active ? 'success' : 'neutral'}>{template.active ? 'Active' : 'Archived'}</Badge></td>
            <td><div className="notification-actions">
              {can('communications.write') && <Button type="button" size="sm" variant="outline" onClick={() => editTemplate(template)}>Edit</Button>}
              {can('communications.write') && <Button type="button" size="sm" variant="outline" onClick={() => void toggleTemplate(template)}>{template.active ? 'Archive' : 'Activate'}</Button>}
            </div></td>
          </tr>)}</tbody>
        </table></div> : <EmptyState title="No message templates" description="Create an approved template before composing institutional communications." />}
      </Card>
      {can('communications.write') && <Card className="live-form-card">
        <div className="live-form-heading"><strong>{editingTemplateId ? 'Edit template' : 'Create template'}</strong></div>
        <form onSubmit={(event) => void saveTemplate(event)} className="notification-form">
          <label>Template key<input required maxLength={60} pattern="[A-Za-z0-9._-]{2,60}" value={templateDraft.templateKey}
            onChange={(event) => setTemplateDraft((draft) => ({ ...draft, templateKey: event.target.value }))} /></label>
          <label>Template name<input required maxLength={120} value={templateDraft.name}
            onChange={(event) => setTemplateDraft((draft) => ({ ...draft, name: event.target.value }))} /></label>
          <label>Category<select value={templateDraft.category} onChange={(event) => setTemplateDraft((draft) =>
            ({ ...draft, category: event.target.value as ApiNotification['category'] }))}>
            {categories.map((category) => <option key={category}>{category}</option>)}
          </select></label>
          <label>Allowed variables<input value={templateDraft.allowedVariables} placeholder="firstName,lastName,email,term"
            onChange={(event) => setTemplateDraft((draft) => ({ ...draft, allowedVariables: event.target.value }))} />
            <small>Comma-separated variable names. Account variables are filled automatically.</small>
          </label>
          <label>Subject template<input required maxLength={150} value={templateDraft.subjectTemplate}
            onChange={(event) => setTemplateDraft((draft) => ({ ...draft, subjectTemplate: event.target.value }))} /></label>
          <label>Message template<textarea required maxLength={4000} rows={6} value={templateDraft.bodyTemplate}
            onChange={(event) => setTemplateDraft((draft) => ({ ...draft, bodyTemplate: event.target.value }))} /></label>
          <div className="settings-actions"><Button type="submit" loading={saving}>{editingTemplateId ? 'Save changes' : 'Create template'}</Button>
            {editingTemplateId && <Button type="button" variant="outline" onClick={() => { setEditingTemplateId(''); setTemplateDraft(emptyTemplate) }}>Cancel edit</Button>}
          </div>
        </form>
      </Card>}
    </div>}
    {can('communications.read') && activeDeliveryTab.path === '/communications/broadcasts'
      && <CommunicationCampaigns templates={templates} />}
    {can('communications.read') && activeDeliveryTab.path === '/communications/campaigns' && <div className="notification-workspace-grid">
      {can('communications.write') ? <>
        <Card className="live-form-card">
          <div className="live-form-heading"><strong>Send a notification</strong></div>
          <form onSubmit={(event) => void sendNotification(event)} className="notification-form">
            <label>Message template<select required value={selectedTemplateId} onChange={(event) => { setSelectedTemplateId(event.target.value); setVariables({}) }}>
              <option value="">Select a template</option>{activeTemplates.map((template) => <option value={template.id} key={template.id}>{template.name} · {template.category}</option>)}
            </select></label>
            <label>Recipient email<input type="email" maxLength={180} value={recipientEmail} onChange={(event) => setRecipientEmail(event.target.value)} placeholder="Required for email; links preferences for existing accounts" /></label>
            <label>Recipient phone<PhoneNumberInput value={recipientPhone} onChange={setRecipientPhone} placeholder="Enter recipient number" />
              <small>SMS numbers must use international E.164 format.</small></label>
            <ChannelCheckboxes email={channelEmail} sms={channelSms} setEmail={setChannelEmail} setSms={setChannelSms} />
            <VariableFields template={selectedTemplate} values={variables} onChange={setVariables} />
            <Button type="submit" loading={saving} disabled={!selectedTemplateId || (!channelEmail && !channelSms)}>
              <Send size={14} />Queue message
            </Button>
          </form>
        </Card>
        <Card className="live-form-card">
          <div className="live-form-heading"><strong>Schedule a notification</strong></div>
          <form onSubmit={(event) => void createSchedule(event)} className="notification-form">
            <label>Message template<select required value={selectedTemplateId} onChange={(event) => { setSelectedTemplateId(event.target.value); setVariables({}) }}>
              <option value="">Select a template</option>{activeTemplates.map((template) => <option value={template.id} key={template.id}>{template.name} · {template.category}</option>)}
            </select></label>
            <label>Recipient email<input type="email" maxLength={180} value={recipientEmail} onChange={(event) => setRecipientEmail(event.target.value)} placeholder="Links preferences for existing accounts" /></label>
            <label>Recipient phone<PhoneNumberInput value={recipientPhone} onChange={setRecipientPhone} placeholder="Enter recipient number" />
              <small>SMS numbers must use international E.164 format.</small></label>
            <ChannelCheckboxes email={channelEmail} sms={channelSms} setEmail={setChannelEmail} setSms={setChannelSms} />
            <VariableFields template={selectedTemplate} values={variables} onChange={setVariables} />
            <label>Start at<input type="datetime-local" required value={scheduleStart} onChange={(event) => setScheduleStart(event.target.value)} /></label>
            <label>Repeat<select value={frequency} onChange={(event) => setFrequency(event.target.value as ApiNotificationSchedule['frequency'])}>
              <option value="ONCE">Once</option><option value="DAILY">Daily</option><option value="WEEKLY">Weekly</option><option value="MONTHLY">Monthly</option>
            </select></label>
            {frequency !== 'ONCE' && <label>End at (optional)<input type="datetime-local" value={scheduleEnd} onChange={(event) => setScheduleEnd(event.target.value)} />
            </label>}
            <Button type="submit" loading={saving} disabled={!selectedTemplateId || (!channelEmail && !channelSms)}>
              <CalendarClock size={14} />Create schedule
            </Button>
          </form>
        </Card>
      </> : <Card className="permission-empty"><h2>Write permission required</h2><p>Your role can read communications, but cannot create or schedule notifications.</p></Card>}
      <Card className="module-table-card notification-schedules-card">
        <div className="card-header"><div><h2>Schedules</h2><p>One-time and recurring message jobs.</p></div></div>
        {schedules.length ? <div className="table-responsive"><table className="data-table">
          <thead><tr>
            <SortableTableHeader label="Template" sortKey="template" activeSortKey={scheduleSortKey} direction={scheduleSortDirection} onSort={sortSchedulesBy} />
            <SortableTableHeader label="Recipient" sortKey="recipient" activeSortKey={scheduleSortKey} direction={scheduleSortDirection} onSort={sortSchedulesBy} />
            <SortableTableHeader label="Channels" sortKey="channels" activeSortKey={scheduleSortKey} direction={scheduleSortDirection} onSort={sortSchedulesBy} />
            <SortableTableHeader label="Frequency" sortKey="frequency" activeSortKey={scheduleSortKey} direction={scheduleSortDirection} onSort={sortSchedulesBy} />
            <SortableTableHeader label="Next run" sortKey="nextRunAt" activeSortKey={scheduleSortKey} direction={scheduleSortDirection} onSort={sortSchedulesBy} />
            <SortableTableHeader label="Status" sortKey="active" activeSortKey={scheduleSortKey} direction={scheduleSortDirection} onSort={sortSchedulesBy} />
            <th /></tr></thead>
          <tbody>{sortedSchedules.map((schedule) => <tr key={schedule.id}>
            <td>{templates.find((template) => template.id === schedule.templateId)?.name ?? maskDatabaseId(schedule.templateId)}</td>
            <td>{schedule.recipientEmail ?? schedule.recipientPhone ?? '—'}</td>
            <td>{[schedule.emailEnabled && 'Email', schedule.smsEnabled && 'SMS'].filter(Boolean).join(' + ')}</td>
            <td>{schedule.frequency}</td><td>{new Date(schedule.nextRunAt).toLocaleString()}</td>
            <td><Badge tone={schedule.active ? 'success' : 'neutral'}>{schedule.active ? 'Active' : 'Inactive'}</Badge></td>
            <td>{schedule.active && can('communications.write') && <Button type="button" size="sm" variant="outline" onClick={() => void cancelSchedule(schedule)}>Cancel</Button>}</td>
          </tr>)}</tbody>
        </table></div> : <EmptyState title="No schedules" description="Scheduled and recurring communications will be listed here." />}
      </Card>
    </div>}
    {can('communications.read') && activeDeliveryTab.path === '/communications/delivery' && <>
      <Card className="module-table-card">
        <div className="card-header"><div><h2>Delivery history</h2><p>Email sent means SMTP accepted the message; SMS is marked delivered only after a provider report.</p></div>
          <label className="notification-filter">Filter
            <select value={deliveryFilter} onChange={(event) => setDeliveryFilter(event.target.value)}>
              <option value="ALL">All channels and statuses</option><option value="QUEUE">Queued</option><option value="PROCESSING">Processing</option>
              <option value="SENT">Sent / accepted</option><option value="DELIVERED">Delivered</option><option value="FAILED">Failed</option>
              <option value="EMAIL">Email</option><option value="SMS">SMS</option>
            </select>
          </label>
        </div>
        {filteredNotifications.length ? <NotificationDeliveryTable notifications={filteredNotifications}
          canWrite={can('communications.write')} onRetry={retryNotification} onHistory={loadHistory} />
          : <EmptyState title="No matching delivery records" description="Try another channel or status filter." />}
      </Card>
      {selectedHistory && <Card className="module-table-card">
        <div className="card-header"><div><h2>Recipient delivery history</h2>
          <p>{selectedHistory.notification.recipient ?? selectedHistory.notification.recipientPhone} · {selectedHistory.notification.subject}</p>
        </div><Button type="button" size="sm" variant="outline" onClick={() => setSelectedHistory(null)}>Close</Button></div>
        <div className="notification-history-grid">
          <section><h3>Channel attempts</h3>{selectedHistory.deliveries.map((delivery) => <div className="live-report-operation-row" key={delivery.id}>
            <div><strong>{delivery.channel} · {delivery.status}</strong><small>{delivery.recipientAddress} · {delivery.attemptCount} attempt(s)
              {delivery.lastError ? ` · ${delivery.lastError}` : ''}</small></div>
            <time>{delivery.deliveredAt ? new Date(delivery.deliveredAt).toLocaleString() : delivery.sentAt ? new Date(delivery.sentAt).toLocaleString() : '—'}</time>
          </div>)}</section>
          <section><h3>Audit trail</h3>{selectedHistory.auditEvents.map((event) => <div className="live-report-operation-row" key={event.id}>
            <div><strong>{event.action.replace(/_/g, ' ')}</strong><small>{event.details} · {event.actorName || 'Unknown user'}</small></div>
            <time>{new Date(event.occurredAt).toLocaleString()}</time>
          </div>)}</section>
        </div>
      </Card>}
    </>}
  </>
}

function ChannelCheckboxes({ email, sms, setEmail, setSms }: {
  email: boolean; sms: boolean; setEmail: (value: boolean) => void; setSms: (value: boolean) => void
}) {
  return <fieldset className="notification-channel-options"><legend>Delivery channels</legend>
    <label><input type="checkbox" checked={email} onChange={(event) => setEmail(event.target.checked)} /> Email</label>
    <label><input type="checkbox" checked={sms} onChange={(event) => setSms(event.target.checked)} /> SMS</label>
    <small>Recipient channel and category preferences are enforced before dispatch.</small>
  </fieldset>
}

function VariableFields({ template, values, onChange }: {
  template: ApiNotificationTemplate | null; values: Record<string, string>
  onChange: (value: Record<string, string>) => void
}) {
  if (!template) return null
  const manual = template.allowedVariables.filter((variable) => !automaticVariables.has(variable))
  if (!manual.length) return <p className="notification-inline-note">Template uses account variables populated from the recipient account.</p>
  return <fieldset className="notification-variable-fields"><legend>Template variables</legend>
    {manual.map((variable) => <label key={variable}>{variable}
      <input required value={values[variable] ?? ''} onChange={(event) => onChange({ ...values, [variable]: event.target.value })} />
    </label>)}
  </fieldset>
}

function NotificationDeliveryTable({ notifications, canWrite, onRetry, onHistory }: {
  notifications: ApiNotification[]; canWrite: boolean
  onRetry: (id: string) => void; onHistory: (id: string) => void
}) {
  const [sortKey, setSortKey] = useState<'createdAt' | 'recipient' | 'subject' | 'category' | 'status'>('createdAt')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('descending')
  const sortedNotifications = sortTableRows(notifications, (notification) => {
    if (sortKey === 'recipient') return notification.recipient ?? notification.recipientPhone
    if (sortKey === 'status') return deliverySummary(notification)
    return notification[sortKey]
  }, sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection(nextKey === 'createdAt' ? 'descending' : 'ascending') }
  }
  return <div className="table-responsive"><table className="data-table">
    <thead><tr>
      <SortableTableHeader label="Created" sortKey="createdAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Recipient" sortKey="recipient" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Message" sortKey="subject" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Category" sortKey="category" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Channel status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Action</th></tr></thead>
    <tbody>{sortedNotifications.map((notification) => <tr key={notification.id}>
      <td>{new Date(notification.createdAt).toLocaleString()}</td>
      <td>{notification.recipient ?? notification.recipientPhone ?? '—'}</td>
      <td><strong>{notification.subject}</strong><small>{notification.body.slice(0, 100)}{notification.body.length > 100 ? '…' : ''}</small></td>
      <td>{notification.category}</td>
      <td>{deliverySummary(notification) || notification.status}
        {notification.deliveries.some((delivery) => delivery.lastError) && <small className="notification-error-text">
          {notification.deliveries.filter((delivery) => delivery.lastError).map((delivery) => delivery.lastError).join(' · ')}
        </small>}
      </td>
      <td><div className="notification-actions">
        <Button type="button" size="sm" variant="outline" onClick={() => onHistory(notification.id)}>History</Button>
        {canWrite && notification.deliveries.some((delivery) => delivery.status === 'FAILED')
          && <Button type="button" size="sm" variant="outline" onClick={() => onRetry(notification.id)}>Retry failed</Button>}
      </div></td>
    </tr>)}</tbody>
  </table></div>
}
