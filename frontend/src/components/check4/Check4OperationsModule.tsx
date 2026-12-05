import { Link, useLocation } from 'react-router-dom'
import {
  CalendarDays,
  CreditCard,
  FileCheck2,
  GraduationCap,
  Library,
  Network,
  ShieldCheck,
  type LucideIcon,
} from 'lucide-react'
import { TimetableSolverWorkspace } from './TimetableSolverWorkspace'
import { PersonIdentityWorkspace } from './PersonIdentityWorkspace'
import { AlumniOperationsWorkspace } from './AlumniOperationsWorkspace'
import { ELibraryAccessWorkspace } from './ELibraryAccessWorkspace'
import { Mt940ImportWorkspace } from './Mt940ImportWorkspace'
import { DocumentIntegrityWorkspace } from './DocumentIntegrityWorkspace'

type Section = 'timetable' | 'identity' | 'alumni' | 'repository' | 'bank' | 'integrity'

const sections: Array<{ key: Section; label: string; href: string; icon: LucideIcon }> = [
  { key: 'timetable', label: 'Timetable solver', href: '/check4/timetable', icon: CalendarDays },
  { key: 'identity', label: 'Person identity', href: '/check4/identity', icon: Network },
  { key: 'alumni', label: 'Alumni operations', href: '/check4/alumni', icon: GraduationCap },
  { key: 'repository', label: 'E-library access', href: '/check4/repository', icon: Library },
  { key: 'bank', label: 'MT940 bank feed', href: '/check4/bank', icon: CreditCard },
  { key: 'integrity', label: 'Document integrity', href: '/check4/integrity', icon: FileCheck2 },
]

function sectionFor(pathname: string): Section {
  if (pathname.endsWith('/identity')) return 'identity'
  if (pathname.endsWith('/alumni')) return 'alumni'
  if (pathname.endsWith('/repository')) return 'repository'
  if (pathname.endsWith('/bank')) return 'bank'
  if (pathname.endsWith('/integrity')) return 'integrity'
  return 'timetable'
}

export function Check4OperationsModule() {
  const { pathname } = useLocation()
  const section = sectionFor(pathname)
  return <div className="graduation-workspace module-workspace">
    <div className="module-toolbar">
      <nav className="staff-workspace-nav scholarship-tabs" aria-label="CHECK4 operations">
        {sections.map(({ key, label, href, icon: Icon }) =>
          <Link key={key} to={href} className={section === key ? 'active' : ''}>
            <Icon size={15} />{label}
          </Link>)}
      </nav>
      <div className="toolbar-actions"><ShieldCheck size={16} /><span>Institution-scoped workflows</span></div>
    </div>
    {section === 'timetable' ? <TimetableSolverWorkspace /> :
      section === 'identity' ? <PersonIdentityWorkspace /> :
      section === 'alumni' ? <AlumniOperationsWorkspace /> :
      section === 'repository' ? <ELibraryAccessWorkspace /> :
      section === 'bank' ? <Mt940ImportWorkspace /> :
      <DocumentIntegrityWorkspace />}
  </div>
}
