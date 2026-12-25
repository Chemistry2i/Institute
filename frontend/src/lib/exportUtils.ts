import { downloadCsv } from '../csv'

function escapeHtml(value: unknown): string {
  return String(value ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

/**
 * Exports tabular data as a styled Microsoft Excel (.xls) workbook with a
 * clean institutional title header, column headers, zebra striping, and borders.
 */
export function downloadExcel(
  filename: string,
  title: string,
  headers: readonly string[],
  rows: readonly (readonly unknown[])[],
  subtitle?: string,
) {
  const safeName = filename.endsWith('.xls') ? filename : `${filename.replace(/\.[^.]+$/, '')}.xls`
  const generatedAt = new Date().toLocaleString()
  const headerCells = headers
    .map(
      (h) =>
        `<th style="background:#174A84;color:#ffffff;font-weight:700;padding:8px 10px;border:1px solid #cbd5e1;text-align:left;">${escapeHtml(h)}</th>`,
    )
    .join('')
  const bodyRows = rows
    .map((row, idx) => {
      const bg = idx % 2 === 0 ? '#ffffff' : '#f8fafc'
      const cells = row
        .map(
          (cell) =>
            `<td style="background:${bg};color:#1e293b;padding:7px 10px;border:1px solid #e2e8f0;vertical-align:top;">${escapeHtml(cell)}</td>`,
        )
        .join('')
      return `<tr>${cells}</tr>`
    })
    .join('')

  const html = `<!DOCTYPE html>
<html xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:x="urn:schemas-microsoft-com:office:excel" xmlns="http://www.w3.org/TR/REC-html40">
<head>
  <meta charset="UTF-8" />
  <title>${escapeHtml(title)}</title>
  <style>
    body { font-family: Arial, Helvetica, sans-serif; color: #1e293b; }
    table { border-collapse: collapse; width: 100%; }
  </style>
</head>
<body>
  <table>
    <tr><td colspan="${headers.length}" style="font-size:16pt;font-weight:700;color:#174A84;padding:8px 0 2px;">${escapeHtml(title)}</td></tr>
    <tr><td colspan="${headers.length}" style="font-size:9pt;color:#64748b;padding:0 0 10px;">${escapeHtml(subtitle ?? `Generated ${generatedAt} · ${rows.length} record(s)`)}</td></tr>
    <thead><tr>${headerCells}</tr></thead>
    <tbody>${bodyRows}</tbody>
  </table>
</body>
</html>`

  const blob = new Blob([`\uFEFF${html}`], { type: 'application/vnd.ms-excel;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = safeName
  document.body.appendChild(link)
  link.click()
  link.remove()
  window.setTimeout(() => URL.revokeObjectURL(url), 0)
}

/**
 * Opens a clean, solid-header institutional print preview window suitable for
 * printing or saving directly as a professional PDF (never raw JSON).
 */
export function printReportTable(
  title: string,
  headers: readonly string[],
  rows: readonly (readonly unknown[])[],
  subtitle?: string,
) {
  const popup = window.open('', '_blank', 'noopener,noreferrer,width=1024,height=768')
  if (!popup) return false

  const generatedAt = new Date().toLocaleString()
  const headerCells = headers.map((h) => `<th>${escapeHtml(h)}</th>`).join('')
  const bodyRows = rows.length
    ? rows
        .map((row) => `<tr>${row.map((cell) => `<td>${escapeHtml(cell)}</td>`).join('')}</tr>`)
        .join('')
    : `<tr><td colspan="${headers.length}" class="empty">No records to display.</td></tr>`

  popup.document.open()
  popup.document.write(`<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <title>${escapeHtml(title)}</title>
  <style>
    * { box-sizing: border-box; }
    body { margin: 0; padding: 28px; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Arial, sans-serif; color: #1e293b; background: #fff; }
    .header { background: #174A84; color: #fff; padding: 18px 22px; border-radius: 6px; margin-bottom: 18px; display: flex; justify-content: space-between; align-items: flex-end; gap: 16px; }
    .header h1 { margin: 0; font-size: 18px; font-weight: 700; }
    .header p { margin: 4px 0 0; font-size: 12px; color: #dbeafe; }
    .meta { text-align: right; font-size: 11px; color: #dbeafe; white-space: nowrap; }
    table { width: 100%; border-collapse: collapse; font-size: 12px; }
    thead th { background: #f1f5f9; color: #0f172a; text-align: left; padding: 9px 10px; border-bottom: 2px solid #cbd5e1; font-weight: 700; }
    tbody td { padding: 8px 10px; border-bottom: 1px solid #e2e8f0; vertical-align: top; }
    tbody tr:nth-child(even) td { background: #f8fafc; }
    .empty { text-align: center; color: #64748b; padding: 24px; }
    .footer { margin-top: 18px; padding-top: 10px; border-top: 1px solid #e2e8f0; font-size: 11px; color: #64748b; display: flex; justify-content: space-between; }
    @media print {
      body { padding: 12px; }
      .header { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
      thead th { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
      tbody tr:nth-child(even) td { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
    }
  </style>
</head>
<body>
  <div class="header">
    <div>
      <h1>${escapeHtml(title)}</h1>
      <p>${escapeHtml(subtitle ?? 'Institutional Management Report')}</p>
    </div>
    <div class="meta">
      <div>Generated: ${escapeHtml(generatedAt)}</div>
      <div>Records: ${rows.length}</div>
    </div>
  </div>
  <table>
    <thead><tr>${headerCells}</tr></thead>
    <tbody>${bodyRows}</tbody>
  </table>
  <div class="footer">
    <span>TIMS — Official Report Output</span>
    <span>Printed ${escapeHtml(generatedAt)}</span>
  </div>
  <script>window.addEventListener('load', () => { setTimeout(() => window.print(), 200); });</script>
</body>
</html>`)
  popup.document.close()
  return true
}

export function exportTabularData(
  format: 'csv' | 'excel' | 'pdf',
  filename: string,
  title: string,
  headers: readonly string[],
  rows: readonly (readonly unknown[])[],
  subtitle?: string,
) {
  if (format === 'csv') {
    downloadCsv(filename.endsWith('.csv') ? filename : `${filename}.csv`, headers, rows)
    return true
  }
  if (format === 'excel') {
    downloadExcel(filename, title, headers, rows, subtitle)
    return true
  }
  return printReportTable(title, headers, rows, subtitle)
}
