import { useState } from 'react'
import toast from 'react-hot-toast'
import { admissionsApi } from '../../admissions-api'
import { ApplicantAccountLoginForm } from './ApplicantAccountLoginForm'
import { ApplicantAccountRegistrationForm } from './ApplicantAccountRegistrationForm'
import { ApplicantContactVerificationForm } from './ApplicantContactVerificationForm'
import { ApplicantPasswordResetForm } from './ApplicantPasswordResetForm'

type AuthMode = 'login' | 'register' | 'verify' | 'reset'
type ApplicantSession = Awaited<ReturnType<typeof admissionsApi.loginApplicantAccount>>

export function ApplicantAccountAuth({ onAuthenticated, onLegacyTracking }: {
  onAuthenticated: (session: ApplicantSession) => void
  onLegacyTracking: () => void
}) {
  const [mode, setMode] = useState<AuthMode>('login')
  const [email, setEmail] = useState('')
  const [working, setWorking] = useState(false)
  const [error, setError] = useState('')
  const [verificationStatus, setVerificationStatus] = useState<{ emailVerified: boolean; phoneVerified: boolean } | null>(null)

  const execute = async (action: () => Promise<void>): Promise<boolean> => {
    setWorking(true)
    setError('')
    try {
      await action()
      return true
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'The requested account action could not be completed.')
      return false
    } finally {
      setWorking(false)
    }
  }

  const login = (normalizedEmail: string, password: string) => void execute(async () => {
    onAuthenticated(await admissionsApi.loginApplicantAccount(normalizedEmail, password))
  })

  const register = (details: { firstName: string; lastName: string; email: string; phone: string; password: string }) => void execute(async () => {
    await admissionsApi.registerApplicantAccount(details)
    setEmail(details.email)
    setMode('verify')
    setVerificationStatus({ emailVerified: false, phoneVerified: false })
    toast.success('If the account can be registered, email and phone verification codes have been sent.')
  })

  const verify = (purpose: 'EMAIL_VERIFICATION' | 'PHONE_VERIFICATION', code: string) => void execute(async () => {
    const status = await admissionsApi.verifyApplicantAccount(email.trim(), purpose, code)
    setVerificationStatus(status)
    toast.success(status.message)
    if (status.emailVerified && status.phoneVerified) setMode('login')
  })

  const resend = (purpose: 'EMAIL_VERIFICATION' | 'PHONE_VERIFICATION') => void execute(async () => {
    await admissionsApi.resendApplicantAccountCode(email.trim(), purpose)
    toast.success('If this account needs verification, a code will be sent when the resend limit allows.')
  })

  const requestReset = async (normalizedEmail: string) => {
    await admissionsApi.requestApplicantPasswordReset(normalizedEmail)
    toast.success('If an applicant account exists for this email, a reset code has been sent.')
  }

  const resetPassword = async (normalizedEmail: string, code: string, password: string) => {
    await admissionsApi.resetApplicantPassword(normalizedEmail, code, password)
    setMode('login')
    toast.success('Password updated. Sign in with your new password.')
  }

  return <div className="applicant-account-auth">
    <div className="student-profile-tabs" role="group" aria-label="Applicant account actions">
      <button type="button" aria-pressed={mode === 'login'} className={mode === 'login' ? 'active' : ''} onClick={() => { setMode('login'); setError('') }}>Sign in</button>
      <button type="button" aria-pressed={mode === 'register'} className={mode === 'register' ? 'active' : ''} onClick={() => { setMode('register'); setError('') }}>Create account</button>
      {mode !== 'verify' && <button type="button" onClick={() => { setMode('verify'); setError('') }}>Verify contacts</button>}
    </div>
    {error && <p className="modal-info" role="alert">{error}</p>}
    {mode === 'login' && <ApplicantAccountLoginForm email={email} onEmailChange={setEmail} disabled={working}
      onSubmit={login} onCreateAccount={() => setMode('register')} onVerify={() => setMode('verify')}
      onReset={() => setMode('reset')} onLegacyTracking={onLegacyTracking} />}
    {mode === 'register' && <ApplicantAccountRegistrationForm email={email} onEmailChange={setEmail} disabled={working}
      onSubmit={register} onBack={() => setMode('login')} />}
    {mode === 'verify' && <ApplicantContactVerificationForm email={email} onEmailChange={setEmail}
      disabled={working} status={verificationStatus} onVerify={verify} onResend={resend}
      onBack={() => setMode('login')} />}
    {mode === 'reset' && <ApplicantPasswordResetForm email={email} onEmailChange={setEmail}
      disabled={working} onRequest={(value) => execute(() => requestReset(value))}
      onReset={(value, code, password) => execute(() => resetPassword(value, code, password))}
      onBack={() => setMode('login')} />}
    <p className="online-demo-disclaimer">Email and phone must both be verified before an account can sign in. Existing reference/token applications can be linked after verification.</p>
  </div>
}
