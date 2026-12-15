import { useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { HeartHandshake } from 'lucide-react'
import { admissionsApi } from '../../admissions-api'
import { Button, Card, ErrorState } from '../ui'

export function AlumniOperationsWorkspace() {
  const [alumniId, setAlumniId] = useState('')
  const [studentId, setStudentId] = useState('')
  const [requestType, setRequestType] = useState('MENTORSHIP')
  const [message, setMessage] = useState('')
  const [purpose, setPurpose] = useState('')
  const [amount, setAmount] = useState('')
  const [currency, setCurrency] = useState('UGX')
  const [paymentReference, setPaymentReference] = useState('')
  const [error, setError] = useState('')

  const createMentorship = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    try {
      await admissionsApi.createAlumniMentorship({ alumniId, studentId, requestType, status: 'PENDING', message })
      toast.success('Mentorship request created')
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Mentorship request failed') }
  }

  const createDonation = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    try {
      await admissionsApi.createAlumniOperationsDonation({ alumniId, purpose, amount: Number(amount), currency, status: 'PENDING', paymentReference })
      toast.success('Donation record created')
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Donation could not be recorded') }
  }

  return <div className="live-library-shortcuts">
    {error && <ErrorState title="Alumni operation failed" description={error} />}
    <Card className="live-form-card">
      <form onSubmit={createMentorship}>
        <div className="live-form-heading"><div><strong>Mentorship network</strong><p>Create a student-alumni mentorship or career guidance request.</p></div></div>
        <div className="live-form-grid">
          <label className="live-field"><span>Alumni ID</span><input value={alumniId} onChange={(event) => setAlumniId(event.target.value)} required /></label>
          <label className="live-field"><span>Student ID</span><input value={studentId} onChange={(event) => setStudentId(event.target.value)} required /></label>
          <label className="live-field"><span>Request type</span><select value={requestType} onChange={(event) => setRequestType(event.target.value)}><option value="MENTORSHIP">Mentorship</option><option value="CAREER_GUIDANCE">Career guidance</option></select></label>
          <label className="live-field"><span>Message</span><textarea value={message} onChange={(event) => setMessage(event.target.value)} rows={3} /></label>
        </div>
        <Button type="submit"><HeartHandshake size={14}/>Create mentorship request</Button>
      </form>
    </Card>
    <Card className="live-form-card">
      <form onSubmit={createDonation}>
        <div className="live-form-heading"><div><strong>Donation pledge</strong><p>Record an alumni donation request for later payment reconciliation.</p></div></div>
        <div className="live-form-grid">
          <label className="live-field"><span>Purpose</span><input value={purpose} onChange={(event) => setPurpose(event.target.value)} required /></label>
          <label className="live-field"><span>Amount</span><input type="number" min="0.01" step="0.01" value={amount} onChange={(event) => setAmount(event.target.value)} required /></label>
          <label className="live-field"><span>Currency</span><input value={currency} onChange={(event) => setCurrency(event.target.value.toUpperCase())} pattern="[A-Z]{3}" required /></label>
          <label className="live-field"><span>Payment reference</span><input value={paymentReference} onChange={(event) => setPaymentReference(event.target.value)} /></label>
        </div>
        <Button type="submit">Record donation</Button>
      </form>
    </Card>
  </div>
}
