import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { Check, Download, Eye, FileCheck2, FileText, GraduationCap, Image, RefreshCw, ShieldCheck, X, type LucideIcon } from 'lucide-react'
import toast from 'react-hot-toast'
import { confirmAction, promptInput } from '../../lib/alerts'
import { admissionsApi, type ApiEnrolmentVerification } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { Badge, Button, Card, ErrorState, SortableTableHeader, TableEmptyRow, TableSkeleton, sortTableRows, type TableSortDirection } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'

function downloadFile(file: Blob, fileName: string) {
  const url = URL.createObjectURL(file)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = fileName
  anchor.click()
  URL.revokeObjectURL(url)
}

function evidenceDocumentIcon(name: string): LucideIcon {
  const documentName = name.toLowerCase()
  if (/identity|passport|id document/.test(documentName)) return ShieldCheck
  if (/photo|image/.test(documentName)) return Image
  if (/transcript|certificate|qualification|result/.test(documentName)) return GraduationCap
  if (/admission|offer|letter/.test(documentName)) return FileCheck2
  return FileText
}

export function CentralRegistrationPage() {
  const { can } = useAppContext()
  const canManage = can('registration.manage')
  const [records, setRecords] = useState<ApiEnrolmentVerification[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [busyId, setBusyId] = useState('')
  const [evidenceRecord, setEvidenceRecord] = useState<ApiEnrolmentVerification | null>(null)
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
    if (sortKey === 'period') return record.academicPeriodLabel ?? ''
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
              <td>{record.academicPeriodLabel ?? (record.academicPeriodId ? 'Academic period unavailable' : 'Not assigned')}</td>
              <td>
                <div className="central-registration-evidence-summary">
                  <Badge tone={allRequiredDocumentsVerified ? 'success' : 'warning'}>
                    {requiredDocuments.filter((document) => document.status === 'VERIFIED').length}/{requiredDocuments.length} required verified
                  </Badge>
                  <small>{record.documents.filter((document) => !document.required).length} optional · {record.documents.filter((document) => document.fileName).length} files attached</small>
                  <Button
                    type="button"
                    size="sm"
                    variant="ghost"
                    aria-label={`Review evidence for ${record.applicantName ?? record.studentLabel}`}
                    onClick={() => setEvidenceRecord(record)}
                  >
                    <Eye size={13} />Review evidence
                  </Button>
                </div>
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
    {evidenceRecord && <ModalShell
      variant="drawer"
      className="central-registration-evidence-modal"
      title="Applicant evidence"
      description={`${evidenceRecord.applicantName ?? evidenceRecord.studentLabel} · ${evidenceRecord.applicationReference ?? evidenceRecord.studentLabel}`}
      icon={<FileText size={20} />}
      onClose={() => setEvidenceRecord(null)}
      footer={<Button type="button" variant="ghost" onClick={() => setEvidenceRecord(null)}>Close</Button>}
    >
      <div className="central-registration-evidence-content">
        {(['Required', 'Optional'] as const).map((group) => {
          const documents = evidenceRecord.documents.filter((document) => document.required === (group === 'Required'))
          if (!documents.length) return null
          return <section className="central-registration-evidence-group" key={group}>
            <div className="central-registration-evidence-group-head">
              <h3>{group} documents</h3>
              <small>{group === 'Required'
                ? `${documents.filter((document) => document.status === 'VERIFIED').length} of ${documents.length} verified`
                : `${documents.length} document${documents.length === 1 ? '' : 's'}`}</small>
            </div>
            <ul className="central-registration-evidence-list">
              {documents.map((document) => {
                const DocumentIcon = evidenceDocumentIcon(document.name)
                return <li key={document.id}>
                  <div className="central-registration-evidence-copy">
                    <div className="central-registration-evidence-document-title">
                      <span className="central-registration-evidence-icon"><DocumentIcon size={15} aria-hidden="true" /></span>
                      <strong>{document.name}</strong>
                    </div>
                    <small>{document.fileName ?? 'No file uploaded'}</small>
                  </div>
                  <Badge tone={document.status === 'VERIFIED' ? 'success' : document.status === 'REJECTED' || document.status === 'MISSING' ? 'danger' : 'warning'}>
                    {document.status.replace(/_/g, ' ')}
                  </Badge>
                  {canManage && document.fileName && <Button type="button" size="sm" variant="outline" onClick={() => void downloadDocument(evidenceRecord, document.id, document.fileName!)}>
                    <Download size={13} />View file
                  </Button>}
                </li>
              })}
            </ul>
          </section>
        })}
        {!evidenceRecord.documents.length && <p className="central-registration-evidence-empty">No evidence documents are attached to this registration.</p>}
      </div>
    </ModalShell>}
  </>
}
