import { useEffect, useState, type ChangeEvent, type FormEvent } from 'react'
import {
  AlertCircle,
  Bell,
  CheckCircle2,
  Clock3,
  Copy,
  CreditCard,
  Download,
  ExternalLink,
  FileUp,
  GraduationCap,
  Lock,
  MessageSquarePlus,
  RefreshCw,
  XCircle,
} from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiApplication } from '../../../admissions-api'
import { confirmAction } from '../../../lib/alerts'
import { Badge, Button, Card, ContentSkeleton, EmptyNotice } from '../../shared/ui'
import { ModalShell } from '../../shared/ModuleWorkspace'

type TabKey = 'pipeline' | 'payment' | 'choices' | 'documents' | 'requests' | 'activity'

type EvaluationRow = {
  id: string
  programmeChoiceId: string
  programmeName: string
  eligibilityStatus: string
  eligibilityScore: number | null
  uceStatus: string | null
  uaceStatus: string | null
  essentialsMet: boolean
  aLevelWeight: number | null
  oLevelWeight: number | null
  schemeAdjustment: number | null
  criteriaVersion: number | null
  summaryNote: string | null
  evaluatedAt: string
}

type RequestRow = {
  id: string
  applicationId: string
  reason: string
  status: string
  createdAt: string
}

type PrnCheckoutState = {
  checkoutUrl: string | null
  paymentReference: string | null
  amount: number
  currency: string
  expiresAt: string | null
  alreadyPaid: boolean
}

type Gate = {
  label: string
  status: 'done' | 'current' | 'blocked' | 'pending'
  detail: string
}

function buildPipelineGates(app: ApiApplication): Gate[] {
  const stage = app.stage
  const stageOrder = [
    'PENDING_PAYMENT',
    'SUBMITTED',
    'SCREENING',
    'DOCUMENTS_PENDING',
    'FACULTY_REVIEW',
    'APPROVED',
    'WAITLISTED',
    'OFFER_ISSUED',
    'ACCEPTED',
    'ENROLLED',
  ]
  const atOrPast = (target: string) => {
    const cur = stageOrder.indexOf(stage)
    const tgt = stageOrder.indexOf(target)
    return cur >= 0 && tgt >= 0 && cur >= tgt
  }

  const feeRequired = app.applicationFeeAmount > 0
  const feeDone = !feeRequired || app.applicationFeeVerified
  const docsRequired = app.documents.filter((d) => d.required)
  const docsMissing = docsRequired.filter((d) => !d.fileName).length

  return [
    {
      label: 'Account verified',
      status: 'done',
      detail: 'Applicant email and portal session verified.',
    },
    {
      label: 'Application fee (PRN)',
      status: feeDone ? 'done' : stage === 'PENDING_PAYMENT' ? 'current' : 'blocked',
      detail: feeRequired
        ? feeDone
          ? `Verified (${app.applicationFeeCurrency} ${app.applicationFeeAmount.toLocaleString()}).`
          : `Pending payment of ${app.applicationFeeCurrency} ${app.applicationFeeAmount.toLocaleString()}.`
        : 'No application fee due (skipped automatically).',
    },
    {
      label: 'Submitted',
      status: feeDone && atOrPast('SUBMITTED') ? 'done' : stage === 'PENDING_PAYMENT' ? 'pending' : 'current',
      detail: atOrPast('SUBMITTED')
        ? `Submitted for ${app.intake}.`
        : 'Waiting for application fee confirmation before submission.',
    },
    {
      label: 'Documents & screening',
      status: stage === 'DOCUMENTS_PENDING' || (docsMissing > 0 && atOrPast('SUBMITTED') && !atOrPast('APPROVED'))
        ? 'blocked'
        : atOrPast('FACULTY_REVIEW') || atOrPast('APPROVED')
          ? 'done'
          : stage === 'SCREENING'
            ? 'current'
            : 'pending',
      detail: docsMissing > 0
        ? `${docsMissing} required document${docsMissing === 1 ? '' : 's'} still missing.`
        : app.eligibilityStatus
          ? `Eligibility status: ${app.eligibilityStatus.replace(/_/g, ' ')}.`
          : 'Awaiting screening review.',
    },
    {
      label: 'Ranking & offer',
      status: ['OFFER_ISSUED', 'ACCEPTED', 'ENROLLED'].includes(stage)
        ? 'done'
        : ['REJECTED', 'WITHDRAWN', 'EXPIRED'].includes(stage)
          ? 'blocked'
          : ['APPROVED', 'WAITLISTED'].includes(stage)
            ? 'current'
            : 'pending',
      detail: stage === 'OFFER_ISSUED'
        ? `Offer issued${app.offerExpiresOn ? ` · respond by ${app.offerExpiresOn}` : ''}.`
        : stage === 'WAITLISTED'
          ? 'Placed on waitlist pending seat availability.'
          : stage === 'REJECTED'
            ? 'Application was not approved.'
            : stage === 'WITHDRAWN'
              ? 'Application was withdrawn.'
              : stage === 'APPROVED'
                ? 'Approved and awaiting formal offer issuance.'
                : 'Completed once screening and merit ranking finish.',
    },
    {
      label: 'Offer acceptance',
      status: ['ACCEPTED', 'ENROLLED'].includes(stage)
        ? 'done'
        : stage === 'DECLINED'
          ? 'blocked'
          : stage === 'OFFER_ISSUED'
            ? 'current'
            : 'pending',
      detail: ['ACCEPTED', 'ENROLLED'].includes(stage)
        ? 'Offer accepted.'
        : stage === 'DECLINED'
          ? 'Offer declined.'
          : 'Accept or decline once an offer is issued.',
    },
    {
      label: 'Pre-enrolment clearance & identity',
      status: app.feesCleared && app.identityVerified
        ? 'done'
        : stage === 'ACCEPTED'
          ? 'current'
          : 'pending',
      detail: app.feesCleared && app.identityVerified
        ? 'Tuition clearance and identity verification completed.'
        : stage === 'ACCEPTED'
          ? [
              !app.feesCleared ? 'Fee clearance pending' : null,
              !app.identityVerified ? 'Identity verification pending' : null,
            ].filter(Boolean).join(' · ')
          : 'Unlocks after accepting an offer.',
    },
    {
      label: 'Matriculation & student record',
      status: stage === 'ENROLLED' || app.studentId ? 'done' : 'pending',
      detail: app.studentId
        ? 'Enrolled and linked to an active student record.'
        : 'Issued once all pre-enrolment gates pass.',
    },
  ]
}

function statusTone(status: string): 'success' | 'warning' | 'danger' | 'neutral' {
  const s = status.toUpperCase()
  if (['ELIGIBLE', 'APPROVED', 'ACCEPTED', 'DONE', 'ENROLLED', 'SUBMITTED', 'VERIFIED'].includes(s)) return 'success'
  if (['BORDERLINE', 'WAITLISTED', 'PENDING', 'UNDER_REVIEW', 'PENDING_PAYMENT', 'DOCUMENTS_PENDING'].includes(s)) return 'warning'
  if (['INELIGIBLE', 'REJECTED', 'DECLINED', 'WITHDRAWN', 'BLOCKED', 'EXPIRED'].includes(s)) return 'danger'
  return 'neutral'
}

export function ApplicantApplicationOverviewModal({
  application,
  sessionToken,
  stageLabel,
  onClose,
  onOpenFullWorkspace,
  onWithdraw,
  onRefresh,
}: {
  application: ApiApplication
  sessionToken: string
  stageLabel: string
  onClose: () => void
  onOpenFullWorkspace: () => void
  onWithdraw?: () => void
  onRefresh: () => void
}) {
  const [tab, setTab] = useState<TabKey>('pipeline')
  const [evaluations, setEvaluations] = useState<EvaluationRow[]>([])
  const [appeals, setAppeals] = useState<RequestRow[]>([])
  const [deferments, setDeferments] = useState<RequestRow[]>([])
  const [loading, setLoading] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [prnLoading, setPrnLoading] = useState(false)
  const [prnState, setPrnState] = useState<PrnCheckoutState | null>(null)
  const [uploadingDocId, setUploadingDocId] = useState<string | null>(null)
  const [offerBusy, setOfferBusy] = useState(false)
  const [letterDownloading, setLetterDownloading] = useState(false)
  const [requestType, setRequestType] = useState<'appeal' | 'deferment'>('appeal')
  const [reason, setReason] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    Promise.all([
      admissionsApi.applicantEvaluations(application.reference, sessionToken).catch(() => []),
      admissionsApi.applicantAppeals(application.reference, sessionToken).catch(() => [] as RequestRow[]),
      admissionsApi.applicantDeferments(application.reference, sessionToken).catch(() => [] as RequestRow[]),
    ])
      .then(([evalRows, appealRows, deferRows]) => {
        if (!active) return
        setEvaluations(evalRows.map(({ score, ...evaluation }) => ({
          ...evaluation,
          eligibilityScore: score,
        })))
        setAppeals(appealRows)
        setDeferments(deferRows)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [application.reference, sessionToken])

  const gates = buildPipelineGates(application)
  const canWithdraw = ['PENDING_PAYMENT', 'SUBMITTED', 'SCREENING', 'DOCUMENTS_PENDING', 'FACULTY_REVIEW', 'WAITLISTED'].includes(application.stage)
  const feeRequired = application.applicationFeeAmount > 0

  const handleGeneratePrn = async () => {
    if (prnLoading) return
    setPrnLoading(true)
    try {
      const checkout = await admissionsApi.startApplicantPayment(application.reference, sessionToken)
      setPrnState(checkout)
      if (checkout.alreadyPaid) {
        toast.success('Your application fee is already verified.')
        onRefresh()
      } else {
        toast.success('PRN / payment reference is ready.')
      }
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Could not generate a payment reference.')
    } finally {
      setPrnLoading(false)
    }
  }

  const handleOfferDecision = async (accepted: boolean) => {
    const ok = await confirmAction({
      title: accepted ? 'Accept admission offer?' : 'Decline admission offer?',
      text: accepted
        ? `Confirm acceptance of your offer for ${application.reference}. Other programme choices will be closed automatically.`
        : `Are you sure you want to decline the offer for ${application.reference}?`,
      confirmText: accepted ? 'Accept offer' : 'Decline offer',
      tone: accepted ? 'primary' : 'danger',
    })
    if (!ok) return
    setOfferBusy(true)
    try {
      await admissionsApi.respondToOffer(application.reference, sessionToken, accepted)
      toast.success(accepted ? 'Congratulations! Offer accepted.' : 'Offer declined.')
      onRefresh()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Could not submit your offer response.')
    } finally {
      setOfferBusy(false)
    }
  }

  const downloadProvisionalAdmissionLetter = async () => {
    setLetterDownloading(true)
    try {
      const file = await admissionsApi.downloadApplicantAdmissionLetter(application.reference, sessionToken)
      const url = URL.createObjectURL(file)
      const link = document.createElement('a')
      link.href = url
      link.download = `${application.reference}-Provisional-Admission-Letter.pdf`
      document.body.append(link)
      link.click()
      link.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The provisional admission letter could not be downloaded.')
    } finally {
      setLetterDownloading(false)
    }
  }

  const handleDocumentUpload = async (docId: string, event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    event.target.value = ''
    if (!file) return
    if (file.size > 10 * 1024 * 1024) {
      toast.error('Please upload a file smaller than 10 MB.')
      return
    }
    setUploadingDocId(docId)
    try {
      await admissionsApi.uploadApplicantDocument(docId, sessionToken, file)
      toast.success(`Uploaded ${file.name}.`)
      onRefresh()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Document upload failed.')
    } finally {
      setUploadingDocId(null)
    }
  }

  const handleRequestSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!reason.trim() || submitting) return
    setSubmitting(true)
    try {
      if (requestType === 'appeal') {
        const created = await admissionsApi.submitApplicantAppeal(application.reference, sessionToken, reason.trim())
        setAppeals((prev) => [created, ...prev])
        toast.success('Appeal submitted to Admissions.')
      } else {
        const created = await admissionsApi.submitApplicantDeferment(application.reference, sessionToken, reason.trim())
        setDeferments((prev) => [created, ...prev])
        toast.success('Deferment request submitted to Admissions.')
      }
      setReason('')
      onRefresh()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Request could not be submitted.')
    } finally {
      setSubmitting(false)
    }
  }

  const copyText = async (value: string, label: string) => {
    try {
      await navigator.clipboard.writeText(value)
      toast.success(`${label} copied.`)
    } catch {
      toast.error(`Could not copy ${label.toLowerCase()}.`)
    }
  }

  const offeredProgramme = application.programmeChoices.find((c) => c.id === application.offeredProgrammeChoiceId)

  return (
    <ModalShell
      variant="drawer"
      className="staff-details-drawer"
      title={application.reference}
      description={`${application.programmeChoices[0]?.name ?? 'Programme selection'} · ${application.intake}`}
      icon={<GraduationCap size={20} />}
      onClose={onClose}
      footer={
        <>
          <Button type="button" variant="ghost" onClick={onClose}>Close</Button>
          {canWithdraw && onWithdraw && (
            <Button type="button" variant="outline" onClick={onWithdraw}>
              <XCircle size={14} /> Withdraw
            </Button>
          )}
          <Button type="button" onClick={onOpenFullWorkspace}>
            <ExternalLink size={14} /> Open full application
          </Button>
        </>
      }
    >
      <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
          <Badge tone={statusTone(application.stage)}>{stageLabel}</Badge>
          {feeRequired ? (
            <Badge tone={application.applicationFeeVerified ? 'success' : 'warning'}>
              Fee {application.applicationFeeVerified ? 'verified' : 'pending'}
            </Badge>
          ) : (
            <Badge tone="neutral">No fee due</Badge>
          )}
          {application.offerConditional && application.stage === 'OFFER_ISSUED' && (
            <Badge tone="warning">Conditional offer</Badge>
          )}
        </div>

        {application.stage === 'ACCEPTED' && application.offeredProgrammeChoiceId && (
          <Card style={{ padding: 14, display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap', border: '2px solid #0f766e', background: 'linear-gradient(135deg, #f0fdfa, #ffffff 70%)' }}>
            <div>
              <strong style={{ display: 'block', fontSize: 15, color: '#0f172a' }}>Provisional admission letter</strong>
              <span style={{ display: 'block', marginTop: 4, fontSize: 12.5, color: 'var(--text-muted, #64748b)' }}>
                {application.stage} · {application.offerConditional ? 'Conditional offer' : 'Unconditional offer'}
                {application.offerExpiresOn ? ` · Respond by ${application.offerExpiresOn}` : ''}
              </span>
            </div>
            <Button type="button" size="sm" loading={letterDownloading} onClick={() => void downloadProvisionalAdmissionLetter()}>
              <Download size={14} /> Download letter
            </Button>
          </Card>
        )}

        {application.stage === 'OFFER_ISSUED' && (
          <Card style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 10, borderColor: 'var(--success, #16a34a)' }}>
            <div>
              <strong style={{ fontSize: 13.5 }}>Admission offer awaiting your response</strong>
              <p style={{ margin: '4px 0 0', fontSize: 12.5, color: 'var(--text-muted, #64748b)' }}>
                {offeredProgramme ? offeredProgramme.name : application.intake}
                {application.offerExpiresOn ? ` · Respond by ${application.offerExpiresOn}` : ''}
                {application.offerConditional && application.offerConditions ? ` · Conditions: ${application.offerConditions}` : ''}
              </p>
            </div>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <Button type="button" size="sm" loading={offerBusy} onClick={() => void handleOfferDecision(true)}>
                <CheckCircle2 size={14} /> Accept offer
              </Button>
              <Button type="button" size="sm" variant="outline" disabled={offerBusy} onClick={() => void handleOfferDecision(false)}>
                <XCircle size={14} /> Decline
              </Button>
            </div>
          </Card>
        )}

        <div className="segmented-tabs" role="tablist" aria-label="Application details sections" style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
          {([
            ['pipeline', 'Pipeline'],
            ['payment', 'Payment / PRN'],
            ['choices', `Choices (${application.programmeChoices.length})`],
            ['documents', `Docs (${application.documents.length})`],
            ['requests', `Requests (${appeals.length + deferments.length})`],
            ['activity', `Activity (${application.history.length})`],
          ] as Array<[TabKey, string]>).map(([key, label]) => (
            <Button
              key={key}
              type="button"
              size="sm"
              role="tab"
              aria-selected={tab === key}
              variant={tab === key ? 'primary' : 'outline'}
              onClick={() => setTab(key)}
            >
              {label}
            </Button>
          ))}
        </div>

        {tab === 'pipeline' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {gates.map((gate, idx) => (
              <div
                key={gate.label}
                style={{
                  display: 'flex',
                  gap: 12,
                  alignItems: 'flex-start',
                  padding: '10px 12px',
                  borderRadius: 10,
                  border: '1px solid var(--border)',
                  background: gate.status === 'current' ? 'var(--surface-muted, #f8fafc)' : 'transparent',
                }}
              >
                <div style={{ marginTop: 2, flexShrink: 0 }}>
                  {gate.status === 'done' && <CheckCircle2 size={18} style={{ color: 'var(--success, #15803d)' }} />}
                  {gate.status === 'current' && <Clock3 size={18} style={{ color: 'var(--primary, #1d4ed8)' }} />}
                  {gate.status === 'blocked' && <AlertCircle size={18} style={{ color: 'var(--danger, #b91c1c)' }} />}
                  {gate.status === 'pending' && <Lock size={16} style={{ color: 'var(--muted, #94a3b8)' }} />}
                </div>
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center' }}>
                    <strong style={{ fontSize: 13 }}>{idx + 1}. {gate.label}</strong>
                    <Badge tone={gate.status === 'done' ? 'success' : gate.status === 'blocked' ? 'danger' : gate.status === 'current' ? 'warning' : 'neutral'}>
                      {gate.status === 'done' ? 'Complete' : gate.status === 'current' ? 'In progress' : gate.status === 'blocked' ? 'Action needed' : 'Locked'}
                    </Badge>
                  </div>
                  <p style={{ margin: '3px 0 0', fontSize: 12.5, color: 'var(--text-muted, #64748b)' }}>{gate.detail}</p>
                </div>
              </div>
            ))}
          </div>
        )}

        {tab === 'payment' && (
          <Card style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 12 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <CreditCard size={18} />
                <strong style={{ fontSize: 14 }}>Application fee &amp; PRN</strong>
              </div>
              <Badge tone={!feeRequired || application.applicationFeeVerified ? 'success' : 'warning'}>
                {!feeRequired ? 'Fee waived' : application.applicationFeeVerified ? 'Paid & verified' : 'Pending payment'}
              </Badge>
            </div>
            <p style={{ margin: 0, fontSize: 13, color: 'var(--text-muted, #64748b)' }}>
              {!feeRequired
                ? 'This intake does not require an application fee. Your application was submitted directly.'
                : application.applicationFeeVerified
                  ? `Your application fee of ${application.applicationFeeCurrency} ${application.applicationFeeAmount.toLocaleString()} has been confirmed. One fee covers all ranked programme choices.`
                  : `Single fee covering all ranked programme choices: ${application.applicationFeeCurrency} ${application.applicationFeeAmount.toLocaleString()}. Generate a PRN below to pay via Flutterwave or supported bank channels.`}
            </p>

            {feeRequired && !application.applicationFeeVerified && (
              <>
                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  <Button type="button" size="sm" loading={prnLoading} onClick={() => void handleGeneratePrn()}>
                    <RefreshCw size={14} /> {prnState?.paymentReference ? 'Refresh / regenerate PRN' : 'Generate PRN'}
                  </Button>
                  {prnState?.checkoutUrl && (
                    <a
                      href={prnState.checkoutUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="btn btn-outline btn-sm"
                    >
                      <ExternalLink size={14} /> Proceed to checkout
                    </a>
                  )}
                </div>

                {prnState?.paymentReference && (
                  <div style={{ padding: 12, borderRadius: 10, border: '1px solid var(--border)', background: 'var(--surface-muted, #f8fafc)', display: 'flex', flexDirection: 'column', gap: 6 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                      <div>
                        <small style={{ color: 'var(--text-muted, #64748b)' }}>Payment Reference Number (PRN)</small>
                        <div style={{ fontFamily: 'monospace', fontSize: 14, fontWeight: 700 }}>{prnState.paymentReference}</div>
                      </div>
                      <Button type="button" size="sm" variant="ghost" onClick={() => void copyText(prnState.paymentReference!, 'PRN')}>
                        <Copy size={14} /> Copy
                      </Button>
                    </div>
                    {prnState.expiresAt && (
                      <small style={{ color: 'var(--text-muted, #64748b)' }}>
                        Expires: {new Date(prnState.expiresAt).toLocaleString()}
                      </small>
                    )}
                  </div>
                )}
              </>
            )}
          </Card>
        )}

        {tab === 'choices' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {loading ? <ContentSkeleton compact label="Loading screening results" /> : (
              application.programmeChoices.length === 0 ? (
                <EmptyNotice>No programme choices recorded yet.</EmptyNotice>
              ) : (
                [...application.programmeChoices]
                  .sort((a, b) => a.priority - b.priority)
                  .map((choice) => {
                    const evalRow = evaluations.find((e) => e.programmeChoiceId === choice.id)
                    const isOffered = application.offeredProgrammeChoiceId === choice.id
                    return (
                      <Card key={choice.id} style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 6 }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                          <div>
                            <strong style={{ fontSize: 13.5 }}>Choice #{choice.priority}: {choice.name}</strong>
                            <div style={{ fontSize: 12, color: 'var(--text-muted, #64748b)' }}>{choice.code} · {choice.faculty}</div>
                          </div>
                          <div style={{ display: 'flex', gap: 6 }}>
                            {isOffered && <Badge tone="success">Offered</Badge>}
                            <Badge tone={evalRow ? statusTone(evalRow.eligibilityStatus) : 'neutral'}>
                              {evalRow ? evalRow.eligibilityStatus.replace(/_/g, ' ') : 'Pending screening'}
                            </Badge>
                          </div>
                        </div>
                        {evalRow && (
                          <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', fontSize: 12, color: 'var(--text-muted, #64748b)', marginTop: 4 }}>
                            {evalRow.eligibilityScore !== null && <span>Combined: <strong>{evalRow.eligibilityScore}</strong></span>}
                            {evalRow.aLevelWeight !== null && <span>A-Level: <strong>{evalRow.aLevelWeight}</strong></span>}
                            {evalRow.oLevelWeight !== null && <span>O-Level: <strong>{evalRow.oLevelWeight}</strong></span>}
                            {evalRow.schemeAdjustment !== null && evalRow.schemeAdjustment !== 0 && (
                              <span>Scheme adj: <strong>+{evalRow.schemeAdjustment}</strong></span>
                            )}
                            {evalRow.summaryNote && <span>{evalRow.summaryNote}</span>}
                          </div>
                        )}
                      </Card>
                    )
                  })
              )
            )}
          </div>
        )}

        {tab === 'documents' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {application.documents.length === 0 ? (
              <EmptyNotice>No document checklist items are assigned yet.</EmptyNotice>
            ) : (
              application.documents.map((doc) => (
                <Card key={doc.id} style={{ padding: 12, display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
                  <div style={{ minWidth: 0, flex: 1 }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                      <strong style={{ fontSize: 13 }}>{doc.name}</strong>
                      {doc.required && <Badge tone="warning">Required</Badge>}
                      <Badge tone={statusTone(doc.status)}>{doc.status.replace(/_/g, ' ')}</Badge>
                    </div>
                    <small style={{ color: 'var(--text-muted, #64748b)' }}>
                      {doc.fileName ? `${doc.fileName}${doc.fileSize ? ` (${Math.max(1, Math.round(doc.fileSize / 1024))} KB)` : ''}` : 'Not uploaded yet'}
                    </small>
                  </div>
                  <label style={{ cursor: uploadingDocId === doc.id ? 'wait' : 'pointer' }}>
                    <input
                      type="file"
                      accept=".pdf,.jpg,.jpeg,.png"
                      style={{ display: 'none' }}
                      disabled={uploadingDocId === doc.id}
                      onChange={(event) => void handleDocumentUpload(doc.id, event)}
                    />
                    <span className="btn btn-outline btn-sm" style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                      <FileUp size={13} />
                      {uploadingDocId === doc.id ? 'Uploading…' : doc.fileName ? 'Replace' : 'Upload'}
                    </span>
                  </label>
                </Card>
              ))
            )}
          </div>
        )}

        {tab === 'requests' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            <form onSubmit={(event) => void handleRequestSubmit(event)} style={{ display: 'flex', flexDirection: 'column', gap: 10, padding: 14, borderRadius: 10, border: '1px solid var(--border)' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <MessageSquarePlus size={16} />
                <strong style={{ fontSize: 13 }}>Submit a request</strong>
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <Button type="button" size="sm" variant={requestType === 'appeal' ? 'primary' : 'outline'} onClick={() => setRequestType('appeal')}>
                  Appeal
                </Button>
                <Button type="button" size="sm" variant={requestType === 'deferment' ? 'primary' : 'outline'} onClick={() => setRequestType('deferment')}>
                  Deferment
                </Button>
              </div>
              <label style={{ display: 'flex', flexDirection: 'column', gap: 4, fontSize: 12.5 }}>
                Reason for {requestType}
                <textarea
                  rows={3}
                  maxLength={2000}
                  value={reason}
                  onChange={(event) => setReason(event.target.value)}
                  placeholder={requestType === 'appeal'
                    ? 'Explain why you are appealing the screening or admission decision...'
                    : 'Explain why you would like to defer your admission to a future intake...'}
                  required
                />
              </label>
              <div>
                <Button type="submit" size="sm" loading={submitting} disabled={!reason.trim() || submitting}>
                  Submit {requestType}
                </Button>
              </div>
            </form>

            {appeals.length > 0 && (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                <strong style={{ fontSize: 12.5, textTransform: 'uppercase', letterSpacing: '0.04em', color: 'var(--text-muted, #64748b)' }}>Appeals</strong>
                {appeals.map((item) => (
                  <Card key={item.id} style={{ padding: 12 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, marginBottom: 4 }}>
                      <Badge tone={statusTone(item.status)}>{item.status}</Badge>
                      <small style={{ color: 'var(--text-muted, #64748b)' }}>{new Date(item.createdAt).toLocaleDateString()}</small>
                    </div>
                    <p style={{ margin: 0, fontSize: 13 }}>{item.reason}</p>
                  </Card>
                ))}
              </div>
            )}

            {deferments.length > 0 && (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                <strong style={{ fontSize: 12.5, textTransform: 'uppercase', letterSpacing: '0.04em', color: 'var(--text-muted, #64748b)' }}>Deferment requests</strong>
                {deferments.map((item) => (
                  <Card key={item.id} style={{ padding: 12 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, marginBottom: 4 }}>
                      <Badge tone={statusTone(item.status)}>{item.status}</Badge>
                      <small style={{ color: 'var(--text-muted, #64748b)' }}>{new Date(item.createdAt).toLocaleDateString()}</small>
                    </div>
                    <p style={{ margin: 0, fontSize: 13 }}>{item.reason}</p>
                  </Card>
                ))}
              </div>
            )}

            {appeals.length === 0 && deferments.length === 0 && !loading && (
              <EmptyNotice>No appeals or deferment requests submitted yet.</EmptyNotice>
            )}
          </div>
        )}

        {tab === 'activity' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {application.history.length === 0 ? (
              <EmptyNotice>No activity updates yet.</EmptyNotice>
            ) : (
              [...application.history]
                .sort((a, b) => new Date(b.occurredAt).getTime() - new Date(a.occurredAt).getTime())
                .map((entry, idx) => (
                  <div
                    key={`${entry.occurredAt}-${idx}`}
                    style={{
                      display: 'flex',
                      gap: 10,
                      padding: '10px 12px',
                      borderRadius: 10,
                      border: '1px solid var(--border)',
                    }}
                  >
                    <Bell size={15} style={{ marginTop: 2, flexShrink: 0, color: 'var(--primary, #1d4ed8)' }} />
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}>
                        <Badge tone="neutral">{entry.stage.replace(/_/g, ' ')}</Badge>
                        <small style={{ color: 'var(--text-muted, #64748b)' }}>{new Date(entry.occurredAt).toLocaleString()}</small>
                      </div>
                      <p style={{ margin: '4px 0 0', fontSize: 13 }}>{entry.message}</p>
                    </div>
                  </div>
                ))
            )}
          </div>
        )}
      </div>
    </ModalShell>
  )
}
