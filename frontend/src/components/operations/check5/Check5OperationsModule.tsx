import { useEffect, useMemo, useState, type FormEvent, type ReactNode } from 'react'
import toast from 'react-hot-toast'
import { Download, Plus, RefreshCw } from 'lucide-react'
import { admissionsApi, type ApiCheck5Field, type ApiCheck5ReferenceOption, type ApiCheck5TableSchema } from '../../../admissions-api'
import { maskDatabaseId } from '../../../lib/formatters'
import { EntitySearchSelect } from '../../shared/EntitySearchSelect'
import { Button, Card, EmptyNotice, ErrorState, SortableTableHeader, TablePagination, TableSkeleton } from '../../shared/ui'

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
    { table: 'lti_launches', label: 'LTI launches' },
    { table: 'asset_assignments', label: 'Asset assignments' },
    { table: 'alumni_donations', label: 'Alumni donations' },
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

function check5FieldLabel(schema: ApiCheck5TableSchema | null, name: string) {
  return schema?.fields.find((field) => field.name === name)?.label
    ?? name.replace(/_/g, ' ').replace(/\b\w/g, (letter) => letter.toUpperCase())
}

function check5CellSummary(value: unknown) {
  if (value === null || value === undefined || value === '') return '—'
  if (typeof value === 'boolean') return value ? 'Yes' : 'No'
  if (Array.isArray(value)) return `${value.length} item${value.length === 1 ? '' : 's'}`
  if (typeof value === 'object') return 'Structured value'
  return String(value)
}

function Check5RecordValue({ value }: { value: unknown }): ReactNode {
  if (value === null || value === undefined || value === '') return '—'
  if (typeof value === 'boolean') return value ? 'Yes' : 'No'
  if (Array.isArray(value)) {
    return value.length
      ? <ul>{value.map((item, index) => <li key={index}><Check5RecordValue value={item} /></li>)}</ul>
      : 'None'
  }
  if (typeof value === 'object') {
    const entries = Object.entries(value)
    return entries.length
      ? <dl>{entries.map(([key, nestedValue]) => <div key={key}>
          <dt>{key.replace(/_/g, ' ').replace(/\b\w/g, (letter) => letter.toUpperCase())}</dt>
          <dd><Check5RecordValue value={nestedValue} /></dd>
        </div>)}</dl>
      : '—'
  }
  return String(value)
}

function Check5RelatedReference({ area, table, field, value }: {
  area: Area
  table: string
  field: ApiCheck5Field
  value: string
}) {
  const [label, setLabel] = useState<string | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    void admissionsApi.check5References(area, table, field.name, value)
      .then((options) => {
        if (!active) return
        const related = options.find((option) => option.value === value)
        if (related) setLabel(related.label)
        else setError('No matching related record; reference ID shown.')
      })
      .catch((reason: unknown) => {
        if (active) setError(reason instanceof Error ? reason.message : 'Related record label could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [area, table, field.name, value])

  return <span>
    {loading ? 'Loading related record...' : label ?? error}
    <small>Reference ID: {maskDatabaseId(value)}</small>
  </span>
}

function Check5RecordDetails({ area, table, row, schema }: {
  area: Area
  table: string
  row: Record<string, unknown>
  schema: ApiCheck5TableSchema | null
}) {
  const [expanded, setExpanded] = useState(false)

  return <details onToggle={(event) => setExpanded(event.currentTarget.open)}>
    <summary>View record</summary>
    {expanded && <dl>{Object.entries(row)
      .filter(([key]) => key !== 'institution_id')
      .map(([key, value]) => {
        const field = schema?.fields.find((candidate) => candidate.name === key)
        const referenceValue = typeof value === 'string'
          ? value.trim()
          : typeof value === 'number' ? String(value) : ''
        const isReference = Boolean(field?.reference && referenceValue)
        return <div key={key}>
          <dt>{check5FieldLabel(schema, key)}</dt>
          <dd>{isReference && field
            ? <Check5RelatedReference area={area} table={table} field={field} value={referenceValue} />
            : <Check5RecordValue value={value} />}</dd>
        </div>
      })}
    </dl>}
  </details>
}

function Check5ReferenceField({ area, table, field, value, onChange }: {
  area: Area
  table: string
  field: ApiCheck5Field
  value: string
  onChange: (value: string) => void
}) {
  const [query, setQuery] = useState('')
  const [options, setOptions] = useState<ApiCheck5ReferenceOption[]>([])
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    const lookup = query.trim() || value
    const timer = window.setTimeout(() => {
      void admissionsApi.check5References(area, table, field.name, lookup)
        .then((result) => {
          if (!active) return
          setOptions((current) => {
            const selected = current.find((option) => option.value === value)
            return selected && !result.some((option) => option.value === value)
              ? [selected, ...result] : result
          })
          setError('')
        })
        .catch((reason: unknown) => {
          if (active) setError(reason instanceof Error ? reason.message : 'Related records could not be loaded')
        })
    }, 200)
    return () => {
      active = false
      window.clearTimeout(timer)
    }
  }, [area, table, field.name, query, value])

  return <>
    <EntitySearchSelect label={`${field.label}${field.required ? ' *' : ''}`}
      name={field.name} value={value} options={options} required={field.required}
      placeholder="Type to search records" onChange={onChange} onSearch={setQuery} />
    {error && <small role="status">{error}</small>}
  </>
}

export function Check5OperationsModule({ staffDevelopmentOnly = false, canManage = true, initialTable }: {
  staffDevelopmentOnly?: boolean
  canManage?: boolean
  initialTable?: string
}) {
  const [area, setArea] = useState<Area>(staffDevelopmentOnly ? 'staff' : 'student')
  const initialTables = staffDevelopmentOnly
    ? modules.find((item) => item.area === 'staff')!.tables.filter((item) => item.table.startsWith('staff_training_'))
    : modules[0].tables
  const [table, setTable] = useState(() =>
    initialTables.find((item) => item.table === initialTable)?.table ?? initialTables[0].table)
  const [rows, setRows] = useState<Array<Record<string, unknown>>>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [schema, setSchema] = useState<ApiCheck5TableSchema | null>(null)
  const [schemaError, setSchemaError] = useState('')
  const [formValues, setFormValues] = useState<Record<string, string|boolean>>({})
  const [editingRecordId, setEditingRecordId] = useState('')
  const [statusValues, setStatusValues] = useState<Record<string, string>>({})
  const [reloadKey, setReloadKey] = useState(0)
  const [searchInput, setSearchInput] = useState('')
  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(25)
  const [total, setTotal] = useState(0)
  const [totalPages, setTotalPages] = useState(0)
  const [sortBy, setSortBy] = useState('')
  const [sortDirection, setSortDirection] = useState<'ASC'|'DESC'>('DESC')
  const module = modules.find((item) => item.area === area)!
  const recordTypes = staffDevelopmentOnly
    ? module.tables.filter((item) => item.table.startsWith('staff_training_'))
    : module.tables

  useEffect(() => {
    const tables = staffDevelopmentOnly
      ? modules.find((item) => item.area === 'staff')!.tables.filter((item) => item.table.startsWith('staff_training_'))
      : modules.find((item) => item.area === area)!.tables
    setTable((current) => tables.some((item) => item.table === current) ? current : tables[0].table)
    setSearchInput('')
    setSearch('')
    setStatusFilter('')
    setPage(0)
    setSortBy('')
    setSortDirection('DESC')
    setEditingRecordId('')
  }, [area, staffDevelopmentOnly])

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setSearch(searchInput.trim())
      setPage(0)
    }, 250)
    return () => window.clearTimeout(timer)
  }, [searchInput])

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.check5List(area, table, {
      page, size: pageSize, search, status: statusFilter, sortBy, sortDirection,
    })
      .then((result) => {
        if (!active) return
        setRows(result.records)
        setTotal(result.total)
        setPage(result.page)
        setTotalPages(result.totalPages)
      })
      .catch((reason: unknown) => { if (active) setError(reason instanceof Error ? reason.message : 'Records could not be loaded') })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [area, table, reloadKey, page, pageSize, search, statusFilter, sortBy, sortDirection])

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

  const sortColumn = (column: string) => {
    setPage(0)
    if (sortBy === column) setSortDirection((direction) => direction === 'ASC' ? 'DESC' : 'ASC')
    else {
      setSortBy(column)
      setSortDirection('ASC')
    }
  }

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
      if (editingRecordId) {
        await admissionsApi.check5Update(area, table, editingRecordId, payload)
        toast.success('Record updated')
      } else {
        await admissionsApi.check5Create(area, table, payload)
        toast.success('Record created')
      }
      setEditingRecordId('')
      setFormValues(Object.fromEntries(schema.fields.map((field) =>
        [field.name, field.type === 'checkbox' ? false : ''])))
      setReloadKey((key) => key + 1)
    } catch (reason) { toast.error(reason instanceof Error ? reason.message : 'Record could not be created') }
  }

  const editRecord = (row: Record<string, unknown>) => {
    if (!schema) return
    const id = String(row.id ?? '')
    if (!id) return
    setEditingRecordId(id)
    setFormValues(Object.fromEntries(schema.fields.map((field) => {
      const value = row[field.name]
      if (field.type === 'checkbox') return [field.name, value === true || value === 1 || value === '1']
      if (value === null || value === undefined) return [field.name, '']
      const text = String(value)
      if (field.type === 'date') return [field.name, text.slice(0, 10)]
      if (field.type === 'datetime-local') return [field.name, text.replace(' ', 'T').slice(0, 16)]
      return [field.name, text]
    })))
    document.getElementById('check5-create-record')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }

  const cancelEdit = () => {
    setEditingRecordId('')
    if (schema) setFormValues(Object.fromEntries(schema.fields.map((field) =>
      [field.name, field.type === 'checkbox' ? false : ''])))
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
    if (field.reference) {
      return <Check5ReferenceField key={field.name} area={area} table={table} field={field}
        value={String(value)} onChange={(nextValue) => update(nextValue)} />
    }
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
    <div className="system-admin-actions-only">
      <div className="live-module-action-row">
        <Button variant="outline" onClick={() => setReloadKey((key) => key + 1)}><RefreshCw size={14}/>Refresh</Button>
        <Button variant="outline" exportFormat="csv" onClick={exportCsv}><Download size={14}/>Export page CSV</Button>
      </div>
    </div>
    <Card className="system-admin-panel">
      <div className="card-header"><div><h2>{module.label}</h2><p>Search and manage institution-scoped records. Results are filtered and paginated on the server.</p></div></div>
      <div className="live-form-grid">
        {!staffDevelopmentOnly && <label className="live-field"><span>Module</span><select value={area} onChange={(event) => setArea(event.target.value as Area)}>
          {modules.map((item) => <option key={item.area} value={item.area}>{item.label}</option>)}
        </select></label>}
        <label className="live-field"><span>Record type</span><select value={table} onChange={(event) => {
          setTable(event.target.value)
          setStatusFilter('')
          setPage(0)
          setSortBy('')
          setSortDirection('DESC')
          setEditingRecordId('')
        }}>
          {recordTypes.map((item) => <option key={item.table} value={item.table}>{item.label}</option>)}
        </select></label>
      </div>
      <div className="live-form-grid">
        <label className="live-field"><span>Search records</span>
          <input type="search" value={searchInput} placeholder="Search text fields"
            onChange={(event) => setSearchInput(event.target.value)} />
        </label>
        {schema?.stateColumn && <label className="live-field"><span>Filter by status</span>
          <select value={statusFilter} onChange={(event) => { setStatusFilter(event.target.value); setPage(0) }}>
            <option value="">All statuses</option>
            {schema.allowedStatuses.map((status) => <option key={status} value={status}>{status.replace(/_/g, ' ')}</option>)}
          </select>
        </label>}
      </div>
      {error && <ErrorState title="Institutional records unavailable" description={error} />}
      {loading ? <TableSkeleton rows={6} columns={5} label="Loading institutional records"/> :
        rows.length ? <><div className="table-responsive"><table className="data-table">
          <thead><tr>{columns.map((column) => <SortableTableHeader key={column}
            label={check5FieldLabel(schema, column)} sortKey={column} activeSortKey={sortBy}
            direction={sortDirection === 'ASC' ? 'ascending' : 'descending'} onSort={sortColumn} />)}
            <th scope="col">Record</th><th scope="col">Actions</th></tr></thead>
          <tbody>{rows.map((row, index) => <tr key={String(row.id ?? index)}>
            {columns.map((column) => <td key={column}>{check5CellSummary(row[column])}</td>)}
            <td><Check5RecordDetails area={area} table={table} row={row} schema={schema} /></td>
            <td>{canManage && <Button type="button" variant="outline" size="sm" disabled={!schema}
              onClick={() => editRecord(row)}>Edit</Button>}</td>
          </tr>)}          </tbody></table></div>
          <TablePagination page={page} pageSize={pageSize} total={total}
            pageCountOverride={totalPages} onPageChange={setPage}
            onPageSizeChange={(nextSize) => { setPageSize(nextSize); setPage(0) }}
            label={`${module.label} pages`} /></> : <EmptyNotice>
          {search || statusFilter ? 'No records match the selected search and filters.' : 'No records have been created yet.'}
        </EmptyNotice>}
    </Card>
    {canManage && <Card className="system-admin-panel">
      <div className="card-header" id="check5-create-record">
        <div><h2>{editingRecordId ? 'Edit record' : 'Create record'}</h2>
          <p>Fields and validation are based on this record type’s schema.</p></div></div>
      {schemaError && <ErrorState title="Record fields unavailable" description={schemaError} />}
      <form onSubmit={create} className="maintenance-window-form">
        <div className="live-form-grid">{schema?.fields.map(renderField)}</div>
        <div className="live-module-action-row">
          <Button type="submit" disabled={!schema}><Plus size={14}/>{editingRecordId ? 'Save changes' : 'Create record'}</Button>
          {editingRecordId && <Button type="button" variant="outline" onClick={cancelEdit}>Cancel edit</Button>}
        </div>
      </form>
    </Card>}
    {canManage && schema?.stateColumn && rows.some((row) => row[schema.stateColumn!] !== undefined) && <Card className="system-admin-panel">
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
            <td>{maskDatabaseId(id)}</td><td>{currentState.replace(/_/g, ' ')}</td>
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
