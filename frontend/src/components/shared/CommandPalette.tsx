import { useEffect, useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Button } from './ui'
import {
  Award,
  BookOpen,
  CreditCard,
  GraduationCap,
  LayoutDashboard,
  Library,
  Search,
  Settings2,
  UserRound,
  UsersRound,
} from 'lucide-react'
import { ModalShell } from './ModuleWorkspace'

const COMMAND_ITEMS = [
  { label: 'Dashboard', path: '/', keywords: 'home overview', icon: LayoutDashboard },
  { label: 'Admissions pipeline', path: '/admissions/application-pipeline', keywords: 'applications review offer', icon: GraduationCap },
  { label: 'Student directory', path: '/students/directory', keywords: 'students records', icon: UsersRound },
  { label: 'Academic structure', path: '/academic', keywords: 'faculties programmes courses', icon: BookOpen },
  { label: 'Finance & billing', path: '/finance', keywords: 'invoices payments refunds', icon: CreditCard },
  { label: 'Graduation management', path: '/graduation', keywords: 'ceremony clearance', icon: Award },
  { label: 'Library', path: '/library', keywords: 'books loans catalogue', icon: Library },
  { label: 'My profile & security', path: '/profile', keywords: 'password mfa sessions account', icon: UserRound },
  { label: 'Settings', path: '/settings', keywords: 'institution theme config', icon: Settings2 },
]

export function CommandPalette() {
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [query, setQuery] = useState('')

  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault()
        setOpen((current) => !current)
        setQuery('')
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [])

  const matches = useMemo(() => {
    const term = query.trim().toLowerCase()
    if (!term) return COMMAND_ITEMS
    return COMMAND_ITEMS.filter(
      (item) =>
        item.label.toLowerCase().includes(term) || item.keywords.toLowerCase().includes(term),
    )
  }, [query])

  if (!open) return null

  return (
    <ModalShell
      title="Quick jump"
      description="Jump to any workspace (Ctrl+K / Cmd+K)."
      icon={<Search size={18} />}
      onClose={() => setOpen(false)}
      footer={<Button type="button" variant="ghost" onClick={() => setOpen(false)}>Close</Button>}
    >
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        <input
          autoFocus
          type="search"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Search pages (e.g. students, finance, password)…"
          style={{ width: '100%', padding: '10px 12px', borderRadius: 8, border: '1px solid var(--border)' }}
        />
        <div style={{ display: 'flex', flexDirection: 'column', gap: 4, maxHeight: 320, overflowY: 'auto' }}>
          {matches.length === 0 ? (
            <p style={{ margin: '12px 0', textAlign: 'center', color: 'var(--text-muted, #64748b)', fontSize: 13 }}>
              No matching pages found.
            </p>
          ) : (
            matches.map((item) => {
              const Icon = item.icon
              return (
                <button
                  key={item.path}
                  type="button"
                  onClick={() => {
                    navigate(item.path)
                    setOpen(false)
                  }}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    gap: 10,
                    padding: '10px 12px',
                    borderRadius: 8,
                    border: 'none',
                    background: 'transparent',
                    color: 'inherit',
                    cursor: 'pointer',
                    textAlign: 'left',
                    fontSize: 14,
                  }}
                >
                  <Icon size={16} aria-hidden="true" />
                  <span>{item.label}</span>
                </button>
              )
            })
          )}
        </div>
      </div>
    </ModalShell>
  )
}
