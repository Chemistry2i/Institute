import { useEffect, useState, type FormEvent } from 'react'
import { CreditCard, ReceiptText } from 'lucide-react'
import { admissionsApi, type ApiAccountStatement, type ApiPayment } from '../admissions-api'
import { Badge, Button, Card, EmptyState, KpiCard, Skeleton } from './ui'

export function StudentFinancePage() {
  const [currency, setCurrency] = useState('UGX')
  const [currencyInput, setCurrencyInput] = useState('UGX')
  const [statement, setStatement] = useState<ApiAccountStatement | null>(null)
  const [receipts, setReceipts] = useState<ApiPayment[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.myFinanceStatement(currency),
      admissionsApi.myFinanceReceipts(),
    ])
      .then(([account, paymentReceipts]) => {
        if (!active) return
        setStatement(account)
        setReceipts(paymentReceipts)
      })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Your finance records could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [currency, reloadKey])

  const loadStatement = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setCurrency(currencyInput.trim().toUpperCase())
    setReloadKey((key) => key + 1)
  }

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading student finance">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error || !statement) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><CreditCard size={24} /></div>
      <h2>Finance records unavailable</h2>
      <p>{error || 'Your account statement could not be loaded.'}</p>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
    </Card>
  }

  const orderedEntries = [...statement.entries].sort((left, right) =>
    right.postedAt.localeCompare(left.postedAt),
  )
  const orderedReceipts = [...receipts].sort((left, right) =>
    right.receivedAt.localeCompare(left.receivedAt),
  )

  return <>
    <Card className="settings-card">
      <div className="settings-card-heading">
        <div><div className="eyebrow">My account</div><h2>Finance statement and receipts</h2>
          <p>Review your own posted account activity and recorded payment receipts.</p>
        </div>
        <span className="settings-preview-mark"><CreditCard size={18} /></span>
      </div>
      <form className="settings-actions" onSubmit={loadStatement}>
        <label className="live-field"><span>Statement currency</span>
          <input value={currencyInput} onChange={(event) => setCurrencyInput(event.target.value.toUpperCase())}
            maxLength={3} pattern="[A-Z]{3}" required aria-label="Statement currency" />
        </label>
        <Button type="submit" variant="outline">Refresh statement</Button>
      </form>
    </Card>
    <section className="stats-grid">
      <KpiCard label={`Account balance · ${statement.currency}`}
        value={`${statement.balance.toLocaleString()} ${statement.currency}`}
        detail="Positive balances are amounts due; negative balances are credits."
        tone="blue" icon={CreditCard} />
      <KpiCard label="Payment receipts" value={`${receipts.length}`}
        detail="Recorded payments linked to your account"
        tone="teal" icon={ReceiptText} />
    </section>
    <Card className="module-table-card">
      <div className="table-card-head">
        <div><h2>Account activity</h2><p>Posted entries in {statement.currency}.</p></div>
      </div>
      {orderedEntries.length ? <div className="table-responsive">
        <table className="data-table" aria-label="Your finance statement">
          <thead><tr><th>Posted</th><th>Type</th><th>Description</th><th>Amount</th></tr></thead>
          <tbody>{orderedEntries.map((entry) => <tr key={entry.id}>
            <td><time dateTime={entry.postedAt}>{new Date(entry.postedAt).toLocaleString()}</time></td>
            <td><Badge tone={entry.entryType === 'DEBIT' ? 'warning' : 'success'}>{entry.entryType}</Badge></td>
            <td>{entry.description}</td>
            <td>{entry.amount.toLocaleString()} {entry.currency}</td>
          </tr>)}</tbody>
        </table>
      </div> : <EmptyState title="No account activity yet"
        description={`There are no posted ledger entries in ${statement.currency}.`} />}
    </Card>
    <Card className="module-table-card">
      <div className="table-card-head">
        <div><h2>Payment receipts</h2><p>Receipt history for payments recorded against your student account.</p></div>
      </div>
      {orderedReceipts.length ? <div className="table-responsive">
        <table className="data-table" aria-label="Your payment receipts">
          <thead><tr><th>Reference</th><th>Received</th><th>Method</th><th>Amount</th><th>Unapplied</th><th>Status</th></tr></thead>
          <tbody>{orderedReceipts.map((receipt) => <tr key={receipt.id}>
            <td><strong>{receipt.paymentReference}</strong></td>
            <td><time dateTime={receipt.receivedAt}>{new Date(receipt.receivedAt).toLocaleString()}</time></td>
            <td>{receipt.paymentMethod}</td>
            <td>{receipt.amount.toLocaleString()} {receipt.currency}</td>
            <td>{receipt.unappliedAmount.toLocaleString()} {receipt.currency}</td>
            <td><Badge tone={receipt.reversed ? 'danger' : 'success'}>{receipt.reversed ? 'Reversed' : 'Recorded'}</Badge></td>
          </tr>)}</tbody>
        </table>
      </div> : <EmptyState title="No payment receipts yet"
        description="Recorded payment receipts linked to your account will appear here." />}
    </Card>
  </>
}
