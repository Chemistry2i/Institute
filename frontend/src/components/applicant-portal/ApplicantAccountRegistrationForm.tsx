import { useState, type FormEvent } from 'react'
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
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    onSubmit({ firstName: firstName.trim(), lastName: lastName.trim(), email: email.trim(), phone: phone.trim(), password })
  }

  return <form className="applicant-account-form" onSubmit={submit}>
    <label>First name<input autoComplete="given-name" value={firstName} onChange={(event) => setFirstName(event.target.value)} required maxLength={80} /></label>
    <label>Last name<input autoComplete="family-name" value={lastName} onChange={(event) => setLastName(event.target.value)} required maxLength={80} /></label>
    <label>Email address<input type="email" autoComplete="email" value={email} onChange={(event) => onEmailChange(event.target.value)} required maxLength={180} /></label>
    <label>Phone number (international format)<input type="tel" autoComplete="tel" placeholder="+256700123456" value={phone} onChange={(event) => setPhone(event.target.value)} required maxLength={40} /></label>
    <label className="applicant-account-wide">Password<input type="password" autoComplete="new-password" value={password} onChange={(event) => setPassword(event.target.value)} required minLength={12} maxLength={128} /><small>Use at least 12 characters. Your password is stored as a one-way hash.</small></label>
    <div className="applicant-account-actions"><Button type="submit" disabled={disabled}>Create account and send verification codes</Button><button type="button" className="applicant-account-link" onClick={onBack}>Back to sign in</button></div>
  </form>
}
