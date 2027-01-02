import { useState } from 'react'
import { AlertCircle, CheckCircle2, FileSpreadsheet, Upload } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi } from '../../admissions-api'
import { downloadCsv } from '../../csv'
import { Badge, Button, Card } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'
import { ImportFilePicker } from '../shared/ImportFilePicker'

const APPLICATION_IMPORT_HEADERS = [
  'firstName',
  'lastName',
  'email',
  'phone',
  'dateOfBirth',
  'gender',
  'nationality',
  'intake',
  'studyMode',
  'programmeCode',
  'district',
  'location',
  'previousInstitution',
  'qualification',
  'completionYear',
]

type ImportResult = {
  totalRows: number
  importedCount: number
  skippedCount: number
  errors: string[]
}

export function AdmissionsImportModal({
  onClose,
  onImported,
}: {
  onClose: () => void
  onImported: () => void
}) {
  const [file, setFile] = useState<File | null>(null)
  const [uploading, setUploading] = useState(false)
  const [result, setResult] = useState<ImportResult | null>(null)

  const downloadTemplate = () => {
    downloadCsv('applications-import-template.csv', APPLICATION_IMPORT_HEADERS, [])
    toast.success('Application CSV template downloaded.')
  }

  const downloadSample = () => {
    downloadCsv('applications-import-sample.csv', APPLICATION_IMPORT_HEADERS, [[
      'Amina',
      'Example',
      'amina.example@example.org',
      '+256700000001',
      '2005-04-12',
      'Female',
      'Ugandan',
      '2027/2028',
      'Full-time',
      'SAMPLE-PROGRAMME',
      'Kampala',
      'Central',
      'Example Secondary School',
      'Uganda Advanced Certificate of Education',
      '2025',
    ]])
    toast.success('Fictional application sample downloaded. Replace its values before importing.')
  }

  const handleImport = async () => {
    if (!file || uploading) return
    if (file.size > 2_000_000) {
      toast.error('Import CSV file must be smaller than 2 MB.')
      return
    }
    setUploading(true)
    setResult(null)
    try {
      const response = await admissionsApi.importApplicationsCsv(file)
      setResult(response)
      if (response.importedCount > 0) {
        onImported()
      }
      if (response.skippedCount > 0) {
        toast.error(`Imported ${response.importedCount} of ${response.totalRows} row(s); ${response.skippedCount} skipped.`)
      } else {
        toast.success(`Successfully imported ${response.importedCount} application(s).`)
      }
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Application CSV import failed.')
    } finally {
      setUploading(false)
    }
  }

  return (
    <ModalShell
      title="Import applications (CSV)"
      description="Upload a UTF-8 CSV file (max 2 MB, up to 500 rows) to create validated admission applications."
      icon={<FileSpreadsheet size={20} />}
      onClose={() => !uploading && onClose()}
      footer={
        <>
          <Button type="button" variant="ghost" disabled={uploading} onClick={onClose}>
            {result ? 'Close' : 'Cancel'}
          </Button>
          <Button
            type="button"
            loading={uploading}
            disabled={!file || uploading}
            onClick={() => void handleImport()}
          >
            <Upload size={14} /> {uploading ? 'Importing…' : 'Import applications'}
          </Button>
        </>
      }
    >
      <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
        <ImportFilePicker
          accept=".csv,text/csv"
          file={file}
          onFileChange={(next) => { setFile(next); setResult(null) }}
          templateFileName="applications-import-template.csv"
          onDownloadTemplate={downloadTemplate}
          sampleFileName="applications-import-sample.csv"
          onDownloadSample={downloadSample}
          disabled={uploading}
        />

        {result && (
          <Card style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
              {result.skippedCount === 0
                ? <CheckCircle2 size={18} style={{ color: 'var(--success, #15803d)' }} />
                : <AlertCircle size={18} style={{ color: 'var(--warning, #b45309)' }} />}
              <strong>Import summary</strong>
              <Badge tone="success">{result.importedCount} imported</Badge>
              {result.skippedCount > 0 && <Badge tone="warning">{result.skippedCount} skipped</Badge>}
              <Badge tone="neutral">{result.totalRows} total</Badge>
            </div>
            {result.errors.length > 0 && (
              <div style={{ maxHeight: 180, overflowY: 'auto', fontSize: 12.5, color: 'var(--danger, #b91c1c)' }}>
                <ul style={{ margin: 0, paddingLeft: 18 }}>
                  {result.errors.slice(0, 30).map((err, idx) => <li key={idx}>{err}</li>)}
                </ul>
                {result.errors.length > 30 && (
                  <small style={{ color: 'var(--text-muted, #64748b)' }}>
                    Showing first 30 of {result.errors.length} error(s).
                  </small>
                )}
              </div>
            )}
          </Card>
        )}
      </div>
    </ModalShell>
  )
}
