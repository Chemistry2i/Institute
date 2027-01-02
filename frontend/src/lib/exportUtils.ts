import { downloadCsv, normalizeExportCell } from '../csv'
import { getCachedInstitutionBranding } from '../pdf-branding'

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
            `<td style="background:${bg};color:#1e293b;padding:7px 10px;border:1px solid #e2e8f0;vertical-align:top;">${escapeHtml(normalizeExportCell(cell))}</td>`,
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
  const popup = window.open('', '_blank', 'width=1024,height=768')
  if (!popup) return false
  popup.opener = null

  const generatedAt = new Date().toLocaleString()
  const branding = getCachedInstitutionBranding()
  const institutionName = branding?.name?.trim() || 'TIMS Institution'
  const logo = branding?.logoDataUrl?.startsWith('data:image/')
    ? `<img class="report-logo" src="${escapeHtml(branding.logoDataUrl)}" alt="" />`
    : ''
  const contactDetails = [branding?.address || branding?.location, branding?.email, branding?.phone].filter(Boolean)
  const normalizedRows = rows.map((row) => row.map(normalizeExportCell))
  const headerCells = headers.map((h) => `<th>${escapeHtml(h)}</th>`).join('')
  const bodyRows = normalizedRows.length
    ? normalizedRows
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
    @page {
      size: ${headers.length > 5 ? 'landscape' : 'portrait'};
      margin: 14mm 12mm 18mm;
      @bottom-right {
        content: "TIMS · Page " counter(page);
        color: #64748b;
        font: 9pt "Times New Roman", Times, serif;
      }
    }
    body { margin: 0 auto; max-width: 1400px; padding: 28px; font-family: "Times New Roman", Times, serif; color: #172033; background: #fff; }
    .report-header { border-top: 6px solid #16856b; border-radius: 8px 8px 0 0; background: #123d6a; color: #fff; padding: 20px 24px; display: flex; justify-content: space-between; align-items: center; gap: 24px; }
    .brand { display: flex; align-items: center; gap: 14px; min-width: 0; }
    .report-logo { width: 50px; height: 50px; object-fit: contain; background: #fff; border-radius: 5px; padding: 4px; flex: 0 0 auto; }
    .brand-name { margin: 0 0 4px; color: #d5e8f7; font-size: 11px; font-weight: 700; letter-spacing: .08em; text-transform: uppercase; }
    .report-header h1 { margin: 0; font-size: 21px; line-height: 1.2; font-weight: 700; }
    .report-header p { margin: 5px 0 0; font-size: 12px; color: #dbeafe; }
    .meta { min-width: 150px; text-align: right; font-size: 11px; color: #e5eef9; line-height: 1.6; }
    .contact-line { padding: 8px 24px; color: #496075; background: #f1f6fa; border-bottom: 1px solid #dce5ee; font-size: 10px; }
    .report-content { padding-top: 18px; }
    table { width: 100%; table-layout: fixed; border-collapse: collapse; font-size: 11px; }
    thead { display: table-header-group; }
    thead th { background: #174a84; color: #fff; text-align: left; padding: 9px 10px; border: 1px solid #315f90; font-weight: 700; overflow-wrap: anywhere; }
    tbody td { padding: 8px 10px; border: 1px solid #dbe3ec; vertical-align: top; overflow-wrap: anywhere; }
    tbody tr:nth-child(even) td { background: #f2f6fa; }
    tbody tr { break-inside: avoid; page-break-inside: avoid; }
    .empty { text-align: center; color: #64748b; padding: 24px; }
    .report-footer { margin-top: 18px; padding: 10px 0 0; border-top: 1px solid #dbe3ec; font-size: 10px; color: #64748b; display: flex; justify-content: space-between; gap: 16px; }
    @media print {
      body { max-width: none; padding: 0 0 12mm; }
      .report-header, .contact-line, thead th, tbody tr:nth-child(even) td { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
      .report-header, .contact-line, thead, tr { break-inside: avoid; page-break-inside: avoid; }
    }
  </style>
</head>
<body>
  <header class="report-header">
    <div class="brand">
      ${logo}
      <div>
        <div class="brand-name">${escapeHtml(institutionName)}</div>
        <h1>${escapeHtml(title)}</h1>
        <p>${escapeHtml(subtitle ?? 'Institutional management report')}</p>
      </div>
    </div>
    <div class="meta">
      <div>Generated: ${escapeHtml(generatedAt)}</div>
      <div>Records: ${normalizedRows.length.toLocaleString()}</div>
    </div>
  </header>
  ${contactDetails.length ? `<div class="contact-line">${contactDetails.map(escapeHtml).join(' · ')}</div>` : ''}
  <main class="report-content">
    <table>
      <thead><tr>${headerCells}</tr></thead>
      <tbody>${bodyRows}</tbody>
    </table>
    <footer class="report-footer">
      <span>${escapeHtml(institutionName)} · Official report</span>
      <span>${escapeHtml(title)} · Generated ${escapeHtml(generatedAt)}</span>
    </footer>
  </main>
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
    downloadCsv(filename.endsWith('.csv') ? filename : `${filename}.csv`, headers,
      rows.map((row) => row.map(normalizeExportCell)))
    return true
  }
  if (format === 'excel') {
    downloadExcel(filename, title, headers, rows, subtitle)
    return true
  }
  return printReportTable(title, headers, rows, subtitle)
}
