import { useEffect, useMemo, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { Check, ClipboardCheck, Plus, RefreshCw, Send, ShieldCheck, X } from 'lucide-react'
import { admissionsApi, type ApiEligibilityCriteria, type ApiEligibilityCriteriaPayload, type ApiGovernanceScope, type ApiIntake, type ApiProgramme } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { downloadCsv } from '../../csv'
import { Badge, Button, Card, EmptyState, ErrorState, ExportMenu, SortableTableHeader, TableEmptyRow, TablePagination, TableSkeleton, ToolbarSearch, sortTableRows, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'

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
  const canPropose = can('admissions:criteria:propose') || can('administration.manage')
  const canReview = can('admissions:criteria:review') || can('administration.manage')
  const proposalRole: 'ADMISSIONS' | 'DEAN' | 'HOD' = can('administration.manage')
    ? 'ADMISSIONS'
    : can('dean.dashboard') ? 'DEAN' : 'HOD'
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [governanceScope, setGovernanceScope] = useState<ApiGovernanceScope | null>(null)
  const [intakes, setIntakes] = useState<ApiIntake[]>([])
  const [selectedIntake, setSelectedIntake] = useState('')
  const [search, setSearch] = useState('')
  const [selectedProgramme, setSelectedProgramme] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [sortKey, setSortKey] = useState<'programme' | 'route' | 'version' | 'workflowStatus' | 'proposedAt'>('programme')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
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
    void Promise.all([
      admissionsApi.catalog(),
      canPropose && !can('administration.manage') ? admissionsApi.governanceScope() : Promise.resolve(null),
    ]).then(([catalogue, scope]) => {
      if (!active) return
      setProgrammes(catalogue.programmes)
      setIntakes(catalogue.intakes)
      setGovernanceScope(scope)
      setSelectedIntake((current) => current || catalogue.intakes[0]?.name || '')
    }).catch((reason: unknown) => {
      if (!active) return
      setError(reason instanceof Error ? reason.message : 'Admissions catalogue could not be loaded.')
    }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [can, canPropose])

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
  const configurableProgrammes = useMemo(() => {
    if (!canPropose) return []
    if (can('administration.manage') || governanceScope?.unrestricted) return programmes
    if (!governanceScope) return []
    const scopedIds = new Set(governanceScope.accessibleProgrammes)
    return programmes.filter((programme) => scopedIds.has(programme.id))
  }, [can, canPropose, governanceScope, programmes])
  const filteredProposals = useMemo(() => {
    const query = search.trim().toLowerCase()
    return proposals.filter((proposal) => {
      const programme = programmeById.get(proposal.programmeId)
      const route = schemes.find(([value]) => value === proposal.admissionScheme)?.[1] ?? proposal.admissionScheme
      const matchesSearch = !query || `${programme?.name ?? ''} ${programme?.code ?? ''} ${route} ${proposal.workflowStatus}`.toLowerCase().includes(query)
      return matchesSearch
        && (!selectedProgramme || proposal.programmeId === selectedProgramme)
        && (statusFilter === 'ALL' || proposal.workflowStatus === statusFilter)
    })
  }, [programmeById, proposals, search, selectedProgramme, statusFilter])
  const sortedProposals = sortTableRows(filteredProposals, (proposal) => {
    if (sortKey === 'programme') return programmeById.get(proposal.programmeId)?.name ?? proposal.programmeId
    if (sortKey === 'route') return schemes.find(([value]) => value === proposal.admissionScheme)?.[1] ?? proposal.admissionScheme
    return proposal[sortKey]
  }, sortDirection)
  const visibleProposals = sortedProposals.slice(page * pageSize, (page + 1) * pageSize)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
    setPage(0)
  }
  const clearFilters = () => {
    setSearch('')
    setSelectedProgramme('')
    setStatusFilter('ALL')
    setPage(0)
  }
  const exportProposals = (format: 'csv' | 'json') => {
    const records = filteredProposals.map((proposal) => ({
      intake: proposal.intake,
      programme: programmeById.get(proposal.programmeId)?.name ?? proposal.programmeId,
      programmeCode: programmeById.get(proposal.programmeId)?.code ?? '',
      route: schemes.find(([value]) => value === proposal.admissionScheme)?.[1] ?? proposal.admissionScheme,
      version: proposal.version,
      status: proposal.workflowStatus,
      updated: proposal.proposedAt ? new Date(proposal.proposedAt).toLocaleDateString() : '',
    }))
    if (format === 'csv') {
      downloadCsv('admission-entry-criteria.csv', ['Intake', 'Programme', 'Programme code', 'Route', 'Version', 'Status', 'Updated'],
        records.map((record) => [record.intake, record.programme, record.programmeCode, record.route, record.version, record.status, record.updated]))
      toast.success(`${records.length} criteria proposal${records.length === 1 ? '' : 's'} exported.`)
      return
    }
    const url = URL.createObjectURL(new Blob([JSON.stringify(records, null, 2)], { type: 'application/json' }))
    const link = document.createElement('a')
    link.href = url
    link.download = 'admission-entry-criteria.json'
    link.click()
    window.setTimeout(() => URL.revokeObjectURL(url), 0)
    toast.success(`${records.length} criteria proposal${records.length === 1 ? '' : 's'} exported.`)
  }
  const startDraft = () => {
    setSelected(null)
    setDraft(blankCriteria(selectedIntake, configurableProgrammes[0]?.id ?? '', 'UACE_DIRECT'))
    setReviewNote('')
  }
  const closeEditor = () => {
    setDraft(null)
    setSelected(null)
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

  const selectedProgrammeRecord = selected ? programmeById.get(selected.programmeId) : undefined
  const isEditable = canPropose && (!selected || ['DRAFT', 'RETURNED'].includes(selected.workflowStatus))
  const isDeanQueue = selected?.workflowStatus === 'PENDING_DEAN' && can('dean.dashboard')
  const isAdmissionsQueue = selected?.workflowStatus === 'PENDING_ADMISSIONS' && canReview
  const createForm = (canPropose || canReview) && draft !== null
  const noProposalsDescription = !selectedIntake
    ? 'Choose an intake to view its programme entry criteria and proposals.'
    : canPropose && configurableProgrammes.length === 0
      ? 'Your account has no assigned programmes available for criteria configuration.'
      : 'There are no criteria proposals to review for this intake. Create a programme-specific proposal to begin the approval workflow.'

  return <div className="module-page-content admission-criteria-workspace">
    <div className="staff-directory-controls admissions-workflow-toolbar academic-module-toolbar admissions-criteria-controls">
      <div className="academic-list-filters">
        <ToolbarSearch value={search} onChange={(value) => { setSearch(value); setPage(0) }}
          placeholder="Search programme or route" ariaLabel="Search criteria proposals" />
        <label className="live-field"><span>Intake</span><select value={selectedIntake} onChange={(event) => {
          setSelectedIntake(event.target.value)
          setPage(0)
          setSelected(null)
          setDraft(null)
        }}>
          <option value="">Select intake</option>{intakes.map((intake) => <option key={intake.id} value={intake.name}>{intake.name}</option>)}
        </select></label>
        <label className="live-field"><span>Programme</span><select value={selectedProgramme} onChange={(event) => { setSelectedProgramme(event.target.value); setPage(0) }}>
          <option value="">All programmes</option>{programmes.map((programme) => <option key={programme.id} value={programme.id}>{programme.code} · {programme.name}</option>)}
        </select></label>
        <label className="live-field"><span>Status</span><select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value); setPage(0) }}>
          <option value="ALL">All statuses</option>
          <option value="DRAFT">Draft</option>
          <option value="PENDING_DEAN">Pending Dean</option>
          <option value="PENDING_ADMISSIONS">Pending Admissions</option>
          <option value="RETURNED">Returned</option>
          <option value="REJECTED">Rejected</option>
          <option value="APPROVED">Approved</option>
        </select></label>
        {(search || selectedProgramme || statusFilter !== 'ALL') && <Button type="button" variant="ghost" size="sm" onClick={clearFilters}><X size={13} />Clear filters</Button>}
      </div>
      <div className="staff-directory-actions">
        <ExportMenu label={`Export (${filteredProposals.length})`} disabled={!filteredProposals.length} onExport={exportProposals} />
        <Button type="button" variant="outline" size="sm" onClick={() => setReload((current) => current + 1)} disabled={!selectedIntake || loading}><RefreshCw size={14} />Refresh</Button>
        {canPropose && <Button type="button" size="sm" onClick={startDraft} disabled={!selectedIntake || !configurableProgrammes.length}><Plus size={14} />New criteria</Button>}
      </div>
    </div>
    {error && <ErrorState title="Criteria workspace could not load" description={error} onRetry={() => setReload((current) => current + 1)} />}
    {error ? null : loading ? <TableSkeleton rows={5} columns={6} label="Loading entry criteria proposals" />
      : proposals.length === 0 ? <EmptyState
        title={selectedIntake ? 'No criteria proposals yet' : 'Select an intake'}
        description={noProposalsDescription}
        actionLabel="Create criteria"
        onAction={canPropose && selectedIntake && configurableProgrammes.length ? startDraft : undefined}
        icon={ClipboardCheck} />
      : <Card className="live-table-card">
        <div className="table-card-head">
          <div><h4>Programme entry criteria</h4>
            <p>{filteredProposals.length} matching · {proposals.length} proposals · {selectedIntake}</p>
            <div className="admissions-criteria-scope">
              <ShieldCheck size={15} />
              <span>{canPropose
                ? can('administration.manage') || governanceScope?.unrestricted
                  ? 'Institution-wide administration scope.'
                  : `${configurableProgrammes.length} programme${configurableProgrammes.length === 1 ? '' : 's'} available within your Dean or HOD appointment scope.`
                : 'Admissions proposals are approved before applicant-facing criteria become active.'}</span>
            </div>
          </div>
        </div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr>
            <SortableTableHeader label="Programme" sortKey="programme" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <SortableTableHeader label="Route" sortKey="route" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <SortableTableHeader label="Version" sortKey="version" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <SortableTableHeader label="Status" sortKey="workflowStatus" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <SortableTableHeader label="Updated" sortKey="proposedAt" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <th>Action</th></tr></thead>
          <tbody>{visibleProposals.length ? visibleProposals.map((proposal) => <tr key={proposal.id}>
            <td>{programmeById.get(proposal.programmeId)?.name ?? proposal.programmeId}</td>
            <td>{schemes.find(([value]) => value === proposal.admissionScheme)?.[1] ?? proposal.admissionScheme}</td>
            <td>v{proposal.version}</td>
            <td><Badge tone={proposal.workflowStatus === 'APPROVED' ? 'success' : proposal.workflowStatus.startsWith('PENDING') ? 'warning' : 'info'}>{proposal.workflowStatus.replace(/_/g, ' ')}</Badge></td>
            <td>{proposal.proposedAt ? new Date(proposal.proposedAt).toLocaleDateString() : '—'}</td>
            <td><Button type="button" size="sm" variant="outline" onClick={() => openProposal(proposal)}>Review</Button></td>
          </tr>) : <TableEmptyRow colSpan={6} message="No proposals match these filters."
            description="Try a different search, programme, or status."
            actionLabel="Clear filters" onAction={clearFilters} />}</tbody>
        </table></div>
        {filteredProposals.length > 0 && <TablePagination page={page} pageSize={pageSize} total={filteredProposals.length}
          pageSizeOptions={[10, 25, 50]} onPageChange={setPage}
          onPageSizeChange={(size) => { setPageSize(size); setPage(0) }} label="Entry criteria pages" />}
      </Card>}

    {draft && createForm && <ModalShell
      className="admission-criteria-modal"
      title={selected ? `Criteria proposal · v${selected.version}` : 'Draft criteria proposal'}
      description={selected
        ? `${selectedProgrammeRecord?.name ?? selected.programmeId} · ${selected.admissionScheme.replace(/_/g, ' ')}`
        : 'Configure the admission thresholds and selection method for one programme and route.'}
      icon={<ShieldCheck size={20} />}
      onClose={closeEditor}
      footer={<>
        <Button type="button" variant="ghost" onClick={closeEditor}>Close</Button>
        {isEditable && <Button type="submit" form="admission-criteria-form" loading={saving} disabled={!draft.programmeId || !draft.intake}><ShieldCheck size={14} />Save draft</Button>}
      </>}>
      {selected && <div className="admission-criteria-modal-status"><Badge tone={selected.approved ? 'success' : 'warning'}>{selected.workflowStatus.replace(/_/g, ' ')}</Badge></div>}
      <form id="admission-criteria-form" className="modal-form-grid" onSubmit={(event) => void saveDraft(event)}>
        <label>Programme<select required value={draft.programmeId} disabled={!isEditable || Boolean(selected)} onChange={(event) => updateDraft('programmeId', event.target.value)}>
          <option value="">Select programme</option>{configurableProgrammes.map((programme) => <option key={programme.id} value={programme.id}>{programme.code} · {programme.name}</option>)}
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
    </ModalShell>}
    {canReview && proposals.some((proposal) => proposal.workflowStatus === 'PENDING_ADMISSIONS') && <p className="admissions-inline-loading"><ClipboardCheck size={14} />Admissions decisions activate a new criteria version only after approval.</p>}
  </div>
}
