import { useEffect, useState, type FormEvent, type KeyboardEvent } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { ArrowLeftRight, Ban, BookOpen, CalendarDays, Check, CheckCircle2, ClipboardCheck, Eye, FileCheck2, Lock, RefreshCw, RotateCcw, ShieldAlert, UserRound, X } from 'lucide-react'
import toast from 'react-hot-toast'
import { maskDatabaseId } from '../../lib/formatters'
import {
  admissionsApi,
  type ApiAcademicPeriod,
  type ApiCourseAddDropRequest,
  type ApiCourseUnit,
  type ApiCreditTransferRequest,
  type ApiDefermentRequest,
  type ApiDegreeAudit,
  type ApiDisciplinaryCase,
  type ApiExamTimetable,
  type ApiMyStudentWorkflowsSummary,
  type ApiProbationRecord,
  type ApiProfileChangeRequest,
  type ApiProgramme,
  type ApiProgrammeChangeRequest,
  type ApiResultsAppeal,
  type ApiRetakeRegistration,
  type ApiSpecialExamRequest,
  type ApiStudentComplaint,
} from '../../admissions-api'
import { Badge, Button, Card, ErrorState, SortableTableHeader, sortTableRows, TableEmptyRow, TableRowActions, TableSkeleton, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'
import { StudentSearchSelect } from './StudentSearchSelect'

function statusTone(status: string): 'neutral' | 'success' | 'warning' | 'danger' | 'info' {
  if (['APPROVED', 'RESOLVED', 'CLOSED', 'REGISTERED', 'SCHEDULED'].includes(status)) return 'success'
  if (['REJECTED', 'OPEN'].includes(status)) return 'danger'
  if (['SUBMITTED', 'UNDER_REVIEW', 'MODERATED'].includes(status)) return 'warning'
  return 'info'
}

function workflowTimestamp(value: string | null | undefined) {
  if (!value) return '—'
  const timestamp = new Date(value)
  return Number.isNaN(timestamp.getTime()) ? value : timestamp.toLocaleString()
}

type StudentWorkflowAdminTab = 'academic' | 'registration' | 'exams' | 'lifecycle' | 'welfare'
const academicRequestTabs = ['programmes', 'transfers', 'standing', 'probation'] as const
const lifecycleRequestTabs = ['deferments', 'profiles', 'returns'] as const

function handleWorkflowTabKeyDown<T extends string>(
  event: KeyboardEvent<HTMLButtonElement>,
  active: T,
  tabs: readonly T[],
  setActive: (value: T) => void,
  idPrefix: string,
) {
  const activeIndex = tabs.indexOf(active)
  let nextIndex = activeIndex
  if (event.key === 'ArrowRight') nextIndex = (activeIndex + 1) % tabs.length
  else if (event.key === 'ArrowLeft') nextIndex = (activeIndex - 1 + tabs.length) % tabs.length
  else if (event.key === 'Home') nextIndex = 0
  else if (event.key === 'End') nextIndex = tabs.length - 1
  else return

  event.preventDefault()
  const next = tabs[nextIndex]
  if (next === undefined) return
  setActive(next)
  document.getElementById(`${idPrefix}-${next}-tab`)?.focus()
}

function adminTab(pathname: string): StudentWorkflowAdminTab {
  if (pathname === '/registration/course-changes') return 'registration'
  if (pathname === '/students/lifecycle-review') return 'lifecycle'
  if (pathname === '/examinations/student-requests') return 'exams'
  if (pathname === '/welfare/student-concerns') return 'welfare'
  if (pathname.startsWith('/academic/student-workflows/exams')) return 'exams'
  if (pathname.startsWith('/academic/student-workflows/welfare')) return 'welfare'
  return 'academic'
}

const studentWorkflowCategories = [
  { id: 'academic', label: 'Academic', icon: BookOpen },
  { id: 'exams', label: 'Exams', icon: FileCheck2 },
  { id: 'support', label: 'Student support', icon: ShieldAlert },
] as const

const studentWorkflowOptions = {
  academic: [
    { id: 'programme-change', label: 'Programme change', description: 'Request a change to your programme.' },
    { id: 'course-add-drop', label: 'Course add / drop', description: 'Request a course registration change.' },
    { id: 'credit-transfer', label: 'Credit transfer', description: 'Request recognition of previous study.' },
  ],
  exams: [
    { id: 'exam-request', label: 'Appeal or special exam', description: 'Ask for a remark or special examination.' },
    { id: 'retake', label: 'Retake / supplementary', description: 'Register for another examination attempt.' },
  ],
  support: [
    { id: 'student-support', label: 'Deferment, return, or complaint', description: 'Request a study break, return, or raise a concern.' },
    { id: 'profile-update', label: 'Profile update', description: 'Request a correction to your student details.' },
  ],
} as const

type StudentWorkflowCategory = typeof studentWorkflowCategories[number]['id']
type StudentWorkflowAction = typeof studentWorkflowOptions[keyof typeof studentWorkflowOptions][number]['id']

export function StudentWorkflowsAdminPage() {
  const { pathname } = useLocation()
  const tab = adminTab(pathname)
  const [periods, setPeriods] = useState<ApiAcademicPeriod[]>([])
  const [courses, setCourses] = useState<ApiCourseUnit[]>([])
  const [progChanges, setProgChanges] = useState<ApiProgrammeChangeRequest[]>([])
  const [detailRecord, setDetailRecord] = useState<{ title: string; subtitle: string; rows: Array<[string, string]> } | null>(null)
  const [addDrops, setAddDrops] = useState<ApiCourseAddDropRequest[]>([])
  const [creditTransfers, setCreditTransfers] = useState<ApiCreditTransferRequest[]>([])
  const [retakes, setRetakes] = useState<ApiRetakeRegistration[]>([])
  const [specialExams, setSpecialExams] = useState<ApiSpecialExamRequest[]>([])
  const [appeals, setAppeals] = useState<ApiResultsAppeal[]>([])
  const [deferments, setDeferments] = useState<ApiDefermentRequest[]>([])
  const [disciplinary, setDisciplinary] = useState<ApiDisciplinaryCase[]>([])
  const [complaints, setComplaints] = useState<ApiStudentComplaint[]>([])
  const [probations, setProbations] = useState<ApiProbationRecord[]>([])
  const [profileChanges, setProfileChanges] = useState<ApiProfileChangeRequest[]>([])
  const [amendedGrades, setAmendedGrades] = useState<Record<string, string>>({})
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [academicTab, setAcademicTab] = useState<'programmes' | 'transfers' | 'standing' | 'probation'>('programmes')
  const [lifecycleTab, setLifecycleTab] = useState<'deferments' | 'profiles' | 'returns'>('deferments')
  const [standingModalOpen, setStandingModalOpen] = useState(false)
  const [standingSaving, setStandingSaving] = useState(false)
  const [sortKey, setSortKey] = useState('student')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')

  const refresh = () => setReloadKey((k) => k + 1)
  const sortBy = (key: string) => {
    if (key === sortKey) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key); setSortDirection('ascending') }
  }
  useEffect(() => {
    setSortKey('student')
    setSortDirection('ascending')
  }, [tab, academicTab, lifecycleTab])
  const saveAcademicStanding = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setStandingSaving(true)
    try {
      await admissionsApi.createProbationRecord({
        studentId: String(form.get('studentId')),
        academicPeriodId: String(form.get('academicPeriodId')),
        gpa: Number(form.get('gpa')),
        standing: String(form.get('standing')),
        improvementPlan: String(form.get('improvementPlan')).trim() || undefined,
        notes: String(form.get('notes')).trim() || undefined,
      })
      toast.success('Probation record saved.')
      setStandingModalOpen(false)
      refresh()
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'Could not save probation record.')
    } finally {
      setStandingSaving(false)
    }
  }

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    Promise.all([
      admissionsApi.academicPeriods().catch(() => [] as ApiAcademicPeriod[]),
      admissionsApi.courseUnits().catch(() => [] as ApiCourseUnit[]),
      admissionsApi.programmeChanges().catch(() => [] as ApiProgrammeChangeRequest[]),
      admissionsApi.courseAddDrops().catch(() => [] as ApiCourseAddDropRequest[]),
      admissionsApi.creditTransfers().catch(() => [] as ApiCreditTransferRequest[]),
      admissionsApi.retakes().catch(() => [] as ApiRetakeRegistration[]),
      admissionsApi.specialExams().catch(() => [] as ApiSpecialExamRequest[]),
      admissionsApi.resultsAppeals().catch(() => [] as ApiResultsAppeal[]),
      admissionsApi.deferments().catch(() => [] as ApiDefermentRequest[]),
      admissionsApi.disciplinaryCases().catch(() => [] as ApiDisciplinaryCase[]),
      admissionsApi.studentComplaints().catch(() => [] as ApiStudentComplaint[]),
      admissionsApi.probationRecords().catch(() => [] as ApiProbationRecord[]),
      admissionsApi.profileChanges().catch(() => [] as ApiProfileChangeRequest[]),
    ])
      .then(([p, cu, pc, ad, ct, rt, se, ap, df, dc, cmp, prob, prof]) => {
        if (!active) return
        setPeriods(p)
        setCourses(cu)
        setProgChanges(pc)
        setAddDrops(ad)
        setCreditTransfers(ct)
        setRetakes(rt)
        setSpecialExams(se)
        setAppeals(ap)
        setDeferments(df)
        setDisciplinary(dc)
        setComplaints(cmp)
        setProbations(prob)
        setProfileChanges(prof)
      })
      .catch((err: unknown) => {
        if (active) setError(err instanceof Error ? err.message : 'Student workflows could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  return <>
    {tab !== 'academic' && tab !== 'lifecycle' && <div className="admissions-page-actions-only">
      <div className="toolbar-actions">
        <Button type="button" variant="outline" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
      </div>
    </div>}

    {error && <ErrorState title="Workflows unavailable" description={error} onRetry={refresh} />}
    {loading && <TableSkeleton rows={5} columns={6} label="Loading student workflows" />}

    {!loading && !error && tab === 'academic' && <div className="live-module-tabbar student-workflow-admin-tabbar">
      <nav className="live-module-tabs" role="tablist" aria-label="Academic request sections">
      <button type="button" role="tab" id="student-academic-programmes-tab" aria-controls="student-academic-panel" aria-selected={academicTab === 'programmes'} tabIndex={academicTab === 'programmes' ? 0 : -1} className={academicTab === 'programmes' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setAcademicTab('programmes')} onKeyDown={(event) => handleWorkflowTabKeyDown(event, academicTab, academicRequestTabs, setAcademicTab, 'student-academic')}><BookOpen size={15} aria-hidden="true" /> Programme changes ({progChanges.length})</button>
      <button type="button" role="tab" id="student-academic-transfers-tab" aria-controls="student-academic-panel" aria-selected={academicTab === 'transfers'} tabIndex={academicTab === 'transfers' ? 0 : -1} className={academicTab === 'transfers' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setAcademicTab('transfers')} onKeyDown={(event) => handleWorkflowTabKeyDown(event, academicTab, academicRequestTabs, setAcademicTab, 'student-academic')}><ArrowLeftRight size={15} aria-hidden="true" /> Credit transfers ({creditTransfers.length})</button>
      <button type="button" role="tab" id="student-academic-standing-tab" aria-controls="student-academic-panel" aria-selected={academicTab === 'standing'} tabIndex={academicTab === 'standing' ? 0 : -1} className={academicTab === 'standing' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setAcademicTab('standing')} onKeyDown={(event) => handleWorkflowTabKeyDown(event, academicTab, academicRequestTabs, setAcademicTab, 'student-academic')}><ClipboardCheck size={15} aria-hidden="true" /> Academic standing ({probations.length})</button>
      <button type="button" role="tab" id="student-academic-probation-tab" aria-controls="student-academic-panel" aria-selected={academicTab === 'probation'} tabIndex={academicTab === 'probation' ? 0 : -1} className={academicTab === 'probation' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setAcademicTab('probation')} onKeyDown={(event) => handleWorkflowTabKeyDown(event, academicTab, academicRequestTabs, setAcademicTab, 'student-academic')}><FileCheck2 size={15} aria-hidden="true" /> Probation & discontinuation records ({probations.length})</button>
      </nav>
      <Button type="button" variant="outline" size="sm" disabled={loading} onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
    </div>}

    {!loading && !error && tab === 'academic' && <>
      <section id="student-academic-panel" role="tabpanel" tabIndex={0} aria-labelledby={`student-academic-${academicTab}-tab`}>
      <Card className="live-table-card" hidden={academicTab !== 'programmes'}>
        <div className="table-card-head"><div><h4>Programme change requests ({progChanges.length})</h4><p>Approving updates the student's active programme while preserving prior programme history.</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="From" sortKey="fromProgramme" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Requested" sortKey="toProgramme" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Reason</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>{progChanges.length ? sortTableRows(progChanges, (row) => ({
            student: row.studentLabel, fromProgramme: row.fromProgrammeLabel, toProgramme: row.toProgrammeLabel, status: row.status,
          } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((r) => <tr key={r.id}>
            <td><strong>{r.studentLabel}</strong></td><td>{r.fromProgrammeLabel}</td><td>{r.toProgrammeLabel}</td><td>{r.reason}</td>
            <td><Badge tone={statusTone(r.status)}>{r.status}</Badge></td>
            <td><TableRowActions actions={[
              { label: 'View programme change', icon: Eye, onClick: () => setDetailRecord({ title: 'Programme change request', subtitle: r.studentLabel, rows: [['Student', r.studentLabel], ['From programme', r.fromProgrammeLabel], ['Requested programme', r.toProgrammeLabel], ['Reason', r.reason], ['Academic eligibility notes', r.academicEligibilityNotes ?? '—'], ['Credit transfer notes', r.creditTransferNotes ?? '—'], ['Status', r.status], ['Decision notes', r.decisionNotes ?? '—'], ['Submitted', workflowTimestamp(r.createdAt)], ['Reviewed', workflowTimestamp(r.reviewedAt)]] }) },
              ...(r.status === 'SUBMITTED' ? [
                { label: 'Approve programme change', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.decideProgrammeChange(r.id, { status: 'APPROVED', decisionNotes: 'Approved by Academic Registry' }).then(() => { toast.success('Programme change approved.'); refresh() }) },
                { label: 'Reject programme change', icon: X, tone: 'danger' as const, onClick: () => void admissionsApi.decideProgrammeChange(r.id, { status: 'REJECTED', decisionNotes: 'Declined by Academic Registry' }).then(() => { toast.success('Request rejected.'); refresh() }) },
              ] : []),
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={6} message="No programme change requests yet." />}</tbody>
        </table></div>
      </Card>

      <Card className="live-table-card" hidden={academicTab !== 'transfers'}>
        <div className="table-card-head"><div><h4>Credit transfer & course exemptions ({creditTransfers.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Previous course" sortKey="previousCourse" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Target course" sortKey="targetCourse" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Credits" sortKey="credits" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Ref</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Decision</th></tr></thead>
          <tbody>{creditTransfers.length ? sortTableRows(creditTransfers, (row) => ({
            student: row.studentLabel, previousCourse: row.previousCourseCode, targetCourse: row.targetCourseLabel,
            credits: row.creditsRequested, status: row.status,
          } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((r) => <tr key={r.id}>
            <td><strong>{r.studentLabel}</strong></td>
            <td>{r.previousInstitution} · {r.previousCourseCode} ({r.previousGrade})</td>
            <td>{r.targetCourseLabel}</td><td>{r.creditsRequested}</td>
            <td className="reference-code">{r.exemptionReference || '—'}</td>
            <td><Badge tone={statusTone(r.status)}>{r.status}</Badge></td>
            <td><TableRowActions actions={[
              { label: 'View credit transfer', icon: Eye, onClick: () => setDetailRecord({ title: 'Credit transfer / exemption', subtitle: r.studentLabel, rows: [['Student', r.studentLabel], ['Previous institution', r.previousInstitution], ['Previous programme', r.previousProgramme], ['Previous course', `${r.previousCourseCode} · ${r.previousCourseTitle}`], ['Previous grade', r.previousGrade], ['Target course', r.targetCourseLabel], ['Credits requested', String(r.creditsRequested)], ['Exemption ref', r.exemptionReference || '—'], ['Status', r.status], ['Decision notes', r.decisionNotes ?? '—'], ['Submitted', workflowTimestamp(r.createdAt)]] }) },
              ...(r.status === 'SUBMITTED' ? [
                { label: 'Approve exemption', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.decideCreditTransfer(r.id, { status: 'APPROVED', decisionNotes: 'Equivalence approved' }).then(() => { toast.success('Exemption granted.'); refresh() }) },
                { label: 'Reject exemption', icon: X, tone: 'danger' as const, onClick: () => void admissionsApi.decideCreditTransfer(r.id, { status: 'REJECTED', decisionNotes: 'Insufficient equivalence' }).then(() => { toast.success('Exemption rejected.'); refresh() }) },
              ] : []),
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={7} message="No credit transfer requests yet." />}</tbody>
        </table></div>
      </Card>

      <section className="academic-standing-panel" hidden={academicTab !== 'standing' && academicTab !== 'probation'}>
        <Card className="live-table-card" hidden={academicTab !== 'standing'}>
          <div className="table-card-head">
            <div><h4>Academic standing</h4><p>Record a student's probation or standing outcome for an academic period.</p></div>
            <Button type="button" onClick={() => setStandingModalOpen(true)}>Record standing</Button>
          </div>
        </Card>
        <Card className="live-table-card" hidden={academicTab !== 'probation'}>
          <div className="table-card-head">
            <div><h4>Probation & discontinuation records ({probations.length})</h4></div>
            <form style={{ display: 'flex', gap: 8, alignItems: 'center' }} onSubmit={(e) => {
              e.preventDefault()
              const pid = String(new FormData(e.currentTarget).get('evalPeriodId'))
              if (!pid) return
              void admissionsApi.evaluatePeriodProbation(pid)
                .then((res) => { toast.success(`Evaluated ${res.studentsEvaluated} students: ${res.probationFlagged} flagged.`); refresh() })
                .catch((err) => toast.error(err instanceof Error ? err.message : 'Evaluation failed.'))
            }}>
              <select name="evalPeriodId" required aria-label="Evaluate period"><option value="">Evaluate period…</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select>
              <Button type="submit" size="sm" variant="outline">Auto-evaluate GPA</Button>
            </form>
          </div>
          <div className="table-responsive"><table className="data-table live-data-table">
            <thead><tr><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Period" sortKey="period" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="GPA" sortKey="gpa" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Standing" sortKey="standing" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
            <tbody>{probations.length ? sortTableRows(probations, (row) => ({
              student: row.studentLabel, period: row.periodLabel, gpa: row.gpa, standing: row.standing, status: row.status,
            } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((pr) => <tr key={pr.id}>
              <td><strong>{pr.studentLabel}</strong></td><td>{pr.periodLabel}</td><td>{pr.gpa}</td>
              <td>{pr.standing}</td><td><Badge tone={statusTone(pr.status)}>{pr.status}</Badge></td>
              <td><TableRowActions actions={[
                { label: 'View probation record', icon: Eye, onClick: () => setDetailRecord({ title: 'Academic probation record', subtitle: `${pr.studentLabel} · ${pr.periodLabel}`, rows: [['Student', pr.studentLabel], ['Period', pr.periodLabel], ['GPA', String(pr.gpa)], ['Standing', pr.standing], ['Status', pr.status], ['Improvement plan', pr.improvementPlan ?? '—'], ['Advisory notes', pr.notes ?? '—'], ['Recorded', workflowTimestamp(pr.createdAt)]] }) },
                ...(pr.status === 'ACTIVE' ? [
                  { label: 'Clear probation', icon: CheckCircle2, tone: 'success' as const, onClick: () => void admissionsApi.updateProbationRecord(pr.id, { standing: 'CLEARED', status: 'CLEARED' }).then(() => { toast.success('Probation cleared.'); refresh() }) },
                  { label: 'Discontinue student', icon: Ban, tone: 'danger' as const, confirmMessage: `Discontinue ${pr.studentLabel}? This will mark the student as WITHDRAWN.`, onClick: () => void admissionsApi.updateProbationRecord(pr.id, { status: 'DISCONTINUED' }).then(() => { toast.success('Student discontinued.'); refresh() }) },
                ] : []),
              ]} /></td>
            </tr>) : <TableEmptyRow colSpan={6} message="No probation records logged." />}</tbody>
          </table></div>
        </Card>
        {academicTab === 'probation' && <Check5StudentWorkflowDecisionPanel area="academic" reloadKey={reloadKey} refresh={refresh} />}
      </section>
      </section>
    </>}

    {!loading && !error && tab === 'registration' && <Card className="live-table-card">
      <div className="table-card-head"><div><h4>Student course-change requests ({addDrops.length})</h4><p>Review student-submitted course additions and drops.</p></div></div>
      <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Period" sortKey="period" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Action" sortKey="action" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Course unit" sortKey="course" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Reason</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Decision</th></tr></thead>
        <tbody>{addDrops.length ? sortTableRows(addDrops, (row) => ({
          student: row.studentLabel, period: row.periodLabel, action: row.actionType, course: row.courseLabel, status: row.status,
        } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((r) => <tr key={r.id}>
          <td><strong>{r.studentLabel}</strong></td><td>{r.periodLabel}</td><td><Badge tone="info">{r.actionType}</Badge></td><td>{r.courseLabel}</td><td>{r.reason}</td>
          <td><Badge tone={statusTone(r.status)}>{r.status}</Badge></td>
          <td><TableRowActions actions={[
            { label: 'View course change', icon: Eye, onClick: () => setDetailRecord({ title: 'Course change request', subtitle: `${r.studentLabel} · ${r.actionType}`, rows: [['Student', r.studentLabel], ['Period', r.periodLabel], ['Action', r.actionType], ['Course unit', r.courseLabel], ['Reason', r.reason], ['Prerequisites checked', r.prerequisiteChecked ? 'Yes' : 'No'], ['Credit limit checked', r.creditLimitChecked ? 'Yes' : 'No'], ['Status', r.status], ['Decision notes', r.decisionNotes ?? '—'], ['Submitted', workflowTimestamp(r.createdAt)], ['Reviewed', workflowTimestamp(r.reviewedAt)]] }) },
            ...(r.status === 'SUBMITTED' ? [
              { label: 'Approve course change', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.decideCourseAddDrop(r.id, { status: 'APPROVED', prerequisiteChecked: true, creditLimitChecked: true, decisionNotes: 'Approved' }).then(() => { toast.success('Course change approved.'); refresh() }) },
              { label: 'Reject course change', icon: X, tone: 'danger' as const, onClick: () => void admissionsApi.decideCourseAddDrop(r.id, { status: 'REJECTED', prerequisiteChecked: true, creditLimitChecked: true, decisionNotes: 'Rejected' }).then(() => { toast.success('Course change rejected.'); refresh() }) },
            ] : []),
          ]} /></td>
        </tr>) : <TableEmptyRow colSpan={7} message="No student course-change requests yet." />}</tbody>
      </table></div>
    </Card>}

    {!loading && !error && tab === 'exams' && <>
      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Register student for retake / supplementary</h4></div></div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.createRetake({
            studentId: String(form.get('studentId')),
            academicPeriodId: String(form.get('academicPeriodId')),
            courseUnitId: String(form.get('courseUnitId')),
            examType: String(form.get('examType')),
            attemptNumber: Number(form.get('attemptNumber')),
            feeAmount: Number(form.get('feeAmount') || 0),
          }).then(() => { toast.success('Retake registration recorded.'); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not register retake.'))
        }}>
          <StudentSearchSelect label="Student" name="studentId" required />
          <label>Period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
          <label>Course unit<select name="courseUnitId" required><option value="">Select course</option>{courses.map((c) => <option key={c.id} value={c.id}>{c.code} · {c.title}</option>)}</select></label>
          <label>Type<select name="examType"><option value="RETAKE">Retake</option><option value="SUPPLEMENTARY">Supplementary</option></select></label>
          <label>Attempt #<input name="attemptNumber" type="number" min="2" max="6" defaultValue="2" required /></label>
          <label>Fee amount<input name="feeAmount" type="number" step="0.01" min="0" defaultValue="150000" /></label>
          <div className="modal-form-wide"><Button type="submit">Register retake / supplementary</Button></div>
        </form>
      </Card>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Special exams ({specialExams.length}) · Results appeals ({appeals.length}) · Retakes ({retakes.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Type / Ref</th><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Course & Period" sortKey="course" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Details</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>
            {sortTableRows(specialExams, (row) => ({
              student: row.studentLabel, course: row.courseLabel, status: row.status,
            } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((r) => <tr key={`se-${r.id}`}>
              <td><Badge tone="info">SPECIAL EXAM</Badge></td><td><strong>{r.studentLabel}</strong></td>
              <td>{r.courseLabel}<br /><small>{r.periodLabel}</small></td><td>{r.reason}</td>
              <td><Badge tone={statusTone(r.status)}>{r.status}</Badge></td>
              <td><TableRowActions actions={[
                { label: 'View special exam request', icon: Eye, onClick: () => setDetailRecord({ title: 'Special exam request', subtitle: r.studentLabel, rows: [['Student', r.studentLabel], ['Course', r.courseLabel], ['Period', r.periodLabel], ['Reason', r.reason], ['Status', r.status], ['Venue', r.venue ?? '—'], ['Decision notes', r.decisionNotes ?? '—']] }) },
                ...(r.status === 'SUBMITTED' ? [
                  { label: 'Approve special exam', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.decideSpecialExam(r.id, { status: 'APPROVED', venue: 'Special Exam Room', decisionNotes: 'Approved' }).then(() => { toast.success('Special exam approved.'); refresh() }) },
                  { label: 'Reject special exam', icon: X, tone: 'danger' as const, onClick: () => void admissionsApi.decideSpecialExam(r.id, { status: 'REJECTED', decisionNotes: 'Declined' }).then(() => { toast.success('Special exam rejected.'); refresh() }) },
                ] : []),
              ]} /></td>
            </tr>)}
            {sortTableRows(appeals, (row) => ({
              student: row.studentLabel, course: row.courseLabel, status: row.status,
            } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((a) => <tr key={`ap-${a.id}`}>
              <td className="reference-code">{a.appealReference}</td><td><strong>{a.studentLabel}</strong></td>
              <td>{a.courseLabel}<br /><small>Orig: {a.originalGrade}{a.amendedGrade ? ` → ${a.amendedGrade}` : ''}</small></td><td>{a.reason}</td>
              <td><Badge tone={statusTone(a.status)}>{a.status}</Badge></td>
              <td><div className="student-row-actions">
                {a.status === 'SUBMITTED' && <input aria-label="Amended grade" placeholder="New grade" value={amendedGrades[a.id] ?? ''} onChange={(e) => setAmendedGrades((cur) => ({ ...cur, [a.id]: e.target.value }))} style={{ width: 84 }} />}
                <TableRowActions actions={[
                  { label: 'View results appeal', icon: Eye, onClick: () => setDetailRecord({ title: 'Results appeal', subtitle: a.appealReference, rows: [['Reference', a.appealReference], ['Student', a.studentLabel], ['Course', a.courseLabel], ['Original grade', a.originalGrade], ['Amended grade', a.amendedGrade ?? '—'], ['Reason', a.reason], ['Status', a.status], ['Decision notes', a.decisionNotes ?? '—']] }) },
                  ...(a.status === 'SUBMITTED' ? [
                    { label: 'Accept appeal', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.decideResultsAppeal(a.id, { status: 'ACCEPTED', amendedGrade: amendedGrades[a.id]?.trim() || undefined, decisionNotes: 'Remarking upheld' }).then(() => { toast.success('Appeal accepted.'); refresh() }) },
                    { label: 'Reject appeal', icon: X, tone: 'danger' as const, onClick: () => void admissionsApi.decideResultsAppeal(a.id, { status: 'REJECTED', decisionNotes: 'Original mark stands' }).then(() => { toast.success('Appeal rejected.'); refresh() }) },
                  ] : []),
                ]} />
              </div></td>
            </tr>)}
            {sortTableRows(retakes, (row) => ({
              student: row.studentLabel, course: row.courseLabel, status: row.status,
            } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((rt) => <tr key={`rt-${rt.id}`}>
              <td><Badge tone="purple">{rt.examType} #{rt.attemptNumber}</Badge></td><td><strong>{rt.studentLabel}</strong></td>
              <td>{rt.courseLabel}<br /><small>{rt.periodLabel}</small></td><td>Fee: {rt.feeAmount}</td>
              <td><Badge tone={statusTone(rt.status)}>{rt.status}</Badge></td>
              <td><TableRowActions actions={[{ label: 'View retake / supplementary', icon: Eye, onClick: () => setDetailRecord({ title: 'Retake / supplementary registration', subtitle: rt.studentLabel, rows: [['Student', rt.studentLabel], ['Course', rt.courseLabel], ['Period', rt.periodLabel], ['Exam type', rt.examType], ['Attempt #', String(rt.attemptNumber)], ['Fee amount', String(rt.feeAmount)], ['Status', rt.status]] }) }]} /></td>
            </tr>)}
            {specialExams.length === 0 && appeals.length === 0 && retakes.length === 0 && <TableEmptyRow colSpan={6} message="No special exams, appeals, or retakes recorded." />}
          </tbody>
        </table></div>
      </Card>

      <Check5StudentWorkflowDecisionPanel area="exams" reloadKey={reloadKey} refresh={refresh} />
    </>}

    {!loading && !error && tab === 'lifecycle' && <div className="live-module-tabbar student-workflow-admin-tabbar">
      <nav className="live-module-tabs" role="tablist" aria-label="Deferment and profile request sections">
      <button type="button" role="tab" id="student-lifecycle-deferments-tab" aria-controls="student-lifecycle-panel" aria-selected={lifecycleTab === 'deferments'} tabIndex={lifecycleTab === 'deferments' ? 0 : -1} className={lifecycleTab === 'deferments' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setLifecycleTab('deferments')} onKeyDown={(event) => handleWorkflowTabKeyDown(event, lifecycleTab, lifecycleRequestTabs, setLifecycleTab, 'student-lifecycle')}><CalendarDays size={15} aria-hidden="true" /> Deferments ({deferments.length})</button>
      <button type="button" role="tab" id="student-lifecycle-profiles-tab" aria-controls="student-lifecycle-panel" aria-selected={lifecycleTab === 'profiles'} tabIndex={lifecycleTab === 'profiles' ? 0 : -1} className={lifecycleTab === 'profiles' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setLifecycleTab('profiles')} onKeyDown={(event) => handleWorkflowTabKeyDown(event, lifecycleTab, lifecycleRequestTabs, setLifecycleTab, 'student-lifecycle')}><UserRound size={15} aria-hidden="true" /> Profile corrections ({profileChanges.length})</button>
      <button type="button" role="tab" id="student-lifecycle-returns-tab" aria-controls="student-lifecycle-panel" aria-selected={lifecycleTab === 'returns'} tabIndex={lifecycleTab === 'returns' ? 0 : -1} className={lifecycleTab === 'returns' ? 'live-module-tab active' : 'live-module-tab'} onClick={() => setLifecycleTab('returns')} onKeyDown={(event) => handleWorkflowTabKeyDown(event, lifecycleTab, lifecycleRequestTabs, setLifecycleTab, 'student-lifecycle')}><RotateCcw size={15} aria-hidden="true" /> Return-to-study decisions</button>
      </nav>
      <Button type="button" variant="outline" size="sm" disabled={loading} onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
    </div>}

    {!loading && !error && tab === 'lifecycle' && <>
      <section id="student-lifecycle-panel" role="tabpanel" tabIndex={0} aria-labelledby={`student-lifecycle-${lifecycleTab}-tab`}>
      <Card className="live-table-card" hidden={lifecycleTab !== 'deferments'}>
        <div className="table-card-head"><div><h4>Deferment & return requests ({deferments.length})</h4><p>Review requests that change a student's active study status.</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Type" sortKey="requestType" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Period" sortKey="period" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>{deferments.length ? sortTableRows(deferments, (row) => ({
            student: row.studentLabel, requestType: row.requestType, period: row.periodLabel, status: row.status,
          } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((d) => <tr key={d.id}>
            <td><strong>{d.studentLabel}</strong></td><td>{d.requestType}</td><td>{d.periodLabel}</td>
            <td><Badge tone={statusTone(d.status)}>{d.status}</Badge></td>
            <td><TableRowActions actions={[
              { label: 'View deferment request', icon: Eye, onClick: () => setDetailRecord({ title: 'Deferment / return request', subtitle: d.studentLabel, rows: [['Student', d.studentLabel], ['Request type', d.requestType], ['Requested period', d.periodLabel], ['Expected return period', d.expectedReturnPeriod ?? '—'], ['Reason', d.reason ?? '—'], ['Status', d.status], ['Decision notes', d.decisionNotes ?? '—'], ['Submitted', workflowTimestamp(d.createdAt)]] }) },
              ...(d.status === 'SUBMITTED' ? [
                { label: 'Approve deferment', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.decideDeferment(d.id, { status: 'APPROVED', decisionNotes: 'Approved' }).then(() => { toast.success('Deferment/return approved.'); refresh() }) },
                { label: 'Reject deferment', icon: X, tone: 'danger' as const, onClick: () => void admissionsApi.decideDeferment(d.id, { status: 'REJECTED', decisionNotes: 'Declined' }).then(() => { toast.success('Request rejected.'); refresh() }) },
              ] : []),
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={5} message="No deferment or return requests yet." />}</tbody>
        </table></div>
      </Card>

      <Card className="live-table-card" hidden={lifecycleTab !== 'profiles'}>
        <div className="table-card-head"><div><h4>Profile correction requests ({profileChanges.length})</h4><p>Approving applies the requested change directly to the student profile.</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Field" sortKey="field" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Requested value" sortKey="requestedValue" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Reason</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>{profileChanges.length ? sortTableRows(profileChanges, (row) => ({
            student: row.studentLabel, field: row.fieldName, requestedValue: row.requestedValue, status: row.status,
          } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((pc) => <tr key={pc.id}>
            <td><strong>{pc.studentLabel}</strong></td><td>{pc.fieldName}</td><td>{pc.requestedValue}</td><td>{pc.reason}</td>
            <td><Badge tone={statusTone(pc.status)}>{pc.status}</Badge></td>
            <td><TableRowActions actions={[
              { label: 'View profile correction', icon: Eye, onClick: () => setDetailRecord({ title: 'Profile correction request', subtitle: pc.studentLabel, rows: [['Student', pc.studentLabel], ['Field', pc.fieldName], ['Current value', pc.currentValue ?? '—'], ['Requested value', pc.requestedValue], ['Reason', pc.reason], ['Supporting reference', pc.supportingReference ?? '—'], ['Status', pc.status], ['Decision notes', pc.decisionNotes ?? '—'], ['Submitted', workflowTimestamp(pc.createdAt)]] }) },
              ...(pc.status === 'SUBMITTED' ? [
                { label: 'Approve profile correction', icon: Check, tone: 'success' as const, onClick: () => void admissionsApi.decideProfileChange(pc.id, { status: 'APPROVED', decisionNotes: 'Verified & applied' }).then(() => { toast.success('Profile updated.'); refresh() }) },
                { label: 'Reject profile correction', icon: X, tone: 'danger' as const, onClick: () => void admissionsApi.decideProfileChange(pc.id, { status: 'REJECTED', decisionNotes: 'Insufficient evidence' }).then(() => { toast.success('Request rejected.'); refresh() }) },
              ] : []),
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={6} message="No profile correction requests yet." />}</tbody>
        </table></div>
      </Card>
      {lifecycleTab === 'returns' && <Check5StudentWorkflowDecisionPanel area="lifecycle" reloadKey={reloadKey} refresh={refresh} />}
      </section>
    </>}

    {!loading && !error && tab === 'welfare' && <>
      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Record disciplinary case</h4><p>Log a student conduct case for review by the authorized committee.</p></div></div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.createDisciplinaryCase({
            studentId: String(form.get('studentId')),
            category: String(form.get('category')).trim(),
            incidentDate: String(form.get('incidentDate')),
            summary: String(form.get('summary')).trim(),
            hearingDate: String(form.get('hearingDate')) || undefined,
          }).then(() => { toast.success('Disciplinary case logged.'); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not log case.'))
        }}>
          <StudentSearchSelect label="Student" name="studentId" required />
          <label>Category<input name="category" required placeholder="e.g. Exam malpractice" /></label>
          <label>Incident date<input name="incidentDate" type="date" required /></label>
          <label>Hearing date<input name="hearingDate" type="date" /></label>
          <label className="modal-form-wide">Summary<input name="summary" required maxLength={1000} /></label>
          <div className="modal-form-wide"><Button type="submit">Log disciplinary case</Button></div>
        </form>
      </Card>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Disciplinary cases ({disciplinary.length}) & Student complaints ({complaints.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><SortableTableHeader label="Ref" sortKey="reference" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Student" sortKey="student" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Category / Subject" sortKey="category" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Details</th><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th>Action</th></tr></thead>
          <tbody>
            {sortTableRows(disciplinary, (row) => ({
              reference: row.caseReference, student: row.studentLabel, category: row.category, status: row.status,
            } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((c) => <tr key={`dc-${c.id}`}>
              <td className="reference-code">{c.caseReference}</td><td><strong>{c.studentLabel}</strong></td>
              <td>{c.category}</td><td>{c.summary}</td>
              <td><Badge tone={statusTone(c.status)}>{c.status}</Badge></td>
              <td><TableRowActions actions={[
                { label: 'View disciplinary case', icon: Eye, onClick: () => setDetailRecord({ title: 'Disciplinary case', subtitle: c.caseReference, rows: [['Case ref', c.caseReference], ['Student', c.studentLabel], ['Category', c.category], ['Summary', c.summary], ['Outcome', c.outcome ?? '—'], ['Status', c.status]] }) },
                ...(c.status !== 'CLOSED' ? [{ label: 'Close disciplinary case', icon: Lock, tone: 'success' as const, onClick: () => void admissionsApi.updateDisciplinaryCase(c.id, { status: 'CLOSED', outcome: 'Resolved by Committee' }).then(() => { toast.success('Case closed.'); refresh() }) }] : []),
              ]} /></td>
            </tr>)}
            {sortTableRows(complaints, (row) => ({
              reference: row.ticketReference, student: row.studentLabel,
              category: `${row.category} ${row.subject}`, status: row.status,
            } as Record<string, string | number | null | undefined>)[sortKey], sortDirection).map((cmp) => <tr key={`cmp-${cmp.id}`}>
              <td className="reference-code">{cmp.ticketReference}</td><td><strong>{cmp.studentLabel}</strong></td>
              <td>{cmp.category} · {cmp.subject}</td><td>{cmp.description}</td>
              <td><Badge tone={statusTone(cmp.status)}>{cmp.status}</Badge></td>
              <td><TableRowActions actions={[
                { label: 'View complaint', icon: Eye, onClick: () => setDetailRecord({ title: 'Student complaint', subtitle: cmp.ticketReference, rows: [['Ticket ref', cmp.ticketReference], ['Student', cmp.studentLabel], ['Category', cmp.category], ['Subject', cmp.subject], ['Description', cmp.description], ['Assigned unit', cmp.assignedUnit ?? '—'], ['Resolution notes', cmp.resolutionNotes ?? '—'], ['Status', cmp.status]] }) },
                ...(cmp.status !== 'RESOLVED' ? [{ label: 'Resolve complaint', icon: CheckCircle2, tone: 'success' as const, onClick: () => void admissionsApi.resolveStudentComplaint(cmp.id, { status: 'RESOLVED', assignedUnit: 'Student Affairs', resolutionNotes: 'Resolved' }).then(() => { toast.success('Complaint resolved.'); refresh() }) }] : []),
              ]} /></td>
            </tr>)}
            {disciplinary.length === 0 && complaints.length === 0 && <TableEmptyRow colSpan={6} message="No disciplinary cases or complaints recorded." />}
          </tbody>
        </table></div>
      </Card>
    </>}
    {standingModalOpen && <ModalShell
      title="Record academic standing"
      description="Record probation or another academic standing outcome for a student."
      icon={<ClipboardCheck size={20} />}
      onClose={() => { if (!standingSaving) setStandingModalOpen(false) }}
      footer={<>
        <Button type="button" variant="ghost" disabled={standingSaving} onClick={() => setStandingModalOpen(false)}>Cancel</Button>
        <Button type="submit" form="academic-standing-form" loading={standingSaving}>Save standing</Button>
      </>}
    >
      <form id="academic-standing-form" className="modal-form-grid" onSubmit={(event) => void saveAcademicStanding(event)}>
        <StudentSearchSelect label="Student" name="studentId" required />
        <label>Period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester.replace(/_/g, ' ')}</option>)}</select></label>
        <label>GPA<input name="gpa" type="number" step="0.01" min="0" max="5" defaultValue="1.80" required /></label>
        <label>Standing<select name="standing" required><option value="PROBATION">Probation</option><option value="DISCONTINUATION_RECOMMENDED">Discontinuation recommended</option><option value="CLEARED">Cleared</option></select></label>
        <label className="modal-form-wide">Improvement plan<input name="improvementPlan" maxLength={1000} /></label>
        <label className="modal-form-wide">Notes<textarea name="notes" maxLength={1000} rows={3} /></label>
      </form>
    </ModalShell>}
    {detailRecord && (
      <ModalShell
        title={detailRecord.title}
        description={detailRecord.subtitle}
        onClose={() => setDetailRecord(null)}
        footer={<Button type="button" variant="outline" onClick={() => setDetailRecord(null)}>Close</Button>}
      >
        <div className="detail-grid">
          {detailRecord.rows.map(([label, value]) => (
            <div key={label} className="detail-item">
              <span>{label}</span>
              <strong>{value}</strong>
            </div>
          ))}
        </div>
      </ModalShell>
    )}
  </>
}

function Check5StudentWorkflowDecisionPanel({ area, reloadKey, refresh }: { area: 'academic' | 'exams' | 'lifecycle'; reloadKey: number; refresh: () => void }) {
  const [remarks, setRemarks] = useState<Awaited<ReturnType<typeof admissionsApi.resultsRemarks>>>([])
  const [plans, setPlans] = useState<Awaited<ReturnType<typeof admissionsApi.improvementPlans>>>([])
  const [discontinuations, setDiscontinuations] = useState<Awaited<ReturnType<typeof admissionsApi.discontinuations>>>([])
  const [returns, setReturns] = useState<Awaited<ReturnType<typeof admissionsApi.studentReturns>>>([])
  const [sortKey, setSortKey] = useState<'type' | 'studentId' | 'details' | 'status'>('studentId')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')

  useEffect(() => {
    let active = true
    void Promise.all([
      admissionsApi.resultsRemarks().catch(() => []),
      admissionsApi.improvementPlans().catch(() => []),
      admissionsApi.discontinuations().catch(() => []),
      admissionsApi.studentReturns().catch(() => []),
    ]).then(([r, p, d, ret]) => {
      if (!active) return
      setRemarks(r); setPlans(p); setDiscontinuations(d); setReturns(ret)
    })
    return () => { active = false }
  }, [reloadKey])

  const recordCount = area === 'academic'
    ? plans.length + discontinuations.length
    : area === 'exams' ? remarks.length : returns.length
  const title = area === 'academic' ? 'Academic progression decisions'
    : area === 'exams' ? 'Results remark decisions' : 'Return-to-study decisions'
  const sortBy = (key: string) => {
    if (key === sortKey) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(key as typeof sortKey); setSortDirection('ascending') }
  }
  const rows = sortTableRows([
    ...(area === 'exams' ? remarks.map((row) => ({
      id: `rm-${row.id}`, type: 'REMARK', studentId: row.studentId,
      details: row.reason, status: row.status, tone: 'info' as const,
      action: row.status === 'SUBMITTED' ? <TableRowActions actions={[
        { label: 'Approve remark request', icon: Check, tone: 'success', onClick: () => void admissionsApi.decideResultsRemark(row.id, { status: 'APPROVED', decisionNotes: 'Approved' }).then(() => { toast.success('Remark approved.'); refresh() }) },
        { label: 'Reject remark request', icon: X, tone: 'danger', onClick: () => void admissionsApi.decideResultsRemark(row.id, { status: 'REJECTED', decisionNotes: 'Declined' }).then(() => { toast.success('Remark rejected.'); refresh() }) },
      ]} /> : null,
    })) : []),
    ...(area === 'academic' ? plans.map((row) => ({
      id: `ip-${row.id}`, type: 'IMPROVEMENT PLAN', studentId: row.studentId,
      details: `Target GPA ${row.targetGpa} · ${row.summary}`, status: row.status, tone: 'purple' as const,
      action: row.status !== 'COMPLETED' ? <Button type="button" size="sm" onClick={() => void admissionsApi.updateImprovementPlan(row.id, { status: 'COMPLETED', notes: 'Completed' }).then(() => { toast.success('Plan completed.'); refresh() })}>Mark completed</Button> : null,
    })) : []),
    ...(area === 'academic' ? discontinuations.map((row) => ({
      id: `dc-${row.id}`, type: 'DISCONTINUATION', studentId: row.studentId,
      details: row.reason, status: row.status, tone: 'danger' as const,
      action: row.status === 'SUBMITTED' ? <TableRowActions actions={[
        { label: 'Approve discontinuation', icon: Check, tone: 'success', onClick: () => void admissionsApi.decideDiscontinuation(row.id, { status: 'APPROVED', decisionNotes: 'Confirmed' }).then(() => { toast.success('Discontinuation approved.'); refresh() }) },
        { label: 'Reject discontinuation', icon: X, tone: 'danger', onClick: () => void admissionsApi.decideDiscontinuation(row.id, { status: 'REJECTED', decisionNotes: 'Waived' }).then(() => { toast.success('Discontinuation rejected.'); refresh() }) },
      ]} /> : null,
    })) : []),
    ...(area === 'lifecycle' ? returns.map((row) => ({
      id: `sr-${row.id}`, type: 'RETURN', studentId: row.studentId,
      details: row.reason, status: row.status, tone: 'success' as const,
      action: row.status === 'SUBMITTED' ? <TableRowActions actions={[
        { label: 'Approve return-to-study', icon: Check, tone: 'success', onClick: () => void admissionsApi.decideStudentReturn(row.id, { status: 'APPROVED', decisionNotes: 'Approved' }).then(() => { toast.success('Return approved.'); refresh() }) },
        { label: 'Reject return-to-study', icon: X, tone: 'danger', onClick: () => void admissionsApi.decideStudentReturn(row.id, { status: 'REJECTED', decisionNotes: 'Declined' }).then(() => { toast.success('Return rejected.'); refresh() }) },
      ]} /> : null,
    })) : []),
  ], (row) => row[sortKey], sortDirection)

  return (
    <Card className="live-table-card" style={{ marginTop: 16 }}>
      <div className="table-card-head">
        <div>
          <h4>{title} ({recordCount})</h4>
          <p>Review and update student progression decisions for this module.</p>
        </div>
      </div>
      <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr>
          <SortableTableHeader label="Type" sortKey="type" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Student ID" sortKey="studentId" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Details" sortKey="details" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <th>Decision</th>
        </tr></thead>
        <tbody>
          {rows.map((row) => <tr key={row.id}>
            <td><Badge tone={row.tone}>{row.type}</Badge></td>
            <td className="reference-code">{maskDatabaseId(row.studentId)}</td>
            <td>{row.details}</td>
            <td><Badge tone={statusTone(row.status)}>{row.status}</Badge></td>
            <td>{row.action}</td>
          </tr>)}
          {rows.length === 0 && <TableEmptyRow colSpan={5} message="No additional decisions are recorded for this submodule." />}
        </tbody>
      </table></div>
    </Card>
  )
}

export function StudentSelfWorkflowsPage() {
  const [summary, setSummary] = useState<ApiMyStudentWorkflowsSummary | null>(null)
  const [periods, setPeriods] = useState<ApiAcademicPeriod[]>([])
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [courses, setCourses] = useState<ApiCourseUnit[]>([])
  const [timetables, setTimetables] = useState<ApiExamTimetable[]>([])
  const [degreeAudit, setDegreeAudit] = useState<ApiDegreeAudit | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [creditTransferSource, setCreditTransferSource] = useState<'internal' | 'external'>('external')
  const [previousProgrammeId, setPreviousProgrammeId] = useState('')
  const [activeView, setActiveView] = useState<'new' | 'activity'>('new')
  const [workflowCategory, setWorkflowCategory] = useState<StudentWorkflowCategory>('academic')
  const [workflowAction, setWorkflowAction] = useState<StudentWorkflowAction>('programme-change')
  const [timetableSortKey, setTimetableSortKey] = useState('course')
  const [timetableSortDirection, setTimetableSortDirection] = useState<TableSortDirection>('ascending')
  const [activitySortKey, setActivitySortKey] = useState<'workflow' | 'details' | 'status' | 'submittedAt'>('submittedAt')
  const [activitySortDirection, setActivitySortDirection] = useState<TableSortDirection>('descending')

  const refresh = () => setReloadKey((k) => k + 1)
  const sortTimetableBy = (key: string) => {
    if (key === timetableSortKey) setTimetableSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setTimetableSortKey(key); setTimetableSortDirection('ascending') }
  }
  const sortActivityBy = (key: string) => {
    if (key === activitySortKey) setActivitySortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setActivitySortKey(key as typeof activitySortKey); setActivitySortDirection(key === 'submittedAt' ? 'descending' : 'ascending') }
  }
  const workflowOptions = studentWorkflowOptions[workflowCategory]
  const activeWorkflow = workflowOptions.find((option) => option.id === workflowAction) ?? workflowOptions[0]
  const submittedRequestCount = summary
    ? Object.values(summary).reduce((count, requests) => count + requests.length, 0)
    : 0
  const submittedRequests = summary ? [
    ...summary.programmeChanges.map((row) => ({
      id: `pc-${row.id}`, workflow: 'Programme change', details: `${row.fromProgrammeLabel} → ${row.toProgrammeLabel}`,
      status: row.status, submittedAt: row.createdAt,
    })),
    ...summary.courseAddDrops.map((row) => ({
      id: `ad-${row.id}`, workflow: `Course ${row.actionType}`, details: `${row.courseLabel} (${row.periodLabel})`,
      status: row.status, submittedAt: row.createdAt,
    })),
    ...summary.resultsAppeals.map((row) => ({
      id: `ap-${row.id}`, workflow: `Results appeal (${row.appealReference})`, details: `${row.courseLabel} (${row.originalGrade})`,
      status: row.status, submittedAt: row.createdAt,
    })),
    ...summary.specialExams.map((row) => ({
      id: `se-${row.id}`, workflow: 'Special exam', details: `${row.courseLabel} (${row.periodLabel})`,
      status: row.status, submittedAt: row.createdAt,
    })),
    ...summary.deferments.map((row) => ({
      id: `df-${row.id}`, workflow: row.requestType, details: `${row.periodLabel} · ${row.reason}`,
      status: row.status, submittedAt: row.createdAt,
    })),
    ...summary.complaints.map((row) => ({
      id: `cm-${row.id}`, workflow: `Complaint (${row.ticketReference})`, details: row.subject,
      status: row.status, submittedAt: row.createdAt,
    })),
    ...summary.profileChanges.map((row) => ({
      id: `pr-${row.id}`, workflow: `Profile change (${row.fieldName})`, details: row.requestedValue,
      status: row.status, submittedAt: row.createdAt,
    })),
    ...summary.creditTransfers.map((row) => ({
      id: `ct-${row.id}`, workflow: `Credit transfer (${row.exemptionReference || 'Pending'})`,
      details: `${row.previousCourseCode} → ${row.targetCourseLabel}`, status: row.status, submittedAt: row.createdAt,
    })),
    ...summary.retakes.map((row) => ({
      id: `rt-${row.id}`, workflow: `${row.examType} #${row.attemptNumber}`,
      details: `${row.courseLabel} (${row.periodLabel})`, status: row.status, submittedAt: row.createdAt,
    })),
    ...summary.probationRecords.map((row) => ({
      id: `pb-${row.id}`, workflow: 'Academic standing', details: `${row.standing} · GPA ${row.gpa} (${row.periodLabel})`,
      status: row.status, submittedAt: row.createdAt,
    })),
  ] : []

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    Promise.all([
      admissionsApi.myStudentWorkflowsSummary(),
      admissionsApi.academicPeriods().catch(() => [] as ApiAcademicPeriod[]),
      admissionsApi.programmes().catch(() => [] as ApiProgramme[]),
      admissionsApi.courseUnits().catch(() => [] as ApiCourseUnit[]),
      admissionsApi.examTimetables().catch(() => [] as ApiExamTimetable[]),
      admissionsApi.myDegreeAudit().catch(() => null),
    ])
      .then(([s, p, pr, cu, tt, da]) => {
        if (!active) return
        setSummary(s)
        setPeriods(p)
        setProgrammes(pr)
        setCourses(cu)
        setTimetables(tt)
        setDegreeAudit(da)
      })
      .catch((err: unknown) => {
        if (active) setError(err instanceof Error ? err.message : 'Student requests could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  return <>
    <div className="admissions-page-actions-only">
      <div className="toolbar-actions">
        <Link className="ui-button ui-button-outline" to="/student/permits">Clearance & permits</Link>
        <Button type="button" variant="outline" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
      </div>
    </div>

    {error && <ErrorState title="Requests unavailable" description={error} onRetry={refresh} />}
    {loading && <TableSkeleton rows={4} columns={4} label="Loading your requests" />}

    {!loading && !error && summary && <>
      {degreeAudit && <Card className="live-table-card">
        <div className="table-card-head">
          <div>
            <h4>Degree audit & credit progress · {degreeAudit.programmeLabel}</h4>
            <p>Earned {degreeAudit.earnedCredits} / {degreeAudit.requiredCredits} credits ({degreeAudit.remainingCredits} remaining) · CGPA {degreeAudit.cumulativeGpa}</p>
          </div>
          <Badge tone={degreeAudit.graduationEligible ? 'success' : 'info'}>{degreeAudit.graduationEligible ? 'GRADUATION CREDITS MET' : 'IN PROGRESS'}</Badge>
        </div>
      </Card>}
      <div className="student-workflow-view-tabs" role="tablist" aria-label="Student workflow views">
        <button type="button" role="tab" aria-selected={activeView === 'new'} className={activeView === 'new' ? 'active' : ''} onClick={() => setActiveView('new')}>
          <ClipboardCheck size={16} /> New request
        </button>
        <button type="button" role="tab" aria-selected={activeView === 'activity'} className={activeView === 'activity' ? 'active' : ''} onClick={() => setActiveView('activity')}>
          <FileCheck2 size={16} /> My activity <span className="student-workflow-count">{submittedRequestCount}</span>
        </button>
      </div>

      {activeView === 'new' && <>
        <section className="student-workflow-builder" aria-labelledby="student-workflow-builder-title">
          <div className="student-workflow-builder-heading">
            <div>
              <span className="eyebrow">REQUEST CENTER</span>
              <h2 id="student-workflow-builder-title">What do you need help with?</h2>
              <p>Choose a category, then select a request to open its form.</p>
            </div>
          </div>
          <div className="student-workflow-category-tabs" role="tablist" aria-label="Request categories">
            {studentWorkflowCategories.map(({ id, label, icon: Icon }) => (
              <button
                type="button"
                role="tab"
                id={`student-workflow-category-${id}`}
                aria-selected={workflowCategory === id}
                aria-controls="student-workflow-options"
                className={workflowCategory === id ? 'active' : ''}
                key={id}
                onClick={() => {
                  setWorkflowCategory(id)
                  setWorkflowAction(studentWorkflowOptions[id][0].id)
                }}
              >
                <Icon size={15} /> {label}
              </button>
            ))}
          </div>
          <div className="student-workflow-options" id="student-workflow-options" role="tablist" aria-label={`${activeWorkflow.label} request options`}>
            {workflowOptions.map((option) => (
              <button
                type="button"
                role="tab"
                id={`student-workflow-action-${option.id}`}
                aria-selected={workflowAction === option.id}
                aria-controls="student-workflow-form"
                className={workflowAction === option.id ? 'active' : ''}
                key={option.id}
                onClick={() => setWorkflowAction(option.id)}
              >
                <strong>{option.label}</strong>
                <small>{option.description}</small>
              </button>
            ))}
          </div>
        </section>

      <div className="student-workflow-form-grid" id="student-workflow-form" role="tabpanel" aria-labelledby={`student-workflow-action-${activeWorkflow.id}`}>
        {activeWorkflow.id === 'programme-change' && <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Programme change request</h4></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.submitMyProgrammeChange({
              toProgrammeId: String(form.get('toProgrammeId')),
              reason: String(form.get('reason')).trim(),
            }).then(() => { toast.success('Programme change submitted.'); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit request.'))
          }}>
            <label>Requested programme<select name="toProgrammeId" required><option value="">Select programme</option>{programmes.map((p) => <option key={p.id} value={p.id}>{p.code} · {p.name}</option>)}</select></label>
            <label className="modal-form-wide">Reason<input name="reason" required maxLength={1000} /></label>
            <div className="modal-form-wide"><Button type="submit">Submit programme change</Button></div>
          </form>
        </Card>}

        {activeWorkflow.id === 'course-add-drop' && <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Course add / drop request</h4></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.submitMyCourseAddDrop({
              academicPeriodId: String(form.get('academicPeriodId')),
              courseUnitId: String(form.get('courseUnitId')),
              actionType: String(form.get('actionType')),
              reason: String(form.get('reason')).trim(),
            }).then(() => { toast.success('Course add/drop submitted.'); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit request.'))
          }}>
            <label>Period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <label>Course unit<select name="courseUnitId" required><option value="">Select course</option>{courses.map((c) => <option key={c.id} value={c.id}>{c.code} · {c.title}</option>)}</select></label>
            <label>Action<select name="actionType"><option value="ADD">Add course</option><option value="DROP">Drop course</option></select></label>
            <label className="modal-form-wide">Reason<input name="reason" required maxLength={600} /></label>
            <div className="modal-form-wide"><Button type="submit">Submit add/drop</Button></div>
          </form>
        </Card>}

        {activeWorkflow.id === 'exam-request' && <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Results appeal / special exam</h4></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            const kind = String(form.get('kind'))
            const payload = {
              academicPeriodId: String(form.get('academicPeriodId')),
              courseUnitId: String(form.get('courseUnitId')),
              reason: String(form.get('reason')).trim(),
            }
            const req = kind === 'APPEAL'
              ? admissionsApi.submitMyResultsAppeal({ ...payload, originalGrade: String(form.get('originalGrade') || 'F') })
              : admissionsApi.submitMySpecialExam(payload)
            void req.then(() => { toast.success('Exam request submitted.'); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit request.'))
          }}>
            <label>Request type<select name="kind"><option value="APPEAL">Results appeal / remark</option><option value="SPECIAL">Special examination</option></select></label>
            <label>Period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <label>Course unit<select name="courseUnitId" required><option value="">Select course</option>{courses.map((c) => <option key={c.id} value={c.id}>{c.code} · {c.title}</option>)}</select></label>
            <label>Original grade (if appeal)<input name="originalGrade" defaultValue="C" maxLength={20} /></label>
            <label className="modal-form-wide">Reason<input name="reason" required maxLength={800} /></label>
            <div className="modal-form-wide"><Button type="submit">Submit exam request</Button></div>
          </form>
        </Card>}

        {activeWorkflow.id === 'student-support' && <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Deferment, return, or complaint</h4></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            const kind = String(form.get('kind'))
            const req = kind === 'COMPLAINT'
              ? admissionsApi.submitMyComplaint({
                  category: 'ACADEMIC_OR_WELFARE',
                  subject: String(form.get('subject')).trim(),
                  description: String(form.get('reason')).trim(),
                })
              : admissionsApi.submitMyDeferment({
                  requestType: kind,
                  academicPeriodId: String(form.get('academicPeriodId')),
                  reason: String(form.get('reason')).trim(),
                })
            void req.then(() => { toast.success('Submission recorded.'); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit.'))
          }}>
            <label>Type<select name="kind"><option value="DEFERMENT">Deferment of study</option><option value="RETURN_TO_STUDY">Return to study</option><option value="COMPLAINT">Student complaint / grievance</option></select></label>
            <label>Period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <label className="modal-form-wide">Subject (if complaint)<input name="subject" defaultValue="Student request" maxLength={200} /></label>
            <label className="modal-form-wide">Reason / details<input name="reason" required maxLength={800} /></label>
            <div className="modal-form-wide"><Button type="submit">Submit</Button></div>
          </form>
        </Card>}
        {activeWorkflow.id === 'profile-update' && <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Profile update request</h4></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.submitMyProfileChange({
              fieldName: String(form.get('fieldName')),
              requestedValue: String(form.get('requestedValue')).trim(),
              reason: String(form.get('reason')).trim(),
            }).then(() => { toast.success('Profile update request submitted.'); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit request.'))
          }}>
            <label>Field<select name="fieldName"><option value="PHONE">Phone number</option><option value="ADDRESS">Address</option><option value="EMERGENCY_CONTACT">Emergency contact</option><option value="FIRST_NAME">First name</option><option value="LAST_NAME">Last name</option></select></label>
            <label>Requested value<input name="requestedValue" required maxLength={255} /></label>
            <label className="modal-form-wide">Reason<input name="reason" required maxLength={600} /></label>
            <div className="modal-form-wide"><Button type="submit">Submit profile update</Button></div>
          </form>
        </Card>}

        {activeWorkflow.id === 'credit-transfer' && <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Credit transfer / course exemption</h4></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            const internalProgramme = creditTransferSource === 'internal'
              ? programmes.find((programme) => programme.id === previousProgrammeId)
              : undefined
            const internalCourse = creditTransferSource === 'internal'
              ? courses.find((course) => course.id === String(form.get('internalCourseUnitId'))
                && course.programmeId === previousProgrammeId)
              : undefined
            if (creditTransferSource === 'internal' && (!internalProgramme || !internalCourse)) {
              toast.error("Select a programme and course from this institution's catalog.")
              return
            }
            void admissionsApi.submitMyCreditTransfer({
              previousInstitution: creditTransferSource === 'internal'
                ? 'Internal (this institution)' : String(form.get('previousInstitution')).trim(),
              previousProgramme: internalProgramme
                ? `${internalProgramme.code} · ${internalProgramme.name}` : String(form.get('previousProgramme')).trim(),
              previousCourseCode: internalCourse?.code ?? String(form.get('previousCourseCode')).trim(),
              previousCourseTitle: internalCourse?.title ?? String(form.get('previousCourseTitle')).trim(),
              previousGrade: String(form.get('previousGrade')).trim(),
              creditsRequested: Number(form.get('creditsRequested')),
              targetCourseUnitId: String(form.get('targetCourseUnitId')),
            }).then(() => { toast.success('Credit transfer request submitted.'); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit credit transfer.'))
          }}>
            <label>Previous study source<select name="creditTransferSource" value={creditTransferSource}
              onChange={(event) => {
                setCreditTransferSource(event.target.value as 'internal' | 'external')
                setPreviousProgrammeId('')
              }}>
              <option value="external">Another institution</option>
              <option value="internal">This institution</option>
            </select></label>
            {creditTransferSource === 'internal' ? <>
              <label>Previous programme<select name="internalProgrammeId" value={previousProgrammeId} required
                onChange={(event) => setPreviousProgrammeId(event.target.value)}>
                <option value="">Select a programme</option>{programmes.map((programme) =>
                  <option key={programme.id} value={programme.id}>{programme.code} · {programme.name}</option>)}
              </select></label>
              <label>Previous course<select name="internalCourseUnitId" required disabled={!previousProgrammeId}>
                <option value="">Select a course</option>{courses.filter((course) => course.programmeId === previousProgrammeId).map((course) =>
                  <option key={course.id} value={course.id}>{course.code} · {course.title}</option>)}
              </select></label>
            </> : <>
              <label>Previous institution<input name="previousInstitution" required /></label>
              <label>Previous programme<input name="previousProgramme" required /></label>
              <label>Previous course code<input name="previousCourseCode" required /></label>
              <label>Previous course title<input name="previousCourseTitle" required /></label>
            </>}
            <label>Previous grade<input name="previousGrade" required defaultValue="B" /></label>
            <label>Credits<input name="creditsRequested" type="number" min="1" defaultValue="3" required /></label>
            <label className="modal-form-wide">Target equivalent course<select name="targetCourseUnitId" required><option value="">Select course</option>{courses.map((c) => <option key={c.id} value={c.id}>{c.code} · {c.title}</option>)}</select></label>
            <div className="modal-form-wide"><Button type="submit">Submit credit transfer</Button></div>
          </form>
        </Card>}

        {activeWorkflow.id === 'retake' && <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Retake / supplementary registration</h4></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.submitMyRetake({
              academicPeriodId: String(form.get('academicPeriodId')),
              courseUnitId: String(form.get('courseUnitId')),
              examType: String(form.get('examType')),
              attemptNumber: Number(form.get('attemptNumber')),
              notes: String(form.get('notes')).trim() || undefined,
            }).then(() => { toast.success('Retake registration submitted.'); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit retake.'))
          }}>
            <label>Period<select name="academicPeriodId" required><option value="">Select period</option>{periods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}</select></label>
            <label>Course unit<select name="courseUnitId" required><option value="">Select course</option>{courses.map((c) => <option key={c.id} value={c.id}>{c.code} · {c.title}</option>)}</select></label>
            <label>Type<select name="examType"><option value="RETAKE">Retake</option><option value="SUPPLEMENTARY">Supplementary</option></select></label>
            <label>Attempt #<input name="attemptNumber" type="number" min="2" max="6" defaultValue="2" required /></label>
            <label className="modal-form-wide">Notes<input name="notes" maxLength={500} /></label>
            <div className="modal-form-wide"><Button type="submit">Register retake / supplementary</Button></div>
          </form>
        </Card>}
      </div>
      </>}
      {activeView === 'activity' && <>
      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Published examination timetable ({timetables.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr>
            <SortableTableHeader label="Course" sortKey="course" activeSortKey={timetableSortKey} direction={timetableSortDirection} onSort={sortTimetableBy} />
            <SortableTableHeader label="Period" sortKey="period" activeSortKey={timetableSortKey} direction={timetableSortDirection} onSort={sortTimetableBy} />
            <SortableTableHeader label="Date & Time" sortKey="date" activeSortKey={timetableSortKey} direction={timetableSortDirection} onSort={sortTimetableBy} />
            <SortableTableHeader label="Venue" sortKey="venue" activeSortKey={timetableSortKey} direction={timetableSortDirection} onSort={sortTimetableBy} />
            <SortableTableHeader label="Status" sortKey="status" activeSortKey={timetableSortKey} direction={timetableSortDirection} onSort={sortTimetableBy} />
          </tr></thead>
          <tbody>{timetables.length ? sortTableRows(timetables, (row) => ({
            course: row.courseLabel, period: row.periodLabel, date: `${row.examDate} ${row.startTime}`,
            venue: row.venue, status: row.status,
          } as Record<string, string | number | null | undefined>)[timetableSortKey], timetableSortDirection).map((t) => <tr key={t.id}>
            <td><strong>{t.courseLabel}</strong></td><td>{t.periodLabel}</td>
            <td>{t.examDate} · {t.startTime}–{t.endTime}</td><td>{t.venue}</td>
            <td><Badge tone={statusTone(t.status)}>{t.status}</Badge></td>
          </tr>) : <TableEmptyRow colSpan={5} message="No examination timetable slots published yet." />}</tbody>
        </table></div>
      </Card>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>My submitted requests</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr>
            <SortableTableHeader label="Workflow" sortKey="workflow" activeSortKey={activitySortKey} direction={activitySortDirection} onSort={sortActivityBy} />
            <SortableTableHeader label="Details" sortKey="details" activeSortKey={activitySortKey} direction={activitySortDirection} onSort={sortActivityBy} />
            <SortableTableHeader label="Status" sortKey="status" activeSortKey={activitySortKey} direction={activitySortDirection} onSort={sortActivityBy} />
            <SortableTableHeader label="Submitted" sortKey="submittedAt" activeSortKey={activitySortKey} direction={activitySortDirection} onSort={sortActivityBy} />
          </tr></thead>
          <tbody>{sortTableRows(submittedRequests, (row) => row[activitySortKey], activitySortDirection)
            .map((row) => <tr key={row.id}>
              <td>{row.workflow}</td><td>{row.details}</td>
              <td><Badge tone={statusTone(row.status)}>{row.status}</Badge></td>
              <td>{new Date(row.submittedAt).toLocaleString()}</td>
            </tr>)}
            {submittedRequestCount === 0 && <TableEmptyRow colSpan={4} message="You have not submitted any workflow requests yet." />}
          </tbody>
        </table></div>
      </Card>
      </>}
    </>}
  </>
}
