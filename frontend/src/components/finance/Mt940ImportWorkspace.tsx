import { useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { ArrowRightLeft, Upload } from 'lucide-react'
import { admissionsApi } from '../../admissions-api'
import { Badge, Button, Card, ErrorState } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'
import { ImportFilePicker, readFileTextWithProgress, type ImportProgress } from '../shared/ImportFilePicker'

export function Mt940ImportWorkspace() {
  const [idempotencyKey, setIdempotencyKey] = useState('')
  const [currency, setCurrency] = useState('UGX')
  const [statement, setStatement] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [result, setResult] = useState<Awaited<ReturnType<typeof admissionsApi.mt940Import>> | null>(null)
  const [importModalOpen, setImportModalOpen] = useState(false)
  const [statementFile, setStatementFile] = useState<File | null>(null)
  const [importProgress, setImportProgress] = useState<ImportProgress | null>(null)

  const selectStatementFile = async (file: File | null) => {
    setStatementFile(file)
    setStatement('')
    if (!file) {
      setImportProgress(null)
      return
    }
    try {
      setImportProgress({ percentage: 0, label: 'Reading MT940 file' })
      const contents = await readFileTextWithProgress(file, (percentage) => setImportProgress({
        percentage: percentage * 0.1,
        label: 'Reading MT940 file',
      }))
      setStatement(contents)
      setImportProgress({ percentage: 10, label: 'Statement loaded', detail: 'Ready to upload and reconcile.' })
      setError('')
    } catch (reason) {
      setStatementFile(null)
      setStatement('')
      setImportProgress(null)
      setError(reason instanceof Error ? reason.message : 'The bank statement file could not be read.')
    }
  }

  const downloadStatementSample = () => {
    const sample = ':20:STATEMENT-REFERENCE\n:25:ACCOUNT-REFERENCE\n:28C:1/1\n:60F:C251205UGX0,00\n:61:2512051205C10000,00NTRF//BANK-REFERENCE-001\n:86:Payment description\n:62F:C251205UGX10000,00\n-\n'
    const url = URL.createObjectURL(new Blob([sample], { type: 'text/plain;charset=utf-8' }))
    const link = document.createElement('a')
    link.href = url
    link.download = 'mt940-bank-statement-sample.mt940'
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 0)
  }

  const importStatement = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    setImportProgress({ percentage: statementFile ? 10 : 0, label: statementFile ? 'Uploading MT940 statement' : 'Submitting bank statement' })
    try {
      const response = await admissionsApi.mt940Import({ idempotencyKey, currency, statement }, (percentage) => setImportProgress({
        percentage: percentage >= 100 ? 100 : statementFile ? 10 + (percentage * 0.85) : percentage * 0.95,
        label: percentage >= 100 ? 'Import complete' : percentage >= 95 ? 'Processing statement on the server' : 'Uploading MT940 statement',
        detail: percentage >= 95 && percentage < 100 ? 'The statement is uploaded; finance is reconciling its transactions.' : undefined,
      }))
      setResult(response)
      setImportModalOpen(false)
      setStatementFile(null)
      setImportProgress(null)
      toast.success('Bank statement imported')
    } catch (reason) {
      setImportProgress(null)
      setError(reason instanceof Error ? reason.message : 'Bank statement could not be imported')
    } finally {
      setBusy(false)
    }
  }

  return <>
    <Card className="live-form-card">
      <div className="live-form-heading"><div><strong>Bank statement import</strong><p>Import an MT940-format statement into finance reconciliation.</p></div>
        <Button type="button" onClick={() => { setError(''); setStatement(''); setStatementFile(null); setImportProgress(null); setImportModalOpen(true) }}><Upload size={14}/>Import statement</Button></div>
      {result && <div className="live-library-shortcuts">
      <div><ArrowRightLeft size={17}/><strong>Batch {result.idempotencyKey}</strong><span>{result.items.length} reconciliable transactions · {result.currency}</span></div>
      {result.items.slice(0, 10).map((item) => <Badge key={item.externalReference} tone={item.status === 'MATCHED' ? 'success' : 'warning'}>{item.externalReference} · {item.amount} · {item.status}</Badge>)}
      </div>}
    </Card>
    {importModalOpen && <ModalShell title="Import MT940 bank statement" description="Download a sample MT940 file or upload a statement. You can review or edit the statement text before submitting." onClose={() => { if (!busy) { setImportModalOpen(false); setStatementFile(null); setStatement(''); setImportProgress(null) } }} footer={<>
      <Button type="button" variant="ghost" disabled={busy} onClick={() => { setImportModalOpen(false); setStatementFile(null); setStatement(''); setImportProgress(null) }}>Cancel</Button>
      <Button type="submit" form="mt940-import-form" disabled={busy || !statement.trim()} loading={busy}>
        {busy ? 'Importing…' : <><Upload size={14}/>Import statement</>}
      </Button>
    </>}>
      {error && <ErrorState title="Bank import failed" description={error} />}
      <ImportFilePicker accept=".mt940,.txt,.sta,text/plain" file={statementFile} onFileChange={(file) => void selectStatementFile(file)}
        sampleFileName="mt940-bank-statement-sample.mt940" onDownloadSample={downloadStatementSample}
        progress={importProgress} disabled={busy}/>
      <form id="mt940-import-form" onSubmit={(event) => void importStatement(event)}>
        <div className="live-form-grid">
          <label className="live-field"><span>Idempotency key</span><input value={idempotencyKey} onChange={(event) => setIdempotencyKey(event.target.value)} maxLength={100} required /></label>
          <label className="live-field"><span>Currency</span><input value={currency} onChange={(event) => setCurrency(event.target.value.toUpperCase())} pattern="[A-Z]{3}" required /></label>
          <label className="live-field live-field-wide"><span>Bank statement (MT940 format)</span><textarea value={statement} onChange={(event) => setStatement(event.target.value)} rows={10} required placeholder={':20:STATEMENT-20261205\n:61:2512051205C10000,00NTRF//REF123\n:86:Payment description'} /></label>
        </div>
      </form>
    </ModalShell>}
  </>
}
