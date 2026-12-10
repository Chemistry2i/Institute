import { useState, type FormEvent } from 'react'
import { Button } from '../ui'

export function ApplicantAccountLoginForm({ email, onEmailChange, disabled, onSubmit, onCreateAccount, onVerify, onReset, onLegacyTracking }: {
  email: string
  onEmailChange: (email: string) => void
  disabled: boolean
  onSubmit: (email: string, password: string) => void
  onCreateAccount: () => void
  onVerify: () => void
  onReset: () => void
  onLegacyTracking: () => void
}) {
  const [password, setPassword] = useState('')
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    onSubmit(email.trim(), password)
  }

  return <form className="applicant-account-form" onSubmit={submit}>
    <label>Email address<input type="email" autoComplete="email" value={email} onChange={(event) => onEmailChange(event.target.value)} required /></label>
    <label>Password<input type="password" autoComplete="current-password" value={password} onChange={(event) => setPassword(event.target.value)} required /></label>
    <div className="applicant-account-actions"><Button type="submit" disabled={disabled}>Sign in</Button><button type="button" className="applicant-account-link" onClick={onReset}>Forgot password?</button></div>
    <button type="button" className="applicant-account-link" onClick={onCreateAccount}>Create an applicant account</button>
    <button type="button" className="applicant-account-link" onClick={onVerify}>Verify email or phone</button>
    <button type="button" className="applicant-account-link" onClick={onLegacyTracking}>Track an older application with its reference and access token</button>
  </form>
}
