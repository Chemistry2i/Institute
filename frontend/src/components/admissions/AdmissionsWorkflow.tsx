import { useContext, useEffect, useRef, useState, type ChangeEvent, type FormEvent, type ReactNode } from 'react'
import { createPortal } from 'react-dom'
import { useLocation, useNavigate } from 'react-router-dom'
import { Award, BadgeCheck, BookOpen, Building2, CalendarDays, Check, ChevronLeft, ChevronRight, ClipboardCheck, Clock3, Copy, Download, Eye, FileText, Filter, Globe2, GraduationCap, Mail, MapPin, Pencil, Phone, Plus, Power, Printer, ScanSearch, Search, ShieldCheck, Trash2, Upload, UserRound, UsersRound, X, type LucideIcon } from 'lucide-react'
import { AnimatePresence } from 'framer-motion'
import { jsPDF } from 'jspdf'
import commissionerBoldUrl from '../../assets/fonts/application-summary/commissioner/Commissioner-Bold.ttf?url'
import commissionerMediumUrl from '../../assets/fonts/application-summary/commissioner/Commissioner-Medium.ttf?url'
import commissionerRegularUrl from '../../assets/fonts/application-summary/commissioner/Commissioner-Regular.ttf?url'
import commissionerSemiboldUrl from '../../assets/fonts/application-summary/commissioner/Commissioner-Semibold.ttf?url'
import crimsonProBoldUrl from '../../assets/fonts/application-summary/crimson-pro/CrimsonPro-Bold.ttf?url'
import crimsonProItalicUrl from '../../assets/fonts/application-summary/crimson-pro/CrimsonPro-Italic.ttf?url'
import crimsonProMediumUrl from '../../assets/fonts/application-summary/crimson-pro/CrimsonPro-Medium.ttf?url'
import crimsonProSemiboldUrl from '../../assets/fonts/application-summary/crimson-pro/CrimsonPro-Semibold.ttf?url'
import sourceCodeProMediumUrl from '../../assets/fonts/application-summary/source-code-pro/SourceCodePro-Medium.ttf?url'
import sourceCodeProSemiboldUrl from '../../assets/fonts/application-summary/source-code-pro/SourceCodePro-Semibold.ttf?url'
import { getCountryCallingCode, type CountryCode } from 'libphonenumber-js/min'
import toast from 'react-hot-toast'
import { useAppContext } from '../../app-context'
import defaultAvatar from '../../assets/avatar.jpeg'
import { admissionsApi, applicantTokenKey, type ApiAcademicPeriod, type ApiAdmissionsSummary, type ApiApplication, type ApiApplicantCentralRegistrationStatus, type ApiEducationRecord, type ApiIntake, type ApiProgramme, type ApiStaffLeadershipCampus } from '../../admissions-api'
import { findUgandanSecondarySchool, ugandanSecondarySchoolOptions, ugandanSchoolDirectorySource, unebCentreDirectorySource } from '../../uganda-schools'
import { ugandanDistricts } from '../../uganda-districts'
import { ugandanSecondarySubjects } from '../../uganda-subjects'
import { downloadCsv } from '../../csv'
import { getCachedInstitutionBranding } from '../../pdf-branding'
import { Badge, Button, Card, CursorPagination, EmptyNotice, ErrorState, ExportMenu, KpiCard, KpiSkeleton, OverviewSkeleton, RowActionsMenu, Skeleton, SortableTableHeader, TableEmptyRow, TablePagination, TableRowActions, TableSkeleton, ToolbarSearch, sortTableRows, type TableSortDirection } from '../shared/ui'
import { confirmAction } from '../../lib/alerts'
import { maskDatabaseId } from '../../lib/formatters'
import { ModalShell, SlideOver } from '../shared/ModuleWorkspace'
import { PhoneNumberInput, phoneCountries, splitPhoneNumber } from '../shared/PhoneNumberInput'
import { ModuleAnalyticsPanel } from '../shared/ModuleAnalyticsPanel'
import { DocumentPreviewModal } from '../shared/DocumentPreviewModal'
import { AdmissionsImportModal } from './AdmissionsImportModal'
import { PageHeaderActionsContext } from '../../page-header-actions'

type ApplicationStage = 'Pending payment' | 'Submitted' | 'Screening' | 'Faculty review' | 'Approved' | 'Documents pending' | 'Offer issued' | 'Accepted' | 'Waitlisted' | 'Declined' | 'Rejected' | 'Enrolled'
type ApplicationSortKey = 'id' | 'name' | 'programme' | 'intake' | 'stage'
type DocumentState = 'Missing' | 'Received' | 'Verified'
type ApplicationDocument = { id?: string; name: string; status: DocumentState; fileName: string; required: boolean; fileSize?: number | null }
type AcademicResult = { subject: string; subjectOther?: string; grade: string; examinationBody: string; level?: 'UCE' | 'UACE' }
type PdfEducationRecord = {
  schoolName: string
  completionYear: string
  indexNumber: string
  academicResults: Array<{ subject: string; grade: string; examinationBody: string }>
}
type ExaminationLevel = 'UCE' | 'UACE'
const otherSubjectOption = '__OTHER__'
type EducationRecordDraft = {
  level: ExaminationLevel
  schoolName: string
  centreNumber: string
  candidateNumber: string
  completionYear: string
  academicResults: AcademicResult[]
}
const educationYears = Array.from({ length: new Date().getFullYear() - 1980 + 1 }, (_, index) => new Date().getFullYear() - index)
type Application = {
  id: string
  recordId?: string
  name: string
  firstName: string
  middleName: string
  lastName: string
  email: string
  phone: string
  phoneCountry?: CountryCode
  phoneNumber?: string
  programme: string
  intake: string
  stage: ApplicationStage
  applicationFeeAmount: number
  applicationFeeCurrency: string
  applicationFeeVerified: boolean
  documents: ApplicationDocument[]
  identityVerified: boolean
  feesCleared: boolean
  studentId: string
  history: string[]
  historyEvents?: ApiApplication['history']
  dateOfBirth?: string
  gender?: string
  hasDisability?: boolean
  disabilityDetails?: string
  nationality?: string
  address?: string
  district?: string
  location?: string
  nextOfKin?: { firstName: string; middleName: string; lastName: string; relationship: string; phone: string; phoneCountry?: CountryCode; phoneNumber?: string; email: string }
  previousEducation?: Array<{ institution: string; qualification: string; completionYear: string }>
  academicResults?: AcademicResult[]
  educationRecords?: ApiEducationRecord[]
  secondChoice?: string
  studyMode?: string
  programmeChoices?: Array<{ id: string; programmeId: string; name: string; code: string; faculty?: string; durationYears?: number; priority: number }>
  offeredProgrammeChoiceId?: string | null
  offerExpiresOn?: string | null
  offerConditional?: boolean
  offerConditions?: string | null
  applicantProfileConfirmedAt?: string | null
  duplicateFlagged?: boolean
  eligibilityScore?: number | null
  eligibilityStatus?: string
  uceStatus?: string
  uaceStatus?: string
  admissionRoute?: string
  diplomaInstitution?: string
  diplomaTitle?: string
  diplomaClassification?: string
  diplomaCompletionYear?: number | null
  hecInstitution?: string
  hecTitle?: string
  hecClassification?: string
  hecCompletionYear?: number | null
  matureExamBody?: string
  matureExamYear?: number | null
  matureExamScore?: number | null
  maturePassMark?: number | null
  intlCountry?: string
  intlQualificationSystem?: string
  intlQualificationName?: string
  intlAwardingBody?: string
  intlExaminationYear?: number | null
  degreeUniversity?: string
  degreeTitle?: string
  degreeField?: string
  degreeGraduationYear?: number | null
  degreeClassification?: string
  specialSchemeCategory?: string
  mastersUniversity?: string
  mastersDegreeTitle?: string
  mastersField?: string
  mastersGraduationYear?: number | null
  mastersClassification?: string
  mastersCgpa?: number | null
  phdPreviousDegree?: string
  phdResearchTitle?: string
  phdResearchArea?: string
  phdConceptSummary?: string
  selectionStatus?: string
  programmeRank?: number | null
  createdAt?: string
  updatedAt?: string
}
const applicationSortKeys: ApplicationSortKey[] = ['id', 'name', 'programme', 'intake', 'stage']

function isApplicationSortKey(key: string): key is ApplicationSortKey {
  return applicationSortKeys.some((sortKey) => sortKey === key)
}

type ApplicationDraft = Pick<Application, 'email' | 'intake'> & {
  phoneCountry: CountryCode
  phoneNumber: string
  firstName: string
  middleName: string
  lastName: string
  dateOfBirth: string
  gender: string
  hasDisability: boolean | null
  disabilityDetails: string
  nationality: string
  district: string
  location: string
  nextOfKin: Omit<NonNullable<Application['nextOfKin']>, 'phone' | 'phoneCountry' | 'phoneNumber'> & {
    phoneCountry: CountryCode
    phoneNumber: string
  }
  educationRecords: EducationRecordDraft[]
  programmeChoices: string[]
  studyMode: string
  admissionRoute: string
  diplomaInstitution: string
  diplomaTitle: string
  diplomaClassification: string
  diplomaCompletionYear: string
  hecInstitution: string
  hecTitle: string
  hecClassification: string
  hecCompletionYear: string
  matureExamBody: string
  matureExamYear: string
  matureExamScore: string
  maturePassMark: string
  intlCountry: string
  intlQualificationSystem: string
  intlQualificationName: string
  intlAwardingBody: string
  intlExaminationYear: string
  degreeUniversity: string
  degreeTitle: string
  degreeField: string
  degreeGraduationYear: string
  degreeClassification: string
  specialSchemeCategory: string
  mastersUniversity: string
  mastersDegreeTitle: string
  mastersField: string
  mastersGraduationYear: string
  mastersClassification: string
  mastersCgpa: string
  phdPreviousDegree: string
  phdResearchTitle: string
  phdResearchArea: string
  phdConceptSummary: string
  documents: ApplicationDocument[]
}

const formatPhone = (country: CountryCode, number: string) =>
  number.trim() ? `+${getCountryCallingCode(country)} ${number.trim()}` : ''
const requiredDocuments = ['Identity document', 'Academic certificate', 'Academic transcript']
const formatApplicationFee = (amount: number, currency: string) =>
  `${currency} ${new Intl.NumberFormat('en-UG', { maximumFractionDigits: 2 }).format(amount)}`
const hasOutstandingDocuments = (application: Application) => application.documents.some(
  (document) => document.status !== 'Verified' && (document.required || Boolean(document.fileName)),
)
const stageFromApi: Record<string, ApplicationStage> = {
  PENDING_PAYMENT: 'Pending payment',
  SUBMITTED: 'Submitted', SCREENING: 'Screening', FACULTY_REVIEW: 'Faculty review', APPROVED: 'Approved',
  DOCUMENTS_PENDING: 'Documents pending', OFFER_ISSUED: 'Offer issued', ACCEPTED: 'Accepted',
  WAITLISTED: 'Waitlisted', DECLINED: 'Declined', REJECTED: 'Rejected', ENROLLED: 'Enrolled',
}
const stageToApi = Object.fromEntries(Object.entries(stageFromApi).map(([apiStage, label]) => [label, apiStage])) as Record<ApplicationStage, string>
const documentStatusFromApi: Record<string, DocumentState> = { MISSING: 'Missing', RECEIVED: 'Received', VERIFIED: 'Verified' }

function isPostgraduateRoute(route?: string) {
  return route === "MASTERS_ENTRY" || route === "PHD_ENTRY" || route === "POSTGRAD_CERT_ENTRY" || route === "POSTGRAD_DIPLOMA_ENTRY"
}

function applicationFromApi(application: ApiApplication): Application {
  const choices = [...application.programmeChoices].sort((left, right) => left.priority - right.priority)
  return {
    id: application.reference,
    recordId: application.id,
    name: [application.firstName, application.middleName, application.lastName].filter(Boolean).join(' '),
    firstName: application.firstName,
    middleName: application.middleName ?? '',
    lastName: application.lastName,
    email: application.email,
    phone: application.phone,
    programme: choices[0]?.name ?? '',
    secondChoice: choices[1]?.name ?? '',
    programmeChoices: choices.map((choice) => ({ id: choice.id, programmeId: choice.programmeId, name: choice.name, code: choice.code, faculty: choice.faculty, durationYears: choice.durationYears, priority: choice.priority })),
    intake: application.intake,
    stage: stageFromApi[application.stage] ?? 'Pending payment',
    applicationFeeAmount: application.applicationFeeAmount,
    applicationFeeCurrency: application.applicationFeeCurrency,
    applicationFeeVerified: application.applicationFeeVerified,
    documents: application.documents.map((document) => ({
      id: document.id, name: document.name, status: documentStatusFromApi[document.status] ?? 'Missing',
      fileName: document.fileName ?? '', required: document.required, fileSize: document.fileSize,
    })),
    identityVerified: application.identityVerified,
    feesCleared: application.feesCleared,
    studentId: application.studentId ?? '',
    offeredProgrammeChoiceId: application.offeredProgrammeChoiceId,
    offerExpiresOn: application.offerExpiresOn,
    offerConditional: application.offerConditional,
    offerConditions: application.offerConditions,
    applicantProfileConfirmedAt: application.applicantProfileConfirmedAt,
    duplicateFlagged: application.duplicateFlagged,
    eligibilityScore: application.eligibilityScore ?? null,
    eligibilityStatus: application.eligibilityStatus ?? 'NOT_EVALUATED',
    uceStatus: application.uceStatus ?? 'NOT_EVALUATED',
    uaceStatus: application.uaceStatus ?? 'NOT_EVALUATED',
    admissionRoute: application.admissionRoute ?? 'UACE_DIRECT',
    diplomaInstitution: application.diplomaInstitution ?? '',
    diplomaTitle: application.diplomaTitle ?? '',
    diplomaClassification: application.diplomaClassification ?? '',
    diplomaCompletionYear: application.diplomaCompletionYear ?? null,
    hecInstitution: application.hecInstitution ?? '',
    hecTitle: application.hecTitle ?? '',
    hecClassification: application.hecClassification ?? '',
    hecCompletionYear: application.hecCompletionYear ?? null,
    matureExamBody: application.matureExamBody ?? '',
    matureExamYear: application.matureExamYear ?? null,
    matureExamScore: application.matureExamScore ?? null,
    maturePassMark: application.maturePassMark ?? null,
    intlCountry: application.intlCountry ?? '',
    intlQualificationSystem: application.intlQualificationSystem ?? '',
    intlQualificationName: application.intlQualificationName ?? '',
    intlAwardingBody: application.intlAwardingBody ?? '',
    intlExaminationYear: application.intlExaminationYear ?? null,
    degreeUniversity: application.degreeUniversity ?? '',
    degreeTitle: application.degreeTitle ?? '',
    degreeField: application.degreeField ?? '',
    degreeGraduationYear: application.degreeGraduationYear ?? null,
    degreeClassification: application.degreeClassification ?? '',
    specialSchemeCategory: application.specialSchemeCategory ?? '',
    mastersUniversity: application.mastersUniversity ?? '',
    mastersDegreeTitle: application.mastersDegreeTitle ?? '',
    mastersField: application.mastersField ?? '',
    mastersGraduationYear: application.mastersGraduationYear ?? null,
    mastersClassification: application.mastersClassification ?? '',
    mastersCgpa: application.mastersCgpa ?? null,
    phdPreviousDegree: application.phdPreviousDegree ?? '',
    phdResearchTitle: application.phdResearchTitle ?? '',
    phdResearchArea: application.phdResearchArea ?? '',
    phdConceptSummary: application.phdConceptSummary ?? '',
    selectionStatus: application.selectionStatus ?? 'NOT_SELECTED',
    programmeRank: application.programmeRank ?? null,
    history: application.history.map((item) => `${new Date(item.occurredAt).toLocaleString()} · ${item.actorType}: ${item.message}`),
    historyEvents: application.history,
    dateOfBirth: application.dateOfBirth,
    gender: application.gender,
    hasDisability: application.hasDisability,
    disabilityDetails: application.disabilityDetails ?? '',
    nationality: application.nationality,
    district: application.district ?? '',
    location: application.location,
    nextOfKin: {
      firstName: application.kinFirstName, middleName: application.kinMiddleName ?? '',
      lastName: application.kinLastName, relationship: application.kinRelationship,
      phone: application.kinPhone, email: application.kinEmail ?? '',
    },
    previousEducation: application.educationRecords?.length
      ? application.educationRecords.map((record) => ({
        institution: record.schoolName,
        qualification: record.level,
        completionYear: String(record.completionYear),
      }))
      : [{ institution: application.previousInstitution, qualification: application.qualification, completionYear: String(application.completionYear) }],
    educationRecords: application.educationRecords ?? [],
    academicResults: application.educationRecords?.length
      ? application.educationRecords.flatMap((record) => record.academicResults.map((result) => ({
        ...result,
        examinationBody: `${record.level} · ${result.examinationBody}`,
        level: record.level,
      })))
      : application.academicResults,
    studyMode: application.studyMode,
    createdAt: application.createdAt,
    updatedAt: application.updatedAt,
  }
}

function stageTone(stage: ApplicationStage): 'neutral' | 'success' | 'warning' | 'info' | 'danger' {
  if (stage === 'Enrolled' || stage === 'Accepted' || stage === 'Approved') return 'success'
  if (stage === 'Rejected' || stage === 'Declined') return 'danger'
  if (stage === 'Pending payment' || stage === 'Documents pending' || stage === 'Waitlisted') return 'warning'
  if (stage === 'Faculty review' || stage === 'Offer issued' || stage === 'Screening') return 'info'
  return 'neutral'
}

function applicationSummaryFileName(reference: string) {
  const safeReference = maskDatabaseId(reference).replace(/[^\da-z-]/gi, '') || 'application'
  return `Official-Application-Summary-${safeReference}.pdf`
}

const applicationSummaryFonts = [
  { file: 'Commissioner-Regular.ttf', family: 'Commissioner', style: 'normal', url: commissionerRegularUrl },
  { file: 'Commissioner-Medium.ttf', family: 'Commissioner', style: 'medium', url: commissionerMediumUrl },
  { file: 'Commissioner-Semibold.ttf', family: 'Commissioner', style: 'semibold', url: commissionerSemiboldUrl },
  { file: 'Commissioner-Bold.ttf', family: 'Commissioner', style: 'bold', url: commissionerBoldUrl },
  { file: 'CrimsonPro-Medium.ttf', family: 'Crimson Pro', style: 'normal', url: crimsonProMediumUrl },
  { file: 'CrimsonPro-Semibold.ttf', family: 'Crimson Pro', style: 'semibold', url: crimsonProSemiboldUrl },
  { file: 'CrimsonPro-Bold.ttf', family: 'Crimson Pro', style: 'bold', url: crimsonProBoldUrl },
  { file: 'CrimsonPro-Italic.ttf', family: 'Crimson Pro', style: 'italic', url: crimsonProItalicUrl },
  { file: 'SourceCodePro-Medium.ttf', family: 'Source Code Pro', style: 'medium', url: sourceCodeProMediumUrl },
  { file: 'SourceCodePro-Semibold.ttf', family: 'Source Code Pro', style: 'semibold', url: sourceCodeProSemiboldUrl },
] as const

let applicationSummaryFontData: Promise<Map<string, string>> | null = null

function loadApplicationSummaryFontData() {
  if (!applicationSummaryFontData) {
    applicationSummaryFontData = Promise.all(applicationSummaryFonts.map(async (font) => {
      const response = await fetch(font.url)
      if (!response.ok) throw new Error(`Could not load ${font.family} font (${response.status}).`)
      const bytes = new Uint8Array(await response.arrayBuffer())
      let binary = ''
      for (let offset = 0; offset < bytes.length; offset += 0x8000) {
        binary += String.fromCharCode(...bytes.subarray(offset, offset + 0x8000))
      }
      return [font.file, btoa(binary)] as const
    })).then((entries) => new Map(entries)).catch((error: unknown) => {
      applicationSummaryFontData = null
      throw error
    })
  }
  return applicationSummaryFontData
}

async function registerApplicationSummaryFonts(doc: jsPDF) {
  const fontData = await loadApplicationSummaryFontData()
  applicationSummaryFonts.forEach((font) => {
    const fontContent = fontData.get(font.file)
    if (!fontContent) throw new Error(`The ${font.family} font file is unavailable.`)
    doc.addFileToVFS(font.file, fontContent)
    doc.addFont(font.file, font.family, font.style)
  })
}

function allowedStageChanges(stage: ApplicationStage): ApplicationStage[] {
  const transitions: Partial<Record<ApplicationStage, ApplicationStage[]>> = {
    'Pending payment': ['Submitted', 'Rejected'],
    Submitted: ['Screening', 'Faculty review', 'Documents pending', 'Rejected'],
    Screening: ['Faculty review', 'Documents pending', 'Rejected'],
    'Faculty review': ['Approved', 'Waitlisted', 'Documents pending', 'Rejected'],
    Approved: ['Offer issued', 'Waitlisted', 'Rejected'],
    'Documents pending': ['Screening', 'Faculty review', 'Rejected'],
    'Offer issued': ['Accepted', 'Declined'],
    Waitlisted: ['Offer issued', 'Rejected'],
  }
  return [stage, ...(transitions[stage] ?? [])]
}

async function generateApplicationFormPdf(
  application: Application,
  institution?: { name?: string; address?: string; email?: string; phone?: string; logoDataUrl?: string | null } | null,
) {
  const instName = institution?.name?.trim() || 'Peculiar Metropolitan Institute'
  const cachedLogo = institution?.logoDataUrl || getCachedInstitutionBranding()?.logoDataUrl || null
  const doc = new jsPDF({ putOnlyUsedFonts: true })
  await registerApplicationSummaryFonts(doc)
  const pageWidth = doc.internal.pageSize.getWidth()
  const pageHeight = doc.internal.pageSize.getHeight()
  const marginX = 14
  const contentWidth = pageWidth - marginX * 2
  let y = 16
  let pageNumber = 1
  if (cachedLogo && cachedLogo.startsWith('data:image/')) {
    try {
      const fmt = cachedLogo.startsWith('data:image/jpeg') ? 'JPEG' : 'PNG'
      doc.addImage(cachedLogo, fmt, marginX, 10, 16, 16)
    } catch { /* ignore invalid image */ }
  }

  const drawRepeatHeader = () => {
    doc.setFillColor(19, 41, 75)
    doc.rect(0, 0, pageWidth * 0.78, 5, 'F')
    doc.setFillColor(154, 123, 62)
    doc.rect(pageWidth * 0.78, 0, pageWidth * 0.22, 5, 'F')
    doc.setFont('Crimson Pro', 'semibold')
    doc.setFontSize(9)
    doc.setTextColor(19, 41, 75)
    doc.text(instName.toUpperCase(), marginX, 13)
    doc.setFont('Source Code Pro', 'medium')
    doc.setFontSize(8)
    doc.setTextColor(19, 41, 75)
    doc.text(`${maskDatabaseId(application.id)} · ${application.name}`, pageWidth - marginX, 13, { align: 'right' })
    doc.setDrawColor(19, 41, 75)
    doc.setLineWidth(0.5)
    doc.line(marginX, 18, pageWidth - marginX, 18)
    y = 24
  }

  const ensureSpace = (needed = 12) => {
    if (y + needed > pageHeight - 20) {
      doc.addPage()
      pageNumber += 1
      drawRepeatHeader()
    }
  }

  const drawSectionTitle = (title: string, meta?: string) => {
    ensureSpace(16)
    const match = title.match(/^(\d+)\.\s*(.*)$/)
    const number = match?.[1]?.padStart(2, '0') ?? ''
    const heading = match?.[2] ?? title
    y += 3
    doc.setFont('Source Code Pro', 'semibold')
    doc.setFontSize(8)
    doc.setTextColor(154, 123, 62)
    if (number) doc.text(number, marginX, y)
    doc.setFont('Crimson Pro', 'bold')
    doc.setFontSize(10)
    doc.setTextColor(19, 41, 75)
    doc.text(heading.toUpperCase(), marginX + (number ? 10 : 0), y)
    if (meta) {
      doc.setFont('Commissioner', 'normal')
      doc.setFontSize(7)
      doc.setTextColor(113, 128, 150)
      doc.text(meta, pageWidth - marginX, y, { align: 'right' })
    }
    y += 2
    doc.setDrawColor(184, 196, 212)
    doc.setLineWidth(0.25)
    doc.line(marginX, y, pageWidth - marginX, y)
    y += 4
  }

  const drawGrid = (
    fields: Array<{ label: string; value: string; span?: number }>,
    columns = 4,
    tone: 'cool' | 'gold' = 'cool',
  ) => {
    const rows: Array<Array<{ label: string; value: string; span: number }>> = []
    let row: Array<{ label: string; value: string; span: number }> = []
    let usedColumns = 0
    fields.forEach((field) => {
      const span = Math.min(columns, Math.max(1, field.span ?? 1))
      if (usedColumns + span > columns) {
        rows.push(row)
        row = []
        usedColumns = 0
      }
      row.push({ ...field, span })
      usedColumns += span
      if (usedColumns === columns) {
        rows.push(row)
        row = []
        usedColumns = 0
      }
    })
    if (row.length) rows.push(row)

    rows.forEach((gridRow) => {
      const prepared = gridRow.map((field) => {
        const cellWidth = contentWidth * field.span / columns
        doc.setFont('Commissioner', 'medium')
        doc.setFontSize(8)
        const lines = doc.splitTextToSize(field.value?.trim() || 'N/A', cellWidth - 7) as string[]
        return { ...field, cellWidth, lines }
      })
      const rowHeight = Math.max(13, ...prepared.map((field) => 8 + field.lines.length * 3.8))
      ensureSpace(rowHeight + 1)
      if (tone === 'gold') {
        doc.setFillColor(247, 243, 234)
        doc.setDrawColor(230, 220, 198)
      } else {
        doc.setFillColor(247, 249, 252)
        doc.setDrawColor(220, 227, 236)
      }
      doc.setLineWidth(0.25)
      doc.rect(marginX, y, contentWidth, rowHeight, 'FD')
      let x = marginX
      prepared.forEach((field, index) => {
        if (index > 0) doc.line(x, y, x, y + rowHeight)
        doc.setFont('Commissioner', 'semibold')
        doc.setFontSize(6.5)
        doc.setTextColor(113, 128, 150)
        doc.text(field.label.toUpperCase(), x + 3, y + 4)
        doc.setFont('Commissioner', 'medium')
        doc.setFontSize(8)
        doc.setTextColor(26, 32, 44)
        doc.text(field.lines, x + 3, y + 8)
        x += field.cellWidth
      })
      y += rowHeight + 2
    })
  }

  const drawOfferedProgramme = () => {
    if (!application.offeredProgrammeChoiceId) return
    const offered = application.programmeChoices?.find((choice) =>
      choice.id === application.offeredProgrammeChoiceId)
    doc.setFont('Crimson Pro', 'bold')
    doc.setFontSize(10)
    const programmeLines = doc.splitTextToSize(
      offered ? `${offered.name} (${offered.code})` : application.offeredProgrammeChoiceId,
      contentWidth * 0.53,
    ) as string[]
    const conditions = application.offerConditional ? application.offerConditions || '' : ''
    doc.setFont('Commissioner', 'normal')
    doc.setFontSize(6.5)
    const conditionLines = conditions ? doc.splitTextToSize(conditions, contentWidth * 0.46) as string[] : []
    const boxHeight = Math.max(24, 16 + programmeLines.length * 4.5, 18 + conditionLines.length * 3.5)
    ensureSpace(boxHeight + 4)
    doc.setFillColor(234, 246, 240)
    doc.setDrawColor(183, 225, 203)
    doc.roundedRect(marginX, y, contentWidth, boxHeight, 1, 1, 'FD')
    doc.setFillColor(21, 107, 69)
    doc.roundedRect(marginX, y, 3, boxHeight, 1, 1, 'F')
    doc.setFont('Commissioner', 'semibold')
    doc.setFontSize(6.5)
    doc.setTextColor(21, 107, 69)
    doc.text(`OFFERED PROGRAMME · ${application.offerConditional ? 'CONDITIONAL' : 'UNCONDITIONAL'} OFFER`, marginX + 6, y + 6)
    doc.setFont('Crimson Pro', 'bold')
    doc.setFontSize(10)
    doc.setTextColor(19, 41, 75)
    doc.text(programmeLines, marginX + 6, y + 12)
    const detailsX = marginX + contentWidth * 0.64
    doc.setFont('Commissioner', 'semibold')
    doc.setFontSize(6)
    doc.setTextColor(74, 85, 104)
    doc.text('OFFER STATUS', detailsX, y + 6)
    doc.text('RESPONSE DEADLINE', pageWidth - marginX - 38, y + 6)
    doc.setFont('Commissioner', 'normal')
    doc.setFontSize(7)
    doc.setTextColor(21, 107, 69)
    doc.text(application.stage, detailsX, y + 11)
    doc.setTextColor(26, 32, 44)
    doc.text(application.offerExpiresOn || 'Not specified', pageWidth - marginX, y + 11, { align: 'right' })
    if (conditionLines.length) {
      doc.setFontSize(6.5)
      doc.setTextColor(74, 85, 104)
      doc.text(conditionLines, detailsX, y + 16)
    }
    y += boxHeight + 4
  }

  const drawTable = (
    headers: string[],
    rows: string[][],
    widths: number[],
    tableX = marginX,
    tableWidth = contentWidth,
  ) => {
    const rowPadding = 2
    const lineHeight = 3.8
    const headerHeight = 8
    const tableWidths = widths.map((width) => tableWidth * width)
    const drawHeader = () => {
      doc.setFillColor(19, 41, 75)
      doc.setDrawColor(184, 196, 212)
      doc.rect(tableX, y, tableWidth, headerHeight, 'FD')
      doc.setFont('Commissioner', 'semibold')
      doc.setFontSize(6.2)
      doc.setTextColor(255, 255, 255)
      let x = tableX
      headers.forEach((header, index) => {
        const lines = doc.splitTextToSize(header, tableWidths[index] - rowPadding * 2) as string[]
        doc.text(lines, x + rowPadding, y + 3.2)
        x += tableWidths[index]
      })
      y += headerHeight
      doc.setFont('Commissioner', 'normal')
      doc.setFontSize(7)
      doc.setTextColor(26, 32, 44)
    }

    ensureSpace(headerHeight + 8)
    drawHeader()
    rows.forEach((row, rowIndex) => {
      doc.setFont('Commissioner', 'normal')
      doc.setFontSize(7)
      const wrapped = row.map((value, index) =>
        doc.splitTextToSize(value?.trim() || 'N/A', tableWidths[index] - rowPadding * 2) as string[])
      const rowHeight = Math.max(7, Math.max(...wrapped.map((lines) => lines.length)) * lineHeight + rowPadding * 2)
      if (y + rowHeight > pageHeight - 20) {
        doc.addPage()
        pageNumber += 1
        drawRepeatHeader()
        drawHeader()
      }
      if (rowIndex % 2 === 0) doc.setFillColor(247, 249, 252)
      else doc.setFillColor(255, 255, 255)
      doc.rect(tableX, y, tableWidth, rowHeight, 'F')
      doc.setDrawColor(220, 227, 236)
      doc.rect(tableX, y, tableWidth, rowHeight)
      let x = tableX
      wrapped.forEach((lines, index) => {
        const cellValue = row[index]?.trim()
        if (cellValue && headers[index] === 'Requirement' && ['Required', 'Optional'].includes(cellValue)) {
          const required = cellValue === 'Required'
          doc.setFont('Commissioner', 'semibold')
          doc.setFontSize(6)
          doc.setTextColor(...(required ? [19, 41, 75] as [number, number, number] : [113, 128, 150] as [number, number, number]))
          doc.setFillColor(...(required ? [237, 242, 248] as [number, number, number] : [241, 245, 249] as [number, number, number]))
          const badgeWidth = doc.getTextWidth(cellValue) + 4
          doc.roundedRect(x + rowPadding, y + 1.2, badgeWidth, 4.6, 0.8, 0.8, 'F')
          doc.text(cellValue, x + rowPadding + 2, y + 4.5)
        } else if (cellValue && headers[index] === 'Verification' && ['Verified', 'Received', 'Missing'].includes(cellValue)) {
          const verified = cellValue === 'Verified'
          doc.setFont('Commissioner', 'semibold')
          doc.setFontSize(6)
          doc.setTextColor(...(verified ? [21, 107, 69] as [number, number, number] : [154, 123, 62] as [number, number, number]))
          doc.setFillColor(...(verified ? [234, 246, 240] as [number, number, number] : [247, 243, 234] as [number, number, number]))
          const badgeWidth = doc.getTextWidth(cellValue) + 4
          doc.roundedRect(x + rowPadding, y + 1.2, badgeWidth, 4.6, 0.8, 0.8, 'F')
          doc.text(cellValue, x + rowPadding + 2, y + 4.5)
        } else {
          doc.setFont('Commissioner', 'normal')
          doc.setFontSize(7)
          doc.setTextColor(26, 32, 44)
          doc.text(lines, x + rowPadding, y + rowPadding + 2.8)
        }
        x += tableWidths[index]
        if (index < wrapped.length - 1) doc.line(x, y, x, y + rowHeight)
      })
      y += rowHeight
    })
    y += 3
  }

  const educationLevelForQualification = (qualification: string): 'UCE' | 'UACE' | undefined => {
    const normalized = qualification.toUpperCase().replace(/[^A-Z0-9]/g, '')
    if (normalized.includes('UACE') || normalized.includes('ALEVEL') || normalized.includes('ADVANCED')) return 'UACE'
    if (normalized.includes('UCE') || normalized.includes('OLEVEL') || normalized.includes('ORDINARY')
      || normalized.includes('UGANDACERTIFICATEOFEDUCATION')) return 'UCE'
    return undefined
  }

  const drawEducationLevel = (title: string, records: PdfEducationRecord[], twoColumns = false) => {
    const subjectCount = records.reduce((total, record) => total + record.academicResults.length, 0)
    drawSectionTitle(title, subjectCount ? `${subjectCount} subject${subjectCount === 1 ? '' : 's'} recorded` : 'No subjects recorded')
    const tableRecords: PdfEducationRecord[] = records.length ? records : [{
      schoolName: '',
      completionYear: '',
      indexNumber: '',
      academicResults: [],
    }]
    tableRecords.forEach((record, index) => {
      if (tableRecords.length > 1) drawSectionTitle(`Record ${index + 1}`)
      drawGrid([
        { label: 'School / Institution', value: record.schoolName, span: 2 },
        { label: 'Completion Year', value: record.completionYear },
        { label: 'UNEB Index Number', value: record.indexNumber },
      ], 4, 'gold')
      const subjectRows = record.academicResults.map((result) => [
        result.subject, result.grade, result.examinationBody || 'N/A',
      ])
      if (twoColumns && subjectRows.length > 5) {
        const midpoint = Math.ceil(subjectRows.length / 2)
        const estimatedHeight = 8 + midpoint * 8 + 3
        if (y + estimatedHeight <= pageHeight - 20) {
          const leftRows = subjectRows.slice(0, midpoint)
          const rightRows = subjectRows.slice(midpoint)
          const halfWidth = (contentWidth - 4) / 2
          const tableY = y
          drawTable(['Subject', 'Grade', 'Body'], leftRows, [0.62, 0.17, 0.21], marginX, halfWidth)
          const leftEnd = y
          y = tableY
          drawTable(['Subject', 'Grade', 'Body'], rightRows, [0.62, 0.17, 0.21], marginX + halfWidth + 4, halfWidth)
          y = Math.max(leftEnd, y)
        } else {
          drawTable(['Subject', 'Grade', 'Examination body'], subjectRows, [0.46, 0.18, 0.36])
        }
      } else {
        drawTable(
          ['Subject', 'Grade', 'Examination body'],
          subjectRows.length ? subjectRows : [['No subjects recorded', 'N/A', 'N/A']],
          [0.46, 0.18, 0.36],
        )
      }
    })
  }

  // Header
  doc.setFillColor(19, 41, 75)
  doc.rect(0, 0, pageWidth * 0.78, 5, 'F')
  doc.setFillColor(154, 123, 62)
  doc.rect(pageWidth * 0.78, 0, pageWidth * 0.22, 5, 'F')
  const brandX = marginX + 19
  if (cachedLogo?.startsWith('data:image/')) {
    try {
      const fmt = cachedLogo.startsWith('data:image/jpeg') ? 'JPEG' : 'PNG'
      doc.addImage(cachedLogo, fmt, marginX, 11, 15, 15)
    } catch { /* ignore invalid image */ }
  } else {
    const monogram = instName.split(/\s+/).filter(Boolean).slice(0, 3).map((word) => word[0]).join('').toUpperCase()
    doc.setFillColor(19, 41, 75)
    doc.roundedRect(marginX, 11, 15, 15, 2, 2, 'F')
    doc.setDrawColor(154, 123, 62)
    doc.roundedRect(marginX + 1, 12, 13, 13, 1.5, 1.5, 'S')
    doc.setFont('Crimson Pro', 'bold')
    doc.setFontSize(8)
    doc.setTextColor(255, 255, 255)
    doc.text(monogram, marginX + 7.5, 20.2, { align: 'center' })
  }
  doc.setFont('Crimson Pro', 'bold')
  doc.setFontSize(12)
  doc.setTextColor(19, 41, 75)
  const brandLines = doc.splitTextToSize(instName.toUpperCase(), 91) as string[]
  doc.text(brandLines, brandX, 15)
  const subtitleY = 16 + brandLines.length * 4
  doc.setFont('Commissioner', 'semibold')
  doc.setFontSize(6.5)
  doc.setTextColor(154, 123, 62)
  doc.text('OFFICE OF ADMISSIONS & ACADEMIC REGISTRY', brandX, subtitleY)
  doc.setFont('Crimson Pro', 'italic')
  doc.setFontSize(9)
  doc.setTextColor(74, 85, 104)
  doc.text('Official Application Summary', brandX, subtitleY + 4.5)
  const reference = maskDatabaseId(application.id)
  const referenceWidth = 71
  const referenceX = pageWidth - marginX - referenceWidth
  doc.setFillColor(247, 249, 252)
  doc.setDrawColor(184, 196, 212)
  doc.roundedRect(referenceX, 10, referenceWidth, 8, 1, 1, 'FD')
  doc.setFont('Source Code Pro', 'semibold')
  doc.setFontSize(7)
  doc.setTextColor(19, 41, 75)
  doc.text(`REF: ${reference}`, referenceX + 3, 15.3)
  const positiveStage = ['Approved', 'Offer issued', 'Accepted', 'Enrolled'].includes(application.stage)
  const statusFill: [number, number, number] = positiveStage ? [234, 246, 240]
    : ['Rejected', 'Declined'].includes(application.stage) ? [254, 242, 242] : [247, 243, 234]
  const statusBorder: [number, number, number] = positiveStage ? [183, 225, 203]
    : ['Rejected', 'Declined'].includes(application.stage) ? [254, 202, 202] : [230, 220, 198]
  const statusText: [number, number, number] = positiveStage ? [21, 107, 69]
    : ['Rejected', 'Declined'].includes(application.stage) ? [185, 28, 28] : [154, 123, 62]
  doc.setFillColor(...statusFill)
  doc.setDrawColor(...statusBorder)
  doc.roundedRect(referenceX, 20, referenceWidth, 7, 3, 3, 'FD')
  doc.setFont('Commissioner', 'semibold')
  doc.setFontSize(6.5)
  doc.setTextColor(...statusText)
  doc.text(`STAGE: ${application.stage.toUpperCase()}`, referenceX + 3, 24.6)
  doc.setFont('Commissioner', 'normal')
  doc.setFontSize(6.5)
  doc.setTextColor(113, 128, 150)
  doc.text(`Submitted: ${application.createdAt ? new Date(application.createdAt).toLocaleString() : 'Recorded'}`, pageWidth - marginX, 31, { align: 'right' })
  doc.text(`Generated: ${new Date().toLocaleString()}`, pageWidth - marginX, 35, { align: 'right' })
  doc.setDrawColor(19, 41, 75)
  doc.setLineWidth(0.6)
  doc.line(marginX, 40, pageWidth - marginX, 40)
  y = 45

  drawSectionTitle('1. Applicant Personal Details')
  drawGrid([
    { label: 'Full Name', value: application.name, span: 2 },
    { label: 'Date of Birth', value: application.dateOfBirth || '' },
    { label: 'Gender', value: application.gender || '' },
    { label: 'Email Address', value: application.email, span: 2 },
    { label: 'Phone Number', value: application.phone },
    { label: 'Nationality', value: application.nationality || '' },
    { label: 'District / Location', value: [application.district, application.location || application.address].filter(Boolean).join(' · '), span: 2 },
    { label: 'Disability / Accessibility Support', value: application.hasDisability === true ? application.disabilityDetails ? `Yes · ${application.disabilityDetails}` : 'Yes' : application.hasDisability === false ? 'No' : 'Not provided', span: 2 },
  ])

  drawSectionTitle('2. Programme Choices & Intake')
  if (application.programmeChoices && application.programmeChoices.length > 0) {
    drawTable(
      ['Priority', 'Programme', 'Code', 'Faculty', 'Duration', 'Intake', 'Mode'],
      application.programmeChoices.map((choice) => [
        String(choice.priority), choice.name, choice.code, choice.faculty || 'N/A',
        choice.durationYears ? `${choice.durationYears} ${choice.durationYears === 1 ? 'year' : 'years'}` : 'N/A',
        application.intake, application.studyMode || 'N/A',
      ]),
      [0.08, 0.25, 0.11, 0.19, 0.12, 0.13, 0.12],
    )
  } else {
    drawTable(
      ['Priority', 'Programme', 'Code', 'Faculty', 'Duration', 'Intake', 'Mode'],
      [[
        '1', application.programme || 'N/A', 'N/A', 'N/A', 'N/A',
        application.intake, application.studyMode || 'N/A',
      ]],
      [0.08, 0.25, 0.11, 0.19, 0.12, 0.13, 0.12],
    )
  }
  drawOfferedProgramme()

  drawSectionTitle('3. Next of Kin / Emergency Contact')
  const kinName = [application.nextOfKin?.firstName, application.nextOfKin?.middleName, application.nextOfKin?.lastName].filter(Boolean).join(' ')
  drawGrid([
    { label: 'Full Name', value: kinName },
    { label: 'Relationship', value: application.nextOfKin?.relationship || '' },
    { label: 'Phone Number', value: application.nextOfKin?.phone || '' },
    { label: 'Email Address', value: application.nextOfKin?.email || '' },
  ])

  const oLevelRecords: PdfEducationRecord[] = []
  const aLevelRecords: PdfEducationRecord[] = []
  const otherEducation = application.educationRecords?.length ? [] : (application.previousEducation ?? [])
    .filter((record) => educationLevelForQualification(record.qualification) === undefined)
  let unassignedResults: AcademicResult[] = []

  if (application.educationRecords?.length) {
    application.educationRecords.forEach((record) => {
      const pdfRecord: PdfEducationRecord = {
        schoolName: record.schoolName,
        completionYear: String(record.completionYear),
        indexNumber: [record.centreNumber, record.candidateNumber].filter(Boolean).join('/'),
        academicResults: record.academicResults.map((result) => ({
          ...result,
          subject: result.subject === otherSubjectOption ? result.subjectOther || result.subject : result.subject,
        })),
      }
      if (record.level === 'UCE') oLevelRecords.push(pdfRecord)
      else aLevelRecords.push(pdfRecord)
    })
  } else {
    const previousEducation = application.previousEducation ?? []
    const recognizedEducation: Array<{
      education: NonNullable<Application['previousEducation']>[number]
      level: 'UCE' | 'UACE'
    }> = []
    previousEducation.forEach((education) => {
      const level = educationLevelForQualification(education.qualification)
      if (level) recognizedEducation.push({ education, level })
    })
    const academicResults = application.academicResults ?? []
    const hasLevelTaggedResults = academicResults.some((result) => result.level === 'UCE' || result.level === 'UACE')
    const resultsByLevel = {
      UCE: academicResults.filter((result) => result.level === 'UCE'),
      UACE: academicResults.filter((result) => result.level === 'UACE'),
    }

    for (const level of ['UCE', 'UACE'] as const) {
      const matchingEducation = recognizedEducation.filter((record) => record.level === level)
      const results = hasLevelTaggedResults
        ? resultsByLevel[level]
        : recognizedEducation.length === 1 && matchingEducation.length === 1 ? academicResults : []
      const records = matchingEducation.map(({ education }, index): PdfEducationRecord => ({
        schoolName: education.institution,
        completionYear: education.completionYear,
        indexNumber: '',
        academicResults: index === 0 ? results.map((result) => ({
          subject: result.subject === otherSubjectOption ? result.subjectOther || result.subject : result.subject,
          grade: result.grade,
          examinationBody: result.examinationBody,
        })) : [],
      }))
      if (!records.length && results.length) {
        records.push({
          schoolName: '',
          completionYear: '',
          indexNumber: '',
          academicResults: results.map((result) => ({
            subject: result.subject === otherSubjectOption ? result.subjectOther || result.subject : result.subject,
            grade: result.grade,
            examinationBody: result.examinationBody,
          })),
        })
      }
      if (level === 'UCE') oLevelRecords.push(...records)
      else aLevelRecords.push(...records)
    }
    unassignedResults = hasLevelTaggedResults
      ? academicResults.filter((result) => result.level !== 'UCE' && result.level !== 'UACE')
      : recognizedEducation.length === 1 ? [] : academicResults
  }

  drawEducationLevel('4. O-Level Education (UCE)', oLevelRecords, true)
  if (pageNumber === 1) {
    doc.addPage()
    pageNumber += 1
    drawRepeatHeader()
  }
  drawEducationLevel('5. A-Level Education (UACE)', aLevelRecords)
  if (otherEducation.length || unassignedResults.length) {
    drawSectionTitle('Other Previous Education & Unassigned Results')
    if (otherEducation.length) {
      drawTable(
        ['Qualification', 'Institution', 'Completion year'],
        otherEducation.map((education) => [
          education.qualification || 'N/A', education.institution || 'N/A',
          education.completionYear || 'N/A',
        ]),
        [0.28, 0.52, 0.2],
      )
    }
    if (unassignedResults.length) {
      drawTable(
        ['Subject', 'Grade', 'Examination body'],
        unassignedResults.map((result) => [
          result.subject === otherSubjectOption ? result.subjectOther || result.subject : result.subject,
          result.grade, result.examinationBody || 'N/A',
        ]),
        [0.46, 0.18, 0.36],
      )
    }
  }

  const qualificationDetails = [
    { label: 'Admission Route', value: application.admissionRoute || '' },
    { label: 'Diploma Qualification', value: [application.diplomaTitle, application.diplomaInstitution, application.diplomaClassification, application.diplomaCompletionYear].filter(Boolean).join(' · ') },
    { label: 'Higher Education Certificate', value: [application.hecTitle, application.hecInstitution, application.hecClassification, application.hecCompletionYear].filter(Boolean).join(' · ') },
    { label: 'Mature Entry', value: [application.matureExamBody, application.matureExamYear, application.matureExamScore != null ? `Score ${application.matureExamScore}` : '', application.maturePassMark != null ? `Pass mark ${application.maturePassMark}` : ''].filter(Boolean).join(' · ') },
    { label: 'International Qualification', value: [application.intlQualificationName, application.intlQualificationSystem, application.intlCountry, application.intlAwardingBody, application.intlExaminationYear].filter(Boolean).join(' · ') },
    { label: 'Degree Qualification', value: [application.degreeTitle, application.degreeField, application.degreeUniversity, application.degreeClassification, application.degreeGraduationYear].filter(Boolean).join(' · ') },
    { label: 'Master’s Qualification', value: [application.mastersDegreeTitle, application.mastersField, application.mastersUniversity, application.mastersClassification, application.mastersGraduationYear, application.mastersCgpa != null ? `CGPA ${application.mastersCgpa}` : ''].filter(Boolean).join(' · ') },
    { label: 'Doctoral Research', value: [application.phdPreviousDegree, application.phdResearchTitle, application.phdResearchArea, application.phdConceptSummary].filter(Boolean).join(' · ') },
  ].filter((detail) => Boolean(detail.value))
  if (qualificationDetails.length) {
    drawSectionTitle('Additional Qualification Details')
    drawGrid(qualificationDetails.map((detail) => ({ ...detail, span: 2 })))
  }

  const verifiedDocumentCount = application.documents.filter((item) => item.status === 'Verified').length
  drawSectionTitle(
    '6. Supporting Documents Checklist',
    `${verifiedDocumentCount} of ${application.documents.length} verified`,
  )
  drawTable(
    ['Document type', 'Requirement', 'Submitted file', 'Verification'],
    application.documents.length ? application.documents.map((item) => [
      item.name,
      item.required ? 'Required' : 'Optional',
      item.fileName || 'Not submitted',
      item.status,
    ]) : [['No document requirements recorded', 'N/A', 'N/A', 'N/A']],
    [0.3, 0.2, 0.29, 0.21],
  )

  drawSectionTitle('7. Declaration & Official Verification')
  const declaration = `I certify that all information provided in application ${reference} to ${instName} is accurate and complete. This form is permanently stored in the institution's admissions registry and may be regenerated at any time.`
  doc.setFont('Crimson Pro', 'normal')
  doc.setFontSize(8.5)
  const declLines = doc.splitTextToSize(declaration, contentWidth - 12) as string[]
  const declarationHeight = Math.max(43, 40 + declLines.length * 4.2)
  ensureSpace(declarationHeight + 17)
  doc.setFillColor(255, 255, 255)
  doc.setDrawColor(184, 196, 212)
  doc.roundedRect(marginX, y, contentWidth, declarationHeight, 1.5, 1.5, 'FD')
  doc.setFillColor(247, 249, 252)
  doc.roundedRect(marginX + 4, y + 4, contentWidth - 8, 14 + declLines.length * 4.2, 1, 1, 'F')
  doc.setFillColor(19, 41, 75)
  doc.rect(marginX + 4, y + 4, 1.3, 14 + declLines.length * 4.2, 'F')
  doc.setFont('Crimson Pro', 'normal')
  doc.setFontSize(8.5)
  doc.setTextColor(26, 32, 44)
  doc.text(declLines, marginX + 8, y + 12)
  const signatureY = y + 25 + declLines.length * 4.2
  const signatureWidth = (contentWidth - 47) / 2
  const firstSignatureX = marginX + 4
  const secondSignatureX = firstSignatureX + signatureWidth + 8
  const stampX = marginX + contentWidth - 29
  ;[firstSignatureX, secondSignatureX].forEach((signatureX) => {
    doc.setDrawColor(74, 85, 104)
    doc.line(signatureX, signatureY + 7, signatureX + signatureWidth, signatureY + 7)
  })
  doc.setFont('Commissioner', 'normal')
  doc.setFontSize(6.5)
  doc.setTextColor(74, 85, 104)
  doc.text('Applicant Signature', firstSignatureX, signatureY + 11)
  doc.text('Date: _____________', firstSignatureX + signatureWidth - 26, signatureY + 11)
  doc.text('Admissions Officer', secondSignatureX, signatureY + 11)
  doc.text('Date: _____________', secondSignatureX + signatureWidth - 26, signatureY + 11)
  doc.setDrawColor(184, 196, 212)
  doc.setLineDashPattern([1, 1], 0)
  doc.roundedRect(stampX, y + 20, 25, 19, 1, 1, 'S')
  doc.setLineDashPattern([], 0)
  doc.setFont('Commissioner', 'bold')
  doc.setFontSize(5.5)
  doc.setTextColor(113, 128, 150)
  doc.text(['OFFICIAL', 'ADMISSIONS', 'STAMP'], stampX + 12.5, y + 27, { align: 'center' })
  y += declarationHeight + 4
  doc.setFillColor(247, 249, 252)
  doc.setDrawColor(220, 227, 236)
  doc.roundedRect(marginX, y, contentWidth, 10, 1, 1, 'FD')
  doc.setFont('Commissioner', 'normal')
  doc.setFontSize(6.5)
  doc.setTextColor(74, 85, 104)
  doc.text(`Registry Record: Permanently archived under Reference ${reference}`, marginX + 3, y + 6)
  doc.setTextColor(19, 41, 75)
  doc.text(`Office of Admissions · ${instName}`, pageWidth - marginX - 3, y + 6, { align: 'right' })
  y += 10

  // Page footer on every page
  const pageCount = doc.getNumberOfPages()
  for (let i = 1; i <= pageCount; i++) {
    doc.setPage(i)
    doc.setDrawColor(220, 227, 236)
    doc.line(marginX, pageHeight - 14, pageWidth - marginX, pageHeight - 14)
    doc.setFont('Commissioner', 'normal')
    doc.setFontSize(6.5)
    doc.setTextColor(113, 128, 150)
    doc.text(`${instName} · Official Application Summary (${reference})`, marginX, pageHeight - 9)
    doc.setFont('Source Code Pro', 'semibold')
    doc.setTextColor(19, 41, 75)
    doc.text(`Page ${i} of ${pageCount}`, pageWidth - marginX, pageHeight - 9, { align: 'right' })
  }

  return doc
}

function printApplicationSummaryPdf(pdf: jsPDF, applicantName: string) {
  const fileUrl = URL.createObjectURL(pdf.output('blob'))
  const frame = document.createElement('iframe')
  frame.title = `Print application summary for ${applicantName}`
  frame.setAttribute('aria-hidden', 'true')
  frame.style.cssText = 'position:fixed;left:-10000px;top:0;width:1px;height:1px;border:0;opacity:0'
  frame.addEventListener('load', () => {
    window.setTimeout(() => {
      frame.contentWindow?.focus()
      frame.contentWindow?.print()
    }, 250)
  }, { once: true })
  frame.src = fileUrl
  document.body.appendChild(frame)
  window.setTimeout(() => {
    frame.remove()
    URL.revokeObjectURL(fileUrl)
  }, 120_000)
}

export function AdmissionsOverview() {
  const { can } = useAppContext()
  const navigate = useNavigate()
  const [activeTab, setActiveTab] = useState<'overview' | 'analytics'>('overview')
  const [summary, setSummary] = useState<ApiAdmissionsSummary | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const [reloadKey, setReloadKey] = useState(0)
  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.summary().then((result) => {
      if (active) setSummary(result)
    }).catch((requestError: unknown) => {
      if (active) setError(requestError instanceof Error ? requestError.message : 'Admissions summary could not be loaded.')
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [reloadKey])
  if (!can('admissions.view')) return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to admissions operations.</p></Card>
  if (loading) return <OverviewSkeleton label="Loading admissions overview" />
  if (error) return <ErrorState title="Admissions data unavailable" description={error}
    onRetry={() => setReloadKey((key) => key + 1)} />
  const count = (...stages: string[]) => summary?.stages.filter((item) => stages.includes(item.stage)).reduce((total, item) => total + item.count, 0) ?? 0
  const active = summary ? summary.totalApplications - count('ENROLLED', 'DECLINED', 'REJECTED') : 0
  const enrollmentConversion = summary && summary.totalApplications > 0
    ? `${Math.round(count('ENROLLED') / summary.totalApplications * 100)}%`
    : '—'
  const steps = [
    { title: 'Apply online', detail: 'Applicant submits programme and contact details.', href: '/admissions/online-application', icon: Plus },
    { title: 'Review & verify', detail: 'Screen applications and verify supporting documents.', href: '/admissions/applicant-review', icon: ClipboardCheck },
    { title: 'Offer & accept', detail: 'Issue a decision and capture the applicant response.', href: '/admissions/offers-decisions', icon: BadgeCheck },
    { title: 'Matriculate', detail: 'Complete clearance and create the student record.', href: '/admissions/matriculation', icon: GraduationCap },
  ]

  return <>
    <div className="student-learning-tabs admissions-overview-tabs" role="tablist" aria-label="Admissions overview sections">
      <button type="button" role="tab" id="admissions-overview-tab" aria-controls="admissions-overview-panel" aria-selected={activeTab === 'overview'} className={activeTab === 'overview' ? 'active' : ''} onClick={() => setActiveTab('overview')}><UsersRound size={15} />Overview</button>
      <button type="button" role="tab" id="admissions-analytics-tab" aria-controls="admissions-analytics-panel" aria-selected={activeTab === 'analytics'} className={activeTab === 'analytics' ? 'active' : ''} onClick={() => setActiveTab('analytics')}><Filter size={15} />Admissions analytics</button>
    </div>
    {activeTab === 'overview' ? <div id="admissions-overview-panel" role="tabpanel" aria-labelledby="admissions-overview-tab" className="admissions-overview-panel">
    <section className="stats-grid module-kpi-strip" aria-label="Admissions pipeline summary">
      <KpiCard label="Applications" value={summary ? `${summary.totalApplications}` : '—'} detail="Live admissions records" tone="blue" icon={UsersRound} />
      <KpiCard label="In review" value={`${count('SUBMITTED', 'SCREENING', 'FACULTY_REVIEW', 'DOCUMENTS_PENDING')}`} detail="Screening, faculty, or documents" tone="amber" icon={ClipboardCheck} />
      <KpiCard label="Approved & offered" value={`${count('APPROVED', 'OFFER_ISSUED', 'ACCEPTED')}`} detail="Ready for offer or matriculation" tone="teal" icon={BadgeCheck} />
      <KpiCard label="Enrolled" value={`${count('ENROLLED')}`} detail="Converted to student records" tone="purple" icon={GraduationCap} />
      <KpiCard label="Application-to-enrolment conversion" value={enrollmentConversion} detail="Enrolled applications ÷ all applications" tone="blue" icon={GraduationCap} />
    </section>
    <Card className="admissions-flow-card">
      <div className="table-card-head"><div><h4>Application-to-student workflow</h4><p>Each step updates the same application record through to the student directory.</p></div><Badge tone="success">Connected to admissions API</Badge></div>
      <div className="admissions-flow-grid">{steps.map(({ title, detail, href, icon: Icon }, index) => <button type="button" className="admissions-flow-step" key={href} onClick={() => navigate(href)}><span className="admissions-flow-icon"><Icon size={17} /></span><span className="admissions-flow-copy"><small>STEP {index + 1}</small><strong>{title}</strong><span>{detail}</span></span></button>)}</div>
      <div className="admissions-flow-note"><ShieldCheck size={15} /><span>Applications, decisions, verification history, and matriculation are stored by the backend. Applicant document access uses a private, unguessable access token.</span></div>
    </Card>
    <Card className="module-table-card">
      <div className="table-card-head"><div><h4>Applications by intake</h4><p>Current application volume grouped by recorded intake.</p></div></div>
      {summary?.intakes.length ? <div className="table-responsive"><table className="data-table">
        <thead><tr><th>Intake</th><th>Applications</th></tr></thead>
        <tbody>{summary.intakes.slice().sort((left, right) => right.count - left.count).map((intake) =>
          <tr key={intake.intake}><td>{intake.intake}</td><td>{intake.count}</td></tr>)}</tbody>
      </table></div> : <p>No intake application records are available.</p>}
    </Card>
    <section className="admissions-shortcuts">
      <div className="academic-area-heading"><h2>Admissions work areas</h2><span>{active} active applications</span></div>
      <div className="academic-area-grid">{[
        ['Application pipeline', '/admissions/application-pipeline', ClipboardCheck],
        ['Applicant review', '/admissions/applicant-review', UserRound],
        ['Document verification', '/admissions/document-verification', FileText],
        ['Offers & decisions', '/admissions/offers-decisions', BadgeCheck],
        ['Enrollment & matriculation', '/admissions/matriculation', GraduationCap],
        ['Online application portal', '/admissions/online-application', Plus],
        ['Intake planning', '/admissions/intake-planning', CalendarDays],
        ['Reports & trends', '/admissions/reports', Filter],
      ].map(([label, href, Icon]) => {
        const AreaIcon = Icon as typeof ClipboardCheck
        return <button type="button" className="academic-area-link admissions-shortcut" key={href as string} onClick={() => navigate(href as string)}><span className="academic-area-icon"><AreaIcon size={17} /></span><span className="academic-area-copy"><strong>{label as string}</strong><small>Open this workflow</small></span></button>
      })}</div>
    </section>
    </div> : <section id="admissions-analytics-panel" role="tabpanel" aria-labelledby="admissions-analytics-tab" className="admissions-analytics-panel">
      <ModuleAnalyticsPanel reportType="ADMISSIONS" requiredPermission="admissions.view" />
    </section>}
  </>
}

export function AdmissionsWorkflowPage({ path }: { path: string }) {
  const headerActionSlot = useContext(PageHeaderActionsContext)
  const { can } = useAppContext()
  const location = useLocation()
  const navigate = useNavigate()
  const [applications, setApplications] = useState<Application[]>([])
  const [search, setSearch] = useState(() => new URLSearchParams(location.search).get('search') ?? '')
  const [searchTerm, setSearchTerm] = useState(() => new URLSearchParams(location.search).get('search') ?? '')
  const [stageFilter, setStageFilter] = useState<ApplicationStage | 'All'>('All')
  const [intakeFilter, setIntakeFilter] = useState('All')
  const [programmeFilter, setProgrammeFilter] = useState('All')
  const [clearanceFilter, setClearanceFilter] = useState<'All' | 'READY' | 'PENDING' | 'ENROLLED'>('All')
  const [selected, setSelected] = useState<Application | null>(null)
  const [selectedApplicationIds, setSelectedApplicationIds] = useState<string[]>([])
  const [bulkReviewStage, setBulkReviewStage] = useState<ApplicationStage>('Faculty review')
  const [bulkReviewing, setBulkReviewing] = useState(false)
  const [batchOfferModalOpen, setBatchOfferModalOpen] = useState(false)
  const [importModalOpen, setImportModalOpen] = useState(false)
  const [documentsOpen, setDocumentsOpen] = useState<Application | null>(null)
  const [loading, setLoading] = useState(true)
  const [exporting, setExporting] = useState(false)
  const [loadError, setLoadError] = useState('')
  const [cursorStack, setCursorStack] = useState<Array<string | null>>([null])
  const page = cursorStack.length - 1
  const [nextCursor, setNextCursor] = useState<string | null>(null)
  const setPage = (nextPage: number) => {
    setCursorStack((current) => current.slice(0, nextPage + 1))
    setNextCursor(null)
  }
  const [pageSize, setPageSize] = useState(50)
  const [sortKey, setSortKey] = useState<ApplicationSortKey>('name')
  const [sortDirection, setSortDirection] = useState<TableSortDirection>('ascending')
  const [reloadKey, setReloadKey] = useState(0)
  const [kpiFilter, setKpiFilter] = useState<'all' | 'needs-action' | 'documents-verified' | 'enrolled' | null>(null)
  const [editDrawerOpen, setEditDrawerOpen] = useState<Application | null>(null)
  const [catalogProgrammes, setCatalogProgrammes] = useState<ApiProgramme[]>([])
  const [catalogIntakes, setCatalogIntakes] = useState<ApiIntake[]>([])
  const [catalogError, setCatalogError] = useState('')
  const [catalogReloadKey, setCatalogReloadKey] = useState(0)
  const isPipeline = path === '/admissions/application-pipeline'

  useEffect(() => {
    const urlSearch = new URLSearchParams(location.search).get('search') ?? ''
    setSearch(urlSearch)
    setSearchTerm(urlSearch)
    setPage(0)
  }, [location.search])

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setPage(0)
      setSearchTerm(search.trim())
    }, 250)
    return () => window.clearTimeout(timer)
  }, [search])

  useEffect(() => {
    setSelectedApplicationIds([])
  }, [clearanceFilter, intakeFilter, page, pageSize, path, programmeFilter, search, stageFilter])

  useEffect(() => {
    setStageFilter('All')
    setClearanceFilter('All')
    setPage(0)
  }, [path])

  useEffect(() => {
    let active = true
    setLoading(true)
    setLoadError('')
    const queue = path === '/admissions/applicant-review' ? 'REVIEW'
      : path === '/admissions/document-verification' ? 'DOCUMENTS'
        : path === '/admissions/offers-decisions' ? 'OFFERS'
          : path === '/admissions/matriculation' ? 'MATRICULATION' : undefined
    const programmeId = catalogProgrammes.find((programme) => programme.name === programmeFilter)?.id
    admissionsApi.searchApplicationsCursor(searchTerm, pageSize, cursorStack[page] ?? null, {
      stage: stageFilter !== 'All' ? stageToApi[stageFilter] : undefined,
      intake: intakeFilter !== 'All' ? intakeFilter : undefined,
      programmeId: programmeFilter !== 'All' ? programmeId : undefined,
      queue,
    }).then((response) => {
      if (!active) return
      setApplications(response.content.map(applicationFromApi))
      setNextCursor(response.nextCursor)
    }).catch((error: unknown) => {
      if (!active) return
      setLoadError(error instanceof Error ? error.message : 'Admissions applications could not be loaded.')
      setApplications([])
      setNextCursor(null)
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [catalogProgrammes, cursorStack, intakeFilter, page, pageSize, path, programmeFilter, reloadKey, searchTerm, stageFilter])

  useEffect(() => {
    setCatalogError('')
    admissionsApi.catalog().then(({ programmes, intakes }) => {
      setCatalogProgrammes(programmes)
      setCatalogIntakes(intakes)
    }).catch((error: unknown) => {
      setCatalogProgrammes([])
      setCatalogIntakes([])
      setCatalogError(error instanceof Error ? error.message : 'Programme and intake filters could not be loaded.')
    })
  }, [catalogReloadKey])

  if (!can('admissions.view')) return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to admissions operations.</p></Card>

  const headings: Record<string, { title: string; intro: string }> = {
    '/admissions/application-pipeline': { title: 'Application pipeline', intro: 'Track each applicant from submission through admission decision.' },
    '/admissions/applicant-review': { title: 'Applicant review', intro: 'Screen applicants and advance suitable candidates for faculty review.' },
    '/admissions/document-verification': { title: 'Document verification', intro: 'Receive and verify applicant documents before a decision is finalized.' },
    '/admissions/offers-decisions': { title: 'Offers & decisions', intro: 'Issue offers, record responses, manage waitlists, and close decisions.' },
    '/admissions/matriculation': { title: 'Enrollment & matriculation', intro: 'Complete identity and fee clearance, then create the student record.' },
  }
  const heading = headings[path] ?? headings['/admissions/application-pipeline']
  const queueStages: Record<string, ApplicationStage[]> = {
    '/admissions/application-pipeline': ['Pending payment', 'Submitted', 'Screening', 'Faculty review', 'Approved', 'Documents pending', 'Offer issued', 'Accepted', 'Waitlisted', 'Declined', 'Rejected', 'Enrolled'],
    '/admissions/applicant-review': ['Submitted', 'Screening', 'Faculty review'],
    '/admissions/document-verification': ['Submitted', 'Screening', 'Faculty review', 'Documents pending', 'Approved'],
    '/admissions/offers-decisions': ['Approved', 'Offer issued', 'Accepted', 'Waitlisted', 'Declined'],
    '/admissions/matriculation': ['Accepted', 'Enrolled'],
  }
  const availableStages = queueStages[path] ?? queueStages['/admissions/application-pipeline']
  const intakes = [...new Set([...catalogIntakes.map((intake) => intake.name), ...applications.map((application) => application.intake)])].filter(Boolean).sort()
  const programmes = [...new Set([...catalogProgrammes.map((programme) => programme.name), ...applications.map((application) => application.programme)])].filter(Boolean).sort()
  const matchesPipelineSearch = (app: Application) => `${app.id} ${app.name} ${app.email} ${app.programme} ${app.programmeChoices?.map((choice) => choice.name).join(' ') ?? ''} ${app.stage}`.toLowerCase().includes(searchTerm.toLowerCase())
  const matchesProgrammeFilter = (app: Application) => programmeFilter === 'All'
    || app.programme === programmeFilter
    || Boolean(app.programmeChoices?.some((choice) => choice.name === programmeFilter))
  const matchesClearance = (app: Application) => {
    if (path !== '/admissions/matriculation' || clearanceFilter === 'All') return true
    if (clearanceFilter === 'ENROLLED') return app.stage === 'Enrolled' || Boolean(app.studentId)
    const ready = app.stage === 'Accepted' && Boolean(app.applicantProfileConfirmedAt) && !app.studentId && !app.duplicateFlagged
    return clearanceFilter === 'READY' ? ready : app.stage === 'Accepted' && !ready
  }
  const filtered = applications.filter((app) => {
    if (!matchesPipelineSearch(app)) return false
    if (intakeFilter !== 'All' && app.intake !== intakeFilter) return false
    if (!matchesProgrammeFilter(app)) return false
    if (stageFilter !== 'All' && app.stage !== stageFilter) return false
    if (!matchesClearance(app)) return false
    if (path === '/admissions/applicant-review') return ['Submitted', 'Screening', 'Faculty review'].includes(app.stage)
    if (path === '/admissions/document-verification') return hasOutstandingDocuments(app) || app.stage === 'Documents pending'
    if (path === '/admissions/offers-decisions') return ['Approved', 'Offer issued', 'Accepted', 'Waitlisted', 'Declined'].includes(app.stage)
      || (['Documents pending', 'Screening'].includes(app.stage) && Boolean(app.offeredProgrammeChoiceId))
    if (path === '/admissions/matriculation') return ['Accepted', 'Enrolled'].includes(app.stage)
    return true
  })
  const sortedApplications = sortTableRows(filtered, (app) => app[sortKey], sortDirection)
  const selectedApplications = sortedApplications.filter((app) => selectedApplicationIds.includes(app.id))
  const allPageApplicationsSelected = sortedApplications.length > 0
    && sortedApplications.every((app) => selectedApplicationIds.includes(app.id))
  const toggleApplicationSelection = (id: string) => setSelectedApplicationIds((current) =>
    current.includes(id) ? current.filter((selectedId) => selectedId !== id) : [...current, id])
  const togglePageSelection = () => setSelectedApplicationIds((current) => {
    const pageIds = new Set(sortedApplications.map((app) => app.id))
    return allPageApplicationsSelected
      ? current.filter((id) => !pageIds.has(id))
      : [...new Set([...current, ...pageIds])]
  })
  const handleEditSave = (updated: Application) => {
    setApplications((current) => current.map((app) => app.id === updated.id ? updated : app))
    setEditDrawerOpen(null)
  }
  const sortBy = (key: string) => {
    if (!isApplicationSortKey(key)) return
    const nextKey = key
    if (sortKey === nextKey) setSortDirection((current) => current === 'ascending' ? 'descending' : 'ascending')
    else {
      setSortKey(nextKey)
      setSortDirection('ascending')
    }
  }
  const needsAction = filtered.filter((app) => {
    if (path === '/admissions/applicant-review') return ['Submitted', 'Screening', 'Faculty review'].includes(app.stage)
    if (path === '/admissions/document-verification') return hasOutstandingDocuments(app)
    if (path === '/admissions/offers-decisions') return ['Approved', 'Offer issued', 'Waitlisted'].includes(app.stage)
      || (['Documents pending', 'Screening'].includes(app.stage) && Boolean(app.offeredProgrammeChoiceId))
    if (path === '/admissions/matriculation') return app.stage === 'Accepted' && !app.studentId && Boolean(app.applicantProfileConfirmedAt) && !app.duplicateFlagged
    return ['Submitted', 'Screening', 'Faculty review', 'Approved', 'Documents pending', 'Offer issued', 'Accepted', 'Waitlisted'].includes(app.stage)
  }).length
  const nextActionApplication = path === '/admissions/matriculation'
    ? filtered.find((app) => app.stage === 'Accepted' && !app.studentId && Boolean(app.applicantProfileConfirmedAt) && !app.duplicateFlagged)
    : path === '/admissions/offers-decisions'
      ? filtered.find((app) => ['Faculty review', 'Offer issued', 'Waitlisted'].includes(app.stage)
        || (['Documents pending', 'Screening'].includes(app.stage) && Boolean(app.offeredProgrammeChoiceId)))
      : filtered[0]

  const acceptServerApplication = (response: ApiApplication, closeDialog = true) => {
    const updated = applicationFromApi(response)
    setApplications((current) => current.map((app) => app.id === updated.id ? updated : app))
    if (closeDialog) {
      setSelected(null)
      setDocumentsOpen(null)
    } else {
      setSelected(updated)
    }
    return updated
  }
  const changeWorkflowStage = async (application: Application, stage: ApplicationStage, event: string, choiceId?: string, expiresOn?: string) => {
    const canAcceptExistingOffer = stage === 'Accepted'
      && Boolean(application.offeredProgrammeChoiceId)
      && ['Offer issued', 'Documents pending', 'Screening'].includes(application.stage)
    if (application.stage === stage || (!allowedStageChanges(application.stage).includes(stage) && !canAcceptExistingOffer)) {
      toast.error('That action is not available from the current application stage.')
      return
    }
    if (!application.recordId) return
    try {
      let response: ApiApplication
      if (stage === 'Enrolled') {
        response = await admissionsApi.matriculate(application.recordId)
      } else if (['Offer issued', 'Accepted', 'Declined'].includes(stage)
        || (stage === 'Waitlisted' && application.stage === 'Approved')
        || (stage === 'Rejected' && ['Approved', 'Waitlisted'].includes(application.stage))) {
        const defaultDeadline = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000).toISOString().slice(0, 10)
        response = await admissionsApi.offerAction(application.recordId, stageToApi[stage],
          choiceId ?? application.programmeChoices?.[0]?.id, expiresOn ?? defaultDeadline, event)
      } else {
        response = await admissionsApi.reviewApplication(application.recordId, stageToApi[stage], event)
      }
      acceptServerApplication(response)
      toast.success(event)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The application stage could not be updated.')
    }
  }
  const updateApplication = async (id: string, patch: Partial<Application>, event: string, closeDialog = true) => {
    const updatedApplication = applications.find((app) => app.id === id)
    if (!updatedApplication?.recordId) return
    try {
      let response: ApiApplication | undefined
      if (patch.identityVerified !== undefined || patch.feesCleared !== undefined) {
        response = await admissionsApi.updateClearance(updatedApplication.recordId,
          patch.identityVerified ?? updatedApplication.identityVerified,
          patch.feesCleared ?? updatedApplication.feesCleared, event)
      }
      if (patch.documents) {
        for (const document of patch.documents) {
          const previous = updatedApplication.documents.find((item) => item.id === document.id)
          if (!document.id || previous?.status === document.status) continue
          response = await admissionsApi.updateDocument(updatedApplication.recordId, document.id,
            Object.entries(documentStatusFromApi).find(([, label]) => label === document.status)?.[0] ?? 'MISSING', event)
        }
      }
      if (!response) return
      acceptServerApplication(response, closeDialog)
      toast.success(event)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The admissions update could not be saved.')
    }
  }
  const changePipelineStage = (application: Application, stage: ApplicationStage) => {
    if (application.stage === stage) return
    if (!allowedStageChanges(application.stage).includes(stage)) {
      toast.error('That stage change is not available from the current application stage.')
      return
    }
    void changeWorkflowStage(application, stage, `Stage changed from ${application.stage} to ${stage}`)
  }
  const matriculate = async (app: Application) => {
    if (!app.recordId) return
    try {
      const response = await admissionsApi.matriculate(app.recordId)
      acceptServerApplication(response)
      toast.success(`Central registration started for ${response.studentId ?? 'student'}. Registry approval is still required.`)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The applicant could not be matriculated.')
    }
  }
  const exportApplications = async (format: 'csv' | 'json', selectedOnly = false) => {
    setExporting(true)
    try {
      const selectedIds = new Set(selectedApplicationIds)
      const filters = {
        stage: stageFilter !== 'All' ? stageToApi[stageFilter] : undefined,
        intake: intakeFilter !== 'All' ? intakeFilter : undefined,
        programmeId: programmeFilter !== 'All'
          ? catalogProgrammes.find((programme) => programme.name === programmeFilter)?.id
          : undefined,
        queue: path === '/admissions/applicant-review' ? 'REVIEW'
          : path === '/admissions/document-verification' ? 'DOCUMENTS'
            : path === '/admissions/offers-decisions' ? 'OFFERS'
              : path === '/admissions/matriculation' ? 'MATRICULATION' : undefined,
      }
      let cursor: string | null = null
      let hasNext = true
      const allRecords: ApiApplication[] = []
      while (hasNext) {
        const response = await admissionsApi.searchApplicationsCursor(searchTerm, 100, cursor, filters)
        allRecords.push(...response.content)
        cursor = response.nextCursor
        hasNext = response.hasNext
      }
      const matchingApplications = allRecords.map(applicationFromApi).filter((app) => {
        if (!matchesPipelineSearch(app)) return false
        if (intakeFilter !== 'All' && app.intake !== intakeFilter) return false
        if (!matchesProgrammeFilter(app)) return false
        if (stageFilter !== 'All' && app.stage !== stageFilter) return false
        if (!matchesClearance(app)) return false
        if (path === '/admissions/applicant-review') return ['Submitted', 'Screening', 'Faculty review'].includes(app.stage)
        if (path === '/admissions/document-verification') return hasOutstandingDocuments(app) || app.stage === 'Documents pending'
        if (path === '/admissions/offers-decisions') return ['Approved', 'Offer issued', 'Accepted', 'Waitlisted', 'Declined'].includes(app.stage)
          || (['Documents pending', 'Screening'].includes(app.stage) && Boolean(app.offeredProgrammeChoiceId))
        if (path === '/admissions/matriculation') return ['Accepted', 'Enrolled'].includes(app.stage)
        return true
      })
      const exportableApplications = selectedOnly
        ? matchingApplications.filter((app) => selectedIds.has(app.id))
        : matchingApplications
      if (format === 'json') {
        const exportedApplications = exportableApplications.map((app) => ({
          reference: app.id,
          applicant: app.name,
          email: app.email,
          phone: app.phone,
          programme: app.programme,
          intake: app.intake,
          stage: app.stage,
          verifiedRequiredDocuments: app.documents.filter((document) => document.required && document.status === 'Verified').length,
          requiredDocuments: app.documents.filter((document) => document.required).length,
        }))
        const url = URL.createObjectURL(new Blob([JSON.stringify({ exportedAt: new Date().toISOString(), applications: exportedApplications }, null, 2)], { type: 'application/json' }))
        const link = document.createElement('a')
        link.href = url
        link.download = `${path.split('/').pop()}-applications.json`
        document.body.appendChild(link)
        link.click()
        link.remove()
        window.setTimeout(() => URL.revokeObjectURL(url), 0)
      } else {
        downloadCsv(`${path.split('/').pop()}-applications.csv`,
          ['Reference', 'Applicant', 'Email', 'Phone', 'Programme', 'Intake', 'Stage', 'Verified documents', 'Required documents'],
          exportableApplications.map((app) => [
            app.id, app.name, app.email, app.phone, app.programme, app.intake, app.stage,
            app.documents.filter((document) => document.required && document.status === 'Verified').length,
            app.documents.filter((document) => document.required).length,
          ]))
      }
      toast.success(`${exportableApplications.length} ${selectedOnly ? 'selected ' : 'matching '}applications exported.`)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Application export failed.')
    } finally {
      setExporting(false)
    }
  }

  const prepareStaffApplicationPdf = async (application: Application, recordDownload = true) => {
    let latest = application
    if (recordDownload && application.recordId) {
      try {
        const refreshed = await admissionsApi.recordStaffFormDownload(application.recordId)
        latest = acceptServerApplication(refreshed, false)
      } catch {
        // Fallback to currently loaded application record
      }
    }
    const inst = await admissionsApi.currentInstitution().catch(() => null)
    return { latest, pdf: await generateApplicationFormPdf(latest, inst ? {
      name: inst.name,
      address: inst.address ?? undefined,
      email: inst.email ?? undefined,
      phone: inst.phone ?? undefined,
    } : null) }
  }

  const downloadStaffApplicationPdf = async (application: Application) => {
    try {
      const { latest, pdf } = await prepareStaffApplicationPdf(application)
      pdf.save(applicationSummaryFileName(latest.id))
      toast.success(`Official application summary downloaded for ${maskDatabaseId(latest.id)}.`)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The application summary PDF could not be generated.')
    }
  }

  const printStaffApplicationPdf = async (application: Application) => {
    try {
      const { latest, pdf } = await prepareStaffApplicationPdf(application, false)
      printApplicationSummaryPdf(pdf, latest.name)
      toast.success('Opening the application summary print dialog.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The application summary could not be prepared for printing.')
    }
  }

  const runBulkReview = async () => {
    const recordIds = selectedApplications.map((app) => app.recordId).filter((id): id is string => Boolean(id))
    if (recordIds.length === 0) return
    if (bulkReviewStage === 'Rejected') {
      const ok = await confirmAction({
        title: `Reject ${recordIds.length} application${recordIds.length === 1 ? '' : 's'}?`,
        text: 'Selected applications will be moved to Rejected and applicants will be notified.',
        confirmText: 'Reject selected',
        tone: 'danger',
      })
      if (!ok) return
    }
    setBulkReviewing(true)
    try {
      const res = await admissionsApi.bulkReviewApplications(
        recordIds,
        stageToApi[bulkReviewStage],
        `Bulk moved to ${bulkReviewStage}`,
      )
      if (res.updatedCount > 0) {
        toast.success(`Moved ${res.updatedCount} of ${res.requestedCount} applications to ${bulkReviewStage}.`)
      }
      if (res.failedCount > 0) {
        toast.error(`${res.failedCount} skipped: ${res.errors[0] ?? 'check fee/duplicate/transition rules.'}`)
      }
      setSelectedApplicationIds([])
      setReloadKey((k) => k + 1)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Bulk review failed.')
    } finally {
      setBulkReviewing(false)
    }
  }

  const copyApplicationId = async (id: string) => {
    try {
      await navigator.clipboard.writeText(id)
      toast.success(`Copied ${id}`)
    } catch {
      toast.error('Could not copy application ID.')
    }
  }
  const selectedCriteriaProgrammeId = programmeFilter !== 'All'
    ? catalogProgrammes.find((programme) => programme.name === programmeFilter)?.id ?? ''
    : ''
  const criteriaIntakeId = intakeFilter !== 'All' ? intakeFilter : ''
  const rankEligibleApplicants = () => {
    if (!selectedCriteriaProgrammeId || !criteriaIntakeId) return
    void admissionsApi.rankEligibleApplicants(criteriaIntakeId, selectedCriteriaProgrammeId)
      .then(() => { toast.success('Eligible applicants ranked.'); setReloadKey((key) => key + 1) })
      .catch((error) => toast.error(error instanceof Error ? error.message : 'Ranking failed.'))
  }

  return <>
    {headerActionSlot && createPortal(
      <>
        {path === '/admissions/applicant-review' && <Button type="button" size="sm" disabled={!nextActionApplication} onClick={() => nextActionApplication && setSelected(nextActionApplication)}><ClipboardCheck size={14} />Review next</Button>}
        {path === '/admissions/applicant-review' && <RowActionsMenu actions={[
          { label: 'Rank eligible applicants', icon: ShieldCheck, disabled: !selectedCriteriaProgrammeId || !criteriaIntakeId, onClick: rankEligibleApplicants },
        ]} />}
        {path === '/admissions/document-verification' && <Button type="button" size="sm" disabled={!filtered[0]} onClick={() => filtered[0] && setDocumentsOpen(filtered[0])}><FileText size={14} />Verify next</Button>}
        {path === '/admissions/offers-decisions' && <>
          <Button type="button" size="sm" disabled={!nextActionApplication} onClick={() => nextActionApplication && setSelected(nextActionApplication)}><BadgeCheck size={14} />Process next decision</Button>
          <Button type="button" size="sm" variant="outline" onClick={() => setBatchOfferModalOpen(true)}><BadgeCheck size={14} />Batch issue offers</Button>
        </>}
        {path === '/admissions/matriculation' && <Button type="button" size="sm" disabled={!nextActionApplication} onClick={() => nextActionApplication && setSelected(nextActionApplication)}><GraduationCap size={14} />Open next clearance</Button>}
        {path === '/admissions/application-pipeline' && <Button type="button" size="sm" onClick={() => navigate('/applicant-portal')}><Plus size={14} />Open applicant portal</Button>}
      </>,
      headerActionSlot,
    )}
    <section className="stats-grid student-kpi-grid" aria-label={`${heading.title} metrics`} aria-busy={loading}>
      {loading ? <><span className="visually-hidden" role="status">Loading {heading.title} metrics</span>{Array.from({ length: 4 }, (_, index) => <KpiSkeleton key={index} />)}</> : <>
        <KpiCard label="Matching applications" value="—" detail="Count not loaded for cursor search" tone="blue" icon={UsersRound}
          active={stageFilter === 'All'} onClick={() => { setStageFilter('All'); setPage(0) }} />
        <KpiCard label="Needs action" value={`${needsAction}`} detail="Filter to screening queue" tone="amber" icon={CalendarDays}
          active={stageFilter === 'Screening'} onClick={() => { setStageFilter((cur) => cur === 'Screening' ? 'All' : 'Screening'); setPage(0) }} />
        <KpiCard label="Documents verified" value={`${filtered.filter((app) => app.documents.filter((doc) => doc.required).every((doc) => doc.status === 'Verified')).length}`} detail="Filter to approved queue" tone="teal" icon={BadgeCheck}
          active={stageFilter === 'Approved'} onClick={() => { setStageFilter((cur) => cur === 'Approved' ? 'All' : 'Approved'); setPage(0) }} />
        <KpiCard label="Enrolled" value={`${filtered.filter((app) => app.stage === 'Enrolled').length}`} detail="Filter to enrolled students" tone="purple" icon={GraduationCap}
          active={stageFilter === 'Enrolled'} onClick={() => { setStageFilter((cur) => cur === 'Enrolled' ? 'All' : 'Enrolled'); setPage(0) }} />
      </>}
    </section>
    <div className="staff-directory-controls admissions-workflow-toolbar">
      <ToolbarSearch value={search} onChange={setSearch} placeholder="Search applicants, references, programmes" ariaLabel="Search applications" />
      <select className="live-field" value={stageFilter} onChange={(event) => { setStageFilter(event.target.value as ApplicationStage | 'All'); setPage(0) }} aria-label="Filter applications by stage"><option value="All">All stages</option>{availableStages.map((stage) => <option key={stage}>{stage}</option>)}</select>
      <select className="live-field" value={intakeFilter} onChange={(event) => { setIntakeFilter(event.target.value); setPage(0) }} aria-label="Filter applications by intake"><option value="All">All intakes</option>{intakes.map((intake) => <option key={intake}>{intake}</option>)}</select>
      <select className="live-field" value={programmeFilter} onChange={(event) => { setProgrammeFilter(event.target.value); setPage(0) }} aria-label="Filter applications by programme"><option value="All">All programmes</option>{programmes.map((programme) => <option key={programme}>{programme}</option>)}</select>
      {path === '/admissions/matriculation' && <select className="live-field" value={clearanceFilter} onChange={(event) => { setClearanceFilter(event.target.value as typeof clearanceFilter); setPage(0) }} aria-label="Filter by clearance status"><option value="All">All clearance states</option><option value="READY">Ready for enrollment</option><option value="PENDING">Clearance pending</option><option value="ENROLLED">Enrolled</option></select>}
      {(stageFilter !== 'All' || intakeFilter !== 'All' || programmeFilter !== 'All' || clearanceFilter !== 'All' || search) && <Button type="button" variant="ghost" size="sm" onClick={() => { setStageFilter('All'); setIntakeFilter('All'); setProgrammeFilter('All'); setClearanceFilter('All'); setSearch(''); setPage(0) }}><X size={13} />Clear filters</Button>}
      <div className="staff-directory-actions">
        <ExportMenu label="Export results" disabled={loading || search.trim() !== searchTerm || (applications.length === 0 && !nextCursor)} loading={exporting} onExport={(format) => void exportApplications(format)} />
        <Button type="button" variant="outline" size="sm" onClick={() => setImportModalOpen(true)}><Upload size={14} /> Import applications</Button>
      </div>
    </div>
    {catalogError && <Card className="permission-empty" role="alert"><h2>Programme and intake filters unavailable</h2><p>{catalogError}</p><Button type="button" variant="outline" onClick={() => setCatalogReloadKey((current) => current + 1)}>Retry filters</Button></Card>}
    {loadError && <Card className="permission-empty" role="alert"><h2>Could not load admissions records</h2><p>{loadError}</p><Button type="button" variant="outline" onClick={() => setReloadKey((current) => current + 1)}>Retry</Button></Card>}
    {loading && <TableSkeleton rows={5} columns={8} label="Loading admissions applications" />}
    {!loading && !loadError && <Card className="module-table-card student-directory-card">
      <div className="table-card-head">
        <div>
          <div className="module-title">
            <div className="module-title-icon module-icon-teal"><GraduationCap size={19} /></div>
            <div>
              <h4>Applications</h4>
              <p>Showing {filtered.length} on this cursor page · Order: Newest first</p>
            </div>
          </div>
        </div>
      </div>
      {selectedApplications.length > 0 && <div className="bulk-selection-toolbar" aria-live="polite">
        <span>{selectedApplications.length} selected on this page</span>
        {(isPipeline || path === '/admissions/applicant-review') && <>
          <select aria-label="Bulk target stage" value={bulkReviewStage} onChange={(e) => setBulkReviewStage(e.target.value as ApplicationStage)}>
            <option value="Screening">Move to Screening</option>
            <option value="Faculty review">Move to Faculty review</option>
            <option value="Approved">Move to Approved</option>
            <option value="Documents pending">Move to Documents pending</option>
            <option value="Rejected">Move to Rejected</option>
          </select>
          <Button type="button" size="sm" disabled={bulkReviewing} onClick={() => void runBulkReview()}>
            <ClipboardCheck size={14} />{bulkReviewing ? 'Applying…' : `Apply to selected (${selectedApplications.length})`}
          </Button>
        </>}
        <ExportMenu label={`Export selected (${selectedApplications.length})`} loading={exporting} onExport={(format) => void exportApplications(format, true)} />
        <Button type="button" variant="ghost" size="sm" onClick={() => setSelectedApplicationIds([])}>Clear</Button>
      </div>}
      <div className="table-responsive" role="region" aria-label={`${heading.title} records`} tabIndex={0}><table className="data-table student-table">
        <caption className="visually-hidden">{heading.title} records, sorted by {sortKey} {sortDirection}</caption>
        <thead><tr><th scope="col" className="bulk-select-cell"><input type="checkbox" checked={allPageApplicationsSelected} onChange={togglePageSelection} aria-label={`Select applications on page ${page + 1}`} /></th><th scope="col">Avatar</th><SortableTableHeader label="Application" sortKey="id" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} className="table-key-column" /><SortableTableHeader label="Applicant" sortKey="name" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Programme" sortKey="programme" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><SortableTableHeader label="Intake" sortKey="intake" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th scope="col">Documents</th><SortableTableHeader label="Stage" sortKey="stage" activeSortKey={sortKey} direction={sortDirection} onSort={sortBy} /><th scope="col">Actions</th></tr></thead>
        <tbody>{sortedApplications.length > 0 ? sortedApplications.map((app) => {
          const requiredDocs = app.documents.filter((doc) => doc.required)
          const verifiedDocsCount = requiredDocs.filter((doc) => doc.status === 'Verified').length
          const allDocsVerified = requiredDocs.length > 0 && verifiedDocsCount === requiredDocs.length
          return <tr key={app.id}>
          <td className="bulk-select-cell"><input type="checkbox" checked={selectedApplicationIds.includes(app.id)} onChange={() => toggleApplicationSelection(app.id)} aria-label={`Select application ${maskDatabaseId(app.id)}`} /></td>
          <td><img className="table-user-avatar" src={defaultAvatar} alt={app.name} /></td>
          <td className="reference-code table-key-column">
            <span className="copyable-id">
              <span>{app.id}</span>
              <button type="button" className="copyable-id-btn" title={`Copy ${app.id}`} aria-label={`Copy application ID ${app.id}`} onClick={() => void copyApplicationId(app.id)}><Copy size={12} /></button>
            </span>
          </td>
          <td><div className="table-person"><div><strong>{app.name}</strong><small>{app.email}</small><div style={{ display: 'flex', gap: '6px', flexWrap: 'wrap', marginTop: '4px' }}><Badge tone={app.applicationFeeVerified ? 'success' : 'warning'}>{app.applicationFeeVerified ? 'Fee verified' : 'Fee pending'}</Badge>{app.duplicateFlagged && <Badge tone="danger">Duplicate flagged</Badge>}{app.eligibilityStatus && app.eligibilityStatus !== 'NOT_EVALUATED' && <Badge tone={app.eligibilityStatus === 'ELIGIBLE' ? 'success' : app.eligibilityStatus === 'BORDERLINE' ? 'warning' : 'danger'}>{app.eligibilityStatus === 'ELIGIBLE' ? 'Eligible' : app.eligibilityStatus === 'BORDERLINE' ? 'Borderline' : 'Ineligible'}{app.eligibilityScore != null ? ` · ${app.eligibilityScore}` : ''}</Badge>}{app.uceStatus && app.uceStatus !== 'NOT_EVALUATED' && <Badge tone={app.uceStatus === 'ELIGIBLE' ? 'success' : 'danger'}>UCE: {app.uceStatus === 'ELIGIBLE' ? 'Eligible' : 'Ineligible'}</Badge>}{app.uaceStatus && app.uaceStatus !== 'NOT_EVALUATED' && <Badge tone={app.uaceStatus === 'ELIGIBLE' ? 'success' : 'danger'}>UACE: {app.uaceStatus === 'ELIGIBLE' ? 'Eligible' : 'Ineligible'}</Badge>}{app.selectionStatus && app.selectionStatus !== 'NOT_SELECTED' && <Badge tone={app.selectionStatus === 'PROVISIONALLY_SELECTED' ? 'success' : 'info'}>{app.selectionStatus === 'PROVISIONALLY_SELECTED' ? 'Provisionally selected' : 'Waitlisted'}{app.programmeRank != null ? ` · #${app.programmeRank}` : ''}</Badge>}</div></div></div></td>
          <td>{app.programme}</td>
          <td>{app.intake}</td>
          <td><Badge tone={allDocsVerified ? 'success' : verifiedDocsCount > 0 ? 'info' : 'warning'}>{verifiedDocsCount}/{requiredDocs.length} verified</Badge></td>
          <td>{isPipeline ? <select className="application-pipeline-row-stage" aria-label={`Change stage for ${app.name}`} title="Available stages follow the admissions workflow. Every change is added to application history." value={app.stage} disabled={allowedStageChanges(app.stage).length === 1} onChange={(event) => changePipelineStage(app, event.target.value as ApplicationStage)}>{allowedStageChanges(app.stage).map((stage) => <option key={stage}>{stage}</option>)}</select> : <Badge tone={stageTone(app.stage)}>{app.stage}</Badge>}</td>
          <td><TableRowActions actions={[
            { label: 'View details', icon: Eye, onClick: () => setSelected(app) },
            ...(path === '/admissions/applicant-review' ? [{ label: 'Review application', icon: ClipboardCheck, tone: 'info' as const, onClick: () => setSelected(app) }] : []),
            { label: 'Edit application', icon: Pencil, tone: 'info' as const, onClick: () => { setEditDrawerOpen(app); setSelected(null); } },
            { label: 'Print Application Summary', icon: Printer, onClick: () => void printStaffApplicationPdf(app) },
            { label: 'Download Summary PDF', icon: Download, onClick: () => void downloadStaffApplicationPdf(app) },
          ]} /></td>
        </tr>}) : <TableEmptyRow colSpan={9} message={isPipeline ? 'No matching applications found.' : 'No applications found in this queue.'}
          description={stageFilter !== 'All' || intakeFilter !== 'All' || programmeFilter !== 'All' || clearanceFilter !== 'All' || search ? 'Try another search or clear the selected filters.' : 'Applications for this workflow will appear here when available.'}
          actionLabel="Clear filters" onAction={stageFilter !== 'All' || intakeFilter !== 'All' || programmeFilter !== 'All' || clearanceFilter !== 'All' || search ? () => { setStageFilter('All'); setIntakeFilter('All'); setProgrammeFilter('All'); setClearanceFilter('All'); setSearch(''); setPage(0) } : undefined} />}</tbody>
      </table></div>
      {(applications.length > 0 || page > 0) && <CursorPagination page={page} pageSize={pageSize} hasNext={Boolean(nextCursor)}
        onPrevious={() => setPage(page - 1)}
        onNext={() => { if (nextCursor) setCursorStack((current) => [...current, nextCursor]) }}
        onPageSizeChange={(size) => { setPageSize(size); setPage(0) }}
        pageSizeOptions={[10, 25, 50, 100]} label="Admissions result pages" />}
    </Card>}
    <AnimatePresence>
    {selected && <ApplicationActionDialog key={`application-${selected.id}`} application={selected} path={path} onClose={() => setSelected(null)} onPrintSummary={() => void printStaffApplicationPdf(selected)} onDownloadSummary={() => void downloadStaffApplicationPdf(selected)} onStageChange={(stage, history, choiceId, expiresOn) => changeWorkflowStage(selected, stage, history, choiceId, expiresOn)} onMatriculate={() => matriculate(selected)} onClearanceChange={(updated) => setSelected(updated)} />}
    {editDrawerOpen && <EditApplicationDrawer key={`edit-application-${editDrawerOpen.id}`} application={editDrawerOpen} onClose={() => setEditDrawerOpen(null)} onSave={handleEditSave} />}
    {importModalOpen && (
      <AdmissionsImportModal
        onClose={() => setImportModalOpen(false)}
        onImported={() => setReloadKey((k) => k + 1)}
      />
    )}
    {batchOfferModalOpen && <ModalShell title="Batch issue admission offers" description="Automatically issue offers to top-ranked approved applicants up to the seat limit." onClose={() => setBatchOfferModalOpen(false)} footer={<><Button type="button" variant="ghost" onClick={() => setBatchOfferModalOpen(false)}>Cancel</Button><Button type="submit" form="admissions-batch-offer-form">Issue batch offers</Button></>}>
      <form id="admissions-batch-offer-form" className="modal-form-grid" onSubmit={(e) => {
        e.preventDefault()
        const form = new FormData(e.currentTarget)
        void admissionsApi.batchIssueOffers({
          intake: String(form.get('intake')),
          programmeId: String(form.get('programmeId')),
          expiresOn: String(form.get('expiresOn')),
          maximumOffers: Number(form.get('maximumOffers')),
        }).then((res) => {
          toast.success(`Issued ${res.offersIssued} offer(s), waitlisted ${res.waitlisted}.`)
          setBatchOfferModalOpen(false)
          setReloadKey((k) => k + 1)
        }).catch((err) => toast.error(err instanceof Error ? err.message : 'Batch offer failed.'))
      }}>
        <label>Intake<select name="intake" required defaultValue=""><option value="" disabled>Select intake</option>{catalogIntakes.map((i) => <option key={i.id} value={i.name}>{i.name}</option>)}</select></label>
        <label>Programme<select name="programmeId" required defaultValue=""><option value="" disabled>Select programme</option>{catalogProgrammes.map((p) => <option key={p.id} value={p.id}>{p.code} · {p.name}</option>)}</select></label>
        <label>Offer expires on<input name="expiresOn" type="date" required /></label>
        <label>Maximum offers<input name="maximumOffers" type="number" min="1" required defaultValue="50" /></label>
      </form>
    </ModalShell>}
    {documentsOpen && <ApplicationDocumentsDialog key={`documents-${documentsOpen.id}`} application={documentsOpen} onClose={() => setDocumentsOpen(null)} onSave={(documents) => {
      updateApplication(documentsOpen.id, { documents }, 'Document verification updated')
    }} onRequestMissing={(documents) => {
      const missingNames = documents.filter((document) => document.required && !document.fileName).map((document) => document.name)
      if (!documentsOpen.recordId || missingNames.length === 0) return
      const message = `Missing documents requested: ${missingNames.join(', ')}`
      admissionsApi.recordNote(documentsOpen.recordId, message).then((response) => {
        const updated = acceptServerApplication(response, false)
        setDocumentsOpen(updated)
        toast.success('Missing documents recorded. Applicant email notifications are not configured.')
      }).catch((error: unknown) => {
        toast.error(error instanceof Error ? error.message : 'The missing-document note could not be recorded.')
      })
    }} onUpload={async (documentId, file) => {
      if (!documentsOpen.recordId) return
      try {
        const response = await admissionsApi.uploadStaffDocument(documentsOpen.recordId, documentId, file)
        const updated = applicationFromApi(response)
        setApplications((current) => current.map((app) => app.id === updated.id ? updated : app))
        setDocumentsOpen(updated)
        toast.success(`${file.name} uploaded securely.`)
      } catch (error) {
        toast.error(error instanceof Error ? error.message : 'The document could not be uploaded.')
      }
    }} onPreview={async (documentId) => {
      if (!documentsOpen.recordId) throw new Error('The admissions record is unavailable for document preview.')
      return admissionsApi.downloadStaffDocument(documentsOpen.recordId, documentId)
    }}
    onDownload={async (documentId, fileName) => {
      if (!documentsOpen.recordId) return
      try {
        const blob = await admissionsApi.downloadStaffDocument(documentsOpen.recordId, documentId)
        const url = URL.createObjectURL(blob)
        const link = document.createElement('a')
        link.href = url
        link.download = fileName
        link.click()
        window.setTimeout(() => URL.revokeObjectURL(url), 1000)
      } catch (error) {
        toast.error(error instanceof Error ? error.message : 'The document could not be downloaded.')
      }
    }} />}
    </AnimatePresence>
  </>
}

export function AdmissionsIntakePlanningPage() {
  const { can } = useAppContext()
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [academicPeriods, setAcademicPeriods] = useState<ApiAcademicPeriod[]>([])
  const [intakes, setIntakes] = useState<ApiIntake[]>([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [selectedIntakeIds, setSelectedIntakeIds] = useState<string[]>([])
  const [intakeModalOpen, setIntakeModalOpen] = useState(false)
  const [editingId, setEditingId] = useState<string | null>(null)
  const [name, setName] = useState('')
  const [opensOn, setOpensOn] = useState('')
  const [closesOn, setClosesOn] = useState('')
  const [active, setActive] = useState(true)
  const [applicationFeeAmount, setApplicationFeeAmount] = useState('')
  const [academicPeriodId, setAcademicPeriodId] = useState('')
  const [campusId, setCampusId] = useState('')
  const [campuses, setCampuses] = useState<ApiStaffLeadershipCampus[]>([])
  const [capacities, setCapacities] = useState<Array<{ programmeId: string; seatCapacity: string }>>([{ programmeId: '', seatCapacity: '50' }])
  const [intakeQuery, setIntakeQuery] = useState('')
  const [intakeStatusFilter, setIntakeStatusFilter] = useState<'ALL' | 'ACTIVE' | 'INACTIVE'>('ALL')
  const [intakeSortKey, setIntakeSortKey] = useState<'name' | 'opensOn' | 'active'>('opensOn')
  const [intakeSortDir, setIntakeSortDir] = useState<TableSortDirection>('descending')
  const [intakePage, setIntakePage] = useState(0)
  const [intakePageSize, setIntakePageSize] = useState(10)
  const [statusBusyId, setStatusBusyId] = useState('')

  const refresh = async () => {
    setLoading(true)
    setError('')
    try {
      const [catalog, allIntakes, periods, campusRows] = await Promise.all([
        admissionsApi.catalog(), admissionsApi.intakes(), admissionsApi.academicPeriods(),
        admissionsApi.staffLeadershipCampuses().catch(() => [] as ApiStaffLeadershipCampus[]),
      ])
      setProgrammes(catalog.programmes)
      setIntakes(allIntakes)
      setAcademicPeriods(periods)
      setCampuses(campusRows)
      setSelectedIntakeIds((selected) => selected.filter((id) => allIntakes.some((intake) => intake.id === id)))
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : 'Intake planning data could not be loaded.')
    } finally {
      setLoading(false)
    }
  }
  useEffect(() => { void refresh() }, [])

  if (!can('admissions.view')) return <Card className="permission-empty"><h2>Permission required</h2><p>Your current role does not have access to admissions planning.</p></Card>

  const reset = () => {
    setEditingId(null)
    setName('')
    setOpensOn('')
    setClosesOn('')
    setActive(true)
    setApplicationFeeAmount('')
    setAcademicPeriodId('')
    setCampusId('')
    setCapacities([{ programmeId: '', seatCapacity: '50' }])
  }
  const edit = (intake: ApiIntake) => {
    setEditingId(intake.id)
    setName(intake.name)
    setOpensOn(intake.opensOn)
    setClosesOn(intake.closesOn)
    setActive(intake.active)
    setApplicationFeeAmount(String(intake.applicationFeeAmount ?? 0))
    setAcademicPeriodId(intake.academicPeriodId ?? '')
    setCampusId(intake.campusId ?? '')
    setCapacities(intake.programmeCapacities.map((capacity) => ({
      programmeId: capacity.programmeId, seatCapacity: String(capacity.seatCapacity),
    })))
    setIntakeModalOpen(true)
  }
  const closeIntakeModal = () => {
    setIntakeModalOpen(false)
    reset()
  }
  const toggleIntakeStatus = async (intake: ApiIntake) => {
    setStatusBusyId(intake.id)
    try {
      const updated = await admissionsApi.changeIntakeStatus(intake.id, !intake.active)
      setIntakes((current) => current.map((row) => row.id === updated.id ? updated : row))
      toast.success(`${intake.name} ${updated.active ? 'activated' : 'deactivated'}.`)
    } catch (requestError) {
      toast.error(requestError instanceof Error ? requestError.message : 'Intake status could not be changed.')
    } finally {
      setStatusBusyId('')
    }
  }
  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const validCapacities = capacities.filter((capacity) => capacity.programmeId && Number(capacity.seatCapacity) > 0)
    if (validCapacities.length === 0 || validCapacities.length !== new Set(validCapacities.map((capacity) => capacity.programmeId)).size) {
      toast.error('Add at least one programme capacity and choose each programme only once.')
      return
    }
    const feeAmount = Number(applicationFeeAmount)
    if (applicationFeeAmount.trim() === '' || !Number.isFinite(feeAmount) || feeAmount < 0) {
      toast.error('Enter a valid application fee amount, or enter 0 for no fee.')
      return
    }
    const payload = {
      name: name.trim(), opensOn, closesOn, active, applicationFeeAmount: feeAmount, academicPeriodId,
      ...(campusId ? { campusId } : {}),
      programmeCapacities: validCapacities.map((capacity) => ({
        programmeId: capacity.programmeId, seatCapacity: Number(capacity.seatCapacity),
      })),
    }
    setSaving(true)
    try {
      if (editingId) await admissionsApi.updateIntake(editingId, payload)
      else await admissionsApi.createIntake(payload)
      toast.success(editingId ? 'Admissions intake updated.' : 'Admissions intake created.')
      reset()
      setIntakeModalOpen(false)
      await refresh()
    } catch (requestError) {
      toast.error(requestError instanceof Error ? requestError.message : 'The admissions intake could not be saved.')
    } finally {
      setSaving(false)
    }
  }
  const filteredIntakes = intakes.filter((intake) =>
    (!intakeQuery.trim() || `${intake.name} ${intake.programmeCapacities.map((capacity) => capacity.programmeName).join(' ')}`.toLowerCase().includes(intakeQuery.trim().toLowerCase())) &&
    (intakeStatusFilter === 'ALL' || (intakeStatusFilter === 'ACTIVE' ? intake.active : !intake.active)))
  const sortedIntakes = sortTableRows(filteredIntakes, (intake) => intakeSortKey === 'active' ? (intake.active ? 'Active' : 'Inactive') : intake[intakeSortKey], intakeSortDir)
  const activeIntakePage = Math.min(intakePage, Math.max(0, Math.ceil(sortedIntakes.length / intakePageSize) - 1))
  const visibleIntakes = sortedIntakes.slice(activeIntakePage * intakePageSize, (activeIntakePage + 1) * intakePageSize)
  const toggleIntakeSort = (key: string) => {
    const next = key as typeof intakeSortKey
    if (intakeSortKey === next) setIntakeSortDir((current) => current === 'ascending' ? 'descending' : 'ascending')
    else { setIntakeSortKey(next); setIntakeSortDir('ascending') }
    setIntakePage(0)
  }
  const selectedIntakes = sortedIntakes.filter((intake) => selectedIntakeIds.includes(intake.id))
  const exportIntakePlans = (selectedOnly = false) => {
    const exportIntakes = selectedOnly ? selectedIntakes : sortedIntakes
    if (exportIntakes.length === 0) return
    const rows = exportIntakes.flatMap((intake) => intake.programmeCapacities.length
      ? intake.programmeCapacities.map((capacity) => [
        intake.name, intake.opensOn, intake.closesOn, intake.active ? 'Active' : 'Inactive',
        intake.applicationFeeAmount, capacity.programmeName, capacity.seatCapacity, capacity.applications,
      ])
      : [[intake.name, intake.opensOn, intake.closesOn, intake.active ? 'Active' : 'Inactive', intake.applicationFeeAmount, '', '', '']])
    downloadCsv(selectedOnly ? 'selected-admissions-intake-capacity.csv' : 'filtered-admissions-intake-capacity.csv',
      ['Intake', 'Applications open', 'Applications close', 'Status', 'Application fee (UGX)', 'Programme', 'Planned seats', 'Applications'], rows)
    toast.success(`${exportIntakes.length} ${selectedOnly ? 'selected ' : 'matching '}intake plans exported as CSV.`)
  }
  const allIntakesSelected = visibleIntakes.length > 0 && visibleIntakes.every((intake) => selectedIntakeIds.includes(intake.id))


  return <>
    {error && <Card className="permission-empty" role="alert"><h2>Intakes unavailable</h2><p>{error}</p><Button type="button" variant="outline" onClick={() => void refresh()}>Retry</Button></Card>}
    <div className="table-filter-row">
<div className="live-form-grid academic-list-filters admissions-intake-filters">
<label className="live-field"><span>Search intake plans</span><input type="search" value={intakeQuery} onChange={(event) => { setIntakeQuery(event.target.value); setIntakePage(0) }} placeholder="Intake name or programme" /></label>
<label className="live-field"><span>Status</span><select value={intakeStatusFilter} onChange={(event) => { setIntakeStatusFilter(event.target.value as typeof intakeStatusFilter); setIntakePage(0) }}><option value="ALL">All statuses</option><option value="ACTIVE">Active</option><option value="INACTIVE">Inactive</option></select></label>
{(intakeQuery || intakeStatusFilter !== 'ALL') && <Button type="button" variant="ghost" size="sm" onClick={() => { setIntakeQuery(''); setIntakeStatusFilter('ALL'); setIntakePage(0) }}><X size={13} />Clear filters</Button>}
</div>
{selectedIntakes.length > 0 && <Button type="button" variant="outline" size="sm" exportFormat="csv" disabled={loading} onClick={() => exportIntakePlans(true)}><Download size={14} />Export selected ({selectedIntakes.length})</Button>}
<Button type="button" variant="outline" size="sm" exportFormat="csv" disabled={loading || sortedIntakes.length === 0} onClick={() => exportIntakePlans()}><Download size={14} />Export matching CSV ({sortedIntakes.length})</Button>
</div>
    <Card className="module-table-card">
      <div className="table-card-head admissions-intake-card-head"><div><h4>Intake capacity and demand</h4><p>{sortedIntakes.length} matching · {intakes.length} configured intake{intakes.length === 1 ? '' : 's'}</p></div><div className="toolbar-actions">
        <Button type="button" size="sm" onClick={() => { reset(); setIntakeModalOpen(true) }}><Plus size={14} />Create intake</Button></div></div>
      {loading ? <TableSkeleton rows={3} columns={10} label="Loading intake plans" /> : <div className="table-responsive" role="region" aria-label="Intake capacity and demand" tabIndex={0}>
        <table className="data-table admissions-intake-table">
          <caption className="visually-hidden">Admissions intake capacity and demand</caption>
          <thead><tr><th scope="col" className="bulk-select-cell"><input type="checkbox" checked={allIntakesSelected} onChange={(event) => setSelectedIntakeIds((current) => { const pageIds = visibleIntakes.map((intake) => intake.id); return event.target.checked ? [...new Set([...current, ...pageIds])] : current.filter((id) => !pageIds.includes(id)) })} aria-label="Select visible intake plans" /></th><SortableTableHeader label="Intake" sortKey="name" activeSortKey={intakeSortKey} direction={intakeSortDir} onSort={toggleIntakeSort} /><SortableTableHeader label="Application window" sortKey="opensOn" activeSortKey={intakeSortKey} direction={intakeSortDir} onSort={toggleIntakeSort} /><SortableTableHeader label="Status" sortKey="active" activeSortKey={intakeSortKey} direction={intakeSortDir} onSort={toggleIntakeSort} /><th scope="col">Application fee</th><th scope="col">Programme</th><th scope="col">Planned seats</th><th scope="col">Applications</th><th scope="col">Demand</th><th scope="col">Actions</th></tr></thead>
          <tbody>{intakes.length === 0
            ? <TableEmptyRow colSpan={10} message="No intake plans yet."
              description="Use Create intake to set an application window and programme seat targets." />
            : visibleIntakes.length === 0
              ? <TableEmptyRow colSpan={10} message="No intake plans match these filters." actionLabel="Clear filters" onAction={() => { setIntakeQuery(''); setIntakeStatusFilter('ALL'); setIntakePage(0) }} />
            : visibleIntakes.flatMap((intake) => {
              const capacities = intake.programmeCapacities.length > 0 ? intake.programmeCapacities : [null]
              return capacities.map((capacity, capacityIndex) => {
                const ratio = capacity?.seatCapacity ? Math.min(100, capacity.applications / capacity.seatCapacity * 100) : 0
                return <tr key={`${intake.id}-${capacity?.programmeId ?? 'no-capacity'}`}>
                  {capacityIndex === 0 && <td className="bulk-select-cell" rowSpan={capacities.length}><input type="checkbox" checked={selectedIntakeIds.includes(intake.id)} onChange={(event) => setSelectedIntakeIds((selected) => event.target.checked ? [...selected, intake.id] : selected.filter((id) => id !== intake.id))} aria-label={`Select intake plan ${intake.name}`} /></td>}
                  <td>{intake.name}{!intake.academicPeriodId && <Badge tone="warning" className="no-entry-period-badge">No entry period</Badge>}</td>
                  <td>{intake.opensOn} — {intake.closesOn}</td>
                  <td><Badge tone={intake.active ? 'success' : 'neutral'}>{intake.active ? 'Active' : 'Inactive'}</Badge></td>
                  {capacityIndex === 0 && <td rowSpan={capacities.length}>{intake.applicationFeeAmount > 0 ? formatApplicationFee(intake.applicationFeeAmount, 'UGX') : 'No fee'}</td>}
                  <td>{capacity?.programmeName ?? 'No programme capacity'}</td>
                  <td>{capacity?.seatCapacity ?? '—'}</td>
                  <td>{capacity?.applications ?? '—'}</td>
                  <td>{capacity ? <div className="admissions-intake-demand" aria-label={`${Math.round(ratio)} percent of seat target in applications`}><span>{capacity.applications}/{capacity.seatCapacity}</span><div className="admissions-capacity-track"><span style={{ width: `${ratio}%` }} /></div></div> : '—'}</td>
                  {capacityIndex === 0 && <td rowSpan={capacities.length}><TableRowActions actions={[
                    { label: 'Edit intake plan', icon: Pencil, onClick: () => edit(intake) },
                    { label: intake.active ? 'Deactivate intake' : 'Activate intake', icon: Power, tone: intake.active ? 'warning' : 'success', disabled: statusBusyId === intake.id, confirmMessage: `Are you sure you want to ${intake.active ? 'deactivate' : 'activate'} ${intake.name}?`, onClick: () => void toggleIntakeStatus(intake) },
                  ]} /></td>}
                </tr>
              })
            })}</tbody>
        </table>
      </div>}
      {sortedIntakes.length > 0 && <TablePagination page={activeIntakePage} pageSize={intakePageSize} total={sortedIntakes.length} pageSizeOptions={[10, 25, 50]} onPageChange={setIntakePage} onPageSizeChange={(size) => { setIntakePageSize(size); setIntakePage(0) }} label="Intake plan pages" />}
    </Card>
    <AnimatePresence>
      {intakeModalOpen && <ModalShell className="admissions-intake-modal" title={editingId ? 'Edit intake plan' : 'Create intake plan'}
        description="Set the application window and planned seats for each active programme."
        icon={<CalendarDays size={20} />} onClose={closeIntakeModal}
        footer={<><Button type="button" variant="ghost" onClick={closeIntakeModal}>Cancel</Button><Button type="submit" form="admissions-intake-form" disabled={programmes.length === 0 || loading || saving} loading={saving}><Check size={14} />{editingId ? 'Save intake' : 'Create intake'}</Button></>}>
        {loading ? <div className="admissions-inline-loading" role="status" aria-label="Loading programme options"><Skeleton className="skeleton-form-line" /></div> : programmes.length === 0 && <EmptyNotice>Create active programmes in Academic Structure before setting up admissions capacity.</EmptyNotice>}
        <form className="admissions-intake-form modal-form-grid" id="admissions-intake-form" onSubmit={(event) => void submit(event)}>
          <label>Intake name<input value={name} onChange={(event) => setName(event.target.value)} placeholder="e.g. August 2027" required maxLength={80} /></label>
          <label>Applications open<input type="date" value={opensOn} onChange={(event) => setOpensOn(event.target.value)} required /></label>
          <label>Applications close<input type="date" value={closesOn} onChange={(event) => setClosesOn(event.target.value)} min={opensOn || undefined} required /></label>
          <label>Entry academic period<select value={academicPeriodId} onChange={(event) => setAcademicPeriodId(event.target.value)} required>
            <option value="">Select academic period</option>{academicPeriods.map((period) => <option key={period.id} value={period.id}>{period.academicYear} · {period.semester.replace(/_/g, ' ')} ({period.startsOn} — {period.endsOn})</option>)}
          </select></label>
          <label>Campus (optional)<select value={campusId} onChange={(event) => setCampusId(event.target.value)}>
            <option value="">All / Main campus</option>{campuses.map((c) => <option key={c.id} value={c.id}>{c.name} ({c.code})</option>)}
          </select></label>
          <label>Application fee (UGX)<input type="number" min="0" step="0.01" inputMode="decimal" value={applicationFeeAmount} onChange={(event) => setApplicationFeeAmount(event.target.value)} placeholder="0 for no fee" required /><small>Set the fee applicants must pay for this intake. Enter 0 if applications are free.</small></label>
          <label className="admissions-intake-active"><input type="checkbox" checked={active} onChange={(event) => setActive(event.target.checked)} /> Intake active</label>
          <div className="admissions-capacity-editor">
            <div className="admissions-capacity-heading"><div><strong>Programme seat targets</strong><small>Plan seat numbers for each programme in this intake.</small></div><Button type="button" variant="outline" size="sm" disabled={capacities.length >= programmes.length} onClick={() => setCapacities((current) => [...current, { programmeId: '', seatCapacity: '50' }])}><Plus size={13} />Add programme</Button></div>
            {capacities.map((capacity, index) => <div className="admissions-capacity-row" key={`capacity-${index}`}>
              <label>Programme<select value={capacity.programmeId} onChange={(event) => setCapacities((current) => current.map((item, currentIndex) => currentIndex === index ? { ...item, programmeId: event.target.value } : item))} required>
                <option value="">Select programme</option>{programmes.map((programme) => <option key={programme.id} value={programme.id} disabled={capacities.some((item, currentIndex) => currentIndex !== index && item.programmeId === programme.id)}>{programme.name} · {programme.code}</option>)}
              </select></label>
              <label>Planned seats<input type="number" min="1" max="100000" value={capacity.seatCapacity} onChange={(event) => setCapacities((current) => current.map((item, currentIndex) => currentIndex === index ? { ...item, seatCapacity: event.target.value } : item))} required /></label>
              <Button type="button" variant="ghost" size="sm" disabled={capacities.length <= 1} aria-label={`Remove programme capacity ${index + 1}`} onClick={() => setCapacities((current) => current.filter((_, currentIndex) => currentIndex !== index))}><Trash2 size={14} /></Button>
            </div>)}
          </div>
        </form>
      </ModalShell>}
    </AnimatePresence>
  </>
}

export function AdmissionsReportsPage() {
  const [summary, setSummary] = useState<ApiAdmissionsSummary | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(true)
  const refresh = () => {
    setLoading(true)
    setError('')
    admissionsApi.summary().then(setSummary).catch((requestError: unknown) => {
      setError(requestError instanceof Error ? requestError.message : 'Admissions reports could not be loaded.')
    }).finally(() => setLoading(false))
  }
  useEffect(() => { refresh() }, [])
  const exportCsv = () => {
    if (!summary) return
    const rows = [
      ['Report', 'Category', 'Applications'],
      ...summary.stages.map((item) => ['Stage totals', stageFromApi[item.stage] ?? item.stage, item.count]),
      ...summary.intakes.map((item) => ['Intake totals', item.intake, item.count]),
    ]
    const content = `\uFEFF${rows.map((row) => row.map((cell) => `"${String(cell).replace(/"/g, '""')}"`).join(',')).join('\r\n')}`
    const url = URL.createObjectURL(new Blob([content], { type: 'text/csv;charset=utf-8' }))
    const link = document.createElement('a')
    link.href = url
    link.download = 'admissions-summary.csv'
    link.click()
    URL.revokeObjectURL(url)
  }

  return <>
    <div className="admissions-page-heading admissions-report-actions"><Button type="button" variant="outline" exportFormat="csv" disabled={!summary} onClick={exportCsv}><Download size={14} />Export stage summary CSV</Button></div>
    {error && <Card className="permission-empty" role="alert"><h2>Report unavailable</h2><p>{error}</p><Button type="button" variant="outline" onClick={refresh}>Retry</Button></Card>}
    {loading ? <div className="admissions-report-skeleton" role="status" aria-label="Loading admissions reports" aria-busy="true">
      <div className="stats-grid module-kpi-strip">{Array.from({ length: 4 }, (_, index) => <KpiSkeleton key={index} />)}</div>
      <div className="admissions-report-grid">{Array.from({ length: 2 }, (_, cardIndex) => <Card className="admissions-report-card" aria-hidden="true" key={cardIndex}><Skeleton className="skeleton-report-title" />{Array.from({ length: 5 }, (_, rowIndex) => <div className="skeleton-report-row" key={rowIndex}><Skeleton className="skeleton-report-label" /><Skeleton className="skeleton-report-value" /><Skeleton className="skeleton-report-track" /></div>)}</Card>)}</div>
    </div> : summary && <>
      <section className="stats-grid module-kpi-strip" aria-label="Admissions report summary">
        <KpiCard label="Total applications" value={`${summary.totalApplications}`} detail="All recorded admissions periods" tone="blue" icon={UsersRound} />
        <KpiCard label="Under review" value={`${summary.stages.filter((item) => ['SUBMITTED', 'SCREENING', 'FACULTY_REVIEW', 'DOCUMENTS_PENDING'].includes(item.stage)).reduce((total, item) => total + item.count, 0)}`} detail="Awaiting review or documents" tone="amber" icon={ClipboardCheck} />
        <KpiCard label="Offers issued" value={`${summary.stages.find((item) => item.stage === 'OFFER_ISSUED')?.count ?? 0}`} detail="Applicant response pending" tone="teal" icon={BadgeCheck} />
        <KpiCard label="Enrolled" value={`${summary.stages.find((item) => item.stage === 'ENROLLED')?.count ?? 0}`} detail="Matriculated into student records" tone="purple" icon={GraduationCap} />
      </section>
      <div className="admissions-report-grid">
        <Card className="admissions-report-card"><h3>Applications by stage</h3>{summary.stages.map((item) => {
          const ratio = summary.totalApplications ? item.count / summary.totalApplications * 100 : 0
          return <div className="admissions-report-row" key={item.stage}><div><strong>{stageFromApi[item.stage] ?? item.stage}</strong><span>{item.count}</span></div><div className="admissions-capacity-track"><span style={{ width: `${ratio}%` }} /></div></div>
        })}</Card>
        <Card className="admissions-report-card"><h3>Applications by intake</h3>{summary.intakes.length === 0 ? <EmptyNotice>No intake applications have been submitted.</EmptyNotice> : summary.intakes.map((item) => {
          const ratio = summary.totalApplications ? item.count / summary.totalApplications * 100 : 0
          return <div className="admissions-report-row" key={item.intake}><div><strong>{item.intake}</strong><span>{item.count}</span></div><div className="admissions-capacity-track"><span style={{ width: `${ratio}%` }} /></div></div>
        })}</Card>
      </div>
    </>}
  </>
}

export function OnlineApplicationPage({ accountToken, initialReference, legacyTrackingOnly, onBack }: {
  accountToken?: string
  initialReference?: string
  legacyTrackingOnly?: boolean
  onBack?: () => void
} = {}) {
  const [catalog, setCatalog] = useState<{ programmes: ApiProgramme[]; intakes: ApiIntake[] }>({ programmes: [], intakes: [] })
  const [catalogLoading, setCatalogLoading] = useState(true)
  const [catalogError, setCatalogError] = useState('')
  const [reference, setReference] = useState(initialReference ?? '')
  const [trackToken, setTrackToken] = useState('')
  const [accessToken, setAccessToken] = useState(() => accountToken ?? '')
  const [createdAccessToken, setCreatedAccessToken] = useState('')
  const [tracked, setTracked] = useState<Application | null>(null)
  const [trackedEvaluations, setTrackedEvaluations] = useState<Awaited<ReturnType<typeof admissionsApi.applicantEvaluations>>>([])
  const [trackedEvaluationsError, setTrackedEvaluationsError] = useState('')
  const [centralRegistrationStatus, setCentralRegistrationStatus] = useState<ApiApplicantCentralRegistrationStatus | null>(null)
  const [mode, setMode] = useState<'apply' | 'track'>(initialReference || legacyTrackingOnly ? 'track' : 'apply')
  const [submitting, setSubmitting] = useState(false)
  const [paymentState, setPaymentState] = useState<'idle' | 'starting' | 'verifying' | 'paid' | 'pending' | 'failed'>('idle')
  const [paymentMessage, setPaymentMessage] = useState('')
  const [profileSubmitting, setProfileSubmitting] = useState(false)
  const submissionInProgress = useRef(false)
  const paymentCallbackHandled = useRef(false)
  useEffect(() => {
    let active = true
    admissionsApi.catalog().then((result) => {
      if (active) setCatalog(result)
    }).catch((error: unknown) => {
      if (active) setCatalogError(error instanceof Error ? error.message : 'Programme and intake options could not be loaded.')
    }).finally(() => {
      if (active) setCatalogLoading(false)
    })
    return () => { active = false }
  }, [])
  useEffect(() => {
    if (accountToken) {
      sessionStorage.setItem(applicantTokenKey, accountToken)
      setAccessToken(accountToken)
      setTrackToken(accountToken)
      if (initialReference) {
        sessionStorage.setItem('tims-applicant-reference', initialReference)
        setReference(initialReference)
        setMode('track')
        admissionsApi.applicantApplication(initialReference, accountToken)
          .then((application) => setTracked(applicationFromApi(application)))
          .catch((error: unknown) => toast.error(error instanceof Error ? error.message : 'Application details could not be loaded.'))
      }
      return
    }
    if (legacyTrackingOnly) return
    if (new URLSearchParams(window.location.search).has('transaction_id')) return
    const savedReference = sessionStorage.getItem('tims-applicant-reference') ?? ''
    const savedToken = sessionStorage.getItem(applicantTokenKey) ?? ''
    if (!savedReference || !savedToken) return
    setReference(savedReference)
    setAccessToken(savedToken)
    setMode('track')
    admissionsApi.applicantApplication(savedReference, savedToken)
      .then((application) => setTracked(applicationFromApi(application)))
      .catch(() => {
        sessionStorage.removeItem('tims-applicant-reference')
        sessionStorage.removeItem(applicantTokenKey)
      })
  }, [accountToken, initialReference, legacyTrackingOnly])
  useEffect(() => {
    let active = true
    setCentralRegistrationStatus(null)
    if (!tracked || tracked.stage !== 'Accepted' || !tracked.studentId || !accessToken) return
    admissionsApi.applicantCentralRegistrationStatus(tracked.id, accessToken)
      .then((status) => { if (active) setCentralRegistrationStatus(status) })
      .catch((error: unknown) => {
        if (active) toast.error(error instanceof Error ? error.message : 'Central registration status could not be loaded.')
      })
    return () => { active = false }
  }, [accessToken, tracked])
  useEffect(() => {
    if (!tracked || !accessToken) {
      setTrackedEvaluations([])
      setTrackedEvaluationsError('')
      return
    }
    let active = true
    setTrackedEvaluationsError('')
    void admissionsApi.applicantEvaluations(tracked.id, accessToken).then((rows) => {
      if (active) setTrackedEvaluations(rows)
    }).catch((error: unknown) => {
      if (!active) return
      setTrackedEvaluations([])
      setTrackedEvaluationsError(error instanceof Error ? error.message : 'Eligibility details could not be loaded.')
    })
    return () => { active = false }
  }, [accessToken, tracked])
  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const transactionId = params.get('transaction_id')
    const paymentReference = params.get('tx_ref')
    const callbackStatus = params.get('status')
    if (!callbackStatus && !transactionId && !paymentReference) return
    if (paymentCallbackHandled.current) return
    paymentCallbackHandled.current = true
    window.history.replaceState({}, '', window.location.pathname)
    setMode('track')

    const savedReference = sessionStorage.getItem('tims-applicant-reference') ?? ''
    const savedToken = sessionStorage.getItem(applicantTokenKey) ?? ''
    if (!transactionId || !paymentReference) {
      setPaymentState('pending')
      setPaymentMessage('The payment provider did not return a verifiable transaction. Your application is still safe; check its status and retry payment if needed.')
      return
    }
    if (!savedReference || !savedToken) {
      setPaymentState('pending')
      setPaymentMessage('Payment returned in a separate tab. Return to the original applicant portal and refresh the payment status.')
      return
    }
    setReference(savedReference)
    setAccessToken(savedToken)
    setPaymentState('verifying')
    setPaymentMessage('Verifying your payment securely with Flutterwave…')
    admissionsApi.verifyApplicantPayment(savedReference, savedToken, paymentReference, transactionId)
      .then((application) => {
        const latest = applicationFromApi(application)
        setTracked(latest)
        if (latest.applicationFeeVerified) {
          setPaymentState('paid')
          setPaymentMessage('Payment confirmed. Your application has been submitted.')
          toast.success('Application fee verified; your application is submitted.')
        } else {
          setPaymentState('pending')
          setPaymentMessage('Payment has not been confirmed yet. Mobile Money can take a short time to complete; refresh shortly or retry if it failed.')
        }
      })
      .catch((error: unknown) => {
        setPaymentState('failed')
        setPaymentMessage(error instanceof Error
          ? `We could not confirm the payment: ${error.message}`
          : 'We could not confirm the payment. Your application remains pending until payment is verified.')
      })
  }, [])
  const startApplicantPayment = async (targetReference = reference, targetToken = accessToken) => {
    if (!targetReference || !targetToken) {
      setPaymentState('failed')
      setPaymentMessage('Enter your application reference and private access token before paying.')
      return
    }
    const checkoutWindow = window.open('about:blank', '_blank')
    if (!checkoutWindow) {
      setPaymentState('failed')
      setPaymentMessage('Allow pop-ups for this site to open secure payment checkout without leaving the portal.')
      return
    }
    checkoutWindow.opener = null
    setPaymentState('starting')
    setPaymentMessage('Preparing secure Flutterwave checkout…')
    try {
      const checkout = await admissionsApi.startApplicantPayment(targetReference, targetToken)
      if (checkout.alreadyPaid) {
        checkoutWindow.close()
        const application = await admissionsApi.applicantApplication(targetReference, targetToken)
        const latest = applicationFromApi(application)
        setTracked(latest)
        setPaymentState('paid')
        setPaymentMessage('Payment is already verified. Your application is submitted.')
        return
      }
      if (!checkout.checkoutUrl) throw new Error('Flutterwave did not provide a checkout link. Please try again.')
      checkoutWindow.location.replace(checkout.checkoutUrl)
      setPaymentState('pending')
      setPaymentMessage('Secure checkout opened in a new tab. Return here after paying and refresh the payment status.')
    } catch (error) {
      if (!checkoutWindow.closed) checkoutWindow.close()
      setPaymentState('failed')
      setPaymentMessage(error instanceof Error ? error.message : 'Secure payment could not be started.')
      toast.error(error instanceof Error ? error.message : 'Secure payment could not be started.')
    }
  }
  const refreshApplicantPaymentStatus = async () => {
    if (!reference || !accessToken) return
    try {
      const application = await admissionsApi.applicantApplication(reference, accessToken)
      const latest = applicationFromApi(application)
      setTracked(latest)
      setPaymentState(latest.applicationFeeVerified ? 'paid' : 'pending')
      setPaymentMessage(latest.applicationFeeVerified
        ? 'Payment confirmed. Your application has been submitted.'
        : 'Payment is not confirmed yet. If your Mobile Money request was declined or expired, retry payment.')
    } catch (error) {
      setPaymentState('failed')
      setPaymentMessage(error instanceof Error ? error.message : 'Payment status could not be refreshed.')
    }
  }
  const submitApplication = async (draft: ApplicationDraft, documentFiles: Map<string, File>) => {
    if (submissionInProgress.current) return
    submissionInProgress.current = true
    setSubmitting(true)
    const uploadFailures: string[] = []
    try {
      const usesSecondaryRoute = draft.admissionRoute === 'UACE_DIRECT' || draft.admissionRoute === 'SPECIAL_ENTRY'
      const validEducationRecords = draft.educationRecords.filter((record) =>
        record.schoolName.trim() && record.completionYear && record.academicResults.some((r) =>
          (r.subject === otherSubjectOption ? r.subjectOther?.trim() : r.subject.trim()) && r.grade.trim()))
      const routeInstitution =
        draft.diplomaInstitution.trim()
        || draft.hecInstitution.trim()
        || draft.matureExamBody.trim()
        || draft.intlAwardingBody.trim()
        || draft.degreeUniversity.trim()
        || draft.mastersUniversity.trim()
        || validEducationRecords.map((record) => record.schoolName.trim()).join(' / ')
        || 'Not specified'
      const routeQualification =
        draft.diplomaTitle.trim()
        || draft.hecTitle.trim()
        || draft.intlQualificationName.trim()
        || draft.degreeTitle.trim()
        || draft.mastersDegreeTitle.trim()
        || draft.phdPreviousDegree.trim()
        || (usesSecondaryRoute ? 'UCE and UACE' : draft.admissionRoute.replace(/_/g, ' '))
      const routeCompletionYear = Number(
        draft.diplomaCompletionYear
        || draft.hecCompletionYear
        || draft.matureExamYear
        || draft.intlExaminationYear
        || draft.degreeGraduationYear
        || draft.mastersGraduationYear
        || (validEducationRecords.length > 0
          ? Math.max(...validEducationRecords.map((record) => Number(record.completionYear)))
          : new Date().getFullYear()),
      )
      const applicationPayload = {
        firstName: draft.firstName.trim(),
        middleName: draft.middleName.trim(),
        lastName: draft.lastName.trim(),
        email: draft.email.trim(),
        phone: formatPhone(draft.phoneCountry, draft.phoneNumber),
        dateOfBirth: draft.dateOfBirth,
        gender: draft.gender,
        nationality: draft.nationality,
        district: draft.district,
        location: draft.location,
        hasDisability: draft.hasDisability === true,
        disabilityDetails: draft.hasDisability ? draft.disabilityDetails.trim() : null,
        kinFirstName: draft.nextOfKin.firstName.trim(),
        kinMiddleName: draft.nextOfKin.middleName.trim(),
        kinLastName: draft.nextOfKin.lastName.trim(),
        kinRelationship: draft.nextOfKin.relationship,
        kinPhone: formatPhone(draft.nextOfKin.phoneCountry, draft.nextOfKin.phoneNumber),
        kinEmail: draft.nextOfKin.email.trim(),
        previousInstitution: routeInstitution,
        qualification: routeQualification,
        completionYear: routeCompletionYear,
        intake: draft.intake,
        studyMode: draft.studyMode,
        admissionRoute: draft.admissionRoute,
        diplomaInstitution: draft.diplomaInstitution.trim() || null,
        diplomaTitle: draft.diplomaTitle.trim() || null,
        diplomaClassification: draft.diplomaClassification.trim() || null,
        diplomaCompletionYear: draft.diplomaCompletionYear ? Number(draft.diplomaCompletionYear) : null,
        hecInstitution: draft.hecInstitution.trim() || null,
        hecTitle: draft.hecTitle.trim() || null,
        hecClassification: draft.hecClassification.trim() || null,
        hecCompletionYear: draft.hecCompletionYear ? Number(draft.hecCompletionYear) : null,
        matureExamBody: draft.matureExamBody.trim() || null,
        matureExamYear: draft.matureExamYear ? Number(draft.matureExamYear) : null,
        matureExamScore: draft.matureExamScore ? Number(draft.matureExamScore) : null,
        maturePassMark: draft.maturePassMark ? Number(draft.maturePassMark) : null,
        intlCountry: draft.intlCountry.trim() || null,
        intlQualificationSystem: draft.intlQualificationSystem.trim() || null,
        intlQualificationName: draft.intlQualificationName.trim() || null,
        intlAwardingBody: draft.intlAwardingBody.trim() || null,
        intlExaminationYear: draft.intlExaminationYear ? Number(draft.intlExaminationYear) : null,
        degreeUniversity: draft.degreeUniversity.trim() || null,
        degreeTitle: draft.degreeTitle.trim() || null,
        degreeField: draft.degreeField.trim() || null,
        degreeGraduationYear: draft.degreeGraduationYear ? Number(draft.degreeGraduationYear) : null,
        degreeClassification: draft.degreeClassification.trim() || null,
        specialSchemeCategory: draft.specialSchemeCategory.trim() || null,
        mastersUniversity: draft.mastersUniversity.trim() || null,
        mastersDegreeTitle: draft.mastersDegreeTitle.trim() || null,
        mastersField: draft.mastersField.trim() || null,
        mastersGraduationYear: draft.mastersGraduationYear ? Number(draft.mastersGraduationYear) : null,
        mastersClassification: draft.mastersClassification.trim() || null,
        mastersCgpa: draft.mastersCgpa ? Number(draft.mastersCgpa) : null,
        phdPreviousDegree: draft.phdPreviousDegree.trim() || null,
        phdResearchTitle: draft.phdResearchTitle.trim() || null,
        phdResearchArea: draft.phdResearchArea.trim() || null,
        phdConceptSummary: draft.phdConceptSummary.trim() || null,
        programmeChoices: draft.programmeChoices.filter(Boolean),
        academicResults: [],
        educationRecords: validEducationRecords.map((record) => ({
          level: record.level,
          schoolName: record.schoolName.trim(),
          centreNumber: record.centreNumber.trim(),
          candidateNumber: record.candidateNumber.trim(),
          completionYear: Number(record.completionYear),
          academicResults: record.academicResults.map(({ subject, subjectOther, ...result }) => ({
            ...result,
            subject: subject === otherSubjectOption ? subjectOther?.trim() ?? '' : subject,
          })),
        })),
      }
      let submittedReference: string
      let submittedToken: string
      if (accountToken) {
        const submitted = await admissionsApi.submitApplicantAccountApplication(accountToken, applicationPayload)
        submittedReference = submitted.reference
        submittedToken = accountToken
      } else {
        const submitted = await admissionsApi.submitApplication(applicationPayload)
        submittedReference = submitted.reference
        submittedToken = submitted.applicantAccessToken
      }
      sessionStorage.setItem(applicantTokenKey, submittedToken)
      sessionStorage.setItem('tims-applicant-reference', submittedReference)
      setReference(submittedReference)
      setAccessToken(submittedToken)
      setTrackToken(submittedToken)
      setCreatedAccessToken(accountToken ? '' : submittedToken)
      let response = await admissionsApi.applicantApplication(submittedReference, submittedToken)
      for (const [name, file] of documentFiles) {
        const document = response.documents.find((item) => item.name === name)
        if (!document) {
          uploadFailures.push(name)
          toast.error(`${name} could not be uploaded because it was not found on the submitted application.`)
          continue
        }
        try {
          await admissionsApi.uploadApplicantDocument(document.id, submittedToken, file)
        } catch (error) {
          uploadFailures.push(name)
          toast.error(`${name} could not be uploaded: ${error instanceof Error ? error.message : 'please retry from tracking.'}`)
        }
      }
      response = await admissionsApi.applicantApplication(submittedReference, submittedToken)
      setTracked(applicationFromApi(response))
      setMode('track')
      const feeDue = !response.applicationFeeVerified && response.applicationFeeAmount > 0
      if (feeDue) {
        setPaymentState('pending')
        setPaymentMessage(`Application fee due: ${formatApplicationFee(response.applicationFeeAmount, response.applicationFeeCurrency)}. Pay below to submit your application for admissions review.`)
      }
      const completionMessage = feeDue
        ? `Application saved. Reference ${submittedReference}. Pay ${formatApplicationFee(response.applicationFeeAmount, response.applicationFeeCurrency)} below to submit it for review.${uploadFailures.length ? ` ${uploadFailures.length} document(s) still need uploading.` : ''}`
        : uploadFailures.length
          ? `Application submitted. Reference ${submittedReference}. ${uploadFailures.length} document(s) still need uploading; see the tracking card.`
          : `Application submitted successfully. Reference ${submittedReference}.`
      if (feeDue || uploadFailures.length) {
        toast(completionMessage, { duration: 6000 })
      } else {
        toast.success(completionMessage, { duration: 6000 })
      }
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Application could not be submitted. Please retry.')
    } finally {
      submissionInProgress.current = false
      setSubmitting(false)
    }
  }
  const track = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    try {
      const token = trackToken.trim() || accessToken.trim()
      const application = await admissionsApi.applicantApplication(reference.trim(), token)
      sessionStorage.setItem('tims-applicant-reference', reference.trim())
      if (token) sessionStorage.setItem(applicantTokenKey, token)
      if (token) setAccessToken(token)
      const latest = applicationFromApi(application)
      setTracked(latest)
      setPaymentState(latest.applicationFeeVerified ? 'paid' : latest.stage === 'Pending payment' ? 'pending' : 'idle')
      setPaymentMessage('')
      toast.success('Application details loaded securely.')
    } catch (error) {
      setTracked(null)
      toast.error(error instanceof Error ? error.message : 'Application tracking failed.')
    }
  }
  const updateTracked = (response: ApiApplication, message: string) => {
    try {
      setTracked(applicationFromApi(response))
      toast.success(message)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Application update failed.')
    }
  }
  const uploadApplicantDocument = async (document: ApplicationDocument, event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    if (!file || !tracked) return
    if (file.size > 10_000_000) {
      toast.error('Documents must be smaller than 10 MB.')
      event.target.value = ''
      return
    }
    if (!document.id || !accessToken) {
      toast.error('This document cannot be updated. Verify your applicant access token.')
      event.target.value = ''
      return
    }
    try {
      await admissionsApi.uploadApplicantDocument(document.id, accessToken, file)
      const response = await admissionsApi.applicantApplication(tracked.id, accessToken)
      updateTracked(response, `${file.name} uploaded securely.`)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The document could not be uploaded.')
    } finally {
      event.target.value = ''
    }
  }
  const respondToOffer = async (accepted: boolean) => {
    if (!tracked || !accessToken) return
    try {
      const response = await admissionsApi.respondToOffer(tracked.id, accessToken, accepted)
      updateTracked(response, `Offer ${accepted ? 'accepted' : 'declined'}.`)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Your offer response could not be saved.')
    }
  }
  const confirmRegistrationProfile = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!tracked || !accessToken) return
    const form = new FormData(event.currentTarget)
    const payload = {
      firstName: String(form.get('firstName')).trim(),
      middleName: String(form.get('middleName')).trim(),
      lastName: String(form.get('lastName')).trim(),
      phone: String(form.get('phone')).trim(),
      dateOfBirth: String(form.get('dateOfBirth')),
      gender: String(form.get('gender')).trim(),
      nationality: String(form.get('nationality')).trim(),
      district: String(form.get('district')).trim(),
      location: String(form.get('location')).trim(),
      kinFirstName: String(form.get('kinFirstName')).trim(),
      kinMiddleName: String(form.get('kinMiddleName')).trim(),
      kinLastName: String(form.get('kinLastName')).trim(),
      kinRelationship: String(form.get('kinRelationship')).trim(),
      kinPhone: String(form.get('kinPhone')).trim(),
      kinEmail: String(form.get('kinEmail')).trim(),
      confirm: form.get('confirm') === 'on',
    }
    setProfileSubmitting(true)
    try {
      const response = await admissionsApi.confirmApplicantRegistrationProfile(tracked.id, accessToken, payload)
      updateTracked(response, 'Registration details confirmed. Registry can now begin central registration.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Registration details could not be confirmed.')
    } finally {
      setProfileSubmitting(false)
    }
  }
  const prepareApplicantApplicationPdf = async (recordDownload = true) => {
    if (!tracked) return
    let latest = tracked
    if (recordDownload && accessToken) {
      try {
        const refreshed = await admissionsApi.recordApplicantFormDownload(tracked.id, accessToken)
        latest = applicationFromApi(refreshed)
        setTracked(latest)
      } catch {
        // Fallback to currently loaded tracked record
      }
    }
    const inst = await admissionsApi.currentInstitution().catch(() => null)
    return {
      latest,
      pdf: await generateApplicationFormPdf(latest, inst ? {
      name: inst.name,
      address: inst.address ?? undefined,
      email: inst.email ?? undefined,
      phone: inst.phone ?? undefined,
      } : null),
    }
  }
  const downloadApplicantApplicationPdf = async () => {
    try {
      const prepared = await prepareApplicantApplicationPdf()
      if (!prepared) return
      prepared.pdf.save(applicationSummaryFileName(prepared.latest.id))
      toast.success('Official application summary downloaded.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The application summary PDF could not be generated.')
    }
  }
  const printApplicantApplicationPdf = async () => {
    try {
      const prepared = await prepareApplicantApplicationPdf(false)
      if (!prepared) return
      printApplicationSummaryPdf(prepared.pdf, prepared.latest.name)
      toast.success('Opening the application summary print dialog.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The application summary could not be prepared for printing.')
    }
  }
  const requiredTrackedDocuments = tracked?.documents.filter((document) => document.required) ?? []
  const uploadedRequiredDocuments = requiredTrackedDocuments.filter((document) => document.status === 'Received' || document.status === 'Verified').length
  return <div className="online-application-wrap">
    <Card className="online-application-card">
      {onBack && <Button type="button" variant="outline" size="sm" onClick={onBack}>Back to applicant dashboard</Button>}
      <div className="online-application-brand"><span className="online-application-mark"><GraduationCap size={20} /></span><div><div className="eyebrow">Secure applicant portal</div><h2>Apply to Peculiar Metropolitan Institute</h2><p>{accountToken ? 'Your account securely manages your applications and applicant updates.' : 'Track an existing application using your application reference.'}</p></div></div>
      {!legacyTrackingOnly && <div className="student-profile-tabs" role="group" aria-label="Applicant portal actions"><button type="button" aria-pressed={mode === 'apply'} className={mode === 'apply' ? 'active' : ''} disabled={submitting} onClick={() => { setMode('apply'); setTracked(null); setPaymentMessage(''); setPaymentState('idle') }}><Plus size={13} />New application</button><button type="button" aria-pressed={mode === 'track'} className={mode === 'track' ? 'active' : ''} disabled={submitting} onClick={() => setMode('track')}><Search size={13} />Track application</button></div>}
      {catalogError && <p className="modal-info" role="alert">{catalogError}</p>}
      {mode === 'apply' ? <OnlineApplicationWizard programmes={catalog.programmes} intakes={catalog.intakes} catalogLoading={catalogLoading} submitting={submitting} onSubmit={submitApplication} /> : <form className="online-track-form" onSubmit={track}><label>Application reference<input value={reference} onChange={(event) => setReference(event.target.value)} placeholder="e.g. APP-2026-A1B2C3D4E5F6" required /></label><label className="admissions-track-token-field">Applicant access token (needed to upload or replace documents)<input value={trackToken} onChange={(event) => setTrackToken(event.target.value)} placeholder="Paste your private access token" /></label><Button type="submit"><Search size={14} />Find application</Button></form>}
      {paymentMessage && <p className="modal-info" role="status">{paymentMessage}</p>}
      {tracked && <div className="online-track-result" role="status"><div className="online-track-result-head"><div className="online-track-result-ref"><small>APPLICATION REFERENCE</small><strong>{maskDatabaseId(tracked.id)}</strong></div><div className="online-track-result-actions"><Badge tone={stageTone(tracked.stage)}>{tracked.stage}</Badge><div className="online-download-group"><span className="online-download-caption">Official Summary</span><div className="online-summary-actions"><Button type="button" variant="outline" size="sm" onClick={() => void printApplicantApplicationPdf()} aria-label="Print application summary"><Printer size={13} /></Button><Button type="button" variant="outline" size="sm" onClick={() => void downloadApplicantApplicationPdf()} aria-label="Download application summary PDF"><Download size={13} /></Button></div></div></div></div><p>{tracked.name} · {tracked.programme} · {tracked.intake}</p>
        {(() => {
          const stages = ['Pending payment', 'Submitted', 'Screening', 'Faculty review', 'Approved', 'Offer issued', 'Accepted', 'Enrolled']
          const idx = stages.indexOf(tracked.stage)
          const stepIdx = idx >= 0 ? idx : tracked.stage === 'Documents pending' ? 2 : tracked.stage === 'Waitlisted' ? 4 : tracked.stage === 'Declined' ? 5 : 1
          const pct = Math.round(((stepIdx + 1) / stages.length) * 100)
          return (
            <div className="applicant-stage-progress" style={{ marginBottom: 14 }}>
              <div className="applicant-stage-progress-head">
                <span>Application level: <b>{tracked.stage}</b> (Step {stepIdx + 1} of {stages.length})</span>
                <span>{pct}%</span>
              </div>
              <div className="applicant-stage-progress-track"><span style={{ width: `${pct}%` }} /></div>
              <div className="applicant-stage-steps">
                {stages.map((label, i) => (
                  <span key={label} className={`applicant-stage-step${i < stepIdx ? ' is-done' : i === stepIdx ? ' is-current' : ''}`}>{label}</span>
                ))}
              </div>
            </div>
          )
        })()}
        {trackedEvaluationsError && <p className="modal-info" role="alert">{trackedEvaluationsError}</p>}
        {trackedEvaluations.length > 0 && <div className="application-results-table-wrap" role="region" aria-label="Programme eligibility results" tabIndex={0}>
          <table className="application-results-table"><caption className="visually-hidden">Eligibility and selection results for each chosen programme</caption>
            <thead><tr><th>Programme</th><th>Eligibility</th><th>Score</th><th>Rank / selection</th><th>Reason</th></tr></thead>
            <tbody>{trackedEvaluations.map((evaluation) => <tr key={evaluation.id}>
              <td>{evaluation.programmeName}</td>
              <td><Badge tone={evaluation.eligibilityStatus === 'ELIGIBLE' ? 'success' : evaluation.eligibilityStatus === 'BORDERLINE' ? 'warning' : 'danger'}>{evaluation.eligibilityStatus}</Badge></td>
              <td>{evaluation.score ?? '—'}</td>
              <td>{evaluation.programmeRank == null ? 'Not ranked' : `#${evaluation.programmeRank} · ${evaluation.selectionStatus.replace(/_/g, ' ')}`}</td>
              <td>{evaluation.summaryNote || 'No additional reason recorded.'}</td>
            </tr>)}</tbody>
          </table>
        </div>}
        {tracked.applicationFeeAmount > 0 && <div className={`online-payment-status${tracked.applicationFeeVerified ? ' is-paid' : ''}`}><div><strong>{tracked.applicationFeeVerified ? 'Application fee paid' : 'Application fee pending'}</strong><p>{tracked.applicationFeeVerified
          ? `Verified: ${formatApplicationFee(tracked.applicationFeeAmount, tracked.applicationFeeCurrency)}`
          : `Due: ${formatApplicationFee(tracked.applicationFeeAmount, tracked.applicationFeeCurrency)}. Choose card or MTN/Airtel Mobile Money in Flutterwave checkout.`}</p></div>
          {!tracked.applicationFeeVerified && tracked.stage === 'Pending payment' && <div className="online-payment-actions"><Button type="button" disabled={paymentState === 'starting' || paymentState === 'verifying'} onClick={() => void startApplicantPayment()}>{paymentState === 'starting' ? 'Preparing checkout…' : 'Pay application fee'}</Button><Button type="button" variant="outline" disabled={paymentState === 'starting' || paymentState === 'verifying'} onClick={() => void refreshApplicantPaymentStatus()}>Refresh status</Button></div>}
        </div>}
        {createdAccessToken && <div className="online-application-info"><ShieldCheck size={14} /><span>Save this private access token. It is shown only after submission and is required to track or update your application: <code>{createdAccessToken}</code></span></div>}
        {tracked.stage === 'Offer issued' && <div className="online-offer-response"><strong>Your admission offer is ready.</strong><div><Button type="button" onClick={() => respondToOffer(true)}><Check size={14} />Accept offer</Button><Button type="button" variant="outline" onClick={() => respondToOffer(false)}><X size={14} />Decline</Button></div></div>}
        {tracked.stage === 'Accepted' && (tracked.applicantProfileConfirmedAt
          ? <div className="online-application-info" role="status"><ShieldCheck size={14} /><span>{tracked.studentId
            ? centralRegistrationStatus?.status === 'REJECTED'
              ? `Registry returned your registration for follow-up: ${centralRegistrationStatus.followUpReason ?? 'Please contact Admissions for next steps.'}`
              : `Registration details confirmed. Provisional student record ${tracked.studentId} is ${centralRegistrationStatus?.status === 'VERIFIED' ? 'verified' : 'awaiting Registry verification'}; it is not active until approval.`
            : 'Your central-registration details were confirmed. Contact Admissions if you need to correct them.'}</span></div>
          : <form key={`${tracked.id}-registration-profile`} className="online-application-form" onSubmit={(event) => void confirmRegistrationProfile(event)}>
            <div className="application-section-heading"><h3>Confirm your registration details</h3><p>Review and correct these details before Registry prepares your official student record. For identity or qualification document corrections, contact Admissions.</p></div>
            <label>First name<input name="firstName" defaultValue={tracked.firstName} maxLength={80} required /></label>
            <label>Middle name<input name="middleName" defaultValue={tracked.middleName} maxLength={80} /></label>
            <label>Last name<input name="lastName" defaultValue={tracked.lastName} maxLength={80} required /></label>
            <label>Phone<PhoneNumberInput name="phone" defaultValue={tracked.phone} required /></label>
            <label>Date of birth<input name="dateOfBirth" type="date" defaultValue={tracked.dateOfBirth} required /></label>
            <label>Gender<input name="gender" defaultValue={tracked.gender} maxLength={30} required /></label>
            <label>Nationality<input name="nationality" defaultValue={tracked.nationality} maxLength={80} required /></label>
            <label>{tracked.nationality === 'Uganda' ? 'District' : 'Region / state'}
              {tracked.nationality === 'Uganda'
                ? <select name="district" defaultValue={tracked.district}>
                  <option value="">Select district</option>
                  {tracked.district && !ugandanDistricts.some((district) => district === tracked.district) && <option value={tracked.district}>{tracked.district} (current)</option>}
                  {ugandanDistricts.map((district) => <option value={district} key={district}>{district}</option>)}
                </select>
                : <input name="district" defaultValue={tracked.district} maxLength={100} />}
            </label>
            <label className="application-field-wide">Location / address<input name="location" defaultValue={tracked.location} maxLength={180} required /></label>
            <div className="application-subsection-heading"><h4>Emergency contact</h4></div>
            <label>First name<input name="kinFirstName" defaultValue={tracked.nextOfKin?.firstName} maxLength={80} required /></label>
            <label>Middle name<input name="kinMiddleName" defaultValue={tracked.nextOfKin?.middleName} maxLength={80} /></label>
            <label>Last name<input name="kinLastName" defaultValue={tracked.nextOfKin?.lastName} maxLength={80} required /></label>
            <label>Relationship<input name="kinRelationship" defaultValue={tracked.nextOfKin?.relationship} maxLength={40} required /></label>
            <label>Phone<PhoneNumberInput name="kinPhone" defaultValue={tracked.nextOfKin?.phone} required /></label>
            <label>Email<input name="kinEmail" type="email" defaultValue={tracked.nextOfKin?.email} maxLength={180} /></label>
            <label className="application-declaration application-field-wide"><input name="confirm" type="checkbox" required /> I have reviewed these details and confirm they are accurate to the best of my knowledge.</label>
            <div className="application-field-wide"><Button type="submit" disabled={profileSubmitting} loading={profileSubmitting}><Check size={14} />Confirm details</Button></div>
          </form>)}
        {!['Accepted', 'Declined', 'Rejected', 'Enrolled'].includes(tracked.stage) && <div className="online-applicant-documents"><strong>Supporting documents</strong>{tracked.documents.map((doc) => <div className="online-applicant-document" key={doc.name}><span><FileText size={14} />{doc.name}<small>{doc.fileName || doc.status}</small></span>{doc.fileName && <div className="online-applicant-uploaded" role="status"><Check size={14} aria-hidden="true" /><span className="visually-hidden">Uploaded</span></div>}<label className="student-action-button"><Upload size={12} /><span className="button-label">{doc.fileName ? 'Replace' : 'Upload'}</span><input type="file" accept=".pdf,.jpg,.jpeg,.png" onChange={(event) => uploadApplicantDocument(doc, event)} /></label></div>)}<small>{requiredTrackedDocuments.length === 0 ? 'No required documents are currently listed.' : `${uploadedRequiredDocuments}/${requiredTrackedDocuments.length} required documents uploaded. “Received” means uploaded and awaiting Admissions verification. Required documents must be verified; the application fee and other checks may also affect progression.`}</small></div>}
        <ol>{tracked.history.slice(0, 5).map((entry, index) => <li key={`${entry}-${index}`}>{entry}</li>)}</ol><p className="online-track-contact"><Mail size={13} /> Updates to {tracked.email}</p></div>}
      {mode === 'apply' && !accountToken && <p className="online-demo-disclaimer">Your application data and uploaded files are sent to the institution's admissions service. Keep your private applicant token confidential.</p>}
    </Card>
  </div>
}

function OnlineApplicationWizard({ programmes, intakes, catalogLoading, submitting, onSubmit }: {
  programmes: ApiProgramme[]
  intakes: ApiIntake[]
  catalogLoading: boolean
  submitting: boolean
  onSubmit: (draft: ApplicationDraft, documentFiles: Map<string, File>) => Promise<void>
}) {
  const [step, setStep] = useState(0)
  const [declarationAccepted, setDeclarationAccepted] = useState(false)
  const [publishedCriteria, setPublishedCriteria] = useState<Awaited<ReturnType<typeof admissionsApi.publicEligibilityCriteria>>>([])
  const [publishedCriteriaError, setPublishedCriteriaError] = useState('')
  const [publishedCriteriaLoading, setPublishedCriteriaLoading] = useState(false)
  const [documentFiles, setDocumentFiles] = useState<Map<string, File>>(new Map())
  const formRef = useRef<HTMLFormElement>(null)
  const [draft, setDraft] = useState<ApplicationDraft>({
    firstName: '', middleName: '', lastName: '', email: '', phoneCountry: 'UG', phoneNumber: '', intake: '',
    dateOfBirth: '', gender: '', hasDisability: null, disabilityDetails: '', nationality: 'Uganda', district: '', location: '',
    nextOfKin: { firstName: '', middleName: '', lastName: '', relationship: '', phoneCountry: 'UG', phoneNumber: '', email: '' },
    educationRecords: [
      { level: 'UCE', schoolName: '', centreNumber: '', candidateNumber: '', completionYear: '', academicResults: [{ subject: '', grade: '', examinationBody: 'UNEB' }] },
      { level: 'UACE', schoolName: '', centreNumber: '', candidateNumber: '', completionYear: '', academicResults: [{ subject: '', grade: '', examinationBody: 'UNEB' }] },
    ],
    programmeChoices: [''], studyMode: 'Day', admissionRoute: 'UACE_DIRECT',
    diplomaInstitution: '', diplomaTitle: '', diplomaClassification: '', diplomaCompletionYear: '',
    hecInstitution: '', hecTitle: '', hecClassification: '', hecCompletionYear: '',
    matureExamBody: '', matureExamYear: '', matureExamScore: '', maturePassMark: '',
    intlCountry: '', intlQualificationSystem: '', intlQualificationName: '', intlAwardingBody: '', intlExaminationYear: '',
    degreeUniversity: '', degreeTitle: '', degreeField: '', degreeGraduationYear: '', degreeClassification: '', specialSchemeCategory: '',
    mastersUniversity: '', mastersDegreeTitle: '', mastersField: '', mastersGraduationYear: '', mastersClassification: '', mastersCgpa: '',
    phdPreviousDegree: '', phdResearchTitle: '', phdResearchArea: '', phdConceptSummary: '',
    documents: [...requiredDocuments.map((name) => ({ name, status: 'Missing' as const, fileName: '', required: true })), { name: 'Passport photo', status: 'Missing', fileName: '', required: false }],
  })
  useEffect(() => {
    if (!draft.intake && intakes.length > 0) {
      const preferred = sessionStorage.getItem('tims-selected-intake-name') || ''
      const matched = intakes.find((i) => i.name === preferred)
      update('intake', matched ? matched.name : intakes[0].name)
      if (matched) sessionStorage.removeItem('tims-selected-intake-name')
    }
  }, [draft.intake, intakes])
  const update = <K extends keyof ApplicationDraft>(key: K, value: ApplicationDraft[K]) => setDraft((current) => ({ ...current, [key]: value }))
  const updateNextOfKin = <K extends keyof ApplicationDraft['nextOfKin']>(key: K, value: ApplicationDraft['nextOfKin'][K]) => setDraft((current) => ({ ...current, nextOfKin: { ...current.nextOfKin, [key]: value } }))
  const updateName = (key: 'firstName' | 'middleName' | 'lastName', value: string) => setDraft((current) => ({ ...current, [key]: value }))
  const updateEducationRecord = (recordIndex: number, patch: Partial<EducationRecordDraft>) => setDraft((current) => ({
    ...current,
    educationRecords: current.educationRecords.map((record, index) => index === recordIndex ? { ...record, ...patch } : record),
  }))
  const updateResult = (recordIndex: number, resultIndex: number, patch: Partial<AcademicResult>) => setDraft((current) => ({
    ...current,
    educationRecords: current.educationRecords.map((record, index) => index !== recordIndex ? record : {
      ...record,
      academicResults: record.academicResults.map((result, currentIndex) => currentIndex === resultIndex ? { ...result, ...patch } : result),
    }),
  }))
  const updateDocument = (index: number, event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    if (!file) return
    if (file.size > 10_000_000) {
      toast.error('Documents must be smaller than 10 MB.')
      event.target.value = ''
      return
    }
    update('documents', draft.documents.map((document, currentIndex) => currentIndex === index ? { ...document, status: 'Received', fileName: file.name } : document))
    setDocumentFiles((current) => new Map(current).set(draft.documents[index].name, file))
    event.target.value = ''
    toast.success(`${file.name} selected for secure upload.`)
  }
  const updateProgrammeChoice = (index: number, value: string) => update('programmeChoices',
    draft.programmeChoices.map((choice, currentIndex) => currentIndex === index ? value : choice))
  const addProgrammeChoice = () => {
    if (draft.programmeChoices.length < 6) update('programmeChoices', [...draft.programmeChoices, ''])
  }
  const removeProgrammeChoice = (index: number) => update('programmeChoices', draft.programmeChoices.filter((_, currentIndex) => currentIndex !== index))
  const selectedIntake = intakes.find((intake) => intake.name === draft.intake)
  const intakeCapacities = selectedIntake?.programmeCapacities ?? []
  const availableProgrammes = programmes.filter((programme) => intakeCapacities.some((capacity) => capacity.programmeId === programme.id))
  useEffect(() => {
    if (!draft.intake) {
      setPublishedCriteria([])
      setPublishedCriteriaError('')
      return
    }
    let active = true
    setPublishedCriteriaLoading(true)
    setPublishedCriteriaError('')
    void admissionsApi.publicEligibilityCriteria(draft.intake, draft.admissionRoute).then((rows) => {
      if (active) setPublishedCriteria(rows)
    }).catch((error: unknown) => {
      if (!active) return
      setPublishedCriteria([])
      setPublishedCriteriaError(error instanceof Error ? error.message : 'Published entry requirements could not be loaded.')
    }).finally(() => { if (active) setPublishedCriteriaLoading(false) })
    return () => { active = false }
  }, [draft.admissionRoute, draft.intake])
  const changeIntake = (name: string) => {
    update('intake', name)
    const availableIds = new Set(intakes.find((intake) => intake.name === name)?.programmeCapacities.map((capacity) => capacity.programmeId) ?? [])
    update('programmeChoices', draft.programmeChoices.map((choice) => availableIds.has(choice) ? choice : ''))
  }
  const continueStep = () => {
    if (!formRef.current?.reportValidity()) return
    if (step === 2) {
      const selectedChoices = draft.programmeChoices.filter(Boolean)
      if (selectedChoices.length === 0 || selectedChoices.length !== new Set(selectedChoices).size) {
        toast.error('Choose at least one different programme and set your priority order.')
        return
      }
    }
    if (step === 1 && (draft.admissionRoute === 'UACE_DIRECT' || draft.admissionRoute === 'SPECIAL_ENTRY') && draft.educationRecords.some((record) =>
      !record.academicResults.some((result) =>
        (result.subject === otherSubjectOption ? result.subjectOther?.trim() : result.subject.trim()) && result.grade.trim()))) {
      toast.error('Add at least one subject and grade for both UCE and UACE.')
      return
    }
    if (step === 3 && draft.documents.some((document) => document.required && !document.fileName)) {
      toast.error('Attach each required document before continuing.')
      return
    }
    setStep((current) => Math.min(current + 1, 4))
  }
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (submitting) return
    if (!formRef.current?.reportValidity()) return
    if (!declarationAccepted) {
      toast.error('Confirm the declaration before submitting your application.')
      return
    }
    void onSubmit(draft, documentFiles)
  }
  const steps = ['Personal details', 'Education & results', 'Programme choice', 'Documents', 'Review & submit']

  return <div className="application-wizard">
    <ol className="application-stepper" aria-label="Application steps">
      {steps.map((label, index) => <li className={`${index === step ? 'current' : ''} ${index < step ? 'complete' : ''}`} key={label}>
        <button type="button" aria-current={index === step ? 'step' : undefined} disabled={index > step || submitting} onClick={() => setStep(index)}><span>{index < step ? <Check size={13} /> : index + 1}</span><small>{label}</small></button>
      </li>)}
    </ol>
    <form id="online-application-form" ref={formRef} className="online-application-form application-step-form" aria-busy={submitting} onSubmit={submit}>
      {step === 0 && <section className="application-step-content">
        <div className="application-section-heading"><h3>Personal and contact details</h3><p>Enter your legal identity and a reliable contact address.</p></div>
        <ApplicationField label="First name" icon={UserRound}><input autoComplete="given-name" value={draft.firstName} onChange={(event) => updateName('firstName', event.target.value)} required /></ApplicationField>
        <ApplicationField label="Middle name" icon={UserRound} optional><input autoComplete="additional-name" value={draft.middleName} onChange={(event) => updateName('middleName', event.target.value)} /></ApplicationField>
        <ApplicationField label="Last name" icon={UserRound}><input autoComplete="family-name" value={draft.lastName} onChange={(event) => updateName('lastName', event.target.value)} required /></ApplicationField>
        <ApplicationField label="Email address" icon={Mail}><input type="email" autoComplete="email" value={draft.email} onChange={(event) => update('email', event.target.value)} required /></ApplicationField>
        <ApplicationField label="Phone number"><PhoneNumberInput
          value={formatPhone(draft.phoneCountry, draft.phoneNumber)}
          defaultCountry={draft.phoneCountry}
          className="application-phone-fields"
          required
          onChange={(value) => {
            const parts = splitPhoneNumber(value, draft.phoneCountry)
            update('phoneCountry', parts.country)
            update('phoneNumber', parts.number)
          }}
        /></ApplicationField>
        <ApplicationField label="Date of birth" icon={CalendarDays}><input type="date" value={draft.dateOfBirth} onChange={(event) => update('dateOfBirth', event.target.value)} required /></ApplicationField>
        <ApplicationField label="Gender" icon={UserRound}><select value={draft.gender} onChange={(event) => update('gender', event.target.value)} required><option value="">Select gender</option><option>Female</option><option>Male</option></select></ApplicationField>
        <ApplicationField label="Do you have a disability or need accessibility support?" icon={ShieldCheck}>
          <select value={draft.hasDisability === null ? '' : draft.hasDisability ? 'yes' : 'no'} onChange={(event) => {
            const hasDisability = event.target.value === 'yes'
            update('hasDisability', event.target.value ? hasDisability : null)
            if (!hasDisability) update('disabilityDetails', '')
          }} required>
            <option value="">Select yes or no</option>
            <option value="yes">Yes</option>
            <option value="no">No</option>
          </select>
        </ApplicationField>
        {draft.hasDisability && <>
          <ApplicationField className="application-field-wide" label="Please describe your disability or accessibility support needs" icon={ShieldCheck}>
            <textarea rows={3} maxLength={1000} value={draft.disabilityDetails} onChange={(event) => update('disabilityDetails', event.target.value)} placeholder="Share the support or accommodations you may need during your studies." required />
          </ApplicationField>
          <p className="application-accessibility-note application-field-wide">Share only information relevant to planning support. This response will be included in your application for the admissions team to review.</p>
        </>}
        <ApplicationField label="Nationality" icon={Globe2}><select autoComplete="country-name" value={draft.nationality} onChange={(event) => update('nationality', event.target.value)} required><option value="">Select country</option>{phoneCountries.map((country) => <option key={country.code}>{country.name}</option>)}</select></ApplicationField>
        <ApplicationField label={draft.nationality === 'Uganda' ? 'District' : 'Region / state (optional)'} icon={Building2}>{draft.nationality === 'Uganda'
          ? <select autoComplete="address-level1" value={draft.district} onChange={(event) => update('district', event.target.value)} required><option value="">Select district</option>{ugandanDistricts.map((district) => <option key={district}>{district}</option>)}</select>
          : <input autoComplete="address-level1" value={draft.district} onChange={(event) => update('district', event.target.value)} />}</ApplicationField>
        <ApplicationField label="Location (village, town or area)" icon={MapPin}><input autoComplete="address-level2" value={draft.location} onChange={(event) => update('location', event.target.value)} required /></ApplicationField>
        <ApplicationField label="Admission route" icon={ShieldCheck}><select value={draft.admissionRoute} onChange={(event) => update('admissionRoute', event.target.value)} required><option value="UACE_DIRECT">UACE Direct Entry</option><option value="DIPLOMA_ENTRY">Diploma Holders Entry</option><option value="HEC_ENTRY">Higher Education Certificate Entry</option><option value="MATURE_AGE_ENTRY">Mature Age Entry</option><option value="INTERNATIONAL_ENTRY">International Entry</option><option value="DEGREE_HOLDERS_ENTRY">Degree Holders Entry</option><option value="SPECIAL_ENTRY">Special Entry</option><option value="MASTERS_ENTRY">Master's Entry</option><option value="PHD_ENTRY">PhD Entry</option><option value="POSTGRAD_CERT_ENTRY">Postgraduate Certificate</option><option value="POSTGRAD_DIPLOMA_ENTRY">Postgraduate Diploma</option><option value="STAFF_STUDY_ENTRY">Staff Study Application</option></select></ApplicationField>
        {draft.admissionRoute === 'DIPLOMA_ENTRY' && <>
          <ApplicationField label="Diploma awarding institution" icon={Building2}><input value={draft.diplomaInstitution} onChange={(event) => update('diplomaInstitution', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Diploma title" icon={GraduationCap}><input value={draft.diplomaTitle} onChange={(event) => update('diplomaTitle', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Diploma classification" icon={BadgeCheck}><select value={draft.diplomaClassification} onChange={(event) => update('diplomaClassification', event.target.value)} required><option value="">Select classification</option><option>Credit</option><option>Second Class</option><option>Pass</option></select></ApplicationField>
          <ApplicationField label="Completion year" icon={CalendarDays}><input type="number" min="1990" max="2100" value={draft.diplomaCompletionYear} onChange={(event) => update('diplomaCompletionYear', event.target.value)} required /></ApplicationField>
        </>}
        {draft.admissionRoute === 'HEC_ENTRY' && <>
          <ApplicationField label="HEC awarding institution" icon={Building2}><input value={draft.hecInstitution} onChange={(event) => update('hecInstitution', event.target.value)} required /></ApplicationField>
          <ApplicationField label="HEC title" icon={GraduationCap}><input value={draft.hecTitle} onChange={(event) => update('hecTitle', event.target.value)} required /></ApplicationField>
          <ApplicationField label="HEC classification" icon={BadgeCheck}><select value={draft.hecClassification} onChange={(event) => update('hecClassification', event.target.value)} required><option value="">Select classification</option><option>Credit</option><option>Pass</option></select></ApplicationField>
          <ApplicationField label="Completion year" icon={CalendarDays}><input type="number" min="1990" max="2100" value={draft.hecCompletionYear} onChange={(event) => update('hecCompletionYear', event.target.value)} required /></ApplicationField>
        </>}
        {draft.admissionRoute === 'MATURE_AGE_ENTRY' && <>
          <ApplicationField label="Examination body" icon={Building2}><input value={draft.matureExamBody} onChange={(event) => update('matureExamBody', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Examination year" icon={CalendarDays}><input type="number" min="1990" max="2100" value={draft.matureExamYear} onChange={(event) => update('matureExamYear', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Examination score" icon={BadgeCheck}><input type="number" step="0.01" value={draft.matureExamScore} onChange={(event) => update('matureExamScore', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Required pass mark" icon={BadgeCheck}><input type="number" step="0.01" value={draft.maturePassMark} onChange={(event) => update('maturePassMark', event.target.value)} required /></ApplicationField>
        </>}
        {draft.admissionRoute === 'INTERNATIONAL_ENTRY' && <>
          <ApplicationField label="Country of education" icon={Globe2}><input value={draft.intlCountry} onChange={(event) => update('intlCountry', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Qualification system" icon={GraduationCap}><input value={draft.intlQualificationSystem} onChange={(event) => update('intlQualificationSystem', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Qualification name" icon={GraduationCap}><input value={draft.intlQualificationName} onChange={(event) => update('intlQualificationName', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Awarding body" icon={Building2}><input value={draft.intlAwardingBody} onChange={(event) => update('intlAwardingBody', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Examination year" icon={CalendarDays}><input type="number" min="1990" max="2100" value={draft.intlExaminationYear} onChange={(event) => update('intlExaminationYear', event.target.value)} required /></ApplicationField>
        </>}
        {draft.admissionRoute === 'DEGREE_HOLDERS_ENTRY' && <>
          <ApplicationField label="Previous university" icon={Building2}><input value={draft.degreeUniversity} onChange={(event) => update('degreeUniversity', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Degree title" icon={GraduationCap}><input value={draft.degreeTitle} onChange={(event) => update('degreeTitle', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Field of study" icon={GraduationCap}><input value={draft.degreeField} onChange={(event) => update('degreeField', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Graduation year" icon={CalendarDays}><input type="number" min="1990" max="2100" value={draft.degreeGraduationYear} onChange={(event) => update('degreeGraduationYear', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Degree classification" icon={BadgeCheck}><input value={draft.degreeClassification} onChange={(event) => update('degreeClassification', event.target.value)} required /></ApplicationField>
        </>}
        {draft.admissionRoute === 'SPECIAL_ENTRY' && <>
          <ApplicationField label="Special scheme category" icon={ShieldCheck}><input value={draft.specialSchemeCategory} onChange={(event) => update('specialSchemeCategory', event.target.value)} required /></ApplicationField>
        </>}
        {draft.admissionRoute === 'MASTERS_ENTRY' && <>
          <ApplicationField label="Previous university" icon={Building2}><input value={draft.mastersUniversity} onChange={(event) => update('mastersUniversity', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Bachelor's degree title" icon={GraduationCap}><input value={draft.mastersDegreeTitle} onChange={(event) => update('mastersDegreeTitle', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Field of study" icon={GraduationCap}><input value={draft.mastersField} onChange={(event) => update('mastersField', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Graduation year" icon={CalendarDays}><input type="number" min="1990" max="2100" value={draft.mastersGraduationYear} onChange={(event) => update('mastersGraduationYear', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Degree classification" icon={BadgeCheck}><input value={draft.mastersClassification} onChange={(event) => update('mastersClassification', event.target.value)} required /></ApplicationField>
          <ApplicationField label="CGPA (optional)" icon={BadgeCheck}><input type="number" step="0.01" value={draft.mastersCgpa} onChange={(event) => update('mastersCgpa', event.target.value)} /></ApplicationField>
        </>}
        {draft.admissionRoute === 'PHD_ENTRY' && <>
          <ApplicationField label="Previous degree" icon={GraduationCap}><input value={draft.phdPreviousDegree} onChange={(event) => update('phdPreviousDegree', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Research title" icon={GraduationCap}><input value={draft.phdResearchTitle} onChange={(event) => update('phdResearchTitle', event.target.value)} required /></ApplicationField>
          <ApplicationField label="Research area" icon={GraduationCap}><input value={draft.phdResearchArea} onChange={(event) => update('phdResearchArea', event.target.value)} required /></ApplicationField>
          <ApplicationField className="application-field-wide" label="Concept summary" icon={ShieldCheck}><textarea rows={4} value={draft.phdConceptSummary} onChange={(event) => update('phdConceptSummary', event.target.value)} required /></ApplicationField>
        </>}
        <div className="application-subsection-heading"><h4>Next of kin / emergency contact</h4></div>
        <ApplicationField label="First name" icon={UsersRound}><input value={draft.nextOfKin.firstName} onChange={(event) => updateNextOfKin('firstName', event.target.value)} required /></ApplicationField>
        <ApplicationField label="Middle name" icon={UsersRound} optional><input value={draft.nextOfKin.middleName} onChange={(event) => updateNextOfKin('middleName', event.target.value)} /></ApplicationField>
        <ApplicationField label="Last name" icon={UsersRound}><input value={draft.nextOfKin.lastName} onChange={(event) => updateNextOfKin('lastName', event.target.value)} required /></ApplicationField>
        <ApplicationField label="Relationship" icon={UsersRound}><select value={draft.nextOfKin.relationship} onChange={(event) => updateNextOfKin('relationship', event.target.value)} required><option value="">Select relationship</option><option>Parent</option><option>Guardian</option><option>Spouse</option><option>Sibling</option><option>Relative</option><option>Other</option></select></ApplicationField>
        <ApplicationField label="Phone number"><PhoneNumberInput
          value={formatPhone(draft.nextOfKin.phoneCountry, draft.nextOfKin.phoneNumber)}
          defaultCountry={draft.nextOfKin.phoneCountry}
          className="application-phone-fields"
          required
          onChange={(value) => {
            const parts = splitPhoneNumber(value, draft.nextOfKin.phoneCountry)
            updateNextOfKin('phoneCountry', parts.country)
            updateNextOfKin('phoneNumber', parts.number)
          }}
        /></ApplicationField>
        <ApplicationField label="Email address" icon={Mail} optional><input type="email" value={draft.nextOfKin.email} onChange={(event) => updateNextOfKin('email', event.target.value)} /></ApplicationField>
      </section>}
      {step === 1 && <section className="application-step-content">
        {(draft.admissionRoute === 'UACE_DIRECT' || draft.admissionRoute === 'SPECIAL_ENTRY') ? <>
        <div className="application-section-heading"><h3>O-Level and A-Level education</h3><p>Enter both UNEB examination records as printed on your results slips. Centre and candidate numbers together form your UNEB index number.</p></div>
        <datalist id="ugandan-secondary-schools">{ugandanSecondarySchoolOptions.map((school) => <option key={`${school.unebCentreNumber ?? 'other'}-${school.name}`} value={school.name}>{school.name} · {school.district}{school.unebCentreNumber ? ` · ${school.unebCentreNumber}` : ' · centre code not listed'}</option>)}</datalist>
        {draft.educationRecords.map((record, recordIndex) => <section className="application-education-record application-field-wide" key={record.level}>
          <div className="application-subsection-heading"><div><h4>{record.level === 'UCE' ? 'O-Level · Uganda Certificate of Education (UCE)' : 'A-Level · Uganda Advanced Certificate of Education (UACE)'}</h4><p>Use the school and index details from the results slip.</p></div></div>
          <ApplicationField label="School (search suggestions or type the name)" icon={Building2}>
            <input list="ugandan-secondary-schools" value={record.schoolName} onChange={(event) => {
              const schoolName = event.target.value
              const school = findUgandanSecondarySchool(schoolName)
              updateEducationRecord(recordIndex, {
                schoolName,
                centreNumber: school?.unebCentreNumber ?? '',
              })
            }} autoComplete="off" placeholder="e.g. Kololo High School" required />
          </ApplicationField>
          <ApplicationField label={findUgandanSecondarySchool(record.schoolName)?.unebCentreNumber ? `UNEB centre number (${findUgandanSecondarySchool(record.schoolName)?.sourceYear} list)` : 'UNEB centre number (check results slip)'} icon={Building2}>
            <input value={record.centreNumber} onChange={(event) => updateEducationRecord(recordIndex, { centreNumber: event.target.value.toUpperCase() })} placeholder="e.g. U2444" required />
          </ApplicationField>
          <ApplicationField label="Your UNEB personal candidate number" icon={UserRound}><input inputMode="numeric" value={record.candidateNumber} onChange={(event) => updateEducationRecord(recordIndex, { candidateNumber: event.target.value.replace(/\D/g, '') })} placeholder="e.g. 005" required /></ApplicationField>
          <ApplicationField label="Examination year" icon={CalendarDays}><select value={record.completionYear} onChange={(event) => updateEducationRecord(recordIndex, { completionYear: event.target.value })} required><option value="">Select year</option>{educationYears.map((year) => <option key={year} value={year}>{year}</option>)}</select></ApplicationField>
          {record.centreNumber && record.candidateNumber && <p className="application-index-preview application-field-wide">UNEB index number: <strong>{record.centreNumber}/{record.candidateNumber}</strong></p>}
          <div className="application-subsection-heading application-field-wide"><div><h4>Subjects and grades</h4><p>Choose a common subject or select “Not listed” and enter it as shown on your UNEB results slip.</p></div><Button type="button" variant="outline" size="sm" disabled={record.academicResults.length >= 30} onClick={() => updateEducationRecord(recordIndex, { academicResults: [...record.academicResults, { subject: '', grade: '', examinationBody: 'UNEB' }] })}><Plus size={13} />Add subject</Button></div>
          {record.academicResults.map((result, resultIndex) => <div className="application-result-row application-field-wide" key={`${record.level}-${resultIndex}`}>
            <ApplicationField label="Subject" icon={BookOpen}>
              <select value={result.subject === otherSubjectOption ? otherSubjectOption : ugandanSecondarySubjects[record.level].includes(result.subject) ? result.subject : result.subject ? otherSubjectOption : ''} onChange={(event) => updateResult(recordIndex, resultIndex, event.target.value === otherSubjectOption ? { subject: otherSubjectOption, subjectOther: '' } : { subject: event.target.value, subjectOther: undefined })} required>
                <option value="">Select a subject</option>
                {ugandanSecondarySubjects[record.level].map((subject) => <option key={subject} value={subject}>{subject}</option>)}
                <option value={otherSubjectOption}>Not listed (specify)</option>
              </select>
              {result.subject === otherSubjectOption && <input aria-label="Enter subject name" placeholder="Enter subject as shown on results slip" value={result.subjectOther ?? ''} onChange={(event) => updateResult(recordIndex, resultIndex, { subjectOther: event.target.value })} required />}
            </ApplicationField>
            <ApplicationField label="Grade" icon={Award}><select value={result.grade} onChange={(event) => updateResult(recordIndex, resultIndex, { grade: event.target.value })} required><option value="">Select grade</option>{['A', 'B', 'C', 'D', 'E', 'O', 'F', '1', '2', '3', '4', '5', '6', '7', '8', '9'].map((grade) => <option key={grade}>{grade}</option>)}</select></ApplicationField>
            <button type="button" className="application-remove-result" aria-label={`Remove ${record.level} subject ${resultIndex + 1}`} disabled={record.academicResults.length === 1} onClick={() => updateEducationRecord(recordIndex, { academicResults: record.academicResults.filter((_, currentIndex) => currentIndex !== resultIndex) })}><Trash2 size={14} /></button>
          </div>)}
        </section>)}
        <div className="online-application-info application-field-wide"><ShieldCheck size={14} /><span>The shared school search includes UNEB centre codes from a <a href={unebCentreDirectorySource} target="_blank" rel="noreferrer">2014 centre list</a> and suggestions from the <a href={ugandanSchoolDirectorySource} target="_blank" rel="noreferrer">Ministry of Education and Sports register</a>. The UNEB list may be outdated or incomplete: verify the displayed centre number against your results slip. If your school is not listed, type its name and enter the centre number manually. Enter only your personal candidate number when the centre code is correct.</span></div>
        </> : <div className="application-field-wide" style={{ display: 'grid', gap: 12 }}>
          <div className="application-section-heading"><h3>Route qualification &amp; academic background</h3><p>Your application is configured for <strong>{draft.admissionRoute.replace(/_/g, ' ')}</strong>. UACE subject weighting does not apply to this route.</p></div>
          <div className="online-application-info"><ShieldCheck size={14} /><span>Attach your relevant certificates, transcripts, and supporting evidence in the Documents step. Admissions will evaluate your qualification against the approved {draft.admissionRoute.replace(/_/g, ' ').toLowerCase()} rules.</span></div>
        </div>}
      </section>}
      {step === 2 && <section className="application-step-content">
        <div className="application-section-heading"><h3>Programme and intake selection</h3><p>Rank up to six available programmes. Admissions reviews your first choice before considering lower preferences.</p></div>
        {programmes.length === 0 && (catalogLoading
          ? <div className="admissions-inline-loading" role="status" aria-label="Loading programme options"><Skeleton className="skeleton-form-line" /></div>
          : <EmptyNotice>No active programmes are available. Please contact admissions before applying.</EmptyNotice>)}
        {programmes.length > 0 && availableProgrammes.length === 0 && !catalogLoading && <EmptyNotice>The selected intake has no programme capacity configured yet.</EmptyNotice>}
        <div className="application-programme-toolbar application-field-wide">
          <ApplicationField label="Intake" icon={CalendarDays}><select value={draft.intake} onChange={(event) => changeIntake(event.target.value)} required disabled={intakes.length === 0 || catalogLoading}><option value="">Select an open intake</option>{intakes.map((intake) => <option key={intake.id} value={intake.name}>{intake.name} · {intake.applicationFeeAmount > 0 ? formatApplicationFee(intake.applicationFeeAmount, 'UGX') : 'No application fee'}</option>)}</select></ApplicationField>
          {draft.programmeChoices.length < 6 && <Button type="button" size="sm" onClick={addProgrammeChoice} disabled={availableProgrammes.length <= draft.programmeChoices.filter(Boolean).length}><Plus size={13} />Add programme choice ({draft.programmeChoices.length}/6)</Button>}
        </div>
        {selectedIntake && <div className="online-application-info application-field-wide"><ShieldCheck size={14} /><span>{selectedIntake.applicationFeeAmount > 0
          ? `Application fee: ${formatApplicationFee(selectedIntake.applicationFeeAmount, 'UGX')}. Choose card or MTN/Airtel Mobile Money in Flutterwave checkout. The application is submitted for review only after payment is verified.`
          : 'There is no application fee for this intake; your application will be submitted immediately after you complete the form.'}</span></div>}
        <div className="application-programme-mode-row application-field-wide">
          {draft.programmeChoices.slice(0, 1).map((choice, index) => <div className="application-choice-row" key={`choice-${index}`}>
            <ApplicationField label={`Programme choice ${index + 1}`} icon={GraduationCap} optional={index > 0}>
              <select value={choice} onChange={(event) => updateProgrammeChoice(index, event.target.value)} required={index === 0} disabled={availableProgrammes.length === 0}>
                <option value="">Select a programme</option>{availableProgrammes.map((programme) => {
                  const capacity = intakeCapacities.find((item) => item.programmeId === programme.id)
                  return <option key={programme.id} value={programme.id} disabled={draft.programmeChoices.some((selected, selectedIndex) => selectedIndex !== index && selected === programme.id)}>{programme.name} · {programme.code} ({capacity?.applications ?? 0}/{capacity?.seatCapacity ?? 0} applications/seats)</option>
                })}
              </select>
            </ApplicationField>
            {draft.programmeChoices.length > 1 && <button type="button" className="application-remove-result" aria-label={`Remove programme choice ${index + 1}`} onClick={() => removeProgrammeChoice(index)}><Trash2 size={14} /></button>}
          </div>)}
          <ApplicationField label="Study mode" icon={Clock3}><select value={draft.studyMode} onChange={(event) => update('studyMode', event.target.value)} required><option>Day</option><option>Evening</option><option>Weekend</option><option>Distance</option></select></ApplicationField>
        </div>
        {draft.programmeChoices.slice(1).map((choice, offset) => {
          const index = offset + 1
          return <div className="application-choice-row application-field-wide" key={`choice-${index}`}>
            <ApplicationField label={`Programme choice ${index + 1}`} icon={GraduationCap} optional>
              <select value={choice} onChange={(event) => updateProgrammeChoice(index, event.target.value)} disabled={availableProgrammes.length === 0}>
                <option value="">Select a programme</option>{availableProgrammes.map((programme) => {
                  const capacity = intakeCapacities.find((item) => item.programmeId === programme.id)
                  return <option key={programme.id} value={programme.id} disabled={draft.programmeChoices.some((selected, selectedIndex) => selectedIndex !== index && selected === programme.id)}>{programme.name} · {programme.code} ({capacity?.applications ?? 0}/{capacity?.seatCapacity ?? 0} applications/seats)</option>
                })}
              </select>
            </ApplicationField>
            <button type="button" className="application-remove-result" aria-label={`Remove programme choice ${index + 1}`} onClick={() => removeProgrammeChoice(index)}><Trash2 size={14} /></button>
          </div>
        })}
        <section className="application-field-wide">
          <div className="application-section-heading"><h3>Published entry requirements</h3>
            <p>Only approved rules are shown. Applicants can view them before submitting.</p></div>
          {publishedCriteriaLoading && <p role="status">Loading approved requirements…</p>}
          {publishedCriteriaError && <p className="modal-info" role="alert">{publishedCriteriaError}</p>}
          {!publishedCriteriaLoading && !publishedCriteriaError && draft.programmeChoices.filter(Boolean).length === 0
            && <p className="settings-muted-copy">Choose a programme to view its active entry requirements.</p>}
          {!publishedCriteriaLoading && !publishedCriteriaError && draft.programmeChoices.filter(Boolean).map((programmeId, index) => {
            const programme = programmes.find((item) => item.id === programmeId)
            const rules = publishedCriteria.find((item) => item.programmeId === programmeId)
            return <div className="online-application-info" key={`${programmeId}-${index}`}>
              <ShieldCheck size={14} />
              <span><strong>{programme?.name ?? `Choice ${index + 1}`}: </strong>
                {rules
                  ? rules.admissionScheme === 'UACE_DIRECT'
                    ? `Minimum score ${rules.minimumScore}; ${rules.minimumSubjects} distinct graded subjects, ${rules.minimumUcePasses} UCE passes, and ${rules.minimumUacePrincipalPasses} UACE principal passes${rules.essentialSubjects.length ? `; essential subjects: ${rules.essentialSubjects.join(', ')}` : ''}. ${rules.sameSittingRequired ? 'UACE results must be from one sitting. ' : ''}Selection is ${rules.selectionMethod === 'FIRST_COME' ? 'first come' : 'merit ranked'}; approved criteria v${rules.version}.${rules.requirementNotes ? ` Additional requirements: ${rules.requirementNotes}` : ''}`
                    : rules.admissionScheme === 'MATURE_AGE_ENTRY'
                      ? `Mature-age exam pass required; minimum age ${rules.minimumMatureAge}, exam validity ${rules.matureExamValidityYears} year(s). Approved criteria v${rules.version}.${rules.requirementNotes ? ` Additional requirements: ${rules.requirementNotes}` : ''}`
                      : `${rules.requirementNotes || "Admissions will review this route's qualification and supporting evidence against the approved policy."} Approved criteria v${rules.version}.`
                  : 'No approved programme-specific rules are currently published for this route. Admissions will assess your submitted qualifications under the applicable route policy.'}
              </span>
            </div>
          })}
        </section>
        {intakes.length === 0 && !catalogLoading && <EmptyNotice>There are no open intakes at this time.</EmptyNotice>}
      </section>}
      {step === 3 && <section className="application-step-content">
        <div className="application-section-heading"><h3>Supporting documents</h3><p>Attach readable scans or photos. Required documents are marked and uploaded securely when you submit.</p></div>
        {draft.documents.map((document, index) => <div className="application-upload-row" key={document.name}>
          <div className="application-upload-label"><FileText size={17} /><span><strong>{document.name}{document.required && <em>Required</em>}{document.fileName && <span className="application-upload-check" role="status"><Check size={12} aria-hidden="true" /><span className="visually-hidden">Ready to upload</span></span>}</strong><small>{document.fileName || 'PDF, JPG or PNG · max 10 MB'}</small></span></div>
          <label className="student-action-button application-file-picker"><Upload size={13} /><span className="button-label">{document.fileName ? 'Replace file' : 'Choose file'}</span><input type="file" accept=".pdf,.jpg,.jpeg,.png" onChange={(event) => updateDocument(index, event)} /></label>
        </div>)}
        <div className="online-application-info"><ShieldCheck size={14} /><span>Files are transmitted over the configured API and stored in private admissions storage.</span></div>
      </section>}
      {step === 4 && <section className="application-step-content">
        <div className="application-section-heading"><h3>Review your application</h3><p>Check your details before sending this application to admissions.</p></div>
        <div className="application-review-grid">
          <section><h4>Personal details</h4><dl><dt>First name</dt><dd>{draft.firstName}</dd><dt>Middle name</dt><dd>{draft.middleName || 'Not provided'}</dd><dt>Last name</dt><dd>{draft.lastName}</dd><dt>Email / phone</dt><dd>{draft.email} · {formatPhone(draft.phoneCountry, draft.phoneNumber)}</dd><dt>Date of birth</dt><dd>{draft.dateOfBirth}</dd><dt>Disability / support</dt><dd>{draft.hasDisability ? `Yes — ${draft.disabilityDetails}` : 'No'}</dd><dt>Nationality</dt><dd>{draft.nationality}</dd><dt>District</dt><dd>{draft.district}</dd><dt>Location</dt><dd>{draft.location}</dd><dt>Next of kin</dt><dd>{[draft.nextOfKin.firstName, draft.nextOfKin.middleName, draft.nextOfKin.lastName].filter(Boolean).join(' ')} · {draft.nextOfKin.relationship} · {formatPhone(draft.nextOfKin.phoneCountry, draft.nextOfKin.phoneNumber)}</dd></dl></section>
          <section className="application-review-wide"><h4>Education and examination results</h4>{draft.educationRecords.map((record) => <div className="application-review-record" key={record.level}>
            <strong>{record.level === 'UCE' ? 'O-Level · Uganda Certificate of Education (UCE)' : 'A-Level · Uganda Advanced Certificate of Education (UACE)'}</strong>
            <div className="application-results-table-wrap" role="region" aria-label={`${record.level} subjects and examination details`} tabIndex={0}>
              <table className="application-results-table"><caption className="visually-hidden">{record.level} subjects and related examination information</caption><thead><tr><th scope="col">School</th><th scope="col">Year</th><th scope="col">UNEB index</th><th scope="col">Subject</th><th scope="col">Grade</th><th scope="col">Examination body</th></tr></thead><tbody>{record.academicResults.map((result, index) => <tr key={`${record.level}-${index}`}><td>{record.schoolName}</td><td>{record.completionYear}</td><td>{record.centreNumber}/{record.candidateNumber}</td><td>{result.subject === otherSubjectOption ? result.subjectOther : result.subject}</td><td>{result.grade}</td><td>{result.examinationBody || 'Not provided'}</td></tr>)}</tbody></table>
            </div>
          </div>)}</section>
          <section className="application-review-wide"><h4>Programme choices</h4><div className="application-results-table-wrap" role="region" aria-label="Programme choices and study details" tabIndex={0}>
            <table className="application-results-table"><caption className="visually-hidden">Programme choices, faculty, duration, intake and study mode</caption><thead><tr><th scope="col">Priority</th><th scope="col">Programme</th><th scope="col">Faculty</th><th scope="col">Duration</th><th scope="col">Intake</th><th scope="col">Study mode</th></tr></thead><tbody>{draft.programmeChoices.filter(Boolean).map((id, index) => {
              const programme = programmes.find((item) => item.id === id)
              return <tr key={id}><td>{index + 1}</td><td>{programme ? `${programme.name} · ${programme.code}` : id}</td><td>{programme?.faculty || 'Not provided'}</td><td>{programme?.durationYears ? `${programme.durationYears} ${programme.durationYears === 1 ? 'year' : 'years'}` : 'Not provided'}</td><td>{draft.intake}</td><td>{draft.studyMode}</td></tr>
            })}</tbody></table>
          </div></section>
          <section className="application-review-documents"><h4>Documents</h4>{draft.documents.map((document) => <p key={document.name}><FileText size={13} />{document.name}: {document.fileName || 'Not attached'}{document.fileName && <span className="application-upload-check" role="status"><Check size={12} aria-hidden="true" /><span className="visually-hidden">Ready to upload</span></span>}{document.required && !document.fileName && <em>Required</em>}</p>)}</section>
        </div>
        <label className="application-declaration"><input type="checkbox" checked={declarationAccepted} onChange={(event) => setDeclarationAccepted(event.target.checked)} required /><span>I confirm that the information and results provided are accurate and authorize the institution to verify them.</span></label>
      </section>}
    </form>
    <div className="application-step-actions">
      <Button type="button" variant="ghost" disabled={step === 0 || submitting} onClick={() => setStep((current) => Math.max(current - 1, 0))}><ChevronLeft size={14} />Previous</Button>
      <span>Step {step + 1} of {steps.length}</span>
      {step < 4 ? <Button type="button" onClick={continueStep}>Continue<ChevronRight size={14} /></Button> : <Button type="submit" form="online-application-form" loading={submitting}>{submitting ? 'Submitting application...' : <><Check size={14} />Submit application</>}</Button>}
    </div>
  </div>
}

function ApplicationField({ label, icon: Icon, children, className = '', optional = false }: { label: string; icon?: LucideIcon; children: ReactNode; className?: string; optional?: boolean }) {
  return <label className={`application-field ${className}`}>
    <span className="application-field-label">{label}{optional && <small>Optional</small>}</span>
    <span className={`application-input-control${Icon ? '' : ' application-input-control-no-icon'}`}>{Icon && <span className="application-input-icon"><Icon size={15} aria-hidden="true" /></span>}{children}</span>
  </label>
}

function ApplicationActionDialog({ application, path, onClose, onPrintSummary, onDownloadSummary, onStageChange, onMatriculate, onClearanceChange }: {
  application: Application
  path: string
  onClose: () => void
  onPrintSummary: () => void
  onDownloadSummary: () => void
  onStageChange: (stage: ApplicationStage, history: string, choiceId?: string, expiresOn?: string) => void
  onMatriculate: () => void
  onClearanceChange: (updated: Application) => void
}) {
  const isReview = path === '/admissions/applicant-review'
  const isOffer = path === '/admissions/offers-decisions'
  const isMatriculation = path === '/admissions/matriculation'
  const [offerChoiceId, setOfferChoiceId] = useState(() => application.offeredProgrammeChoiceId ?? application.programmeChoices?.[0]?.id ?? '')
  const defaultDeadline = new Date()
  defaultDeadline.setDate(defaultDeadline.getDate() + 30)
  const [offerExpiresOn, setOfferExpiresOn] = useState(() => application.offerExpiresOn ?? defaultDeadline.toISOString().slice(0, 10))
      const toggleClearance = async (identityVerified: boolean, feesCleared: boolean) => {
    if (!application.recordId) return
    try {
      const updated = applicationFromApi(await admissionsApi.updateClearance(application.recordId, identityVerified, feesCleared, 'Clearance updated'))
      onClearanceChange(updated)
      toast.success('Clearance updated.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Clearance update failed.')
    }
  }
  const nextStage = (stage: ApplicationStage, message: string, choiceId?: string, expiresOn?: string) => onStageChange(stage, message, choiceId, expiresOn)
  const issueOffer = () => {
    if (!offerChoiceId || !offerExpiresOn) {
      toast.error('Choose an offered programme and response deadline.')
      return
    }
    nextStage('Offer issued', 'Admission offer issued', offerChoiceId, offerExpiresOn)
  }
  const acceptOffer = () => nextStage('Accepted', 'Offer acceptance recorded by Admissions')
  const decisionActions = isReview
    ? <><Button type="button" variant="outline" onClick={() => nextStage('Documents pending', 'Requested outstanding documents')}><FileText size={14} />Request documents</Button><Button type="button" variant="outline" onClick={() => nextStage('Rejected', 'Application declined at review')}><X size={14} />Reject</Button>{application.stage === 'Submitted' ? <Button type="button" onClick={() => nextStage('Screening', 'Initial application screening started')}><ScanSearch size={14} />Start screening</Button> : application.stage === 'Screening' ? <Button type="button" onClick={() => nextStage('Faculty review', 'Passed initial screening; sent to faculty')}><Check size={14} />Pass to faculty</Button> : application.stage === 'Faculty review' ? <Button type="button" onClick={() => nextStage('Approved', 'Faculty approved applicant for an admission offer')}><BadgeCheck size={14} />Approve for offer</Button> : null}</>
    : isOffer
      ? ['Accepted', 'Declined'].includes(application.stage) ? null : <>{['Approved', 'Offer issued'].includes(application.stage) && application.stage === 'Approved' && <Button type="button" variant="outline" onClick={() => nextStage('Waitlisted', 'Applicant added to waitlist')}><CalendarDays size={14} />Waitlist</Button>}{application.stage === 'Offer issued' ? <><Button type="button" variant="outline" onClick={() => nextStage('Declined', 'Applicant declined the offer')}><X size={14} />Record decline</Button><Button type="button" onClick={acceptOffer}><Check size={14} />Record acceptance</Button></> : ['Documents pending', 'Screening'].includes(application.stage) && application.offeredProgrammeChoiceId ? <Button type="button" onClick={acceptOffer}><Check size={14} />Record acceptance</Button> : application.stage === 'Waitlisted' ? <><Button type="button" variant="outline" onClick={() => nextStage('Rejected', 'Waitlist place closed')}><X size={14} />Close waitlist</Button><Button type="button" onClick={issueOffer}><BadgeCheck size={14} />Issue offer</Button></> : application.stage === 'Approved' ? <Button type="button" onClick={issueOffer}><BadgeCheck size={14} />Issue offer</Button> : null}</>
      : null
  const previousEducation = application.previousEducation ?? []
  const academicResults = application.academicResults ?? []
  const requiredDocumentsForApplication = application.documents.filter((document) => document.required)
  const documentsUploaded = requiredDocumentsForApplication.filter((document) => Boolean(document.fileName)).length
  const documentsVerified = requiredDocumentsForApplication.filter((document) => document.status === 'Verified').length
  const documentsRequired = requiredDocumentsForApplication.length
  const canStartCentralRegistration = application.stage === 'Accepted'
    && Boolean(application.applicantProfileConfirmedAt) && !application.studentId && !application.duplicateFlagged
  const initials = application.name.split(/\s+/).filter(Boolean).slice(0, 2).map((part) => part[0]).join('').toUpperCase()
  const [evaluations, setEvaluations] = useState<Awaited<ReturnType<typeof admissionsApi.applicationEvaluations>>>([])
  const [proposals, setProposals] = useState<Awaited<ReturnType<typeof admissionsApi.researchProposals>>>([])
  const [supervisors, setSupervisors] = useState<Awaited<ReturnType<typeof admissionsApi.supervisorProfiles>>>([])
  const [assignments, setAssignments] = useState<Awaited<ReturnType<typeof admissionsApi.supervisorAssignments>>>([])
  const [hdReviews, setHdReviews] = useState<Awaited<ReturnType<typeof admissionsApi.higherDegreesReviews>>>([])
  const [appeals, setAppeals] = useState<Awaited<ReturnType<typeof admissionsApi.applicationAppeals>>>([])
  const [deferments, setDeferments] = useState<Awaited<ReturnType<typeof admissionsApi.applicationDeferments>>>([])
  const [staffStudies, setStaffStudies] = useState<Awaited<ReturnType<typeof admissionsApi.staffStudyApplications>>>([])
  const [pgReload, setPgReload] = useState(0)
  const [documentPreview, setDocumentPreview] = useState<{ fileName: string; file: Blob } | null>(null)
  const [previewingDocumentId, setPreviewingDocumentId] = useState<string | null>(null)
  const [documentPreviewError, setDocumentPreviewError] = useState('')
  const [admissionLetterDownloading, setAdmissionLetterDownloading] = useState(false)
  const offeredProgramme = application.programmeChoices?.find((choice) =>
    choice.id === application.offeredProgrammeChoiceId)

  const previewApplicationDocument = async (documentId: string, fileName: string) => {
    if (!application.recordId) return
    setPreviewingDocumentId(documentId)
    setDocumentPreviewError('')
    try {
      const file = await admissionsApi.downloadStaffDocument(application.recordId, documentId)
      setDocumentPreview({ fileName, file })
    } catch (error) {
      setDocumentPreviewError(error instanceof Error ? error.message : 'The document preview could not be loaded.')
    } finally {
      setPreviewingDocumentId(null)
    }
  }

  const downloadAdmissionLetter = async () => {
    if (!application.recordId) return
    setAdmissionLetterDownloading(true)
    try {
      const file = await admissionsApi.downloadStaffAdmissionLetter(application.recordId)
      const url = URL.createObjectURL(file)
      const link = document.createElement('a')
      link.href = url
      link.download = `${application.id}-Provisional-Admission-Letter.pdf`
      document.body.append(link)
      link.click()
      link.remove()
      window.setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The provisional admission letter could not be downloaded.')
    } finally {
      setAdmissionLetterDownloading(false)
    }
  }

  useEffect(() => {
    if (!application.recordId) return
    let active = true
    const id = application.recordId
    void Promise.all([
      admissionsApi.applicationEvaluations(id).catch(() => []),
      admissionsApi.researchProposals(id).catch(() => []),
      admissionsApi.supervisorProfiles().catch(() => []),
      admissionsApi.supervisorAssignments(id).catch(() => []),
      admissionsApi.higherDegreesReviews(id).catch(() => []),
      admissionsApi.applicationAppeals(id).catch(() => []),
      admissionsApi.applicationDeferments(id).catch(() => []),
      admissionsApi.staffStudyApplications(id).catch(() => []),
    ]).then(([evalRows, propRows, supList, assignRows, hdRows, appealRows, deferRows, staffStudyRows]) => {
      if (!active) return
      setEvaluations(evalRows)
      setProposals(propRows)
      setSupervisors(supList)
      setAssignments(assignRows)
      setHdReviews(hdRows)
      setAppeals(appealRows)
      setDeferments(deferRows)
      setStaffStudies(staffStudyRows)
    })
    return () => { active = false }
  }, [application.recordId, pgReload])

  const sectionLinks = [
    ['application-personal', 'Personal'],
    ['application-programme', 'Programme'],
    ['application-kin', 'Emergency contact'],
    ['application-education', 'Education & results'],
    ['application-documents', 'Documents'],
    ['application-exceptions', 'Appeals & deferments'],
    ['application-history', 'History'],
  ]
  const navigateToSection = (sectionId: string) => document.getElementById(sectionId)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  return <>
  <ModalShell variant="drawer" className="application-details-modal" title={isMatriculation ? 'Central registration' : isReview ? 'Applicant review' : isOffer ? 'Offer decision' : 'Application details'} description={`${maskDatabaseId(application.id)} · Submitted application record`} onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}><X size={14} />Close</Button><Button type="button" variant="outline" onClick={onPrintSummary}><Printer size={14} /><span className="button-label">Print Summary</span></Button><Button type="button" variant="outline" onClick={onDownloadSummary}><Download size={14} /><span className="button-label">Download PDF</span></Button>{isOffer && ['Approved', 'Waitlisted'].includes(application.stage) && <div className="application-offer-controls"><label>Offer programme<select value={offerChoiceId} onChange={(event) => setOfferChoiceId(event.target.value)} required><option value="">Select a programme</option>{application.programmeChoices?.map((choice) => <option key={choice.id} value={choice.id}>Choice {choice.priority}: {choice.name}</option>)}</select></label><label>Response deadline<input type="date" min={new Date().toISOString().slice(0, 10)} value={offerExpiresOn} onChange={(event) => setOfferExpiresOn(event.target.value)} required /></label></div>}<div className="application-detail-actions">{decisionActions}</div>{isMatriculation && canStartCentralRegistration && <Button type="button" onClick={onMatriculate}><GraduationCap size={14} />Start central registration</Button>}</>}>
    <div className="application-details">
      <nav className="application-details-nav" aria-label="Application detail sections">{sectionLinks.map(([id, label]) => <button type="button" key={id} onClick={() => navigateToSection(id)}>{label}</button>)}</nav>
      <section className="application-details-hero">
        <span className="application-details-avatar">{initials || <UserRound size={20} />}</span>
        <div className="application-details-hero-copy"><h3>{application.name}</h3><span>{application.email}{application.phone ? ` · ${application.phone}` : ''}</span><div><Badge tone={stageTone(application.stage)}>{application.stage}</Badge><span className="application-details-reference">{maskDatabaseId(application.id)}</span></div></div>
        <div className="application-details-doc-summary">
          <strong>{documentsUploaded}/{documentsRequired} uploaded</strong>
          <span>{documentsVerified}/{documentsRequired} verified by Admissions</span>
        </div>
      </section>
      {application.offeredProgrammeChoiceId && <Card style={{
        padding: 18,
        border: '2px solid #0f766e',
        background: 'linear-gradient(135deg, #f0fdfa, #ffffff 70%)',
        display: 'flex',
        justifyContent: 'space-between',
        alignItems: 'center',
        gap: 16,
        flexWrap: 'wrap',
      }}>
        <div>
          <Badge tone="success">Provisional admission offer</Badge>
          <h3 style={{ margin: '8px 0 4px', fontSize: 21, lineHeight: 1.25, color: '#0f172a' }}>
            {offeredProgramme?.name ?? application.programme}
          </h3>
          <p style={{ margin: 0, color: '#475569', fontSize: 13 }}>
            {application.stage} · {application.intake}
            {application.offerExpiresOn ? ` · Respond by ${application.offerExpiresOn}` : ''}
            {application.offerConditional ? ' · Conditional' : ' · Unconditional'}
          </p>
          {application.offerConditional && application.offerConditions && <p style={{ margin: '6px 0 0', color: '#475569', fontSize: 13 }}>
            Conditions: {application.offerConditions}
          </p>}
        </div>
        {application.stage === 'Accepted' && <Button type="button" variant="outline" loading={admissionLetterDownloading} onClick={() => void downloadAdmissionLetter()}>
          <Download size={14} /> Download provisional letter
        </Button>}
      </Card>}
      <section className="application-details-section">
        <div className="student-section-heading"><ShieldCheck size={15} /><h3>Review readiness</h3></div>
        <dl className="application-details-grid">
          <ApplicationDetailField label="Applicant profile">
            {application.applicantProfileConfirmedAt
              ? `Confirmed ${new Date(application.applicantProfileConfirmedAt).toLocaleString()}`
              : 'Awaiting applicant confirmation'}
          </ApplicationDetailField>
          <ApplicationDetailField label="Duplicate check">
            {application.duplicateFlagged ? 'Flagged for review' : 'No duplicate flag recorded'}
          </ApplicationDetailField>
          <ApplicationDetailField label="Central registration">
            {canStartCentralRegistration
              ? 'Ready to start'
              : application.studentId
                ? 'Already linked to a student record'
                : application.duplicateFlagged
                  ? 'Blocked until the duplicate flag is resolved'
                  : application.stage !== 'Accepted'
                    ? `Not available at current stage · ${application.stage}`
                    : 'Waiting for applicant profile confirmation'}
          </ApplicationDetailField>
        </dl>
      </section>
      <section id="application-personal" className="application-details-section"><div className="student-section-heading"><UserRound size={15} /><h3>Personal details</h3></div><dl className="application-details-grid">
        <ApplicationDetailField label="First name">{application.firstName || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Middle name">{application.middleName || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Last name">{application.lastName || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Email">{application.email || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Phone">{application.phone || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Date of birth">{application.dateOfBirth || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Gender">{application.gender || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Disability / accessibility support">{application.hasDisability === true ? `Yes${application.disabilityDetails ? ` — ${application.disabilityDetails}` : ''}` : application.hasDisability === false ? 'No' : 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Nationality">{application.nationality || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="District">{application.district || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Location">{application.location || application.address || 'Not provided'}</ApplicationDetailField>
      </dl></section>
      <section id="application-programme" className="application-details-section"><div className="student-section-heading"><GraduationCap size={15} /><h3>Programme choice</h3></div>
        {(application.programmeChoices ?? []).length > 0
          ? <div className="application-results-table-wrap" role="region" aria-label="Programme choices and study details" tabIndex={0}><table className="application-results-table"><caption className="visually-hidden">Programme choices, faculty, duration and study mode</caption><thead><tr><th scope="col">Priority</th><th scope="col">Programme</th><th scope="col">Faculty</th><th scope="col">Duration</th><th scope="col">Study mode</th></tr></thead><tbody>{application.programmeChoices?.map((choice) => <tr key={choice.id}><td>{choice.priority}</td><td>{choice.name} · {choice.code}</td><td>{choice.faculty || 'Not provided'}</td><td>{choice.durationYears ? `${choice.durationYears} ${choice.durationYears === 1 ? 'year' : 'years'}` : 'Not provided'}</td><td>{application.studyMode || 'Not provided'}</td></tr>)}</tbody></table></div>
          : <dl className="application-details-grid"><ApplicationDetailField label="Programme">{application.programme || 'Not provided'}</ApplicationDetailField></dl>}
        <dl className="application-details-grid">
        <ApplicationDetailField label="Intake">{application.intake}</ApplicationDetailField><ApplicationDetailField label="Study mode">{application.studyMode || 'Not provided'}</ApplicationDetailField>
        <ApplicationDetailField label="Current stage"><Badge tone={stageTone(application.stage)}>{application.stage}</Badge></ApplicationDetailField>{application.studentId && <ApplicationDetailField label="Student ID">{application.studentId}</ApplicationDetailField>}
        </dl>
        {evaluations.length > 0 && <div className="application-results-table-wrap" style={{ marginTop: 12 }} role="region" aria-label="Per-choice eligibility breakdown" tabIndex={0}>
          <table className="application-results-table">
            <thead><tr><th>Programme choice</th><th>Eligibility</th><th>Score</th><th>A-Level / O-Level / Scheme</th><th>Version &amp; note</th></tr></thead>
            <tbody>{evaluations.map((ev) => <tr key={ev.id}>
              <td>{ev.programmeName}</td>
              <td><Badge tone={ev.eligibilityStatus === 'ELIGIBLE' ? 'success' : ev.eligibilityStatus === 'BORDERLINE' ? 'warning' : 'danger'}>{ev.eligibilityStatus}</Badge></td>
              <td>{ev.score ?? '—'}</td>
              <td>{ev.aLevelWeight ?? 0} / {ev.oLevelWeight ?? 0} / +{ev.schemeAdjustment ?? 0}</td>
              <td>{ev.criteriaVersion ? `v${ev.criteriaVersion}` : '—'}{ev.summaryNote ? ` · ${ev.summaryNote}` : ''}</td>
            </tr>)}</tbody>
          </table>
        </div>}
      </section>
      <section id="application-kin" className="application-details-section"><div className="student-section-heading"><UsersRound size={15} /><h3>Next of kin / emergency contact</h3></div><dl className="application-details-grid">
        <ApplicationDetailField label="Name">{[application.nextOfKin?.firstName, application.nextOfKin?.middleName, application.nextOfKin?.lastName].filter(Boolean).join(' ') || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Relationship">{application.nextOfKin?.relationship || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Phone">{application.nextOfKin?.phone || 'Not provided'}</ApplicationDetailField><ApplicationDetailField label="Email">{application.nextOfKin?.email || 'Not provided'}</ApplicationDetailField>
      </dl></section>
      <section id="application-education" className="application-details-section"><div className="student-section-heading"><BookOpen size={15} /><h3>Previous education & results</h3></div>
        {application.educationRecords && application.educationRecords.length > 0
          ? application.educationRecords.map((record) => <div className="application-education-item" key={record.level}>
            <strong>{record.level === 'UCE' ? 'O-Level · UCE' : 'A-Level · UACE'}</strong>
            <div className="application-results-table-wrap" role="region" aria-label={`${record.level} subjects and examination details`} tabIndex={0}><table className="application-results-table"><caption className="visually-hidden">{record.level} subjects and examination details</caption><thead><tr><th scope="col">School</th><th scope="col">Year</th><th scope="col">UNEB index</th><th scope="col">Subject</th><th scope="col">Grade</th><th scope="col">Examination body</th></tr></thead><tbody>{record.academicResults.map((result, index) => <tr key={`${result.subject}-${index}`}><td>{record.schoolName}</td><td>{record.completionYear}</td><td>{record.centreNumber}/{record.candidateNumber}</td><td>{result.subject}</td><td>{result.grade}</td><td>{result.examinationBody || 'Not provided'}</td></tr>)}</tbody></table></div>
          </div>)
          : <>{previousEducation.length > 0 ? <div className="application-education-list">{previousEducation.map((education, index) => <div className="application-education-item" key={`${education.institution}-${index}`}><strong>{education.qualification || 'Qualification not specified'}</strong><span>{education.institution || 'Institution not specified'}</span><small>Completed {education.completionYear || 'year not provided'}</small></div>)}</div> : <EmptyNotice>No previous education details were included.</EmptyNotice>}
            <div className="application-results-table-wrap" role="region" aria-label="Applicant academic results" tabIndex={0}><table className="application-results-table"><caption className="visually-hidden">Applicant academic results</caption><thead><tr><th scope="col">Level</th><th scope="col">Subject</th><th scope="col">Grade</th><th scope="col">Examination body</th></tr></thead><tbody>{academicResults.length > 0 ? academicResults.map((result, index) => <tr key={`${result.subject}-${index}`}><td>{result.level || 'Not provided'}</td><td>{result.subject}</td><td>{result.grade}</td><td>{result.examinationBody || 'Not provided'}</td></tr>) : <TableEmptyRow colSpan={4} message="No academic results recorded." />}</tbody></table></div></>}
      </section>
      <section id="application-documents" className="application-details-section"><div className="student-section-heading"><FileText size={15} /><h3>Supporting documents</h3><span className="application-details-section-count">{application.documents.length}</span></div><div className="application-details-document-list">
        {application.documents.length > 0 ? application.documents.map((document) => <div className="application-details-document" key={document.name}><span className="application-details-document-icon"><FileText size={15} /></span><span className="application-details-document-copy"><strong>{document.name}{document.required && <small>Required</small>}</strong><span>{document.fileName || 'No file attached'}</span></span><Badge tone={document.status === 'Verified' ? 'success' : document.status === 'Received' ? 'info' : 'warning'}>{document.status}</Badge>{application.recordId && document.id && document.fileName && <Button type="button" variant="outline" size="sm" loading={previewingDocumentId === document.id} disabled={previewingDocumentId !== null} onClick={() => void previewApplicationDocument(document.id!, document.fileName!)}><Eye size={12} />Preview</Button>}</div>) : <EmptyNotice>No documents are recorded for this application.</EmptyNotice>}
      </div>{documentPreviewError && <p className="live-form-error" role="alert">{documentPreviewError}</p>}</section>
      {isMatriculation && <section id="application-clearance" className="student-profile-section"><div className="student-section-heading"><ShieldCheck size={15} /><h3>Central registration status</h3></div>{application.studentId
        ? <p className="modal-info"><GraduationCap size={14} />Pending Registry review · provisional student record {application.studentId}. Final activation and the ENROLLED admissions stage follow Registry and finance approval.</p>
        : <><div className="admissions-clearance-list"><span>Applicant profile: {application.applicantProfileConfirmedAt ? 'Confirmed' : 'Not yet confirmed'}</span><span>{documentsVerified}/{documentsRequired} required documents currently verified</span>{application.duplicateFlagged && <span>Potential duplicate: resolve the duplicate review before starting.</span>}</div><div className="admissions-clearance-list" style={{ marginTop: 8 }}><label><input type="checkbox" checked={application.identityVerified} onChange={(event) => void toggleClearance(event.target.checked, application.feesCleared)} /> Identity verified</label><label><input type="checkbox" checked={application.feesCleared} onChange={(event) => void toggleClearance(application.identityVerified, event.target.checked)} /> Fees cleared</label></div><p className="modal-info"><GraduationCap size={14} />Starting registration creates a pending student record. Registry verifies the source documents and finance policy before activation.</p></>}</section>}
      <section id="application-postgraduate" className="application-details-section">
        <div className="student-section-heading"><GraduationCap size={15} /><h3>Postgraduate &amp; research workflow</h3></div>
        {proposals.length > 0 ? <div className="application-details-document-list" style={{ marginBottom: 10 }}>
          {proposals.map((p) => <div className="application-details-document" key={p.id}>
            <span className="application-details-document-copy"><strong>{p.title}</strong><span>{p.researchArea || 'Research area not specified'}{p.conceptSummary ? ` — ${p.conceptSummary}` : ''}</span></span>
            <Badge tone={p.status === 'APPROVED' ? 'success' : p.status === 'REJECTED' ? 'danger' : 'info'}>{p.status}</Badge>
          </div>)}
        </div> : <EmptyNotice>No research proposals recorded yet.</EmptyNotice>}
        {application.recordId && <form className="modal-form-grid" style={{ marginTop: 10 }} onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          const el = e.currentTarget
          void admissionsApi.saveResearchProposal(application.recordId!, {
            title: String(form.get('title')).trim(),
            researchArea: String(form.get('researchArea')).trim() || undefined,
            conceptSummary: String(form.get('conceptSummary')).trim() || undefined,
            status: String(form.get('status')),
          }).then(() => { toast.success('Research proposal recorded.'); el.reset(); setPgReload((k) => k + 1) })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not save proposal.'))
        }}>
          <label>Proposal title<input name="title" required placeholder="e.g. AI-driven crop disease detection" /></label>
          <label>Status<select name="status" defaultValue="SUBMITTED"><option value="SUBMITTED">Submitted</option><option value="UNDER_REVIEW">Under review</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option></select></label>
          <label>Research area<input name="researchArea" placeholder="e.g. Computer Vision" /></label>
          <label>Concept summary<input name="conceptSummary" placeholder="Brief problem & methodology summary" /></label>
          <div className="modal-form-wide"><Button type="submit" size="sm" variant="outline"><Plus size={13} />Record proposal</Button></div>
        </form>}

        {assignments.length > 0 && <div className="application-details-document-list" style={{ marginTop: 12 }}>
          {assignments.map((a) => <div className="application-details-document" key={a.id}>
            <span className="application-details-document-copy"><strong>Supervisor: {a.supervisorName}</strong><span>Assigned {new Date(a.createdAt).toLocaleDateString()}</span></span>
            <Badge tone={a.status === 'CONFIRMED' ? 'success' : 'info'}>{a.status}</Badge>
          </div>)}
        </div>}
        {application.recordId && supervisors.length > 0 && <form className="modal-form-grid" style={{ marginTop: 10 }} onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.assignSupervisor(application.recordId!, {
            supervisorId: String(form.get('supervisorId')),
            status: String(form.get('status')),
          }).then(() => { toast.success('Supervisor assigned.'); setPgReload((k) => k + 1) })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not assign supervisor.'))
        }}>
          <label>Assign supervisor<select name="supervisorId" required defaultValue=""><option value="" disabled>Select supervisor</option>{supervisors.map((s) => <option key={s.id} value={s.id}>{s.name} (max {s.maxStudents})</option>)}</select></label>
          <label>Assignment status<select name="status" defaultValue="PROPOSED"><option value="PROPOSED">Proposed</option><option value="CONFIRMED">Confirmed</option></select></label>
          <div className="modal-form-wide"><Button type="submit" size="sm" variant="outline"><Plus size={13} />Assign supervisor</Button></div>
        </form>}

        {hdReviews.length > 0 && <div className="application-details-document-list" style={{ marginTop: 12 }}>
          {hdReviews.map((r) => <div className="application-details-document" key={r.id}>
            <span className="application-details-document-copy"><strong>{r.committee}</strong><span>{r.comments || 'No committee comments'}</span></span>
            <Badge tone={r.decision === 'APPROVED' || r.decision === 'RECOMMENDED' ? 'success' : 'warning'}>{r.decision}</Badge>
          </div>)}
        </div>}
        {application.recordId && <form className="modal-form-grid" style={{ marginTop: 10 }} onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          const el = e.currentTarget
          void admissionsApi.addHigherDegreesReview(application.recordId!, {
            committee: String(form.get('committee')),
            decision: String(form.get('decision')),
            comments: String(form.get('comments')).trim() || undefined,
          }).then(() => { toast.success('Committee review recorded.'); el.reset(); setPgReload((k) => k + 1) })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not record review.'))
        }}>
          <label>Committee<select name="committee" defaultValue="FACULTY_HDC"><option value="DEPARTMENT_HDC">Department HDC</option><option value="FACULTY_HDC">Faculty HDC</option><option value="GRADUATE_SCHOOL">Graduate School</option><option value="SENATE">Senate</option></select></label>
          <label>Decision<select name="decision" defaultValue="RECOMMENDED"><option value="RECOMMENDED">Recommended</option><option value="REVISIONS_REQUIRED">Revisions required</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option></select></label>
          <label className="modal-form-wide">Comments<input name="comments" placeholder="Committee recommendation or conditions" /></label>
          <div className="modal-form-wide"><Button type="submit" size="sm" variant="outline"><Plus size={13} />Log HDC decision</Button></div>
        </form>}

        {staffStudies.length > 0 && <div className="application-details-document-list" style={{ marginTop: 12 }}>
          {staffStudies.map((s) => <div className="application-details-document" key={s.id} style={{ flexWrap: 'wrap', gap: 8 }}>
            <span className="application-details-document-copy">
              <strong>Staff Study · {s.staffNumber ?? 'No staff #'} ({s.department ?? 'Department'})</strong>
              <span>{s.jobTitle ?? 'Staff'} · Study leave: {s.requestsStudyLeave ? 'Yes' : 'No'} · Financial support: {s.requestsFinancialSupport ? 'Yes' : 'No'}</span>
            </span>
            <Badge tone={s.status === 'HR_APPROVED' || s.status === 'FINANCE_APPROVED' ? 'success' : s.status === 'REJECTED' ? 'danger' : 'info'}>{s.status}</Badge>
            {application.recordId && s.status !== 'FINANCE_APPROVED' && s.status !== 'REJECTED' && (
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                {s.status === 'SUBMITTED' && <Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.decideStaffStudyApplication(application.recordId!, s.id, { status: 'HOD_RECOMMENDED' }).then(() => { toast.success('HOD recommendation recorded.'); setPgReload((k) => k + 1) }).catch((err) => toast.error(err instanceof Error ? err.message : 'Failed'))}>HOD Recommend</Button>}
                {(s.status === 'SUBMITTED' || s.status === 'HOD_RECOMMENDED') && <Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.decideStaffStudyApplication(application.recordId!, s.id, { status: 'HR_APPROVED' }).then(() => { toast.success('HR approval recorded.'); setPgReload((k) => k + 1) }).catch((err) => toast.error(err instanceof Error ? err.message : 'Failed'))}>HR Approve</Button>}
                {s.status === 'HR_APPROVED' && <Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.decideStaffStudyApplication(application.recordId!, s.id, { status: 'FINANCE_APPROVED' }).then(() => { toast.success('Finance sponsorship approved.'); setPgReload((k) => k + 1) }).catch((err) => toast.error(err instanceof Error ? err.message : 'Failed'))}>Finance Approve</Button>}
                <Button type="button" size="sm" variant="ghost" onClick={() => void admissionsApi.decideStaffStudyApplication(application.recordId!, s.id, { status: 'REJECTED' }).then(() => { toast.success('Staff study rejected.'); setPgReload((k) => k + 1) }).catch((err) => toast.error(err instanceof Error ? err.message : 'Failed'))}>Reject</Button>
              </div>
            )}
          </div>)}
        </div>}
        {application.recordId && application.admissionRoute === 'STAFF_STUDY_ENTRY' && staffStudies.length === 0 && (
          <form className="modal-form-grid" style={{ marginTop: 10 }} onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            const el = e.currentTarget
            void admissionsApi.saveStaffStudyApplication(application.recordId!, {
              staffNumber: String(form.get('staffNumber')).trim(),
              jobTitle: String(form.get('jobTitle')).trim(),
              department: String(form.get('department')).trim(),
              requestsStudyLeave: form.get('requestsStudyLeave') === 'on',
              requestsFinancialSupport: form.get('requestsFinancialSupport') === 'on',
            }).then(() => { toast.success('Staff study record saved.'); el.reset(); setPgReload((k) => k + 1) })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not save staff study record.'))
          }}>
            <label>Staff number<input name="staffNumber" required placeholder="e.g. COM001" /></label>
            <label>Job title<input name="jobTitle" required placeholder="e.g. Assistant Lecturer" /></label>
            <label>Department<input name="department" required placeholder="e.g. Computer Science" /></label>
            <div style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
              <label className="modal-checkbox"><input type="checkbox" name="requestsStudyLeave" /> Requests study leave</label>
              <label className="modal-checkbox"><input type="checkbox" name="requestsFinancialSupport" /> Requests sponsorship</label>
            </div>
            <div className="modal-form-wide"><Button type="submit" size="sm" variant="outline"><Plus size={13} />Record staff study details</Button></div>
          </form>
        )}
      </section>

      <section id="application-exceptions" className="application-details-section">
        <div className="student-section-heading"><ShieldCheck size={15} /><h3>Appeals &amp; deferments</h3></div>
        {(appeals.length > 0 || deferments.length > 0) ? <div className="application-details-document-list" style={{ marginBottom: 10 }}>
          {appeals.map((a) => <div className="application-details-document" key={a.id}>
            <span className="application-details-document-copy"><strong>Appeal</strong><span>{a.reason}</span></span>
            <Badge tone={a.status === 'APPROVED' ? 'success' : a.status === 'REJECTED' ? 'danger' : 'warning'}>{a.status}</Badge>
          </div>)}
          {deferments.map((d) => <div className="application-details-document" key={d.id}>
            <span className="application-details-document-copy"><strong>Deferment</strong><span>{d.reason}</span></span>
            <Badge tone={d.status === 'APPROVED' ? 'success' : d.status === 'REJECTED' ? 'danger' : 'warning'}>{d.status}</Badge>
          </div>)}
        </div> : <EmptyNotice>No appeals or deferments recorded.</EmptyNotice>}
        {application.recordId && <div className="modal-form-grid" style={{ marginTop: 10 }}>
          <form onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            const el = e.currentTarget
            void admissionsApi.saveApplicationAppeal(application.recordId!, {
              reason: String(form.get('reason')).trim(),
              status: String(form.get('status')),
            }).then(() => { toast.success('Appeal recorded.'); el.reset(); setPgReload((k) => k + 1) })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not record appeal.'))
          }} style={{ display: 'grid', gap: 8 }}>
            <label>Appeal reason<input name="reason" required placeholder="e.g. Grade remarking submitted" /></label>
            <label>Status<select name="status" defaultValue="SUBMITTED"><option value="SUBMITTED">Submitted</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option></select></label>
            <Button type="submit" size="sm" variant="outline"><Plus size={13} />Record appeal</Button>
          </form>
          <form onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            const el = e.currentTarget
            void admissionsApi.saveApplicationDeferment(application.recordId!, {
              reason: String(form.get('reason')).trim(),
              status: String(form.get('status')),
            }).then(() => { toast.success('Deferment recorded.'); el.reset(); setPgReload((k) => k + 1) })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not record deferment.'))
          }} style={{ display: 'grid', gap: 8 }}>
            <label>Deferment reason<input name="reason" required placeholder="e.g. Deferring entry to next intake" /></label>
            <label>Status<select name="status" defaultValue="SUBMITTED"><option value="SUBMITTED">Submitted</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option></select></label>
            <Button type="submit" size="sm" variant="outline"><Plus size={13} />Record deferment</Button>
          </form>
        </div>}
      </section>

      <section id="application-history" className="application-details-section"><div className="student-section-heading"><CalendarDays size={15} /><h3>Application history</h3></div>{application.historyEvents?.length ? <ol className="admissions-history">{application.historyEvents.map((event, index) => <li key={`${event.occurredAt}-${index}`}><strong>{event.stage}</strong>{event.message && ` — ${event.message}`}<small> · {new Date(event.occurredAt).toLocaleString()} · {event.actorType.replace(/_/g, ' ').toLowerCase()}{event.actorUserId ? ` · Actor ID ${maskDatabaseId(event.actorUserId)}` : ''}</small></li>)}</ol> : application.history.length > 0 ? <ol className="admissions-history">{application.history.map((item, index) => <li key={`${item}-${index}`}>{item}</li>)}</ol> : <EmptyNotice>No history entries are recorded.</EmptyNotice>}</section>
    </div>
  </ModalShell>
  {documentPreview && <DocumentPreviewModal title="Applicant document preview" fileName={documentPreview.fileName} contentType={documentPreview.file.type} file={documentPreview.file} onClose={() => setDocumentPreview(null)} />}
  </>
}

function EditApplicationDrawer({ application, onClose, onSave }: {
  application: Application
  onClose: () => void
  onSave: (updated: Application) => void
}) {
  const [form, setForm] = useState({
    firstName: application.firstName, middleName: application.middleName, lastName: application.lastName,
    email: application.email, phone: application.phone, gender: application.gender,
    nationality: application.nationality, district: application.district, location: application.location,
    kinFirstName: application.nextOfKin?.firstName ?? '', kinMiddleName: application.nextOfKin?.middleName ?? '',
    kinLastName: application.nextOfKin?.lastName ?? '', kinRelationship: application.nextOfKin?.relationship ?? '',
    kinPhone: application.nextOfKin?.phone ?? '', kinEmail: application.nextOfKin?.email ?? '',
    previousInstitution: application.previousEducation?.[0]?.institution ?? '', qualification: application.previousEducation?.[0]?.qualification ?? '',
    completionYear: application.previousEducation?.[0]?.completionYear ?? '', intake: application.intake, studyMode: application.studyMode ?? '',
    hasDisability: application.hasDisability, disabilityDetails: application.disabilityDetails ?? '',
    identityVerified: application.identityVerified, feesCleared: application.feesCleared,
  })
  const [saving, setSaving] = useState(false)
  const submit = async (event: FormEvent) => {
    event.preventDefault()
    setSaving(true)
    try {
      const payload: Record<string, unknown> = {}
      Object.entries(form).forEach(([key, value]) => {
        if (value !== '' && value !== null && value !== undefined) payload[key] = value
      })
      if (!application.recordId) return
      const updated = await admissionsApi.updateApplication(application.recordId, payload)
      if (form.identityVerified !== application.identityVerified || form.feesCleared !== application.feesCleared) {
        await admissionsApi.updateClearance(application.recordId, form.identityVerified, form.feesCleared, 'Clearance updated')
      }
      setSaving(false)
      onSave(applicationFromApi(updated))
      onClose()
    } catch (error) {
      setSaving(false)
      toast.error(error instanceof Error ? error.message : 'Application update failed.')
    }
  }
  return <SlideOver title="Edit application" description={`${application.name} · ${application.id}`} onClose={onClose}
    footer={<><Button type="button" variant="ghost" onClick={onClose}><X size={14} />Cancel</Button>
    <Button type="submit" form="edit-application-form" loading={saving} disabled={saving}><Check size={14} />Save changes</Button></>}>
    <form id="edit-application-form" className="modal-form-grid" onSubmit={submit}>
      <div className="edit-application-grid">
        <label>First name<input name="firstName" defaultValue={form.firstName} onChange={(e) => setForm((c) => ({ ...c, firstName: e.target.value }))} required /></label>
        <label>Middle name<input name="middleName" defaultValue={form.middleName} onChange={(e) => setForm((c) => ({ ...c, middleName: e.target.value }))} /></label>
        <label>Last name<input name="lastName" defaultValue={form.lastName} onChange={(e) => setForm((c) => ({ ...c, lastName: e.target.value }))} required /></label>
        <label>Email<input name="email" type="email" defaultValue={form.email} onChange={(e) => setForm((c) => ({ ...c, email: e.target.value }))} required /></label>
        <label>Phone<input name="phone" defaultValue={form.phone} onChange={(e) => setForm((c) => ({ ...c, phone: e.target.value }))} required /></label>
        <label>Gender<select name="gender" defaultValue={form.gender} onChange={(e) => setForm((c) => ({ ...c, gender: e.target.value }))} required>
          <option value="">Select gender</option><option value="Male">Male</option><option value="Female">Female</option><option value="Other">Other</option>
        </select></label>
        <label>Nationality<input name="nationality" defaultValue={form.nationality} onChange={(e) => setForm((c) => ({ ...c, nationality: e.target.value }))} required /></label>
        <label>{form.nationality === 'Uganda' ? 'District' : 'Region / state'}
          {form.nationality === 'Uganda'
            ? <select name="district" value={form.district} onChange={(e) => setForm((c) => ({ ...c, district: e.target.value }))}>
              <option value="">Select district</option>
              {form.district && !ugandanDistricts.some((district) => district === form.district) && <option value={form.district}>{form.district} (current)</option>}
              {ugandanDistricts.map((district) => <option value={district} key={district}>{district}</option>)}
            </select>
            : <input name="district" value={form.district} onChange={(e) => setForm((c) => ({ ...c, district: e.target.value }))} />}
        </label>
        <label>Location<input name="location" defaultValue={form.location} onChange={(e) => setForm((c) => ({ ...c, location: e.target.value }))} required /></label>
      </div>
      <div className="edit-application-grid">
        <label>Kin first name<input name="kinFirstName" defaultValue={form.kinFirstName} onChange={(e) => setForm((c) => ({ ...c, kinFirstName: e.target.value }))} /></label>
        <label>Kin middle name<input name="kinMiddleName" defaultValue={form.kinMiddleName} onChange={(e) => setForm((c) => ({ ...c, kinMiddleName: e.target.value }))} /></label>
        <label>Kin last name<input name="kinLastName" defaultValue={form.kinLastName} onChange={(e) => setForm((c) => ({ ...c, kinLastName: e.target.value }))} /></label>
        <label>Kin relationship<select name="kinRelationship" defaultValue={form.kinRelationship} onChange={(e) => setForm((c) => ({ ...c, kinRelationship: e.target.value }))}>
          <option value="">Select relationship</option><option value="Parent">Parent</option><option value="Guardian">Guardian</option><option value="Spouse">Spouse</option><option value="Sibling">Sibling</option><option value="Other">Other</option>
        </select></label>
        <label>Kin phone<input name="kinPhone" defaultValue={form.kinPhone} onChange={(e) => setForm((c) => ({ ...c, kinPhone: e.target.value }))} /></label>
        <label>Kin email<input name="kinEmail" type="email" defaultValue={form.kinEmail} onChange={(e) => setForm((c) => ({ ...c, kinEmail: e.target.value }))} /></label>
        <label>Previous institution<input name="previousInstitution" defaultValue={form.previousInstitution} onChange={(e) => setForm((c) => ({ ...c, previousInstitution: e.target.value }))} /></label>
        <label>Qualification<input name="qualification" defaultValue={form.qualification} onChange={(e) => setForm((c) => ({ ...c, qualification: e.target.value }))} /></label>
        <label>Completion year<input name="completionYear" type="number" min="1900" max="2100" defaultValue={form.completionYear} onChange={(e) => setForm((c) => ({ ...c, completionYear: e.target.value }))} /></label>
        <label>Study mode<select name="studyMode" defaultValue={form.studyMode} onChange={(e) => setForm((c) => ({ ...c, studyMode: e.target.value }))} required>
          <option value="">Select study mode</option><option value="Full-time">Full-time</option><option value="Part-time">Part-time</option><option value="Distance">Distance</option>
        </select></label>
        <label className="edit-application-checkbox"><input name="hasDisability" type="checkbox" defaultChecked={form.hasDisability} onChange={(e) => setForm((c) => ({ ...c, hasDisability: e.target.checked }))} /> Has disability / accessibility needs</label>
        <label>Disability details<textarea name="disabilityDetails" defaultValue={form.disabilityDetails} onChange={(e) => setForm((c) => ({ ...c, disabilityDetails: e.target.value }))} /></label>
      </div>
      <div className="edit-application-grid">
        <label className="edit-application-checkbox"><input type="checkbox" defaultChecked={form.identityVerified} onChange={(e) => setForm((c) => ({ ...c, identityVerified: e.target.checked }))} /> Identity verified</label>
        <label className="edit-application-checkbox"><input type="checkbox" defaultChecked={form.feesCleared} onChange={(e) => setForm((c) => ({ ...c, feesCleared: e.target.checked }))} /> Fees cleared</label>
      </div>
    </form>
  </SlideOver>
}

function ApplicationDetailField({ label, children }: { label: string; children: ReactNode }) {
  return <div className="application-detail-field"><dt>{label}</dt><dd>{children}</dd></div>
}

function ApplicationDocumentsDialog({ application, onClose, onSave, onRequestMissing, onUpload, onPreview, onDownload }: {
  application: Application
  onClose: () => void
  onSave: (documents: ApplicationDocument[]) => void
  onRequestMissing: (documents: ApplicationDocument[]) => void
  onUpload: (documentId: string, file: File) => Promise<void>
  onPreview: (documentId: string) => Promise<Blob>
  onDownload: (documentId: string, fileName: string) => Promise<void>
}) {
  const [documents, setDocuments] = useState(application.documents)
  const [preview, setPreview] = useState<{ fileName: string; file: Blob } | null>(null)
  const filesMissing = documents.some((document) => document.required && !document.fileName)
  useEffect(() => setDocuments(application.documents), [application.documents])
  const update = (index: number, patch: Partial<ApplicationDocument>) => {
    const document = documents[index]
    if (patch.status === 'Verified' && !document.fileName) {
      toast.error('Attach the document before marking it verified.')
      return
    }
    setDocuments((current) => current.map((doc, currentIndex) => currentIndex === index ? { ...doc, ...patch } : doc))
  }
  const upload = async (index: number, event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0]
    if (!file) return
    if (file.size > 10_000_000) {
      toast.error('Documents must be smaller than 10 MB.')
      event.target.value = ''
      return
    }
    const document = documents[index]
    if (!document.id) {
      toast.error('This document is missing its admissions record ID.')
      event.target.value = ''
      return
    }
    try {
      await onUpload(document.id, file)
    } finally {
      event.target.value = ''
    }
  }

  return <>
  <ModalShell variant="drawer" title="Verify applicant documents" description={`${application.name} · ${application.id}`} onClose={onClose} footer={<><Button type="button" variant="ghost" onClick={onClose}><X size={14} />Cancel</Button><Button type="button" variant="outline" disabled={!filesMissing} onClick={() => onRequestMissing(documents.map((document) => document.required && !document.fileName ? { ...document, status: 'Missing' } : document))}><Mail size={14} />Flag missing documents</Button><Button type="button" onClick={() => onSave(documents)}><Check size={14} />Save verification</Button></>}>
    <div className="admissions-document-list">{documents.map((doc, index) => <div className="admissions-document-row" key={doc.name}>
      <div className="admissions-document-copy"><FileText size={16} /><span><strong>{doc.name}{doc.required && <small>Required</small>}</strong><small>{doc.fileName || 'No file attached'}</small></span></div>
      {doc.id && doc.fileName && <><Button type="button" variant="outline" size="sm" onClick={() => void onPreview(doc.id!).then((file) => setPreview({ fileName: doc.fileName!, file })).catch((error: unknown) => toast.error(error instanceof Error ? error.message : 'The document preview could not be loaded.'))}><Eye size={12} />Preview</Button><Button type="button" variant="outline" size="sm" onClick={() => void onDownload(doc.id!, doc.fileName!)}><Download size={12} />Download</Button></>}
      <select aria-label={`${doc.name} verification status`} value={doc.status} onChange={(event) => update(index, { status: event.target.value as DocumentState })}>
        <option value="Missing">Missing</option><option value="Received">Received</option><option value="Verified" disabled={!doc.fileName}>Verified</option>
      </select>
      <label className="student-action-button admissions-upload-button"><Upload size={12} /><span className="button-label">Upload</span><input type="file" accept=".pdf,.jpg,.jpeg,.png" onChange={(event) => void upload(index, event)} /></label>
    </div>)}<p className="modal-info"><ShieldCheck size={14} />Received means the file is uploaded. Review each file and mark it Verified; all required documents must be verified before an application can progress. The application fee and other checks may also affect its stage. Missing items are flagged on the application timeline. Email notifications are not configured.</p></div>
  </ModalShell>
  {preview && <DocumentPreviewModal title="Applicant document preview" fileName={preview.fileName}
    contentType={preview.file.type} file={preview.file} onClose={() => setPreview(null)} />}
  </>
}
