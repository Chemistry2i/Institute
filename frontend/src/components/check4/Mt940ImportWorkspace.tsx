import { useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { ArrowRightLeft, Upload } from 'lucide-react'
import { admissionsApi } from '../../admissions-api'
import { Badge, Button, Card, ErrorState } from '../ui'

export function Mt940ImportWorkspace() {
  const [idempotencyKey, setIdempotencyKey] = useState('')
  const [currency, setCurrency] = useState('UGX')
  const [statement, setStatement] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [result, setResult] = useState<Awaited<ReturnType<typeof admissionsApi.mt940Import>> | null>(null)

  const importStatement = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    try {
      const response = await admissionsApi.mt940Import({ idempotencyKey, currency, statement })
      setResult(response)
      toast.success('Bank statement imported')
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : 'Bank statement could not be imported')
    } finally {
      setBusy(false)
    }
  }

  return <Card className="live-form-card">
    <form onSubmit={importStatement}>
      <div className="live-form-heading"><div><strong>Bank statement import</strong><p>Import an MT940-format statement into finance reconciliation.</p></div></div>
      {error && <ErrorState title="Bank import failed" description={error} />}
      <div className="live-form-grid">
        <label className="live-field"><span>Idempotency key</span><input value={idempotencyKey} onChange={(event) => setIdempotencyKey(event.target.value)} maxLength={100} required /></label>
        <label className="live-field"><span>Currency</span><input value={currency} onChange={(event) => setCurrency(event.target.value.toUpperCase())} pattern="[A-Z]{3}" required /></label>
        <label className="live-field live-field-wide"><span>Bank statement (MT940 format)</span><textarea value={statement} onChange={(event) => setStatement(event.target.value)} rows={14} required placeholder={':20:STATEMENT-20261205\n:61:2512051205C10000,00NTRF//REF123\n:86:Payment description'} /></label>
      </div>
      <Button type="submit" disabled={busy}><Upload size={14}/>{busy ? 'Importing…' : 'Import statement'}</Button>
    </form>
    {result && <div className="live-library-shortcuts">
      <div><ArrowRightLeft size={17}/><strong>Batch {result.idempotencyKey}</strong><span>{result.items.length} reconciliable transactions · {result.currency}</span></div>
      {result.items.slice(0, 10).map((item) => <Badge key={item.externalReference} tone={item.status === 'MATCHED' ? 'success' : 'warning'}>{item.externalReference} · {item.amount} · {item.status}</Badge>)}
    </div>}
  </Card>
}
