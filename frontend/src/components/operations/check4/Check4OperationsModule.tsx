import { useLocation } from 'react-router-dom'
import { SafeNavigate } from '../../shared/SafeNavigate'
import { TimetableSolverWorkspace } from '../../academics/TimetableSolverWorkspace'
import { PersonIdentityWorkspace } from './PersonIdentityWorkspace'
import { AlumniOperationsWorkspace } from '../../alumni/AlumniOperationsWorkspace'
import { ELibraryAccessWorkspace } from '../../library/ELibraryAccessWorkspace'
import { DocumentIntegrityWorkspace } from './DocumentIntegrityWorkspace'

type Section = 'timetable' | 'identity' | 'alumni' | 'repository' | 'bank' | 'integrity'

const sectionTitles: Record<Section, string> = {
  timetable: 'Timetable optimization',
  identity: 'People & identity records',
  alumni: 'Alumni mentorship & giving',
  repository: 'Digital library access',
  bank: 'Import bank statement',
  integrity: 'Certificate & transcript signing',
}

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
  if (section === 'bank') return <SafeNavigate to="/finance/reconciliation?reconciliationTab=bank-statement" replace />
  return <div className="graduation-workspace module-workspace">
    <div className="module-toolbar"><h2>{sectionTitles[section]}</h2></div>
    {section === 'timetable' ? <TimetableSolverWorkspace /> :
      section === 'identity' ? <PersonIdentityWorkspace /> :
      section === 'alumni' ? <AlumniOperationsWorkspace /> :
      section === 'repository' ? <ELibraryAccessWorkspace /> :
      <DocumentIntegrityWorkspace />}
  </div>
}
