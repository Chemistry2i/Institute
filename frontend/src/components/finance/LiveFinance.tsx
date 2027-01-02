import { useEffect, useState, type FormEvent } from 'react'
import Papa from 'papaparse'
import toast from 'react-hot-toast'
import { Link, useSearchParams } from 'react-router-dom'
import { Check, CreditCard, Download, Eye, FileText, ListTree, Plus, RotateCcw, Send, Trash2, X } from 'lucide-react'
import { admissionsApi, type ApiAcademicUnit, type ApiAccountStatement, type ApiAdjustment, type ApiAcademicYearLookup, type ApiCampus, type ApiFeeSchedule, type ApiFinanceDashboardSummary, type ApiInstitutionalBudget, type ApiInvoice, type ApiPayment, type ApiPaymentAllocation, type ApiPaymentsReceivedTrend, type ApiProgrammeVersionLookup, type ApiRefund, type ApiRefundTransaction, type ApiReconciliationBatch, type ApiSemesterLookup } from '../../admissions-api'
import { downloadCsv } from '../../csv'
import { promptInput } from '../../lib/alerts'
import { createBrandedPdf } from '../../pdf-branding'
import { useAppContext } from '../../app-context'
import { financeItems } from '../../data'
import { Badge, Button, Card, ErrorState, KpiCard, OverviewSkeleton, SortableTableHeader, TableEmptyRow, TablePagination, TableRowActions, TableSkeleton, sortTableRows, type TableSortDirection } from '../shared/ui'
import { EntitySearchSelect, StudentSearchSelect as BaseStudentSearchSelect, type StudentSearchOption } from '../shared/EntitySearchSelect'
import { ModalShell } from '../shared/ModuleWorkspace'
import { Mt940ImportWorkspace } from './Mt940ImportWorkspace'
import { ImportFilePicker, readFileTextWithProgress, type ImportProgress } from '../shared/ImportFilePicker'
import { ModuleAnalyticsPanel } from '../shared/ModuleAnalyticsPanel'

const currencyInput = (form: FormData, key: string) => String(form.get(key)).trim().toUpperCase()
type ReconciliationImportRow = {
  externalReference: string
  studentId: string
  invoiceNumber?: string
  amount: number
  paymentMethod: string
  sponsorEmail?: string
}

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
  const [searchParams] = useSearchParams()
  const [loading,setLoading]=useState(true)
  const [error,setError]=useState('')
  const [refreshKey,setRefreshKey]=useState(0)
  const [schedules,setSchedules]=useState<ApiFeeSchedule[]>([])
  const [invoices,setInvoices]=useState<ApiInvoice[]>([])
  const [dashboardSummary,setDashboardSummary]=useState<ApiFinanceDashboardSummary|null>(null)
  const [paymentsReceivedTrend,setPaymentsReceivedTrend]=useState<ApiPaymentsReceivedTrend|null>(null)
  const [budgets,setBudgets]=useState<ApiInstitutionalBudget[]>([])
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
  const [academicYears,setAcademicYears]=useState<ApiAcademicYearLookup[]>([])
  const [semesters,setSemesters]=useState<ApiSemesterLookup[]>([])
  const [programmeVersions,setProgrammeVersions]=useState<ApiProgrammeVersionLookup[]>([])
  const [selectedFeeProgrammes,setSelectedFeeProgrammes]=useState<string[]>([])
  const [feeAcademicYearId,setFeeAcademicYearId]=useState('')
  const [refundDetailsFor,setRefundDetailsFor]=useState<ApiRefund|null>(null)
  const [refundTransactions,setRefundTransactions]=useState<ApiRefundTransaction[]>([])
  const [refundTransactionsLoading,setRefundTransactionsLoading]=useState(false)
  const [refundTransactionsError,setRefundTransactionsError]=useState('')
  const [adjustmentDetailsFor,setAdjustmentDetailsFor]=useState<ApiAdjustment|null>(null)
  const [academicUnits,setAcademicUnits]=useState<ApiAcademicUnit[]>([])
  const [campuses,setCampuses]=useState<ApiCampus[]>([])
  const [reconciliationRows,setReconciliationRows]=useState<number[]>([0])
  const [nextReconciliationRow,setNextReconciliationRow]=useState(1)
  const [reconciliationFile,setReconciliationFile]=useState<File|null>(null)
  const [reconciliationFileRows,setReconciliationFileRows]=useState<ReconciliationImportRow[]|null>(null)
  const [validatingReconciliationFile,setValidatingReconciliationFile]=useState(false)
  const [importingReconciliation,setImportingReconciliation]=useState(false)
  const [reconciliationProgress,setReconciliationProgress]=useState<ImportProgress|null>(null)
  const [batch,setBatch]=useState<ApiReconciliationBatch|null>(null)
  const [allPayments,setAllPayments]=useState<ApiPayment[]>([])
  const [allAllocations,setAllAllocations]=useState<ApiPaymentAllocation[]>([])
  const [selectedPayment,setSelectedPayment]=useState<ApiPayment|null>(null)
  const [reconciliationBatches,setReconciliationBatches]=useState<ApiReconciliationBatch[]>([])
  const [refundDecisionNote,setRefundDecisionNote]=useState('')
  const [adjustmentDecisionNote,setAdjustmentDecisionNote]=useState('')
  const [dialog,setDialog]=useState<'schedule'|'invoice'|'payment'|'allocate'|'import'|'statement'|'refund'|'adjustment'|null>(null)
  const [feeItemRows,setFeeItemRows]=useState<number[]>([0])
  const [nextFeeItemRow,setNextFeeItemRow]=useState(1)
  const [scheduleQuery,setScheduleQuery]=useState('')
  const [scheduleCurrency,setScheduleCurrency]=useState('')
  const [schedulePage,setSchedulePage]=useState(0)
  const [schedulePageSize,setSchedulePageSize]=useState(10)
  const [paymentQuery,setPaymentQuery]=useState('')
  const [paymentCurrency,setPaymentCurrency]=useState('')
  const [paymentState,setPaymentState]=useState<'ALL'|'UNAPPLIED'|'APPLIED'|'REVERSED'>('ALL')
  const [paymentFrom,setPaymentFrom]=useState('')
  const [paymentTo,setPaymentTo]=useState('')
  const [paymentSortKey,setPaymentSortKey]=useState<'paymentReference'|'receivedAt'|'amount'|'unappliedAmount'>('receivedAt')
  const [paymentSortDir,setPaymentSortDir]=useState<TableSortDirection>('descending')
  const [paymentPage,setPaymentPage]=useState(0)
  const [paymentPageSize,setPaymentPageSize]=useState(10)
  const [allocQuery,setAllocQuery]=useState('')
  const [allocFrom,setAllocFrom]=useState('')
  const [allocTo,setAllocTo]=useState('')
  const [allocPage,setAllocPage]=useState(0)
  const [allocPageSize,setAllocPageSize]=useState(10)
  const [reconQuery,setReconQuery]=useState('')
  const [reconStatus,setReconStatus]=useState<'ALL'|'MATCHED'|'UNAPPLIED'|'UNMATCHED'>('ALL')
  const [reconCurrency,setReconCurrency]=useState('')
  const [reconFrom,setReconFrom]=useState('')
  const [reconTo,setReconTo]=useState('')
  const [reconPage,setReconPage]=useState(0)
  const [reconPageSize,setReconPageSize]=useState(10)
  const [refundQuery,setRefundQuery]=useState('')
  const [refundStatus,setRefundStatus]=useState<'ALL'|'PENDING'|'APPROVED'|'REJECTED'>('ALL')
  const [refundCurrency,setRefundCurrency]=useState('')
  const [refundFrom,setRefundFrom]=useState('')
  const [refundTo,setRefundTo]=useState('')
  const [refundSortKey,setRefundSortKey]=useState<'studentId'|'amount'|'status'|'reviewedAt'>('status')
  const [refundSortDir,setRefundSortDir]=useState<TableSortDirection>('ascending')
  const [refundPage,setRefundPage]=useState(0)
  const [refundPageSize,setRefundPageSize]=useState(10)
  const [adjQuery,setAdjQuery]=useState('')
  const [adjStatus,setAdjStatus]=useState<'ALL'|'PENDING'|'APPROVED'|'REJECTED'>('ALL')
  const [adjCurrency,setAdjCurrency]=useState('')
  const [adjFrom,setAdjFrom]=useState('')
  const [adjTo,setAdjTo]=useState('')
  const [adjSortKey,setAdjSortKey]=useState<'studentId'|'amount'|'status'|'reviewedAt'>('status')
  const [adjSortDir,setAdjSortDir]=useState<TableSortDirection>('ascending')
  const [adjPage,setAdjPage]=useState(0)
  const [adjPageSize,setAdjPageSize]=useState(10)

  useEffect(()=>{
    let active=true
    setLoading(true);setError('')
    void (async()=>{
      try{
        if(path==='/finance'||path==='/finance/billing'){
          const [feeRows,invoiceRows,refundRows,periodRows,programmeRows,unitRows,campusRows,summary,budgetRows,paymentTrend,yearRows,semesterRows,versionRows]=await Promise.all([
            admissionsApi.financeFeeSchedules(),
            admissionsApi.financeInvoices(),
            admissionsApi.pendingFinanceRefunds(),
            path==='/finance/billing'?admissionsApi.financeAcademicPeriods():Promise.resolve([]),
            path==='/finance/billing'?admissionsApi.financeProgrammes():Promise.resolve([]),
            path==='/finance/billing'?admissionsApi.financeAcademicUnits():Promise.resolve([]),
            path==='/finance/billing'?admissionsApi.financeCampuses():Promise.resolve([]),
            path==='/finance'?admissionsApi.financeDashboardSummary():Promise.resolve(null),
            path==='/finance'?admissionsApi.institutionalBudgets():Promise.resolve([]),
            path==='/finance'?admissionsApi.financePaymentsReceivedTrend():Promise.resolve(null),
            path==='/finance/billing'?admissionsApi.financeAcademicYears().catch(()=>[] as ApiAcademicYearLookup[]):Promise.resolve([] as ApiAcademicYearLookup[]),
            path==='/finance/billing'?admissionsApi.financeSemesters().catch(()=>[] as ApiSemesterLookup[]):Promise.resolve([] as ApiSemesterLookup[]),
            path==='/finance/billing'?admissionsApi.financeProgrammeVersions().catch(()=>[] as ApiProgrammeVersionLookup[]):Promise.resolve([] as ApiProgrammeVersionLookup[]),
          ])
          if(active){setSchedules(feeRows);setInvoices(invoiceRows);setRefunds(refundRows);setPeriods(periodRows);setProgrammes(programmeRows);setAcademicUnits(unitRows.filter(unit=>unit.active));setCampuses(campusRows.filter(campus=>campus.active));setDashboardSummary(summary);setBudgets(budgetRows);setPaymentsReceivedTrend(paymentTrend);setAcademicYears(yearRows);setSemesters(semesterRows);setProgrammeVersions(versionRows)}
        }else if(path==='/finance/budgets'){
          const [budgetRows,periodRows,unitRows]=await Promise.all([
            admissionsApi.institutionalBudgets(),
            admissionsApi.financeAcademicPeriods(),
            admissionsApi.financeAcademicUnits(),
          ])
          if(active){setBudgets(budgetRows);setPeriods(periodRows);setAcademicUnits(unitRows.filter(unit=>unit.active))}
        }else if(path==='/finance/refunds'){
          const [refundRows,adjustmentRows]=await Promise.all([admissionsApi.financeRefunds(),admissionsApi.financeAdjustments()])
          if(active){setRefunds(refundRows);setAdjustments(adjustmentRows)}
        }else if(path==='/finance/accounts'||path==='/finance/reconciliation'){
          const [invoiceRows,paymentRows,allocationRows,batchRows]=await Promise.all([
            admissionsApi.financeInvoices(),
            path==='/finance/reconciliation'?admissionsApi.financeAllPayments():Promise.resolve([]),
            path==='/finance/reconciliation'?admissionsApi.financeAllocations():Promise.resolve([]),
            path==='/finance/reconciliation'?admissionsApi.financeReconciliationBatches():Promise.resolve([]),
          ])
          if(active){
            setInvoices(invoiceRows)
            setAllPayments(paymentRows)
            setAllAllocations(allocationRows)
            setReconciliationBatches(batchRows)
          }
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

  useEffect(()=>{
    if(!refundDetailsFor||refundDetailsFor.status!=='PAID_OUT'){
      setRefundTransactions([])
      setRefundTransactionsError('')
      setRefundTransactionsLoading(false)
      return
    }
    let active=true
    setRefundTransactions([])
    setRefundTransactionsError('')
    setRefundTransactionsLoading(true)
    void admissionsApi.financeRefundTransactions(refundDetailsFor.id)
      .then(rows=>{if(active)setRefundTransactions(rows)})
      .catch(reason=>{if(active)setRefundTransactionsError(reason instanceof Error?reason.message:'Refund transactions could not be loaded')})
      .finally(()=>{if(active)setRefundTransactionsLoading(false)})
    return()=>{active=false}
  },[refundDetailsFor])

  if(!can('finance.view'))return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have access to finance records.</p></Card>
  const refresh=()=>setRefreshKey(value=>value+1)
  const selectedFeeDurations=selectedFeeProgrammes
    .map(id=>programmes.find(programme=>programme.id===id)?.durationYears)
    .filter((duration):duration is number=>typeof duration==='number'&&duration>0)
  const feeScheduleYearLimit=selectedFeeProgrammes.length
    ?selectedFeeDurations.length===selectedFeeProgrammes.length?Math.min(...selectedFeeDurations):0
    :Math.max(0,...programmes.map(programme=>programme.durationYears))
  const feeScheduleYears=Array.from({length:feeScheduleYearLimit},(_,index)=>index+1)
  const createSchedule=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    const codes=form.getAll('itemCode').map(value=>String(value).trim())
    const descriptions=form.getAll('itemDescription').map(value=>String(value).trim())
    const amounts=form.getAll('itemAmount').map(value=>Number(value))
    const items=codes.map((code,index)=>({code,description:descriptions[index],amount:amounts[index]}))
    try{
      const programmeIds=form.getAll('programmeIds').map(value=>String(value).trim()).filter(Boolean)
      await admissionsApi.createFinanceFeeSchedule({
        code:String(form.get('code')).trim(),
        name:String(form.get('name')).trim(),
        academicPeriodId:String(form.get('academicPeriodId')).trim(),
        programmeId:programmeIds.length===1?programmeIds[0]:undefined,
        programmeIds:programmeIds.length>1?programmeIds:undefined,
        facultyId:String(form.get('facultyId')).trim()||undefined,
        departmentId:String(form.get('departmentId')).trim()||undefined,
        programmeVersionId:programmeIds.length===1?(String(form.get('programmeVersionId')).trim()||undefined):undefined,
        academicYearId:String(form.get('academicYearId')).trim()||undefined,
        semesterId:String(form.get('semesterId')).trim()||undefined,
        yearOfStudy:Number(form.get('yearOfStudy'))||undefined,
        studyMode:String(form.get('studyMode')).trim()||undefined,
        studentCategory:String(form.get('studentCategory')).trim()||undefined,
        campusId:String(form.get('campusId')).trim()||undefined,
        admissionCategory:String(form.get('admissionCategory')).trim()||undefined,
        currency:currencyInput(form,'currency'),
        items,
      })
      toast.success(programmeIds.length>1?`${programmeIds.length} fee schedules created (one per programme)`:'Fee schedule created');setDialog(null);setSelectedFeeProgrammes([]);setFeeAcademicYearId('');setFeeItemRows([0]);setNextFeeItemRow(1);refresh()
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
    try{const [account,paymentRows]=await Promise.all([admissionsApi.financeStatement(id,currency),admissionsApi.financePayments(id)]);setStatement(account);setPayments(paymentRows);setDialog(null);toast.success('Student account loaded')}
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
    const reason=await promptInput({
      title:`Reverse payment ${payment.paymentReference}`,
      label:'Reason for reversal',
      placeholder:'e.g. Duplicate payment or misallocated receipt',
      confirmText:'Reverse payment',
      tone:'danger',
      multiline:true,
    })
    if(!reason?.trim())return
    try{await admissionsApi.reverseFinancePayment(payment.id,reason.trim(),crypto.randomUUID());toast.success('Payment reversal posted');refresh()}
    catch(error){toast.error(error instanceof Error?error.message:'Payment could not be reversed')}
  }
  const importReconciliation=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault();const form=new FormData(event.currentTarget)
    setImportingReconciliation(true)
    setReconciliationProgress({percentage:0,label:'Submitting reconciliation batch'})
    try{
      const transactions=reconciliationFileRows ?? reconciliationRows.map((key)=>({
        externalReference:String(form.get(`externalReference-${key}`)).trim(),
        studentId:String(form.get(`studentId-${key}`)).trim(),
        invoiceNumber:String(form.get(`invoiceNumber-${key}`)).trim()||undefined,
        amount:Number(form.get(`amount-${key}`)),
        paymentMethod:String(form.get(`paymentMethod-${key}`)),
        sponsorEmail:String(form.get(`sponsorEmail-${key}`)).trim()||undefined,
      }))
      const result=await admissionsApi.importFinanceReconciliation(
        {idempotencyKey:String(form.get('idempotencyKey')).trim(),currency:currencyInput(form,'currency'),transactions},
        percentage=>setReconciliationProgress({
          percentage,
          label:percentage>=95?'Processing reconciliation batch':'Uploading transaction batch',
          detail:percentage>=95?'Transactions are uploaded; finance is reconciling them.':undefined,
        }))
      setBatch(result)
      const skippedDetails=result.skippedRows.slice(0,3).map(row=>`Row ${row.rowNumber}: ${row.reason}`).join(' · ')
      toast.success(`Reconciliation import processed; ${result.skippedRows.length} duplicate row(s) skipped.${skippedDetails?` ${skippedDetails}`:''}`)
      setDialog(null);setReconciliationFile(null);setReconciliationFileRows(null);setReconciliationProgress(null)
    }catch(reason){setReconciliationProgress(null);toast.error(reason instanceof Error?reason.message:'Import must contain valid JSON transaction rows')}
    finally{setImportingReconciliation(false)}
  }
  const validateReconciliationFile=async()=>{
    if(!reconciliationFile||validatingReconciliationFile)return
    setValidatingReconciliationFile(true)
    setReconciliationProgress({percentage:0,label:'Reading transaction CSV'})
    try{
      if(reconciliationFile.size>2_000_000)throw new Error('Import files must be smaller than 2 MB.')
      const contents=await readFileTextWithProgress(reconciliationFile,percentage=>setReconciliationProgress({
        percentage:percentage*0.5,
        label:'Reading transaction CSV',
      }))
      const parsedRows=await new Promise<Record<string,string>[]>((resolve,reject)=>Papa.parse<Record<string,string>>(contents,{
        header:true,skipEmptyLines:true,transformHeader:header=>header.trim().toLowerCase(),
        complete:result=>result.errors.length?reject(new Error(result.errors[0].message)):resolve(result.data),
      }))
      if(!parsedRows.length||parsedRows.length>500)throw new Error('Choose a CSV with 1 to 500 transaction rows.')
      const rows=parsedRows.map((record,index)=>{
        const externalReference=String(record.externalreference??'').trim()
        const studentId=String(record.studentid??'').trim()
        const invoiceNumber=String(record.invoicenumber??'').trim()
        const amount=Number(record.amount)
        const paymentMethodInput=String(record.paymentmethod??'').trim()
        const paymentMethod=['Bank transfer','Cash','Mobile money','Cheque','Other'].find(method=>method.toLowerCase()===paymentMethodInput.toLowerCase())
        const sponsorEmail=String(record.sponsoremail??'').trim()
        if(!externalReference||!studentId||!paymentMethod||!Number.isFinite(amount)||amount<=0)
          throw new Error(`Row ${index+2} needs an external reference, student ID, positive amount, and payment method.`)
        if(sponsorEmail&&!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(sponsorEmail))
          throw new Error(`Row ${index+2} has an invalid sponsor email.`)
        setReconciliationProgress({
          percentage:50+((index+1)/parsedRows.length)*50,
          label:'Validating transaction rows',
          detail:`${index+1} of ${parsedRows.length} rows checked`,
        })
        return {externalReference,studentId,...(invoiceNumber?{invoiceNumber}:{}),amount,paymentMethod,...(sponsorEmail?{sponsorEmail}:{})}
      })
      setReconciliationFileRows(rows)
      setReconciliationProgress(null)
      toast.success(`${rows.length} transaction row(s) validated.`)
    }catch(reason){setReconciliationFileRows(null);setReconciliationProgress(null);toast.error(reason instanceof Error?reason.message:'The reconciliation CSV could not be read.')}
    finally{setValidatingReconciliationFile(false)}
  }

  if(error)return <ErrorState title="Finance data unavailable" description={error} onRetry={refresh}/>
  const scheduleCurrencies=[...new Set(schedules.map(row=>row.currency))].sort()
  const filteredSchedules=schedules.filter(row=>
    (!scheduleQuery.trim()||`${row.name} ${row.code}`.toLowerCase().includes(scheduleQuery.trim().toLowerCase()))&&
    (!scheduleCurrency||row.currency===scheduleCurrency))
  const visibleSchedules=filteredSchedules.slice(schedulePage*schedulePageSize,(schedulePage+1)*schedulePageSize)

  const paymentCurrencies=[...new Set(allPayments.map(row=>row.currency))].sort()
  const filteredPayments=allPayments.filter(row=>{
    if(paymentQuery.trim()&&!`${row.paymentReference} ${row.studentId} ${row.paymentMethod} ${row.currency}`.toLowerCase().includes(paymentQuery.trim().toLowerCase()))return false
    if(paymentCurrency&&row.currency!==paymentCurrency)return false
    if(paymentState==='UNAPPLIED'&&(row.reversed||row.unappliedAmount<=0))return false
    if(paymentState==='APPLIED'&&(row.reversed||row.unappliedAmount>0))return false
    if(paymentState==='REVERSED'&&!row.reversed)return false
    const day=row.receivedAt.slice(0,10)
    if(paymentFrom&&day<paymentFrom)return false
    if(paymentTo&&day>paymentTo)return false
    return true
  })
  const sortedPayments=sortTableRows(filteredPayments,row=>row[paymentSortKey],paymentSortDir)
  const visiblePayments=sortedPayments.slice(paymentPage*paymentPageSize,(paymentPage+1)*paymentPageSize)
  const togglePaymentSort=(key:string)=>{
    const next=key as typeof paymentSortKey
    if(paymentSortKey===next)setPaymentSortDir(current=>current==='ascending'?'descending':'ascending')
    else{setPaymentSortKey(next);setPaymentSortDir('ascending')}
    setPaymentPage(0)
  }

  const filteredAllocations=allAllocations.filter(row=>{
    if(allocQuery.trim()&&!`${row.paymentId} ${row.invoiceId}`.toLowerCase().includes(allocQuery.trim().toLowerCase()))return false
    const day=row.allocatedAt.slice(0,10)
    if(allocFrom&&day<allocFrom)return false
    if(allocTo&&day>allocTo)return false
    return true
  })
  const visibleAllocations=filteredAllocations.slice(allocPage*allocPageSize,(allocPage+1)*allocPageSize)

  const reconRows=batch?[batch]:reconciliationBatches
  const reconItems=reconRows.flatMap(b=>b.items.map(item=>({...item,batchKey:b.idempotencyKey,currency:b.currency,createdAt:b.createdAt??''})))
  const reconSkippedRows=reconRows.flatMap(b=>b.skippedRows.map(row=>({...row,batchKey:b.idempotencyKey})))
  const reconCurrencies=[...new Set(reconItems.map(item=>item.currency))].sort()
  const filteredReconItems=reconItems.filter(item=>{
    if(reconQuery.trim()&&!`${item.externalReference} ${item.batchKey} ${item.studentId??''} ${item.invoiceNumber??''} ${item.message??''}`.toLowerCase().includes(reconQuery.trim().toLowerCase()))return false
    if(reconStatus!=='ALL'&&item.status!==reconStatus)return false
    if(reconCurrency&&item.currency!==reconCurrency)return false
    const day=item.createdAt.slice(0,10)
    if(reconFrom&&(!day||day<reconFrom))return false
    if(reconTo&&(!day||day>reconTo))return false
    return true
  })
  const visibleReconItems=filteredReconItems.slice(reconPage*reconPageSize,(reconPage+1)*reconPageSize)

  const refundCurrencies=[...new Set(refunds.map(row=>row.currency))].sort()
  const filteredRefunds=refunds.filter(row=>{
    if(refundQuery.trim()&&!`${row.studentId} ${row.reason} ${row.decisionNote??''}`.toLowerCase().includes(refundQuery.trim().toLowerCase()))return false
    if(refundStatus!=='ALL'&&row.status!==refundStatus)return false
    if(refundCurrency&&row.currency!==refundCurrency)return false
    const day=(row.reviewedAt??'').slice(0,10)
    if(refundFrom&&(!day||day<refundFrom))return false
    if(refundTo&&(!day||day>refundTo))return false
    return true
  })
  const sortedRefunds=sortTableRows(filteredRefunds,row=>refundSortKey==='amount'?row.amount:(row[refundSortKey]??''),refundSortDir)
  const visibleRefunds=sortedRefunds.slice(refundPage*refundPageSize,(refundPage+1)*refundPageSize)
  const toggleRefundSort=(key:string)=>{
    const next=key as typeof refundSortKey
    if(refundSortKey===next)setRefundSortDir(current=>current==='ascending'?'descending':'ascending')
    else{setRefundSortKey(next);setRefundSortDir('ascending')}
    setRefundPage(0)
  }

  const adjCurrencies=[...new Set(adjustments.map(row=>row.currency))].sort()
  const filteredAdjustments=adjustments.filter(row=>{
    if(adjQuery.trim()&&!`${row.studentId} ${row.type} ${row.reason} ${row.decisionNote??''}`.toLowerCase().includes(adjQuery.trim().toLowerCase()))return false
    if(adjStatus!=='ALL'&&row.status!==adjStatus)return false
    if(adjCurrency&&row.currency!==adjCurrency)return false
    const day=(row.reviewedAt??'').slice(0,10)
    if(adjFrom&&(!day||day<adjFrom))return false
    if(adjTo&&(!day||day>adjTo))return false
    return true
  })
  const sortedAdjustments=sortTableRows(filteredAdjustments,row=>adjSortKey==='amount'?row.amount:(row[adjSortKey]??''),adjSortDir)
  const visibleAdjustments=sortedAdjustments.slice(adjPage*adjPageSize,(adjPage+1)*adjPageSize)
  const toggleAdjSort=(key:string)=>{
    const next=key as typeof adjSortKey
    if(adjSortKey===next)setAdjSortDir(current=>current==='ascending'?'descending':'ascending')
    else{setAdjSortKey(next);setAdjSortDir('ascending')}
    setAdjPage(0)
  }

  const navigation=financeItems.filter(item=>!item.permission||can(item.permission))
  const navigationGroups=[
    {label:'Overview',items:navigation.filter(item=>item.href==='/finance')},
    {label:'Collections',items:navigation.filter(item=>['/finance/billing','/finance/reconciliation','/finance/accounts','/finance/refunds'].includes(item.href))},
    {label:'Controls & planning',items:navigation.filter(item=>['/finance/clearance','/finance/budgets','/enterprise/finance'].includes(item.href))},
    {label:'People costs',items:navigation.filter(item=>item.href==='/staff/payroll')},
  ].filter(group=>group.items.length>0)
  const billingTab=searchParams.get('billingTab')==='invoices'?'invoices':'schedules'
  const reconciliationTabValue=searchParams.get('reconciliationTab')
  const reconciliationTab=reconciliationTabValue==='allocations'||reconciliationTabValue==='imports'
    ?reconciliationTabValue
    :reconciliationTabValue==='bank-statement'&&can('administration.manage')
      ?'bank-statement'
    :'receipts'
  const refundsTab=searchParams.get('refundsTab')==='adjustments'?'adjustments':'refunds'
  return <section className="live-finance-page">
    <div className="live-module-tabbar finance-module-tabbar">
      <nav className="finance-module-tabs" aria-label="Finance workspaces">
        {navigationGroups.map(group=><div className="finance-module-tab-group" key={group.label}>
          <span className="finance-module-tab-group-label">{group.label}</span>
          <div className="finance-module-tab-group-links">
            {group.items.map(({label,href,icon:Icon})=><Link key={href} to={href} aria-current={path===href?'page':undefined} className={path===href?'live-module-tab active':'live-module-tab'}><Icon size={15}/>{label}</Link>)}
          </div>
        </div>)}
      </nav>
      <Button type="button" variant="outline" size="sm" disabled={loading} onClick={refresh}><RotateCcw size={14}/>Refresh</Button>
    </div>
    {loading?(path==='/finance'?<OverviewSkeleton label="Loading finance overview"/>:<TableSkeleton rows={5} columns={5} label="Loading finance records"/>):
      path==='/finance/billing'?<>
        <FinanceSubmoduleTabs label="Billing sections" active={billingTab} onNavigate={()=>setDialog(null)} tabs={[
          {label:'Fee schedules',value:'schedules',to:`${path}?billingTab=schedules`},
          {label:'Invoices',value:'invoices',to:`${path}?billingTab=invoices`},
        ]}/>
        <div className="live-module-action-row">
          {billingTab==='schedules'&&<Button onClick={()=>{setFeeItemRows([0]);setNextFeeItemRow(1);setDialog('schedule')}}><Plus size={14}/>Create fee schedule</Button>}
          {billingTab==='invoices'&&<Button onClick={()=>setDialog('invoice')} disabled={!schedules.length}><Plus size={14}/>Create invoice</Button>}
        </div>
        {billingTab==='schedules'&&dialog==='schedule'&&<ModalShell title="Create fee schedule" description="Define charges for an academic period, then add each fee as a separate item." icon={<CreditCard size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="create-fee-schedule">Save schedule</Button></>}>
          <form id="create-fee-schedule" onSubmit={createSchedule}><div className="live-form-grid">
            <label className="live-field"><span>Schedule code</span><input name="code" required maxLength={30}/></label><label className="live-field"><span>Name</span><input name="name" required maxLength={150}/></label>
            <EntitySearchSelect label="Academic period" name="academicPeriodId" options={periods.map(row=>({value:row.id,label:`${row.academicYear} · ${row.semester.replace('_',' ')}`,detail:`${row.startsOn} – ${row.endsOn}`}))} required emptyMessage="No academic periods are available."/>
            <section className="live-field live-field-full" aria-label="Programmes for this fee schedule">
              <span>Programmes (select multiple — one schedule is created per programme)</span>
              {programmes.length===0?<small>No programmes are available.</small>:<div className="fee-programme-picker">{programmes.map(row=><label key={row.id} className="fee-programme-option"><input type="checkbox" name="programmeIds" value={row.id} checked={selectedFeeProgrammes.includes(row.id)} onChange={event=>setSelectedFeeProgrammes(current=>event.target.checked?[...current,row.id]:current.filter(id=>id!==row.id))}/><span>{row.code} — {row.name}{row.faculty?` · ${row.faculty}`:''}</span></label>)}</div>}
              {selectedFeeProgrammes.length>0&&<small>{selectedFeeProgrammes.length} programme{selectedFeeProgrammes.length===1?'':'s'} selected — fee items below apply to each.</small>}
            </section>
            <label className="live-field"><span>Programme version (optional)</span><select name="programmeVersionId" defaultValue="" disabled={selectedFeeProgrammes.length!==1}><option value="">{selectedFeeProgrammes.length>1?'Select a single programme to pin a version':'Any version'}</option>{selectedFeeProgrammes.length===1&&programmeVersions.filter(version=>version.programmeId===selectedFeeProgrammes[0]).map(version=><option key={version.id} value={version.id}>{version.code} — {version.name}</option>)}</select></label>
            <label className="live-field"><span>Academic year (optional)</span><select name="academicYearId" value={feeAcademicYearId} onChange={event=>setFeeAcademicYearId(event.target.value)}><option value="">Any</option>{academicYears.map(year=><option key={year.id} value={year.id}>{year.name}</option>)}</select></label>
            <label className="live-field"><span>Semester (optional)</span><select name="semesterId" defaultValue=""><option value="">Any</option>{semesters.filter(semester=>!feeAcademicYearId||semester.academicYearId===feeAcademicYearId).map(semester=><option key={semester.id} value={semester.id}>{semester.name}{feeAcademicYearId?'':` · ${academicYears.find(year=>year.id===semester.academicYearId)?.name??''}`}</option>)}</select></label>
            <label className="live-field"><span>Faculty / school (optional)</span><select name="facultyId" defaultValue=""><option value="">Any</option>{academicUnits.filter(unit=>unit.type==='FACULTY'||unit.type==='SCHOOL').map(unit=><option key={unit.id} value={unit.id}>{unit.code} · {unit.name}</option>)}</select></label>
            <label className="live-field"><span>Department (optional)</span><select name="departmentId" defaultValue=""><option value="">Any</option>{academicUnits.filter(unit=>unit.type==='DEPARTMENT').map(unit=><option key={unit.id} value={unit.id}>{unit.code} · {unit.name}{unit.parentName?` · ${unit.parentName}`:''}</option>)}</select></label>
            <label className="live-field"><span>Year of study</span><select name="yearOfStudy" defaultValue=""><option value="">Any</option>{feeScheduleYears.map(year=><option key={year} value={year}>Year {year}</option>)}</select></label>
            <label className="live-field"><span>Study mode</span><select name="studyMode" defaultValue=""><option value="">Any</option><option>FULL_TIME</option><option>PART_TIME</option><option>DISTANCE</option><option>ONLINE</option><option>BLOCK</option></select></label>
            <label className="live-field"><span>Student category</span><select name="studentCategory" defaultValue=""><option value="">Any</option><option>GOVERNMENT</option><option>PRIVATE</option><option>INTERNATIONAL</option><option>STAFF</option><option>ALUMNI</option></select></label>
            <label className="live-field"><span>Campus (optional)</span><select name="campusId" defaultValue=""><option value="">Any</option>{campuses.map(campus=><option key={campus.id} value={campus.id}>{campus.code} · {campus.name}</option>)}</select></label>
            <label className="live-field"><span>Admission category</span><select name="admissionCategory" defaultValue=""><option value="">Any</option><option>DIRECT</option><option>MATURE</option><option>DIPLOMA</option><option>CERTIFICATE</option><option>TRANSFER</option></select></label>
            <label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label>
            <section className="live-field live-field-full fee-item-editor" aria-label="Fee items">
              <div className="fee-item-editor-heading"><span><strong>Fee items</strong><small>Add one row for each charge. Amounts must be greater than zero.</small></span><Button type="button" size="sm" variant="outline" onClick={()=>{setFeeItemRows(current=>[...current,nextFeeItemRow]);setNextFeeItemRow(current=>current+1)}}><Plus size={13}/>Add item</Button></div>
              <div className="fee-item-list">{feeItemRows.map((row,index)=><div className="fee-item-row" key={row}>
                <label className="live-field"><span>Item code</span><input name="itemCode" required maxLength={30} placeholder="e.g. TUITION"/></label>
                <label className="live-field"><span>Description</span><input name="itemDescription" required maxLength={180} placeholder="e.g. Tuition fees"/></label>
                <label className="live-field"><span>Amount</span><input name="itemAmount" type="number" min="1" step="1" inputMode="numeric" required/></label>
                <Button type="button" variant="ghost" size="sm" aria-label={`Remove fee item ${index+1}`} disabled={feeItemRows.length===1} onClick={()=>setFeeItemRows(current=>current.filter(item=>item!==row))}><Trash2 size={14}/></Button>
              </div>)}</div>
            </section>
          </div></form>
        </ModalShell>}
        {billingTab==='invoices'&&dialog==='invoice'&&<ModalShell title="Create student invoice" description="Create a draft invoice for a student using an existing fee schedule." icon={<FileText size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="create-student-invoice">Create draft invoice</Button></>}>
          <form id="create-student-invoice" onSubmit={createInvoice}><div className="live-form-grid">
            <label className="live-field"><span>Invoice number</span><input name="invoiceNumber" required maxLength={40}/></label><StudentSearchSelect label="Student" name="studentId" required/>
            <label className="live-field"><span>Fee schedule</span><select name="feeScheduleId" required defaultValue=""><option value="" disabled>Select schedule</option>{schedules.map(row=><option value={row.id} key={row.id}>{row.code} — {row.name}</option>)}</select></label>
            <label className="live-field"><span>Due date</span><input name="dueOn" type="date" required/></label>
          </div></form>
        </ModalShell>}
        {billingTab==='schedules'&&<><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search schedules</span><input type="search" value={scheduleQuery} onChange={event=>{setScheduleQuery(event.target.value);setSchedulePage(0)}} placeholder="Code or name"/></label>
<label className="live-field"><span>Currency</span><select value={scheduleCurrency} onChange={event=>{setScheduleCurrency(event.target.value);setSchedulePage(0)}}><option value="">All currencies</option>{scheduleCurrencies.map(currency=><option key={currency} value={currency}>{currency}</option>)}</select></label>
</div>
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Fee schedules</strong><small>{filteredSchedules.length} matching · {schedules.length} total</small></div>
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Schedule</th><th>Period</th><th>Currency</th><th>Items</th><th>Total</th></tr></thead><tbody>{schedules.length===0?<TableEmptyRow colSpan={5} message="No fee schedules configured."/>:visibleSchedules.length===0?<TableEmptyRow colSpan={5} message="No schedules match these filters." actionLabel="Clear filters" onAction={()=>{setScheduleQuery('');setScheduleCurrency('');setSchedulePage(0)}}/>:visibleSchedules.map(row=>{
            const period=periods.find(item=>item.id===row.academicPeriodId)
            return <tr key={row.id}><td><strong>{row.name}</strong><small>{row.code}</small></td><td>{period?`${period.academicYear} · ${period.semester.replace('_',' ')}`:'Academic period unavailable'}</td><td>{row.currency}</td><td>{row.items.length}</td><td>{row.items.reduce((sum,item)=>sum+item.amount,0).toLocaleString()}</td></tr>
          })}</tbody></table></div>
          {filteredSchedules.length>0&&<TablePagination page={schedulePage} pageSize={schedulePageSize} total={filteredSchedules.length} pageSizeOptions={[10,25,50]} onPageChange={setSchedulePage} onPageSizeChange={size=>{setSchedulePageSize(size);setSchedulePage(0)}} label="Fee schedule pages"/>}
        </Card></>}
        {billingTab==='invoices'&&<InvoiceTable invoices={invoices} onPost={postInvoice}/>}
      </>:
      path==='/finance/reconciliation'?<>
        <FinanceSubmoduleTabs label="Payments and reconciliation sections" active={reconciliationTab} onNavigate={()=>setDialog(null)} tabs={[
          {label:'Payment receipts',value:'receipts',to:`${path}?reconciliationTab=receipts`},
          {label:'Allocations',value:'allocations',to:`${path}?reconciliationTab=allocations`},
          {label:'Imports & batches',value:'imports',to:`${path}?reconciliationTab=imports`},
          ...(can('administration.manage')?[{label:'Bank statement',value:'bank-statement',to:`${path}?reconciliationTab=bank-statement`}]:[]),
        ]}/>
        {reconciliationTab!=='bank-statement'&&<div className="live-module-action-row">
          {reconciliationTab==='receipts'&&<Button onClick={()=>setDialog('payment')}><Plus size={14}/>Record payment</Button>}
          {reconciliationTab==='allocations'&&<Button onClick={()=>setDialog('allocate')}><CreditCard size={14}/>Allocate funds</Button>}
          {reconciliationTab==='imports'&&<Button onClick={()=>{setReconciliationFile(null);setReconciliationFileRows(null);setReconciliationRows([0]);setDialog('import')}}><FileText size={14}/>Import transactions</Button>}
        </div>}
        {reconciliationTab==='receipts'&&dialog==='payment'&&<ModalShell title="Record payment receipt" description="Record funds received for a student. Funds remain unapplied until allocated to a posted invoice." icon={<CreditCard size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="record-payment">Record payment</Button></>}>
          <form id="record-payment" onSubmit={recordPayment}><div className="live-form-grid">
            <label className="live-field"><span>Payment reference</span><input name="paymentReference" required maxLength={60}/></label><label className="live-field"><span>Idempotency key</span><input name="idempotencyKey" required maxLength={100}/></label>
            <StudentSearchSelect label="Student" name="studentId" selectedStudent={paymentStudent} onSelect={setPaymentStudent} required/><label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label>
            <label className="live-field"><span>Amount</span><input name="amount" type="number" min="0.0001" step="0.0001" required/></label><label className="live-field"><span>Payment method</span><select name="paymentMethod"><option>Bank transfer</option><option>Cash</option><option>Mobile money</option><option>Cheque</option><option>Other</option></select></label>
            <label className="live-field"><span>Sponsor payer email (optional)</span><input name="sponsorEmail" type="email" maxLength={180} placeholder="Must have active consent for this student"/></label>
          </div></form>
        </ModalShell>}
        {reconciliationTab==='allocations'&&dialog==='allocate'&&<ModalShell title="Allocate received funds" description="Apply unapplied payment funds to an outstanding posted invoice." icon={<CreditCard size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="allocate-payment">Allocate payment</Button></>}>
          <form id="allocate-payment" onSubmit={allocate}><div className="live-form-grid">
            <StudentSearchSelect label="Student with received payment" name="allocationStudentSelection" selectedStudent={allocationStudent} onSelect={student=>{setAllocationStudent(student);setAllocationStudentId(student?.id??'');setActivePaymentId('')}} required/>
            <EntitySearchSelect label="Payment receipt" name="paymentId" value={activePaymentId} options={allocationPayments.filter(row=>!row.reversed&&row.unappliedAmount>0).map(row=>({value:row.id,label:row.paymentReference,detail:`${row.amount.toLocaleString()} ${row.currency} · ${row.unappliedAmount.toLocaleString()} unapplied · ${new Date(row.receivedAt).toLocaleDateString()}`}))} onChange={setActivePaymentId} required emptyMessage="No unapplied payment receipts found for this student." placeholder="Search the selected student's payments"/>
            <label className="live-field"><span>Posted invoice</span><select name="invoiceId" required defaultValue=""><option value="" disabled>Select invoice</option>{invoices.filter(row=>row.studentId===allocationStudentId&&row.status==='POSTED'&&row.outstanding>0).map(row=><option value={row.id} key={row.id}>{row.invoiceNumber} — {row.outstanding} {row.currency}</option>)}</select></label>
            <label className="live-field"><span>Allocation amount</span><input name="amount" type="number" min="0.0001" step="0.0001" required/></label>
          </div></form>
        </ModalShell>}
        {reconciliationTab==='imports'&&dialog==='import'&&<ModalShell title="Import bank or mobile-money transactions" description="Upload a transaction CSV or enter transactions manually. Use the exact TIMS student record ID in CSV files; invoice number is optional." icon={<FileText size={20}/>} onClose={()=>{if(!validatingReconciliationFile&&!importingReconciliation){setDialog(null);setReconciliationFile(null);setReconciliationFileRows(null);setReconciliationProgress(null)}}} footer={<><Button type="button" variant="ghost" disabled={validatingReconciliationFile||importingReconciliation} onClick={()=>{setDialog(null);setReconciliationFile(null);setReconciliationFileRows(null);setReconciliationProgress(null)}}>Cancel</Button><Button type="submit" form="import-reconciliation" disabled={Boolean(reconciliationFile&&!reconciliationFileRows)||validatingReconciliationFile||importingReconciliation} loading={importingReconciliation}>Import and reconcile</Button></>}>
          <form id="import-reconciliation" onSubmit={importReconciliation}><div className="live-form-grid">
          <label className="live-field"><span>Import idempotency key</span><input name="idempotencyKey" required maxLength={100}/></label><label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label>
        </div>
        <ImportFilePicker accept=".csv,text/csv" file={reconciliationFile} onFileChange={file=>{setReconciliationFile(file);setReconciliationFileRows(null);setReconciliationProgress(null)}}
          templateFileName="finance-reconciliation-template.csv"
          onDownloadTemplate={()=>downloadCsv('finance-reconciliation-template.csv',['externalReference','studentId','invoiceNumber','amount','paymentMethod','sponsorEmail'],[])}
          sampleFileName="finance-reconciliation-sample.csv"
          onDownloadSample={()=>downloadCsv('finance-reconciliation-sample.csv',
            ['externalReference','studentId','invoiceNumber','amount','paymentMethod','sponsorEmail'],
            [['SAMPLE-PAYMENT-001','SAMPLE-STUDENT-ID','SAMPLE-INVOICE-001','125000','Bank transfer','sponsor.example@example.org']])}
          progress={reconciliationProgress} disabled={validatingReconciliationFile||importingReconciliation}/>
        {reconciliationFile&&!reconciliationFileRows&&<Button type="button" variant="outline" disabled={validatingReconciliationFile} loading={validatingReconciliationFile} onClick={()=>void validateReconciliationFile()}>Validate CSV</Button>}
        {reconciliationFileRows&&<div className="settings-muted-copy" role="status"><strong>{reconciliationFileRows.length} transaction rows validated</strong><p>Rows will be matched using the exact TIMS student record ID and optional invoice number.</p></div>}
        {!reconciliationFile&&<><p className="settings-muted-copy">Alternatively, enter transactions manually below.</p><div className="reconciliation-import-rows">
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
        <div className="settings-actions"><Button type="button" variant="outline" onClick={()=>{setReconciliationRows(rows=>[...rows,nextReconciliationRow]);setNextReconciliationRow(value=>value+1)}}>Add transaction</Button></div></>}</form>
        </ModalShell>}
        {reconciliationTab==='receipts'&&<><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search payments</span><input type="search" value={paymentQuery} onChange={event=>{setPaymentQuery(event.target.value);setPaymentPage(0)}} placeholder="Reference, student ID, or method"/></label>
<label className="live-field"><span>Status</span><select value={paymentState} onChange={event=>{setPaymentState(event.target.value as typeof paymentState);setPaymentPage(0)}}><option value="ALL">All states</option><option value="UNAPPLIED">Unapplied</option><option value="APPLIED">Fully applied</option><option value="REVERSED">Reversed</option></select></label>
<label className="live-field"><span>Currency</span><select value={paymentCurrency} onChange={event=>{setPaymentCurrency(event.target.value);setPaymentPage(0)}}><option value="">All currencies</option>{paymentCurrencies.map(c=><option key={c} value={c}>{c}</option>)}</select></label>
<label className="live-field"><span>Received from</span><input type="date" value={paymentFrom} onChange={event=>{setPaymentFrom(event.target.value);setPaymentPage(0)}}/></label>
<label className="live-field"><span>Received to</span><input type="date" value={paymentTo} onChange={event=>{setPaymentTo(event.target.value);setPaymentPage(0)}}/></label>
</div>
<Button type="button" size="sm" variant="outline" exportFormat="csv" disabled={sortedPayments.length===0} onClick={()=>{downloadCsv('finance-payments.csv',['Reference','Student','Method','Amount','Unapplied','Currency','Status','Received'],sortedPayments.map(row=>[row.paymentReference,row.studentId,row.paymentMethod,row.amount,row.unappliedAmount,row.currency,row.reversed?'REVERSED':row.unappliedAmount>0?'UNAPPLIED':'APPLIED',row.receivedAt]));toast.success(`${sortedPayments.length} matching payments exported.`)}}><Download size={14}/>Export matching CSV ({sortedPayments.length})</Button>
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Payment receipts</strong><small>{sortedPayments.length} matching · {allPayments.length} total</small></div>
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Reference" sortKey="paymentReference" activeSortKey={paymentSortKey} direction={paymentSortDir} onSort={togglePaymentSort}/><th>Student</th><th>Method</th><SortableTableHeader label="Amount" sortKey="amount" activeSortKey={paymentSortKey} direction={paymentSortDir} onSort={togglePaymentSort}/><SortableTableHeader label="Unapplied" sortKey="unappliedAmount" activeSortKey={paymentSortKey} direction={paymentSortDir} onSort={togglePaymentSort}/><th>Status</th><SortableTableHeader label="Received" sortKey="receivedAt" activeSortKey={paymentSortKey} direction={paymentSortDir} onSort={togglePaymentSort}/><th>Action</th></tr></thead><tbody>{allPayments.length===0?<TableEmptyRow colSpan={8} message="No payment receipts recorded."/>:visiblePayments.length===0?<TableEmptyRow colSpan={8} message="No payments match these filters." actionLabel="Clear filters" onAction={()=>{setPaymentQuery('');setPaymentState('ALL');setPaymentCurrency('');setPaymentFrom('');setPaymentTo('');setPaymentPage(0)}}/>:visiblePayments.map(row=><tr key={row.id}><td>{row.paymentReference}</td><td>{row.studentId}</td><td>{row.paymentMethod}</td><td>{row.amount.toLocaleString()} {row.currency}</td><td>{row.unappliedAmount.toLocaleString()} {row.currency}</td><td><Badge tone={row.reversed?'danger':row.unappliedAmount>0?'warning':'success'}>{row.reversed?'REVERSED':row.unappliedAmount>0?'UNAPPLIED':'APPLIED'}</Badge></td><td>{new Date(row.receivedAt).toLocaleDateString()}</td><td><TableRowActions actions={[{label:'View payment',icon:Eye,onClick:()=>setSelectedPayment(row)}]}/></td></tr>)}</tbody></table></div>
          {sortedPayments.length>0&&<TablePagination page={paymentPage} pageSize={paymentPageSize} total={sortedPayments.length} pageSizeOptions={[10,25,50,100]} onPageChange={setPaymentPage} onPageSizeChange={size=>{setPaymentPageSize(size);setPaymentPage(0)}} label="Payment receipts pages"/>}
        </Card>
      </>}
        {reconciliationTab==='allocations'&&<><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search allocations</span><input type="search" value={allocQuery} onChange={event=>{setAllocQuery(event.target.value);setAllocPage(0)}} placeholder="Payment ID or invoice ID"/></label>
<label className="live-field"><span>From</span><input type="date" value={allocFrom} onChange={event=>{setAllocFrom(event.target.value);setAllocPage(0)}}/></label>
<label className="live-field"><span>To</span><input type="date" value={allocTo} onChange={event=>{setAllocTo(event.target.value);setAllocPage(0)}}/></label>
</div>
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Payment allocations</strong><small>{filteredAllocations.length} matching · {allAllocations.length} total</small></div>
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Payment receipt</th><th>Invoice</th><th>Amount</th><th>Allocated</th><th>Action</th></tr></thead><tbody>{allAllocations.length===0?<TableEmptyRow colSpan={5} message="No payment allocations recorded."/>:visibleAllocations.length===0?<TableEmptyRow colSpan={5} message="No allocations match these filters." actionLabel="Clear filters" onAction={()=>{setAllocQuery('');setAllocFrom('');setAllocTo('');setAllocPage(0)}}/>:visibleAllocations.map(row=>{const payment=allPayments.find(item=>item.id===row.paymentId);const invoice=invoices.find(item=>item.id===row.invoiceId);return <tr key={row.id}><td>{payment?.paymentReference??row.paymentId}</td><td>{invoice?.invoiceNumber??row.invoiceId}</td><td>{row.amount.toLocaleString()} {payment?.currency??''}</td><td>{new Date(row.allocatedAt).toLocaleString()}</td><td>{payment&&<TableRowActions actions={[{label:'View payment',icon:Eye,onClick:()=>setSelectedPayment(payment)}]}/>}</td></tr>})}</tbody></table></div>
          {filteredAllocations.length>0&&<TablePagination page={allocPage} pageSize={allocPageSize} total={filteredAllocations.length} pageSizeOptions={[10,25,50]} onPageChange={setAllocPage} onPageSizeChange={size=>{setAllocPageSize(size);setAllocPage(0)}} label="Allocation pages"/>}
        </Card></>}
        {reconciliationTab==='imports'&&<><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search reconciliation</span><input type="search" value={reconQuery} onChange={event=>{setReconQuery(event.target.value);setReconPage(0)}} placeholder="Reference, batch, student, or invoice"/></label>
<label className="live-field"><span>Status</span><select value={reconStatus} onChange={event=>{setReconStatus(event.target.value as typeof reconStatus);setReconPage(0)}}><option value="ALL">All statuses</option><option value="MATCHED">Matched</option><option value="UNAPPLIED">Unapplied</option><option value="UNMATCHED">Unmatched</option></select></label>
<label className="live-field"><span>Currency</span><select value={reconCurrency} onChange={event=>{setReconCurrency(event.target.value);setReconPage(0)}}><option value="">All currencies</option>{reconCurrencies.map(c=><option key={c} value={c}>{c}</option>)}</select></label>
<label className="live-field"><span>From</span><input type="date" value={reconFrom} onChange={event=>{setReconFrom(event.target.value);setReconPage(0)}}/></label>
<label className="live-field"><span>To</span><input type="date" value={reconTo} onChange={event=>{setReconTo(event.target.value);setReconPage(0)}}/></label>
</div>
<Button type="button" size="sm" variant="outline" exportFormat="csv" disabled={filteredReconItems.length===0} onClick={()=>{downloadCsv('finance-reconciliation.csv',['Batch','Reference','Student','Invoice','Amount','Currency','Status','Matched payment','Note'],filteredReconItems.map(row=>[row.batchKey,row.externalReference,row.studentId??'',row.invoiceNumber??'',row.amount,row.currency,row.status,row.paymentId??'',row.message??'']));toast.success(`${filteredReconItems.length} reconciliation rows exported.`)}}><Download size={14}/>Export matching CSV ({filteredReconItems.length})</Button>
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Reconciliation imports</strong><small>{filteredReconItems.length} matching · {reconItems.length} total across {reconRows.length} batch(es)</small></div>
          <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Batch</th><th>Reference</th><th>Student</th><th>Invoice</th><th>Amount</th><th>State</th><th>Note</th><th>Matched payment</th><th>Action</th></tr></thead><tbody>{reconItems.length===0?<TableEmptyRow colSpan={9} message="No reconciliation transactions imported yet." />:visibleReconItems.length===0?<TableEmptyRow colSpan={9} message="No reconciliation items match these filters." actionLabel="Clear filters" onAction={()=>{setReconQuery('');setReconStatus('ALL');setReconCurrency('');setReconFrom('');setReconTo('');setReconPage(0)}}/>:visibleReconItems.map((row,idx)=>{const payment=allPayments.find(item=>item.id===row.paymentId);return <tr key={`${row.batchKey}-${row.externalReference}-${idx}`}><td>{row.batchKey}</td><td>{row.externalReference}</td><td>{row.studentId??'—'}</td><td>{row.invoiceNumber??'—'}</td><td>{row.amount.toLocaleString()} {row.currency}</td><td><Badge tone={row.status==='MATCHED'?'success':'warning'}>{row.status}</Badge></td><td>{row.message??'—'}</td><td>{payment?.paymentReference??row.paymentId??'—'}</td><td>{payment&&<TableRowActions actions={[{label:'View matched payment',icon:Eye,onClick:()=>setSelectedPayment(payment)}]}/>}</td></tr>})}</tbody></table></div>
          {filteredReconItems.length>0&&<TablePagination page={reconPage} pageSize={reconPageSize} total={filteredReconItems.length} pageSizeOptions={[10,25,50]} onPageChange={setReconPage} onPageSizeChange={size=>{setReconPageSize(size);setReconPage(0)}} label="Reconciliation item pages"/>}
          {reconSkippedRows.length>0&&<details className="settings-muted-copy"><summary>Duplicate rows skipped ({reconSkippedRows.length})</summary><ul>
            {reconSkippedRows.slice(0,20).map((row,index)=><li key={`${row.batchKey}-${row.rowNumber}-${index}`}>{row.batchKey} · Row {row.rowNumber} · {row.externalReference}: {row.reason}</li>)}
          </ul>{reconSkippedRows.length>20&&<small>Showing the first 20 skipped rows.</small>}</details>}
        </Card></>}
        {reconciliationTab==='bank-statement'&&<Mt940ImportWorkspace/>}
        {selectedPayment&&<ModalShell title={`Payment ${selectedPayment.paymentReference}`} description={`${selectedPayment.studentId} · ${new Date(selectedPayment.receivedAt).toLocaleString()}`} icon={<CreditCard size={20}/>} onClose={()=>setSelectedPayment(null)} footer={<Button type="button" variant="outline" onClick={()=>setSelectedPayment(null)}>Close</Button>}>
          <div className="detail-grid">
            <div className="detail-item"><span>Payment reference</span><strong>{selectedPayment.paymentReference}</strong></div>
            <div className="detail-item"><span>Student ID</span><strong>{selectedPayment.studentId}</strong></div>
            <div className="detail-item"><span>Payment method</span><strong>{selectedPayment.paymentMethod}</strong></div>
            <div className="detail-item"><span>Received</span><strong>{new Date(selectedPayment.receivedAt).toLocaleString()}</strong></div>
            <div className="detail-item"><span>Amount received</span><strong>{selectedPayment.amount.toLocaleString()} {selectedPayment.currency}</strong></div>
            <div className="detail-item"><span>Unapplied amount</span><strong>{selectedPayment.unappliedAmount.toLocaleString()} {selectedPayment.currency}</strong></div>
            <div className="detail-item"><span>Status</span><strong>{selectedPayment.reversed ? 'Reversed' : selectedPayment.unappliedAmount > 0 ? 'Unapplied' : 'Fully applied'}</strong></div>
          </div>
          <div className="live-form-heading"><strong>Invoice allocations</strong></div>
          {allAllocations.filter((allocation) => allocation.paymentId === selectedPayment.id).length > 0
            ? <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Invoice</th><th>Allocated amount</th><th>Allocated on</th></tr></thead><tbody>
              {allAllocations.filter((allocation) => allocation.paymentId === selectedPayment.id).map((allocation) => {
                const invoice = invoices.find((item) => item.id === allocation.invoiceId)
                return <tr key={allocation.id}><td>{invoice?.invoiceNumber ?? allocation.invoiceId}</td><td>{allocation.amount.toLocaleString()} {selectedPayment.currency}</td><td>{new Date(allocation.allocatedAt).toLocaleString()}</td></tr>
              })}
            </tbody></table></div>
            : <p className="settings-muted-copy">No invoice allocations are recorded for this payment.</p>}
        </ModalShell>}
      </>:
      path==='/finance/accounts'?<>
        <div className="live-module-action-row"><Button type="button" onClick={()=>setDialog('statement')}><FileText size={14}/>Load student account</Button></div>
        {dialog==='statement'&&<ModalShell title="Load student account" description="Choose a student and currency to view their account statement and payment receipts." icon={<FileText size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="load-student-account">Load statement</Button></>}>
          <form id="load-student-account" onSubmit={loadStatement}><div className="live-form-grid"><StudentSearchSelect label="Student" name="studentId" required/><label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label></div></form>
        </ModalShell>}
        {statement&&<><Card className="live-table-card"><div className="live-form-heading"><strong>Account balance: {statement.balance.toLocaleString()} {statement.currency}</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Posted</th><th>Entry</th><th>Source</th><th>Description</th><th>Amount</th></tr></thead><tbody>{statement.entries.length===0?<TableEmptyRow colSpan={5} message="No posted ledger entries."/>:statement.entries.map(row=><tr key={row.id}><td>{new Date(row.postedAt).toLocaleString()}</td><td><Badge tone={row.entryType==='DEBIT'?'warning':'success'}>{row.entryType}</Badge></td><td>{row.sourceType}</td><td>{row.description}</td><td>{row.amount.toLocaleString()} {row.currency}</td></tr>)}</tbody></table></div></Card>
        <Card className="live-table-card"><div className="live-form-heading"><strong>Receipts and unapplied funds</strong></div><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Reference</th><th>Received</th><th>Method</th><th>Amount</th><th>Unapplied</th><th>Action</th></tr></thead><tbody>{payments.length===0?<TableEmptyRow colSpan={6} message="No payment receipts."/>:payments.map(row=><tr key={row.id}><td>{row.paymentReference}<small>{row.id}</small></td><td>{new Date(row.receivedAt).toLocaleDateString()}</td><td>{row.paymentMethod}</td><td>{row.amount.toLocaleString()} {row.currency}</td><td>{row.unappliedAmount.toLocaleString()} {row.currency}</td><td>{can('finance.approve')&&!row.reversed&&row.unappliedAmount===row.amount&&<TableRowActions actions={[{label:'Reverse payment',icon:RotateCcw,tone:'warning',confirmMessage:`Reverse payment ${row.paymentReference}?`,onClick:()=>void reversePayment(row)}]}/>}</td></tr>)}</tbody></table></div></Card></>}
      </>:
      path==='/finance/budgets'?<FinanceBudgets budgets={budgets} units={academicUnits} periods={periods} onRefresh={refresh}/>:
      path==='/finance/refunds'?<>
        <FinanceSubmoduleTabs label="Refund and adjustment sections" active={refundsTab} onNavigate={()=>setDialog(null)} tabs={[
          {label:'Refund requests',value:'refunds',to:`${path}?refundsTab=refunds`},
          {label:'Adjustments',value:'adjustments',to:`${path}?refundsTab=adjustments`},
        ]}/>
        <div className="live-module-action-row">
          {refundsTab==='refunds'&&<Button onClick={()=>setDialog('refund')}><Plus size={14}/>Request refund</Button>}
          {refundsTab==='adjustments'&&<Button onClick={()=>setDialog('adjustment')}><Plus size={14}/>Request adjustment</Button>}
        </div>
        {refundsTab==='refunds'&&dialog==='refund'&&<ModalShell title="Request finance refund" description="Submit a refund request for independent approval. Approved refunds post a debit to the student's ledger." icon={<RotateCcw size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="request-refund">Submit request</Button></>}>
          <form id="request-refund" onSubmit={refund}><div className="live-form-grid">
            <StudentSearchSelect label="Student" name="studentId" required/><label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label>
            <label className="live-field"><span>Amount</span><input name="amount" type="number" min="0.0001" step="0.0001" required/></label><label className="live-field"><span>Idempotency key</span><input name="idempotencyKey" required maxLength={100}/></label>
            <label className="live-field"><span>Reason</span><input name="reason" required maxLength={500}/></label>
          </div></form>
        </ModalShell>}
        {refundsTab==='adjustments'&&dialog==='adjustment'&&<ModalShell title="Request account adjustment" description="Submit a credit or debit adjustment for independent approval and audit review." icon={<CreditCard size={20}/>} onClose={()=>setDialog(null)} footer={<><Button type="button" variant="ghost" onClick={()=>setDialog(null)}>Cancel</Button><Button type="submit" form="request-account-adjustment">Submit adjustment</Button></>}>
          <form id="request-account-adjustment" onSubmit={adjustment}><div className="live-form-grid">
            <StudentSearchSelect label="Student" name="studentId" required/><label className="live-field"><span>Currency</span><input name="currency" defaultValue="UGX" pattern="[A-Za-z]{3}" required/></label>
            <label className="live-field"><span>Type</span><select name="type"><option value="CREDIT">Credit</option><option value="DEBIT">Debit</option></select></label><label className="live-field"><span>Amount</span><input name="amount" type="number" min="0.0001" step="0.0001" required/></label>
            <label className="live-field"><span>Idempotency key</span><input name="idempotencyKey" required maxLength={100}/></label><label className="live-field"><span>Reason</span><input name="reason" required maxLength={500}/></label>
          </div></form>
        </ModalShell>}
        {refundsTab==='refunds'&&<><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search refunds</span><input type="search" value={refundQuery} onChange={event=>{setRefundQuery(event.target.value);setRefundPage(0)}} placeholder="Student ID, reason, or note"/></label>
<label className="live-field"><span>Status</span><select value={refundStatus} onChange={event=>{setRefundStatus(event.target.value as typeof refundStatus);setRefundPage(0)}}><option value="ALL">All statuses</option><option value="PENDING">Pending</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option></select></label>
<label className="live-field"><span>Currency</span><select value={refundCurrency} onChange={event=>{setRefundCurrency(event.target.value);setRefundPage(0)}}><option value="">All currencies</option>{refundCurrencies.map(c=><option key={c} value={c}>{c}</option>)}</select></label>
<label className="live-field"><span>Reviewed from</span><input type="date" value={refundFrom} onChange={event=>{setRefundFrom(event.target.value);setRefundPage(0)}}/></label>
<label className="live-field"><span>Reviewed to</span><input type="date" value={refundTo} onChange={event=>{setRefundTo(event.target.value);setRefundPage(0)}}/></label>
</div>
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Refund decisions</strong><small>{sortedRefunds.length} matching · {refunds.length} total ({refunds.filter(r=>r.status==='PENDING').length} pending)</small></div>
          <label className="live-field decision-reason-form"><span>Refund decision reason (required)</span><textarea value={refundDecisionNote} onChange={event=>setRefundDecisionNote(event.target.value)} maxLength={500} required placeholder="Explain approval or rejection and the ledger next step"/></label><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Student" sortKey="studentId" activeSortKey={refundSortKey} direction={refundSortDir} onSort={toggleRefundSort}/><SortableTableHeader label="Amount" sortKey="amount" activeSortKey={refundSortKey} direction={refundSortDir} onSort={toggleRefundSort}/><th>Request</th><SortableTableHeader label="Outcome / review" sortKey="status" activeSortKey={refundSortKey} direction={refundSortDir} onSort={toggleRefundSort}/><th>Action</th></tr></thead><tbody>{refunds.length===0?<TableEmptyRow colSpan={5} message="No refund requests."/>:visibleRefunds.length===0?<TableEmptyRow colSpan={5} message="No refund requests match these filters." actionLabel="Clear filters" onAction={()=>{setRefundQuery('');setRefundStatus('ALL');setRefundCurrency('');setRefundFrom('');setRefundTo('');setRefundPage(0)}}/>:visibleRefunds.map(row=><tr key={row.id}><td>{row.studentId}</td><td>{row.amount.toLocaleString()} {row.currency}</td><td>{row.reason}</td><td><Badge tone={row.status==='APPROVED'||row.status==='PAID_OUT'?'success':row.status==='REJECTED'?'warning':'neutral'}>{row.status}</Badge>{row.reviewedAt&&<small>{row.reviewedBy ?? 'Reviewer'} · {new Date(row.reviewedAt).toLocaleString()}</small>}{row.decisionNote&&<small>{row.decisionNote}</small>}{row.status==='APPROVED'&&<small>Next: record payout reference.</small>}{row.status==='PAID_OUT'&&<small>Paid out ref: {row.payoutReference ?? 'Recorded'}</small>}{row.status==='REJECTED'&&<small>Next: no ledger posting; credit remains.</small>}{row.status==='PENDING'&&<small>Next: awaiting approval.</small>}</td><td><TableRowActions actions={[
  {label:'View refund details',icon:Eye,tone:'info',onClick:()=>setRefundDetailsFor(row)},
  ...(row.status==='PENDING'&&(can('finance.approve')||can('approval.act'))?[
    {label:'Approve refund',icon:Check,tone:'success' as const,onClick:()=>void decideRefund(row.id,true)},
    {label:'Reject refund',icon:X,tone:'danger' as const,onClick:()=>void decideRefund(row.id,false)},
  ]:[]),
  ...(row.status==='APPROVED'&&can('finance.manage')?[
    {label:'Record payout reference',icon:CreditCard,tone:'success' as const,onClick:()=>{void promptInput({title:'Record refund payout',label:'Bank transfer / payout reference',placeholder:'e.g. EFT-2026-00412',confirmText:'Record payout',tone:'primary'}).then(ref=>{if(!ref?.trim())return;void admissionsApi.recordFinanceRefundPayout(row.id,ref.trim()).then(()=>{toast.success('Refund payout recorded.');refresh()}).catch(err=>toast.error(err instanceof Error?err.message:'Payout failed'))})}},
  ]:[]),
]}/></td></tr>)}</tbody></table></div>
          {sortedRefunds.length>0&&<TablePagination page={refundPage} pageSize={refundPageSize} total={sortedRefunds.length} pageSizeOptions={[10,25,50]} onPageChange={setRefundPage} onPageSizeChange={size=>{setRefundPageSize(size);setRefundPage(0)}} label="Refund request pages"/>}
        </Card></>}
        {refundDetailsFor&&<ModalShell title="Refund request details" description={`${refundDetailsFor.studentId} · ${refundDetailsFor.amount.toLocaleString()} ${refundDetailsFor.currency}`} icon={<CreditCard size={20}/>} onClose={()=>setRefundDetailsFor(null)} footer={<Button type="button" variant="ghost" onClick={()=>setRefundDetailsFor(null)}>Close</Button>}>
          <section className="application-details-section"><dl className="application-details-grid">
            <div className="application-detail-field"><dt>Request ID</dt><dd>{refundDetailsFor.id}</dd></div>
            <div className="application-detail-field"><dt>Student</dt><dd>{refundDetailsFor.studentId}</dd></div>
            <div className="application-detail-field"><dt>Amount</dt><dd>{refundDetailsFor.amount.toLocaleString()} {refundDetailsFor.currency}</dd></div>
            <div className="application-detail-field"><dt>Status</dt><dd>{refundDetailsFor.status}</dd></div>
            <div className="application-detail-field"><dt>Reason</dt><dd>{refundDetailsFor.reason}</dd></div>
            <div className="application-detail-field"><dt>Reviewer</dt><dd>{refundDetailsFor.reviewedBy ?? 'Not reviewed'}</dd></div>
            <div className="application-detail-field"><dt>Reviewed at</dt><dd>{refundDetailsFor.reviewedAt ? new Date(refundDetailsFor.reviewedAt).toLocaleString() : '—'}</dd></div>
            <div className="application-detail-field"><dt>Decision note</dt><dd>{refundDetailsFor.decisionNote ?? '—'}</dd></div>
            <div className="application-detail-field"><dt>Payout reference</dt><dd>{refundDetailsFor.payoutReference ?? '—'}</dd></div>
            <div className="application-detail-field"><dt>Paid out at</dt><dd>{refundDetailsFor.paidOutAt ? new Date(refundDetailsFor.paidOutAt).toLocaleString() : '—'}</dd></div>
          </dl></section>
          <section className="application-details-section"><div className="student-section-heading"><ListTree size={15}/><h3>Payout transactions</h3></div>
            {refundDetailsFor.status!=='PAID_OUT' ? <p className="settings-muted-copy">Payout transactions will appear after the refund is paid out.</p> :
              refundTransactionsLoading ? <OverviewSkeleton label="Loading payout transactions"/> :
              refundTransactionsError ? <ErrorState title="Payout transactions unavailable" description={refundTransactionsError}/> :
                refundTransactions.length===0 ? <p className="settings-muted-copy">No payout transactions have been recorded.</p> :
                  <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Reference</th><th>Amount</th><th>Status</th><th>Created</th><th>Processed</th></tr></thead><tbody>{refundTransactions.map(tx=><tr key={tx.id}><td>{tx.transactionReference}</td><td>{tx.amount.toLocaleString()} {refundDetailsFor.currency}</td><td><Badge tone="neutral">{tx.status}</Badge></td><td>{tx.createdAt?new Date(tx.createdAt).toLocaleString():'—'}</td><td>{tx.processedAt?new Date(tx.processedAt).toLocaleString():'—'}</td></tr>)}</tbody></table></div>}
          </section>
        </ModalShell>}
        {adjustmentDetailsFor&&<ModalShell title="Adjustment request details" description={`${adjustmentDetailsFor.studentId} · ${adjustmentDetailsFor.amount.toLocaleString()} ${adjustmentDetailsFor.currency}`} icon={<FileText size={20}/>} onClose={()=>setAdjustmentDetailsFor(null)} footer={<Button type="button" variant="ghost" onClick={()=>setAdjustmentDetailsFor(null)}>Close</Button>}>
          <section className="application-details-section"><dl className="application-details-grid">
            <div className="application-detail-field"><dt>Request ID</dt><dd>{adjustmentDetailsFor.id}</dd></div>
            <div className="application-detail-field"><dt>Student</dt><dd>{adjustmentDetailsFor.studentId}</dd></div>
            <div className="application-detail-field"><dt>Type</dt><dd>{adjustmentDetailsFor.type}</dd></div>
            <div className="application-detail-field"><dt>Amount</dt><dd>{adjustmentDetailsFor.amount.toLocaleString()} {adjustmentDetailsFor.currency}</dd></div>
            <div className="application-detail-field"><dt>Status</dt><dd>{adjustmentDetailsFor.status}</dd></div>
            <div className="application-detail-field"><dt>Reason</dt><dd>{adjustmentDetailsFor.reason}</dd></div>
            <div className="application-detail-field"><dt>Reviewer</dt><dd>{adjustmentDetailsFor.reviewedBy ?? 'Not reviewed'}</dd></div>
            <div className="application-detail-field"><dt>Reviewed at</dt><dd>{adjustmentDetailsFor.reviewedAt ? new Date(adjustmentDetailsFor.reviewedAt).toLocaleString() : '—'}</dd></div>
            <div className="application-detail-field"><dt>Decision note</dt><dd>{adjustmentDetailsFor.decisionNote ?? '—'}</dd></div>
          </dl></section>
        </ModalShell>}
        {refundsTab==='adjustments'&&<><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search adjustments</span><input type="search" value={adjQuery} onChange={event=>{setAdjQuery(event.target.value);setAdjPage(0)}} placeholder="Student ID, type, reason, or note"/></label>
<label className="live-field"><span>Status</span><select value={adjStatus} onChange={event=>{setAdjStatus(event.target.value as typeof adjStatus);setAdjPage(0)}}><option value="ALL">All statuses</option><option value="PENDING">Pending</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option></select></label>
<label className="live-field"><span>Currency</span><select value={adjCurrency} onChange={event=>{setAdjCurrency(event.target.value);setAdjPage(0)}}><option value="">All currencies</option>{adjCurrencies.map(c=><option key={c} value={c}>{c}</option>)}</select></label>
<label className="live-field"><span>Reviewed from</span><input type="date" value={adjFrom} onChange={event=>{setAdjFrom(event.target.value);setAdjPage(0)}}/></label>
<label className="live-field"><span>Reviewed to</span><input type="date" value={adjTo} onChange={event=>{setAdjTo(event.target.value);setAdjPage(0)}}/></label>
</div>
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Adjustment decisions</strong><small>{sortedAdjustments.length} matching · {adjustments.length} total ({adjustments.filter(a=>a.status==='PENDING').length} pending)</small></div>
          <label className="live-field decision-reason-form"><span>Adjustment decision reason (required)</span><textarea value={adjustmentDecisionNote} onChange={event=>setAdjustmentDecisionNote(event.target.value)} maxLength={500} required placeholder="Explain approval or rejection and the ledger next step"/></label><div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Student" sortKey="studentId" activeSortKey={adjSortKey} direction={adjSortDir} onSort={toggleAdjSort}/><th>Type</th><SortableTableHeader label="Amount" sortKey="amount" activeSortKey={adjSortKey} direction={adjSortDir} onSort={toggleAdjSort}/><th>Request</th><SortableTableHeader label="Outcome / review" sortKey="status" activeSortKey={adjSortKey} direction={adjSortDir} onSort={toggleAdjSort}/><th>Action</th></tr></thead><tbody>{adjustments.length===0?<TableEmptyRow colSpan={6} message="No adjustments."/>:visibleAdjustments.length===0?<TableEmptyRow colSpan={6} message="No adjustments match these filters." actionLabel="Clear filters" onAction={()=>{setAdjQuery('');setAdjStatus('ALL');setAdjCurrency('');setAdjFrom('');setAdjTo('');setAdjPage(0)}}/>:visibleAdjustments.map(row=><tr key={row.id}><td>{row.studentId}</td><td>{row.type}</td><td>{row.amount.toLocaleString()} {row.currency}</td><td>{row.reason}</td><td><Badge tone={row.status==='APPROVED'?'success':row.status==='REJECTED'?'warning':'neutral'}>{row.status}</Badge>{row.reviewedAt&&<small>{row.reviewedBy ?? 'Reviewer'} · {new Date(row.reviewedAt).toLocaleString()}</small>}{row.decisionNote&&<small>{row.decisionNote}</small>}{row.status==='APPROVED'&&<small>Next: adjustment ledger entry posted.</small>}{row.status==='REJECTED'&&<small>Next: no ledger posting.</small>}{row.status==='PENDING'&&<small>Next: awaiting approval.</small>}</td><td><TableRowActions actions={[
  {label:'View adjustment details',icon:Eye,tone:'info',onClick:()=>setAdjustmentDetailsFor(row)},
  ...(row.status==='PENDING'&&(can('finance.approve')||can('approval.act'))?[
    {label:'Approve adjustment',icon:Check,tone:'success' as const,onClick:()=>void decideAdjustment(row.id,true)},
    {label:'Reject adjustment',icon:X,tone:'danger' as const,onClick:()=>void decideAdjustment(row.id,false)},
  ]:[]),
]}/></td></tr>)}</tbody></table></div>
          {sortedAdjustments.length>0&&<TablePagination page={adjPage} pageSize={adjPageSize} total={sortedAdjustments.length} pageSizeOptions={[10,25,50]} onPageChange={setAdjPage} onPageSizeChange={size=>{setAdjPageSize(size);setAdjPage(0)}} label="Adjustment request pages"/>}
        </Card></>}
      </>:
      <FinanceOverview invoices={invoices} refunds={refunds} summary={dashboardSummary} budgets={budgets} paymentsReceivedTrend={paymentsReceivedTrend}/>}
  </section>
}

function FinanceSubmoduleTabs({label,active,tabs,onNavigate}:{label:string;active:string;tabs:Array<{label:string;value:string;to:string}>;onNavigate:()=>void}){
  return <nav className="live-module-tabs finance-submodule-tabs" aria-label={label}>{tabs.map(tab=><Link key={tab.value} to={tab.to} onClick={onNavigate} aria-current={active===tab.value?'page':undefined} className={active===tab.value?'live-module-tab active':'live-module-tab'}>{tab.label}</Link>)}</nav>
}

function InvoiceTable({invoices,onPost}:{invoices:ApiInvoice[];onPost:(id:string)=>void}){
  const [query,setQuery]=useState('')
  const [status,setStatus]=useState<'ALL'|'DRAFT'|'POSTED'|'VOID'>('ALL')
  const [currency,setCurrency]=useState('')
  const [dueFrom,setDueFrom]=useState('')
  const [dueTo,setDueTo]=useState('')
  const [sortKey,setSortKey]=useState<'invoiceNumber'|'totalAmount'|'outstanding'|'dueOn'|'status'>('dueOn')
  const [sortDir,setSortDir]=useState<TableSortDirection>('descending')
  const [page,setPage]=useState(0)
  const [pageSize,setPageSize]=useState(10)
  const [selectedInvoice,setSelectedInvoice]=useState<ApiInvoice|null>(null)
  const currencies=[...new Set(invoices.map(row=>row.currency))].sort()
  const filtered=invoices.filter(row=>{
    if(query.trim()&&!`${row.invoiceNumber} ${row.studentId} ${row.currency} ${row.status}`.toLowerCase().includes(query.trim().toLowerCase()))return false
    if(status!=='ALL'&&row.status!==status)return false
    if(currency&&row.currency!==currency)return false
    if(dueFrom&&row.dueOn<dueFrom)return false
    if(dueTo&&row.dueOn>dueTo)return false
    return true
  })
  const sorted=sortTableRows(filtered,row=>row[sortKey],sortDir)
  const visible=sorted.slice(page*pageSize,(page+1)*pageSize)
  const toggleSort=(key:string)=>{
    const next=key as typeof sortKey
    if(sortKey===next)setSortDir(current=>current==='ascending'?'descending':'ascending')
    else{setSortKey(next);setSortDir('ascending')}
    setPage(0)
  }
  return <><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search invoices</span><input type="search" value={query} onChange={event=>{setQuery(event.target.value);setPage(0)}} placeholder="Invoice number or student ID"/></label>
<label className="live-field"><span>Status</span><select value={status} onChange={event=>{setStatus(event.target.value as typeof status);setPage(0)}}><option value="ALL">All statuses</option><option value="DRAFT">Draft</option><option value="POSTED">Posted</option><option value="VOID">Void</option></select></label>
<label className="live-field"><span>Currency</span><select value={currency} onChange={event=>{setCurrency(event.target.value);setPage(0)}}><option value="">All currencies</option>{currencies.map(c=><option key={c} value={c}>{c}</option>)}</select></label>
<label className="live-field"><span>Due from</span><input type="date" value={dueFrom} onChange={event=>{setDueFrom(event.target.value);setPage(0)}}/></label>
<label className="live-field"><span>Due to</span><input type="date" value={dueTo} onChange={event=>{setDueTo(event.target.value);setPage(0)}}/></label>
</div>
<Button type="button" size="sm" variant="outline" exportFormat="csv" disabled={sorted.length===0} onClick={()=>{downloadCsv('finance-invoices.csv',['Invoice','Student','Total','Outstanding','Currency','Due','Status'],sorted.map(row=>[row.invoiceNumber,row.studentId,row.totalAmount,row.outstanding,row.currency,row.dueOn,row.status]));toast.success(`${sorted.length} matching invoices exported.`)}}><Download size={14}/>Export matching CSV ({sorted.length})</Button>
</div><Card className="live-table-card"><div className="live-form-heading"><strong>Invoices</strong><small>{sorted.length} matching · {invoices.length} total</small></div>
    <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><SortableTableHeader label="Invoice" sortKey="invoiceNumber" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort}/><th>Student</th><SortableTableHeader label="Total" sortKey="totalAmount" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort}/><SortableTableHeader label="Outstanding" sortKey="outstanding" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort}/><SortableTableHeader label="Due" sortKey="dueOn" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort}/><SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDir} onSort={toggleSort}/><th>Action</th></tr></thead><tbody>{invoices.length===0?<TableEmptyRow colSpan={7} message="No invoices created."/>:visible.length===0?<TableEmptyRow colSpan={7} message="No invoices match these filters." actionLabel="Clear filters" onAction={()=>{setQuery('');setStatus('ALL');setCurrency('');setDueFrom('');setDueTo('');setPage(0)}}/>:visible.map(row=><tr key={row.id}><td>{row.invoiceNumber}</td><td>{row.studentId}</td><td>{row.totalAmount.toLocaleString()} {row.currency}</td><td>{row.outstanding.toLocaleString()} {row.currency}</td><td>{row.dueOn}</td><td><Badge tone={row.status==='POSTED'?'success':'neutral'}>{row.status}</Badge></td><td><TableRowActions actions={[
  {label:'View invoice',icon:Eye,onClick:()=>setSelectedInvoice(row)},
  ...(row.status==='DRAFT'?[{label:'Post invoice',icon:Send,tone:'success' as const,onClick:()=>onPost(row.id)}]:[]),
]}/></td></tr>)}</tbody></table></div>
    {selectedInvoice&&<ModalShell title={`Invoice ${selectedInvoice.invoiceNumber}`} description={`Student ID: ${selectedInvoice.studentId}`} icon={<FileText size={20}/>} onClose={()=>setSelectedInvoice(null)} footer={<Button type="button" variant="outline" onClick={()=>setSelectedInvoice(null)}>Close</Button>}>
      <div className="detail-grid">
        <div className="detail-item"><span>Invoice number</span><strong>{selectedInvoice.invoiceNumber}</strong></div>
        <div className="detail-item"><span>Student ID</span><strong>{selectedInvoice.studentId}</strong></div>
        <div className="detail-item"><span>Total</span><strong>{selectedInvoice.totalAmount.toLocaleString()} {selectedInvoice.currency}</strong></div>
        <div className="detail-item"><span>Outstanding</span><strong>{selectedInvoice.outstanding.toLocaleString()} {selectedInvoice.currency}</strong></div>
        <div className="detail-item"><span>Due date</span><strong>{selectedInvoice.dueOn}</strong></div>
        <div className="detail-item"><span>Status</span><strong>{selectedInvoice.status}</strong></div>
      </div>
      <div className="live-form-heading"><strong>Invoice line items ({selectedInvoice.lines.length})</strong></div>
      {selectedInvoice.lines.length
        ? <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Description</th><th>Quantity</th><th>Unit amount</th><th>Line total</th></tr></thead><tbody>
          {selectedInvoice.lines.map((line) => <tr key={line.id}><td>{line.description}</td><td>{line.quantity}</td><td>{line.unitAmount.toLocaleString()} {selectedInvoice.currency}</td><td>{line.lineAmount.toLocaleString()} {selectedInvoice.currency}</td></tr>)}
        </tbody></table></div>
        : <p className="settings-muted-copy">No line items are available for this invoice.</p>}
    </ModalShell>}
    {sorted.length>0&&<TablePagination page={page} pageSize={pageSize} total={sorted.length} pageSizeOptions={[10,25,50,100]} onPageChange={setPage} onPageSizeChange={size=>{setPageSize(size);setPage(0)}} label="Invoices pages"/>}
  </Card></>
}

function FinanceOverview({invoices,refunds,summary,budgets,paymentsReceivedTrend}:{invoices:ApiInvoice[];refunds:ApiRefund[];summary:ApiFinanceDashboardSummary|null;budgets:ApiInstitutionalBudget[];paymentsReceivedTrend:ApiPaymentsReceivedTrend|null}){
  const totals=new Map<string,{billed:number;outstanding:number}>()
  invoices.filter(row=>row.status==='POSTED').forEach(row=>{
    const total=totals.get(row.currency)??{billed:0,outstanding:0}
    total.billed+=row.totalAmount;total.outstanding+=row.outstanding;totals.set(row.currency,total)
  })
  const pendingRefunds=refunds.filter(row=>row.status==='PENDING').length
  const now=new Date()
  const today=`${now.getFullYear()}-${String(now.getMonth()+1).padStart(2,'0')}-${String(now.getDate()).padStart(2,'0')}`
  const overdueByCurrency=new Map<string,{count:number;amount:number}>()
  invoices.filter(row=>row.status==='POSTED'&&row.outstanding>0&&row.dueOn<today).forEach(row=>{
    const overdue=overdueByCurrency.get(row.currency)??{count:0,amount:0}
    overdue.count+=1
    overdue.amount+=row.outstanding
    overdueByCurrency.set(row.currency,overdue)
  })
  const approvedBudgets=budgets.filter(row=>row.status==='APPROVED')
  const budgetTotals=new Map<string,{allocated:number;spent:number}>()
  approvedBudgets.forEach(row=>{
    const total=budgetTotals.get(row.currency)??{allocated:0,spent:0}
    total.allocated+=row.allocatedAmount
    total.spent+=row.spentAmount
    budgetTotals.set(row.currency,total)
  })
  const budgetRows=approvedBudgets.slice().sort((left,right)=>right.academicYear.localeCompare(left.academicYear)).slice(0,6)
  const destinations=[
    {label:'Fees & billing',description:'Manage fee schedules, invoices, and billing batches.',href:'/finance/billing',icon:CreditCard},
    {label:'Payments & reconciliation',description:'Match payments and resolve unmatched transactions.',href:'/finance/reconciliation',icon:RotateCcw},
    {label:'Student accounts',description:'Review account balances, statements, and holds.',href:'/finance/accounts',icon:FileText},
    {label:'Budgets',description:'Create and review institutional budget allocations.',href:'/finance/budgets',icon:Plus},
    {label:'Refunds & adjustments',description:'Review refund requests and adjustment decisions.',href:'/finance/refunds',icon:Download},
  ]
  return <>
    <div className="stats-grid module-kpi-strip">
      {[...totals].map(([currency,total])=><KpiCard key={currency} label={`${currency} posted billing`} value={total.billed.toLocaleString()} detail={`Collected ${(total.billed-total.outstanding).toLocaleString()} · Outstanding ${total.outstanding.toLocaleString()}`} tone="blue" icon={CreditCard}/>)}
      {[...overdueByCurrency].map(([currency,overdue])=><KpiCard key={`overdue-${currency}`} label={`${currency} overdue receivables`} value={overdue.amount.toLocaleString()} detail={`${overdue.count} posted invoices past due`} tone="amber" icon={FileText}/>)}
      <KpiCard label="Pending refunds" value={pendingRefunds.toLocaleString()} detail={`${refunds.length} requests total`} tone="amber" icon={RotateCcw}/>
      {[...budgetTotals].map(([currency,total])=><KpiCard key={`budget-${currency}`} label={`${currency} budget utilization`} value={`${total.allocated>0?Math.round(total.spent/total.allocated*100):0}%`} detail={`${total.spent.toLocaleString()} spent of ${total.allocated.toLocaleString()} approved`} tone={total.allocated>0&&total.spent>total.allocated?'amber':'teal'} icon={CreditCard}/>)}
      {summary && <>
        <KpiCard label="Unmatched reconciliation items" value={`${summary.unmatchedItems}`} detail={`${summary.unappliedItems} unapplied items`} tone="purple" icon={RotateCcw}/>
        <KpiCard label="Reconciliation batches" value={`${summary.reconciliationBatches}`} detail={`${summary.matchedItems} matched transactions`} tone="blue" icon={FileText}/>
        <KpiCard label="Pending finance approvals" value={`${summary.pendingAdjustments + summary.pendingRefunds}`} detail={`${summary.pendingAdjustments} adjustments · ${summary.pendingRefunds} refunds`} tone="amber" icon={FileText}/>
        {summary.ledgerBalances.map((balance) => <KpiCard key={balance.currency} label={`${balance.currency} ledger balance`} value={balance.balance.toLocaleString()} detail="Posted ledger balance" tone="teal" icon={CreditCard}/>)}
      </>}
    </div>
    <Card className="live-table-card">
      <div className="live-form-heading"><div><strong>Payments received · last 12 months</strong><small>Recorded receipts by month and currency; reversed receipts excluded.</small></div></div>
      {paymentsReceivedTrend?.months.length ? [...new Set(paymentsReceivedTrend.months.map(row=>row.currency))].sort().map(currency=>{
        const rows=paymentsReceivedTrend.months.filter(row=>row.currency===currency)
        const maximum=Math.max(1,...rows.map(row=>row.amount))
        return <section key={currency} className="finance-payment-trend">
          <strong>{currency}</strong>
          <div className="dashboard-trend-chart" role="img" aria-label={`${currency} payments received per month for the last 12 months`}>
            {rows.map(row=><div className="dashboard-trend-month" key={row.month}>
              <span className="dashboard-trend-bars" title={`${row.month}: ${row.amount.toLocaleString()} ${currency} from ${row.receiptCount} receipts`}>
                <i className="dashboard-trend-students" style={{height:`${row.amount>0?Math.max(2,row.amount/maximum*100):0}%`}}/>
              </span><span>{row.month.slice(5)}</span>
            </div>)}
          </div>
          <details className="dashboard-chart-data"><summary>View {currency} monthly payments as a table</summary>
            <div className="dashboard-data-table-wrap"><table className="dashboard-data-table">
              <caption>{currency} payments received by month</caption>
              <thead><tr><th>Month</th><th>Amount</th><th>Receipts</th></tr></thead>
              <tbody>{rows.map(row=><tr key={row.month}><td>{row.month}</td><td>{row.amount.toLocaleString()} {currency}</td><td>{row.receiptCount.toLocaleString()}</td></tr>)}</tbody>
            </table></div>
          </details>
        </section>
      }) : <p className="system-admin-muted">No non-reversed payment receipts were recorded in the last 12 months.</p>}
    </Card>
    <Card className="live-table-card">
      <div className="live-form-heading"><div><strong>Approved budget execution</strong><small>Spending against approved allocations; currencies are kept separate.</small></div><Link to="/finance/budgets">Manage budgets</Link></div>
      <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Academic year</th><th>Unit / department</th><th>Category</th><th>Allocated</th><th>Spent</th><th>Utilization</th></tr></thead><tbody>
        {budgetRows.length?budgetRows.map(row=><tr key={row.id}><td>{row.academicYear}</td><td>{row.unitOrDepartment}</td><td>{row.category}</td><td>{row.allocatedAmount.toLocaleString()} {row.currency}</td><td>{row.spentAmount.toLocaleString()} {row.currency}</td><td>{row.allocatedAmount>0?`${Math.round(row.spentAmount/row.allocatedAmount*100)}%`:'—'}</td></tr>):<TableEmptyRow colSpan={6} message="No approved budget allocations are available."/>}
      </tbody></table></div>
    </Card>
    <GeneralLedgerAndFxPanel />
    <FinanceDocumentGeneratorCard />
    <Card className="finance-overview-card">
      <div className="live-form-heading"><strong>Finance workflows</strong><small>Choose a workspace to continue</small></div>
      <div className="finance-destination-grid">{destinations.map(({label,description,href,icon:Icon})=><Link className="finance-destination" to={href} key={href}><span className="finance-destination-icon"><Icon size={18}/></span><span><strong>{label}</strong><small>{description}</small></span><span aria-hidden="true">→</span></Link>)}</div>
    </Card>
    <ModuleAnalyticsPanel reportType="FINANCE" requiredPermission="finance.view" />
  </>
}

function FinanceBudgets({budgets,units,periods,onRefresh}:{budgets:ApiInstitutionalBudget[];units:ApiAcademicUnit[];periods:Awaited<ReturnType<typeof admissionsApi.financeAcademicPeriods>>;onRefresh:()=>void}){
  const [createOpen,setCreateOpen]=useState(false)
  const [selectedBudget,setSelectedBudget]=useState<ApiInstitutionalBudget|null>(null)
  const [variance,setVariance]=useState<Awaited<ReturnType<typeof admissionsApi.budgetVariance>>|null>(null)
  useEffect(()=>{let active=true;void admissionsApi.budgetVariance().then(rows=>{if(active)setVariance(rows)}).catch(()=>{if(active)setVariance(null)});return()=>{active=false}},[budgets])
  const createBudget=async(event:FormEvent<HTMLFormElement>)=>{
    event.preventDefault()
    const formElement=event.currentTarget
    const form=new FormData(formElement)
    const selectedUnit=units.find(unit=>unit.id===String(form.get('academicUnitId')))
    if(!selectedUnit){toast.error('Select an existing academic unit.');return}
    try{
      await admissionsApi.createInstitutionalBudget({
        academicYear:String(form.get('academicYear')).trim(),
        unitOrDepartment:selectedUnit.name,
        category:String(form.get('category')).trim(),
        allocatedAmount:Number(form.get('allocatedAmount')),
        currency:String(form.get('currency')).trim()||'UGX',
        notes:String(form.get('notes')).trim()||undefined,
      })
      toast.success('Budget created.')
      formElement.reset()
      setCreateOpen(false)
      onRefresh()
    }catch(error){
      toast.error(error instanceof Error?error.message:'Could not create budget.')
    }
  }
  const approveBudget=async(id:string)=>{
    try{
      await admissionsApi.updateInstitutionalBudget(id,{status:'APPROVED'})
      toast.success('Budget approved.')
      onRefresh()
    }catch(error){
      toast.error(error instanceof Error?error.message:'Could not approve budget.')
    }
  }
  const academicYears=[...new Set(periods.map(period=>period.academicYear))].sort().reverse()
  const selectedVariance=selectedBudget?variance?.rows.find(row=>row.budgetId===selectedBudget.id):null
  return <Card className="live-table-card finance-budgets-card">
    <div className="live-form-heading"><div><strong>Institutional budgets ({budgets.length})</strong><small>Departmental and academic-year budget allocations</small></div><Button type="button" onClick={()=>setCreateOpen(true)}><Plus size={14}/>Create budget</Button></div>
    {createOpen&&<ModalShell title="Create budget allocation" description="Set an academic-year budget for a unit or department." icon={<Plus size={20}/>} onClose={()=>setCreateOpen(false)} footer={<><Button type="button" variant="ghost" onClick={()=>setCreateOpen(false)}>Cancel</Button><Button type="submit" form="create-institutional-budget">Create budget</Button></>}>
      <form id="create-institutional-budget" className="modal-form-grid" onSubmit={event=>void createBudget(event)}>
        <label>Academic year<select name="academicYear" required defaultValue="" disabled={!academicYears.length}><option value="" disabled>Select academic year</option>{academicYears.map(year=><option key={year} value={year}>{year}</option>)}</select></label>
        <label>Unit / Department<select name="academicUnitId" required defaultValue="" disabled={!units.length}><option value="" disabled>Select academic unit</option>{units.map(unit=><option key={unit.id} value={unit.id}>{unit.type} · {unit.code} · {unit.name}{unit.parentName?` · ${unit.parentName}`:''}</option>)}</select></label>
        <label>Category<input name="category" required defaultValue="Operations"/></label>
        <label>Allocated amount<input name="allocatedAmount" type="number" step="0.01" min="0" required/></label>
        <label>Currency<input name="currency" defaultValue="UGX" maxLength={12}/></label>
        <label>Notes<input name="notes" maxLength={500}/></label>
      </form>
    </ModalShell>}
    <div className="table-responsive"><table className="data-table live-data-table">
      <thead><tr><th>Year</th><th>Unit / Department</th><th>Category</th><th>Allocated</th><th>Spent</th><th>Status</th><th>Action</th></tr></thead>
      <tbody>{budgets.length?budgets.map(budget=><tr key={budget.id}>
        <td>{budget.academicYear}</td><td><strong>{budget.unitOrDepartment}</strong></td><td>{budget.category}</td>
        <td>{budget.allocatedAmount.toLocaleString()} {budget.currency}</td><td>{budget.spentAmount.toLocaleString()} {budget.currency}</td>
        <td><Badge tone={budget.status==='APPROVED'?'success':budget.status==='CLOSED'?'neutral':'warning'}>{budget.status}</Badge></td>
        <td><TableRowActions actions={[
          {label:'View budget',icon:Eye,onClick:()=>setSelectedBudget(budget)},
          ...(budget.status==='DRAFT'?[{label:'Approve budget',icon:Check,tone:'success' as const,onClick:()=>void approveBudget(budget.id)}]:[]),
        ]}/></td>
      </tr>):<TableEmptyRow colSpan={7} message="No institutional budgets created yet."/>}</tbody>
    </table></div>
    <div className="live-form-heading"><div><strong>Budget variance analysis</strong><small>Allocated vs committed vs spent, approved revision movement and utilisation{variance?` · Overall utilisation ${variance.overallUtilizationPercent.toLocaleString()}%`:''}</small></div></div>
    <div className="table-responsive"><table className="data-table live-data-table">
      <thead><tr><th>Budget line</th><th>Allocated</th><th>Approved revisions</th><th>Committed</th><th>Spent</th><th>Available</th><th>Variance</th><th>Utilisation</th></tr></thead>
      <tbody>{variance&&variance.rows.length?variance.rows.map(row=><tr key={row.budgetId}>
        <td><strong>{row.unitOrDepartment}</strong><small>{row.academicYear} · {row.category} · {row.status}</small></td>
        <td>{row.allocatedAmount.toLocaleString()} {row.currency}</td>
        <td>{row.approvedRevisionDelta.toLocaleString()} {row.currency}</td>
        <td>{row.committedAmount.toLocaleString()} {row.currency}</td>
        <td>{row.spentAmount.toLocaleString()} {row.currency}</td>
        <td>{row.availableAmount.toLocaleString()} {row.currency}</td>
        <td>{row.varianceAmount.toLocaleString()} {row.currency}</td>
        <td><Badge tone={row.utilizationPercent>=95?'warning':'success'}>{row.utilizationPercent.toLocaleString()}%</Badge></td>
      </tr>):<TableEmptyRow colSpan={8} message="Budget variance is unavailable for these budgets."/>}</tbody>
    </table></div>
    {selectedBudget&&<ModalShell title={`Budget · ${selectedBudget.unitOrDepartment}`} description={`${selectedBudget.academicYear} · ${selectedBudget.category}`} onClose={()=>setSelectedBudget(null)} footer={<Button type="button" variant="outline" onClick={()=>setSelectedBudget(null)}>Close</Button>}>
      <div className="detail-grid">
        <div className="detail-item"><span>Academic year</span><strong>{selectedBudget.academicYear}</strong></div>
        <div className="detail-item"><span>Unit / Department</span><strong>{selectedBudget.unitOrDepartment}</strong></div>
        <div className="detail-item"><span>Category</span><strong>{selectedBudget.category}</strong></div>
        <div className="detail-item"><span>Allocated</span><strong>{selectedBudget.allocatedAmount.toLocaleString()} {selectedBudget.currency}</strong></div>
        <div className="detail-item"><span>Spent</span><strong>{selectedBudget.spentAmount.toLocaleString()} {selectedBudget.currency}</strong></div>
        <div className="detail-item"><span>Status</span><strong>{selectedBudget.status}</strong></div>
        <div className="detail-item"><span>Notes</span><strong>{selectedBudget.notes??'—'}</strong></div>
      </div>
      {selectedVariance&&<><div className="live-form-heading"><strong>Execution and variance</strong></div><div className="detail-grid">
        <div className="detail-item"><span>Approved revisions</span><strong>{selectedVariance.approvedRevisionDelta.toLocaleString()} {selectedBudget.currency}</strong></div>
        <div className="detail-item"><span>Committed</span><strong>{selectedVariance.committedAmount.toLocaleString()} {selectedBudget.currency}</strong></div>
        <div className="detail-item"><span>Available</span><strong>{selectedVariance.availableAmount.toLocaleString()} {selectedBudget.currency}</strong></div>
        <div className="detail-item"><span>Variance</span><strong>{selectedVariance.varianceAmount.toLocaleString()} {selectedBudget.currency}</strong></div>
        <div className="detail-item"><span>Utilization</span><strong>{selectedVariance.utilizationPercent.toLocaleString()}%</strong></div>
      </div></>}
    </ModalShell>}
  </Card>
}

function GeneralLedgerAndFxPanel(){
  const [reportType,setReportType]=useState<'TRIAL_BALANCE'|'INCOME_STATEMENT'|'BALANCE_SHEET'>('TRIAL_BALANCE')
  const [glReport,setGlReport]=useState<Awaited<ReturnType<typeof admissionsApi.generalLedgerReport>>|null>(null)
  const [fxRows,setFxRows]=useState<Awaited<ReturnType<typeof admissionsApi.fxSettlements>>>([])
  const [loading,setLoading]=useState(false)

  useEffect(()=>{
    let active=true
    setLoading(true)
    void Promise.all([
      admissionsApi.generalLedgerReport(reportType).catch(()=>null),
      admissionsApi.fxSettlements().catch(()=>[]),
    ]).then(([gl,fx])=>{
      if(!active)return
      setGlReport(gl)
      setFxRows(fx)
      setLoading(false)
    })
    return ()=>{active=false}
  },[reportType])

  return <><div className="table-filter-row">
      <div className="student-row-actions">
        <select aria-label="General ledger statement" value={reportType} onChange={e=>setReportType(e.target.value as typeof reportType)}>
          <option value="TRIAL_BALANCE">Trial Balance</option>
          <option value="INCOME_STATEMENT">Income Statement</option>
          <option value="BALANCE_SHEET">Balance Sheet</option>
        </select>
        <Button type="button" size="sm" variant="outline" exportFormat="csv" disabled={!glReport?.lines?.length} onClick={()=>{
          if(!glReport)return
          downloadCsv(`gl-${reportType.toLowerCase()}.csv`,['Account Code','Account Name','Type','Debit','Credit','Net Balance'],glReport.lines.map(r=>[r.accountCode,r.accountName,r.accountType,r.debit,r.credit,r.balance]))
          toast.success('General ledger CSV exported.')
        }}><Download size={14}/> Export CSV</Button>
        <Button type="button" size="sm" variant="outline" exportFormat="pdf" disabled={!glReport?.lines?.length} onClick={()=>{
          if(!glReport)return
          const {doc,startY,maxY,addBrandedPage,finalize}=createBrandedPdf({title:`GENERAL LEDGER · ${reportType.replace(/_/g,' ')}`,subtitle:glReport.balanced?'Balanced':'Out of balance'})
          let y=startY
          doc.setFontSize(9)
          for(const r of glReport.lines){
            if(y>maxY)y=addBrandedPage()
            doc.text(`${r.accountCode} · ${r.accountName} (${r.accountType}) — Dr: ${r.debit.toLocaleString()} · Cr: ${r.credit.toLocaleString()} · Net: ${r.balance.toLocaleString()}`,14,y)
            y+=6
          }
          finalize(`gl-${reportType.toLowerCase()}.pdf`)
          toast.success('General ledger PDF exported.')
        }}><Download size={14}/> Export PDF</Button>
      </div>
  </div><Card className="live-table-card"><div className="live-form-heading"><div><strong>General Ledger &amp; FX Settlements</strong><small>Double-entry statements and multi-currency settlement history</small></div></div>
    {loading&&<TableSkeleton rows={3} columns={5} label="Loading general ledger"/>}
    {!loading&&glReport&&<div className="table-responsive"><table className="data-table live-data-table">
      <thead><tr><th>Account</th><th>Type</th><th>Debit</th><th>Credit</th><th>Net balance</th></tr></thead>
      <tbody>{glReport.lines.length?glReport.lines.map(r=><tr key={r.accountCode}>
        <td><strong>{r.accountCode}</strong> · {r.accountName}</td><td>{r.accountType}</td>
        <td>{r.debit.toLocaleString()}</td><td>{r.credit.toLocaleString()}</td>
        <td><strong>{r.balance.toLocaleString()}</strong></td>
      </tr>):<TableEmptyRow colSpan={5} message="No ledger entries posted yet."/>}</tbody>
      <tfoot><tr><th colSpan={2}>Totals ({glReport.balanced?'Balanced':'Out of balance'})</th><th>{glReport.totalDebit.toLocaleString()}</th><th>{glReport.totalCredit.toLocaleString()}</th><th/></tr></tfoot>
    </table></div>}
    {fxRows.length>0&&<div className="table-responsive" style={{marginTop:14}}><table className="data-table live-data-table">
      <thead><tr><th>Invoice</th><th>Source</th><th>Target (UGX)</th><th>Rate</th><th>Gain / Loss</th><th>Settled</th></tr></thead>
      <tbody>{fxRows.map(fx=><tr key={fx.id}>
        <td className="reference-code">{fx.invoiceId.slice(0,8)}</td>
        <td>{fx.sourceAmount.toLocaleString()} {fx.sourceCurrency}</td>
        <td>{fx.targetAmount.toLocaleString()} {fx.targetCurrency}</td>
        <td>{fx.conversionRate}</td>
        <td>{fx.realizedGainLossUgx.toLocaleString()}</td>
        <td>{new Date(fx.settledAt).toLocaleString()}</td>
      </tr>)}</tbody>
    </table></div>}
  </Card></>
}

function FinanceDocumentGeneratorCard(){
  const [docKind,setDocKind]=useState<'financial-statements/students'|'payment-receipts'|'fee-assessments'|'application-acknowledgements'|'examination-permits'|'registration-confirmations'|'student-invoices'>('financial-statements/students')
  const [entityId,setEntityId]=useState('')
  const [busy,setBusy]=useState(false)
  const [issued,setIssued]=useState<Awaited<ReturnType<typeof admissionsApi.generateFinanceDoc>>|null>(null)

  const generate=async(e:FormEvent<HTMLFormElement>)=>{
    e.preventDefault()
    if(!entityId.trim())return
    setBusy(true)
    try{
      const res=await admissionsApi.generateFinanceDoc(docKind,entityId.trim())
      setIssued(res)
      toast.success(`Generated ${res.reference}.`)
    }catch(err){
      toast.error(err instanceof Error?err.message:'Could not generate finance document.')
    }finally{setBusy(false)}
  }

  return <Card className="live-table-card">
    <div className="live-form-heading">
      <div><strong>Official Finance &amp; Lifecycle Document Generator</strong><small>Generate verifiable PDF records for financial statements, receipts, fee assessments, acknowledgements, and exam permits</small></div>
    </div>
    <form className="live-form-grid" onSubmit={e=>void generate(e)}>
      <label className="live-field"><span>Document type</span>
        <select value={docKind} onChange={e=>setDocKind(e.target.value as typeof docKind)}>
          <option value="financial-statements/students">Student Financial Statement (Student ID)</option>
          <option value="payment-receipts">Official Payment Receipt (Payment ID)</option>
          <option value="fee-assessments">Fee Assessment Notice (Assessment ID)</option>
          <option value="application-acknowledgements">Application Acknowledgement (Application ID)</option>
          <option value="examination-permits">Examination Permit (Permit ID)</option>
          <option value="registration-confirmations">Registration Confirmation (Registration ID)</option>
          <option value="student-invoices">Student Invoice PDF (Invoice ID)</option>
        </select>
      </label>
      <label className="live-field"><span>Record / Student UUID</span>
        <input value={entityId} onChange={e=>setEntityId(e.target.value)} placeholder="Paste UUID of student, payment, assessment, application, or permit" required/>
      </label>
      <div className="live-field" style={{alignSelf:'end'}}>
        <Button type="submit" loading={busy}><FileText size={14}/> Generate official PDF</Button>
      </div>
    </form>
    {issued&&<div className="role-banner" style={{marginTop:12}}>
      <div><strong>Issued: {issued.reference}</strong><span>{issued.studentName} ({issued.studentNumber}) · Status: {issued.status}</span></div>
      <Button type="button" size="sm" variant="outline" onClick={()=>window.open(`/api/v1/documents/${encodeURIComponent(issued.id)}/download`,'_blank')}>Open PDF</Button>
    </div>}
  </Card>
}
