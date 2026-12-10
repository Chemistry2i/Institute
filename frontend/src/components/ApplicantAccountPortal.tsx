import { useCallback, useEffect, useState } from 'react'
import { GraduationCap } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi, applicantTokenKey, type ApiApplication } from '../admissions-api'
import { ApplicantAccountAuth } from './applicant-portal/ApplicantAccountAuth'
import { ApplicantApplicationsDashboard } from './applicant-portal/ApplicantApplicationsDashboard'
import { ApplicantPortalSidebar } from './applicant-portal/ApplicantPortalSidebar'
import { OnlineApplicationPage } from './AdmissionsWorkflow'
import { Card } from './ui'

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
  }

  const handleSignOut = async () => {
    setWorking(true)
    try {
      await admissionsApi.logoutApplicantAccount(sessionToken)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The session could not be revoked on the server.')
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

  const returnToDashboard = () => {
    setWorkspace(null)
    setLegacyTracking(false)
    if (sessionToken) void refreshApplications(sessionToken).catch((error: unknown) => {
      setAccountError(error instanceof Error ? error.message : 'Applications could not be refreshed.')
    })
  }

  const activeView = legacyTracking ? 'legacy-tracking' : workspace?.kind ?? 'dashboard'

  return <div className="applicant-portal-layout">
    <ApplicantPortalSidebar account={account} activeView={activeView} working={working}
      onDashboard={returnToDashboard}
      onNewApplication={() => { setLegacyTracking(false); setWorkspace({ kind: 'new-application' }) }}
      onLegacyTracking={() => { setWorkspace(null); setLegacyTracking(true) }}
      onSignOut={() => void handleSignOut()} />
    <main className="applicant-portal-main">
      {legacyTracking
        ? <OnlineApplicationPage legacyTrackingOnly onBack={() => setLegacyTracking(false)} />
        : sessionToken && workspace
          ? <OnlineApplicationPage accountToken={sessionToken}
            initialReference={workspace.kind === 'application' ? workspace.reference : undefined}
            onBack={returnToDashboard} />
          : <div className="online-application-wrap">
            <Card className="online-application-card applicant-account-card">
            <div className="online-application-brand"><span className="online-application-mark"><GraduationCap size={20} /></span><div>
              <span className="applicant-account-portal-label">{sessionToken ? 'Applicant dashboard' : 'Online admissions application portal'}</span>
              <h2>{sessionToken ? 'Manage your applications' : 'Apply for admission to Peculiar Metropolitan Institute'}</h2>
              <p>{sessionToken
                ? 'Review your application progress, application fees, supporting documents and admission decisions.'
                : 'This is the external application portal for prospective students. Create an applicant account to submit an application, pay any required application fee, upload supporting documents and track admission updates.'}</p>
            </div></div>
              {!sessionToken
                ? <>
                  {accountError && <p className="modal-info" role="alert">{accountError}</p>}
                  <ApplicantAccountAuth onAuthenticated={handleAuthenticated}
                    onLegacyTracking={() => setLegacyTracking(true)} />
                </>
                : <ApplicantApplicationsDashboard account={account} applications={applications} loading={loading}
                  working={working} error={accountError} stageLabels={{
                    PENDING_PAYMENT: 'Pending payment', SUBMITTED: 'Submitted', SCREENING: 'Screening',
                    FACULTY_REVIEW: 'Faculty review', APPROVED: 'Approved', DOCUMENTS_PENDING: 'Documents pending',
                    OFFER_ISSUED: 'Offer issued', ACCEPTED: 'Accepted', WAITLISTED: 'Waitlisted',
                    DECLINED: 'Declined', REJECTED: 'Rejected', ENROLLED: 'Enrolled',
                  }}
                  onOpen={(reference) => setWorkspace({ kind: 'application', reference })}
                  onNewApplication={() => setWorkspace({ kind: 'new-application' })}
                  onLegacyTracking={() => setLegacyTracking(true)} onClaim={handleClaim} />}
            </Card>
          </div>}
    </main>
  </div>
}
