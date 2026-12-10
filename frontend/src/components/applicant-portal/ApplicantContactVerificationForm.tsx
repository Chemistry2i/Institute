import { useState, type FormEvent } from 'react'
import { Button } from '../ui'

export function ApplicantContactVerificationForm({ email, onEmailChange, disabled, status, onVerify, onResend, onBack }: {
  email: string
  onEmailChange: (email: string) => void
  disabled: boolean
  status: { emailVerified: boolean; phoneVerified: boolean } | null
  onVerify: (purpose: 'EMAIL_VERIFICATION' | 'PHONE_VERIFICATION', code: string) => void
  onResend: (purpose: 'EMAIL_VERIFICATION' | 'PHONE_VERIFICATION') => void
  onBack: () => void
}) {
  const [purpose, setPurpose] = useState<'EMAIL_VERIFICATION' | 'PHONE_VERIFICATION'>('EMAIL_VERIFICATION')
  const [code, setCode] = useState('')
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    onVerify(purpose, code.trim())
  }

  return <form className="applicant-account-form" onSubmit={submit}>
    <label className="applicant-account-wide">Account email<input type="email" autoComplete="email" value={email} onChange={(event) => onEmailChange(event.target.value)} required /></label>
    {status && <p className="applicant-account-wide applicant-account-verification-status" role="status">Email: {status.emailVerified ? 'verified' : 'not verified'} · Phone: {status.phoneVerified ? 'verified' : 'not verified'}</p>}
    <label>Verification channel<select value={purpose} onChange={(event) => setPurpose(event.target.value as typeof purpose)}><option value="EMAIL_VERIFICATION">Email</option><option value="PHONE_VERIFICATION">Phone (SMS)</option></select></label>
    <label>Six-digit code<input inputMode="numeric" autoComplete="one-time-code" value={code} onChange={(event) => setCode(event.target.value)} required minLength={6} maxLength={6} /></label>
    <div className="applicant-account-actions">
      <Button type="submit" disabled={disabled}>Verify {purpose === 'EMAIL_VERIFICATION' ? 'email' : 'phone'}</Button>
      <Button type="button" variant="outline" disabled={disabled} onClick={() => onResend(purpose)}>Resend code</Button>
      <button type="button" className="applicant-account-link" onClick={onBack}>Back to sign in</button>
    </div>
  </form>
}
