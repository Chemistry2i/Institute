import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiAcademicUnit,
  type ApiEnterpriseJobApplicant,
  type ApiEnterpriseJobPosting,
  type ApiStaffAccessRole,
} from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice, ErrorState, TableEmptyRow } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'

const errorText = (error: unknown) => error instanceof Error ? error.message : 'Recruitment records could not be loaded.'
const localToday = () => {
  const date = new Date()
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
}

export function EnterpriseRecruitment() {
  const { can } = useAppContext()
  const canManage = can('staff.manage') || can('administration.manage')
  const [postings, setPostings] = useState<ApiEnterpriseJobPosting[]>([])
  const [applicants, setApplicants] = useState<ApiEnterpriseJobApplicant[]>([])
  const [units, setUnits] = useState<ApiAcademicUnit[]>([])
  const [roles, setRoles] = useState<ApiStaffAccessRole[]>([])
  const [postingId, setPostingId] = useState('')
  const [loading, setLoading] = useState(true)
  const [applicantLoading, setApplicantLoading] = useState(false)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [convertApplicant, setConvertApplicant] = useState<ApiEnterpriseJobApplicant | null>(null)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    const requests = Promise.all([
      admissionsApi.enterpriseJobPostings(),
      canManage && can('academics.view') ? admissionsApi.academicUnits() : Promise.resolve([] as ApiAcademicUnit[]),
      canManage ? admissionsApi.staffAvailableRoles() : Promise.resolve([] as ApiStaffAccessRole[]),
    ])
    void requests.then(([postingRows, unitRows, roleRows]) => {
      if (!active) return
      setPostings(postingRows)
      setUnits(unitRows)
      setRoles(roleRows)
      setPostingId((current) => postingRows.some((posting) => posting.id === current) ? current : postingRows[0]?.id ?? '')
    }).catch((caught: unknown) => {
      if (active) setError(errorText(caught))
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [can, canManage, reloadKey])

  useEffect(() => {
    if (!postingId) {
      setApplicants([])
      return
    }
    let active = true
    setApplicantLoading(true)
    void admissionsApi.enterpriseJobApplicants(postingId).then((rows) => {
      if (active) setApplicants(rows)
    }).catch((caught: unknown) => {
      if (active) toast.error(errorText(caught))
    }).finally(() => {
      if (active) setApplicantLoading(false)
    })
    return () => { active = false }
  }, [postingId, reloadKey])

  const selectedPosting = postings.find((posting) => posting.id === postingId)
  const refresh = () => setReloadKey((key) => key + 1)

  const createPosting = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const unit = units.find((row) => row.id === String(form.get('department')))
    try {
      const saved = await admissionsApi.createEnterpriseJobPosting({
        code: String(form.get('code')).trim(),
        title: String(form.get('title')).trim(),
        department: unit?.name ?? String(form.get('department')).trim(),
        employmentType: String(form.get('employmentType')).trim(),
        closesOn: String(form.get('closesOn')),
      })
      setPostings((current) => [saved, ...current])
      setPostingId(saved.id)
      formElement.reset()
      toast.success('Recruitment posting opened.')
    } catch (caught) { toast.error(errorText(caught)) }
  }

  const createApplicant = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!postingId) return
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    try {
      const saved = await admissionsApi.createEnterpriseJobApplicant({
        jobPostingId: postingId,
        fullName: String(form.get('fullName')).trim(),
        email: String(form.get('email')).trim(),
        phone: String(form.get('phone')).trim() || undefined,
        qualification: String(form.get('qualification')).trim(),
      })
      setApplicants((current) => [saved, ...current])
      formElement.reset()
      toast.success('Candidate added to the recruitment pipeline.')
    } catch (caught) { toast.error(errorText(caught)) }
  }

  const updateApplicant = async (event: FormEvent<HTMLFormElement>, applicant: ApiEnterpriseJobApplicant) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      const saved = await admissionsApi.updateEnterpriseJobApplicant(applicant.id, {
        status: String(form.get('status')) as 'APPLIED'|'SHORTLISTED'|'INTERVIEW'|'OFFERED'|'HIRED'|'REJECTED'|'WITHDRAWN',
        interviewScore: String(form.get('interviewScore')) ? Number(form.get('interviewScore')) : undefined,
        panelScore: String(form.get('panelScore')) ? Number(form.get('panelScore')) : undefined,
        panelNotes: String(form.get('panelNotes')).trim() || undefined,
        panelMembersJson: String(form.get('panelMembers')).trim() || undefined,
        shortlistingNotes: String(form.get('shortlistingNotes')).trim() || undefined,
      })
      setApplicants((current) => current.map((row) => row.id === saved.id ? saved : row))
      toast.success('Candidate evaluation updated.')
    } catch (caught) { toast.error(errorText(caught)) }
  }

  const convertToStaff = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!convertApplicant) return
    const form = new FormData(event.currentTarget)
    const roleNames = form.getAll('roleNames').map(String).filter(Boolean)
    if (roleNames.length === 0) {
      toast.error('Assign at least one system role to create the staff account.')
      return
    }
    try {
      const converted = await admissionsApi.convertEnterpriseJobApplicantToStaff(convertApplicant.id, {
        employeeNumber: String(form.get('employeeNumber')).trim(),
        startDate: String(form.get('startDate')),
        roleNames,
        primaryAcademicUnitId: String(form.get('academicUnitId')) || undefined,
      })
      setApplicants((current) => current.map((row) => row.id === converted.applicant.id ? converted.applicant : row))
      setConvertApplicant(null)
      toast.success(converted.alreadyConverted ? 'Candidate already has a staff account.' : 'Candidate converted to a staff account.')
    } catch (caught) { toast.error(errorText(caught)) }
  }

  if (!can('staff.view')) return <Card className="permission-empty"><h2>Permission required</h2>
    <p>Your role does not have access to recruitment records.</p></Card>

  return <div className="enterprise-operations">
    {canManage && <Card className="live-form-card">
      <div className="live-form-heading"><div><h2>Open a panel recruitment posting</h2>
        <p>Creates an institution-scoped posting for candidate review and panel scoring.</p></div></div>
      <form className="live-form-grid" onSubmit={(event) => void createPosting(event)}>
        <label>Posting code<input name="code" required maxLength={40} /></label>
        <label>Position title<input name="title" required maxLength={180} /></label>
        <label>Department<select name="department" required defaultValue="">
          <option value="" disabled>Select a department</option>{units.map((unit) => <option key={unit.id} value={unit.id}>
            {unit.type} · {unit.code} · {unit.name}</option>)}
          <option value="Institution-wide">Institution-wide</option>
        </select></label>
        <label>Employment type<input name="employmentType" required maxLength={40} placeholder="Permanent, contract, part-time" /></label>
        <label>Application closes<input name="closesOn" type="date" min={localToday()} required /></label>
        <div className="live-form-actions"><Button type="submit">Open posting</Button></div>
      </form>
    </Card>}

    {loading ? <Card><ContentSkeleton label="Loading recruitment postings" /></Card>
      : error ? <ErrorState title="Recruitment workspace unavailable" description={error} onRetry={refresh} />
        : <Card className="live-table-card">
          <div className="live-form-heading"><div><h2>Panel recruitment</h2>
            <p>{postings.length} postings · structured shortlisting, interview scoring, panel notes, and staff conversion.</p></div>
            <Button type="button" variant="outline" size="sm" onClick={refresh}>Refresh</Button>
          </div>
          <div className="live-form-grid">
            <label>Posting<select value={postingId} onChange={(event) => setPostingId(event.target.value)}>
              <option value="">Select a posting</option>{postings.map((posting) => <option key={posting.id} value={posting.id}>
                {posting.code} · {posting.title} · closes {posting.closesOn}</option>)}
            </select></label>
          </div>
          {selectedPosting && <p className="text-muted">{selectedPosting.department} · {selectedPosting.employmentType} ·
            <Badge tone={selectedPosting.status === 'OPEN' && selectedPosting.closesOn >= localToday() ? 'success' : 'neutral'}>
              {selectedPosting.closesOn < localToday() ? 'CLOSED BY DATE' : selectedPosting.status}</Badge></p>}
          {!selectedPosting && <EmptyNotice>Create or select a posting to manage candidates.</EmptyNotice>}

          {canManage && selectedPosting && selectedPosting.status === 'OPEN' && selectedPosting.closesOn >= localToday() &&
            <form className="live-form-grid" onSubmit={(event) => void createApplicant(event)}>
              <label>Candidate name<input name="fullName" required maxLength={160} /></label>
              <label>Email<input name="email" type="email" required maxLength={160} /></label>
              <label>Phone<PhoneNumberInput name="phone" /></label>
              <label>Qualification<input name="qualification" required maxLength={200} /></label>
              <div className="live-form-actions"><Button type="submit">Add candidate</Button></div>
            </form>}

          {applicantLoading ? <ContentSkeleton label="Loading job applicants" /> : <div className="table-responsive">
            <table className="data-table live-data-table"><thead><tr>
              <th>Candidate</th><th>Qualification</th><th>Panel review</th><th>Status</th><th>Staff conversion</th>
            </tr></thead><tbody>{applicants.length ? applicants.map((applicant) => <tr key={applicant.id}>
              <td><strong>{applicant.fullName}</strong><small>{applicant.email}{applicant.phone ? ` · ${applicant.phone}` : ''}</small></td>
              <td>{applicant.qualification}</td>
              <td>{canManage && !applicant.convertedStaffAccountId ? <form className="enterprise-applicant-review" onSubmit={(event) => void updateApplicant(event, applicant)}>
                <label>Status<select name="status" defaultValue={applicant.status}>
                  {['APPLIED', 'SHORTLISTED', 'INTERVIEW', 'OFFERED', 'HIRED', 'REJECTED', 'WITHDRAWN'].map((status) =>
                    <option key={status}>{status}</option>)}</select></label>
                <label>Interview score (0–100)<input name="interviewScore" type="number" min="0" max="100"
                  defaultValue={applicant.interviewScore ?? ''} /></label>
                <label>Panel score (0–100)<input name="panelScore" type="number" min="0" max="100" step="0.01"
                  defaultValue={applicant.panelScore ?? ''} /></label>
                <label>Panel members<input name="panelMembers" maxLength={2000}
                  defaultValue={applicant.panelMembersJson ?? ''} placeholder="Names or panel record" /></label>
                <label>Shortlisting notes<textarea name="shortlistingNotes" rows={2} maxLength={2000}
                  defaultValue={applicant.shortlistingNotes ?? ''} /></label>
                <label>Interview / panel notes<textarea name="panelNotes" rows={2} maxLength={2000}
                  defaultValue={applicant.panelNotes ?? ''} /></label>
                <Button size="sm" type="submit">Save evaluation</Button>
              </form> : <><Badge tone={applicant.status === 'HIRED' ? 'success' : 'info'}>{applicant.status}</Badge>
                <small>Interview {applicant.interviewScore ?? '—'} · Panel {applicant.panelScore ?? '—'}</small>
                {applicant.panelNotes && <small>{applicant.panelNotes}</small>}</>}</td>
              <td><Badge tone={applicant.status === 'HIRED' ? 'success' : 'neutral'}>{applicant.status}</Badge>
                {applicant.shortlistingNotes && <small>{applicant.shortlistingNotes}</small>}</td>
              <td>{applicant.convertedStaffAccountId
                ? <><Badge tone="success">Converted</Badge><small>{applicant.convertedAt ? new Date(applicant.convertedAt).toLocaleDateString() : ''}</small></>
                : canManage && applicant.status === 'HIRED'
                  ? <Button size="sm" type="button" onClick={() => setConvertApplicant(applicant)}>Create staff account</Button>
                  : 'Available after hire decision'}</td>
            </tr>) : <TableEmptyRow colSpan={5} message="No candidates have been added to this posting." />}</tbody></table>
          </div>}
        </Card>}
    {convertApplicant && <ModalShell title={`Convert ${convertApplicant.fullName} to staff`}
      description="Create the staff profile and assign its initial system access roles."
      onClose={() => setConvertApplicant(null)}
      footer={<><Button type="button" variant="ghost" onClick={() => setConvertApplicant(null)}>Cancel</Button>
        <Button type="submit" form="enterprise-staff-conversion">Create staff account</Button></>}>
      <form id="enterprise-staff-conversion" className="modal-form-grid" onSubmit={(event) => void convertToStaff(event)}>
        <label>Employee number<input name="employeeNumber" required maxLength={30} /></label>
        <label>Employment start date<input name="startDate" type="date" max={localToday()} required /></label>
        <label className="modal-form-wide">Primary academic unit<select name="academicUnitId" defaultValue="">
          <option value="">No primary unit</option>{units.map((unit) => <option key={unit.id} value={unit.id}>
            {unit.type} · {unit.code} · {unit.name}</option>)}
        </select></label>
        <fieldset className="role-editor-permissions modal-form-wide"><legend>Initial staff access roles</legend>
          {roles.length ? roles.map((role) => <label key={role.name}><input type="checkbox" name="roleNames" value={role.name} />
            <span>{role.displayName}</span></label>) : <p>No staff roles are available.</p>}
        </fieldset>
      </form>
    </ModalShell>}
  </div>
}
