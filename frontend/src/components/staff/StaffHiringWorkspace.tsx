import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { promptInput } from '../../lib/alerts'
import {
  admissionsApi,
  type ApiAcademicUnit,
  type ApiStaffAccessRole,
  type ApiStaffHiringApplication,
  type ApiStaffHiringVacancy,
} from '../../admissions-api'
import { ModalShell } from '../shared/ModuleWorkspace'
import { Badge, Button, Card, SortableTableHeader, TableEmptyRow, sortTableRows, type TableSortDirection } from '../shared/ui'

function getErrorMessage(error: unknown) {
  return error instanceof Error ? error.message : 'Staff hiring data could not be loaded.'
}

export function StaffHiringWorkspace({ canManage, units }: { canManage: boolean; units: ApiAcademicUnit[] }) {
  const [vacancies, setVacancies] = useState<ApiStaffHiringVacancy[]>([])
  const [applications, setApplications] = useState<ApiStaffHiringApplication[]>([])
  const [accessRoles, setAccessRoles] = useState<ApiStaffAccessRole[]>([])
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [offerFor, setOfferFor] = useState<ApiStaffHiringApplication | null>(null)
  const [roleAssignmentFor, setRoleAssignmentFor] = useState<ApiStaffHiringApplication | null>(null)
  const [vacancyOpen, setVacancyOpen] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)
  const [vacancySortKey, setVacancySortKey] = useState<'title' | 'employmentType' | 'closesOn' | 'status'>('title')
  const [vacancySortDirection, setVacancySortDirection] = useState<TableSortDirection>('ascending')
  const [applicationSortKey, setApplicationSortKey] = useState<'candidate' | 'vacancyTitle' | 'status'>('candidate')
  const [applicationSortDirection, setApplicationSortDirection] = useState<TableSortDirection>('ascending')

  useEffect(() => {
    let active = true
    setLoading(true)
    Promise.all([admissionsApi.staffHiringVacancies(), admissionsApi.staffHiringApplications(), admissionsApi.staffAvailableRoles()])
      .then(([vacancyRows, applicationRows, roleRows]) => {
        if (!active) return
        setVacancies(vacancyRows)
        setApplications(applicationRows)
        setAccessRoles(roleRows)
      })
      .catch((error) => toast.error(getErrorMessage(error)))
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)
  const sortedVacancies = sortTableRows(vacancies, (vacancy) => vacancy[vacancySortKey], vacancySortDirection)
  const sortedApplications = sortTableRows(applications, (application) => applicationSortKey === 'candidate'
    ? `${application.firstName} ${application.lastName}` : application[applicationSortKey], applicationSortDirection)
  const sortVacanciesBy = (key: string) => {
    const nextKey = key as typeof vacancySortKey
    if (vacancySortKey === nextKey) setVacancySortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setVacancySortKey(nextKey); setVacancySortDirection('ascending') }
  }
  const sortApplicationsBy = (key: string) => {
    const nextKey = key as typeof applicationSortKey
    if (applicationSortKey === nextKey) setApplicationSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setApplicationSortKey(nextKey); setApplicationSortDirection('ascending') }
  }

  const createVacancy = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    const academicUnit = units.find((unit) => unit.id === String(form.get('academicUnitId')))
    setSubmitting(true)
    try {
      await admissionsApi.createStaffHiringVacancy({
        title: String(form.get('title')).trim(),
        department: academicUnit?.name ?? '',
        employmentType: String(form.get('employmentType')).trim(),
        description: String(form.get('description')).trim(),
        closesOn: String(form.get('closesOn')),
      })
      formElement.reset()
      setVacancyOpen(false)
      toast.success('Draft vacancy created.')
      refresh()
    } catch (error) {
      toast.error(getErrorMessage(error))
    } finally {
      setSubmitting(false)
    }
  }

  const changeVacancy = async (vacancy: ApiStaffHiringVacancy, action: 'publish' | 'close') => {
    try {
      if (action === 'publish') await admissionsApi.publishStaffHiringVacancy(vacancy.id)
      else await admissionsApi.closeStaffHiringVacancy(vacancy.id)
      toast.success(action === 'publish' ? 'Vacancy published.' : 'Vacancy closed.')
      refresh()
    } catch (error) {
      toast.error(getErrorMessage(error))
    }
  }

  const review = async (application: ApiStaffHiringApplication, decision: 'SHORTLISTED' | 'REJECTED') => {
    const note = await promptInput({
      title: decision === 'REJECTED' ? 'Reject candidate application' : 'Shortlist candidate',
      label: decision === 'REJECTED' ? 'Reason for rejection' : 'Review note (optional)',
      placeholder: decision === 'REJECTED' ? 'Explain why the candidate is not progressing' : 'Notes for the hiring panel',
      confirmText: decision === 'REJECTED' ? 'Reject candidate' : 'Shortlist',
      tone: decision === 'REJECTED' ? 'danger' : 'primary',
      multiline: true,
    })
    if (note === null) return
    if (decision === 'REJECTED' && !note.trim()) {
      toast.error('A reason is required when rejecting an application.')
      return
    }
    try {
      await admissionsApi.reviewStaffHiringApplication(application.id, decision, note.trim())
      toast.success(decision === 'REJECTED' ? 'Application rejected.' : 'Candidate shortlisted.')
      refresh()
    } catch (error) {
      toast.error(getErrorMessage(error))
    }
  }

  const recordInterview = async (application: ApiStaffHiringApplication) => {
    const note = await promptInput({
      title: 'Record interview outcome',
      label: 'Interview summary or decision note',
      placeholder: 'Summarize panel feedback and recommendation',
      confirmText: 'Save interview note',
      tone: 'primary',
      multiline: true,
    })
    if (note === null) return
    try {
      await admissionsApi.recordStaffCandidateInterview(application.id, note.trim())
      toast.success('Interview stage recorded.')
      refresh()
    } catch (error) {
      toast.error(getErrorMessage(error))
    }
  }

  const issueOffer = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!offerFor) return
    const form = new FormData(event.currentTarget)
    const academicUnit = units.find((unit) => unit.id === String(form.get('academicUnitId')))
    const roleNames = form.getAll('roleName').map(String).filter(Boolean)
    if (roleNames.length === 0) {
      toast.error('Select at least one system access role before sending the offer.')
      return
    }
    setSubmitting(true)
    try {
      await admissionsApi.issueStaffOffer(offerFor.id, {
        employeeNumber: String(form.get('employeeNumber')).trim(),
        jobTitle: String(form.get('jobTitle')).trim(),
        department: academicUnit?.name ?? '',
        roleNames,
        employmentType: String(form.get('employmentType')).trim(),
        contractType: String(form.get('contractType')).trim(),
        contractReference: String(form.get('contractReference')).trim(),
        contractNotes: String(form.get('contractNotes')).trim(),
        startsOn: String(form.get('startsOn')),
        endsOn: String(form.get('endsOn')) || undefined,
        probationEndsOn: String(form.get('probationEndsOn')) || undefined,
      })
      setOfferFor(null)
      toast.success('Offer sent to candidate for acceptance.')
      refresh()
    } catch (error) {
      toast.error(getErrorMessage(error))
    } finally {
      setSubmitting(false)
    }
  }

  const assignRoles = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!roleAssignmentFor) return
    const roleNames = new FormData(event.currentTarget).getAll('roleName').map(String).filter(Boolean)
    if (roleNames.length === 0) {
      toast.error('Select at least one system access role for this staff member.')
      return
    }
    setSubmitting(true)
    try {
      await admissionsApi.assignStaffHiringRoles(roleAssignmentFor.id, roleNames)
      setRoleAssignmentFor(null)
      toast.success('Staff access roles assigned.')
      refresh()
    } catch (error) {
      toast.error(getErrorMessage(error))
    } finally {
      setSubmitting(false)
    }
  }

  return <div className="staff-hiring-workspace staff-hr-workspace">
    {canManage && <div className="staff-hr-action-row"><Button type="button" onClick={() => setVacancyOpen(true)}>Create vacancy</Button></div>}
    <Card className="module-table-card student-directory-card staff-hr-table-card">
      <div className="table-card-head">
        <div><h4>Vacancies ({vacancies.length})</h4><p>Publish roles to accept candidate applications.</p></div>
      </div>
      <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr>
          <SortableTableHeader label="Role" sortKey="title" activeSortKey={vacancySortKey} direction={vacancySortDirection} onSort={sortVacanciesBy} />
          <SortableTableHeader label="Employment" sortKey="employmentType" activeSortKey={vacancySortKey} direction={vacancySortDirection} onSort={sortVacanciesBy} />
          <SortableTableHeader label="Closes" sortKey="closesOn" activeSortKey={vacancySortKey} direction={vacancySortDirection} onSort={sortVacanciesBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={vacancySortKey} direction={vacancySortDirection} onSort={sortVacanciesBy} />
          <th>Action</th></tr></thead>
        <tbody>{loading ? <TableEmptyRow colSpan={5} message="Loading vacancies…" /> : vacancies.length === 0
          ? <TableEmptyRow colSpan={5} message="No vacancies have been created." />
          : sortedVacancies.map((vacancy) => <tr key={vacancy.id}>
            <td><strong>{vacancy.title}</strong><small>{vacancy.department ?? 'No academic unit specified'}</small></td>
            <td>{vacancy.employmentType}</td><td>{vacancy.closesOn}</td>
            <td><Badge tone={vacancy.status === 'OPEN' ? 'success' : vacancy.status === 'DRAFT' ? 'warning' : 'neutral'}>{vacancy.status}</Badge></td>
            <td>{canManage && vacancy.status === 'DRAFT' && <Button size="sm" onClick={() => void changeVacancy(vacancy, 'publish')}>Publish</Button>}
              {canManage && vacancy.status === 'OPEN' && <Button size="sm" variant="outline" onClick={() => void changeVacancy(vacancy, 'close')}>Close</Button>}</td>
          </tr>)}</tbody>
      </table></div>
    </Card>

    <Card className="module-table-card student-directory-card staff-hr-table-card">
      <div className="table-card-head">
        <div><h4>Applications ({applications.length})</h4><p>Review, shortlist, interview, and issue offers with contract terms.</p></div>
      </div>
      <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr>
          <SortableTableHeader label="Candidate" sortKey="candidate" activeSortKey={applicationSortKey} direction={applicationSortDirection} onSort={sortApplicationsBy} />
          <SortableTableHeader label="Vacancy" sortKey="vacancyTitle" activeSortKey={applicationSortKey} direction={applicationSortDirection} onSort={sortApplicationsBy} />
          <th>Application</th>
          <SortableTableHeader label="Stage" sortKey="status" activeSortKey={applicationSortKey} direction={applicationSortDirection} onSort={sortApplicationsBy} />
          <th>Action</th></tr></thead>
        <tbody>{loading ? <TableEmptyRow colSpan={5} message="Loading applications…" /> : applications.length === 0
          ? <TableEmptyRow colSpan={5} message="No candidate applications yet." />
          : sortedApplications.map((application) => <tr key={application.id}>
            <td><strong>{application.firstName} {application.lastName}</strong><small>{application.email}{application.phone ? ` · ${application.phone}` : ''}</small></td>
            <td>{application.vacancyTitle}</td>
            <td><details><summary>View cover letter</summary><p>{application.coverLetter}</p></details></td>
            <td><Badge tone={application.status === 'ACCEPTED' ? 'success' : application.status === 'REJECTED' || application.status === 'DECLINED' ? 'danger' : 'info'}>{application.status}</Badge>
              {application.decisionNote && <small>{application.decisionNote}</small>}
              {application.offerExpiresAt && application.status === 'OFFERED' && <small>Expires {new Date(application.offerExpiresAt).toLocaleDateString()}</small>}</td>
            <td><div className="student-row-actions">
              {canManage && application.status === 'SUBMITTED' && <>
                <Button size="sm" onClick={() => void review(application, 'SHORTLISTED')}>Shortlist</Button>
                <Button size="sm" variant="outline" onClick={() => void review(application, 'REJECTED')}>Reject</Button>
              </>}
              {canManage && application.status === 'SHORTLISTED' && <Button size="sm" onClick={() => void recordInterview(application)}>Record interview</Button>}
              {canManage && application.status === 'INTERVIEWED' && <Button size="sm" onClick={() => setOfferFor(application)}>Prepare offer</Button>}
              {canManage && application.status === 'OFFERED' && application.roleNames.length === 0 &&
                <Button size="sm" onClick={() => setRoleAssignmentFor(application)}>Complete role assignment</Button>}
              {application.roleNames.length > 0 && <small>Access roles: {application.roleNames.join(', ')}</small>}
              {application.status === 'ACCEPTED' && application.staffAccountId && application.roleNames.length === 0 &&
                <div><small>Onboarding incomplete · no access roles assigned</small>{canManage&&<Button size="sm" onClick={()=>setRoleAssignmentFor(application)}>Assign roles</Button>}</div>}
            </div></td>
          </tr>)}</tbody>
      </table></div>
    </Card>

    {vacancyOpen&&<ModalShell title="Create vacancy" description="New vacancies stay in draft until published." onClose={()=>setVacancyOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setVacancyOpen(false)}>Cancel</Button><Button type="submit" form="create-staff-vacancy" loading={submitting}>Save draft vacancy</Button></>}>
      <form id="create-staff-vacancy" className="modal-form-grid" onSubmit={(event)=>void createVacancy(event)}>
        <label>Job title<input name="title" required maxLength={140}/></label>
        <label>Faculty / school / department<select name="academicUnitId" defaultValue="" disabled={!units.length}>
          <option value="">Not specified</option>{units.map((unit) => <option key={unit.id} value={unit.id}>{unit.type} · {unit.code} · {unit.name}{unit.parentName ? ` · ${unit.parentName}` : ''}</option>)}
        </select></label>
        <label>Employment type<input name="employmentType" required maxLength={30} placeholder="Full-time, contract…"/></label>
        <label>Application closes<input name="closesOn" type="date" required/></label>
        <label className="modal-form-wide">Role description<textarea name="description" rows={4} required maxLength={3000}/></label>
      </form>
    </ModalShell>}

    {offerFor&&<ModalShell title={`Offer for ${offerFor.firstName} ${offerFor.lastName}`} description="Set the employment title and required system access roles. Roles are assigned before the account invitation is sent." onClose={()=>setOfferFor(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setOfferFor(null)}>Cancel</Button><Button type="submit" form="issue-staff-offer" loading={submitting} disabled={accessRoles.length===0}>{offerFor.status==='OFFERED'?'Update offer':'Send offer'}</Button></>}>
      <form id="issue-staff-offer" className="modal-form-grid" onSubmit={(event)=>void issueOffer(event)}>
        <label>Employee number<input name="employeeNumber" required maxLength={30}/></label>
        <label>Job title<input name="jobTitle" defaultValue={offerFor.vacancyTitle} required maxLength={100}/></label>
        <label>Faculty / school / department<select name="academicUnitId" defaultValue={units.find((unit) =>
          unit.name === vacancies.find((vacancy) => vacancy.id === offerFor.vacancyId)?.department)?.id ?? ''} disabled={!units.length}>
          <option value="">Not specified</option>{units.map((unit) => <option key={unit.id} value={unit.id}>{unit.type} · {unit.code} · {unit.name}{unit.parentName ? ` · ${unit.parentName}` : ''}</option>)}
        </select></label>
        <label>Employment type<input name="employmentType" defaultValue={offerFor.employmentType ?? 'FULL_TIME'} required maxLength={30}/></label>
        <label>Contract type<input name="contractType" required maxLength={30} placeholder="PERMANENT, FIXED_TERM…"/></label>
        <label>Contract reference<input name="contractReference" required maxLength={80}/></label>
        <label>Start date<input name="startsOn" type="date" required/></label>
        <label>End date<input name="endsOn" type="date"/></label>
        <label>Probation ends<input name="probationEndsOn" type="date"/></label>
        <label className="modal-form-wide">Contract notes<textarea name="contractNotes" rows={3} maxLength={1000}/></label>
        <fieldset className="staff-role-picker modal-form-wide" aria-required="true">
          <legend>System access roles</legend>
          <p>Choose the roles that match the approved job duties. The candidate cannot choose their own permissions.</p>
          {accessRoles.length ? <div className="staff-role-options">{accessRoles.map((role)=><label className="staff-role-option" key={role.name}>
            <input type="checkbox" name="roleName" value={role.name} defaultChecked={offerFor.roleNames.includes(role.name)}/>
            <span><strong>{role.displayName}</strong><small>{role.name}{role.privileged ? ' · Privileged' : ''}</small></span>
          </label>)}</div> : <p className="staff-role-empty">No assignable roles are available. Configure roles before issuing an offer.</p>}
        </fieldset>
      </form>
    </ModalShell>}
    {roleAssignmentFor&&<ModalShell title={`Assign roles to ${roleAssignmentFor.firstName} ${roleAssignmentFor.lastName}`} description={roleAssignmentFor.status==='OFFERED'?"Set the required access roles before the candidate accepts the offer.":"Assign the approved access roles to this accepted staff member. Privileged roles require separate approval."} onClose={()=>setRoleAssignmentFor(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setRoleAssignmentFor(null)}>Cancel</Button><Button type="submit" form="assign-hired-staff-roles" loading={submitting} disabled={accessRoles.length===0}>Assign roles</Button></>}>
      <form id="assign-hired-staff-roles" className="modal-form-grid" onSubmit={(event)=>void assignRoles(event)}>
        <fieldset className="staff-role-picker modal-form-wide" aria-required="true">
          <legend>System access roles</legend>
          <p>Choose the roles that match the staff member’s approved job duties.</p>
          {accessRoles.length ? <div className="staff-role-options">{accessRoles.map((role)=><label className="staff-role-option" key={role.name}>
            <input type="checkbox" name="roleName" value={role.name} defaultChecked={roleAssignmentFor.roleNames.includes(role.name)}/>
            <span><strong>{role.displayName}</strong><small>{role.name}{role.privileged ? ' · Privileged' : ''}</small></span>
          </label>)}</div> : <p className="staff-role-empty">No assignable roles are available.</p>}
        </fieldset>
      </form>
    </ModalShell>}
  </div>
}
