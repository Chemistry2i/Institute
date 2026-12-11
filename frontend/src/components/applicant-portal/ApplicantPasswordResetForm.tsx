import { useState, type FormEvent } from 'react'
import { Eye, EyeOff, KeyRound, LockKeyhole, Mail } from 'lucide-react'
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
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showPasswords, setShowPasswords] = useState(false)
  const [passwordError, setPasswordError] = useState('')
  const changeEmail = (value: string) => {
    onEmailChange(value)
    setRequested(false)
    setCode('')
    setPassword('')
    setConfirmPassword('')
    setPasswordError('')
  }
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!requested) {
      if (await onRequest(email.trim())) setRequested(true)
      return
    }
    if (password !== confirmPassword) {
      setPasswordError('The passwords do not match.')
      return
    }
    setPasswordError('')
    await onReset(email.trim(), code.trim(), password)
  }

  return <form className="login-form applicant-account-form applicant-account-reset-form" onSubmit={(event) => void submit(event)}>
    <label className="applicant-account-wide">Account email
      <span className="login-input"><Mail size={16} aria-hidden="true" />
        <input type="email" autoComplete="email" placeholder="name@example.com" value={email} onChange={(event) => changeEmail(event.target.value)} required disabled={disabled} />
      </span>
    </label>
    {requested && <>
      <label className="applicant-account-wide">Six-digit reset code
        <span className="login-input"><KeyRound size={16} aria-hidden="true" />
          <input inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" placeholder="000000" value={code}
            onChange={(event) => setCode(event.target.value.replace(/\D/g, '').slice(0, 6))} required minLength={6} maxLength={6} disabled={disabled} />
        </span>
        <small>Enter the six-digit code sent to your email address.</small>
      </label>
      <label>New password
        <span className="login-input"><LockKeyhole size={16} aria-hidden="true" />
          <input type={showPasswords ? 'text' : 'password'} autoComplete="new-password" placeholder="At least 12 characters"
            value={password} onChange={(event) => { setPassword(event.target.value); setPasswordError('') }} required minLength={12} maxLength={128} disabled={disabled} />
          <button type="button" aria-label={showPasswords ? 'Hide passwords' : 'Show passwords'} onClick={() => setShowPasswords((value) => !value)} disabled={disabled}>
            {showPasswords ? <EyeOff size={16} /> : <Eye size={16} />}
          </button>
        </span>
      </label>
      <label>Confirm new password
        <span className="login-input"><LockKeyhole size={16} aria-hidden="true" />
          <input type={showPasswords ? 'text' : 'password'} autoComplete="new-password" placeholder="Enter the same password again"
            value={confirmPassword} onChange={(event) => { setConfirmPassword(event.target.value); setPasswordError('') }} required minLength={12} maxLength={128} disabled={disabled} />
        </span>
      </label>
      {passwordError && <p className="applicant-account-field-error applicant-account-wide" role="alert">{passwordError}</p>}
    </>}
    <div className="applicant-account-actions applicant-account-wide">
      <Button type="submit" disabled={disabled}>{disabled ? 'Please wait…' : requested ? 'Set new password' : 'Send password reset code'}</Button>
      {requested && <Button type="button" variant="outline" disabled={disabled} onClick={async () => {
        if (await onRequest(email.trim())) {
          setCode('')
          setPassword('')
          setConfirmPassword('')
        }
      }}>Resend code</Button>}
      <button type="button" className="applicant-account-link" onClick={onBack} disabled={disabled}>Back to sign in</button>
    </div>
    <p className="applicant-account-field-help applicant-account-wide">
      {requested
        ? 'Reset codes expire after 10 minutes. If an account exists for the email, you should receive a code shortly.'
        : 'For your security, we will not reveal whether an account exists for this email address.'}
    </p>
  </form>
}
