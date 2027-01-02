import { useEffect, useMemo, useRef, useState, type FormEvent, type KeyboardEvent } from 'react'
import { useNavigate } from 'react-router-dom'
import { Search, type LucideIcon } from 'lucide-react'
import { useAppContext } from '../../app-context'
import {
  admissionsApi,
  type ApiApplication,
  type ApiStaff,
  type ApiStudent,
} from '../../admissions-api'
import {
  academicStructureItems,
  accommodationItems,
  adminNavigationItems,
  admissionsItems,
  attendanceItems,
  communicationsItems,
  examinationItems,
  financeItems,
  genericOperationalGroups,
  learningItems,
  libraryItems,
  navigationItems,
  notificationItems,
  procurementItems,
  qualityItems,
  registrationItems,
  reportsItems,
  scholarshipItems,
  sponsorSelfServiceItems,
  staffItems,
  studentManagementItems,
  studentSelfServiceItems,
  timetablingItems,
  type NavigationItem,
} from '../../data'

type SearchPageSource = Pick<NavigationItem, 'label' | 'href' | 'icon'> & { description?: string }
type SearchResult = {
  key: string
  label: string
  detail: string
  href: string
  icon: LucideIcon
  category: 'Page' | 'Application' | 'Student' | 'Staff'
}

const pageSections: Array<{ basePath: string; items: readonly SearchPageSource[] }> = [
  { basePath: '/admissions', items: admissionsItems },
  { basePath: '/students', items: studentManagementItems },
  { basePath: '/academics', items: academicStructureItems },
  { basePath: '/registration', items: registrationItems },
  { basePath: '/examinations', items: examinationItems },
  { basePath: '/finance', items: financeItems },
  { basePath: '/timetabling', items: timetablingItems },
  { basePath: '/attendance', items: attendanceItems },
  { basePath: '/notifications', items: notificationItems },
  { basePath: '/scholarships', items: scholarshipItems },
  { basePath: '/learning', items: learningItems },
  { basePath: '/library', items: libraryItems },
  { basePath: '/staff', items: staffItems },
  { basePath: '/accommodation', items: accommodationItems },
  { basePath: '/communications', items: communicationsItems },
  { basePath: '/quality', items: qualityItems },
  { basePath: '/procurement', items: procurementItems },
  { basePath: '/reports', items: reportsItems },
]

function applicationResult(application: ApiApplication, query: string): SearchResult {
  return {
    key: `application:${application.id}`,
    label: `${application.firstName} ${application.lastName}`.trim(),
    detail: `${application.reference} · ${application.stage.replace(/_/g, ' ')}`,
    href: `/admissions/application-pipeline?search=${encodeURIComponent(query)}`,
    icon: admissionsItems[2].icon,
    category: 'Application',
  }
}

function studentResult(student: ApiStudent, query: string): SearchResult {
  return {
    key: `student:${student.id}`,
    label: `${student.firstName} ${student.lastName}`.trim(),
    detail: `${student.studentNumber} · ${student.status.replace(/_/g, ' ')}`,
    href: `/students/directory?search=${encodeURIComponent(query)}`,
    icon: studentManagementItems[1].icon,
    category: 'Student',
  }
}

function staffResult(staff: ApiStaff, query: string): SearchResult {
  return {
    key: `staff:${staff.id}`,
    label: `${staff.firstName} ${staff.lastName}`.trim(),
    detail: `${staff.employeeNumber} · ${staff.jobTitle}`,
    href: `/staff?search=${encodeURIComponent(query)}`,
    icon: staffItems[1].icon,
    category: 'Staff',
  }
}

function pageResult(item: SearchPageSource): SearchResult {
  return {
    key: `page:${item.href}`,
    label: item.label,
    detail: item.description ?? 'Open this workspace',
    href: item.href,
    icon: item.icon,
    category: 'Page',
  }
}

function searchPageSources(visibleRoots: NavigationItem[]): SearchPageSource[] {
  const sections = [...pageSections, ...genericOperationalGroups]
  const rootPaths = new Set(visibleRoots.map((item) => item.href))
  const roots: SearchPageSource[] = [...visibleRoots]
  const children = sections
    .filter((section) => rootPaths.has(section.basePath))
    .flatMap((section) => section.items)

  return [...roots, ...children].filter((item, index, all) =>
    all.findIndex((candidate) => candidate.href === item.href) === index)
}

function toPageResults(pages: SearchPageSource[], query: string): SearchResult[] {
  const normalized = query.trim().toLowerCase()
  return pages
    .filter((page) => !normalized || `${page.label} ${page.description ?? ''}`.toLowerCase().includes(normalized))
    .slice(0, 7)
    .map(pageResult)
}

export function GlobalSearch() {
  const { can, role } = useAppContext()
  const navigate = useNavigate()
  const rootRef = useRef<HTMLDivElement>(null)
  const inputRef = useRef<HTMLInputElement>(null)
  const [query, setQuery] = useState('')
  const [open, setOpen] = useState(false)
  const [liveResults, setLiveResults] = useState<SearchResult[]>([])
  const [loading, setLoading] = useState(false)
  const [searchError, setSearchError] = useState('')
  const [activeIndex, setActiveIndex] = useState(0)
  const roleRoots = role === 'Student'
    ? studentSelfServiceItems
    : role === 'Parent / Sponsor'
      ? sponsorSelfServiceItems
      : navigationItems
  const visibleRoots = useMemo(() => [
    ...roleRoots,
    ...(role === 'Student' || role === 'Parent / Sponsor' ? [] : adminNavigationItems),
  ].filter((item) => can(item.permission)), [can, role, roleRoots])
  const pages = useMemo(() => searchPageSources(visibleRoots), [visibleRoots])
  const pageResults = useMemo(() => toPageResults(pages, query), [pages, query])
  const results = [...liveResults, ...pageResults].slice(0, 8)

  useEffect(() => {
    const handleKeyboard = (event: globalThis.KeyboardEvent) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        setOpen(true)
        window.setTimeout(() => inputRef.current?.focus(), 0)
      } else if (event.key === 'Escape') {
        setOpen(false)
      }
    }
    document.addEventListener('keydown', handleKeyboard)
    return () => document.removeEventListener('keydown', handleKeyboard)
  }, [])

  useEffect(() => {
    if (!open) return
    const closeOnOutsideClick = (event: PointerEvent) => {
      if (event.target instanceof Node && !rootRef.current?.contains(event.target)) setOpen(false)
    }
    document.addEventListener('pointerdown', closeOnOutsideClick)
    return () => document.removeEventListener('pointerdown', closeOnOutsideClick)
  }, [open])

  useEffect(() => {
    let active = true
    const controller = new AbortController()
    const term = query.trim()
    setLiveResults([])
    setSearchError('')
    setActiveIndex(0)
    if (!open || term.length < 2) {
      setLoading(false)
      return () => { active = false }
    }

    const timer = window.setTimeout(() => {
      setLoading(true)
      const searches: Array<Promise<{ results: SearchResult[]; error: string }>> = []
      if (can('admissions.view')) {
        searches.push(admissionsApi.searchApplications(term, 0, 5, {}, controller.signal)
          .then((page) => ({ results: page.content.map((application) => applicationResult(application, term)), error: '' }))
          .catch((error: unknown) => ({ results: [], error: `Applications: ${error instanceof Error ? error.message : 'search unavailable'}` })))
      }
      if (can('students.view')) {
        searches.push(admissionsApi.students(term, '', 0, 5, undefined, undefined, controller.signal)
          .then((page) => ({ results: page.content.map((student) => studentResult(student, term)), error: '' }))
          .catch((error: unknown) => ({ results: [], error: `Students: ${error instanceof Error ? error.message : 'search unavailable'}` })))
      }
      if (can('staff.view')) {
        searches.push(admissionsApi.staff(term, 0, 5, undefined, controller.signal)
          .then((page) => ({ results: page.content.map((staff) => staffResult(staff, term)), error: '' }))
          .catch((error: unknown) => ({ results: [], error: `Staff: ${error instanceof Error ? error.message : 'search unavailable'}` })))
      }
      void Promise.all(searches).then((responses) => {
        if (!active) return
        setLiveResults(responses.flatMap((response) => response.results))
        setSearchError(responses.map((response) => response.error).filter(Boolean).join(' '))
      }).finally(() => {
        if (active) setLoading(false)
      })
    }, 220)

    return () => {
      active = false
      window.clearTimeout(timer)
      controller.abort()
    }
  }, [can, open, query, role])

  const openResult = (result: SearchResult) => {
    navigate(result.href)
    setOpen(false)
    setQuery('')
    inputRef.current?.blur()
  }

  const handleKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === 'ArrowDown' && results.length) {
      event.preventDefault()
      setActiveIndex((index) => (index + 1) % results.length)
    } else if (event.key === 'ArrowUp' && results.length) {
      event.preventDefault()
      setActiveIndex((index) => (index - 1 + results.length) % results.length)
    } else if (event.key === 'Enter' && results[activeIndex]) {
      event.preventDefault()
      openResult(results[activeIndex])
    }
  }

  const submitSearch = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (results[activeIndex]) openResult(results[activeIndex])
  }

  const resultList = open && <div className="global-search-results" id="global-search-results" role="listbox" aria-label="Search suggestions">
    {searchError && <p className="global-search-error" role="alert">{searchError}</p>}
    {loading && <p className="global-search-status" role="status">Searching permitted records…</p>}
    {results.map((result, index) => {
      const ResultIcon = result.icon
      return <button type="button" role="option" aria-selected={index === activeIndex} className="global-search-result" key={result.key}
        onMouseEnter={() => setActiveIndex(index)} onClick={() => openResult(result)}>
        <span className="global-search-result-icon"><ResultIcon size={16} aria-hidden="true" /></span>
        <span className="global-search-result-copy"><strong>{result.label}</strong><small>{result.detail}</small></span>
        <span className="global-search-result-category">{result.category}</span>
      </button>
    })}
    {!loading && !searchError && !results.length && <p className="global-search-status">{query.trim().length < 2 ? 'Type at least two characters to search records.' : 'No matches in pages or records available to your role.'}</p>}
    <div className="global-search-footer">Results are limited to pages and records available to your role.</div>
  </div>

  return <div className={`global-search-shell ${open ? 'global-search-open' : ''}`} ref={rootRef}>
    {open && <button type="button" className="global-search-backdrop" aria-label="Close global search" onClick={() => setOpen(false)} />}
    <button type="button" className="global-search-mobile-trigger" aria-label="Open global search" onClick={() => {
      setOpen(true)
      window.setTimeout(() => inputRef.current?.focus(), 0)
    }}>Search</button>
    <form className="topbar-search global-search-field" role="search" onSubmit={submitSearch}>
      <Search size={17} aria-hidden="true" />
      <input ref={inputRef} value={query} aria-label="Search pages and accessible records" aria-expanded={open}
        aria-controls="global-search-results" aria-autocomplete="list" placeholder="Search pages and records"
        onFocus={() => setOpen(true)} onChange={(event) => setQuery(event.target.value)} onKeyDown={handleKeyDown} />
      <kbd>Ctrl K</kbd>
    </form>
    {resultList}
  </div>
}
