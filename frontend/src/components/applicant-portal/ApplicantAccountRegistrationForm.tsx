import { useState, type FormEvent } from 'react'
import { Eye, EyeOff, LockKeyhole, Mail, Phone, UserRound } from 'lucide-react'
import { Button } from '../ui'

export function ApplicantAccountRegistrationForm({ email, onEmailChange, disabled, onSubmit, onBack }: {
  email: string
  onEmailChange: (email: string) => void
  disabled: boolean
  onSubmit: (details: { firstName: string; lastName: string; email: string; phone: string; password: string }) => void
  onBack: () => void
}) {
  const [firstName, setFirstName] = useState('')
  const [lastName, setLastName] = useState('')
  const [phone, setPhone] = useState('')
  const [password, setPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showPasswords, setShowPasswords] = useState(false)
  const [passwordError, setPasswordError] = useState('')
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (password !== confirmPassword) {
      setPasswordError('The passwords do not match.')
      return
    }
    setPasswordError('')
    onSubmit({ firstName: firstName.trim(), lastName: lastName.trim(), email: email.trim(), phone: phone.trim(), password })
  }

  return <form className="login-form applicant-account-form applicant-account-registration-form" onSubmit={submit}>
    <label>First name
      <span className="login-input"><UserRound size={16} aria-hidden="true" />
        <input autoComplete="given-name" placeholder="e.g. Amina" value={firstName} onChange={(event) => setFirstName(event.target.value)} required maxLength={80} disabled={disabled} />
      </span>
    </label>
    <label>Last name
      <span className="login-input"><UserRound size={16} aria-hidden="true" />
        <input autoComplete="family-name" placeholder="e.g. Nandutu" value={lastName} onChange={(event) => setLastName(event.target.value)} required maxLength={80} disabled={disabled} />
      </span>
    </label>
    <label>Email address
      <span className="login-input"><Mail size={16} aria-hidden="true" />
        <input type="email" autoComplete="email" placeholder="name@example.com" value={email} onChange={(event) => onEmailChange(event.target.value)} required maxLength={180} disabled={disabled} />
      </span>
    </label>
    <label>Phone number
      <span className="login-input"><Phone size={16} aria-hidden="true" />
        <input type="tel" autoComplete="tel" inputMode="tel" placeholder="+256700123456" value={phone} onChange={(event) => setPhone(event.target.value)} required pattern="[+][1-9][0-9]{7,14}" title="Enter your number in international format, for example +256700123456." maxLength={16} aria-describedby="applicant-phone-help" disabled={disabled} />
      </span>
      <small id="applicant-phone-help">Include your country code in international format for SMS verification.</small>
    </label>
    <label className="applicant-account-wide">Password
      <span className="login-input"><LockKeyhole size={16} aria-hidden="true" />
        <input type={showPasswords ? 'text' : 'password'} autoComplete="new-password" placeholder="At least 12 characters" value={password} onChange={(event) => { setPassword(event.target.value); setPasswordError('') }} required minLength={12} maxLength={128} aria-describedby="applicant-password-help" disabled={disabled} />
        <button type="button" aria-label={showPasswords ? 'Hide passwords' : 'Show passwords'} onClick={() => setShowPasswords((value) => !value)} disabled={disabled}>
          {showPasswords ? <EyeOff size={16} /> : <Eye size={16} />}
        </button>
      </span>
      <small id="applicant-password-help">Use 12–128 characters. You’ll need this password to sign in.</small>
    </label>
    <label className="applicant-account-wide">Confirm password
      <span className="login-input"><LockKeyhole size={16} aria-hidden="true" />
        <input type={showPasswords ? 'text' : 'password'} autoComplete="new-password" placeholder="Enter the same password again" value={confirmPassword} onChange={(event) => { setConfirmPassword(event.target.value); setPasswordError('') }} required minLength={12} maxLength={128} disabled={disabled} />
      </span>
    </label>
    {passwordError && <p className="applicant-account-field-error applicant-account-wide" role="alert">{passwordError}</p>}
    <div className="applicant-account-actions applicant-account-registration-actions applicant-account-wide">
      <Button type="submit" disabled={disabled}>{disabled ? 'Creating account…' : 'Create account'}</Button>
      <button type="button" className="applicant-account-link" onClick={onBack} disabled={disabled}>Already have an account? Sign in</button>
    </div>
  </form>
}
