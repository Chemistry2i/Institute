import { useEffect, useState, type FormEvent } from 'react'
import { ExternalLink, Film, RefreshCw, Video, X } from 'lucide-react'
import toast from 'react-hot-toast'
import { promptInput } from '../../lib/alerts'
import { maskDatabaseId } from '../../lib/formatters'
import { admissionsApi, type ApiLearningCourseSpace, type ApiVideoConferenceSession } from '../../admissions-api'
import { Badge, Button, Card, SortableTableHeader, TableEmptyRow, TableRowActions, sortTableRows, type TableSortDirection } from '../shared/ui'

export function VideoConferencePanel({ offerings, canManage }: { offerings: ApiLearningCourseSpace[]; canManage: boolean }) {
  const [sessions, setSessions] = useState<ApiVideoConferenceSession[]>([])
  const [busy, setBusy] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)
  const [sortKey, setSortKey] = useState<'title' | 'course' | 'provider' | 'scheduledStart' | 'duration' | 'status'>('title')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')

  useEffect(() => {
    void admissionsApi.videoSessions().then(setSessions).catch(() => setSessions([]))
  }, [reloadKey])

  const offeringIds = new Set(offerings.map((o) => o.offeringId))
  const visible = sessions.filter((s) => offeringIds.size === 0 || offeringIds.has(s.offeringId))
  const offeringLabel = (id: string) => {
    const found = offerings.find((o) => o.offeringId === id)
    return found ? `${found.courseCode} — ${found.courseTitle}` : 'Course offering'
  }
  const sortedVisible = sortTableRows(visible, (session) => {
    if (sortKey === 'course') return offeringLabel(session.offeringId)
    if (sortKey === 'duration') return session.durationMinutes
    return session[sortKey]
  }, sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }

  const createSession = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const formElement = e.currentTarget
    const form = new FormData(formElement)
    setBusy(true)
    try {
      const scheduled = String(form.get('scheduledStart') || '')
      await admissionsApi.createVideoSession({
        offeringId: String(form.get('offeringId')),
        provider: String(form.get('provider')),
        title: String(form.get('title')).trim(),
        joinUrl: String(form.get('joinUrl') || '').trim() || undefined,
        hostUrl: String(form.get('hostUrl') || '').trim() || undefined,
        passcode: String(form.get('passcode') || '').trim() || undefined,
        scheduledStart: scheduled.length === 16 ? `${scheduled}:00` : scheduled,
        durationMinutes: Number(form.get('durationMinutes') || 60),
      })
      toast.success('Video session scheduled.')
      formElement.reset()
      setReloadKey((key) => key + 1)
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not schedule video session.')
    } finally { setBusy(false) }
  }

  const cancelSession = async (id: string) => {
    try {
      await admissionsApi.cancelVideoSession(id)
      toast.success('Video session cancelled.')
      setReloadKey((key) => key + 1)
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not cancel video session.')
    }
  }

  const attachRecording = async (session: ApiVideoConferenceSession) => {
    const url = await promptInput({
      title: `Attach recording for "${session.title}"`,
      label: 'Recording URL',
      placeholder: 'https://...',
      confirmText: 'Attach recording',
      tone: 'primary',
    })
    if (!url?.trim()) return
    try {
      await admissionsApi.attachVideoRecording(session.id, url.trim())
      toast.success('Recording attached.')
      setReloadKey((key) => key + 1)
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not attach recording.')
    }
  }

  return <Card className="module-table-card" style={{ gridColumn: '1 / -1' }}>
    <div className="table-card-head">
      <div><h4><Video size={16} /> Video sessions ({visible.length})</h4><p>Scheduled live classes and their join links.</p></div>
      <Button type="button" size="sm" variant="outline" onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14} /> Refresh</Button>
    </div>
    {canManage && <form className="modal-form-grid" onSubmit={(e) => void createSession(e)}>
      <label>Course offering<select name="offeringId" required defaultValue="">
        <option value="" disabled>Select course offering</option>
        {offerings.filter((o) => o.active).map((o) => <option key={o.offeringId} value={o.offeringId}>{o.courseCode} — {o.courseTitle}</option>)}
      </select></label>
      <label>Provider<select name="provider" defaultValue="ZOOM"><option value="ZOOM">Zoom</option><option value="TEAMS">Microsoft Teams</option><option value="BBB">BigBlueButton</option><option value="MANUAL">Manual link</option></select></label>
      <label className="modal-form-wide">Session title<input name="title" required maxLength={200} placeholder="e.g. Week 5 revision class" /></label>
      <label>Scheduled start<input name="scheduledStart" type="datetime-local" required /></label>
      <label>Duration (minutes)<input name="durationMinutes" type="number" min="5" max="600" defaultValue={60} required /></label>
      <label>Meeting passcode (optional)<input name="passcode" maxLength={80} /></label>
      <label>BBB host URL (BigBlueButton only)<input name="hostUrl" type="url" placeholder="https://bbb.institution.edu" /></label>
      <label className="modal-form-wide">Join URL override (required for Manual; otherwise generated)<input name="joinUrl" type="url" placeholder="https://…" /></label>
      <div className="modal-form-wide"><Button type="submit" loading={busy}>Schedule session</Button></div>
    </form>}
    <div className="table-responsive"><table className="data-table live-data-table">
      <thead><tr>
        <SortableTableHeader label="Title" sortKey="title" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        <SortableTableHeader label="Course" sortKey="course" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        <SortableTableHeader label="Provider" sortKey="provider" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        <SortableTableHeader label="Scheduled" sortKey="scheduledStart" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        <SortableTableHeader label="Duration" sortKey="duration" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        <th>Actions</th>
      </tr></thead>
      <tbody>{sortedVisible.length ? sortedVisible.map((s) => <tr key={s.id}>
        <td><strong>{s.title}</strong><small className="reference-code">{maskDatabaseId(s.meetingId)}</small></td>
        <td>{offeringLabel(s.offeringId)}</td>
        <td><Badge tone="info">{s.provider}</Badge></td>
        <td>{new Date(s.scheduledStart).toLocaleString()}</td>
        <td>{s.durationMinutes} min</td>
        <td><Badge tone={s.status === 'CANCELLED' ? 'danger' : s.status === 'COMPLETED' ? 'neutral' : 'success'}>{s.status}</Badge>{s.recordingUrl && <><br /><a href={s.recordingUrl} target="_blank" rel="noopener noreferrer">Recording</a></>}</td>
        <td><TableRowActions actions={[
          ...(s.status !== 'CANCELLED' ? [{ label: 'Join video session', icon: ExternalLink, tone: 'info' as const, onClick: () => window.open(s.joinUrl, '_blank', 'noopener') }] : []),
          ...(canManage && s.status === 'SCHEDULED' ? [
            { label: 'Attach recording URL', icon: Film, onClick: () => void attachRecording(s) },
            { label: 'Cancel video session', icon: X, tone: 'danger' as const, confirmMessage: `Cancel "${s.title}"?`, onClick: () => void cancelSession(s.id) },
          ] : []),
        ]} /></td>
      </tr>) : <TableEmptyRow colSpan={7} message="No video sessions scheduled for these courses yet." />}</tbody>
    </table></div>
  </Card>
}
