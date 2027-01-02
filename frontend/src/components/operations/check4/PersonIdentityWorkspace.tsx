import { useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { Network } from 'lucide-react'
import { admissionsApi } from '../../../admissions-api'
import { Button, Card, ErrorState } from '../../shared/ui'

export function PersonIdentityWorkspace() {
  const [personId, setPersonId] = useState('')
  const [applicantId, setApplicantId] = useState('')
  const [studentId, setStudentId] = useState('')
  const [staffAccountId, setStaffAccountId] = useState('')
  const [alumniId, setAlumniId] = useState('')
  const [record, setRecord] = useState<Record<string, unknown> | null>(null)
  const [error, setError] = useState('')

  const lookup = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    try { setRecord(await admissionsApi.personIdentityGraph(personId.trim())) }
    catch (reason) { setError(reason instanceof Error ? reason.message : 'Identity graph record could not be loaded') }
  }

  const link = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    try {
      const payload: Record<string, string> = { status: 'ACTIVE' }
      if (applicantId) payload.applicantId = applicantId
      if (studentId) payload.studentId = studentId
      if (staffAccountId) payload.staffAccountId = staffAccountId
      if (alumniId) payload.alumniId = alumniId
      const result = await admissionsApi.linkPersonIdentity(personId.trim(), payload)
      setRecord(result)
      toast.success('Person identity links updated')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Identity links could not be updated')
    }
  }

  return <div className="live-library-shortcuts">
    <Card className="live-form-card">
      <form onSubmit={lookup}>
        <div className="live-form-heading"><div><strong>Unified person identity</strong><p>Link applicant, student, staff, and alumni records to one institutional person.</p></div></div>
        {error && <ErrorState title="Identity operation failed" description={error} />}
        <label className="live-field"><span>Person ID</span><input value={personId} onChange={(event) => setPersonId(event.target.value)} required /></label>
        <Button type="submit"><Network size={14}/>Lookup</Button>
      </form>
      {record && <pre className="system-admin-json">{JSON.stringify(record, null, 2)}</pre>}
    </Card>
    <Card className="live-form-card">
      <form onSubmit={link}>
        <div className="live-form-heading"><div><strong>Lifecycle links</strong><p>At least one institutional relationship can be associated with the person.</p></div></div>
        <div className="live-form-grid">
          <label className="live-field"><span>Applicant ID</span><input value={applicantId} onChange={(event) => setApplicantId(event.target.value)} /></label>
          <label className="live-field"><span>Student ID</span><input value={studentId} onChange={(event) => setStudentId(event.target.value)} /></label>
          <label className="live-field"><span>Staff account ID</span><input value={staffAccountId} onChange={(event) => setStaffAccountId(event.target.value)} /></label>
          <label className="live-field"><span>Alumni ID</span><input value={alumniId} onChange={(event) => setAlumniId(event.target.value)} /></label>
        </div>
        <Button type="submit" disabled={!personId.trim()}>Update links</Button>
      </form>
    </Card>
  </div>
}
