import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import { FileCheck2, ShieldCheck } from 'lucide-react'
import { admissionsApi } from '../../admissions-api'
import { Badge, Card, ErrorState } from '../shared/ui'

export function PublicDocumentVerification() {
  const { type, code } = useParams()
  const [record, setRecord] = useState<Record<string, unknown> | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    const verify = type === 'transcript'
      ? admissionsApi.verifyTranscriptPublic(code ?? '')
      : type === 'official'
        ? admissionsApi.verifyOfficialPublic(code ?? '')
        : admissionsApi.verifyCertificatePublic(code ?? '')
    void verify.then((result) => { if (active) setRecord(result) })
      .catch((reason: unknown) => { if (active) setError(reason instanceof Error ? reason.message : 'Document could not be verified') })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [code, type])

  return <div className="login-page">
    <Card className="live-form-card" style={{ maxWidth: 680, margin: 'auto' }}>
      <div className="live-form-heading">
        <div><strong><FileCheck2 size={18}/> Public document verification</strong>
          <p>Verify a certificate or academic transcript by QR verification code.</p></div>
      </div>
      {loading ? <p>Verifying document…</p> :
        error ? <ErrorState title="Verification unavailable" description={error} /> :
        record ? <div>
          <Badge tone={record.documentStatus === 'ISSUED' || record.documentStatus === 'REISSUED' ? 'success' : 'warning'}>
            {String(record.documentStatus)}
          </Badge>
          <dl className="live-verification-details">
            <dt>Document number</dt><dd>{String(record.documentNumber ?? '—')}</dd>
            <dt>Integrity status</dt><dd>{String(record.integrityStatus ?? '—')}</dd>
            <dt>SHA-256</dt><dd className="system-admin-json">{String(record.sha256 ?? '—')}</dd>
            <dt>Issued at</dt><dd>{String(record.issuedAt ?? '—')}</dd>
          </dl>
          <p><ShieldCheck size={15}/> Institution verification record</p>
        </div> : null}
      <footer className="tims-brand-footer tims-brand-footer-compact">
        <span><strong>TIMS</strong> · Tertiary Institution Management System</span>
        <span>© {new Date().getFullYear()} TIMS. All rights reserved.</span>
      </footer>
    </Card>
  </div>
}
