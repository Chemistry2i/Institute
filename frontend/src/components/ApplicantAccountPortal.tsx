import { useCallback, useEffect, useRef, useState } from 'react'
import { createPortal } from 'react-dom'
import { ChevronDown, LogOut, Menu } from 'lucide-react'
import { AnimatePresence, motion } from 'framer-motion'
import toast from 'react-hot-toast'
import Swal from 'sweetalert2'
import { confirmAction, promptInput } from '../lib/alerts'
import { admissionsApi, applicantTokenKey, type ApiApplication } from '../admissions-api'
import { ApplicantAccountAuth } from './applicant-portal/ApplicantAccountAuth'
import { ApplicantAdmissionsLanding } from './applicant-portal/ApplicantAdmissionsLanding'
import { ApplicantApplicationsDashboard } from './applicant-portal/ApplicantApplicationsDashboard'
import { ApplicantPortalSidebar } from './applicant-portal/ApplicantPortalSidebar'
import { OnlineApplicationPage } from './AdmissionsWorkflow'

export const applicantAccountTokenKey = 'tims-applicant-account-token'

type ApplicantAccount = { id: string; firstName: string; lastName: string; email: string; phone: string }
type ApplicantWorkspace = { kind: 'new-application' } | { kind: 'application'; reference: string }

export function ApplicantAccountPortal() {
  const [sessionToken, setSessionToken] = useState(() => sessionStorage.getItem(applicantAccountTokenKey) ?? '')
  const [account, setAccount] = useState<ApplicantAccount | null>(null)
  const [applications, setApplications] = useState<ApiApplication[]>([])
  const [accountError, setAccountError] = useState('')
  const [loading, setLoading] = useState(false)
  const [working, setWorking] = useState(false)
  const [workspace, setWorkspace] = useState<ApplicantWorkspace | null>(null)
  const [legacyTracking, setLegacyTracking] = useState(false)
  const [authView, setAuthView] = useState<'landing' | 'login' | 'register'>('landing')
  const [mobileNavigationOpen, setMobileNavigationOpen] = useState(false)
  const [profileMenuOpen, setProfileMenuOpen] = useState(false)
  const profileMenuRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!mobileNavigationOpen) return
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setMobileNavigationOpen(false)
    }
    document.addEventListener('keydown', closeOnEscape)
    return () => document.removeEventListener('keydown', closeOnEscape)
  }, [mobileNavigationOpen])

  const refreshApplications = useCallback(async (token: string) => {
    const [current, rows] = await Promise.all([
      admissionsApi.getApplicantAccount(token),
      admissionsApi.applicantAccountApplications(token),
    ])
    setAccount(current)
    setApplications(rows)
  }, [])

  useEffect(() => {
    if (!sessionToken) return
    let active = true
    setLoading(true)
    Promise.all([
      admissionsApi.getApplicantAccount(sessionToken),
      admissionsApi.applicantAccountApplications(sessionToken),
    ]).then(([current, rows]) => {
      if (active) {
        setAccount(current)
        setApplications(rows)
      }
    }).catch((error: unknown) => {
      if (!active) return
      sessionStorage.removeItem(applicantAccountTokenKey)
      sessionStorage.removeItem(applicantTokenKey)
      setSessionToken('')
      setAccount(null)
      setAccountError(error instanceof Error ? error.message : 'Your applicant session could not be restored.')
    }).finally(() => {
      if (active) setLoading(false)
    })
    const params = new URLSearchParams(window.location.search)
    const callbackReference = sessionStorage.getItem('tims-applicant-reference') ?? ''
    if ((params.has('transaction_id') || params.has('tx_ref')) && callbackReference) {
      setWorkspace({ kind: 'application', reference: callbackReference })
    }
    return () => { active = false }
  }, [refreshApplications, sessionToken])

  const handleAuthenticated = (session: Awaited<ReturnType<typeof admissionsApi.loginApplicantAccount>>) => {
    sessionStorage.setItem(applicantAccountTokenKey, session.sessionToken)
    sessionStorage.setItem(applicantTokenKey, session.sessionToken)
    setAccount(session.account)
    setAccountError('')
    setSessionToken(session.sessionToken)
    toast.success('Signed in successfully.')
  }

  const handleSignOut = async () => {
    const fullName = account ? `${account.firstName} ${account.lastName}`.trim() : 'your applicant account'
    const confirmation = await Swal.fire({
      title: 'Log out of TIMS?',
      text: `You are signed in as ${fullName}.`,
      icon: 'warning',
      showCancelButton: true,
      confirmButtonText: 'Log out',
      cancelButtonText: 'Stay signed in',
      confirmButtonColor: '#b91c1c',
      reverseButtons: true,
      focusCancel: true,
    })
    if (!confirmation.isConfirmed) return

    setWorking(true)
    try {
      await admissionsApi.logoutApplicantAccount(sessionToken)
      toast.success('You have been logged out successfully.')
    } catch (error) {
      const message = error instanceof Error ? error.message : 'The session could not be revoked on the server.'
      toast.error(`Signed out on this device, but ${message}`)
    } finally {
      sessionStorage.removeItem(applicantAccountTokenKey)
      sessionStorage.removeItem(applicantTokenKey)
      setSessionToken('')
      setAccount(null)
      setApplications([])
      setWorkspace(null)
      setWorking(false)
    }
  }

  const handleClaim = async (reference: string, token: string): Promise<boolean> => {
    setWorking(true)
    setAccountError('')
    try {
      await admissionsApi.claimApplicantAccountApplication(sessionToken, reference, token)
      await refreshApplications(sessionToken)
      toast.success('Existing application linked to your verified account.')
      return true
    } catch (error) {
      const message = error instanceof Error ? error.message : 'The existing application could not be linked.'
      setAccountError(message)
      return false
    } finally {
      setWorking(false)
    }
  }

  const handleWithdraw = async (reference: string) => {
    setWorking(true)
    setAccountError('')
    try {
      const application = applications.find((item) => item.reference === reference)
      if (application?.recordId) await admissionsApi.withdrawApplication(application.recordId, 'Applicant cancelled')
      toast.success('Application cancelled.')
      await refreshApplications(sessionToken)
    } catch (error) {
      const message = error instanceof Error ? error.message : 'The application could not be cancelled.'
      setAccountError(message)
    } finally {
      setWorking(false)
    }
  }

  const handleWithdraw = async (reference: string) => {
    const ok = await confirmAction({
      title: `Cancel application ${reference}?`,
      text: 'This will withdraw your application before an offer is issued. You can still start a new application later.',
      confirmText: 'Withdraw application',
      tone: 'danger',
    })
    if (!ok) return
    const reason = await promptInput({
      title: 'Reason for withdrawal (optional)',
      label: 'Let Admissions know why you are withdrawing',
      placeholder: 'e.g. Change of plans or applied to another intake',
      confirmText: 'Confirm withdrawal',
      tone: 'warning',
      multiline: true,
    })
    if (reason === null) return
    setWorking(true)
    setAccountError('')
    try {
      await admissionsApi.withdrawApplicantApplication(reference, sessionToken, reason || undefined)
      await refreshApplications(sessionToken)
      toast.success(`Application ${reference} withdrawn.`)
    } catch (error) {
      const message = error instanceof Error ? error.message : 'The application could not be withdrawn.'
      toast.error(message)
      setAccountError(message)
    } finally {
      setWorking(false)
    }
  }

  const returnToDashboard = () => {
    setWorkspace(null)
    setLegacyTracking(false)
    if (sessionToken) void refreshApplications(sessionToken).catch((error: unknown) => {
      setAccountError(error instanceof Error ? error.message : 'Applications could not be refreshed.')
    })
  }

  const activeView = legacyTracking ? 'legacy-tracking' : workspace?.kind ?? 'dashboard'
  const headerActionSlot = document.getElementById('applicant-header-actions')
  const applicantName = account ? `${account.firstName} ${account.lastName}`.trim() : 'Applicant'
  const applicantInitials = account ? `${account.firstName.charAt(0)}${account.lastName.charAt(0)}`.toUpperCase() || 'AP' : 'AP'

  useEffect(() => {
    if (!profileMenuOpen) return
    const closeOnOutsideClick = (event: PointerEvent) => {
      if (profileMenuRef.current && !profileMenuRef.current.contains(event.target as Node)) setProfileMenuOpen(false)
    }
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setProfileMenuOpen(false)
    }
    document.addEventListener('pointerdown', closeOnOutsideClick)
    document.addEventListener('keydown', closeOnEscape)
    return () => {
      document.removeEventListener('pointerdown', closeOnOutsideClick)
      document.removeEventListener('keydown', closeOnEscape)
    }
  }, [profileMenuOpen])

  const showSidebar = Boolean(account && !workspace && !legacyTracking)

  return <>
    {account && headerActionSlot && createPortal(
      <div className="header-profile" ref={profileMenuRef}>
        <button className="header-user" type="button" aria-label="Open applicant profile menu" aria-expanded={profileMenuOpen} onClick={() => setProfileMenuOpen((value) => !value)}>
          <span className="mini-avatar">{applicantInitials}</span>
          <span className="header-profile-name">{applicantName}</span>
          <ChevronDown size={14} />
        </button>
        <AnimatePresence>
          {profileMenuOpen && (
            <motion.div className="header-profile-menu" aria-label="Account options" initial={{ opacity: 0, y: -6, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: -4, scale: 0.98 }} transition={{ duration: 0.14, ease: 'easeOut' }}>
              <div className="header-profile-summary">
                <span className="header-profile-avatar">{applicantInitials}</span>
                <span><strong>{applicantName}</strong><small>{account.email}</small><em>Applicant</em></span>
              </div>
              <div className="header-profile-divider" />
              <button type="button" className="header-profile-logout" disabled={working} onClick={() => { setProfileMenuOpen(false); void handleSignOut() }}>
                <LogOut size={15} />Log out
              </button>
            </motion.div>
          )}
        </AnimatePresence>
      </div>,
      headerActionSlot,
    )}
    <div className={`applicant-portal-layout${showSidebar ? '' : ' applicant-portal-layout-auth'}`}>
    {showSidebar && <button type="button" className="applicant-portal-mobile-toggle" aria-label="Open applicant navigation"
      aria-expanded={mobileNavigationOpen} onClick={() => setMobileNavigationOpen(true)}>
      <Menu size={20} />
    </button>}
    {showSidebar && mobileNavigationOpen && <button type="button" className="applicant-portal-mobile-backdrop"
      aria-label="Close applicant navigation" onClick={() => setMobileNavigationOpen(false)} />}
    {showSidebar && account && <ApplicantPortalSidebar account={account} activeView={activeView} working={working}
      mobileOpen={mobileNavigationOpen} onClose={() => setMobileNavigationOpen(false)}
      onDashboard={returnToDashboard}
      onNewApplication={() => { setLegacyTracking(false); setWorkspace({ kind: 'new-application' }) }}
      onLegacyTracking={() => { setWorkspace(null); setLegacyTracking(true) }}
      onSignOut={() => void handleSignOut()} />}
    <main className="applicant-portal-main">
      {legacyTracking
        ? <OnlineApplicationPage legacyTrackingOnly onBack={() => setLegacyTracking(false)} />
        : sessionToken && workspace
          ? <OnlineApplicationPage accountToken={sessionToken}
            initialReference={workspace.kind === 'application' ? workspace.reference : undefined}
            onBack={returnToDashboard} />
          : !sessionToken
            ? authView === 'landing'
              ? <ApplicantAdmissionsLanding
                  onLogin={() => setAuthView('login')}
                  onRegister={() => setAuthView('register')}
                  onTrackApplication={() => setLegacyTracking(true)}
                />
              : <ApplicantAccountAuth
                  key={authView}
                  initialMode={authView}
                  onBackToLanding={() => setAuthView('landing')}
                  onAuthenticated={handleAuthenticated}
                  onLegacyTracking={() => setLegacyTracking(true)}
                  sessionError={accountError}
                  onClearSessionError={() => setAccountError('')}
                />
            : <ApplicantApplicationsDashboard account={account} applications={applications} sessionToken={sessionToken} loading={loading}
              working={working} error={accountError} stageLabels={{
                PENDING_PAYMENT: 'Pending payment', SUBMITTED: 'Submitted', SCREENING: 'Screening',
                FACULTY_REVIEW: 'Faculty review', APPROVED: 'Approved', DOCUMENTS_PENDING: 'Documents pending',
                OFFER_ISSUED: 'Offer issued', ACCEPTED: 'Accepted', WAITLISTED: 'Waitlisted',
                DECLINED: 'Declined', REJECTED: 'Rejected', WITHDRAWN: 'Withdrawn', EXPIRED: 'Expired', ENROLLED: 'Enrolled',
              }}
              onOpen={(reference) => setWorkspace({ kind: 'application', reference })}
              onNewApplication={() => setWorkspace({ kind: 'new-application' })}
              onLegacyTracking={() => setLegacyTracking(true)}
              onClaim={handleClaim}
              onWithdraw={handleWithdraw}
              onRefresh={() => { if (sessionToken) void refreshApplications(sessionToken) }} />}
    </main>
    </div>
  </>
}
