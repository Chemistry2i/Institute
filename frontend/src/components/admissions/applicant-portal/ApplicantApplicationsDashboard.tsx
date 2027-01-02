import { useEffect, useState, type FormEvent } from 'react'
import { Bell, CheckCircle2, Clock3, ClipboardList, Copy, CreditCard, ExternalLink, Eye, Plus, Search, ShieldCheck, XCircle } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiApplication } from '../../../admissions-api'
import { Badge, Button, Card, EmptyNotice, KpiCard, Skeleton } from '../../shared/ui'
import { ApplicantApplicationOverviewModal } from './ApplicantApplicationOverviewModal'
import { ApplicantDraftBanner, clearSavedApplicantDraft, loadSavedApplicantDraft } from './ApplicantDraftBanner'
import { ApplicantNotificationsDrawer } from './ApplicantNotificationsDrawer'

const formatApplicationFee = (amount: number, currency: string) =>
  `${currency} ${new Intl.NumberFormat('en-UG', { maximumFractionDigits: 2 }).format(amount)}`

async function copyReference(reference: string) {
  try {
    await navigator.clipboard.writeText(reference)
    toast.success('Application reference copied.')
  } catch {
    toast.error('Could not copy the application reference.')
  }
}

const PIPELINE_STEPS = [
  'PENDING_PAYMENT',
  'SUBMITTED',
  'SCREENING',
  'FACULTY_REVIEW',
  'APPROVED',
  'OFFER_ISSUED',
  'ACCEPTED',
  'ENROLLED',
]

function stageProgressPercent(stage: string): { pct: number; step: number; note?: string } {
  if (stage === 'DOCUMENTS_PENDING') return { pct: 38, step: 3, note: 'Documents pending' }
  if (stage === 'WAITLISTED') return { pct: 63, step: 5, note: 'Waitlisted' }
  if (stage === 'DECLINED') return { pct: 75, step: 6, note: 'Offer declined' }
  if (stage === 'REJECTED') return { pct: 50, step: 4, note: 'Not approved' }
  if (stage === 'WITHDRAWN') return { pct: 100, step: 0, note: 'Withdrawn' }
  if (stage === 'EXPIRED') return { pct: 100, step: 0, note: 'Expired' }
  const idx = PIPELINE_STEPS.indexOf(stage)
  const step = idx >= 0 ? idx + 1 : 1
  return { pct: Math.round((step / PIPELINE_STEPS.length) * 100), step }
}

function stageBadgeTone(stage: string): 'success' | 'warning' | 'danger' | 'neutral' {
  if (['OFFER_ISSUED', 'ACCEPTED', 'ENROLLED', 'APPROVED'].includes(stage)) return 'success'
  if (['PENDING_PAYMENT', 'DOCUMENTS_PENDING', 'WAITLISTED'].includes(stage)) return 'warning'
  if (['REJECTED', 'DECLINED', 'WITHDRAWN', 'EXPIRED'].includes(stage)) return 'danger'
  return 'neutral'
}

export function ApplicantApplicationsDashboard({
  account,
  applications,
  sessionToken,
  loading,
  working,
  error,
  stageLabels,
  onOpen,
  onNewApplication,
  onLegacyTracking,
  onClaim,
  onWithdraw,
  onRefresh,
}: {
  account: { firstName: string; email: string } | null
  applications: ApiApplication[]
  sessionToken: string
  loading: boolean
  working: boolean
  error: string
  stageLabels: Record<string, string>
  onOpen: (reference: string) => void
  onNewApplication: () => void
  onLegacyTracking: () => void
  onClaim: (reference: string, token: string) => Promise<boolean>
  onWithdraw: (reference: string) => Promise<void>
  onRefresh: () => void
}) {
  const [reference, setReference] = useState('')
  const [detailApp, setDetailApp] = useState<ApiApplication | null>(null)
  const [updatesOpen, setUpdatesOpen] = useState(false)
  const [savedDraft, setSavedDraft] = useState<ReturnType<typeof loadSavedApplicantDraft>>(null)

  useEffect(() => {
    setSavedDraft(loadSavedApplicantDraft())
  }, [])

  useEffect(() => {
    if (!sessionToken) return
    let active = true
    void admissionsApi.getApplicantDraft(sessionToken)
      .then((serverDraft) => {
        if (!active || !serverDraft) return
        let payload: Record<string, unknown> = {}
        try {
          const parsed = JSON.parse(serverDraft.payloadJson) as Record<string, unknown>
          if (parsed && typeof parsed === 'object') payload = parsed
        } catch {
          payload = {}
        }
        setSavedDraft({
          savedAt: serverDraft.updatedAt,
          intake: serverDraft.intake ?? undefined,
          programmeName: serverDraft.programmeName ?? undefined,
          step: serverDraft.currentStep,
          payload,
        })
      })
      .catch(() => {
        // Keep local draft fallback if server draft endpoint returns 204/unavailable.
      })
    return () => { active = false }
  }, [sessionToken])

  const submitClaim = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    void onClaim(reference.trim(), '').then((claimed) => {
      if (claimed) setReference('')
    })
  }

  const pendingPaymentCount = applications.filter((application) =>
    application.applicationFeeAmount > 0 && !application.applicationFeeVerified && application.stage !== 'WITHDRAWN',
  ).length
  const inReviewCount = applications.filter((application) =>
    ['SUBMITTED', 'SCREENING', 'FACULTY_REVIEW', 'DOCUMENTS_PENDING'].includes(application.stage),
  ).length
  const decisionCount = applications.filter((application) =>
    ['APPROVED', 'OFFER_ISSUED', 'ACCEPTED', 'WAITLISTED', 'DECLINED', 'REJECTED', 'ENROLLED'].includes(application.stage),
  ).length
  const totalUpdates = applications.reduce((sum, app) => sum + app.history.length, 0)

  const activeDetail = detailApp
    ? applications.find((app) => app.id === detailApp.id) ?? detailApp
    : null

  return <>
    <section className="page-intro page-intro-dashboard applicant-account-welcome" aria-labelledby="applicant-account-welcome-title">
      <div className="applicant-account-welcome-copy">
        <div>
          <div className="eyebrow">Applicant dashboard</div>
          <h1 id="applicant-account-welcome-title">Welcome back, {account?.firstName ?? 'applicant'}</h1>
          <p>Track your applications, fee status, screening outcomes, and offers in one clean workspace.</p>
          <small>{account?.email}</small>
        </div>
      </div>
      <div className="applicant-account-welcome-actions">
        <span className="applicant-account-verified"><ShieldCheck size={15} />Verified account</span>
      </div>
    </section>

    <div className="applicant-quick-actions-bar ui-card" role="region" aria-label="Applicant quick actions">
      <div className="applicant-quick-actions-copy">
        <strong>Quick actions</strong>
        <small>Start a new application, track a reference, or check your latest updates.</small>
      </div>
      <div className="applicant-account-dashboard-actions">
        <Button type="button" onClick={onNewApplication}><Plus size={14} />New application</Button>
        <Button type="button" variant="outline" onClick={onLegacyTracking}><Search size={14} />Track reference</Button>
        <Button type="button" variant="outline" onClick={() => setUpdatesOpen(true)}>
          <Bell size={14} />Updates{totalUpdates > 0 ? ` (${Math.min(totalUpdates, 99)})` : ''}
        </Button>
      </div>
    </div>

    {error && <p className="modal-info" role="alert">{error}</p>}

    {savedDraft && (
      <ApplicantDraftBanner
        draft={savedDraft}
        onResume={onNewApplication}
        onDiscard={() => {
          clearSavedApplicantDraft()
          setSavedDraft(null)
          if (sessionToken) {
            void admissionsApi.deleteApplicantDraft(sessionToken).catch(() => undefined)
          }
          toast.success('Saved draft discarded.')
        }}
      />
    )}

    <section className="stats-grid applicant-account-stats" aria-label="Application summary">
      <KpiCard label="Total applications" value={String(applications.length)}
        detail="Linked to your account" tone="blue" icon={ClipboardList} />
      <KpiCard label="Payment pending" value={String(pendingPaymentCount)}
        detail="Awaiting fee confirmation" tone="amber" icon={CreditCard} />
      <KpiCard label="In review" value={String(inReviewCount)}
        detail="Being assessed by Admissions" tone="purple" icon={Clock3} />
      <KpiCard label="Offers & decisions" value={String(decisionCount)}
        detail="With a decision or offer" tone="teal" icon={CheckCircle2} />
    </section>

    <section className="applicant-account-applications ui-card">
      <div className="applicant-account-section-heading">
        <div>
          <h2>Your applications</h2>
          <p>Use Details for screening status, pipeline gates, appeals, and deferments — or open the full workspace.</p>
        </div>
      </div>

      {loading ? (
        <div className="applicant-account-application-skeleton-list" role="status" aria-label="Loading your applications" aria-busy="true">
          {Array.from({ length: 2 }, (_, index) => (
            <Card className="applicant-account-application-skeleton" key={index} aria-hidden="true">
              <div className="applicant-account-application-skeleton-copy">
                <Skeleton className="applicant-account-skeleton-reference" />
                <Skeleton className="applicant-account-skeleton-line" />
                <Skeleton className="applicant-account-skeleton-line applicant-account-skeleton-line-short" />
              </div>
              <Skeleton className="applicant-account-skeleton-badge" />
            </Card>
          ))}
        </div>
      ) : applications.length === 0 ? (
        <EmptyNotice>No applications are linked to this account yet. Start your first application above.</EmptyNotice>
      ) : (
        applications.map((application) => {
          const progress = stageProgressPercent(application.stage)
          const canWithdraw = ['PENDING_PAYMENT', 'SUBMITTED', 'SCREENING', 'DOCUMENTS_PENDING', 'FACULTY_REVIEW', 'WAITLISTED'].includes(application.stage)
          const requiredDocs = application.documents.filter((document) => document.required)
          const uploadedDocs = requiredDocs.filter((document) => document.fileName).length

          return (
            <div
              role="button"
              tabIndex={0}
              className="applicant-account-application"
              key={application.id}
              onClick={() => onOpen(application.reference)}
              onKeyDown={(event) => {
                if (event.key === 'Enter' || event.key === ' ') {
                  event.preventDefault()
                  onOpen(application.reference)
                }
              }}
            >
              <span className="applicant-account-application-copy" style={{ width: '100%' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
                  <strong>
                    <span className="copyable-id">
                      <span>{application.reference}</span>
                      <button
                        type="button"
                        className="copyable-id-btn"
                        title={`Copy ${application.reference}`}
                        aria-label={`Copy ${application.reference}`}
                        onClick={(event) => { event.stopPropagation(); void copyReference(application.reference) }}
                      >
                        <Copy size={12} />
                      </button>
                    </span>
                  </strong>
                  <Badge tone={stageBadgeTone(application.stage)}>
                    {stageLabels[application.stage] ?? application.stage.replace(/_/g, ' ')}
                  </Badge>
                </div>

                <small>
                  {application.programmeChoices[0]?.name ?? 'Programme not selected'}
                  {application.programmeChoices.length > 1 ? ` (+${application.programmeChoices.length - 1} more choice${application.programmeChoices.length > 2 ? 's' : ''})` : ''}
                  {' · '}
                  {application.intake}
                </small>

                <div style={{ display: 'flex', gap: 14, flexWrap: 'wrap', fontSize: 12, color: 'var(--text-muted, #64748b)' }}>
                  <span>
                    {application.applicationFeeAmount > 0
                      ? `Fee ${application.applicationFeeVerified ? 'paid' : 'pending'} · ${formatApplicationFee(application.applicationFeeAmount, application.applicationFeeCurrency)}`
                      : 'No application fee due'}
                  </span>
                  {requiredDocs.length > 0 && (
                    <span>Documents: {uploadedDocs}/{requiredDocs.length} uploaded</span>
                  )}
                </div>

                <span className="applicant-stage-progress" aria-label={`Progress: ${progress.pct}%`}>
                  <span className="applicant-stage-progress-head">
                    <span>
                      {progress.note
                        ? <b>{progress.note}</b>
                        : <>Step {progress.step} of {PIPELINE_STEPS.length}</>}
                    </span>
                    <span>{progress.pct}%</span>
                  </span>
                  <span className="applicant-stage-progress-track">
                    <span style={{ width: `${progress.pct}%` }} />
                  </span>
                </span>
              </span>

              <span className="applicant-account-application-action" style={{ display: 'flex', alignItems: 'center', gap: 6, flexShrink: 0 }}>
                <Button
                  type="button"
                  size="sm"
                  variant="outline"
                  onClick={(event) => {
                    event.stopPropagation()
                    setDetailApp(application)
                  }}
                >
                  <Eye size={14} /> Details
                </Button>
                {canWithdraw && (
                  <Button
                    type="button"
                    size="sm"
                    variant="ghost"
                    disabled={working}
                    onClick={(event) => {
                      event.stopPropagation()
                      void onWithdraw(application.reference)
                    }}
                  >
                    <XCircle size={14} /> Cancel
                  </Button>
                )}
                <ExternalLink size={15} aria-hidden="true" />
              </span>
            </div>
          )
        })
      )}
    </section>

    <form className="applicant-account-claim ui-card" onSubmit={submitClaim}>
      <div>
        <div className="applicant-account-section-heading">
          <div>
            <h2>Link an existing application</h2>
            <p>Enter your application reference to link an older application. Your verified email and phone must match.</p>
          </div>
        </div>
      </div>
      <label>
        Application reference
        <input
          value={reference}
          onChange={(event) => setReference(event.target.value)}
          placeholder="e.g. APP-2026-A1B2C3D4E5F6"
          required
        />
      </label>
      <Button type="submit" disabled={working}>Link application</Button>
    </form>

    {activeDetail && (
      <ApplicantApplicationOverviewModal
        application={activeDetail}
        sessionToken={sessionToken}
        stageLabel={stageLabels[activeDetail.stage] ?? activeDetail.stage.replace(/_/g, ' ')}
        onClose={() => setDetailApp(null)}
        onOpenFullWorkspace={() => {
          const ref = activeDetail.reference
          setDetailApp(null)
          onOpen(ref)
        }}
        onWithdraw={() => {
          const ref = activeDetail.reference
          void onWithdraw(ref)
        }}
        onRefresh={onRefresh}
      />
    )}

    {updatesOpen && (
      <ApplicantNotificationsDrawer
        applications={applications}
        stageLabels={stageLabels}
        onClose={() => setUpdatesOpen(false)}
        onOpenApplication={(ref) => onOpen(ref)}
      />
    )}
  </>
}
