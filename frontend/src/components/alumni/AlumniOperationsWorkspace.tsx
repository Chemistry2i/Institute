import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { Briefcase, Check, CheckCircle2, HeartHandshake, RefreshCw, X } from 'lucide-react'
import { admissionsApi, type ApiEnterpriseAlumniProfile, type ApiStudent } from '../../admissions-api'
import { maskDatabaseId } from '../../lib/formatters'
import { Badge, Button, Card, ErrorState, TableEmptyRow, TableRowActions } from '../shared/ui'

export function AlumniOperationsWorkspace() {
  const [alumniProfiles, setAlumniProfiles] = useState<ApiEnterpriseAlumniProfile[]>([])
  const [students, setStudents] = useState<ApiStudent[]>([])
  const [mentorships, setMentorships] = useState<Array<Record<string, unknown>>>([])
  const [donations, setDonations] = useState<Array<Record<string, unknown>>>([])
  const [careerOutcomes, setCareerOutcomes] = useState<Array<Record<string, unknown>>>([])

  const [alumniId, setAlumniId] = useState('')
  const [donationAlumniId, setDonationAlumniId] = useState('')
  const [outcomeAlumniId, setOutcomeAlumniId] = useState('')
  const [studentId, setStudentId] = useState('')
  const [requestType, setRequestType] = useState('MENTORSHIP')
  const [message, setMessage] = useState('')
  const [purpose, setPurpose] = useState('')
  const [amount, setAmount] = useState('')
  const [currency, setCurrency] = useState('UGX')
  const [paymentReference, setPaymentReference] = useState('')
  const [employmentStatus, setEmploymentStatus] = useState('EMPLOYED')
  const [employerName, setEmployerName] = useState('')
  const [jobTitle, setJobTitle] = useState('')
  const [industry, setIndustry] = useState('')
  const [salaryBand, setSalaryBand] = useState('')
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  const refresh = () => setReloadKey((k) => k + 1)

  useEffect(() => {
    void Promise.all([
      admissionsApi.enterpriseAlumniProfiles().catch(() => [] as ApiEnterpriseAlumniProfile[]),
      admissionsApi.students('', '', 0, 100).then((p) => p.content).catch(() => [] as ApiStudent[]),
      admissionsApi.alumniMentorships().catch(() => []),
      admissionsApi.alumniOperationsDonations().catch(() => []),
      admissionsApi.alumniOperationsCareerOutcomes().catch(() => []),
    ]).then(([al, st, mt, dn, co]) => {
      setAlumniProfiles(al)
      setStudents(st)
      setMentorships(mt)
      setDonations(dn)
      setCareerOutcomes(co)
    })
  }, [reloadKey])

  const alumniLabel = (id: unknown) => {
    const found = alumniProfiles.find((a) => a.id === String(id))
    return found ? `${found.programmeName} (${found.graduationYear}) · ${found.employer ?? found.email ?? maskDatabaseId(found.id)}` : maskDatabaseId(String(id ?? ''))
  }

  const studentLabel = (id: unknown) => {
    const found = students.find((s) => s.id === String(id))
    return found ? `${found.studentNumber} · ${found.firstName} ${found.lastName}` : String(id ?? '—')
  }

  const createMentorship = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    try {
      await admissionsApi.createAlumniMentorship({ alumniId, studentId, requestType, status: 'PENDING', message })
      toast.success('Mentorship request created')
      setMessage('')
      refresh()
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Mentorship request failed') }
  }

  const updateMentorship = async (id: string, status: string) => {
    setError('')
    try {
      await admissionsApi.matchAlumniMentorship(id, { status })
      toast.success(`Mentorship marked ${status}`)
      refresh()
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Could not update mentorship') }
  }

  const createDonation = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    try {
      await admissionsApi.createAlumniOperationsDonation({
        alumniId: donationAlumniId,
        purpose,
        amount: Number(amount),
        currency,
        status: 'PENDING',
        paymentReference,
      })
      toast.success('Donation record created')
      setPurpose('')
      setAmount('')
      setPaymentReference('')
      refresh()
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Donation could not be recorded') }
  }

  const recordOutcome = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    try {
      await admissionsApi.recordStaffAlumniCareerOutcome({
        alumniId: outcomeAlumniId,
        employmentStatus,
        employerName: employerName.trim() || undefined,
        jobTitle: jobTitle.trim() || undefined,
        industry: industry.trim() || undefined,
        salaryBand: salaryBand.trim() || undefined,
      })
      toast.success('Career outcome recorded')
      setEmployerName('')
      setJobTitle('')
      setIndustry('')
      setSalaryBand('')
      refresh()
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Career outcome could not be recorded') }
  }

  return <div className="live-library-shortcuts">
    {error && <ErrorState title="Alumni operation failed" description={error} />}
    <div className="admissions-page-actions-only">
      <Button type="button" size="sm" variant="outline" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
    </div>

    <div className="reports-schedule-grid">
      <Card className="live-form-card">
        <form onSubmit={createMentorship}>
          <div className="live-form-heading"><div><strong>Mentorship network</strong><p>Create and match a student-alumni mentorship or career guidance request.</p></div></div>
          <div className="live-form-grid">
            <label className="live-field"><span>Alumni mentor</span>
              <select value={alumniId} onChange={(event) => setAlumniId(event.target.value)} required>
                <option value="">Select alumni mentor</option>
                {alumniProfiles.map((a) => <option key={a.id} value={a.id}>{a.programmeName} ({a.graduationYear}) · {a.employer ?? a.email ?? maskDatabaseId(a.id)}{a.mentorshipOptIn ? ' [Mentor]' : ''}</option>)}
              </select>
            </label>
            <label className="live-field"><span>Student</span>
              <select value={studentId} onChange={(event) => setStudentId(event.target.value)} required>
                <option value="">Select student</option>
                {students.map((s) => <option key={s.id} value={s.id}>{s.studentNumber} · {s.firstName} {s.lastName}</option>)}
              </select>
            </label>
            <label className="live-field"><span>Request type</span><select value={requestType} onChange={(event) => setRequestType(event.target.value)}><option value="MENTORSHIP">Mentorship</option><option value="CAREER_GUIDANCE">Career guidance</option></select></label>
            <label className="live-field"><span>Message</span><textarea value={message} onChange={(event) => setMessage(event.target.value)} rows={2} /></label>
          </div>
          <Button type="submit"><HeartHandshake size={14} /> Create mentorship request</Button>
        </form>
      </Card>

      <Card className="live-form-card">
        <form onSubmit={createDonation}>
          <div className="live-form-heading"><div><strong>Donation pledge</strong><p>Record an alumni donation request for later payment reconciliation.</p></div></div>
          <div className="live-form-grid">
            <label className="live-field"><span>Alumni member</span>
              <select value={donationAlumniId} onChange={(event) => setDonationAlumniId(event.target.value)} required>
                <option value="">Select alumni member</option>
                {alumniProfiles.map((a) => <option key={a.id} value={a.id}>{a.programmeName} ({a.graduationYear}) · {a.employer ?? a.email ?? maskDatabaseId(a.id)}</option>)}
              </select>
            </label>
            <label className="live-field"><span>Purpose</span><input value={purpose} onChange={(event) => setPurpose(event.target.value)} required /></label>
            <label className="live-field"><span>Amount</span><input type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} required /></label>
            <label className="live-field"><span>Currency</span><input value={currency} onChange={(event) => setCurrency(event.target.value.toUpperCase())} pattern="[A-Z]{3}" required /></label>
            <label className="live-field"><span>Payment reference</span><input value={paymentReference} onChange={(event) => setPaymentReference(event.target.value)} /></label>
          </div>
          <Button type="submit">Record donation</Button>
        </form>
      </Card>
    </div>

    <Card className="live-form-card">
      <form onSubmit={recordOutcome}>
        <div className="live-form-heading"><div><strong><Briefcase size={14} /> Record graduate career outcome</strong><p>Track alumni employment status, employer, role, and industry.</p></div></div>
        <div className="live-form-grid">
          <label className="live-field"><span>Alumni member</span>
            <select value={outcomeAlumniId} onChange={(event) => setOutcomeAlumniId(event.target.value)} required>
              <option value="">Select alumni member</option>
              {alumniProfiles.map((a) => <option key={a.id} value={a.id}>{a.programmeName} ({a.graduationYear}) · {a.employer ?? a.email ?? maskDatabaseId(a.id)}</option>)}
            </select>
          </label>
          <label className="live-field"><span>Status</span>
            <select value={employmentStatus} onChange={(event) => setEmploymentStatus(event.target.value)}>
              <option value="EMPLOYED">Employed</option>
              <option value="SELF_EMPLOYED">Self-employed</option>
              <option value="FURTHER_STUDY">Further study</option>
              <option value="SEEKING">Seeking employment</option>
            </select>
          </label>
          <label className="live-field"><span>Employer</span><input value={employerName} onChange={(event) => setEmployerName(event.target.value)} /></label>
          <label className="live-field"><span>Job title</span><input value={jobTitle} onChange={(event) => setJobTitle(event.target.value)} /></label>
          <label className="live-field"><span>Industry</span><input value={industry} onChange={(event) => setIndustry(event.target.value)} /></label>
          <label className="live-field"><span>Salary band</span><input value={salaryBand} onChange={(event) => setSalaryBand(event.target.value)} /></label>
        </div>
        <Button type="submit"><Briefcase size={14} /> Save career outcome</Button>
      </form>
    </Card>

    <div className="reports-schedule-grid">
      <Card className="module-table-card">
        <div className="table-card-head"><div><h4>Mentorship requests ({mentorships.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Student</th><th>Mentor</th><th>Type</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>{mentorships.length ? mentorships.map((m) => <tr key={String(m.id)}>
            <td>{studentLabel(m.student_id)}</td>
            <td>{alumniLabel(m.alumni_id)}</td>
            <td><Badge tone="info">{String(m.request_type)}</Badge></td>
            <td><Badge tone={m.status === 'MATCHED' || m.status === 'COMPLETED' ? 'success' : m.status === 'DECLINED' ? 'danger' : 'warning'}>{String(m.status)}</Badge></td>
            <td><TableRowActions actions={[
              ...(m.status === 'PENDING' ? [
                { label: 'Match mentor', icon: Check, tone: 'success' as const, onClick: () => void updateMentorship(String(m.id), 'MATCHED') },
                { label: 'Decline mentorship request', icon: X, tone: 'danger' as const, onClick: () => void updateMentorship(String(m.id), 'DECLINED') },
              ] : []),
              ...(m.status === 'MATCHED' ? [{ label: 'Mark mentorship completed', icon: CheckCircle2, tone: 'success' as const, onClick: () => void updateMentorship(String(m.id), 'COMPLETED') }] : []),
            ]} /></td>
          </tr>) : <TableEmptyRow colSpan={5} message="No mentorship requests yet." />}</tbody>
        </table></div>
      </Card>

      <Card className="module-table-card">
        <div className="table-card-head"><div><h4>Donation pledges ({donations.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Alumni</th><th>Purpose</th><th>Amount</th><th>Status</th></tr></thead>
          <tbody>{donations.length ? donations.map((d) => <tr key={String(d.id)}>
            <td>{alumniLabel(d.alumni_id)}</td>
            <td><strong>{String(d.purpose)}</strong></td>
            <td>{Number(d.amount ?? 0).toLocaleString()} {String(d.currency ?? '')}</td>
            <td><Badge tone={d.status === 'PAID' || d.status === 'COMPLETED' ? 'success' : 'warning'}>{String(d.status)}</Badge></td>
          </tr>) : <TableEmptyRow colSpan={4} message="No donation pledges recorded yet." />}</tbody>
        </table></div>
      </Card>
    </div>

    <Card className="module-table-card">
      <div className="table-card-head"><div><h4>Graduate career outcomes ({careerOutcomes.length})</h4></div></div>
      <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr><th>Alumni</th><th>Status</th><th>Employer</th><th>Role</th><th>Industry</th><th>Salary band</th></tr></thead>
        <tbody>{careerOutcomes.length ? careerOutcomes.map((c) => <tr key={String(c.id)}>
          <td>{alumniLabel(c.alumni_id)}</td>
          <td><Badge tone="info">{String(c.employment_status)}</Badge></td>
          <td>{String(c.employer_name || '—')}</td>
          <td>{String(c.job_title || '—')}</td>
          <td>{String(c.industry || '—')}</td>
          <td>{String(c.salary_band || '—')}</td>
        </tr>) : <TableEmptyRow colSpan={6} message="No career outcomes recorded yet." />}</tbody>
      </table></div>
    </Card>
  </div>
}
