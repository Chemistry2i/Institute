import { useEffect, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { Link } from 'react-router-dom'
import { CreditCard, FileText, Plus, RotateCcw } from 'lucide-react'
import { admissionsApi, type ApiAccountStatement, type ApiAdjustment, type ApiFeeSchedule, type ApiInvoice, type ApiPayment, type ApiRefund, type ApiReconciliationBatch } from '../admissions-api'
import { useAppContext } from '../app-context'
import { Badge, Button, Card, ErrorState, KpiCard, OverviewSkeleton, TableEmptyRow, TableSkeleton } from './ui'
import { EntitySearchSelect, StudentSearchSelect as BaseStudentSearchSelect, type StudentSearchOption } from './EntitySearchSelect'
import { ModalShell } from './ModuleWorkspace'

const currencyInput = (form: FormData, key: string) => String(form.get(key)).trim().toUpperCase()

function StudentSearchSelect({ label, name, onSelect, selectedStudent, required, placeholder }: {
  label: string
  name: string
  onSelect?: (student: StudentSearchOption | null) => void
  selectedStudent?: StudentSearchOption | null
  required?: boolean
  placeholder?: string
}) {
  return <BaseStudentSearchSelect
    label={label}
    name={name}
    onSelect={onSelect}
    selectedStudent={selectedStudent}
    required={required}
    placeholder={placeholder ?? 'Search by student name or number'}
    lookup={admissionsApi.financeStudentLookup}
  />
}

export function LiveFinance({ path }: { path: string }) {
  const { can } = useAppContext()
  const [loading,setLoading]=useState(true)
  const [error,setError]=useState('')
  const [refreshKey,setRefreshKey]=useState(0)
  const [schedules,setSchedules]=useState<ApiFeeSchedule[]>([])
  const [invoices,setInvoices]=useState<ApiInvoice[]>([])
  const [refunds,setRefunds]=useState<ApiRefund[]>([])
  const [adjustments,setAdjustments]=useState<ApiAdjustment[]>([])
  const [statement,setStatement]=useState<ApiAccountStatement|null>(null)
  const [payments,setPayments]=useState<ApiPayment[]>([])
  const [activePaymentId,setActivePaymentId]=useState('')
  const [allocationStudentId,setAllocationStudentId]=useState('')
  const [paymentStudent,setPaymentStudent]=useState<StudentSearchOption|null>(null)
  const [allocationStudent,setAllocationStudent]=useState<StudentSearchOption|null>(null)
  const [allocationPayments,setAllocationPayments]=useState<ApiPayment[]>([])
  const [allocationLookupVersion,setAllocationLookupVersion]=useState(0)
  const [periods,setPeriods]=useState<Awaited<ReturnType<typeof admissionsApi.financeAcademicPeriods>>>([])
  const [programmes,setProgrammes]=useState<Awaited<ReturnType<typeof admissionsApi.financeProgrammes>>>([])
  const [reconciliationRows,setReconciliationRows]=useState<number[]>([0])
  const [nextReconciliationRow,setNextReconciliationRow]=useState(1)
  const [batch,setBatch]=useState<ApiReconciliationBatch|null>(null)
  const [refundDecisionNote,setRefundDecisionNote]=useState('')
  const [adjustmentDecisionNote,setAdjustmentDecisionNote]=useState('')
  const [dialog,setDialog]=useState<'schedule'|'invoice'|'payment'|'allocate'|'import'|'refund'|'adjustment'|null>(null)

  useEffect(()=>{
    let active=true
    setLoading(true);setError('')
    void (async()=>{
      try{
        if(path==='/finance'||path==='/finance/billing'){
          const [feeRows,invoiceRows,refundRows,periodRows,programmeRows]=await Promise.all([
            admissionsApi.financeFeeSchedules(),
            admissionsApi.financeInvoices(),
            admissionsApi.pendingFinanceRefunds(),
            path==='/finance/billing'?admissionsApi.financeAcademicPeriods():Promise.resolve([]),
            path==='/finance/billing'?admissionsApi.financeProgrammes():Promise.resolve([]),
          ])
          if(active){setSchedules(feeRows);setInvoices(invoiceRows);setRefunds(refundRows);setPeriods(periodRows);setProgrammes(programmeRows)}
        }else if(path==='/finance/refunds'){
          const [refundRows,adjustmentRows]=await Promise.all([admissionsApi.financeRefunds(),admissionsApi.financeAdjustments()])
          if(active){setRefunds(refundRows);setAdjustments(adjustmentRows)}
        }else if(path==='/finance/accounts'||path==='/finance/reconciliation'){
          const invoiceRows=await admissionsApi.financeInvoices()
          if(active)setInvoices(invoiceRows)
        }
      }catch(reason){if(active)setError(reason instanceof Error?reason.message:'Finance records could not be loaded')}
      finally{if(active)setLoading(false)}
    })()
    return()=>{active=false}
  },[path,refreshKey])

  useEffect(()=>{
    let active=true
    setAllocationPayments([])
    if(!allocationStudentId)return()=>{active=false}
    void admissionsApi.financePayments(allocationStudentId)
      .then(rows=>{if(active)setAllocationPayments(rows)})
      .catch(reason=>{if(active)toast.error(reason instanceof Error?reason.message:'Student payments could not be loaded')})
    return()=>{active=false}
  },[allocationStudentId,allocationLookupVersion])

  if(!can('finance.view'))return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have access to finance records.</p></Card>
  const refresh=()=>setRefreshKey(value=>value+1)
  const createSchedule=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    const items=String(form.get('items')).split('\n').map(line=>line.trim()).filter(Boolean).map(line=>{
      const [code,description,amount]=line.split('|').map(value=>value.trim())
      return {code,description,amount:Number(amount)}
    })
    try{
      await admissionsApi.createFinanceFeeSchedule({code:String(form.get('code')).trim(),name:String(form.get('name')).trim(),academicPeriodId:String(form.get('academicPeriodId')).trim(),programmeId:String(form.get('programmeId')).trim()||undefined,currency:currencyInput(form,'currency'),items})
      toast.success('Fee schedule created');setDialog(null);refresh()
    }catch(reason){toast.error(reason instanceof Error?reason.message:'Fee schedule could not be created')}
  }
  const createInvoice=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    try{await admissionsApi.createFinanceInvoice({invoiceNumber:String(form.get('invoiceNumber')).trim(),studentId:String(form.get('studentId')).trim(),feeScheduleId:String(form.get('feeScheduleId')),dueOn:String(form.get('dueOn'))});toast.success('Draft invoice created');setDialog(null);refresh()}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Invoice could not be created')}
  }
  const postInvoice=async(id:string)=>{try{await admissionsApi.postFinanceInvoice(id);toast.success('Invoice posted to ledger');refresh()}catch(reason){toast.error(reason instanceof Error?reason.message:'Invoice could not be posted')}}
  const recordPayment=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    try{
      const sponsorEmail=String(form.get('sponsorEmail')).trim()
      const payment=await admissionsApi.recordFinancePayment({paymentReference:String(form.get('paymentReference')).trim(),idempotencyKey:String(form.get('idempotencyKey')).trim(),studentId:String(form.get('studentId')).trim(),currency:currencyInput(form,'currency'),amount:Number(form.get('amount')),paymentMethod:String(form.get('paymentMethod')),sponsorEmail:sponsorEmail||undefined})
      setAllocationStudent(paymentStudent);setAllocationStudentId(payment.studentId);setActivePaymentId(payment.id);setAllocationLookupVersion(value=>value+1);toast.success('Payment receipt recorded; funds remain unapplied until allocated');setDialog(null);refresh()
    }catch(reason){toast.error(reason instanceof Error?reason.message:'Payment could not be recorded')}
  }
  const allocate=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget);const id=String(form.get('paymentId')).trim()
    try{const payment=await admissionsApi.allocateFinancePayment(id,String(form.get('invoiceId')),Number(form.get('amount')));setActivePaymentId(payment.unappliedAmount>0?payment.id:'');setAllocationLookupVersion(value=>value+1);toast.success('Payment allocation posted');setDialog(null);refresh()}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Payment could not be allocated')}
  }
  const loadStatement=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget);const id=String(form.get('studentId')).trim();const currency=currencyInput(form,'currency')
    try{const [account,paymentRows]=await Promise.all([admissionsApi.financeStatement(id,currency),admissionsApi.financePayments(id)]);setStatement(account);setPayments(paymentRows)}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Student statement could not be loaded')}
  }
  const refund=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    try{await admissionsApi.requestFinanceRefund({studentId:String(form.get('studentId')).trim(),currency:currencyInput(form,'currency'),amount:Number(form.get('amount')),reason:String(form.get('reason')).trim(),idempotencyKey:String(form.get('idempotencyKey')).trim()});toast.success('Refund request submitted');setDialog(null);refresh()}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Refund request could not be submitted')}
  }
  const adjustment=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    try{await admissionsApi.createFinanceAdjustment({studentId:String(form.get('studentId')).trim(),currency:currencyInput(form,'currency'),amount:Number(form.get('amount')),type:String(form.get('type')) as 'CREDIT'|'DEBIT',reason:String(form.get('reason')).trim(),idempotencyKey:String(form.get('idempotencyKey')).trim()});toast.success('Adjustment submitted for approval');setDialog(null);refresh()}
    catch(reason){toast.error(reason instanceof Error?reason.message:'Adjustment could not be submitted')}
  }
  const decideRefund=async(id:string,approved:boolean)=>{
    if(!refundDecisionNote.trim()){toast.error('Enter a refund decision reason');return}
    try{await admissionsApi.decideFinanceRefund(id,approved,refundDecisionNote.trim());toast.success(approved?'Refund approved':'Refund rejected');setRefundDecisionNote('');refresh()}catch(reason){toast.error(reason instanceof Error?reason.message:'Refund decision failed')}
  }
  const decideAdjustment=async(id:string,approved:boolean)=>{
    if(!adjustmentDecisionNote.trim()){toast.error('Enter an adjustment decision reason');return}
    try{await admissionsApi.decideFinanceAdjustment(id,approved,adjustmentDecisionNote.trim());toast.success(approved?'Adjustment approved and posted':'Adjustment rejected');setAdjustmentDecisionNote('');refresh()}catch(reason){toast.error(reason instanceof Error?reason.message:'Adjustment decision failed')}
  }
  const reversePayment=async(payment:ApiPayment)=>{
    const reason=window.prompt(`Reverse unapplied payment ${payment.paymentReference}. Enter the reason:`)?.trim()
    if(!reason)return
    try{await admissionsApi.reverseFinancePayment(payment.id,reason,crypto.randomUUID());toast.success('Payment reversal posted');refresh()}
    catch(error){toast.error(error instanceof Error?error.message:'Payment could not be reversed')}
  }
  const importReconciliation=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    try{
      const transactions=reconciliationRows.map((key)=>({
        externalReference:String(form.get(`externalReference-${key}`)).trim(),
        studentId:String(form.get(`studentId-${key}`)).trim(),
        invoiceNumber:String(form.get(`invoiceNumber-${key}`)).trim()||undefined,
        amount:Number(form.get(`amount-${key}`)),
        paymentMethod:String(form.get(`paymentMethod-${key}`)),
        sponsorEmail:String(form.get(`sponsorEmail-${key}`)).trim()||undefined,
      }))
      const result=await admissionsApi.importFinanceReconciliation({idempotencyKey:String(form.get('idempotencyKey')).trim(),currency:currencyInput(form,'currency'),transactions})
      setBatch(result);toast.success('Reconciliation import processed');setDialog(null)
    }catch(reason){toast.error(reason instanceof Error?reason.message:'Import must contain valid JSON transaction rows')}
  }

  if(error)return <ErrorState title="Finance data unavailable" description={error} onRetry={refresh}/>
  return <section className="live-academic-page">
    <header className="live-module-heading live-module-heading-actions-only"><Button variant="outline" onClick={refresh}>Refresh</Button></header>
    {loading?(path==='/finance'?<OverviewSkeleton label="Loading finance overview"/>:<TableSkeleton rows={5} columns={5} label="Loading finance records"/>):
      path==='/finance/billing'?<>
        <div className="live-module-action-row"><Button onClick={()=>setDialog('schedule')}><Plus size={14}/>Create fee schedule</Button><Button variant="outline" onClick={()=>setDialog('invoice')} disabled={!schedules.length}><Plus size={14}/>Create invoice</Button></div>
        {dialog==='schedule'&&<ModalShell title="Create fee schedule" description="Define charges for an academic period. Each fee item must be entered as code, description, and amount." icon={<CreditCard size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="create-fee-schedule">Save schedule</Button></>}>
          <form id="create-fee-schedule" onSubmit={createSchedule}><div className="live-form-grid">
            <label className="live-field"><span>Schedule code</span><input name="code" required maxLength={30}/></label><label className="live-field"><span>Name</span><input name="name" required maxLength={150}/></label>
            <EntitySearchSelect label="Academic period" name="academicPeriodId" options={periods.map(row=>({value:row.id,label:`${row.academicYear} · ${row.semester.replace('_',' ')}`,detail:`${row.startsOn} – ${row.endsOn}`}))} required emptyMessage="No academic periods are available."/>
            <EntitySearchSelect label="Programme (optional)" name="programmeId" options={programmes.map(row=>({value:row.id,label:`${row.code} — ${row.name}`,detail:row.faculty}))} emptyMessage="No programmes are available."/>
            <label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label>
            <label className="live-field"><span>Fee items</span><textarea name="items" rows={4} required placeholder={'TUITION | Tuition fees | 1200000\\nREG | Registration fee | 50000'}/></label>
          </div><p className="live-form-hint">One item per line: code | description | amount. Amounts use decimal precision.</p></form>
        </ModalShell>}
        {dialog==='invoice'&&<ModalShell title="Create student invoice" description="Create a draft invoice for a student using an existing fee schedule." icon={<FileText size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="create-student-invoice">Create draft invoice</Button></>}>
          <form id="create-student-invoice" onSubmit={createInvoice}><div className="live-form-grid">
            <label className="live-field"><span>Invoice number</span><input name="invoiceNumber" required maxLength={40}/></label><StudentSearchSelect label="Student" name="studentId" required/>
            <label className="live-field"><span>Fee schedule</span><select name="feeScheduleId" required defaultValue=""><option value="" disabled>Select schedule</option>{schedules.map(row=><option value={row.id} key={row.id}>{row.code} — {row.name}</option>)}</select></label>
            <label className="live-field"><span>Due date</span><input name="dueOn" type="date" required/></label>
          </div></form>
        </ModalShell>}
        <Card className="live-table-card"><div className="live-form-heading"><strong>Fee schedules</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Schedule</th><th>Period</th><th>Currency</th><th>Items</th><th>Total</th></tr></thead><tbody>{schedules.length===0?<TableEmptyRow colSpan={5} message="No fee schedules configured."/>:schedules.map(row=><tr key={row.id}><td><strong>{row.name}</strong><small>{row.code}</small></td><td>{row.academicPeriodId}</td><td>{row.currency}</td><td>{row.items.length}</td><td>{row.items.reduce((sum,item)=>sum+item.amount,0).toLocaleString()}</td></tr>)}</tbody></table></div></Card>
        <InvoiceTable invoices={invoices} onPost={postInvoice}/>
      </>:
      path==='/finance/reconciliation'?<>
        <div className="live-module-action-row"><Button onClick={()=>setDialog('payment')}><Plus size={14}/>Record payment</Button><Button variant="outline" onClick={()=>setDialog('allocate')}><CreditCard size={14}/>Allocate funds</Button><Button variant="outline" onClick={()=>setDialog('import')}><FileText size={14}/>Import transactions</Button></div>
        {dialog==='payment'&&<ModalShell title="Record payment receipt" description="Record funds received for a student. Funds remain unapplied until allocated to a posted invoice." icon={<CreditCard size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="record-payment">Record payment</Button></>}>
          <form id="record-payment" onSubmit={recordPayment}><div className="live-form-grid">
            <label className="live-field"><span>Payment reference</span><input name="paymentReference" required maxLength={60}/></label><label className="live-field"><span>Idempotency key</span><input name="idempotencyKey" required maxLength={100}/></label>
            <StudentSearchSelect label="Student" name="studentId" selectedStudent={paymentStudent} onSelect={setPaymentStudent} required/><label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label>
            <label className="live-field"><span>Amount</span><input name="amount" type="number" min="0.0001" step="0.0001" required/></label><label className="live-field"><span>Payment method</span><select name="paymentMethod"><option>Bank transfer</option><option>Cash</option><option>Mobile money</option><option>Cheque</option><option>Other</option></select></label>
            <label className="live-field"><span>Sponsor payer email (optional)</span><input name="sponsorEmail" type="email" maxLength={180} placeholder="Must have active consent for this student"/></label>
          </div></form>
        </ModalShell>}
        {dialog==='allocate'&&<ModalShell title="Allocate received funds" description="Apply unapplied payment funds to an outstanding posted invoice." icon={<CreditCard size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="allocate-payment">Allocate payment</Button></>}>
          <form id="allocate-payment" onSubmit={allocate}><div className="live-form-grid">
            <StudentSearchSelect label="Student with received payment" name="allocationStudentSelection" selectedStudent={allocationStudent} onSelect={student=>{setAllocationStudent(student);setAllocationStudentId(student?.id??'');setActivePaymentId('')}} required/>
            <EntitySearchSelect label="Payment receipt" name="paymentId" value={activePaymentId} options={allocationPayments.filter(row=>!row.reversed&&row.unappliedAmount>0).map(row=>({value:row.id,label:row.paymentReference,detail:`${row.amount.toLocaleString()} ${row.currency} · ${row.unappliedAmount.toLocaleString()} unapplied · ${new Date(row.receivedAt).toLocaleDateString()}`}))} onChange={setActivePaymentId} required emptyMessage="No unapplied payment receipts found for this student." placeholder="Search the selected student's payments"/>
            <label className="live-field"><span>Posted invoice</span><select name="invoiceId" required defaultValue=""><option value="" disabled>Select invoice</option>{invoices.filter(row=>row.studentId===allocationStudentId&&row.status==='POSTED'&&row.outstanding>0).map(row=><option value={row.id} key={row.id}>{row.invoiceNumber} — {row.outstanding} {row.currency}</option>)}</select></label>
            <label className="live-field"><span>Allocation amount</span><input name="amount" type="number" min="0.0001" step="0.0001" required/></label>
          </div></form>
        </ModalShell>}
        {dialog==='import'&&<ModalShell title="Import bank or mobile-money transactions" description="Reconcile each imported transaction against a student and optional invoice. Import requests are idempotent." icon={<FileText size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="import-reconciliation">Import and reconcile</Button></>}>
          <form id="import-reconciliation" onSubmit={importReconciliation}><div className="live-form-grid">
          <label className="live-field"><span>Import idempotency key</span><input name="idempotencyKey" required maxLength={100}/></label><label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label>
        </div>
        <div className="reconciliation-import-rows">
          {reconciliationRows.map(key=><div className="reconciliation-import-row" key={key}>
            <label className="live-field"><span>External reference</span><input name={`externalReference-${key}`} required maxLength={100}/></label>
            <StudentSearchSelect label="Student" name={`studentId-${key}`} required/>
            <label className="live-field"><span>Invoice number (optional)</span><input name={`invoiceNumber-${key}`} maxLength={40}/></label>
            <label className="live-field"><span>Amount</span><input name={`amount-${key}`} type="number" min="0.0001" step="0.0001" required/></label>
            <label className="live-field"><span>Payment method</span><select name={`paymentMethod-${key}`}><option>Bank transfer</option><option>Cash</option><option>Mobile money</option><option>Cheque</option><option>Other</option></select></label>
            <label className="live-field"><span>Sponsor payer email (optional)</span><input name={`sponsorEmail-${key}`} type="email" maxLength={180}/></label>
            {reconciliationRows.length>1&&<Button type="button" variant="outline" size="sm" onClick={()=>setReconciliationRows(rows=>rows.filter(row=>row!==key))}>Remove transaction</Button>}
          </div>)}
        </div>
        <div className="settings-actions"><Button type="button" variant="outline" onClick={()=>{setReconciliationRows(rows=>[...rows,nextReconciliationRow]);setNextReconciliationRow(value=>value+1)}}>Add transaction</Button></div></form>
        </ModalShell>}
        {batch&&<Card className="live-table-card"><div className="live-form-heading"><strong>Import {batch.idempotencyKey}</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Reference</th><th>Student</th><th>Amount</th><th>State</th><th>Note</th></tr></thead><tbody>{batch.items.length ? batch.items.map(row=><tr key={row.externalReference}><td>{row.externalReference}</td><td>{row.studentId??'—'}</td><td>{row.amount} {batch.currency}</td><td><Badge tone={row.status==='MATCHED'?'success':'warning'}>{row.status}</Badge></td><td>{row.message}</td></tr>) : <TableEmptyRow colSpan={5} message="No transactions in this import batch." />}</tbody></table></div></Card>}
      </>:
      path==='/finance/accounts'?<>
        <Card className="live-form-card"><form onSubmit={loadStatement}><div className="live-form-heading"><strong>Load student account</strong></div><div className="live-form-grid"><StudentSearchSelect label="Student" name="studentId" required/><label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label></div><Button type="submit">Load statement</Button></form></Card>
        {statement&&<><Card className="live-table-card"><div className="live-form-heading"><strong>Account balance: {statement.balance.toLocaleString()} {statement.currency}</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Posted</th><th>Entry</th><th>Source</th><th>Description</th><th>Amount</th></tr></thead><tbody>{statement.entries.length===0?<TableEmptyRow colSpan={5} message="No posted ledger entries."/>:statement.entries.map(row=><tr key={row.id}><td>{new Date(row.postedAt).toLocaleString()}</td><td><Badge tone={row.entryType==='DEBIT'?'warning':'success'}>{row.entryType}</Badge></td><td>{row.sourceType}</td><td>{row.description}</td><td>{row.amount.toLocaleString()} {row.currency}</td></tr>)}</tbody></table></div></Card>
        <Card className="live-table-card"><div className="live-form-heading"><strong>Receipts and unapplied funds</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Reference</th><th>Received</th><th>Method</th><th>Amount</th><th>Unapplied</th><th>Action</th></tr></thead><tbody>{payments.length===0?<TableEmptyRow colSpan={6} message="No payment receipts."/>:payments.map(row=><tr key={row.id}><td>{row.paymentReference}<small>{row.id}</small></td><td>{new Date(row.receivedAt).toLocaleDateString()}</td><td>{row.paymentMethod}</td><td>{row.amount.toLocaleString()} {row.currency}</td><td>{row.unappliedAmount.toLocaleString()} {row.currency}</td><td>{can('finance.approve')&&!row.reversed&&row.unappliedAmount===row.amount&&<Button size="sm" variant="outline" onClick={()=>void reversePayment(row)}>Reverse payment</Button>}</td></tr>)}</tbody></table></div></Card></>}
      </>:
      path==='/finance/refunds'?<>
        <div className="live-module-action-row"><Button onClick={()=>setDialog('refund')}><Plus size={14}/>Request refund</Button><Button variant="outline" onClick={()=>setDialog('adjustment')}><Plus size={14}/>Request adjustment</Button></div>
        {dialog==='refund'&&<ModalShell title="Request finance refund" description="Submit a refund request for independent approval. Approved refunds post a debit to the student's ledger." icon={<RotateCcw size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="request-refund">Submit request</Button></>}>
          <form id="request-refund" onSubmit={refund}><div className="live-form-grid">
            <StudentSearchSelect label="Student" name="studentId" required/><label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label>
            <label className="live-field"><span>Amount</span><input name="amount" type="number" min="0.0001" step="0.0001" required/></label><label className="live-field"><span>Idempotency key</span><input name="idempotencyKey" required maxLength={100}/></label>
            <label className="live-field"><span>Reason</span><input name="reason" required maxLength={500}/></label>
          </div></form>
        </ModalShell>}
        {dialog==='adjustment'&&<ModalShell title="Request account adjustment" description="Submit a credit or debit adjustment for independent approval and audit review." icon={<CreditCard size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="request-account-adjustment">Submit adjustment</Button></>}>
          <form id="request-account-adjustment" onSubmit={adjustment}><div className="live-form-grid">
            <StudentSearchSelect label="Student" name="studentId" required/><label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label>
            <label className="live-field"><span>Type</span><select name="type"><option value="CREDIT">Credit</option><option value="DEBIT">Debit</option></select></label><label className="live-field"><span>Amount</span><input name="amount" type="number" min="0.0001" step="0.0001" required/></label>
            <label className="live-field"><span>Idempotency key</span><input name="idempotencyKey" required maxLength={100}/></label><label className="live-field"><span>Reason</span><input name="reason" required maxLength={500}/></label>
          </div></form>
        </ModalShell>}
        <Card className="live-table-card"><div className="live-form-heading"><strong>Refund decisions</strong></div><label className="live-field decision-reason-form"><span>Refund decision reason (required)</span><textarea value={refundDecisionNote} onChange={event=>setRefundDecisionNote(event.target.value)} maxLength={500} required placeholder="Explain approval or rejection and the ledger next step"/></label><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Student</th><th>Amount</th><th>Request</th><th>Outcome / review</th><th>Action</th></tr></thead><tbody>{refunds.length===0?<TableEmptyRow colSpan={5} message="No refund requests."/>:refunds.map(row=><tr key={row.id}><td>{row.studentId}</td><td>{row.amount.toLocaleString()} {row.currency}</td><td>{row.reason}</td><td><Badge tone={row.status==='APPROVED'?'success':row.status==='REJECTED'?'warning':'neutral'}>{row.status}</Badge>{row.reviewedAt&&<small>{row.reviewedBy ?? 'Reviewer'} · {new Date(row.reviewedAt).toLocaleString()}</small>}{row.decisionNote&&<small>{row.decisionNote}</small>}{row.status==='APPROVED'&&<small>Next: debit posted to student ledger.</small>}{row.status==='REJECTED'&&<small>Next: no ledger posting; credit remains.</small>}{row.status==='PENDING'&&<small>Next: awaiting approval.</small>}</td><td>{row.status==='PENDING'&&can('finance.approve')&&<><Button size="sm" onClick={()=>void decideRefund(row.id,true)}>Approve</Button>{' '}<Button size="sm" variant="outline" onClick={()=>void decideRefund(row.id,false)}>Reject</Button></>}</td></tr>)}</tbody></table></div></Card>
        <Card className="live-table-card"><div className="live-form-heading"><strong>Adjustment decisions</strong></div><label className="live-field decision-reason-form"><span>Adjustment decision reason (required)</span><textarea value={adjustmentDecisionNote} onChange={event=>setAdjustmentDecisionNote(event.target.value)} maxLength={500} required placeholder="Explain approval or rejection and the ledger next step"/></label><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Student</th><th>Type</th><th>Amount</th><th>Request</th><th>Outcome / review</th><th>Action</th></tr></thead><tbody>{adjustments.length===0?<TableEmptyRow colSpan={6} message="No adjustments."/>:adjustments.map(row=><tr key={row.id}><td>{row.studentId}</td><td>{row.type}</td><td>{row.amount.toLocaleString()} {row.currency}</td><td>{row.reason}</td><td><Badge tone={row.status==='APPROVED'?'success':row.status==='REJECTED'?'warning':'neutral'}>{row.status}</Badge>{row.reviewedAt&&<small>{row.reviewedBy ?? 'Reviewer'} · {new Date(row.reviewedAt).toLocaleString()}</small>}{row.decisionNote&&<small>{row.decisionNote}</small>}{row.status==='APPROVED'&&<small>Next: adjustment ledger entry posted.</small>}{row.status==='REJECTED'&&<small>Next: no ledger posting.</small>}{row.status==='PENDING'&&<small>Next: awaiting approval.</small>}</td><td>{row.status==='PENDING'&&can('finance.approve')&&<><Button size="sm" onClick={()=>void decideAdjustment(row.id,true)}>Approve</Button>{' '}<Button size="sm" variant="outline" onClick={()=>void decideAdjustment(row.id,false)}>Reject</Button></>}</td></tr>)}</tbody></table></div></Card>
      </>:
      <FinanceOverview invoices={invoices} refunds={refunds}/>}
  </section>
}

function InvoiceTable({invoices,onPost}:{invoices:ApiInvoice[];onPost:(id:string)=>void}){
  return <Card className="live-table-card"><div className="live-form-heading"><strong>Invoices</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Invoice</th><th>Student</th><th>Total</th><th>Outstanding</th><th>Due</th><th>Status</th><th>Action</th></tr></thead><tbody>{invoices.length===0?<TableEmptyRow colSpan={7} message="No invoices created."/>:invoices.map(row=><tr key={row.id}><td>{row.invoiceNumber}</td><td>{row.studentId}</td><td>{row.totalAmount.toLocaleString()} {row.currency}</td><td>{row.outstanding.toLocaleString()} {row.currency}</td><td>{row.dueOn}</td><td><Badge tone={row.status==='POSTED'?'success':'neutral'}>{row.status}</Badge></td><td>{row.status==='DRAFT'&&<Button size="sm" onClick={()=>onPost(row.id)}>Post</Button>}</td></tr>)}</tbody></table></div></Card>
}

function FinanceOverview({invoices,refunds}:{invoices:ApiInvoice[];refunds:ApiRefund[]}){
  const totals=new Map<string,{billed:number;outstanding:number}>()
  invoices.filter(row=>row.status==='POSTED').forEach(row=>{
    const total=totals.get(row.currency)??{billed:0,outstanding:0}
    total.billed+=row.totalAmount;total.outstanding+=row.outstanding;totals.set(row.currency,total)
  })
  return <><div className="stats-grid module-kpi-strip">{[...totals].map(([currency,total])=><KpiCard key={currency} label={`${currency} posted billing`} value={total.billed.toLocaleString()} detail={`Allocated ${(total.billed-total.outstanding).toLocaleString()} · Outstanding ${total.outstanding.toLocaleString()}`} tone="blue" icon={CreditCard} />)}<KpiCard label="Refund requests" value={`${refunds.length}`} detail="Pending approval" tone="amber" icon={RotateCcw} /></div><InvoiceTable invoices={invoices} onPost={()=>{}}/><Link className="ui-button ui-button-primary" to="/finance/billing">Open billing</Link></>
}
