import { GraduationCap, LayoutDashboard, LogOut, Moon, Plus, Search, Sun, X } from 'lucide-react'
import { useAppContext } from '../../app-context'

type ApplicantSidebarAccount = { firstName: string; lastName: string; email: string }

export function ApplicantPortalSidebar({ account, activeView, working, mobileOpen, onClose, onDashboard, onNewApplication,
  onLegacyTracking, onSignOut }: {
  account: ApplicantSidebarAccount | null
  activeView: string
  working: boolean
  mobileOpen: boolean
  onClose: () => void
  onDashboard: () => void
  onNewApplication: () => void
  onLegacyTracking: () => void
  onSignOut: () => void
}) {
  const { mode, setMode } = useAppContext()
  return <aside className={`applicant-portal-sidebar${mobileOpen ? ' applicant-portal-sidebar-open' : ''}`} aria-label="Applicant portal navigation">
    <div className="applicant-portal-sidebar-brand">
      <span><GraduationCap size={19} /></span>
      <div><strong>TIMS</strong><small>Applicant workspace</small></div>
      <button type="button" className="applicant-portal-sidebar-close" aria-label="Close applicant navigation" onClick={onClose}><X size={18} /></button>
    </div>
    {account
      ? <div className="applicant-portal-sidebar-account">
        <span className="applicant-portal-sidebar-avatar" aria-hidden="true">
          {account.firstName.charAt(0)}{account.lastName.charAt(0)}
        </span>
        <span><strong>{account.firstName} {account.lastName}</strong><small>{account.email}</small></span>
      </div>
      : <p className="applicant-portal-sidebar-prompt">Sign in or create an account to manage your applications.</p>}
    <nav className="applicant-portal-sidebar-nav">
      {account && <>
        <button type="button" className={activeView === 'dashboard' ? 'active' : ''} aria-current={activeView === 'dashboard' ? 'page' : undefined} onClick={() => { onDashboard(); onClose() }}>
          <LayoutDashboard size={16} />My applications
        </button>
        <button type="button" className={activeView === 'new-application' ? 'active' : ''} aria-current={activeView === 'new-application' ? 'page' : undefined} onClick={() => { onNewApplication(); onClose() }}>
          <Plus size={16} />New application
        </button>
      </>}
      <button type="button" className={activeView === 'legacy-tracking' ? 'active' : ''} aria-current={activeView === 'legacy-tracking' ? 'page' : undefined} onClick={() => { onLegacyTracking(); onClose() }}>
        <Search size={16} />Track older application
      </button>
    </nav>
    {account && <div className="applicant-portal-sidebar-footer">
      <button type="button" className="applicant-portal-theme-toggle" aria-label="Toggle dark mode" title="Toggle dark mode" onClick={() => setMode(mode === 'dark' ? 'light' : 'dark')}>{mode === 'dark' ? <Sun size={16} /> : <Moon size={16} />}</button>
      <button type="button" onClick={() => { onSignOut(); onClose() }} disabled={working}><LogOut size={16} />Sign out</button>
    </div>}
  </aside>
}
