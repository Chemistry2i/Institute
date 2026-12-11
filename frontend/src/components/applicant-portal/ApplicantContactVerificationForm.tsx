import { useState, type FormEvent } from 'react'
import { Mail, Phone, ShieldCheck } from 'lucide-react'
import { Badge, Button } from '../ui'

type VerificationPurpose = 'EMAIL_VERIFICATION' | 'PHONE_VERIFICATION'

export function ApplicantContactVerificationForm({ email, onEmailChange, disabled, status, onVerify, onResend, onBack }: {
  email: string
  onEmailChange: (email: string) => void
  disabled: boolean
  status: { emailVerified: boolean; phoneVerified: boolean } | null
  onVerify: (purpose: VerificationPurpose, code: string) => Promise<boolean>
  onResend: (purpose: VerificationPurpose) => Promise<boolean>
  onBack: () => void
}) {
  const [purpose, setPurpose] = useState<VerificationPurpose>('EMAIL_VERIFICATION')
  const [code, setCode] = useState('')
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (await onVerify(purpose, code.trim())) setCode('')
  }
  const changePurpose = (nextPurpose: VerificationPurpose) => {
    setPurpose(nextPurpose)
    setCode('')
  }
  const verified = purpose === 'EMAIL_VERIFICATION' ? status?.emailVerified : status?.phoneVerified

  return <form className="login-form applicant-account-form applicant-account-verification-form" onSubmit={(event) => void submit(event)}>
    <label className="applicant-account-wide">Account email
      <span className="login-input"><Mail size={16} aria-hidden="true" />
        <input type="email" autoComplete="email" placeholder="name@example.com" value={email} onChange={(event) => { onEmailChange(event.target.value); setCode('') }} required disabled={disabled} />
      </span>
    </label>
    {status && <div className="applicant-account-verification-status applicant-account-wide" role="status" aria-live="polite">
      <span>Email <Badge tone={status.emailVerified ? 'success' : 'warning'}>{status.emailVerified ? 'Verified' : 'Not verified'}</Badge></span>
      <span>Phone <Badge tone={status.phoneVerified ? 'success' : 'warning'}>{status.phoneVerified ? 'Verified' : 'Not verified'}</Badge></span>
    </div>}
    <div className="applicant-account-wide">
      <span className="applicant-account-field-label">Choose a contact to verify</span>
      <div className="student-profile-tabs applicant-account-channel-tabs" role="group" aria-label="Choose a contact to verify">
        <button type="button" aria-pressed={purpose === 'EMAIL_VERIFICATION'} className={purpose === 'EMAIL_VERIFICATION' ? 'active' : ''} disabled={disabled || status?.emailVerified} onClick={() => changePurpose('EMAIL_VERIFICATION')}>
          <Mail size={14} />Email {status?.emailVerified && <span>Verified</span>}
        </button>
        <button type="button" aria-pressed={purpose === 'PHONE_VERIFICATION'} className={purpose === 'PHONE_VERIFICATION' ? 'active' : ''} disabled={disabled || status?.phoneVerified} onClick={() => changePurpose('PHONE_VERIFICATION')}>
          <Phone size={14} />Phone (SMS) {status?.phoneVerified && <span>Verified</span>}
        </button>
      </div>
    </div>
    <p className="applicant-account-field-help applicant-account-wide">
      {purpose === 'EMAIL_VERIFICATION'
        ? 'Enter the latest six-digit code sent to this email address.'
        : 'Enter the latest six-digit SMS code sent to the phone number on your account.'}
    </p>
    <label className="applicant-account-wide">Six-digit verification code
      <span className="login-input"><ShieldCheck size={16} aria-hidden="true" />
        <input inputMode="numeric" autoComplete="one-time-code" pattern="[0-9]{6}" placeholder="000000" value={code}
          onChange={(event) => setCode(event.target.value.replace(/\D/g, '').slice(0, 6))} required minLength={6} maxLength={6} disabled={disabled} />
      </span>
    </label>
    <div className="applicant-account-actions applicant-account-verification-actions applicant-account-wide">
      <Button type="submit" disabled={disabled || verified}>{verified ? 'Already verified' : 'Verify contact'}</Button>
      <Button type="button" variant="outline" disabled={disabled || verified} onClick={() => void onResend(purpose)}>Resend code</Button>
      <button type="button" className="applicant-account-link" onClick={onBack} disabled={disabled}>Back to sign in</button>
    </div>
    <p className="applicant-account-field-help applicant-account-wide">Codes expire after 10 minutes. Verify either email or phone to enable sign-in; verifying both is optional.</p>
  </form>
}
