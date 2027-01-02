import { useEffect, useState, type FormEvent } from 'react'
import { Check, CheckCircle2, CreditCard } from 'lucide-react'
import toast from 'react-hot-toast'
import { promptInput } from '../../lib/alerts'
import { admissionsApi, type ApiProcurementPurchaseOrder, type ApiSupplierInvoice } from '../../admissions-api'
import { Badge, Button, Card, SortableTableHeader, TableEmptyRow, TableRowActions, sortTableRows, type TableSortDirection } from '../shared/ui'

export function SupplierInvoiceWorkspace({ canManage, canApprove }: {
  canManage: boolean; canApprove: boolean
}) {
  const [invoices, setInvoices] = useState<ApiSupplierInvoice[]>([])
  const [orders, setOrders] = useState<ApiProcurementPurchaseOrder[]>([])
  const [loading, setLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)
  const [sortKey, setSortKey] = useState<'invoiceNumber' | 'purchaseOrder' | 'amount' | 'status' | 'paymentReference'>('invoiceNumber')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')

  useEffect(() => {
    let active = true
    setLoading(true)
    Promise.all([admissionsApi.procurementSupplierInvoices(), admissionsApi.procurementPurchaseOrders()])
      .then(([invoiceRows, orderRows]) => {
        if (!active) return
        setInvoices(invoiceRows)
        setOrders(orderRows)
      })
      .catch((error) => toast.error(error instanceof Error ? error.message : 'Supplier invoice records could not be loaded.'))
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const refresh = () => setReloadKey((key) => key + 1)

  const submitInvoice = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const formElement = event.currentTarget
    const form = new FormData(formElement)
    try {
      await admissionsApi.createProcurementSupplierInvoice({
        purchaseOrderId: String(form.get('purchaseOrderId')),
        invoiceNumber: String(form.get('invoiceNumber')).trim(),
        amount: Number(form.get('amount')),
        currency: String(form.get('currency')).trim().toUpperCase(),
      })
      formElement.reset()
      toast.success('Supplier invoice submitted for matching.')
      refresh()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Supplier invoice could not be submitted.')
    }
  }

  const act = async (action: () => Promise<ApiSupplierInvoice>, success: string) => {
    try {
      await action()
      toast.success(success)
      refresh()
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Supplier invoice action failed.')
    }
  }

  const settle = async (invoice: ApiSupplierInvoice) => {
    const paymentReference = await promptInput({
      title: `Settle invoice ${invoice.invoiceNumber}`,
      label: 'Payment or bank transfer reference',
      placeholder: 'e.g. EFT-2026-1024',
      confirmText: 'Continue',
      tone: 'primary',
    })
    if (!paymentReference?.trim()) return
    const paymentMethod = await promptInput({
      title: 'Payment method',
      label: 'Settlement method',
      placeholder: 'BANK_TRANSFER, CHEQUE, MOBILE_MONEY',
      defaultValue: 'BANK_TRANSFER',
      confirmText: 'Continue',
      tone: 'primary',
    })
    if (!paymentMethod?.trim()) return
    const settlementNote = (await promptInput({
      title: 'Settlement note (optional)',
      label: 'Notes for the audit trail',
      placeholder: 'Optional remittance details',
      confirmText: 'Record settlement',
      tone: 'primary',
      multiline: true,
    })) ?? ''
    void act(() => admissionsApi.settleProcurementSupplierInvoice(invoice.id, {
      paymentReference: paymentReference.trim(),
      paymentMethod: paymentMethod.trim(),
      settlementNote: settlementNote.trim(),
    }), 'Supplier invoice settlement recorded.')
  }

  const selectedOrder = (orderId: string) => orders.find((order) => order.id === orderId)
  const sortedInvoices = sortTableRows(invoices, (invoice) => {
    if (sortKey === 'purchaseOrder') return selectedOrder(invoice.purchaseOrderId)?.orderNumber ?? invoice.purchaseOrderId
    if (sortKey === 'amount') return invoice.amount
    return invoice[sortKey]
  }, sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }

  return <div className="supplier-invoice-workspace">
    {canManage && <Card className="live-table-card">
      <div className="table-card-head"><div><h4>Register supplier invoice</h4><p>Invoices move through three-way matching, approval, then recorded settlement.</p></div></div>
      <form className="modal-form-grid" onSubmit={(event) => void submitInvoice(event)}>
        <label>Purchase order<select name="purchaseOrderId" required defaultValue="">
          <option value="" disabled>Select purchase order</option>
          {orders.filter((order) => order.status !== 'CANCELLED').map((order) =>
            <option key={order.id} value={order.id}>{order.orderNumber} · {order.currency} · {order.status}</option>)}
        </select></label>
        <label>Invoice number<input name="invoiceNumber" required maxLength={80} /></label>
        <label>Invoice amount<input name="amount" type="number" min="0.01" step="0.01" required /></label>
        <label>Currency<input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required maxLength={3} /></label>
        <div className="modal-form-wide"><Button type="submit">Submit invoice</Button></div>
      </form>
    </Card>}

    <Card className="live-table-card">
      <div className="table-card-head"><div><h4>Supplier invoices ({invoices.length})</h4><p>Manual settlement references are recorded against approved invoices.</p></div></div>
      <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr>
          <SortableTableHeader label="Invoice" sortKey="invoiceNumber" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Purchase order" sortKey="purchaseOrder" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Amount" sortKey="amount" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <SortableTableHeader label="Settlement evidence" sortKey="paymentReference" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
          <th>Action</th></tr></thead>
        <tbody>{loading ? <TableEmptyRow colSpan={6} message="Loading supplier invoices…" /> : invoices.length === 0
          ? <TableEmptyRow colSpan={6} message="No supplier invoices have been registered." />
          : sortedInvoices.map((invoice) => {
            const order = selectedOrder(invoice.purchaseOrderId)
            return <tr key={invoice.id}>
              <td><strong>{invoice.invoiceNumber}</strong></td>
              <td>{order?.orderNumber ?? invoice.purchaseOrderId}</td>
              <td>{invoice.amount.toLocaleString()} {invoice.currency}</td>
              <td><Badge tone={invoice.status === 'PAID' ? 'success' : invoice.status === 'APPROVED_FOR_PAYMENT' ? 'info' : 'warning'}>{invoice.status.replace(/_/g, ' ')}</Badge></td>
              <td>{invoice.paymentReference
                ? <>{invoice.paymentReference}<small>{invoice.paymentMethod} · {invoice.paidAt ? new Date(invoice.paidAt).toLocaleString() : ''}</small>{invoice.settlementNote && <small>{invoice.settlementNote}</small>}</>
                : '—'}</td>
              <td><TableRowActions actions={[
                ...(canApprove && invoice.status === 'PENDING_MATCH' ? [{ label: 'Three-way match invoice', icon: CheckCircle2, tone: 'info' as const, onClick: () => void act(() => admissionsApi.matchProcurementSupplierInvoice(invoice.id), 'Three-way invoice match passed.') }] : []),
                ...(canApprove && invoice.status === 'MATCHED' ? [{ label: 'Approve invoice for payment', icon: Check, tone: 'success' as const, onClick: () => void act(() => admissionsApi.approveProcurementSupplierInvoice(invoice.id), 'Invoice approved for payment.') }] : []),
                ...((canApprove || canManage) && invoice.status === 'APPROVED_FOR_PAYMENT' ? [{ label: 'Record invoice payment', icon: CreditCard, tone: 'success' as const, onClick: () => settle(invoice) }] : []),
              ]} /></td>
            </tr>
          })}</tbody>
      </table></div>
    </Card>
  </div>
}
