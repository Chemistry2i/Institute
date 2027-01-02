import { PublicLandingPage } from './components/public/PublicLandingPage'
import { createContext, lazy, startTransition, Suspense, useCallback, useContext, useEffect, useRef, useState, type ComponentType } from 'react'
import { BrowserRouter, NavLink, Route, Routes, StaticRouter, useLocation, useNavigate } from 'react-router-dom'
import { AnimatePresence, MotionConfig, motion } from 'framer-motion'
import toast, { Toaster } from 'react-hot-toast'
import Swal from 'sweetalert2'
import {
  ArrowRight,
  ArrowUp,
  Bell,
  BookOpen,
  Building2,
  CalendarDays,
  CheckCircle2,
  CircleAlert,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  CircleHelp,
  ClipboardList,
  Command,
  CreditCard,
  ExternalLink,
  Eye,
  EyeOff,
  Filter,
  LogOut,
  Menu,
  LockKeyhole,
  Mail,
  Moon,
  MoreHorizontal,
  PanelLeft,
  Phone,
  Plus,
  Search,
  Settings2,
  ShieldCheck,
  SlidersHorizontal,
  Sun,
  UsersRound,
  UserRound,
  X,
  Zap,
  type LucideIcon,
} from 'lucide-react'
import { Badge, Button, Card, KpiCard, Skeleton } from './components/shared/ui'
import { GlobalSearch } from './components/shared/GlobalSearch'
import { AppProvider, defaultColors, useAppContext, type ThemeColors, type ThemeMode } from './app-context'
import { setCachedInstitutionBranding } from './pdf-branding'
import { UserProfilePage } from './components/admin/UserProfilePage'
import { PasswordReminderBanner } from './components/admin/PasswordReminderBanner'
import { Sidebar } from './components/shared/Sidebar'
import { SafeNavigate } from './components/shared/SafeNavigate'
import { PageHeaderActionsContext } from './page-header-actions'
import { admissionsApi, clearStaffToken, hasStaffToken, saveStaffSession, shouldRememberStaffSession, staffSessionChangedEvent, type ApiAccountPreferences, type ApiCurrentUser, type ApiSessionBootstrap } from './admissions-api'
import {
  admissionsItems,
  attendanceItems,
  examinationItems,
  genericOperationalGroups,
  institutionDefaults,
  moduleIcons,
  adminNavigationItems,
  navigationItems,
  pageMeta,
  registrationItems,
  roles,
  timetablingItems,
  type Permission,
  type RoleName,
} from './data'
import './styles.css'

type NamedComponent<T, K extends keyof T> = T[K] extends ComponentType<infer Props> ? ComponentType<Props> : never

const lazyNamed = <T extends object, K extends keyof T>(loader: () => Promise<T>, exportName: K) =>
  lazy(async () => ({ default: (await loader())[exportName] as NamedComponent<T, K> }))

const Dashboard = lazyNamed(() => import('./components/dashboard/Dashboard'), 'Dashboard')
const CommandPalette = lazyNamed(() => import('./components/shared/CommandPalette'), 'CommandPalette')
const HeaderNotificationsDrawer = lazyNamed(() => import('./components/communications/HeaderNotificationsDrawer'), 'HeaderNotificationsDrawer')
const StudentSelfProfilePage = lazyNamed(() => import('./components/students/StudentSelfProfile'), 'StudentSelfProfilePage')
const StudentRegistrationsPage = lazyNamed(() => import('./components/students/StudentRegistrations'), 'StudentRegistrationsPage')
const StudentResultsPage = lazyNamed(() => import('./components/students/StudentResults'), 'StudentResultsPage')
const StudentFinancePage = lazyNamed(() => import('./components/finance/StudentFinance'), 'StudentFinancePage')
const StudentOfficialDocumentsPage = lazyNamed(() => import('./components/students/StudentOfficialDocuments'), 'StudentOfficialDocumentsPage')
const StudentDocumentUploadsPage = lazyNamed(() => import('./components/students/StudentDocumentUploads'), 'StudentDocumentUploadsPage')
const StudentNotificationPreferencesPage = lazyNamed(() => import('./components/students/StudentNotificationPreferences'), 'StudentNotificationPreferencesPage')
const NotificationInboxPage = lazyNamed(() => import('./components/communications/NotificationInbox'), 'NotificationInboxPage')
const NotificationsWorkspace = lazyNamed(() => import('./components/communications/NotificationsWorkspace'), 'NotificationsWorkspace')
const StudentSponsorRelationshipsPage = lazyNamed(() => import('./components/students/StudentSponsors'), 'StudentSponsorRelationshipsPage')
const SponsorStudentAcademicSummaryPage = lazyNamed(() => import('./components/students/StudentSponsors'), 'SponsorStudentAcademicSummaryPage')
const SponsorStudentContributionLedgerPage = lazyNamed(() => import('./components/students/StudentSponsors'), 'SponsorStudentContributionLedgerPage')
const SponsorStudentFinanceSummaryPage = lazyNamed(() => import('./components/students/StudentSponsors'), 'SponsorStudentFinanceSummaryPage')
const SponsorStudentsPage = lazyNamed(() => import('./components/students/StudentSponsors'), 'SponsorStudentsPage')
const AcademicStructureRoute = lazyNamed(() => import('./components/academics/AcademicStructure'), 'AcademicStructureRoute')
const OperationalModuleRoute = lazyNamed(() => import('./components/operations/OperationalModule'), 'OperationalModuleRoute')
const SettingsWorkspace = lazyNamed(() => import('./components/admin/SettingsPage'), 'SettingsPage')
const StudentDocumentsPage = lazyNamed(() => import('./components/students/StudentInformation'), 'StudentDocumentsPage')
const StudentLifecyclePage = lazyNamed(() => import('./components/students/StudentInformation'), 'StudentLifecyclePage')
const StudentPlacementPage = lazyNamed(() => import('./components/students/StudentInformation'), 'StudentPlacementPage')
const GuardianPortalPage = lazyNamed(() => import('./components/portals/GuardianPortalPage'), 'GuardianPortalPage')
const LegalPageView = lazyNamed(() => import('./components/public/LegalPages'), 'LegalPageView')
const LiveStudentDirectory = lazyNamed(() => import('./components/students/LiveStudentDirectory'), 'LiveStudentDirectory')
const AdmissionsGovernancePage = lazyNamed(() => import('./components/admissions/AdmissionsGovernancePage'), 'AdmissionsGovernancePage')
const AdmissionsIntakePlanningPage = lazyNamed(() => import('./components/admissions/AdmissionsWorkflow'), 'AdmissionsIntakePlanningPage')
const AdmissionsOverview = lazyNamed(() => import('./components/admissions/AdmissionsWorkflow'), 'AdmissionsOverview')
const AdmissionsReportsPage = lazyNamed(() => import('./components/admissions/AdmissionsWorkflow'), 'AdmissionsReportsPage')
const AdmissionsWorkflowPage = lazyNamed(() => import('./components/admissions/AdmissionsWorkflow'), 'AdmissionsWorkflowPage')
const AdmissionCriteriaWorkspacePage = lazyNamed(() => import('./components/admissions/AdmissionCriteriaWorkspace'), 'AdmissionCriteriaWorkspacePage')
const OnlineApplicationPage = lazyNamed(() => import('./components/admissions/AdmissionsWorkflow'), 'OnlineApplicationPage')
const ApplicantAccountPortal = lazyNamed(() => import('./components/admissions/ApplicantAccountPortal'), 'ApplicantAccountPortal')
const CentralRegistrationPage = lazyNamed(() => import('./components/admissions/CentralRegistrationPage'), 'CentralRegistrationPage')
const UsersRolesPage = lazyNamed(() => import('./components/admin/UsersRolesPage'), 'UsersRolesPage')
const LiveReportsOverview = lazyNamed(() => import('./components/reports/LiveReportsOverview'), 'LiveReportsOverview')
const AcademicGovernance = lazyNamed(() => import('./components/academics/AcademicGovernance'), 'AcademicGovernance')
const LifecycleClearancePage = lazyNamed(() => import('./components/students/LifecycleClearancePage'), 'LifecycleClearancePage')
const StudentPermitsClearancePage = lazyNamed(() => import('./components/students/StudentPermitsClearance'), 'StudentPermitsClearancePage')
const StudentSelfWorkflowsPage = lazyNamed(() => import('./components/students/StudentWorkflowsPage'), 'StudentSelfWorkflowsPage')
const StudentWorkflowsAdminPage = lazyNamed(() => import('./components/students/StudentWorkflowsPage'), 'StudentWorkflowsAdminPage')
const AuditLogPage = lazyNamed(() => import('./components/admin/AuditLogPage'), 'AuditLogPage')
const StudentManagementOverview = lazyNamed(() => import('./components/students/StudentManagementOverview'), 'StudentManagementOverview')
const SystemAdministrationOverview = lazyNamed(() => import('./components/admin/SystemAdministration'), 'SystemAdministrationOverview')
const SystemDataOperationsWorkspace = lazyNamed(() => import('./components/admin/SystemAdministration'), 'SystemDataOperationsWorkspace')
const SystemHealthWorkspace = lazyNamed(() => import('./components/admin/SystemAdministration'), 'SystemHealthWorkspace')
const SystemJobsWorkspace = lazyNamed(() => import('./components/admin/SystemAdministration'), 'SystemJobsWorkspace')
const SecurityOperationsPage = lazyNamed(() => import('./components/admin/SecurityOperationsPage'), 'SecurityOperationsPage')
const MaintenanceNoticeBanner = lazyNamed(() => import('./components/admin/MaintenanceWorkspaces'), 'MaintenanceNoticeBanner')
const MaintenanceWindowsPage = lazyNamed(() => import('./components/admin/MaintenanceWorkspaces'), 'MaintenanceWindowsPage')
const RetentionOperationsPage = lazyNamed(() => import('./components/admin/RetentionOperationsPage'), 'RetentionOperationsPage')
const ConfigurationBaselinePage = lazyNamed(() => import('./components/admin/ConfigurationBaselinePage'), 'ConfigurationBaselinePage')
const LiveAttendance = lazyNamed(() => import('./components/academics/LiveTeachingOperations'), 'LiveAttendance')
const LiveRegistrationControls = lazyNamed(() => import('./components/academics/LiveTeachingOperations'), 'LiveRegistrationControls')
const LiveTimetabling = lazyNamed(() => import('./components/academics/LiveTeachingOperations'), 'LiveTimetabling')
const ScopedTeachingOverview = lazyNamed(() => import('./components/academics/LiveTeachingOperations'), 'ScopedTeachingOverview')
const StaffManagement = lazyNamed(() => import('./components/staff/StaffManagement'), 'StaffManagement')
const StaffOfferAcceptancePage = lazyNamed(() => import('./components/staff/StaffOfferAcceptancePage'), 'StaffOfferAcceptancePage')
const StaffCareersPage = lazyNamed(() => import('./components/staff/StaffCareersPage'), 'StaffCareersPage')
const ScholarshipManagement = lazyNamed(() => import('./components/academics/ScholarshipManagement'), 'ScholarshipManagement')
const LearningManagement = lazyNamed(() => import('./components/academics/LearningManagement'), 'LearningManagement')
const StudentLearningPage = lazyNamed(() => import('./components/students/StudentLearning'), 'StudentLearningPage')
const AccommodationManagement = lazyNamed(() => import('./components/operations/AccommodationManagement'), 'AccommodationManagement')
const StudentAccommodationPage = lazyNamed(() => import('./components/operations/AccommodationManagement'), 'StudentAccommodationPage')
const InternshipManagement = lazyNamed(() => import('./components/academics/InternshipManagement'), 'InternshipManagement')
const StudentInternshipPage = lazyNamed(() => import('./components/academics/InternshipManagement'), 'StudentInternshipPage')
const StudentWelfarePage = lazyNamed(() => import('./components/operations/WelfareManagement'), 'StudentWelfarePage')
const WelfareManagement = lazyNamed(() => import('./components/operations/WelfareManagement'), 'WelfareManagement')
const GraduationManagement = lazyNamed(() => import('./components/academics/GraduationManagement'), 'GraduationManagement')
const ProcurementManagement = lazyNamed(() => import('./components/procurement/ProcurementManagement'), 'ProcurementManagement')
const EnterpriseOperations = lazyNamed(() => import('./components/operations/EnterpriseOperations'), 'EnterpriseOperations')
const AlumniSelfServicePage = lazyNamed(() => import('./components/alumni/AlumniSelfServicePage'), 'AlumniSelfServicePage')
const QualityManagement = lazyNamed(() => import('./components/academics/QualityManagement'), 'QualityManagement')
const StudentQualitySurveysPage = lazyNamed(() => import('./components/academics/QualityManagement'), 'StudentQualitySurveysPage')
const LiveExaminations = lazyNamed(() => import('./components/academics/LiveExaminations'), 'LiveExaminations')
const LiveFinance = lazyNamed(() => import('./components/finance/LiveFinance'), 'LiveFinance')
const LiveLibrary = lazyNamed(() => import('./components/library/LiveLibrary'), 'LiveLibrary')
const OfficialDocumentTemplates = lazyNamed(() => import('./components/library/LiveLibrary'), 'OfficialDocumentTemplates')
const Check4OperationsModule = lazyNamed(() => import('./components/operations/check4/Check4OperationsModule'), 'Check4OperationsModule')
const Check5OperationsModule = lazyNamed(() => import('./components/operations/check5/Check5OperationsModule'), 'Check5OperationsModule')
const PublicDocumentVerification = lazyNamed(() => import('./components/public/PublicDocumentVerification'), 'PublicDocumentVerification')

const defaultInstitutionLogo = '/institution-logo.svg'
const institutionLogo = import.meta.env.VITE_INSTITUTION_LOGO_URL || defaultInstitutionLogo
const currentYear = new Date().getFullYear()
const SessionBootstrapContext = createContext<ApiSessionBootstrap | null>(null)
const ServerSessionContext = createContext<boolean | null>(null)
const ClientSessionContext = createContext<boolean | null>(null)

function useStaffSessionPresent() {
  const serverSession = useContext(ServerSessionContext)
  const clientSession = useContext(ClientSessionContext)
  return clientSession ?? serverSession ?? hasStaffToken()
}

function ClientSessionProvider({ children }: { children: React.ReactNode }) {
  const [sessionPresent, setSessionPresent] = useState<boolean | null>(null)

  useEffect(() => {
    const syncSession = () => startTransition(() => setSessionPresent(hasStaffToken()))
    syncSession()
    window.addEventListener(staffSessionChangedEvent, syncSession)
    window.addEventListener('storage', syncSession)
    return () => {
      window.removeEventListener(staffSessionChangedEvent, syncSession)
      window.removeEventListener('storage', syncSession)
    }
  }, [])

  return <ClientSessionContext.Provider value={sessionPresent}>{children}</ClientSessionContext.Provider>
}

const roleCodeAliases: Partial<Record<string, RoleName>> = {
  DEAN: 'Dean of Faculty / School',
  DEAN_OF_FACULTY: 'Dean of Faculty / School',
}

function resolveRoleName(roleCode: string): RoleName | undefined {
  const normalizedRoleCode = roleCode.toUpperCase().replace(/[ /]+/g, '_')
  return roleCodeAliases[normalizedRoleCode]
    ?? roles.find((item) => normalizedRoleCode === item.name.toUpperCase().replace(/[ /]+/g, '_'))?.name
}

function resolveActiveRole(roleCodes: string[]): RoleName | undefined {
  const assignedRoles = roleCodes
    .map(resolveRoleName)
    .filter((value): value is RoleName => Boolean(value))
  return assignedRoles.find((roleName) => roleName === 'Super Administrator') ?? assignedRoles[0]
}

function BrandFooter({ compact = false }: { compact?: boolean }) {
  return <footer className={compact ? 'tims-brand-footer tims-brand-footer-compact' : 'tims-brand-footer'}>
    <span><strong>TIMS</strong> · Tertiary Institution Management System</span>
    <span>© {currentYear} TIMS. All rights reserved.</span>
  </footer>
}

function App({ location, initialBootstrap = null, authenticated }: {
  location?: string
  initialBootstrap?: ApiSessionBootstrap | null
  authenticated?: boolean
}) {
  const role = initialBootstrap ? resolveActiveRole(initialBootstrap.user.roles) : undefined
  const mode = initialBootstrap?.preferences.themeMode as ThemeMode | null | undefined
  const application = <AppProvider initialRole={role ?? null} initialMode={mode ?? undefined}>
    <MotionConfig reducedMotion="user"><AppRouteTransitions /></MotionConfig><Toaster position="top-center" toastOptions={{
    duration: 3200,
    style: { fontFamily: 'Poppins, sans-serif', fontSize: '13px', borderRadius: '12px' },
    success: { icon: <CheckCircle2 size={18} aria-hidden="true" /> },
    error: { icon: <CircleAlert size={18} aria-hidden="true" /> },
  }} />
  </AppProvider>
  const router = location === undefined
    ? <BrowserRouter>{application}</BrowserRouter>
    : <StaticRouter location={location}>{application}</StaticRouter>
  return <SessionBootstrapContext.Provider value={initialBootstrap}>
    <ServerSessionContext.Provider value={typeof window === 'undefined' ? authenticated ?? Boolean(initialBootstrap) : null}>
      <ClientSessionProvider>{router}</ClientSessionProvider>
    </ServerSessionContext.Provider>
  </SessionBootstrapContext.Provider>
}

function RouteLoadingFallback() {
  return <div className="route-loading-fallback" role="status" aria-label="Loading page" aria-live="polite" aria-busy="true">
    <div className="route-transition-card" aria-hidden="true">
      <Skeleton className="route-transition-heading" />
      <Skeleton className="route-transition-line" />
      <Skeleton className="route-transition-line route-transition-line-short" />
    </div>
  </div>
}

function AppRouteTransitions() {
  const location = useLocation()
  const isAuthRoute = ['/login', '/forgot-password', '/reset-password', '/activate', '/staff-offer', '/careers'].includes(location.pathname)
  const routeKey = isAuthRoute ? location.pathname : 'workspace'
  return <AnimatePresence mode="wait" initial={false}>
    <motion.div
      key={routeKey}
      className="app-route-frame"
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      exit={{ opacity: 0, y: -4 }}
      transition={{ duration: 0.18, ease: 'easeOut' }}
    >
      <Suspense fallback={<RouteLoadingFallback />}>
        <Routes location={location}>
          <Route path="/login" element={<LoginRoute />} />
          <Route path="/forgot-password" element={<AuthFlowPage mode="forgot" />} />
          <Route path="/reset-password" element={<AuthFlowPage mode="reset" />} />
          <Route path="/activate" element={<AuthFlowPage mode="activate" />} />
          <Route path="/staff-offer" element={<StaffOfferAcceptancePage />} />
          <Route path="/careers" element={<StaffCareersPage />} />
          <Route path="/verify/:type/:code" element={<PublicDocumentVerification />} />
          <Route path="/legal/:slug" element={<LegalPageView />} />
          <Route path="/*" element={<Shell />} />
        </Routes>
      </Suspense>
    </motion.div>
  </AnimatePresence>
}

function LoginRoute() {
  const staffSessionPresent = useStaffSessionPresent()
  const navigate = useNavigate()
  const [checkingSession, setCheckingSession] = useState(staffSessionPresent)

  useEffect(() => {
    if (!staffSessionPresent || !hasStaffToken()) return
    startTransition(() => setCheckingSession(true))
    let active = true
    admissionsApi.sessionBootstrap()
      .then(() => {
        if (active) startTransition(() => {
          navigate('/dashboard', { replace: true })
        })
      })
      .catch((error: unknown) => {
        if (!active) return
        if (error instanceof Error && error.message === 'Your session is missing or expired. Sign in again.') {
          clearStaffToken()
        } else if (error instanceof Error) {
          toast.error(`Could not verify your existing session: ${error.message}`)
        }
        startTransition(() => setCheckingSession(false))
      })
    return () => { active = false }
  }, [navigate, staffSessionPresent])

  return checkingSession ? <RouteLoadingFallback /> : <LoginPage />
}

function BackToTopButton() {
  const [visible, setVisible] = useState(false)

  useEffect(() => {
    const updateVisibility = () => setVisible(window.scrollY > 400)
    updateVisibility()
    window.addEventListener('scroll', updateVisibility, { passive: true })
    return () => window.removeEventListener('scroll', updateVisibility)
  }, [])

  if (!visible) return null

  return <button
    type="button"
    className="system-back-to-top"
    aria-label="Back to top"
    title="Back to top"
    onClick={() => window.scrollTo({
      top: 0,
      behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth',
    })}
  >
    <ArrowUp size={17} />
    <span>Top</span>
  </button>
}

function LoginPage() {
  const navigate = useNavigate()
  const location = useLocation()
  const [showPassword, setShowPassword] = useState(false)
  const [remember, setRemember] = useState(true)
  const [busy, setBusy] = useState(false)
  const [challengeToken, setChallengeToken] = useState('')
  const [availableMethods, setAvailableMethods] = useState<string[]>([])
  const [mfaMethod, setMfaMethod] = useState<'EMAIL' | 'TOTP'>('EMAIL')
  const [mfaCode, setMfaCode] = useState('')
  const [emailCodeSent, setEmailCodeSent] = useState(false)
  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (busy) return
    const form = new FormData(event.currentTarget)
    setBusy(true)
    try {
      const response = await admissionsApi.login(String(form.get('identifier')), String(form.get('password')), remember)
      if (response.mfaRequired && response.challengeToken) {
        setChallengeToken(response.challengeToken)
        setAvailableMethods(response.availableMethods)
        setMfaMethod(response.availableMethods.includes('EMAIL') ? 'EMAIL' : 'TOTP')
        return
      }
      if (response.mfaRequired) throw new Error('Additional verification is required.')
      saveStaffSession(remember)
      finishSignIn(navigate, location.state)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Sign-in failed. Please try again.')
    } finally {
      setBusy(false)
    }
  }
  const verifyMfa = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setBusy(true)
    try {
      const response = await admissionsApi.verifyMfa(challengeToken, mfaMethod, mfaCode, remember)
      if (response.mfaRequired) throw new Error('Additional verification is still required.')
      saveStaffSession(remember)
      finishSignIn(navigate, location.state)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Could not verify the code.')
    } finally {
      setBusy(false)
    }
  }
  const sendEmailCode = async () => {
    setBusy(true)
    try {
      const result = await admissionsApi.sendMfaEmailCode(challengeToken)
      setEmailCodeSent(true)
      toast.success(result.message)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Could not send the verification code.')
    } finally {
      setBusy(false)
    }
  }
  return <motion.div className="login-page" initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.28, ease: 'easeOut' }}>
    <div className="login-layout">
      <section className="login-aside">
        <div className="login-aside-eyebrow"><span className="login-aside-dot" /> SECURE ACCOUNT ACCESS</div>
        <h1>Your institution.<br />Connected services.</h1>
        <p>Sign in to reach the services and tools available to your account.</p>
        <div className="login-aside-list">
          <div><span><ShieldCheck size={17} /></span><div><strong>Secure access</strong><small>Your account controls what you can access.</small></div></div>
          <div><span><Zap size={17} /></span><div><strong>Connected services</strong><small>Admissions, academics, and student support.</small></div></div>
        </div>
      </section>
      <section className="login-card">
        <img className="login-card-logo" src={institutionLogo} alt="Institution logo" onError={(event) => { if (event.currentTarget.src !== new URL(defaultInstitutionLogo, window.location.origin).href) event.currentTarget.src = defaultInstitutionLogo }} />
        <div className="auth-tims-brand"><strong>TIMS</strong><span>Tertiary Institution Management System</span></div>
        <AnimatePresence mode="wait">
        <motion.div key={challengeToken ? 'mfa-step' : 'credentials-step'} initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -6 }} transition={{ duration: 0.18, ease: 'easeOut' }}>
        {!challengeToken ? <>
          <div className="login-card-heading"><div><h2>Sign in</h2><p>Enter your account details to continue.</p></div></div>
          <form onSubmit={submit} className="login-form"><label>Email or student number<div className="login-input"><UserRound size={16} /><input name="identifier" type="text" autoComplete="username" placeholder="name@institution.ac.ug or STU-2026-001" required /></div></label><label>Password<div className="login-input"><LockKeyhole size={16} /><input name="password" type={showPassword ? 'text' : 'password'} autoComplete="current-password" placeholder="Enter your password" required /><button type="button" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={16} /> : <Eye size={16} />}</button></div></label><div className="login-options"><label className="remember-option"><input type="checkbox" checked={remember} onChange={(event) => setRemember(event.target.checked)} /> <span>Remember this device</span></label><button type="button" className="login-link" onClick={() => navigate('/forgot-password')}>Forgot password?</button></div><Button className="login-submit" type="submit" disabled={busy}>{busy ? 'Signing in…' : <>Sign in <ArrowRight size={15} /></>}</Button></form>
          <div className="login-demo-note"><CircleHelp size={15} /><span>Need an account? Ask your institution administrator to send you an invitation link.</span></div>
        </> : <>
          <div className="login-card-heading"><div className="login-icon"><ShieldCheck size={19} /></div><div><h2>Verify it’s you</h2><p>Complete your second sign-in step.</p></div></div>
          {availableMethods.length > 1 && <label className="login-form">Verification method<select className="auth-select" value={mfaMethod} onChange={(event) => setMfaMethod(event.target.value as 'EMAIL' | 'TOTP')}><option value="EMAIL">Email code</option><option value="TOTP">Authenticator app</option></select></label>}
          {mfaMethod === 'EMAIL' && <div className="auth-code-hint"><p>We’ll send a one-time code to your verified institutional email address.</p><Button type="button" variant="outline" onClick={() => void sendEmailCode()} disabled={busy}>{emailCodeSent ? 'Send another code' : 'Send email code'}</Button></div>}
          <form className="login-form" onSubmit={verifyMfa}><label>6-digit verification code<div className="login-input"><ShieldCheck size={16} /><input value={mfaCode} onChange={(event) => setMfaCode(event.target.value.replace(/\D/g, '').slice(0, 6))} inputMode="numeric" autoComplete="one-time-code" pattern="\d{6}" maxLength={6} required /></div></label><Button className="login-submit" type="submit" disabled={busy || (mfaMethod === 'EMAIL' && !emailCodeSent)}>{busy ? 'Verifying…' : 'Verify and sign in'}</Button></form>
          <button className="login-link auth-back-link" type="button" onClick={() => { setChallengeToken(''); setMfaCode(''); setEmailCodeSent(false) }}>Back to sign in</button>
        </>}
        </motion.div>
        </AnimatePresence>
      </section>
    </div>
    <BrandFooter compact />
  </motion.div>
}

function finishSignIn(navigate: ReturnType<typeof useNavigate>, routeState: unknown) {
  toast.success('Signed in successfully.')
  const destination = (routeState as { from?: string } | null)?.from
  navigate(destination?.startsWith('/') ? destination : '/dashboard', { replace: true })
}

function AuthFlowPage({ mode }: { mode: 'forgot' | 'reset' | 'activate' }) {
  const navigate = useNavigate()
  const location = useLocation()
  const [busy, setBusy] = useState(false)
  const [showPassword, setShowPassword] = useState(false)
  const title = mode === 'forgot' ? 'Reset your password' : mode === 'activate' ? 'Activate your account' : 'Choose a new password'
  const token = new URLSearchParams(location.search).get('token') ?? ''
  const submit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    const form = new FormData(event.currentTarget)
    setBusy(true)
    try {
      if (mode === 'forgot') {
        const result = await admissionsApi.requestPasswordReset(String(form.get('email')))
        toast.success(result.message)
        navigate('/login', { replace: true })
        return
      }
      const password = String(form.get('password'))
      if (password !== String(form.get('confirmPassword'))) throw new Error('The passwords do not match.')
      const result = mode === 'activate'
        ? await admissionsApi.activateAccount(token, password)
        : await admissionsApi.resetPassword(token, password)
      toast.success(result.message)
      navigate('/login', { replace: true })
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'The request could not be completed.')
    } finally {
      setBusy(false)
    }
  }
  return <motion.div className="login-page auth-flow-page" initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.24, ease: 'easeOut' }}><section className="login-card">
    <img className="login-card-logo" src={institutionLogo} alt="Institution logo" onError={(event) => { if (event.currentTarget.src !== new URL(defaultInstitutionLogo, window.location.origin).href) event.currentTarget.src = defaultInstitutionLogo }} />
    <div className="auth-tims-brand"><strong>TIMS</strong><span>Tertiary Institution Management System</span></div>
    <div className="login-card-heading"><div><h2>{title}</h2><p>{mode === 'forgot' ? 'Enter your email and we’ll send instructions if an account matches.' : 'Use a strong password with at least 12 characters.'}</p></div></div>
    {mode !== 'forgot' && !token ? <p className="auth-flow-error" role="alert">This link is incomplete or has expired. Please open the full link from your email.</p> : <form onSubmit={submit} className="login-form">
      {mode === 'forgot' ? <label>Institutional email<div className="login-input"><Mail size={16} /><input type="email" name="email" autoComplete="email" required /></div></label> : <>
        <label>New password<div className="login-input"><LockKeyhole size={16} /><input type={showPassword ? 'text' : 'password'} name="password" minLength={12} maxLength={128} autoComplete="new-password" required /><button type="button" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={16} /> : <Eye size={16} />}</button></div></label>
        <label>Confirm password<div className="login-input"><LockKeyhole size={16} /><input type={showPassword ? 'text' : 'password'} name="confirmPassword" minLength={12} maxLength={128} autoComplete="new-password" required /><button type="button" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={16} /> : <Eye size={16} />}</button></div></label>
      </>}
      <Button className="login-submit" type="submit" disabled={busy}>{busy ? 'Please wait…' : mode === 'forgot' ? 'Send reset link' : mode === 'activate' ? 'Activate account' : 'Reset password'}</Button>
    </form>}
    <button className="login-link auth-back-link" type="button" onClick={() => navigate('/login')}>Back to sign in</button>
  </section>
    <BrandFooter compact />
  </motion.div>
}

function Shell() {
  const initialBootstrap = useContext(SessionBootstrapContext)
  const staffSessionPresent = useStaffSessionPresent()
  const [collapsed, setCollapsed] = useState(false)
  const [mobileOpen, setMobileOpen] = useState(false)
  const [notificationsOpen, setNotificationsOpen] = useState(false)
  const [unreadCount, setUnreadCount] = useState(0)
  const [currentUser, setCurrentUser] = useState<ApiCurrentUser | null>(initialBootstrap?.user ?? null)
  const [accountPreferences, setAccountPreferences] = useState<ApiAccountPreferences | null>(initialBootstrap?.preferences ?? null)
  const [profileBootstrapPending, setProfileBootstrapPending] = useState(() => !initialBootstrap && staffSessionPresent)
  const [profileError, setProfileError] = useState('')
  const [themeSaving, setThemeSaving] = useState(false)
  const [pageHeaderActionsNode, setPageHeaderActionsNode] = useState<HTMLDivElement | null>(null)
  const setPageHeaderActionsRef = useCallback((node: HTMLDivElement | null) => {
    startTransition(() => setPageHeaderActionsNode(node))
  }, [])
  const { role, setRole, mode, setMode, setColors, can } = useAppContext()
  const location = useLocation()
  const navigate = useNavigate()
  const isApplicantPortalRoute = location.pathname === '/applicant-portal'
    || (location.pathname === '/admissions/online-application' && !staffSessionPresent)
  const isPublicApplicantRoute = isApplicantPortalRoute
  const isSponsorAcademicSummary = /^\/sponsor\/students\/[^/]+\/academic-summary$/.test(location.pathname)
  const isSponsorFinanceSummary = /^\/sponsor\/students\/[^/]+\/finance-summary$/.test(location.pathname)
  const isSponsorContributionLedger = /^\/sponsor\/students\/[^/]+\/sponsorship-ledger$/.test(location.pathname)
  const routeRoots = [...navigationItems, ...adminNavigationItems]
  const breadcrumbRoot = routeRoots
    .filter((item) => item.href !== '/' && (location.pathname === item.href || location.pathname.startsWith(`${item.href}/`)))
    .sort((left, right) => right.href.length - left.href.length)[0]
  useEffect(() => {
    try {
      const obsoleteKeys = new Set([
        'tims-mode',
        'tims-colors',
        'tims-mode-user-override',
        'tims-demo-student-records',
        'tims-demo-student-profiles',
        'tims-demo-matriculated-students',
      ])
      const keysToRemove: string[] = []
      for (let index = 0; index < localStorage.length; index += 1) {
        const key = localStorage.key(index)
        if (key && (
          obsoleteKeys.has(key)
          || key.startsWith('tims-demo-rows:')
          || key.startsWith('tims-settings-')
        )) keysToRemove.push(key)
      }
      for (const key of keysToRemove) localStorage.removeItem(key)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Obsolete browser-stored data could not be cleared.')
    }
  }, [])
  useEffect(() => {
    if (!isPublicApplicantRoute) return
    try {
      const savedMode = localStorage.getItem('tims-applicant-theme-mode')
      if (savedMode === 'light' || savedMode === 'dark') setMode(savedMode)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Applicant theme preference could not be loaded.')
    }
  }, [isPublicApplicantRoute, setMode])
  const currentMeta = location.pathname === '/' || location.pathname === '/dashboard'
    ? { eyebrow: 'Institution overview', title: `${getGreeting()}${currentUser ? `, ${[currentUser.firstName, currentUser.lastName].filter(Boolean).join(' ')}` : ''}`, description: 'Here is what needs your attention across the institution today.' }
    : isSponsorAcademicSummary
      ? { eyebrow: 'Sponsor access', title: 'Student academic summary', description: 'Review academic records shared by a student through an active consented relationship.' }
      : isSponsorFinanceSummary
        ? { eyebrow: 'Sponsor access', title: 'Student balance and payment history', description: 'Review finance records shared through an active, consented relationship.' }
      : isSponsorContributionLedger
        ? { eyebrow: 'Sponsor access', title: 'My sponsorship contributions', description: 'Review receipts recorded as paid by your sponsor account.' }
      : pageMeta[location.pathname]
        ?? (location.pathname.startsWith('/communications/')
          ? pageMeta['/communications']
          : { eyebrow: 'Workspace', title: 'Workspace', description: 'Open an available workspace from the navigation.' })
  useEffect(() => {
    if (initialBootstrap || !staffSessionPresent) return
    let active = true
    admissionsApi.sessionBootstrap().then(({ user, preferences }) => {
      if (!active) return
      const backendRole = resolveActiveRole(user.roles)
      startTransition(() => {
        setCurrentUser(user)
        setAccountPreferences(preferences)
        setProfileError('')
        setProfileBootstrapPending(false)
        if (backendRole) setRole(backendRole)
      })
    }).catch((error: unknown) => {
      if (!active) return
      const message = error instanceof Error ? error.message : 'Could not load your account profile.'
      startTransition(() => {
        setProfileError(message)
        setProfileBootstrapPending(false)
      })
      toast.error(message)
      if (error instanceof Error && error.message.includes('session is missing or expired')) {
        clearStaffToken()
      }
    })
    return () => { active = false }
  }, [initialBootstrap, setRole, staffSessionPresent])

  useEffect(() => {
    if (!staffSessionPresent || isPublicApplicantRoute || profileBootstrapPending) return
    let active = true
    let refreshing = false
    let lastActivityAt = Date.now()
    const refreshSession = async () => {
      if (refreshing) return
      refreshing = true
      try {
        await admissionsApi.refreshStaffSession(shouldRememberStaffSession())
      } catch (error) {
        if (!active || !(error instanceof Error)
          || error.message !== 'Your session is missing or expired. Sign in again.') return
        clearStaffToken()
        startTransition(() => {
          setCurrentUser(null)
          setAccountPreferences(null)
        })
      } finally {
        refreshing = false
      }
    }
    const recordActivity = () => { lastActivityAt = Date.now() }
    const onVisibilityChange = () => {
      if (document.visibilityState !== 'visible') return
      recordActivity()
      void refreshSession()
    }
    const interval = window.setInterval(() => {
      if (Date.now() - lastActivityAt < 10 * 60 * 1000) void refreshSession()
    }, 8 * 60 * 1000)
    window.addEventListener('pointerdown', recordActivity)
    window.addEventListener('keydown', recordActivity)
    window.addEventListener('input', recordActivity, true)
    window.addEventListener('touchstart', recordActivity, { passive: true })
    window.addEventListener('wheel', recordActivity, { passive: true })
    window.addEventListener('focus', onVisibilityChange)
    document.addEventListener('visibilitychange', onVisibilityChange)
    return () => {
      active = false
      window.clearInterval(interval)
      window.removeEventListener('pointerdown', recordActivity)
      window.removeEventListener('keydown', recordActivity)
      window.removeEventListener('input', recordActivity, true)
      window.removeEventListener('touchstart', recordActivity)
      window.removeEventListener('wheel', recordActivity)
      window.removeEventListener('focus', onVisibilityChange)
      document.removeEventListener('visibilitychange', onVisibilityChange)
    }
  }, [isPublicApplicantRoute, profileBootstrapPending, staffSessionPresent])

  useEffect(() => {
    if (!currentUser || isPublicApplicantRoute) return
    let active = true
    void admissionsApi.myUnreadNotificationCount()
      .then((count) => { if (active && typeof count === 'number') setUnreadCount(count) })
      .catch(() => undefined)
    return () => { active = false }
  }, [currentUser?.id, isPublicApplicantRoute])

  useEffect(() => {
    if (!currentUser || isPublicApplicantRoute) return
    let active = true
    void Promise.allSettled([admissionsApi.institutionAppearance(), admissionsApi.currentInstitution()])
      .then(([appearanceResult, institutionResult]) => {
        if (!active) return
        if (institutionResult.status === 'fulfilled') {
          setCachedInstitutionBranding(institutionResult.value)
        }
        if (appearanceResult.status === 'fulfilled') {
          const appearance = appearanceResult.value
          startTransition(() => {
            setColors({
              primary: appearance.primaryColor,
              secondary: appearance.secondaryColor,
              success: appearance.successColor,
              warning: appearance.warningColor,
              danger: appearance.dangerColor,
              info: appearance.infoColor,
            })
            setMode(accountPreferences?.themeMode ?? appearance.mode)
          })
        } else {
          toast.error(appearanceResult.reason instanceof Error ? appearanceResult.reason.message : 'Institution appearance could not be loaded.')
        }
      })
    return () => { active = false }
  }, [accountPreferences?.themeMode, currentUser?.id, isPublicApplicantRoute, setColors, setMode])

  if (!staffSessionPresent && !isPublicApplicantRoute) {
    if (location.pathname === '/') return <PublicLandingPage />
    return <SafeNavigate to="/login" state={{ from: location.pathname }} replace />
  }
  if (profileBootstrapPending && !isPublicApplicantRoute) return <RouteLoadingFallback />

  const logout = async () => {
    const result = await Swal.fire({
      title: 'Log out of TIMS?',
      text: `You are signed in as ${currentUser ? `${currentUser.firstName} ${currentUser.lastName}` : 'your account'}.`,
      icon: 'warning',
      showCancelButton: true,
      confirmButtonText: 'Log out',
      cancelButtonText: 'Stay signed in',
      confirmButtonColor: '#b91c1c',
      reverseButtons: true,
      focusCancel: true,
    })
    if (!result.isConfirmed) return
    try {
      await admissionsApi.logout()
    } catch (error) {
      const expired = error instanceof Error && /session (?:has )?(?:expired|missing)/i.test(error.message)
      if (!expired) {
        toast.error(error instanceof Error ? `Could not securely log out: ${error.message}` : 'Could not securely log out. Please try again.')
        return
      }
    }
    clearStaffToken()
    try { localStorage.removeItem('tims-frontend-role') } catch { /* ignore */ }
    setCurrentUser(null)
    toast.success('You have been logged out successfully.')
    navigate('/login', { replace: true })
  }
  const toggleThemeMode = async () => {
    if (themeSaving) return
    const nextMode = mode === 'light' ? 'dark' : 'light'
    if (isPublicApplicantRoute) {
      setMode(nextMode)
      try {
        localStorage.setItem('tims-applicant-theme-mode', nextMode)
      } catch (error) {
        toast.error(error instanceof Error ? error.message : 'Applicant theme preference could not be saved.')
      }
      return
    }
    setThemeSaving(true)
    try {
      await admissionsApi.updateAccountPreferences({ themeMode: nextMode })
      setMode(nextMode)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Your theme preference could not be saved.')
    } finally {
      setThemeSaving(false)
    }
  }

  return <div className={`shell ${collapsed && !isApplicantPortalRoute ? 'shell-collapsed' : ''}${isPublicApplicantRoute ? ' shell-public-applicant' : ''}${isApplicantPortalRoute ? ' shell-applicant-portal' : ''}`}>
    <a className="skip-link" href="#main-content">Skip to content</a>
    {!isPublicApplicantRoute && <Sidebar collapsed={collapsed} mobileOpen={mobileOpen} role={role} currentUser={currentUser} onCollapsedChange={setCollapsed} onMobileClose={() => setMobileOpen(false)} />}
    <main className="main-panel" id="main-content" tabIndex={-1}>
      <header className="topbar">
        <div className="topbar-left">{isApplicantPortalRoute
          ? <nav className="breadcrumb" aria-label="Breadcrumb"><NavLink to="/applicant-portal">Applicant portal</NavLink><span aria-hidden="true">/</span><strong aria-current="page">{location.pathname === '/applicant-portal' ? 'My workspace' : currentMeta.title}</strong></nav>
          : !isPublicApplicantRoute && <>
          <button className="mobile-menu-button" onClick={() => setMobileOpen(true)} aria-label="Open navigation"><Menu size={20} /></button><nav className="breadcrumb" aria-label="Breadcrumb">
            {(location.pathname !== '/' && location.pathname !== '/dashboard') && <><NavLink to="/">Dashboard</NavLink><span aria-hidden="true">/</span></>}
            {breadcrumbRoot && breadcrumbRoot.href !== location.pathname
              ? <><NavLink to={breadcrumbRoot.href}>{breadcrumbRoot.label}</NavLink><span aria-hidden="true">/</span></>
              : !breadcrumbRoot && location.pathname !== '/' && <><span>{currentMeta.eyebrow}</span><span aria-hidden="true">/</span></>}
            <strong aria-current="page">{currentMeta.title}</strong>
          </nav>
        </>}</div>
        <div className="topbar-actions">
          {currentUser && !isPublicApplicantRoute && <GlobalSearch />}
          {!isPublicApplicantRoute && <HelpPopover />}
          {!isPublicApplicantRoute && <button type="button" className="icon-button notification-button" style={{ position: 'relative' }} aria-label={`Open notifications${unreadCount > 0 ? ` (${unreadCount} unread)` : ''}`} title="Notifications" onClick={() => setNotificationsOpen(true)}><Bell size={19} />{unreadCount > 0 && <span style={{ position: 'absolute', top: 2, right: 2, minWidth: 16, height: 16, padding: '0 4px', borderRadius: 999, background: '#b91c1c', color: '#fff', fontSize: 10, fontWeight: 700, lineHeight: '16px', textAlign: 'center' }}>{unreadCount > 99 ? '99+' : unreadCount}</span>}</button>}
          <button type="button" className="theme-toggle" aria-label="Toggle dark mode" title="Toggle dark mode" onClick={() => void toggleThemeMode()} disabled={!isPublicApplicantRoute && themeSaving}>{mode === 'light' ? <Moon size={17} /> : <Sun size={17} />}</button>
          {isApplicantPortalRoute && <div id="applicant-header-actions" className="applicant-header-actions-slot" />}
          {!isPublicApplicantRoute && <HeaderProfileMenu currentUser={currentUser} onLogout={() => void logout()} />}
        </div>
      </header>
      <div className="content-wrap">
        {currentUser && !isPublicApplicantRoute && <MaintenanceNoticeBanner />}
        {currentUser && !isPublicApplicantRoute && <PasswordReminderBanner user={currentUser} />}
        {currentUser && !isPublicApplicantRoute && <Suspense fallback={null}><CommandPalette /></Suspense>}
        {notificationsOpen && !isPublicApplicantRoute && <Suspense fallback={null}><HeaderNotificationsDrawer onClose={() => setNotificationsOpen(false)} onCountChanged={setUnreadCount} /></Suspense>}
        {!isPublicApplicantRoute && <AnimatePresence mode="wait" initial={false}>
          {(() => {
            const isPortalDashboard = ['/', '/dashboard', '/alumni/me', '/student/permits', '/student/finance', '/student/registrations', '/student/learning', '/student/results'].includes(location.pathname)
            return (
              <motion.div key={location.pathname} className={`page-intro${isPortalDashboard ? ' page-intro-dashboard' : ''}`} initial={{ opacity: 0, y: 6 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -4 }} transition={{ duration: 0.16, ease: 'easeOut' }}>
                <div><div className="eyebrow">{currentMeta.eyebrow}</div><h1>{currentMeta.title}</h1>{currentMeta.description && <p>{currentMeta.description}</p>}</div>
                <div className="page-intro-actions">
                  <div id="page-header-actions" className="page-header-actions-slot" ref={setPageHeaderActionsRef} />
                  {can('settings.manage') && <button type="button" className="icon-button" aria-label="Open workspace settings" title="Workspace settings" onClick={() => navigate('/settings')}><SlidersHorizontal size={18} /></button>}
                </div>
              </motion.div>
            )
          })()}
        </AnimatePresence>}
        <PageHeaderActionsContext.Provider value={pageHeaderActionsNode}>
          <Suspense fallback={<RouteLoadingFallback />}>
            <RoutesOutlet currentUser={currentUser} profileError={profileError} />
          </Suspense>
        </PageHeaderActionsContext.Provider>
        <BrandFooter />
      </div>
    </main>
    {!isPublicApplicantRoute && <BackToTopButton />}
  </div>
}

function HelpPopover() {
  const [open, setOpen] = useState(false)
  const containerRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    const closeOnOutsideClick = (event: PointerEvent) => {
      if (event.target instanceof Node && !containerRef.current?.contains(event.target)) setOpen(false)
    }
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('pointerdown', closeOnOutsideClick)
    document.addEventListener('keydown', closeOnEscape)
    return () => {
      document.removeEventListener('pointerdown', closeOnOutsideClick)
      document.removeEventListener('keydown', closeOnEscape)
    }
  }, [open])

  return <div className="header-help" ref={containerRef}>
    <button type="button" className="icon-button" aria-label="Help and keyboard shortcuts" title="Help and shortcuts"
      aria-expanded={open} aria-controls="header-help-panel" onClick={() => setOpen((value) => !value)}>
      <CircleHelp size={19} />
    </button>
    {open && <div className="header-help-panel" id="header-help-panel" role="dialog" aria-label="Help and shortcuts">
      <strong>Need help?</strong>
      <p>Your available workspaces follow the permissions assigned to your account. Contact your institution administrator for access or workflow help.</p>
      <div><span>Open global search</span><kbd>Ctrl K</kbd></div>
      <div><span>Close a menu</span><kbd>Esc</kbd></div>
    </div>}
  </div>
}

function HeaderProfileMenu({ currentUser, onLogout }: { currentUser: ApiCurrentUser | null; onLogout: () => void }) {
  const [open, setOpen] = useState(false)
  const containerRef = useRef<HTMLDivElement>(null)
  const navigate = useNavigate()
  const { role, setRole, can } = useAppContext()
  const fullName = currentUser ? `${currentUser.firstName} ${currentUser.lastName}` : 'Loading profile…'
  const initials = currentUser ? `${currentUser.firstName[0] ?? ''}${currentUser.lastName[0] ?? ''}`.toUpperCase() : '…'
  const roleName = currentUser?.roles.length ? currentUser.roles.map(displayRoleName).join(' · ') : 'Staff account'
  const switchableRoles = currentUser
    ? [...new Set(currentUser.roles.map(resolveRoleName).filter((name): name is RoleName => Boolean(name)))]
      .map((name) => roles.find((item) => item.name === name))
      .filter((item): item is (typeof roles)[number] => item !== undefined)
    : []

  useEffect(() => {
    if (!open) return
    const closeOnOutsideClick = (event: PointerEvent) => {
      if (event.target instanceof Node && !containerRef.current?.contains(event.target)) setOpen(false)
    }
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setOpen(false)
    }
    document.addEventListener('pointerdown', closeOnOutsideClick)
    document.addEventListener('keydown', closeOnEscape)
    return () => {
      document.removeEventListener('pointerdown', closeOnOutsideClick)
      document.removeEventListener('keydown', closeOnEscape)
    }
  }, [open])

  return <div className="header-profile" ref={containerRef}>
    <button className="header-user" type="button" aria-label="Open profile menu" aria-expanded={open} onClick={() => setOpen((value) => !value)}>
      <span className="mini-avatar">{initials}</span><span className="header-profile-name">{fullName}</span><ChevronDown size={14} />
    </button>
    <AnimatePresence>
    {open && <motion.div className="header-profile-menu" aria-label="Account options" initial={{ opacity: 0, y: -6, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: -4, scale: 0.98 }} transition={{ duration: 0.14, ease: 'easeOut' }}>
      <div className="header-profile-summary"><span className="header-profile-avatar">{initials}</span><span><strong>{fullName}</strong><small>{currentUser?.email ?? 'Loading account details…'}</small><em>{roleName}</em></span></div>
      {switchableRoles.length > 1 && <>
        <div className="header-profile-divider" />
        <div style={{ padding: '6px 12px', fontSize: 11, fontWeight: 700, textTransform: 'uppercase', letterSpacing: '0.06em', color: 'var(--text-muted, #64748b)' }}>Switch role</div>
        {switchableRoles.map((candidate) => (
          <button
            key={candidate.name}
            type="button"
            aria-pressed={role === candidate.name}
            style={role === candidate.name ? { fontWeight: 700, color: 'var(--primary)' } : undefined}
            onClick={() => {
              setRole(candidate.name)
              setOpen(false)
              toast.success(`Switched active role to ${candidate.name}.`)
            }}
          >
            {role === candidate.name ? '✓ ' : ''}{candidate.name}
          </button>
        ))}
      </>}
      <div className="header-profile-divider" />
      <button type="button" onClick={() => { setOpen(false); navigate('/profile') }}><UserRound size={15} />My profile</button>
      {can('settings.manage') && <button type="button" onClick={() => { setOpen(false); navigate('/settings') }}><Settings2 size={15} />Settings</button>}
      <div className="header-profile-divider" />
      <button type="button" className="header-profile-logout" onClick={() => { setOpen(false); onLogout() }}><LogOut size={15} />Log out</button>
    </motion.div>}
    </AnimatePresence>
  </div>
}

function displayRoleName(role: string) {
  const knownRoles: Record<string, string> = {
    SUPER_ADMINISTRATOR: 'Super Administrator',
    ICT_ADMINISTRATOR: 'ICT Administrator',
    ADMISSIONS_OFFICER: 'Admissions Officer',
    DEAN: 'Dean of Faculty / School',
    DEAN_OF_FACULTY: 'Dean of Faculty / School',
  }
  return knownRoles[role] ?? role.split('_').map((part) => part[0] + part.slice(1).toLowerCase()).join(' ')
}

function getGreeting() {
  const hour = new Date().getHours()
  if (hour < 12) return 'Good morning'
  if (hour < 18) return 'Good afternoon'
  return 'Good evening'
}

function AdmissionsRoute() {
  const staffSessionPresent = useStaffSessionPresent()
  const { pathname } = useLocation()

  if (pathname === '/admissions/online-application') {
    return staffSessionPresent ? <OnlineApplicationPage /> : <ApplicantAccountPortal />
  }
  if (!staffSessionPresent) return <SafeNavigate to="/login" state={{ from: pathname }} replace />
  if (pathname === '/admissions/criteria') return <AdmissionCriteriaWorkspacePage />
  if (pathname === '/admissions') return <AdmissionsOverview />
  if (pathname === '/admissions/governance') return <AdmissionsGovernancePage />
  if (pathname === '/admissions/intake-planning') return <AdmissionsIntakePlanningPage />
  if (pathname === '/admissions/reports') return <AdmissionsReportsPage />
  if (['/admissions/application-pipeline', '/admissions/applicant-review', '/admissions/document-verification', '/admissions/offers-decisions', '/admissions/matriculation'].includes(pathname)) return <AdmissionsWorkflowPage path={pathname} />
  return <SafeNavigate to="/admissions" replace />
}

function StudentManagementRoute() {
  const { pathname } = useLocation()

  if (pathname === '/students') return <StudentManagementOverview />
  if (pathname === '/students/directory') return <LiveStudentDirectory />
  if (pathname === '/students/placement') return <StudentPlacementPage />
  if (pathname === '/students/lifecycle') return <StudentLifecyclePage />
  if (pathname === '/students/academic-requests' || pathname === '/students/lifecycle-review') return <StudentWorkflowsAdminPage />
  if (pathname === '/students/documents') return <StudentDocumentsPage />
  if (pathname === '/students/guardian') return <GuardianPortalPage />

  return <SafeNavigate to="/students" replace />
}

function AccountNotificationsRoute() {
  const { pathname } = useLocation()
  const showPreferences = pathname === '/notifications/preferences'
  return <>
    <nav className="notification-tabs" aria-label="Notification sections">
      <NavLink end to="/notifications/inbox" className={({ isActive }) => `notification-tab ${isActive ? 'notification-tab-active' : ''}`}>
        <Bell size={15} />Inbox
      </NavLink>
      <NavLink end to="/notifications/preferences" className={({ isActive }) => `notification-tab ${isActive ? 'notification-tab-active' : ''}`}>
        <Settings2 size={15} />Preferences
      </NavLink>
    </nav>
    {showPreferences ? <StudentNotificationPreferencesPage /> : <NotificationInboxPage />}
  </>
}

function RoutesOutlet({ currentUser, profileError }: { currentUser: ApiCurrentUser | null; profileError: string }) {
  const staffSessionPresent = useStaffSessionPresent()
  const location = useLocation()
  const pathname = location.pathname.replace(/\/+$/, '') || '/'
  return <AnimatePresence mode="wait">
    <motion.div key={location.pathname} className="route-content" initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -5 }} transition={{ duration: 0.2, ease: 'easeOut' }}><Routes location={location}>
    <Route path="/" element={<Dashboard />} />
    <Route path="/dashboard" element={<Dashboard />} />
    <Route path="/student/registrations" element={<StudentRegistrationsPage />} />
    <Route path="/student/learning" element={<StudentLearningPage />} />
    <Route path="/student/accommodation" element={<StudentAccommodationPage />} />
    <Route path="/student/internship" element={<StudentInternshipPage />} />
    <Route path="/student/welfare" element={<StudentWelfarePage />} />
    <Route path="/student/quality-surveys" element={<StudentQualitySurveysPage />} />
    <Route path="/student/results" element={<StudentResultsPage />} />
    <Route path="/student/permits" element={<StudentPermitsClearancePage />} />
    <Route path="/student/requests" element={<StudentSelfWorkflowsPage />} />
    <Route path="/student/finance" element={<StudentFinancePage />} />
    <Route path="/student/documents" element={<StudentOfficialDocumentsPage />} />
    <Route path="/student/uploads" element={<StudentDocumentUploadsPage />} />
    <Route path="/student/sponsors" element={<StudentSponsorRelationshipsPage />} />
    <Route path="/sponsor/students" element={<SponsorStudentsPage />} />
    <Route path="/sponsor/students/:studentId/academic-summary" element={<SponsorStudentAcademicSummaryPage />} />
    <Route path="/sponsor/students/:studentId/finance-summary" element={<SponsorStudentFinanceSummaryPage />} />
    <Route path="/sponsor/students/:studentId/sponsorship-ledger" element={<SponsorStudentContributionLedgerPage />} />
    <Route path="/student/profile" element={<StudentSelfProfilePage />} />
    <Route path="/student/notifications" element={<SafeNavigate to="/notifications/preferences" replace />} />
    <Route path="/notifications" element={<SafeNavigate to="/notifications/inbox" replace />} />
    <Route path="/notifications/inbox" element={<AccountNotificationsRoute />} />
    <Route path="/notifications/preferences" element={<AccountNotificationsRoute />} />
    <Route path="/communications/*" element={<NotificationsWorkspace />} />
    <Route path="/applicant-portal" element={<ApplicantAccountPortal />} />
    <Route path="/admissions/*" element={<AdmissionsRoute />} />
    <Route path="/central-registration" element={staffSessionPresent ? <CentralRegistrationPage /> : <SafeNavigate to="/login" replace />} />
    <Route path="/students/*" element={<StudentManagementRoute />} />
    <Route path="/academics/*" element={<AcademicStructureRoute />} />
    <Route path="/reports/*" element={<LiveReportsOverview path={pathname} />} />
    <Route path="/registration/*" element={pathname === '/registration'
      ? <OperationalModuleRoute basePath="/registration" items={registrationItems} />
      : pathname === '/registration/course-changes'
        ? <StudentWorkflowsAdminPage />
      : ['/registration/course-registration', '/registration/approvals', '/registration/add-drop', '/registration/credit-load'].includes(pathname)
        ? <LiveRegistrationControls path={pathname} />
        : <SafeNavigate to="/registration" replace />} />
    <Route path="/examinations/*" element={pathname === '/examinations'
      ? <OperationalModuleRoute basePath="/examinations" items={examinationItems} />
      : pathname === '/examinations/student-requests'
        ? <StudentWorkflowsAdminPage />
      : ['/examinations/assessment-setup', '/examinations/exam-papers', '/examinations/exam-timetable', '/examinations/marks-entry', '/examinations/moderation', '/examinations/publication'].includes(pathname)
        ? <LiveExaminations path={pathname} />
        : <SafeNavigate to="/examinations" replace />} />
    <Route path="/finance/*" element={<LiveFinance path={pathname} />} />
    <Route path="/enterprise/*" element={<EnterpriseOperations path={pathname} />} />
    <Route path="/timetabling/*" element={pathname === '/timetabling'
      ? <OperationalModuleRoute basePath="/timetabling" items={timetablingItems} />
      : pathname === '/timetabling/scoped-overview'
        ? <ScopedTeachingOverview />
      : ['/timetabling/schedules', '/timetabling/venues', '/timetabling/lecturer-allocation', '/timetabling/conflicts'].includes(pathname)
        ? <LiveTimetabling path={pathname} />
        : <SafeNavigate to="/timetabling" replace />} />
    <Route path="/attendance/*" element={pathname === '/attendance'
      ? <OperationalModuleRoute basePath="/attendance" items={attendanceItems} />
      : ['/attendance/sessions', '/attendance/alerts', '/attendance/corrections', '/attendance/reports'].includes(pathname)
        ? <LiveAttendance path={pathname} />
        : <SafeNavigate to="/attendance" replace />} />
    <Route path="/library/*" element={<LiveLibrary />} />
    <Route path="/learning/*" element={<LearningManagement />} />
    <Route path="/staff/*" element={<StaffManagement />} />
    <Route path="/scholarships/*" element={<ScholarshipManagement />} />
    <Route path="/accommodation/*" element={<AccommodationManagement />} />
    <Route path="/internship/*" element={<InternshipManagement />} />
    <Route path="/welfare/student-concerns" element={<StudentWorkflowsAdminPage />} />
    <Route path="/welfare/*" element={<WelfareManagement />} />
    <Route path="/graduation/*" element={<GraduationManagement />} />
    <Route path="/quality/*" element={<QualityManagement />} />
    <Route path="/governance/*" element={<AcademicGovernance />} />
    <Route path="/finance/clearance/*" element={<LifecycleClearancePage />} />
    <Route path="/academic/student-workflows/*" element={pathname.includes('/exams')
      ? <SafeNavigate to="/examinations/student-requests" replace />
      : pathname.includes('/welfare')
        ? <SafeNavigate to="/welfare/student-concerns" replace />
        : <SafeNavigate to="/students/academic-requests" replace />} />
    <Route path="/procurement/*" element={<ProcurementManagement />} />
    <Route path="/check4/*" element={<Check4OperationsModule />} />
    <Route path="/check5/*" element={<Check5OperationsModule />} />
    <Route path="/administration/*" element={location.pathname === '/administration/document-templates'
      ? <OfficialDocumentTemplates />
      : location.pathname === '/administration/audit-log'
        ? <AuditLogPage />
        : location.pathname === '/administration/security'
          ? <SecurityOperationsPage />
        : location.pathname === '/administration/maintenance'
          ? <MaintenanceWindowsPage />
        : location.pathname === '/administration/retention'
          ? <RetentionOperationsPage />
        : location.pathname === '/administration/configuration-baseline'
          ? <ConfigurationBaselinePage />
          : location.pathname === '/administration/system-health'
            ? <SystemHealthWorkspace />
            : location.pathname === '/administration/jobs-integrations'
              ? <SystemJobsWorkspace />
              : location.pathname === '/administration/imports'
                ? <SystemDataOperationsWorkspace />
                : location.pathname === '/administration'
                  ? <SystemAdministrationOverview />
                  : <SafeNavigate to="/administration" replace />} />
    {genericOperationalGroups.filter(({ basePath }) => basePath !== '/library' && basePath !== '/administration' && basePath !== '/staff' && basePath !== '/communications' && basePath !== '/scholarships' && basePath !== '/learning' && basePath !== '/accommodation' && basePath !== '/internship' && basePath !== '/welfare' && basePath !== '/graduation' && basePath !== '/quality' && basePath !== '/procurement')
      .map(({ basePath, items }) => <Route key={basePath} path={`${basePath}/*`} element={<OperationalModuleRoute basePath={basePath} items={items} />} />)}
    <Route path="/users" element={<UsersRolesPage />} />
    <Route path="/profile" element={<UserProfilePage user={currentUser} error={profileError} />} />
    <Route path="/alumni/me" element={<AlumniSelfServicePage />} />
    <Route path="/settings/*" element={<SettingsWorkspace />} />
    <Route path="*" element={<SafeNavigate to="/" replace />} />
  </Routes></motion.div>
  </AnimatePresence>
}

function ProfilePage({ user, error }: { user: ApiCurrentUser | null; error: string }) {
  if (!user) return <Card className="profile-page-card" aria-busy={!error}>{error
    ? <div role="alert"><h2>Profile unavailable</h2><p>{error}</p></div>
    : <div className="profile-page-skeleton" role="status" aria-label="Loading your profile"><Skeleton className="skeleton-profile-avatar" /><div><Skeleton className="skeleton-profile-heading" /><Skeleton className="skeleton-profile-line" /></div></div>}</Card>
  return <Card className="profile-page-card">
    <div className="profile-page-heading">
      <span className="profile-page-avatar">{`${user.firstName[0] ?? ''}${user.lastName[0] ?? ''}`.toUpperCase()}</span>
      <div><div className="eyebrow">Account profile</div><h2>{user.firstName} {user.lastName}</h2><p>{user.email}</p></div>
    </div>
    <dl className="profile-page-details">
      <div><dt>Account ID</dt><dd>{user.id}</dd></div>
      <div><dt>Access roles</dt><dd>{user.roles.map(displayRoleName).join(', ') || 'No roles assigned'}</dd></div>
      <div><dt>Institution</dt><dd>{user.institutionId ?? 'Not assigned'}</dd></div>
    </dl>
  </Card>
}


function SettingsPage() {
  const { colors, setColors, mode, setMode, can } = useAppContext()
  const [draft, setDraft] = useState(colors)
  if (!can('settings.manage')) return <PermissionEmpty />
  const updateColor = (key: keyof ThemeColors, value: string) => setDraft((current) => ({ ...current, [key]: value }))
  const save = () => { setColors(draft); toast.success('Institution theme saved locally.') }
  const reset = async () => { const result = await Swal.fire({ title: 'Reset theme colours?', text: 'This will restore the TIMS institutional palette.', icon: 'warning', showCancelButton: true, confirmButtonText: 'Reset colours', cancelButtonText: 'Keep current', confirmButtonColor: '#174A84' }); if (result.isConfirmed) { setDraft(defaultColors); setColors(defaultColors); toast.success('Theme restored to the institutional palette.') } }
  return <div className="settings-layout"><div className="settings-nav"><div className="settings-nav-title">Settings</div>{['Institution identity', 'Theme & appearance', 'Academic calendar', 'Notifications', 'Roles & permissions'].map((item, index) => <button className={`settings-nav-item ${index === 1 ? 'active' : ''}`} key={item}>{index === 1 ? <SlidersHorizontal size={16} /> : <Settings2 size={16} />}{item}<ChevronRight size={14} className="ms-auto" /></button>)}</div><div className="settings-content"><Card className="settings-card"><div className="settings-card-heading"><div><div className="eyebrow">Interface system</div><h2>Theme & appearance</h2><p>Set the visual language your teams will use every day. Changes are saved locally in this frontend preview.</p></div><div className="settings-preview-mark"><div className="brand-mark"><span>T</span><i /></div></div></div><div className="settings-section"><div className="settings-section-heading"><div><h3>Color tokens</h3><p>Customize semantic colors without changing component code.</p></div><Badge tone="info">Admin only</Badge></div><div className="color-grid">{(Object.keys(draft) as Array<keyof ThemeColors>).map((key) => <label className="color-field" key={key}><span><i className="color-swatch" style={{ background: draft[key] }} />{key[0].toUpperCase() + key.slice(1)}</span><div className="color-input-wrap"><input type="color" value={draft[key]} onChange={(event) => updateColor(key, event.target.value)} aria-label={`${key} color`} /><input value={draft[key]} onChange={(event) => updateColor(key, event.target.value)} aria-label={`${key} hex value`} /></div></label>)}</div></div><div className="settings-section"><div className="settings-section-heading"><div><h3>Interface mode</h3><p>Choose the default viewing mode for your workspace.</p></div></div><div className="mode-options"><button className={`mode-option ${mode === 'light' ? 'selected' : ''}`} onClick={() => setMode('light')}><Sun size={18} /><span><strong>Light mode</strong><small>Bright, clear, and print-friendly</small></span>{mode === 'light' && <span className="mode-selected" />}</button><button className={`mode-option ${mode === 'dark' ? 'selected' : ''}`} onClick={() => setMode('dark')}><Moon size={18} /><span><strong>Dark mode</strong><small>Reduced glare for late sessions</small></span>{mode === 'dark' && <span className="mode-selected" />}</button></div></div><div className="settings-actions"><Button variant="ghost" onClick={() => setDraft(colors)}>Discard changes</Button><Button variant="outline" onClick={() => void reset()}>Reset palette</Button><Button onClick={save}>Save appearance</Button></div></Card><Card className="institution-card"><div className="table-card-head"><div><h4>Institution identity</h4><p>Shown across headers, reports, and official views.</p></div><Building2 size={20} className="header-icon" /></div><div className="identity-block"><div className="identity-logo">M</div><div><strong>{institutionDefaults.name}</strong><span>{institutionDefaults.type} · {institutionDefaults.location}</span><small>{institutionDefaults.address}</small></div><Button variant="outline" size="sm">Change logo</Button></div><div className="identity-fields"><label>Institution name<input value={institutionDefaults.name} readOnly /></label><label>Short name<input value={institutionDefaults.shortName} readOnly /></label><label>Contact email<input value={institutionDefaults.email} readOnly /></label><label>Phone number<input value={institutionDefaults.phone} readOnly /></label></div><div className="settings-footnote"><CircleHelp size={15} /><span>Institution identity settings are demo values in this frontend-only phase and are ready to connect to a configuration API.</span></div></Card></div></div>
}

function PermissionEmpty() {
  return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your signed-in account does not have access to this workspace. Ask an administrator to assign the required role or permission.</p></Card>
}

export default App
