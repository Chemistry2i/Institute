const apiBaseUrl = (import.meta.env.VITE_API_BASE_URL ?? '/api/v1').replace(/\/$/, '')
const institutionCode = import.meta.env.VITE_INSTITUTION_CODE ?? 'MMI'
const staffTokenKey = 'tims-auth-access-token'
const staffSessionKey = 'tims-auth-session'
export const staffSessionChangedEvent = 'tims:staff-session-changed'
let inMemoryStaffSession = false
let staffSessionCacheScope = 'public'

function currentStaffCacheScope() {
  return inMemoryStaffSession ? staffSessionCacheScope : 'public'
}
export const applicantTokenKey = 'tims-applicant-access-token'
export const applicantReferenceKey = 'tims-applicant-reference'

export type ApiCheck5Field = {
  name: string
  label: string
  type: 'text'|'textarea'|'date'|'datetime-local'|'number'|'checkbox'|'select'|'reference'
  required: boolean
  maxLength: number | null
  precision: number | null
  scale: number | null
  options: string[]
  reference: boolean
}
export type ApiCheck5ReferenceOption = { value: string; label: string }
export type ApiCheck5TableSchema = {
  table: string
  stateColumn: string | null
  initialState: string | null
  allowedStatuses: string[]
  transitions: Record<string, string[]>
  fields: ApiCheck5Field[]
}
export type ApiCheck5Page = {
  records: Array<Record<string, unknown>>
  total: number
  page: number
  size: number
  totalPages: number
}

export type ApiProgramme = { id: string; code: string; name: string; faculty: string; durationYears?: number }
export type ApiPublicInstitutionProfile = {
  name: string; shortName: string | null; code: string; email: string | null; phone: string | null
  address: string | null; location: string | null; currency: string; logoDataUrl: string | null
  campuses: Array<{ id: string; code: string; name: string; location: string | null }>
}
export type ApiAcademicUnitType = 'FACULTY' | 'SCHOOL' | 'DEPARTMENT'
export type ApiAcademicUnit = {
  id: string
  type: ApiAcademicUnitType
  code: string
  name: string
  parentUnitId: string | null
  parentName: string | null
  deanName: string | null
  hodName: string | null
  active: boolean
  campusId?: string | null
}
export type ApiAcademicProgramme = ApiProgramme & {
  departmentId: string | null
  durationYears: number
  totalCredits: number
  active: boolean
}
export type ApiAcademicCourse = {
  id: string
  code: string
  title: string
  creditUnits: number
  programmeId: string
  active: boolean
}
export type ApiCourseUnit = ApiAcademicCourse
export type ApiAcademicPeriod = {
  id: string
  academicYear: string
  semester: 'SEMESTER_ONE' | 'SEMESTER_TWO' | 'SUMMER'
  startsOn: string
  endsOn: string
  active: boolean
  registrationOpensOn: string | null
  registrationClosesOn: string | null
}
export type ApiCampus = { id: string; code: string; name: string; location: string | null; active: boolean }
export type ApiInstitutionAcademicOverview = {
  institutionName: string; institutionCode: string; students: number; campuses: number
  faculties: number; departments: number; programmes: number; courseUnits: number
}
export type ApiAcademicRecordStudentCount = { studentCount: number }
export type ApiInstitution = {
  id:string; name:string; code:string; timezone:string; currency:string; active:boolean
  shortName:string|null; location:string|null; email:string|null; phone:string|null
  address:string|null; locale:string|null; logoDataUrl?:string|null
}
export type ApiInstitutionAppearance = {
  primaryColor:string
  secondaryColor:string
  successColor:string
  warningColor:string
  dangerColor:string
  infoColor:string
  mode:'light'|'dark'
}
export type ApiCurriculumItem = {
  id: string
  courseUnitId: string
  courseCode: string
  courseTitle: string
  creditUnits: number
  yearLevel: number
  semester: 'SEMESTER_ONE' | 'SEMESTER_TWO' | 'SUMMER'
  requirementType: 'REQUIRED' | 'ELECTIVE'
}
export type ApiCurriculum = {
  id: string
  code: string
  name: string
  programmeId: string
  programmeCode: string
  programmeName: string
  academicYear: string
  status: 'DRAFT' | 'UNDER_REVIEW' | 'PUBLISHED' | 'ARCHIVED'
  publishedAt: string | null
  items: ApiCurriculumItem[]
  totalCredits: number
}
export type ApiPrerequisites = { courseUnitId: string; prerequisiteCourseIds: string[] }
export type ApiGradeBand = {
  id: string
  grade: string
  minimumScore: number
  maximumScore: number
  gradePoints: number | null
  passGrade: boolean
}
export type ApiGradingScale = {
  id: string
  code: string
  name: string
  awardLevel: string
  scaleType: string
  minimumScore: number
  maximumScore: number
  passMark: number
  effectiveFrom: string
  effectiveTo: string | null
  active: boolean
  bands: ApiGradeBand[]
}
export type ApiRoom = { id: string; code: string; name: string; location: string | null; capacity: number; active: boolean }
export type ApiOffering = { id: string; courseUnitId: string; academicPeriodId: string; programmeId: string; cohort: string | null; capacity: number; assignedStaffId: string | null; active: boolean; campusId?: string | null }
export type ApiCourseOffering = ApiOffering
export type ApiTeachingSession = { id: string; offeringId: string; roomId: string; lecturerId: string | null; sessionDate: string; startsAt: string; endsAt: string; sessionType: 'LECTURE'|'TUTORIAL'|'LAB'|'SEMINAR'; status: 'SCHEDULED'|'CANCELLED'|'COMPLETED' }
export type ApiTutorAssignment = { id: string; groupCode: string; groupName: string; tutorAccountId: string; tutorName: string; studentId: string; studentNumber: string; studentName: string; active: boolean; assignedAt: string; revokedAt: string | null }
export type ApiTutorFollowUp = { id: string; groupAssignmentId: string; groupCode: string; groupName: string; studentId: string; studentNumber: string; studentName: string; subject: string; summary: string; dueDate: string | null; status: 'OPEN'|'COMPLETED'; createdAt: string; completedAt: string | null; completionNote: string | null }
export type ApiTutorAttendance = { studentId: string; studentNumber: string; studentName: string; teachingSessionId: string; sessionDate: string; offeringId: string; courseUnitId: string; status: 'PRESENT'|'ABSENT'|'EXCUSED'|'LATE' }
export type ApiStudentAttendanceSummary = { present: number; absent: number; excused: number; late: number }
export type ApiStatusCount<T extends string> = { status: T; count: number }
export type ApiLecturerDashboardSummary = {
  assignedOfferings: number
  components: Array<ApiStatusCount<'DRAFT'|'SUBMITTED'|'APPROVED'|'PUBLISHED'|'ARCHIVED'>>
  marks: Array<ApiStatusCount<'DRAFT'|'SUBMITTED'|'APPROVED'|'REJECTED'>>
  results: Array<ApiStatusCount<'DRAFT'|'MODERATED'|'APPROVED'|'PUBLISHED'>>
}
export type ApiExaminationDashboardSummary = {
  components: Array<ApiStatusCount<'DRAFT'|'SUBMITTED'|'APPROVED'|'PUBLISHED'|'ARCHIVED'>>
  marks: Array<ApiStatusCount<'DRAFT'|'SUBMITTED'|'APPROVED'|'REJECTED'>>
  results: Array<ApiStatusCount<'DRAFT'|'MODERATED'|'APPROVED'|'PUBLISHED'>>
  corrections: Array<ApiStatusCount<'PENDING'|'APPROVED'|'REJECTED'>>
  publishedPassedResults:number
  publishedFailedResults:number
  progressionEligibleStudents:number
  progressionIneligibleStudents:number
}
export type ApiRegistrationDashboardSummary = {
  activePeriods: number
  registeredCourses: number
  pendingAdds: number
  pendingDrops: number
}
export type ApiFinanceDashboardSummary = {
  invoiceCount: number
  invoicesWithOutstandingBalance: number
  invoiceTotals: Array<{
    currency: string
    billedAmount: number
    outstandingAmount: number
    overdueAmount: number
    overdueCount: number
  }>
  ledgerBalances: Array<{ currency: string; balance: number }>
  reconciliationBatches: number
  matchedItems: number
  unappliedItems: number
  unmatchedItems: number
  pendingAdjustments: number
  pendingRefunds: number
}
export type ApiPaymentsReceivedTrend = {
  months: Array<{ month: string; currency: string; amount: number; receiptCount: number }>
}
export type ApiAttendance = { id: string; teachingSessionId: string; studentId: string; status: 'PRESENT'|'ABSENT'|'EXCUSED'|'LATE' }
export type ApiAttendanceCorrection = { id: string; attendanceRecordId: string; requestedStatus: 'PRESENT'|'ABSENT'|'EXCUSED'|'LATE'; reason: string; status: 'PENDING'|'APPROVED'|'REJECTED'; reviewedBy:string|null; reviewedAt:string|null; reviewNote:string|null }
export type ApiAssessmentComponent = { id: string; offeringId: string; code: string; name: string; weight: number; maximumScore: number; status: 'DRAFT'|'SUBMITTED'|'APPROVED'|'PUBLISHED'|'ARCHIVED' }
export type ApiAssessmentMark = { id: string; componentId: string; studentId: string; score: number; status: 'DRAFT'|'SUBMITTED'|'APPROVED'|'REJECTED' }
export type ApiLecturerOffering = {
  id: string; courseCode: string; courseTitle: string; academicYear: string; semester: string; cohort: string | null
}
export type ApiAssignedStudent = { id: string; studentNumber: string; firstName: string; lastName: string }
export type ApiCourseResult = { id: string; offeringId: string; studentId: string; gradingScaleId: string; courseworkMark?: number|null; examMark?: number|null; totalScore: number; grade: string; gradePoints: number|null; passStatus: boolean; status:'DRAFT'|'SUBMITTED'|'RETURNED'|'HOD_VERIFIED'|'MODERATED'|'DEAN_REVIEWED'|'APPROVED'|'PUBLISHED'; moderatedBy:string|null; moderatedAt:string|null; moderationApproved:boolean|null; moderationNote:string|null; approvedBy:string|null; approvedAt:string|null; approvalNote:string|null }
export type ApiResultCorrection = { id:string; courseResultId:string; reason:string; previousTotal:number; newTotal:number; status:'PENDING'|'APPROVED'|'REJECTED'; reviewedBy:string|null; reviewedAt:string|null; reviewNote:string|null }
export type ApiTranscript = { studentId:string; gpa:number; cgpa:number; progression:string; publishedResults:ApiCourseResult[] }
export type ApiStudentTranscript = {
  studentId:string; gpa:number; cgpa:number; progression:string
  publishedResults:Array<{
    id:string; courseCode:string; courseTitle:string; academicYear:string
    semester:'SEMESTER_ONE'|'SEMESTER_TWO'|'SUMMER'; courseworkMark?: number|null; examMark?: number|null; totalScore:number
    grade:string; gradePoints:number|null; passStatus:boolean
  }>
}
export type ApiFeeSchedule = {
  id:string; code:string; name:string; academicPeriodId:string; programmeId:string|null;
  facultyId:string|null; departmentId:string|null; programmeVersionId:string|null;
  academicYearId:string|null; semesterId:string|null; yearOfStudy:number|null;
  studyMode:string|null; studentCategory:string|null; campusId:string|null;
  admissionCategory:string|null; currency:string; active:boolean;
  items:Array<{id:string;code:string;description:string;amount:number}>
}
export type ApiFinanceAcademicPeriodLookup = { id:string; academicYear:string; semester:string; startsOn:string; endsOn:string }
export type ApiFinanceProgrammeLookup = { id:string; code:string; name:string; faculty:string; durationYears:number }
export type ApiInvoice = { id:string; invoiceNumber:string; studentId:string; academicPeriodId:string; currency:string; totalAmount:number; outstanding:number; status:'DRAFT'|'POSTED'|'VOID'; dueOn:string; lines:Array<{id:string;description:string;quantity:number;unitAmount:number;lineAmount:number}> }
export type ApiPayment = { id:string; paymentReference:string; studentId:string; currency:string; amount:number; paymentMethod:string; unappliedAmount:number; reversed:boolean; receivedAt:string }
export type ApiPaymentAllocation = { id:string; paymentId:string; invoiceId:string; amount:number; allocatedAt:string }
export type ApiLedgerEntry = { id:string; currency:string; amount:number; entryType:'DEBIT'|'CREDIT'; sourceType:string; sourceId:string; description:string; postedAt:string }
export type ApiAccountStatement = { studentId:string; currency:string; balance:number; entries:ApiLedgerEntry[] }
export type ApiRefund = { id:string; studentId:string; currency:string; amount:number; reason:string; status:'PENDING'|'APPROVED'|'REJECTED'|'PAID_OUT'; reviewedBy:string|null; reviewedAt:string|null; decisionNote:string|null; payoutReference?:string|null; paidOutAt?:string|null }
export type ApiRefundTransaction = { id:string; refundRequestId:string; transactionReference:string; amount:number; status:string; processedAt:string|null; createdAt:string|null }
export type ApiSponsorshipAllocation = { id:string; sponsorshipId:string; studentId:string; academicPeriodId:string; allocatedAmount:number; paidAmount:number; outstandingAmount:number; status:string; disbursementCount:number; lastDisbursementReference:string|null; lastDisbursedAt:string|null; approvedAt:string|null; notes:string|null }
export type ApiAcademicYearLookup = { id:string; code:string; name:string }
export type ApiSemesterLookup = { id:string; academicYearId:string; code:string; name:string }
export type ApiProgrammeVersionLookup = { id:string; programmeId:string; code:string; name:string }
export type ApiAssetAssignment = { id:string; assetId:string; custodianId:string|null; departmentId:string|null; assignedAt:string|null; returnedAt:string|null; status:string }
export type ApiQuotationComparison = { requisitionId:string|null; quotationCount:number; lowestQuotationId:string|null; lowestAmount:number|null; highestAmount:number|null; currency:string|null; potentialSavings:number|null; rows:Array<{ quotationId:string; supplierId:string; quotationReference:string; amount:number; currency:string; validityDate:string|null; status:string; rank:number; lowest:boolean; premiumOverLowest:number|null }> }
export type ApiStaffDisciplinaryCase = { id:string; staffAccountId:string; staffNumber:string|null; caseReference:string; category:string; allegation:string; status:string; reportedBy:string|null; reportedAt:string|null; createdAt:string|null }
export type ApiStaffDisciplinaryEvidence = { id:string; caseId:string; title:string; description:string|null; fileReference:string|null; submittedBy:string|null; createdAt:string|null }
export type ApiStaffDisciplinaryHearing = { id:string; caseId:string; hearingDate:string|null; panelMembers:string|null; outcomeNotes:string|null; createdAt:string|null }
export type ApiStaffDisciplinaryDecision = { id:string; caseId:string; sanction:string; decisionNote:string|null; decidedBy:string|null; decidedAt:string|null; appealDeadline:string|null; appealStatus:string; appealNote:string|null }
export type ApiInvigilationClaim = { id:string; claimReference:string; invigilationAssignmentId:string; staffAccountId:string; sessionsClaimed:number; amount:number; currency:string; status:string; notes:string|null; submittedBy:string|null; submittedAt:string|null; decidedBy:string|null; decidedAt:string|null; decisionNote:string|null; paymentReference:string|null; paidAt:string|null; createdAt:string|null }
export type ApiDashboardBreakdown = { area:string; byProgramme:Array<{key:string;label:string;count:number}>; byDepartment:Array<{key:string;label:string;count:number}>; byFaculty:Array<{key:string;label:string;count:number}>; total:number }
export type ApiBudgetVariance = { rows:Array<{ budgetId:string; academicYear:string; unitOrDepartment:string; category:string; status:string; allocatedAmount:number; approvedRevisionDelta:number; committedAmount:number; spentAmount:number; availableAmount:number; varianceAmount:number; utilizationPercent:number; currency:string }>; totalAllocated:number; totalCommitted:number; totalSpent:number; totalAvailable:number; overallUtilizationPercent:number }
export type ApiRegulatoryExportTemplate = { id:string; name:string; packType:string; academicYear:string|null; filtersJson:string|null; createdBy:string|null; createdAt:string|null }
export type ApiEnterpriseAlumniProfile = { id:string; studentId:string; graduationYear:number; programmeName:string; awardClassification:string|null; employer:string|null; jobTitle:string|null; email:string|null; phone:string|null; mentorshipOptIn:boolean; createdAt:string|null }
export type ApiAlumniChapter = { id:string; name:string; region:string|null; description:string|null; active:boolean; memberCount:number; createdAt:string|null }
export type ApiAlumniChapterMembership = { id:string; chapterId:string; alumniProfileId:string; joinedAt:string|null }
export type ApiDigitalLoan = { id:string; repositoryItemId:string; title:string; borrowerAccountId:string; borrowerLabel:string|null; borrowedAt:string|null; dueAt:string|null; returnedAt:string|null; status:string }
export type ApiRepositoryItem = { id:string; title:string; author:string; abstractText:string|null; documentUrl:string|null; embargoUntil:string|null; published:boolean; accessible:boolean }
export type ApiPayrollPeriod = { id:string; periodLabel:string; periodStart:string; periodEnd:string; payDate:string; currency:string; status:string; payrollRunId:string|null; createdAt:string|null; disbursementReference:string|null; disbursedAt:string|null; disbursedBy:string|null }
export type ApiAdjustment = { id:string; studentId:string; currency:string; amount:number; type:'CREDIT'|'DEBIT'; reason:string; status:'PENDING'|'APPROVED'|'REJECTED'; reviewedBy:string|null; reviewedAt:string|null; decisionNote:string|null }
export type ApiReconciliationBatch = {
  id:string; idempotencyKey:string; currency:string; createdAt?:string
  items:Array<{externalReference:string;studentId:string|null;invoiceNumber:string|null;amount:number;status:'MATCHED'|'UNAPPLIED'|'UNMATCHED';paymentId:string|null;message:string|null}>
  skippedRows:Array<{rowNumber:number;externalReference:string;reason:string}>
}
export type ApiStudentImportItem = {
  id:string; rowNumber:number; studentNumber:string|null; firstName:string|null; lastName:string|null
  email:string|null; programmeCode:string|null; admissionYear:number|null
  status:'PENDING'|'CREATED'|'SKIPPED'|'REJECTED'|'FAILED'; errorMessage:string|null; studentId:string|null
}
export type ApiStudentImportBatch = {
  id:string; idempotencyKey:string; sourceFileName:string
  status:'PREVIEWED'|'PARTIALLY_IMPORTED'|'COMPLETED'|'FAILED'
  createdAt:string; completedAt:string|null; totalRows:number; validRows:number; createdRows:number
  skippedRows:number; rejectedRows:number; failedRows:number; items:ApiStudentImportItem[]
}
export type ApiBackgroundJob = {
  id:string; jobType:string; referenceId:string|null
  status:'QUEUED'|'RUNNING'|'SUCCEEDED'|'FAILED'|'CANCELLED'|'DEAD_LETTER'
  attemptCount:number; maxAttempts:number; createdAt:string; startedAt:string|null
  completedAt:string|null; nextRetryAt:string|null; lastError:string|null; logs:string|null
}
export type ApiStaffEmploymentStatus = 'ACTIVE'|'ON_LEAVE'|'SUSPENDED'|'TERMINATED'
export type ApiStaff = {
  id:string; employeeNumber:string; email:string; firstName:string; lastName:string
  accountId?:string
  jobTitle:string; department:string|null; employmentType:string
  employmentStatus:ApiStaffEmploymentStatus; startDate:string; endDate:string|null
  phone:string|null; accountActive:boolean; emailVerified:boolean; accountInvitationStatus:'ACTIVE'|'DEACTIVATED'|'INVITATION_PENDING'
  primaryAcademicUnitId:string|null; primaryAcademicUnitName:string|null; roles:string[]
}
export type ApiStaffHiringVacancy = {
  id:string; title:string; department:string|null; employmentType:string
  description:string; closesOn:string; status:'DRAFT'|'OPEN'|'CLOSED'|'FILLED'; createdAt:string
}
export type ApiStaffHiringApplication = {
  id:string; vacancyId:string; vacancyTitle:string; firstName:string; lastName:string
  email:string; phone:string|null; coverLetter:string; status:string; decisionNote:string|null
  submittedAt:string; employeeNumber:string|null; jobTitle:string|null; employmentType:string|null
  roleNames:string[]
  contractType:string|null; contractReference:string|null; startsOn:string|null; endsOn:string|null
  offerExpiresAt:string|null; acceptedAt:string|null; staffAccountId:string|null
}
export type ApiStaffHiringCandidateDecision = { status:string; message:string }
export type ApiStaffHistory = {
  id:string; previousStatus:ApiStaffEmploymentStatus|null; newStatus:ApiStaffEmploymentStatus
  reason:string; actorUserId:string; changedAt:string
}
export type ApiStaffContract = {
  id:string; contractType:string; reference:string; startsOn:string; endsOn:string|null
  status:'ACTIVE'|'EXPIRED'|'CLOSED'; notes:string|null; createdBy:string; createdAt:string
}
export type ApiStaffContractAlert = {
  id:string; contractId:string; alertType:string; alertedOn:string; createdAt:string
}
export type ApiStaffQualification = {
  id:string; credential:string; awardingBody:string; credentialReference:string|null
  awardedOn:string|null; expiresOn:string|null; verificationStatus:'PENDING'|'VERIFIED'|'REJECTED'
  verificationNote:string|null; verifiedBy:string|null; verifiedAt:string|null; createdBy:string; createdAt:string
}
export type ApiStaffLeaveBalance = {
  id:string; leaveYear:number; annualAllowanceDays:number; carryOverDays:number
  usedDays:number; availableDays:number; updatedBy:string; updatedAt:string
}
export type ApiStaffLeaveRequest = {
  id:string; staffAccountId:string; staffEmployeeNumber:string; staffFirstName:string; staffLastName:string
  leaveType:string; startsOn:string; endsOn:string; requestedDays:number; reason:string
  status:'PENDING'|'APPROVED'|'REJECTED'; decisionNote:string|null; requestedBy:string
  decidedBy:string|null; requestedAt:string; decidedAt:string|null
}
export type ApiStaffWorkload = {
  id:string; assignmentTitle:string; academicUnitId:string|null; academicUnitName:string|null
  courseUnitId:string|null; courseCode:string|null; courseTitle:string|null; academicPeriodId:string|null
  workloadHours:number; startsOn:string; endsOn:string|null; active:boolean; assignedBy:string; createdAt:string
}
export type ApiStaffCourseAssignment = {
  offeringId:string; courseUnitId:string; courseCode:string; courseTitle:string
  academicPeriodId:string; programmeId:string; cohort:string|null; active:boolean
}
export type ApiStaffRoleHistory = {
  id:string; previousRoles:string[]; newRoles:string[]; reason:string; actorUserId:string; changedAt:string
}
export type ApiStaffAccessRole = { name:string; displayName:string; privileged?:boolean }
export type ApiEnterpriseJobPosting = {
  id:string;code:string;title:string;department:string;employmentType:string
  closesOn:string;status:string;createdAt:string
}
export type ApiEnterpriseJobApplicant = {
  id:string;jobPostingId:string;fullName:string;email:string;phone:string|null;qualification:string
  interviewScore:number|null;panelScore:number|null;panelNotes:string|null;panelMembersJson:string|null
  shortlistingNotes:string|null;status:string;createdAt:string;convertedStaffAccountId:string|null;convertedAt:string|null
}
export type ApiEnterpriseHireConversion = {
  applicant:ApiEnterpriseJobApplicant;staffAccountId:string;alreadyConverted:boolean
}
export type ApiStaffLeadershipPosition =
  | 'DEAN_OF_FACULTY'|'HEAD_OF_DEPARTMENT'|'DEAN_OF_STUDENTS'|'PROGRAMME_COORDINATOR'
  | 'EXAMINATION_COORDINATOR'|'TIMETABLE_COORDINATOR'
export type ApiStaffLeadershipAppointment = {
  id:string; position:ApiStaffLeadershipPosition
  scopeType:'ACADEMIC_UNIT'|'PROGRAMME'|'CAMPUS'|'INSTITUTION'
  academicUnitId:string|null; academicUnitName:string|null; academicUnitType:ApiAcademicUnitType|null
  programmeId:string|null; programmeName:string|null
  campusId:string|null; campusName:string|null; startsOn:string; endsOn:string|null
  acting:boolean; active:boolean; appointmentReason:string; appointmentReference:string|null
  appointedBy:string; appointedByName:string|null; appointedAt:string
  endedBy:string|null; endedByName:string|null; endedAt:string|null; endReason:string|null
}
export type ApiStaffLeadershipCampus = { id:string; code:string; name:string }
export type ApiStaffDetail = {
  profile:ApiStaff; contracts:ApiStaffContract[]; qualifications:ApiStaffQualification[]
  leaveBalances:ApiStaffLeaveBalance[]; leaveRequests:ApiStaffLeaveRequest[]
  workloadAssignments:ApiStaffWorkload[]; courseAssignments:ApiStaffCourseAssignment[]
  statusHistory:ApiStaffHistory[]; roleHistory:ApiStaffRoleHistory[]
  leadershipAppointments:ApiStaffLeadershipAppointment[]
  workloadSummary:ApiStaffWorkloadSummary
}
export type ApiStaffWorkloadSummary = {
  plannedTeachingHours:number; plannedServiceHours:number; totalPlannedHours:number
  activeCourseOfferingCount:number
}
export type ApiStaffImportItem = {
  id:string; rowNumber:number; employeeNumber:string|null; firstName:string|null; lastName:string|null
  email:string|null; jobTitle:string|null; employmentType:string|null; startDate:string|null
  phone:string|null; roleNames:string[]; academicUnitCode:string|null; academicUnitId:string|null
  status:'PENDING'|'CREATED'|'SKIPPED'|'REJECTED'|'FAILED'; errorMessage:string|null; staffAccountId:string|null
}
export type ApiStaffImportBatch = {
  id:string; idempotencyKey:string; sourceFileName:string
  status:'PREVIEWED'|'PARTIALLY_IMPORTED'|'COMPLETED'|'FAILED'
  createdAt:string; completedAt:string|null; totalRows:number; validRows:number
  createdRows:number; skippedRows:number; rejectedRows:number; failedRows:number; items:ApiStaffImportItem[]
}
export type ApiStaffImportBatchSummary = Omit<ApiStaffImportBatch, 'items'>
export type ApiPermission = { code:string; description:string }
export type ApiRoleTemplate = {
  name:string; displayName:string; description:string; permissionCodes:string[]; systemRole:boolean
}
export type ApiIdentityUser = {
  id:string; firstName:string; lastName:string; email:string; active:boolean; roleNames:string[]
}
export type ApiIdentityRoleHistory = {
  id:string; previousRoles:string[]; newRoles:string[]; reason:string
  actorUserId:string; actorName:string; changedAt:string
}
export type ApiIdentityAuditHistory = {
  action:string; resource:string; details:string; actorUserId:string|null
  actorName:string; occurredAt:string
}
export type ApiRoleApprovalStatus = 'PENDING'|'APPROVED'|'REJECTED'
export type ApiRoleApprovalRequest = {
  id:string; accountId:string; accountName:string; email:string
  previousRoleNames:string[]; requestedRoleNames:string[]; reason:string
  requestedBy:string; requesterName:string; status:ApiRoleApprovalStatus
  decidedBy:string|null; deciderName:string|null; decisionNote:string|null
  requestedAt:string; decidedAt:string|null
}
export type ApiRoleAssignmentResult = {
  approvalRequired:boolean; user:ApiIdentityUser|null; approvalRequest:ApiRoleApprovalRequest|null
}
export type ApiCourseRegistration = { id: string; studentId: string; courseUnitId: string; academicPeriodId: string; status: 'REGISTERED'|'PENDING_ADD'|'PENDING_DROP'|'DROPPED' }
export type ApiStudentRegistrationHistory = {
  id: string; courseCode: string; courseTitle: string; creditUnits: number
  academicYear: string; semester: 'SEMESTER_ONE'|'SEMESTER_TWO'|'SUMMER'
  status: ApiCourseRegistration['status']
}
export type ApiCourseRegistrationSlip = {
  id: string; courseRegistrationId: string; studentId: string; academicPeriodId: string
  courseUnitId: string; courseCode: string; courseName: string; creditUnits: number|null
  status: string; versionNumber: number; documentNumber: string; verificationCode: string
  issuedAt: string; valid: boolean; qrCodeDataUri: string
}
export type ApiStudentRegistrationOption = {
  offeringId: string; courseUnitId: string; courseCode: string; courseTitle: string; creditUnits: number
  academicPeriodId: string; yearOfStudy: number; academicYear: string; semester: 'SEMESTER_ONE'|'SEMESTER_TWO'|'SUMMER'
  cohort: string|null
}
export type ApiIntake = {
  id: string
  name: string
  opensOn: string
  closesOn: string
  active: boolean
  applicationFeeAmount: number
  academicPeriodId: string | null
  campusId?: string | null
  programmeCapacities: Array<{ programmeId: string; programmeCode: string; programmeName: string; seatCapacity: number; applications: number }>
}
export type ApiEligibilityCriteria = {
  id: string
  intake: string
  programmeId: string
  minimumScore: number
  borderlineScore: number
  minimumSubjects: number
  minimumUcePasses: number
  minimumUacePrincipalPasses: number
  sameSittingRequired: boolean
  essentialSubjects: string[]
  relevantSubjects: string[]
  desirableSubjects: string[]
  subsidiarySubjects: string[]
  maxPrincipalSubjects: number
  maxEssentialSubjects: number
  thirdBestEssentialWeight: number
  olevelGradeWeights: Record<string, number>
  subjectWeights: Record<string, number> | null
  availablePlaces: number
  selectionMethod: string
  tieBreaking: string | null
  schemeAdjustments: Record<string, number>
  effectiveFrom: string | null
  effectiveTo: string | null
  approved: boolean
  version: number
  admissionScheme: string
  minimumMatureAge: number
  matureExamValidityYears: number
  workflowStatus: string
  proposalRole: string
  proposedBy: string | null
  proposedAt: string | null
  endorsedBy: string | null
  endorsedAt: string | null
  reviewedBy: string | null
  reviewedAt: string | null
  reviewNote: string | null
  requirementNotes: string | null
}
export type ApiEligibilityCriteriaPayload = Omit<ApiEligibilityCriteria,
  'id' | 'approved' | 'version' | 'workflowStatus' | 'proposalRole' | 'proposedBy' | 'proposedAt'
  | 'endorsedBy' | 'endorsedAt' | 'reviewedBy' | 'reviewedAt' | 'reviewNote'>
export type ApiPublicEligibilityCriteria = {
  programmeId: string
  programmeName: string
  admissionScheme: string
  version: number
  minimumScore: number
  borderlineScore: number
  minimumSubjects: number
  minimumUcePasses: number
  minimumUacePrincipalPasses: number
  sameSittingRequired: boolean
  essentialSubjects: string[]
  availablePlaces: number
  selectionMethod: string
  effectiveFrom: string | null
  effectiveTo: string | null
  minimumMatureAge: number
  matureExamValidityYears: number
  requirementNotes: string | null
}
export type ApiApplication = {
  id: string
  reference: string
  firstName: string
  middleName: string | null
  lastName: string
  email: string
  phone: string
  dateOfBirth: string
  gender: string
  hasDisability?: boolean
  disabilityDetails?: string | null
  nationality: string
  district: string | null
  location: string
  kinFirstName: string
  kinMiddleName: string | null
  kinLastName: string
  kinRelationship: string
  kinPhone: string
  kinEmail: string | null
  previousInstitution: string
  qualification: string
  completionYear: number
  intake: string
  studyMode: string
  stage: string
  identityVerified: boolean
  feesCleared: boolean
  applicationFeeVerified: boolean
  applicationFeeAmount: number
  applicationFeeCurrency: string
  duplicateFlagged: boolean
  eligibilityScore: number | null
  eligibilityStatus: string
  uceStatus?: string | null
  uaceStatus?: string | null
  admissionRoute?: string | null
  diplomaInstitution?: string | null
  diplomaTitle?: string | null
  diplomaClassification?: string | null
  diplomaCompletionYear?: number | null
  hecInstitution?: string | null
  hecTitle?: string | null
  hecClassification?: string | null
  hecCompletionYear?: number | null
  matureExamBody?: string | null
  matureExamYear?: number | null
  matureExamScore?: number | null
  maturePassMark?: number | null
  intlCountry?: string | null
  intlQualificationSystem?: string | null
  intlQualificationName?: string | null
  intlAwardingBody?: string | null
  intlExaminationYear?: number | null
  degreeUniversity?: string | null
  degreeTitle?: string | null
  degreeField?: string | null
  degreeGraduationYear?: number | null
  degreeClassification?: string | null
  specialSchemeCategory?: string | null
  mastersUniversity?: string | null
  mastersDegreeTitle?: string | null
  mastersField?: string | null
  mastersGraduationYear?: number | null
  mastersClassification?: string | null
  mastersCgpa?: number | null
  phdPreviousDegree?: string | null
  phdResearchTitle?: string | null
  phdResearchArea?: string | null
  phdConceptSummary?: string | null
  selectionStatus?: string | null
  programmeRank?: number | null
  applicantProfileConfirmedAt: string | null
  offerConditional: boolean
  offerConditions: string | null
  studentId: string | null
  offeredProgrammeChoiceId: string | null
  offerExpiresOn: string | null
  createdAt: string
  updatedAt: string
  programmeChoices: Array<{ id: string; programmeId: string; code: string; name: string; faculty: string; durationYears: number; priority: number }>
  academicResults: Array<{ subject: string; grade: string; examinationBody: string }>
  educationRecords?: ApiEducationRecord[]
  documents: Array<{ id: string; name: string; status: string; required: boolean; fileName: string | null; fileSize: number | null }>
  history: Array<{ message: string; stage: string; actorType: string; actorUserId: string | null; occurredAt: string }>
}
export type ApiApplicantCentralRegistrationStatus = {
  status: string
  followUpReason: string | null
}
export type ApiEducationRecord = {
  level: 'UCE' | 'UACE'
  schoolName: string
  centreNumber: string
  candidateNumber: string
  completionYear: number
  academicResults: Array<{ subject: string; grade: string; examinationBody: string }>
}

export type ApiPage<T> = { content: T[]; totalElements: number; totalPages: number; number: number; size: number }
export type ApiCursorPage<T> = { content: T[]; nextCursor: string | null; hasNext: boolean }
export type ApiAdmissionsSummary = {
  totalApplications: number
  stages: Array<{ stage: string; count: number }>
  intakes: Array<{ intake: string; count: number }>
  documentsAwaitingVerification: number
  requiredDocumentsMissing: number
  offersAwaitingResponse: number
  clearancesOutstanding: number
  applicationsAwaitingMatriculation: number
}
export type LoginResponse = {
  accessToken: string | null
  tokenType: string | null
  expiresInSeconds: number
  mfaRequired: boolean
  challengeToken: string | null
  availableMethods: string[]
}
export type MfaStatus = { emailVerified: boolean; emailMfaEnabled: boolean; totpMfaEnabled: boolean }
export type TotpSetup = { secret: string; otpauthUri: string }
export type ApiCurrentUser = {
  id: string
  email: string
  firstName: string
  lastName: string
  roles: string[]
  institutionId: string | null
  mustChangePassword?: boolean
  passwordExpiringSoon?: boolean
  passwordDaysRemaining?: number | null
}
export type ApiAccountPreferences = { themeMode: 'light' | 'dark' | null }
export type ApiSessionBootstrap = { user: ApiCurrentUser; preferences: ApiAccountPreferences }
export type ApiStudentStatus = 'PENDING_REGISTRATION' | 'ACTIVE' | 'ON_HOLD' | 'GRADUATING' | 'GRADUATED' | 'WITHDRAWN'
export type ApiStudentDocumentStatus = 'RECEIVED' | 'VERIFIED' | 'REJECTED'
export type ApiStudentLifecycleType = 'DEFERMENT'|'LEAVE_OF_ABSENCE'|'PROGRAMME_TRANSFER'|'WITHDRAWAL'|'REINSTATEMENT'|'COMPLETION'|'GRADUATION'
export type ApiStudent = {
  id: string
  studentNumber: string
  firstName: string
  lastName: string
  email: string
  programmeId: string
  campusId: string | null
  admissionYear: number
  status: ApiStudentStatus
  accountLinked: boolean
}
export type ApiFinanceStudentLookup = Pick<ApiStudent, 'id' | 'studentNumber' | 'firstName' | 'lastName'>
export type ApiStudentOverview = {
  totalStudents: number
  statusCounts: Array<{ status: ApiStudentStatus; total: number }>
  unlinkedAccounts: number
  pendingDocumentReviews: number
  pendingLifecycleRequests: number
}
export type ApiStudentAccountCandidate = { id:string; email:string; firstName:string; lastName:string }
export type ApiStudentProfile = {
  studentId:string; studentNumber:string; firstName:string; lastName:string; email:string
  phone:string|null; dateOfBirth:string|null; gender:string|null; address:string|null
  nextOfKinName:string|null; nextOfKinRelationship:string|null; nextOfKinPhone:string|null; nextOfKinEmail:string|null
}
export type ApiSponsorRelationshipType = 'PARENT' | 'GUARDIAN' | 'SPONSOR' | 'OTHER'
export type ApiSponsorConsentStatus = 'PENDING' | 'CONSENTED' | 'DECLINED' | 'REVOKED'
export type ApiSponsorRelationship = {
  id: string
  studentId: string
  studentName: string
  sponsorAccountId: string
  sponsorName: string
  sponsorEmail: string
  relationshipType: ApiSponsorRelationshipType
  status: ApiSponsorConsentStatus
  requestedAt: string
  consentedAt: string | null
}
export type ApiSponsoredStudent = {
  relationshipId: string
  studentId: string
  studentNumber: string
  firstName: string
  lastName: string
  programmeId: string
  relationshipType: ApiSponsorRelationshipType
  consentedAt: string
}
export type ApiSponsorAcademicSummary = {
  studentId: string
  studentNumber: string
  firstName: string
  lastName: string
  relationshipType: ApiSponsorRelationshipType
  consentedAt: string
  registrationHistory: ApiStudentRegistrationHistory[]
  transcript: ApiStudentTranscript
}
export type ApiSponsorFinanceSummary = {
  studentId: string
  studentNumber: string
  firstName: string
  lastName: string
  relationshipType: ApiSponsorRelationshipType
  consentedAt: string
  statement: ApiAccountStatement
  receipts: ApiPayment[]
}
export type ApiSponsorContributionLedger = {
  studentId: string
  studentNumber: string
  firstName: string
  lastName: string
  relationshipType: ApiSponsorRelationshipType
  consentedAt: string
  contributions: ApiPayment[]
}
export type ApiStudentLifecycleRequest = {
  id:string; studentId:string; studentNumber:string; studentName:string; type:ApiStudentLifecycleType
  targetProgrammeId:string|null; effectiveOn:string; reason:string; status:'PENDING'|'APPROVED'|'REJECTED'
  requestedAt:string; requestedBy:string; reviewedAt:string|null; reviewedBy:string|null; decisionNote:string|null
}
export type ApiStudentStatusHistory = {
  id:string; previousStatus:ApiStudentStatus|null; newStatus:ApiStudentStatus; reason:string
  lifecycleRequestId:string|null; actorUserId:string; changedAt:string
}
export type ApiStudentDocument = {
  id:string; studentId:string; studentNumber:string; studentName:string; name:string; fileName:string
  contentType:string; fileSize:number; status:ApiStudentDocumentStatus; uploadedBy:string; uploadedAt:string
  reviewedBy:string|null; reviewedAt:string|null; reviewNote:string|null
}
export type ApiOperationalSummary = {
  module: string
  total: number
  needsAttention: number
  approvedOrPublished: number
}
export type ApiOperationalStatus = 'DRAFT'|'UNDER_REVIEW'|'ACTIVE'|'APPROVED'|'PUBLISHED'|'NEEDS_ATTENTION'|'CLOSED'|'REJECTED'
export type ApiOperationalRecord = {
  id:string
  module:string
  reference:string
  title:string
  subject:string
  context:string|null
  status:ApiOperationalStatus
  amount:number|null
  createdAt:string
}
export type ApiScholarshipProgram = {
  id:string; code:string; name:string; sponsorName:string; currency:string
  committedAmount:number; allocatedAmount:number; availableAmount:number; maximumAwardAmount:number
  eligibilityCriteria:string; opensOn:string; closesOn:string; active:boolean; createdBy:string; createdAt:string
}
export type ApiScholarshipApplicationStatus = 'PENDING'|'UNDER_REVIEW'|'APPROVED'|'REJECTED'
export type ApiScholarshipApplication = {
  id:string; reference:string; programId:string; programCode:string; programName:string; sponsorName:string; currency:string
  studentId:string; studentNumber:string; studentName:string; academicPeriodId:string
  academicYear:string; semester:string; requestedAmount:number; personalStatement:string
  renewalOfApplicationId:string|null; status:ApiScholarshipApplicationStatus
  approvedAmount:number|null; decisionNote:string|null; createdAt:string
  reviewedAt:string|null; decidedAt:string|null
}
export type ApiLearningCourseSpace = {
  offeringId:string; courseCode:string; courseTitle:string; academicYear:string; semester:string
  cohort:string|null; active:boolean; enrolledStudents:number; resourceCount:number; assignmentCount:number
}
export type ApiVideoConferenceSession = {
  id:string; offeringId:string; provider:string; title:string; meetingId:string; hostUrl:string|null
  joinUrl:string; passcode:string|null; scheduledStart:string; durationMinutes:number
  recordingUrl:string|null; status:string; createdAt:string
}
export type ApiAlumniCareerOutcome = {
  id:string; alumniId:string; employmentStatus:string; employerName:string|null; jobTitle:string|null
  industry:string|null; salaryBand:string|null; furtherStudyInstitution:string|null; notes:string|null; recordedAt:string
}
export type ApiAlumniMentor = {
  alumniId:string; programmeName:string; employer:string|null; jobTitle:string|null; graduationYear:number; email:string|null
}
export type ApiStaffPromotionTransfer = {
  id:string; staffAccountId:string|null; staffName:string; staffNumber:string; actionType:string
  fromDesignation:string; toDesignation:string; fromUnitId:string|null; toUnitId:string|null
  fromUnitName:string|null; toUnitName:string|null; fromSalaryGrade:string|null; toSalaryGrade:string|null
  effectiveDate:string|null; reason:string; status:string; endorsedBy:string|null; approvedBy:string|null
  implementedAt:string|null; decisionNotes:string|null; createdAt:string
}
export type ApiLearningResource = {
  id:string; offeringId:string; courseCode:string; courseTitle:string; title:string
  description:string; url:string; published:boolean; createdAt:string
}
export type ApiLearningAssignment = {
  id:string; offeringId:string; courseCode:string; courseTitle:string; title:string
  instructions:string; dueAt:string; maximumScore:number; published:boolean
  submissionCount:number; gradedCount:number; createdAt:string
}
export type ApiLearningSubmission = {
  id:string; assignmentId:string; studentId:string; studentNumber:string; studentName:string
  responseText:string; responseUrl:string|null; submittedAt:string; late:boolean
  score:number|null; feedback:string|null; gradedAt:string|null
}
export type ApiStudentLearningAssignment = {
  id:string; offeringId:string; courseCode:string; courseTitle:string; title:string
  instructions:string; dueAt:string; maximumScore:number; submissionId:string|null
  submittedAt:string|null; late:boolean; responseText:string|null; responseUrl:string|null
  score:number|null; feedback:string|null; gradedAt:string|null
}
export type ApiAccommodationOverview = {
  residenceCount:number; totalBeds:number; occupiedBeds:number; availableBeds:number
  pendingApplications:number; checkedInResidents:number; openMaintenanceRequests:number
}
export type ApiAccommodationResidence = {
  id:string; code:string; name:string; location:string; active:boolean
  totalBeds:number; occupiedBeds:number; availableBeds:number; roomCount:number
}
export type ApiAccommodationRoom = {
  id:string; residenceId:string; residenceName:string; roomNumber:string; roomType:string
  capacity:number; occupiedBeds:number; availableBeds:number; feePerPeriod:number; currency:string; active:boolean
}
export type ApiAccommodationPeriod = {
  id:string; academicYear:string; semester:string; startsOn:string; endsOn:string
}
export type ApiAccommodationApplicationStatus = 'PENDING'|'APPROVED'|'REJECTED'|'WITHDRAWN'
export type ApiAccommodationApplication = {
  id:string; reference:string; studentId:string; studentNumber:string; studentName:string
  academicPeriodId:string; academicYear:string; semester:string; preferredResidenceId:string|null
  preferredResidenceName:string|null; requestNote:string; status:ApiAccommodationApplicationStatus
  decisionNote:string|null; createdAt:string; reviewedAt:string|null
  allocationId:string|null; roomId:string|null; roomNumber:string|null
}
export type ApiAccommodationAllocationStatus = 'RESERVED'|'CHECKED_IN'|'CHECKED_OUT'|'CANCELLED'
export type ApiAccommodationAllocation = {
  id:string; applicationId:string; studentId:string; studentNumber:string; studentName:string
  academicPeriodId:string; academicYear:string; residenceId:string; residenceName:string
  roomId:string; roomNumber:string; checkInDate:string; checkOutDate:string
  status:ApiAccommodationAllocationStatus; createdAt:string
}
export type ApiAccommodationAllocationHistory = {
  id:string; actorName:string; action:string; details:string; occurredAt:string
}
export type ApiAccommodationInvoiceLink = { invoice:ApiInvoice|null }
export type ApiAccommodationMaintenance = {
  id:string; roomId:string; residenceName:string; roomNumber:string; title:string; description:string
  priority:'LOW'|'NORMAL'|'HIGH'|'URGENT'; status:'OPEN'|'IN_PROGRESS'|'RESOLVED'|'CANCELLED'
  createdAt:string; resolutionNote:string|null; resolvedAt:string|null
}
export type ApiInternshipHost = {
  id:string; code:string; name:string; address:string; contactName:string; contactEmail:string
  contactPhone:string|null; active:boolean
}
export type ApiInternshipSupervisor = {
  id:string; employeeNumber:string; name:string; jobTitle:string; department:string|null
}
export type ApiInternshipPeriod = {
  id:string; academicYear:string; semester:string; startsOn:string; endsOn:string
}
export type ApiInternshipPlacementStatus =
  'REQUESTED'|'MATCHED'|'APPROVED'|'ACTIVE'|'COMPLETED'|'REJECTED'|'WITHDRAWN'
export type ApiInternshipPlacement = {
  id:string; reference:string; studentId:string; studentNumber:string; studentName:string
  academicPeriodId:string; academicYear:string; semester:string; hostId:string; hostName:string
  position:string; learningObjectives:string; facultySupervisorId:string|null; facultySupervisorName:string|null
  industrySupervisorName:string|null; industrySupervisorEmail:string|null; startsOn:string; endsOn:string
  status:ApiInternshipPlacementStatus; decisionNote:string|null; createdAt:string; reviewedAt:string|null
  logbookEntryCount:number; reviewedEntryCount:number
}
export type ApiInternshipLogbookStatus = 'SUBMITTED'|'REVIEWED'|'NEEDS_REVISION'
export type ApiInternshipLogbookEntry = {
  id:string; placementId:string; studentId:string; studentNumber:string; studentName:string
  workDate:string; activitySummary:string; learningOutcomes:string; hours:number
  status:ApiInternshipLogbookStatus; submittedAt:string; reviewNote:string|null; reviewedAt:string|null
}
export type ApiResearchProjectStatus =
  'SUBMITTED'|'SUPERVISOR_REVIEW'|'ETHICS_REVIEW'|'APPROVED'|'IN_PROGRESS'|'COMPLETED'|'REJECTED'
export type ApiResearchProject = {
  id:string; reference:string; studentId:string; studentNumber:string; studentName:string
  academicPeriodId:string; academicYear:string; semester:string; title:string; abstractText:string
  proposalUrl:string|null; supervisorId:string|null; supervisorName:string|null
  status:ApiResearchProjectStatus; ethicsRequired:boolean; ethicsReference:string|null
  ethicsDecisionNote:string|null; createdAt:string; reviewedAt:string|null
  milestoneCount:number; completedMilestoneCount:number
}
export type ApiResearchMilestone = {
  id:string; projectId:string; title:string; description:string|null; dueOn:string
  status:'PLANNED'|'IN_PROGRESS'|'COMPLETED'|'BLOCKED'; completedAt:string|null
}
export type ApiInternshipOverview = {
  activePlacements:number; studentsInPlacement:number; pendingPlacementReviews:number
  pendingLogbookReviews:number; pendingResearchReviews:number; ethicsReviews:number; activeResearchProjects:number
}
export type ApiWelfareCaseCategory =
  'ACADEMIC'|'FINANCIAL'|'HEALTH'|'COUNSELLING'|'DISABILITY'|'HOUSING'|'SAFETY'|'OTHER'
export type ApiWelfarePriority = 'LOW'|'NORMAL'|'HIGH'|'URGENT'
export type ApiWelfareCaseStatus = 'OPEN'|'IN_PROGRESS'|'ON_HOLD'|'RESOLVED'|'CLOSED'
export type ApiWelfareCase = {
  id:string;reference:string;studentId:string;studentNumber:string;studentName:string;title:string
  category:ApiWelfareCaseCategory;priority:ApiWelfarePriority;status:ApiWelfareCaseStatus
  studentDescription:string;internalNotes:string;resolutionNote:string|null
  assignedStaffId:string|null;assignedStaffName:string|null;createdAt:string;updatedAt:string
}
export type ApiWelfareStudentCase = {
  id:string;reference:string;title:string;category:ApiWelfareCaseCategory;priority:ApiWelfarePriority
  status:ApiWelfareCaseStatus;description:string;createdAt:string;updatedAt:string
}
export type ApiWelfareStaff = { id:string;employeeNumber:string;name:string;jobTitle:string }
export type ApiWelfareAppointmentStatus = 'REQUESTED'|'CONFIRMED'|'COMPLETED'|'CANCELLED'|'NO_SHOW'
export type ApiWelfareAppointment = {
  id:string;caseId:string;caseReference:string;studentId:string;studentNumber:string;studentName:string
  appointmentType:string;startsAt:string;endsAt:string;staffAccountId:string|null;staffName:string|null
  studentNote:string;staffNote:string;status:ApiWelfareAppointmentStatus;createdAt:string
}
export type ApiWelfareStudentAppointment = {
  id:string;caseId:string;appointmentType:string;startsAt:string;endsAt:string
  status:ApiWelfareAppointmentStatus;staffName:string|null
}
export type ApiWelfareReferralStatus = 'PENDING'|'ACCEPTED'|'COMPLETED'|'DECLINED'|'CANCELLED'
export type ApiWelfareReferral = {
  id:string;caseId:string;caseReference:string;studentNumber:string;studentName:string
  serviceName:string;reason:string;resolutionNote:string;status:ApiWelfareReferralStatus;createdAt:string
}
export type ApiWelfareFollowUpStatus = 'OPEN'|'COMPLETED'|'CANCELLED'
export type ApiWelfareFollowUp = {
  id:string;caseId:string;caseReference:string;studentNumber:string;studentName:string
  title:string;description:string;dueOn:string|null;assignedStaffId:string;assignedStaffName:string
  status:ApiWelfareFollowUpStatus;completionNote:string;completedAt:string|null;createdAt:string
}
export type ApiWelfareOverview = {
  openCases:number;urgentCases:number;upcomingAppointments:number;pendingReferrals:number;openFollowUps:number
}
export type ApiGraduationClearanceStatus = 'PENDING'|'CLEARED'|'BLOCKED'
export type ApiGraduationCeremonyStatus = 'PLANNING'|'CONFIRMED'|'COMPLETED'|'CANCELLED'
export type ApiGraduationCandidate = {
  id:string;candidateReference:string;studentId:string;studentNumber:string;studentName:string;email:string
  programmeId:string;programmeName:string;studentStatus:ApiStudentStatus;cohortYear:number
  academicClearance:ApiGraduationClearanceStatus;academicClearanceNote:string
  ceremonyId:string|null;ceremonyName:string|null;ceremonyDate:string|null
  ceremonyStatus:ApiGraduationCeremonyStatus|null;seatNumber:string|null
  financeCleared:boolean;financeBalances:Array<{currency:string;balance:number}>
  outstandingLibraryLoans:number;libraryCleared:boolean;readyToGraduate:boolean
  graduationRequestStatus:'PENDING'|'APPROVED'|'REJECTED'|null
  graduatedAt:string|null;createdAt:string;updatedAt:string
}
export type ApiGraduationCeremony = {
  id:string;name:string;ceremonyDate:string;venue:string;notes:string
  status:ApiGraduationCeremonyStatus;candidateCount:number;createdAt:string;updatedAt:string
}
export type ApiGraduationAlumni = {
  id:string;studentId:string;studentNumber:string;graduateName:string;programmeName:string
  candidateId:string|null;graduatedOn:string;preferredEmail:string;preferredPhone:string|null
  contactConsent:boolean;currentEmployer:string|null;occupation:string|null;city:string|null
  linkedinUrl:string|null;engagementNotes:string;createdAt:string;updatedAt:string
}
export type ApiAlumniEngagementType = 'EVENT'|'MENTORSHIP'|'DONATION'|'CAREER_UPDATE'|'OUTREACH'|'OTHER'
export type ApiAlumniEngagement = {
  id:string;alumniId:string;type:ApiAlumniEngagementType;title:string;description:string
  occurredOn:string;createdByName:string;createdAt:string
}
export type ApiGraduationOverview = {
  candidates:number;readyToGraduate:number;financeBlocked:number;libraryBlocked:number
  upcomingCeremonies:number;alumni:number
}
export type ApiQualitySurveyType = 'COURSE_EVALUATION'|'STUDENT_SURVEY'|'TRACER_STUDY'
export type ApiQualitySurveyStatus = 'DRAFT'|'OPEN'|'CLOSED'|'PUBLISHED'
export type ApiQualityQuestionType = 'RATING'|'COMMENT'
export type ApiQualitySurveyQuestion = {
  id:string;sortOrder:number;prompt:string;type:ApiQualityQuestionType
}
export type ApiQualitySurvey = {
  id:string;title:string;description:string;type:ApiQualitySurveyType
  courseOfferingId:string|null;courseCode:string|null;courseTitle:string|null
  academicYear:string|null;semester:string|null;programmeId:string|null;programmeName:string|null
  opensOn:string;closesOn:string;status:ApiQualitySurveyStatus;questionCount:number
  responseCount:number;eligibleParticipants:number;responseRatePercent:number
  openedAt:string|null;publishedAt:string|null;closedAt:string|null;createdAt:string;updatedAt:string
  questions:ApiQualitySurveyQuestion[]
}
export type ApiQualitySurveyResults = {
  surveyId:string;title:string;responseCount:number;resultsSuppressed:boolean
  questions:Array<{
    questionId:string;prompt:string;type:ApiQualityQuestionType;answerCount:number
    averageRating:number|null;comments:string[]
  }>
}
export type ApiQualityStudentSurvey = {
  id:string;title:string;description:string;type:ApiQualitySurveyType
  courseCode:string|null;courseTitle:string|null;academicYear:string|null;semester:string|null
  closesOn:string;submitted:boolean;questions:ApiQualitySurveyQuestion[]
}
export type ApiQualityProgrammeReviewStatus =
  'DRAFT'|'IN_PROGRESS'|'SUBMITTED'|'APPROVED'|'NEEDS_REVISION'|'CLOSED'
export type ApiQualityProgrammeReview = {
  id:string;programmeId:string;programmeCode:string;programmeName:string;academicYear:string
  title:string;dueOn:string;leadStaffId:string;leadStaffName:string
  status:ApiQualityProgrammeReviewStatus;selfStudySummary:string;strengths:string
  areasForImprovement:string;recommendations:string;decisionNote:string
  evidenceCount:number;actionCount:number;createdBy:string;reviewedBy:string|null
  submittedAt:string|null;reviewedAt:string|null;createdAt:string;updatedAt:string
}
export type ApiQualityEvidence = {
  id:string;reviewId:string;title:string;description:string;evidenceReference:string
  addedBy:string;createdAt:string
}
export type ApiQualityActionStatus =
  'OPEN'|'IN_PROGRESS'|'COMPLETED'|'NEEDS_REVISION'|'VERIFIED'|'CANCELLED'
export type ApiQualityActionPriority = 'LOW'|'NORMAL'|'HIGH'|'CRITICAL'
export type ApiQualityImprovementAction = {
  id:string;reviewId:string|null;reviewTitle:string|null;title:string;description:string
  ownerStaffId:string;ownerEmployeeNumber:string;ownerName:string;dueOn:string
  priority:ApiQualityActionPriority;status:ApiQualityActionStatus;progressNote:string
  verificationNote:string;createdBy:string;verifiedBy:string|null;verifiedAt:string|null
  createdAt:string;updatedAt:string
}
export type ApiQualityProgramme = {id:string;code:string;name:string}
export type ApiQualityCourseOffering = {
  id:string;courseCode:string;courseTitle:string;programmeId:string;programmeName:string
  academicYear:string;semester:string;cohort:string|null
}
export type ApiQualityStaff = {
  accountId:string;employeeNumber:string;name:string;jobTitle:string;department:string|null
}
export type ApiQualityOverview = {
  openEvaluations:number;submittedReviews:number;openActions:number
  overdueActions:number;surveyResponses:number
}
export type ApiProcurementOverview = {
  activeSuppliers:number;pendingSuppliers:number;openRequisitions:number;approvedRequisitions:number
  openPurchaseOrders:number;lowStockItems:number;inventoryItems:number;trackedAssets:number;assetsUnderRepair:number
}
export type ApiProcurementSupplierStatus = 'PENDING_REVIEW'|'ACTIVE'|'SUSPENDED'|'INACTIVE'
export type ApiProcurementSupplier = {
  id:string;name:string;registrationNumber:string|null;taxNumber:string|null;contactName:string
  email:string;phone:string;address:string;complianceExpiresOn:string|null;notes:string
  status:ApiProcurementSupplierStatus
}
export type ApiProcurementRequisitionStatus =
  'DRAFT'|'SUBMITTED'|'APPROVED'|'REJECTED'|'ORDERED'|'CANCELLED'
export type ApiProcurementRequisitionLine = {
  id:string;lineNumber:number;inventoryItemId:string|null;itemDescription:string
  quantity:number;unitOfMeasure:string;estimatedUnitCost:number
}
export type ApiProcurementRequisition = {
  id:string;requisitionNumber:string;departmentId:string;requestedBy:string;purpose:string;neededBy:string
  decisionNote:string;decidedBy:string|null;decidedAt:string|null;status:ApiProcurementRequisitionStatus
  lines:ApiProcurementRequisitionLine[]
}
export type ApiProcurementPurchaseOrderStatus = 'ORDERED'|'PARTIALLY_RECEIVED'|'RECEIVED'|'CANCELLED'
export type ApiProcurementPurchaseOrderLine = {
  id:string;lineNumber:number;inventoryItemId:string|null;itemDescription:string
  quantity:number;receivedQuantity:number;unitOfMeasure:string;unitCost:number
}
export type ApiProcurementPurchaseOrder = {
  id:string;orderNumber:string;requisitionId:string;supplierId:string;currency:string;expectedOn:string|null
  notes:string;orderedAt:string;status:ApiProcurementPurchaseOrderStatus;lines:ApiProcurementPurchaseOrderLine[]
}
export type ApiSupplierInvoice = {
  id:string;purchaseOrderId:string;supplierId:string;invoiceNumber:string;amount:number;currency:string
  status:string;submittedAt:string;matchedAt:string|null;decisionNote:string
  paymentReference:string|null;paymentMethod:string|null;settlementNote:string|null
  paidAt:string|null;paidBy:string|null
}
export type ApiProcurementInventoryItem = {
  id:string;itemCode:string;name:string;category:string;unitOfMeasure:string;campusId:string
  quantityOnHand:number;reorderLevel:number;lowStock:boolean;active:boolean
}
export type ApiProcurementMovementType = 'OPENING_BALANCE'|'RECEIPT'|'ISSUE'|'ADJUSTMENT'
export type ApiProcurementStockMovement = {
  id:string;inventoryItemId:string;type:ApiProcurementMovementType;quantityChange:number;reason:string
  departmentId:string|null;issuedTo:string|null;relatedOrderId:string|null;recordedBy:string;recordedAt:string
}
export type ApiProcurementAssetStatus = 'IN_SERVICE'|'UNDER_REPAIR'|'DISPOSED'
export type ApiProcurementAsset = {
  id:string;assetTag:string;name:string;category:string;serialNumber:string|null;campusId:string
  departmentId:string;assignedTo:string|null;inventoryItemId:string|null;acquiredOn:string
  acquisitionCost:number;currency:string;notes:string;status:ApiProcurementAssetStatus
}
export type ApiProcurementDepartmentOption = {id:string;code:string;name:string}
export type ApiProcurementCampusOption = {id:string;code:string;name:string}
export type ApiProcurementStaffOption = {accountId:string;employeeNumber:string;name:string;jobTitle:string}
export type ApiProcurementCurrencyOption = {code:string}
export type ApiAuditEvent = {
  id:string; actorUserId:string|null; actorName:string; action:string; resource:string
  resourceId:string|null; details:string; clientIp:string|null; deviceType:string|null
  browser:string|null; operatingSystem:string|null; location:string|null; changesJson:string|null
  occurredAt:string
}
export type ApiAuditFilterOptions = {
  actions:string[]; resources:string[]; deviceTypes:string[]; browsers:string[]; operatingSystems:string[]
}
export type ApiAuditFilters = {
  actor?:string; action?:string; resource?:string; deviceType?:string
  browser?:string; operatingSystem?:string; from?:string; to?:string
}
export type ApiInstitutionReport = {
  students:number; activeStudents:number; applications:number; invoices:number; overdueLoans:number
  queuedNotifications:number; failedNotifications:number; sentNotifications:number
  staff:number; registeredStudents:number; publishedResults:number
  campuses:number; faculties:number; departments:number; programmes:number; courseUnits:number
  admissionsByStage:Record<string, number>
  changes:Record<string, {currentPeriod:number;previousPeriod:number}>
  academicPeriodId:string|null; currency:string; invoicedAmount:number; ledgerBalance:number
  facultyTotals:Array<{faculty:string;students:number}>
  academicPeriodGpas:Array<{
    academicPeriodId:string;academicYear:string;semester:string;periodStartsOn:string
    averageGpa:number;students:number
  }>
  progressionEligibleStudents:number
  progressionIneligibleStudents:number
  trends:Array<{
    month:string;newStudents:number;applications:number;registrations:number;enrolledApplications:number
    publishedResults:number;passedResults:number;attendanceRecords:number;countedAttendanceRecords:number
    presentRecords:number;workloadAssignments:number;workloadHours:number
  }>
}
export type ApiReportDashboardOptions = {
  institutionId:string; institutionName:string; institutionCode:string; defaultCurrency:string
  academicPeriods:Array<{id:string;label:string;active:boolean}>; currencies:string[]
}
export type ApiReportType =
  | 'FINANCE' | 'ACADEMIC_OUTCOMES' | 'REGISTRATION' | 'ATTENDANCE'
  | 'ADMISSIONS' | 'STAFF_WORKLOAD' | 'LIBRARY_CLEARANCE'
export type ApiReportFrequency = 'DAILY' | 'WEEKLY' | 'MONTHLY'
export type ApiReportFormat = 'CSV' | 'PDF'
export type ApiReportFilter = {
  academicPeriodId:string|null; programmeId:string|null; currency:string|null
  intake:string|null; from:string|null; to:string|null
}
export type ApiReportData = {
  type:ApiReportType; title:string; filters:ApiReportFilter; institutionName:string
  currency:string; rows:Array<{label:string;count:number;amount:number|null}>
  gradeDistribution:Array<{label:string;count:number;amount:number|null}>
  sourceCount:number; reportedCount:number; amountTotal:number; sourceAmountTotal:number; ledgerBalance:number
  passed:number; failed:number; reconciled:boolean; generatedAt:string
}
export type ApiReportOptions = {
  institutionName:string; institutionTimezone:string; defaultCurrency:string
  academicPeriods:Array<{id:string;label:string;active:boolean}>
  currencies:string[]; programmes:Array<{id:string;code:string;name:string}>; admissionPeriods:string[]
}
export type ApiReportSchedule = {
  id:string; reportType:ApiReportType; filters:ApiReportFilter; recipients:string[]
  format:ApiReportFormat; frequency:ApiReportFrequency; nextRunAt:string; active:boolean
  lastRunAt:string|null; lastError:string|null; createdAt:string
}
export type ApiReportDrilldownRecord = {
  id:string; category:string; reference:string; title:string
  secondary:string; amount:number|null; occurredAt:string
}
export type ApiEnterpriseGlAccount = {
  id:string; accountCode:string; accountName:string; accountType:string
  currency:string; balance:number; active:boolean; createdAt:string
}
export type ApiEnterpriseFxRate = {
  id:string; baseCurrency:string; quoteCurrency:string; rate:number
  effectiveDate:string; active:boolean; createdAt:string
}
export type ApiEnterpriseConvocation = {
  id:string; title:string; ceremonyDate:string; venue:string; gownFee:number; status:string; createdAt:string
}
export type ApiEnterpriseConvocationAttendee = {
  id:string; eventId:string; candidateId:string; studentNumber:string; graduateName:string
  guestTickets:number; gownSize:string|null; gownStatus:string; seatNumber:string
  awardClassification:string; ticketCode:string; checkedInAt:string|null; createdAt:string
}
export type ApiEnterpriseExamScript = {
  id:string; academicPeriodId:string; courseUnitId:string; studentId:string
  scriptCode:string; anonymousMark:number|null; status:string; createdAt:string
}
export type ApiEnterpriseRegulatoryExport = {
  id:string; exportType:string; academicYear:string; recordCount:number; summary:string; createdAt:string
}
export type ApiEnterpriseRegulatoryExportPack =
  | 'NCHE_ENROLMENT' | 'NCHE_EXAM_OUTCOMES' | 'EMIS_ADMISSIONS'
  | 'TAX_FINANCE' | 'ATTENDANCE_SUMMARY' | 'LIBRARY_CLEARANCE'
export type ApiSystemHealth = {
  status:string
  checkedAt:string
  checks:Array<{key:string;label:string;status:string;detail:string}>
}
export type ApiSystemIntegration = {
  id:string;name:string;channel:string;configurationStatus:'CONFIGURED'|'NOT_CONFIGURED';probeSupported:boolean
}
export type ApiIntegrationProbe = {
  id:string;status:'UP'|'DOWN'|'NOT_CONFIGURED'|'NOT_SUPPORTED';checkedAt:string;durationMillis:number;detail:string
}
export type ApiMaintenanceWindow = {
  id:string;title:string;message:string;startsAt:string;endsAt:string;published:boolean
  createdBy:string;createdAt:string;cancelledAt:string|null;cancelledBy:string|null
}
export type ApiMaintenanceNotice = Pick<ApiMaintenanceWindow, 'id'|'title'|'message'|'startsAt'|'endsAt'>
export type ApiRetentionPolicy = {
  id:string;resourceType:'AUDIT_EVENTS';retentionDays:number;enabled:boolean;reason:string
  createdBy:string;updatedBy:string;createdAt:string;updatedAt:string
}
export type ApiRetentionPreview = {
  resourceType:'AUDIT_EVENTS';retentionDays:number;generatedAt:string;cutoffAt:string
  candidateCount:number;deletionExecuted:boolean;disclosure:string
}
export type ApiRetentionApproval = {
  id:string;policyId:string;retentionDaysSnapshot:number;cutoffAt:string;candidateCount:number
  requestReason:string|null;requestedBy:string;requestedAt:string;status:'PENDING'|'APPROVED'|'REJECTED'
  decidedBy:string|null;decidedAt:string|null;decisionReason:string|null
}
export type ApiConfigurationBaseline = {
  baselineAvailable:boolean;checkedAt:string;approvedAt:string|null;approvedBy:string|null
  approvalReason:string|null;currentSnapshot:Record<string,string>;approvedSnapshot:Record<string,string>
  drifts:Array<{key:string;approvedStatus:string;currentStatus:string}>
}
export type ApiConfigurationBaselineRequest = {
  id:string;reason:string;requestedBy:string;requestedAt:string;status:'PENDING'|'APPROVED'|'REJECTED'
  decidedBy:string|null;decidedAt:string|null;decisionReason:string|null
}
export type ApiSecurityAccount = {
  id:string;firstName:string;lastName:string;email:string;active:boolean;emailVerified:boolean
  emailMfaEnabled:boolean;totpMfaEnabled:boolean;roleNames:string[];activeSessions:number
}
export type ApiSecurityEvent = {
  id:string;relatedRecordId:string|null;occurredAt:string;summary:string
  eventType?:string;outcome?:string;accountLabel?:string|null;details?:string|null
}
export type ApiUserSession = {
  id:string;issuedAt:string;expiresAt:string;revokedAt:string|null;revokeReason:string|null
}
export type ApiMfaRecoveryRequest = {
  id:string;targetAccountId:string;requestedBy:string;reason:string
  status:'PENDING'|'APPROVED'|'REJECTED';requestedAt:string
  decidedBy:string|null;decidedAt:string|null;decisionReason:string|null
}
export type ApiNotification = {
  id:string; recipientUserId:string|null; recipient:string|null; recipientPhone:string|null
  subject:string; body:string; category:'ACADEMIC'|'ADMISSIONS'|'FINANCE'|'DOCUMENTS'|'LIBRARY'|'SECURITY'|'GENERAL'
  status:'QUEUE'|'SENT'|'FAILED'; attemptCount:number; lastError:string|null
  nextAttemptAt:string|null; sentAt:string|null; createdAt:string; readAt:string|null; scheduledAt:string|null
  deliveries:ApiNotificationDelivery[]
}
export type ApiNotificationDelivery = {
  id:string; channel:'EMAIL'|'SMS'|'PUSH'; recipientAddress:string
  status:'QUEUE'|'PROCESSING'|'SENT'|'DELIVERED'|'FAILED'; attemptCount:number; lastError:string|null
  nextAttemptAt:string|null; sentAt:string|null; deliveredAt:string|null; providerMessageId:string|null; createdAt:string
}
export type ApiNotificationTemplate = {
  id:string; templateKey:string; name:string
  category:ApiNotification['category']; subjectTemplate:string; bodyTemplate:string
  allowedVariables:string[]; active:boolean; version:number; createdAt:string; updatedAt:string
}
export type ApiNotificationSchedule = {
  id:string; templateId:string; recipientEmail:string|null; recipientPhone:string|null
  emailEnabled:boolean; smsEnabled:boolean; nextRunAt:string
  frequency:'ONCE'|'DAILY'|'WEEKLY'|'MONTHLY'; endsAt:string|null; active:boolean
  lastRunAt:string|null; createdAt:string
}
export type ApiNotificationDeliveryHistory = {
  notification:ApiNotification; deliveries:ApiNotificationDelivery[]
  auditEvents:Array<{id:string;actorUserId:string|null;actorName:string;action:string;details:string;occurredAt:string}>
}
export type ApiCommunicationAudienceType = 'ALL_ACTIVE'|'ROLE'
export type ApiCommunicationCampaignStatus =
  'DRAFT'|'PENDING_APPROVAL'|'APPROVED'|'REJECTED'|'SCHEDULED'|'DISPATCHED'|'CANCELLED'
export type ApiCommunicationAudienceOption = {
  type:ApiCommunicationAudienceType;roleName:string|null;label:string;activeRecipients:number
}
export type ApiCommunicationCampaign = {
  id:string;reference:string;name:string;templateId:string
  category:ApiNotification['category'];audienceType:ApiCommunicationAudienceType;audienceRole:string|null
  status:ApiCommunicationCampaignStatus;createdBy:string;submittedBy:string|null;decidedBy:string|null
  decisionNote:string;scheduledAt:string|null;dispatchedAt:string|null;estimatedAudience:number
  recipientCount:number;pendingDeliveries:number;sentDeliveries:number;deliveredDeliveries:number
  failedDeliveries:number;variables:Record<string,string>;createdAt:string;updatedAt:string
}
export type ApiNotificationPreferences = {
  recipientUserId:string; emailEnabled:boolean; smsEnabled:boolean
  categories:Array<{category:ApiNotification['category'];emailEnabled:boolean;smsEnabled:boolean}>
  updatedAt:string|null
}
export type ApiLibraryCatalogue = {
  id: string
  title: string
  author: string
  isbn: string | null
  publisher: string | null
  subject: string | null
  publicationYear: number | null
  availableCopies: number
}
export type ApiLibraryCopy = { id: string; catalogueItemId: string; barcode: string; location: string; status: 'AVAILABLE' | 'ON_LOAN' | 'LOST' | 'REPAIR' }
export type ApiLibraryLoan = {
  id: string
  barcode: string
  title: string
  studentNumber: string
  studentName: string
  issuedAt: string
  dueOn: string
  renewalCount: number
  overdueDays: number
  fines:Array<{currency:string;amount:number}>
  currency: string
}
export type ApiLibraryClearance = { id: string; studentNumber: string; studentName: string; status: string; reason: string; checkedAt: string }
export type ApiLibrarySummary = { catalogueTitles: number; availableCopies: number; activeLoans: number; overdueLoans: number }
export type ApiLibraryPolicy = {
  loanDays:number; maxRenewals:number; holdPickupHours:number; reservationExpiryDays:number
  dueReminderDays:number; firstOverdueNoticeDays:number; secondOverdueNoticeDays:number
  finalOverdueNoticeDays:number; fineGraceDays:number; finePerDay:number; fineCap:number|null
  currency:string; updatedAt:string
}
export type ApiLibraryReservation = {
  id:string; catalogueItemId:string; title:string; studentId:string; studentNumber:string
  studentName:string; copyId:string|null; copyBarcode:string|null
  status:'PENDING'|'READY'|'FULFILLED'|'CANCELLED'|'EXPIRED'
  requestedAt:string; expiresAt:string; readyAt:string|null
}
export type ApiDocumentTemplate = {
  id: string
  templateKey: string
  version: number
  name: string
  documentTitle: string
  institutionName: string
  institutionAddress: string | null
  logoUrl: string | null
  logoAssetId: string | null
  headerText: string | null
  bodyText: string
  signatureLabel: string
  footerText: string | null
  status: 'DRAFT' | 'PENDING_APPROVAL' | 'CHANGES_REQUESTED' | 'PUBLISHED'
  submittedBy: string | null
  submittedAt: string | null
  decidedBy: string | null
  decidedAt: string | null
  decisionNote: string | null
}
export type ApiDocumentTemplatePayload = Pick<ApiDocumentTemplate,
  'templateKey' | 'name' | 'documentTitle' | 'institutionName' | 'institutionAddress' |
  'logoUrl' | 'logoAssetId' | 'headerText' | 'bodyText' | 'signatureLabel' | 'footerText'>
export type ApiDocumentVerification = {
  reference: string
  issuedAt: string
  documentTitle: string
  templateName: string
  institutionName: string
  templateVersion: number
  documentStatus: 'ACTIVE' | 'REVOKED'
  integrityStatus: 'VERIFIED' | 'FAILED'
  recordedSha256: string | null
  actualSha256: string
  recordedFileSize: number | null
  actualFileSize: number
}
export type ApiIssuedDocument = {
  id: string
  reference: string
  templateId: string
  templateName: string
  templateVersion: number
  studentId: string
  studentNumber: string
  studentName: string
  issuedAt: string
  template: ApiDocumentTemplate
  sha256Hash: string | null
  fileSize: number | null
  documentTitleSnapshot: string
  institutionNameSnapshot: string
  status: 'ACTIVE' | 'REVOKED'
  revokedAt: string | null
  revokedBy: string | null
  revocationReason: string | null
  reissuedFromId: string | null
  reissuedDocumentId: string | null
}
export type ApiOfficialDocumentRequest = {
  id: string
  templateId: string
  templateName: string
  documentTitle: string
  templateVersion: number
  studentId: string
  requestNote: string | null
  status: 'PENDING' | 'ISSUED' | 'DECLINED'
  requestedAt: string
  decidedAt: string | null
  decisionNote: string | null
  issuedDocumentId: string | null
}
export type ApiRequestableDocumentTemplate = {
  id: string
  templateKey: string
  version: number
  name: string
  documentTitle: string
}

function pageParams(page: number, size: number, sort?: string) {
  const params = new URLSearchParams({ page: String(page), size: String(size) })
  if (sort) params.set('sort', sort)
  return params
}

type ApiErrorPayload = {
  code?: unknown
  message?: unknown
  fields?: unknown
}

function humanizeFieldName(field: string) {
  const words = field.replace(/([a-z0-9])([A-Z])/g, '$1 $2').replace(/[_-]+/g, ' ')
  return words.charAt(0).toUpperCase() + words.slice(1)
}

function validationErrorMessage(fields: unknown) {
  if (!fields || typeof fields !== 'object' || Array.isArray(fields)) return ''
  const messages = Object.entries(fields as Record<string, unknown>)
    .filter((entry): entry is [string, string] => typeof entry[1] === 'string' && entry[1].trim().length > 0)
    .slice(0, 3)
    .map(([field, value]) => {
      const message = value.trim()
        .replace(/^must not be (?:blank|null)$/i, 'is required')
        .replace(/^must be a well-formed email address$/i, 'must be a valid email address')
        .replace(/^must be greater than or equal to (.+)$/i, 'must be at least $1')
        .replace(/^must be less than or equal to (.+)$/i, 'must be no more than $1')
      return `${humanizeFieldName(field)} ${message}`
    })
  return messages.length ? `Please check ${messages.join('; ')}.` : ''
}

function userFacingApiError(status: number, path: string, payload: ApiErrorPayload | null) {
  const endpoint = path.split('?')[0].replace(/\/+$/, '')
  const code = typeof payload?.code === 'string' ? payload.code.toUpperCase() : ''
  const message = typeof payload?.message === 'string' ? payload.message.trim() : ''
  const isBadCredentials = /^(?:invalid|bad) credentials\.?$/i.test(message)

  if (endpoint === '/auth/login' && (status === 401 || isBadCredentials || code === 'BAD_CREDENTIALS')) {
    return 'Sign-in failed. Check your credentials and confirm this portal is set to the correct institution.'
  }
  if (endpoint === '/auth/login/verify-mfa' && (status === 401 || /invalid.*(?:code|credential)|(?:code|challenge).*expired/i.test(message))) {
    return 'The verification code is incorrect or expired. Check it and try again.'
  }
  if ((['/auth/me', '/auth/me/bootstrap'].includes(endpoint) && (status === 401 || status === 403))
    || (endpoint === '/auth/refresh' && (status === 401 || status === 403))) {
    return 'Your session is missing or expired. Sign in again.'
  }
  if (status === 401) return 'Your session has expired. Sign in again.'
  if (status === 403) return 'You do not have permission to do that. Contact your administrator if you need access.'
  if (status === 404 && (!message || /not found|no handler|no static resource/i.test(message))) {
    return 'We could not find that record. Refresh and try again.'
  }
  if (status === 408 || status === 429) return 'The request took too long or was sent too often. Wait a moment and try again.'
  if (status === 502 || status === 503 || status === 504) return 'The service is temporarily unavailable. Try again shortly.'
  if (status >= 500) return 'Something went wrong on our end. Please try again. If it continues, contact support.'

  if (code === 'VALIDATION_ERROR' || payload?.fields) {
    return validationErrorMessage(payload?.fields) || 'Please check the information you entered and try again.'
  }

  if (message && !/(?:^request failed\b|\b(?:exception|sqlstate|jdbc|hibernate|stack trace|caused by|internal server error|failed to execute|could not execute|no qualifying bean|constraint violation)\b)/i.test(message)) {
    return message
  }
  if (status === 400) return 'Please check the information you entered and try again.'
  return 'We could not complete that request. Please try again.'
}

async function fetchApi(path: string, init: RequestInit) {
  try {
    return await fetch(`${apiBaseUrl}${path}`, {
      ...init,
      credentials: init.credentials ?? 'include',
    })
  } catch (error) {
    if (error instanceof Error && error.name === 'AbortError') {
      throw new Error('The request was cancelled. Try again if you still need it.')
    }
    throw new Error('We could not connect to the server. Check your connection and try again.')
  }
}

let csrfToken: string | null = null
let csrfTokenRequest: Promise<string> | null = null

async function getCsrfToken(): Promise<string> {
  if (csrfToken) return csrfToken
  if (!csrfTokenRequest) {
    csrfTokenRequest = (async () => {
      const response = await fetchApi('/auth/csrf', {
        headers: { 'X-Institution-Code': institutionCode },
      })
      if (!response.ok) throw await responseError(response, '/auth/csrf')
      const payload = await response.json() as { token?: unknown }
      if (typeof payload.token !== 'string' || !payload.token) {
        throw new Error('The server did not issue a CSRF token.')
      }
      csrfToken = payload.token
      return payload.token
    })().finally(() => {
      csrfTokenRequest = null
    })
  }
  return csrfTokenRequest
}

async function requestWithUploadProgress<T>(
  path: string,
  body: FormData | string,
  onProgress?: (percentage: number) => void,
  contentType?: string,
): Promise<T> {
  const token = await getCsrfToken()
  return new Promise<T>((resolve, reject) => {
    const xhr = new XMLHttpRequest()
    xhr.open('POST', `${apiBaseUrl}${path}`)
    xhr.withCredentials = true
    xhr.setRequestHeader('X-Institution-Code', institutionCode)
    xhr.setRequestHeader('X-XSRF-TOKEN', token)
    if (contentType) xhr.setRequestHeader('Content-Type', contentType)
    xhr.upload.addEventListener('progress', (event) => {
      if (event.lengthComputable) onProgress?.(Math.min(95, Math.round((event.loaded / event.total) * 95)))
    })
    xhr.upload.addEventListener('load', () => onProgress?.(95))
    xhr.addEventListener('load', () => {
      if (xhr.status < 200 || xhr.status >= 300) {
        let payload: ApiErrorPayload | null = null
        try {
          payload = xhr.responseText ? JSON.parse(xhr.responseText) as ApiErrorPayload : null
        } catch {
          payload = null
        }
        reject(new Error(userFacingApiError(xhr.status, path, payload)))
        return
      }
      if (xhr.status === 204) {
        resolve(undefined as T)
        return
      }
      try {
        resolve(JSON.parse(xhr.responseText) as T)
        onProgress?.(100)
      } catch (error) {
        reject(error)
      }
    })
    xhr.addEventListener('error', () => reject(new Error('We could not connect to the server. Check your connection and try again.')))
    xhr.addEventListener('abort', () => reject(new Error('The request was cancelled. Try again if you still need it.')))
    onProgress?.(0)
    xhr.send(body)
  })
}

async function responseError(response: Response, path: string) {
  const payload = await response.json().catch(() => null) as ApiErrorPayload | null
  return new Error(userFacingApiError(response.status, path, payload))
}

function normalizePageResponse(value: unknown): unknown {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return value
  const response = value as Record<string, unknown>
  const page = response.page
  if (!Array.isArray(response.content) || !page || typeof page !== 'object' || Array.isArray(page)) return value
  return { ...response, ...(page as Record<string, unknown>) }
}

const referenceDataCache = new Map<string, { expiresAt: number; value: Promise<unknown> }>()
let staffSessionRefreshRequest: Promise<void> | null = null

function cachedReferenceData<T>(key: string, load: () => Promise<T>): Promise<T> {
  const cached = referenceDataCache.get(key)
  if (cached && cached.expiresAt > Date.now()) return cached.value as Promise<T>

  const value = load()
  referenceDataCache.set(key, { expiresAt: Date.now() + 30_000, value })
  void value.catch(() => {
    if (referenceDataCache.get(key)?.value === value) referenceDataCache.delete(key)
  })
  return value
}

function invalidateReferenceData(key: string) {
  referenceDataCache.delete(key)
}

async function request<T>(path: string, init: RequestInit = {}, options: { applicantToken?: string; omitStaffToken?: boolean } = {}): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('X-Institution-Code', institutionCode)
  if (!(init.body instanceof FormData) && init.body !== undefined) headers.set('Content-Type', 'application/json')
  if (options.applicantToken) headers.set('X-Applicant-Token', options.applicantToken)
  const method = (init.method ?? 'GET').toUpperCase()
  const isAuthEndpoint = /^\/auth\/(login|login\/email-code|login\/verify-mfa|refresh|logout)/.test(path)
  if (!['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method) && !isAuthEndpoint) {
    headers.set('X-XSRF-TOKEN', await getCsrfToken())
  }
  const timeoutSignal = !init.signal && typeof AbortSignal !== 'undefined' && 'timeout' in AbortSignal
    ? AbortSignal.timeout(30_000)
    : undefined
  let response = await fetchApi(path, { ...init, headers, signal: init.signal ?? timeoutSignal })
  const canRefreshUnauthorizedRequest = !path.startsWith('/auth/')
    || path.split('?')[0] === '/auth/me/preferences'
  if (response.status === 401 && !options.applicantToken && !options.omitStaffToken
    && canRefreshUnauthorizedRequest && hasStaffToken()) {
    await refreshStaffSessionOnce()
    response = await fetchApi(path, { ...init, headers, signal: init.signal ?? timeoutSignal })
    if (response.status === 401) clearStaffToken()
  }
  if (!response.ok) throw await responseError(response, path)
  if (response.status === 204) return undefined as T
  return normalizePageResponse(await response.json()) as T
}

function refreshStaffSessionOnce() {
  if (!staffSessionRefreshRequest) {
    staffSessionRefreshRequest = request<LoginResponse>(
      `/auth/refresh?remember=${shouldRememberStaffSession()}`,
      { method: 'POST' },
    ).then(() => undefined).catch((error: unknown) => {
      if (error instanceof Error && error.message === 'Your session is missing or expired. Sign in again.') {
        clearStaffToken()
      }
      throw error
    }).finally(() => {
      staffSessionRefreshRequest = null
    })
  }
  return staffSessionRefreshRequest
}

async function requestBlob(path: string): Promise<Blob> {
  const headers = new Headers({ 'X-Institution-Code': institutionCode })
  const response = await fetchApi(path, { headers })
  if (!response.ok) throw await responseError(response, path)
  return response.blob()
}

export const admissionsApi = {
  login(identifier: string, password: string, remember = true) {
    return request<LoginResponse>(`/auth/login?remember=${remember}`, {
      method: 'POST',
      body: JSON.stringify({ identifier, password }),
    })
  },
  verifyMfa(challengeToken: string, method: 'EMAIL' | 'TOTP', code: string, remember = true) {
    return request<LoginResponse>(`/auth/login/verify-mfa?remember=${remember}`, {
      method: 'POST',
      body: JSON.stringify({ challengeToken, method, code }),
    })
  },
  refreshStaffSession(remember: boolean) {
    return request<LoginResponse>(`/auth/refresh?remember=${remember}`, { method: 'POST' })
  },
  logout() {
    return request<void>('/auth/logout', { method: 'POST' })
  },
  sendMfaEmailCode(challengeToken: string) {
    return request<{ message: string }>('/auth/login/email-code', {
      method: 'POST',
      body: JSON.stringify({ challengeToken }),
    }, { omitStaffToken: true })
  },
  requestPasswordReset(email: string) {
    return request<{ message: string }>('/auth/forgot-password', {
      method: 'POST',
      body: JSON.stringify({ email }),
    }, { omitStaffToken: true })
  },
  resetPassword(token: string, password: string) {
    return request<{ message: string }>('/auth/reset-password', {
      method: 'POST',
      body: JSON.stringify({ token, password }),
    }, { omitStaffToken: true })
  },
  activateAccount(token: string, password: string) {
    return request<{ message: string }>('/auth/activate', {
      method: 'POST',
      body: JSON.stringify({ token, password }),
    }, { omitStaffToken: true })
  },
  inviteUser(invite: {
    email: string; firstName: string; lastName: string; roleName: string; sensitiveRoleConfirmation?: string
  }) {
    return request<{ message: string }>('/auth/invitations', {
      method: 'POST',
      body: JSON.stringify(invite),
    })
  },
  mfaStatus() {
    return request<MfaStatus>('/auth/mfa')
  },
  beginEmailMfaSetup() {
    return request<{ challengeToken: string }>('/auth/mfa/email/setup', { method: 'POST' })
  },
  verifyEmailMfaSetup(challengeToken: string, code: string) {
    return request<{ message: string }>('/auth/mfa/email/verify', {
      method: 'POST',
      body: JSON.stringify({ challengeToken, code }),
    })
  },
  disableEmailMfa() {
    return request<{ message: string }>('/auth/mfa/email', { method: 'DELETE' })
  },
  beginTotpSetup() {
    return request<TotpSetup>('/auth/mfa/totp/setup', { method: 'POST' })
  },
  verifyTotpSetup(code: string) {
    return request<{ message: string }>('/auth/mfa/totp/verify', {
      method: 'POST',
      body: JSON.stringify({ code }),
    })
  },
  disableTotp() {
    return request<{ message: string }>('/auth/mfa/totp', { method: 'DELETE' })
  },
  currentUser() {
    return request<ApiCurrentUser>('/auth/me')
  },
  sessionBootstrap() {
    return request<ApiSessionBootstrap>('/auth/me/bootstrap').catch(async (error: unknown) => {
      if (!(error instanceof Error) || error.message !== 'Your session is missing or expired. Sign in again.') {
        throw error
      }
      await refreshStaffSessionOnce()
      try {
        return await request<ApiSessionBootstrap>('/auth/me/bootstrap')
      } catch (retryError) {
        if (retryError instanceof Error
          && retryError.message === 'Your session is missing or expired. Sign in again.') {
          clearStaffToken()
        }
        throw retryError
      }
    })
  },
  accountPreferences() {
    return request<ApiAccountPreferences>('/auth/me/preferences')
  },
  updateAccountPreferences(payload: ApiAccountPreferences) {
    return request<ApiAccountPreferences>('/auth/me/preferences', {
      method: 'PUT',
      body: JSON.stringify(payload),
    })
  },
  changeMyPassword(currentPassword: string, newPassword: string) {
    return request<{ message: string }>('/auth/me/change-password', {
      method: 'POST',
      body: JSON.stringify({ currentPassword, newPassword }),
    })
  },
  mySessions() {
    return request<Array<{
      id: string; issuedAt: string; expiresAt: string; revokedAt: string | null; active: boolean
    }>>('/auth/me/sessions')
  },
  revokeMySession(sessionId: string) {
    return request<void>(`/auth/me/sessions/${encodeURIComponent(sessionId)}`, {
      method: 'DELETE',
    })
  },
  revokeAllMySessions() {
    return request<{ revokedCount: number; message: string }>('/auth/me/sessions/revoke-all', {
      method: 'POST',
    })
  },
  getPasswordPolicy() {
    return request<{
      rotationEnabled: boolean
      privilegedMaxAgeDays: number
      warnDaysBeforeExpiry: number
      maxFailedAttempts: number
      lockoutMinutes: number
    }>('/auth/password-policy')
  },
  updatePasswordPolicy(payload: {
    rotationEnabled: boolean
    privilegedMaxAgeDays: number
    warnDaysBeforeExpiry: number
    maxFailedAttempts: number
    lockoutMinutes: number
  }) {
    return request<{
      rotationEnabled: boolean
      privilegedMaxAgeDays: number
      warnDaysBeforeExpiry: number
      maxFailedAttempts: number
      lockoutMinutes: number
    }>('/auth/password-policy', {
      method: 'PUT',
      body: JSON.stringify(payload),
    })
  },
  academicUnits(type?: ApiAcademicUnitType) {
    const params = new URLSearchParams()
    if (type) params.set('type', type)
    const query = params.toString()
    return request<ApiAcademicUnit[]>(`/academics/academic-units${query ? `?${query}` : ''}`)
  },
  academicInstitutionOverview() {
    return request<ApiInstitutionAcademicOverview>('/academics/overview')
  },
  academicRecordStudentCount(type:'CAMPUS'|'UNIT'|'DEPARTMENT'|'PROGRAMME',id:string) {
    return request<ApiAcademicRecordStudentCount>(
      `/academics/records/${encodeURIComponent(type)}/${encodeURIComponent(id)}/student-count`)
  },
  createAcademicUnit(payload: { type: ApiAcademicUnitType; code: string; name: string; parentUnitId?: string; campusId?: string }) {
    return request<ApiAcademicUnit>('/academics/academic-units', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateAcademicUnit(id: string, payload: { name: string; parentUnitId?: string; campusId?: string }) {
    return request<ApiAcademicUnit>(`/academics/academic-units/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(payload) })
  },
  changeAcademicUnitStatus(id: string, active: boolean) {
    return request<ApiAcademicUnit>(`/academics/academic-units/${encodeURIComponent(id)}/status`, { method: 'PATCH', body: JSON.stringify({ active }) })
  },
  academicProgrammes() {
    return request<ApiAcademicProgramme[]>('/academics/programmes')
  },
  programmes() {
    return request<ApiProgramme[]>('/academics/programmes')
  },
  createAcademicProgramme(payload: { code: string; name: string; faculty?: string; departmentId: string; durationYears: number; totalCredits: number }) {
    return request<ApiAcademicProgramme>('/academics/programmes', { method: 'POST', body: JSON.stringify(payload) }).then((result) => {
      invalidateReferenceData(`admissions-catalog:${institutionCode}`)
      return result
    })
  },
  updateAcademicProgramme(id: string, payload: { code: string; name: string; faculty?: string; departmentId: string; durationYears: number; totalCredits: number }) {
    return request<ApiAcademicProgramme>(`/academics/programmes/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(payload) }).then((result) => {
      invalidateReferenceData(`admissions-catalog:${institutionCode}`)
      return result
    })
  },
  changeAcademicProgrammeStatus(id: string, active: boolean) {
    return request<ApiAcademicProgramme>(`/academics/programmes/${encodeURIComponent(id)}/status`, { method: 'PATCH', body: JSON.stringify({ active }) }).then((result) => {
      invalidateReferenceData(`admissions-catalog:${institutionCode}`)
      return result
    })
  },
  academicCourses(programmeId?:string) {
    const query = programmeId ? `?programmeId=${encodeURIComponent(programmeId)}` : ''
    return request<ApiAcademicCourse[]>(`/academics/courses${query}`)
  },
  courseUnits() {
    return request<ApiCourseUnit[]>('/academics/courses')
  },
  createAcademicCourse(payload: { code: string; title: string; creditUnits: number; programmeId: string }) {
    return request<ApiAcademicCourse>('/academics/courses', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateAcademicCourse(id: string, payload: { code: string; title: string; creditUnits: number; programmeId: string }) {
    return request<ApiAcademicCourse>(`/academics/courses/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(payload) })
  },
  changeAcademicCourseStatus(id: string, active: boolean) {
    return request<ApiAcademicCourse>(`/academics/courses/${encodeURIComponent(id)}/status`, { method: 'PATCH', body: JSON.stringify({ active }) })
  },
  academicPeriods() {
    return request<ApiAcademicPeriod[]>('/academics/periods')
  },
  createAcademicPeriod(payload: { academicYear: string; semester: ApiAcademicPeriod['semester']; startsOn: string; endsOn: string; active: boolean; registrationOpensOn?: string; registrationClosesOn?: string }) {
    return request<ApiAcademicPeriod>('/academics/periods', { method: 'POST', body: JSON.stringify(payload) })
  },
  activateAcademicPeriod(id: string) {
    return request<ApiAcademicPeriod>(`/academics/periods/${encodeURIComponent(id)}/activate`, { method: 'POST' })
  },
  campuses() {
    return cachedReferenceData(`institution-campuses:${currentStaffCacheScope()}`, () => request<ApiCampus[]>('/institutions/campuses'))
  },
  currentInstitution() {
    return request<ApiInstitution>('/institutions/current')
  },
  institutionAppearance() {
    return request<ApiInstitutionAppearance>('/institutions/current/appearance')
  },
  updateInstitutionAppearance(payload: ApiInstitutionAppearance) {
    return request<ApiInstitutionAppearance>('/institutions/current/appearance', {
      method:'PUT',
      body:JSON.stringify(payload),
    })
  },
  updateInstitution(id: string, payload: {
    name:string; shortName?:string; location?:string; email?:string; phone?:string
    address?:string; locale?:string; timezone:string; currency:string
  }) {
    return request<ApiInstitution>(`/institutions/${encodeURIComponent(id)}`, {
      method:'PUT',
      body:JSON.stringify(payload),
    })
  },
  uploadInstitutionLogo(file: File) {
    const formData = new FormData()
    formData.append('file', file)
    return request<{ logoDataUrl: string }>('/institutions/current/logo', {
      method: 'POST',
      body: formData,
    })
  },
  removeInstitutionLogo() {
    return request<void>('/institutions/current/logo', { method: 'DELETE' })
  },
  createCampus(payload: { code: string; name: string; location?: string; active: boolean }) {
    return request<ApiCampus>('/institutions/campuses', { method: 'POST', body: JSON.stringify(payload) }).then((campus) => {
      invalidateReferenceData(`institution-campuses:${currentStaffCacheScope()}`)
      return campus
    })
  },
  updateCampus(id: string, payload: { code: string; name: string; location?: string; active: boolean }) {
    return request<ApiCampus>(`/institutions/campuses/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(payload) }).then((campus) => {
      invalidateReferenceData(`institution-campuses:${currentStaffCacheScope()}`)
      return campus
    })
  },
  curricula() {
    return request<ApiCurriculum[]>('/academics/curricula')
  },
  createCurriculum(payload: {
    code: string
    name: string
    programmeId: string
    academicYear: string
    items: Array<{ courseUnitId: string; yearLevel: number; semester: ApiAcademicPeriod['semester']; requirementType: 'REQUIRED' | 'ELECTIVE' }>
  }) {
    return request<ApiCurriculum>('/academics/curricula', { method: 'POST', body: JSON.stringify(payload) })
  },
  publishCurriculum(id: string) {
    return request<ApiCurriculum>(`/academics/curricula/${encodeURIComponent(id)}/publish`, { method: 'POST' })
  },
  archiveCurriculum(id: string) {
    return request<ApiCurriculum>(`/academics/curricula/${encodeURIComponent(id)}/archive`, { method: 'POST' })
  },
  coursePrerequisites(courseId: string) {
    return request<ApiPrerequisites>(`/academics/courses/${encodeURIComponent(courseId)}/prerequisites`)
  },
  replaceCoursePrerequisites(courseId: string, prerequisiteCourseIds: string[]) {
    return request<ApiPrerequisites>(`/academics/courses/${encodeURIComponent(courseId)}/prerequisites`, {
      method: 'PUT',
      body: JSON.stringify({ prerequisiteCourseIds }),
    })
  },
  gradingScales() {
    return request<ApiGradingScale[]>('/academics/grading-scales')
  },
  createGradingScale(payload: {
    code: string
    name: string
    awardLevel: string
    scaleType: string
    minimumScore: number
    maximumScore: number
    passMark: number
    effectiveFrom: string
    bands: Array<{ grade: string; minimumScore: number; maximumScore: number; gradePoints: number | null; passGrade: boolean }>
  }) {
    return request<ApiGradingScale>('/academics/grading-scales', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateGradingScale(id: string, payload: {
    code: string
    name: string
    awardLevel: string
    scaleType: string
    minimumScore: number
    maximumScore: number
    passMark: number
    effectiveFrom: string
    bands: Array<{ grade: string; minimumScore: number; maximumScore: number; gradePoints: number | null; passGrade: boolean }>
  }) {
    return request<ApiGradingScale>(`/academics/grading-scales/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(payload) })
  },
  changeGradingScaleStatus(id: string, active: boolean) {
    return request<ApiGradingScale>(`/academics/grading-scales/${encodeURIComponent(id)}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ active }),
    })
  },
  teachingRooms() { return request<ApiRoom[]>('/teaching/rooms') },
  createTeachingRoom(payload: { code: string; name: string; location?: string; capacity: number; active: boolean }) {
    return request<ApiRoom>('/teaching/rooms', { method: 'POST', body: JSON.stringify(payload) })
  },
  lecturerWorkload(academicPeriodId: string) {
    return request<Array<{ lecturerId: string; scheduledContactHours: number; contractualHours: number | null; allocationStatus: string }>>(
      `/teaching/analytics/lecturer-workload?academicPeriodId=${encodeURIComponent(academicPeriodId)}`)
  },
  setContractualWorkload(payload: { academicPeriodId: string; lecturerId: string; contractualHours: number }) {
    return request<{ lecturerId: string; scheduledContactHours: number; contractualHours: number | null; allocationStatus: string }>(
      '/teaching/analytics/lecturer-workload/contractual-target', { method: 'PUT', body: JSON.stringify(payload) })
  },
  roomUtilization(academicPeriodId: string) {
    return request<Array<{ roomId: string; roomCode: string; capacity: number; scheduledSessions: number; scheduledSeats: number; registeredStudentSeats: number; seatUtilizationPercent: number }>>(
      `/teaching/analytics/room-utilization?academicPeriodId=${encodeURIComponent(academicPeriodId)}`)
  },
  bulkCreateTeachingRooms(payload: {
    wingPrefix?: string; separator?: string; startNumber: number; endNumber: number; zeroPad: number;
    namePrefix?: string; location?: string; capacity: number; active: boolean
  }) {
    return request<{ requestedCount: number; createdCount: number; skippedCount: number; sampleCodes: string[] }>(
      '/teaching/rooms/bulk', { method: 'POST', body: JSON.stringify(payload) })
  },
  teachingOfferings(academicPeriodId: string) {
    return request<ApiOffering[]>(`/teaching/offerings?academicPeriodId=${encodeURIComponent(academicPeriodId)}`)
  },
  async courseOfferings() {
    const periods = await request<ApiAcademicPeriod[]>('/academics/periods')
    const active = periods.find((period) => period.active) ?? periods[0]
    return active
      ? request<ApiCourseOffering[]>(`/teaching/offerings?academicPeriodId=${encodeURIComponent(active.id)}`)
      : []
  },
  lecturerOfferings() {
    return request<ApiOffering[]>('/teaching/me/offerings')
  },
  lecturerSessions(date: string) {
    return request<ApiTeachingSession[]>(`/teaching/me/sessions?date=${encodeURIComponent(date)}`)
  },
  lecturerDashboardSummary() {
    return request<ApiLecturerDashboardSummary>('/examinations/me/dashboard-summary')
  },
  lecturerAssessmentComponents(offeringId: string) {
    return request<ApiAssessmentComponent[]>(`/examinations/me/offerings/${encodeURIComponent(offeringId)}/components`)
  },
  lecturerExaminationOfferings() {
    return request<ApiLecturerOffering[]>('/examinations/me/offerings')
  },
  lecturerAssessmentRoster(offeringId: string) {
    return request<ApiAssignedStudent[]>(`/examinations/me/offerings/${encodeURIComponent(offeringId)}/roster`)
  },
  lecturerAssessmentMarks(componentId: string) {
    return request<ApiAssessmentMark[]>(`/examinations/me/components/${encodeURIComponent(componentId)}/marks`)
  },
  recordLecturerAssessmentMark(componentId: string, studentId: string, score: number) {
    return request<ApiAssessmentMark>(`/examinations/me/components/${encodeURIComponent(componentId)}/marks`, {
      method: 'POST',
      body: JSON.stringify({ studentId, score }),
    })
  },
  importLecturerAssessmentMark(componentId: string, studentId: string, score: number) {
    return request<{ imported: boolean; reason: string | null; mark: ApiAssessmentMark | null }>(
      `/examinations/me/components/${encodeURIComponent(componentId)}/marks/import`,
      { method: 'POST', body: JSON.stringify({ studentId, score }) },
    )
  },
  submitLecturerAssessmentMark(markId: string) {
    return request<ApiAssessmentMark>(`/examinations/me/marks/${encodeURIComponent(markId)}/submit`, {
      method: 'POST',
    })
  },
  tutorAssignments() {
    return request<ApiTutorAssignment[]>('/teaching/me/tutor-assignments')
  },
  tutorAssignmentAdministration() {
    return request<ApiTutorAssignment[]>('/teaching/tutor-assignments')
  },
  assignTutor(payload:{ groupCode:string; groupName:string; tutorAccountId:string; studentId:string; reason:string }) {
    return request<ApiTutorAssignment>('/teaching/tutor-assignments',{method:'POST',body:JSON.stringify(payload)})
  },
  revokeTutorAssignment(id:string,reason:string) {
    return request<ApiTutorAssignment>(`/teaching/tutor-assignments/${encodeURIComponent(id)}/revoke`,{
      method:'POST',body:JSON.stringify({reason})
    })
  },
  assignLecturer(offeringId:string,staffAccountId:string) {
    return request<ApiOffering>(`/teaching/offerings/${encodeURIComponent(offeringId)}/lecturer`,{
      method:'PATCH',body:JSON.stringify({assignedStaffId:staffAccountId,reason:'Administrative teaching assignment'})
    })
  },
  studentAttendanceSummary() {
    return request<ApiStudentAttendanceSummary>('/students/me/attendance-summary')
  },
  tutorFollowUps() {
    return request<ApiTutorFollowUp[]>('/teaching/me/tutor-followups')
  },
  tutorAttendance() {
    return request<ApiTutorAttendance[]>('/teaching/me/tutor-followups/attendance')
  },
  createTeachingOffering(payload: { courseUnitId: string; academicPeriodId: string; programmeId: string; cohort?: string; capacity: number; assignedStaffId?: string; campusId?: string }) {
    return request<ApiOffering>('/teaching/offerings', { method: 'POST', body: JSON.stringify(payload) })
  },
  teachingSessions(date: string) {
    return request<ApiTeachingSession[]>(`/teaching/sessions?date=${encodeURIComponent(date)}`)
  },
  registrationDashboardSummary() {
    return request<ApiRegistrationDashboardSummary>('/registrations/dashboard-summary')
  },
  createTeachingSession(payload: { offeringId: string; roomId: string; lecturerId?: string; sessionDate: string; startsAt: string; endsAt: string; sessionType: ApiTeachingSession['sessionType'] }) {
    return request<ApiTeachingSession>('/teaching/sessions', { method: 'POST', body: JSON.stringify(payload) })
  },
  sessionAttendance(sessionId: string) { return request<ApiAttendance[]>(`/teaching/sessions/${encodeURIComponent(sessionId)}/attendance`) },
  recordAttendance(sessionId: string, studentId: string, status: ApiAttendance['status']) {
    return request<ApiAttendance>(`/teaching/sessions/${encodeURIComponent(sessionId)}/attendance`, { method: 'POST', body: JSON.stringify({ studentId, status }) })
  },
  attendanceCorrections() { return request<ApiAttendanceCorrection[]>('/teaching/attendance/corrections') },
  requestAttendanceCorrection(attendanceRecordId: string, requestedStatus: ApiAttendance['status'], reason: string) {
    return request<ApiAttendanceCorrection>('/teaching/attendance/corrections', { method: 'POST', body: JSON.stringify({ attendanceRecordId, requestedStatus, reason }) })
  },
  decideAttendanceCorrection(id: string, approved: boolean, note: string) {
    return request<ApiAttendanceCorrection>(`/teaching/attendance/corrections/${encodeURIComponent(id)}/decision`, { method: 'POST', body: JSON.stringify({ approved, note }) })
  },
  registerCourse(payload: { studentId: string; courseUnitId: string; academicPeriodId: string; offeringId?: string }) {
    return request<ApiCourseRegistration>('/registrations', { method: 'POST', body: JSON.stringify(payload) })
  },
  studentRegistrations(studentId: string, academicPeriodId: string) {
    return request<ApiCourseRegistration[]>(`/registrations/students/${encodeURIComponent(studentId)}?academicPeriodId=${encodeURIComponent(academicPeriodId)}`)
  },
  myRegistrations(academicPeriodId: string) {
    return request<ApiCourseRegistration[]>(`/students/me/registrations?academicPeriodId=${encodeURIComponent(academicPeriodId)}`)
  },
  myRegistrationHistory() {
    return request<ApiStudentRegistrationHistory[]>('/students/me/registration-history')
  },
  myRegistrationSlips() {
    return request<ApiCourseRegistrationSlip[]>('/students/me/registration-slips')
  },
  myRegistrationOptions() {
    return request<ApiStudentRegistrationOption[]>('/students/me/registration-options')
  },
  addMyRegistration(offeringId: string) {
    return request<ApiCourseRegistration>('/students/me/registrations', {
      method: 'POST',
      body: JSON.stringify({ offeringId }),
    })
  },
  requestMyRegistrationDrop(registrationId: string) {
    return request<ApiCourseRegistration>(`/students/me/registrations/${encodeURIComponent(registrationId)}/drop`, {
      method: 'POST',
    })
  },
  periodRegistrations(academicPeriodId: string, status?: ApiCourseRegistration['status']) {
    const params = new URLSearchParams({ academicPeriodId })
    if (status) params.set('status', status)
    return request<ApiCourseRegistration[]>(`/registrations?${params}`)
  },
  requestCourseDrop(registrationId: string) {
    return request<ApiCourseRegistration>(`/registrations/${encodeURIComponent(registrationId)}/request-drop`, { method: 'POST' })
  },
  approveCourseDrop(registrationId: string) {
    return request<ApiCourseRegistration>(`/registrations/${encodeURIComponent(registrationId)}/approve-drop`, { method: 'POST' })
  },
  examinationComponents(offeringId: string) {
    return request<ApiAssessmentComponent[]>(`/examinations/components?offeringId=${encodeURIComponent(offeringId)}`)
  },
  examinationDashboardSummary() {
    return request<ApiExaminationDashboardSummary>('/examinations/dashboard-summary')
  },
  createAssessmentComponent(payload: { code:string; name:string; offeringId:string; weight:number; maximumScore:number }) {
    return request<ApiAssessmentComponent>('/examinations/components', { method:'POST', body:JSON.stringify(payload) })
  },
  submitAssessmentComponent(id:string) {
    return request<ApiAssessmentComponent>(`/examinations/components/${encodeURIComponent(id)}/submit`, { method:'POST' })
  },
  assessmentMarks(componentId:string) {
    return request<ApiAssessmentMark[]>(`/examinations/components/${encodeURIComponent(componentId)}/marks`)
  },
  recordAssessmentMark(componentId:string, studentId:string, score:number) {
    return request<ApiAssessmentMark>(`/examinations/components/${encodeURIComponent(componentId)}/marks`, { method:'POST', body:JSON.stringify({studentId,score}) })
  },
  submitAssessmentMark(id:string) {
    return request<ApiAssessmentMark>(`/examinations/marks/${encodeURIComponent(id)}/submit`, { method:'POST' })
  },
  calculateCourseResult(payload:{ offeringId:string; studentId:string; gradingScaleId:string }) {
    return request<ApiCourseResult>('/examinations/results/calculate', { method:'POST', body:JSON.stringify(payload) })
  },
  offeringResults(offeringId:string) {
    return request<ApiCourseResult[]>(`/examinations/offerings/${encodeURIComponent(offeringId)}/results`)
  },
  moderateCourseResult(id:string, approved:boolean, note='') {
    return request<ApiCourseResult>(`/examinations/results/${encodeURIComponent(id)}/moderate`, { method:'POST', body:JSON.stringify({approved,note}) })
  },
  approveCourseResult(id:string, note='Approved for publication') {
    return request<ApiCourseResult>(`/examinations/results/${encodeURIComponent(id)}/approve`, { method:'POST', body:JSON.stringify({note}) })
  },
  publishCourseResult(id:string) {
    return request<ApiCourseResult>(`/examinations/results/${encodeURIComponent(id)}/publish`, { method:'POST' })
  },
  studentTranscript(studentId:string) {
    return request<ApiTranscript>(`/examinations/students/${encodeURIComponent(studentId)}/transcript`)
  },
  myTranscript() {
    return request<ApiStudentTranscript>('/students/me/transcript')
  },
  resultCorrections() {
    return request<ApiResultCorrection[]>('/examinations/corrections')
  },
  requestResultCorrection(courseResultId:string, reason:string, newTotal:number) {
    return request<ApiResultCorrection>('/examinations/corrections', { method:'POST', body:JSON.stringify({courseResultId,reason,newTotal}) })
  },
  decideResultCorrection(id:string, approved:boolean, note:string) {
    return request<ApiResultCorrection>(`/examinations/corrections/${encodeURIComponent(id)}/decision`, { method:'POST', body:JSON.stringify({approved,note}) })
  },
  financeFeeSchedules() { return request<ApiFeeSchedule[]>('/finance/fee-schedules') },
  financeAcademicPeriods() { return request<ApiFinanceAcademicPeriodLookup[]>('/finance/academic-periods') },
  financeProgrammes() { return request<ApiFinanceProgrammeLookup[]>('/finance/programmes') },
  financeAcademicUnits() { return request<ApiAcademicUnit[]>('/finance/academic-units') },
  financeCampuses() { return request<ApiCampus[]>('/finance/campuses') },
  financeStudentLookup(query:string) {
    const params=new URLSearchParams({query})
    return request<ApiFinanceStudentLookup[]>(`/finance/students/search?${params}`)
  },
  createFinanceFeeSchedule(payload:{
    code:string; name:string; academicPeriodId:string; programmeId?:string; programmeIds?:string[];
    facultyId?:string; departmentId?:string; programmeVersionId?:string;
    academicYearId?:string; semesterId?:string; yearOfStudy?:number;
    studyMode?:string; studentCategory?:string; campusId?:string;
    admissionCategory?:string; currency:string;
    items:Array<{code:string;description:string;amount:number}>
  }) {
    return request<ApiFeeSchedule>('/finance/fee-schedules',{method:'POST',body:JSON.stringify(payload)})
  },
  financeAcademicYears() { return request<ApiAcademicYearLookup[]>('/finance/fee-dimensions/academic-years') },
  financeSemesters(academicYearId?:string) {
    const query=academicYearId?`?academicYearId=${encodeURIComponent(academicYearId)}`:''
    return request<ApiSemesterLookup[]>(`/finance/fee-dimensions/semesters${query}`)
  },
  financeProgrammeVersions(programmeId?:string) {
    const query=programmeId?`?programmeId=${encodeURIComponent(programmeId)}`:''
    return request<ApiProgrammeVersionLookup[]>(`/finance/fee-dimensions/programme-versions${query}`)
  },
  financeInvoices(studentId?:string) {
    const query=studentId?`?studentId=${encodeURIComponent(studentId)}`:''
    return request<ApiInvoice[]>(`/finance/invoices${query}`)
  },
  financeDashboardSummary(includeInvoiceTotals = false) {
    const query = includeInvoiceTotals ? '?includeInvoiceTotals=true' : ''
    return request<ApiFinanceDashboardSummary>(`/finance/dashboard-summary${query}`)
  },
  financePaymentsReceivedTrend() {
    return request<ApiPaymentsReceivedTrend>('/finance/payments-received-trend')
  },
  createFinanceInvoice(payload:{invoiceNumber:string;studentId:string;feeScheduleId:string;dueOn:string}) {
    return request<ApiInvoice>('/finance/invoices',{method:'POST',body:JSON.stringify(payload)})
  },
  postFinanceInvoice(id:string) { return request<ApiInvoice>(`/finance/invoices/${encodeURIComponent(id)}/post`,{method:'POST'}) },
  financeAllPayments() { return request<ApiPayment[]>('/finance/payments') },
  financeAllocations() { return request<ApiPaymentAllocation[]>('/finance/allocations') },
  financeReconciliationBatches() { return request<ApiReconciliationBatch[]>('/finance/reconciliation/batches') },
  financePayments(studentId:string) { return request<ApiPayment[]>(`/finance/students/${encodeURIComponent(studentId)}/payments`) },
  recordFinancePayment(payload:{paymentReference:string;idempotencyKey:string;studentId:string;currency:string;amount:number;paymentMethod:string;sponsorEmail?:string}) {
    return request<ApiPayment>('/finance/payments',{method:'POST',body:JSON.stringify(payload)})
  },
  allocateFinancePayment(id:string,invoiceId:string,amount:number) {
    return request<ApiPayment>(`/finance/payments/${encodeURIComponent(id)}/allocations`,{method:'POST',body:JSON.stringify({invoiceId,amount})})
  },
  reverseFinancePayment(id:string,reason:string,idempotencyKey:string) {
    return request<ApiLedgerEntry>(`/finance/payments/${encodeURIComponent(id)}/reversal`,{method:'POST',body:JSON.stringify({reason,idempotencyKey})})
  },
  financeStatement(studentId:string,currency:string) {
    return request<ApiAccountStatement>(`/finance/students/${encodeURIComponent(studentId)}/statement?currency=${encodeURIComponent(currency)}`)
  },
  myFinanceStatement(currency:string) {
    return request<ApiAccountStatement>(`/students/me/finance-statement?currency=${encodeURIComponent(currency)}`)
  },
  myFinanceReceipts() {
    return request<ApiPayment[]>('/students/me/finance-receipts')
  },
  myFinanceInvoices() {
    return request<ApiInvoice[]>('/students/me/finance-invoices')
  },
  startMyFinanceInvoiceCheckout(invoiceId:string) {
    return request<{
      checkoutUrl:string
      paymentReference:string
      amount:number
      currency:string
      expiresAt:string
    }>(`/students/me/finance-invoices/${encodeURIComponent(invoiceId)}/checkout`,{method:'POST'})
  },
  verifyMyFinanceInvoicePayment(paymentReference:string,transactionId:string) {
    return request<{
      paymentReference:string
      status:string
      invoiceNumber:string
      currency:string
      amount:number
    }>('/students/me/finance-payments/verify',{
      method:'POST',
      body:JSON.stringify({paymentReference,transactionId}),
    })
  },
  createFinanceAdjustment(payload:{studentId:string;currency:string;amount:number;type:'CREDIT'|'DEBIT';reason:string;idempotencyKey:string}) {
    return request<ApiAdjustment>('/finance/adjustments',{method:'POST',body:JSON.stringify(payload)})
  },
  pendingFinanceAdjustments() { return request<ApiAdjustment[]>('/finance/adjustments/pending') },
  financeAdjustments() { return request<ApiAdjustment[]>('/finance/adjustments') },
  decideFinanceAdjustment(id:string,approved:boolean,note:string) {
    return request<ApiAdjustment>(`/finance/adjustments/${encodeURIComponent(id)}/decision`,{method:'POST',body:JSON.stringify({approved,note})})
  },
  requestFinanceRefund(payload:{studentId:string;currency:string;amount:number;reason:string;idempotencyKey:string}) {
    return request<ApiRefund>('/finance/refunds',{method:'POST',body:JSON.stringify(payload)})
  },
  pendingFinanceRefunds() { return request<ApiRefund[]>('/finance/refunds/pending') },
  financeRefunds() { return request<ApiRefund[]>('/finance/refunds') },
  financeRefundTransactions(refundId:string) {
    return request<ApiRefundTransaction[]>(`/finance/refunds/${encodeURIComponent(refundId)}/transactions`)
  },
  financeSponsorshipAllocations(sponsorshipId?:string) {
    const query=sponsorshipId?`?sponsorshipId=${encodeURIComponent(sponsorshipId)}`:''
    return request<ApiSponsorshipAllocation[]>(`/finance/sponsorship-allocations${query}`)
  },
  recordSponsorshipDisbursement(allocationId:string,payload:{amount:number;reference:string}) {
    return request<ApiSponsorshipAllocation>(`/finance/sponsorship-allocations/${encodeURIComponent(allocationId)}/disburse`,{method:'POST',body:JSON.stringify(payload)})
  },
  decideFinanceRefund(id:string,approved:boolean,note:string) {
    return request<ApiRefund>(`/finance/refunds/${encodeURIComponent(id)}/decision`,{method:'POST',body:JSON.stringify({approved,note})})
  },
  generalLedgerReport(reportType: 'TRIAL_BALANCE' | 'INCOME_STATEMENT' | 'BALANCE_SHEET', from?: string, to?: string) {
    const params = new URLSearchParams()
    if (from) params.set('from', from)
    if (to) params.set('to', to)
    const qs = params.toString()
    return request<{ reportType: string; from: string | null; to: string | null; totalDebit: number; totalCredit: number; balanced: boolean; lines: Array<{ accountId: string; accountCode: string; accountName: string; accountType: string; currency: string; debit: number; credit: number; balance: number }> }>(
      `/finance/general-ledger/${reportType}${qs ? `?${qs}` : ''}`)
  },
  fxSettlements() {
    return request<Array<{ id: string; invoiceId: string; paymentId: string; sourceCurrency: string; sourceAmount: number; targetCurrency: string; targetAmount: number; conversionRate: number; realizedGainLossUgx: number; idempotencyKey: string; settledAt: string }>>('/finance/fx-settlements')
  },
  settleFx(payload: { invoiceId: string; sourceCurrency: string; sourceAmount: number; idempotencyKey: string; paymentReference: string }) {
    return request<{ id: string; invoiceId: string; paymentId: string; sourceCurrency: string; sourceAmount: number; targetCurrency: string; targetAmount: number; conversionRate: number; realizedGainLossUgx: number; idempotencyKey: string; settledAt: string }>(
      '/finance/fx-settlements', { method: 'POST', body: JSON.stringify(payload) })
  },
  saveEligibilityCriteria(payload: ApiEligibilityCriteriaPayload, proposalRole = 'ADMISSIONS') {
    return request<ApiEligibilityCriteria>(`/admissions/eligibility-criteria?proposalRole=${encodeURIComponent(proposalRole)}`, { method: 'POST', body: JSON.stringify(payload) })
  },
  publicEligibilityCriteria(intake: string, admissionScheme: string) {
    return request<ApiPublicEligibilityCriteria[]>(
      `/admissions/catalog/eligibility-criteria?intake=${encodeURIComponent(intake)}&admissionScheme=${encodeURIComponent(admissionScheme)}`)
  },
  eligibilityCriteriaProposals(intake: string) {
    return request<ApiEligibilityCriteria[]>(
      `/admissions/eligibility-criteria/proposals?intake=${encodeURIComponent(intake)}`)
  },
  saveEligibilityCriteriaProposal(payload: ApiEligibilityCriteriaPayload, proposalRole: 'ADMISSIONS' | 'DEAN' | 'HOD') {
    return request<ApiEligibilityCriteria>(
      `/admissions/eligibility-criteria/proposals?proposalRole=${encodeURIComponent(proposalRole)}`,
      { method: 'POST', body: JSON.stringify(payload) })
  },
  submitEligibilityCriteriaProposal(id: string) {
    return request<ApiEligibilityCriteria>(
      `/admissions/eligibility-criteria/proposals/${encodeURIComponent(id)}/submit`, { method: 'POST' })
  },
  decideEligibilityCriteriaProposal(id: string, action: 'ENDORSE' | 'APPROVE' | 'RETURN' | 'REJECT', note?: string) {
    return request<ApiEligibilityCriteria>(
      `/admissions/eligibility-criteria/proposals/${encodeURIComponent(id)}/decision`,
      { method: 'POST', body: JSON.stringify({ action, note }) })
  },
  withdrawApplication(id: string, reason?: string) {
    return request<unknown>(`/admissions/applications/${id}/withdraw${reason ? `?reason=${encodeURIComponent(reason)}` : ''}`, { method: 'POST' })
  },
  getEligibilityCriteria(intake: string, programmeId: string, admissionScheme?: string) {
    const scheme = admissionScheme ? `&admissionScheme=${encodeURIComponent(admissionScheme)}` : ''
    return request<ApiEligibilityCriteria>(
      `/admissions/eligibility-criteria?intake=${encodeURIComponent(intake)}&programmeId=${encodeURIComponent(programmeId)}${scheme}`)
  },
  approveEligibilityCriteria(intake: string, programmeId: string, admissionScheme?: string) {
    const scheme = admissionScheme ? `&admissionScheme=${encodeURIComponent(admissionScheme)}` : ''
    return request<void>(`/admissions/eligibility/approve?intake=${encodeURIComponent(intake)}&programmeId=${encodeURIComponent(programmeId)}${scheme}`, { method: 'POST' })
  },
  applicationEvaluations(id: string) {
    return request<Array<{ id: string; programmeChoiceId: string; programmeName: string; admissionScheme: string; eligibilityStatus: string; score: number | null; uceStatus: string | null; uaceStatus: string | null; essentialsMet: boolean; aLevelWeight: number | null; oLevelWeight: number | null; schemeAdjustment: number | null; criteriaVersion: number | null; summaryNote: string | null; evaluatedAt: string; programmeRank: number | null; selectionStatus: string }>>(`/admissions/applications/${encodeURIComponent(id)}/evaluations`)
  },
  researchProposals(id: string) {
    return request<Array<{ id: string; applicationId: string; title: string; researchArea: string | null; conceptSummary: string | null; status: string; createdAt: string }>>(`/admissions/applications/${encodeURIComponent(id)}/proposals`)
  },
  saveResearchProposal(id: string, payload: { title: string; researchArea?: string; conceptSummary?: string; status?: string }) {
    return request<{ id: string; applicationId: string; title: string; researchArea: string | null; conceptSummary: string | null; status: string; createdAt: string }>(`/admissions/applications/${encodeURIComponent(id)}/proposals`, { method: 'POST', body: JSON.stringify(payload) })
  },
  supervisorProfiles() {
    return request<Array<{ id: string; staffId: string | null; name: string; researchInterests: string | null; maxStudents: number }>>('/admissions/supervisors')
  },
  supervisorAssignments(id: string) {
    return request<Array<{ id: string; applicationId: string; supervisorId: string; supervisorName: string; status: string; createdAt: string }>>(`/admissions/applications/${encodeURIComponent(id)}/supervisors`)
  },
  assignSupervisor(id: string, payload: { supervisorId: string; status?: string }) {
    return request<{ id: string; applicationId: string; supervisorId: string; supervisorName: string; status: string; createdAt: string }>(`/admissions/applications/${encodeURIComponent(id)}/supervisors`, { method: 'POST', body: JSON.stringify(payload) })
  },
  higherDegreesReviews(id: string) {
    return request<Array<{ id: string; applicationId: string; committee: string; decision: string; comments: string | null; createdAt: string }>>(`/admissions/applications/${encodeURIComponent(id)}/higher-degrees-reviews`)
  },
  addHigherDegreesReview(id: string, payload: { committee: string; decision: string; comments?: string }) {
    return request<{ id: string; applicationId: string; committee: string; decision: string; comments: string | null; createdAt: string }>(`/admissions/applications/${encodeURIComponent(id)}/higher-degrees-reviews`, { method: 'POST', body: JSON.stringify(payload) })
  },
  applicationAppeals(id: string) {
    return request<Array<{ id: string; applicationId: string; reason: string; status: string; createdAt: string }>>(`/admissions/applications/${encodeURIComponent(id)}/appeals`)
  },
  saveApplicationAppeal(id: string, payload: { reason: string; status?: string }) {
    return request<{ id: string; applicationId: string; reason: string; status: string; createdAt: string }>(`/admissions/applications/${encodeURIComponent(id)}/appeals`, { method: 'POST', body: JSON.stringify(payload) })
  },
  applicationDeferments(id: string) {
    return request<Array<{ id: string; applicationId: string; reason: string; status: string; createdAt: string }>>(`/admissions/applications/${encodeURIComponent(id)}/deferments`)
  },
  saveApplicationDeferment(id: string, payload: { reason: string; status?: string }) {
    return request<{ id: string; applicationId: string; reason: string; status: string; createdAt: string }>(`/admissions/applications/${encodeURIComponent(id)}/deferments`, { method: 'POST', body: JSON.stringify(payload) })
  },
  staffStudyApplications(id: string) {
    return request<Array<{ id: string; applicationId: string; staffNumber: string | null; jobTitle: string | null; department: string | null; requestsStudyLeave: boolean; requestsFinancialSupport: boolean; status: string; createdAt: string }>>(`/admissions/applications/${encodeURIComponent(id)}/staff-study`)
  },
  saveStaffStudyApplication(id: string, payload: { staffNumber: string; jobTitle: string; department: string; requestsStudyLeave: boolean; requestsFinancialSupport: boolean }) {
    return request<{ id: string; applicationId: string; staffNumber: string | null; jobTitle: string | null; department: string | null; requestsStudyLeave: boolean; requestsFinancialSupport: boolean; status: string; createdAt: string }>(`/admissions/applications/${encodeURIComponent(id)}/staff-study`, { method: 'POST', body: JSON.stringify(payload) })
  },
  decideStaffStudyApplication(id: string, studyId: string, payload: { status: string; note?: string }) {
    return request<{ id: string; applicationId: string; staffNumber: string | null; jobTitle: string | null; department: string | null; requestsStudyLeave: boolean; requestsFinancialSupport: boolean; status: string; createdAt: string }>(`/admissions/applications/${encodeURIComponent(id)}/staff-study/${encodeURIComponent(studyId)}/decision`, { method: 'POST', body: JSON.stringify(payload) })
  },
  rankEligibleApplicants(intake: string, programmeId: string, admissionScheme = 'UACE_DIRECT') {
    return request<void>(`/admissions/eligibility/rank?intake=${encodeURIComponent(intake)}&programmeId=${encodeURIComponent(programmeId)}&admissionScheme=${encodeURIComponent(admissionScheme)}`, { method: 'POST' })
  },
  batchIssueOffers(payload: { intake: string; programmeId: string; expiresOn: string; maximumOffers: number }) {
    return request<{ offersIssued: number; waitlisted: number; approvalPending: number; applicationIds: string[] }>(
      '/admissions/offers/batch', { method: 'POST', body: JSON.stringify(payload) })
  },
  lookupIsbnMetadata(isbn: string) {
    return request<{ isbn: string; title: string; author: string | null; publisher: string | null; edition: string | null; publicationYear: number | null; source: string }>(
      `/library/isbn/${encodeURIComponent(isbn)}`)
  },
  procurementPlans() {
    return request<Array<{ id: string; title: string; fiscalYear: string; academicUnitId: string | null; plannedBudget: number; currency: string; status: string; createdAt: string }>>('/procurement/plans')
  },
  createProcurementPlan(payload: { title: string; fiscalYear: string; academicUnitId?: string; plannedBudget: number; currency: string; notes?: string }) {
    return request<unknown>('/procurement/plans', { method: 'POST', body: JSON.stringify(payload) })
  },
  approveProcurementPlan(id: string) {
    return request<unknown>(`/procurement/plans/${encodeURIComponent(id)}/approve`, { method: 'POST' })
  },
  procurementQuotations() {
    return request<Array<{ id: string; requisitionId: string; supplierId: string; supplierName: string; quotedAmount: number; currency: string; validityDays: number; status: string }>>('/procurement/quotations')
  },
  decideProcurementQuotation(id: string, accept: boolean) {
    return request<unknown>(`/procurement/quotations/${encodeURIComponent(id)}/${accept ? 'accept' : 'reject'}`, { method: 'POST' })
  },
  supplierPayments() {
    return request<Array<{ id: string; purchaseOrderId: string; supplierId: string; amount: number; currency: string; status: string; paymentReference: string | null }>>('/procurement/supplier-payments')
  },
  paySupplierPayment(id: string, paymentReference: string) {
    return request<unknown>(`/procurement/supplier-payments/${encodeURIComponent(id)}/pay`, { method: 'POST', body: JSON.stringify({ paymentReference }) })
  },
  generateFinanceDoc(kind: 'fee-assessments' | 'payment-receipts' | 'financial-statements/students' | 'application-acknowledgements' | 'examination-permits' | 'registration-confirmations' | 'student-invoices', id: string) {
    return request<{ id: string; reference: string; studentNumber: string; studentName: string; issuedAt: string; status: string; storageUrl: string; sha256Hash: string }>(
      `/documents/finance-docs/${kind}/${encodeURIComponent(id)}/generate`, { method: 'POST' })
  },
  recordFinanceRefundPayout(id: string, payoutReference: string) {
    return request<ApiRefund>(`/finance/refunds/${encodeURIComponent(id)}/payout`, { method: 'POST', body: JSON.stringify({ payoutReference }) })
  },
  async downloadSenatePackCsv(academicPeriodId: string) {
    const headers = new Headers({ 'X-Institution-Code': institutionCode })
    const response = await fetchApi(`/examinations/senate-pack?academicPeriodId=${encodeURIComponent(academicPeriodId)}`, { headers })
    if (!response.ok) throw await responseError(response, '/examinations/senate-pack')
    return response.blob()
  },
  examVenues() {
    return request<Array<{ id: string; code: string; name: string; campusId: string | null; building: string | null; seatingCapacity: number; active: boolean }>>('/examinations/venues')
  },
  createExamVenue(payload: { code: string; name: string; campusId?: string; building?: string; seatingCapacity: number }) {
    return request<{ id: string; code: string; name: string; campusId: string | null; building: string | null; seatingCapacity: number; active: boolean }>(
      '/examinations/venues', { method: 'POST', body: JSON.stringify(payload) })
  },
  toggleExamVenue(id: string) {
    return request<void>(`/examinations/venues/${encodeURIComponent(id)}/toggle`, { method: 'PATCH' })
  },
  discussionForums(courseOfferingId?: string) {
    const qs = courseOfferingId ? `?courseOfferingId=${encodeURIComponent(courseOfferingId)}` : ''
    return request<Array<{ id: string; courseOfferingId: string; title: string; description: string | null; locked: boolean; createdAt: string }>>(`/learning/discussion-forums${qs}`)
  },
  createDiscussionForum(payload: { courseOfferingId: string; title: string; description?: string }) {
    return request<{ id: string; courseOfferingId: string; title: string; description: string | null; locked: boolean; createdAt: string }>(
      '/learning/discussion-forums', { method: 'POST', body: JSON.stringify(payload) })
  },
  discussionForumPosts(forumId: string) {
    return request<Array<{ id: string; forumId: string; authorUserId: string; authorName: string; body: string; createdAt: string }>>(
      `/learning/discussion-forums/${encodeURIComponent(forumId)}/posts`)
  },
  addDiscussionForumPost(forumId: string, body: string) {
    return request<{ id: string; forumId: string; authorUserId: string; authorName: string; body: string; createdAt: string }>(
      `/learning/discussion-forums/${encodeURIComponent(forumId)}/posts`, { method: 'POST', body: JSON.stringify({ body }) })
  },
  videoSessions(offeringId?: string) {
    const qs = offeringId ? `?offeringId=${encodeURIComponent(offeringId)}` : ''
    return request<ApiVideoConferenceSession[]>(`/learning/video-sessions${qs}`)
  },
  upcomingVideoSessions() {
    return request<ApiVideoConferenceSession[]>('/learning/video-sessions/upcoming')
  },
  createVideoSession(payload: { offeringId: string; provider: string; title: string; joinUrl?: string; hostUrl?: string; passcode?: string; scheduledStart: string; durationMinutes?: number }) {
    return request<ApiVideoConferenceSession>('/learning/video-sessions', { method: 'POST', body: JSON.stringify(payload) })
  },
  cancelVideoSession(id: string) {
    return request<ApiVideoConferenceSession>(`/learning/video-sessions/${encodeURIComponent(id)}/cancel`, { method: 'PATCH' })
  },
  attachVideoRecording(id: string, recordingUrl: string) {
    return request<ApiVideoConferenceSession>(`/learning/video-sessions/${encodeURIComponent(id)}/recording`, { method: 'PATCH', body: JSON.stringify({ recordingUrl }) })
  },
  staffPromotionTransfers(status?: string) {
    const qs = status ? `?status=${encodeURIComponent(status)}` : ''
    return request<ApiStaffPromotionTransfer[]>(`/identity/staff/promotion-transfers${qs}`)
  },
  createStaffPromotionTransfer(payload: { staffAccountId?: string; staffName: string; staffNumber: string; actionType: string; fromDesignation: string; toDesignation: string; fromUnitId?: string; toUnitId?: string; fromUnitName?: string; toUnitName?: string; fromSalaryGrade?: string; toSalaryGrade?: string; effectiveDate?: string; reason: string }) {
    return request<ApiStaffPromotionTransfer>('/identity/staff/promotion-transfers', { method: 'POST', body: JSON.stringify(payload) })
  },
  endorseStaffPromotionTransfer(id: string) {
    return request<ApiStaffPromotionTransfer>(`/identity/staff/promotion-transfers/${encodeURIComponent(id)}/endorse`, { method: 'POST' })
  },
  approveStaffPromotionTransfer(id: string) {
    return request<ApiStaffPromotionTransfer>(`/identity/staff/promotion-transfers/${encodeURIComponent(id)}/approve`, { method: 'POST' })
  },
  rejectStaffPromotionTransfer(id: string, notes?: string) {
    return request<ApiStaffPromotionTransfer>(`/identity/staff/promotion-transfers/${encodeURIComponent(id)}/reject`, { method: 'POST', body: JSON.stringify({ notes }) })
  },
  implementStaffPromotionTransfer(id: string) {
    return request<ApiStaffPromotionTransfer>(`/identity/staff/promotion-transfers/${encodeURIComponent(id)}/implement`, { method: 'POST' })
  },
  staffDisciplinaryCases() {
    return request<ApiStaffDisciplinaryCase[]>('/identity/staff/disciplinary')
  },
  createStaffDisciplinaryCase(payload: { staffAccountId: string; category: string; allegation: string; caseReference?: string }) {
    return request<ApiStaffDisciplinaryCase>('/identity/staff/disciplinary', { method: 'POST', body: JSON.stringify(payload) })
  },
  changeStaffDisciplinaryStatus(id: string, status: string) {
    return request<ApiStaffDisciplinaryCase>(`/identity/staff/disciplinary/${encodeURIComponent(id)}/status`, { method: 'POST', body: JSON.stringify({ status }) })
  },
  staffDisciplinaryEvidence(caseId: string) {
    return request<ApiStaffDisciplinaryEvidence[]>(`/identity/staff/disciplinary/${encodeURIComponent(caseId)}/evidence`)
  },
  addStaffDisciplinaryEvidence(caseId: string, payload: { title: string; description?: string; fileReference?: string }) {
    return request<ApiStaffDisciplinaryEvidence>(`/identity/staff/disciplinary/${encodeURIComponent(caseId)}/evidence`, { method: 'POST', body: JSON.stringify(payload) })
  },
  staffDisciplinaryHearings(caseId: string) {
    return request<ApiStaffDisciplinaryHearing[]>(`/identity/staff/disciplinary/${encodeURIComponent(caseId)}/hearings`)
  },
  scheduleStaffDisciplinaryHearing(caseId: string, payload: { hearingDate?: string; panelMembers?: string; outcomeNotes?: string }) {
    return request<ApiStaffDisciplinaryHearing>(`/identity/staff/disciplinary/${encodeURIComponent(caseId)}/hearings`, { method: 'POST', body: JSON.stringify(payload) })
  },
  staffDisciplinaryDecisions(caseId: string) {
    return request<ApiStaffDisciplinaryDecision[]>(`/identity/staff/disciplinary/${encodeURIComponent(caseId)}/decisions`)
  },
  recordStaffDisciplinaryDecision(caseId: string, payload: { sanction: string; decisionNote?: string; appealWindowDays?: number }) {
    return request<ApiStaffDisciplinaryDecision>(`/identity/staff/disciplinary/${encodeURIComponent(caseId)}/decisions`, { method: 'POST', body: JSON.stringify(payload) })
  },
  fileStaffDisciplinaryAppeal(caseId: string, note: string) {
    return request<ApiStaffDisciplinaryDecision>(`/identity/staff/disciplinary/${encodeURIComponent(caseId)}/appeal`, { method: 'POST', body: JSON.stringify({ note }) })
  },
  payrollPeriods() {
    return request<ApiPayrollPeriod[]>('/institutional-ops/payroll-periods')
  },
  changePayrollPeriodStatus(id: string, status: string) {
    return request<ApiPayrollPeriod>(`/institutional-ops/payroll-periods/${encodeURIComponent(id)}/status`, { method: 'POST', body: JSON.stringify({ status }) })
  },
  disbursePayrollPeriod(id: string, reference: string) {
    return request<ApiPayrollPeriod>(`/institutional-ops/payroll-periods/${encodeURIComponent(id)}/disburse`, { method: 'POST', body: JSON.stringify({ reference }) })
  },
  budgetVariance() {
    return request<ApiBudgetVariance>('/institutional-ops/budget/variance')
  },
  enterpriseAlumniProfiles() {
    return request<ApiEnterpriseAlumniProfile[]>('/enterprise/alumni')
  },
  alumniChapters() {
    return request<ApiAlumniChapter[]>('/enterprise/alumni/chapters')
  },
  createAlumniChapter(payload: { name: string; region?: string; description?: string }) {
    return request<ApiAlumniChapter>('/enterprise/alumni/chapters', { method: 'POST', body: JSON.stringify(payload) })
  },
  setAlumniChapterActive(id: string, active: boolean) {
    return request<void>(`/enterprise/alumni/chapters/${encodeURIComponent(id)}/activate?active=${active}`, { method: 'POST' })
  },
  alumniChapterMembers(chapterId: string) {
    return request<ApiAlumniChapterMembership[]>(`/enterprise/alumni/chapters/${encodeURIComponent(chapterId)}/members`)
  },
  addAlumniChapterMember(chapterId: string, alumniProfileId: string) {
    return request<ApiAlumniChapterMembership>(`/enterprise/alumni/chapters/${encodeURIComponent(chapterId)}/members`, { method: 'POST', body: JSON.stringify({ alumniProfileId }) })
  },
  guardianStudentSummary(studentNumber: string, contactPhone: string) {
    return request<{ studentId: string; studentNumber: string; studentName: string; status: string; admissionYear: number; emergencyContactName: string | null; emergencyContactRelationship: string | null; totalInvoiced: number; totalPaid: number; outstandingBalance: number }>(
      `/students/guardian/summary?studentNumber=${encodeURIComponent(studentNumber)}&contactPhone=${encodeURIComponent(contactPhone)}`)
  },
  myAlumniProfile() {
    return request<{ id: string; studentId: string; studentNumber: string; fullName: string; graduationYear: number; programmeName: string; employer: string | null; jobTitle: string | null; email: string | null; phone: string | null; mentorshipOptIn: boolean }>('/enterprise/alumni/me')
  },
  updateMyAlumniProfile(payload: { employer: string; jobTitle: string; email: string; phone: string; mentorshipOptIn: boolean }) {
    return request<{ id: string; studentId: string; studentNumber: string; fullName: string; graduationYear: number; programmeName: string; employer: string | null; jobTitle: string | null; email: string | null; phone: string | null; mentorshipOptIn: boolean }>(
      '/enterprise/alumni/me', { method: 'PATCH', body: JSON.stringify(payload) })
  },
  myAlumniDonations() {
    return request<Array<{ id: string; alumniProfileId: string; amount: number; currency: string; donationDate: string; purpose: string; channel: string; reference: string }>>('/enterprise/alumni/me/donations')
  },
  createAlumniDonation(payload: { amount: number; currency: string; donationDate: string; purpose: string; channel: string; reference: string }) {
    return request<{ id: string; alumniProfileId: string; amount: number; currency: string; donationDate: string; purpose: string; channel: string; reference: string }>(
      '/enterprise/alumni/me/donations', { method: 'POST', body: JSON.stringify(payload) })
  },
  requestAlumniTranscript(payload: { templateId?: string; note: string }) {
    return request<{ id: string; studentId: string; templateId: string | null; status: string; requestedAt: string }>(
      '/enterprise/alumni/me/transcript-requests', { method: 'POST', body: JSON.stringify(payload) })
  },
  myAlumniCareerOutcomes() {
    return request<ApiAlumniCareerOutcome[]>('/enterprise/alumni/me/career-outcomes')
  },
  recordAlumniCareerOutcome(payload: { employmentStatus: string; employerName?: string; jobTitle?: string; industry?: string; salaryBand?: string; furtherStudyInstitution?: string; notes?: string }) {
    return request<ApiAlumniCareerOutcome>('/enterprise/alumni/me/career-outcomes', { method: 'POST', body: JSON.stringify(payload) })
  },
  availableMentors() {
    return request<ApiAlumniMentor[]>('/enterprise/alumni/me/mentors')
  },
  downloadMyStudentIdCardPdf() {
    return requestBlob('/students/me/id-card/print')
  },
  reportLostStudentIdCard() {
    return request<unknown>('/students/me/id-card/lost-replacement', { method: 'POST' })
  },
  backgroundJobMetrics() {
    return request<{ pending: number; running: number; completed: number; failed: number; cancelled: number }>('/administration/jobs/metrics')
  },
  claimDueBackgroundJobs() {
    return request<number>('/administration/jobs/claim-due', { method: 'POST' })
  },
  downloadMyStaffPayslipPdf(runId: string) {
    return requestBlob(`/staff/me/payslips/${encodeURIComponent(runId)}`)
  },
  // Typed Student Workflows (Check5 V120)
  resultsRemarks() {
    return request<Array<{ id: string; studentId: string; courseUnitId: string; reason: string; status: string; decisionNotes?: string | null }>>('/student-workflows/results-remarks')
  },
  decideResultsRemark(id: string, payload: { status: string; decisionNotes: string }) {
    return request<unknown>(`/student-workflows/results-remarks/${encodeURIComponent(id)}/decide`, { method: 'POST', body: JSON.stringify(payload) })
  },
  improvementPlans() {
    return request<Array<{ id: string; studentId: string; targetGpa: number; status: string; summary: string }>>('/student-workflows/improvement-plans')
  },
  updateImprovementPlan(id: string, payload: { status: string; notes?: string }) {
    return request<unknown>(`/student-workflows/improvement-plans/${encodeURIComponent(id)}/update`, { method: 'POST', body: JSON.stringify(payload) })
  },
  discontinuations() {
    return request<Array<{ id: string; studentId: string; reason: string; status: string }>>('/student-workflows/discontinuations')
  },
  decideDiscontinuation(id: string, payload: { status: string; decisionNotes: string }) {
    return request<unknown>(`/student-workflows/discontinuations/${encodeURIComponent(id)}/decide`, { method: 'POST', body: JSON.stringify(payload) })
  },
  studentReturns() {
    return request<Array<{ id: string; studentId: string; reason: string; status: string }>>('/student-workflows/student-returns')
  },
  decideStudentReturn(id: string, payload: { status: string; decisionNotes: string }) {
    return request<unknown>(`/student-workflows/student-returns/${encodeURIComponent(id)}/decide`, { method: 'POST', body: JSON.stringify(payload) })
  },
  // Typed Examination Ops (Check5)
  examPaperVersions() {
    return request<Array<{ id: string; courseUnitId: string; versionNumber: number; title: string; status: string }>>('/examinations/ops/paper-versions')
  },
  decideExamPaperVersion(versionId: string, action: 'submit' | 'approve' | 'reject') {
    return request<unknown>(`/examinations/ops/paper-versions/${encodeURIComponent(versionId)}/${action}`, { method: 'POST', body: JSON.stringify({ notes: action }) })
  },
  examModerations() {
    return request<Array<{ id: string; paperVersionId: string; moderatorName: string; status: string; comments?: string | null }>>('/examinations/ops/moderations')
  },
  decideExamModeration(moderationId: string, payload: { status: string; comments: string }) {
    return request<unknown>(`/examinations/ops/moderations/${encodeURIComponent(moderationId)}/decision`, { method: 'POST', body: JSON.stringify(payload) })
  },
  invigilationAssignments() {
    return request<Array<{ id: string; examScheduleId: string; staffId: string; venue: string; status: string }>>('/examinations/ops/invigilation/assignments')
  },
  invigilationClaims(assignmentId?:string,status?:string) {
    const params=new URLSearchParams()
    if (assignmentId) params.set('assignmentId',assignmentId)
    if (status) params.set('status',status)
    const qs=params.toString()
    return request<ApiInvigilationClaim[]>(`/examinations/ops/invigilation/claims${qs?`?${qs}`:''}`)
  },
  createInvigilationClaim(payload:{invigilationAssignmentId:string;staffAccountId?:string;sessionsClaimed:number;amount:number;currency?:string;notes?:string}) {
    return request<ApiInvigilationClaim>('/examinations/ops/invigilation/claims',{method:'POST',body:JSON.stringify(payload)})
  },
  decideInvigilationClaim(id:string,payload:{approved:boolean;decisionNote?:string}) {
    return request<ApiInvigilationClaim>(`/examinations/ops/invigilation/claims/${encodeURIComponent(id)}/decision`,{method:'POST',body:JSON.stringify(payload)})
  },
  payInvigilationClaim(id:string,paymentReference:string) {
    return request<ApiInvigilationClaim>(`/examinations/ops/invigilation/claims/${encodeURIComponent(id)}/pay`,{method:'POST',body:JSON.stringify({paymentReference})})
  },
  dashboardBreakdown(area:'registration'|'examinations'|'graduation', academicPeriodId?:string|null) {
    const params = new URLSearchParams({ area })
    if (academicPeriodId) params.set('academicPeriodId', academicPeriodId)
    return request<ApiDashboardBreakdown>(`/dashboard/breakdowns?${params}`)
  },
  // Typed Governance Check5
  governanceActionItems() {
    return request<Array<{ id: string; title: string; owner: string; dueDate: string; status: string }>>('/governance/check5/meeting-action-items')
  },
  updateGovernanceActionItemStatus(id: string, status: string) {
    return request<unknown>(`/governance/check5/meeting-action-items/${encodeURIComponent(id)}/status`, { method: 'POST', body: JSON.stringify({ status }) })
  },
  governanceRiskMitigations() {
    return request<Array<{ id: string; riskTitle: string; mitigationPlan: string; status: string }>>('/governance/check5/risk-mitigations')
  },
  updateGovernanceRiskStatus(id: string, status: string) {
    return request<unknown>(`/governance/check5/risk-mitigations/${encodeURIComponent(id)}/status`, { method: 'POST', body: JSON.stringify({ status }) })
  },
  governanceComplianceReviews() {
    return request<Array<{ id: string; area: string; status: string; reviewDate: string }>>('/governance/check5/compliance-reviews')
  },
  updateGovernanceComplianceStatus(id: string, status: string) {
    return request<unknown>(`/governance/check5/compliance-reviews/${encodeURIComponent(id)}/status`, { method: 'POST', body: JSON.stringify({ status }) })
  },
  governanceAuditFindings() {
    return request<Array<{ id: string; title: string; severity: string; status: string }>>('/governance/check5/audit-findings')
  },
  updateGovernanceAuditFindingStatus(id: string, status: string) {
    return request<unknown>(`/governance/check5/audit-findings/${encodeURIComponent(id)}/status`, { method: 'POST', body: JSON.stringify({ status }) })
  },
  // Learning Extensions (Quizzes, Forums, Announcements, Integrations)
  studentQuizzes() {
    return request<Array<{ id: string; title: string; courseOfferingId: string; timeLimitMinutes: number; maxAttempts: number; status: string }>>('/learning/student/quizzes')
  },
  studentAnnouncements() {
    return request<Array<{ id: string; title: string; body: string; createdAt: string; read: boolean }>>('/learning/student/announcements')
  },
  markAnnouncementRead(announcementId: string) {
    return request<unknown>(`/learning/student/announcements/${encodeURIComponent(announcementId)}/read`, { method: 'POST' })
  },
  studentForums() {
    return request<Array<{ id: string; title: string; courseOfferingId: string; createdAt: string }>>('/learning/student/forums')
  },
  studentIntegrations() {
    return request<Array<{ id: string; name: string; integrationType: string; launchUrl: string | null }>>('/learning/student/integrations')
  },
  launchStudentIntegration(integrationId: string) {
    return request<{ launchUrl: string; sessionToken?: string }>(`/learning/student/integrations/${encodeURIComponent(integrationId)}/launch`, { method: 'POST' })
  },
  importFinanceReconciliation(
    payload:{idempotencyKey:string;currency:string;transactions:Array<{externalReference:string;studentId:string;invoiceNumber?:string;amount:number;paymentMethod:string}>},
    onProgress?: (percentage: number) => void,
  ) {
    return requestWithUploadProgress<ApiReconciliationBatch>(
      '/finance/reconciliation/import', JSON.stringify(payload), onProgress, 'application/json')
  },
  students(
    query = '',
    status: ApiStudentStatus | '',
    page = 0,
    size = 25,
    sort: string | string[] = 'lastName,asc',
    filters: { programmeId?: string; campusId?: string; admissionYear?: number } = {},
    signal?: AbortSignal,
  ) {
    const params = new URLSearchParams({ page: String(page), size: String(size) })
    for (const order of Array.isArray(sort) ? sort : [sort]) params.append('sort', order)
    if (query.trim()) params.set('query', query.trim())
    if (status) params.set('status', status)
    if (filters.programmeId) params.set('programmeId', filters.programmeId)
    if (filters.campusId) params.set('campusId', filters.campusId)
    if (filters.admissionYear !== undefined) params.set('admissionYear', String(filters.admissionYear))
    return request<ApiPage<ApiStudent>>(`/students?${params}`, { signal })
  },
  studentsCursor(
    query = '',
    status: ApiStudentStatus | '',
    size = 25,
    cursor: string | null = null,
    filters: { programmeId?: string; campusId?: string; admissionYear?: number } = {},
    signal?: AbortSignal,
  ) {
    const params = new URLSearchParams({ size: String(size) })
    if (cursor) params.set('cursor', cursor)
    if (query.trim()) params.set('query', query.trim())
    if (status) params.set('status', status)
    if (filters.programmeId) params.set('programmeId', filters.programmeId)
    if (filters.campusId) params.set('campusId', filters.campusId)
    if (filters.admissionYear !== undefined) params.set('admissionYear', String(filters.admissionYear))
    return request<ApiCursorPage<ApiStudent>>(`/students/cursor?${params}`, { signal })
  },
  studentOverview() {
    return request<ApiStudentOverview>('/students/overview')
  },
  createStudent(student: {
    studentNumber: string
    firstName: string
    lastName: string
    email: string
    programmeId: string
    admissionYear: number
  }) {
    return request<ApiStudent>('/students', {
      method: 'POST',
      body: JSON.stringify(student),
    })
  },
  previewStudentImport(file: File, idempotencyKey: string, onProgress?: (percentage: number) => void) {
    const form = new FormData()
    form.set('file', file)
    form.set('idempotencyKey', idempotencyKey)
    return requestWithUploadProgress<ApiStudentImportBatch>('/students/imports/preview', form, onProgress)
  },
  commitStudentImport(batchId: string) {
    return request<ApiStudentImportBatch>(`/students/imports/${encodeURIComponent(batchId)}/commit`, {
      method: 'POST',
    })
  },
  retryStudentImport(batchId: string) {
    return request<ApiStudentImportBatch>(`/students/imports/${encodeURIComponent(batchId)}/retry`, {
      method: 'POST',
    })
  },
  studentImportBatches() {
    return request<ApiStudentImportBatch[]>('/students/imports')
  },
  studentImportRowsExport(batchId: string) {
    return requestBlob(`/students/imports/${encodeURIComponent(batchId)}/rows/export`)
  },
  reconcileStudentImport(batchId: string) {
    return request<ApiStudentImportBatch>(`/students/imports/${encodeURIComponent(batchId)}/reconcile`, {
      method: 'POST',
    })
  },
  staff(
    query = '',
    page = 0,
    size = 25,
    filters?: { academicUnitId?: string; employmentType?: string; employmentStatus?: string; roleName?: string },
    signal?: AbortSignal,
    sortKey = 'name',
    sortDirection = 'ascending',
  ) {
    const params = new URLSearchParams({ page: String(page), size: String(size) })
    params.set('sort', sortKey)
    params.set('direction', sortDirection === 'ascending' ? 'asc' : 'desc')
    if (query.trim()) params.set('query', query.trim())
    if (filters?.academicUnitId) params.set('academicUnitId', filters.academicUnitId)
    if (filters?.employmentType) params.set('employmentType', filters.employmentType)
    if (filters?.employmentStatus) params.set('employmentStatus', filters.employmentStatus)
    if (filters?.roleName) params.set('roleName', filters.roleName)
    return request<ApiPage<ApiStaff>>(`/staff?${params}`, { signal })
  },
  staffAvailableRoles() {
    return request<ApiStaffAccessRole[]>('/staff/available-roles')
  },
  enterpriseJobPostings() {
    return request<ApiEnterpriseJobPosting[]>('/enterprise/jobs')
  },
  createEnterpriseJobPosting(payload:{
    code:string;title:string;department:string;employmentType:string;closesOn:string
  }) {
    return request<ApiEnterpriseJobPosting>('/enterprise/jobs',{method:'POST',body:JSON.stringify(payload)})
  },
  enterpriseJobApplicants(postingId:string) {
    return request<ApiEnterpriseJobApplicant[]>(`/enterprise/jobs/${encodeURIComponent(postingId)}/applicants`)
  },
  createEnterpriseJobApplicant(payload:{
    jobPostingId:string;fullName:string;email:string;phone?:string;qualification:string
  }) {
    return request<ApiEnterpriseJobApplicant>('/enterprise/jobs/applicants',{method:'POST',body:JSON.stringify(payload)})
  },
  updateEnterpriseJobApplicant(id:string,payload:{
    status:'APPLIED'|'SHORTLISTED'|'INTERVIEW'|'OFFERED'|'HIRED'|'REJECTED'|'WITHDRAWN'
    interviewScore?:number;panelScore?:number;panelNotes?:string;panelMembersJson?:string;shortlistingNotes?:string
  }) {
    return request<ApiEnterpriseJobApplicant>(`/enterprise/jobs/applicants/${encodeURIComponent(id)}`,
      {method:'PATCH',body:JSON.stringify(payload)})
  },
  convertEnterpriseJobApplicantToStaff(id:string,payload:{
    employeeNumber:string;startDate:string;roleNames:string[];primaryAcademicUnitId?:string
  }) {
    return request<ApiEnterpriseHireConversion>(`/enterprise/jobs/applicants/${encodeURIComponent(id)}/convert-to-staff`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  staffHiringVacancies() {
    return request<ApiStaffHiringVacancy[]>('/staff-hiring/vacancies')
  },
  openStaffHiringVacancies() {
    return request<ApiStaffHiringVacancy[]>('/staff-hiring/vacancies/open')
  },
  createStaffHiringVacancy(payload: {
    title: string; department?: string; employmentType: string; description: string; closesOn: string
  }) {
    return request<ApiStaffHiringVacancy>('/staff-hiring/vacancies', {
      method: 'POST', body: JSON.stringify(payload),
    })
  },
  publishStaffHiringVacancy(id: string) {
    return request<ApiStaffHiringVacancy>(`/staff-hiring/vacancies/${encodeURIComponent(id)}/publish`, { method: 'POST' })
  },
  closeStaffHiringVacancy(id: string) {
    return request<ApiStaffHiringVacancy>(`/staff-hiring/vacancies/${encodeURIComponent(id)}/close`, { method: 'POST' })
  },
  staffHiringApplications() {
    return request<ApiStaffHiringApplication[]>('/staff-hiring/applications')
  },
  applyForStaffVacancy(payload: {
    vacancyId: string; firstName: string; lastName: string; email: string; phone?: string; coverLetter: string
  }) {
    return request<ApiStaffHiringApplication>('/staff-hiring/applications', {
      method: 'POST', body: JSON.stringify(payload),
    })
  },
  reviewStaffHiringApplication(id: string, decision: 'SHORTLISTED' | 'REJECTED', note?: string) {
    return request<ApiStaffHiringApplication>(`/staff-hiring/applications/${encodeURIComponent(id)}/review`, {
      method: 'POST', body: JSON.stringify({ decision, note }),
    })
  },
  recordStaffCandidateInterview(id: string, note?: string) {
    return request<ApiStaffHiringApplication>(`/staff-hiring/applications/${encodeURIComponent(id)}/interview`, {
      method: 'POST', body: JSON.stringify({ note }),
    })
  },
  issueStaffOffer(id: string, payload: {
    employeeNumber: string; jobTitle: string; department?: string; roleNames: string[]; employmentType: string
    contractType: string; contractReference: string; contractNotes?: string
    startsOn: string; endsOn?: string; probationEndsOn?: string
  }) {
    return request<ApiStaffHiringApplication>(`/staff-hiring/applications/${encodeURIComponent(id)}/offer`, {
      method: 'POST', body: JSON.stringify(payload),
    })
  },
  assignStaffHiringRoles(id: string, roleNames: string[]) {
    return request<ApiStaffHiringApplication>(`/staff-hiring/applications/${encodeURIComponent(id)}/access-roles`, {
      method: 'POST', body: JSON.stringify({ roleNames }),
    })
  },
  acceptStaffOffer(token: string) {
    return request<ApiStaffHiringCandidateDecision>('/staff-hiring/offers/accept', {
      method: 'POST', body: JSON.stringify({ token }),
    })
  },
  declineStaffOffer(token: string) {
    return request<ApiStaffHiringCandidateDecision>('/staff-hiring/offers/decline', {
      method: 'POST', body: JSON.stringify({ token }),
    })
  },
  previewStaffImport(file: File, idempotencyKey: string, onProgress?: (percentage: number) => void) {
    const form = new FormData()
    form.set('file', file)
    form.set('idempotencyKey', idempotencyKey)
    return requestWithUploadProgress<ApiStaffImportBatch>('/staff/imports/preview', form, onProgress)
  },
  commitStaffImport(batchId: string) {
    return request<ApiStaffImportBatch>(`/staff/imports/${encodeURIComponent(batchId)}/commit`, { method: 'POST' })
  },
  retryStaffImport(batchId: string) {
    return request<ApiStaffImportBatch>(`/staff/imports/${encodeURIComponent(batchId)}/retry`, { method: 'POST' })
  },
  staffImportBatches() {
    return request<ApiStaffImportBatchSummary[]>('/staff/imports')
  },
  staffImportBatch(batchId: string) {
    return request<ApiStaffImportBatch>(`/staff/imports/${encodeURIComponent(batchId)}`)
  },
  exportStaffCsv(
    query = '',
    filters?: { academicUnitId?: string; employmentType?: string; employmentStatus?: string; roleName?: string },
  ) {
    const params = new URLSearchParams()
    if (query.trim()) params.set('query', query.trim())
    if (filters?.academicUnitId) params.set('academicUnitId', filters.academicUnitId)
    if (filters?.employmentType) params.set('employmentType', filters.employmentType)
    if (filters?.employmentStatus) params.set('employmentStatus', filters.employmentStatus)
    if (filters?.roleName) params.set('roleName', filters.roleName)
    const suffix = params.toString()
    return requestBlob(suffix ? `/staff/export.csv?${suffix}` : '/staff/export.csv')
  },
  staffLeadershipCampuses() {
    return request<ApiStaffLeadershipCampus[]>('/staff/leadership-campuses')
  },
  createStaff(payload: {
    employeeNumber:string; firstName:string; lastName:string; email:string
    jobTitle:string; department?:string; employmentType:string
    startDate:string; phone?:string; roleNames:string[]; primaryAcademicUnitId?:string
  }) {
    return request<ApiStaff>('/staff', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateStaff(id: string, payload: {
    jobTitle:string; department?:string; employmentType:string; phone?:string; roleNames?:string[]
    primaryAcademicUnitId?:string; roleChangeReason?:string
    firstName?:string; lastName?:string; employeeNumber?:string; startDate?:string; endDate?:string
  }) {
    return request<ApiStaff>(`/staff/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(payload) })
  },
  changeStaffStatus(id: string, status: ApiStaffEmploymentStatus, reason: string, endDate?: string) {
    return request<ApiStaff>(`/staff/${encodeURIComponent(id)}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status, reason, endDate: endDate || null }),
    })
  },
  staffStatusHistory(id: string) {
    return request<ApiStaffHistory[]>(`/staff/${encodeURIComponent(id)}/status-history`)
  },
  staffDetail(id:string) {
    return request<ApiStaffDetail>(`/staff/${encodeURIComponent(id)}/detail`)
  },
  appointStaffLeadership(id:string,payload:{
    position:ApiStaffLeadershipPosition; academicUnitId?:string; programmeId?:string; campusId?:string
    startsOn:string; acting:boolean; appointmentReason:string; appointmentReference?:string
  }) {
    return request<ApiStaffLeadershipAppointment>(`/staff/${encodeURIComponent(id)}/leadership-appointments`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  endStaffLeadershipAppointment(id:string,appointmentId:string,payload:{endsOn:string;reason:string}) {
    return request<ApiStaffLeadershipAppointment>(
      `/staff/${encodeURIComponent(id)}/leadership-appointments/${encodeURIComponent(appointmentId)}/end`,
      {method:'PATCH',body:JSON.stringify(payload)})
  },
  addStaffContract(id:string,payload:{contractType:string;reference:string;startsOn:string;endsOn?:string;notes?:string}) {
    return request<ApiStaffContract>(`/staff/${encodeURIComponent(id)}/contracts`,{method:'POST',body:JSON.stringify(payload)})
  },
  closeStaffContract(id:string) {
    return request<ApiStaffContract>(`/staff/contracts/${encodeURIComponent(id)}/close`,{method:'PATCH'})
  },
  staffContractAlerts() {
    return request<ApiStaffContractAlert[]>('/staff/contracts/alerts')
  },
  addStaffQualification(id:string,payload:{credential:string;awardingBody:string;credentialReference?:string;awardedOn?:string;expiresOn?:string}) {
    return request<ApiStaffQualification>(`/staff/${encodeURIComponent(id)}/qualifications`,{method:'POST',body:JSON.stringify(payload)})
  },
  updateStaffQualification(id:string,qualificationId:string,payload:{credential:string;awardingBody:string;credentialReference?:string;awardedOn?:string;expiresOn?:string}) {
    return request<ApiStaffQualification>(`/staff/${encodeURIComponent(id)}/qualifications/${encodeURIComponent(qualificationId)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  decideStaffQualification(id:string,status:'VERIFIED'|'REJECTED',note:string) {
    return request<ApiStaffQualification>(`/staff/qualifications/${encodeURIComponent(id)}/decision`,
      {method:'PATCH',body:JSON.stringify({status,note})})
  },
  setStaffLeaveBalance(id:string,payload:{leaveYear:number;annualAllowanceDays:number;carryOverDays:number}) {
    return request<ApiStaffLeaveBalance>(`/staff/${encodeURIComponent(id)}/leave-balance`,{method:'PUT',body:JSON.stringify(payload)})
  },
  createStaffLeaveRequest(id:string,payload:{leaveType:string;startsOn:string;endsOn:string;requestedDays:number;reason:string}) {
    return request<ApiStaffLeaveRequest>(`/staff/${encodeURIComponent(id)}/leave-requests`,{method:'POST',body:JSON.stringify(payload)})
  },
  pendingStaffLeaveRequests() {
    return request<ApiStaffLeaveRequest[]>('/staff/leave-requests/pending')
  },
  decideStaffLeaveRequest(id:string,status:'APPROVED'|'REJECTED',decisionNote:string) {
    return request<ApiStaffLeaveRequest>(`/staff/leave-requests/${encodeURIComponent(id)}/decision`,
      {method:'PATCH',body:JSON.stringify({status,decisionNote})})
  },
  addStaffWorkload(id:string,payload:{assignmentTitle:string;academicUnitId?:string;courseUnitId?:string
    academicPeriodId?:string;workloadHours:number;startsOn:string;endsOn?:string}) {
    return request<ApiStaffWorkload>(`/staff/${encodeURIComponent(id)}/workloads`,{method:'POST',body:JSON.stringify(payload)})
  },
  endStaffWorkload(id:string) {
    return request<ApiStaffWorkload>(`/staff/workloads/${encodeURIComponent(id)}`,{method:'DELETE'})
  },
  resendStaffInvitation(id:string) {
    return request<void>(`/staff/${encodeURIComponent(id)}/invitation/resend`,{method:'POST'})
  },
  permissions() {
    return request<ApiPermission[]>('/identity/permissions')
  },
  createPermission(payload: { code:string; description:string }) {
    return request<ApiPermission>('/identity/permissions', { method: 'POST', body: JSON.stringify(payload) })
  },
  updatePermission(code:string,payload:{code:string;description:string}) {
    return request<ApiPermission>(`/identity/permissions/${encodeURIComponent(code)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  deletePermission(code:string) {
    return request<void>(`/identity/permissions/${encodeURIComponent(code)}`,{method:'DELETE'})
  },
  permissionHistory(code:string) {
    return request<ApiIdentityAuditHistory[]>(`/identity/permissions/${encodeURIComponent(code)}/history`)
  },
  roles() {
    return request<ApiRoleTemplate[]>('/identity/roles')
  },
  createRole(payload: Pick<ApiRoleTemplate, 'name'|'description'|'permissionCodes'>) {
    return request<ApiRoleTemplate>('/identity/roles', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateRole(name: string, payload: Pick<ApiRoleTemplate, 'name'|'description'|'permissionCodes'>) {
    return request<ApiRoleTemplate>(`/identity/roles/${encodeURIComponent(name)}`, { method: 'PUT', body: JSON.stringify(payload) })
  },
  deleteRole(name:string) {
    return request<void>(`/identity/roles/${encodeURIComponent(name)}`, {method:'DELETE'})
  },
  roleHistory(name:string) {
    return request<ApiIdentityAuditHistory[]>(`/identity/roles/${encodeURIComponent(name)}/history`)
  },
  identityUsers(query='',page=0,size=50,filters?:{active?:boolean;roleName?:string},sort:'name'|'email'|'status'='name',direction:'asc'|'desc'='asc') {
    const params = new URLSearchParams({page:String(page),size:String(size)})
    if (query.trim()) params.set('query',query.trim())
    if (filters?.active !== undefined) params.set('active', String(filters.active))
    if (filters?.roleName) params.set('roleName', filters.roleName)
    params.set('sort', sort)
    params.set('direction', direction)
    return request<ApiPage<ApiIdentityUser>>(`/identity/users?${params}`)
  },
  updateIdentityUserRoles(id:string,payload:{
    expectedRoleNames:string[];roleNames:string[];reason:string;sensitiveRoleConfirmations:string[]
  }) {
    return request<ApiRoleAssignmentResult>(`/identity/users/${encodeURIComponent(id)}/roles`,
      {method:'PATCH',body:JSON.stringify(payload)})
  },
  pendingRoleAssignmentApprovals() {
    return request<ApiRoleApprovalRequest[]>('/identity/role-assignment-approvals/pending')
  },
  roleAssignmentApprovals(filters?:{status?:string;query?:string}) {
    const params = new URLSearchParams()
    if (filters?.status) params.set('status', filters.status)
    if (filters?.query?.trim()) params.set('query', filters.query.trim())
    const suffix = params.toString()
    return request<ApiRoleApprovalRequest[]>(suffix ? `/identity/role-assignment-approvals?${suffix}` : '/identity/role-assignment-approvals')
  },
  decideRoleAssignmentApproval(id:string,approved:boolean,note:string) {
    return request<ApiRoleApprovalRequest>(`/identity/role-assignment-approvals/${encodeURIComponent(id)}/decision`,
      {method:'POST',body:JSON.stringify({approved,note})})
  },
  identityUserRoleHistory(id:string) {
    return request<ApiIdentityRoleHistory[]>(`/identity/users/${encodeURIComponent(id)}/role-history`)
  },
  identityUserRoleApprovalHistory(id:string) {
    return request<ApiRoleApprovalRequest[]>(`/identity/users/${encodeURIComponent(id)}/role-approval-history`)
  },
  changeStudentStatus(id: string, status: ApiStudentStatus, reason: string) {
    return request<ApiStudent>(`/students/${encodeURIComponent(id)}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status, reason }),
    })
  },
  assignStudentCampus(id: string, campusId: string) {
    return request<ApiStudent>(`/students/${encodeURIComponent(id)}/placement`, {
      method: 'PATCH',
      body: JSON.stringify({ campusId }),
    })
  },
  studentProfile(id:string) { return request<ApiStudentProfile>(`/students/${encodeURIComponent(id)}/profile`) },
  myStudentProfile() { return request<ApiStudentProfile>('/students/me/profile') },
  updateMyStudentProfile(payload:Omit<ApiStudentProfile,'studentId'|'studentNumber'|'firstName'|'lastName'|'email'>) {
    return request<ApiStudentProfile>('/students/me/profile',{method:'PUT',body:JSON.stringify(payload)})
  },
  mySponsorRelationships() {
    return request<ApiSponsorRelationship[]>('/students/me/sponsors')
  },
  requestMySponsorRelationship(payload: {
    sponsorEmail: string
    relationshipType: ApiSponsorRelationshipType
    reason: string
  }) {
    return request<ApiSponsorRelationship>('/students/me/sponsors', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },
  decideMySponsorRelationship(id: string, decision: 'CONSENT' | 'DECLINE' | 'REVOKE', reason = '') {
    return request<ApiSponsorRelationship>(`/students/me/sponsors/${encodeURIComponent(id)}/decision`, {
      method: 'POST',
      body: JSON.stringify({ decision, reason }),
    })
  },
  mySponsoredStudents() {
    return request<ApiSponsoredStudent[]>('/sponsors/me/students')
  },
  sponsoredStudentAcademicSummary(studentId: string) {
    return request<ApiSponsorAcademicSummary>(
      `/sponsors/me/students/${encodeURIComponent(studentId)}/academic-summary`,
    )
  },
  sponsoredStudentFinanceSummary(studentId: string, currency = 'UGX') {
    return request<ApiSponsorFinanceSummary>(
      `/sponsors/me/students/${encodeURIComponent(studentId)}/finance-summary?currency=${encodeURIComponent(currency)}`,
    )
  },
  sponsoredStudentContributionLedger(studentId: string) {
    return request<ApiSponsorContributionLedger>(
      `/sponsors/me/students/${encodeURIComponent(studentId)}/sponsorship-ledger`,
    )
  },
  studentAccountCandidates(id:string) {
    return request<ApiStudentAccountCandidate[]>(`/students/${encodeURIComponent(id)}/account-candidates`)
  },
  linkStudentAccount(id:string, accountId:string, reason:string) {
    return request<{studentId:string;accountId:string;email:string;action:string}>(`/students/${encodeURIComponent(id)}/account`, {
      method:'PATCH', body:JSON.stringify({accountId, reason}),
    })
  },
  unlinkStudentAccount(id:string, reason:string) {
    return request<{studentId:string;accountId:string;email:string;action:string}>(`/students/${encodeURIComponent(id)}/account/unlink`, {
      method:'POST', body:JSON.stringify({reason}),
    })
  },
  updateStudentProfile(id:string,payload:Omit<ApiStudentProfile,'studentId'|'studentNumber'|'firstName'|'lastName'|'email'>) {
    return request<ApiStudentProfile>(`/students/${encodeURIComponent(id)}/profile`,{method:'PUT',body:JSON.stringify(payload)})
  },
  studentSponsorRelationships(id:string) {
    return request<ApiSponsorRelationship[]>(`/students/${encodeURIComponent(id)}/sponsors`)
  },
  studentStatusHistory(id:string) { return request<ApiStudentStatusHistory[]>(`/students/${encodeURIComponent(id)}/status-history`) },
  studentLifecycleRequests(status?:'PENDING'|'APPROVED'|'REJECTED') {
    const query=status?`?status=${status}`:''
    return request<ApiStudentLifecycleRequest[]>(`/students/lifecycle-requests${query}`)
  },
  createStudentLifecycleRequest(payload:{studentNumber:string;type:ApiStudentLifecycleType;targetProgrammeId?:string;effectiveOn:string;reason:string;idempotencyKey:string}) {
    return request<ApiStudentLifecycleRequest>('/students/lifecycle-requests',{method:'POST',body:JSON.stringify(payload)})
  },
  decideStudentLifecycleRequest(id:string,approved:boolean,decisionNote:string) {
    return request<ApiStudentLifecycleRequest>(`/students/lifecycle-requests/${encodeURIComponent(id)}/decision`,{method:'POST',body:JSON.stringify({approved,decisionNote})})
  },
  studentDocuments(query = '', status: ApiStudentDocumentStatus | '' = '', page = 0, size = 25, sort = 'uploadedAt,desc') {
    const params = new URLSearchParams({ page: String(page), size: String(size), sort })
    if (query.trim()) params.set('query', query.trim())
    if (status) params.set('status', status)
    return request<ApiPage<ApiStudentDocument>>(`/students/documents?${params}`)
  },
  myStudentDocuments(page = 0, size = 25) {
    return request<ApiPage<ApiStudentDocument>>(`/students/me/documents?${pageParams(page, size)}`)
  },
  uploadMyStudentDocument(name: string, file: File) {
    const form = new FormData()
    form.set('name', name)
    form.set('file', file)
    return request<ApiStudentDocument>('/students/me/documents', { method: 'POST', body: form })
  },
  downloadMyStudentDocument(id: string) {
    return requestBlob(`/students/me/documents/${encodeURIComponent(id)}/file`)
  },
  uploadStudentDocument(studentNumber: string, name: string, file: File) {
    const form = new FormData()
    form.set('studentNumber', studentNumber)
    form.set('name', name)
    form.set('file', file)
    return request<ApiStudentDocument>('/students/documents', {
      method: 'POST',
      body: form,
    })
  },
  reviewStudentDocument(id: string, status: ApiStudentDocumentStatus, note: string) {
    return request<ApiStudentDocument>(`/students/documents/${encodeURIComponent(id)}/review`, {
      method: 'PATCH',
      body: JSON.stringify({ status, note }),
    })
  },
  downloadStudentDocument(id: string) {
    return requestBlob(`/students/documents/${encodeURIComponent(id)}/file`)
  },
  catalog() {
    return cachedReferenceData(`admissions-catalog:${institutionCode}`, () => Promise.all([
      request<ApiProgramme[]>('/admissions/catalog/programmes', {}, { omitStaffToken: true }),
      request<ApiIntake[]>('/admissions/catalog/intakes', {}, { omitStaffToken: true }),
      request<ApiPublicInstitutionProfile>('/admissions/catalog/institution', {}, { omitStaffToken: true }).catch(() => null),
    ]).then(([programmes, intakes, institution]) => ({ programmes, intakes, institution })))
  },
  submitApplication(payload: Record<string, unknown>) {
    return request<{ reference: string; applicantAccessToken: string }>('/admissions/applications', {
      method: 'POST',
      body: JSON.stringify(payload),
    }, { omitStaffToken: true })
  },
  registerApplicantAccount(payload: {
    firstName: string; lastName: string; email: string; phone: string; password: string
  }) {
    return request<void>('/admissions/portal/account/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    }, { omitStaffToken: true })
  },
  loginApplicantAccount(identifier: string, password: string) {
    return request<{
      sessionToken: string
      expiresAt: string
      account: { id: string; firstName: string; lastName: string; email: string; phone: string; emailVerified: boolean; phoneVerified: boolean }
    }>('/admissions/portal/account/login', {
      method: 'POST',
      body: JSON.stringify({ identifier, password }),
    }, { omitStaffToken: true })
  },
  verifyApplicantAccount(email: string, purpose: 'EMAIL_VERIFICATION' | 'PHONE_VERIFICATION', code: string) {
    return request<{ emailVerified: boolean; phoneVerified: boolean; message: string }>('/admissions/portal/account/verify', {
      method: 'POST',
      body: JSON.stringify({ email, purpose, code }),
    }, { omitStaffToken: true })
  },
  resendApplicantAccountCode(email: string, purpose: 'EMAIL_VERIFICATION' | 'PHONE_VERIFICATION') {
    return request<void>('/admissions/portal/account/verification/resend', {
      method: 'POST',
      body: JSON.stringify({ email, purpose }),
    }, { omitStaffToken: true })
  },
  requestApplicantPasswordReset(email: string) {
    return request<void>('/admissions/portal/account/password-reset/request', {
      method: 'POST',
      body: JSON.stringify({ email }),
    }, { omitStaffToken: true })
  },
  resetApplicantPassword(email: string, code: string, newPassword: string) {
    return request<void>('/admissions/portal/account/password-reset', {
      method: 'POST',
      body: JSON.stringify({ email, code, newPassword }),
    }, { omitStaffToken: true })
  },
  getApplicantAccount(token: string) {
    return request<{
      id: string; firstName: string; lastName: string; email: string; phone: string; emailVerified: boolean; phoneVerified: boolean
    }>('/admissions/portal/account/me', {}, { applicantToken: token, omitStaffToken: true })
  },
  logoutApplicantAccount(token: string) {
    return request<void>('/admissions/portal/account/logout', {
      method: 'POST',
    }, { applicantToken: token, omitStaffToken: true })
  },
  applicantAccountApplications(token: string) {
    return request<ApiApplication[]>('/admissions/portal/account/applications', {}, { applicantToken: token, omitStaffToken: true })
  },
  submitApplicantAccountApplication(token: string, payload: Record<string, unknown>) {
    return request<{ reference: string }>('/admissions/portal/account/applications', {
      method: 'POST',
      body: JSON.stringify(payload),
    }, { applicantToken: token, omitStaffToken: true })
  },
  claimApplicantAccountApplication(token: string, reference: string, legacyAccessToken: string) {
    return request<ApiApplication>('/admissions/portal/account/applications/claim', {
      method: 'POST',
      body: JSON.stringify({ reference, legacyAccessToken }),
    }, { applicantToken: token, omitStaffToken: true })
  },
  applicantApplication(reference: string, token: string) {
    return request<ApiApplication>(`/admissions/portal/application?reference=${encodeURIComponent(reference)}`, {}, { applicantToken: token, omitStaffToken: true })
  },
  async downloadApplicantAdmissionLetter(reference: string, token: string) {
    const path = `/admissions/portal/application/admission-letter?reference=${encodeURIComponent(reference)}`
    const headers = new Headers({
      'X-Institution-Code': institutionCode,
      'X-Applicant-Token': token,
    })
    const response = await fetchApi(path, { headers })
    if (!response.ok) throw await responseError(response, path)
    return response.blob()
  },
  applicantCentralRegistrationStatus(reference: string, token: string) {
    return request<ApiApplicantCentralRegistrationStatus>(
      `/admissions/portal/application/central-registration-status?reference=${encodeURIComponent(reference)}`,
      {}, { applicantToken: token, omitStaffToken: true },
    )
  },
  startApplicantPayment(reference: string, token: string) {
    return request<{
      checkoutUrl: string | null
      paymentReference: string | null
      amount: number
      currency: string
      expiresAt: string | null
      alreadyPaid: boolean
    }>(`/admissions/portal/application/payment/checkout?reference=${encodeURIComponent(reference)}`, {
      method: 'POST',
    }, { applicantToken: token, omitStaffToken: true })
  },
  verifyApplicantPayment(reference: string, token: string, paymentReference: string, transactionId: string) {
    return request<ApiApplication>(`/admissions/portal/application/payment/verify?reference=${encodeURIComponent(reference)}`, {
      method: 'POST',
      body: JSON.stringify({ paymentReference, transactionId }),
    }, { applicantToken: token, omitStaffToken: true })
  },
  recordApplicantFormDownload(reference: string, token: string) {
    return request<ApiApplication>(`/admissions/portal/application/form-download?reference=${encodeURIComponent(reference)}`, {
      method: 'POST',
    }, { applicantToken: token, omitStaffToken: true })
  },
  uploadApplicantDocument(documentId: string, token: string, file: File) {
    const form = new FormData()
    form.set('file', file)
    return request<{ id: string; status: string; fileName: string }>('/admissions/portal/documents/' + encodeURIComponent(documentId), {
      method: 'POST',
      body: form,
    }, { applicantToken: token, omitStaffToken: true })
  },
  respondToOffer(reference: string, token: string, accepted: boolean) {
    return request<ApiApplication>('/admissions/portal/offer-response', {
      method: 'POST',
      body: JSON.stringify({ reference, accepted }),
    }, { applicantToken: token, omitStaffToken: true })
  },
  withdrawApplicantApplication(reference: string, token: string, reason?: string) {
    const query = new URLSearchParams({ reference })
    if (reason && reason.trim()) query.set('reason', reason.trim())
    return request<ApiApplication>(`/admissions/portal/application/withdraw?${query.toString()}`, {
      method: 'POST',
    }, { applicantToken: token, omitStaffToken: true })
  },
  applicantEvaluations(reference: string, token: string) {
    return request<Array<{
      id: string; programmeChoiceId: string; programmeName: string; eligibilityStatus: string
      score: number | null; uceStatus: string | null; uaceStatus: string | null
      essentialsMet: boolean; aLevelWeight: number | null; oLevelWeight: number | null
      schemeAdjustment: number | null; criteriaVersion: number | null; summaryNote: string | null
      evaluatedAt: string; programmeRank: number | null; selectionStatus: string
    }>>(`/admissions/portal/application/evaluations?reference=${encodeURIComponent(reference)}`,
      {}, { applicantToken: token, omitStaffToken: true })
  },
  applicantAppeals(reference: string, token: string) {
    return request<Array<{ id: string; applicationId: string; reason: string; status: string; createdAt: string }>>(
      `/admissions/portal/application/appeals?reference=${encodeURIComponent(reference)}`,
      {}, { applicantToken: token, omitStaffToken: true })
  },
  submitApplicantAppeal(reference: string, token: string, reason: string) {
    return request<{ id: string; applicationId: string; reason: string; status: string; createdAt: string }>(
      `/admissions/portal/application/appeals?reference=${encodeURIComponent(reference)}`,
      { method: 'POST', body: JSON.stringify({ reason }) },
      { applicantToken: token, omitStaffToken: true })
  },
  applicantDeferments(reference: string, token: string) {
    return request<Array<{ id: string; applicationId: string; reason: string; status: string; createdAt: string }>>(
      `/admissions/portal/application/deferments?reference=${encodeURIComponent(reference)}`,
      {}, { applicantToken: token, omitStaffToken: true })
  },
  submitApplicantDeferment(reference: string, token: string, reason: string) {
    return request<{ id: string; applicationId: string; reason: string; status: string; createdAt: string }>(
      `/admissions/portal/application/deferments?reference=${encodeURIComponent(reference)}`,
      { method: 'POST', body: JSON.stringify({ reason }) },
      { applicantToken: token, omitStaffToken: true })
  },
  getApplicantDraft(token: string) {
    return request<{ intake: string | null; programmeName: string | null; currentStep: number; payloadJson: string; updatedAt: string } | null>(
      '/admissions/portal/account/draft',
      {},
      { applicantToken: token, omitStaffToken: true })
  },
  saveApplicantDraft(token: string, payload: { intake?: string | null; programmeName?: string | null; currentStep?: number; payloadJson: string }) {
    return request<{ intake: string | null; programmeName: string | null; currentStep: number; payloadJson: string; updatedAt: string }>(
      '/admissions/portal/account/draft',
      { method: 'PUT', body: JSON.stringify(payload) },
      { applicantToken: token, omitStaffToken: true })
  },
  deleteApplicantDraft(token: string) {
    return request<void>(
      '/admissions/portal/account/draft',
      { method: 'DELETE' },
      { applicantToken: token, omitStaffToken: true })
  },
  admissionDistrictQuotas(intake?: string, programmeId?: string) {
    const params = new URLSearchParams()
    if (intake) params.set('intake', intake)
    if (programmeId) params.set('programmeId', programmeId)
    const qs = params.toString()
    return request<Array<{
      id: string; intake: string; programmeId: string; district: string
      sponsorshipScheme: string; seatQuota: number; scoreBonus: number; active: boolean
    }>>(`/admissions/district-quotas${qs ? `?${qs}` : ''}`)
  },
  upsertAdmissionDistrictQuota(payload: {
    intake: string; programmeId: string; district: string
    sponsorshipScheme?: string; seatQuota: number; scoreBonus?: number; active?: boolean
  }) {
    return request<{
      id: string; intake: string; programmeId: string; district: string
      sponsorshipScheme: string; seatQuota: number; scoreBonus: number; active: boolean
    }>('/admissions/district-quotas', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },
  admissionFeeRefunds(applicationId?: string) {
    const qs = applicationId ? `?applicationId=${encodeURIComponent(applicationId)}` : ''
    return request<Array<{
      id: string; applicationId: string; paymentReference: string; amount: number
      currency: string; reason: string; status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'PAID_OUT'
      requestedBy: string | null; reviewedBy: string | null; decisionNote: string | null
      payoutReference: string | null; requestedAt: string; reviewedAt: string | null; paidOutAt: string | null
    }>>(`/admissions/refunds${qs}`)
  },
  requestAdmissionFeeRefund(applicationId: string, payload: { paymentReference: string; amount: number; reason: string }) {
    return request<{
      id: string; applicationId: string; paymentReference: string; amount: number
      currency: string; reason: string; status: string
    }>(`/admissions/applications/${encodeURIComponent(applicationId)}/refunds`, {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },
  decideAdmissionFeeRefund(refundId: string, approved: boolean, decisionNote?: string) {
    return request<{
      id: string; status: string; decisionNote: string | null
    }>(`/admissions/refunds/${encodeURIComponent(refundId)}/decision`, {
      method: 'POST',
      body: JSON.stringify({ approved, decisionNote }),
    })
  },
  payoutAdmissionFeeRefund(refundId: string, payoutReference: string) {
    return request<{
      id: string; status: string; payoutReference: string | null
    }>(`/admissions/refunds/${encodeURIComponent(refundId)}/payout`, {
      method: 'POST',
      body: JSON.stringify({ payoutReference }),
    })
  },
  importApplicationsCsv(file: File) {
    const form = new FormData()
    form.set('file', file)
    return request<{
      totalRows: number; importedCount: number; skippedCount: number; errors: string[]
    }>('/admissions/applications/import', {
      method: 'POST',
      body: form,
    })
  },
  confirmApplicantRegistrationProfile(reference: string, token: string, payload: {
    firstName: string; middleName?: string; lastName: string; phone: string
    dateOfBirth: string; gender: string; nationality: string; district?: string; location: string
    kinFirstName: string; kinMiddleName?: string; kinLastName: string; kinRelationship: string
    kinPhone: string; kinEmail?: string; confirm: boolean
  }) {
    return request<ApiApplication>(`/admissions/portal/application/registration-profile?reference=${encodeURIComponent(reference)}`, {
      method: 'PUT',
      body: JSON.stringify(payload),
    }, { applicantToken: token, omitStaffToken: true })
  },
  searchApplications(query = '', page = 0, size = 50, filters: {
    stage?: string
    intake?: string
    programmeId?: string
    queue?: string
  } = {}, signal?: AbortSignal) {
    const params = new URLSearchParams({ page: String(page), size: String(size) })
    if (query.trim()) params.set('query', query.trim())
    if (filters.stage) params.set('stage', filters.stage)
    if (filters.intake) params.set('intake', filters.intake)
    if (filters.programmeId) params.set('programmeId', filters.programmeId)
    if (filters.queue) params.set('queue', filters.queue)
    return request<ApiPage<ApiApplication>>(`/admissions/applications?${params}`, { signal })
  },
  searchApplicationsCursor(query = '', size = 50, cursor: string | null = null, filters: {
    stage?: string
    intake?: string
    programmeId?: string
    queue?: string
  } = {}, signal?: AbortSignal) {
    const params = new URLSearchParams({ size: String(size) })
    if (cursor) params.set('cursor', cursor)
    if (query.trim()) params.set('query', query.trim())
    if (filters.stage) params.set('stage', filters.stage)
    if (filters.intake) params.set('intake', filters.intake)
    if (filters.programmeId) params.set('programmeId', filters.programmeId)
    if (filters.queue) params.set('queue', filters.queue)
    return request<ApiCursorPage<ApiApplication>>(`/admissions/applications/cursor?${params}`, { signal })
  },
  recordStaffFormDownload(id: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/form-download`, {
      method: 'POST',
    })
  },
  reviewApplication(id: string, stage: string, note?: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/review`, {
      method: 'POST',
      body: JSON.stringify({ stage, note }),
    })
  },
  bulkReviewApplications(applicationIds: string[], stage: string, note?: string) {
    return request<{ requestedCount: number; updatedCount: number; failedCount: number; errors: string[] }>(
      '/admissions/applications/bulk-review', {
        method: 'POST',
        body: JSON.stringify({ applicationIds, stage, note }),
      })
  },
  recordNote(id: string, note: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/notes`, {
      method: 'POST',
      body: JSON.stringify({ note }),
    })
  },
  offerAction(id: string, stage: string, programmeChoiceId?: string, expiresOn?: string, note?: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/offer`, {
      method: 'POST',
      body: JSON.stringify({ stage, programmeChoiceId, expiresOn, note }),
    })
  },
  updateDocument(id: string, documentId: string, status: string, note?: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/documents/${encodeURIComponent(documentId)}`, {
      method: 'PATCH',
      body: JSON.stringify({ status, note }),
    })
  },
  uploadStaffDocument(id: string, documentId: string, file: File) {
    const form = new FormData()
    form.set('file', file)
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/documents/${encodeURIComponent(documentId)}/file`, {
      method: 'POST',
      body: form,
    })
  },
  async downloadStaffDocument(id: string, documentId: string) {
    const headers = new Headers()
    headers.set('X-Institution-Code', institutionCode)
    const path = `/admissions/applications/${encodeURIComponent(id)}/documents/${encodeURIComponent(documentId)}/file`
    const response = await fetchApi(
      path,
      { headers },
    )
    if (!response.ok) throw await responseError(response, path)
    return response.blob()
  },
  async downloadStaffAdmissionLetter(id: string) {
    return requestBlob(`/admissions/applications/${encodeURIComponent(id)}/admission-letter/file`)
  },
  updateClearance(id: string, identityVerified: boolean, feesCleared: boolean, note?: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/clearance`, {
      method: 'PATCH',
      body: JSON.stringify({ identityVerified, feesCleared, note }),
    })
  },
  updateApplication(id: string, payload: Partial<{
    firstName: string; middleName: string; lastName: string; email: string; phone: string; gender: string;
    nationality: string; district: string; location: string; kinFirstName: string; kinMiddleName: string;
    kinLastName: string; kinRelationship: string; kinPhone: string; kinEmail: string; previousInstitution: string;
    qualification: string; completionYear: number; intake: string; studyMode: string; hasDisability: boolean;
    disabilityDetails: string;
  }>) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    })
  },
  matriculate(id: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}/matriculate`, { method: 'POST' })
  },
  intakes() {
    return request<ApiIntake[]>('/admissions/intakes')
  },
  createIntake(intake: Omit<ApiIntake, 'id' | 'programmeCapacities'> & { programmeCapacities: Array<{ programmeId: string; seatCapacity: number }> }) {
    return request<ApiIntake>('/admissions/intakes', { method: 'POST', body: JSON.stringify(intake) }).then((result) => {
      invalidateReferenceData(`admissions-catalog:${institutionCode}`)
      return result
    })
  },
  updateIntake(id: string, intake: Omit<ApiIntake, 'id' | 'programmeCapacities'> & { programmeCapacities: Array<{ programmeId: string; seatCapacity: number }> }) {
    return request<ApiIntake>(`/admissions/intakes/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(intake) }).then((result) => {
      invalidateReferenceData(`admissions-catalog:${institutionCode}`)
      return result
    })
  },
  changeIntakeStatus(id: string, active: boolean) {
    return request<ApiIntake>(`/admissions/intakes/${encodeURIComponent(id)}/status`, { method: 'PATCH', body: JSON.stringify({ active }) })
  },
  summary() {
    return request<ApiAdmissionsSummary>('/admissions/reports/summary')
  },
  operationalSummaries() {
    return request<ApiOperationalSummary[]>('/reports/operational')
  },
  operationalRecords(path: string, query = '', page = 0, size = 25) {
    const params = new URLSearchParams({ page: String(page), size: String(size) })
    if (query.trim()) params.set('query', query.trim())
    return request<ApiPage<ApiOperationalRecord>>(`${path}/records?${params}`)
  },
  scholarshipPrograms() {
    return request<ApiScholarshipProgram[]>('/scholarships/programs')
  },
  createScholarshipProgram(payload: {
    code:string; name:string; sponsorName:string; currency:string; committedAmount:number
    maximumAwardAmount:number; eligibilityCriteria:string; opensOn:string; closesOn:string
  }) {
    return request<ApiScholarshipProgram>('/scholarships/programs',{method:'POST',body:JSON.stringify(payload)})
  },
  updateScholarshipProgram(id:string,payload: {
    code:string; name:string; sponsorName:string; currency:string; committedAmount:number
    maximumAwardAmount:number; eligibilityCriteria:string; opensOn:string; closesOn:string
  }) {
    return request<ApiScholarshipProgram>(`/scholarships/programs/${encodeURIComponent(id)}`,{method:'PUT',body:JSON.stringify(payload)})
  },
  setScholarshipProgramActive(id:string,active:boolean) {
    return request<ApiScholarshipProgram>(`/scholarships/programs/${encodeURIComponent(id)}/active`,
      {method:'PATCH',body:JSON.stringify({active})})
  },
  scholarshipApplications(programId?:string) {
    const query = programId ? `?programId=${encodeURIComponent(programId)}` : ''
    return request<ApiScholarshipApplication[]>(`/scholarships/applications${query}`)
  },
  createScholarshipApplication(payload: {
    programId:string; studentId:string; academicPeriodId:string; requestedAmount:number
    personalStatement:string; renewalOfApplicationId?:string
  }) {
    return request<ApiScholarshipApplication>('/scholarships/applications',{method:'POST',body:JSON.stringify(payload)})
  },
  startScholarshipReview(id:string) {
    return request<ApiScholarshipApplication>(`/scholarships/applications/${encodeURIComponent(id)}/review`,{method:'PATCH'})
  },
  decideScholarshipApplication(id:string,payload:{
    status:'APPROVED'|'REJECTED'; approvedAmount?:number; decisionNote?:string
  }) {
    return request<ApiScholarshipApplication>(`/scholarships/applications/${encodeURIComponent(id)}/decision`,
      {method:'PATCH',body:JSON.stringify(payload)})
  },
  learningCourseSpaces() {
    return request<ApiLearningCourseSpace[]>('/learning/courses')
  },
  learningResources() {
    return request<ApiLearningResource[]>('/learning/resources')
  },
  createLearningResource(payload: {
    offeringId:string; title:string; description:string; url:string; published:boolean
  }) {
    return request<ApiLearningResource>('/learning/resources',{method:'POST',body:JSON.stringify(payload)})
  },
  updateLearningResource(id:string,payload: {
    offeringId:string; title:string; description:string; url:string; published:boolean
  }) {
    return request<ApiLearningResource>(`/learning/resources/${encodeURIComponent(id)}`,{method:'PUT',body:JSON.stringify(payload)})
  },
  learningAssignments() {
    return request<ApiLearningAssignment[]>('/learning/assignments')
  },
  createLearningAssignment(payload: {
    offeringId:string; title:string; instructions:string; dueAt:string; maximumScore:number; published:boolean
  }) {
    return request<ApiLearningAssignment>('/learning/assignments',{method:'POST',body:JSON.stringify(payload)})
  },
  updateLearningAssignment(id:string,payload: {
    offeringId:string; title:string; instructions:string; dueAt:string; maximumScore:number; published:boolean
  }) {
    return request<ApiLearningAssignment>(`/learning/assignments/${encodeURIComponent(id)}`,{method:'PUT',body:JSON.stringify(payload)})
  },
  learningSubmissions(assignmentId:string) {
    return request<ApiLearningSubmission[]>(`/learning/assignments/${encodeURIComponent(assignmentId)}/submissions`)
  },
  gradeLearningSubmission(id:string,payload:{score:number;feedback?:string}) {
    return request<ApiLearningSubmission>(`/learning/submissions/${encodeURIComponent(id)}/grade`,
      {method:'PATCH',body:JSON.stringify(payload)})
  },
  studentLearningCourses() {
    return request<ApiLearningCourseSpace[]>('/learning/student/courses')
  },
  studentLearningResources() {
    return request<ApiLearningResource[]>('/learning/student/resources')
  },
  studentLearningAssignments() {
    return request<ApiStudentLearningAssignment[]>('/learning/student/assignments')
  },
  submitLearningAssignment(id:string,payload:{responseText:string;responseUrl?:string}) {
    return request<ApiStudentLearningAssignment>(`/learning/student/assignments/${encodeURIComponent(id)}/submission`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  accommodationOverview() {
    return request<ApiAccommodationOverview>('/accommodation/overview')
  },
  accommodationResidences() {
    return request<ApiAccommodationResidence[]>('/accommodation/residences')
  },
  createAccommodationResidence(payload:{code:string;name:string;location:string;active:boolean}) {
    return request<ApiAccommodationResidence>('/accommodation/residences',{method:'POST',body:JSON.stringify(payload)})
  },
  updateAccommodationResidence(id:string,payload:{code:string;name:string;location:string;active:boolean}) {
    return request<ApiAccommodationResidence>(`/accommodation/residences/${encodeURIComponent(id)}`,{method:'PUT',body:JSON.stringify(payload)})
  },
  accommodationRooms() {
    return request<ApiAccommodationRoom[]>('/accommodation/rooms')
  },
  createAccommodationRoom(payload:{
    residenceId:string;roomNumber:string;roomType:string;capacity:number;feePerPeriod:number;currency:string;active:boolean
  }) {
    return request<ApiAccommodationRoom>('/accommodation/rooms',{method:'POST',body:JSON.stringify(payload)})
  },
  bulkCreateAccommodationRooms(payload:{
    residenceId:string;wingPrefix?:string;separator?:string;startNumber:number;endNumber:number;zeroPad:number;
    roomType:string;capacity:number;feePerPeriod:number;currency:string;active:boolean
  }) {
    return request<{requestedCount:number;createdCount:number;skippedCount:number;sampleNumbers:string[]}>(
      '/accommodation/rooms/bulk',{method:'POST',body:JSON.stringify(payload)})
  },
  updateAccommodationRoom(id:string,payload:{
    residenceId:string;roomNumber:string;roomType:string;capacity:number;feePerPeriod:number;currency:string;active:boolean
  }) {
    return request<ApiAccommodationRoom>(`/accommodation/rooms/${encodeURIComponent(id)}`,{method:'PUT',body:JSON.stringify(payload)})
  },
  accommodationApplications() {
    return request<ApiAccommodationApplication[]>('/accommodation/applications')
  },
  createAccommodationApplication(payload:{
    studentId:string;academicPeriodId:string;preferredResidenceId?:string;requestNote:string
  }) {
    return request<ApiAccommodationApplication>('/accommodation/applications',{method:'POST',body:JSON.stringify(payload)})
  },
  rejectAccommodationApplication(id:string,decisionNote:string) {
    return request<ApiAccommodationApplication>(`/accommodation/applications/${encodeURIComponent(id)}/reject`,
      {method:'POST',body:JSON.stringify({status:'REJECTED',decisionNote})})
  },
  allocateAccommodationRoom(id:string,payload:{roomId:string;checkInDate:string;checkOutDate:string}) {
    return request<ApiAccommodationAllocation>(`/accommodation/applications/${encodeURIComponent(id)}/allocation`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  accommodationAllocations() {
    return request<ApiAccommodationAllocation[]>('/accommodation/allocations')
  },
  accommodationAllocationHistory(id:string) {
    return request<ApiAccommodationAllocationHistory[]>(`/accommodation/allocations/${encodeURIComponent(id)}/history`)
  },
  accommodationAllocationInvoice(id:string) {
    return request<ApiAccommodationInvoiceLink>(`/accommodation/allocations/${encodeURIComponent(id)}/invoice`)
  },
  linkAccommodationInvoice(id:string,invoiceId:string) {
    return request<ApiAccommodationInvoiceLink>(`/accommodation/allocations/${encodeURIComponent(id)}/invoice`,
      {method:'PUT',body:JSON.stringify({invoiceId})})
  },
  checkInAccommodationResident(id:string) {
    return request<ApiAccommodationAllocation>(`/accommodation/allocations/${encodeURIComponent(id)}/check-in`,{method:'PATCH'})
  },
  checkOutAccommodationResident(id:string) {
    return request<ApiAccommodationAllocation>(`/accommodation/allocations/${encodeURIComponent(id)}/check-out`,{method:'PATCH'})
  },
  accommodationMaintenance() {
    return request<ApiAccommodationMaintenance[]>('/accommodation/maintenance')
  },
  createAccommodationMaintenance(payload:{
    roomId:string;title:string;description:string;priority:ApiAccommodationMaintenance['priority']
  }) {
    return request<ApiAccommodationMaintenance>('/accommodation/maintenance',{method:'POST',body:JSON.stringify(payload)})
  },
  updateAccommodationMaintenance(id:string,payload:{
    status:ApiAccommodationMaintenance['status'];resolutionNote?:string
  }) {
    return request<ApiAccommodationMaintenance>(`/accommodation/maintenance/${encodeURIComponent(id)}/status`,
      {method:'PATCH',body:JSON.stringify(payload)})
  },
  studentAccommodationResidences() {
    return request<ApiAccommodationResidence[]>('/accommodation/student/residences')
  },
  studentAccommodationPeriods() {
    return request<ApiAccommodationPeriod[]>('/accommodation/student/periods')
  },
  studentAccommodationApplications() {
    return request<ApiAccommodationApplication[]>('/accommodation/student/applications')
  },
  createStudentAccommodationApplication(payload:{
    academicPeriodId:string;preferredResidenceId?:string;requestNote:string
  }) {
    return request<ApiAccommodationApplication>('/accommodation/student/applications',{method:'POST',body:JSON.stringify(payload)})
  },
  withdrawStudentAccommodationApplication(id:string) {
    return request<void>(`/accommodation/student/applications/${encodeURIComponent(id)}/withdraw`,{method:'POST'})
  },
  studentAccommodationAllocations() {
    return request<ApiAccommodationAllocation[]>('/accommodation/student/allocations')
  },
  internshipOverview() {
    return request<ApiInternshipOverview>('/internship/overview')
  },
  internshipHosts() {
    return request<ApiInternshipHost[]>('/internship/hosts')
  },
  createInternshipHost(payload:{
    code:string;name:string;address:string;contactName:string;contactEmail:string;contactPhone?:string;active:boolean
  }) {
    return request<ApiInternshipHost>('/internship/hosts',{method:'POST',body:JSON.stringify(payload)})
  },
  updateInternshipHost(id:string,payload:{
    code:string;name:string;address:string;contactName:string;contactEmail:string;contactPhone?:string;active:boolean
  }) {
    return request<ApiInternshipHost>(`/internship/hosts/${encodeURIComponent(id)}`,{method:'PUT',body:JSON.stringify(payload)})
  },
  internshipSupervisors() {
    return request<ApiInternshipSupervisor[]>('/internship/supervisors')
  },
  internshipPeriods() {
    return request<ApiInternshipPeriod[]>('/internship/periods')
  },
  internshipPlacements() {
    return request<ApiInternshipPlacement[]>('/internship/placements')
  },
  createInternshipPlacement(payload:{
    studentId:string;academicPeriodId:string;hostId:string;position:string;learningObjectives:string
    startsOn:string;endsOn:string;industrySupervisorName?:string;industrySupervisorEmail?:string
  }) {
    return request<ApiInternshipPlacement>('/internship/placements',{method:'POST',body:JSON.stringify(payload)})
  },
  updateInternshipPlacement(id:string,payload:{
    studentId:string;academicPeriodId:string;hostId:string;position:string;learningObjectives:string
    startsOn:string;endsOn:string;industrySupervisorName?:string;industrySupervisorEmail?:string
  }) {
    return request<ApiInternshipPlacement>(`/internship/placements/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  assignInternshipSupervisor(id:string,supervisorId:string) {
    return request<ApiInternshipPlacement>(`/internship/placements/${encodeURIComponent(id)}/supervisor`,
      {method:'PUT',body:JSON.stringify({supervisorId})})
  },
  decideInternshipPlacement(id:string,status:'APPROVED'|'REJECTED',decisionNote:string) {
    return request<ApiInternshipPlacement>(`/internship/placements/${encodeURIComponent(id)}/decision`,
      {method:'PATCH',body:JSON.stringify({status,decisionNote})})
  },
  changeInternshipPlacementStatus(id:string,status:'ACTIVE'|'COMPLETED') {
    return request<ApiInternshipPlacement>(`/internship/placements/${encodeURIComponent(id)}/status`,
      {method:'PATCH',body:JSON.stringify({status})})
  },
  internshipLogbooks() {
    return request<ApiInternshipLogbookEntry[]>('/internship/logbook')
  },
  reviewInternshipLogbook(id:string,status:'REVIEWED'|'NEEDS_REVISION',reviewNote:string) {
    return request<ApiInternshipLogbookEntry>(`/internship/logbook/${encodeURIComponent(id)}/review`,
      {method:'PATCH',body:JSON.stringify({status,reviewNote})})
  },
  internshipResearchProjects() {
    return request<ApiResearchProject[]>('/internship/research')
  },
  assignResearchSupervisor(id:string,supervisorId:string) {
    return request<ApiResearchProject>(`/internship/research/${encodeURIComponent(id)}/supervisor`,
      {method:'PUT',body:JSON.stringify({supervisorId})})
  },
  reviewResearchProject(id:string,status:'ETHICS_REVIEW'|'APPROVED'|'REJECTED',decisionNote:string) {
    return request<ApiResearchProject>(`/internship/research/${encodeURIComponent(id)}/review`,
      {method:'PATCH',body:JSON.stringify({status,decisionNote})})
  },
  decideResearchEthics(id:string,status:'APPROVED'|'REJECTED',ethicsReference:string,decisionNote:string) {
    return request<ApiResearchProject>(`/internship/research/${encodeURIComponent(id)}/ethics`,
      {method:'PATCH',body:JSON.stringify({status,ethicsReference,decisionNote})})
  },
  changeResearchProjectStatus(id:string,status:'IN_PROGRESS'|'COMPLETED') {
    return request<ApiResearchProject>(`/internship/research/${encodeURIComponent(id)}/status`,
      {method:'PATCH',body:JSON.stringify({status})})
  },
  researchMilestones(projectId:string) {
    return request<ApiResearchMilestone[]>(`/internship/research/${encodeURIComponent(projectId)}/milestones`)
  },
  createResearchMilestone(projectId:string,payload:{
    title:string;description?:string;dueOn:string;status:ApiResearchMilestone['status']
  }) {
    return request<ApiResearchMilestone>(`/internship/research/${encodeURIComponent(projectId)}/milestones`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  updateResearchMilestone(id:string,payload:{
    title:string;description?:string;dueOn:string;status:ApiResearchMilestone['status']
  }) {
    return request<ApiResearchMilestone>(`/internship/milestones/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  studentInternshipHosts() {
    return request<ApiInternshipHost[]>('/internship/student/hosts')
  },
  studentInternshipPeriods() {
    return request<ApiInternshipPeriod[]>('/internship/student/periods')
  },
  studentInternshipPlacements() {
    return request<ApiInternshipPlacement[]>('/internship/student/placements')
  },
  createStudentInternshipPlacement(payload:{
    academicPeriodId:string;hostId:string;position:string;learningObjectives:string;startsOn:string;endsOn:string
  }) {
    return request<ApiInternshipPlacement>('/internship/student/placements',{method:'POST',body:JSON.stringify(payload)})
  },
  withdrawStudentInternshipPlacement(id:string) {
    return request<void>(`/internship/student/placements/${encodeURIComponent(id)}/withdraw`,{method:'POST'})
  },
  studentInternshipLogbook(placementId:string) {
    return request<ApiInternshipLogbookEntry[]>(`/internship/student/placements/${encodeURIComponent(placementId)}/logbook`)
  },
  createStudentInternshipLogbook(placementId:string,payload:{
    workDate:string;activitySummary:string;learningOutcomes:string;hours:number
  }) {
    return request<ApiInternshipLogbookEntry>(`/internship/student/placements/${encodeURIComponent(placementId)}/logbook`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  resubmitStudentInternshipLogbook(id:string,payload:{
    workDate:string;activitySummary:string;learningOutcomes:string;hours:number
  }) {
    return request<ApiInternshipLogbookEntry>(`/internship/student/logbook/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  studentResearchProjects() {
    return request<ApiResearchProject[]>('/internship/student/research')
  },
  createStudentResearchProject(payload:{
    academicPeriodId:string;title:string;abstractText:string;proposalUrl?:string;ethicsRequired:boolean
  }) {
    return request<ApiResearchProject>('/internship/student/research',{method:'POST',body:JSON.stringify(payload)})
  },
  welfareOverview() {
    return request<ApiWelfareOverview>('/welfare/overview')
  },
  welfareStaffOptions() {
    return request<ApiWelfareStaff[]>('/welfare/staff')
  },
  welfareCases() {
    return request<ApiWelfareCase[]>('/welfare/cases')
  },
  createWelfareCase(payload:{
    studentId:string;title:string;category:ApiWelfareCaseCategory;priority:ApiWelfarePriority
    studentDescription:string;internalNotes?:string;assignedStaffId?:string|null
  }) {
    return request<ApiWelfareCase>('/welfare/cases',{method:'POST',body:JSON.stringify(payload)})
  },
  updateWelfareCase(id:string,payload:{
    studentId:string;title:string;category:ApiWelfareCaseCategory;priority:ApiWelfarePriority
    studentDescription:string;internalNotes?:string;assignedStaffId?:string|null
  }) {
    return request<ApiWelfareCase>(`/welfare/cases/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  changeWelfareCaseStatus(id:string,status:ApiWelfareCaseStatus,resolutionNote?:string) {
    return request<ApiWelfareCase>(`/welfare/cases/${encodeURIComponent(id)}/status`,
      {method:'PATCH',body:JSON.stringify({status,resolutionNote})})
  },
  welfareAppointments() {
    return request<ApiWelfareAppointment[]>('/welfare/appointments')
  },
  createWelfareAppointment(caseId:string,payload:{
    appointmentType:string;startsAt:string;endsAt:string;studentNote?:string;staffAccountId?:string|null
  }) {
    return request<ApiWelfareAppointment>(`/welfare/cases/${encodeURIComponent(caseId)}/appointments`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  updateWelfareAppointment(id:string,payload:{
    startsAt:string;endsAt:string;status:ApiWelfareAppointmentStatus;staffNote?:string;staffAccountId?:string|null
  }) {
    return request<ApiWelfareAppointment>(`/welfare/appointments/${encodeURIComponent(id)}`,
      {method:'PATCH',body:JSON.stringify(payload)})
  },
  welfareReferrals() {
    return request<ApiWelfareReferral[]>('/welfare/referrals')
  },
  createWelfareReferral(caseId:string,payload:{serviceName:string;reason:string}) {
    return request<ApiWelfareReferral>(`/welfare/cases/${encodeURIComponent(caseId)}/referrals`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  updateWelfareReferral(id:string,status:ApiWelfareReferralStatus,resolutionNote?:string) {
    return request<ApiWelfareReferral>(`/welfare/referrals/${encodeURIComponent(id)}`,
      {method:'PATCH',body:JSON.stringify({status,resolutionNote})})
  },
  welfareFollowUps() {
    return request<ApiWelfareFollowUp[]>('/welfare/follow-ups')
  },
  createWelfareFollowUp(caseId:string,payload:{
    title:string;description:string;dueOn?:string;assignedStaffId?:string
  }) {
    return request<ApiWelfareFollowUp>(`/welfare/cases/${encodeURIComponent(caseId)}/follow-ups`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  updateWelfareFollowUp(id:string,status:ApiWelfareFollowUpStatus,completionNote?:string) {
    return request<ApiWelfareFollowUp>(`/welfare/follow-ups/${encodeURIComponent(id)}`,
      {method:'PATCH',body:JSON.stringify({status,completionNote})})
  },
  studentWelfareCases() {
    return request<ApiWelfareStudentCase[]>('/welfare/student/cases')
  },
  createStudentWelfareCase(payload:{
    title:string;category:ApiWelfareCaseCategory;description:string
  }) {
    return request<ApiWelfareStudentCase>('/welfare/student/cases',{method:'POST',body:JSON.stringify(payload)})
  },
  studentWelfareAppointments(caseId:string) {
    return request<ApiWelfareStudentAppointment[]>(`/welfare/student/cases/${encodeURIComponent(caseId)}/appointments`)
  },
  requestStudentWelfareAppointment(caseId:string,payload:{
    appointmentType:string;startsAt:string;endsAt:string;studentNote?:string
  }) {
    return request<ApiWelfareStudentAppointment>(`/welfare/student/cases/${encodeURIComponent(caseId)}/appointments`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  procurementOverview() {
    return request<ApiProcurementOverview>('/procurement/overview')
  },
  procurementSuppliers() {
    return request<ApiProcurementSupplier[]>('/procurement/suppliers')
  },
  createProcurementSupplier(payload:{
    name:string;registrationNumber?:string|null;taxNumber?:string|null;contactName:string
    email:string;phone:string;address:string;complianceExpiresOn?:string|null;notes?:string
  }) {
    return request<ApiProcurementSupplier>('/procurement/suppliers',
      {method:'POST',body:JSON.stringify(payload)})
  },
  updateProcurementSupplier(id:string,payload:{
    name:string;registrationNumber?:string|null;taxNumber?:string|null;contactName:string
    email:string;phone:string;address:string;complianceExpiresOn?:string|null;notes?:string
  }) {
    return request<ApiProcurementSupplier>(`/procurement/suppliers/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  changeProcurementSupplierStatus(id:string,status:ApiProcurementSupplierStatus) {
    return request<ApiProcurementSupplier>(`/procurement/suppliers/${encodeURIComponent(id)}/status`,
      {method:'PATCH',body:JSON.stringify({status})})
  },
  procurementRequisitions() {
    return request<ApiProcurementRequisition[]>('/procurement/requisitions')
  },
  createProcurementRequisition(payload:{
    departmentId:string;purpose:string;neededBy:string
    lines:Array<{inventoryItemId?:string|null;itemDescription:string;quantity:number;unitOfMeasure:string;estimatedUnitCost:number}>
  }) {
    return request<ApiProcurementRequisition>('/procurement/requisitions',
      {method:'POST',body:JSON.stringify(payload)})
  },
  updateProcurementRequisition(id:string,payload:{
    departmentId:string;purpose:string;neededBy:string
    lines:Array<{inventoryItemId?:string|null;itemDescription:string;quantity:number;unitOfMeasure:string;estimatedUnitCost:number}>
  }) {
    return request<ApiProcurementRequisition>(`/procurement/requisitions/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  submitProcurementRequisition(id:string) {
    return request<ApiProcurementRequisition>(`/procurement/requisitions/${encodeURIComponent(id)}/submit`,
      {method:'POST'})
  },
  decideProcurementRequisition(id:string,approved:boolean,note:string) {
    return request<ApiProcurementRequisition>(`/procurement/requisitions/${encodeURIComponent(id)}/decision`,
      {method:'POST',body:JSON.stringify({approved,note})})
  },
  createProcurementPurchaseOrder(id:string,payload:{
    supplierId:string;expectedOn?:string|null;notes?:string
    lines:Array<{requisitionLineId:string;unitCost:number}>
  }) {
    return request<ApiProcurementPurchaseOrder>(`/procurement/requisitions/${encodeURIComponent(id)}/purchase-order`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  procurementPurchaseOrders() {
    return request<ApiProcurementPurchaseOrder[]>('/procurement/purchase-orders')
  },
  procurementSupplierInvoices() {
    return request<ApiSupplierInvoice[]>('/procurement/supplier-invoices')
  },
  createProcurementSupplierInvoice(payload: {
    purchaseOrderId: string; invoiceNumber: string; amount: number; currency: string
  }) {
    return request<ApiSupplierInvoice>('/procurement/supplier-invoices', {
      method: 'POST', body: JSON.stringify(payload),
    })
  },
  matchProcurementSupplierInvoice(id: string) {
    return request<ApiSupplierInvoice>(`/procurement/supplier-invoices/${encodeURIComponent(id)}/match`, { method: 'POST' })
  },
  approveProcurementSupplierInvoice(id: string) {
    return request<ApiSupplierInvoice>(`/procurement/supplier-invoices/${encodeURIComponent(id)}/approve-for-payment`, { method: 'POST' })
  },
  settleProcurementSupplierInvoice(id: string, payload: {
    paymentReference: string; paymentMethod: string; settlementNote?: string
  }) {
    return request<ApiSupplierInvoice>(`/procurement/supplier-invoices/${encodeURIComponent(id)}/settle`, {
      method: 'POST', body: JSON.stringify(payload),
    })
  },
  receiveProcurementPurchaseOrder(id:string,lines:Array<{orderLineId:string;quantity:number}>) {
    return request<ApiProcurementPurchaseOrder>(`/procurement/purchase-orders/${encodeURIComponent(id)}/receipts`,
      {method:'POST',body:JSON.stringify({lines})})
  },
  procurementInventory() {
    return request<ApiProcurementInventoryItem[]>('/procurement/inventory')
  },
  createProcurementInventoryItem(payload:{
    itemCode:string;name:string;category:string;unitOfMeasure:string;campusId:string
    reorderLevel:number;active:boolean
  }) {
    return request<ApiProcurementInventoryItem>('/procurement/inventory',
      {method:'POST',body:JSON.stringify(payload)})
  },
  updateProcurementInventoryItem(id:string,payload:{
    itemCode:string;name:string;category:string;unitOfMeasure:string;campusId:string
    reorderLevel:number;active:boolean
  }) {
    return request<ApiProcurementInventoryItem>(`/procurement/inventory/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  procurementStockMovements(id:string) {
    return request<ApiProcurementStockMovement[]>(`/procurement/inventory/${encodeURIComponent(id)}/movements`)
  },
  createProcurementStockMovement(id:string,payload:{
    type:'ISSUE'|'ADJUSTMENT';quantity:number;departmentId?:string|null;issuedTo?:string|null;reason:string
  }) {
    return request<ApiProcurementStockMovement>(`/procurement/inventory/${encodeURIComponent(id)}/movements`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  procurementAssets() {
    return request<ApiProcurementAsset[]>('/procurement/assets')
  },
  procurementAssetAssignments(assetId?:string) {
    const query=assetId?`?assetId=${encodeURIComponent(assetId)}`:''
    return request<ApiAssetAssignment[]>(`/procurement/assets/assignments${query}`)
  },
  assignProcurementAsset(assetId:string,payload:{custodianId:string;departmentId?:string}) {
    return request<ApiAssetAssignment>(`/procurement/assets/${encodeURIComponent(assetId)}/assignments`,{method:'POST',body:JSON.stringify(payload)})
  },
  returnProcurementAsset(assignmentId:string) {
    return request<ApiAssetAssignment>(`/procurement/assets/assignments/${encodeURIComponent(assignmentId)}/return`,{method:'POST'})
  },
  procurementQuotationComparison(requisitionId?:string) {
    const query=requisitionId?`?requisitionId=${encodeURIComponent(requisitionId)}`:''
    return request<ApiQuotationComparison>(`/procurement/quotations/compare${query}`)
  },
  createProcurementAsset(payload:{
    assetTag:string;name:string;category:string;serialNumber?:string|null;campusId:string
    departmentId:string;assignedTo?:string|null;inventoryItemId?:string|null;acquiredOn:string
    acquisitionCost:number;currency:string;notes?:string
  }) {
    return request<ApiProcurementAsset>('/procurement/assets',
      {method:'POST',body:JSON.stringify(payload)})
  },
  updateProcurementAsset(id:string,payload:{
    assetTag:string;name:string;category:string;serialNumber?:string|null;campusId:string
    departmentId:string;assignedTo?:string|null;inventoryItemId?:string|null;acquiredOn:string
    acquisitionCost:number;currency:string;notes?:string
  }) {
    return request<ApiProcurementAsset>(`/procurement/assets/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  changeProcurementAssetStatus(id:string,status:ApiProcurementAssetStatus) {
    return request<ApiProcurementAsset>(`/procurement/assets/${encodeURIComponent(id)}/status`,
      {method:'PATCH',body:JSON.stringify({status})})
  },
  procurementDepartments() {
    return request<ApiProcurementDepartmentOption[]>('/procurement/options/departments')
  },
  procurementCampuses() {
    return request<ApiProcurementCampusOption[]>('/procurement/options/campuses')
  },
  procurementStaff() {
    return request<ApiProcurementStaffOption[]>('/procurement/options/staff')
  },
  procurementCurrency() {
    return request<ApiProcurementCurrencyOption>('/procurement/options/currency')
  },
  qualityOverview() {
    return request<ApiQualityOverview>('/quality/overview')
  },
  qualityProgrammes() {
    return request<ApiQualityProgramme[]>('/quality/programmes')
  },
  qualityCourseOfferings() {
    return request<ApiQualityCourseOffering[]>('/quality/course-offerings')
  },
  qualityStaff() {
    return request<ApiQualityStaff[]>('/quality/staff')
  },
  qualitySurveys() {
    return request<ApiQualitySurvey[]>('/quality/surveys')
  },
  createQualitySurvey(payload:{
    title:string;description:string;type:ApiQualitySurveyType;courseOfferingId?:string|null
    programmeId?:string|null;opensOn:string;closesOn:string
    questions:Array<{prompt:string;type:ApiQualityQuestionType}>
  }) {
    return request<ApiQualitySurvey>('/quality/surveys',{method:'POST',body:JSON.stringify(payload)})
  },
  updateQualitySurvey(id:string,payload:{
    title:string;description:string;courseOfferingId?:string|null;programmeId?:string|null
    opensOn:string;closesOn:string;questions:Array<{prompt:string;type:ApiQualityQuestionType}>
  }) {
    return request<ApiQualitySurvey>(`/quality/surveys/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  openQualitySurvey(id:string) {
    return request<ApiQualitySurvey>(`/quality/surveys/${encodeURIComponent(id)}/open`,{method:'POST'})
  },
  closeQualitySurvey(id:string) {
    return request<ApiQualitySurvey>(`/quality/surveys/${encodeURIComponent(id)}/close`,{method:'POST'})
  },
  publishQualitySurvey(id:string) {
    return request<ApiQualitySurvey>(`/quality/surveys/${encodeURIComponent(id)}/publish`,{method:'POST'})
  },
  qualitySurveyResults(id:string) {
    return request<ApiQualitySurveyResults>(`/quality/surveys/${encodeURIComponent(id)}/results`)
  },
  qualityProgrammeReviews() {
    return request<ApiQualityProgrammeReview[]>('/quality/programme-reviews')
  },
  createQualityProgrammeReview(payload:{
    programmeId:string;academicYear:string;title:string;dueOn:string;leadStaffId:string
  }) {
    return request<ApiQualityProgrammeReview>('/quality/programme-reviews',
      {method:'POST',body:JSON.stringify(payload)})
  },
  updateQualityProgrammeReview(id:string,payload:{
    title:string;dueOn:string;leadStaffId:string;selfStudySummary:string;strengths:string
    areasForImprovement:string;recommendations:string
  }) {
    return request<ApiQualityProgrammeReview>(`/quality/programme-reviews/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  submitQualityProgrammeReview(id:string) {
    return request<ApiQualityProgrammeReview>(`/quality/programme-reviews/${encodeURIComponent(id)}/submit`,
      {method:'POST'})
  },
  decideQualityProgrammeReview(id:string,approved:boolean,decisionNote:string) {
    return request<ApiQualityProgrammeReview>(`/quality/programme-reviews/${encodeURIComponent(id)}/decision`,
      {method:'POST',body:JSON.stringify({approved,decisionNote})})
  },
  closeQualityProgrammeReview(id:string) {
    return request<ApiQualityProgrammeReview>(`/quality/programme-reviews/${encodeURIComponent(id)}/close`,
      {method:'POST'})
  },
  qualityReviewEvidence(id:string) {
    return request<ApiQualityEvidence[]>(`/quality/programme-reviews/${encodeURIComponent(id)}/evidence`)
  },
  addQualityReviewEvidence(id:string,payload:{title:string;description:string;evidenceReference:string}) {
    return request<ApiQualityEvidence>(`/quality/programme-reviews/${encodeURIComponent(id)}/evidence`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  qualityImprovementActions() {
    return request<ApiQualityImprovementAction[]>('/quality/improvement-actions')
  },
  createQualityImprovementAction(payload:{
    reviewId?:string|null;title:string;description:string;ownerStaffId:string;dueOn:string
    priority:ApiQualityActionPriority
  }) {
    return request<ApiQualityImprovementAction>('/quality/improvement-actions',
      {method:'POST',body:JSON.stringify(payload)})
  },
  updateQualityImprovementAction(id:string,payload:{
    title:string;description:string;ownerStaffId:string;dueOn:string;priority:ApiQualityActionPriority
  }) {
    return request<ApiQualityImprovementAction>(`/quality/improvement-actions/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  updateQualityActionProgress(id:string,status:'IN_PROGRESS'|'COMPLETED',progressNote:string) {
    return request<ApiQualityImprovementAction>(`/quality/improvement-actions/${encodeURIComponent(id)}/progress`,
      {method:'PATCH',body:JSON.stringify({status,progressNote})})
  },
  verifyQualityImprovementAction(id:string,approved:boolean,note:string) {
    return request<ApiQualityImprovementAction>(`/quality/improvement-actions/${encodeURIComponent(id)}/verification`,
      {method:'PATCH',body:JSON.stringify({approved,note})})
  },
  cancelQualityImprovementAction(id:string) {
    return request<ApiQualityImprovementAction>(`/quality/improvement-actions/${encodeURIComponent(id)}/cancel`,
      {method:'POST'})
  },
  studentQualitySurveys() {
    return request<ApiQualityStudentSurvey[]>('/quality/student/surveys')
  },
  submitStudentQualitySurvey(id:string,answers:Array<{questionId:string;answer:string}>) {
    return request<{surveyId:string;submittedAt:string}>(`/quality/student/surveys/${encodeURIComponent(id)}/responses`,
      {method:'POST',body:JSON.stringify({answers})})
  },
  graduationOverview() {
    return request<ApiGraduationOverview>('/graduation/overview')
  },
  graduationCandidates() {
    return request<ApiGraduationCandidate[]>('/graduation/candidates')
  },
  createGraduationCandidate(payload:{studentId:string;cohortYear:number}) {
    return request<ApiGraduationCandidate>('/graduation/candidates',{method:'POST',body:JSON.stringify(payload)})
  },
  updateGraduationAcademicClearance(id:string,payload:{status:ApiGraduationClearanceStatus;note?:string}) {
    return request<ApiGraduationCandidate>(`/graduation/candidates/${encodeURIComponent(id)}/academic-clearance`,
      {method:'PATCH',body:JSON.stringify(payload)})
  },
  assignGraduationCeremony(id:string,payload:{ceremonyId:string|null;seatNumber?:string|null}) {
    return request<ApiGraduationCandidate>(`/graduation/candidates/${encodeURIComponent(id)}/ceremony`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  graduateCandidate(id:string) {
    return request<ApiGraduationCandidate>(`/graduation/candidates/${encodeURIComponent(id)}/graduate`,{method:'POST'})
  },
  graduationCeremonies() {
    return request<ApiGraduationCeremony[]>('/graduation/ceremonies')
  },
  createGraduationCeremony(payload:{name:string;ceremonyDate:string;venue:string;notes?:string}) {
    return request<ApiGraduationCeremony>('/graduation/ceremonies',{method:'POST',body:JSON.stringify(payload)})
  },
  updateGraduationCeremony(id:string,payload:{
    name:string;ceremonyDate:string;venue:string;notes?:string;status:ApiGraduationCeremonyStatus
  }) {
    return request<ApiGraduationCeremony>(`/graduation/ceremonies/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  graduationAlumni() {
    return request<ApiGraduationAlumni[]>('/graduation/alumni')
  },
  createGraduationAlumni(payload:{studentId:string;graduatedOn:string;preferredEmail:string;preferredPhone?:string}) {
    return request<ApiGraduationAlumni>('/graduation/alumni',{method:'POST',body:JSON.stringify(payload)})
  },
  updateGraduationAlumni(id:string,payload:{
    preferredEmail:string;preferredPhone?:string;contactConsent:boolean;currentEmployer?:string
    occupation?:string;city?:string;linkedinUrl?:string;engagementNotes?:string
  }) {
    return request<ApiGraduationAlumni>(`/graduation/alumni/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  alumniEngagements(id:string) {
    return request<ApiAlumniEngagement[]>(`/graduation/alumni/${encodeURIComponent(id)}/engagements`)
  },
  createAlumniEngagement(id:string,payload:{
    type:ApiAlumniEngagementType;title:string;description:string;occurredOn:string
  }) {
    return request<ApiAlumniEngagement>(`/graduation/alumni/${encodeURIComponent(id)}/engagements`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  enterpriseGlAccounts() {
    return request<ApiEnterpriseGlAccount[]>('/enterprise/gl-accounts')
  },
  createEnterpriseGlAccount(payload:{
    accountCode:string;accountName:string;accountType:string;currency?:string;balance?:number
  }) {
    return request<ApiEnterpriseGlAccount>('/enterprise/gl-accounts',{method:'POST',body:JSON.stringify(payload)})
  },
  enterpriseFxRates() {
    return request<ApiEnterpriseFxRate[]>('/enterprise/fx-rates')
  },
  createEnterpriseFxRate(payload:{baseCurrency:string;quoteCurrency:string;rate:number;effectiveDate:string}) {
    return request<ApiEnterpriseFxRate>('/enterprise/fx-rates',{method:'POST',body:JSON.stringify(payload)})
  },
  enterpriseConvocations() {
    return request<ApiEnterpriseConvocation[]>('/enterprise/convocations')
  },
  createEnterpriseConvocation(payload:{title:string;ceremonyDate:string;venue:string;gownFee:number}) {
    return request<ApiEnterpriseConvocation>('/enterprise/convocations',{method:'POST',body:JSON.stringify(payload)})
  },
  enterpriseConvocationAttendees(eventId:string) {
    return request<ApiEnterpriseConvocationAttendee[]>(`/enterprise/convocations/${encodeURIComponent(eventId)}/attendees`)
  },
  allocateEnterpriseConvocationAttendee(eventId:string,payload:{
    candidateId:string;guestTickets:number;gownSize?:string;seatNumber:string;awardClassification:string
  }) {
    return request<ApiEnterpriseConvocationAttendee>(`/enterprise/convocations/${encodeURIComponent(eventId)}/attendees`,
      {method:'POST',body:JSON.stringify(payload)})
  },
  updateEnterpriseConvocationGown(attendeeId:string,status:'ISSUED'|'RETURNED') {
    return request<ApiEnterpriseConvocationAttendee>(`/enterprise/convocations/attendees/${encodeURIComponent(attendeeId)}/gown`,
      {method:'PUT',body:JSON.stringify({status})})
  },
  checkInEnterpriseConvocationAttendee(eventId:string,ticketCode:string) {
    return request<ApiEnterpriseConvocationAttendee>(`/enterprise/convocations/${encodeURIComponent(eventId)}/check-in`,
      {method:'POST',body:JSON.stringify({ticketCode})})
  },
  enterpriseExamScripts() {
    return request<ApiEnterpriseExamScript[]>('/enterprise/exam-scripts')
  },
  issueEnterpriseExamScript(payload:{academicPeriodId:string;courseUnitId:string;studentId:string}) {
    return request<ApiEnterpriseExamScript>('/enterprise/exam-scripts',{method:'POST',body:JSON.stringify(payload)})
  },
  markEnterpriseExamScript(id:string,mark:number) {
    return request<ApiEnterpriseExamScript>(`/enterprise/exam-scripts/${encodeURIComponent(id)}/mark`,
      {method:'PATCH',body:JSON.stringify({mark})})
  },
  enterpriseRegulatoryExports() {
    return request<ApiEnterpriseRegulatoryExport[]>('/enterprise/regulatory-exports')
  },
  createEnterpriseRegulatoryExport(payload:{
    exportType:string;academicYear:string;recordCount:number;summary:string
  }) {
    return request<ApiEnterpriseRegulatoryExport>('/enterprise/regulatory-exports',
      {method:'POST',body:JSON.stringify(payload)})
  },
  downloadEnterpriseRegulatoryExport(pack:ApiEnterpriseRegulatoryExportPack,filters:{
    academicYear?:string;academicPeriodId?:string;programmeId?:string;currency?:string
    intake?:string;from?:string;to?:string
  }) {
    const params=new URLSearchParams({pack})
    for(const [key,value] of Object.entries(filters)) if(value) params.set(key,value)
    return requestBlob(`/enterprise/regulatory-exports/download?${params}`)
  },
  enterpriseRegulatoryExportTemplates() {
    return request<ApiRegulatoryExportTemplate[]>('/enterprise/regulatory-export-templates')
  },
  createEnterpriseRegulatoryExportTemplate(payload:{name:string;packType:string;academicYear?:string;filtersJson?:string}) {
    return request<ApiRegulatoryExportTemplate>('/enterprise/regulatory-export-templates',{method:'POST',body:JSON.stringify(payload)})
  },
  deleteEnterpriseRegulatoryExportTemplate(id:string) {
    return request<void>(`/enterprise/regulatory-export-templates/${encodeURIComponent(id)}`,{method:'DELETE'})
  },
  createOperationalRecord(path: string, payload: {
    reference:string
    title:string
    subject:string
    context?:string
    status:ApiOperationalStatus
    amount?:number
  }) {
    return request<ApiOperationalRecord>(`${path}/records`, { method: 'POST', body: JSON.stringify(payload) })
  },
  changeOperationalStatus(id: string, status: ApiOperationalStatus) {
    return request<ApiOperationalRecord>(`/operations/${encodeURIComponent(id)}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status }),
    })
  },
  institutionalReport() {
    return request<ApiInstitutionReport>('/reports/institutional')
  },
  reportDashboardOptions() {
    return request<ApiReportDashboardOptions>('/reports/dashboard-options')
  },
  dashboardReport(academicPeriodId:string|null,currency:string) {
    const params = new URLSearchParams()
    if (academicPeriodId) params.set('academicPeriodId', academicPeriodId)
    if (currency) params.set('currency', currency)
    return request<ApiInstitutionReport>(`/reports/institutional?${params}`)
  },
  reportOptions() {
    return request<ApiReportOptions>('/reports/options')
  },
  reportData(type:ApiReportType, filters:ApiReportFilter) {
    const params = new URLSearchParams({ type })
    if (filters.academicPeriodId) params.set('academicPeriodId', filters.academicPeriodId)
    if (filters.programmeId) params.set('programmeId', filters.programmeId)
    if (filters.currency) params.set('currency', filters.currency)
    if (filters.intake) params.set('intake', filters.intake)
    if (filters.from) params.set('from', filters.from)
    if (filters.to) params.set('to', filters.to)
    return request<ApiReportData>(`/reports/data?${params}`)
  },
  reportDrilldown(
    type:ApiReportType,
    filters:ApiReportFilter,
    options?:{category?:string;query?:string;page?:number;size?:number},
  ) {
    const params = new URLSearchParams({
      type,
      page: String(options?.page ?? 0),
      size: String(options?.size ?? 25),
    })
    if (filters.academicPeriodId) params.set('academicPeriodId', filters.academicPeriodId)
    if (filters.programmeId) params.set('programmeId', filters.programmeId)
    if (filters.currency) params.set('currency', filters.currency)
    if (filters.intake) params.set('intake', filters.intake)
    if (filters.from) params.set('from', filters.from)
    if (filters.to) params.set('to', filters.to)
    if (options?.category) params.set('category', options.category)
    if (options?.query?.trim()) params.set('query', options.query.trim())
    return request<ApiPage<ApiReportDrilldownRecord>>(`/reports/drilldown?${params}`)
  },
  reportSchedules() {
    return request<ApiReportSchedule[]>('/reports/schedules')
  },
  createReportSchedule(payload:{
    reportType:ApiReportType;filters:ApiReportFilter;recipients:string[]
    frequency:ApiReportFrequency;format:ApiReportFormat;startsAt:string
  }) {
    return request<ApiReportSchedule>('/reports/schedules',{method:'POST',body:JSON.stringify(payload)})
  },
  runReportScheduleNow(id:string) {
    return request<ApiReportSchedule>(`/reports/schedules/${encodeURIComponent(id)}/run`,{method:'POST'})
  },
  resumeReportSchedule(id:string) {
    return request<ApiReportSchedule>(`/reports/schedules/${encodeURIComponent(id)}/resume`,{method:'POST'})
  },
  cancelReportSchedule(id:string) {
    return request<ApiReportSchedule>(`/reports/schedules/${encodeURIComponent(id)}`,{method:'DELETE'})
  },
  systemHealth() {
    return request<ApiSystemHealth>('/administration/system-status')
  },
  maintenanceWindows() {
    return request<ApiMaintenanceWindow[]>('/administration/maintenance-windows')
  },
  createMaintenanceWindow(payload:Pick<ApiMaintenanceWindow, 'title'|'message'|'startsAt'|'endsAt'|'published'>) {
    return request<ApiMaintenanceWindow>('/administration/maintenance-windows', {
      method:'POST',body:JSON.stringify(payload),
    })
  },
  cancelMaintenanceWindow(id:string, reason:string) {
    return request<ApiMaintenanceWindow>(`/administration/maintenance-windows/${encodeURIComponent(id)}/cancel`, {
      method:'POST',body:JSON.stringify({reason}),
    })
  },
  currentMaintenanceNotices() {
    return request<ApiMaintenanceNotice[]>('/maintenance/notices/current')
  },
  retentionPolicies() {
    return request<ApiRetentionPolicy[]>('/administration/retention/policies')
  },
  createRetentionPolicy(payload:{retentionDays:number;enabled:boolean;reason:string}) {
    return request<ApiRetentionPolicy>('/administration/retention/policies', {
      method:'POST',body:JSON.stringify(payload),
    })
  },
  updateRetentionPolicy(id:string,payload:{retentionDays:number;enabled:boolean;reason:string}) {
    return request<ApiRetentionPolicy>(`/administration/retention/policies/${encodeURIComponent(id)}`, {
      method:'PUT',body:JSON.stringify(payload),
    })
  },
  previewRetentionPolicy(id:string) {
    return request<ApiRetentionPreview>(`/administration/retention/policies/${encodeURIComponent(id)}/preview`)
  },
  retentionApprovals() {
    return request<ApiRetentionApproval[]>('/administration/retention/approval-requests')
  },
  requestRetentionApproval(id:string,reason:string) {
    return request<ApiRetentionApproval>(`/administration/retention/policies/${encodeURIComponent(id)}/approval-requests`, {
      method:'POST',body:JSON.stringify({reason}),
    })
  },
  decideRetentionApproval(id:string,approved:boolean,reason:string) {
    return request<ApiRetentionApproval>(`/administration/retention/approval-requests/${encodeURIComponent(id)}/decision`, {
      method:'POST',body:JSON.stringify({approved,reason}),
    })
  },
  configurationBaseline() {
    return request<ApiConfigurationBaseline>('/administration/configuration-baseline')
  },
  configurationBaselineRequests() {
    return request<ApiConfigurationBaselineRequest[]>('/administration/configuration-baseline/requests')
  },
  requestConfigurationBaseline(reason:string) {
    return request<ApiConfigurationBaselineRequest>('/administration/configuration-baseline/requests', {
      method:'POST',body:JSON.stringify({reason}),
    })
  },
  decideConfigurationBaseline(id:string,approved:boolean,reason:string) {
    return request<ApiConfigurationBaselineRequest>(`/administration/configuration-baseline/requests/${encodeURIComponent(id)}/decision`, {
      method:'POST',body:JSON.stringify({approved,reason}),
    })
  },
  securityAccounts(query = '', page = 0, size = 25, sort:'name'|'email'|'status'='name', direction:'asc'|'desc'='asc') {
    const params = pageParams(page, size)
    if (query.trim()) params.set('query', query.trim())
    params.set('sort', sort)
    params.set('direction', direction)
    return request<ApiPage<ApiSecurityAccount>>(`/administration/security/accounts?${params}`)
  },
  securityEvents(
    page = 0,
    size = 25,
    filters?: { from?: string; to?: string; eventType?: string; outcome?: string; accountQuery?: string },
    sort:'time'|'event'='time',
    direction:'asc'|'desc'='desc',
  ) {
    const params = pageParams(page, size)
    if (filters?.from) params.set('from', filters.from)
    if (filters?.to) params.set('to', filters.to)
    if (filters?.eventType) params.set('eventType', filters.eventType)
    if (filters?.outcome) params.set('outcome', filters.outcome)
    if (filters?.accountQuery?.trim()) params.set('accountQuery', filters.accountQuery.trim())
    params.set('sort', sort)
    params.set('direction', direction)
    return request<ApiPage<ApiSecurityEvent>>(`/administration/security/events?${params}`)
  },
  securitySessions(accountId:string) {
    return request<ApiUserSession[]>(`/administration/security/accounts/${encodeURIComponent(accountId)}/sessions`)
  },
  revokeSecuritySession(accountId:string, sessionId:string, reason:string) {
    return request<ApiUserSession>(`/administration/security/accounts/${encodeURIComponent(accountId)}/sessions/${encodeURIComponent(sessionId)}/revoke`, {
      method:'POST',body:JSON.stringify({reason}),
    })
  },
  revokeAllSecuritySessions(accountId:string, reason:string) {
    return request<{revokedCount:number}>(`/administration/security/accounts/${encodeURIComponent(accountId)}/sessions/revoke-all`, {
      method:'POST',body:JSON.stringify({reason}),
    })
  },
  mfaRecoveryRequests() {
    return request<ApiMfaRecoveryRequest[]>('/administration/security/mfa-recovery-requests')
  },
  requestMfaRecovery(accountId:string, reason:string) {
    return request<ApiMfaRecoveryRequest>(`/administration/security/accounts/${encodeURIComponent(accountId)}/mfa-recovery-requests`, {
      method:'POST',body:JSON.stringify({reason}),
    })
  },
  decideMfaRecoveryRequest(id:string, approved:boolean, reason:string) {
    return request<ApiMfaRecoveryRequest>(`/administration/security/mfa-recovery-requests/${encodeURIComponent(id)}/decision`, {
      method:'POST',body:JSON.stringify({approved,reason}),
    })
  },
  systemIntegrations() {
    return request<ApiSystemIntegration[]>('/administration/integrations')
  },
  probeSystemIntegration(id:string) {
    return request<ApiIntegrationProbe>(`/administration/integrations/${encodeURIComponent(id)}/probe`, { method:'POST' })
  },
  backgroundJobs() {
    return request<ApiBackgroundJob[]>('/administration/jobs')
  },
  cancelBackgroundJob(id:string) {
    return request<ApiBackgroundJob>(`/administration/jobs/${encodeURIComponent(id)}/cancel`, { method:'POST' })
  },
  retryBackgroundJob(id:string) {
    return request<ApiBackgroundJob>(`/administration/jobs/${encodeURIComponent(id)}/retry`, { method:'POST' })
  },
  auditFilters() {
    return request<ApiAuditFilterOptions>('/audit/filters')
  },
  auditEvents(query = '', page = 0, size = 25, filters:ApiAuditFilters = {}, sortKey = 'occurredAt', sortDirection = 'descending') {
    const params = pageParams(page, size)
    params.set('sort', sortKey)
    params.set('direction', sortDirection === 'ascending' ? 'asc' : 'desc')
    if (query.trim()) params.set('query', query.trim())
    if (filters.actor?.trim()) params.set('actor', filters.actor.trim())
    if (filters.action) params.set('action', filters.action)
    if (filters.resource) params.set('resource', filters.resource)
    if (filters.deviceType) params.set('deviceType', filters.deviceType)
    if (filters.browser) params.set('browser', filters.browser)
    if (filters.operatingSystem) params.set('operatingSystem', filters.operatingSystem)
    if (filters.from) params.set('from', filters.from)
    if (filters.to) params.set('to', filters.to)
    return request<ApiPage<ApiAuditEvent>>(`/audit?${params}`)
  },
  exportAuditLog(query = '', filters:ApiAuditFilters = {}) {
    const params = new URLSearchParams()
    if (query.trim()) params.set('query', query.trim())
    if (filters.actor?.trim()) params.set('actor', filters.actor.trim())
    if (filters.action) params.set('action', filters.action)
    if (filters.resource) params.set('resource', filters.resource)
    if (filters.deviceType) params.set('deviceType', filters.deviceType)
    if (filters.browser) params.set('browser', filters.browser)
    if (filters.operatingSystem) params.set('operatingSystem', filters.operatingSystem)
    if (filters.from) params.set('from', filters.from)
    if (filters.to) params.set('to', filters.to)
    return requestBlob(`/audit/export${params.size ? `?${params}` : ''}`)
  },
  notifications() {
    return request<ApiNotification[]>('/notifications')
  },
  createNotification(payload:{
    templateId?:string;recipient?:string;phone?:string;channels:Array<'EMAIL'|'SMS'|'PUSH'>
    variables?:Record<string,string>;scheduledAt?:string;subject?:string;body?:string
  }) {
    return request<ApiNotification>('/notifications',{method:'POST',body:JSON.stringify(payload)})
  },
  retryNotification(id:string) {
    return request<ApiNotification>(`/notifications/${encodeURIComponent(id)}/retry`,{method:'POST'})
  },
  notificationTemplates() {
    return request<ApiNotificationTemplate[]>('/notifications/templates')
  },
  createNotificationTemplate(payload:Omit<ApiNotificationTemplate,'id'|'active'|'version'|'createdAt'|'updatedAt'>) {
    return request<ApiNotificationTemplate>('/notifications/templates',{method:'POST',body:JSON.stringify(payload)})
  },
  updateNotificationTemplate(id:string,payload:Omit<ApiNotificationTemplate,'id'|'active'|'version'|'createdAt'|'updatedAt'>) {
    return request<ApiNotificationTemplate>(`/notifications/templates/${encodeURIComponent(id)}`,{method:'PUT',body:JSON.stringify(payload)})
  },
  setNotificationTemplateActive(id:string,active:boolean) {
    return request<ApiNotificationTemplate>(`/notifications/templates/${encodeURIComponent(id)}/active?active=${active}`,{method:'PATCH'})
  },
  notificationSchedules() {
    return request<ApiNotificationSchedule[]>('/notifications/schedules')
  },
  createNotificationSchedule(payload:{
    templateId:string;recipient?:string;phone?:string;emailEnabled:boolean;smsEnabled:boolean
    variables:Record<string,string>;startsAt:string;frequency:ApiNotificationSchedule['frequency'];endsAt?:string
  }) {
    return request<ApiNotificationSchedule>('/notifications/schedules',{method:'POST',body:JSON.stringify(payload)})
  },
  cancelNotificationSchedule(id:string) {
    return request<ApiNotificationSchedule>(`/notifications/schedules/${encodeURIComponent(id)}`,{method:'DELETE'})
  },
  notificationDeliveryHistory(id:string) {
    return request<ApiNotificationDeliveryHistory>(`/notifications/${encodeURIComponent(id)}/history`)
  },
  communicationCampaignAudiences() {
    return request<{options:ApiCommunicationAudienceOption[]}>('/communications/campaigns/audiences')
  },
  communicationCampaigns() {
    return request<ApiCommunicationCampaign[]>('/communications/campaigns')
  },
  createCommunicationCampaign(payload:{
    name:string;templateId:string;audienceType:ApiCommunicationAudienceType
    audienceRole?:string|null;variables:Record<string,string>
  }) {
    return request<ApiCommunicationCampaign>('/communications/campaigns',{method:'POST',body:JSON.stringify(payload)})
  },
  updateCommunicationCampaign(id:string,payload:{
    name:string;templateId:string;audienceType:ApiCommunicationAudienceType
    audienceRole?:string|null;variables:Record<string,string>
  }) {
    return request<ApiCommunicationCampaign>(`/communications/campaigns/${encodeURIComponent(id)}`,
      {method:'PUT',body:JSON.stringify(payload)})
  },
  submitCommunicationCampaign(id:string) {
    return request<ApiCommunicationCampaign>(`/communications/campaigns/${encodeURIComponent(id)}/submit`,{method:'POST'})
  },
  decideCommunicationCampaign(id:string,approved:boolean,note:string) {
    return request<ApiCommunicationCampaign>(`/communications/campaigns/${encodeURIComponent(id)}/decision`,
      {method:'POST',body:JSON.stringify({approved,note})})
  },
  dispatchCommunicationCampaign(id:string) {
    return request<ApiCommunicationCampaign>(`/communications/campaigns/${encodeURIComponent(id)}/dispatch`,{method:'POST'})
  },
  scheduleCommunicationCampaign(id:string,scheduledAt:string) {
    return request<ApiCommunicationCampaign>(`/communications/campaigns/${encodeURIComponent(id)}/schedule`,
      {method:'POST',body:JSON.stringify({scheduledAt})})
  },
  cancelCommunicationCampaign(id:string) {
    return request<ApiCommunicationCampaign>(`/communications/campaigns/${encodeURIComponent(id)}/cancel`,{method:'PATCH'})
  },
  myNotifications() {
    return request<ApiNotification[]>('/notifications/me')
  },
  myUnreadNotificationCount() {
    return request<number>('/notifications/me/unread-count')
  },
  setNotificationRead(id:string,read:boolean) {
    return request<ApiNotification>(`/notifications/me/${encodeURIComponent(id)}/read?read=${read}`,{method:'PATCH'})
  },
  notificationPreferences() {
    return request<ApiNotificationPreferences>('/notifications/me/preferences')
  },
  updateNotificationPreferences(payload:{
    emailEnabled?:boolean;smsEnabled?:boolean
    categories?:Array<{category:ApiNotification['category'];emailEnabled:boolean;smsEnabled:boolean}>
  }) {
    return request<ApiNotificationPreferences>('/notifications/me/preferences',{method:'PUT',body:JSON.stringify(payload)})
  },
  myNotificationPreferences() {
    return request<ApiNotificationPreferences>('/students/me/notification-preferences')
  },
  updateMyNotificationPreferences(payload:{emailEnabled:boolean}) {
    return request<ApiNotificationPreferences>('/students/me/notification-preferences',
      {method:'PUT',body:JSON.stringify(payload)})
  },
  librarySummary() {
    return request<ApiLibrarySummary>('/library/summary')
  },
  libraryPolicy() {
    return request<ApiLibraryPolicy>('/library/policy')
  },
  updateLibraryPolicy(payload: Omit<ApiLibraryPolicy, 'currency' | 'updatedAt'>) {
    return request<ApiLibraryPolicy>('/library/policy', { method:'PUT', body:JSON.stringify(payload) })
  },
  libraryCatalogue(query = '', page = 0, size = 25) {
    const params = pageParams(page, size, 'title,asc')
    if (query.trim()) params.set('query', query.trim())
    return request<ApiPage<ApiLibraryCatalogue>>(`/library/catalogue?${params}`)
  },
  createLibraryTitle(payload: { title: string; author: string; isbn?: string; publisher?: string; subject?: string; publicationYear?: number }) {
    return request<ApiLibraryCatalogue>('/library/catalogue', { method: 'POST', body: JSON.stringify(payload) })
  },
  libraryCopies(catalogueId: string, page = 0, size = 50) {
    return request<ApiPage<ApiLibraryCopy>>(`/library/catalogue/${encodeURIComponent(catalogueId)}/copies?${pageParams(page, size)}`)
  },
  addLibraryCopy(catalogueId: string, payload: { barcode: string; location: string }) {
    return request<ApiLibraryCopy>(`/library/catalogue/${encodeURIComponent(catalogueId)}/copies`, { method: 'POST', body: JSON.stringify(payload) })
  },
  checkLibraryDuplicateBarcodes(barcodes: string[]) {
    return request<{ existingBarcodes: string[] }>('/library/copies/duplicate-check', {
      method: 'POST',
      body: JSON.stringify({ barcodes }),
    })
  },
  changeLibraryCopyStatus(id: string, status: ApiLibraryCopy['status']) {
    return request<ApiLibraryCopy>(`/library/copies/${encodeURIComponent(id)}/status`, { method: 'PATCH', body: JSON.stringify({ status }) })
  },
  libraryLoans(page = 0, size = 25, overdue = false) {
    const params = pageParams(page, size, 'dueOn,asc')
    if (overdue) params.set('overdue', 'true')
    return request<ApiPage<ApiLibraryLoan>>(`/library/loans?${params}`)
  },
  checkoutLibraryCopy(payload: { barcode: string; studentNumber: string }) {
    return request<ApiLibraryLoan>('/library/loans', { method: 'POST', body: JSON.stringify(payload) })
  },
  returnLibraryLoan(id: string) {
    return request<ApiLibraryLoan>(`/library/loans/${encodeURIComponent(id)}/return`, { method: 'POST' })
  },
  renewLibraryLoan(id: string) {
    return request<ApiLibraryLoan>(`/library/loans/${encodeURIComponent(id)}/renew`, { method: 'POST' })
  },
  libraryClearances(page = 0, size = 50) {
    return request<ApiPage<ApiLibraryClearance>>(`/library/clearances?${pageParams(page, size, 'checkedAt,desc')}`)
  },
  checkLibraryClearance(studentNumber: string) {
    return request<ApiLibraryClearance>('/library/clearances', { method: 'POST', body: JSON.stringify({ studentNumber }) })
  },
  documentTemplates(page = 0, size = 100) {
    return request<ApiPage<ApiDocumentTemplate>>(`/documents/templates?${pageParams(page, size, 'templateKey,asc')}`)
  },
  requestableDocumentTemplates() {
    return request<ApiRequestableDocumentTemplate[]>('/students/me/document-templates')
  },
  myOfficialDocumentRequests(page = 0, size = 25) {
    return request<ApiPage<ApiOfficialDocumentRequest>>(
      `/students/me/document-requests?${pageParams(page, size, 'requestedAt,desc')}`)
  },
  requestOfficialDocument(templateId: string, note?: string) {
    return request<ApiOfficialDocumentRequest>('/students/me/document-requests', {
      method: 'POST',
      body: JSON.stringify({ templateId, note }),
    })
  },
  officialDocumentRequests(status?: ApiOfficialDocumentRequest['status'], page = 0, size = 25) {
    const params = pageParams(page, size, 'requestedAt,asc')
    if (status) params.set('status', status)
    return request<ApiPage<ApiOfficialDocumentRequest>>(`/documents/requests?${params}`)
  },
  decideOfficialDocumentRequest(id: string, approved: boolean, note?: string) {
    return request<ApiOfficialDocumentRequest>(`/documents/requests/${encodeURIComponent(id)}/decision`, {
      method: 'POST',
      body: JSON.stringify({ approved, note }),
    })
  },
  uploadDocumentBrandingAsset(file: File) {
    const form = new FormData()
    form.set('file', file)
    return request<{ id: string; contentType: string; sha256Hash: string; fileSize: number; uploadedAt: string }>(
      '/documents/branding-assets', { method: 'POST', body: form })
  },
  documentBrandingAssetFile(id: string) {
    return requestBlob(`/documents/branding-assets/${encodeURIComponent(id)}/file`)
  },
  createDocumentTemplate(payload: ApiDocumentTemplatePayload) {
    return request<ApiDocumentTemplate>('/documents/templates', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateDocumentTemplate(id: string, payload: ApiDocumentTemplatePayload) {
    return request<ApiDocumentTemplate>(`/documents/templates/${encodeURIComponent(id)}`, { method: 'PUT', body: JSON.stringify(payload) })
  },
  submitDocumentTemplate(id: string) {
    return request<{ id: string; status: ApiDocumentTemplate['status'] }>(`/documents/templates/${encodeURIComponent(id)}/submit`, { method: 'POST' })
  },
  approveDocumentTemplate(id: string, note?: string) {
    return request<{ id: string; status: ApiDocumentTemplate['status'] }>(
      `/documents/templates/${encodeURIComponent(id)}/approve`, { method: 'POST', body: JSON.stringify({ note }) })
  },
  requestDocumentTemplateChanges(id: string, note: string) {
    return request<{ id: string; status: ApiDocumentTemplate['status'] }>(
      `/documents/templates/${encodeURIComponent(id)}/request-changes`, { method: 'POST', body: JSON.stringify({ note }) })
  },
  issueDocument(templateId: string, studentNumber: string) {
    return request<ApiIssuedDocument>('/documents/issued', { method: 'POST', body: JSON.stringify({ templateId, studentNumber }) })
  },
  issuedDocuments(page = 0, size = 50) {
    return request<ApiPage<ApiIssuedDocument>>(`/documents/issued?${pageParams(page, size, 'issuedAt,desc')}`)
  },
  verifyIssuedDocument(id: string) {
    return request<ApiDocumentVerification>(`/documents/issued/${encodeURIComponent(id)}/verify`)
  },
  revokeIssuedDocument(id: string, reason: string) {
    return request<ApiIssuedDocument>(`/documents/issued/${encodeURIComponent(id)}/revoke`, {
      method: 'POST', body: JSON.stringify({ reason }),
    })
  },
  reissueDocument(id: string, reason: string, templateId?: string) {
    return request<ApiIssuedDocument>(`/documents/issued/${encodeURIComponent(id)}/reissue`, {
      method: 'POST', body: JSON.stringify({ reason, templateId }),
    })
  },
  libraryReservations(page = 0, size = 25, status?: ApiLibraryReservation['status']) {
    const query = pageParams(page, size, 'requestedAt,desc')
    return request<ApiPage<ApiLibraryReservation>>(`/library/reservations?${query}${status ? `&status=${encodeURIComponent(status)}` : ''}`)
  },
  reserveLibraryCopy(catalogueItemId: string, studentNumber: string) {
    return request<ApiLibraryReservation>('/library/reservations', {
      method:'POST',
      body:JSON.stringify({catalogueItemId, studentNumber}),
    })
  },
  cancelLibraryReservation(id: string) {
    return request<ApiLibraryReservation>(`/library/reservations/${encodeURIComponent(id)}/cancel`, {method:'POST'})
  },
  libraryRepositoryItems() {
    return request<ApiRepositoryItem[]>('/library/repository')
  },
  checkoutDigitalLoan(itemId: string, borrowerLabel?: string) {
    return request<ApiDigitalLoan>(`/library/repository/${encodeURIComponent(itemId)}/loans`, {
      method: 'POST', body: JSON.stringify(borrowerLabel ? { borrowerLabel } : {}),
    })
  },
  digitalLoans() {
    return request<ApiDigitalLoan[]>('/library/digital-loans')
  },
  returnDigitalLoan(id: string) {
    return request<ApiDigitalLoan>(`/library/digital-loans/${encodeURIComponent(id)}/return`, { method: 'POST' })
  },
  async downloadIssuedDocument(id: string) {
    const headers = new Headers({ 'X-Institution-Code': institutionCode })
    const path = `/documents/issued/${encodeURIComponent(id)}/file`
    const response = await fetchApi(path, { headers })
    if (!response.ok) throw await responseError(response, path)
    return response.blob()
  },
  downloadMyIssuedDocument(id: string) {
    return requestBlob(`/students/me/issued-documents/${encodeURIComponent(id)}/file`)
  },
  verifyMyIssuedDocument(id: string) {
    return request<ApiDocumentVerification>(`/students/me/issued-documents/${encodeURIComponent(id)}/verify`)
  },
  governanceScope() {
    return request<ApiGovernanceScope>('/governance/scope')
  },
  deanDashboard(unitId?: string, filters?: { academicPeriodId?: string; departmentId?: string; programmeId?: string; academicLevel?: string }) {
    const params = new URLSearchParams()
    if (unitId) params.set('unitId', unitId)
    if (filters?.academicPeriodId) params.set('academicPeriodId', filters.academicPeriodId)
    if (filters?.departmentId) params.set('departmentId', filters.departmentId)
    if (filters?.programmeId) params.set('programmeId', filters.programmeId)
    if (filters?.academicLevel) params.set('academicLevel', filters.academicLevel)
    const q = params.toString()
    return request<ApiDeanDashboard>(`/governance/dean-dashboard${q ? `?${q}` : ''}`)
  },
  hodDashboard(unitId?: string, filters?: { academicPeriodId?: string; programmeId?: string; academicLevel?: string }) {
    const params = new URLSearchParams()
    if (unitId) params.set('unitId', unitId)
    if (filters?.academicPeriodId) params.set('academicPeriodId', filters.academicPeriodId)
    if (filters?.programmeId) params.set('programmeId', filters.programmeId)
    if (filters?.academicLevel) params.set('academicLevel', filters.academicLevel)
    const q = params.toString()
    return request<ApiHodDashboard>(`/governance/hod-dashboard${q ? `?${q}` : ''}`)
  },
  deanOfStudentsDashboard(campusId?: string) {
    const q = campusId ? `?campusId=${encodeURIComponent(campusId)}` : ''
    return request<ApiDeanOfStudentsDashboard>(`/governance/dean-students-dashboard${q}`)
  },
  governanceReportingLines() {
    return request<ApiReportingRelationship[]>('/governance/reporting-lines')
  },
  createGovernanceReportingLine(payload: {
    subordinateAccountId: string; supervisorAccountId: string; academicUnitId?: string
    relationshipType: string; startsOn: string; endsOn?: string; notes?: string
  }) {
    return request<ApiReportingRelationship>('/governance/reporting-lines', { method: 'POST', body: JSON.stringify(payload) })
  },
  governanceDelegations() {
    return request<ApiAuthorityDelegation[]>('/governance/delegations')
  },
  createGovernanceDelegation(payload: {
    delegateAccountId: string; academicUnitId?: string; scopeType: string
    permissions: string[]; reason: string; startsOn: string; endsOn: string
  }) {
    return request<ApiAuthorityDelegation>('/governance/delegations', { method: 'POST', body: JSON.stringify(payload) })
  },
  revokeGovernanceDelegation(id: string) {
    return request<ApiAuthorityDelegation>(`/governance/delegations/${encodeURIComponent(id)}/revoke`, { method: 'POST' })
  },
  approvalWorkflows() {
    return request<ApiApprovalWorkflow[]>('/governance/approvals/workflows')
  },
  createApprovalWorkflow(payload: {
    code: string; name: string; moduleKey: string; scopeLevel: string; academicUnitId?: string; sequential: boolean
    steps: Array<{ stepOrder: number; stepName: string; approverRole: string; requiredPermission?: string; allowReturn: boolean; allowDelegate: boolean; slaHours?: number }>
  }) {
    return request<ApiApprovalWorkflow>('/governance/approvals/workflows', { method: 'POST', body: JSON.stringify(payload) })
  },
  reviseApprovalWorkflow(id: string, payload: {
    name: string; sequential: boolean
    steps: Array<{ stepOrder: number; stepName: string; approverRole: string; requiredPermission?: string; allowReturn: boolean; allowDelegate: boolean; slaHours?: number }>
  }) {
    return request<ApiApprovalWorkflow>(`/governance/approvals/workflows/${id}`, { method: 'PUT', body: JSON.stringify(payload) })
  },
  approvalInstances(status?: string) {
    const q = status ? `?status=${encodeURIComponent(status)}` : ''
    return request<ApiApprovalInstance[]>(`/governance/approvals/instances${q}`)
  },
  submitApprovalInstance(payload: {
    workflowCode: string; entityType: string; entityId: string; academicUnitId?: string; title: string; summary?: string
  }) {
    return request<ApiApprovalInstance>('/governance/approvals/instances', { method: 'POST', body: JSON.stringify(payload) })
  },
  decideApprovalInstance(id: string, decision: 'APPROVE' | 'REJECT' | 'RETURN', comment: string) {
    return request<ApiApprovalInstance>(`/governance/approvals/instances/${encodeURIComponent(id)}/decision`, {
      method: 'POST', body: JSON.stringify({ decision, comment }),
    })
  },
  approvalAttachments(id: string) {
    return request<ApiApprovalAttachment[]>(`/governance/approvals/instances/${encodeURIComponent(id)}/attachments`)
  },
  uploadApprovalAttachment(id: string, file: File) {
    const form = new FormData()
    form.append('file', file)
    return request<ApiApprovalAttachment>(`/governance/approvals/instances/${encodeURIComponent(id)}/attachments`, {
      method: 'POST', body: form,
    })
  },
  downloadApprovalAttachment(instanceId: string, attachmentId: string) {
    return requestBlob(`/governance/approvals/instances/${encodeURIComponent(instanceId)}/attachments/${encodeURIComponent(attachmentId)}/file`)
  },
  courseCoverage(unitId?: string) {
    const q = unitId ? `?unitId=${encodeURIComponent(unitId)}` : ''
    return request<ApiCourseCoverageRecord[]>(`/governance/course-coverage${q}`)
  },
  createCourseCoverage(payload: {
    offeringId: string; academicUnitId?: string; lecturerAccountId?: string
    topicTitle: string; plannedDate: string; notes?: string
  }) {
    return request<ApiCourseCoverageRecord>('/governance/course-coverage', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateCourseCoverage(id: string, payload: { status: string; actualDate?: string; delayReason?: string; notes?: string }) {
    return request<ApiCourseCoverageRecord>(`/governance/course-coverage/${encodeURIComponent(id)}`, {
      method: 'PATCH', body: JSON.stringify(payload),
    })
  },
  governanceMeetings(unitId?: string) {
    const q = unitId ? `?unitId=${encodeURIComponent(unitId)}` : ''
    return request<ApiGovernanceMeeting[]>(`/governance/meetings${q}`)
  },
  createGovernanceMeeting(payload: {
    academicUnitId: string; scopeLevel: string; title: string; scheduledAt: string; location?: string; agenda?: string
  }) {
    return request<ApiGovernanceMeeting>('/governance/meetings', { method: 'POST', body: JSON.stringify(payload) })
  },
  recordGovernanceMinutes(id: string, payload: { minutes: string; attendanceSummary?: string; status: string }) {
    return request<ApiGovernanceMeeting>(`/governance/meetings/${encodeURIComponent(id)}/minutes`, {
      method: 'PATCH', body: JSON.stringify(payload),
    })
  },
  addGovernanceResolution(meetingId: string, payload: {
    resolutionNumber: string; title: string; description?: string; assignedToAccountId?: string; dueOn?: string
  }) {
    return request<ApiGovernanceResolution>(`/governance/meetings/${encodeURIComponent(meetingId)}/resolutions`, {
      method: 'POST', body: JSON.stringify(payload),
    })
  },
  updateGovernanceResolutionStatus(id: string, status: string) {
    return request<ApiGovernanceResolution>(`/governance/resolutions/${encodeURIComponent(id)}/status?status=${encodeURIComponent(status)}`, {
      method: 'PATCH',
    })
  },
  academicWorkPlans() {
    return request<ApiAcademicWorkPlan[]>('/governance/work-plans')
  },
  createAcademicWorkPlan(payload: { academicUnitId: string; academicPeriodId?: string; planType: string; title: string; objectives: string }) {
    return request<ApiAcademicWorkPlan>('/governance/work-plans', { method: 'POST', body: JSON.stringify(payload) })
  },
  programmeAccreditations() {
    return request<ApiProgrammeAccreditation[]>('/governance/accreditations')
  },
  createProgrammeAccreditation(payload: {
    programmeId: string; academicUnitId?: string; accreditingBody: string; referenceNumber?: string
    status: string; accreditedOn?: string; expiresOn?: string; nextReviewOn?: string; notes?: string
  }) {
    return request<ApiProgrammeAccreditation>('/governance/accreditations', { method: 'POST', body: JSON.stringify(payload) })
  },
  staffDevelopmentRecords() {
    return request<ApiStaffDevelopmentRecord[]>('/governance/staff-development')
  },
  createStaffDevelopmentRecord(payload: {
    accountId: string; academicUnitId?: string; recordType: string; title: string
    providerOrInstitution?: string; status: string; startsOn?: string; completedOn?: string; notes?: string
  }) {
    return request<ApiStaffDevelopmentRecord>('/governance/staff-development', { method: 'POST', body: JSON.stringify(payload) })
  },
  unitResourceRequests() {
    return request<ApiUnitResourceRequest[]>('/governance/resource-requests')
  },
  createUnitResourceRequest(payload: {
    academicUnitId: string; requestType: string; title: string; justification: string
    estimatedAmount?: number; currency?: string; priority: string
  }) {
    return request<ApiUnitResourceRequest>('/governance/resource-requests', { method: 'POST', body: JSON.stringify(payload) })
  },
  transitionUnitResourceRequest(id: string, status: string) {
    return request<ApiUnitResourceRequest>(`/governance/resource-requests/${encodeURIComponent(id)}/status?status=${encodeURIComponent(status)}`, {
      method: 'PATCH',
    })
  },
  academicRisks() {
    return request<ApiAcademicRisk[]>('/governance/risks')
  },
  createAcademicRisk(payload: {
    academicUnitId: string; title: string; category: string; severity: string
    mitigationPlan: string; ownerAccountId?: string; identifiedOn: string
  }) {
    return request<ApiAcademicRisk>('/governance/risks', { method: 'POST', body: JSON.stringify(payload) })
  },
  notifyDelayedCourseCoverage() {
    return request<{ flaggedCount: number }>('/governance/course-coverage/notify-delayed', { method: 'POST' })
  },
  academicPartnerships() {
    return request<ApiAcademicPartnership[]>('/governance/partnerships')
  },
  createAcademicPartnership(payload: {
    academicUnitId: string; partnerName: string; partnershipType: string; scopeSummary: string; startsOn: string; endsOn?: string
  }) {
    return request<ApiAcademicPartnership>('/governance/partnerships', { method: 'POST', body: JSON.stringify(payload) })
  },
  researchPublications() {
    return request<ApiResearchPublication[]>('/governance/publications')
  },
  createResearchPublication(payload: {
    academicUnitId: string; leadAccountId: string; title: string; publicationVenue: string; publicationYear: number; doiOrIsbn?: string
  }) {
    return request<ApiResearchPublication>('/governance/publications', { method: 'POST', body: JSON.stringify(payload) })
  },
  researchFundingRequests() {
    return request<ApiResearchFundingRequest[]>('/governance/research-funding')
  },
  createResearchFundingRequest(payload: {
    academicUnitId: string; projectTitle: string; funderName: string; requestedAmount: number; currency: string; submittedOn: string
  }) {
    return request<ApiResearchFundingRequest>('/governance/research-funding', { method: 'POST', body: JSON.stringify(payload) })
  },
  academicAdvisingCases() {
    return request<ApiAcademicAdvisingCase[]>('/governance/advising-cases')
  },
  createAcademicAdvisingCase(payload: {
    studentId: string; academicUnitId: string; advisorAccountId?: string; caseType: string; summary: string; recommendation?: string
  }) {
    return request<ApiAcademicAdvisingCase>('/governance/advising-cases', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateAcademicAdvisingCaseStatus(id: string, status: string, recommendation?: string) {
    const params = new URLSearchParams({ status })
    if (recommendation) params.set('recommendation', recommendation)
    return request<ApiAcademicAdvisingCase>(`/governance/advising-cases/${encodeURIComponent(id)}/status?${params}`, { method: 'PATCH' })
  },
  projectDefences() {
    return request<ApiProjectDefenceSchedule[]>('/governance/project-defences')
  },
  createProjectDefence(payload: {
    researchProjectId: string; academicUnitId: string; scheduledAt: string; venue: string; panelChair?: string
  }) {
    return request<ApiProjectDefenceSchedule>('/governance/project-defences', { method: 'POST', body: JSON.stringify(payload) })
  },
  submitCourseResult(id: string) {
    return request<ApiCourseResult>(`/examinations/results/${encodeURIComponent(id)}/submit`, { method: 'POST' })
  },
  hodVerifyCourseResult(id: string, note: string) {
    return request<ApiCourseResult>(`/examinations/results/${encodeURIComponent(id)}/hod-verify`, {
      method: 'POST', body: JSON.stringify({ note }),
    })
  },
  returnCourseResultForCorrection(id: string, note: string) {
    return request<ApiCourseResult>(`/examinations/results/${encodeURIComponent(id)}/return`, {
      method: 'POST', body: JSON.stringify({ note }),
    })
  },
  deanReviewCourseResult(id: string, note: string) {
    return request<ApiCourseResult>(`/examinations/results/${encodeURIComponent(id)}/dean-review`, {
      method: 'POST', body: JSON.stringify({ note }),
    })
  },
  clearancePolicies() {
    return request<ApiClearancePolicy[]>('/lifecycle/policies')
  },
  saveClearancePolicy(payload: {
    activityType: string; minPaymentPercent: number; allowApprovedPaymentPlan: boolean
    requireNoFinancialHold: boolean; minAttendancePercent?: number; active: boolean
  }) {
    return request<ApiClearancePolicy>('/lifecycle/policies', { method: 'POST', body: JSON.stringify(payload) })
  },
  financialHolds() {
    return request<ApiFinancialHold[]>('/lifecycle/holds')
  },
  placeFinancialHold(payload: { studentId: string; reason: string }) {
    return request<ApiFinancialHold>('/lifecycle/holds', { method: 'POST', body: JSON.stringify(payload) })
  },
  releaseFinancialHold(id: string, releaseNote: string) {
    return request<ApiFinancialHold>(`/lifecycle/holds/${encodeURIComponent(id)}/release`, {
      method: 'POST', body: JSON.stringify({ releaseNote }),
    })
  },
  studentPaymentPlans() {
    return request<ApiStudentPaymentPlan[]>('/lifecycle/payment-plans')
  },
  createStudentPaymentPlan(payload: {
    studentId: string; academicPeriodId: string; agreedAmount: number; currency: string
    instalmentsCount: number; nextDueOn: string; notes?: string
  }) {
    return request<ApiStudentPaymentPlan>('/lifecycle/payment-plans', { method: 'POST', body: JSON.stringify(payload) })
  },
  financialClearances() {
    return request<ApiFinancialClearance[]>('/lifecycle/clearances')
  },
  evaluateFinancialClearance(studentId: string, academicPeriodId: string | undefined, activityType: string) {
    const params = new URLSearchParams({ studentId, activityType })
    if (academicPeriodId) params.set('academicPeriodId', academicPeriodId)
    return request<ApiFinancialClearance>(`/lifecycle/clearances/evaluate?${params}`, { method: 'POST' })
  },
  semesterRegistrations() {
    return request<ApiSemesterRegistration[]>('/lifecycle/semester-registrations')
  },
  registerSemester(payload: { studentId: string; academicPeriodId: string }) {
    return request<ApiSemesterRegistration>('/lifecycle/semester-registrations', { method: 'POST', body: JSON.stringify(payload) })
  },
  examSessions() {
    return request<ApiExamSession[]>('/lifecycle/exam-sessions')
  },
  createExamSession(payload: { academicPeriodId: string; code: string; title: string; startsOn: string; endsOn: string }) {
    return request<ApiExamSession>('/lifecycle/exam-sessions', { method: 'POST', body: JSON.stringify(payload) })
  },
  examPermits(sessionId?: string) {
    const q = sessionId ? `?sessionId=${encodeURIComponent(sessionId)}` : ''
    return request<ApiExamPermit[]>(`/lifecycle/exam-permits${q}`)
  },
  generateExamPermit(payload: { sessionId: string; studentId: string }) {
    return request<ApiExamPermit>('/lifecycle/exam-permits', { method: 'POST', body: JSON.stringify(payload) })
  },
  revokeExamPermit(id: string, reason: string) {
    return request<ApiExamPermit>(`/lifecycle/exam-permits/${encodeURIComponent(id)}/revoke`, {
      method: 'POST', body: JSON.stringify({ reason }),
    })
  },
  verifyExamPermit(code: string) {
    return request<ApiPermitVerification>(`/lifecycle/exam-permits/verify?code=${encodeURIComponent(code)}`)
  },
  myLifecycleSummary() {
    return request<ApiStudentLifecycleSummary>('/lifecycle/me/summary')
  },
  feeCategories() {
    return request<ApiFeeCategory[]>('/lifecycle/fee-categories')
  },
  createFeeCategory(payload: { code: string; name: string; description?: string; compulsory: boolean; recurring: boolean }) {
    return request<ApiFeeCategory>('/lifecycle/fee-categories', { method: 'POST', body: JSON.stringify(payload) })
  },
  feeAssessments() {
    return request<ApiFeeAssessment[]>('/lifecycle/fee-assessments')
  },
  generateFeeAssessment(payload: { studentId: string; academicPeriodId: string }) {
    return request<ApiFeeAssessment>('/lifecycle/fee-assessments/generate', { method: 'POST', body: JSON.stringify(payload) })
  },
  paymentPlanInstalments(planId: string) {
    return request<ApiPaymentPlanInstalment[]>(`/lifecycle/payment-plans/${encodeURIComponent(planId)}/instalments`)
  },
  markInstalmentPaid(instalmentId: string, payload: {
    paymentReference: string; idempotencyKey: string; amount: number; paymentMethod: string
  }) {
    return request<ApiPaymentPlanInstalment>(`/lifecycle/payment-plans/instalments/${encodeURIComponent(instalmentId)}/mark-paid`, {
      method: 'POST', body: JSON.stringify(payload),
    })
  },
  enrolmentVerifications() {
    return request<ApiEnrolmentVerification[]>('/lifecycle/enrolment-verifications')
  },
  saveEnrolmentVerification(payload: {
    studentId: string; identityVerified: boolean; documentsVerified: boolean
    offerConditionsSatisfied: boolean; notes?: string
  }) {
    return request<ApiEnrolmentVerification>('/lifecycle/enrolment-verifications', { method: 'POST', body: JSON.stringify(payload) })
  },
  application(id: string) {
    return request<ApiApplication>(`/admissions/applications/${encodeURIComponent(id)}`)
  },
  proofOfEnrolments() {
    return request<ApiProofOfEnrolment[]>('/lifecycle/proof-of-enrolment')
  },
  generateProofOfEnrolment(studentId: string) {
    return request<ApiProofOfEnrolment>('/lifecycle/proof-of-enrolment', { method: 'POST', body: JSON.stringify({ studentId }) })
  },
  revokeProofOfEnrolment(id: string, reason: string) {
    return request<ApiProofOfEnrolment>(`/lifecycle/proof-of-enrolment/${encodeURIComponent(id)}/revoke`, {
      method: 'POST', body: JSON.stringify({ reason }),
    })
  },
  registrationRequirements() {
    return request<ApiRegistrationRequirement[]>('/lifecycle/registration-requirements')
  },
  saveRegistrationRequirement(payload: {
    academicPeriodId: string; requireActiveStudent: boolean; requireEnrolmentVerified: boolean
    requireFinancialClearance: boolean; lateRegistrationAllowed: boolean; registrationDeadline?: string
  }) {
    return request<ApiRegistrationRequirement>('/lifecycle/registration-requirements', { method: 'POST', body: JSON.stringify(payload) })
  },
  bulkGenerateExamPermits(sessionId: string) {
    return request<{ evaluatedCount: number; generatedCount: number; ineligibleCount: number }>(
      `/lifecycle/exam-permits/bulk?sessionId=${encodeURIComponent(sessionId)}`, { method: 'POST' })
  },
  verifyLifecycleDocument(code: string) {
    return request<ApiUnifiedDocumentVerification>(`/lifecycle/documents/verify?code=${encodeURIComponent(code)}`)
  },
  institutionalLifecycleDashboard() {
    return request<ApiInstitutionalLifecycleDashboard>('/lifecycle/dashboards/summary')
  },
  registrationPeriods() {
    return request<ApiRegistrationPeriod[]>('/lifecycle/registration-periods')
  },
  saveRegistrationPeriod(payload: {
    academicPeriodId: string; opensOn: string; closesOn: string; lateClosesOn?: string; active: boolean; notes?: string
  }) {
    return request<ApiRegistrationPeriod>('/lifecycle/registration-periods', {
      method: 'POST', body: JSON.stringify(payload),
    })
  },
  toggleRegistrationPeriod(id: string) {
    return request<ApiRegistrationPeriod>(`/lifecycle/registration-periods/${encodeURIComponent(id)}/toggle`, {
      method: 'PATCH',
    })
  },
  submitMyEnrolmentVerification(notes?: string) {
    return request<ApiEnrolmentVerification>('/lifecycle/me/enrolment-verification', {
      method: 'POST', body: JSON.stringify({ notes }),
    })
  },
  approveEnrolmentVerification(id: string, notes?: string) {
    return request<ApiEnrolmentVerification>(`/lifecycle/enrolment-verifications/${encodeURIComponent(id)}/approve`, {
      method: 'POST', body: JSON.stringify({ notes }),
    })
  },
  rejectEnrolmentVerification(id: string, reason: string) {
    return request<ApiEnrolmentVerification>(`/lifecycle/enrolment-verifications/${encodeURIComponent(id)}/reject`, {
      method: 'POST', body: JSON.stringify({ reason }),
    })
  },
  bulkGenerateDocuments(payload: { documentType: string; academicPeriodId?: string; sessionId?: string }) {
    return request<ApiBulkDocumentResult>('/lifecycle/documents/bulk', {
      method: 'POST', body: JSON.stringify(payload),
    })
  },
  async downloadBulkDocumentsCsv(payload: { documentType: string; academicPeriodId?: string; sessionId?: string }) {
    const headers = new Headers({ 'X-Institution-Code': institutionCode, 'Content-Type': 'application/json' })
    const response = await fetchApi('/lifecycle/documents/bulk/csv', { method: 'POST', headers, body: JSON.stringify(payload) })
    if (!response.ok) throw await responseError(response, '/lifecycle/documents/bulk/csv')
    return response.blob()
  },
  myStudentWorkflowsSummary() {
    return request<ApiMyStudentWorkflowsSummary>('/student-workflows/me/summary')
  },
  submitMyProgrammeChange(payload: { toProgrammeId: string; reason: string }) {
    return request<ApiProgrammeChangeRequest>('/student-workflows/me/programme-changes', { method: 'POST', body: JSON.stringify(payload) })
  },
  submitMyCourseAddDrop(payload: { academicPeriodId: string; courseUnitId: string; actionType: string; reason: string }) {
    return request<ApiCourseAddDropRequest>('/student-workflows/me/course-add-drops', { method: 'POST', body: JSON.stringify(payload) })
  },
  submitMyCreditTransfer(payload: {
    previousInstitution: string; previousProgramme: string; previousCourseCode: string
    previousCourseTitle: string; previousGrade: string; creditsRequested: number; targetCourseUnitId: string
  }) {
    return request<ApiCreditTransferRequest>('/student-workflows/me/credit-transfers', { method: 'POST', body: JSON.stringify(payload) })
  },
  submitMyRetake(payload: { academicPeriodId: string; courseUnitId: string; examType: string; attemptNumber: number; feeAmount?: number; notes?: string }) {
    return request<ApiRetakeRegistration>('/student-workflows/me/retakes', { method: 'POST', body: JSON.stringify(payload) })
  },
  submitMySpecialExam(payload: { academicPeriodId: string; courseUnitId: string; reason: string; supportingReference?: string }) {
    return request<ApiSpecialExamRequest>('/student-workflows/me/special-exams', { method: 'POST', body: JSON.stringify(payload) })
  },
  submitMyResultsAppeal(payload: { academicPeriodId: string; courseUnitId: string; originalGrade: string; reason: string }) {
    return request<ApiResultsAppeal>('/student-workflows/me/results-appeals', { method: 'POST', body: JSON.stringify(payload) })
  },
  submitMyDeferment(payload: { requestType: string; academicPeriodId: string; expectedReturnPeriod?: string; reason: string }) {
    return request<ApiDefermentRequest>('/student-workflows/me/deferments', { method: 'POST', body: JSON.stringify(payload) })
  },
  submitMyComplaint(payload: { category: string; subject: string; description: string }) {
    return request<ApiStudentComplaint>('/student-workflows/me/complaints', { method: 'POST', body: JSON.stringify(payload) })
  },
  programmeChanges() { return request<ApiProgrammeChangeRequest[]>('/student-workflows/programme-changes') },
  decideProgrammeChange(id: string, payload: { status: string; decisionNotes?: string; academicEligibilityNotes?: string; creditTransferNotes?: string }) {
    return request<ApiProgrammeChangeRequest>(`/student-workflows/programme-changes/${encodeURIComponent(id)}/decide`, { method: 'POST', body: JSON.stringify(payload) })
  },
  courseAddDrops() { return request<ApiCourseAddDropRequest[]>('/student-workflows/course-add-drops') },
  decideCourseAddDrop(id: string, payload: { status: string; prerequisiteChecked: boolean; creditLimitChecked: boolean; decisionNotes?: string }) {
    return request<ApiCourseAddDropRequest>(`/student-workflows/course-add-drops/${encodeURIComponent(id)}/decide`, { method: 'POST', body: JSON.stringify(payload) })
  },
  creditTransfers() { return request<ApiCreditTransferRequest[]>('/student-workflows/credit-transfers') },
  decideCreditTransfer(id: string, payload: { status: string; decisionNotes?: string }) {
    return request<ApiCreditTransferRequest>(`/student-workflows/credit-transfers/${encodeURIComponent(id)}/decide`, { method: 'POST', body: JSON.stringify(payload) })
  },
  retakes() { return request<ApiRetakeRegistration[]>('/student-workflows/retakes') },
  createRetake(payload: { studentId: string; academicPeriodId: string; courseUnitId: string; examType: string; attemptNumber: number; feeAmount?: number; notes?: string }) {
    return request<ApiRetakeRegistration>('/student-workflows/retakes', { method: 'POST', body: JSON.stringify(payload) })
  },
  specialExams() { return request<ApiSpecialExamRequest[]>('/student-workflows/special-exams') },
  decideSpecialExam(id: string, payload: { status: string; scheduledDate?: string; venue?: string; decisionNotes?: string }) {
    return request<ApiSpecialExamRequest>(`/student-workflows/special-exams/${encodeURIComponent(id)}/decide`, { method: 'POST', body: JSON.stringify(payload) })
  },
  resultsAppeals() { return request<ApiResultsAppeal[]>('/student-workflows/results-appeals') },
  decideResultsAppeal(id: string, payload: { status: string; amendedGrade?: string; decisionNotes?: string }) {
    return request<ApiResultsAppeal>(`/student-workflows/results-appeals/${encodeURIComponent(id)}/decide`, { method: 'POST', body: JSON.stringify(payload) })
  },
  deferments() { return request<ApiDefermentRequest[]>('/student-workflows/deferments') },
  decideDeferment(id: string, payload: { status: string; decisionNotes?: string }) {
    return request<ApiDefermentRequest>(`/student-workflows/deferments/${encodeURIComponent(id)}/decide`, { method: 'POST', body: JSON.stringify(payload) })
  },
  disciplinaryCases() { return request<ApiDisciplinaryCase[]>('/student-workflows/disciplinary') },
  createDisciplinaryCase(payload: { studentId: string; category: string; incidentDate: string; summary: string; hearingDate?: string }) {
    return request<ApiDisciplinaryCase>('/student-workflows/disciplinary', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateDisciplinaryCase(id: string, payload: { status: string; hearingDate?: string; outcome?: string }) {
    return request<ApiDisciplinaryCase>(`/student-workflows/disciplinary/${encodeURIComponent(id)}/update`, { method: 'POST', body: JSON.stringify(payload) })
  },
  studentComplaints() { return request<ApiStudentComplaint[]>('/student-workflows/complaints') },
  resolveStudentComplaint(id: string, payload: { status: string; assignedUnit?: string; resolutionNotes?: string }) {
    return request<ApiStudentComplaint>(`/student-workflows/complaints/${encodeURIComponent(id)}/resolve`, { method: 'POST', body: JSON.stringify(payload) })
  },
  examPapers() { return request<ApiExamPaper[]>('/student-workflows/exam-papers') },
  createExamPaper(payload: { academicPeriodId: string; courseUnitId: string; title: string; versionNumber: number; moderationNotes?: string }) {
    return request<ApiExamPaper>('/student-workflows/exam-papers', { method: 'POST', body: JSON.stringify(payload) })
  },
  moderateExamPaper(id: string, payload: { status: string; moderationNotes?: string }) {
    return request<ApiExamPaper>(`/student-workflows/exam-papers/${encodeURIComponent(id)}/moderate`, { method: 'POST', body: JSON.stringify(payload) })
  },
  examTimetables() { return request<ApiExamTimetable[]>('/student-workflows/exam-timetables') },
  createExamTimetable(payload: { academicPeriodId: string; courseUnitId: string; examDate: string; startTime: string; endTime: string; venue: string; invigilatorName?: string }) {
    return request<ApiExamTimetable>('/student-workflows/exam-timetables', { method: 'POST', body: JSON.stringify(payload) })
  },
  probationRecords() { return request<ApiProbationRecord[]>('/student-workflows/probation') },
  createProbationRecord(payload: { studentId: string; academicPeriodId: string; gpa: number; standing: string; improvementPlan?: string; notes?: string }) {
    return request<ApiProbationRecord>('/student-workflows/probation', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateProbationRecord(id: string, payload: { standing?: string; status?: string; improvementPlan?: string; notes?: string }) {
    return request<ApiProbationRecord>(`/student-workflows/probation/${encodeURIComponent(id)}/update`, { method: 'POST', body: JSON.stringify(payload) })
  },
  submitMyProfileChange(payload: { fieldName: string; currentValue?: string; requestedValue: string; reason: string; supportingReference?: string }) {
    return request<ApiProfileChangeRequest>('/student-workflows/me/profile-changes', { method: 'POST', body: JSON.stringify(payload) })
  },
  profileChanges() { return request<ApiProfileChangeRequest[]>('/student-workflows/profile-changes') },
  decideProfileChange(id: string, payload: { status: string; decisionNotes?: string }) {
    return request<ApiProfileChangeRequest>(`/student-workflows/profile-changes/${encodeURIComponent(id)}/decide`, { method: 'POST', body: JSON.stringify(payload) })
  },
  institutionalRules() { return request<ApiInstitutionalRules>('/institutional-ops/rules') },
  updateInstitutionalRules(payload: Omit<ApiInstitutionalRules, 'id' | 'updatedAt'>) {
    return request<ApiInstitutionalRules>('/institutional-ops/rules', { method: 'PUT', body: JSON.stringify(payload) })
  },
  institutionalBudgets() { return request<ApiInstitutionalBudget[]>('/institutional-ops/budgets') },
  createInstitutionalBudget(payload: { academicYear: string; unitOrDepartment: string; category: string; allocatedAmount: number; currency?: string; notes?: string }) {
    return request<ApiInstitutionalBudget>('/institutional-ops/budgets', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateInstitutionalBudget(id: string, payload: { status: string; spentAmount?: number }) {
    return request<ApiInstitutionalBudget>(`/institutional-ops/budgets/${encodeURIComponent(id)}/update`, { method: 'POST', body: JSON.stringify(payload) })
  },
  payrollRuns() { return request<ApiPayrollRun[]>('/institutional-ops/payroll-runs') },
  createPayrollRun(payload: { periodLabel: string; payDate: string; currency?: string }) {
    return request<ApiPayrollRun>('/institutional-ops/payroll-runs', { method: 'POST', body: JSON.stringify(payload) })
  },
  updatePayrollRunStatus(id: string, status: string) {
    return request<ApiPayrollRun>(`/institutional-ops/payroll-runs/${encodeURIComponent(id)}/status?status=${encodeURIComponent(status)}`, { method: 'POST' })
  },
  settlePayrollRun(id: string, payload: {
    paymentReference: string; idempotencyKey: string; amount: number; settlementNote?: string
  }) {
    return request<ApiPayrollRun>(`/institutional-ops/payroll-runs/${encodeURIComponent(id)}/settlement`, {
      method: 'POST', body: JSON.stringify(payload),
    })
  },
  payrollItems(runId: string) { return request<ApiPayrollItem[]>(`/institutional-ops/payroll-runs/${encodeURIComponent(runId)}/items`) },
  addPayrollItem(runId: string, payload: { staffName: string; staffNumber: string; basicSalary: number; allowances?: number; deductions?: number }) {
    return request<ApiPayrollItem>(`/institutional-ops/payroll-runs/${encodeURIComponent(runId)}/items`, { method: 'POST', body: JSON.stringify(payload) })
  },
  staffAppraisals() { return request<ApiStaffAppraisal[]>('/institutional-ops/staff-appraisals') },
  createStaffAppraisal(payload: { staffName: string; staffNumber: string; reviewPeriod: string; objectivesSummary: string; score: number; rating: string; reviewerNotes?: string }) {
    return request<ApiStaffAppraisal>('/institutional-ops/staff-appraisals', { method: 'POST', body: JSON.stringify(payload) })
  },
  approveStaffAppraisal(id: string) {
    return request<ApiStaffAppraisal>(`/institutional-ops/staff-appraisals/${encodeURIComponent(id)}/approve`, { method: 'POST' })
  },
  staffMovements() { return request<ApiStaffMovementRequest[]>('/institutional-ops/staff-movements') },
  createStaffMovement(payload: { staffName: string; staffNumber: string; requestType: string; currentRoleOrUnit: string; targetRoleOrUnit: string; reason: string }) {
    return request<ApiStaffMovementRequest>('/institutional-ops/staff-movements', { method: 'POST', body: JSON.stringify(payload) })
  },
  decideStaffMovement(id: string, payload: { status: string; decisionNotes?: string }) {
    return request<ApiStaffMovementRequest>(`/institutional-ops/staff-movements/${encodeURIComponent(id)}/decide`, { method: 'POST', body: JSON.stringify(payload) })
  },
  institutionalPolicies() { return request<ApiInstitutionalPolicy[]>('/institutional-ops/policies') },
  createInstitutionalPolicy(payload: { policyCode: string; title: string; category: string; versionNumber: number; effectiveDate?: string; summary: string }) {
    return request<ApiInstitutionalPolicy>('/institutional-ops/policies', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateInstitutionalPolicyStatus(id: string, status: string) {
    return request<ApiInstitutionalPolicy>(`/institutional-ops/policies/${encodeURIComponent(id)}/status?status=${encodeURIComponent(status)}`, { method: 'POST' })
  },
  evaluatePeriodProbation(academicPeriodId: string) {
    return request<ApiProbationEvaluationSummary>(`/student-workflows/probation/evaluate-period?academicPeriodId=${encodeURIComponent(academicPeriodId)}`, { method: 'POST' })
  },
  myDegreeAudit() {
    return request<ApiDegreeAudit>('/student-workflows/me/degree-audit')
  },
  checkInExamPermit(payload: { code: string; notes?: string }) {
    return request<ApiExamCheckInResponse>('/lifecycle/exam-permits/check-in', { method: 'POST', body: JSON.stringify(payload) })
  },
  solveTimetable(payload: { academicPeriodId: string; date: string; startsAt: string; endsAt: string; sessionType?: string }) {
    const params = new URLSearchParams({
      academicPeriodId: payload.academicPeriodId,
      date: payload.date,
      startsAt: payload.startsAt,
      endsAt: payload.endsAt,
      ...(payload.sessionType ? { sessionType: payload.sessionType } : {}),
    })
    return request<{ createdSessions: number; conflictOfferingIds: string[] }>(
      `/teaching/timetable/solve?${params}`, { method: 'POST' })
  },
  mt940Import(payload: { idempotencyKey: string; currency: string; statement: string }, onProgress?: (percentage: number) => void) {
    return requestWithUploadProgress<ApiReconciliationBatch>(
      '/finance/reconciliation/bank-feed/mt940', JSON.stringify(payload), onProgress, 'application/json')
  },
  personIdentityGraph(personId: string) {
    return request<Record<string, unknown>>(`/student/person-identity/${encodeURIComponent(personId)}`)
  },
  linkPersonIdentity(personId: string, payload: Record<string, string>) {
    return request<Record<string, unknown>>(`/student/person-identity/${encodeURIComponent(personId)}/link`, {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },
  createAlumniMentorship(payload: { alumniId: string; studentId: string; requestType: string; status?: string; message?: string }) {
    return request<Record<string, unknown>>('/graduation/alumni-operations/mentorship', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },
  createAlumniOperationsDonation(payload: { alumniId: string; purpose: string; amount: number; currency: string; status?: string; paymentReference?: string }) {
    return request<Record<string, unknown>>('/graduation/alumni-operations/donations', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },
  alumniMentorships() {
    return request<Array<Record<string, unknown>>>('/graduation/alumni-operations/mentorships')
  },
  matchAlumniMentorship(id: string, payload: { alumniId?: string; status: string }) {
    return request<Record<string, unknown>>(`/graduation/alumni-operations/mentorship/${encodeURIComponent(id)}/match`, {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },
  alumniOperationsMentors() {
    return request<Array<Record<string, unknown>>>('/graduation/alumni-operations/mentors')
  },
  alumniOperationsDonations() {
    return request<Array<Record<string, unknown>>>('/graduation/alumni-operations/donations')
  },
  alumniOperationsCareerOutcomes() {
    return request<Array<Record<string, unknown>>>('/graduation/alumni-operations/career-outcomes')
  },
  recordStaffAlumniCareerOutcome(payload: { alumniId: string; employmentStatus: string; employerName?: string; jobTitle?: string; industry?: string; salaryBand?: string; furtherStudyInstitution?: string; notes?: string }) {
    return request<Record<string, unknown>>('/graduation/alumni-operations/career-outcomes', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },
  grantELibraryAccess(payload: { personId: string; repositoryItemId?: string; grantType: string; expiresAt?: string }) {
    return request<Record<string, unknown>>('/library/repository/access/grants', {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },
  revokeELibraryAccess(grantId: string) {
    return request<Record<string, unknown>>(`/library/repository/access/grants/${encodeURIComponent(grantId)}/revoke`, {
      method: 'POST',
    })
  },
  signCertificate(id: string) {
    return request<{ documentNumber: string; sha256: string; signedPayload: string }>(
      `/documents/integrity/certificates/${encodeURIComponent(id)}/sign`, { method: 'POST' })
  },
  signTranscript(id: string) {
    return request<{ documentNumber: string; sha256: string; signedPayload: string }>(
      `/documents/integrity/transcripts/${encodeURIComponent(id)}/sign`, { method: 'POST' })
  },
  verifyCertificatePublic(verificationCode: string) {
    return request<Record<string, unknown>>(`/documents/verify/certificate/${encodeURIComponent(verificationCode)}`, {}, {
      omitStaffToken: true,
    })
  },
  verifyTranscriptPublic(verificationCode: string) {
    return request<Record<string, unknown>>(`/documents/verify/transcript/${encodeURIComponent(verificationCode)}`, {}, {
      omitStaffToken: true,
    })
  },
  verifyOfficialPublic(reference: string) {
    return request<Record<string, unknown>>(`/documents/verify/official/${encodeURIComponent(reference)}`, {}, {
      omitStaffToken: true,
    })
  },
  check5List(area: 'student'|'welfare'|'finance'|'staff'|'examinations'|'research'|'governance'|'documents',
              table: string, query: { page: number; size: number; search?: string; status?: string;
                sortBy?: string; sortDirection?: 'ASC'|'DESC' }) {
    const params = new URLSearchParams({
      page: String(query.page),
      size: String(query.size),
      sortDirection: query.sortDirection ?? 'DESC',
    })
    if (query.search) params.set('search', query.search)
    if (query.status) params.set('status', query.status)
    if (query.sortBy) params.set('sortBy', query.sortBy)
    return request<ApiCheck5Page>(`/check5/${area}/${encodeURIComponent(table)}?${params}`)
  },
  check5Schema(area: 'student'|'welfare'|'finance'|'staff'|'examinations'|'research'|'governance'|'documents',
               table: string) {
    return request<ApiCheck5TableSchema>(`/check5/${area}/${encodeURIComponent(table)}/schema`)
  },
  check5References(area: 'student'|'welfare'|'finance'|'staff'|'examinations'|'research'|'governance'|'documents',
                   table: string, field: string, search: string) {
    const params = new URLSearchParams({ search })
    return request<ApiCheck5ReferenceOption[]>(
      `/check5/${area}/${encodeURIComponent(table)}/references/${encodeURIComponent(field)}?${params}`)
  },
  check5Create(area: 'student'|'welfare'|'finance'|'staff'|'examinations'|'research'|'governance'|'documents',
               table: string, payload: Record<string, unknown>) {
    return request<Record<string, unknown>>(`/check5/${area}/${encodeURIComponent(table)}`, {
      method: 'POST',
      body: JSON.stringify(payload),
    })
  },
  check5Update(area: 'student'|'welfare'|'finance'|'staff'|'examinations'|'research'|'governance'|'documents',
               table: string, id: string, payload: Record<string, unknown>) {
    return request<Record<string, unknown>>(
      `/check5/${area}/${encodeURIComponent(table)}/${encodeURIComponent(id)}`,
      { method: 'PUT', body: JSON.stringify(payload) })
  },
  check5Status(area: 'student'|'welfare'|'finance'|'staff'|'examinations'|'research'|'governance'|'documents',
               table: string, id: string, status: string) {
    return request<Record<string, unknown>>(
      `/check5/${area}/${encodeURIComponent(table)}/${encodeURIComponent(id)}/status`,
      { method: 'POST', body: JSON.stringify({ status }) })
  },
}

export type ApiGovernanceUnitOption = { id: string; code: string; name: string; type: string; parentUnitId: string | null }
export type ApiGovernanceScope = {
  accountId: string; unrestricted: boolean
  accessibleUnits: ApiGovernanceUnitOption[]; accessibleProgrammes: string[]; deanUnits: ApiGovernanceUnitOption[]
  hodUnits: ApiGovernanceUnitOption[]; delegatedPermissions: string[]
}
export type ApiDepartmentComparisonRow = {
  departmentId: string; code: string; name: string; staffCount: number; studentCount: number
  programmeCount: number; offeringCount: number; pendingResultsCount: number
  coverageRatePercent: number; openResourceRequests: number
}
export type ApiWorkloadAlertRow = {
  accountId: string; staffName: string; employeeNumber: string; unitName: string
  plannedHours: number; activeOfferings: number; flag: string
}
export type ApiDeanDashboard = {
  selectedUnitId: string | null; selectedUnitName: string; departmentCount: number
  academicStaffCount: number; studentCount: number; programmeCount: number
  pendingApprovalsCount: number; openResourceRequestsCount: number; expiringAccreditationsCount: number
  departments: ApiDepartmentComparisonRow[]; workloadAlerts: ApiWorkloadAlertRow[]
}
export type ApiHodDashboard = {
  selectedUnitId: string | null; selectedUnitName: string; studentCount: number; lecturerCount: number
  offeringCount: number; pendingResultVerificationCount: number; returnedResultCount: number
  openResourceRequestsCount: number; coverageRatePercent: number; lecturerWorkloads: ApiWorkloadAlertRow[]
}
export type ApiReportingRelationship = {
  id: string; subordinateAccountId: string; subordinateName: string
  supervisorAccountId: string; supervisorName: string; academicUnitId: string | null; unitName: string | null
  relationshipType: string; startsOn: string; endsOn: string | null; active: boolean; notes: string | null
}
export type ApiAuthorityDelegation = {
  id: string; delegatorAccountId: string; delegatorName: string; delegateAccountId: string; delegateName: string
  academicUnitId: string | null; unitName: string | null; scopeType: string; permissions: string[]
  reason: string; startsOn: string; endsOn: string; active: boolean; revokedAt: string | null
}
export type ApiApprovalWorkflowStep = {
  id: string; stepOrder: number; stepName: string; approverRole: string
  requiredPermission: string | null; allowReturn: boolean; allowDelegate: boolean; slaHours: number | null
}
export type ApiApprovalWorkflow = {
  id: string; code: string; name: string; moduleKey: string; scopeLevel: string; academicUnitId: string | null
  sequential: boolean; active: boolean; version: number; steps: ApiApprovalWorkflowStep[]
}
export type ApiApprovalAction = {
  id: string; stepOrder: number; actorUserId: string; actorName: string; decision: string; comment: string; actedAt: string
}
export type ApiApprovalAttachment = {
  id: string; fileName: string; contentType: string; size: number; uploadedBy: string; uploadedAt: string
}
export type ApiApprovalInstance = {
  id: string; workflowId: string; workflowVersion: number; workflowCode: string; workflowName: string
  entityType: string; entityId: string; academicUnitId: string | null; unitName: string | null
  title: string; summary: string | null; requestedBy: string; requesterName: string
  currentStepOrder: number; currentStepName: string; status: string
  createdAt: string; updatedAt: string; slaEscalatedAt: string | null; actions: ApiApprovalAction[]
}
export type ApiCourseCoverageRecord = {
  id: string; offeringId: string; offeringLabel: string; academicUnitId: string | null; unitName: string | null
  lecturerAccountId: string | null; lecturerName: string | null; topicTitle: string
  plannedDate: string; actualDate: string | null; status: string; delayReason: string | null; notes: string | null; updatedAt: string
}
export type ApiGovernanceResolution = {
  id: string; meetingId: string; resolutionNumber: string; title: string; description: string | null
  assignedToAccountId: string | null; assigneeName: string | null; dueOn: string | null; status: string; completedAt: string | null
}
export type ApiGovernanceMeeting = {
  id: string; academicUnitId: string; unitName: string; scopeLevel: string; title: string
  scheduledAt: string; location: string | null; agenda: string | null; minutes: string | null
  attendanceSummary: string | null; status: string; resolutions: ApiGovernanceResolution[]
}
export type ApiAcademicWorkPlan = {
  id: string; academicUnitId: string; unitName: string; academicPeriodId: string | null
  planType: string; title: string; objectives: string; status: string; createdAt: string
}
export type ApiProgrammeAccreditation = {
  id: string; programmeId: string; programmeLabel: string; academicUnitId: string | null; unitName: string | null
  accreditingBody: string; referenceNumber: string | null; status: string
  accreditedOn: string | null; expiresOn: string | null; nextReviewOn: string | null; notes: string | null
}
export type ApiStaffDevelopmentRecord = {
  id: string; accountId: string; staffName: string; academicUnitId: string | null; unitName: string | null
  recordType: string; title: string; providerOrInstitution: string | null; status: string
  startsOn: string | null; completedOn: string | null; notes: string | null
}
export type ApiUnitResourceRequest = {
  id: string; academicUnitId: string; unitName: string; requestType: string; title: string; justification: string
  estimatedAmount: number | null; currency: string | null; priority: string; status: string
  requestedBy: string; requesterName: string; createdAt: string
}
export type ApiAcademicRisk = {
  id: string; academicUnitId: string; unitName: string; title: string; category: string
  severity: string; mitigationPlan: string; ownerAccountId: string | null; ownerName: string | null
  status: string; identifiedOn: string
}
export type ApiAcademicPartnership = {
  id: string; academicUnitId: string; unitName: string; partnerName: string; partnershipType: string
  scopeSummary: string; startsOn: string; endsOn: string | null; status: string
}
export type ApiResearchPublication = {
  id: string; academicUnitId: string; unitName: string; leadAccountId: string; leadName: string
  title: string; publicationVenue: string; publicationYear: number; doiOrIsbn: string | null; status: string
}
export type ApiResearchFundingRequest = {
  id: string; academicUnitId: string; unitName: string; applicantAccountId: string; applicantName: string
  projectTitle: string; funderName: string; requestedAmount: number; currency: string; status: string; submittedOn: string
}
export type ApiAcademicAdvisingCase = {
  id: string; studentId: string; studentLabel: string; academicUnitId: string; unitName: string
  advisorAccountId: string | null; advisorName: string | null; caseType: string; summary: string
  recommendation: string | null; status: string; createdAt: string
}
export type ApiProjectDefenceSchedule = {
  id: string; researchProjectId: string; academicUnitId: string; unitName: string
  scheduledAt: string; venue: string; panelChair: string | null; outcome: string | null; status: string
}
export type ApiDeanOfStudentsDashboard = {
  selectedCampusId: string | null; selectedCampusName: string; totalStudents: number
  openWelfareCases: number; openAdvisingCases: number; activeInternships: number; pendingClearances: number
  campuses: Array<{ id: string; code: string; name: string }>
  campusBreakdown: Array<{ campusId: string; code: string; name: string; studentCount: number }>
  recentWelfareCases: Array<{ id: string; reference: string; title: string; status: string }>
}
export type ApiClearancePolicy = {
  id: string; activityType: string; minPaymentPercent: number; allowApprovedPaymentPlan: boolean
  requireNoFinancialHold: boolean; minAttendancePercent: number | null; active: boolean; updatedAt: string
}
export type ApiFinancialHold = {
  id: string; studentId: string; studentLabel: string; reason: string; placedBy: string
  placedAt: string; active: boolean; releasedBy: string | null; releasedAt: string | null; releaseNote: string | null
}
export type ApiStudentPaymentPlan = {
  id: string; studentId: string; studentLabel: string; academicPeriodId: string
  agreedAmount: number; currency: string; instalmentsCount: number; nextDueOn: string
  status: string; notes: string | null; createdAt: string
}
export type ApiFinancialClearance = {
  id: string; studentId: string; studentLabel: string; academicPeriodId: string | null
  activityType: string; totalAssessed: number; totalPaid: number; outstandingBalance: number
  status: string; eligible: boolean; evaluatedAt: string; notes: string | null
}
export type ApiSemesterRegistration = {
  id: string; studentId: string; studentLabel: string; academicPeriodId: string; periodLabel: string
  programmeId: string; programmeLabel: string; yearOfStudy: number; academicEligible: boolean
  financialStatus: string; status: string; confirmationReference: string; registeredAt: string
}
export type ApiExamSession = {
  id: string; academicPeriodId: string; periodLabel: string; code: string
  title: string; startsOn: string; endsOn: string; status: string
}
export type ApiExamPermit = {
  id: string; sessionId: string; sessionTitle: string; studentId: string; studentLabel: string
  academicPeriodId: string; permitNumber: string; verificationCode: string
  eligibilityStatus: string; academicStatus: string; financialStatus: string
  courseCodes: string[]; reason: string | null; revokedReason: string | null
  issuedAt: string | null; revokedAt: string | null
}
export type ApiPermitVerification = {
  valid: boolean; permitNumber: string; eligibilityStatus: string
  sessionTitle: string; studentNumber: string; message: string
}
export type ApiStudentLifecycleSummary = {
  studentId: string; studentNumber: string; studentName: string
  clearances: ApiFinancialClearance[]; activeHolds: ApiFinancialHold[]
  semesterRegistrations: ApiSemesterRegistration[]; examPermits: ApiExamPermit[]
  feeAssessments: ApiFeeAssessment[]; enrolmentVerification: ApiEnrolmentVerification | null
  proofOfEnrolments: ApiProofOfEnrolment[]
}
export type ApiFeeCategory = {
  id: string; code: string; name: string; description: string | null; compulsory: boolean; recurring: boolean; active: boolean
}
export type ApiFeeAssessment = {
  id: string; studentId: string; studentLabel: string; academicPeriodId: string; periodLabel: string
  programmeId: string; programmeLabel: string; yearOfStudy: number
  tuitionAmount: number; compulsoryAmount: number; optionalAmount: number
  previousBalance: number; discountOrScholarship: number; totalAssessed: number
  currency: string; status: string; assessedAt: string
}
export type ApiPaymentPlanInstalment = {
  id: string; paymentPlanId: string; instalmentNumber: number; dueOn: string
  amount: number; paidAmount: number; status: string; paidAt: string | null
  paymentReceiptId: string | null; paymentReference: string | null
}
export type ApiEnrolmentVerification = {
  id: string; studentId: string; studentLabel: string
  offerAccepted: boolean; identityVerified: boolean; documentsVerified: boolean
  studentNumberAssigned: boolean; enrolmentApproved: boolean; initialFinanceCleared: boolean
  status: string; verifiedAt: string | null; notes: string | null
  admissionApplicationId: string | null; academicPeriodId: string | null; academicPeriodLabel: string | null
  profileConfirmed: boolean; offerConditionsSatisfied: boolean
  applicationReference: string | null; applicantName: string | null
  programmeLabel: string | null; intakeLabel: string | null
  offerConditional: boolean; offerConditions: string | null
  documents: Array<{ id: string; name: string; status: string; required: boolean; fileName: string | null }>
}
export type ApiProofOfEnrolment = {
  id: string; studentId: string; studentLabel: string; enrolmentVerificationId: string
  documentNumber: string; verificationCode: string; status: string; versionNumber: number
  revokedReason: string | null; issuedAt: string
}
export type ApiRegistrationRequirement = {
  id: string; academicPeriodId: string; periodLabel: string
  requireActiveStudent: boolean; requireEnrolmentVerified: boolean
  requireFinancialClearance: boolean; lateRegistrationAllowed: boolean
  registrationDeadline: string | null; updatedAt: string
}
export type ApiUnifiedDocumentVerification = {
  valid: boolean; documentType: string; documentNumber: string; status: string; holderNumber: string; message: string
}
export type ApiInstitutionalLifecycleDashboard = {
  totalAssessedFees: number; totalConfirmedPayments: number; totalOutstandingBalances: number
  activeFinancialHolds: number; activePaymentPlans: number; registeredStudents: number
  pendingSemesterRegistrations: number; examSessionsCount: number; permitsGenerated: number
  permitsRevoked: number; graduationClearedCount: number; graduationPendingCount: number
}
export type ApiRegistrationPeriod = {
  id: string; academicPeriodId: string; periodLabel: string
  opensOn: string; closesOn: string; lateClosesOn: string | null
  active: boolean; notes: string | null; createdAt: string
}
export type ApiBulkDocumentResult = {
  documentType: string; evaluatedCount: number; generatedCount: number; skippedCount: number; skippedReasons?: string[]
}
export type ApiProgrammeChangeRequest = {
  id: string; studentId: string; studentLabel: string; fromProgrammeId: string; fromProgrammeLabel: string
  toProgrammeId: string; toProgrammeLabel: string; reason: string; academicEligibilityNotes: string | null
  creditTransferNotes: string | null; status: string; decisionNotes: string | null; reviewedAt: string | null; createdAt: string
}
export type ApiCourseAddDropRequest = {
  id: string; studentId: string; studentLabel: string; academicPeriodId: string; periodLabel: string
  courseUnitId: string; courseLabel: string; actionType: string; reason: string
  prerequisiteChecked: boolean; creditLimitChecked: boolean; status: string; decisionNotes: string | null
  reviewedAt: string | null; createdAt: string
}
export type ApiCreditTransferRequest = {
  id: string; studentId: string; studentLabel: string; previousInstitution: string; previousProgramme: string
  previousCourseCode: string; previousCourseTitle: string; previousGrade: string; creditsRequested: number
  targetCourseUnitId: string; targetCourseLabel: string; exemptionReference: string | null
  status: string; decisionNotes: string | null; createdAt: string
}
export type ApiRetakeRegistration = {
  id: string; studentId: string; studentLabel: string; academicPeriodId: string; periodLabel: string
  courseUnitId: string; courseLabel: string; examType: string; attemptNumber: number
  feeAmount: number; status: string; notes: string | null; createdAt: string
}
export type ApiSpecialExamRequest = {
  id: string; studentId: string; studentLabel: string; academicPeriodId: string; periodLabel: string
  courseUnitId: string; courseLabel: string; reason: string; supportingReference: string | null
  scheduledDate: string | null; venue: string | null; status: string; decisionNotes: string | null; createdAt: string
}
export type ApiResultsAppeal = {
  id: string; appealReference: string; studentId: string; studentLabel: string
  academicPeriodId: string; periodLabel: string; courseUnitId: string; courseLabel: string
  originalGrade: string; amendedGrade: string | null; reason: string
  status: string; decisionNotes: string | null; createdAt: string
}
export type ApiDefermentRequest = {
  id: string; studentId: string; studentLabel: string; requestType: string
  academicPeriodId: string; periodLabel: string; expectedReturnPeriod: string | null
  reason: string; status: string; decisionNotes: string | null; createdAt: string
}
export type ApiDisciplinaryCase = {
  id: string; caseReference: string; studentId: string; studentLabel: string
  category: string; incidentDate: string; summary: string
  hearingDate: string | null; outcome: string | null; status: string; createdAt: string
}
export type ApiStudentComplaint = {
  id: string; ticketReference: string; studentId: string; studentLabel: string
  category: string; subject: string; description: string
  assignedUnit: string | null; resolutionNotes: string | null; status: string
  resolvedAt: string | null; createdAt: string
}
export type ApiExamPaper = {
  id: string; academicPeriodId: string; periodLabel: string; courseUnitId: string; courseLabel: string
  title: string; versionNumber: number; moderationNotes: string | null; status: string; createdAt: string
}
export type ApiExamTimetable = {
  id: string; academicPeriodId: string; periodLabel: string; courseUnitId: string; courseLabel: string
  examDate: string; startTime: string; endTime: string; venue: string
  invigilatorName: string | null; status: string; createdAt: string
}
export type ApiMyStudentWorkflowsSummary = {
  programmeChanges: ApiProgrammeChangeRequest[]
  courseAddDrops: ApiCourseAddDropRequest[]
  creditTransfers: ApiCreditTransferRequest[]
  retakes: ApiRetakeRegistration[]
  specialExams: ApiSpecialExamRequest[]
  resultsAppeals: ApiResultsAppeal[]
  deferments: ApiDefermentRequest[]
  complaints: ApiStudentComplaint[]
  probationRecords: ApiProbationRecord[]
  profileChanges: ApiProfileChangeRequest[]
}
export type ApiProbationRecord = {
  id: string; studentId: string; studentLabel: string; academicPeriodId: string; periodLabel: string
  gpa: number; standing: string; improvementPlan: string | null; status: string; notes: string | null; createdAt: string
}
export type ApiProfileChangeRequest = {
  id: string; studentId: string; studentLabel: string; fieldName: string
  currentValue: string | null; requestedValue: string; reason: string
  supportingReference: string | null; status: string; decisionNotes: string | null; createdAt: string
}
export type ApiInstitutionalRules = {
  id: string; minProbationGpa: number; maxConsecutiveProbations: number
  maxCreditsPerSemester: number; retakeFeeAmount: number; lateRegistrationFeeAmount: number
  retakeGradePolicy: string
  defermentMaxSemesters: number; allowSelfProfileUpdate: boolean; updatedAt: string
}
export type ApiInstitutionalBudget = {
  id: string; academicYear: string; unitOrDepartment: string; category: string
  allocatedAmount: number; committedAmount: number; spentAmount: number
  currency: string; status: string; notes: string | null; createdAt: string
}
export type ApiPayrollRun = {
  id: string; periodLabel: string; payDate: string
  totalGross: number; totalDeductions: number; totalNet: number
  currency: string; status: string; createdAt: string
  paymentReference: string | null; settlementNote: string | null; paidAt: string | null; paidBy: string | null
}
export type ApiPayrollItem = {
  id: string; payrollRunId: string; staffName: string; staffNumber: string
  basicSalary: number; allowances: number; deductions: number; netPay: number; status: string; createdAt: string
}
export type ApiStaffAppraisal = {
  id: string; staffName: string; staffNumber: string; reviewPeriod: string
  objectivesSummary: string; score: number; rating: string; reviewerNotes: string | null; status: string; createdAt: string
}
export type ApiStaffMovementRequest = {
  id: string; staffName: string; staffNumber: string; requestType: string
  currentRoleOrUnit: string; targetRoleOrUnit: string; reason: string
  status: string; decisionNotes: string | null; createdAt: string
}
export type ApiInstitutionalPolicy = {
  id: string; policyCode: string; title: string; category: string
  versionNumber: number; effectiveDate: string | null; summary: string; status: string; createdAt: string
}
export type ApiProbationEvaluationSummary = {
  academicPeriodId: string; studentsEvaluated: number; probationFlagged: number; discontinuationRecommended: number
}
export type ApiDegreeAudit = {
  studentId: string; studentLabel: string; programmeLabel: string
  requiredCredits: number; earnedCredits: number; remainingCredits: number
  cumulativeGpa: number; graduationEligible: boolean
  courses: Array<{ courseCode: string; courseTitle: string; credits: number; grade: string; gradePoints: number | null; passed: boolean }>
}
export type ApiExamCheckInResponse = {
  allowed: boolean; permitNumber: string; studentLabel: string; sessionTitle: string
  status: string; message: string; checkedInAt: string | null
}

export function saveStaffSession(remember = true) {
  inMemoryStaffSession = false
  staffSessionCacheScope = 'public'
  if (typeof window !== 'undefined') {
    try { window.localStorage.removeItem(staffTokenKey) } catch { /* ignore */ }
    try { window.sessionStorage.removeItem(staffTokenKey) } catch { /* ignore */ }
    try { window.localStorage.removeItem(staffSessionKey) } catch { /* ignore */ }
    try { window.sessionStorage.removeItem(staffSessionKey) } catch { /* ignore */ }
    try { (remember ? window.localStorage : window.sessionStorage).setItem(staffSessionKey, '1') } catch { /* ignore */ }
  }
  inMemoryStaffSession = true
  staffSessionCacheScope = `${Date.now()}-${Math.random().toString(36).slice(2)}`
  if (typeof window !== 'undefined') window.dispatchEvent(new Event(staffSessionChangedEvent))
}

export function hasStaffToken() {
  if (inMemoryStaffSession) return true
  if (typeof window === 'undefined') return false
  try {
    return window.localStorage.getItem(staffSessionKey) === '1'
      || window.sessionStorage.getItem(staffSessionKey) === '1'
  } catch {
    return false
  }
}

export function shouldRememberStaffSession() {
  if (typeof window === 'undefined') return true
  try {
    if (window.localStorage.getItem(staffSessionKey) === '1') return true
    if (window.sessionStorage.getItem(staffSessionKey) === '1') return false
    return true
  } catch {
    return true
  }
}

export function clearStaffToken() {
  inMemoryStaffSession = false
  staffSessionCacheScope = 'public'
  if (typeof window === 'undefined') return
  try { window.localStorage.removeItem(staffTokenKey) } catch { /* ignore */ }
  try { window.sessionStorage.removeItem(staffTokenKey) } catch { /* ignore */ }
  try { window.localStorage.removeItem(staffSessionKey) } catch { /* ignore */ }
  try { window.sessionStorage.removeItem(staffSessionKey) } catch { /* ignore */ }
  window.dispatchEvent(new Event(staffSessionChangedEvent))
}
