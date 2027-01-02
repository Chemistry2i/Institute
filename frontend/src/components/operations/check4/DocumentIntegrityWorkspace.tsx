import { useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { FileCheck2, ShieldCheck } from 'lucide-react'
import { admissionsApi } from '../../../admissions-api'
import { Button, Card, ErrorState } from '../../shared/ui'

export function DocumentIntegrityWorkspace() {
  const [certificateId, setCertificateId] = useState('')
  const [transcriptId, setTranscriptId] = useState('')
  const [result, setResult] = useState<Record<string, unknown> | null>(null)
  const [error, setError] = useState('')

  const signCertificate = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    try {
      setResult(await admissionsApi.signCertificate(certificateId))
      toast.success('Certificate integrity signature created')
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Certificate could not be signed') }
  }

  const signTranscript = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    try {
      setResult(await admissionsApi.signTranscript(transcriptId))
      toast.success('Transcript integrity signature created')
    } catch (reason) { setError(reason instanceof Error ? reason.message : 'Transcript could not be signed') }
  }

  return <div className="live-library-shortcuts">
    {error && <ErrorState title="Document integrity failed" description={error} />}
    <Card className="live-form-card">
      <form onSubmit={signCertificate}>
        <div className="live-form-heading"><div><strong>Certificate signing</strong><p>Generate an HMAC-SHA256 integrity payload and SHA-256 document hash.</p></div></div>
        <label className="live-field"><span>Certificate ID</span><input value={certificateId} onChange={(event) => setCertificateId(event.target.value)} required /></label>
        <Button type="submit"><ShieldCheck size={14}/>Sign certificate</Button>
      </form>
    </Card>
    <Card className="live-form-card">
      <form onSubmit={signTranscript}>
        <div className="live-form-heading"><div><strong>Transcript signing</strong><p>Generate a tamper-evident transcript verification payload.</p></div></div>
        <label className="live-field"><span>Transcript ID</span><input value={transcriptId} onChange={(event) => setTranscriptId(event.target.value)} required /></label>
        <Button type="submit"><FileCheck2 size={14}/>Sign transcript</Button>
      </form>
    </Card>
    {result && <Card className="live-form-card"><pre className="system-admin-json">{JSON.stringify(result, null, 2)}</pre></Card>}
  </div>
}
