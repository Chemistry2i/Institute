import { useState, type FormEvent } from 'react'
import { Plus, Search, ShieldCheck } from 'lucide-react'
import type { ApiApplication } from '../../admissions-api'
import { Badge, Button, Card, EmptyNotice, Skeleton } from '../ui'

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

  return <>
    <section className="applicant-account-welcome" aria-labelledby="applicant-account-welcome-title">
      <div className="applicant-account-welcome-copy">
        <span className="applicant-account-welcome-avatar" aria-hidden="true">{account?.firstName.charAt(0) ?? 'A'}</span>
        <div><div className="eyebrow">Applicant dashboard</div><h3 id="applicant-account-welcome-title">Welcome back, {account?.firstName ?? 'applicant'}</h3>
          <p>Track your application progress, fee payments, documents and admission updates here.</p>
          <small>{account?.email}</small>
        </div>
      </div>
      <span className="applicant-account-verified"><ShieldCheck size={15} />Verified account</span>
    </section>
    {error && <p className="modal-info" role="alert">{error}</p>}
    <div className="applicant-account-dashboard-actions">
      <Button type="button" onClick={onNewApplication}><Plus size={14} />Start a new application</Button>
      <Button type="button" variant="outline" onClick={onLegacyTracking}><Search size={14} />Track an older application</Button>
    </div>
    <section className="applicant-account-applications"><h3>Your applications</h3>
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
            <span>
              <strong>{application.reference}</strong>
              <small>{application.programmeChoices[0]?.name ?? 'Programme not selected'} · {application.intake}</small>
              <small>{application.applicationFeeAmount > 0
                ? `Application fee ${application.applicationFeeVerified ? 'paid' : 'pending'} · ${formatApplicationFee(application.applicationFeeAmount, application.applicationFeeCurrency)}`
                : 'No application fee due'}</small>
              {application.documents.some((document) => document.required) && <small>
                Required documents: {application.documents.filter((document) => document.required && document.fileName).length}/{application.documents.filter((document) => document.required).length} uploaded
              </small>}
            </span>
            <Badge>{stageLabels[application.stage] ?? application.stage}</Badge>
          </button>
        ))}
    </section>
    <form className="applicant-account-claim" onSubmit={submitClaim}>
      <div><h3>Link an existing application</h3><p>Use the reference and private token already issued for your older application. The verified email and phone must match.</p></div>
      <label>Application reference<input value={reference} onChange={(event) => setReference(event.target.value)} required /></label>
      <label>Existing private access token<input type="password" autoComplete="off" value={legacyToken} onChange={(event) => setLegacyToken(event.target.value)} required /></label>
      <Button type="submit" disabled={working}>Link application</Button>
    </form>
  </>
}
