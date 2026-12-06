import { FileSpreadsheet, UploadCloud, X } from 'lucide-react'
import type { DragEvent } from 'react'
import { Button, Card } from './ui'

export type ImportProgress = {
  percentage: number
  label: string
  detail?: string
}

export function readFileTextWithProgress(file: File, onProgress: (percentage: number) => void): Promise<string> {
  return new Promise<string>((resolve, reject) => {
    const reader = new FileReader()
    reader.addEventListener('progress', (event) => {
      if (event.lengthComputable) onProgress(Math.round((event.loaded / event.total) * 100))
    })
    reader.addEventListener('load', () => {
      if (typeof reader.result !== 'string') {
        reject(new Error('The selected file could not be read as text.'))
        return
      }
      onProgress(100)
      resolve(reader.result)
    })
    reader.addEventListener('error', () => reject(reader.error ?? new Error('The selected file could not be read.')))
    reader.addEventListener('abort', () => reject(new Error('File reading was cancelled.')))
    reader.readAsText(file)
  })
}

export function ImportProgressIndicator({ progress }: { progress: ImportProgress }) {
  const percentage = Math.max(0, Math.min(100, Math.round(progress.percentage)))
  return <div className="import-progress" role="status" aria-live="polite">
    <div className="import-progress-heading"><span>{progress.label}</span><strong>{percentage}%</strong></div>
    <div className="import-progress-track" role="progressbar" aria-label={progress.label}
      aria-valuemin={0} aria-valuemax={100} aria-valuenow={percentage}>
      <span style={{ width: `${percentage}%` }} />
    </div>
    {progress.detail && <small>{progress.detail}</small>}
  </div>
}

export function ImportFilePicker({
  accept,
  file,
  onFileChange,
  templateFileName,
  onDownloadTemplate,
  progress,
  disabled = false,
}: {
  accept: string
  file: File | null
  onFileChange: (file: File | null) => void
  templateFileName?: string
  onDownloadTemplate?: () => void
  progress?: ImportProgress | null
  disabled?: boolean
}) {
  const dropFile = (event: DragEvent<HTMLLabelElement>) => {
    event.preventDefault()
    if (disabled) return
    onFileChange(event.dataTransfer.files[0] ?? null)
  }

  return <div className="import-file-picker">
    {onDownloadTemplate && <Card className="import-template-card">
      <span className="import-template-icon"><FileSpreadsheet size={19} aria-hidden="true" /></span>
      <div><strong>Start with the template</strong><small>{templateFileName ?? 'Download a file with the required columns and format.'}</small></div>
      <Button type="button" size="sm" variant="outline" disabled={disabled} onClick={onDownloadTemplate}>Download template</Button>
    </Card>}
    <label className={`import-dropzone${disabled ? ' is-disabled' : ''}`}
      onDragOver={(event) => event.preventDefault()}
      onDrop={dropFile}>
      <input className="visually-hidden" type="file" accept={accept} disabled={disabled}
        aria-label="Choose an import file" onChange={(event) => {
          const input = event.currentTarget
          const selectedFile = input.files?.[0] ?? null
          input.value = ''
          onFileChange(selectedFile)
        }} />
      <span className="import-dropzone-icon"><UploadCloud size={23} aria-hidden="true" /></span>
      <strong>{file ? file.name : 'Drop your file here'}</strong>
      <span>{file ? 'Choose a different file or drop another one' : 'or browse files from your device'}</span>
      <small>Accepted formats: {accept.split(',').map((item) => item.replace(/^\./, '').replace('text/', '').replace('application/', '')).join(', ')}</small>
    </label>
    {file && <div className="import-selected-file">
      <FileSpreadsheet size={16} aria-hidden="true" />
      <span><strong>{file.name}</strong><small>{(file.size / 1024).toFixed(1)} KB</small></span>
      <Button type="button" size="sm" variant="ghost" disabled={disabled} aria-label="Remove selected file" onClick={() => onFileChange(null)}><X size={15} /></Button>
    </div>}
    {progress && <ImportProgressIndicator progress={progress}/>}
  </div>
}
