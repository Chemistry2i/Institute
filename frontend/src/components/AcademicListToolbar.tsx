import { useRef, useState, type ChangeEvent, type ReactNode } from 'react'
import { Download, Printer, Upload } from 'lucide-react'
import { jsPDF } from 'jspdf'
import toast from 'react-hot-toast'
import { downloadCsv } from '../csv'
import { Button } from './ui'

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
) {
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
    for (const [index, payload] of payloads.entries()) {
      try {
        await create(payload)
        importedCount += 1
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
  onImport: (rows: readonly unknown[]) => Promise<number>
  onImported: () => void
}) {
  const fileInput = useRef<HTMLInputElement>(null)
  const [importing, setImporting] = useState(false)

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

  const exportPdf = () => {
    const document = new jsPDF()
    let y = 18
    document.setFontSize(15)
    document.text(label, 14, y)
    y += 10
    document.setFontSize(9)
    document.text(`Exported ${new Date().toLocaleString()} · ${records.length} matching records`, 14, y)
    y += 9
    records.forEach((record, index) => {
      const text = `${index + 1}. ${columns.map((column) => `${column.header}: ${stringifyValue(column.value(record)) || '—'}`).join(' · ')}`
      const lines = document.splitTextToSize(text, 180) as string[]
      for (const line of lines) {
        if (y > 282) {
          document.addPage()
          y = 16
        }
        document.text(line, 14, y)
        y += 5
      }
      y += 4
    })
    document.save(`${filename}.pdf`)
    toast.success(`${records.length} ${label.toLowerCase()} exported as PDF.`)
  }

  const importJson = async (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    if (!file) return
    setImporting(true)
    try {
      if (file.size > 2_000_000) throw new Error('Import files must be smaller than 2 MB.')
      const parsed: unknown = JSON.parse(await file.text())
      const rows = Array.isArray(parsed)
        ? parsed
        : parsed && typeof parsed === 'object' && 'records' in parsed && Array.isArray(parsed.records)
          ? parsed.records
          : null
      if (!rows) throw new Error('Choose a JSON array or a TIMS academic export file.')
      const count = await onImport(rows)
      onImported()
      toast.success(`${count} ${label.toLowerCase()} imported.`)
    } catch (reason) {
      if (reason instanceof AcademicImportError && reason.importedCount > 0) onImported()
      toast.error(reason instanceof Error ? reason.message : `${label} could not be imported.`)
    } finally {
      event.target.value = ''
      setImporting(false)
    }
  }

  return <div className="academic-module-toolbar">
    <div className="live-form-grid academic-list-filters">{filters}</div>
    <div className="academic-submodule-actions academic-data-actions">
      <input ref={fileInput} className="visually-hidden" type="file" accept="application/json,.json" onChange={(event) => void importJson(event)} aria-label={`Import ${label} JSON file`} />
      <Button type="button" variant="outline" size="sm" disabled={importing} onClick={() => fileInput.current?.click()}><Upload size={14} /> {importing ? 'Importing...' : 'Import'}</Button>
      <Button type="button" variant="outline" size="sm" disabled={!records.length} aria-label={`Export ${label} as CSV`} onClick={exportCsv}><Download size={14} /> CSV</Button>
      <Button type="button" variant="outline" size="sm" disabled={!records.length} aria-label={`Export ${label} as JSON`} onClick={exportJson}><Download size={14} /> JSON</Button>
      <Button type="button" variant="outline" size="sm" disabled={!records.length} aria-label={`Export ${label} as PDF`} onClick={exportPdf}><Download size={14} /> PDF</Button>
      <Button type="button" variant="outline" size="sm" className="print-action" onClick={() => window.print()}><Printer size={14} /> Print</Button>
      {createAction}
    </div>
  </div>
}
