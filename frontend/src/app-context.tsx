import { createContext, startTransition, useCallback, useContext, useEffect, useMemo, useState, type CSSProperties, type ReactNode } from 'react'
import { roles, type Permission, type RoleName } from './data'

export type ThemeMode = 'light' | 'dark'
export type ThemeColors = Record<'primary' | 'secondary' | 'success' | 'warning' | 'danger' | 'info', string>

export const defaultColors: ThemeColors = {
  primary: '#174A84',
  secondary: '#16856B',
  success: '#15803D',
  warning: '#B45309',
  danger: '#B91C1C',
  info: '#0369A1',
}

interface AppContextValue {
  role: RoleName | null
  setRole: (role: RoleName) => void
  colors: ThemeColors
  setColors: (colors: ThemeColors) => void
  mode: ThemeMode
  setMode: (mode: ThemeMode) => void
  can: (permission: Permission) => boolean
}

const AppContext = createContext<AppContextValue | null>(null)

export function useAppContext() {
  const context = useContext(AppContext)
  if (!context) throw new Error('useAppContext must be used inside AppProvider')
  return context
}

const THEME_COLORS_STORAGE_KEY = 'tims-theme-colors'
const THEME_MODE_STORAGE_KEY = 'tims-theme-mode'
const ROLE_STORAGE_KEY = 'tims-frontend-role'

function readStoredColors(): ThemeColors {
  try {
    const raw = localStorage.getItem(THEME_COLORS_STORAGE_KEY)
    if (!raw) return defaultColors
    const parsed = JSON.parse(raw) as Partial<ThemeColors>
    return { ...defaultColors, ...parsed }
  } catch {
    return defaultColors
  }
}

function readStoredMode(): ThemeMode {
  try {
    return localStorage.getItem(THEME_MODE_STORAGE_KEY) === 'dark' ? 'dark' : 'light'
  } catch {
    return 'light'
  }
}

function readStoredRole(): RoleName | null {
  try {
    const raw = localStorage.getItem(ROLE_STORAGE_KEY)
    if (!raw) return null
    return raw as RoleName
  } catch {
    return null
  }
}

export function AppProvider({ children, initialRole, initialMode }: {
  children: ReactNode
  initialRole?: RoleName | null
  initialMode?: ThemeMode
}) {
  const [role, setRole] = useState<RoleName | null>(initialRole ?? null)
  const [mode, setModeState] = useState<ThemeMode>(initialMode ?? 'light')
  const [colors, setColorsState] = useState<ThemeColors>(defaultColors)

  useEffect(() => {
    const storedRole = initialRole === undefined ? readStoredRole() : undefined
    const storedMode = initialMode === undefined ? readStoredMode() : undefined
    const storedColors = readStoredColors()
    startTransition(() => {
      if (storedRole !== undefined) setRole(storedRole)
      if (storedMode !== undefined) setModeState(storedMode)
      setColorsState(storedColors)
    })
  }, [initialMode, initialRole])

  const setMode = useCallback((nextMode: ThemeMode) => {
    setModeState(nextMode)
    try { localStorage.setItem(THEME_MODE_STORAGE_KEY, nextMode) } catch { /* ignore */ }
  }, [])

  const setColors = useCallback((nextColors: ThemeColors) => {
    setColorsState(nextColors)
    try { localStorage.setItem(THEME_COLORS_STORAGE_KEY, JSON.stringify(nextColors)) } catch { /* ignore */ }
  }, [])

  const setRolePersisted = useCallback((nextRole: RoleName) => {
    setRole(nextRole)
    try { localStorage.setItem(ROLE_STORAGE_KEY, nextRole) } catch { /* ignore */ }
  }, [])

  useEffect(() => {
    const root = document.documentElement.style
    root.setProperty('--primary', colors.primary)
    root.setProperty('--secondary', colors.secondary)
    root.setProperty('--success', colors.success)
    root.setProperty('--warning', colors.warning)
    root.setProperty('--danger', colors.danger)
    root.setProperty('--info', colors.info)
  }, [colors])

  const currentRole = role ? roles.find((item) => item.name === role) : null
  const value = useMemo<AppContextValue>(() => ({
    role,
    setRole: setRolePersisted,
    colors,
    setColors,
    mode,
    setMode,
    can: (permission) => role === 'Super Administrator' || (currentRole?.permissions.includes(permission) ?? false),
  }), [colors, currentRole?.permissions, mode, role, setColors, setMode, setRolePersisted])
  const rootStyle = { '--primary': colors.primary, '--secondary': colors.secondary, '--success': colors.success, '--warning': colors.warning, '--danger': colors.danger, '--info': colors.info } as CSSProperties

  return <AppContext.Provider value={value}><div className={`app-root ${mode === 'dark' ? 'theme-dark' : ''}`} style={rootStyle}>{children}</div></AppContext.Provider>
}
