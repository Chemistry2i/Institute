import { useState, type FormEvent } from 'react'
import { Button } from '../ui'

export function ApplicantPasswordResetForm({ email, onEmailChange, disabled, onRequest, onReset, onBack }: {
  email: string
  onEmailChange: (email: string) => void
  disabled: boolean
  onRequest: (email: string) => Promise<boolean>
  onReset: (email: string, code: string, password: string) => Promise<boolean>
  onBack: () => void
}) {
  const [requested, setRequested] = useState(false)
  const [code, setCode] = useState('')
  const [password, setPassword] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!requested) {
      if (await onRequest(email.trim())) setRequested(true)
      return
    }
    await onReset(email.trim(), code.trim(), password)
  }

  return <form className="applicant-account-form" onSubmit={(event) => void submit(event)}>
    <label className="applicant-account-wide">Account email<input type="email" autoComplete="email" value={email} onChange={(event) => onEmailChange(event.target.value)} required /></label>
    {requested && <>
      <label>Six-digit reset code<input inputMode="numeric" autoComplete="one-time-code" value={code} onChange={(event) => setCode(event.target.value)} required minLength={6} maxLength={6} /></label>
      <label>New password<input type="password" autoComplete="new-password" value={password} onChange={(event) => setPassword(event.target.value)} required minLength={12} maxLength={128} /></label>
    </>}
    <div className="applicant-account-actions">
      <Button type="submit" disabled={disabled}>{requested ? 'Set new password' : 'Send password reset code'}</Button>
      <button type="button" className="applicant-account-link" onClick={onBack}>Back to sign in</button>
    </div>
  </form>
}
