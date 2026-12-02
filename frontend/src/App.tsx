import { useEffect, useRef, useState } from 'react'
import { BrowserRouter, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom'
import { format } from 'date-fns'
import toast, { Toaster } from 'react-hot-toast'
import Swal from 'sweetalert2'
import {
  ArrowRight,
  Bell,
  Building2,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  CircleHelp,
  ClipboardList,
  Command,
  Download,
  CreditCard,
  ExternalLink,
  Eye,
  EyeOff,
  Filter,
  GraduationCap,
  LogOut,
  Menu,
  LockKeyhole,
  Mail,
  Moon,
  MoreHorizontal,
  PanelLeft,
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
} from 'lucide-react'
import { Badge, Button, Card, KpiCard, LoadingSpinner } from './components/ui'
import { AppProvider, defaultColors, useAppContext, type ThemeColors } from './app-context'
import { Dashboard } from './components/Dashboard'
import { AcademicStructureRoute } from './components/AcademicStructure'
import { FilterModal, FormModal, ModuleWorkspace } from './components/ModuleWorkspace'
import { ModuleLanding, OperationalModuleRoute } from './components/OperationalModule'
import { Sidebar } from './components/Sidebar'
import { SettingsPage as SettingsWorkspace } from './components/SettingsPage'
import { StudentDocumentsPage, StudentInformation, StudentLifecyclePage, StudentPlacementPage } from './components/StudentInformation'
import { AdmissionsIntakePlanningPage, AdmissionsOverview, AdmissionsReportsPage, AdmissionsWorkflowPage, OnlineApplicationPage } from './components/AdmissionsWorkflow'
import { UsersRolesPage } from './components/UsersRolesPage'
import { admissionsApi, clearStaffToken, hasStaffToken, saveStaffToken, type ApiCurrentUser } from './admissions-api'
import {
  admissionsItems,
  attendanceItems,
  examinationItems,
  financeItems,
  genericOperationalGroups,
  institutionDefaults,
  moduleIcons,
  moduleRows,
  pageMeta,
  registrationItems,
  roles,
  studentManagementItems,
  timetablingItems,
  type Permission,
  type RoleName,
} from './data'
import './styles.css'

const defaultInstitutionLogo = '/institution-logo.svg'
const institutionLogo = import.meta.env.VITE_INSTITUTION_LOGO_URL || defaultInstitutionLogo

function App() {
  return <BrowserRouter><AppProvider><Routes>
    <Route path="/login" element={hasStaffToken() ? <Navigate to="/" replace /> : <LoginPage />} />
    <Route path="/forgot-password" element={<AuthFlowPage mode="forgot" />} />
    <Route path="/reset-password" element={<AuthFlowPage mode="reset" />} />
    <Route path="/activate" element={<AuthFlowPage mode="activate" />} />
    <Route path="/*" element={<Shell />} />
  </Routes><Toaster position="bottom-right" toastOptions={{ duration: 3200, style: { fontFamily: 'Poppins, sans-serif', borderRadius: '12px' } }} /></AppProvider></BrowserRouter>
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
      const response = await admissionsApi.login(String(form.get('email')), String(form.get('password')))
      if (response.mfaRequired && response.challengeToken) {
        setChallengeToken(response.challengeToken)
        setAvailableMethods(response.availableMethods)
        setMfaMethod(response.availableMethods.includes('EMAIL') ? 'EMAIL' : 'TOTP')
        return
      }
      if (!response.accessToken) throw new Error('Sign-in did not return an access token.')
      saveStaffToken(response.accessToken, remember)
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
      const response = await admissionsApi.verifyMfa(challengeToken, mfaMethod, mfaCode)
      if (!response.accessToken) throw new Error('Verification did not return an access token.')
      saveStaffToken(response.accessToken, remember)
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
  return <div className="login-page">
    <div className="login-brand"><img className="login-brand-logo" src={institutionLogo} alt="Institution logo" onError={(event) => { if (event.currentTarget.src !== new URL(defaultInstitutionLogo, window.location.origin).href) event.currentTarget.src = defaultInstitutionLogo }} /><div><div className="brand-name">Peculiar Metropolitan Institute</div><div className="brand-caption">TIMS · Institution operations</div></div></div>
    <div className="login-layout">
      <section className="login-aside"><div className="eyebrow">Tertiary institution management</div><h1>Keep the semester moving.</h1><p>A calm, governed operating layer for admissions, academics, finance, student services, and institutional decisions.</p><div className="login-aside-list"><div><span><ShieldCheck size={15} /></span><div><strong>Permission-led by design</strong><small>Roles and access stay visible at every step.</small></div></div><div><span><Zap size={15} /></span><div><strong>One institutional view</strong><small>Connect academic and operational work in one place.</small></div></div><div><span><Building2 size={15} /></span><div><strong>Built for your campus</strong><small>Configure identity, periods, policies, and colour tokens.</small></div></div></div><div className="login-aside-foot"><span>Peculiar Metropolitan Institute</span><span>© 2025 TIMS Admin</span></div></section>
      <section className="login-card">
        <img className="login-card-logo" src={institutionLogo} alt="Institution logo" onError={(event) => { if (event.currentTarget.src !== new URL(defaultInstitutionLogo, window.location.origin).href) event.currentTarget.src = defaultInstitutionLogo }} />
        {!challengeToken ? <>
          <div className="login-card-heading"><div className="login-icon"><LockKeyhole size={19} /></div><div><h2>Sign in to TIMS</h2><p>Use your institutional account to continue.</p></div></div>
          <form onSubmit={submit} className="login-form"><label>Institutional email<div className="login-input"><Mail size={16} /><input name="email" type="email" autoComplete="username" placeholder="name@institution.ac.ug" required /></div></label><label>Password<div className="login-input"><LockKeyhole size={16} /><input name="password" type={showPassword ? 'text' : 'password'} autoComplete="current-password" placeholder="Enter your password" required /><button type="button" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'}>{showPassword ? <EyeOff size={16} /> : <Eye size={16} />}</button></div></label><div className="login-options"><label className="remember-option"><input type="checkbox" checked={remember} onChange={(event) => setRemember(event.target.checked)} /> <span>Remember this device</span></label><button type="button" className="login-link" onClick={() => navigate('/forgot-password')}>Forgot password?</button></div><Button className="login-submit" type="submit" disabled={busy}>{busy ? 'Signing in…' : <>Sign in <ArrowRight size={15} /></>}</Button></form>
          <div className="login-demo-note"><CircleHelp size={15} /><span>Sign-in is verified by the TIMS backend. An administrator must invite you to activate your account.</span></div>
        </> : <>
          <div className="login-card-heading"><div className="login-icon"><ShieldCheck size={19} /></div><div><h2>Verify it’s you</h2><p>Complete your second sign-in step.</p></div></div>
          {availableMethods.length > 1 && <label className="login-form">Verification method<select className="auth-select" value={mfaMethod} onChange={(event) => setMfaMethod(event.target.value as 'EMAIL' | 'TOTP')}><option value="EMAIL">Email code</option><option value="TOTP">Authenticator app</option></select></label>}
          {mfaMethod === 'EMAIL' && <div className="auth-code-hint"><p>We’ll send a one-time code to your verified institutional email address.</p><Button type="button" variant="outline" onClick={() => void sendEmailCode()} disabled={busy}>{emailCodeSent ? 'Send another code' : 'Send email code'}</Button></div>}
          <form className="login-form" onSubmit={verifyMfa}><label>6-digit verification code<div className="login-input"><ShieldCheck size={16} /><input value={mfaCode} onChange={(event) => setMfaCode(event.target.value.replace(/\D/g, '').slice(0, 6))} inputMode="numeric" autoComplete="one-time-code" pattern="\d{6}" maxLength={6} required /></div></label><Button className="login-submit" type="submit" disabled={busy || (mfaMethod === 'EMAIL' && !emailCodeSent)}>{busy ? 'Verifying…' : 'Verify and sign in'}</Button></form>
          <button className="login-link auth-back-link" type="button" onClick={() => { setChallengeToken(''); setMfaCode(''); setEmailCodeSent(false) }}>Back to sign in</button>
        </>}
      </section>
    </div>
  </div>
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
  return <div className="login-page auth-flow-page"><section className="login-card">
    <img className="login-card-logo" src={institutionLogo} alt="Institution logo" onError={(event) => { if (event.currentTarget.src !== new URL(defaultInstitutionLogo, window.location.origin).href) event.currentTarget.src = defaultInstitutionLogo }} />
    <div className="login-card-heading"><div className="login-icon"><LockKeyhole size={19} /></div><div><h2>{title}</h2><p>{mode === 'forgot' ? 'Enter your email and we’ll send instructions if an account matches.' : 'Use a strong password with at least 12 characters.'}</p></div></div>
    {mode !== 'forgot' && !token ? <p className="auth-flow-error" role="alert">This link is missing its security token. Open the complete link from your email.</p> : <form onSubmit={submit} className="login-form">
      {mode === 'forgot' ? <label>Institutional email<div className="login-input"><Mail size={16} /><input type="email" name="email" autoComplete="email" required /></div></label> : <>
        <label>New password<div className="login-input"><LockKeyhole size={16} /><input type="password" name="password" minLength={12} maxLength={128} autoComplete="new-password" required /></div></label>
        <label>Confirm password<div className="login-input"><LockKeyhole size={16} /><input type="password" name="confirmPassword" minLength={12} maxLength={128} autoComplete="new-password" required /></div></label>
      </>}
      <Button className="login-submit" type="submit" disabled={busy}>{busy ? 'Please wait…' : mode === 'forgot' ? 'Send reset link' : mode === 'activate' ? 'Activate account' : 'Reset password'}</Button>
    </form>}
    <button className="login-link auth-back-link" type="button" onClick={() => navigate('/login')}>Back to sign in</button>
  </section></div>
}

function Shell() {
  const [collapsed, setCollapsed] = useState(false)
  const [mobileOpen, setMobileOpen] = useState(false)
  const [currentUser, setCurrentUser] = useState<ApiCurrentUser | null>(null)
  const [profileError, setProfileError] = useState('')
  const { role, setRole, mode, setMode } = useAppContext()
  const location = useLocation()
  const navigate = useNavigate()
  const isPublicApplicantRoute = location.pathname === '/admissions/online-application'
  const currentMeta = location.pathname === '/' ? { eyebrow: 'Institution overview', title: `${getGreeting()}${currentUser ? `, ${currentUser.firstName}` : ''}`, description: 'Here is what needs your attention across the institution today.' } : pageMeta[location.pathname] ?? pageMeta['/students']

  useEffect(() => {
    if (!hasStaffToken()) return
    let active = true
    admissionsApi.currentUser().then((user) => {
      if (!active) return
      setCurrentUser(user)
      setProfileError('')
      const backendRole = roles.find((item) => user.roles.includes(item.name.toUpperCase().replace(/ /g, '_').replace(/\//g, '_')))
      if (backendRole) setRole(backendRole.name)
    }).catch((error: unknown) => {
      if (!active) return
      const message = error instanceof Error ? error.message : 'Could not load your account profile.'
      setProfileError(message)
      toast.error(message)
      if (error instanceof Error && error.message.includes('session is missing or expired')) {
        clearStaffToken()
        navigate('/login', { replace: true })
      }
    })
    return () => { active = false }
  }, [navigate, setRole])

  if (!hasStaffToken() && !isPublicApplicantRoute) {
    return <Navigate to="/login" state={{ from: location.pathname }} replace />
  }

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
    clearStaffToken()
    setCurrentUser(null)
    toast.success('You have been logged out successfully.')
    navigate('/login', { replace: true })
  }

  return <div className={`shell ${collapsed ? 'shell-collapsed' : ''}`}>
    <Sidebar collapsed={collapsed} mobileOpen={mobileOpen} role={role} onCollapsedChange={setCollapsed} onMobileClose={() => setMobileOpen(false)} />
    <main className="main-panel">
      <header className="topbar">
        <div className="topbar-left"><button className="mobile-menu-button" onClick={() => setMobileOpen(true)} aria-label="Open navigation"><Menu size={20} /></button><div className="breadcrumb"><span>Workspace</span><span>/</span><strong>{currentMeta.title}</strong></div></div>
        <div className="topbar-actions">
          <div className="topbar-search"><Search size={17} /><input aria-label="Search institution" placeholder="Search anything" /><kbd>⌘ K</kbd></div>
          <button className="icon-button" aria-label="Help"><CircleHelp size={19} /></button>
          <button className="icon-button notification-button" aria-label="Notifications"><Bell size={19} /><span /></button>
          <button className="theme-toggle" aria-label="Toggle dark mode" onClick={() => setMode(mode === 'light' ? 'dark' : 'light')}>{mode === 'light' ? <Moon size={17} /> : <Sun size={17} />}</button>
          {!isPublicApplicantRoute && <HeaderProfileMenu currentUser={currentUser} onLogout={() => void logout()} />}
        </div>
      </header>
      <div className="content-wrap">
        <div className={`page-intro${location.pathname === '/' ? ' page-intro-dashboard' : ''}`}><div><div className="eyebrow">{currentMeta.eyebrow}</div><h1>{currentMeta.title}</h1><p>{currentMeta.description}</p></div><div className="page-intro-actions"><span className="live-chip"><i />{location.pathname === '/' ? ' Demo data' : ' Live data preview'}</span><button className="icon-button only-desktop" aria-label="Panel options"><SlidersHorizontal size={18} /></button></div></div>
        <RouteTransitionLoader />
        <RoutesOutlet currentUser={currentUser} profileError={profileError} />
      </div>
    </main>
  </div>
}

function HeaderProfileMenu({ currentUser, onLogout }: { currentUser: ApiCurrentUser | null; onLogout: () => void }) {
  const [open, setOpen] = useState(false)
  const containerRef = useRef<HTMLDivElement>(null)
  const navigate = useNavigate()
  const fullName = currentUser ? `${currentUser.firstName} ${currentUser.lastName}` : 'Loading profile…'
  const initials = currentUser ? `${currentUser.firstName[0] ?? ''}${currentUser.lastName[0] ?? ''}`.toUpperCase() : '…'
  const roleName = currentUser?.roles[0] ? displayRoleName(currentUser.roles[0]) : 'Staff account'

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
    {open && <div className="header-profile-menu" aria-label="Account options">
      <div className="header-profile-summary"><span className="header-profile-avatar">{initials}</span><span><strong>{fullName}</strong><small>{currentUser?.email ?? 'Loading account details…'}</small><em>{roleName}</em></span></div>
      <div className="header-profile-divider" />
      <button type="button" onClick={() => { setOpen(false); navigate('/profile') }}><UserRound size={15} />My profile</button>
      <button type="button" onClick={() => { setOpen(false); navigate('/settings') }}><Settings2 size={15} />Settings</button>
      <div className="header-profile-divider" />
      <button type="button" className="header-profile-logout" onClick={() => { setOpen(false); onLogout() }}><LogOut size={15} />Log out</button>
    </div>}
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
  const { pathname } = useLocation()

  if (pathname === '/admissions/online-application') return <OnlineApplicationPage />
  if (!hasStaffToken()) return <Navigate to="/login" state={{ from: pathname }} replace />
  if (pathname === '/admissions') return <AdmissionsOverview />
  if (pathname === '/admissions/intake-planning') return <AdmissionsIntakePlanningPage />
  if (pathname === '/admissions/reports') return <AdmissionsReportsPage />
  if (['/admissions/application-pipeline', '/admissions/applicant-review', '/admissions/document-verification', '/admissions/offers-decisions', '/admissions/matriculation'].includes(pathname)) return <AdmissionsWorkflowPage path={pathname} />
  return <ModuleWorkspace path={pathname} />
}

function StudentManagementRoute() {
  const { pathname } = useLocation()

  if (pathname === '/students') return <ModuleLanding basePath="/students" items={studentManagementItems} steps={[
    { label: 'Student directory', href: '/students/directory' },
    { label: 'Placement data', href: '/students/placement' },
    { label: 'Lifecycle', href: '/students/lifecycle' },
    { label: 'Documents', href: '/students/documents' },
  ]} />
  if (pathname === '/students/directory') return <StudentInformation />
  if (pathname === '/students/placement') return <StudentPlacementPage />
  if (pathname === '/students/lifecycle') return <StudentLifecyclePage />
  if (pathname === '/students/documents') return <StudentDocumentsPage />

  return <ModuleWorkspace path={pathname} />
}

function RoutesOutlet({ currentUser, profileError }: { currentUser: ApiCurrentUser | null; profileError: string }) {
  return <div className="route-content"><Routes>
    <Route path="/" element={<Dashboard />} />
    <Route path="/admissions/*" element={<AdmissionsRoute />} />
    <Route path="/students/*" element={<StudentManagementRoute />} />
    <Route path="/academics/*" element={<AcademicStructureRoute />} />
    <Route path="/registration/*" element={<OperationalModuleRoute basePath="/registration" items={registrationItems} />} />
    <Route path="/examinations/*" element={<OperationalModuleRoute basePath="/examinations" items={examinationItems} />} />
    <Route path="/finance/*" element={<OperationalModuleRoute basePath="/finance" items={financeItems} />} />
    <Route path="/timetabling/*" element={<OperationalModuleRoute basePath="/timetabling" items={timetablingItems} />} />
    <Route path="/attendance/*" element={<OperationalModuleRoute basePath="/attendance" items={attendanceItems} />} />
    {genericOperationalGroups.map(({ basePath, items }) => <Route key={basePath} path={`${basePath}/*`} element={<OperationalModuleRoute basePath={basePath} items={items} />} />)}
    <Route path="/users" element={<UsersRolesPage />} />
    <Route path="/profile" element={<ProfilePage user={currentUser} error={profileError} />} />
    <Route path="/settings/*" element={<SettingsWorkspace />} />
    <Route path="*" element={<Navigate to="/" replace />} />
  </Routes></div>
}

function ProfilePage({ user, error }: { user: ApiCurrentUser | null; error: string }) {
  if (!user) return <Card className="profile-page-card"><p>{error || 'Loading your profile…'}</p></Card>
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

function RouteTransitionLoader() {
  const location = useLocation()
  const [loading, setLoading] = useState(false)

  useEffect(() => {
    setLoading(true)
    const timer = window.setTimeout(() => setLoading(false), 260)
    return () => window.clearTimeout(timer)
  }, [location.pathname])

  if (!loading) return null

  return <div className="route-transition-loader" role="status" aria-live="polite">
    <div className="route-transition-card">
      <LoadingSpinner size="md" label="Loading module" />
      <span>Loading module…</span>
    </div>
  </div>
}

function StudentsPage() {
  return <StudentInformation />
}

function UsersPage() {
  const { role, setRole, can } = useAppContext()
  if (!can('users.manage')) return <PermissionEmpty />
  return <><div className="module-toolbar"><div className="toolbar-search"><Search size={16} /><input placeholder="Search users or roles" /></div><div className="toolbar-actions"><Button variant="outline" size="sm"><Download size={15} /> Export matrix</Button><Button size="sm" onClick={() => toast.success('Invite workflow opened.')}><Plus size={15} /> Invite user</Button></div></div><div className="users-layout"><Card className="roles-card"><div className="table-card-head"><div><h2>Role templates</h2><p>Permission-led access definitions</p></div><ShieldCheck size={19} className="header-icon" /></div><div className="role-list">{roles.map((item) => <button className={`role-list-item ${item.name === role ? 'selected' : ''}`} key={item.name} onClick={() => { setRole(item.name); toast.success(`Previewing ${item.name}`) }}><span className="role-avatar" style={{ background: item.color }}>{item.shortName}</span><span><strong>{item.name}</strong><small>{item.permissions.length} permissions</small></span><ChevronRight size={16} /></button>)}</div></Card><Card className="permission-card"><div className="table-card-head"><div><div className="eyebrow">Currently previewing</div><h2>{role}</h2><p>Use this matrix to review what the selected role can access.</p></div><Badge tone="success">Active template</Badge></div><div className="permission-grid">{['View dashboard', 'Review admissions', 'Manage student records', 'Edit curriculum', 'Approve registration', 'Process examinations', 'View finance', 'Export reports', 'Manage users', 'Configure settings'].map((permission) => <div className="permission-row" key={permission}><span className="permission-check"><ShieldCheck size={13} /></span><span>{permission}</span><span className="permission-state">Granted</span></div>)}</div><div className="permission-note"><CircleHelp size={16} /><span>Frontend guards are active for this preview. Server-side enforcement should mirror these permission IDs when the API is connected.</span></div></Card></div></>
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
  const navigate = useNavigate()
  return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to this workspace. Switch the RBAC preview role or ask an administrator to grant the required permission.</p><Button onClick={() => navigate('/users')}>Review access matrix</Button></Card>
}

export default App
