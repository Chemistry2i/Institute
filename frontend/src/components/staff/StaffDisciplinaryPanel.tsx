import { useEffect, useState, type FormEvent } from 'react'
import { Gavel, Plus } from 'lucide-react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiStaff,
  type ApiStaffDisciplinaryCase,
  type ApiStaffDisciplinaryDecision,
  type ApiStaffDisciplinaryEvidence,
  type ApiStaffDisciplinaryHearing,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { maskDatabaseId } from '../../lib/formatters'
import { ModalShell } from '../shared/ModuleWorkspace'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState, SortableTableHeader, TableEmptyRow, sortTableRows, type TableSortDirection } from '../shared/ui'

const STATUS_FLOW: Record<string, string[]> = {
  OPEN: ['UNDER_INVESTIGATION', 'CLOSED'],
  UNDER_INVESTIGATION: ['HEARING_SCHEDULED', 'CLOSED'],
  HEARING_SCHEDULED: ['DECIDED', 'UNDER_INVESTIGATION'],
  DECIDED: ['CLOSED', 'APPEALED'],
  APPEALED: ['CLOSED'],
}

export function StaffDisciplinaryPanel() {
  const { can } = useAppContext()
  const canManage = can('staff.manage')
  const [cases, setCases] = useState<ApiStaffDisciplinaryCase[]>([])
  const [staff, setStaff] = useState<ApiStaff[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [creating, setCreating] = useState(false)
  const [selected, setSelected] = useState<ApiStaffDisciplinaryCase | null>(null)
  const [reloadKey, setReloadKey] = useState(0)
  const [sortKey, setSortKey] = useState<'caseReference' | 'staff' | 'category' | 'status' | 'reportedAt'>('caseReference')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')

  const refresh = () => setReloadKey((key) => key + 1)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.staffDisciplinaryCases(),
      admissionsApi.staff('', 0, 200).then((page) => page.content).catch(() => [] as ApiStaff[]),
    ]).then(([caseRows, staffRows]) => {
      if (!active) return
      setCases(caseRows)
      setStaff(staffRows)
    }).catch((caught) => {
      if (active) setError(caught instanceof Error ? caught.message : 'Staff disciplinary cases could not be loaded.')
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const staffName = (accountId: string | null | undefined) => {
    const match = staff.find((person) => person.accountId === accountId)
    return match ? `${match.firstName} ${match.lastName}` : (accountId ? `Staff ${maskDatabaseId(accountId)}` : '—')
  }
  const sortedCases = sortTableRows(cases, (row) => {
    if (sortKey === 'staff') return staffName(row.staffAccountId)
    return row[sortKey]
  }, sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }

  const createCase = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.createStaffDisciplinaryCase({
        staffAccountId: String(form.get('staffAccountId')),
        category: String(form.get('category')).trim(),
        allegation: String(form.get('allegation')).trim(),
      })
      toast.success('Disciplinary case opened.')
      setCreating(false)
      refresh()
    } catch (caught) {
      toast.error(caught instanceof Error ? caught.message : 'Could not open the disciplinary case.')
    }
  }

  const changeStatus = async (row: ApiStaffDisciplinaryCase, status: string) => {
    try {
      const updated = await admissionsApi.changeStaffDisciplinaryStatus(row.id, status)
      toast.success(`Case ${updated.caseReference} moved to ${status.replace(/_/g, ' ').toLowerCase()}.`)
      if (selected?.id === row.id) setSelected({ ...selected, status: updated.status })
      refresh()
    } catch (caught) {
      toast.error(caught instanceof Error ? caught.message : 'Status change failed.')
    }
  }

  if (loading) return <Card><ContentSkeleton label="Loading staff disciplinary cases" /></Card>
  if (error) return <ErrorState title="Disciplinary cases unavailable" description={error} onRetry={refresh} />

  return <>
    <Card className="module-table-card student-directory-card staff-hr-table-card">
      <div className="table-card-head">
        <div><h4>Staff disciplinary cases ({cases.length})</h4><p>Case registration, investigation evidence, hearings, decisions and appeals for staff conduct matters.</p></div>
        {canManage && <Button type="button" onClick={() => setCreating(true)}><Plus size={14} /> Open case</Button>}
      </div>
      <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr>
          <SortableTableHeader label="Case" sortKey="caseReference" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Staff member" sortKey="staff" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Category" sortKey="category" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Reported" sortKey="reportedAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <th>Actions</th></tr></thead>
        <tbody>{sortedCases.length ? sortedCases.map((row) => <tr key={row.id}>
          <td><strong className="reference-code">{row.caseReference}</strong><small>{row.allegation.slice(0, 80)}{row.allegation.length > 80 ? '…' : ''}</small></td>
          <td>{staffName(row.staffAccountId)}<small>{row.staffNumber ?? ''}</small></td>
          <td>{row.category}</td>
          <td><Badge tone={row.status === 'CLOSED' ? 'neutral' : row.status === 'DECIDED' ? 'info' : 'warning'}>{row.status.replace(/_/g, ' ')}</Badge></td>
          <td>{row.reportedAt ? new Date(row.reportedAt).toLocaleDateString() : '—'}</td>
          <td><div className="student-row-actions">
            <Button type="button" size="sm" variant="outline" onClick={() => setSelected(row)}>Open file</Button>
            {canManage && (STATUS_FLOW[row.status] ?? []).map((next) =>
              <Button key={next} type="button" size="sm" variant="outline" onClick={() => void changeStatus(row, next)}>
                {next === 'UNDER_INVESTIGATION' ? 'Investigate' : next === 'CLOSED' ? 'Close' : next.replace(/_/g, ' ')}
              </Button>)}
          </div></td>
        </tr>) : <TableEmptyRow colSpan={6} message="No staff disciplinary cases have been opened." />}</tbody>
      </table></div>
    </Card>

    {creating && <ModalShell title="Open staff disciplinary case"
      description="Register a conduct matter against a staff member. Evidence, hearings and decisions are added on the case file."
      icon={<Gavel size={20} />} onClose={() => setCreating(false)}
      footer={<><Button type="button" variant="ghost" onClick={() => setCreating(false)}>Cancel</Button>
        <Button type="submit" form="create-staff-disciplinary-case">Open case</Button></>}>
      <form id="create-staff-disciplinary-case" className="modal-form-grid" onSubmit={(event) => void createCase(event)}>
        <label className="modal-form-wide">Staff member
          <select name="staffAccountId" required defaultValue="">
            <option value="" disabled>Select staff member</option>
            {staff.map((person) => <option key={person.accountId} value={person.accountId}>{person.employeeNumber} · {person.firstName} {person.lastName}</option>)}
          </select></label>
        <label className="modal-form-wide">Category<input name="category" required maxLength={80} placeholder="e.g. Misconduct, Absenteeism, Negligence" /></label>
        <label className="modal-form-wide">Allegation<textarea name="allegation" required maxLength={2000} rows={4} placeholder="Describe the alleged conduct matter" /></label>
      </form>
    </ModalShell>}

    {selected && <CaseFileModal caseRow={selected} staffName={staffName(selected.staffAccountId)}
      canManage={canManage} onClose={() => setSelected(null)} onChanged={(status) => {
        setSelected((current) => current ? { ...current, status } : current)
        refresh()
      }} />}
  </>
}

function CaseFileModal({ caseRow, staffName, canManage, onClose, onChanged }: {
  caseRow: ApiStaffDisciplinaryCase
  staffName: string
  canManage: boolean
  onClose: () => void
  onChanged: (status: string) => void
}) {
  const [evidence, setEvidence] = useState<ApiStaffDisciplinaryEvidence[]>([])
  const [hearings, setHearings] = useState<ApiStaffDisciplinaryHearing[]>([])
  const [decisions, setDecisions] = useState<ApiStaffDisciplinaryDecision[]>([])
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    void Promise.all([
      admissionsApi.staffDisciplinaryEvidence(caseRow.id),
      admissionsApi.staffDisciplinaryHearings(caseRow.id),
      admissionsApi.staffDisciplinaryDecisions(caseRow.id),
    ]).then(([evidenceRows, hearingRows, decisionRows]) => {
      if (!active) return
      setEvidence(evidenceRows)
      setHearings(hearingRows)
      setDecisions(decisionRows)
    }).catch((caught) => {
      if (active) setError(caught instanceof Error ? caught.message : 'Case file could not be loaded.')
    })
    return () => { active = false }
  }, [caseRow.id, reloadKey])

  const refreshFile = () => setReloadKey((key) => key + 1)
  const submit = (action: () => Promise<unknown>, success: string) => async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    try {
      await action()
      toast.success(success)
      refreshFile()
    } catch (caught) {
      toast.error(caught instanceof Error ? caught.message : 'The case file update failed.')
    }
  }

  return <ModalShell title={`Case ${caseRow.caseReference}`}
    description={`${staffName} · ${caseRow.category} · ${caseRow.status.replace(/_/g, ' ')}`}
    icon={<Gavel size={20} />} onClose={onClose}
    footer={<Button type="button" variant="ghost" onClick={onClose}>Close</Button>}>
    <p>{caseRow.allegation}</p>
    {error && <ErrorState title="Case file unavailable" description={error} onRetry={refreshFile} />}

    <h4>Evidence ({evidence.length})</h4>
    {evidence.length ? <ul className="case-file-list">{evidence.map((item) => <li key={item.id}><strong>{item.title}</strong>{item.description ? ` — ${item.description}` : ''}{item.fileReference ? ` (${item.fileReference})` : ''}</li>)}</ul>
      : <EmptyNotice>No evidence has been attached yet.</EmptyNotice>}
    {canManage && <form className="modal-form-grid" onSubmit={(event) => {
      const form = new FormData(event.currentTarget)
      void submit(() => admissionsApi.addStaffDisciplinaryEvidence(caseRow.id, {
        title: String(form.get('title')).trim(),
        description: String(form.get('description') ?? '').trim() || undefined,
        fileReference: String(form.get('fileReference') ?? '').trim() || undefined,
      }), 'Evidence added to the case file.')(event)
      event.currentTarget.reset()
    }}>
      <label>Evidence title<input name="title" required maxLength={200} /></label>
      <label>File reference<input name="fileReference" maxLength={500} placeholder="Document store reference (optional)" /></label>
      <label className="modal-form-wide">Description<textarea name="description" rows={2} maxLength={2000} /></label>
      <div className="modal-form-wide"><Button type="submit" size="sm">Add evidence</Button></div>
    </form>}

    <h4>Hearings ({hearings.length})</h4>
    {hearings.length ? <ul className="case-file-list">{hearings.map((item) => <li key={item.id}><strong>{item.hearingDate ?? 'Date TBC'}</strong>{item.panelMembers ? ` · Panel: ${item.panelMembers}` : ''}{item.outcomeNotes ? ` — ${item.outcomeNotes}` : ''}</li>)}</ul>
      : <EmptyNotice>No hearings have been scheduled.</EmptyNotice>}
    {canManage && <form className="modal-form-grid" onSubmit={(event) => {
      const form = new FormData(event.currentTarget)
      void submit(async () => {
        await admissionsApi.scheduleStaffDisciplinaryHearing(caseRow.id, {
          hearingDate: String(form.get('hearingDate') ?? '').trim() || undefined,
          panelMembers: String(form.get('panelMembers') ?? '').trim() || undefined,
          outcomeNotes: String(form.get('outcomeNotes') ?? '').trim() || undefined,
        })
        onChanged('HEARING_SCHEDULED')
      }, 'Hearing scheduled and case moved to Hearing scheduled.')(event)
      event.currentTarget.reset()
    }}>
      <label>Hearing date<input name="hearingDate" type="date" /></label>
      <label>Panel members<input name="panelMembers" maxLength={500} placeholder="Names / roles (optional)" /></label>
      <label className="modal-form-wide">Outcome notes<textarea name="outcomeNotes" rows={2} maxLength={2000} /></label>
      <div className="modal-form-wide"><Button type="submit" size="sm">Schedule hearing</Button></div>
    </form>}

    <h4>Decisions &amp; sanctions ({decisions.length})</h4>
    {decisions.length ? <ul className="case-file-list">{decisions.map((item) => <li key={item.id}><strong>{item.sanction}</strong> — {item.decisionNote ?? 'No note'}
      <small>Decided {item.decidedAt ? new Date(item.decidedAt).toLocaleDateString() : '—'} · Appeal {item.appealStatus.toLowerCase()}{item.appealDeadline ? ` by ${item.appealDeadline}` : ''}{item.appealNote ? ` — ${item.appealNote}` : ''}</small></li>)}</ul>
      : <EmptyNotice>No decision has been recorded.</EmptyNotice>}
    {canManage && <form className="modal-form-grid" onSubmit={(event) => {
      const form = new FormData(event.currentTarget)
      void submit(async () => {
        await admissionsApi.recordStaffDisciplinaryDecision(caseRow.id, {
          sanction: String(form.get('sanction')).trim(),
          decisionNote: String(form.get('decisionNote') ?? '').trim() || undefined,
          appealWindowDays: Number(form.get('appealWindowDays') ?? 14) || 14,
        })
        onChanged('DECIDED')
      }, 'Decision recorded.')(event)
      event.currentTarget.reset()
    }}>
      <label>Sanction<input name="sanction" required maxLength={200} placeholder="e.g. Written warning" /></label>
      <label>Appeal window (days)<input name="appealWindowDays" type="number" min="0" max="90" defaultValue="14" /></label>
      <label className="modal-form-wide">Decision note<textarea name="decisionNote" rows={2} maxLength={2000} /></label>
      <div className="modal-form-wide"><Button type="submit" size="sm">Record decision</Button></div>
    </form>}
    {canManage && decisions.length > 0 && <form className="modal-form-grid" onSubmit={(event) => {
      const form = new FormData(event.currentTarget)
      void submit(async () => {
        await admissionsApi.fileStaffDisciplinaryAppeal(caseRow.id, String(form.get('note')).trim())
        onChanged('APPEALED')
      }, 'Appeal filed on the latest decision.')(event)
      event.currentTarget.reset()
    }}>
      <label className="modal-form-wide">Appeal note<textarea name="note" required rows={2} maxLength={2000} placeholder="Grounds for appeal against the latest decision" /></label>
      <div className="modal-form-wide"><Button type="submit" size="sm" variant="outline">File appeal</Button></div>
    </form>}
  </ModalShell>
}
