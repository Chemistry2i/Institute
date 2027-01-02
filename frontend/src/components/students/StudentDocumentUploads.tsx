import { useEffect, useState, type FormEvent } from 'react'
import { Download, Eye, FileText, Upload } from 'lucide-react'
import { admissionsApi, type ApiPage, type ApiStudentDocument } from '../../admissions-api'
import { Badge, Button, Card, EmptyState, Skeleton, TablePagination } from '../shared/ui'
import { DocumentPreviewModal } from '../shared/DocumentPreviewModal'

const documentStatus: Record<ApiStudentDocument['status'], {
  label: string
  tone: 'success' | 'warning' | 'danger'
}> = {
  RECEIVED: { label: 'Awaiting review', tone: 'warning' },
  VERIFIED: { label: 'Verified', tone: 'success' },
  REJECTED: { label: 'Needs replacement', tone: 'danger' },
}

const pageSize = 25
const maxFileSize = 10_000_000

function formatFileSize(size: number) {
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / (1024 * 1024)).toFixed(1)} MB`
}

export function StudentDocumentUploadsPage() {
  const [documents, setDocuments] = useState<ApiPage<ApiStudentDocument> | null>(null)
  const [name, setName] = useState('')
  const [file, setFile] = useState<File | null>(null)
  const [fileInputKey, setFileInputKey] = useState(0)
  const [page, setPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [uploading, setUploading] = useState(false)
  const [downloadingId, setDownloadingId] = useState('')
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')
  const [success, setSuccess] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [preview, setPreview] = useState<{ fileName: string; contentType: string; file: Blob } | null>(null)

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.myStudentDocuments(page, pageSize)
      .then((response) => { if (active) setDocuments(response) })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Your uploaded documents could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [page, reloadKey])

  const submitUpload = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!file || uploading) return
    if (file.size > maxFileSize) {
      setActionError('Choose a file no larger than 10 MB.')
      return
    }
    setUploading(true)
    setActionError('')
    setSuccess('')
    try {
      const uploaded = await admissionsApi.uploadMyStudentDocument(name.trim(), file)
      setName('')
      setFile(null)
      setFileInputKey((key) => key + 1)
      setPage(0)
      setReloadKey((key) => key + 1)
      setSuccess(`${uploaded.name} was uploaded and is awaiting review.`)
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'Your document could not be uploaded.')
    } finally {
      setUploading(false)
    }
  }

  const downloadDocument = async (uploadedDocument: ApiStudentDocument) => {
    if (downloadingId) return
    setDownloadingId(uploadedDocument.id)
    setActionError('')
    try {
      const content = await admissionsApi.downloadMyStudentDocument(uploadedDocument.id)
      const url = URL.createObjectURL(content)
      const link = window.document.createElement('a')
      link.href = url
      link.download = uploadedDocument.fileName
      window.document.body.appendChild(link)
      link.click()
      link.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 0)
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'The uploaded document could not be downloaded.')
    } finally {
      setDownloadingId('')
    }
  }

  const previewDocument = async (uploadedDocument: ApiStudentDocument) => {
    if (downloadingId) return
    setDownloadingId(uploadedDocument.id)
    setActionError('')
    try {
      const file = await admissionsApi.downloadMyStudentDocument(uploadedDocument.id)
      setPreview({ fileName: uploadedDocument.fileName, contentType: uploadedDocument.contentType, file })
    } catch (failure) {
      setActionError(failure instanceof Error ? failure.message : 'The uploaded document could not be previewed.')
    } finally {
      setDownloadingId('')
    }
  }

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading uploaded documents">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error || !documents) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><FileText size={24} /></div>
      <h2>Uploaded documents unavailable</h2>
      <p>{error || 'Your document history could not be loaded.'}</p>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
    </Card>
  }

  return <>
    <Card className="settings-card">
      <div className="settings-card-heading">
        <div><div className="eyebrow">My documents</div><h2>Upload a document</h2>
          <p>Upload a PDF or image for institutional review. Files must be 10 MB or smaller.</p>
        </div>
        <span className="settings-preview-mark"><Upload size={18} /></span>
      </div>
      <form onSubmit={(event) => void submitUpload(event)}>
        <div className="live-form-grid">
          <label className="live-field"><span>Document name</span>
            <input value={name} onChange={(event) => setName(event.target.value)}
              required maxLength={100} placeholder="e.g. National ID" />
          </label>
          <label className="live-field"><span>File (PDF, JPG, or PNG)</span>
            <input key={fileInputKey} type="file" accept=".pdf,.jpg,.jpeg,.png" required
              onChange={(event) => {
                const selected = event.currentTarget.files?.[0] ?? null
                setFile(selected)
                setActionError(selected && selected.size > maxFileSize
                  ? 'Choose a file no larger than 10 MB.' : '')
              }} />
          </label>
        </div>
        {actionError && <p className="settings-form-message settings-form-error" role="alert">{actionError}</p>}
        {success && <p className="settings-form-message" role="status">{success}</p>}
        <p className="settings-footnote">Only PDF, JPG, JPEG, and PNG files are accepted. Uploads are checked by the server before storage.</p>
        <div className="settings-actions">
          <Button type="submit" loading={uploading} disabled={!file || !name.trim() || uploading}>
            {uploading ? 'Uploading document' : 'Upload document'}
          </Button>
        </div>
      </form>
    </Card>
    <Card className="module-table-card">
      <div className="table-card-head">
        <div><h4>My uploaded documents</h4><p>{documents.totalElements} document{documents.totalElements === 1 ? '' : 's'} across all pages</p></div>
        <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Refresh</Button>
      </div>
      {documents.content.length ? <>
        <div className="table-responsive">
          <table className="data-table" aria-label="Your uploaded documents">
            <thead><tr><th>Document</th><th>Uploaded</th><th>Status</th><th>Review note</th><th>File</th></tr></thead>
            <tbody>{documents.content.map((uploadedDocument) => {
              const status = documentStatus[uploadedDocument.status]
              return <tr key={uploadedDocument.id}>
                <td><div className="table-person"><span className="table-avatar"><FileText size={14} /></span>
                  <div><strong>{uploadedDocument.name}</strong>
                    <small>{uploadedDocument.fileName} · {formatFileSize(uploadedDocument.fileSize)}</small>
                  </div>
                </div></td>
                <td><time dateTime={uploadedDocument.uploadedAt}>
                  {new Date(uploadedDocument.uploadedAt).toLocaleString()}
                </time></td>
                <td><Badge tone={status.tone}>{status.label}</Badge></td>
                <td>{uploadedDocument.reviewNote ?? '—'}</td>
                <td><div className="student-row-actions">
                  <Button type="button" size="sm" variant="outline" loading={downloadingId === uploadedDocument.id}
                    disabled={Boolean(downloadingId)} onClick={() => void previewDocument(uploadedDocument)}>
                    <Eye size={13} /> Preview
                  </Button>
                  <Button type="button" size="sm" variant="outline" loading={downloadingId === uploadedDocument.id}
                    disabled={Boolean(downloadingId)} onClick={() => void downloadDocument(uploadedDocument)}>
                    <Download size={13} /> Download
                  </Button>
                </div></td>
              </tr>
            })}</tbody>
          </table>
        </div>
        <TablePagination page={documents.number} pageSize={pageSize}
          total={documents.totalElements} pageCountOverride={documents.totalPages}
          onPageChange={setPage} label="Uploaded document pages" />
      </> : <EmptyState title="No documents uploaded yet"
        description="Documents you upload will appear here with their review status and any reviewer notes." />}
    </Card>
    {preview && <DocumentPreviewModal title="Uploaded document preview" fileName={preview.fileName}
      contentType={preview.contentType} file={preview.file} onClose={() => setPreview(null)} />}
  </>
}
