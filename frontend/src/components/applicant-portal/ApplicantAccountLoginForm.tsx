import { useState, type FormEvent } from 'react'
import { ArrowRight, Eye, EyeOff, LockKeyhole, Mail, Phone } from 'lucide-react'
import { Button } from '../ui'

export function ApplicantAccountLoginForm({ identifier, onIdentifierChange, disabled, onSubmit, onCreateAccount, onVerify, onReset, onLegacyTracking }: {
  identifier: string
  onIdentifierChange: (identifier: string) => void
  disabled: boolean
  onSubmit: (identifier: string, password: string) => void
  onCreateAccount: () => void
  onVerify: () => void
  onReset: () => void
  onLegacyTracking: () => void
}) {
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    onSubmit(identifier.trim(), password)
  }

  return <form className="login-form applicant-account-form applicant-account-login-form" onSubmit={submit}>
    <label className="applicant-account-wide">Email or phone number
      <span className="login-input">{identifier.startsWith('+') ? <Phone size={16} aria-hidden="true" /> : <Mail size={16} aria-hidden="true" />}
        <input type="text" autoComplete="username" placeholder="name@example.com or +256700123456" value={identifier} onChange={(event) => onIdentifierChange(event.target.value)} required disabled={disabled} />
      </span>
    </label>
    <label className="applicant-account-wide">Password
      <span className="login-input"><LockKeyhole size={16} aria-hidden="true" />
        <input type={showPassword ? 'text' : 'password'} autoComplete="current-password" placeholder="Enter your password" value={password} onChange={(event) => setPassword(event.target.value)} required disabled={disabled} />
        <button type="button" aria-label={showPassword ? 'Hide password' : 'Show password'} onClick={() => setShowPassword((value) => !value)} disabled={disabled}>
          {showPassword ? <EyeOff size={16} /> : <Eye size={16} />}
        </button>
      </span>
    </label>
    <div className="login-options applicant-account-wide">
      <button type="button" className="login-link" onClick={onVerify} disabled={disabled}>Verify email or phone</button>
      <button type="button" className="login-link" onClick={onReset} disabled={disabled}>Forgot password?</button>
    </div>
    <Button className="login-submit applicant-account-wide" type="submit" disabled={disabled}>
      {disabled ? 'Signing in…' : <>Sign in <ArrowRight size={15} /></>}
    </Button>
    <button type="button" className="applicant-account-link applicant-account-wide" onClick={onLegacyTracking} disabled={disabled}>
      Track an older application with its reference and access token
    </button>
    <button type="button" className="applicant-account-link applicant-account-wide" onClick={onCreateAccount} disabled={disabled}>
      New applicant? Create an account
    </button>
  </form>
}
