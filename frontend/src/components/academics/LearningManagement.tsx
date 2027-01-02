import { useEffect, useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { BookOpen, ClipboardList, Eye, EyeOff, FileText, GraduationCap, LayoutDashboard, Pencil, Plus, RefreshCw } from 'lucide-react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiLearningAssignment,
  type ApiLearningCourseSpace,
  type ApiLearningResource,
  type ApiLearningSubmission,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState, KpiCard, OverviewSkeleton, SortableTableHeader, TableRowActions, sortTableRows, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'
import { VideoConferencePanel } from './VideoConferencePanel'

type Section = 'overview' | 'courses' | 'resources' | 'assignments' | 'submissions'

function sectionFromPath(path: string): Section {
  if (path.endsWith('/courses')) return 'courses'
  if (path.endsWith('/resources')) return 'resources'
  if (path.endsWith('/assignments')) return 'assignments'
  if (path.endsWith('/submissions')) return 'submissions'
  return 'overview'
}

function errorText(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function dueLabel(date: string) {
  return new Date(date).toLocaleString()
}

function localDateTimeValue(date: string) {
  const value = new Date(date)
  return new Date(value.getTime() - value.getTimezoneOffset() * 60_000).toISOString().slice(0, 16)
}

export function LearningManagement() {
  const { can } = useAppContext()
  const location = useLocation()
  const { pathname } = location
  const navigate = useNavigate()
  const section = sectionFromPath(pathname)
  const [courses, setCourses] = useState<ApiLearningCourseSpace[]>([])
  const [resources, setResources] = useState<ApiLearningResource[]>([])
  const [assignments, setAssignments] = useState<ApiLearningAssignment[]>([])
  const [submissions, setSubmissions] = useState<ApiLearningSubmission[]>([])
  const [selectedAssignmentId, setSelectedAssignmentId] = useState(
    (location.state as { assignmentId?: string } | null)?.assignmentId ?? '',
  )
  const [loading, setLoading] = useState(true)
  const [submissionLoading, setSubmissionLoading] = useState(false)
  const [error, setError] = useState('')
  const [submissionError, setSubmissionError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [resourceModal, setResourceModal] = useState<ApiLearningResource | null | false>(false)
  const [assignmentModal, setAssignmentModal] = useState<ApiLearningAssignment | null | false>(false)
  const [gradeModal, setGradeModal] = useState<ApiLearningSubmission | null>(null)

  const canWrite = can('learning.write') || can('learning.manage')
  const canGrade = can('learning.grade')

  useEffect(() => {
    if (!can('learning.view')) return
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.learningCourseSpaces(),
      admissionsApi.learningResources(),
      admissionsApi.learningAssignments(),
    ]).then(([courseRows, resourceRows, assignmentRows]) => {
      if (!active) return
      setCourses(courseRows)
      setResources(resourceRows)
      setAssignments(assignmentRows)
      setSelectedAssignmentId((current) => assignmentRows.some((row) => row.id === current)
        ? current : assignmentRows[0]?.id || '')
    }).catch((caught) => {
      if (active) setError(errorText(caught, 'Learning records could not be loaded.'))
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [can, reloadKey])

  useEffect(() => {
    if (section !== 'submissions' || !selectedAssignmentId || !canGrade) return
    let active = true
    setSubmissionLoading(true)
    setSubmissionError('')
    void admissionsApi.learningSubmissions(selectedAssignmentId).then((rows) => {
      if (active) setSubmissions(rows)
    }).catch((caught) => {
      if (active) setSubmissionError(errorText(caught, 'Submissions could not be loaded.'))
    }).finally(() => {
      if (active) setSubmissionLoading(false)
    })
    return () => { active = false }
  }, [canGrade, section, selectedAssignmentId, reloadKey])

  if (!can('learning.view')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have access to learning management.</p></Card>
  }

  const links = [
    { key: 'overview' as const, label: 'Overview', href: '/learning', icon: LayoutDashboard },
    { key: 'courses' as const, label: 'Course spaces', href: '/learning/courses', icon: BookOpen },
    { key: 'resources' as const, label: 'Resources', href: '/learning/resources', icon: FileText },
    { key: 'assignments' as const, label: 'Assignments', href: '/learning/assignments', icon: ClipboardList },
    { key: 'submissions' as const, label: 'Submissions & grading', href: '/learning/submissions', icon: GraduationCap },
  ]

  const saveResource = (saved: ApiLearningResource) => {
    setResources((current) => [saved, ...current.filter((item) => item.id !== saved.id)])
    setResourceModal(false)
  }
  const saveAssignment = (saved: ApiLearningAssignment) => {
    setAssignments((current) => [saved, ...current.filter((item) => item.id !== saved.id)])
    setSelectedAssignmentId(saved.id)
    setAssignmentModal(false)
  }
  const showSubmissions = (assignment: ApiLearningAssignment) => {
    navigate('/learning/submissions', { state: { assignmentId: assignment.id } })
  }
  const toggleResourcePublished = async (resource: ApiLearningResource) => {
    try {
      const updated = await admissionsApi.updateLearningResource(resource.id, {
        offeringId: resource.offeringId, title: resource.title, description: resource.description,
        url: resource.url, published: !resource.published,
      })
      setResources((current) => current.map((row) => row.id === updated.id ? updated : row))
      toast.success(`Resource ${updated.published ? 'published' : 'unpublished'}.`)
    } catch (caught) { toast.error(errorText(caught, 'Resource publication status could not be changed.')) }
  }
  const toggleAssignmentPublished = async (assignment: ApiLearningAssignment) => {
    try {
      const updated = await admissionsApi.updateLearningAssignment(assignment.id, {
        offeringId: assignment.offeringId, title: assignment.title, instructions: assignment.instructions,
        dueAt: assignment.dueAt, maximumScore: assignment.maximumScore, published: !assignment.published,
      })
      setAssignments((current) => current.map((row) => row.id === updated.id ? updated : row))
      toast.success(`Assignment ${updated.published ? 'published' : 'unpublished'}.`)
    } catch (caught) { toast.error(errorText(caught, 'Assignment publication status could not be changed.')) }
  }

  return <div className="learning-workspace module-workspace">
    <div className="module-toolbar">
      <nav className="staff-workspace-nav learning-tabs" aria-label="Learning sections">
        {links.map(({ key, label, href, icon: Icon }) => <Link key={key} className={section === key ? 'active' : ''} to={href}><Icon size={15} />{label}</Link>)}
      </nav>
      <div className="toolbar-actions">
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14} /> Refresh</Button>
        {canWrite && section === 'resources' && <Button type="button" size="sm" disabled={!courses.some((course) => course.active)} onClick={() => setResourceModal(null)}><Plus size={14} /> Add resource</Button>}
        {canWrite && section === 'assignments' && <Button type="button" size="sm" disabled={!courses.some((course) => course.active)} onClick={() => setAssignmentModal(null)}><Plus size={14} /> Create assignment</Button>}
      </div>
    </div>
    {loading ? section === 'overview' ? <OverviewSkeleton label="Loading learning overview" /> : <Card><ContentSkeleton label="Loading course learning records" /></Card> :
      error ? <ErrorState title="Learning records unavailable" description={error} onRetry={() => setReloadKey((key) => key + 1)} /> :
      section === 'overview' ? <><LearningOverview courses={courses} resources={resources} assignments={assignments} /><VideoConferencePanel offerings={courses} canManage={canWrite} /></> :
      section === 'courses' ? <CourseSpaces courses={courses} /> :
      section === 'resources' ? <Resources resources={resources} canWrite={canWrite} onEdit={setResourceModal} onTogglePublished={toggleResourcePublished} /> :
      section === 'assignments' ? <Assignments assignments={assignments} canWrite={canWrite} canGrade={canGrade} onEdit={setAssignmentModal} onSubmissions={showSubmissions} onTogglePublished={toggleAssignmentPublished} /> :
      <Submissions assignments={assignments} submissions={submissions} selectedAssignmentId={selectedAssignmentId}
        onSelectAssignment={setSelectedAssignmentId} canGrade={canGrade} loading={submissionLoading}
        error={submissionError} onRetry={() => setReloadKey((key) => key + 1)} onGrade={setGradeModal} />}

    {resourceModal !== false && <ResourceModal resource={resourceModal} courses={courses}
      onClose={() => setResourceModal(false)} onSaved={saveResource} />}
    {assignmentModal !== false && <AssignmentModal assignment={assignmentModal} courses={courses}
      onClose={() => setAssignmentModal(false)} onSaved={saveAssignment} />}
    {gradeModal && <GradeModal submission={gradeModal}
      maximumScore={assignments.find((row) => row.id === gradeModal.assignmentId)?.maximumScore ?? 0}
      onClose={() => setGradeModal(null)} onSaved={(saved) => {
        setSubmissions((current) => current.map((row) => row.id === saved.id ? saved : row))
        setGradeModal(null)
        setReloadKey((key) => key + 1)
      }} />}
  </div>
}

function LearningOverview({ courses, resources, assignments }: {
  courses: ApiLearningCourseSpace[]; resources: ApiLearningResource[]; assignments: ApiLearningAssignment[]
}) {
  const published = resources.filter((resource) => resource.published).length
  const now = Date.now()
  const openAssignments = assignments.filter((assignment) => assignment.published && Date.parse(assignment.dueAt) >= now).length
  const overdueAssignments = assignments.filter((assignment) => assignment.published && Date.parse(assignment.dueAt) < now).length
  const submissions = assignments.reduce((total, assignment) => total + assignment.submissionCount, 0)
  const ungraded = assignments.reduce((total, assignment) => total + Math.max(0, assignment.submissionCount - assignment.gradedCount), 0)
  return <>
    <div className="stats-grid module-kpi-strip learning-kpis">
      <KpiCard label="Course spaces" value={`${courses.length}`} detail={`${courses.reduce((total, course) => total + course.enrolledStudents, 0)} registered students`} tone="blue" icon={BookOpen} />
      <KpiCard label="Published resources" value={`${published}`} detail={`${resources.length} resource records`} tone="teal" icon={FileText} />
      <KpiCard label="Open assignments" value={`${openAssignments}`} detail={`${assignments.length} assignments total`} tone="amber" icon={ClipboardList} />
      <KpiCard label="Submissions received" value={`${submissions}`} detail={`${ungraded} awaiting grading`} tone="purple" icon={GraduationCap} />
      <KpiCard label="Past-due assignments" value={`${overdueAssignments}`} detail="Published assignments past their due date" tone={overdueAssignments ? 'amber' : 'teal'} icon={ClipboardList} />
    </div>
    <Card className="module-table-card">
      <div className="table-card-head"><div><h4>Course spaces</h4><p>Live course offerings with registered learners, resources, and assessment activity.</p></div></div>
      {courses.length ? <CourseTable courses={courses} /> : <EmptyState>No course offerings are assigned to your account.</EmptyState>}
    </Card>
  </>
}

function CourseSpaces({ courses }: { courses: ApiLearningCourseSpace[] }) {
  return <Card className="module-table-card">
    <div className="table-card-head"><div><h4>Course spaces</h4><p>Each space is linked to an existing course offering and academic period.</p></div></div>
    {courses.length ? <CourseTable courses={courses} /> : <EmptyState>No course offerings are available.</EmptyState>}
  </Card>
}

function CourseTable({ courses }: { courses: ApiLearningCourseSpace[] }) {
  const [sortKey, setSortKey] = useState<'courseCode' | 'academicYear' | 'cohort' | 'enrolledStudents' | 'resourceCount' | 'assignmentCount'>('courseCode')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedCourses = sortTableRows(courses, (course) => course[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <div className="table-responsive"><table className="data-table"><thead><tr>
    <SortableTableHeader label="Course" sortKey="courseCode" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
    <SortableTableHeader label="Academic period" sortKey="academicYear" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
    <SortableTableHeader label="Cohort" sortKey="cohort" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
    <SortableTableHeader label="Registered" sortKey="enrolledStudents" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
    <SortableTableHeader label="Resources" sortKey="resourceCount" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
    <SortableTableHeader label="Assignments" sortKey="assignmentCount" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
  </tr></thead><tbody>
    {sortedCourses.map((course) => <tr key={course.offeringId}><td><strong>{course.courseCode}</strong><small>{course.courseTitle}</small></td>
      <td>{course.academicYear} · {course.semester.replace(/_/g, ' ').toLowerCase()}</td><td>{course.cohort || '—'}</td>
      <td>{course.enrolledStudents}</td><td>{course.resourceCount}</td><td>{course.assignmentCount}</td></tr>)}
  </tbody></table></div>
}

function Resources({ resources, canWrite, onEdit, onTogglePublished }: {
  resources: ApiLearningResource[]; canWrite: boolean; onEdit: (resource: ApiLearningResource) => void
  onTogglePublished: (resource: ApiLearningResource) => void
}) {
  const [sortKey, setSortKey] = useState<'title' | 'course' | 'url' | 'published'>('title')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedResources = sortTableRows(resources, (resource) => {
    if (sortKey === 'course') return `${resource.courseCode} ${resource.courseTitle}`
    if (sortKey === 'published') return resource.published ? 'Published' : 'Draft'
    return resource[sortKey]
  }, sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card">
    <div className="table-card-head"><div><h4>Learning resources</h4><p>Publish course materials as secure institutional or external HTTPS links.</p></div></div>
    {resources.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Resource" sortKey="title" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Course" sortKey="course" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Link" sortKey="url" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Publication" sortKey="published" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th /></tr></thead><tbody>
      {sortedResources.map((resource) => <tr key={resource.id}><td><strong>{resource.title}</strong><small>{resource.description}</small></td>
        <td>{resource.courseCode}<small>{resource.courseTitle}</small></td><td><a href={resource.url} target="_blank" rel="noopener noreferrer">Open resource</a></td>
        <td><Badge tone={resource.published ? 'success' : 'neutral'}>{resource.published ? 'published' : 'draft'}</Badge></td>
        <td>{canWrite && <TableRowActions actions={[
          { label: 'Edit resource', icon: Pencil, onClick: () => onEdit(resource) },
          { label: resource.published ? 'Unpublish resource' : 'Publish resource', icon: resource.published ? EyeOff : Eye, tone: resource.published ? 'warning' : 'info', confirmMessage: `Are you sure you want to ${resource.published ? 'unpublish' : 'publish'} "${resource.title}"?`, onClick: () => void onTogglePublished(resource) },
        ]} />}</td></tr>)}
    </tbody></table></div> : <EmptyState>No learning resources have been created.</EmptyState>}
  </Card>
}

function Assignments({ assignments, canWrite, canGrade, onEdit, onSubmissions, onTogglePublished }: {
  assignments: ApiLearningAssignment[]; canWrite: boolean; canGrade: boolean
  onEdit: (assignment: ApiLearningAssignment) => void; onSubmissions: (assignment: ApiLearningAssignment) => void
  onTogglePublished: (assignment: ApiLearningAssignment) => void
}) {
  const [sortKey, setSortKey] = useState<'title' | 'course' | 'dueAt' | 'maximumScore' | 'submissionCount' | 'published'>('title')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedAssignments = sortTableRows(assignments, (assignment) => {
    if (sortKey === 'course') return `${assignment.courseCode} ${assignment.courseTitle}`
    if (sortKey === 'submissionCount') return assignment.submissionCount
    if (sortKey === 'published') return assignment.published ? 'Published' : 'Draft'
    return assignment[sortKey]
  }, sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card">
    <div className="table-card-head"><div><h4>Assignments</h4><p>Due dates, publishing status, received submissions, and marking progress.</p></div></div>
    {assignments.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Assignment" sortKey="title" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Course" sortKey="course" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Due" sortKey="dueAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Marks" sortKey="maximumScore" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Submissions" sortKey="submissionCount" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="published" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th /></tr></thead><tbody>
      {sortedAssignments.map((assignment) => <tr key={assignment.id}><td><strong>{assignment.title}</strong><small>{assignment.instructions}</small></td>
        <td>{assignment.courseCode}<small>{assignment.courseTitle}</small></td><td>{dueLabel(assignment.dueAt)}</td>
        <td>{assignment.maximumScore}</td><td>{assignment.gradedCount} / {assignment.submissionCount} graded</td>
        <td><Badge tone={assignment.published ? 'success' : 'neutral'}>{assignment.published ? 'published' : 'draft'}</Badge></td>
        <td><TableRowActions actions={[
          ...(canWrite ? [
            { label: 'Edit assignment', icon: Pencil, onClick: () => onEdit(assignment) },
            { label: assignment.published ? 'Unpublish assignment' : 'Publish assignment', icon: assignment.published ? EyeOff : Eye, tone: assignment.published ? 'warning' as const : 'info' as const, disabled: assignment.published && assignment.submissionCount > 0, title: assignment.published && assignment.submissionCount > 0 ? 'Assignments with submissions cannot be unpublished.' : undefined, confirmMessage: `Are you sure you want to ${assignment.published ? 'unpublish' : 'publish'} "${assignment.title}"?`, onClick: () => void onTogglePublished(assignment) },
          ] : []),
          ...(canGrade ? [{ label: 'Review submissions', icon: ClipboardList, onClick: () => onSubmissions(assignment) }] : []),
        ]} /></td>
      </tr>)}
    </tbody></table></div> : <EmptyState>No assignments have been created.</EmptyState>}
  </Card>
}

function Submissions({ assignments, submissions, selectedAssignmentId, onSelectAssignment, canGrade,
  loading, error, onRetry, onGrade }: {
  assignments: ApiLearningAssignment[]; submissions: ApiLearningSubmission[]; selectedAssignmentId: string
  onSelectAssignment: (id: string) => void; canGrade: boolean; loading: boolean; error: string
  onRetry: () => void; onGrade: (submission: ApiLearningSubmission) => void
}) {
  const assignment = assignments.find((row) => row.id === selectedAssignmentId)
  const [sortKey, setSortKey] = useState<'studentName' | 'submittedAt' | 'responseText' | 'score' | 'feedback'>('submittedAt')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('descending')
  const sortedSubmissions = sortTableRows(submissions, (submission) => submission[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection(nextKey === 'submittedAt' ? 'descending' : 'ascending') }
  }
  return <Card className="module-table-card">
    <div className="table-card-head"><div><h4>Submission review</h4><p>Review work, late status, grades, and individual feedback.</p></div>
      <label className="learning-assignment-select">Assignment<select value={selectedAssignmentId} onChange={(event) => onSelectAssignment(event.target.value)}>
        {assignments.map((row) => <option key={row.id} value={row.id}>{row.courseCode} · {row.title}</option>)}
      </select></label>
    </div>
    {!canGrade && <p className="scholarship-reference-error">Your role can view learning records but cannot grade submissions.</p>}
    {canGrade && loading && <ContentSkeleton compact label="Loading submissions" />}
    {canGrade && error && <ErrorState title="Submissions unavailable" description={error} onRetry={onRetry} />}
    {!canGrade && <EmptyState>Submission counts are available in the assignment list; grading access is required to review individual work.</EmptyState>}
    {canGrade && !loading && !error && assignment && (submissions.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Student" sortKey="studentName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Submitted" sortKey="submittedAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Work" sortKey="responseText" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Mark" sortKey="score" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Feedback" sortKey="feedback" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th /></tr></thead><tbody>
      {sortedSubmissions.map((submission) => <tr key={submission.id}><td><strong>{submission.studentName}</strong><small>{submission.studentNumber}</small></td>
        <td>{dueLabel(submission.submittedAt)} {submission.late && <Badge tone="danger">late</Badge>}</td>
        <td><p className="learning-submission-text">{submission.responseText}</p>{submission.responseUrl && <a href={submission.responseUrl} target="_blank" rel="noopener noreferrer">Open attached work</a>}</td>
        <td>{submission.score === null ? 'Not graded' : `${submission.score} / ${assignment.maximumScore}`}</td>
        <td>{submission.feedback || '—'}</td><td>{canGrade && <Button type="button" size="sm" variant="outline" onClick={() => onGrade(submission)}>{submission.score === null ? 'Grade' : 'Update grade'}</Button>}</td>
      </tr>)}
    </tbody></table></div> : <EmptyState>No submissions have been received for this assignment.</EmptyState>)}
    {canGrade && !assignments.length && <EmptyState>No assignments are available for review.</EmptyState>}
  </Card>
}

function ResourceModal({ resource, courses, onClose, onSaved }: {
  resource: ApiLearningResource | null; courses: ApiLearningCourseSpace[]
  onClose: () => void; onSaved: (resource: ApiLearningResource) => void
}) {
  const selectableCourses = resource ? courses : courses.filter((course) => course.active)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const payload = {
      offeringId: String(form.get('offeringId')), title: String(form.get('title')).trim(),
      description: String(form.get('description')).trim(), url: String(form.get('url')).trim(),
      published: form.get('published') === 'on',
    }
    setBusy(true)
    setError('')
    try {
      const saved = resource
        ? await admissionsApi.updateLearningResource(resource.id, payload)
        : await admissionsApi.createLearningResource(payload)
      toast.success(resource ? 'Resource updated.' : 'Resource created.')
      onSaved(saved)
    } catch (caught) {
      setError(errorText(caught, 'Resource could not be saved.'))
    } finally { setBusy(false) }
  }
  return <ModalShell title={resource ? 'Edit learning resource' : 'Add learning resource'}
    description="Link a course resource and choose whether it is visible to registered students."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="learning-resource-form" loading={busy}>Save resource</Button></>}>
    {error && <p className="scholarship-form-error" role="alert">{error}</p>}
    <form className="modal-form-grid" id="learning-resource-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Course space<select name={resource ? undefined : 'offeringId'} defaultValue={resource?.offeringId ?? ''} required disabled={!!resource}>
        <option value="">Select course offering</option>{selectableCourses.map((course) => <option key={course.offeringId} value={course.offeringId}>{course.courseCode} · {course.courseTitle} ({course.academicYear})</option>)}
      </select>{resource && <input type="hidden" name="offeringId" value={resource.offeringId} />}</label>
      <label className="modal-form-wide">Title<input name="title" defaultValue={resource?.title} maxLength={180} required /></label>
      <label className="modal-form-wide">Description<textarea name="description" rows={3} defaultValue={resource?.description} maxLength={2000} required /></label>
      <label className="modal-form-wide">Resource URL<input name="url" type="url" pattern="https://.+" title="Enter a secure HTTPS link." defaultValue={resource?.url} maxLength={1000} placeholder="https://…" required /></label>
      <label className="learning-checkbox"><input type="checkbox" name="published" defaultChecked={resource?.published ?? false} /> Published to enrolled students</label>
    </form>
  </ModalShell>
}

function AssignmentModal({ assignment, courses, onClose, onSaved }: {
  assignment: ApiLearningAssignment | null; courses: ApiLearningCourseSpace[]
  onClose: () => void; onSaved: (assignment: ApiLearningAssignment) => void
}) {
  const selectableCourses = assignment ? courses : courses.filter((course) => course.active)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const dueAt = new Date(String(form.get('dueAt'))).toISOString()
    const payload = {
      offeringId: String(form.get('offeringId')), title: String(form.get('title')).trim(),
      instructions: String(form.get('instructions')).trim(), dueAt,
      maximumScore: Number(form.get('maximumScore')), published: form.get('published') === 'on',
    }
    setBusy(true)
    setError('')
    try {
      const saved = assignment
        ? await admissionsApi.updateLearningAssignment(assignment.id, payload)
        : await admissionsApi.createLearningAssignment(payload)
      toast.success(assignment ? 'Assignment updated.' : 'Assignment created.')
      onSaved(saved)
    } catch (caught) {
      setError(errorText(caught, 'Assignment could not be saved.'))
    } finally { setBusy(false) }
  }
  const dueValue = assignment ? localDateTimeValue(assignment.dueAt) : ''
  return <ModalShell title={assignment ? 'Edit assignment' : 'Create assignment'}
    description="Set the course space, instructions, submission deadline, and maximum score."
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="learning-assignment-form" loading={busy}>Save assignment</Button></>}>
    {error && <p className="scholarship-form-error" role="alert">{error}</p>}
    <form className="modal-form-grid" id="learning-assignment-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Course space<select name={assignment ? undefined : 'offeringId'} defaultValue={assignment?.offeringId ?? ''} required disabled={!!assignment}>
        <option value="">Select course offering</option>{selectableCourses.map((course) => <option key={course.offeringId} value={course.offeringId}>{course.courseCode} · {course.courseTitle} ({course.academicYear})</option>)}
      </select>{assignment && <input type="hidden" name="offeringId" value={assignment.offeringId} />}</label>
      <label className="modal-form-wide">Title<input name="title" defaultValue={assignment?.title} maxLength={180} required /></label>
      <label className="modal-form-wide">Instructions<textarea name="instructions" rows={4} defaultValue={assignment?.instructions} maxLength={4000} required /></label>
      <label>Due date and time<input name="dueAt" type="datetime-local" defaultValue={dueValue} required /></label>
      <label>Maximum score<input name="maximumScore" type="number" min="0.01" step="0.01" defaultValue={assignment?.maximumScore} required /></label>
      <label className="learning-checkbox"><input type="checkbox" name="published" defaultChecked={assignment?.published ?? false} /> Published to enrolled students</label>
    </form>
  </ModalShell>
}

function GradeModal({ submission, maximumScore, onClose, onSaved }: {
  submission: ApiLearningSubmission; maximumScore: number; onClose: () => void
  onSaved: (submission: ApiLearningSubmission) => void
}) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true)
    setError('')
    try {
      const saved = await admissionsApi.gradeLearningSubmission(submission.id, {
        score: Number(form.get('score')), feedback: String(form.get('feedback')).trim(),
      })
      toast.success('Submission graded.')
      onSaved(saved)
    } catch (caught) {
      setError(errorText(caught, 'Grade could not be saved.'))
    } finally { setBusy(false) }
  }
  return <ModalShell title={`Grade ${submission.studentName}`}
    description={`Submission from ${dueLabel(submission.submittedAt)}${submission.late ? ' · submitted late' : ''}.`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button><Button type="submit" form="learning-grade-form" loading={busy}>Save grade</Button></>}>
    {error && <p className="scholarship-form-error" role="alert">{error}</p>}
    <p className="learning-submission-text">{submission.responseText}</p>
    {submission.responseUrl && <a href={submission.responseUrl} target="_blank" rel="noopener noreferrer">Open submitted work</a>}
    <form className="modal-form-grid" id="learning-grade-form" onSubmit={(event) => void submit(event)}>
      <label>Score<input name="score" type="number" min="0" max={maximumScore} step="0.01" defaultValue={submission.score ?? ''} required /></label>
      <label className="modal-form-wide">Feedback<textarea name="feedback" rows={4} maxLength={2000} defaultValue={submission.feedback ?? ''} /></label>
    </form>
  </ModalShell>
}

function EmptyState({ children }: { children: string }) {
  return <EmptyNotice>{children}</EmptyNotice>
}
