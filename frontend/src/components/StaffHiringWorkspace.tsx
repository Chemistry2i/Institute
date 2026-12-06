import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import {
  admissionsApi,
  type ApiStaffHiringApplication,
  type ApiStaffHiringVacancy,
} from '../admissions-api'
import { ModalShell } from './ModuleWorkspace'
import { Badge, Button, Card, TableEmptyRow } from './ui'

function getErrorMessage(error: unknown) {
  return error instanceof Error ? error.message : 'Staff hiring data could not be loaded.'
}

export function StaffHiringWorkspace({ canManage }: { canManage: boolean }) {
  const [vacancies, setVacancies] = useState<ApiStaffHiringVacancy[]>([])
  const [applications, setApplications] = useState<ApiStaffHiringApplication[]>([])
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [offerFor, setOfferFor] = useState<ApiStaffHiringApplication | null>(null)
  const [vacancyOpen, setVacancyOpen] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    Promise.all([admissionsApi.staffHiringVacancies(), admissionsApi.staffHiringApplications()])
      .then(([vacancyRows, applicationRows]) => {
        if (!active) return
        setVacancies(vacancyRows)
        setApplications(applicationRows)
      })
      .catch((error) => toast.error(getErrorMessage(error)))
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)

  const createVacancy = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    setSubmitting(true)
    try {
      await admissionsApi.createStaffHiringVacancy({
        title: String(form.get('title')).trim(),
        department: String(form.get('department')).trim(),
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
    const note = window.prompt(decision === 'REJECTED' ? 'Reason for rejection' : 'Review note') ?? ''
    if (decision === 'REJECTED' && !note.trim()) return
    try {
      await admissionsApi.reviewStaffHiringApplication(application.id, decision, note.trim())
      toast.success(decision === 'REJECTED' ? 'Application rejected.' : 'Candidate shortlisted.')
      refresh()
    } catch (error) {
      toast.error(getErrorMessage(error))
    }
  }

  const recordInterview = async (application: ApiStaffHiringApplication) => {
    const note = window.prompt('Interview summary or decision note') ?? ''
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
    setSubmitting(true)
    try {
      await admissionsApi.issueStaffOffer(offerFor.id, {
        employeeNumber: String(form.get('employeeNumber')).trim(),
        jobTitle: String(form.get('jobTitle')).trim(),
        department: String(form.get('department')).trim(),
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

  return <div className="staff-hiring-workspace staff-hr-workspace">
    {canManage && <div className="staff-hr-action-row"><Button type="button" onClick={() => setVacancyOpen(true)}>Create vacancy</Button></div>}
    <Card className="module-table-card student-directory-card staff-hr-table-card">
      <div className="table-card-head">
        <div><h3>Vacancies ({vacancies.length})</h3><p>Publish roles to accept candidate applications.</p></div>
      </div>
      <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr><th>Role</th><th>Employment</th><th>Closes</th><th>Status</th><th>Action</th></tr></thead>
        <tbody>{loading ? <TableEmptyRow colSpan={5} message="Loading vacancies…" /> : vacancies.length === 0
          ? <TableEmptyRow colSpan={5} message="No vacancies have been created." />
          : vacancies.map((vacancy) => <tr key={vacancy.id}>
            <td><strong>{vacancy.title}</strong><small>{vacancy.department ?? 'No department specified'}</small></td>
            <td>{vacancy.employmentType}</td><td>{vacancy.closesOn}</td>
            <td><Badge tone={vacancy.status === 'OPEN' ? 'success' : vacancy.status === 'DRAFT' ? 'warning' : 'neutral'}>{vacancy.status}</Badge></td>
            <td>{canManage && vacancy.status === 'DRAFT' && <Button size="sm" onClick={() => void changeVacancy(vacancy, 'publish')}>Publish</Button>}
              {canManage && vacancy.status === 'OPEN' && <Button size="sm" variant="outline" onClick={() => void changeVacancy(vacancy, 'close')}>Close</Button>}</td>
          </tr>)}</tbody>
      </table></div>
    </Card>

    <Card className="module-table-card student-directory-card staff-hr-table-card">
      <div className="table-card-head">
        <div><h3>Applications ({applications.length})</h3><p>Review, shortlist, interview, and issue offers with contract terms.</p></div>
      </div>
      <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr><th>Candidate</th><th>Vacancy</th><th>Application</th><th>Stage</th><th>Action</th></tr></thead>
        <tbody>{loading ? <TableEmptyRow colSpan={5} message="Loading applications…" /> : applications.length === 0
          ? <TableEmptyRow colSpan={5} message="No candidate applications yet." />
          : applications.map((application) => <tr key={application.id}>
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
              {application.status === 'ACCEPTED' && application.staffAccountId && <small>Staff profile created · assign access roles separately</small>}
            </div></td>
          </tr>)}</tbody>
      </table></div>
    </Card>

    {vacancyOpen&&<ModalShell title="Create vacancy" description="New vacancies stay in draft until published." onClose={()=>setVacancyOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setVacancyOpen(false)}>Cancel</Button><Button type="submit" form="create-staff-vacancy" loading={submitting}>Save draft vacancy</Button></>}>
      <form id="create-staff-vacancy" className="modal-form-grid" onSubmit={(event)=>void createVacancy(event)}>
        <label>Job title<input name="title" required maxLength={140}/></label>
        <label>Department<input name="department" maxLength={100}/></label>
        <label>Employment type<input name="employmentType" required maxLength={30} placeholder="Full-time, contract…"/></label>
        <label>Application closes<input name="closesOn" type="date" required/></label>
        <label className="modal-form-wide">Role description<textarea name="description" rows={4} required maxLength={3000}/></label>
      </form>
    </ModalShell>}

    {offerFor&&<ModalShell title={`Offer for ${offerFor.firstName} ${offerFor.lastName}`} description="The candidate will receive an email with a secure acceptance link." onClose={()=>setOfferFor(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setOfferFor(null)}>Cancel</Button><Button type="submit" form="issue-staff-offer" loading={submitting}>Send offer</Button></>}>
      <form id="issue-staff-offer" className="modal-form-grid" onSubmit={(event)=>void issueOffer(event)}>
        <label>Employee number<input name="employeeNumber" required maxLength={30}/></label>
        <label>Job title<input name="jobTitle" defaultValue={offerFor.vacancyTitle} required maxLength={100}/></label>
        <label>Department<input name="department" maxLength={100}/></label>
        <label>Employment type<input name="employmentType" defaultValue={offerFor.employmentType ?? 'FULL_TIME'} required maxLength={30}/></label>
        <label>Contract type<input name="contractType" required maxLength={30} placeholder="PERMANENT, FIXED_TERM…"/></label>
        <label>Contract reference<input name="contractReference" required maxLength={80}/></label>
        <label>Start date<input name="startsOn" type="date" required/></label>
        <label>End date<input name="endsOn" type="date"/></label>
        <label>Probation ends<input name="probationEndsOn" type="date"/></label>
        <label className="modal-form-wide">Contract notes<textarea name="contractNotes" rows={3} maxLength={1000}/></label>
      </form>
    </ModalShell>}
  </div>
}
