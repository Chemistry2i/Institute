import { useEffect, useState, type FormEvent } from 'react'
import { Link, useLocation } from 'react-router-dom'
import {
  AlertTriangle,
  Award,
  Ban,
  BookOpen,
  Building2,
  CalendarClock,
  CheckCircle2,
  Clock3,
  ClipboardCheck,
  FileText,
  GitBranch,
  GraduationCap,
  RefreshCw,
  ShieldCheck,
  UsersRound,
} from 'lucide-react'
import toast from 'react-hot-toast'
import { promptInput } from '../lib/alerts'
import {
  admissionsApi,
  type ApiAcademicAdvisingCase,
  type ApiAcademicPartnership,
  type ApiAcademicPeriod,
  type ApiAcademicRisk,
  type ApiAcademicWorkPlan,
  type ApiApprovalAttachment,
  type ApiApprovalInstance,
  type ApiApprovalWorkflow,
  type ApiAuthorityDelegation,
  type ApiCourseCoverageRecord,
  type ApiCourseOffering,
  type ApiDeanDashboard,
  type ApiDeanOfStudentsDashboard,
  type ApiGovernanceMeeting,
  type ApiGovernanceScope,
  type ApiHodDashboard,
  type ApiProgramme,
  type ApiProgrammeAccreditation,
  type ApiProjectDefenceSchedule,
  type ApiReportingRelationship,
  type ApiResearchFundingRequest,
  type ApiResearchProject,
  type ApiResearchPublication,
  type ApiStaff,
  type ApiStaffDevelopmentRecord,
  type ApiUnitResourceRequest,
} from '../admissions-api'
import { useAppContext } from '../app-context'
import { StudentSearchSelect } from './EntitySearchSelect'
import { Badge, Button, Card, EmptyNotice, ErrorState, KpiCard, TableEmptyRow, TablePagination, TableRowActions, TableSkeleton } from './ui'

type GovernanceTab = 'dean' | 'dean-students' | 'hod' | 'coverage' | 'meetings' | 'approvals' | 'planning' | 'research-advising'

type ApprovalStepDraft = {
  stepName: string
  approverRole: string
  requiredPermission: string
  allowReturn: boolean
  allowDelegate: boolean
  slaHours: number
}

const examinationApprovalStages = [
  { stepName: 'HOD Verification', approverRole: 'HEAD_OF_DEPARTMENT', requiredPermission: 'examinations:moderate', allowReturn: true, allowDelegate: true, slaHours: 48 },
  { stepName: 'Faculty/School Examination Coordination', approverRole: 'EXAMINATION_COORDINATOR', requiredPermission: 'examinations:moderate', allowReturn: true, allowDelegate: true, slaHours: 48 },
  { stepName: 'Dean Review', approverRole: 'DEAN', requiredPermission: 'examinations:moderate', allowReturn: true, allowDelegate: true, slaHours: 48 },
  { stepName: 'Central Examinations Approval', approverRole: 'EXAMINATION_OFFICER', requiredPermission: 'examinations:approve', allowReturn: true, allowDelegate: true, slaHours: 48 },
  { stepName: 'Registrar Publication', approverRole: 'ACADEMIC_REGISTRAR', requiredPermission: 'examinations:publish', allowReturn: true, allowDelegate: true, slaHours: 48 },
] satisfies ApprovalStepDraft[]
const genericApprovalStages = [
  { stepName: 'HOD Verification', approverRole: 'HEAD_OF_DEPARTMENT', requiredPermission: '', allowReturn: true, allowDelegate: true, slaHours: 48 },
  { stepName: 'Dean Review', approverRole: 'DEAN', requiredPermission: '', allowReturn: true, allowDelegate: true, slaHours: 48 },
] satisfies ApprovalStepDraft[]
const workflowPresets = [
  { code: 'EXAMINATIONS', label: 'Course result approvals', moduleKey: 'EXAMINATIONS', scopeLevel: 'SCHOOL', name: 'Examination Results Approval', steps: examinationApprovalStages },
  { code: 'FINANCE_ADJUSTMENT', label: 'Finance adjustments', moduleKey: 'FINANCE', scopeLevel: 'INSTITUTION', name: 'Finance Adjustment Approval', steps: [{ stepName: 'Finance Controller Review', approverRole: 'FINANCE_CONTROLLER', requiredPermission: 'finance:approve', allowReturn: false, allowDelegate: true, slaHours: 48 }] },
  { code: 'FINANCE_REFUND', label: 'Finance refunds', moduleKey: 'FINANCE', scopeLevel: 'INSTITUTION', name: 'Finance Refund Approval', steps: [{ stepName: 'Finance Controller Review', approverRole: 'FINANCE_CONTROLLER', requiredPermission: 'finance:approve', allowReturn: false, allowDelegate: true, slaHours: 48 }] },
  { code: 'PROCUREMENT_REQUISITION', label: 'Procurement requisitions', moduleKey: 'PROCUREMENT', scopeLevel: 'INSTITUTION', name: 'Procurement Requisition Approval', steps: [{ stepName: 'Procurement Review', approverRole: 'PROCUREMENT_APPROVER', requiredPermission: 'procurement:approve', allowReturn: false, allowDelegate: true, slaHours: 48 }] },
  { code: 'STAFF_LEAVE', label: 'Staff leave requests', moduleKey: 'HR', scopeLevel: 'INSTITUTION', name: 'Staff Leave Approval', steps: [{ stepName: 'Human Resources Review', approverRole: 'HUMAN_RESOURCES_OFFICER', requiredPermission: 'staff:write', allowReturn: false, allowDelegate: true, slaHours: 48 }] },
  { code: 'CUSTOM_GOVERNANCE', label: 'Custom governance process', moduleKey: 'GOVERNANCE', scopeLevel: 'INSTITUTION', name: 'Governance Approval', steps: genericApprovalStages },
]

const moduleApprovalDestinations: Record<string, { label: string; href: string }> = {
  COURSE_RESULT: { label: 'Examinations workspace', href: '/examinations/moderation' },
  FINANCE_ADJUSTMENT: { label: 'Finance workspace', href: '/finance/refunds' },
  REFUND: { label: 'Finance workspace', href: '/finance/refunds' },
  PROCUREMENT_REQUISITION: { label: 'Procurement workspace', href: '/procurement/requisitions' },
  STAFF_LEAVE_REQUEST: { label: 'Staff leave workspace', href: '/staff/leave' },
}

function tabFromPath(pathname: string): GovernanceTab {
  if (pathname.startsWith('/governance/dean-students')) return 'dean-students'
  if (pathname.startsWith('/governance/hod')) return 'hod'
  if (pathname.startsWith('/governance/coverage')) return 'coverage'
  if (pathname.startsWith('/governance/meetings')) return 'meetings'
  if (pathname.startsWith('/governance/approvals')) return 'approvals'
  if (pathname.startsWith('/governance/planning')) return 'planning'
  if (pathname.startsWith('/governance/research-advising')) return 'research-advising'
  return 'dean'
}

export function AcademicGovernance() {
  const { can } = useAppContext()
  const { pathname } = useLocation()
  const tab = tabFromPath(pathname)

  const [scope, setScope] = useState<ApiGovernanceScope | null>(null)
  const [workflowPreset, setWorkflowPreset] = useState('EXAMINATIONS')
  const [workflowCode, setWorkflowCode] = useState('RESULTS_APPROVAL')
  const [workflowName, setWorkflowName] = useState('Examination Results Approval')
  const [workflowUnitId, setWorkflowUnitId] = useState('')
  const [workflowSteps, setWorkflowSteps] = useState<ApprovalStepDraft[]>(examinationApprovalStages.map((step) => ({ ...step })))
  const [editingWorkflow, setEditingWorkflow] = useState<ApiApprovalWorkflow | null>(null)
  const [workflowScopeLevel, setWorkflowScopeLevel] = useState('SCHOOL')
  const [workflowModuleKey, setWorkflowModuleKey] = useState('EXAMINATIONS')
  const [selectedDeanUnitId, setSelectedDeanUnitId] = useState('')
  const [selectedHodUnitId, setSelectedHodUnitId] = useState('')
  const [selectedCampusId, setSelectedCampusId] = useState('')
  const [filterPeriodId, setFilterPeriodId] = useState('')
  const [filterDepartmentId, setFilterDepartmentId] = useState('')
  const [filterProgrammeId, setFilterProgrammeId] = useState('')
  const [filterAcademicLevel, setFilterAcademicLevel] = useState('')
  const [academicPeriods, setAcademicPeriods] = useState<ApiAcademicPeriod[]>([])
  const [deanData, setDeanData] = useState<ApiDeanDashboard | null>(null)
  const [deanStudentsData, setDeanStudentsData] = useState<ApiDeanOfStudentsDashboard | null>(null)
  const [hodData, setHodData] = useState<ApiHodDashboard | null>(null)
  const [coverage, setCoverage] = useState<ApiCourseCoverageRecord[]>([])
  const [meetings, setMeetings] = useState<ApiGovernanceMeeting[]>([])
  const [workflows, setWorkflows] = useState<ApiApprovalWorkflow[]>([])
  const [instances, setInstances] = useState<ApiApprovalInstance[]>([])
  const [delegations, setDelegations] = useState<ApiAuthorityDelegation[]>([])
  const [reportingLines, setReportingLines] = useState<ApiReportingRelationship[]>([])
  const [workPlans, setWorkPlans] = useState<ApiAcademicWorkPlan[]>([])
  const [accreditations, setAccreditations] = useState<ApiProgrammeAccreditation[]>([])
  const [staffDev, setStaffDev] = useState<ApiStaffDevelopmentRecord[]>([])
  const [resourceRequests, setResourceRequests] = useState<ApiUnitResourceRequest[]>([])
  const [risks, setRisks] = useState<ApiAcademicRisk[]>([])
  const [partnerships, setPartnerships] = useState<ApiAcademicPartnership[]>([])
  const [publications, setPublications] = useState<ApiResearchPublication[]>([])
  const [fundingRequests, setFundingRequests] = useState<ApiResearchFundingRequest[]>([])
  const [advisingCases, setAdvisingCases] = useState<ApiAcademicAdvisingCase[]>([])
  const [defences, setDefences] = useState<ApiProjectDefenceSchedule[]>([])
  const [researchProjects, setResearchProjects] = useState<ApiResearchProject[]>([])
  const [activeMeetingId, setActiveMeetingId] = useState<string | null>(null)
  const [minutesDraft, setMinutesDraft] = useState('')
  const [resolutionTitleDraft, setResolutionTitleDraft] = useState('')
  const [offerings, setOfferings] = useState<ApiCourseOffering[]>([])
  const [courseUnits, setCourseUnits] = useState<Awaited<ReturnType<typeof admissionsApi.academicCourses>>>([])
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [staffList, setStaffList] = useState<ApiStaff[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  const [search, setSearch] = useState('')
  const [statusFilter, setStatusFilter] = useState('')
  const [page, setPage] = useState(0)
  const [pageSize, setPageSize] = useState(10)
  const [approvalNotes, setApprovalNotes] = useState<Record<string, string>>({})
  const [approvalAttachments, setApprovalAttachments] = useState<Record<string, ApiApprovalAttachment[]>>({})
  const [approvalAttachmentLoading, setApprovalAttachmentLoading] = useState<Record<string, boolean>>({})
  const [approvalAttachmentErrors, setApprovalAttachmentErrors] = useState<Record<string, string>>({})
  const [expandedApprovalId, setExpandedApprovalId] = useState<string | null>(null)

  useEffect(() => {
    setPage(0)
    setSearch('')
    setStatusFilter('')
  }, [tab])

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    Promise.all([
      admissionsApi.governanceScope(),
      admissionsApi.academicProgrammes().catch(() => [] as ApiProgramme[]),
      admissionsApi.academicPeriods().catch(() => [] as ApiAcademicPeriod[]),
      admissionsApi.courseOfferings().catch(() => [] as ApiCourseOffering[]),
      admissionsApi.academicCourses().catch(() => []),
      admissionsApi.staff('', 0, 100).then((r) => r.content).catch(() => [] as ApiStaff[]),
    ])
      .then(([scopeRes, progRows, periodRows, offeringRows, courseRows, staffRows]) => {
        if (!active) return
        setScope(scopeRes)
        setProgrammes(progRows)
        setAcademicPeriods(periodRows)
        setOfferings(offeringRows)
        setCourseUnits(courseRows)
        setStaffList(staffRows)
        if (!selectedDeanUnitId && scopeRes.deanUnits[0]) setSelectedDeanUnitId(scopeRes.deanUnits[0].id)
        if (!selectedHodUnitId && scopeRes.hodUnits[0]) setSelectedHodUnitId(scopeRes.hodUnits[0].id)
      })
      .catch((err: unknown) => {
        if (active) setError(err instanceof Error ? err.message : 'Governance scope could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  useEffect(() => {
    if (!scope) return
    let active = true
    const loadTab = async () => {
      try {
        if (tab === 'dean') {
          const data = await admissionsApi.deanDashboard(selectedDeanUnitId || undefined, {
            academicPeriodId: filterPeriodId || undefined,
            departmentId: filterDepartmentId || undefined,
            programmeId: filterProgrammeId || undefined,
            academicLevel: filterAcademicLevel || undefined,
          })
          if (active) setDeanData(data)
        } else if (tab === 'dean-students') {
          const data = await admissionsApi.deanOfStudentsDashboard(selectedCampusId || undefined)
          if (active) setDeanStudentsData(data)
        } else if (tab === 'hod') {
          const data = await admissionsApi.hodDashboard(selectedHodUnitId || undefined, {
            academicPeriodId: filterPeriodId || undefined,
            programmeId: filterProgrammeId || undefined,
            academicLevel: filterAcademicLevel || undefined,
          })
          if (active) setHodData(data)
        } else if (tab === 'coverage') {
          const rows = await admissionsApi.courseCoverage()
          if (active) setCoverage(rows)
        } else if (tab === 'meetings') {
          const rows = await admissionsApi.governanceMeetings()
          if (active) setMeetings(rows)
        } else if (tab === 'approvals') {
          const [wfRows, instRows, delRows, repRows] = await Promise.all([
            admissionsApi.approvalWorkflows(),
            admissionsApi.approvalInstances(),
            admissionsApi.governanceDelegations(),
            admissionsApi.governanceReportingLines(),
          ])
          if (!active) return
          setWorkflows(wfRows)
          setInstances(instRows)
          setDelegations(delRows)
          setReportingLines(repRows)
        } else if (tab === 'planning') {
          const [planRows, accRows, devRows, resRows, riskRows] = await Promise.all([
            admissionsApi.academicWorkPlans(),
            admissionsApi.programmeAccreditations(),
            admissionsApi.staffDevelopmentRecords(),
            admissionsApi.unitResourceRequests(),
            admissionsApi.academicRisks(),
          ])
          if (!active) return
          setWorkPlans(planRows)
          setAccreditations(accRows)
          setStaffDev(devRows)
          setResourceRequests(resRows)
          setRisks(riskRows)
        } else if (tab === 'research-advising') {
          const [partRows, pubRows, fundRows, advRows, defRows, projRows] = await Promise.all([
            admissionsApi.academicPartnerships(),
            admissionsApi.researchPublications(),
            admissionsApi.researchFundingRequests(),
            admissionsApi.academicAdvisingCases(),
            admissionsApi.projectDefences(),
            admissionsApi.internshipResearchProjects().catch(() => [] as ApiResearchProject[]),
          ])
          if (!active) return
          setPartnerships(partRows)
          setPublications(pubRows)
          setFundingRequests(fundRows)
          setAdvisingCases(advRows)
          setDefences(defRows)
          setResearchProjects(projRows)
        }
      } catch (err: unknown) {
        if (active) toast.error(err instanceof Error ? err.message : 'Governance data could not be loaded.')
      }
    }
    void loadTab()
    return () => { active = false }
  }, [scope, tab, selectedDeanUnitId, selectedHodUnitId, selectedCampusId, filterPeriodId, filterDepartmentId, filterProgrammeId, filterAcademicLevel, reloadKey])

  if (!can('governance.view') && !can('dean.dashboard') && !can('hod.dashboard') && !can('administration.read')) {
    return <Card className="permission-empty"><h2>Permission required</h2><p>Your current role does not have access to academic governance.</p></Card>
  }

  const refresh = () => setReloadKey((k) => k + 1)
  const units = scope?.accessibleUnits ?? []
  const workflowUnitOptions = units.filter((unit) => unit.type === workflowScopeLevel)

  const submitCoverage = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.createCourseCoverage({
        offeringId: String(form.get('offeringId')),
        academicUnitId: String(form.get('academicUnitId')) || undefined,
        lecturerAccountId: String(form.get('lecturerAccountId')) || undefined,
        topicTitle: String(form.get('topicTitle')).trim(),
        plannedDate: String(form.get('plannedDate')),
        notes: String(form.get('notes')).trim() || undefined,
      })
      toast.success('Course coverage topic scheduled.')
      event.currentTarget.reset()
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not add coverage topic.')
    }
  }

  const markCoverage = async (row: ApiCourseCoverageRecord, status: string) => {
    const reason = status === 'DELAYED' || status === 'SKIPPED'
      ? await promptInput({
          title: status === 'DELAYED' ? 'Delay coverage topic' : 'Skip coverage topic',
          label: status === 'DELAYED' ? 'Reason for delay' : 'Reason topic was skipped',
          placeholder: 'Provide a clear reason for the academic record',
          confirmText: 'Update topic',
          tone: 'warning',
          multiline: true,
        })
      : undefined
    if ((status === 'DELAYED' || status === 'SKIPPED') && !reason?.trim()) return
    try {
      await admissionsApi.updateCourseCoverage(row.id, {
        status,
        actualDate: status === 'COVERED' ? new Date().toISOString().slice(0, 10) : undefined,
        delayReason: status === 'DELAYED' ? reason?.trim() : undefined,
        notes: status === 'SKIPPED' ? reason?.trim() : undefined,
      })
      toast.success(`Topic marked ${status.toLowerCase()}.`)
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not update coverage status.')
    }
  }

  const submitMeeting = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.createGovernanceMeeting({
        academicUnitId: String(form.get('academicUnitId')),
        scopeLevel: String(form.get('scopeLevel')),
        title: String(form.get('title')).trim(),
        scheduledAt: new Date(String(form.get('scheduledAt'))).toISOString(),
        location: String(form.get('location')).trim() || undefined,
        agenda: String(form.get('agenda')).trim() || undefined,
      })
      toast.success('Governance meeting scheduled.')
      event.currentTarget.reset()
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not schedule meeting.')
    }
  }

  const submitWorkflow = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    try {
      const steps = workflowSteps.map((step, index) => ({
        stepOrder: index + 1,
        stepName: step.stepName.trim(),
        approverRole: step.approverRole.trim(),
        requiredPermission: step.requiredPermission.trim() || undefined,
        allowReturn: step.allowReturn,
        allowDelegate: step.allowDelegate,
        slaHours: step.slaHours,
      }))
      if (editingWorkflow) {
        await admissionsApi.reviseApprovalWorkflow(editingWorkflow.id, {
          name: workflowName.trim(),
          sequential: true,
          steps,
        })
        toast.success(`Approval workflow saved as version ${editingWorkflow.version + 1}.`)
      } else {
        await admissionsApi.createApprovalWorkflow({
          code: workflowCode.trim(),
          name: workflowName.trim(),
          moduleKey: workflowModuleKey,
          scopeLevel: workflowScopeLevel,
          ...(workflowScopeLevel === 'INSTITUTION' ? {} : { academicUnitId: workflowUnitId }),
          sequential: true,
          steps,
        })
        toast.success('Approval workflow created.')
      }
      selectWorkflowPreset('EXAMINATIONS')
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not create approval workflow.')
    }
  }

  const selectWorkflowPreset = (code: string) => {
    const preset = workflowPresets.find((candidate) => candidate.code === code) ?? workflowPresets[0]
    setEditingWorkflow(null)
    setWorkflowPreset(preset.code)
    setWorkflowCode(preset.code === 'EXAMINATIONS' ? 'RESULTS_APPROVAL' : preset.code)
    setWorkflowName(preset.name)
    setWorkflowModuleKey(preset.moduleKey)
    setWorkflowScopeLevel(preset.scopeLevel)
    setWorkflowUnitId('')
    setWorkflowSteps(preset.steps.map((step) => ({ ...step })))
  }

  const editWorkflow = (workflow: ApiApprovalWorkflow) => {
    const preset = workflowPresets.find((candidate) => candidate.code === workflow.code)
      ?? (workflow.moduleKey === 'EXAMINATIONS' ? workflowPresets[0] : workflowPresets[workflowPresets.length - 1])
    const isExternalModuleFlow = ['FINANCE_ADJUSTMENT', 'FINANCE_REFUND', 'PROCUREMENT_REQUISITION', 'STAFF_LEAVE']
      .includes(workflow.code)
    setEditingWorkflow(workflow)
    setWorkflowPreset(preset.code)
    setWorkflowCode(workflow.code)
    setWorkflowName(workflow.name)
    setWorkflowModuleKey(workflow.moduleKey)
    setWorkflowScopeLevel(workflow.scopeLevel)
    setWorkflowUnitId(workflow.academicUnitId ?? '')
    setWorkflowSteps(workflow.steps.map((step) => ({
      stepName: step.stepName,
      approverRole: step.approverRole,
      requiredPermission: step.requiredPermission ?? '',
      allowReturn: isExternalModuleFlow ? false : step.allowReturn,
      allowDelegate: step.allowDelegate,
      slaHours: step.slaHours ?? 48,
    })))
  }

  const updateWorkflowStep = <K extends keyof ApprovalStepDraft>(
    index: number, field: K, value: ApprovalStepDraft[K],
  ) => setWorkflowSteps((current) => current.map((step, stepIndex) =>
    stepIndex === index ? { ...step, [field]: value } : step))

  const addWorkflowStep = () => setWorkflowSteps((current) => [...current, {
    stepName: `Approval Step ${current.length + 1}`,
    approverRole: 'APPROVER',
    requiredPermission: 'approval:act',
    allowReturn: workflowPreset === 'CUSTOM_GOVERNANCE',
    allowDelegate: true,
    slaHours: 48,
  }])

  const removeWorkflowStep = (index: number) => setWorkflowSteps((current) =>
    current.length > 1 ? current.filter((_, stepIndex) => stepIndex !== index) : current)

  const moveWorkflowStep = (index: number, offset: -1 | 1) => setWorkflowSteps((current) => {
    const target = index + offset
    if (target < 0 || target >= current.length) return current
    const reordered = [...current]
    ;[reordered[index], reordered[target]] = [reordered[target], reordered[index]]
    return reordered
  })

  const decideInstance = async (instance: ApiApprovalInstance, decision: 'APPROVE' | 'REJECT' | 'RETURN') => {
    const comment = approvalNotes[instance.id]?.trim()
    if (!comment) {
      toast.error('Enter a decision comment before acting.')
      return
    }
    try {
      await admissionsApi.decideApprovalInstance(instance.id, decision, comment)
      toast.success(`Request ${decision.toLowerCase()}ed.`)
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Decision could not be recorded.')
    }
  }

  const toggleApprovalDetails = async (instance: ApiApprovalInstance) => {
    if (expandedApprovalId === instance.id) {
      setExpandedApprovalId(null)
      return
    }
    setExpandedApprovalId(instance.id)
    setApprovalAttachmentLoading((current) => ({ ...current, [instance.id]: true }))
    setApprovalAttachmentErrors((current) => ({ ...current, [instance.id]: '' }))
    try {
      const rows = await admissionsApi.approvalAttachments(instance.id)
      setApprovalAttachments((current) => ({ ...current, [instance.id]: rows }))
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Approval attachments could not be loaded.'
      setApprovalAttachmentErrors((current) => ({ ...current, [instance.id]: message }))
      toast.error(message)
    } finally {
      setApprovalAttachmentLoading((current) => ({ ...current, [instance.id]: false }))
    }
  }

  const uploadApprovalAttachment = async (instanceId: string, file: File, input: HTMLInputElement) => {
    try {
      const uploaded = await admissionsApi.uploadApprovalAttachment(instanceId, file)
      setApprovalAttachments((current) => ({
        ...current,
        [instanceId]: [...(current[instanceId] ?? []), uploaded],
      }))
      input.value = ''
      toast.success('Attachment uploaded.')
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Approval attachment could not be uploaded.')
    }
  }

  const downloadApprovalAttachment = async (instanceId: string, attachment: ApiApprovalAttachment) => {
    try {
      const file = await admissionsApi.downloadApprovalAttachment(instanceId, attachment.id)
      const url = URL.createObjectURL(file)
      const link = document.createElement('a')
      link.href = url
      link.download = attachment.fileName
      link.click()
      URL.revokeObjectURL(url)
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Approval attachment could not be downloaded.')
    }
  }

  const submitDelegation = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.createGovernanceDelegation({
        delegateAccountId: String(form.get('delegateAccountId')),
        academicUnitId: String(form.get('academicUnitId')) || undefined,
        scopeType: String(form.get('scopeType')),
        permissions: String(form.get('permissions')).split(',').map((s) => s.trim()).filter(Boolean),
        reason: String(form.get('reason')).trim(),
        startsOn: String(form.get('startsOn')),
        endsOn: String(form.get('endsOn')),
      })
      toast.success('Authority delegation recorded.')
      event.currentTarget.reset()
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not create delegation.')
    }
  }

  const submitResourceRequest = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    const amountRaw = String(form.get('estimatedAmount') ?? '').trim()
    try {
      await admissionsApi.createUnitResourceRequest({
        academicUnitId: String(form.get('academicUnitId')),
        requestType: String(form.get('requestType')),
        title: String(form.get('title')).trim(),
        justification: String(form.get('justification')).trim(),
        estimatedAmount: amountRaw ? Number(amountRaw) : undefined,
        currency: String(form.get('currency')).trim() || undefined,
        priority: String(form.get('priority')),
      })
      toast.success('Department/School resource request submitted.')
      event.currentTarget.reset()
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not submit resource request.')
    }
  }

  const submitWorkPlan = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.createAcademicWorkPlan({
        academicUnitId: String(form.get('academicUnitId')),
        planType: String(form.get('planType')),
        title: String(form.get('title')).trim(),
        objectives: String(form.get('objectives')).trim(),
      })
      toast.success('Academic work plan created.')
      event.currentTarget.reset()
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not create work plan.')
    }
  }

  const submitAccreditation = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.createProgrammeAccreditation({
        programmeId: String(form.get('programmeId')),
        academicUnitId: String(form.get('academicUnitId')) || undefined,
        accreditingBody: String(form.get('accreditingBody')).trim(),
        referenceNumber: String(form.get('referenceNumber')).trim() || undefined,
        status: String(form.get('status')),
        expiresOn: String(form.get('expiresOn')) || undefined,
        nextReviewOn: String(form.get('nextReviewOn')) || undefined,
      })
      toast.success('Programme accreditation saved.')
      event.currentTarget.reset()
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not save accreditation.')
    }
  }

  const submitRisk = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    try {
      await admissionsApi.createAcademicRisk({
        academicUnitId: String(form.get('academicUnitId')),
        title: String(form.get('title')).trim(),
        category: String(form.get('category')),
        severity: String(form.get('severity')),
        mitigationPlan: String(form.get('mitigationPlan')).trim(),
        identifiedOn: String(form.get('identifiedOn')),
      })
      toast.success('Risk register entry recorded.')
      event.currentTarget.reset()
      refresh()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not add risk.')
    }
  }

  return <>
    <div className="admissions-page-actions-only">
      <div className="toolbar-actions">
        {scope && <Badge tone={scope.unrestricted ? 'info' : 'success'}>{scope.unrestricted ? 'Institution-wide oversight' : `Scoped to ${scope.accessibleUnits.length} unit(s) and ${scope.accessibleProgrammes.length} programme(s)`}</Badge>}
        <Button type="button" variant="outline" onClick={refresh}><RefreshCw size={14} /> Refresh</Button>
      </div>
    </div>

    <nav className="staff-workspace-nav" aria-label="Academic governance sections">
      <Link className={tab === 'dean' ? 'active' : ''} to="/governance"><Building2 size={15} />Dean of Faculty</Link>
      <Link className={tab === 'dean-students' ? 'active' : ''} to="/governance/dean-students"><UsersRound size={15} />Dean of Students</Link>
      <Link className={tab === 'hod' ? 'active' : ''} to="/governance/hod"><GraduationCap size={15} />HOD dashboard</Link>
      <Link className={tab === 'coverage' ? 'active' : ''} to="/governance/coverage"><BookOpen size={15} />Course coverage</Link>
      <Link className={tab === 'meetings' ? 'active' : ''} to="/governance/meetings"><CalendarClock size={15} />Meetings & resolutions</Link>
      <Link className={tab === 'approvals' ? 'active' : ''} to="/governance/approvals"><GitBranch size={15} />Approvals & delegations</Link>
      <Link className={tab === 'planning' ? 'active' : ''} to="/governance/planning"><Award size={15} />Planning, accreditation & risks</Link>
      <Link className={tab === 'research-advising' ? 'active' : ''} to="/governance/research-advising"><UsersRound size={15} />Research, advising & partnerships</Link>
    </nav>

    {error && <ErrorState title="Governance workspace unavailable" description={error} onRetry={refresh} />}
    {loading && <TableSkeleton rows={5} columns={6} label="Loading academic governance" />}

    {!loading && !error && tab === 'dean' && deanData && <>
      <div className="live-form-grid academic-list-filters">
        <label className="live-field">
          <span>Faculty / School scope</span>
          <select value={selectedDeanUnitId} onChange={(e) => setSelectedDeanUnitId(e.target.value)}>
            <option value="">All accessible Schools / Faculties</option>
            {(scope?.deanUnits.length ? scope.deanUnits : units).map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}
          </select>
        </label>
        <label className="live-field">
          <span>Academic year / semester</span>
          <select value={filterPeriodId} onChange={(e) => setFilterPeriodId(e.target.value)}>
            <option value="">All periods</option>
            {academicPeriods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}
          </select>
        </label>
        <label className="live-field">
          <span>Department</span>
          <select value={filterDepartmentId} onChange={(e) => setFilterDepartmentId(e.target.value)}>
            <option value="">All departments</option>
            {units.filter((u) => u.type === 'DEPARTMENT').map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}
          </select>
        </label>
        <label className="live-field">
          <span>Programme</span>
          <select value={filterProgrammeId} onChange={(e) => setFilterProgrammeId(e.target.value)}>
            <option value="">All programmes</option>
            {programmes.map((p) => <option key={p.id} value={p.id}>{p.code} · {p.name}</option>)}
          </select>
        </label>
        <label className="live-field">
          <span>Academic level (min years)</span>
          <select value={filterAcademicLevel} onChange={(e) => setFilterAcademicLevel(e.target.value)}>
            <option value="">All levels</option>
            <option value="1">Year 1+ (Certificate/Diploma/Degree)</option>
            <option value="2">Year 2+ (Diploma/Degree)</option>
            <option value="3">Year 3+ (Degree)</option>
            <option value="4">Year 4+ (Honours/Professional)</option>
          </select>
        </label>
      </div>
      <section className="stats-grid module-kpi-strip" aria-label="Dean KPIs">
        <KpiCard label="Departments" value={String(deanData.departmentCount)} detail={deanData.selectedUnitName} tone="blue" icon={Building2} />
        <KpiCard label="Academic staff" value={String(deanData.academicStaffCount)} detail="Active in School" tone="teal" icon={UsersRound} />
        <KpiCard label="Students" value={String(deanData.studentCount)} detail={`${deanData.programmeCount} programmes`} tone="purple" icon={GraduationCap} />
        <KpiCard label="Pending approvals" value={String(deanData.pendingApprovalsCount)} detail={`${deanData.openResourceRequestsCount} resource requests`} tone="amber" icon={ClipboardCheck} />
        <KpiCard label="Accreditation alerts" value={String(deanData.expiringAccreditationsCount)} detail="Expiring or pending renewal" tone={deanData.expiringAccreditationsCount > 0 ? 'amber' : 'teal'} icon={ShieldCheck} />
      </section>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Department performance comparison</h4><p>{deanData.departments.length} departments in scope</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Department</th><th>Staff</th><th>Students</th><th>Programmes</th><th>Offerings</th><th>Pending results</th><th>Coverage %</th><th>Open requests</th></tr></thead>
          <tbody>
            {deanData.departments.length ? deanData.departments.map((d) => <tr key={d.departmentId}>
              <td><strong>{d.code} · {d.name}</strong></td><td>{d.staffCount}</td><td>{d.studentCount}</td><td>{d.programmeCount}</td>
              <td>{d.offeringCount}</td><td>{d.pendingResultsCount}</td><td>{d.coverageRatePercent}%</td><td>{d.openResourceRequests}</td>
            </tr>) : <TableEmptyRow colSpan={8} message="No departments found in the selected School scope." />}
          </tbody>
        </table></div>
      </Card>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>School-wide lecturer workload alerts</h4><p>{deanData.workloadAlerts.length} active staff monitored</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Staff</th><th>Unit</th><th>Planned hours</th><th>Active offerings</th><th>Status</th></tr></thead>
          <tbody>
            {deanData.workloadAlerts.length ? deanData.workloadAlerts.map((w) => <tr key={w.accountId}>
              <td><strong>{w.staffName}</strong><small>{w.employeeNumber}</small></td>
              <td>{w.unitName || '—'}</td><td>{w.plannedHours}</td><td>{w.activeOfferings}</td>
              <td><Badge tone={w.flag === 'OVERLOADED' ? 'danger' : w.flag === 'UNDERUTILISED' ? 'warning' : 'success'}>{w.flag}</Badge></td>
            </tr>) : <TableEmptyRow colSpan={5} message="No staff workload records in scope." />}
          </tbody>
        </table></div>
      </Card>
    </>}

    {!loading && !error && tab === 'dean-students' && deanStudentsData && <>
      <div className="live-form-grid academic-list-filters">
        <label className="live-field">
          <span>Campus scope</span>
          <select value={selectedCampusId} onChange={(e) => setSelectedCampusId(e.target.value)}>
            <option value="">All campuses</option>
            {deanStudentsData.campuses.map((c) => <option key={c.id} value={c.id}>{c.code} · {c.name}</option>)}
          </select>
        </label>
      </div>
      <section className="stats-grid module-kpi-strip" aria-label="Dean of Students KPIs">
        <KpiCard label="Enrolled students" value={String(deanStudentsData.totalStudents)} detail={deanStudentsData.selectedCampusName} tone="blue" icon={GraduationCap} />
        <KpiCard label="Open welfare cases" value={String(deanStudentsData.openWelfareCases)} detail="Counselling, accommodation & support" tone="amber" icon={ShieldCheck} />
        <KpiCard label="Advising cases" value={String(deanStudentsData.openAdvisingCases)} detail="Probation, retakes & appeals" tone="purple" icon={UsersRound} />
        <KpiCard label="Active internships" value={String(deanStudentsData.activeInternships)} detail="Industrial training placements" tone="teal" icon={Building2} />
        <KpiCard label="Pending clearances" value={String(deanStudentsData.pendingClearances)} detail="Library & exit clearances" tone="amber" icon={ClipboardCheck} />
      </section>
      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Students by campus</h4><p>{deanStudentsData.campusBreakdown.length} active campuses</p></div></div>
          <div className="table-responsive"><table className="data-table live-data-table">
            <thead><tr><th>Campus</th><th>Code</th><th>Students</th></tr></thead>
            <tbody>{deanStudentsData.campusBreakdown.length ? deanStudentsData.campusBreakdown.map((c) => <tr key={c.campusId}>
              <td><strong>{c.name}</strong></td><td className="reference-code">{c.code}</td><td>{c.studentCount}</td>
            </tr>) : <TableEmptyRow colSpan={3} message="No campus student breakdown available." />}</tbody>
          </table></div>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Recent student welfare cases</h4><p>{deanStudentsData.recentWelfareCases.length} latest cases</p></div></div>
          <div className="table-responsive"><table className="data-table live-data-table">
            <thead><tr><th>Reference</th><th>Title</th><th>Status</th></tr></thead>
            <tbody>{deanStudentsData.recentWelfareCases.length ? deanStudentsData.recentWelfareCases.map((w) => <tr key={w.id}>
              <td className="reference-code">{w.reference}</td><td>{w.title}</td><td><Badge tone={w.status === 'RESOLVED' || w.status === 'CLOSED' ? 'success' : 'warning'}>{w.status}</Badge></td>
            </tr>) : <TableEmptyRow colSpan={3} message="No welfare cases recorded." />}</tbody>
          </table></div>
        </Card>
      </div>
    </>}

    {!loading && !error && tab === 'hod' && hodData && <>
      <div className="live-form-grid academic-list-filters">
        <label className="live-field">
          <span>Department scope</span>
          <select value={selectedHodUnitId} onChange={(e) => setSelectedHodUnitId(e.target.value)}>
            <option value="">All accessible Departments</option>
            {(scope?.hodUnits.length ? scope.hodUnits : units).map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}
          </select>
        </label>
        <label className="live-field">
          <span>Academic year / semester</span>
          <select value={filterPeriodId} onChange={(e) => setFilterPeriodId(e.target.value)}>
            <option value="">All periods</option>
            {academicPeriods.map((p) => <option key={p.id} value={p.id}>{p.academicYear} · {p.semester.replace(/_/g, ' ')}</option>)}
          </select>
        </label>
        <label className="live-field">
          <span>Programme</span>
          <select value={filterProgrammeId} onChange={(e) => setFilterProgrammeId(e.target.value)}>
            <option value="">All programmes</option>
            {programmes.map((p) => <option key={p.id} value={p.id}>{p.code} · {p.name}</option>)}
          </select>
        </label>
        <label className="live-field">
          <span>Academic level</span>
          <select value={filterAcademicLevel} onChange={(e) => setFilterAcademicLevel(e.target.value)}>
            <option value="">All levels</option>
            <option value="1">Year 1+</option>
            <option value="2">Year 2+</option>
            <option value="3">Year 3+</option>
            <option value="4">Year 4+</option>
          </select>
        </label>
      </div>
      <section className="stats-grid module-kpi-strip" aria-label="HOD KPIs">
        <KpiCard label="Students" value={String(hodData.studentCount)} detail={hodData.selectedUnitName} tone="blue" icon={GraduationCap} />
        <KpiCard label="Lecturers" value={String(hodData.lecturerCount)} detail={`${hodData.offeringCount} active offerings`} tone="teal" icon={UsersRound} />
        <KpiCard label="Results verification" value={String(hodData.pendingResultVerificationCount)} detail={`${hodData.returnedResultCount} returned`} tone="amber" icon={ClipboardCheck} />
        <KpiCard label="Course coverage" value={`${hodData.coverageRatePercent}%`} detail={`${hodData.openResourceRequestsCount} open requests`} tone="purple" icon={BookOpen} />
      </section>
      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Department lecturer workload</h4><p>{hodData.lecturerWorkloads.length} lecturers</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Lecturer</th><th>Employee #</th><th>Planned hours</th><th>Active offerings</th><th>Status</th></tr></thead>
          <tbody>
            {hodData.lecturerWorkloads.length ? hodData.lecturerWorkloads.map((w) => <tr key={w.accountId}>
              <td><strong>{w.staffName}</strong></td><td className="reference-code">{w.employeeNumber}</td>
              <td>{w.plannedHours}</td><td>{w.activeOfferings}</td>
              <td><Badge tone={w.flag === 'OVERLOADED' ? 'danger' : w.flag === 'UNDERUTILISED' ? 'warning' : 'success'}>{w.flag}</Badge></td>
            </tr>) : <TableEmptyRow colSpan={5} message="No departmental lecturer workload records found." />}
          </tbody>
        </table></div>
      </Card>
    </>}

    {!loading && !error && tab === 'coverage' && <>
      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Schedule syllabus topic</h4><p>Track topics scheduled, covered, and delayed across course offerings.</p></div></div>
        <form className="modal-form-grid" onSubmit={(e) => void submitCoverage(e)}>
          <label>Course offering<select name="offeringId" required><option value="">Select offering</option>{offerings.map((o) => {
            const course = courseUnits.find((row) => row.id === o.courseUnitId)
            return <option key={o.id} value={o.id}>{course ? `${course.code} · ${course.title}` : o.courseUnitId} ({o.cohort ?? 'Standard'})</option>
          })}</select></label>
          <label>Academic unit<select name="academicUnitId"><option value="">Unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
          <label>Lecturer<select name="lecturerAccountId"><option value="">Assign lecturer</option>{staffList.map((s) => <option key={s.id} value={s.id}>{s.firstName} {s.lastName}</option>)}</select></label>
          <label>Topic title<input name="topicTitle" maxLength={180} required /></label>
          <label>Planned date<input name="plannedDate" type="date" required /></label>
          <label>Notes<input name="notes" maxLength={500} /></label>
          <div className="modal-form-wide"><Button type="submit">Add coverage topic</Button></div>
        </form>
      </Card>
      {(() => {
        const filtered = coverage.filter((c) => {
          const q = search.trim().toLowerCase()
          return (!q || c.topicTitle.toLowerCase().includes(q) || c.offeringLabel.toLowerCase().includes(q))
            && (!statusFilter || c.status === statusFilter)
        })
        const paged = filtered.slice(page * pageSize, page * pageSize + pageSize)
        return <><div className="table-filter-row">
<div className="live-form-grid academic-list-filters">
<label className="live-field"><span>Search</span><input value={search} onChange={(e) => { setSearch(e.target.value); setPage(0) }} placeholder="Search offering or topic" /></label>
<label className="live-field"><span>Status</span><select value={statusFilter} onChange={(e) => { setStatusFilter(e.target.value); setPage(0) }}><option value="">All statuses</option><option value="SCHEDULED">Scheduled</option><option value="COVERED">Covered</option><option value="DELAYED">Delayed</option><option value="SKIPPED">Skipped</option></select></label>
</div>
</div><Card className="live-table-card">
          <div className="table-card-head"><div><h4>Course coverage records</h4><p>{filtered.length} matching of {coverage.length} topics</p></div><Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.notifyDelayedCourseCoverage().then((res) => { toast.success(`${res.flaggedCount} overdue topic(s) flagged as delayed.`); refresh() })}>Flag delayed topics</Button></div>
          <div className="table-responsive"><table className="data-table live-data-table">
            <thead><tr><th>Offering</th><th>Topic</th><th>Lecturer</th><th>Planned</th><th>Actual</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>{paged.length ? paged.map((row) => <tr key={row.id}>
              <td>{row.offeringLabel}</td><td><strong>{row.topicTitle}</strong>{row.delayReason && <small>{row.delayReason}</small>}</td>
              <td>{row.lecturerName || '—'}</td><td>{row.plannedDate}</td><td>{row.actualDate ?? '—'}</td>
              <td><Badge tone={row.status === 'COVERED' ? 'success' : row.status === 'DELAYED' ? 'danger' : 'warning'}>{row.status}</Badge></td>
              <td><TableRowActions actions={[
                { label: 'Mark topic covered', icon: CheckCircle2, tone: 'success', confirmMessage: `Mark "${row.topicTitle}" as covered?`, onClick: () => void markCoverage(row, 'COVERED') },
                { label: 'Mark topic delayed', icon: Clock3, tone: 'warning', confirmMessage: `Mark "${row.topicTitle}" as delayed?`, onClick: () => void markCoverage(row, 'DELAYED') },
                { label: 'Mark topic skipped', icon: Ban, tone: 'danger', confirmMessage: `Mark "${row.topicTitle}" as skipped?`, onClick: () => void markCoverage(row, 'SKIPPED') },
              ]} /></td>
            </tr>) : <TableEmptyRow colSpan={7} message="No course coverage records match." />}</tbody>
          </table></div>
          <TablePagination page={page} pageSize={pageSize} total={filtered.length} onPageChange={setPage} onPageSizeChange={(s) => { setPageSize(s); setPage(0) }} />
        </Card></>
      })()}
    </>}

    {!loading && !error && tab === 'meetings' && <>
      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Schedule School or Department meeting</h4><p>Capture agendas, minutes, attendance, and tracked resolutions.</p></div></div>
        <form className="modal-form-grid" onSubmit={(e) => void submitMeeting(e)}>
          <label>Academic unit<select name="academicUnitId" required><option value="">Select unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
          <label>Scope<select name="scopeLevel"><option value="DEPARTMENT">Department meeting</option><option value="SCHOOL">School / Faculty board</option></select></label>
          <label>Meeting title<input name="title" maxLength={180} required /></label>
          <label>Date & time<input name="scheduledAt" type="datetime-local" required /></label>
          <label>Location<input name="location" maxLength={140} /></label>
          <label className="modal-form-wide">Agenda<textarea name="agenda" rows={2} maxLength={2000} /></label>
          <div className="modal-form-wide"><Button type="submit">Schedule meeting</Button></div>
        </form>
      </Card>
      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Meetings & resolutions</h4><p>{meetings.length} recorded meetings</p></div></div>
        {meetings.length ? meetings.map((m) => <div className="reports-schedule-row" key={m.id}>
          <div className="governance-meeting-copy">
            <strong>{m.title}</strong> <Badge tone="info">{m.scopeLevel}</Badge> <Badge tone={m.status === 'MINUTES_APPROVED' ? 'success' : 'warning'}>{m.status}</Badge>
            <small>{m.unitName} · {new Date(m.scheduledAt).toLocaleString()} {m.location ? `· ${m.location}` : ''}</small>
            {m.agenda && <small>Agenda: {m.agenda}</small>}
            {m.minutes && <small>Minutes: {m.minutes}</small>}
            {m.resolutions.length > 0 && <small>{m.resolutions.length} resolution(s): {m.resolutions.map((r) => `${r.resolutionNumber} (${r.status})`).join(', ')}</small>}
            {activeMeetingId === m.id && <div className="modal-form-grid governance-inline-panel">
              <label className="modal-form-wide">Minutes<textarea rows={2} value={minutesDraft} onChange={(e) => setMinutesDraft(e.target.value)} /></label>
              <div className="toolbar-actions"><Button type="button" size="sm" onClick={() => {
                if (!minutesDraft.trim()) return
                void admissionsApi.recordGovernanceMinutes(m.id, { minutes: minutesDraft.trim(), status: 'MINUTES_APPROVED' })
                  .then(() => { toast.success('Minutes recorded.'); setActiveMeetingId(null); refresh() })
              }}>Save minutes</Button></div>
              <label>New resolution title<input value={resolutionTitleDraft} onChange={(e) => setResolutionTitleDraft(e.target.value)} /></label>
              <div className="toolbar-actions"><Button type="button" size="sm" variant="outline" onClick={() => {
                if (!resolutionTitleDraft.trim()) return
                void admissionsApi.addGovernanceResolution(m.id, { resolutionNumber: `RES-${m.resolutions.length + 1}`, title: resolutionTitleDraft.trim() })
                  .then(() => { toast.success('Resolution added.'); setResolutionTitleDraft(''); refresh() })
              }}>Add resolution</Button><Button type="button" size="sm" variant="ghost" onClick={() => setActiveMeetingId(null)}>Close</Button></div>
            </div>}
          </div>
          <div className="toolbar-actions">
            <Button type="button" size="sm" variant="outline" onClick={() => { setActiveMeetingId(activeMeetingId === m.id ? null : m.id); setMinutesDraft(m.minutes ?? ''); setResolutionTitleDraft('') }}><FileText size={13} />{activeMeetingId === m.id ? 'Hide editor' : 'Minutes & resolutions'}</Button>
          </div>
        </div>) : <EmptyNotice>No governance meetings scheduled yet.</EmptyNotice>}
      </Card>
    </>}

    {!loading && !error && tab === 'approvals' && <>
      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Central SOP workflow configuration</h4><p>Use module starting templates, edit sequential stages, and bind academic workflows to a unit. Revisions apply to new requests; in-progress requests retain their original version.</p></div></div>
          {(can('administration.manage') || can('approval.configure')) ? <form className="modal-form-grid" onSubmit={(event) => void submitWorkflow(event)}>
            <label>SOP template<select value={workflowPreset} disabled={Boolean(editingWorkflow)} onChange={(event) => selectWorkflowPreset(event.target.value)}>
              {workflowPresets.map((preset) => <option key={preset.code} value={preset.code}>{preset.label}</option>)}
            </select></label>
            <label>Workflow code<input value={workflowCode} onChange={(event) => setWorkflowCode(event.target.value)} readOnly={Boolean(editingWorkflow) || !['EXAMINATIONS', 'CUSTOM_GOVERNANCE'].includes(workflowPreset)} required /></label>
            <label>Name<input value={workflowName} onChange={(event) => setWorkflowName(event.target.value)} required /></label>
            <label>Module<input value={workflowModuleKey} readOnly /></label>
            <label>Scope level<select value={workflowScopeLevel} disabled={Boolean(editingWorkflow) || !['EXAMINATIONS', 'CUSTOM_GOVERNANCE'].includes(workflowPreset)} onChange={(event) => {
              setWorkflowScopeLevel(event.target.value)
              setWorkflowUnitId('')
            }}>
              {workflowPreset === 'EXAMINATIONS'
                ? <><option value="FACULTY">Faculty</option><option value="SCHOOL">School</option></>
                : <><option value="INSTITUTION">Institution</option><option value="FACULTY">Faculty</option><option value="SCHOOL">School</option><option value="DEPARTMENT">Department</option></>}
            </select></label>
            {workflowScopeLevel !== 'INSTITUTION' && <label>Academic unit<select value={workflowUnitId} disabled={Boolean(editingWorkflow)} required onChange={(event) => {
              const unitId = event.target.value
              setWorkflowUnitId(unitId)
              if (workflowPreset === 'EXAMINATIONS' && unitId) {
                const unit = workflowUnitOptions.find((candidate) => candidate.id === unitId)
                if (unit) setWorkflowCode(`RESULTS_${unit.code.replace(/[^A-Za-z0-9]+/g, '_')}`.slice(0, 60).toUpperCase())
              }
            }}>
              <option value="">Select {workflowScopeLevel.toLowerCase()}</option>
              {workflowUnitOptions.map((unit) => <option key={unit.id} value={unit.id}>{unit.code} · {unit.name}</option>)}
            </select></label>}
            {workflowSteps.map((step, index) => <fieldset className="modal-form-wide modal-form-grid" key={`${editingWorkflow?.version ?? 'draft'}-${index}`}>
              <legend>Step {index + 1}</legend>
              <label>Step name<input value={step.stepName} onChange={(event) => updateWorkflowStep(index, 'stepName', event.target.value)} required /></label>
              <label>Approver role code<input value={step.approverRole} onChange={(event) => updateWorkflowStep(index, 'approverRole', event.target.value.toUpperCase())} required /></label>
              <label>Required permission<input value={step.requiredPermission} onChange={(event) => updateWorkflowStep(index, 'requiredPermission', event.target.value)} placeholder="Optional if role alone is sufficient" /></label>
              <label>SLA hours<input type="number" min="1" value={step.slaHours} onChange={(event) => updateWorkflowStep(index, 'slaHours', Number(event.target.value))} required /></label>
              <label>Allow return<input type="checkbox" checked={step.allowReturn} disabled={['FINANCE_ADJUSTMENT', 'FINANCE_REFUND', 'PROCUREMENT_REQUISITION', 'STAFF_LEAVE'].includes(workflowPreset)} onChange={(event) => updateWorkflowStep(index, 'allowReturn', event.target.checked)} /></label>
              <label>Allow delegation<input type="checkbox" checked={step.allowDelegate} onChange={(event) => updateWorkflowStep(index, 'allowDelegate', event.target.checked)} /></label>
              {workflowPreset !== 'EXAMINATIONS' && <div className="modal-form-wide">
                <Button type="button" variant="outline" disabled={index === 0} onClick={() => moveWorkflowStep(index, -1)}>Move up</Button>
                <Button type="button" variant="outline" disabled={index === workflowSteps.length - 1} onClick={() => moveWorkflowStep(index, 1)}>Move down</Button>
                <Button type="button" variant="outline" disabled={workflowSteps.length === 1} onClick={() => removeWorkflowStep(index)}>Remove step</Button>
              </div>}
            </fieldset>)}
            {workflowPreset !== 'EXAMINATIONS' && <div className="modal-form-wide"><Button type="button" variant="outline" onClick={addWorkflowStep}>Add approval step</Button></div>}
            <div className="modal-form-wide">
              <Button type="submit">{editingWorkflow ? `Save version ${editingWorkflow.version + 1}` : 'Create workflow'}</Button>
              {editingWorkflow && <Button type="button" variant="outline" onClick={() => selectWorkflowPreset('EXAMINATIONS')}>Cancel revision</Button>}
            </div>
          </form> : <p className="application-details-empty">Workflow configuration is restricted to institution-wide administrators. You can review workflows available to your scope below.</p>}
          {workflows.map((workflow) => {
            const unit = units.find((candidate) => candidate.id === workflow.academicUnitId)
            const unitLabel = workflow.academicUnitId
              ? unit ? `${unit.code} · ${unit.name}` : `${workflow.scopeLevel} (${workflow.academicUnitId})`
              : 'Institution-wide'
            return <div className="role-approval-item" key={workflow.id}>
              <div><strong>{workflow.name}</strong> <Badge tone={workflow.active ? 'success' : 'warning'}>{workflow.active ? 'Active' : 'Inactive'}</Badge></div>
              <small>{workflow.moduleKey} · {unitLabel} · {workflow.steps.length} steps · Version {workflow.version}</small>
              {(can('administration.manage') || can('approval.configure')) && workflow.active && <Button type="button" variant="outline" size="sm" onClick={() => editWorkflow(workflow)}>Revise for future requests</Button>}
            </div>
          })}
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Temporary authority delegation</h4><p>Delegate unit-scoped permissions with mandatory start/end dates.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void submitDelegation(e)}>
            <label>Delegate staff<select name="delegateAccountId" required><option value="">Select staff</option>{staffList.map((s) => <option key={s.id} value={s.id}>{s.firstName} {s.lastName}</option>)}</select></label>
            <label>Academic unit<select name="academicUnitId"><option value="">Institution / All</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
            <label>Scope<select name="scopeType"><option value="DEPARTMENT">Department</option><option value="FACULTY">Faculty / School</option><option value="PROGRAMME">Programme</option></select></label>
            <label>Permissions (comma-separated)<input name="permissions" defaultValue="governance:approve,approval:act" required /></label>
            <label>Starts on<input name="startsOn" type="date" required /></label>
            <label>Ends on<input name="endsOn" type="date" required /></label>
            <label className="modal-form-wide">Reason<input name="reason" maxLength={500} required /></label>
            <div className="modal-form-wide"><Button type="submit">Grant temporary delegation</Button></div>
          </form>
        </Card>
      </div>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Approval queue ({instances.length} total · {instances.filter((i) => i.status === 'PENDING').length} pending)</h4><p>Configured workflows: {workflows.length}. Requesters cannot approve their own submissions.</p></div></div>
        {instances.length ? instances.map((inst) => <div className="role-approval-item" key={inst.id}>
          <div><strong>{inst.title}</strong> <Badge tone={inst.status === 'APPROVED' ? 'success' : inst.status === 'REJECTED' ? 'danger' : 'warning'}>{inst.status}</Badge>
            {inst.slaEscalatedAt && inst.status === 'PENDING' && <Badge tone="danger">SLA breached</Badge>}</div>
          <small>{inst.workflowName} · Version {inst.workflowVersion} · Step {inst.currentStepOrder}: {inst.currentStepName} · Requested by {inst.requesterName} {inst.unitName ? `· ${inst.unitName}` : ''}</small>
          {inst.summary && <small>{inst.summary}</small>}
          <div className="toolbar-actions">
            <Button type="button" size="sm" variant="outline" onClick={() => void toggleApprovalDetails(inst)}>
              {expandedApprovalId === inst.id ? 'Hide history & files' : 'History & files'}
            </Button>
          </div>
          {expandedApprovalId === inst.id && <div className="governance-inline-panel">
            <strong>Decision history</strong>
            {inst.actions.length ? inst.actions.map((action) => <div className="reports-schedule-row" key={action.id}>
              <div><Badge tone={action.decision === 'APPROVE' ? 'success' : action.decision === 'REJECT' ? 'danger' : 'info'}>{action.decision}</Badge>
                <small>{action.actorName} · {new Date(action.actedAt).toLocaleString()}</small>
                {action.comment && <small>{action.comment}</small>}
              </div>
            </div>) : <small>No history recorded.</small>}
            <strong>Attachments</strong>
            {approvalAttachmentLoading[inst.id] ? <small>Loading attachments…</small>
              : approvalAttachmentErrors[inst.id] ? <small role="alert">{approvalAttachmentErrors[inst.id]}</small>
                : (approvalAttachments[inst.id] ?? []).length ? (approvalAttachments[inst.id] ?? []).map((attachment) => <div className="reports-schedule-row" key={attachment.id}>
              <div><strong>{attachment.fileName}</strong><small>{(attachment.size / 1024).toFixed(1)} KB · {new Date(attachment.uploadedAt).toLocaleString()}</small></div>
              <Button type="button" size="sm" variant="outline" onClick={() => void downloadApprovalAttachment(inst.id, attachment)}>Download</Button>
            </div>) : <small>No attachments uploaded.</small>}
            {(can('governance.write') || can('governance.approve') || can('approval.act') || can('administration.manage')) && <label>
              Add attachment<input type="file" accept=".pdf,.png,.jpg,.jpeg" onChange={(event) => {
                const file = event.currentTarget.files?.[0]
                if (file) void uploadApprovalAttachment(inst.id, file, event.currentTarget)
              }} />
            </label>}
          </div>}
          {inst.status === 'PENDING' && (moduleApprovalDestinations[inst.entityType]
            ? <div className="staff-decision-controls"><small>Use the module workspace so its business record and approval stage stay in sync.</small>
              <Link className="ui-button ui-button-outline ui-button-sm" to={moduleApprovalDestinations[inst.entityType].href}>Open {moduleApprovalDestinations[inst.entityType].label}</Link>
            </div>
            : <div className="staff-decision-controls">
              <input placeholder="Decision comment" value={approvalNotes[inst.id] ?? ''} onChange={(e) => setApprovalNotes((prev) => ({ ...prev, [inst.id]: e.target.value }))} />
              <div className="toolbar-actions">
                <Button type="button" size="sm" onClick={() => void decideInstance(inst, 'APPROVE')}>Approve</Button>
                <Button type="button" size="sm" variant="outline" onClick={() => void decideInstance(inst, 'RETURN')}>Return</Button>
                <Button type="button" size="sm" variant="ghost" onClick={() => void decideInstance(inst, 'REJECT')}>Reject</Button>
              </div>
            </div>)}
        </div>) : <EmptyNotice>No approval requests in queue.</EmptyNotice>}
      </Card>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Active delegations & reporting lines</h4><p>{delegations.length} delegations · {reportingLines.length} reporting lines</p></div></div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.createGovernanceReportingLine({
            subordinateAccountId: String(form.get('subordinateAccountId')),
            supervisorAccountId: String(form.get('supervisorAccountId')),
            academicUnitId: String(form.get('academicUnitId')) || undefined,
            relationshipType: String(form.get('relationshipType')),
            startsOn: String(form.get('startsOn')),
          }).then(() => { toast.success('Reporting line added.'); e.currentTarget.reset(); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not add reporting line.'))
        }}>
          <label>Subordinate<select name="subordinateAccountId" required><option value="">Select staff</option>{staffList.map((s) => <option key={s.id} value={s.id}>{s.firstName} {s.lastName}</option>)}</select></label>
          <label>Reports to<select name="supervisorAccountId" required><option value="">Select supervisor</option>{staffList.map((s) => <option key={s.id} value={s.id}>{s.firstName} {s.lastName}</option>)}</select></label>
          <label>Unit<select name="academicUnitId"><option value="">All / Institution</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
          <label>Line type<select name="relationshipType"><option value="ACADEMIC_LINE">Academic line</option><option value="ADMINISTRATIVE_LINE">Administrative line</option></select></label>
          <label>Effective from<input name="startsOn" type="date" required /></label>
          <div className="toolbar-actions"><Button type="submit" size="sm">Add reporting line</Button></div>
        </form>
        {reportingLines.length > 0 && <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Staff</th><th>Reports to</th><th>Unit</th><th>Type</th><th>Effective</th></tr></thead><tbody>
          {reportingLines.map((r) => <tr key={r.id}><td>{r.subordinateName}</td><td>{r.supervisorName}</td><td>{r.unitName ?? '—'}</td><td>{r.relationshipType}</td><td>{r.startsOn}</td></tr>)}
        </tbody></table></div>}
        {delegations.length ? delegations.map((d) => <div className="reports-schedule-row" key={d.id}>
          <div><strong>{d.delegatorName} → {d.delegateName}</strong> <Badge tone={d.active ? 'success' : 'neutral'}>{d.active ? 'Active' : 'Revoked'}</Badge>
            <small>{d.scopeType} {d.unitName ? `(${d.unitName})` : ''} · {d.startsOn} to {d.endsOn} · {d.permissions.join(', ')}</small>
            <small>{d.reason}</small>
          </div>
          {d.active && <Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.revokeGovernanceDelegation(d.id).then(() => { toast.success('Delegation revoked.'); refresh() })}>Revoke</Button>}
        </div>) : <EmptyNotice>No temporary delegations recorded.</EmptyNotice>}
      </Card>
    </>}

    {!loading && !error && tab === 'planning' && <>
      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Department / School resource & budget request</h4><p>Submit equipment, budget, facility, or recruitment requests.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void submitResourceRequest(e)}>
            <label>Academic unit<select name="academicUnitId" required><option value="">Select unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
            <label>Type<select name="requestType"><option value="BUDGET">Budget</option><option value="EQUIPMENT">Equipment / Lab</option><option value="FACILITY">Classroom / Facility</option><option value="STAFF_RECRUITMENT">Staff Recruitment</option></select></label>
            <label>Title<input name="title" maxLength={180} required /></label>
            <label>Priority<select name="priority"><option value="MEDIUM">Medium</option><option value="HIGH">High</option><option value="CRITICAL">Critical</option><option value="LOW">Low</option></select></label>
            <label>Estimated amount<input name="estimatedAmount" type="number" min="0" step="0.01" /></label>
            <label>Currency<input name="currency" defaultValue="UGX" maxLength={3} /></label>
            <label className="modal-form-wide">Justification<textarea name="justification" rows={2} maxLength={1000} required /></label>
            <div className="modal-form-wide"><Button type="submit">Submit request</Button></div>
          </form>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Programme accreditation tracking</h4><p>Monitor regulator status, expiry, and review dates.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void submitAccreditation(e)}>
            <label>Programme<select name="programmeId" required><option value="">Select programme</option>{programmes.map((p) => <option key={p.id} value={p.id}>{p.code} · {p.name}</option>)}</select></label>
            <label>Unit<select name="academicUnitId"><option value="">Select unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
            <label>Accrediting body<input name="accreditingBody" defaultValue="NCHE" required /></label>
            <label>Reference #<input name="referenceNumber" maxLength={80} /></label>
            <label>Status<select name="status"><option value="ACCREDITED">Accredited</option><option value="PROVISIONAL">Provisional</option><option value="PENDING_RENEWAL">Pending renewal</option><option value="EXPIRED">Expired</option></select></label>
            <label>Expires on<input name="expiresOn" type="date" /></label>
            <div className="modal-form-wide"><Button type="submit">Save accreditation</Button></div>
          </form>
        </Card>
      </div>

      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Academic work plan</h4><p>{workPlans.length} School/Department plans</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void submitWorkPlan(e)}>
            <label>Academic unit<select name="academicUnitId" required><option value="">Select unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
            <label>Plan type<select name="planType"><option value="DEPARTMENT_PLAN">Department work plan</option><option value="SCHOOL_PLAN">School academic plan</option></select></label>
            <label className="modal-form-wide">Title<input name="title" maxLength={180} required /></label>
            <label className="modal-form-wide">Objectives<textarea name="objectives" rows={2} maxLength={2000} required /></label>
            <div className="modal-form-wide"><Button type="submit">Create work plan</Button></div>
          </form>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Academic risk register</h4><p>{risks.length} tracked risks</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => void submitRisk(e)}>
            <label>Academic unit<select name="academicUnitId" required><option value="">Select unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
            <label>Category<select name="category"><option value="ACADEMIC">Academic</option><option value="STAFFING">Staffing</option><option value="ACCREDITATION">Accreditation</option><option value="FACILITIES">Facilities</option><option value="COMPLIANCE">Compliance</option></select></label>
            <label>Title<input name="title" maxLength={180} required /></label>
            <label>Severity<select name="severity"><option value="MEDIUM">Medium</option><option value="HIGH">High</option><option value="CRITICAL">Critical</option><option value="LOW">Low</option></select></label>
            <label>Identified on<input name="identifiedOn" type="date" required /></label>
            <label className="modal-form-wide">Mitigation plan<textarea name="mitigationPlan" rows={2} maxLength={1000} required /></label>
            <div className="modal-form-wide"><Button type="submit">Log risk</Button></div>
          </form>
        </Card>
      </div>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Resource requests ({resourceRequests.length}) · Accreditations ({accreditations.length}) · Staff development ({staffDev.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Unit</th><th>Request</th><th>Type</th><th>Priority</th><th>Amount</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>{resourceRequests.length ? resourceRequests.map((r) => <tr key={r.id}>
            <td>{r.unitName}</td><td><strong>{r.title}</strong><small>{r.requesterName}</small></td>
            <td>{r.requestType}</td><td>{r.priority}</td>
            <td>{r.estimatedAmount != null ? `${r.currency ?? ''} ${r.estimatedAmount.toLocaleString()}` : '—'}</td>
            <td><Badge tone={r.status === 'FINANCE_APPROVED' ? 'success' : r.status === 'REJECTED' ? 'danger' : 'warning'}>{r.status}</Badge></td>
            <td>{can('governance.approve') && <div className="toolbar-actions">
              <Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.transitionUnitResourceRequest(r.id, 'DEAN_RECOMMENDED').then(() => { toast.success('Recommended by Dean.'); refresh() })}>Recommend</Button>
              <Button type="button" size="sm" variant="ghost" onClick={() => void admissionsApi.transitionUnitResourceRequest(r.id, 'REJECTED').then(() => { toast.success('Rejected.'); refresh() })}>Reject</Button>
            </div>}</td>
          </tr>) : <TableEmptyRow colSpan={7} message="No unit resource requests submitted." />}</tbody>
        </table></div>
      </Card>

      {accreditations.length > 0 && <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Accreditation register</h4><p>{accreditations.length} programmes tracked</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Programme</th><th>Body</th><th>Reference</th><th>Status</th><th>Expires</th><th>Next review</th></tr></thead>
          <tbody>{accreditations.map((a) => <tr key={a.id}>
            <td><strong>{a.programmeLabel}</strong></td><td>{a.accreditingBody}</td><td>{a.referenceNumber ?? '—'}</td>
            <td><Badge tone={a.status === 'ACCREDITED' ? 'success' : a.status === 'EXPIRED' ? 'danger' : 'warning'}>{a.status}</Badge></td>
            <td>{a.expiresOn ?? '—'}</td><td>{a.nextReviewOn ?? '—'}</td>
          </tr>)}</tbody>
        </table></div>
      </Card>}

      {risks.length > 0 && <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Academic risk register</h4><p>{risks.length} risks</p></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Unit</th><th>Risk</th><th>Category</th><th>Severity</th><th>Status</th><th>Identified</th></tr></thead>
          <tbody>{risks.map((r) => <tr key={r.id}>
            <td>{r.unitName}</td><td><strong>{r.title}</strong><small>{r.mitigationPlan}</small></td>
            <td>{r.category}</td><td><Badge tone={r.severity === 'CRITICAL' || r.severity === 'HIGH' ? 'danger' : 'warning'}><AlertTriangle size={12} /> {r.severity}</Badge></td>
            <td>{r.status}</td><td>{r.identifiedOn}</td>
          </tr>)}</tbody>
        </table></div>
      </Card>}

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Staff development & appraisals</h4><p>{staffDev.length} records</p></div></div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.createStaffDevelopmentRecord({
            accountId: String(form.get('accountId')),
            academicUnitId: String(form.get('academicUnitId')) || undefined,
            recordType: String(form.get('recordType')),
            title: String(form.get('title')).trim(),
            providerOrInstitution: String(form.get('providerOrInstitution')).trim() || undefined,
            status: String(form.get('status')),
          }).then(() => { toast.success('Staff development record saved.'); e.currentTarget.reset(); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not save record.'))
        }}>
          <label>Staff member<select name="accountId" required><option value="">Select staff</option>{staffList.map((s) => <option key={s.id} value={s.id}>{s.firstName} {s.lastName}</option>)}</select></label>
          <label>Unit<select name="academicUnitId"><option value="">Select unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
          <label>Type<select name="recordType"><option value="TRAINING">Training</option><option value="QUALIFICATION">Qualification</option><option value="CONFERENCE">Conference</option><option value="APPRAISAL">Appraisal</option><option value="PROMOTION_REC">Promotion recommendation</option></select></label>
          <label>Title<input name="title" maxLength={180} required /></label>
          <label>Provider / Institution<input name="providerOrInstitution" maxLength={160} /></label>
          <label>Status<select name="status"><option value="PLANNED">Planned</option><option value="IN_PROGRESS">In progress</option><option value="COMPLETED">Completed</option><option value="APPROVED">Approved</option></select></label>
          <div className="modal-form-wide"><Button type="submit" size="sm">Add staff development record</Button></div>
        </form>
        {staffDev.length > 0 && <div className="table-responsive"><table className="data-table live-data-table"><thead><tr><th>Staff</th><th>Type</th><th>Title</th><th>Provider</th><th>Status</th></tr></thead><tbody>
          {staffDev.map((d) => <tr key={d.id}><td>{d.staffName}</td><td>{d.recordType}</td><td>{d.title}</td><td>{d.providerOrInstitution ?? '—'}</td><td><Badge tone={d.status === 'COMPLETED' || d.status === 'APPROVED' ? 'success' : 'info'}>{d.status}</Badge></td></tr>)}
        </tbody></table></div>}
      </Card>
    </>}

    {!loading && !error && tab === 'research-advising' && <>
      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Student academic advising case</h4><p>Track probation, retakes, missing marks, progression, and appeals.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.createAcademicAdvisingCase({
              studentId: String(form.get('studentId')),
              academicUnitId: String(form.get('academicUnitId')),
              caseType: String(form.get('caseType')),
              summary: String(form.get('summary')).trim(),
              recommendation: String(form.get('recommendation')).trim() || undefined,
            }).then(() => { toast.success('Advising case recorded.'); e.currentTarget.reset(); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not save advising case.'))
          }}>
            <StudentSearchSelect label="Student" name="studentId" required />
            <label>Department / Unit<select name="academicUnitId" required><option value="">Select unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
            <label>Case type<select name="caseType"><option value="PROBATION">Academic probation</option><option value="RETAKE">Retake / repeated course</option><option value="MISSING_MARKS">Missing marks</option><option value="PROGRESSION">Progression challenge</option><option value="APPEAL">Academic appeal</option></select></label>
            <label className="modal-form-wide">Summary<textarea name="summary" rows={2} maxLength={1000} required /></label>
            <label className="modal-form-wide">Advisor recommendation<textarea name="recommendation" rows={2} maxLength={1000} /></label>
            <div className="modal-form-wide"><Button type="submit">Log advising case</Button></div>
          </form>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Academic partnership agreement</h4><p>Track School/Department collaborations and MoUs.</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.createAcademicPartnership({
              academicUnitId: String(form.get('academicUnitId')),
              partnerName: String(form.get('partnerName')).trim(),
              partnershipType: String(form.get('partnershipType')),
              scopeSummary: String(form.get('scopeSummary')).trim(),
              startsOn: String(form.get('startsOn')),
              endsOn: String(form.get('endsOn')) || undefined,
            }).then(() => { toast.success('Partnership saved.'); e.currentTarget.reset(); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not save partnership.'))
          }}>
            <label>Unit<select name="academicUnitId" required><option value="">Select unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
            <label>Partner organisation<input name="partnerName" maxLength={180} required /></label>
            <label>Type<select name="partnershipType"><option value="RESEARCH">Research collaboration</option><option value="INDUSTRY">Industry / Internship</option><option value="EXCHANGE">Academic exchange</option></select></label>
            <label>Starts on<input name="startsOn" type="date" required /></label>
            <label>Ends on<input name="endsOn" type="date" /></label>
            <label className="modal-form-wide">Scope summary<textarea name="scopeSummary" rows={2} maxLength={1000} required /></label>
            <div className="modal-form-wide"><Button type="submit">Save partnership</Button></div>
          </form>
        </Card>
      </div>

      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Research publication</h4><p>{publications.length} publications</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.createResearchPublication({
              academicUnitId: String(form.get('academicUnitId')),
              leadAccountId: String(form.get('leadAccountId')),
              title: String(form.get('title')).trim(),
              publicationVenue: String(form.get('publicationVenue')).trim(),
              publicationYear: Number(form.get('publicationYear')),
              doiOrIsbn: String(form.get('doiOrIsbn')).trim() || undefined,
            }).then(() => { toast.success('Publication recorded.'); e.currentTarget.reset(); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not record publication.'))
          }}>
            <label>Unit<select name="academicUnitId" required><option value="">Select unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
            <label>Lead author<select name="leadAccountId" required><option value="">Select staff</option>{staffList.map((s) => <option key={s.id} value={s.id}>{s.firstName} {s.lastName}</option>)}</select></label>
            <label className="modal-form-wide">Title<input name="title" maxLength={240} required /></label>
            <label>Journal / Venue<input name="publicationVenue" maxLength={180} required /></label>
            <label>Year<input name="publicationYear" type="number" defaultValue={new Date().getFullYear()} required /></label>
            <label>DOI / ISBN<input name="doiOrIsbn" maxLength={100} /></label>
            <div className="modal-form-wide"><Button type="submit">Record publication</Button></div>
          </form>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Project defence schedule</h4><p>{defences.length} scheduled defences</p></div></div>
          <form className="modal-form-grid" onSubmit={(e) => {
            e.preventDefault()
            const form = new FormData(e.currentTarget)
            void admissionsApi.createProjectDefence({
              researchProjectId: String(form.get('researchProjectId')),
              academicUnitId: String(form.get('academicUnitId')),
              scheduledAt: new Date(String(form.get('scheduledAt'))).toISOString(),
              venue: String(form.get('venue')).trim(),
              panelChair: String(form.get('panelChair')).trim() || undefined,
            }).then(() => { toast.success('Defence scheduled.'); e.currentTarget.reset(); refresh() })
              .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not schedule defence.'))
          }}>
            <label>Research project<select name="researchProjectId" required><option value="">Select project</option>{researchProjects.map((p) => <option key={p.id} value={p.id}>{p.title}</option>)}</select></label>
            <label>Unit<select name="academicUnitId" required><option value="">Select unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
            <label>Date & time<input name="scheduledAt" type="datetime-local" required /></label>
            <label>Venue<input name="venue" maxLength={140} required /></label>
            <label>Panel chair<input name="panelChair" maxLength={140} /></label>
            <div className="modal-form-wide"><Button type="submit">Schedule defence</Button></div>
          </form>
        </Card>
      </div>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Research funding request</h4><p>{fundingRequests.length} funding requests</p></div></div>
        <form className="modal-form-grid" onSubmit={(e) => {
          e.preventDefault()
          const form = new FormData(e.currentTarget)
          void admissionsApi.createResearchFundingRequest({
            academicUnitId: String(form.get('academicUnitId')),
            projectTitle: String(form.get('projectTitle')).trim(),
            funderName: String(form.get('funderName')).trim(),
            requestedAmount: Number(form.get('requestedAmount')),
            currency: String(form.get('currency')).trim() || 'UGX',
            submittedOn: String(form.get('submittedOn')),
          }).then(() => { toast.success('Research funding request submitted.'); e.currentTarget.reset(); refresh() })
            .catch((err) => toast.error(err instanceof Error ? err.message : 'Could not submit funding request.'))
        }}>
          <label>Unit<select name="academicUnitId" required><option value="">Select unit</option>{units.map((u) => <option key={u.id} value={u.id}>{u.code} · {u.name}</option>)}</select></label>
          <label>Project title<input name="projectTitle" maxLength={180} required /></label>
          <label>Funder / Grant body<input name="funderName" maxLength={160} required /></label>
          <label>Requested amount<input name="requestedAmount" type="number" min="1" step="0.01" required /></label>
          <label>Currency<input name="currency" defaultValue="UGX" maxLength={3} required /></label>
          <label>Submitted on<input name="submittedOn" type="date" required /></label>
          <div className="modal-form-wide"><Button type="submit">Submit funding request</Button></div>
        </form>
      </Card>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Academic advising cases ({advisingCases.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Student</th><th>Unit</th><th>Type</th><th>Summary</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>{advisingCases.length ? advisingCases.map((c) => <tr key={c.id}>
            <td><strong>{c.studentLabel}</strong></td><td>{c.unitName}</td><td>{c.caseType}</td>
            <td>{c.summary}{c.recommendation && <small>{c.recommendation}</small>}</td>
            <td><Badge tone={c.status === 'RESOLVED' ? 'success' : c.status === 'ESCALATED' ? 'danger' : 'warning'}>{c.status}</Badge></td>
            <td>{c.status !== 'RESOLVED' && <Button type="button" size="sm" variant="outline" onClick={() => void admissionsApi.updateAcademicAdvisingCaseStatus(c.id, 'RESOLVED').then(() => { toast.success('Advising case resolved.'); refresh() })}>Resolve</Button>}</td>
          </tr>) : <TableEmptyRow colSpan={6} message="No academic advising cases logged." />}</tbody>
        </table></div>
      </Card>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Academic partnerships ({partnerships.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Partner</th><th>Unit</th><th>Type</th><th>Scope</th><th>Dates</th><th>Status</th></tr></thead>
          <tbody>{partnerships.length ? partnerships.map((p) => <tr key={p.id}>
            <td><strong>{p.partnerName}</strong></td><td>{p.unitName}</td><td>{p.partnershipType}</td>
            <td>{p.scopeSummary}</td><td>{p.startsOn}{p.endsOn ? ` – ${p.endsOn}` : ''}</td>
            <td><Badge tone="success">{p.status}</Badge></td>
          </tr>) : <TableEmptyRow colSpan={6} message="No academic partnerships recorded." />}</tbody>
        </table></div>
      </Card>

      <div className="reports-schedule-grid">
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Research publications ({publications.length})</h4></div></div>
          <div className="table-responsive"><table className="data-table live-data-table">
            <thead><tr><th>Title</th><th>Lead author</th><th>Venue</th><th>Year</th><th>DOI / ISBN</th></tr></thead>
            <tbody>{publications.length ? publications.map((pub) => <tr key={pub.id}>
              <td><strong>{pub.title}</strong></td><td>{pub.leadName}</td><td>{pub.publicationVenue}</td>
              <td>{pub.publicationYear}</td><td>{pub.doiOrIsbn ?? '—'}</td>
            </tr>) : <TableEmptyRow colSpan={5} message="No research publications recorded." />}</tbody>
          </table></div>
        </Card>
        <Card className="live-table-card">
          <div className="table-card-head"><div><h4>Research funding requests ({fundingRequests.length})</h4></div></div>
          <div className="table-responsive"><table className="data-table live-data-table">
            <thead><tr><th>Project</th><th>Funder</th><th>Amount</th><th>Status</th><th>Submitted</th></tr></thead>
            <tbody>{fundingRequests.length ? fundingRequests.map((f) => <tr key={f.id}>
              <td><strong>{f.projectTitle}</strong><small>{f.applicantName}</small></td><td>{f.funderName}</td>
              <td>{f.currency} {f.requestedAmount.toLocaleString()}</td><td><Badge tone="info">{f.status}</Badge></td><td>{f.submittedOn}</td>
            </tr>) : <TableEmptyRow colSpan={5} message="No research funding requests submitted." />}</tbody>
          </table></div>
        </Card>
      </div>

      <Card className="live-table-card">
        <div className="table-card-head"><div><h4>Project defence schedules ({defences.length})</h4></div></div>
        <div className="table-responsive"><table className="data-table live-data-table">
          <thead><tr><th>Unit</th><th>Date & time</th><th>Venue</th><th>Panel chair</th><th>Status</th></tr></thead>
          <tbody>{defences.length ? defences.map((d) => <tr key={d.id}>
            <td>{d.unitName}</td><td>{new Date(d.scheduledAt).toLocaleString()}</td><td>{d.venue}</td>
            <td>{d.panelChair ?? '—'}</td><td><Badge tone={d.status === 'COMPLETED' ? 'success' : 'info'}>{d.status}</Badge></td>
          </tr>) : <TableEmptyRow colSpan={5} message="No project defences scheduled." />}</tbody>
        </table></div>
      </Card>
      <GovernanceCheck5TypedPanel />
    </>}
  </>
}

function GovernanceCheck5TypedPanel() {
  const [actions, setActions] = useState<Awaited<ReturnType<typeof admissionsApi.governanceActionItems>>>([])
  const [risks, setRisks] = useState<Awaited<ReturnType<typeof admissionsApi.governanceRiskMitigations>>>([])
  const [reviews, setReviews] = useState<Awaited<ReturnType<typeof admissionsApi.governanceComplianceReviews>>>([])
  const [findings, setFindings] = useState<Awaited<ReturnType<typeof admissionsApi.governanceAuditFindings>>>([])
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    void Promise.all([
      admissionsApi.governanceActionItems().catch(() => []),
      admissionsApi.governanceRiskMitigations().catch(() => []),
      admissionsApi.governanceComplianceReviews().catch(() => []),
      admissionsApi.governanceAuditFindings().catch(() => []),
    ]).then(([a, r, c, f]) => {
      if (!active) return
      setActions(a); setRisks(r); setReviews(c); setFindings(f)
    })
    return () => { active = false }
  }, [reloadKey])

  const refresh = () => setReloadKey((k) => k + 1)

  return (
    <Card className="live-table-card">
      <div className="table-card-head">
        <div><h4>Governance action items ({actions.length}) · risks ({risks.length}) · compliance ({reviews.length}) · audit findings ({findings.length})</h4></div>
        <Button type="button" size="sm" variant="outline" onClick={refresh}><RefreshCw size={13} /> Refresh</Button>
      </div>
      <div className="table-responsive"><table className="data-table live-data-table">
        <thead><tr><th>Type</th><th>Title / Area</th><th>Owner / Detail</th><th>Status</th><th>Action</th></tr></thead>
        <tbody>
          {actions.map((a) => <tr key={`act-${a.id}`}>
            <td><Badge tone="info">ACTION ITEM</Badge></td><td><strong>{a.title}</strong></td><td>{a.owner} · Due {a.dueDate}</td><td><Badge tone="warning">{a.status}</Badge></td>
            <td>{a.status !== 'COMPLETED' && <Button type="button" size="sm" onClick={() => void admissionsApi.updateGovernanceActionItemStatus(a.id, 'COMPLETED').then(() => { toast.success('Action item completed.'); refresh() })}>Complete</Button>}</td>
          </tr>)}
          {risks.map((r) => <tr key={`rsk-${r.id}`}>
            <td><Badge tone="warning">RISK</Badge></td><td><strong>{r.riskTitle}</strong></td><td>{r.mitigationPlan}</td><td><Badge tone="info">{r.status}</Badge></td>
            <td>{r.status !== 'MITIGATED' && <Button type="button" size="sm" onClick={() => void admissionsApi.updateGovernanceRiskStatus(r.id, 'MITIGATED').then(() => { toast.success('Risk marked mitigated.'); refresh() })}>Mark mitigated</Button>}</td>
          </tr>)}
          {reviews.map((c) => <tr key={`cmp-${c.id}`}>
            <td><Badge tone="purple">COMPLIANCE</Badge></td><td><strong>{c.area}</strong></td><td>Reviewed {c.reviewDate}</td><td><Badge tone="info">{c.status}</Badge></td>
            <td>{c.status !== 'COMPLIANT' && <Button type="button" size="sm" onClick={() => void admissionsApi.updateGovernanceComplianceStatus(c.id, 'COMPLIANT').then(() => { toast.success('Marked compliant.'); refresh() })}>Mark compliant</Button>}</td>
          </tr>)}
          {findings.map((f) => <tr key={`fnd-${f.id}`}>
            <td><Badge tone="danger">AUDIT FINDING</Badge></td><td><strong>{f.title}</strong></td><td>Severity: {f.severity}</td><td><Badge tone="warning">{f.status}</Badge></td>
            <td>{f.status !== 'CLOSED' && <Button type="button" size="sm" onClick={() => void admissionsApi.updateGovernanceAuditFindingStatus(f.id, 'CLOSED').then(() => { toast.success('Audit finding closed.'); refresh() })}>Close finding</Button>}</td>
          </tr>)}
          {actions.length === 0 && risks.length === 0 && reviews.length === 0 && findings.length === 0 && <TableEmptyRow colSpan={5} message="No governance action items, risks, compliance reviews, or audit findings recorded." />}
        </tbody>
      </table></div>
    </Card>
  )
}
