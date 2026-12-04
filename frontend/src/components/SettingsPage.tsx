import { createContext, useCallback, useContext, useEffect, useState, type Dispatch, type MouseEvent as ReactMouseEvent, type ReactNode, type SetStateAction } from 'react'
import { Link, Navigate, NavLink, useLocation } from 'react-router-dom'
import { Building2, CalendarDays, CircleHelp, DatabaseBackup, Mail, Moon, PlugZap, Settings2, ShieldCheck, SlidersHorizontal, Sun, UsersRound } from 'lucide-react'
import toast from 'react-hot-toast'
import { useAppContext, defaultColors, type ThemeColors, type ThemeMode } from '../app-context'
import { institutionDefaults } from '../data'
import { Badge, Button, Card, EmptyNotice, ErrorState, Skeleton } from './ui'
import { admissionsApi, type ApiAcademicPeriod, type ApiNotificationTemplate, type ApiSystemHealth, type ApiSystemIntegration, type MfaStatus, type TotpSetup } from '../admissions-api'

type SettingsSaveState = 'idle' | 'saving' | 'saved' | 'error'
type SettingsWorkflow = (key: string, dirty: boolean) => void
type SettingsDraft<T extends object> = {
  draft: T
  setDraft: Dispatch<SetStateAction<T>>
  isDirty: boolean
  saveState: SettingsSaveState
  saveError: string
  save: (validate?: (value: T) => string | null, apply?: (value: T) => void) => Promise<boolean>
  discard: () => void
}

const SettingsWorkflowContext = createContext<SettingsWorkflow | null>(null)

function readSavedSettings<T extends object>(key: string, fallback: T): T {
  try {
    const saved = localStorage.getItem(`tims-settings-${key}`)
    return { ...fallback, ...JSON.parse(saved ?? 'null') } as T
  } catch {
    return fallback
  }
}

function readDraftSettings<T extends object>(key: string, savedValue: T): T {
  try {
    const draft = localStorage.getItem(`tims-settings-draft-${key}`)
    return draft ? { ...savedValue, ...JSON.parse(draft) } as T : savedValue
  } catch {
    return savedValue
  }
}

function useSettingsDraft<T extends object>(key: string, initialValue: T): SettingsDraft<T> {
  const reportDirty = useContext(SettingsWorkflowContext)
  const [savedValue, setSavedValue] = useState(() => readSavedSettings(key, initialValue))
  const [draft, setDraft] = useState(() => readDraftSettings(key, readSavedSettings(key, initialValue)))
  const [saveState, setSaveState] = useState<SettingsSaveState>('idle')
  const [saveError, setSaveError] = useState('')
  const isDirty = JSON.stringify(draft) !== JSON.stringify(savedValue)

  useEffect(() => {
    reportDirty?.(key, isDirty)
    try {
      if (isDirty) localStorage.setItem(`tims-settings-draft-${key}`, JSON.stringify(draft))
      else localStorage.removeItem(`tims-settings-draft-${key}`)
    } catch {
      setSaveError('The draft could not be stored in this browser.')
      setSaveState('error')
    }
  }, [draft, isDirty, key, reportDirty])

  const save = async (validate?: (value: T) => string | null, apply?: (value: T) => void) => {
    const validationError = validate?.(draft)
    if (validationError) {
      setSaveError(validationError)
      setSaveState('error')
      return false
    }

    setSaveState('saving')
    setSaveError('')
    await new Promise((resolve) => window.setTimeout(resolve, 320))
    try {
      localStorage.setItem(`tims-settings-${key}`, JSON.stringify(draft))
      localStorage.removeItem(`tims-settings-draft-${key}`)
      apply?.(draft)
      setSavedValue(draft)
      setSaveState('saved')
      return true
    } catch {
      setSaveError('Settings could not be saved in this browser. Check available storage and retry.')
      setSaveState('error')
      return false
    }
  }

  const discard = () => {
    setDraft(savedValue)
    setSaveError('')
    setSaveState('idle')
    try { localStorage.removeItem(`tims-settings-draft-${key}`) } catch { /* The in-memory draft is still restored. */ }
  }

  return { draft, setDraft, isDirty, saveState, saveError, save, discard }
}

const settingsSections = [
  { path: 'identity', label: 'Institution identity', icon: Building2 },
  { path: 'appearance', label: 'Theme & appearance', icon: SlidersHorizontal },
  { path: 'calendar', label: 'Academic calendar', icon: CalendarDays },
  { path: 'notifications', label: 'Notifications', icon: Mail },
  { path: 'roles', label: 'Roles & permissions', icon: ShieldCheck },
  { path: 'security', label: 'Security policy', icon: ShieldCheck },
  { path: 'defaults', label: 'System defaults', icon: Settings2 },
  { path: 'integrations', label: 'Integrations', icon: PlugZap },
  { path: 'backups', label: 'Backups & restore', icon: DatabaseBackup },
]

export function SettingsPage() {
  const { pathname } = useLocation()
  const { can } = useAppContext()
  const [dirtySections, setDirtySections] = useState<string[]>([])
  const sectionPath = pathname.split('/').pop() ?? ''
  const section = settingsSections.find((entry) => entry.path === sectionPath)
  const reportDirty = useCallback<SettingsWorkflow>((key, dirty) => setDirtySections((current) => {
    const next = new Set(current)
    if (dirty) next.add(key)
    else next.delete(key)
    const updated = Array.from(next)
    return updated.length === current.length && updated.every((item) => current.includes(item)) ? current : updated
  }), [])

  useEffect(() => {
    if (dirtySections.length === 0) return
    const warnBeforeUnload = (event: BeforeUnloadEvent) => { event.preventDefault(); event.returnValue = '' }
    window.addEventListener('beforeunload', warnBeforeUnload)
    return () => window.removeEventListener('beforeunload', warnBeforeUnload)
  }, [dirtySections.length])

  const guardNavigation = (event: ReactMouseEvent<HTMLAnchorElement>) => {
    if (dirtySections.length > 0 && !window.confirm('Unsaved settings drafts are stored in this browser. Leave this section?')) event.preventDefault()
  }

  if (!can('settings.manage')) return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to institution settings.</p></Card>
  if (pathname === '/settings') return <Navigate to="/settings/identity" replace />
  if (!section) return <Navigate to="/settings/identity" replace />

  return <SettingsWorkflowContext.Provider value={reportDirty}><div className="settings-layout">
    <nav className="settings-nav" aria-label="Settings sections">
      <div className="settings-nav-title">Settings</div>
      {dirtySections.length > 0 && <div className="settings-unsaved-note" role="status">Unsaved draft{dirtySections.length > 1 ? 's' : ''}: {dirtySections.map((key) => settingsSections.find((entry) => entry.path === key)?.label ?? key).join(', ')}</div>}
      {settingsSections.map((entry) => {
        const Icon = entry.icon
        return <NavLink key={entry.path} to={`/settings/${entry.path}`} onClick={guardNavigation} className={({ isActive }) => `settings-nav-item ${isActive ? 'active' : ''}`}>
          <Icon size={16} /><span>{entry.label}</span>
        </NavLink>
      })}
    </nav>
    <div className="settings-content" aria-live="polite">
      {section.path === 'identity' && <InstitutionIdentitySettings />}
      {section.path === 'appearance' && <AppearanceSettings />}
      {section.path === 'calendar' && <AcademicCalendarSettings />}
      {section.path === 'notifications' && <NotificationSettings />}
      {section.path === 'roles' && <RoleSettings />}
      {section.path === 'security' && <SecuritySettings />}
      {section.path === 'defaults' && <SystemDefaultsSettings />}
      {section.path === 'integrations' && <IntegrationSettings />}
      {section.path === 'backups' && <BackupSettings />}
    </div>
  </div></SettingsWorkflowContext.Provider>
}

function SettingsPanel({ eyebrow, title, description, scope = 'server', children }: {
  eyebrow: string; title: string; description: string
  scope?: 'server' | 'hybrid' | 'readonly'; children: ReactNode
}) {
  const scopeLabel = scope === 'hybrid'
    ? 'Server-persisted · Browser-local draft/override'
    : scope === 'readonly'
      ? 'Deployment-managed (read-only)'
      : 'Server-persisted'
  return <Card className="settings-card">
    <div className="settings-card-heading">
      <div><div className="eyebrow">{eyebrow}</div><h2>{title}</h2><p>{description}</p></div>
      <Badge tone={scope === 'server' ? 'success' : scope === 'hybrid' ? 'info' : 'neutral'}>{scopeLabel}</Badge>
    </div>
    {children}
  </Card>
}

function SettingsActions({ isDirty, saveState, saveError, onSave, onDiscard, saveLabel = 'Save preview changes', savedMessage = 'Saved to this browser only. These values do not change TIMS operational settings.' }: {
  isDirty: boolean
  saveState: SettingsSaveState
  saveError: string
  onSave: () => void
  onDiscard: () => void
  saveLabel?: string
  savedMessage?: string
}) {
  return <>
    {saveError && <div className="settings-form-message settings-form-error" role="alert">{saveError}</div>}
    {saveState === 'saved' && <div className="settings-form-message settings-form-success" role="status">{savedMessage}</div>}
    <div className="settings-actions"><Button variant="ghost" onClick={onDiscard} disabled={!isDirty || saveState === 'saving'}>Discard changes</Button><Button onClick={onSave} loading={saveState === 'saving'} disabled={!isDirty || saveState === 'saving'}>{saveState === 'saving' ? 'Saving' : saveLabel}</Button></div>
  </>
}

function InstitutionIdentitySettings() {
  const { draft, setDraft, isDirty, saveState, saveError, save, discard } = useSettingsDraft('identity', {
    name: institutionDefaults.name,
    shortName: institutionDefaults.shortName,
    location: institutionDefaults.location,
    email: institutionDefaults.email,
    phone: institutionDefaults.phone,
    address: institutionDefaults.address,
    timezone: 'Africa/Kampala',
    locale: 'en-UG',
    currency: 'UGX',
    campuses: [
      { id: 'main', code: 'MAIN', name: 'Main campus', location: 'Kampala', active: true },
      { id: 'east', code: 'EAST', name: 'East campus', location: 'Jinja', active: true },
    ],
  })
  const [institutionId, setInstitutionId] = useState('')
  useEffect(() => {
    let active = true
    void Promise.all([admissionsApi.currentInstitution(), admissionsApi.campuses()])
      .then(([institution, campusRows]) => {
        if (!active) return
        setInstitutionId(institution.id)
        setDraft((current) => ({
          ...current,
          name: institution.name,
          shortName: institution.shortName ?? institution.code,
          location: institution.location ?? current.location,
          email: institution.email ?? current.email,
          phone: institution.phone ?? current.phone,
          address: institution.address ?? current.address,
          timezone: institution.timezone,
          locale: institution.locale ?? current.locale,
          currency: institution.currency,
          campuses: campusRows.map((campus) => {
            const existing = current.campuses.find((row) =>
              row.id === campus.id || row.code.trim().toUpperCase() === campus.code.trim().toUpperCase())
            return {
              id: campus.id,
              code: campus.code,
              name: campus.name,
              location: campus.location?.trim() || existing?.location || '',
              active: campus.active,
            }
          }),
        }))
      })
      .catch((error) => toast.error(error instanceof Error ? error.message : 'Institution settings could not be loaded.'))
    return () => { active = false }
  }, [setDraft])

  const update = (key: 'name' | 'shortName' | 'location' | 'email' | 'phone' | 'address' | 'timezone' | 'locale' | 'currency', value: string) => setDraft((current) => ({ ...current, [key]: value }))
  const updateCampus = (id: string, key: 'code' | 'name' | 'location' | 'active', value: string | boolean) => setDraft((current) => ({
    ...current,
    campuses: current.campuses.map((campus) => campus.id === id ? { ...campus, [key]: value } : campus),
  }))
  const addCampus = () => setDraft((current) => ({
    ...current,
    campuses: [...current.campuses, { id: `campus-${Date.now()}`, code: '', name: '', location: '', active: true }],
  }))
  const saveIdentity = () => void (async () => {
    const validation = (value: typeof draft) => {
    if (!value.name.trim() || !value.shortName.trim()) return 'Institution name and short name are required.'
    if (!/^\S+@\S+\.\S+$/.test(value.email)) return 'Enter a valid institutional contact email.'
    if (!value.campuses.length || value.campuses.some((campus) => !campus.name.trim() || !campus.location.trim())) return 'Each campus needs a name and location.'
    if (value.campuses.some((campus) => !campus.code.trim())) return 'Each campus needs a campus code.'
    if (!value.campuses.some((campus) => campus.active)) return 'At least one campus must remain active.'
    return null
    }
    const validationError = validation(draft)
    if (validationError) {
      toast.error(validationError)
      return
    }
    if (!institutionId) {
      toast.error('Institution settings are still loading.')
      return
    }
    try {
      await admissionsApi.updateInstitution(institutionId, {
        name: draft.name.trim(),
        shortName: draft.shortName.trim(),
        location: draft.location.trim(),
        email: draft.email.trim(),
        phone: draft.phone.trim(),
        address: draft.address.trim(),
        locale: draft.locale,
        timezone: draft.timezone,
        currency: draft.currency,
      })
      for (const campus of draft.campuses) {
        const payload = {
          code: campus.code.trim().toUpperCase(),
          name: campus.name.trim(),
          location: campus.location.trim(),
          active: campus.active,
        }
        if (/^[0-9a-f]{8}-[0-9a-f-]{27,}$/i.test(campus.id)) {
          await admissionsApi.updateCampus(campus.id, payload)
        } else {
          await admissionsApi.createCampus(payload)
        }
      }
      await save()
      toast.success('Institution settings and campuses saved.')
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Institution settings could not be saved.')
    }
  })()

  return <SettingsPanel eyebrow="Institution profile" title="Institution identity" scope="hybrid" description="Maintain the identity and contact details stored by the institution API. Unsaved edits are autosaved as a browser-local draft until you click Save.">
    <div className="identity-block"><div className="identity-logo">{draft.shortName.slice(0, 1)}</div><div><strong>{draft.name}</strong><span>{institutionDefaults.type} · {draft.location}</span><small>{draft.address}</small></div></div>
    <div className="identity-fields">
      <label>Institution name<input value={draft.name} onChange={(event) => update('name', event.target.value)} /></label>
      <label>Short name<input value={draft.shortName} onChange={(event) => update('shortName', event.target.value)} /></label>
      <label>Location<input value={draft.location} onChange={(event) => update('location', event.target.value)} /></label>
      <label>Contact email<input type="email" value={draft.email} onChange={(event) => update('email', event.target.value)} /></label>
      <label>Phone number<input value={draft.phone} onChange={(event) => update('phone', event.target.value)} /></label>
      <label>Postal address<input value={draft.address} onChange={(event) => update('address', event.target.value)} /></label>
      <label>Timezone<select value={draft.timezone} onChange={(event) => update('timezone', event.target.value)}><option>Africa/Kampala</option><option>Africa/Nairobi</option><option>UTC</option></select></label>
      <label>Locale<select value={draft.locale} onChange={(event) => update('locale', event.target.value)}><option value="en-UG">English (Uganda)</option><option value="en-KE">English (Kenya)</option><option value="en-GB">English (United Kingdom)</option></select></label>
      <label>Currency<select value={draft.currency} onChange={(event) => update('currency', event.target.value)}><option value="UGX">UGX · Ugandan Shilling</option><option value="KES">KES · Kenyan Shilling</option><option value="USD">USD · US Dollar</option></select></label>
    </div>
    <div className="settings-section"><div className="settings-section-heading"><div><h3>Campuses</h3><p>Manage campus locations used throughout institutional workflows.</p></div><Button variant="outline" size="sm" onClick={addCampus}>Add campus</Button></div>
      <div className="settings-campus-list">{draft.campuses.map((campus) => <div className="settings-campus-row" key={campus.id}><label>Campus code<input value={campus.code} onChange={(event) => updateCampus(campus.id, 'code', event.target.value)} maxLength={24} /></label><label>Campus name<input value={campus.name} onChange={(event) => updateCampus(campus.id, 'name', event.target.value)} /></label><label>Location<input value={campus.location} onChange={(event) => updateCampus(campus.id, 'location', event.target.value)} /></label><label className="settings-inline-toggle"><input type="checkbox" checked={campus.active} onChange={(event) => updateCampus(campus.id, 'active', event.target.checked)} /> Active</label></div>)}</div>
    </div>
    <div className="settings-info-grid">
      <div><span>Institution type</span><strong>{institutionDefaults.type}</strong></div>
      <div><span>Campuses</span><strong>{draft.campuses.length}</strong></div>
      <div><span>Accreditation status</span><strong>{institutionDefaults.accreditation}</strong></div>
    </div>
    <div className="settings-footnote"><CircleHelp size={15} /><span>Disconnected action: institution logo upload is not connected to the institution API, so no browser-only upload is offered here.</span></div>
    <SettingsActions isDirty={isDirty} saveState={saveState} saveError={saveError} onSave={saveIdentity} onDiscard={discard}
      saveLabel="Save institution details" savedMessage="Institution details and campus records saved to TIMS." />
  </SettingsPanel>
}

function AppearanceSettings() {
  const { colors, setColors, mode, setMode } = useAppContext()
  const [draft, setDraft] = useState<{ colors: ThemeColors; mode: ThemeMode }>({ colors, mode })
  const [savedValue, setSavedValue] = useState(draft)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [loadError, setLoadError] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0)
  const isDirty = JSON.stringify(draft) !== JSON.stringify(savedValue)
  useEffect(() => {
    let active = true
    void admissionsApi.institutionAppearance().then((appearance) => {
      if (!active) return
      const value = { colors: appearanceColors(appearance), mode: appearance.mode }
      setDraft(value)
      setSavedValue(value)
      setColors(value.colors)
      const personalMode = localStorage.getItem('tims-mode-user-override')
      setMode(personalMode === 'light' || personalMode === 'dark' ? personalMode : value.mode)
      setLoadError(false)
    }).catch((failure: unknown) => {
      if (active) {
        setError(failure instanceof Error ? failure.message : 'Institution appearance could not be loaded.')
        setLoadError(true)
      }
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [refreshKey, setColors, setMode])
  const updateColor = (key: keyof ThemeColors, value: string) => setDraft((current) => ({ ...current, colors: { ...current.colors, [key]: value } }))
  const saveAppearance = async () => {
    setSaving(true)
    setError('')
    try {
      const appearance = await admissionsApi.updateInstitutionAppearance({
        primaryColor: draft.colors.primary,
        secondaryColor: draft.colors.secondary,
        successColor: draft.colors.success,
        warningColor: draft.colors.warning,
        dangerColor: draft.colors.danger,
        infoColor: draft.colors.info,
        mode: draft.mode,
      })
      const saved = { colors: appearanceColors(appearance), mode: appearance.mode }
      try {
        localStorage.removeItem('tims-mode-user-override')
      } catch {
        toast.error('Institution appearance was saved, but the personal theme override could not be cleared.')
      }
      setSavedValue(saved)
      setDraft(saved)
      setColors(saved.colors)
      setMode(saved.mode)
      toast.success('Institution appearance saved.')
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Institution appearance could not be saved.')
      setLoadError(false)
    } finally {
      setSaving(false)
    }
  }
  const discard = () => { setDraft(savedValue); setError('') }

  const hasLocalModeOverride = (() => {
    try { return Boolean(localStorage.getItem('tims-mode-user-override')) } catch { return false }
  })()
  const clearLocalModeOverride = () => {
    try { localStorage.removeItem('tims-mode-user-override') } catch { /* ignore */ }
    setMode(savedValue.mode)
    toast.success('Browser-local mode override cleared; using server default.')
  }

  return <SettingsPanel eyebrow="Interface system" title="Theme & appearance" scope="hybrid" description="Institution color tokens and default mode are server-persisted. Your personal light/dark toggle is saved locally in this browser.">
    <div className="settings-theme-preview" aria-label="Current theme preview"><span className="theme-preview-primary" style={{ background: draft.colors.primary }} /><span className="theme-preview-secondary" style={{ background: draft.colors.secondary }} /><div><strong>Workspace preview (unsaved preview until saved)</strong><small>Buttons, links, status accents, and KPI tones follow these tokens.</small></div>{hasLocalModeOverride && <Button type="button" size="sm" variant="ghost" onClick={clearLocalModeOverride}>Clear browser mode override</Button>}</div>
    <div className="settings-section"><div className="settings-section-heading"><div><h3>Color tokens</h3><p>Customize semantic colors without changing component code.</p></div><Badge tone="info">Admin only</Badge></div>
      {loading ? <div role="status" aria-busy="true"><Skeleton className="skeleton-form-line" /></div> : <div className="color-grid">{(Object.keys(draft.colors) as Array<keyof ThemeColors>).map((key) => <label className="color-field" key={key}><span><i className="color-swatch" style={{ background: draft.colors[key] }} />{key[0].toUpperCase() + key.slice(1)}</span><div className="color-input-wrap"><input type="color" value={draft.colors[key]} onChange={(event) => updateColor(key, event.target.value)} aria-label={`${key} color`} /><input value={draft.colors[key]} onChange={(event) => updateColor(key, event.target.value)} aria-label={`${key} hex value`} /></div></label>)}</div>}
    </div>
    <div className="settings-section"><div className="settings-section-heading"><div><h3>Interface mode</h3><p>Choose the default viewing mode for your workspace.</p></div></div>
      <div className="mode-options"><button type="button" className={`mode-option ${draft.mode === 'light' ? 'selected' : ''}`} onClick={() => setDraft((current) => ({ ...current, mode: 'light' }))}><Sun size={18} /><span><strong>Light mode</strong><small>Bright and print-friendly</small></span>{draft.mode === 'light' && <span className="mode-selected" />}</button><button type="button" className={`mode-option ${draft.mode === 'dark' ? 'selected' : ''}`} onClick={() => setDraft((current) => ({ ...current, mode: 'dark' }))}><Moon size={18} /><span><strong>Dark mode</strong><small>Reduced glare for late sessions</small></span>{draft.mode === 'dark' && <span className="mode-selected" />}</button></div>
    </div>
    {error && <div className="settings-form-message settings-form-error" role="alert">{error}</div>}
    {loadError && <div className="settings-actions"><Button type="button" variant="outline" onClick={() => { setError(''); setLoading(true); setRefreshKey((key) => key + 1) }}>Retry loading appearance</Button></div>}
    <div className="settings-actions"><Button variant="ghost" onClick={discard} disabled={!isDirty || saving}>Discard changes</Button><Button variant="outline" onClick={() => setDraft({ colors: defaultColors, mode: 'light' })} disabled={loading || saving}>Reset to default</Button><Button onClick={() => void saveAppearance()} loading={saving} disabled={loading || saving || !isDirty}>{saving ? 'Saving' : 'Save appearance'}</Button></div>
  </SettingsPanel>
}

function appearanceColors(appearance: { primaryColor: string; secondaryColor: string; successColor: string; warningColor: string; dangerColor: string; infoColor: string }): ThemeColors {
  return {
    primary: appearance.primaryColor,
    secondary: appearance.secondaryColor,
    success: appearance.successColor,
    warning: appearance.warningColor,
    danger: appearance.dangerColor,
    info: appearance.infoColor,
  }
}

function formatAcademicSemester(semester: ApiAcademicPeriod['semester']) {
  if (semester === 'SEMESTER_ONE') return 'Semester I'
  if (semester === 'SEMESTER_TWO') return 'Semester II'
  return 'Summer'
}

function AcademicCalendarSettings() {
  const [periods, setPeriods] = useState<ApiAcademicPeriod[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => {
    let active = true
    void admissionsApi.academicPeriods().then((rows) => {
      if (active) setPeriods(rows)
    }).catch((failure: unknown) => {
      if (active) setError(failure instanceof Error ? failure.message : 'Academic periods could not be loaded.')
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [refreshKey])

  const retry = () => { setError(''); setLoading(true); setRefreshKey((key) => key + 1) }

  return <SettingsPanel eyebrow="Academic configuration" title="Academic calendar" scope="server" description="Review institution academic periods. Calendar changes are managed by the live academic calendar workflow.">
    {loading ? <div role="status" aria-busy="true"><Skeleton className="skeleton-form-line" /></div> :
      error ? <ErrorState title="Academic calendar unavailable" description={error} onRetry={retry} /> :
        periods.length ? <div className="settings-live-list">{periods.map((period) => <div className="settings-live-row" key={period.id}>
          <div><strong>{period.academicYear} · {formatAcademicSemester(period.semester)}</strong><small>{period.startsOn} – {period.endsOn}</small></div>
          <Badge tone={period.active ? 'success' : 'neutral'}>{period.active ? 'Active' : 'Scheduled'}</Badge>
        </div>)}</div> : <EmptyNotice>No academic periods are configured.</EmptyNotice>}
    <div className="settings-actions"><Link className="ui-button" to="/academics/calendar"><CalendarDays size={14} />Manage academic calendar</Link></div>
  </SettingsPanel>
}

function NotificationSettings() {
  const [preferences, setPreferences] = useState<{ emailEnabled: boolean; smsEnabled: boolean; updatedAt: string | null } | null>(null)
  const [templates, setTemplates] = useState<ApiNotificationTemplate[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => {
    let active = true
    void Promise.all([admissionsApi.notificationPreferences(), admissionsApi.notificationTemplates()])
      .then(([preferenceData, templateRows]) => {
        if (!active) return
        setPreferences(preferenceData)
        setTemplates(templateRows)
      }).catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Notification settings could not be loaded.')
      }).finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [refreshKey])

  const retry = () => { setError(''); setLoading(true); setRefreshKey((key) => key + 1) }

  return <SettingsPanel eyebrow="Workspace preferences" title="Notifications" scope="readonly" description="Review live notification preferences and templates configured in TIMS.">
    {loading ? <div role="status" aria-busy="true"><Skeleton className="skeleton-form-line" /></div> :
      error ? <ErrorState title="Notification settings unavailable" description={error} onRetry={retry} /> :
        <>
          <div className="settings-live-list">
            <div className="settings-live-row"><div><strong>Email delivery preference</strong><small>Current signed-in account</small></div><Badge tone={preferences?.emailEnabled ? 'success' : 'neutral'}>{preferences?.emailEnabled ? 'Enabled' : 'Disabled'}</Badge></div>
            <div className="settings-live-row"><div><strong>SMS delivery preference</strong><small>Current signed-in account</small></div><Badge tone={preferences?.smsEnabled ? 'success' : 'neutral'}>{preferences?.smsEnabled ? 'Enabled' : 'Disabled'}</Badge></div>
            <div className="settings-live-row"><div><strong>Active templates</strong><small>Institution notification templates stored by TIMS</small></div><strong>{templates.filter((template) => template.active).length} / {templates.length}</strong></div>
          </div>
          {preferences?.updatedAt && <p className="settings-last-updated">Preferences updated {new Date(preferences.updatedAt).toLocaleString()}.</p>}
        </>}
    <div className="settings-actions"><Link className="ui-button ui-button-outline" to="/notifications/preferences"><Mail size={14} />Manage my preferences</Link><Link className="ui-button" to="/communications"><Settings2 size={14} />Manage notification templates</Link></div>
    <div className="settings-footnote"><CircleHelp size={15} /><span>Delivery provider credentials and routing are managed through protected deployment configuration, not browser-side settings.</span></div>
  </SettingsPanel>
}

function SecuritySettings() {
  return <SettingsPanel eyebrow="Access governance" title="Security policy" scope="server" description="Configure account verification and multi-factor sign-in, alongside deployment-managed policy guidance.">
    <AccountMfaSettings />
    <div className="settings-footnote"><ShieldCheck size={15} /><span>Account MFA actions above use the TIMS identity API. Password rules, lockout thresholds, and session timeouts are deployment-managed and are not presented as editable tenant settings.</span></div>
    <div className="settings-actions"><Link className="ui-button ui-button-outline" to="/administration/security"><ShieldCheck size={14} />Review security events</Link></div>
  </SettingsPanel>
}

function AccountMfaSettings() {
  const [status, setStatus] = useState<MfaStatus | null>(null)
  const [setupChallenge, setSetupChallenge] = useState('')
  const [totpSetup, setTotpSetup] = useState<TotpSetup | null>(null)
  const [emailCode, setEmailCode] = useState('')
  const [totpCode, setTotpCode] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const refresh = async () => {
    const result = await admissionsApi.mfaStatus()
    setStatus(result)
    setError('')
  }
  useEffect(() => {
    let active = true
    admissionsApi.mfaStatus().then((result) => {
      if (active) setStatus(result)
    }).catch((failure: unknown) => {
      if (active) setError(failure instanceof Error ? failure.message : 'Could not load account security.')
    })
    return () => { active = false }
  }, [])

  const runAction = async (action: () => Promise<unknown>, successMessage: string) => {
    setBusy(true)
    setError('')
    try {
      await action()
      toast.success(successMessage)
      await refresh()
    } catch (failure) {
      const message = failure instanceof Error ? failure.message : 'The security change could not be completed.'
      setError(message)
      toast.error(message)
    } finally {
      setBusy(false)
    }
  }

  const beginEmailSetup = async () => {
    setBusy(true)
    setError('')
    try {
      const result = await admissionsApi.beginEmailMfaSetup()
      setSetupChallenge(result.challengeToken)
      toast.success('A verification code has been sent to your institutional email.')
    } catch (failure) {
      const message = failure instanceof Error ? failure.message : 'Could not start email verification setup.'
      setError(message)
      toast.error(message)
    } finally {
      setBusy(false)
    }
  }

  const beginTotp = async () => {
    setBusy(true)
    setError('')
    try {
      setTotpSetup(await admissionsApi.beginTotpSetup())
    } catch (failure) {
      const message = failure instanceof Error ? failure.message : 'Could not start authenticator setup.'
      setError(message)
      toast.error(message)
    } finally {
      setBusy(false)
    }
  }

  return <div className="settings-section account-mfa-section">
    <div className="settings-section-heading"><div><h3>Account multi-factor authentication</h3><p>Enable email codes, an authenticator app, or both as alternate sign-in methods.</p></div></div>
    {status && error && <div className="settings-form-message settings-form-error" role="alert">{error}</div>}
    {!status && error ? <div className="settings-form-message settings-form-error" role="alert"><span>{error}</span><Button type="button" variant="outline" size="sm" onClick={() => void refresh().catch((failure: unknown) => setError(failure instanceof Error ? failure.message : 'Could not load account security.'))}>Retry</Button></div>
      : !status ? <div className="mfa-loading-skeleton" role="status" aria-label="Loading account security" aria-busy="true"><Skeleton className="skeleton-form-line" /><Skeleton className="skeleton-form-line" /></div> : <>
      {!status.emailVerified && <div className="settings-form-message settings-form-error">Verify your email address before enrolling in MFA.</div>}
      <div className="settings-toggle-list">
        <div className="settings-toggle-row"><span><strong>Email verification codes</strong><small>{status.emailMfaEnabled ? 'Enabled as a sign-in verification option.' : 'Send a one-time sign-in code to your verified email.'}</small></span>{status.emailMfaEnabled ? <Button type="button" variant="outline" disabled={busy} onClick={() => void runAction(() => admissionsApi.disableEmailMfa(), 'Email verification disabled.')}>Disable</Button> : <Button type="button" variant="outline" disabled={busy || !status.emailVerified || Boolean(setupChallenge)} onClick={() => void beginEmailSetup()}>{setupChallenge ? 'Code sent' : 'Set up email codes'}</Button>}</div>
        <div className="settings-toggle-row"><span><strong>Authenticator app</strong><small>{status.totpMfaEnabled ? 'Enabled as a sign-in verification option.' : 'Use an authenticator app that supports standard TOTP codes.'}</small></span>{status.totpMfaEnabled ? <Button type="button" variant="outline" disabled={busy} onClick={() => void runAction(() => admissionsApi.disableTotp(), 'Authenticator verification disabled.')}>Disable</Button> : <Button type="button" variant="outline" disabled={busy || !status.emailVerified || Boolean(totpSetup)} onClick={() => void beginTotp()}>{totpSetup ? 'Setup started' : 'Set up authenticator'}</Button>}</div>
      </div>
      {setupChallenge && <form className="mfa-setup-form" onSubmit={(event) => { event.preventDefault(); void runAction(async () => { await admissionsApi.verifyEmailMfaSetup(setupChallenge, emailCode); setSetupChallenge(''); setEmailCode('') }, 'Email verification enabled.') }}><label>Email setup code<input value={emailCode} onChange={(event) => setEmailCode(event.target.value.replace(/\D/g, '').slice(0, 6))} inputMode="numeric" autoComplete="one-time-code" pattern="\d{6}" maxLength={6} required /></label><Button type="submit" disabled={busy || emailCode.length !== 6}>{busy ? 'Verifying…' : 'Verify and enable'}</Button></form>}
      {totpSetup && <div className="mfa-setup-form"><p>Enter this key in your authenticator app, then verify the current 6-digit code.</p><code className="totp-secret">{totpSetup.secret}</code><a href={totpSetup.otpauthUri}>Open in authenticator app</a><label>Authenticator code<input value={totpCode} onChange={(event) => setTotpCode(event.target.value.replace(/\D/g, '').slice(0, 6))} inputMode="numeric" autoComplete="one-time-code" pattern="\d{6}" maxLength={6} required /></label><div className="settings-actions"><Button type="button" variant="ghost" onClick={() => { setTotpSetup(null); setTotpCode('') }}>Cancel setup</Button><Button type="button" disabled={busy || totpCode.length !== 6} onClick={() => void runAction(async () => { await admissionsApi.verifyTotpSetup(totpCode); setTotpSetup(null); setTotpCode('') }, 'Authenticator verification enabled.')}>{busy ? 'Verifying…' : 'Verify and enable'}</Button></div></div>}
    </>}
  </div>
}

function SystemDefaultsSettings() {
  const [periods, setPeriods] = useState<ApiAcademicPeriod[]>([])
  const [gradingScaleCount, setGradingScaleCount] = useState(0)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => {
    let active = true
    void Promise.all([admissionsApi.academicPeriods(), admissionsApi.gradingScales()])
      .then(([periodRows, scales]) => {
        if (!active) return
        setPeriods(periodRows)
        setGradingScaleCount(scales.length)
      }).catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Institution defaults could not be loaded.')
      }).finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [refreshKey])
  const retry = () => { setError(''); setLoading(true); setRefreshKey((key) => key + 1) }
  const activePeriod = periods.find((period) => period.active)

  return <SettingsPanel eyebrow="Platform configuration" title="System defaults" scope="readonly" description="Review defaults backed by live institution and academic records. Disconnected preview toggles have been removed.">
    {loading ? <div role="status" aria-busy="true"><Skeleton className="skeleton-form-line" /></div> :
      error ? <ErrorState title="System defaults unavailable" description={error} onRetry={retry} /> :
        <div className="settings-info-grid">
          <div><span>Active academic period</span><strong>{activePeriod ? `${activePeriod.academicYear} · ${formatAcademicSemester(activePeriod.semester)}` : 'Not configured'}</strong></div>
          <div><span>Academic periods</span><strong>{periods.length}</strong></div>
          <div><span>Grading scales</span><strong>{gradingScaleCount}</strong></div>
        </div>}
    <div className="settings-actions"><Link className="ui-button ui-button-outline" to="/academics/calendar"><CalendarDays size={14} />Manage academic periods</Link><Link className="ui-button" to="/academics/grading"><ShieldCheck size={14} />Manage grading scales</Link></div>
  </SettingsPanel>
}

function IntegrationSettings() {
  const [integrations, setIntegrations] = useState<ApiSystemIntegration[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => {
    let active = true
    void admissionsApi.systemIntegrations().then((rows) => {
      if (active) setIntegrations(rows)
    }).catch((failure: unknown) => {
      if (active) setError(failure instanceof Error ? failure.message : 'Integration status could not be loaded.')
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [refreshKey])
  const retry = () => { setError(''); setLoading(true); setRefreshKey((key) => key + 1) }

  return <SettingsPanel eyebrow="Platform connectivity" title="Integrations" scope="readonly" description="Integration status is read from the server. Endpoint changes and credentials are managed in protected deployment configuration.">
    {loading ? <div role="status" aria-busy="true"><Skeleton className="skeleton-form-line" /></div> :
      error ? <ErrorState title="Integration status unavailable" description={error} onRetry={retry} /> :
        integrations.length ? <div className="settings-live-list">{integrations.map((integration) => <div className="settings-live-row" key={integration.id}>
          <div><strong>{integration.name}</strong><small>{integration.channel}</small></div>
          <Badge tone={integration.configurationStatus === 'CONFIGURED' ? 'success' : 'warning'}>{integration.configurationStatus === 'CONFIGURED' ? 'Configured' : 'Not configured'}</Badge>
        </div>)}</div> : <EmptyNotice>No integrations are currently reported by the server.</EmptyNotice>}
    <div className="settings-actions"><Link className="ui-button" to="/administration/jobs-integrations"><PlugZap size={14} />Open integrations monitoring</Link></div>
    <div className="settings-footnote"><PlugZap size={15} /><span>Secrets are never collected or saved in browser storage.</span></div>
  </SettingsPanel>
}

function BackupSettings() {
  const [health, setHealth] = useState<ApiSystemHealth | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => {
    let active = true
    void admissionsApi.systemHealth().then((result) => {
      if (active) setHealth(result)
    }).catch((failure: unknown) => {
      if (active) setError(failure instanceof Error ? failure.message : 'Backup health could not be loaded.')
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [refreshKey])
  const retry = () => { setError(''); setLoading(true); setRefreshKey((key) => key + 1) }
  const backupCheck = health?.checks.find((check) => check.key === 'backup')

  return <SettingsPanel eyebrow="Data protection" title="Backups & restore" scope="readonly" description="Review server-reported backup configuration. Backup execution and restore drills are managed outside this settings page.">
    {loading ? <div role="status" aria-busy="true"><Skeleton className="skeleton-form-line" /></div> :
      error ? <ErrorState title="Backup status unavailable" description={error} onRetry={retry} /> :
        backupCheck ? <div className="settings-live-list"><div className="settings-live-row"><div><strong>{backupCheck.label}</strong><small>{backupCheck.detail}</small></div><Badge tone={backupCheck.status === 'UP' ? 'success' : 'warning'}>{backupCheck.status.replace(/_/g, ' ')}</Badge></div></div> :
          <EmptyNotice>The server did not report a backup provider status.</EmptyNotice>}
    {health?.checkedAt && <p className="settings-last-updated">Health checked {new Date(health.checkedAt).toLocaleString()}.</p>}
    <div className="settings-actions"><Link className="ui-button" to="/administration/system-health"><DatabaseBackup size={14} />Review system health</Link></div>
    <div className="settings-footnote"><CircleHelp size={15} /><span>A configured provider is not evidence that a recent backup or restore drill succeeded. Do not use this status as restore evidence.</span></div>
  </SettingsPanel>
}

function RoleSettings() {
  const [query, setQuery] = useState('')
  const [roleRows, setRoleRows] = useState<Array<{ name: string; displayName: string; description: string; permissionCodes: string[]; systemRole: boolean }>>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  useEffect(() => {
    let active = true
    void admissionsApi.roles().then((rows) => {
      if (active) setRoleRows(rows)
    }).catch((failure: unknown) => {
      if (active) setError(failure instanceof Error ? failure.message : 'Role templates could not be loaded.')
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [refreshKey])
  const retry = () => { setError(''); setLoading(true); setRefreshKey((key) => key + 1) }
  const visibleRoles = roleRows.filter((roleTemplate) =>
    `${roleTemplate.displayName} ${roleTemplate.name} ${roleTemplate.description}`.toLowerCase().includes(query.toLowerCase()))

  return <SettingsPanel eyebrow="Access governance" title="Roles & permissions" scope="readonly" description="Review server-managed role templates and permission grants. Make changes in the protected roles workspace.">
    <label className="toolbar-search settings-role-search"><UsersRound size={15} /><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search server role templates" aria-label="Search role templates" /></label>
    {loading ? <div role="status" aria-busy="true"><Skeleton className="skeleton-form-line" /></div> :
      error ? <ErrorState title="Role templates unavailable" description={error} onRetry={retry} /> :
        visibleRoles.length ? <div className="settings-live-list">{visibleRoles.map((roleTemplate) => <div className="settings-live-row" key={roleTemplate.name}>
          <div><strong>{roleTemplate.displayName}</strong><small>{roleTemplate.description} · {roleTemplate.permissionCodes.length} permissions</small></div>
          <Badge tone={roleTemplate.systemRole ? 'info' : 'neutral'}>{roleTemplate.systemRole ? 'System role' : 'Custom role'}</Badge>
        </div>)}</div> : <EmptyNotice>No matching role templates.</EmptyNotice>}
    <div className="settings-actions"><Link className="ui-button" to="/users"><UsersRound size={14} />Manage users and roles</Link></div>
  </SettingsPanel>
}