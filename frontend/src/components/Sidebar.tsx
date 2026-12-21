import { useEffect, useState } from 'react'
import { NavLink, useLocation, useNavigate } from 'react-router-dom'
import { ChevronRight, Clock3, ExternalLink, Minus, MoreHorizontal, PanelLeft, Plus, X, type LucideIcon } from 'lucide-react'
import { useAppContext } from '../app-context'
import { admissionsApi } from '../admissions-api'
import {
  academicStructureItems,
  admissionsItems,
  adminNavigationItems,
  attendanceItems,
  check4Items,
  enterpriseItems,
  examinationItems,
  financeItems,
  genericOperationalGroups,
  moduleIcons,
  notificationItems,
  navigationItems,
  pageMeta,
  registrationItems,
  sponsorSelfServiceItems,
  studentSelfServiceItems,
  studentManagementItems,
  timetablingItems,
  type NavigationItem,
  type Permission,
  type RoleName,
} from '../data'
import { AcademicStructureNav } from './AcademicStructure'
import type { ApiCurrentUser } from '../admissions-api'
import { Skeleton } from './ui'

type SidebarProps = {
  collapsed: boolean
  mobileOpen: boolean
  role: RoleName | null
  currentUser: ApiCurrentUser | null
  onCollapsedChange: (collapsed: boolean) => void
  onMobileClose: () => void
}

type SubNavigationItem = {
  label: string
  href: string
  icon: LucideIcon
  permission?: Permission
}

const groupedNavigationPaths = new Set([
  '/admissions',
  '/academics',
  '/students',
  '/staff',
  '/notifications',
  '/registration',
  '/examinations',
  '/enterprise',
  '/finance',
  '/timetabling',
  '/attendance',
  ...genericOperationalGroups.map((group) => group.basePath),
])

function isNavigationGroupActive(groupPath: string, pathname: string) {
  return pathname.startsWith(groupPath)
    || check4Items.some((item) => item.parentPath === groupPath && pathname.startsWith(item.href))
    || genericOperationalGroups.some((group) => group.basePath === groupPath && group.items.some((item) => item.href === pathname))
    || (groupPath === '/finance' && pathname === '/enterprise/finance')
    || (groupPath === '/examinations' && pathname === '/enterprise/exam-scripts')
}

export function Sidebar({ collapsed, mobileOpen, role, currentUser, onCollapsedChange, onMobileClose }: SidebarProps) {
  const [modulesOpen, setModulesOpen] = useState(true)
  const [openGroup, setOpenGroup] = useState<string | null>(null)
  const [recentPaths, setRecentPaths] = useState<string[]>([])
  const [institutionContext, setInstitutionContext] = useState({
    institution: 'Institution workspace',
    academicPeriod: 'Loading academic context…',
    error: '',
  })
  const { can } = useAppContext()
  const location = useLocation()
  const navigate = useNavigate()
  const ModulesDisclosure = modulesOpen ? Minus : Plus
  const selfServiceItems = role === 'Student'
    ? studentSelfServiceItems
    : role === 'Parent / Sponsor'
      ? sponsorSelfServiceItems
      : navigationItems
  const visibleMain = selfServiceItems
    .filter((item) => can(item.permission))
  const visibleAdmin = adminNavigationItems.filter((item) => can(item.permission))
  const activeGroup = [...visibleMain, ...visibleAdmin]
    .find((item) => groupedNavigationPaths.has(item.href) && isNavigationGroupActive(item.href, location.pathname))

  useEffect(() => {
    setOpenGroup(activeGroup?.href ?? null)
  }, [activeGroup?.href, location.pathname, role])

  useEffect(() => {
    setRecentPaths((paths) => [location.pathname, ...paths.filter((path) => path !== location.pathname)].slice(0, 3))
  }, [location.pathname])

  useEffect(() => {
    let active = true
    if (!currentUser) {
      setInstitutionContext({ institution: 'Institution workspace', academicPeriod: 'Loading account context…', error: '' })
      return () => { active = false }
    }

    const canReadInstitution = can('settings.manage')
    const canReadAcademicPeriods = can('academics.view')
    if (!canReadInstitution && !canReadAcademicPeriods) {
      setInstitutionContext({
        institution: 'Institution workspace',
        academicPeriod: 'Academic context is not available to this role',
        error: '',
      })
      return () => { active = false }
    }

    const institutionRequest = canReadInstitution ? admissionsApi.currentInstitution() : Promise.resolve(null)
    const periodsRequest = canReadAcademicPeriods ? admissionsApi.academicPeriods() : Promise.resolve(null)
    void Promise.allSettled([institutionRequest, periodsRequest] as const).then(([institutionResult, periodsResult]) => {
      if (!active) return
      const errors: string[] = []
      const institution = institutionResult.status === 'fulfilled' ? institutionResult.value : null
      if (institutionResult.status === 'rejected') errors.push('Institution details could not be loaded.')

      const periods = periodsResult.status === 'fulfilled' ? periodsResult.value : null
      if (periodsResult.status === 'rejected') errors.push('Academic period could not be loaded.')
      const activePeriod = periods?.find((period) => period.active)
      const periodName = activePeriod
        ? `${activePeriod.academicYear} · ${formatSemester(activePeriod.semester)}`
        : periods
          ? 'No active academic period'
          : canReadAcademicPeriods
            ? 'Academic period unavailable'
            : 'Academic context is not available to this role'

      setInstitutionContext({
        institution: institution
          ? institution.shortName?.trim() || institution.name
          : canReadInstitution ? 'Institution details unavailable' : 'Institution workspace',
        academicPeriod: periodName,
        error: errors.join(' '),
      })
    })
    return () => { active = false }
  }, [can, currentUser?.id, currentUser?.institutionId])

  return <aside className={`sidebar ${collapsed ? 'sidebar-collapsed' : ''} ${mobileOpen ? 'sidebar-mobile-open' : ''}`}>
    <div className="sidebar-brand">
      <div className="brand-mark"><span>T</span><i /></div>
      {!collapsed && <div><div className="brand-name">TIMS<span> admin</span></div><div className="brand-caption">Tertiary Institution Management System</div></div>}
      <button className="sidebar-close d-lg-none" onClick={onMobileClose} aria-label="Close navigation"><X size={18} /></button>
    </div>
    {can('academics.view') ? <button type="button" className="institution-switcher" title={institutionContext.error || 'Open institution and campus settings'}
      aria-label="Open institution and campus settings" onClick={() => navigate('/academics/institutions')}>
      <div className="institution-avatar">{institutionContext.institution.slice(0, 1).toUpperCase()}</div>
      {!collapsed && <div className="institution-details"><strong>{institutionContext.institution}</strong><span>{institutionContext.academicPeriod}</span></div>}
      {!collapsed && <ExternalLink size={14} className="text-muted" aria-hidden="true" />}
    </button> : <div className="institution-switcher">
      <div className="institution-avatar">{institutionContext.institution.slice(0, 1).toUpperCase()}</div>
      {!collapsed && <div className="institution-details"><strong>{institutionContext.institution}</strong><span>{institutionContext.academicPeriod}</span></div>}
    </div>}
    <div className="sidebar-scroll">
      {recentPaths.length > 0 && <section className="sidebar-quick-section" aria-label="Recently visited pages">
        <div className="sidebar-section-label">Recent</div>
        <nav className="sidebar-nav" aria-label="Recently visited pages">
          {recentPaths.map((path) => {
            const Icon = moduleIcons[path] ?? Clock3
            const label = pageMeta[path]?.title ?? 'Workspace'
            return <NavLink key={path} to={path} onClick={onMobileClose} title={collapsed ? label : undefined}
              className={({ isActive }) => `nav-item ${isActive ? 'nav-item-active' : ''}`}>
              <Icon size={18} strokeWidth={1.8} /><span>{label}</span>
            </NavLink>
          })}
        </nav>
      </section>}
      <div className="sidebar-section-toggle-wrap">
        <button className="sidebar-section-toggle" type="button" aria-expanded={modulesOpen} onClick={() => setModulesOpen((open) => !open)}>
          <span className="sidebar-section-label">Modules</span>
          {!collapsed && <ModulesDisclosure size={14} className="sidebar-disclosure-icon" aria-hidden="true" />}
        </button>
      </div>
      {modulesOpen && <nav className="sidebar-nav" aria-label="Module navigation">
        {visibleMain.map((item) => {
          if (item.href === '/admissions') {
            return <ModuleNavigationGroup key={item.href} item={item} items={admissionsItems} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
          }
          if (item.href === '/academics') {
            return <AcademicStructureNav key={item.href} item={item} items={academicStructureItems} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
          }
          if (item.href === '/students') {
            return <ModuleNavigationGroup key={item.href} item={item} items={studentManagementItems} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
          }
          if (item.href === '/notifications') {
            return <ModuleNavigationGroup key={item.href} item={item} items={notificationItems} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
          }
          if (item.href === '/registration') {
            return <ModuleNavigationGroup key={item.href} item={item} items={registrationItems} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
          }
          if (item.href === '/examinations') {
            return <ModuleNavigationGroup key={item.href} item={item} items={examinationItems} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
          }
          if (item.href === '/finance') {
            return <ModuleNavigationGroup key={item.href} item={item} items={financeItems} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
          }
          if (item.href === '/enterprise') {
            return <ModuleNavigationGroup key={item.href} item={item} items={enterpriseItems} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
          }
          if (item.href === '/timetabling') {
            return <ModuleNavigationGroup key={item.href} item={item} items={timetablingItems} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
          }
          if (item.href === '/attendance') {
            return <ModuleNavigationGroup key={item.href} item={item} items={attendanceItems} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
          }
          const workflow = genericOperationalGroups.find((group) => group.basePath === item.href)
          if (workflow) {
            return <ModuleNavigationGroup key={item.href} item={item} items={workflow.items} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
          }
          return <NavItem key={item.href} item={item} collapsed={collapsed} onNavigate={onMobileClose} />
        })}
      </nav>}
      {visibleAdmin.length > 0 && <>
        <div className="sidebar-section-label sidebar-section-admin">Administration</div>
        <nav className="sidebar-nav" aria-label="Administration navigation">{visibleAdmin.map((item) => {
          const workflow = genericOperationalGroups.find((group) => group.basePath === item.href)
          return workflow
            ? <ModuleNavigationGroup key={item.href} item={item} items={workflow.items} collapsed={collapsed} open={openGroup === item.href} onOpenChange={(open) => setOpenGroup(open ? item.href : null)} onNavigate={onMobileClose} />
            : <NavItem key={item.href} item={item} collapsed={collapsed} onNavigate={onMobileClose} />
        })}</nav>
      </>}
    </div>
    <div className="sidebar-profile">
      <div className="profile-avatar">{currentUser ? `${currentUser.firstName[0] ?? ''}${currentUser.lastName[0] ?? ''}`.toUpperCase() : '…'}</div>
      {!collapsed && <div className="profile-copy"><strong>{currentUser ? `${currentUser.firstName} ${currentUser.lastName}` : <Skeleton className="sidebar-profile-name-skeleton" />}</strong><span>{role ?? ''}</span></div>}
      {!collapsed && <button type="button" className="profile-more" aria-label={can('settings.manage') ? 'Open settings' : 'Open profile'}
        title={can('settings.manage') ? 'Settings' : 'My profile'} onClick={() => navigate(can('settings.manage') ? '/settings' : '/profile')}><MoreHorizontal size={18} /></button>}
    </div>
    <button type="button" className="collapse-button" onClick={() => onCollapsedChange(!collapsed)}
      aria-label={collapsed ? 'Expand navigation' : 'Collapse navigation'} title={collapsed ? 'Expand navigation' : 'Collapse navigation'}>
      {collapsed ? <ChevronRight size={18} /> : <PanelLeft size={17} />}
    </button>
  </aside>
}

function formatSemester(semester: string) {
  if (semester === 'SEMESTER_ONE') return 'Semester I'
  if (semester === 'SEMESTER_TWO') return 'Semester II'
  if (semester === 'SUMMER') return 'Summer'
  return semester.replace(/_/g, ' ')
}

function NavItem({ item, collapsed, onNavigate }: { item: NavigationItem; collapsed: boolean; onNavigate: () => void }) {
  const Icon = item.icon
  return <NavLink to={item.href} onClick={onNavigate} className={({ isActive }) => `nav-item ${isActive ? 'nav-item-active' : ''}`} title={collapsed ? item.label : undefined}>
    <Icon size={18} strokeWidth={1.8} /><span>{item.label}</span>{item.badge && !collapsed && <small>{item.badge}</small>}
  </NavLink>
}

function ModuleNavigationGroup({ item, items, collapsed, open, onOpenChange, onNavigate }: {
  item: NavigationItem
  items: SubNavigationItem[]
  collapsed: boolean
  open: boolean
  onOpenChange: (open: boolean) => void
  onNavigate: () => void
}) {
  const location = useLocation()
  const { can } = useAppContext()
  const Icon = item.icon
  const active = isNavigationGroupActive(item.href, location.pathname)
  const DisclosureIcon = open ? Minus : Plus
  const linksId = `${item.href.slice(1).replace(/\//g, '-')}-links`
  const visibleItems = items.filter((subItem) => !subItem.permission || can(subItem.permission))

  if (collapsed) {
    return <NavLink to={item.href} onClick={onNavigate} title={item.label} aria-label={item.label} className={({ isActive }) => `nav-item ${isActive ? 'nav-item-active' : ''}`}>
      <Icon size={18} strokeWidth={1.8} />
    </NavLink>
  }

  return <div className={`academic-nav-group ${active ? 'academic-nav-group-active' : ''}`}>
    <button className={`nav-item academic-nav-trigger ${active ? 'academic-nav-trigger-active' : ''}`} type="button" aria-expanded={open} aria-controls={linksId} onClick={() => onOpenChange(!open)}>
      <Icon size={18} strokeWidth={1.8} />
      <span>{item.label}</span>
      <DisclosureIcon size={14} className="academic-nav-disclosure" aria-hidden="true" />
    </button>
    {open && <div className="academic-subnav" id={linksId}>
      {visibleItems.map((subItem) => { const SubIcon = subItem.icon; return <NavLink key={subItem.href} to={subItem.href} onClick={onNavigate} className={({ isActive }) => `academic-subnav-item ${isActive ? 'academic-subnav-item-active' : ''}`}>
        <SubIcon size={14} strokeWidth={1.8} aria-hidden="true" />
        <span>{subItem.label}</span>
      </NavLink> })}
    </div>}
  </div>
}