import { useEffect, useState, type FormEvent, type ReactNode } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { Award, BarChart3, Check, ClipboardCheck, ClipboardList, Eye, LayoutDashboard, Pencil, Plus, RefreshCw, Send, ShieldCheck, X } from 'lucide-react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiQualityActionPriority,
  type ApiQualityCourseOffering,
  type ApiQualityEvidence,
  type ApiQualityImprovementAction,
  type ApiQualityOverview,
  type ApiQualityProgramme,
  type ApiProgrammeAccreditation,
  type ApiQualityProgrammeReview,
  type ApiQualityQuestionType,
  type ApiQualityStaff,
  type ApiQualityStudentSurvey,
  type ApiQualitySurvey,
  type ApiQualitySurveyResults,
  type ApiQualitySurveyType,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState, KpiCard, OverviewSkeleton, SortableTableHeader, TableRowActions, sortTableRows, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'

type QualitySection = 'overview'|'evaluations'|'reviews'|'actions'|'surveys'|'accreditations'
type Dialog =
  | { kind: 'survey'; row?: ApiQualitySurvey; type?: ApiQualitySurveyType }
  | { kind: 'review'; row?: ApiQualityProgrammeReview }
  | { kind: 'evidence'; row: ApiQualityProgrammeReview }
  | { kind: 'review-decision'; row: ApiQualityProgrammeReview }
  | { kind: 'action'; row?: ApiQualityImprovementAction }
  | { kind: 'action-progress'; row: ApiQualityImprovementAction; status: 'IN_PROGRESS'|'COMPLETED' }
  | { kind: 'action-verification'; row: ApiQualityImprovementAction }
  | { kind: 'results'; row: ApiQualitySurvey }

const links: Array<{ key: QualitySection; label: string; href: string; icon: typeof LayoutDashboard }> = [
  { key: 'overview', label: 'Overview', href: '/quality', icon: LayoutDashboard },
  { key: 'evaluations', label: 'Course evaluations', href: '/quality/evaluations', icon: ClipboardList },
  { key: 'reviews', label: 'Programme reviews', href: '/quality/programme-reviews', icon: ClipboardCheck },
  { key: 'actions', label: 'Improvement actions', href: '/quality/improvement-actions', icon: Check },
  { key: 'surveys', label: 'Surveys & tracer studies', href: '/quality/surveys', icon: BarChart3 },
  { key: 'accreditations', label: 'Accreditations', href: '/quality/accreditations', icon: Award },
]
const priorities: ApiQualityActionPriority[] = ['LOW', 'NORMAL', 'HIGH', 'CRITICAL']
const surveyTypes: ApiQualitySurveyType[] = ['COURSE_EVALUATION', 'STUDENT_SURVEY', 'TRACER_STUDY']

function sectionFor(path: string): QualitySection {
  if (path.endsWith('/evaluations')) return 'evaluations'
  if (path.endsWith('/programme-reviews')) return 'reviews'
  if (path.endsWith('/improvement-actions')) return 'actions'
  if (path.endsWith('/surveys')) return 'surveys'
  if (path.endsWith('/accreditations')) return 'accreditations'
  return 'overview'
}
function errorText(error: unknown, fallback: string) {
  return error instanceof Error ? error.message : fallback
}

function display(value: string) {
  return value.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (letter) => letter.toUpperCase())
}

function todayLocal() {
  const date = new Date()
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function dateAfterDaysLocal(days: number) {
  const date = new Date()
  date.setDate(date.getDate() + days)
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

function dateLabel(value: string) {
  return new Date(`${value.slice(0, 10)}T00:00:00`).toLocaleDateString()
}

function StatusBadge({ status }: { status: string }) {
  const tone = ['VERIFIED', 'APPROVED', 'PUBLISHED', 'CLOSED', 'COMPLETED'].includes(status)
    ? 'success' : ['NEEDS_REVISION', 'CANCELLED'].includes(status)
      ? 'danger' : ['SUBMITTED', 'IN_PROGRESS', 'OPEN'].includes(status) ? 'warning' : 'neutral'
  return <Badge tone={tone}>{display(status)}</Badge>
}

function EmptyState({ children }: { children: ReactNode }) {
  return <EmptyNotice>{children}</EmptyNotice>
}

function FormError({ children }: { children: ReactNode }) {
  return <p className="scholarship-form-error" role="alert">{children}</p>
}

export function QualityManagement() {
  const { can } = useAppContext()
  const { pathname } = useLocation()
  const navigate = useNavigate()
  const section = sectionFor(pathname)
  const canRead = can('quality.view')
  const canManage = can('quality.manage')
  const canReview = can('quality.review')
  const canPublish = can('quality.publish')
  const [overview, setOverview] = useState<ApiQualityOverview | null>(null)
  const [programmes, setProgrammes] = useState<ApiQualityProgramme[]>([])
  const [offerings, setOfferings] = useState<ApiQualityCourseOffering[]>([])
  const [staff, setStaff] = useState<ApiQualityStaff[]>([])
  const [surveys, setSurveys] = useState<ApiQualitySurvey[]>([])
  const [reviews, setReviews] = useState<ApiQualityProgrammeReview[]>([])
  const [actions, setActions] = useState<ApiQualityImprovementAction[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [dialog, setDialog] = useState<Dialog | null>(null)

  useEffect(() => {
    if (!canRead) return
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.qualityOverview(), admissionsApi.qualityProgrammes(),
      admissionsApi.qualityCourseOfferings(), admissionsApi.qualityStaff(),
      admissionsApi.qualitySurveys(), admissionsApi.qualityProgrammeReviews(),
      admissionsApi.qualityImprovementActions(),
    ]).then(([overviewRow, programmeRows, offeringRows, staffRows, surveyRows, reviewRows, actionRows]) => {
      if (!active) return
      setOverview(overviewRow); setProgrammes(programmeRows); setOfferings(offeringRows)
      setStaff(staffRows); setSurveys(surveyRows); setReviews(reviewRows); setActions(actionRows)
    }).catch((caught) => {
      if (active) setError(errorText(caught, 'Quality assurance records could not be loaded.'))
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [canRead, reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)
  const saved = () => { setDialog(null); refresh() }

  if (!canRead) return <Card className="permission-empty"><h2>Permission required</h2>
    <p>Your role does not have access to quality assurance records.</p></Card>

  return <div className="quality-workspace module-workspace">
    <div className="module-toolbar">
      <nav className="staff-workspace-nav scholarship-tabs" aria-label="Quality assurance sections">
        {links.map(({ key, label, href, icon: Icon }) => <a key={key} className={section === key ? 'active' : ''}
          href={href} onClick={(event) => { event.preventDefault(); navigate(href) }}><Icon size={15} />{label}</a>)}
      </nav>
      <div className="toolbar-actions">
        <Button type="button" variant="outline" size="sm" disabled={loading} onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
        {canManage && section === 'evaluations' && <Button type="button" size="sm"
          onClick={() => setDialog({ kind: 'survey', type: 'COURSE_EVALUATION' })}><Plus size={14} /> Create evaluation</Button>}
        {canManage && section === 'surveys' && <Button type="button" size="sm"
          onClick={() => setDialog({ kind: 'survey', type: 'STUDENT_SURVEY' })}><Plus size={14} /> Create survey</Button>}
        {canManage && section === 'reviews' && <Button type="button" size="sm"
          onClick={() => setDialog({ kind: 'review' })}><Plus size={14} /> Start programme review</Button>}
        {canManage && section === 'actions' && <Button type="button" size="sm"
          onClick={() => setDialog({ kind: 'action' })}><Plus size={14} /> Create action</Button>}
      </div>
    </div>
    {loading ? section === 'overview' ? <OverviewSkeleton label="Loading quality overview" /> : <Card><ContentSkeleton label="Loading quality assurance records" /></Card> :
      error ? <ErrorState title="Quality assurance unavailable" description={error} onRetry={refresh} /> :
      section === 'overview' ? <QualityOverview overview={overview} surveys={surveys} reviews={reviews}
        actions={actions} onNavigate={navigate} /> :
      section === 'evaluations' ? <SurveyTable title="Course evaluations" rows={surveys.filter((row) => row.type === 'COURSE_EVALUATION')}
        canManage={canManage} canPublish={canPublish} onEdit={(row) => setDialog({ kind: 'survey', row })}
        onResults={(row) => setDialog({ kind: 'results', row })} onChange={async (row, operation) => {
          try {
            if (operation === 'open') await admissionsApi.openQualitySurvey(row.id)
            if (operation === 'close') await admissionsApi.closeQualitySurvey(row.id)
            if (operation === 'publish') await admissionsApi.publishQualitySurvey(row.id)
            toast.success(`Evaluation ${operation === 'publish' ? 'results published' : operation === 'close' ? 'closed' : 'opened'}.`)
            refresh()
          } catch (caught) { toast.error(errorText(caught, 'Evaluation status could not be updated.')) }
        }} /> :
      section === 'surveys' ? <SurveyTable title="Surveys and tracer studies" rows={surveys.filter((row) => row.type !== 'COURSE_EVALUATION')}
        canManage={canManage} canPublish={canPublish} onEdit={(row) => setDialog({ kind: 'survey', row })}
        onResults={(row) => setDialog({ kind: 'results', row })} onChange={async (row, operation) => {
          try {
            if (operation === 'open') await admissionsApi.openQualitySurvey(row.id)
            if (operation === 'close') await admissionsApi.closeQualitySurvey(row.id)
            if (operation === 'publish') await admissionsApi.publishQualitySurvey(row.id)
            toast.success(`Survey ${operation === 'publish' ? 'results published' : operation === 'close' ? 'closed' : 'opened'}.`)
            refresh()
          } catch (caught) { toast.error(errorText(caught, 'Survey status could not be updated.')) }
        }} /> :
      section === 'reviews' ? <ReviewTable rows={reviews} actions={actions} canManage={canManage}
        canReview={canReview} onEdit={(row) => setDialog({ kind: 'review', row })}
        onEvidence={(row) => setDialog({ kind: 'evidence', row })}
        onDecision={(row) => setDialog({ kind: 'review-decision', row })}
        onCloseReview={async (row) => {
          try { await admissionsApi.closeQualityProgrammeReview(row.id); toast.success('Programme review closed.'); refresh() }
          catch (caught) { toast.error(errorText(caught, 'Programme review could not be closed.')) }
        }}
        onSubmitReview={async (row) => {
          try { await admissionsApi.submitQualityProgrammeReview(row.id); toast.success('Programme review submitted for independent review.'); refresh() }
          catch (caught) { toast.error(errorText(caught, 'Programme review could not be submitted.')) }
        }} /> :
      section === 'accreditations' ? <AccreditationsPanel programmes={programmes} canManage={canManage} /> :
      <ActionTable rows={actions} canManage={canManage} canReview={canReview}
        onEdit={(row) => setDialog({ kind: 'action', row })}
        onProgress={(row, status) => setDialog({ kind: 'action-progress', row, status })}
        onVerify={(row) => setDialog({ kind: 'action-verification', row })}
        onCancel={async (row) => {
          try { await admissionsApi.cancelQualityImprovementAction(row.id); toast.success('Improvement action cancelled.'); refresh() }
          catch (caught) { toast.error(errorText(caught, 'Improvement action could not be cancelled.')) }
        }} />}

    {dialog?.kind === 'survey' && <SurveyDialog row={dialog.row} initialType={dialog.type}
      programmes={programmes} offerings={offerings} onClose={() => setDialog(null)} onSaved={saved} />}
    {dialog?.kind === 'review' && <ReviewDialog row={dialog.row} programmes={programmes} staff={staff}
      onClose={() => setDialog(null)} onSaved={saved} />}
    {dialog?.kind === 'evidence' && <EvidenceDialog row={dialog.row} canManage={canManage}
      onClose={() => { setDialog(null); refresh() }} />}
    {dialog?.kind === 'review-decision' && <ReviewDecisionDialog row={dialog.row}
      onClose={() => setDialog(null)} onSaved={saved} />}
    {dialog?.kind === 'action' && <ActionDialog row={dialog.row} reviews={reviews} staff={staff}
      onClose={() => setDialog(null)} onSaved={saved} />}
    {dialog?.kind === 'action-progress' && <ActionProgressDialog row={dialog.row} status={dialog.status}
      onClose={() => setDialog(null)} onSaved={saved} />}
    {dialog?.kind === 'action-verification' && <ActionVerificationDialog row={dialog.row}
      onClose={() => setDialog(null)} onSaved={saved} />}
    {dialog?.kind === 'results' && <ResultsDialog row={dialog.row} onClose={() => setDialog(null)} />}
  </div>
}

function QualityOverview({ overview, surveys, reviews, actions, onNavigate }: {
  overview: ApiQualityOverview | null; surveys: ApiQualitySurvey[]
  reviews: ApiQualityProgrammeReview[]; actions: ApiQualityImprovementAction[]
  onNavigate: (path: string) => void
}) {
  const metrics = [
    { label: 'Open evaluations', value: overview?.openEvaluations ?? 0, detail: 'Current review workload', icon: ClipboardList, tone: 'blue' as const },
    { label: 'Reviews awaiting decision', value: overview?.submittedReviews ?? 0, detail: 'Submitted for independent decision', icon: ClipboardCheck, tone: 'purple' as const },
    { label: 'Open improvement actions', value: overview?.openActions ?? 0, detail: 'Tracked improvement work', icon: Check, tone: 'teal' as const },
    { label: 'Overdue actions', value: overview?.overdueActions ?? 0, detail: 'Require overdue follow-up', icon: BarChart3, tone: 'amber' as const },
    { label: 'Survey responses', value: overview?.surveyResponses ?? 0, detail: 'Aggregate response count', icon: ShieldCheck, tone: 'blue' as const },
  ]
  const activeSurveys = surveys.filter((row) => row.status === 'OPEN').slice(0, 5)
  const dueReviews = reviews.filter((row) => !['CLOSED', 'APPROVED'].includes(row.status)).slice(0, 5)
  const dueActions = actions.filter((row) => !['VERIFIED', 'CANCELLED'].includes(row.status)).slice(0, 5)
  return <>
    <div className="stats-grid module-kpi-strip quality-metrics">{metrics.map((metric) =>
      <KpiCard key={metric.label} {...metric} value={String(metric.value)} />)}</div>
    <div className="quality-overview-grid">
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Active surveys</h4>
        <p>Response volume and closing dates for open course evaluations and institutional surveys.</p></div></div>
        {activeSurveys.length ? <div className="quality-overview-list">{activeSurveys.map((row) => <div key={row.id}>
          <span><strong>{row.title}</strong><small>{row.responseCount} responses · closes {dateLabel(row.closesOn)}</small></span>
          {row.eligibleParticipants > 0 && <Badge tone="info">{row.responseRatePercent}% response</Badge>}
        </div>)}</div> : <EmptyState>No active quality surveys.</EmptyState>}
        <Button type="button" size="sm" variant="outline" onClick={() => onNavigate('/quality/surveys')}>Manage surveys</Button>
      </Card>
      <Card className="module-table-card"><div className="table-card-head"><div><h4>Reviews & actions</h4>
        <p>Programme cycles and improvement work requiring follow-up.</p></div></div>
        {dueReviews.length || dueActions.length ? <div className="quality-overview-list">
          {dueReviews.slice(0, 3).map((row) => <div key={row.id}><span><strong>{row.title}</strong>
            <small>{row.programmeCode} · due {dateLabel(row.dueOn)}</small></span><StatusBadge status={row.status} /></div>)}
          {dueActions.slice(0, 2).map((row) => <div key={row.id}><span><strong>{row.title}</strong>
            <small>{row.ownerName} · due {dateLabel(row.dueOn)}</small></span><StatusBadge status={row.status} /></div>)}
        </div> : <EmptyState>No reviews or improvement actions need attention.</EmptyState>}
        <Button type="button" size="sm" variant="outline" onClick={() => onNavigate('/quality/improvement-actions')}>Review actions</Button>
      </Card>
    </div>
  </>
}

function SurveyTable({ title, rows, canManage, canPublish, onEdit, onResults, onChange }: {
  title: string; rows: ApiQualitySurvey[]; canManage: boolean; canPublish: boolean
  onEdit: (row: ApiQualitySurvey) => void; onResults: (row: ApiQualitySurvey) => void
  onChange: (row: ApiQualitySurvey, operation: 'open'|'close'|'publish') => void
}) {
  const [sortKey, setSortKey] = useState<'title' | 'target' | 'opensOn' | 'responseCount' | 'status'>('title')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedRows = sortTableRows(rows, (row) => {
    if (sortKey === 'target') return row.courseCode ? `${row.courseCode} ${row.courseTitle ?? ''}` : row.programmeName ?? 'Institution-wide'
    return row[sortKey]
  }, sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div>
    <h4>{title}</h4>
    <p>Course feedback, institution-wide surveys, and graduate tracer studies. Individual respondents are not shown.</p>
  </div></div>
    {rows.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Survey" sortKey="title" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Target" sortKey="target" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Window" sortKey="opensOn" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Responses" sortKey="responseCount" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Actions</th>
    </tr></thead><tbody>{sortedRows.map((row) => {
      const openNow = todayLocal() >= row.opensOn && todayLocal() <= row.closesOn
      return <tr key={row.id}>
        <td><strong>{row.title}</strong><small>{display(row.type)} · {row.questionCount} questions</small></td>
        <td>{row.courseCode ? `${row.courseCode} · ${row.courseTitle}` : row.programmeName || 'Institution-wide'}</td>
        <td>{dateLabel(row.opensOn)} – {dateLabel(row.closesOn)}</td>
        <td>{row.responseCount}{row.eligibleParticipants > 0 && <>
          {` / ${row.eligibleParticipants}`}<small>{row.responseRatePercent}% eligible response rate</small>
        </>}</td>
        <td><StatusBadge status={row.status} /></td>
        <td><TableRowActions actions={[
          ...(canManage && row.status === 'DRAFT' ? [
            { label: 'Edit survey', icon: Pencil, onClick: () => onEdit(row) },
            { label: 'Open survey', icon: Check, tone: 'success' as const, disabled: !openNow, title: !openNow ? 'Survey can only be opened within its scheduled date window.' : undefined, confirmMessage: `Open survey "${row.title}"?`, onClick: () => onChange(row, 'open') },
          ] : []),
          ...(canManage && row.status === 'OPEN' ? [{ label: 'Close survey', icon: X, tone: 'warning' as const, confirmMessage: `Close survey "${row.title}"?`, onClick: () => onChange(row, 'close') }] : []),
          ...(canPublish && row.status === 'CLOSED' ? [{ label: 'Publish results', icon: Send, tone: 'info' as const, disabled: row.responseCount < 5, title: row.responseCount < 5 ? 'At least five responses are required to publish aggregate results.' : undefined, confirmMessage: `Publish aggregate results for "${row.title}"?`, onClick: () => onChange(row, 'publish') }] : []),
          ...(row.status === 'PUBLISHED' ? [{ label: 'View results', icon: Eye, onClick: () => onResults(row) }] : []),
        ]} /></td>
      </tr>
    })}</tbody></table></div> : <EmptyState>No surveys have been created in this section.</EmptyState>}
  </Card>
}

function ReviewTable({ rows, actions, canManage, canReview, onEdit, onEvidence, onDecision,
  onCloseReview, onSubmitReview }: {
  rows: ApiQualityProgrammeReview[]; actions: ApiQualityImprovementAction[]
  canManage: boolean; canReview: boolean; onEdit: (row: ApiQualityProgrammeReview) => void
  onEvidence: (row: ApiQualityProgrammeReview) => void; onDecision: (row: ApiQualityProgrammeReview) => void
  onCloseReview: (row: ApiQualityProgrammeReview) => void; onSubmitReview: (row: ApiQualityProgrammeReview) => void
}) {
  const [sortKey, setSortKey] = useState<'programme' | 'leadStaffName' | 'dueOn' | 'evidenceCount' | 'status'>('programme')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedRows = sortTableRows(rows, (row) => sortKey === 'programme'
    ? `${row.programmeCode} ${row.title}` : row[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Programme review cycles</h4>
    <p>Self-study, evidence, independent decisions, and linked improvement actions.</p></div></div>
    {rows.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Programme / cycle" sortKey="programme" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Lead" sortKey="leadStaffName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Due" sortKey="dueOn" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Evidence / actions" sortKey="evidenceCount" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Actions</th>
    </tr></thead><tbody>{sortedRows.map((row) => {
      const openActions = actions.some((action) => action.reviewId === row.id && !['VERIFIED', 'CANCELLED'].includes(action.status))
      return <tr key={row.id}>
        <td><strong>{row.programmeCode} · {row.title}</strong><small>{row.programmeName} · {row.academicYear}</small></td>
        <td>{row.leadStaffName}</td><td>{dateLabel(row.dueOn)}</td>
        <td>{row.evidenceCount} evidence · {row.actionCount} actions</td><td><StatusBadge status={row.status} />
          {row.decisionNote && <small>{row.decisionNote}</small>}</td>
        <td><TableRowActions actions={[
          { label: 'View review evidence', icon: Eye, onClick: () => onEvidence(row) },
          ...(canManage && ['DRAFT', 'IN_PROGRESS', 'NEEDS_REVISION'].includes(row.status) ? [
            { label: 'Edit self-study', icon: Pencil, onClick: () => onEdit(row) },
            { label: 'Submit review', icon: Send, disabled: row.evidenceCount === 0 || !row.selfStudySummary || !row.strengths || !row.areasForImprovement || !row.recommendations, title: 'Complete every self-study section and attach evidence before submission.', onClick: () => onSubmitReview(row) },
          ] : []),
          ...(canReview && row.status === 'SUBMITTED' ? [{ label: 'Decide review', icon: ShieldCheck, onClick: () => onDecision(row) }] : []),
          ...(canManage && row.status === 'APPROVED' ? [{ label: 'Close review', icon: X, tone: 'warning' as const, disabled: openActions, title: openActions ? 'Linked actions must be verified or cancelled before closing this review.' : undefined, confirmMessage: `Close programme review "${row.title}"?`, onClick: () => onCloseReview(row) }] : []),
        ]} /></td>
      </tr>
    })}</tbody></table></div> : <EmptyState>No programme review cycles have been created.</EmptyState>}
  </Card>
}

function ActionTable({ rows, canManage, canReview, onEdit, onProgress, onVerify, onCancel }: {
  rows: ApiQualityImprovementAction[]; canManage: boolean; canReview: boolean
  onEdit: (row: ApiQualityImprovementAction) => void
  onProgress: (row: ApiQualityImprovementAction, status: 'IN_PROGRESS'|'COMPLETED') => void
  onVerify: (row: ApiQualityImprovementAction) => void; onCancel: (row: ApiQualityImprovementAction) => void
}) {
  const [sortKey, setSortKey] = useState<'title' | 'ownerName' | 'priority' | 'dueOn' | 'status'>('title')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const sortedRows = sortTableRows(rows, (row) => row[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }
  return <Card className="module-table-card"><div className="table-card-head"><div><h4>Improvement action register</h4>
    <p>Named owners, due dates, progress updates, and independent verification.</p></div></div>
    {rows.length ? <div className="table-responsive"><table className="data-table"><thead><tr>
      <SortableTableHeader label="Action / review" sortKey="title" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Owner" sortKey="ownerName" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Priority" sortKey="priority" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Due" sortKey="dueOn" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
      <th>Actions</th>
    </tr></thead><tbody>{sortedRows.map((row) => <tr key={row.id}>
      <td><strong>{row.title}</strong><small>{row.reviewTitle || 'Independent action'} · {row.description}</small>
        {row.progressNote && <small>Progress: {row.progressNote}</small>}</td>
      <td>{row.ownerName}<small>{row.ownerEmployeeNumber}</small></td>
      <td><StatusBadge status={row.priority} /></td><td>{dateLabel(row.dueOn)}</td><td><StatusBadge status={row.status} />
        {row.verificationNote && <small>{row.verificationNote}</small>}</td>
      <td><TableRowActions actions={[
        ...(canManage && ['OPEN', 'IN_PROGRESS', 'NEEDS_REVISION'].includes(row.status) ? [
          { label: 'Edit improvement action', icon: Pencil, onClick: () => onEdit(row) },
          { label: 'Update action progress', icon: ClipboardList, onClick: () => onProgress(row, 'IN_PROGRESS') },
          { label: 'Submit action for verification', icon: Send, tone: 'info' as const, confirmMessage: `Submit "${row.title}" for verification?`, onClick: () => onProgress(row, 'COMPLETED') },
          { label: 'Cancel improvement action', icon: X, tone: 'danger' as const, confirmMessage: `Cancel improvement action "${row.title}"?`, onClick: () => onCancel(row) },
        ] : []),
        ...(canReview && row.status === 'COMPLETED' ? [{ label: 'Verify improvement action', icon: ShieldCheck, tone: 'success' as const, onClick: () => onVerify(row) }] : []),
      ]} /></td>
    </tr>)}</tbody></table></div> : <EmptyState>No improvement actions have been registered.</EmptyState>}
  </Card>
}

function SurveyDialog({ row, initialType, programmes, offerings, onClose, onSaved }: {
  row?: ApiQualitySurvey; initialType?: ApiQualitySurveyType; programmes: ApiQualityProgramme[]
  offerings: ApiQualityCourseOffering[]; onClose: () => void; onSaved: () => void
}) {
  const [title, setTitle] = useState(row?.title ?? '')
  const [description, setDescription] = useState(row?.description ?? '')
  const [type, setType] = useState<ApiQualitySurveyType>(row?.type ?? initialType ?? 'STUDENT_SURVEY')
  const [courseOfferingId, setCourseOfferingId] = useState(row?.courseOfferingId ?? '')
  const [programmeId, setProgrammeId] = useState(row?.programmeId ?? '')
  const [opensOn, setOpensOn] = useState(row?.opensOn ?? todayLocal())
  const [closesOn, setClosesOn] = useState(row?.closesOn ?? dateAfterDaysLocal(21))
  const [questions, setQuestions] = useState<Array<{ prompt: string; type: ApiQualityQuestionType }>>(
    row?.questions.map(({ prompt, type: questionType }) => ({ prompt, type: questionType })) ?? [{ prompt: '', type: 'RATING' }])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault(); setBusy(true); setError('')
    try {
      const payload = { title, description, courseOfferingId: type === 'COURSE_EVALUATION' ? courseOfferingId : null,
        programmeId: programmeId || null, opensOn, closesOn, questions }
      if (row) await admissionsApi.updateQualitySurvey(row.id, payload)
      else await admissionsApi.createQualitySurvey({ ...payload, type })
      toast.success(row ? 'Survey updated.' : 'Survey created.')
      onSaved()
    } catch (caught) { setError(errorText(caught, 'Survey could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={row ? 'Edit quality survey' : 'Create quality survey'}
    description="Create course evaluations, student surveys, or graduate tracer studies with configurable questions and response windows."
    onClose={onClose} className="quality-modal"
    footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="quality-survey-form" loading={busy}>Save survey</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form className="modal-form-grid quality-form" id="quality-survey-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Survey title<input value={title} onChange={(event) => setTitle(event.target.value)} required maxLength={180} /></label>
      {!row && <label>Survey type<select value={type} onChange={(event) => setType(event.target.value as ApiQualitySurveyType)}>
        {surveyTypes.map((option) => <option key={option} value={option}>{display(option)}</option>)}</select></label>}
      <label className="modal-form-wide">Description<textarea value={description} onChange={(event) => setDescription(event.target.value)} rows={2} maxLength={2000} /></label>
      {type === 'COURSE_EVALUATION' && <label className="modal-form-wide">Course offering<select required value={courseOfferingId}
        onChange={(event) => setCourseOfferingId(event.target.value)}><option value="">Select a course offering</option>
        {offerings.map((item) => <option key={item.id} value={item.id}>{item.courseCode} · {item.courseTitle} — {item.programmeName}, {item.academicYear} {display(item.semester)}</option>)}
      </select></label>}
      {type !== 'COURSE_EVALUATION' && <label className="modal-form-wide">Programme (optional)<select value={programmeId}
        onChange={(event) => setProgrammeId(event.target.value)}><option value="">Institution-wide</option>
        {programmes.map((item) => <option key={item.id} value={item.id}>{item.code} · {item.name}</option>)}
      </select></label>}
      <label>Opens on<input type="date" value={opensOn} onChange={(event) => setOpensOn(event.target.value)} required /></label>
      <label>Closes on<input type="date" min={opensOn} value={closesOn} onChange={(event) => setClosesOn(event.target.value)} required /></label>
      <div className="modal-form-wide quality-question-list"><div className="quality-question-heading"><strong>Questions</strong>
        <Button type="button" size="sm" variant="outline" disabled={questions.length >= 20}
          onClick={() => setQuestions((items) => [...items, { prompt: '', type: 'RATING' }])}><Plus size={13} /> Add question</Button></div>
        {questions.map((question, index) => <div className="quality-question-row" key={index}>
          <span>{index + 1}</span><input aria-label={`Question ${index + 1}`} placeholder="Enter question text"
            maxLength={500} required value={question.prompt} onChange={(event) => setQuestions((items) =>
              items.map((item, rowIndex) => rowIndex === index ? { ...item, prompt: event.target.value } : item))} />
          <select aria-label={`Question ${index + 1} response type`} value={question.type}
            onChange={(event) => setQuestions((items) => items.map((item, rowIndex) => rowIndex === index
              ? { ...item, type: event.target.value as ApiQualityQuestionType } : item))}>
            <option value="RATING">Rating 1–5</option><option value="COMMENT">Written response</option>
          </select>
          <Button type="button" size="sm" variant="ghost" disabled={questions.length <= 1}
            aria-label={`Remove question ${index + 1}`} onClick={() => setQuestions((items) => items.filter((_, rowIndex) => rowIndex !== index))}>Remove</Button>
        </div>)}
      </div>
    </form>
  </ModalShell>
}

function ReviewDialog({ row, programmes, staff, onClose, onSaved }: {
  row?: ApiQualityProgrammeReview; programmes: ApiQualityProgramme[]; staff: ApiQualityStaff[]
  onClose: () => void; onSaved: () => void
}) {
  const [programmeId, setProgrammeId] = useState(row?.programmeId ?? '')
  const [academicYear, setAcademicYear] = useState(row?.academicYear ?? String(new Date().getFullYear()))
  const [title, setTitle] = useState(row?.title ?? '')
  const [dueOn, setDueOn] = useState(row?.dueOn ?? todayLocal())
  const [leadStaffId, setLeadStaffId] = useState(row?.leadStaffId ?? '')
  const [selfStudySummary, setSelfStudySummary] = useState(row?.selfStudySummary ?? '')
  const [strengths, setStrengths] = useState(row?.strengths ?? '')
  const [areasForImprovement, setAreasForImprovement] = useState(row?.areasForImprovement ?? '')
  const [recommendations, setRecommendations] = useState(row?.recommendations ?? '')
  const [busy, setBusy] = useState(false); const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault(); setBusy(true); setError('')
    try {
      if (row) await admissionsApi.updateQualityProgrammeReview(row.id,
        { title, dueOn, leadStaffId, selfStudySummary, strengths, areasForImprovement, recommendations })
      else await admissionsApi.createQualityProgrammeReview({ programmeId, academicYear, title, dueOn, leadStaffId })
      toast.success(row ? 'Programme self-study saved.' : 'Programme review cycle created.')
      onSaved()
    } catch (caught) { setError(errorText(caught, 'Programme review could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={row ? 'Programme self-study' : 'Start programme review'}
    description={row ? 'Complete each self-study section before submitting the review for independent decision.' : 'Set the programme, review year, lead, and due date for this review cycle.'}
    onClose={onClose} className="quality-modal"
    footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="quality-review-form" loading={busy}>{row ? 'Save self-study' : 'Create review'}</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form id="quality-review-form" className="modal-form-grid quality-form" onSubmit={(event) => void submit(event)}>
      {!row && <label className="modal-form-wide">Programme<select required value={programmeId} onChange={(event) => setProgrammeId(event.target.value)}>
        <option value="">Select a programme</option>{programmes.map((item) => <option key={item.id} value={item.id}>{item.code} · {item.name}</option>)}
      </select></label>}
      {!row && <label>Academic year<input value={academicYear} onChange={(event) => setAcademicYear(event.target.value)} required maxLength={20} /></label>}
      <label className="modal-form-wide">Review title<input value={title} onChange={(event) => setTitle(event.target.value)} required maxLength={180} /></label>
      <label>Due date<input type="date" value={dueOn} onChange={(event) => setDueOn(event.target.value)} required /></label>
      <label className="modal-form-wide">Review lead<select required value={leadStaffId} onChange={(event) => setLeadStaffId(event.target.value)}>
        <option value="">Select active staff</option>{staff.map((item) => <option key={item.accountId} value={item.accountId}>
          {item.employeeNumber} · {item.name} — {item.jobTitle}{item.department ? `, ${item.department}` : ''}</option>)}
      </select></label>
      {row && <>
        <label className="modal-form-wide">Self-study summary<textarea required rows={3} maxLength={5000} value={selfStudySummary} onChange={(event) => setSelfStudySummary(event.target.value)} /></label>
        <label className="modal-form-wide">Strengths<textarea required rows={3} maxLength={3000} value={strengths} onChange={(event) => setStrengths(event.target.value)} /></label>
        <label className="modal-form-wide">Areas for improvement<textarea required rows={3} maxLength={3000} value={areasForImprovement} onChange={(event) => setAreasForImprovement(event.target.value)} /></label>
        <label className="modal-form-wide">Recommendations<textarea required rows={3} maxLength={3000} value={recommendations} onChange={(event) => setRecommendations(event.target.value)} /></label>
      </>}
    </form>
  </ModalShell>
}

function EvidenceDialog({ row, canManage, onClose }: {
  row: ApiQualityProgrammeReview; canManage: boolean; onClose: () => void
}) {
  const [items, setItems] = useState<ApiQualityEvidence[]>([])
  const [title, setTitle] = useState(''); const [description, setDescription] = useState('')
  const [evidenceReference, setEvidenceReference] = useState('')
  const [error, setError] = useState(''); const [busy, setBusy] = useState(false)
  useEffect(() => {
    let active = true
    void admissionsApi.qualityReviewEvidence(row.id).then((result) => { if (active) setItems(result) })
      .catch((caught) => { if (active) setError(errorText(caught, 'Evidence could not be loaded.')) })
    return () => { active = false }
  }, [row.id])
  const add = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault(); setBusy(true); setError('')
    try {
      const saved = await admissionsApi.addQualityReviewEvidence(row.id, { title, description, evidenceReference })
      setItems((current) => [saved, ...current]); setTitle(''); setDescription(''); setEvidenceReference('')
      toast.success('Evidence reference attached.')
    } catch (caught) { setError(errorText(caught, 'Evidence could not be added.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={`Evidence · ${row.programmeCode}`} description={`${row.title} — ${row.programmeName}`}
    onClose={onClose} className="quality-modal"
    footer={<Button type="button" variant="outline" onClick={onClose}>Done</Button>}>
    {error && <FormError>{error}</FormError>}
    {items.length ? <div className="quality-evidence-list">{items.map((item) => <article key={item.id}>
      <strong>{item.title}</strong><p>{item.description}</p><small>{item.evidenceReference} · added {new Date(item.createdAt).toLocaleDateString()}</small>
    </article>)}</div> : <EmptyState>No evidence references are attached yet.</EmptyState>}
    {canManage && !['SUBMITTED', 'APPROVED', 'CLOSED'].includes(row.status) && <form className="modal-form-grid quality-form quality-evidence-form" onSubmit={(event) => void add(event)}>
      <label className="modal-form-wide">Evidence title<input value={title} onChange={(event) => setTitle(event.target.value)} required maxLength={180} /></label>
      <label className="modal-form-wide">Description<textarea value={description} onChange={(event) => setDescription(event.target.value)} required maxLength={1200} rows={2} /></label>
      <label className="modal-form-wide">Evidence reference<input value={evidenceReference} onChange={(event) => setEvidenceReference(event.target.value)} required maxLength={500} placeholder="Document number, URL, or repository reference" /></label>
      <div className="modal-form-wide"><Button type="submit" loading={busy}>Attach evidence</Button></div>
    </form>}
  </ModalShell>
}

function ReviewDecisionDialog({ row, onClose, onSaved }: {
  row: ApiQualityProgrammeReview; onClose: () => void; onSaved: () => void
}) {
  const [approved, setApproved] = useState(true); const [decisionNote, setDecisionNote] = useState('')
  const [busy, setBusy] = useState(false); const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault(); setBusy(true); setError('')
    try { await admissionsApi.decideQualityProgrammeReview(row.id, approved, decisionNote)
      toast.success(approved ? 'Programme review approved.' : 'Review returned for revision.'); onSaved()
    } catch (caught) { setError(errorText(caught, 'Review decision could not be recorded.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Independent review decision" description={`${row.programmeName} · ${row.academicYear}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="quality-review-decision" loading={busy}>Record decision</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form id="quality-review-decision" className="modal-form-grid quality-form" onSubmit={(event) => void submit(event)}>
      <label>Decision<select value={String(approved)} onChange={(event) => setApproved(event.target.value === 'true')}>
        <option value="true">Approve</option><option value="false">Return for revision</option></select></label>
      <label className="modal-form-wide">Decision notes<textarea required rows={4} maxLength={1200} value={decisionNote}
        onChange={(event) => setDecisionNote(event.target.value)} /></label>
    </form>
  </ModalShell>
}

function ActionDialog({ row, reviews, staff, onClose, onSaved }: {
  row?: ApiQualityImprovementAction; reviews: ApiQualityProgrammeReview[]; staff: ApiQualityStaff[]
  onClose: () => void; onSaved: () => void
}) {
  const [reviewId, setReviewId] = useState(row?.reviewId ?? '')
  const [title, setTitle] = useState(row?.title ?? '')
  const [description, setDescription] = useState(row?.description ?? '')
  const [ownerStaffId, setOwnerStaffId] = useState(row?.ownerStaffId ?? '')
  const [dueOn, setDueOn] = useState(row?.dueOn ?? todayLocal())
  const [priority, setPriority] = useState<ApiQualityActionPriority>(row?.priority ?? 'NORMAL')
  const [busy, setBusy] = useState(false); const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault(); setBusy(true); setError('')
    try {
      const payload = { title, description, ownerStaffId, dueOn, priority }
      if (row) await admissionsApi.updateQualityImprovementAction(row.id, payload)
      else await admissionsApi.createQualityImprovementAction({ ...payload, reviewId: reviewId || null })
      toast.success(row ? 'Improvement action updated.' : 'Improvement action created.')
      onSaved()
    } catch (caught) { setError(errorText(caught, 'Improvement action could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={row ? 'Edit improvement action' : 'Create improvement action'}
    description="Assign a staff owner, due date, and priority. Completed work must be independently verified."
    onClose={onClose} className="quality-modal"
    footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="quality-action-form" loading={busy}>Save action</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form id="quality-action-form" className="modal-form-grid quality-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Action title<input value={title} onChange={(event) => setTitle(event.target.value)} required maxLength={180} /></label>
      <label className="modal-form-wide">Description<textarea value={description} onChange={(event) => setDescription(event.target.value)} required maxLength={2000} rows={3} /></label>
      {!row && <label className="modal-form-wide">Linked programme review (optional)<select value={reviewId}
        onChange={(event) => setReviewId(event.target.value)}><option value="">No linked review</option>
        {reviews.filter((review) => review.status !== 'CLOSED').map((review) => <option key={review.id} value={review.id}>
          {review.programmeCode} · {review.title}</option>)}</select></label>}
      <label className="modal-form-wide">Owner<select required value={ownerStaffId} onChange={(event) => setOwnerStaffId(event.target.value)}>
        <option value="">Select active staff member</option>{staff.map((item) => <option key={item.accountId} value={item.accountId}>
          {item.employeeNumber} · {item.name} — {item.jobTitle}{item.department ? `, ${item.department}` : ''}</option>)}
      </select></label>
      <label>Due date<input type="date" value={dueOn} onChange={(event) => setDueOn(event.target.value)} required /></label>
      <label>Priority<select value={priority} onChange={(event) => setPriority(event.target.value as ApiQualityActionPriority)}>
        {priorities.map((item) => <option key={item} value={item}>{display(item)}</option>)}</select></label>
    </form>
  </ModalShell>
}

function ActionProgressDialog({ row, status, onClose, onSaved }: {
  row: ApiQualityImprovementAction; status: 'IN_PROGRESS'|'COMPLETED'; onClose: () => void; onSaved: () => void
}) {
  const [progressNote, setProgressNote] = useState(row.progressNote)
  const [busy, setBusy] = useState(false); const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault(); setBusy(true); setError('')
    try { await admissionsApi.updateQualityActionProgress(row.id, status, progressNote)
      toast.success(status === 'COMPLETED' ? 'Action submitted for independent verification.' : 'Action progress updated.')
      onSaved()
    } catch (caught) { setError(errorText(caught, 'Action progress could not be saved.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title={status === 'COMPLETED' ? 'Submit action for verification' : 'Update action progress'}
    description={row.title} onClose={onClose}
    footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="quality-action-progress" loading={busy}>Save progress</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form id="quality-action-progress" className="modal-form-grid quality-form" onSubmit={(event) => void submit(event)}>
      <label className="modal-form-wide">Progress note<textarea required rows={4} maxLength={2000}
        value={progressNote} onChange={(event) => setProgressNote(event.target.value)} /></label>
    </form>
  </ModalShell>
}

function ActionVerificationDialog({ row, onClose, onSaved }: {
  row: ApiQualityImprovementAction; onClose: () => void; onSaved: () => void
}) {
  const [approved, setApproved] = useState(true); const [note, setNote] = useState('')
  const [busy, setBusy] = useState(false); const [error, setError] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault(); setBusy(true); setError('')
    try { await admissionsApi.verifyQualityImprovementAction(row.id, approved, note)
      toast.success(approved ? 'Action independently verified.' : 'Action returned for further work.'); onSaved()
    } catch (caught) { setError(errorText(caught, 'Action verification could not be recorded.')) }
    finally { setBusy(false) }
  }
  return <ModalShell title="Verify improvement action" description={`${row.title} · owner ${row.ownerName}`}
    onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}>Cancel</Button>
      <Button type="submit" form="quality-action-verification" loading={busy}>Record verification</Button></>}>
    {error && <FormError>{error}</FormError>}
    <form id="quality-action-verification" className="modal-form-grid quality-form" onSubmit={(event) => void submit(event)}>
      <label>Verification result<select value={String(approved)} onChange={(event) => setApproved(event.target.value === 'true')}>
        <option value="true">Verify as complete</option><option value="false">Return for revision</option></select></label>
      <label className="modal-form-wide">Verification note<textarea required rows={4} maxLength={1200} value={note}
        onChange={(event) => setNote(event.target.value)} /></label>
    </form>
  </ModalShell>
}

function ResultsDialog({ row, onClose }: { row: ApiQualitySurvey; onClose: () => void }) {
  const [result, setResult] = useState<ApiQualitySurveyResults | null>(null)
  const [error, setError] = useState('')
  useEffect(() => {
    let active = true
    void admissionsApi.qualitySurveyResults(row.id).then((data) => { if (active) setResult(data) })
      .catch((caught) => { if (active) setError(errorText(caught, 'Survey results could not be loaded.')) })
    return () => { active = false }
  }, [row.id])
  return <ModalShell title={`Published results · ${row.title}`}
    description="Aggregate survey findings only. Results are withheld until at least five responses are received."
    onClose={onClose} className="quality-modal"
    footer={<Button type="button" variant="outline" onClick={onClose}>Done</Button>}>
    {error && <FormError>{error}</FormError>}
    {!result && !error && <ContentSkeleton compact label="Loading aggregate results" />}
    {result && result.resultsSuppressed && <FormError>Results are suppressed until the minimum response threshold is met.</FormError>}
    {result && !result.resultsSuppressed && <><p className="quality-results-count">{result.responseCount} responses</p>
      <div className="quality-results-list">{result.questions.map((question) => <article key={question.questionId}>
        <strong>{question.prompt}</strong><small>{question.answerCount} answers</small>
        {question.averageRating !== null && <p>Average rating: <b>{question.averageRating.toFixed(2)} / 5</b></p>}
        {question.comments.length > 0 && <ul>{question.comments.map((comment, index) => <li key={`${question.questionId}-${index}`}>{comment}</li>)}</ul>}
        {question.type === 'COMMENT' && question.comments.length === 0 && <EmptyNotice>No comments supplied.</EmptyNotice>}
      </article>)}</div></>}
  </ModalShell>
}

export function StudentQualitySurveysPage() {
  const { can } = useAppContext()
  const [surveys, setSurveys] = useState<ApiQualityStudentSurvey[]>([])
  const [loading, setLoading] = useState(true); const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [answers, setAnswers] = useState<Record<string, Record<string, string>>>({})
  const [submitting, setSubmitting] = useState('')
  useEffect(() => {
    if (!can('student:self:read')) return
    let active = true
    setLoading(true); setError('')
    void admissionsApi.studentQualitySurveys().then((rows) => { if (active) setSurveys(rows) })
      .catch((caught) => { if (active) setError(errorText(caught, 'Available quality surveys could not be loaded.')) })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, reloadKey])
  if (!can('student:self:read')) return <Card className="permission-empty"><h2>Permission required</h2>
    <p>Sign in with a student account to view available evaluations and surveys.</p></Card>
  return <div className="quality-workspace student-quality-workspace module-workspace">
    <div className="module-toolbar"><div><div className="eyebrow">Student self-service</div><h2>Course evaluations & surveys</h2>
      <p>Your student ID is stored to verify eligibility and prevent duplicate submissions; staff results do not show respondent identities.
        Avoid including personal information in written comments.</p></div>
      <Button type="button" variant="outline" size="sm" disabled={loading} onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14} /> Refresh</Button>
    </div>
    {loading ? <Card><ContentSkeleton label="Loading available surveys" /></Card> :
      error ? <ErrorState title="Surveys unavailable" description={error} onRetry={() => setReloadKey((key) => key + 1)} /> :
      surveys.length ? <div className="quality-student-surveys">{surveys.map((survey) => <StudentSurveyCard key={survey.id}
        survey={survey} answers={answers[survey.id] ?? {}}
        onAnswer={(questionId, answer) => setAnswers((current) => ({
          ...current, [survey.id]: { ...current[survey.id], [questionId]: answer },
        }))}
        submitting={submitting === survey.id} onSubmit={async (event) => {
          event.preventDefault(); setSubmitting(survey.id)
          try {
            await admissionsApi.submitStudentQualitySurvey(survey.id, survey.questions.map((question) => ({
              questionId: question.id, answer: answers[survey.id]?.[question.id] ?? '',
            })))
            toast.success('Your survey response has been submitted.')
            setReloadKey((key) => key + 1)
          } catch (caught) { toast.error(errorText(caught, 'Your response could not be submitted.')) }
          finally { setSubmitting('') }
        }} />)}</div> : <Card><EmptyState>No eligible surveys are open right now.</EmptyState></Card>}
  </div>
}

function StudentSurveyCard({ survey, answers, submitting, onAnswer, onSubmit }: {
  survey: ApiQualityStudentSurvey; answers: Record<string, string>; submitting: boolean
  onAnswer: (questionId: string, answer: string) => void
  onSubmit: (event: FormEvent<HTMLFormElement>) => void
}) {
  return <Card className="quality-student-survey"><div className="table-card-head"><div>
    <h4>{survey.title}</h4><p>{display(survey.type)}{survey.courseCode ? ` · ${survey.courseCode} ${survey.courseTitle}` : ''}
      {survey.academicYear ? ` · ${survey.academicYear} ${display(survey.semester ?? '')}` : ''} · closes {dateLabel(survey.closesOn)}</p>
    <p>{survey.description}</p></div><Badge tone={survey.submitted ? 'success' : 'info'}>{survey.submitted ? 'Submitted' : 'Open'}</Badge>
  </div>
    {survey.submitted ? <EmptyState>Your response has already been recorded.</EmptyState> :
      <form className="quality-student-form" onSubmit={onSubmit}>
        {survey.questions.map((question, index) => <fieldset key={question.id}>
          <legend>{index + 1}. {question.prompt}</legend>
          {question.type === 'RATING' ? <div className="quality-rating-options">
            {[1, 2, 3, 4, 5].map((rating) => <label key={rating}><input type="radio" name={`${survey.id}-${question.id}`}
              required value={rating} checked={answers[question.id] === String(rating)}
              onChange={() => onAnswer(question.id, String(rating))} /><span>{rating}</span></label>)}
            <small>1 = lowest · 5 = highest</small>
          </div> : <textarea required maxLength={1500} rows={3} value={answers[question.id] ?? ''}
            onChange={(event) => onAnswer(question.id, event.target.value)} placeholder="Your response" />}
        </fieldset>)}
        <Button type="submit" loading={submitting}>Submit response</Button>
      </form>}
  </Card>
}

const accreditationStatuses = ['ACCREDITED', 'PROVISIONAL', 'UNDER_REVIEW', 'EXPIRED', 'SUSPENDED', 'WITHDRAWN']

function AccreditationsPanel({ programmes, canManage }: { programmes: ApiQualityProgramme[]; canManage: boolean }) {
  const [rows, setRows] = useState<ApiProgrammeAccreditation[]>([])
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [sortKey, setSortKey] = useState<'programmeLabel' | 'accreditingBody' | 'referenceNumber' | 'status' | 'accreditedOn' | 'expiresOn' | 'nextReviewOn'>('programmeLabel')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')

  useEffect(() => {
    let active = true
    void admissionsApi.programmeAccreditations()
      .then((data) => { if (active) { setRows(data); setError('') } })
      .catch((caught: unknown) => { if (active) setError(errorText(caught, 'Accreditations could not be loaded.')) })
    return () => { active = false }
  }, [reloadKey])

  const create = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    try {
      const saved = await admissionsApi.createProgrammeAccreditation({
        programmeId: String(form.get('programmeId')),
        accreditingBody: String(form.get('accreditingBody')).trim(),
        referenceNumber: String(form.get('referenceNumber')).trim() || undefined,
        status: String(form.get('status')),
        accreditedOn: String(form.get('accreditedOn')) || undefined,
        expiresOn: String(form.get('expiresOn')) || undefined,
        nextReviewOn: String(form.get('nextReviewOn')) || undefined,
        notes: String(form.get('notes')).trim() || undefined,
      })
      setRows((current) => [saved, ...current])
      formElement.reset()
      toast.success('Programme accreditation recorded.')
    } catch (caught) { toast.error(errorText(caught, 'Accreditation could not be recorded.')) }
  }

  const expiryTone = (row: ApiProgrammeAccreditation) => {
    if (row.status !== 'ACCREDITED') return 'warning'
    if (!row.expiresOn) return 'neutral'
    const days = Math.floor((new Date(row.expiresOn).getTime() - Date.now()) / 86_400_000)
    return days < 0 ? 'danger' : days <= 180 ? 'warning' : 'success'
  }
  const sortedRows = sortTableRows(rows, (row) => row[sortKey], sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }

  return <div>
    <Card className="live-table-card">
      <div className="live-table-heading"><div><h2>Programme accreditations ({rows.length})</h2>
        <p>Regulatory accreditation status per programme: accrediting body, reference, validity window, and next review.</p></div>
        <Button type="button" variant="outline" size="sm" onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14} /> Refresh</Button></div>
      {error && <p role="alert">{error}</p>}
      {rows.length ? <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr>
          <SortableTableHeader label="Programme" sortKey="programmeLabel" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Accrediting body" sortKey="accreditingBody" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Reference" sortKey="referenceNumber" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Accredited" sortKey="accreditedOn" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Expires" sortKey="expiresOn" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Next review" sortKey="nextReviewOn" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
        </tr></thead>
        <tbody>{sortedRows.map((row) => <tr key={row.id}>
          <td><strong>{row.programmeLabel}</strong>{row.unitName && <small>{row.unitName}</small>}</td>
          <td>{row.accreditingBody}</td>
          <td>{row.referenceNumber ?? '—'}</td>
          <td><Badge tone={expiryTone(row)}>{display(row.status)}</Badge></td>
          <td>{row.accreditedOn ?? '—'}</td>
          <td>{row.expiresOn ?? '—'}</td>
          <td>{row.nextReviewOn ?? '—'}{row.notes && <small>{row.notes}</small>}</td>
        </tr>)}</tbody>
      </table></div> : <EmptyState>No programme accreditations recorded yet.</EmptyState>}
    </Card>
    {canManage && <Card className="live-form-card" style={{ marginTop: 16 }}>
      <form className="live-form-grid" onSubmit={(event) => void create(event)}>
        <h2 className="live-form-wide">Record accreditation</h2>
        <label className="live-field"><span>Programme</span><select name="programmeId" required defaultValue="">
          <option value="" disabled>Select programme</option>
          {programmes.map((programme) => <option key={programme.id} value={programme.id}>{programme.code} — {programme.name}</option>)}
        </select></label>
        <label className="live-field"><span>Accrediting body</span><input name="accreditingBody" required maxLength={150} placeholder="e.g. NCHE / UBOS / professional body" /></label>
        <label className="live-field"><span>Reference number</span><input name="referenceNumber" maxLength={80} /></label>
        <label className="live-field"><span>Status</span><select name="status" defaultValue="ACCREDITED">
          {accreditationStatuses.map((status) => <option key={status} value={status}>{display(status)}</option>)}</select></label>
        <label className="live-field"><span>Accredited on</span><input name="accreditedOn" type="date" /></label>
        <label className="live-field"><span>Expires on</span><input name="expiresOn" type="date" /></label>
        <label className="live-field"><span>Next review</span><input name="nextReviewOn" type="date" /></label>
        <label className="live-field live-form-wide"><span>Notes</span><textarea name="notes" rows={2} maxLength={1000} /></label>
        <div className="live-form-actions live-form-wide"><Button type="submit"><Plus size={14} /> Record accreditation</Button></div>
      </form>
    </Card>}
  </div>
}
