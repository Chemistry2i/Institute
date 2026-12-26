import { createContext, lazy, startTransition, Suspense, useCallback, useContext, useEffect, useRef, useState, type ComponentType } from 'react'
import { BrowserRouter, NavLink, Route, Routes, StaticRouter, useLocation, useNavigate } from 'react-router-dom'
import { format } from 'date-fns'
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
import { Badge, Button, Card, KpiCard, Skeleton } from './components/ui'
import { GlobalSearch } from './components/GlobalSearch'
import { AppProvider, defaultColors, useAppContext, type ThemeColors, type ThemeMode } from './app-context'
import { setCachedInstitutionBranding } from './pdf-branding'
import { UserProfilePage } from './components/UserProfilePage'
import { PasswordReminderBanner } from './components/PasswordReminderBanner'
import { Sidebar } from './components/Sidebar'
import { SafeNavigate } from './components/SafeNavigate'
import { PageHeaderActionsContext } from './page-header-actions'
import { admissionsApi, clearStaffToken, hasStaffToken, saveStaffSession, shouldRememberStaffSession, staffSessionChangedEvent, type ApiAccountPreferences, type ApiCurrentUser, type ApiIntake, type ApiProgramme, type ApiPublicInstitutionProfile, type ApiSessionBootstrap } from './admissions-api'
import publicLandingBackground from './assets/admissions-hero-bg.webp'
import publicLandingStudent from './assets/admissions-hero-student.webp'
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

const Dashboard = lazyNamed(() => import('./components/Dashboard'), 'Dashboard')
const CommandPalette = lazyNamed(() => import('./components/CommandPalette'), 'CommandPalette')
const HeaderNotificationsDrawer = lazyNamed(() => import('./components/HeaderNotificationsDrawer'), 'HeaderNotificationsDrawer')
const StudentSelfProfilePage = lazyNamed(() => import('./components/StudentSelfProfile'), 'StudentSelfProfilePage')
const StudentRegistrationsPage = lazyNamed(() => import('./components/StudentRegistrations'), 'StudentRegistrationsPage')
const StudentResultsPage = lazyNamed(() => import('./components/StudentResults'), 'StudentResultsPage')
const StudentFinancePage = lazyNamed(() => import('./components/StudentFinance'), 'StudentFinancePage')
const StudentOfficialDocumentsPage = lazyNamed(() => import('./components/StudentOfficialDocuments'), 'StudentOfficialDocumentsPage')
const StudentDocumentUploadsPage = lazyNamed(() => import('./components/StudentDocumentUploads'), 'StudentDocumentUploadsPage')
const StudentNotificationPreferencesPage = lazyNamed(() => import('./components/StudentNotificationPreferences'), 'StudentNotificationPreferencesPage')
const NotificationInboxPage = lazyNamed(() => import('./components/NotificationInbox'), 'NotificationInboxPage')
const NotificationsWorkspace = lazyNamed(() => import('./components/NotificationsWorkspace'), 'NotificationsWorkspace')
const StudentSponsorRelationshipsPage = lazyNamed(() => import('./components/StudentSponsors'), 'StudentSponsorRelationshipsPage')
const SponsorStudentAcademicSummaryPage = lazyNamed(() => import('./components/StudentSponsors'), 'SponsorStudentAcademicSummaryPage')
const SponsorStudentContributionLedgerPage = lazyNamed(() => import('./components/StudentSponsors'), 'SponsorStudentContributionLedgerPage')
const SponsorStudentFinanceSummaryPage = lazyNamed(() => import('./components/StudentSponsors'), 'SponsorStudentFinanceSummaryPage')
const SponsorStudentsPage = lazyNamed(() => import('./components/StudentSponsors'), 'SponsorStudentsPage')
const AcademicStructureRoute = lazyNamed(() => import('./components/AcademicStructure'), 'AcademicStructureRoute')
const OperationalModuleRoute = lazyNamed(() => import('./components/OperationalModule'), 'OperationalModuleRoute')
const SettingsWorkspace = lazyNamed(() => import('./components/SettingsPage'), 'SettingsPage')
const StudentDocumentsPage = lazyNamed(() => import('./components/StudentInformation'), 'StudentDocumentsPage')
const StudentLifecyclePage = lazyNamed(() => import('./components/StudentInformation'), 'StudentLifecyclePage')
const StudentPlacementPage = lazyNamed(() => import('./components/StudentInformation'), 'StudentPlacementPage')
const GuardianPortalPage = lazyNamed(() => import('./components/GuardianPortalPage'), 'GuardianPortalPage')
const LegalPageView = lazyNamed(() => import('./components/LegalPages'), 'LegalPageView')
const LiveStudentDirectory = lazyNamed(() => import('./components/LiveStudentDirectory'), 'LiveStudentDirectory')
const AdmissionsGovernancePage = lazyNamed(() => import('./components/AdmissionsGovernancePage'), 'AdmissionsGovernancePage')
const AdmissionsIntakePlanningPage = lazyNamed(() => import('./components/AdmissionsWorkflow'), 'AdmissionsIntakePlanningPage')
const AdmissionsOverview = lazyNamed(() => import('./components/AdmissionsWorkflow'), 'AdmissionsOverview')
const AdmissionsReportsPage = lazyNamed(() => import('./components/AdmissionsWorkflow'), 'AdmissionsReportsPage')
const AdmissionsWorkflowPage = lazyNamed(() => import('./components/AdmissionsWorkflow'), 'AdmissionsWorkflowPage')
const OnlineApplicationPage = lazyNamed(() => import('./components/AdmissionsWorkflow'), 'OnlineApplicationPage')
const ApplicantAccountPortal = lazyNamed(() => import('./components/ApplicantAccountPortal'), 'ApplicantAccountPortal')
const CentralRegistrationPage = lazyNamed(() => import('./components/CentralRegistrationPage'), 'CentralRegistrationPage')
const UsersRolesPage = lazyNamed(() => import('./components/UsersRolesPage'), 'UsersRolesPage')
const LiveReportsOverview = lazyNamed(() => import('./components/LiveReportsOverview'), 'LiveReportsOverview')
const AcademicGovernance = lazyNamed(() => import('./components/AcademicGovernance'), 'AcademicGovernance')
const LifecycleClearancePage = lazyNamed(() => import('./components/LifecycleClearancePage'), 'LifecycleClearancePage')
const StudentPermitsClearancePage = lazyNamed(() => import('./components/StudentPermitsClearance'), 'StudentPermitsClearancePage')
const StudentSelfWorkflowsPage = lazyNamed(() => import('./components/StudentWorkflowsPage'), 'StudentSelfWorkflowsPage')
const StudentWorkflowsAdminPage = lazyNamed(() => import('./components/StudentWorkflowsPage'), 'StudentWorkflowsAdminPage')
const AuditLogPage = lazyNamed(() => import('./components/AuditLogPage'), 'AuditLogPage')
const StudentManagementOverview = lazyNamed(() => import('./components/StudentManagementOverview'), 'StudentManagementOverview')
const SystemAdministrationOverview = lazyNamed(() => import('./components/SystemAdministration'), 'SystemAdministrationOverview')
const SystemDataOperationsWorkspace = lazyNamed(() => import('./components/SystemAdministration'), 'SystemDataOperationsWorkspace')
const SystemHealthWorkspace = lazyNamed(() => import('./components/SystemAdministration'), 'SystemHealthWorkspace')
const SystemJobsWorkspace = lazyNamed(() => import('./components/SystemAdministration'), 'SystemJobsWorkspace')
const SecurityOperationsPage = lazyNamed(() => import('./components/SecurityOperationsPage'), 'SecurityOperationsPage')
const MaintenanceNoticeBanner = lazyNamed(() => import('./components/MaintenanceWorkspaces'), 'MaintenanceNoticeBanner')
const MaintenanceWindowsPage = lazyNamed(() => import('./components/MaintenanceWorkspaces'), 'MaintenanceWindowsPage')
const RetentionOperationsPage = lazyNamed(() => import('./components/RetentionOperationsPage'), 'RetentionOperationsPage')
const ConfigurationBaselinePage = lazyNamed(() => import('./components/ConfigurationBaselinePage'), 'ConfigurationBaselinePage')
const LiveAttendance = lazyNamed(() => import('./components/LiveTeachingOperations'), 'LiveAttendance')
const LiveRegistrationControls = lazyNamed(() => import('./components/LiveTeachingOperations'), 'LiveRegistrationControls')
const LiveTimetabling = lazyNamed(() => import('./components/LiveTeachingOperations'), 'LiveTimetabling')
const StaffManagement = lazyNamed(() => import('./components/StaffManagement'), 'StaffManagement')
const StaffOfferAcceptancePage = lazyNamed(() => import('./components/StaffOfferAcceptancePage'), 'StaffOfferAcceptancePage')
const StaffCareersPage = lazyNamed(() => import('./components/StaffCareersPage'), 'StaffCareersPage')
const ScholarshipManagement = lazyNamed(() => import('./components/ScholarshipManagement'), 'ScholarshipManagement')
const LearningManagement = lazyNamed(() => import('./components/LearningManagement'), 'LearningManagement')
const StudentLearningPage = lazyNamed(() => import('./components/StudentLearning'), 'StudentLearningPage')
const AccommodationManagement = lazyNamed(() => import('./components/AccommodationManagement'), 'AccommodationManagement')
const StudentAccommodationPage = lazyNamed(() => import('./components/AccommodationManagement'), 'StudentAccommodationPage')
const InternshipManagement = lazyNamed(() => import('./components/InternshipManagement'), 'InternshipManagement')
const StudentInternshipPage = lazyNamed(() => import('./components/InternshipManagement'), 'StudentInternshipPage')
const StudentWelfarePage = lazyNamed(() => import('./components/WelfareManagement'), 'StudentWelfarePage')
const WelfareManagement = lazyNamed(() => import('./components/WelfareManagement'), 'WelfareManagement')
const GraduationManagement = lazyNamed(() => import('./components/GraduationManagement'), 'GraduationManagement')
const ProcurementManagement = lazyNamed(() => import('./components/ProcurementManagement'), 'ProcurementManagement')
const EnterpriseOperations = lazyNamed(() => import('./components/EnterpriseOperations'), 'EnterpriseOperations')
const AlumniSelfServicePage = lazyNamed(() => import('./components/AlumniSelfServicePage'), 'AlumniSelfServicePage')
const QualityManagement = lazyNamed(() => import('./components/QualityManagement'), 'QualityManagement')
const StudentQualitySurveysPage = lazyNamed(() => import('./components/QualityManagement'), 'StudentQualitySurveysPage')
const LiveExaminations = lazyNamed(() => import('./components/LiveExaminations'), 'LiveExaminations')
const LiveFinance = lazyNamed(() => import('./components/LiveFinance'), 'LiveFinance')
const LiveLibrary = lazyNamed(() => import('./components/LiveLibrary'), 'LiveLibrary')
const OfficialDocumentTemplates = lazyNamed(() => import('./components/LiveLibrary'), 'OfficialDocumentTemplates')
const Check4OperationsModule = lazyNamed(() => import('./components/check4/Check4OperationsModule'), 'Check4OperationsModule')
const Check5OperationsModule = lazyNamed(() => import('./components/check5/Check5OperationsModule'), 'Check5OperationsModule')
const PublicDocumentVerification = lazyNamed(() => import('./components/PublicDocumentVerification'), 'PublicDocumentVerification')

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

function resolveActiveRole(roleCodes: string[]): RoleName | undefined {
  const assignedRoles = roleCodes
    .map((roleCode) => roles.find((item) => roleCode === item.name.toUpperCase().replace(/[ /]+/g, '_'))?.name)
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
          navigate('/', { replace: true })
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

function PublicLandingPage() {
  const navigate = useNavigate()
  const [mobileNavOpen, setMobileNavOpen] = useState(false)
  const [institution, setInstitution] = useState<ApiPublicInstitutionProfile | null>(null)
  const [activeIntakes, setActiveIntakes] = useState<ApiIntake[]>([])
  const [programmes, setProgrammes] = useState<ApiProgramme[]>([])
  const [programmeCount, setProgrammeCount] = useState(0)
  const [publicInfoStatus, setPublicInfoStatus] = useState<'loading' | 'loaded' | 'unavailable'>('loading')

  useEffect(() => {
    if (!mobileNavOpen) return
    const closeOnEscape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') setMobileNavOpen(false)
    }
    document.addEventListener('keydown', closeOnEscape)
    return () => document.removeEventListener('keydown', closeOnEscape)
  }, [mobileNavOpen])

  useEffect(() => {
    let active = true
    void admissionsApi.catalog()
      .then((catalog) => {
        if (!active) return
        setInstitution(catalog.institution)
        setActiveIntakes(catalog.intakes.filter((intake) => intake.active))
        setProgrammes(catalog.programmes)
        setProgrammeCount(catalog.programmes.length)
        setPublicInfoStatus('loaded')
      })
      .catch(() => {
        if (active) setPublicInfoStatus('unavailable')
      })
    return () => { active = false }
  }, [])

  const institutionName = institution?.name.trim() || institutionDefaults.name
  const institutionShortName = institution?.shortName?.trim() || institution?.code || institutionDefaults.shortName
  const institutionLogoSource = institution?.logoDataUrl || institutionLogo
  const campusLocation = institution?.location || institutionDefaults.location
  const institutionContactItems: Array<{ label: string; href: string | null; icon: LucideIcon }> = [
    institution?.email ? { label: institution.email, href: `mailto:${institution.email}`, icon: Mail } : null,
    institution?.phone ? { label: institution.phone, href: `tel:${institution.phone.replace(/[^\d+]/g, '')}`, icon: Phone } : null,
    institution?.address || institution?.location ? {
      label: institution.address || institution.location || '',
      href: null,
      icon: Building2,
    } : null,
  ].filter((item): item is { label: string; href: string | null; icon: LucideIcon } => item !== null)
  const nextIntake = [...activeIntakes].sort((left, right) => left.closesOn.localeCompare(right.closesOn))[0]
  const nextClosingDate = nextIntake?.closesOn && !Number.isNaN(new Date(`${nextIntake.closesOn}T00:00:00`).getTime())
    ? format(new Date(`${nextIntake.closesOn}T00:00:00`), 'd MMM yyyy')
    : null

  return <main className="public-landing-page">
    <header className="public-landing-header" id="top">
      <a href="#top" className="public-landing-brand" aria-label={`${institutionName} home`}>
        <img src={institutionLogoSource} alt={institutionName} onError={(event) => {
          const fallback = new URL(institutionLogo, window.location.origin).href
          if (event.currentTarget.src !== fallback) {
            event.currentTarget.src = institutionLogo
          }
        }} />
        <span><strong>{institutionName}</strong><small>Institution services portal</small></span>
      </a>
      <nav id="public-landing-primary-nav" className={`public-landing-primary-nav${mobileNavOpen ? ' is-open' : ''}`} aria-label="Public navigation">
        <a href="#admissions" onClick={() => setMobileNavOpen(false)}>Admissions</a>
        <a href="#campus-services" onClick={() => setMobileNavOpen(false)}>Campus services</a>
        <a href="#portals" onClick={() => setMobileNavOpen(false)}>Portals</a>
        <a href="#public-faq" onClick={() => setMobileNavOpen(false)}>Help &amp; FAQs</a>
      </nav>
      <div className="public-landing-header-actions">
        <a className="public-landing-header-explore" href="#portals">Explore portals</a>
        <button
          type="button"
          className="public-landing-mobile-menu-toggle"
          aria-label={mobileNavOpen ? 'Close public navigation' : 'Open public navigation'}
          aria-expanded={mobileNavOpen}
          aria-controls="public-landing-primary-nav"
          onClick={() => setMobileNavOpen((open) => !open)}
        >
          {mobileNavOpen ? <X size={18} /> : <Menu size={18} />}
        </button>
        <Button type="button" size="sm" onClick={() => navigate('/login')}>Sign in to portal <ArrowRight size={14} /></Button>
      </div>
    </header>
    <section
      className="public-landing-hero"
      aria-labelledby="public-landing-hero-title"
      style={{
        backgroundImage: `linear-gradient(105deg, rgba(6, 24, 44, .68) 0%, rgba(6, 24, 44, .42) 55%, rgba(6, 24, 44, .18) 100%), url(${publicLandingBackground})`,
      }}
    >
      <div className="public-landing-hero-copy">
        <div className={`public-landing-live-pill public-landing-live-pill-${publicInfoStatus}`} role="status" aria-live="polite">
          <span aria-hidden="true" />
          {publicInfoStatus === 'loading'
            ? 'Loading current admissions information'
            : publicInfoStatus === 'unavailable'
              ? 'Admissions information is temporarily unavailable'
              : activeIntakes.length > 0
                ? 'Admissions information available'
                : 'No active intake currently published'}
        </div>
        <span className="public-landing-eyebrow">WELCOME TO {institutionShortName.toUpperCase()}</span>
        <h1 id="public-landing-hero-title">One institution.<br /><span>A clearer way forward.</span></h1>
        <p>Find the right place to begin, whether you are applying to study or signing in to services for your institutional account.</p>
        <div className="public-landing-actions">
          <Button type="button" onClick={() => navigate('/login')}>Institutional sign in <ArrowRight size={15} /></Button>
          <a className="public-landing-cta-secondary" href="#portals">Choose a portal <ArrowRight size={15} /></a>
        </div>
        <div className="public-landing-highlights" role="group" aria-label="Published institution information">
          <div><strong>{publicInfoStatus === 'loaded' ? activeIntakes.length : '—'}</strong><span>Active intakes</span></div>
          <div><strong>{publicInfoStatus === 'loaded' ? programmeCount : '—'}</strong><span>Listed programmes</span></div>
          <div><strong>{campusLocation}</strong><span>Institution location</span></div>
        </div>
      </div>
      <div className="public-landing-hero-media">
        <img src={publicLandingStudent} alt="Student using a phone to access online university services" />
        <div className="public-landing-image-caption"><span>{institutionName}</span><small>Admissions and student services</small></div>
        <aside className={`public-landing-admissions-status public-landing-admissions-status-${publicInfoStatus}`} aria-label="Admissions snapshot">
          <div className="public-landing-status-heading"><span><CalendarDays size={17} /></span><div><small>ADMISSIONS</small><strong>{publicInfoStatus === 'loaded' && activeIntakes.length > 0 ? 'Current opportunities' : 'Admissions update'}</strong></div></div>
          <p>{publicInfoStatus === 'loading'
            ? 'Checking the institution’s latest published intakes.'
            : publicInfoStatus === 'unavailable'
              ? 'Current intake details could not be loaded. Visit the applicant portal for updates.'
              : nextIntake
                ? `${nextIntake.name}${nextClosingDate ? ` · closes ${nextClosingDate}` : ''}`
                : 'There are no active intakes published right now. Check again for future opportunities.'}</p>
          <NavLink to="/applicant-portal">Open applicant portal <ArrowRight size={14} /></NavLink>
        </aside>
      </div>
    </section>
    <section className="public-landing-service-strip" aria-label="Institution services">
      <span>CONNECTED SERVICES</span>
      <div><span>Admissions</span><span>Academics</span><span>Finance</span><span>Student services</span></div>
    </section>
    <section className="public-landing-discover-section" id="admissions" aria-labelledby="public-landing-discover-title">
      <div className="public-landing-section-heading">
        <span className="public-landing-section-eyebrow">PLAN YOUR NEXT STEP</span>
        <h2 id="public-landing-discover-title">Admissions and study options</h2>
        <p>Review the current intakes and programmes published by {institutionName} before opening the applicant portal.</p>
      </div>
      <div className="public-landing-discover-grid">
        <article className="public-landing-discover-card">
          <div className="public-landing-discover-card-heading">
            <span><CalendarDays size={18} /></span>
            <div><h3>Current intakes</h3><p>{publicInfoStatus === 'loaded' ? `${activeIntakes.length} active` : 'Live availability'}</p></div>
          </div>
          {publicInfoStatus === 'loading'
            ? <p className="public-landing-discover-empty">Loading published intake information…</p>
            : publicInfoStatus === 'unavailable'
              ? <p className="public-landing-discover-empty">Intake information is temporarily unavailable. Check the applicant portal for updates.</p>
              : activeIntakes.length > 0
                ? <div className="public-landing-discover-list">
                  {[...activeIntakes].sort((left, right) => left.closesOn.localeCompare(right.closesOn)).slice(0, 3).map((intake) => {
                    const closingDate = intake.closesOn && !Number.isNaN(new Date(`${intake.closesOn}T00:00:00`).getTime())
                      ? format(new Date(`${intake.closesOn}T00:00:00`), 'd MMM yyyy')
                      : 'Closing date not published'
                    return <div key={intake.id}><strong>{intake.name}</strong><span>Closes {closingDate}</span></div>
                  })}
                </div>
                : <p className="public-landing-discover-empty">No active intakes are published right now. Visit again for future opportunities.</p>}
          <NavLink to="/applicant-portal">View admissions portal <ArrowRight size={14} /></NavLink>
        </article>
        <article className="public-landing-discover-card">
          <div className="public-landing-discover-card-heading">
            <span><BookOpen size={18} /></span>
            <div><h3>Study programmes</h3><p>{publicInfoStatus === 'loaded' ? `${programmeCount} listed` : 'Published catalogue'}</p></div>
          </div>
          {publicInfoStatus === 'loading'
            ? <p className="public-landing-discover-empty">Loading the published programme catalogue…</p>
            : publicInfoStatus === 'unavailable'
              ? <p className="public-landing-discover-empty">Programme information is temporarily unavailable. Check the applicant portal for updates.</p>
              : programmes.length > 0
                ? <div className="public-landing-discover-list">
                  {programmes.slice(0, 3).map((programme) => (
                    <div key={programme.id}><strong>{programme.name}</strong><span>{programme.code}{programme.faculty ? ` · ${programme.faculty}` : ''}</span></div>
                  ))}
                </div>
                : <p className="public-landing-discover-empty">No programmes have been published yet.</p>}
          <NavLink to="/applicant-portal">Browse programmes <ArrowRight size={14} /></NavLink>
        </article>
      </div>
    </section>
    <section className="public-landing-services" id="campus-services" aria-labelledby="public-landing-services-title">
      <div className="public-landing-section-heading">
        <span className="public-landing-section-eyebrow">ONE CONNECTED INSTITUTION</span>
        <h2 id="public-landing-services-title">Services for your campus journey</h2>
        <p>Explore the main service areas available through the institution’s digital portals.</p>
      </div>
      <div className="public-landing-service-grid">
        <article className="public-landing-service-card" id="admissions-service">
          <span><ClipboardList size={20} /></span>
          <h3>Admissions &amp; applications</h3>
          <p>Explore published intakes, submit an application, and follow its progress through the applicant portal.</p>
        </article>
        <article className="public-landing-service-card" id="academic-services">
          <span><BookOpen size={20} /></span>
          <h3>Academic services</h3>
          <p>Access academic information and records available to your student or institutional account.</p>
        </article>
        <article className="public-landing-service-card" id="finance-services">
          <span><CreditCard size={20} /></span>
          <h3>Finance &amp; payments</h3>
          <p>Review student finance information and payment services available through your account.</p>
        </article>
        <article className="public-landing-service-card" id="campus-support">
          <span><Building2 size={20} /></span>
          <h3>Campus support</h3>
          <p>Find the right institutional portal for student services, faculty, and campus teams.</p>
        </article>
      </div>
    </section>
    <section className="public-landing-portals-section" id="portals" aria-labelledby="public-landing-portals-title">
      <div className="public-landing-section-heading">
        <span className="public-landing-section-eyebrow">STUDENT &amp; STAFF ACCESS</span>
        <h2 id="public-landing-portals-title">Choose the right portal</h2>
        <p>Start with the account type that matches what you need to do.</p>
      </div>
      <div className="public-landing-portal-grid">
        <article className="public-landing-portal-card">
          <span className="public-landing-portal-icon"><UserRound size={21} /></span>
          <div className="public-landing-portal-kicker">FOR PROSPECTIVE STUDENTS</div>
          <h3>Applicant portal</h3>
          <p>Create an applicant account, start an application, or check your application progress.</p>
          <Button type="button" variant="outline" onClick={() => navigate('/applicant-portal')}>Open applicant portal <ArrowRight size={15} /></Button>
        </article>
        <article className="public-landing-portal-card">
          <span className="public-landing-portal-icon"><UsersRound size={21} /></span>
          <div className="public-landing-portal-kicker">FOR STUDENTS, FACULTY &amp; STAFF</div>
          <h3>Institutional workspace</h3>
          <p>Sign in to the workspace and services assigned to your institutional account.</p>
          <Button type="button" onClick={() => navigate('/login')}>Sign in to workspace <ArrowRight size={15} /></Button>
        </article>
      </div>
    </section>
    <section className="public-landing-journey-section" id="student-journey" aria-labelledby="public-landing-journey-title">
      <div className="public-landing-section-heading">
        <span className="public-landing-section-eyebrow">YOUR NEXT STEPS</span>
        <h2 id="public-landing-journey-title">A simple place to get started</h2>
      </div>
      <div className="public-landing-journey-grid">
        <article><span>01</span><div><h3>Find your portal</h3><p>Choose applicant access or institutional sign in above.</p></div></article>
        <article><span>02</span><div><h3>Use your account</h3><p>Sign in or create the applicant account needed for your journey.</p></div></article>
        <article><span>03</span><div><h3>Continue with confidence</h3><p>Use the portal to follow the services and updates available to you.</p></div></article>
      </div>
    </section>
    <section className="public-landing-faq-section" id="public-faq" aria-labelledby="public-landing-faq-title">
      <div className="public-landing-section-heading">
        <span className="public-landing-section-eyebrow">HELP &amp; GUIDANCE</span>
        <h2 id="public-landing-faq-title">A few quick answers</h2>
        <p>Find the right place to start, then use the relevant portal for account-specific information.</p>
      </div>
      <div className="public-landing-faq-list">
        <details open>
          <summary>Which portal should I use?</summary>
          <p>Use the applicant portal to explore admissions or manage an application. Use institutional sign-in for services assigned to your student, faculty, or staff account.</p>
        </details>
        <details>
          <summary>Where can I check open intakes and programmes?</summary>
          <p>The applicant portal contains the published intake windows and programme catalogue. The summary above reflects the information currently available from the institution.</p>
        </details>
        <details>
          <summary>What if I cannot sign in to my institutional account?</summary>
          <p>Open the sign-in page and use “Forgot password?” to request a reset link. If you still need help, contact the institution using the published details below.</p>
        </details>
        <details>
          <summary>Where can I read the privacy and usage information?</summary>
          <p>Visit the privacy, data protection, and terms pages linked below for the institution’s published notices and policies.</p>
        </details>
      </div>
    </section>
    <section className="public-landing-trust-section" id="records-privacy" aria-labelledby="public-landing-trust-title">
      <div className="public-landing-trust-icon"><ShieldCheck size={24} /></div>
      <div className="public-landing-trust-copy">
        <span className="public-landing-section-eyebrow">RECORDS &amp; PRIVACY</span>
        <h2 id="public-landing-trust-title">Your account. Your institution’s services.</h2>
        <p>Access to institutional workspace features is managed through assigned accounts and roles. Review the institution’s published notices for information about portal use and personal data.</p>
      </div>
      <nav aria-label="Privacy and policy information">
        <NavLink to="/legal/privacy">Privacy policy <ArrowRight size={14} /></NavLink>
        <NavLink to="/legal/data-protection">Data protection notice <ArrowRight size={14} /></NavLink>
      </nav>
    </section>
    <section className="public-landing-cta-band" aria-labelledby="public-landing-cta-title">
      <span className="public-landing-section-eyebrow">WELCOME TO {institutionShortName.toUpperCase()}</span>
      <h2 id="public-landing-cta-title">Ready to continue?</h2>
      <p>Choose your portal and take the next step with {institutionName}.</p>
      <div><Button type="button" onClick={() => navigate('/login')}>Sign in to portal <ArrowRight size={15} /></Button><Button type="button" variant="outline" className="public-landing-cta-secondary" onClick={() => navigate('/applicant-portal')}>Applicant portal <ArrowRight size={15} /></Button></div>
    </section>
    <footer className="public-landing-site-footer" id="contact">
      <div className="public-landing-footer-grid">
        <div className="public-landing-footer-brand">
          <div className="public-landing-brand">
            <img src={institutionLogoSource} alt="" onError={(event) => {
              const fallback = new URL(institutionLogo, window.location.origin).href
              if (event.currentTarget.src !== fallback) event.currentTarget.src = institutionLogo
            }} />
            <span><strong>{institutionName}</strong><small>Institution services portal</small></span>
          </div>
          <p>Official digital access to admissions and institutional services.</p>
        </div>
        <div className="public-landing-footer-column">
          <strong>Campus services</strong>
          <a href="#admissions">Admissions &amp; applications</a>
          <a href="#academic-services">Academic services</a>
          <a href="#finance-services">Finance &amp; payments</a>
        </div>
        <div className="public-landing-footer-column">
          <strong>Portals</strong>
          <NavLink to="/applicant-portal">Applicant portal</NavLink>
          <NavLink to="/login">Institutional sign in</NavLink>
          <a href="#student-journey">Getting started</a>
        </div>
        <address className="public-landing-footer-column public-landing-footer-contact">
          <strong>Contact {institutionName}</strong>
          {institutionContactItems.length > 0
            ? institutionContactItems.map(({ label, href, icon: ContactIcon }) => (
              <div className="public-landing-contact-item" key={label}>
                <span><ContactIcon size={15} /></span>
                {href ? <a href={href}>{label}</a> : <p>{label}</p>}
              </div>
            ))
            : <p className="public-landing-contact-empty">{publicInfoStatus === 'loading'
              ? 'Loading published contact details…'
              : publicInfoStatus === 'unavailable'
                ? 'Contact details could not be loaded right now.'
                : 'Contact details have not been published yet.'}</p>}
        </address>
      </div>
      <div className="public-landing-footer-bottom">
        <span>© {currentYear} {institutionName}</span>
        <nav aria-label="Legal information">
          <NavLink to="/legal/privacy">Privacy policy</NavLink>
          <NavLink to="/legal/terms">Terms of use</NavLink>
          <NavLink to="/legal/admissions-policy">Admissions policy</NavLink>
          <NavLink to="/legal/data-protection">Data protection</NavLink>
        </nav>
        <span>Powered by TIMS</span>
      </div>
    </footer>
    <BackToTopButton />
  </main>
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
  navigate(destination?.startsWith('/') ? destination : '/', { replace: true })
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
  const currentMeta = location.pathname === '/'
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
            {location.pathname !== '/' && <><NavLink to="/">Dashboard</NavLink><span aria-hidden="true">/</span></>}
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
            const isPortalDashboard = ['/', '/alumni/me', '/student/permits', '/student/finance', '/student/registrations', '/student/learning', '/student/results'].includes(location.pathname)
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
    ? roles.filter((item) => currentUser.roles.includes(item.name.toUpperCase().replace(/[ /]+/g, '_')))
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
      : ['/registration/course-registration', '/registration/approvals', '/registration/add-drop', '/registration/credit-load'].includes(pathname)
        ? <LiveRegistrationControls path={pathname} />
        : <SafeNavigate to="/registration" replace />} />
    <Route path="/examinations/*" element={pathname === '/examinations'
      ? <OperationalModuleRoute basePath="/examinations" items={examinationItems} />
      : ['/examinations/assessment-setup', '/examinations/exam-papers', '/examinations/exam-timetable', '/examinations/marks-entry', '/examinations/moderation', '/examinations/publication'].includes(pathname)
        ? <LiveExaminations path={pathname} />
        : <SafeNavigate to="/examinations" replace />} />
    <Route path="/finance/*" element={<LiveFinance path={pathname} />} />
    <Route path="/enterprise/*" element={<EnterpriseOperations path={pathname} />} />
    <Route path="/timetabling/*" element={pathname === '/timetabling'
      ? <OperationalModuleRoute basePath="/timetabling" items={timetablingItems} />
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
    <Route path="/welfare/*" element={<WelfareManagement />} />
    <Route path="/graduation/*" element={<GraduationManagement />} />
    <Route path="/quality/*" element={<QualityManagement />} />
    <Route path="/governance/*" element={<AcademicGovernance />} />
    <Route path="/finance/clearance/*" element={<LifecycleClearancePage />} />
    <Route path="/academic/student-workflows/*" element={<StudentWorkflowsAdminPage />} />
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
  return <div className="settings-layout"><div className="settings-nav"><div className="settings-nav-title">Settings</div>{['Institution identity', 'Theme & appearance', 'Academic calendar', 'Notifications', 'Roles & permissions'].map((item, index) => <button className={`settings-nav-item ${index === 1 ? 'active' : ''}`} key={item}>{index === 1 ? <SlidersHorizontal size={16} /> : <Settings2 size={16} />}{item}<ChevronRight size={14} className="ms-auto" /></button>)}</div><div className="settings-content"><Card className="settings-card"><div className="settings-card-heading"><div><div className="eyebrow">Interface system</div><h2>Theme & appearance</h2><p>Set the visual language your teams will use every day. Changes are saved locally in this frontend preview.</p></div><div className="settings-preview-mark"><div className="brand-mark"><span>T</span><i /></div></div></div><div className="settings-section"><div className="settings-section-heading"><div><h3>Color tokens</h3><p>Customize semantic colors without changing component code.</p></div><Badge tone="info">Admin only</Badge></div><div className="color-grid">{(Object.keys(draft) as Array<keyof ThemeColors>).map((key) => <label className="color-field" key={key}><span><i className="color-swatch" style={{ background: draft[key] }} />{key[0].toUpperCase() + key.slice(1)}</span><div className="color-input-wrap"><input type="color" value={draft[key]} onChange={(event) => updateColor(key, event.target.value)} aria-label={`${key} color`} /><input value={draft[key]} onChange={(event) => updateColor(key, event.target.value)} aria-label={`${key} hex value`} /></div></label>)}</div></div><div className="settings-section"><div className="settings-section-heading"><div><h3>Interface mode</h3><p>Choose the default viewing mode for your workspace.</p></div></div><div className="mode-options"><button className={`mode-option ${mode === 'light' ? 'selected' : ''}`} onClick={() => setMode('light')}><Sun size={18} /><span><strong>Light mode</strong><small>Bright, clear, and print-friendly</small></span>{mode === 'light' && <span className="mode-selected" />}</button><button className={`mode-option ${mode === 'dark' ? 'selected' : ''}`} onClick={() => setMode('dark')}><Moon size={18} /><span><strong>Dark mode</strong><small>Reduced glare for late sessions</small></span>{mode === 'dark' && <span className="mode-selected" />}</button></div></div><div className="settings-actions"><Button variant="ghost" onClick={() => setDraft(colors)}>Discard changes</Button><Button variant="outline" onClick={() => void reset()}>Reset palette</Button><Button onClick={save}>Save appearance</Button></div></Card><Card className="institution-card"><div className="table-card-head"><div><h2>Institution identity</h2><p>Shown across headers, reports, and official views.</p></div><Building2 size={20} className="header-icon" /></div><div className="identity-block"><div className="identity-logo">M</div><div><strong>{institutionDefaults.name}</strong><span>{institutionDefaults.type} · {institutionDefaults.location}</span><small>{institutionDefaults.address}</small></div><Button variant="outline" size="sm">Change logo</Button></div><div className="identity-fields"><label>Institution name<input value={institutionDefaults.name} readOnly /></label><label>Short name<input value={institutionDefaults.shortName} readOnly /></label><label>Contact email<input value={institutionDefaults.email} readOnly /></label><label>Phone number<input value={institutionDefaults.phone} readOnly /></label></div><div className="settings-footnote"><CircleHelp size={15} /><span>Institution identity settings are demo values in this frontend-only phase and are ready to connect to a configuration API.</span></div></Card></div></div>
}

function PermissionEmpty() {
  return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your signed-in account does not have access to this workspace. Ask an administrator to assign the required role or permission.</p></Card>
}

export default App
