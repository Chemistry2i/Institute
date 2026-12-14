import { jsPDF } from 'jspdf'

export type CachedInstitutionBranding = {
  name: string
  shortName?: string | null
  location?: string | null
  email?: string | null
  phone?: string | null
  address?: string | null
  logoDataUrl?: string | null
}

const BRANDING_STORAGE_KEY = 'tims-institution-branding'

export function setCachedInstitutionBranding(branding: CachedInstitutionBranding) {
  try {
    localStorage.setItem(BRANDING_STORAGE_KEY, JSON.stringify(branding))
  } catch {
    // Ignore storage quota errors
  }
}

export function getCachedInstitutionBranding(): CachedInstitutionBranding | null {
  try {
    const raw = localStorage.getItem(BRANDING_STORAGE_KEY)
    if (!raw) return null
    return JSON.parse(raw) as CachedInstitutionBranding
  } catch {
    return null
  }
}

function drawHeaderOnPage(
  doc: jsPDF,
  branding: CachedInstitutionBranding | null,
  institutionName: string,
  title: string,
  subtitle?: string,
) {
  const name = branding?.name?.trim() || institutionName || 'TIMS Institution'
  const hasLogo = Boolean(branding?.logoDataUrl && branding.logoDataUrl.startsWith('data:image/'))
  let textX = 14
  if (hasLogo && branding?.logoDataUrl) {
    try {
      const format = branding.logoDataUrl.startsWith('data:image/jpeg') ? 'JPEG' : 'PNG'
      doc.addImage(branding.logoDataUrl, format, 14, 10, 18, 18)
      textX = 36
    } catch {
      textX = 14
    }
  }
  doc.setTextColor(23, 74, 132)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(13)
  doc.text(name.toUpperCase(), textX, 16)

  doc.setTextColor(55, 65, 81)
  doc.setFont('helvetica', 'bold')
  doc.setFontSize(10)
  doc.text(title, textX, 22)

  const metaParts = [
    subtitle,
    branding?.address || branding?.location,
    branding?.email,
    branding?.phone,
  ].filter(Boolean)
  if (metaParts.length > 0) {
    doc.setFont('helvetica', 'normal')
    doc.setFontSize(8)
    doc.setTextColor(107, 114, 128)
    const metaLine = doc.splitTextToSize(metaParts.join(' · '), 196 - textX)[0] ?? ''
    doc.text(metaLine, textX, 27)
  }

  doc.setDrawColor(22, 133, 107)
  doc.setLineWidth(0.6)
  doc.line(14, 31, 196, 31)
  doc.setTextColor(17, 24, 39)
  doc.setFont('helvetica', 'normal')
}

export function createBrandedPdf({
  title,
  subtitle,
  institutionName = 'Peculiar Metropolitan Institute',
}: {
  title: string
  subtitle?: string
  institutionName?: string
}) {
  const doc = new jsPDF()
  const branding = getCachedInstitutionBranding()
  drawHeaderOnPage(doc, branding, institutionName, title, subtitle)

  const addBrandedPage = () => {
    doc.addPage()
    drawHeaderOnPage(doc, branding, institutionName, title, subtitle)
    return 38
  }

  const finalize = (filename: string) => {
    const totalPages = doc.getNumberOfPages()
    const resolvedName = branding?.name?.trim() || institutionName
    const generatedText = `Generated ${new Date().toLocaleString()} · ${resolvedName}`
    for (let page = 1; page <= totalPages; page += 1) {
      doc.setPage(page)
      doc.setDrawColor(203, 213, 225)
      doc.setLineWidth(0.3)
      doc.line(14, 281, 196, 281)
      doc.setFont('helvetica', 'normal')
      doc.setFontSize(8)
      doc.setTextColor(100, 116, 139)
      doc.text(generatedText, 14, 286)
      doc.text(`Page ${page} of ${totalPages}`, 196, 286, { align: 'right' })
    }
    doc.save(filename)
  }

  return { doc, startY: 38, maxY: 274, addBrandedPage, finalize }
}
