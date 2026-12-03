import { useEffect, useState } from 'react'
import { FileText } from 'lucide-react'
import { ModalShell } from './ModuleWorkspace'
import { Button } from './ui'

export function DocumentPreviewModal({
  title,
  fileName,
  contentType,
  file,
  onClose,
}: {
  title: string
  fileName: string
  contentType: string
  file: Blob
  onClose: () => void
}) {
  const [url, setUrl] = useState('')

  useEffect(() => {
    const objectUrl = URL.createObjectURL(file)
    setUrl(objectUrl)
    return () => URL.revokeObjectURL(objectUrl)
  }, [file])

  const normalizedType = contentType || file.type
  const isImage = normalizedType.startsWith('image/')
    || /\.(jpe?g|png)$/i.test(fileName)
  const isPdf = normalizedType === 'application/pdf' || /\.pdf$/i.test(fileName)

  return <ModalShell title={title} description={fileName} onClose={onClose}
    footer={<Button type="button" variant="ghost" onClick={onClose}>Close preview</Button>}
    className="document-preview-modal">
    {url && isImage
      ? <img src={url} alt={fileName} style={{ display: 'block', maxWidth: '100%', maxHeight: '70vh', margin: '0 auto', objectFit: 'contain' }} />
      : url && isPdf
        ? <iframe title={`Preview of ${fileName}`} src={url} style={{ display: 'block', width: '100%', height: '70vh', border: 0 }} />
        : <div className="application-details-empty"><FileText size={18} /> This file type cannot be previewed. Use Download to open it.</div>}
  </ModalShell>
}
