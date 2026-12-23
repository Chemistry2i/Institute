import { useState, type FormEvent } from 'react'
import { CheckCircle2, Clock3, ClipboardList, Copy, CreditCard, ExternalLink, Plus, Search, ShieldCheck } from 'lucide-react'
import toast from 'react-hot-toast'
import type { ApiApplication } from '../../admissions-api'
import { Badge, Button, Card, EmptyNotice, KpiCard, Skeleton } from '../ui'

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

const PIPELINE_STEPS: Array<{ key: string; label: string }> = [
  { key: 'PENDING_PAYMENT', label: 'Payment' },
  { key: 'SUBMITTED', label: 'Submitted' },
  { key: 'SCREENING', label: 'Screening' },
  { key: 'FACULTY_REVIEW', label: 'Faculty review' },
  { key: 'APPROVED', label: 'Approved' },
  { key: 'OFFER_ISSUED', label: 'Offer issued' },
  { key: 'ACCEPTED', label: 'Accepted' },
  { key: 'ENROLLED', label: 'Enrolled' },
]

function stageProgressIndex(stage: string): { index: number; terminalNote?: string } {
  if (stage === 'DOCUMENTS_PENDING') return { index: 2, terminalNote: 'Documents pending' }
  if (stage === 'WAITLISTED') return { index: 4, terminalNote: 'Waitlisted' }
  if (stage === 'DECLINED') return { index: 5, terminalNote: 'Offer declined' }
  if (stage === 'REJECTED') return { index: 3, terminalNote: 'Not approved' }
  const idx = PIPELINE_STEPS.findIndex((step) => step.key === stage)
  return { index: idx >= 0 ? idx : 1 }
}

export function ApplicantApplicationsDashboard({ account, applications, loading, working, error, stageLabels,
  onOpen, onNewApplication, onLegacyTracking, onClaim }: {
  account: { firstName: string; email: string } | null
  applications: ApiApplication[]
  loading: boolean
  working: boolean
  error: string
  stageLabels: Record<string, string>
  onOpen: (reference: string) => void
  onNewApplication: () => void
  onLegacyTracking: () => void
  onClaim: (reference: string, token: string) => Promise<boolean>
}) {
  const [reference, setReference] = useState('')
  const submitClaim = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    void onClaim(reference.trim(), '').then((claimed) => {
      if (claimed) {
        setReference('')
      }
    })
  }

  const pendingPaymentCount = applications.filter((application) =>
    application.applicationFeeAmount > 0 && !application.applicationFeeVerified,
  ).length
  const inReviewCount = applications.filter((application) =>
    ['SUBMITTED', 'SCREENING', 'FACULTY_REVIEW', 'DOCUMENTS_PENDING'].includes(application.stage),
  ).length
  const decisionCount = applications.filter((application) =>
    ['APPROVED', 'OFFER_ISSUED', 'ACCEPTED', 'WAITLISTED', 'DECLINED', 'REJECTED', 'ENROLLED'].includes(application.stage),
  ).length

  return <>
    <section className="page-intro page-intro-dashboard applicant-account-welcome" aria-labelledby="applicant-account-welcome-title">
      <div className="applicant-account-welcome-copy">
        <div><div className="eyebrow">Applicant dashboard</div><h1 id="applicant-account-welcome-title">Welcome back, {account?.firstName ?? 'applicant'}</h1>
          <p>Track your application progress, fee payments, documents and admission updates here.</p>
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
        <small>Start a new application or check the status of an existing reference.</small>
      </div>
      <div className="applicant-account-dashboard-actions">
        <Button type="button" onClick={onNewApplication}><Plus size={14} />New application</Button>
        <Button type="button" variant="outline" onClick={onLegacyTracking}><Search size={14} />Track application</Button>
      </div>
    </div>
    {error && <p className="modal-info" role="alert">{error}</p>}
    <section className="stats-grid applicant-account-stats" aria-label="Application summary">
      <KpiCard label="Total applications" value={String(applications.length)}
        detail="Applications linked to your account" tone="blue" icon={ClipboardList} />
      <KpiCard label="Payment pending" value={String(pendingPaymentCount)}
        detail="Applications awaiting fee confirmation" tone="amber" icon={CreditCard} />
      <KpiCard label="In review" value={String(inReviewCount)}
        detail="Applications being assessed by Admissions" tone="purple" icon={Clock3} />
      <KpiCard label="Offers and decisions" value={String(decisionCount)}
        detail="Applications with a decision or offer" tone="teal" icon={CheckCircle2} />
    </section>
    <section className="applicant-account-applications ui-card">
      <div className="applicant-account-section-heading"><div><h2>Your applications</h2><p>Select an application to view its status, documents, and payment details.</p></div></div>
      {loading ? <div className="applicant-account-application-skeleton-list" role="status" aria-label="Loading your applications" aria-busy="true">
        {Array.from({ length: 2 }, (_, index) => <Card className="applicant-account-application-skeleton" key={index} aria-hidden="true">
          <div className="applicant-account-application-skeleton-copy">
            <Skeleton className="applicant-account-skeleton-reference" />
            <Skeleton className="applicant-account-skeleton-line" />
            <Skeleton className="applicant-account-skeleton-line applicant-account-skeleton-line-short" />
          </div>
          <Skeleton className="applicant-account-skeleton-badge" />
        </Card>)}
      </div> : applications.length === 0
        ? <EmptyNotice>No applications are linked to this account yet.</EmptyNotice>
        : applications.map((application) => {
          const progress = stageProgressIndex(application.stage)
          const pct = Math.round(((progress.index + 1) / PIPELINE_STEPS.length) * 100)
          return (
            <div type="button" role="button" tabIndex={0} className="applicant-account-application" key={application.id} onClick={() => onOpen(application.reference)} onKeyDown={(event) => { if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); onOpen(application.reference) } }}>
              <span className="applicant-account-application-copy" style={{ width: '100%' }}>
                <strong><span className="copyable-id"><span>{application.reference}</span><button type="button" className="copyable-id-btn" title={`Copy ${application.reference}`} aria-label={`Copy ${application.reference}`} onClick={(event) => { event.stopPropagation(); void copyReference(application.reference) }}><Copy size={12} /></button></span></strong>
                <small>{application.programmeChoices[0]?.name ?? 'Programme not selected'} · {application.intake}</small>
                <small>{application.applicationFeeAmount > 0
                  ? `Application fee ${application.applicationFeeVerified ? 'paid' : 'pending'} · ${formatApplicationFee(application.applicationFeeAmount, application.applicationFeeCurrency)}`
                  : 'No application fee due'}</small>
                {application.documents.some((document) => document.required) && <small>
                  Required documents: {application.documents.filter((document) => document.required && document.fileName).length}/{application.documents.filter((document) => document.required).length} uploaded
                </small>}
                <span className="applicant-stage-progress" aria-label={`Application level: ${stageLabels[application.stage] ?? application.stage}`}>
                  <span className="applicant-stage-progress-head">
                    <span>Stage {progress.index + 1} of {PIPELINE_STEPS.length}: <b>{progress.terminalNote ?? (stageLabels[application.stage] ?? application.stage)}</b></span>
                    <span>{pct}%</span>
                  </span>
                  <span className="applicant-stage-progress-track"><span style={{ width: `${pct}%` }} /></span>
                  <span className="applicant-stage-steps">
                    {PIPELINE_STEPS.map((step, idx) => (
                      <span key={step.key} className={`applicant-stage-step${idx < progress.index ? ' is-done' : idx === progress.index ? ' is-current' : ''}`}>
                        {step.label}
                      </span>
                    ))}
                  </span>
                </span>
              </span>
              <span className="applicant-account-application-action">
                <Badge>{stageLabels[application.stage] ?? application.stage}</Badge>
                <ExternalLink size={16} aria-hidden="true" />
              </span>
            </div>
          )
        })}
    </section>
    <form className="applicant-account-claim ui-card" onSubmit={submitClaim}>
      <div><div className="applicant-account-section-heading"><div><h2>Link an existing application</h2><p>Enter your application reference to link an older application. Your verified account email and phone must match.</p></div></div></div>
      <label>Application reference<input value={reference} onChange={(event) => setReference(event.target.value)} placeholder="e.g. APP-2026-A1B2C3D4E5F6" required /></label>
      <Button type="submit" disabled={working}>Link application</Button>
    </form>
  </>
}
