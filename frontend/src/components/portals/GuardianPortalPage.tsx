import { useState, type FormEvent } from 'react'
import { ShieldCheck } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, EmptyNotice, ErrorState } from '../shared/ui'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'

type GuardianSummary = Awaited<ReturnType<typeof admissionsApi.guardianStudentSummary>>

export function GuardianPortalPage() {
  const { can } = useAppContext()
  const [summary, setSummary] = useState<GuardianSummary | null>(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  if (!can('students.view') && !can('student:self:read')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Guardian summaries are available to staff with student record access. Guardians verify through the student number and the emergency-contact phone on file.</p></Card>
  }

  const lookup = async (e: FormEvent<HTMLFormElement>) => {
    e.preventDefault()
    const form = new FormData(e.currentTarget)
    setBusy(true)
    setError('')
    try {
      const result = await admissionsApi.guardianStudentSummary(
        String(form.get('studentNumber')).trim(),
        String(form.get('contactPhone')).trim(),
      )
      setSummary(result)
    } catch (err) {
      setSummary(null)
      const message = err instanceof Error ? err.message : 'Guardian verification failed.'
      setError(message)
      toast.error(message)
    } finally { setBusy(false) }
  }

  return <div className="module-workspace">
    <Card className="live-table-card">
      <div className="table-card-head"><div><h4><ShieldCheck size={16} /> Guardian summary</h4><p>Verify a guardian by the emergency-contact phone of record, then view the student standing and fee summary.</p></div></div>
      <form className="modal-form-grid" onSubmit={(e) => void lookup(e)}>
        <label>Student number<input name="studentNumber" required placeholder="e.g. STD2024/001" /></label>
        <label>Guardian contact phone<PhoneNumberInput name="contactPhone" required placeholder="Enter the emergency-contact number" /></label>
        <div className="modal-form-wide"><Button type="submit" loading={busy}>Verify &amp; view summary</Button></div>
      </form>
      {error && <ErrorState title="Guardian verification failed" description={error} />}
    </Card>

    {summary ? <Card className="live-table-card">
      <div className="table-card-head"><div><h4>{summary.studentName}</h4><p>{summary.studentNumber} · Admission year {summary.admissionYear}</p></div>
        <Badge tone={summary.status === 'ACTIVE' ? 'success' : 'neutral'}>{summary.status}</Badge></div>
      <div className="table-responsive"><table className="data-table live-data-table">
        <tbody>
          <tr><th>Emergency contact</th><td>{summary.emergencyContactName ?? '—'}{summary.emergencyContactRelationship ? ` (${summary.emergencyContactRelationship})` : ''}</td></tr>
          <tr><th>Total invoiced</th><td>{summary.totalInvoiced.toLocaleString()}</td></tr>
          <tr><th>Total paid</th><td>{summary.totalPaid.toLocaleString()}</td></tr>
          <tr><th>Outstanding balance</th><td><strong>{summary.outstandingBalance.toLocaleString()}</strong></td></tr>
        </tbody>
      </table></div>
    </Card> : !error && <Card><EmptyNotice>Enter the student number and guardian phone to load a verified summary.</EmptyNotice></Card>}
  </div>
}
