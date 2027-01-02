import { useEffect, useState, type FormEvent } from 'react'
import { Download, Eye, FileText, ShieldCheck } from 'lucide-react'
import {
  admissionsApi,
  type ApiDocumentVerification,
  type ApiOfficialDocumentRequest,
  type ApiPage,
  type ApiRequestableDocumentTemplate,
} from '../../admissions-api'
import { Badge, Button, Card, EmptyState, Skeleton, TablePagination } from '../shared/ui'
import { DocumentPreviewModal } from '../shared/DocumentPreviewModal'

const requestStatus: Record<ApiOfficialDocumentRequest['status'], {
  label: string
  tone: 'success' | 'warning' | 'danger'
}> = {
  PENDING: { label: 'Pending review', tone: 'warning' },
  ISSUED: { label: 'Issued', tone: 'success' },
  DECLINED: { label: 'Declined', tone: 'danger' },
}

const requestPageSize = 25

export function StudentOfficialDocumentsPage() {
  const [templates, setTemplates] = useState<ApiRequestableDocumentTemplate[]>([])
  const [requests, setRequests] = useState<ApiPage<ApiOfficialDocumentRequest> | null>(null)
  const [selectedTemplateId, setSelectedTemplateId] = useState('')
  const [requestNote, setRequestNote] = useState('')
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [downloadingId, setDownloadingId] = useState('')
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')
  const [success, setSuccess] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [preview, setPreview] = useState<{ fileName: string; file: Blob } | null>(null)
  const [verificationByRequest, setVerificationByRequest] = useState<Record<string, ApiDocumentVerification>>({})
  const [verifyingRequestId, setVerifyingRequestId] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void Promise.all([
      admissionsApi.requestableDocumentTemplates(),
      admissionsApi.myOfficialDocumentRequests(page, requestPageSize),
    ])
      .then(([availableTemplates, requestRows]) => {
        if (!active) return
        setTemplates(availableTemplates)
        setRequests(requestRows)
      })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Your document requests could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [page, reloadKey])

  const submitRequest = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!selectedTemplateId || saving) return
    setSaving(true)
    setActionError('')
    setSuccess('')
    try {
      const request = await admissionsApi.requestOfficialDocument(
        selectedTemplateId,
        requestNote.trim() || undefined,
      )
      setSelectedTemplateId('')
      setRequestNote('')
      setPage(0)
      setReloadKey((key) => key + 1)
      setSuccess(`Your request for ${request.documentTitle} was submitted.`)
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'Your document request could not be submitted.')
    } finally {
      setSaving(false)
    }
  }

  const downloadIssuedDocument = async (request: ApiOfficialDocumentRequest) => {
    if (!request.issuedDocumentId || downloadingId) return
    setDownloadingId(request.id)
    setActionError('')
    try {
      const file = await admissionsApi.downloadMyIssuedDocument(request.issuedDocumentId)
      const url = URL.createObjectURL(file)
      const link = document.createElement('a')
      link.href = url
      link.download = `official-document-${request.issuedDocumentId}.pdf`
      document.body.appendChild(link)
      link.click()
      link.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 0)
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'The issued document could not be downloaded.')
    } finally {
      setDownloadingId('')
    }
  }

  const previewIssuedDocument = async (request: ApiOfficialDocumentRequest) => {
    if (!request.issuedDocumentId || downloadingId) return
    setDownloadingId(request.id)
    setActionError('')
    try {
      const file = await admissionsApi.downloadMyIssuedDocument(request.issuedDocumentId)
      setPreview({ fileName: `${request.documentTitle}.pdf`, file })
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'The issued document could not be previewed.')
    } finally {
      setDownloadingId('')
    }
  }

  const verifyIssuedDocument = async (request: ApiOfficialDocumentRequest) => {
    if (!request.issuedDocumentId || verifyingRequestId) return
    setVerifyingRequestId(request.id)
    setActionError('')
    try {
      const verification = await admissionsApi.verifyMyIssuedDocument(request.issuedDocumentId)
      setVerificationByRequest((current) => ({ ...current, [request.id]: verification }))
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'The issued document could not be verified.')
    } finally {
      setVerifyingRequestId('')
    }
  }

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading official document requests">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error || !requests) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><FileText size={24} /></div>
      <h2>Document requests unavailable</h2>
      <p>{error || 'Your document request history could not be loaded.'}</p>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
    </Card>
  }

  return <>
    <Card className="settings-card">
      <div className="settings-card-heading">
        <div><div className="eyebrow">My documents</div><h2>Request an official document</h2>
          <p>Request documents currently available from the institution. Staff review each request before issuing it.</p>
        </div>
        <span className="settings-preview-mark"><FileText size={18} /></span>
      </div>
      {templates.length ? <form onSubmit={(event) => void submitRequest(event)}>
        <div className="live-form-grid">
          <label className="live-field"><span>Document type</span>
            <select value={selectedTemplateId} onChange={(event) => setSelectedTemplateId(event.target.value)} required>
              <option value="" disabled>Select a document</option>
              {templates.map((template) => <option key={template.id} value={template.id}>
                {template.name} · {template.documentTitle} · v{template.version}
              </option>)}
            </select>
          </label>
          <label className="live-field"><span>Request note (optional)</span>
            <textarea value={requestNote} onChange={(event) => setRequestNote(event.target.value)}
              maxLength={1000} rows={3} placeholder="Add any details the reviewing staff should know." />
          </label>
        </div>
        {actionError && <p className="settings-form-message settings-form-error" role="alert">{actionError}</p>}
        {success && <p className="settings-form-message" role="status">{success}</p>}
        <div className="settings-actions">
          <Button type="submit" loading={saving} disabled={!selectedTemplateId || saving}>
            {saving ? 'Submitting request' : 'Submit document request'}
          </Button>
        </div>
      </form> : <EmptyState title="No documents available to request"
        description="There are no published document templates currently enabled for student requests." />}
    </Card>
    <Card className="module-table-card">
      <div className="table-card-head">
        <div><h4>My document requests</h4><p>{requests.totalElements} request{requests.totalElements === 1 ? '' : 's'} across all pages</p></div>
        <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Refresh</Button>
      </div>
      {actionError && templates.length === 0 && <p className="settings-form-message settings-form-error" role="alert">{actionError}</p>}
      {requests.content.length ? <>
        <div className="table-responsive">
          <table className="data-table" aria-label="Your official document requests">
            <thead><tr><th>Document</th><th>Requested</th><th>Status</th><th>Review note</th><th>Verification</th><th>Issued file</th></tr></thead>
            <tbody>{requests.content.map((request) => {
              const status = requestStatus[request.status]
              return <tr key={request.id}>
                <td><div className="table-person"><span className="table-avatar"><FileText size={14} /></span>
                  <div><strong>{request.documentTitle}</strong><small>{request.templateName} · v{request.templateVersion}</small>
                    {request.requestNote && <small>Your note: {request.requestNote}</small>}
                  </div>
                </div></td>
                <td><time dateTime={request.requestedAt}>{new Date(request.requestedAt).toLocaleString()}</time></td>
                <td><Badge tone={verificationByRequest[request.id]?.documentStatus === 'REVOKED'
                  ? 'danger' : status.tone}>
                  {verificationByRequest[request.id]?.documentStatus === 'REVOKED' ? 'Revoked' : status.label}
                </Badge></td>
                <td>{request.decisionNote ?? '—'}</td>
                <td>{request.status === 'ISSUED' && request.issuedDocumentId
                  ? <div>
                    {verificationByRequest[request.id]
                      && <><Badge tone={verificationByRequest[request.id].documentStatus === 'ACTIVE'
                          && verificationByRequest[request.id].integrityStatus === 'VERIFIED' ? 'success' : 'danger'}>
                          {verificationByRequest[request.id].documentStatus} · {verificationByRequest[request.id].integrityStatus}
                        </Badge><small>SHA-256 {verificationByRequest[request.id].recordedSha256 ?? 'unavailable'} · {verificationByRequest[request.id].recordedFileSize?.toLocaleString() ?? 'Size unavailable'} bytes</small></>}
                    <Button type="button" size="sm" variant="outline" loading={verifyingRequestId === request.id}
                      disabled={Boolean(verifyingRequestId)} onClick={() => void verifyIssuedDocument(request)}>
                      <ShieldCheck size={13} /> {verificationByRequest[request.id] ? 'Verify again' : 'Verify integrity'}
                    </Button>
                  </div>
                  : '—'}</td>
                <td>{request.status === 'ISSUED' && request.issuedDocumentId
                  ? <div className="student-row-actions">
                    <Button type="button" size="sm" variant="outline" loading={downloadingId === request.id}
                      disabled={Boolean(downloadingId) || verificationByRequest[request.id]?.documentStatus === 'REVOKED'
                        || verificationByRequest[request.id]?.integrityStatus === 'FAILED'} onClick={() => void previewIssuedDocument(request)}>
                      <Eye size={13} /> Preview
                    </Button>
                    <Button type="button" size="sm" variant="outline" loading={downloadingId === request.id}
                      disabled={Boolean(downloadingId) || verificationByRequest[request.id]?.documentStatus === 'REVOKED'
                        || verificationByRequest[request.id]?.integrityStatus === 'FAILED'} onClick={() => void downloadIssuedDocument(request)}>
                      <Download size={13} /> Download
                    </Button>
                  </div>
                  : '—'}</td>
              </tr>
            })}</tbody>
          </table>
        </div>
        <TablePagination page={requests.number} pageSize={requestPageSize} total={requests.totalElements}
          pageCountOverride={requests.totalPages} onPageChange={setPage} label="Document request pages" />
      </> : <EmptyState title="No document requests yet"
        description="Requests you submit will appear here with their review status and any issued file." />}
    </Card>
    {preview && <DocumentPreviewModal title="Official document preview" fileName={preview.fileName}
      contentType="application/pdf" file={preview.file} onClose={() => setPreview(null)} />}
  </>
}
