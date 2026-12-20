import { useState } from 'react'
import { ShieldCheck, Zap } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi } from '../../admissions-api'
import { ApplicantAccountLoginForm } from './ApplicantAccountLoginForm'
import { ApplicantAccountRegistrationForm } from './ApplicantAccountRegistrationForm'
import { ApplicantContactVerificationForm } from './ApplicantContactVerificationForm'
import { ApplicantPasswordResetForm } from './ApplicantPasswordResetForm'

const defaultInstitutionLogo = '/institution-logo.svg'
const institutionLogo = import.meta.env.VITE_INSTITUTION_LOGO_URL || defaultInstitutionLogo

type AuthMode = 'login' | 'register' | 'verify' | 'reset'
type ApplicantSession = Awaited<ReturnType<typeof admissionsApi.loginApplicantAccount>>

const authCopy: Record<AuthMode, { title: string; description: string }> = {
  login: { title: 'Sign in to your applicant account', description: 'Continue an application or check your admission progress.' },
  register: { title: 'Create your applicant account', description: 'Use your own email and phone number to get started.' },
  verify: { title: 'Verify a contact detail', description: 'Verify either your email address or phone number to activate sign-in.' },
  reset: { title: 'Reset your password', description: 'We will send a one-time reset code to your registered email address.' },
}

export function ApplicantAccountAuth({
  onAuthenticated,
  onLegacyTracking,
  sessionError = '',
  onClearSessionError,
  initialMode = 'login',
  onBackToLanding,
}: {
  onAuthenticated: (session: ApplicantSession) => void
  onLegacyTracking: () => void
  sessionError?: string
  onClearSessionError: () => void
  initialMode?: 'login' | 'register'
  onBackToLanding?: () => void
}) {
  const [mode, setMode] = useState<AuthMode>(initialMode)
  const [email, setEmail] = useState('')
  const [loginIdentifier, setLoginIdentifier] = useState('')
  const [working, setWorking] = useState(false)
  const [error, setError] = useState('')
  const [verificationStatus, setVerificationStatus] = useState<{ emailVerified: boolean; phoneVerified: boolean } | null>(null)

  const changeMode = (nextMode: AuthMode) => {
    setMode(nextMode)
    setError('')
    onClearSessionError()
  }

  const execute = async (action: () => Promise<unknown>): Promise<boolean> => {
    setWorking(true)
    setError('')
    onClearSessionError()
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

  const login = (identifier: string, password: string) => void execute(async () => {
    onAuthenticated(await admissionsApi.loginApplicantAccount(identifier, password))
  })

  const register = (details: { firstName: string; lastName: string; email: string; phone: string; password: string }) => void execute(async () => {
    await admissionsApi.registerApplicantAccount(details)
    setEmail(details.email)
    setLoginIdentifier(details.email)
    setVerificationStatus({ emailVerified: false, phoneVerified: false })
    changeMode('verify')
    toast.success('If the account can be registered, verification codes have been sent. Verify either email or phone to sign in.')
  })

  const verify = (purpose: 'EMAIL_VERIFICATION' | 'PHONE_VERIFICATION', code: string) => execute(async () => {
    const status = await admissionsApi.verifyApplicantAccount(email.trim(), purpose, code)
    setVerificationStatus(status)
    toast.success(status.message)
    if (status.emailVerified || status.phoneVerified) changeMode('login')
  })

  const resend = (purpose: 'EMAIL_VERIFICATION' | 'PHONE_VERIFICATION') => execute(async () => {
    await admissionsApi.resendApplicantAccountCode(email.trim(), purpose)
    toast.success('If this account needs verification, a code will be sent when the resend limit allows.')
  })

  const requestReset = async (normalizedEmail: string) => {
    await admissionsApi.requestApplicantPasswordReset(normalizedEmail)
    toast.success('If an applicant account exists for this email, a reset code has been sent.')
    return true
  }

  const resetPassword = async (normalizedEmail: string, code: string, password: string) => {
    await admissionsApi.resetApplicantPassword(normalizedEmail, code, password)
    changeMode('login')
    toast.success('Password updated. Sign in with your new password.')
  }

  return <div className="applicant-account-auth">
    <div className="login-layout applicant-account-auth-layout">
      <section className="login-aside">
        <div className="login-aside-eyebrow"><span className="login-aside-dot" /> APPLICANT PORTAL</div>
        <h1>Your future.<br />Starts right here.</h1>
        <p>Create your applicant account, submit programme applications, and follow every admission milestone in one place.</p>
        <div className="login-aside-list">
          <div><span><ShieldCheck size={17} /></span><div><strong>Verified applicant access</strong><small>Protected account with email or phone verification.</small></div></div>
          <div><span><Zap size={17} /></span><div><strong>Live application tracking</strong><small>Follow screening, faculty review, and admission offers.</small></div></div>
        </div>
      </section>
      <section className="login-card applicant-account-auth-card">
        <img className="login-card-logo" src={institutionLogo} alt="Institution logo" onError={(event) => { if (event.currentTarget.src !== new URL(defaultInstitutionLogo, window.location.origin).href) event.currentTarget.src = defaultInstitutionLogo }} />
        <div className="auth-tims-brand"><strong>TIMS</strong><span>Tertiary Institution Management System</span></div>
        <div className="login-card-heading">
          <div><h2>{authCopy[mode].title}</h2><p>{authCopy[mode].description}</p></div>
        </div>
        {(mode === 'login' || mode === 'register') && <div className="student-profile-tabs applicant-account-auth-tabs" role="group" aria-label="Applicant account actions">
          <button type="button" aria-pressed={mode === 'login'} className={mode === 'login' ? 'active' : ''} disabled={working} onClick={() => changeMode('login')}>Sign in</button>
          <button type="button" aria-pressed={mode === 'register'} className={mode === 'register' ? 'active' : ''} disabled={working} onClick={() => changeMode('register')}>Create account</button>
        </div>}
        {(error || sessionError) && <p className="auth-flow-error applicant-account-auth-error" role="alert">{error || sessionError}</p>}
        {mode === 'login' && <ApplicantAccountLoginForm identifier={loginIdentifier} onIdentifierChange={setLoginIdentifier} disabled={working}
          onSubmit={login} onCreateAccount={() => changeMode('register')} onVerify={() => changeMode('verify')}
          onReset={() => changeMode('reset')} onLegacyTracking={onLegacyTracking} />}
        {mode === 'register' && <ApplicantAccountRegistrationForm email={email} onEmailChange={setEmail} disabled={working}
          onSubmit={register} onBack={() => changeMode('login')} />}
        {mode === 'verify' && <ApplicantContactVerificationForm email={email}
          onEmailChange={(value) => { setEmail(value); setVerificationStatus(null) }}
          disabled={working} status={verificationStatus} onVerify={verify} onResend={resend}
          onBack={() => changeMode('login')} />}
        {mode === 'reset' && <ApplicantPasswordResetForm email={email} onEmailChange={setEmail}
          disabled={working} onRequest={(value) => execute(() => requestReset(value))}
          onReset={(value, code, password) => execute(() => resetPassword(value, code, password))}
          onBack={() => changeMode('login')} />}
        {(mode === 'login' || mode === 'register') && <p className="login-demo-note applicant-account-auth-note">
          <ShieldCheck size={15} /><span>Your applicant account is separate from staff sign-in. Verify either your email address or phone number before signing in.</span>
        </p>}
        {onBackToLanding && (
          <button type="button" className="login-link auth-back-link" onClick={onBackToLanding} disabled={working}>
            Back to Admissions Home
          </button>
        )}
      </section>
    </div>
  </div>
}
