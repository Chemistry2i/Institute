import { useEffect, useState, type FormEvent } from 'react'
import { BookOpen, ClipboardList, FileText, RefreshCw } from 'lucide-react'
import toast from 'react-hot-toast'
import { promptInput } from '../../lib/alerts'
import {
  admissionsApi,
  type ApiLearningCourseSpace,
  type ApiLearningResource,
  type ApiStudentLearningAssignment,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'
import { VideoConferencePanel } from '../academics/VideoConferencePanel'

type Tab = 'resources' | 'assignments'

function errorText(error: unknown) {
  return error instanceof Error ? error.message : 'Learning records could not be loaded.'
}

export function StudentLearningPage() {
  const { can } = useAppContext()
  const [tab, setTab] = useState<Tab>('assignments')
  const [courses, setCourses] = useState<ApiLearningCourseSpace[]>([])
  const [resources, setResources] = useState<ApiLearningResource[]>([])
  const [assignments, setAssignments] = useState<ApiStudentLearningAssignment[]>([])
  const [selectedAssignment, setSelectedAssignment] = useState<ApiStudentLearningAssignment | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    if (!can('student:self:read')) return
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.studentLearningCourses(),
      admissionsApi.studentLearningResources(),
      admissionsApi.studentLearningAssignments(),
    ]).then(([courseRows, resourceRows, assignmentRows]) => {
      if (!active) return
      setCourses(courseRows)
      setResources(resourceRows)
      setAssignments(assignmentRows)
    }).catch((caught) => {
      if (active) setError(errorText(caught))
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [can, reloadKey])

  if (!can('student:self:read')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Sign in with a student account to access your learning space.</p></Card>
  }

  return <div className="student-learning-workspace">
    <div className="module-toolbar">
      <div className="student-learning-heading"><BookOpen size={20} /><span><strong>My learning</strong><small>{courses.length} registered course spaces</small></span></div>
      <Button type="button" variant="outline" size="sm" disabled={loading} onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14} /> Refresh</Button>
    </div>
    <div className="student-learning-tabs" role="tablist" aria-label="My learning">
      <button type="button" role="tab" aria-selected={tab === 'assignments'} className={tab === 'assignments' ? 'active' : ''} onClick={() => setTab('assignments')}>
        <ClipboardList size={15} /> Assignments
      </button>
      <button type="button" role="tab" aria-selected={tab === 'resources'} className={tab === 'resources' ? 'active' : ''} onClick={() => setTab('resources')}>
        <FileText size={15} /> Resources
      </button>
    </div>
    {loading ? <Card><ContentSkeleton label="Loading your learning records" /></Card> :
      error ? <ErrorState title="Learning records unavailable" description={error} onRetry={() => setReloadKey((key) => key + 1)} /> :
      tab === 'resources' ? <StudentResources resources={resources} /> :
      <StudentAssignments assignments={assignments} onSubmit={setSelectedAssignment} />}
    {!loading && !error && <VideoConferencePanel offerings={courses} canManage={false} />}
    {selectedAssignment && <SubmissionModal assignment={selectedAssignment} onClose={() => setSelectedAssignment(null)}
      onSaved={(saved) => {
        setAssignments((current) => current.map((assignment) => assignment.id === saved.id ? saved : assignment))
        setSelectedAssignment(null)
      }} />}
  </div>
}

function StudentResources({ resources }: { resources: ApiLearningResource[] }) {
  return <div className="student-learning-cards">
    {resources.length ? resources.map((resource) => <Card key={resource.id} className="student-learning-card">
      <div className="student-learning-card-heading"><FileText size={18} /><Badge tone="success">published</Badge></div>
      <small>{resource.courseCode} · {resource.courseTitle}</small><h2>{resource.title}</h2><p>{resource.description}</p>
      <a href={resource.url} target="_blank" rel="noopener noreferrer">Open learning resource</a>
    </Card>) : <Card><EmptyNotice>No published resources are available for your registered courses.</EmptyNotice></Card>}
  </div>
}

function StudentAssignments({ assignments, onSubmit }: {
  assignments: ApiStudentLearningAssignment[]; onSubmit: (assignment: ApiStudentLearningAssignment) => void
}) {
  return <div className="student-learning-cards">
    {assignments.length ? assignments.map((assignment) => {
      const submitted = assignment.submissionId !== null
      const graded = assignment.gradedAt !== null
      const overdue = Date.parse(assignment.dueAt) < Date.now()
      return <Card key={assignment.id} className="student-learning-card">
        <div className="student-learning-card-heading"><ClipboardList size={18} />
          <Badge tone={graded ? 'success' : submitted ? 'warning' : overdue ? 'danger' : 'neutral'}>
            {graded ? 'graded' : submitted ? assignment.late ? 'submitted late' : 'submitted' : overdue ? 'overdue' : 'open'}
          </Badge>
        </div>
        <small>{assignment.courseCode} · {assignment.courseTitle}</small><h2>{assignment.title}</h2>
        <p>{assignment.instructions}</p>
        <div className="student-learning-assignment-meta"><span>Due {new Date(assignment.dueAt).toLocaleString()}</span><span>Maximum score {assignment.maximumScore}</span></div>
        {assignment.submittedAt && <small>Submitted {new Date(assignment.submittedAt).toLocaleString()}</small>}
        {graded && <div className="student-learning-feedback"><strong>Score: {assignment.score} / {assignment.maximumScore}</strong><p>{assignment.feedback || 'No written feedback.'}</p></div>}
        <Button type="button" size="sm" variant={submitted ? 'outline' : 'primary'} disabled={graded} onClick={() => onSubmit(assignment)}>
          {graded ? 'Graded' : submitted ? 'Update submission' : 'Submit work'}
        </Button>
      </Card>
    }) : <Card><EmptyNotice>No published assignments are available for your registered courses.</EmptyNotice></Card>}
    <LearningExtensionsPanel />
  </div>
}

function SubmissionModal({ assignment, onClose, onSaved }: {
  assignment: ApiStudentLearningAssignment; onClose: () => void
  onSaved: (assignment: ApiStudentLearningAssignment) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true)
    setError('')
    try {
      const responseUrl = String(form.get('responseUrl')).trim()
      const saved = await admissionsApi.submitLearningAssignment(assignment.id, {
        responseText: String(form.get('responseText')).trim(),
        ...(responseUrl ? { responseUrl } : {}),
      })
      toast.success(assignment.submissionId ? 'Submission updated.' : 'Assignment submitted.')
      onSaved(saved)
    } catch (caught) {
      setError(errorText(caught))
    } finally { setBusy(false) }
  }
  return <ModalShell title={assignment.submissionId ? 'Update assignment submission' : 'Submit assignment'}
    description={`${assignment.courseCode} · ${assignment.title} · due ${new Date(assignment.dueAt).toLocaleString()}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="student-learning-submission-form" loading={busy}>Submit work</Button></>}>
    {error && <p className="scholarship-form-error" role="alert">{error}</p>}
    <p className="student-learning-instructions">{assignment.instructions}</p>
    <form className="modal-form-grid" id="student-learning-submission-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Your response<textarea name="responseText" rows={6} maxLength={8000} required defaultValue={assignment.responseText ?? ''} placeholder="Write your response or summarize your submitted work." /></label>
      <label className="modal-form-wide">Optional work link<input name="responseUrl" type="url" pattern="https://.+" title="Enter a secure HTTPS link." maxLength={1000} defaultValue={assignment.responseUrl ?? ''} placeholder="https://…" /></label>
    </form>
  </ModalShell>
}

function LearningExtensionsPanel() {
  const [quizzes, setQuizzes] = useState<Awaited<ReturnType<typeof admissionsApi.studentQuizzes>>>([])
  const [announcements, setAnnouncements] = useState<Awaited<ReturnType<typeof admissionsApi.studentAnnouncements>>>([])
  const [forums, setForums] = useState<Awaited<ReturnType<typeof admissionsApi.discussionForums>>>([])
  const [integrations, setIntegrations] = useState<Awaited<ReturnType<typeof admissionsApi.studentIntegrations>>>([])

  const load = () => {
    void Promise.all([
      admissionsApi.studentQuizzes().catch(() => []),
      admissionsApi.studentAnnouncements().catch(() => []),
      admissionsApi.discussionForums().catch(() => []),
      admissionsApi.studentIntegrations().catch(() => []),
    ]).then(([q, a, f, i]) => {
      setQuizzes(q); setAnnouncements(a); setForums(f); setIntegrations(i)
    })
  }
  useEffect(() => { load() }, [])

  return <>
    {announcements.length > 0 && <Card className="module-table-card" style={{ gridColumn: '1 / -1' }}>
      <div className="table-card-head"><div><h4>Course announcements ({announcements.length})</h4></div></div>
      <div className="table-responsive"><table className="data-table"><thead><tr><th>Title</th><th>Message</th><th>Status</th><th>Action</th></tr></thead><tbody>
        {announcements.map((a) => <tr key={a.id}>
          <td><strong>{a.title}</strong></td><td>{a.body}</td>
          <td><Badge tone={a.read ? 'neutral' : 'info'}>{a.read ? 'Read' : 'Unread'}</Badge></td>
          <td>{!a.read && <Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.markAnnouncementRead(a.id).then(() => { toast.success('Marked as read.'); load() })}>Mark read</Button>}</td>
        </tr>)}
      </tbody></table></div>
    </Card>}
    {(quizzes.length > 0 || forums.length > 0 || integrations.length > 0) && <Card className="module-table-card" style={{ gridColumn: '1 / -1' }}>
      <div className="table-card-head"><div><h4>Quizzes ({quizzes.length}) · Forums ({forums.length}) · SCORM / LTI tools ({integrations.length})</h4></div></div>
      <div className="table-responsive"><table className="data-table"><thead><tr><th>Type</th><th>Title</th><th>Details</th><th>Action</th></tr></thead><tbody>
        {quizzes.map((q) => <tr key={`qz-${q.id}`}><td><Badge tone="info">QUIZ</Badge></td><td><strong>{q.title}</strong></td><td>{q.timeLimitMinutes} mins · Max {q.maxAttempts} attempts</td><td><Badge tone="success">{q.status}</Badge></td></tr>)}
        {forums.map((f) => <tr key={`fm-${f.id}`}><td><Badge tone="purple">FORUM</Badge></td><td><strong>{f.title}</strong></td><td>{f.description ?? `Opened ${new Date(f.createdAt).toLocaleDateString()}`}</td><td><Button type="button" size="sm" variant="outline" onClick={() => {
          void promptInput({
            title: `Reply in "${f.title}"`,
            label: 'Your message',
            placeholder: 'Write your reply to the discussion...',
            confirmText: 'Post reply',
            tone: 'primary',
            multiline: true,
          }).then((msg) => {
            if (!msg?.trim()) return
            void admissionsApi.addDiscussionForumPost(f.id, msg.trim())
              .then(() => { toast.success('Reply posted to forum.'); load() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not post reply.'))
          })
        }}>Post reply</Button></td></tr>)}
        {integrations.map((i) => <tr key={`lti-${i.id}`}><td><Badge tone="info">{i.integrationType}</Badge></td><td><strong>{i.name}</strong></td><td>External learning tool</td><td><Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.launchStudentIntegration(i.id).then((res) => { if (res.launchUrl) window.open(res.launchUrl, '_blank', 'noopener,noreferrer'); toast.success('Learning tool launched.') }).catch((err) => toast.error(err instanceof Error ? err.message : 'Could not launch learning tool.'))}>Launch</Button></td></tr>)}
      </tbody></table></div>
    </Card>}
  </>
}
