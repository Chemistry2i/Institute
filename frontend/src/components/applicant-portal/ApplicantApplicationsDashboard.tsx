import { useState, type FormEvent } from 'react'
import { CheckCircle2, Clock3, ClipboardList, CreditCard, ExternalLink, Plus, Search, ShieldCheck } from 'lucide-react'
import type { ApiApplication } from '../../admissions-api'
import { Badge, Button, Card, EmptyNotice, KpiCard, Skeleton } from '../ui'

const formatApplicationFee = (amount: number, currency: string) =>
  `${currency} ${new Intl.NumberFormat('en-UG', { maximumFractionDigits: 2 }).format(amount)}`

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
  const [legacyToken, setLegacyToken] = useState('')
  const submitClaim = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    void onClaim(reference.trim(), legacyToken.trim()).then((claimed) => {
      if (claimed) {
        setReference('')
        setLegacyToken('')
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
        <div className="applicant-account-dashboard-actions">
          <Button type="button" onClick={onNewApplication}><Plus size={14} />New application</Button>
          <Button type="button" variant="outline" onClick={onLegacyTracking}><Search size={14} />Track older application</Button>
        </div>
      </div>
    </section>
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
        : applications.map((application) => (
          <button type="button" className="applicant-account-application" key={application.id} onClick={() => onOpen(application.reference)}>
            <span className="applicant-account-application-copy">
              <strong>{application.reference}</strong>
              <small>{application.programmeChoices[0]?.name ?? 'Programme not selected'} · {application.intake}</small>
              <small>{application.applicationFeeAmount > 0
                ? `Application fee ${application.applicationFeeVerified ? 'paid' : 'pending'} · ${formatApplicationFee(application.applicationFeeAmount, application.applicationFeeCurrency)}`
                : 'No application fee due'}</small>
              {application.documents.some((document) => document.required) && <small>
                Required documents: {application.documents.filter((document) => document.required && document.fileName).length}/{application.documents.filter((document) => document.required).length} uploaded
              </small>}
            </span>
            <span className="applicant-account-application-action">
              <Badge>{stageLabels[application.stage] ?? application.stage}</Badge>
              <ExternalLink size={16} aria-hidden="true" />
            </span>
          </button>
        ))}
    </section>
    <form className="applicant-account-claim ui-card" onSubmit={submitClaim}>
      <div><div className="applicant-account-section-heading"><div><h2>Link an existing application</h2><p>Use the reference and private token already issued for an older application. Your verified contact details must match.</p></div></div></div>
      <label>Application reference<input value={reference} onChange={(event) => setReference(event.target.value)} required /></label>
      <label>Existing private access token<input type="password" autoComplete="off" value={legacyToken} onChange={(event) => setLegacyToken(event.target.value)} required /></label>
      <Button type="submit" disabled={working}>Link application</Button>
    </form>
  </>
}
