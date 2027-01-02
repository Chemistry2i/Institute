import { useState, type FormEvent } from 'react'
import { Mail, UserRound } from 'lucide-react'
import { Button } from '../../shared/ui'
import { PhoneNumberInput } from '../../shared/PhoneNumberInput'
import { PasswordField } from './auth-shared'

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
      <PhoneNumberInput value={phone} onChange={setPhone} required disabled={disabled} autoComplete="tel-national" />
      <small id="applicant-phone-help">Choose your country code and enter your personal number.</small>
    </label>
    <PasswordField label="Password" autoComplete="new-password" placeholder="At least 12 characters" value={password}
      onChange={(event) => { setPassword(event.target.value); setPasswordError('') }} required minLength={12} maxLength={128}
      show={showPasswords} onShowChange={setShowPasswords} />
    <PasswordField label="Confirm password" autoComplete="new-password" placeholder="Enter the same password again" value={confirmPassword}
      onChange={(event) => setConfirmPassword(event.target.value)} required minLength={12} maxLength={128} show={showPasswords}
      onShowChange={setShowPasswords} showToggle={false} />
    {passwordError && <p className="applicant-account-field-error applicant-account-wide" role="alert">{passwordError}</p>}
    <div className="applicant-account-actions applicant-account-registration-actions applicant-account-wide">
      <Button type="submit" disabled={disabled}>{disabled ? 'Creating account…' : 'Create account'}</Button>
    </div>
  </form>
}
