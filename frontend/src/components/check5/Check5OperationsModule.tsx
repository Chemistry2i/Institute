import { useEffect, useMemo, useState, type FormEvent } from 'react'
import toast from 'react-hot-toast'
import { Download, Plus, RefreshCw } from 'lucide-react'
import { admissionsApi, type ApiCheck5Field, type ApiCheck5TableSchema } from '../../admissions-api'
import { Button, Card, EmptyNotice, ErrorState, TableSkeleton } from '../ui'

type Area = 'student'|'welfare'|'finance'|'staff'|'examinations'|'research'|'governance'|'documents'

const modules: Array<{ area: Area; label: string; tables: Array<{ table: string; label: string }> }> = [
  { area: 'student', label: 'Student workflows', tables: [
    { table: 'course_exemptions', label: 'Course exemptions' },
    { table: 'results_remark_requests', label: 'Results remarks' },
    { table: 'academic_improvement_plans', label: 'Improvement plans' },
    { table: 'discontinuation_records', label: 'Discontinuation' },
    { table: 'supplementary_examinations', label: 'Supplementary examinations' },
    { table: 'student_return_requests', label: 'Student returns' },
  ]},
  { area: 'welfare', label: 'Welfare & discipline', tables: [
    { table: 'disciplinary_evidence', label: 'Disciplinary evidence' },
    { table: 'disciplinary_hearings', label: 'Disciplinary hearings' },
    { table: 'disciplinary_decisions', label: 'Disciplinary decisions' },
    { table: 'complaint_assignments', label: 'Complaint assignments' },
    { table: 'complaint_resolutions', label: 'Complaint resolutions' },
  ]},
  { area: 'finance', label: 'Finance & procurement', tables: [
    { table: 'exchange_rates', label: 'Exchange rates' },
    { table: 'payment_reconciliation_batches', label: 'Reconciliation batches' },
    { table: 'payment_reconciliation_items', label: 'Reconciliation items' },
    { table: 'financial_adjustment_requests', label: 'Financial adjustments' },
    { table: 'refund_transactions', label: 'Refund transactions' },
    { table: 'budget_allocations', label: 'Budget allocations' },
    { table: 'budget_revisions', label: 'Budget revisions' },
    { table: 'purchase_requests', label: 'Purchase requests' },
    { table: 'procurement_plans', label: 'Procurement plans' },
    { table: 'supplier_quotations', label: 'Supplier quotations' },
    { table: 'supplier_payments', label: 'Supplier payments' },
    { table: 'payroll_periods', label: 'Payroll periods' },
    { table: 'payroll_records', label: 'Payroll records' },
    { table: 'payroll_approvals', label: 'Payroll approvals' },
    { table: 'payslips', label: 'Payslips' },
  ]},
  { area: 'staff', label: 'Staff development', tables: [
    { table: 'staff_promotion_requests', label: 'Promotion requests' },
    { table: 'staff_transfer_requests', label: 'Transfer requests' },
    { table: 'staff_training_requests', label: 'Training requests' },
    { table: 'staff_training_records', label: 'Training records' },
  ]},
  { area: 'examinations', label: 'Examinations & QA', tables: [
    { table: 'examination_paper_versions', label: 'Paper versions' },
    { table: 'examination_moderations', label: 'Moderations' },
    { table: 'examination_venues', label: 'Exam venues' },
    { table: 'invigilation_assignments', label: 'Invigilation assignments' },
    { table: 'invigilation_reports', label: 'Invigilation reports' },
    { table: 'quality_assurance_reviews', label: 'QA reviews' },
    { table: 'quality_assurance_findings', label: 'QA findings' },
    { table: 'corrective_action_plans', label: 'Corrective actions' },
    { table: 'accreditation_reviews', label: 'Accreditation reviews' },
  ]},
  { area: 'research', label: 'Research', tables: [
    { table: 'research_proposals', label: 'Research proposals' },
    { table: 'research_team_members', label: 'Research team' },
    { table: 'research_supervisors', label: 'Research supervisors' },
    { table: 'research_ethics_approvals', label: 'Ethics approvals' },
    { table: 'research_expenditure', label: 'Research expenditure' },
    { table: 'research_progress_reports', label: 'Progress reports' },
  ]},
  { area: 'governance', label: 'Governance', tables: [
    { table: 'meeting_agendas', label: 'Meeting agendas' },
    { table: 'meeting_attendees', label: 'Meeting attendees' },
    { table: 'meeting_minutes', label: 'Meeting minutes' },
    { table: 'meeting_resolutions', label: 'Meeting resolutions' },
    { table: 'meeting_action_items', label: 'Meeting action items' },
    { table: 'policy_versions', label: 'Policy versions' },
    { table: 'risk_mitigation_actions', label: 'Risk mitigation' },
    { table: 'compliance_reviews', label: 'Compliance reviews' },
    { table: 'audit_findings', label: 'Audit findings' },
    { table: 'integration_logs', label: 'Integration logs' },
    { table: 'asset_assignments', label: 'Asset assignments' },
  ]},
  { area: 'documents', label: 'Document records', tables: [
    { table: 'application_acknowledgements', label: 'Application acknowledgements' },
    { table: 'admission_letters', label: 'Admission letters' },
    { table: 'fee_assessment_documents', label: 'Fee assessments' },
    { table: 'student_invoice_documents', label: 'Student invoices' },
    { table: 'payment_receipt_documents', label: 'Payment receipts' },
    { table: 'financial_statement_documents', label: 'Financial statements' },
    { table: 'examination_permit_documents', label: 'Examination permits' },
  ]},
]

export function Check5OperationsModule() {
  const [area, setArea] = useState<Area>('student')
  const [table, setTable] = useState(modules[0].tables[0].table)
  const [rows, setRows] = useState<Array<Record<string, unknown>>>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [schema, setSchema] = useState<ApiCheck5TableSchema | null>(null)
  const [schemaError, setSchemaError] = useState('')
  const [formValues, setFormValues] = useState<Record<string, string|boolean>>({})
  const [statusValues, setStatusValues] = useState<Record<string, string>>({})
  const [reloadKey, setReloadKey] = useState(0)
  const module = modules.find((item) => item.area === area)!

  useEffect(() => {
    setTable(modules.find((item) => item.area === area)!.tables[0].table)
  }, [area])

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.check5List(area, table)
      .then((result) => { if (active) setRows(result) })
      .catch((reason: unknown) => { if (active) setError(reason instanceof Error ? reason.message : 'Records could not be loaded') })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [area, table, reloadKey])

  useEffect(() => {
    let active = true
    setSchema(null)
    setSchemaError('')
    setFormValues({})
    void admissionsApi.check5Schema(area, table)
      .then((result) => {
        if (!active) return
        setSchema(result)
        setFormValues(Object.fromEntries(result.fields.map((field) =>
          [field.name, field.type === 'checkbox' ? false : ''])))
      })
      .catch((reason: unknown) => {
        if (active) setSchemaError(reason instanceof Error ? reason.message : 'Record fields could not be loaded')
      })
    return () => { active = false }
  }, [area, table])

  const columns = useMemo(() => {
    const names = new Set<string>()
    rows.forEach((row) => Object.keys(row).forEach((key) => { if (key !== 'institution_id') names.add(key) }))
    return [...names].slice(0, 9)
  }, [rows])

  const create = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!schema) return
    try {
      const payload = Object.fromEntries(schema.fields.flatMap((field) => {
        const value = formValues[field.name]
        if (field.type === 'checkbox') return [[field.name, value === true]]
        if (value === undefined || value === '') return []
        return [[field.name, value]]
      }))
      await admissionsApi.check5Create(area, table, payload)
      toast.success('Record created')
      setFormValues(Object.fromEntries(schema.fields.map((field) =>
        [field.name, field.type === 'checkbox' ? false : ''])))
      setReloadKey((key) => key + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Record could not be created') }
  }

  const updateStatus = async (row: Record<string, unknown>, status: string) => {
    const id = String(row.id ?? '')
    if (!id) return
    try {
      await admissionsApi.check5Status(area, table, id, status)
      toast.success('Status updated')
      setReloadKey((key) => key + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Status could not be updated') }
  }

  const renderField = (field: ApiCheck5Field) => {
    const value = formValues[field.name] ?? (field.type === 'checkbox' ? false : '')
    const update = (nextValue: string|boolean) =>
      setFormValues((current) => ({ ...current, [field.name]: nextValue }))
    if (field.type === 'checkbox') {
      return <label className="live-field" key={field.name}>
        <span>{field.label}</span>
        <input type="checkbox" checked={value === true} onChange={(event) => update(event.target.checked)} />
      </label>
    }
    if (field.type === 'textarea') {
      return <label className="live-field" key={field.name}>
        <span>{field.label}{field.required ? ' *' : ''}</span>
        <textarea value={String(value)} maxLength={field.maxLength ?? undefined} required={field.required}
          onChange={(event) => update(event.target.value)} rows={4} />
      </label>
    }
    if (field.type === 'select') {
      return <label className="live-field" key={field.name}>
        <span>{field.label}{field.required ? ' *' : ''}</span>
        <select value={String(value)} required={field.required} onChange={(event) => update(event.target.value)}>
          <option value="">Select an option</option>
          {field.options.map((option) => <option key={option} value={option}>{option}</option>)}
        </select>
      </label>
    }
    return <label className="live-field" key={field.name}>
      <span>{field.label}{field.required ? ' *' : ''}</span>
      <input type={field.type} value={String(value)} required={field.required}
        maxLength={field.type === 'text' ? field.maxLength ?? undefined : undefined}
        step={field.type === 'number' ? field.scale === null ? 1 : 1 / (10 ** field.scale) : undefined}
        onChange={(event) => update(event.target.value)} />
    </label>
  }

  const exportCsv = () => {
    if (!rows.length) return toast.error('There are no rows to export')
    const headings = columns
    const lines = [headings.join(','), ...rows.map((row) =>
      headings.map((heading) => {
        let text = String(row[heading] ?? '')
        if (/^[\t\r=+\-@]/.test(text)) text = `'${text}`
        return /[",\n]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text
      }).join(','))]
    const blob = new Blob([lines.join('\n')], { type: 'text/csv;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${table}.csv`
    link.click()
    URL.revokeObjectURL(url)
  }

  return <div className="system-admin-workspace">
    <div className="admissions-page-heading system-admin-heading">
      <div><div className="eyebrow">CHECK5 institutional workflows</div><h2>Expanded institutional records</h2>
        <p>Manage the remaining student, welfare, finance, staff, examination, research, governance, and document records. PDF issuance remains in the official Documents module.</p></div>
      <div className="live-module-action-row">
        <Button variant="outline" onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14}/>Refresh</Button>
        <Button variant="outline" onClick={exportCsv}><Download size={14}/>Export CSV</Button>
      </div>
    </div>
    <Card className="system-admin-panel">
      <div className="card-header"><div><h2>{module.label}</h2><p>Select a record type and manage its institution-scoped records. The list shows up to 500 recent rows.</p></div></div>
      <div className="live-form-grid">
        <label className="live-field"><span>Module</span><select value={area} onChange={(event) => setArea(event.target.value as Area)}>
          {modules.map((item) => <option key={item.area} value={item.area}>{item.label}</option>)}
        </select></label>
        <label className="live-field"><span>Record type</span><select value={table} onChange={(event) => setTable(event.target.value)}>
          {module.tables.map((item) => <option key={item.table} value={item.table}>{item.label}</option>)}
        </select></label>
      </div>
      {error && <ErrorState title="CHECK5 records unavailable" description={error} />}
      {loading ? <TableSkeleton rows={6} columns={5} label="Loading CHECK5 records"/> :
        rows.length ? <div className="table-responsive"><table className="data-table">        <thead><tr>{columns.map((column) => <th key={column}>{column.replace(/_/g,' ')}</th>)}</tr></thead>
          <tbody>{rows.map((row, index) => <tr key={String(row.id ?? index)}>
            {columns.map((column) => <td key={column}>{String(row[column] ?? '—')}</td>)}
          </tr>)}</tbody></table></div> : <EmptyNotice>No records have been created yet.</EmptyNotice>}
    </Card>
    <Card className="system-admin-panel">
      <div className="card-header"><div><h2>Create record</h2><p>Fields and validation are based on this record type’s schema.</p></div></div>
      {schemaError && <ErrorState title="Record fields unavailable" description={schemaError} />}
      <form onSubmit={create} className="maintenance-window-form">
        <div className="live-form-grid">{schema?.fields.map(renderField)}</div>
        <Button type="submit" disabled={!schema}><Plus size={14}/>Create record</Button>
      </form>
    </Card>
    {schema?.stateColumn && rows.some((row) => row[schema.stateColumn!] !== undefined) && <Card className="system-admin-panel">
      <div className="card-header"><div><h2>Workflow actions</h2><p>Only valid next states are available for each record.</p></div></div>
      <div className="table-responsive"><table className="data-table">
        <thead><tr><th>Record</th><th>Current state</th><th>Next state</th><th>Action</th></tr></thead>
        <tbody>{rows.filter((row) => row.id).map((row) => {
          const id = String(row.id)
          const currentState = String(row[schema.stateColumn!] ?? '')
          const transitions = schema.transitions[currentState] ?? []
          const selected = statusValues[id] && transitions.includes(statusValues[id])
            ? statusValues[id] : transitions[0] ?? ''
          return <tr key={id}>
            <td>{id.slice(0, 8)}</td><td>{currentState.replace(/_/g, ' ')}</td>
            <td><select aria-label={`Next state for ${id}`} value={selected}
              disabled={!transitions.length}
              onChange={(event) => setStatusValues((values) => ({ ...values, [id]: event.target.value }))}>
              {transitions.map((status) => <option key={status} value={status}>{status.replace(/_/g, ' ')}</option>)}
            </select></td>
            <td><Button variant="outline" size="sm" disabled={!selected}
              onClick={() => void updateStatus(row, selected)}>Apply</Button></td>
          </tr>
        })}</tbody>
      </table></div>
    </Card>}
  </div>
}
