import { useEffect, useMemo, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { Check, ClipboardCheck, Plus, Send, ShieldCheck, X } from 'lucide-react'
import { admissionsApi, type ApiEligibilityCriteria, type ApiEligibilityCriteriaPayload, type ApiIntake, type ApiProgramme } from '../admissions-api'
import { useAppContext } from '../app-context'
import { Badge, Button, Card, ErrorState } from './ui'

const schemes = [
  ['UACE_DIRECT', 'UACE Direct Entry'],
  ['DIPLOMA_ENTRY', 'Diploma Holders Entry'],
  ['HEC_ENTRY', 'Higher Education Certificate'],
  ['MATURE_AGE_ENTRY', 'Mature Age Entry'],
  ['INTERNATIONAL_ENTRY', 'International / Equivalent'],
  ['DEGREE_HOLDERS_ENTRY', 'Degree Holders Entry'],
  ['MASTERS_ENTRY', "Master's Entry"],
  ['PHD_ENTRY', 'PhD / Doctoral Entry'],
] as const

function blankCriteria(intake: string, programmeId: string, admissionScheme: string): ApiEligibilityCriteriaPayload {
  return {
    intake,
    programmeId,
    admissionScheme,
    minimumScore: 60,
    borderlineScore: 45,
    minimumSubjects: 5,
    minimumUcePasses: 5,
    minimumUacePrincipalPasses: 2,
    sameSittingRequired: true,
    essentialSubjects: [],
    relevantSubjects: [],
    desirableSubjects: [],
    subsidiarySubjects: [],
    maxPrincipalSubjects: 3,
    maxEssentialSubjects: 2,
    thirdBestEssentialWeight: 2,
    olevelGradeWeights: {},
    subjectWeights: {},
    availablePlaces: 0,
    selectionMethod: 'MERIT_RANKING',
    tieBreaking: null,
    schemeAdjustments: {},
    effectiveFrom: null,
    effectiveTo: null,
    minimumMatureAge: 22,
    matureExamValidityYears: 2,
    requirementNotes: null,
  }
}

function criteriaPayload(criteria: ApiEligibilityCriteria): ApiEligibilityCriteriaPayload {
  const { id: _id, approved: _approved, version: _version, workflowStatus: _status,
    proposalRole: _role, proposedBy: _proposedBy, proposedAt: _proposedAt,
    endorsedBy: _endorsedBy, endorsedAt: _endorsedAt, reviewedBy: _reviewedBy,
    reviewedAt: _reviewedAt, reviewNote: _reviewNote, ...payload } = criteria
  return payload
}

export function AdmissionCriteriaWorkspacePage() {
  const { can } = useAppContext()
  const canPropose = can('admissions:criteria:propose')
  const canReview = can('admissions:criteria:review') || can('administration.manage')
  const proposalRole: 'DEAN' | 'HOD' = can('dean.dashboard') ? 'DEAN' : 'HOD'
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [intakes, setIntakes] = useState<ApiIntake[]>([])
  const [selectedIntake, setSelectedIntake] = useState('')
  const [proposals, setProposals] = useState<ApiEligibilityCriteria[]>([])
  const [selected, setSelected] = useState<ApiEligibilityCriteria | null>(null)
  const [draft, setDraft] = useState<ApiEligibilityCriteriaPayload | null>(null)
  const [reviewNote, setReviewNote] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [reload, setReload] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    void admissionsApi.catalog().then(({ programmes: programmeRows, intakes: intakeRows }) => {
      if (!active) return
      setProgrammes(programmeRows)
      setIntakes(intakeRows)
      setSelectedIntake((current) => current || intakeRows[0]?.name || '')
    }).catch((reason: unknown) => {
      if (!active) return
      setError(reason instanceof Error ? reason.message : 'Admissions catalogue could not be loaded.')
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  useEffect(() => {
    if (!selectedIntake) {
      setProposals([])
      return
    }
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.eligibilityCriteriaProposals(selectedIntake).then((rows) => {
      if (!active) return
      setProposals(rows)
      setSelected((current) => current ? rows.find((row) => row.id === current.id) ?? null : null)
    }).catch((reason: unknown) => {
      if (!active) return
      setError(reason instanceof Error ? reason.message : 'Criteria proposals could not be loaded.')
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reload, selectedIntake])

  const programmeById = useMemo(() => new Map(programmes.map((programme) => [programme.id, programme])), [programmes])
  const startDraft = () => {
    setSelected(null)
    setDraft(blankCriteria(selectedIntake, programmes[0]?.id ?? '', 'UACE_DIRECT'))
    setReviewNote('')
  }
  const openProposal = (proposal: ApiEligibilityCriteria) => {
    setSelected(proposal)
    setDraft(criteriaPayload(proposal))
    setReviewNote(proposal.reviewNote ?? '')
  }
  const updateDraft = <K extends keyof ApiEligibilityCriteriaPayload>(key: K, value: ApiEligibilityCriteriaPayload[K]) => {
    setDraft((current) => current ? { ...current, [key]: value } : current)
  }
  const saveDraft = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!draft || !canPropose) return
    setSaving(true)
    try {
      const saved = await admissionsApi.saveEligibilityCriteriaProposal(draft, proposalRole)
      setSelected(saved)
      setDraft(criteriaPayload(saved))
      setProposals((current) => [saved, ...current.filter((item) => item.id !== saved.id)])
      toast.success('Criteria draft saved.')
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'Criteria draft could not be saved.')
    } finally {
      setSaving(false)
    }
  }
  const submitDraft = async () => {
    if (!selected?.id) return
    try {
      const updated = await admissionsApi.submitEligibilityCriteriaProposal(selected.id)
      setSelected(updated)
      setProposals((current) => current.map((item) => item.id === updated.id ? updated : item))
      toast.success(updated.workflowStatus === 'PENDING_DEAN'
        ? 'Proposal sent to the Dean for endorsement.'
        : 'Proposal sent to Admissions for review.')
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'Criteria proposal could not be submitted.')
    }
  }
  const decide = async (action: 'ENDORSE' | 'APPROVE' | 'RETURN' | 'REJECT') => {
    if (!selected) return
    try {
      const updated = await admissionsApi.decideEligibilityCriteriaProposal(selected.id, action, reviewNote)
      setSelected(updated)
      setProposals((current) => current.filter((item) => item.id !== updated.id))
      setReload((current) => current + 1)
      toast.success(action === 'APPROVE' ? 'Criteria approved and activated.'
        : action === 'ENDORSE' ? 'Proposal endorsed and sent to Admissions.'
          : `Proposal ${action.toLowerCase()}ed.`)
    } catch (reason) {
      toast.error(reason instanceof Error ? reason.message : 'Criteria decision could not be saved.')
    }
  }

  if (!canPropose && !canReview) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your role cannot propose or review admission criteria.</p></Card>
  }

  const selectedProgramme = selected ? programmeById.get(selected.programmeId) : undefined
  const isEditable = canPropose && (!selected || ['DRAFT', 'RETURNED'].includes(selected.workflowStatus))
  const isDeanQueue = selected?.workflowStatus === 'PENDING_DEAN' && can('dean.dashboard')
  const isAdmissionsQueue = selected?.workflowStatus === 'PENDING_ADMISSIONS' && canReview
  const createForm = canPropose && draft !== null

  return <div className="module-page-content admission-criteria-workspace">
    <div className="page-section-heading">
      <div><div className="eyebrow">Admissions governance</div><h2>Programme entry criteria</h2>
        <p>School and department proposals are versioned; only Admissions-approved criteria are active and visible to applicants.</p></div>
      {canPropose && <Button type="button" onClick={startDraft}><Plus size={14} />New proposal</Button>}
    </div>
    {error && <ErrorState title="Criteria workspace could not load" description={error} onRetry={() => setReload((current) => current + 1)} />}
    <Card>
      <div className="admissions-criteria-toolbar">
        <label>Intake<select value={selectedIntake} onChange={(event) => { setSelectedIntake(event.target.value); setSelected(null); setDraft(null) }}>
          <option value="">Select intake</option>{intakes.map((intake) => <option key={intake.id} value={intake.name}>{intake.name}</option>)}
        </select></label>
        <Button type="button" variant="outline" onClick={() => setReload((current) => current + 1)} disabled={!selectedIntake || loading}>Refresh queue</Button>
      </div>
      {loading && <p role="status">Loading criteria…</p>}
      {!loading && proposals.length === 0 && <p className="settings-muted-copy">No proposals need action for this intake.</p>}
      {proposals.length > 0 && <div className="table-responsive"><table className="data-table">
        <thead><tr><th>Programme</th><th>Route</th><th>Version</th><th>Status</th><th>Updated</th><th>Action</th></tr></thead>
        <tbody>{proposals.map((proposal) => <tr key={proposal.id}>
          <td>{programmeById.get(proposal.programmeId)?.name ?? proposal.programmeId}</td>
          <td>{schemes.find(([value]) => value === proposal.admissionScheme)?.[1] ?? proposal.admissionScheme}</td>
          <td>v{proposal.version}</td>
          <td><Badge tone={proposal.workflowStatus === 'APPROVED' ? 'success' : proposal.workflowStatus.startsWith('PENDING') ? 'warning' : 'info'}>{proposal.workflowStatus.replace(/_/g, ' ')}</Badge></td>
          <td>{proposal.proposedAt ? new Date(proposal.proposedAt).toLocaleDateString() : '—'}</td>
          <td><Button type="button" size="sm" variant="outline" onClick={() => openProposal(proposal)}>Review</Button></td>
        </tr>)}</tbody>
      </table></div>}
    </Card>

    {draft && createForm && <Card className="admission-criteria-editor">
      <div className="page-section-heading">
        <div><h3>{selected ? `Criteria proposal · v${selected.version}` : 'Draft criteria proposal'}</h3>
          <p>{selected ? `${selectedProgramme?.name ?? selected.programmeId} · ${selected.admissionScheme.replace(/_/g, ' ')}` : 'Configure the admission thresholds and selection method for one programme and route.'}</p></div>
        {selected && <Badge tone={selected.approved ? 'success' : 'warning'}>{selected.workflowStatus.replace(/_/g, ' ')}</Badge>}
      </div>
      <form className="modal-form-grid" onSubmit={(event) => void saveDraft(event)}>
        <label>Programme<select required value={draft.programmeId} disabled={!isEditable || Boolean(selected)} onChange={(event) => updateDraft('programmeId', event.target.value)}>
          <option value="">Select programme</option>{programmes.map((programme) => <option key={programme.id} value={programme.id}>{programme.code} · {programme.name}</option>)}
        </select></label>
        <label>Admission route<select required value={draft.admissionScheme} disabled={!isEditable || Boolean(selected)} onChange={(event) => {
          const scheme = event.target.value
          updateDraft('admissionScheme', scheme)
          if (!['UACE_DIRECT', 'MATURE_AGE_ENTRY'].includes(scheme)) updateDraft('selectionMethod', 'FIRST_COME')
        }}>
          {schemes.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
        </select></label>
        {draft.admissionScheme === 'UACE_DIRECT' && <>
          <label>Minimum score<input type="number" min="0" step="0.01" required value={draft.minimumScore} disabled={!isEditable} onChange={(event) => updateDraft('minimumScore', Number(event.target.value))} /></label>
          <label>Borderline score<input type="number" min="0" step="0.01" required value={draft.borderlineScore} disabled={!isEditable} onChange={(event) => updateDraft('borderlineScore', Number(event.target.value))} /></label>
          <label>Minimum distinct subjects<input type="number" min="1" max="30" required value={draft.minimumSubjects} disabled={!isEditable} onChange={(event) => updateDraft('minimumSubjects', Number(event.target.value))} /></label>
          <label>Minimum UCE passes<input type="number" min="1" max="12" required value={draft.minimumUcePasses} disabled={!isEditable} onChange={(event) => updateDraft('minimumUcePasses', Number(event.target.value))} /></label>
          <label>Minimum UACE principal passes<input type="number" min="1" max="5" required value={draft.minimumUacePrincipalPasses} disabled={!isEditable} onChange={(event) => updateDraft('minimumUacePrincipalPasses', Number(event.target.value))} /></label>
          <label className="modal-checkbox"><input type="checkbox" checked={draft.sameSittingRequired} disabled={!isEditable}
            onChange={(event) => updateDraft('sameSittingRequired', event.target.checked)} /> Require same examination sitting</label>
          <label className="application-field-wide">Essential subjects (comma-separated)<input value={draft.essentialSubjects.join(', ')} disabled={!isEditable}
            onChange={(event) => updateDraft('essentialSubjects', event.target.value.split(',').map((subject) => subject.trim()).filter(Boolean))} /></label>
        </>}
        <label>Available places<input type="number" min="0" required value={draft.availablePlaces} disabled={!isEditable} onChange={(event) => updateDraft('availablePlaces', Number(event.target.value))} /></label>
        <label>Selection method<select value={draft.selectionMethod} disabled={!isEditable} onChange={(event) => updateDraft('selectionMethod', event.target.value)}>
          {['UACE_DIRECT', 'MATURE_AGE_ENTRY'].includes(draft.admissionScheme) && <option value="MERIT_RANKING">Merit ranking</option>}
          <option value="FIRST_COME">First come</option>
        </select></label>
        <label className="application-field-wide">Additional applicant-facing requirements<textarea rows={4} maxLength={3000}
          value={draft.requirementNotes ?? ''} disabled={!isEditable}
          onChange={(event) => updateDraft('requirementNotes', event.target.value || null)}
          placeholder="State route-specific certificates, classifications, documents, and any manual review requirements." /></label>
        {draft.admissionScheme === 'MATURE_AGE_ENTRY' && <>
          <label>Minimum age<input type="number" min="16" max="80" value={draft.minimumMatureAge} disabled={!isEditable} onChange={(event) => updateDraft('minimumMatureAge', Number(event.target.value))} /></label>
          <label>Exam validity (years)<input type="number" min="1" max="10" value={draft.matureExamValidityYears} disabled={!isEditable} onChange={(event) => updateDraft('matureExamValidityYears', Number(event.target.value))} /></label>
        </>}
        <label>Effective from<input type="date" value={draft.effectiveFrom ?? ''} disabled={!isEditable} onChange={(event) => updateDraft('effectiveFrom', event.target.value || null)} /></label>
        <label>Effective to<input type="date" value={draft.effectiveTo ?? ''} disabled={!isEditable} onChange={(event) => updateDraft('effectiveTo', event.target.value || null)} /></label>
        {isEditable && <Button type="submit" disabled={saving || !draft.programmeId || !draft.intake}><ShieldCheck size={14} />{saving ? 'Saving…' : 'Save draft'}</Button>}
      </form>
      {selected?.reviewNote && <p className="modal-info">Reviewer note: {selected.reviewNote}</p>}
      {selected && selected.workflowStatus === 'DRAFT' && isEditable && <Button type="button" onClick={() => void submitDraft()}><Send size={14} />Submit proposal</Button>}
      {selected && selected.workflowStatus === 'RETURNED' && isEditable && <Button type="button" onClick={() => void submitDraft()}><Send size={14} />Resubmit proposal</Button>}
      {(isDeanQueue || isAdmissionsQueue) && <div className="admission-criteria-decision">
        <label>Decision note<textarea rows={3} maxLength={1000} value={reviewNote} onChange={(event) => setReviewNote(event.target.value)} placeholder="Required for return or rejection." /></label>
        {isDeanQueue
          ? <div className="button-row"><Button type="button" onClick={() => void decide('ENDORSE')}><Check size={14} />Endorse</Button><Button type="button" variant="outline" onClick={() => void decide('RETURN')}>Return</Button><Button type="button" variant="outline" onClick={() => void decide('REJECT')}><X size={14} />Reject</Button></div>
          : <div className="button-row"><Button type="button" onClick={() => void decide('APPROVE')}><Check size={14} />Approve and activate</Button><Button type="button" variant="outline" onClick={() => void decide('RETURN')}>Return</Button><Button type="button" variant="outline" onClick={() => void decide('REJECT')}><X size={14} />Reject</Button></div>}
      </div>}
    </Card>}
    {canReview && proposals.some((proposal) => proposal.workflowStatus === 'PENDING_ADMISSIONS') && <p className="admissions-inline-loading"><ClipboardCheck size={14} />Admissions decisions activate a new criteria version only after approval.</p>}
  </div>
}
