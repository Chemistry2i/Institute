export function normalizeExportCell(value: unknown): unknown {
  if (value === null || value === undefined) return 'N/A'
  if (typeof value !== 'string') return value
  const trimmed = value.trim()
  return !trimmed || ['-', '—', '–'].includes(trimmed) ? 'N/A' : value
}

export function downloadCsv(filename: string, headers: readonly string[], rows: readonly (readonly unknown[])[]) {
  const escapeCell = (value: unknown) => {
    const text = String(normalizeExportCell(value))
    const safeText = typeof value === 'string' && /^[\u0000-\u0020]*[=+\-@]/.test(text) ? `'${text}` : text
    return `"${safeText.replace(/"/g, '""')}"`
  }
  const content = `\uFEFF${[headers, ...rows].map((row) => row.map(escapeCell).join(',')).join('\r\n')}`
  const url = URL.createObjectURL(new Blob([content], { type: 'text/csv;charset=utf-8' }))
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 0)
}
