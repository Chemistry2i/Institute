import { useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import toast from 'react-hot-toast'
import { admissionsApi } from '../../admissions-api'
import { Button, Card } from '../shared/ui'

export function StaffOfferAcceptancePage() {
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token') ?? ''
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState('')

  const decide = async (accept: boolean) => {
    if (!token) {
      setMessage('This offer link is missing its token. Contact the hiring administrator for a new offer.')
      return
    }
    setBusy(true)
    try {
      const result = accept
        ? await admissionsApi.acceptStaffOffer(token)
        : await admissionsApi.declineStaffOffer(token)
      setMessage(result.message)
      toast.success(result.message)
    } catch (error) {
      const errorMessage = error instanceof Error ? error.message : 'The offer could not be processed.'
      setMessage(errorMessage)
      toast.error(errorMessage)
    } finally {
      setBusy(false)
    }
  }

  return <main className="auth-page">
    <Card className="auth-card">
      <h1>Employment offer</h1>
      <p>Review and respond to the employment offer sent by your institution.</p>
      {message ? <p role="status">{message}</p> : <>
        {!token && <p role="alert">This offer link is missing its token.</p>}
        <div className="student-row-actions">
          <Button type="button" disabled={busy || !token} onClick={() => void decide(true)}>Accept offer</Button>
          <Button type="button" variant="outline" disabled={busy || !token} onClick={() => void decide(false)}>Decline offer</Button>
        </div>
        <small>Your hiring team has selected the system access roles for this position. Accepting creates your staff profile and contract, then sends an account activation email if needed.</small>
      </>}
    </Card>
  </main>
}
