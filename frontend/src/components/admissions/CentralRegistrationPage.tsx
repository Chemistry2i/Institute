import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { Check, Download, RefreshCw, ShieldCheck, X } from 'lucide-react'
import toast from 'react-hot-toast'
import { confirmAction, promptInput } from '../../lib/alerts'
import { admissionsApi, type ApiEnrolmentVerification } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ErrorState, SortableTableHeader, TableEmptyRow, TableSkeleton, sortTableRows, type TableSortDirection } from '../shared/ui'

function downloadFile(file: Blob, fileName: string) {
  const url = URL.createObjectURL(file)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = fileName
  anchor.click()
  URL.revokeObjectURL(url)
}

export function CentralRegistrationPage() {
  const { can } = useAppContext()
  const canManage = can('registration.manage')
  const [records, setRecords] = useState<ApiEnrolmentVerification[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [busyId, setBusyId] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [sortKey, setSortKey] = useState<'applicant' | 'programme' | 'period' | 'documents' | 'status'>('applicant')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')

  const refresh = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const allRecords = await admissionsApi.enrolmentVerifications()
      setRecords(allRecords.filter((record) => record.admissionApplicationId))
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Central registration records could not be loaded.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => { void refresh() }, [refresh, reloadKey])

  const sortedRecords = sortTableRows(records, (record) => {
    if (sortKey === 'applicant') return record.applicantName ?? record.studentLabel
    if (sortKey === 'programme') return `${record.programmeLabel ?? ''} ${record.intakeLabel ?? ''}`
    if (sortKey === 'period') return record.academicPeriodId
    if (sortKey === 'documents') return record.documents.filter((document) => document.required).length
    return record.status
  }, sortDirection)
  const sortBy = (key: string) => {
    const nextKey = key as typeof sortKey
    if (sortKey === nextKey) setSortDirection((direction) => direction === 'ascending' ? 'descending' : 'ascending')
    else { setSortKey(nextKey); setSortDirection('ascending') }
  }

  if (!can('registration.view')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your role does not have access to central registration.</p></Card>
  }

  const updateChecks = async (event: FormEvent<HTMLFormElement>, record: ApiEnrolmentVerification) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusyId(record.id)
    try {
      await admissionsApi.saveEnrolmentVerification({
        studentId: record.studentId,
        identityVerified: form.get('identityVerified') === 'on',
        documentsVerified: form.get('documentsVerified') === 'on',
        offerConditionsSatisfied: record.offerConditional
          ? form.get('offerConditionsSatisfied') === 'on'
          : true,
        notes: String(form.get('notes')).trim() || undefined,
      })
      toast.success('Registry checks saved.')
      setReloadKey((key) => key + 1)
    } catch (requestError) {
      toast.error(requestError instanceof Error ? requestError.message : 'Registry checks could not be saved.')
    } finally {
      setBusyId('')
    }
  }

  const approve = async (record: ApiEnrolmentVerification) => {
    const ok = await confirmAction({
      title: 'Approve central registration?',
      text: `Approve central registration for ${record.applicantName ?? record.studentLabel}? This activates the student record.`,
      confirmText: 'Approve & activate',
      tone: 'primary',
    })
    if (!ok) return
    setBusyId(record.id)
    try {
      await admissionsApi.approveEnrolmentVerification(record.id)
      toast.success('Central registration approved. The student is now active.')
      setReloadKey((key) => key + 1)
    } catch (requestError) {
      toast.error(requestError instanceof Error ? requestError.message : 'Central registration could not be approved.')
    } finally {
      setBusyId('')
    }
  }

  const reject = async (record: ApiEnrolmentVerification) => {
    const reason = await promptInput({
      title: 'Return central registration',
      label: 'Reason for returning registration',
      placeholder: 'e.g. Missing original academic transcript',
      confirmText: 'Return registration',
      tone: 'warning',
      multiline: true,
    })
    if (!reason) return
    setBusyId(record.id)
    try {
      await admissionsApi.rejectEnrolmentVerification(record.id, reason.trim())
      toast.success('Central registration returned for follow-up.')
      setReloadKey((key) => key + 1)
    } catch (requestError) {
      toast.error(requestError instanceof Error ? requestError.message : 'Central registration could not be returned.')
    } finally {
      setBusyId('')
    }
  }

  const downloadDocument = async (record: ApiEnrolmentVerification, documentId: string, fileName: string) => {
    if (!record.admissionApplicationId) return
    try {
      downloadFile(await admissionsApi.downloadStaffDocument(record.admissionApplicationId, documentId), fileName)
    } catch (requestError) {
      toast.error(requestError instanceof Error ? requestError.message : 'The admission document could not be downloaded.')
    }
  }

  return <>
    <div className="admissions-page-actions-only">
      <Button type="button" variant="outline" onClick={() => void refresh()}><RefreshCw size={14} />Refresh</Button>
    </div>
    {error && <ErrorState title="Central registration unavailable" description={error} onRetry={() => void refresh()} />}
    {loading && <TableSkeleton rows={5} columns={6} label="Loading central registration queue" />}
    {!loading && !error && <Card className="live-table-card">
      <div className="table-card-head"><div><h4>Registry queue ({records.length})</h4><p>Financial clearance is checked by the server at approval; it cannot be manually marked complete here.</p></div></div>
      <div className="table-responsive">
        <table className="data-table live-data-table">
          <thead><tr>
            <SortableTableHeader label="Applicant" sortKey="applicant" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <SortableTableHeader label="Offer & intake" sortKey="programme" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <SortableTableHeader label="Entry period" sortKey="period" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <SortableTableHeader label="Required evidence" sortKey="documents" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <SortableTableHeader label="Status" sortKey="status" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} />
            <th>Registry actions</th>
          </tr></thead>
          <tbody>{sortedRecords.length ? sortedRecords.map((record) => {
            const requiredDocuments = record.documents.filter((document) => document.required)
            const allRequiredDocumentsVerified = requiredDocuments.length > 0
              && requiredDocuments.every((document) => document.status === 'VERIFIED')
            const isVerified = record.status === 'VERIFIED'
            return <tr key={record.id}>
              <td><strong>{record.applicantName ?? record.studentLabel}</strong><br /><small>{record.applicationReference ?? record.studentLabel}</small></td>
              <td>{record.programmeLabel ?? 'Programme not available'}<br /><small>{record.intakeLabel ?? 'Intake not available'}{record.offerConditional ? ' · Conditional offer' : ''}</small>
                {record.offerConditional && record.offerConditions && <small className="application-field-wide">{record.offerConditions}</small>}
              </td>
              <td><code>{record.academicPeriodId ?? 'Not assigned'}</code></td>
              <td>
                <details>
                  <summary>{requiredDocuments.length} required · {requiredDocuments.filter((document) => document.status === 'VERIFIED').length} verified</summary>
                  <ul>{record.documents.map((document) => <li key={document.id}>
                    {document.name}{document.required ? ' · Required' : ' · Optional'} · {document.status}
                    {canManage && document.fileName && <Button type="button" size="sm" variant="ghost" onClick={() => void downloadDocument(record, document.id, document.fileName!)}><Download size={12} />View file</Button>}
                  </li>)}</ul>
                </details>
              </td>
              <td><Badge tone={isVerified ? 'success' : record.status === 'REJECTED' ? 'danger' : 'warning'}>
                {isVerified ? 'ENROLLED' : record.status === 'REJECTED' ? 'FOLLOW-UP' : 'PENDING REGISTRY'}
              </Badge><br /><small>{record.studentLabel}</small></td>
              <td>
                {!isVerified && canManage && <form className="modal-form-grid" onSubmit={(event) => void updateChecks(event, record)}>
                  <label className="settings-inline-toggle"><input name="identityVerified" type="checkbox" defaultChecked={record.identityVerified} /> Identity verified</label>
                  <label className="settings-inline-toggle" title={allRequiredDocumentsVerified ? undefined : 'Admissions must mark every required document verified first'}>
                    <input name="documentsVerified" type="checkbox" defaultChecked={record.documentsVerified} disabled={!allRequiredDocumentsVerified} />
                    Required documents reviewed
                  </label>
                  {record.offerConditional && <label className="settings-inline-toggle"><input name="offerConditionsSatisfied" type="checkbox" defaultChecked={record.offerConditionsSatisfied} /> Offer conditions satisfied</label>}
                  <label className="modal-form-wide">Registry notes<input name="notes" maxLength={500} defaultValue={record.notes ?? ''} /></label>
                  <div className="student-row-actions modal-form-wide">
                    <Button type="submit" size="sm" variant="outline" disabled={busyId === record.id || !allRequiredDocumentsVerified}><Check size={13} />Save checks</Button>
                    <Button type="button" size="sm" disabled={busyId === record.id || !record.identityVerified || !record.documentsVerified || !record.profileConfirmed || (record.offerConditional && !record.offerConditionsSatisfied)} title="Server also checks financial policy, payments, invoices, and holds" onClick={() => void approve(record)}><ShieldCheck size={13} />Approve & activate</Button>
                    <Button type="button" size="sm" variant="ghost" disabled={busyId === record.id} onClick={() => void reject(record)}><X size={13} />Return</Button>
                  </div>
                  <small className="modal-form-wide">Profile {record.profileConfirmed ? 'confirmed' : 'not confirmed'} · Finance is validated during approval.</small>
                </form>}
                {!isVerified && !canManage && <small>Registry review is pending. Your role has read-only access.</small>}
                {isVerified && <small>Verified {record.verifiedAt ? new Date(record.verifiedAt).toLocaleString() : ''}</small>}
              </td>
            </tr>
          }) : <TableEmptyRow colSpan={6} message="No accepted applicants have entered central registration yet." description="Start central registration from the admissions matriculation queue after the applicant confirms their profile." />}</tbody>
        </table>
      </div>
    </Card>}
  </>
}
