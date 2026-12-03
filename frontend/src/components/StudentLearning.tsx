import { useEffect, useState, type FormEvent } from 'react'
import { BookOpen, ClipboardList, FileText, RefreshCw } from 'lucide-react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiLearningCourseSpace,
  type ApiLearningResource,
  type ApiStudentLearningAssignment,
} from '../admissions-api'
import { useAppContext } from '../app-context'
import { Badge, Button, Card, ErrorState } from './ui'
import { ModalShell } from './ModuleWorkspace'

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
    {loading ? <Card><p className="application-details-empty" role="status">Loading your learning records…</p></Card> :
      error ? <ErrorState title="Learning records unavailable" description={error} onRetry={() => setReloadKey((key) => key + 1)} /> :
      tab === 'resources' ? <StudentResources resources={resources} /> :
      <StudentAssignments assignments={assignments} onSubmit={setSelectedAssignment} />}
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
    </Card>) : <Card><p className="application-details-empty">No published resources are available for your registered courses.</p></Card>}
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
    }) : <Card><p className="application-details-empty">No published assignments are available for your registered courses.</p></Card>}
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
