import { useState, type ReactNode } from 'react'
import { Upload } from 'lucide-react'
import * as XLSX from 'xlsx'
import { createBrandedPdf } from '../pdf-branding'
import toast from 'react-hot-toast'
import { downloadCsv, normalizeExportCell } from '../csv'
import { Button, ExportMenu } from './ui'
import { ModalShell } from './ModuleWorkspace'
import { ImportFilePicker, readFileTextWithProgress, type ImportProgress } from './ImportFilePicker'

export type AcademicExportColumn<T> = {
  header: string
  value: (record: T) => unknown
}

export class AcademicImportError extends Error {
  constructor(message: string, readonly importedCount: number) {
    super(message)
    this.name = 'AcademicImportError'
  }
}

export function importAcademicRecords<T>(
  rows: readonly unknown[],
  entityLabel: string,
  parseRow: (record: Record<string, unknown>) => T,
  create: (payload: T) => Promise<unknown>,
  onProgress?: (progress: ImportProgress) => void,
) {
  onProgress?.({ percentage: 0, label: 'Validating records', detail: `${rows.length} record(s) found` })
  if (rows.length === 0) throw new Error('The import file does not contain any records.')
  const payloads = rows.map((row, index) => {
    if (!row || typeof row !== 'object' || Array.isArray(row)) {
      throw new Error(`Record ${index + 1} must be a JSON object.`)
    }
    try {
      return parseRow(row as Record<string, unknown>)
    } catch (reason) {
      const message = reason instanceof Error ? reason.message : 'The record is invalid.'
      throw new Error(`Record ${index + 1}: ${message}`)
    }
  })

  return (async () => {
    let importedCount = 0
    onProgress?.({ percentage: 0, label: 'Creating records', detail: `0 of ${payloads.length} records created` })
    for (const [index, payload] of payloads.entries()) {
      try {
        await create(payload)
        importedCount += 1
        onProgress?.({
          percentage: (importedCount / payloads.length) * 100,
          label: 'Creating records',
          detail: `${importedCount} of ${payloads.length} records created`,
        })
      } catch (reason) {
        const detail = reason instanceof Error ? reason.message : 'The server rejected this record.'
        throw new AcademicImportError(
          `Imported ${importedCount} of ${payloads.length} ${entityLabel}. Record ${index + 1} failed: ${detail}`,
          importedCount,
        )
      }
    }
    return importedCount
  })()
}

export function requiredText(record: Record<string, unknown>, key: string, label: string) {
  const value = record[key]
  if (typeof value !== 'string' || !value.trim()) throw new Error(`${label} is required.`)
  return value.trim()
}

export function optionalText(record: Record<string, unknown>, key: string) {
  const value = record[key]
  if (value === undefined || value === null || value === '') return undefined
  if (typeof value !== 'string') throw new Error(`${key} must be text.`)
  return value.trim() || undefined
}

export function requiredNumber(record: Record<string, unknown>, key: string, label: string, minimum = 0) {
  const value = record[key]
  const number = typeof value === 'number' ? value : typeof value === 'string' && value.trim() ? Number(value) : Number.NaN
  if (!Number.isFinite(number) || number < minimum) throw new Error(`${label} must be a number of at least ${minimum}.`)
  return number
}

export function optionalActive(record: Record<string, unknown>) {
  const value = record.active
  if (value === undefined || value === null) return true
  if (typeof value === 'boolean') return value
  if (value === 'true') return true
  if (value === 'false') return false
  throw new Error('Active must be true or false.')
}

function stringifyValue(value: unknown) {
  if (value === null || value === undefined) return ''
  return typeof value === 'string' ? value : JSON.stringify(value)
}

export function AcademicListToolbar<T>({
  label,
  filename,
  records,
  columns,
  filters,
  createAction,
  onImport,
  onImported,
}: {
  label: string
  filename: string
  records: readonly T[]
  columns: readonly AcademicExportColumn<T>[]
  filters: ReactNode
  createAction: ReactNode
  onImport: (rows: readonly unknown[], onProgress?: (progress: ImportProgress) => void) => Promise<number>
  onImported: () => void
}) {
  const [importing, setImporting] = useState(false)
  const [importModalOpen, setImportModalOpen] = useState(false)
  const [importFile, setImportFile] = useState<File | null>(null)
  const [importProgress, setImportProgress] = useState<ImportProgress | null>(null)

  const exportJson = () => {
    const blob = new Blob([JSON.stringify({ module: filename, exportedAt: new Date().toISOString(), records }, null, 2)], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${filename}.json`
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 0)
    toast.success(`${records.length} ${label.toLowerCase()} exported as JSON.`)
  }

  const exportCsv = () => {
    downloadCsv(`${filename}.csv`, columns.map((column) => column.header), records.map((record) => columns.map((column) => column.value(record))))
    toast.success(`${records.length} ${label.toLowerCase()} exported as CSV.`)
  }

  const exportExcel = () => {
    const rawRows = [
      columns.map((column) => column.header),
      ...records.map((record) => columns.map((column) => column.value(record))),
    ]
    const rows = rawRows.map((row) => row.map((cell) => {
      const value = cell instanceof Date || typeof cell === 'string' || typeof cell === 'number' || typeof cell === 'boolean'
        ? cell
        : stringifyValue(cell) ?? ''
      const normalized = normalizeExportCell(value)
      return typeof normalized === 'string' && /^[\u0000-\u0020]*[=+\-@]/.test(normalized) ? `'${normalized}` : normalized
    }))
    const worksheet = XLSX.utils.aoa_to_sheet(rows)
    const workbook = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(workbook, worksheet, label.slice(0, 31))
    XLSX.writeFile(workbook, `${filename}.xlsx`)
    toast.success(`${records.length} ${label.toLowerCase()} exported as Excel.`)
  }

  const exportPdf = () => {
    const { doc, startY, maxY, addBrandedPage, finalize } = createBrandedPdf({
      title: `${label} Export`,
      subtitle: `${records.length} matching records`,
    })
    let y = startY
    doc.setFontSize(9)
    records.forEach((record, index) => {
      const text = `${index + 1}. ${columns.map((column) =>
        `${column.header}: ${normalizeExportCell(stringifyValue(column.value(record)))}`).join(' · ')}`
      const lines = doc.splitTextToSize(text, 180) as string[]
      for (const line of lines) {
        if (y > maxY) {
          y = addBrandedPage()
        }
        doc.text(line, 14, y)
        y += 5
      }
      y += 4
    })
    finalize(`${filename}.pdf`)
    toast.success(`${records.length} ${label.toLowerCase()} exported as PDF.`)
  }

  const templateKeys = records[0] && typeof records[0] === 'object' && !Array.isArray(records[0])
    ? Object.keys(records[0] as Record<string, unknown>)
    : []
  const downloadImportTemplate = () => {
    const blob = new Blob([JSON.stringify({ records: [Object.fromEntries(templateKeys.map((key) => [key, '']))] }, null, 2)], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${filename}-import-template.json`
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 0)
  }
  const downloadImportSample = () => {
    const record = Object.fromEntries(templateKeys.map((key) => {
      const value = (records[0] as Record<string, unknown>)[key]
      if (typeof value === 'number') return [key, 1]
      if (typeof value === 'boolean') return [key, true]
      if (Array.isArray(value)) return [key, []]
      if (value && typeof value === 'object') return [key, {}]
      return [key, `SAMPLE-${key.toUpperCase()}`]
    }))
    const blob = new Blob([JSON.stringify({ records: [record] }, null, 2)], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = `${filename}-import-sample.json`
    document.body.appendChild(link)
    link.click()
    link.remove()
    window.setTimeout(() => URL.revokeObjectURL(url), 0)
  }

  const importJson = async (file: File) => {
    if (!file) return
    setImporting(true)
    setImportProgress({ percentage: 0, label: 'Reading JSON file' })
    try {
      if (file.size > 2_000_000) throw new Error('Import files must be smaller than 2 MB.')
      const contents = await readFileTextWithProgress(file, (percentage) => setImportProgress({
        percentage: percentage * 0.15,
        label: 'Reading JSON file',
      }))
      const parsed: unknown = JSON.parse(contents)
      const rows = Array.isArray(parsed)
        ? parsed
        : parsed && typeof parsed === 'object' && 'records' in parsed && Array.isArray(parsed.records)
          ? parsed.records
          : null
      if (!rows) throw new Error('Choose a JSON array or a TIMS academic export file.')
      setImportProgress({ percentage: 20, label: 'Validating records', detail: `${rows.length} record(s) found` })
      const count = await onImport(rows, (progress) => setImportProgress({
        ...progress,
        percentage: 20 + progress.percentage * 0.8,
      }))
      onImported()
      toast.success(`${count} ${label.toLowerCase()} imported.`)
      setImportModalOpen(false)
      setImportFile(null)
      setImportProgress(null)
    } catch (reason) {
      setImportProgress(null)
      if (reason instanceof AcademicImportError && reason.importedCount > 0) onImported()
      toast.error(reason instanceof Error ? reason.message : `${label} could not be imported.`)
    } finally {
      setImporting(false)
    }
  }

  return <div className="staff-directory-controls admissions-workflow-toolbar academic-module-toolbar">
    <div className="academic-list-filters">{filters}</div>
    <div className="staff-directory-actions">
      <ExportMenu
        label="Export"
        disabled={!records.length}
        onExport={(format) => format === 'csv' ? exportCsv() : exportJson()}
        additionalOptions={[
          { label: 'Export as Excel (.xlsx)', onSelect: exportExcel },
          { label: 'Export as PDF', onSelect: exportPdf },
          { label: 'Print', onSelect: () => window.print() },
        ]}
      />
      <Button type="button" variant="outline" size="sm" disabled={importing} onClick={() => setImportModalOpen(true)}><Upload size={14} /> Import</Button>
      {createAction}
    </div>
    {importModalOpen && <ModalShell title={`Import ${label.toLowerCase()}`} description="Upload a JSON array or a TIMS export containing a records array." onClose={() => { if (!importing) { setImportModalOpen(false); setImportFile(null); setImportProgress(null) } }} footer={<>
      <Button type="button" variant="ghost" disabled={importing} onClick={() => { setImportModalOpen(false); setImportFile(null); setImportProgress(null) }}>Cancel</Button>
      <Button type="button" disabled={!importFile || importing} loading={importing} onClick={() => importFile && void importJson(importFile)}>Import records</Button>
    </>}>
      <ImportFilePicker accept="application/json,.json" file={importFile} onFileChange={file=>{setImportFile(file);setImportProgress(null)}}
        templateFileName={templateKeys.length ? `${filename}-import-template.json` : undefined}
        onDownloadTemplate={templateKeys.length ? downloadImportTemplate : undefined}
        sampleFileName={templateKeys.length ? `${filename}-import-sample.json` : undefined}
        onDownloadSample={templateKeys.length ? downloadImportSample : undefined}
        progress={importProgress} disabled={importing}/>
      {!templateKeys.length && <p className="settings-muted-copy">A template will be available after records have been loaded, so its field names match this module.</p>}
    </ModalShell>}
  </div>
}
