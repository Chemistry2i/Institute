import { createContext, useCallback, useContext, useEffect, useState, type Dispatch, type MouseEvent as ReactMouseEvent, type ReactNode, type SetStateAction } from 'react'
import { Link, NavLink, useLocation, useNavigate } from 'react-router-dom'
import { Building2, CalendarDays, CircleHelp, DatabaseBackup, Mail, Moon, PlugZap, Settings2, ShieldCheck, SlidersHorizontal, Sun, UsersRound } from 'lucide-react'
import toast from 'react-hot-toast'
import { confirmAction } from '../../lib/alerts'
import { useAppContext, defaultColors, type ThemeColors, type ThemeMode } from '../../app-context'
import { setCachedInstitutionBranding } from '../../pdf-branding'
import { Badge, Button, Card, EmptyNotice, ErrorState, Skeleton, ToolbarSearch } from '../shared/ui'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'
import { PasswordPolicySettingsCard } from './PasswordPolicySettingsCard'
import { SafeNavigate } from '../shared/SafeNavigate'
import { admissionsApi, type ApiAcademicPeriod, type ApiCampus, type ApiNotificationTemplate, type ApiSystemHealth, type ApiSystemIntegration, type MfaStatus, type TotpSetup } from '../../admissions-api'

type SettingsSaveState = 'idle' | 'saving' | 'saved' | 'error'
type SettingsWorkflow = (key: string, dirty: boolean) => void
type SettingsDraft<T extends object> = {
  draft: T
  setDraft: Dispatch<SetStateAction<T>>
  setSavedValue: Dispatch<SetStateAction<T>>
  isDirty: boolean
  saveState: SettingsSaveState
  saveError: string
  save: (persist: (value: T) => Promise<T>) => Promise<T>
  discard: () => void
}

const SettingsWorkflowContext = createContext<SettingsWorkflow | null>(null)

function useSettingsDraft<T extends object>(key: string, initialValue: T): SettingsDraft<T> {
  const reportDirty = useContext(SettingsWorkflowContext)
  const [savedValue, setSavedValue] = useState(initialValue)
  const [draft, setDraft] = useState(initialValue)
  const [saveState, setSaveState] = useState<SettingsSaveState>('idle')
  const [saveError, setSaveError] = useState('')
  const isDirty = JSON.stringify(draft) !== JSON.stringify(savedValue)

  useEffect(() => {
    reportDirty?.(key, isDirty)
  }, [isDirty, key, reportDirty])

  const save = async (persist: (value: T) => Promise<T>) => {
    setSaveState('saving')
    setSaveError('')
    try {
      const saved = await persist(draft)
      setDraft(saved)
      setSavedValue(saved)
      setSaveState('saved')
      return saved
    } catch (error) {
      setSaveError(error instanceof Error ? error.message : 'Settings could not be saved.')
      setSaveState('error')
      throw error
    }
  }

  const discard = () => {
    setDraft(savedValue)
    setSaveError('')
    setSaveState('idle')
  }

  return { draft, setDraft, setSavedValue, isDirty, saveState, saveError, save, discard }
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
  const navigate = useNavigate()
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
    if (dirtySections.length === 0) return
    event.preventDefault()
    const href = event.currentTarget.getAttribute('href')
    void confirmAction({
      title: 'Leave without saving?',
      text: 'Unsaved settings changes will be discarded. Leave this section?',
      confirmText: 'Leave section',
      tone: 'warning',
    }).then((ok) => {
      if (ok && href) navigate(href)
    })
  }

  if (!can('settings.manage')) return <Card className="permission-empty"><div className="permission-empty-icon"><ShieldCheck size={28} /></div><h2>Permission required</h2><p>Your current role does not have access to institution settings.</p></Card>
  if (pathname === '/settings') return <SafeNavigate to="/settings/identity" replace />
  if (!section) return <SafeNavigate to="/settings/identity" replace />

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

function SettingsPanel({ eyebrow, description, scope = 'server', children }: {
  eyebrow: string; description: string
  scope?: 'server' | 'readonly'; children: ReactNode
}) {
  const scopeLabel = scope === 'readonly' ? 'Deployment-managed (read-only)' : 'Server-persisted'
  return <Card className="settings-card">
    <div className="settings-card-heading">
      <div><div className="eyebrow">{eyebrow}</div><p>{description}</p></div>
      <Badge tone={scope === 'server' ? 'success' : 'neutral'}>{scopeLabel}</Badge>
    </div>
    {children}
  </Card>
}

function SettingsActions({ isDirty, saveState, saveError, onSave, onDiscard, saveLabel = 'Save changes', savedMessage = 'Saved to TIMS.' }: {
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
  const { draft, setDraft, setSavedValue, isDirty, saveState, saveError, save, discard } = useSettingsDraft('identity', {
    name: '',
    shortName: '',
    location: '',
    email: '',
    phone: '',
    address: '',
    timezone: '',
    locale: '',
    currency: '',
    campuses: [] as Array<{ id: string; code: string; name: string; location: string; active: boolean }>,
  })
  const [institutionId, setInstitutionId] = useState('')
  const [logoDataUrl, setLogoDataUrl] = useState<string | null>(null)
  const [logoUploading, setLogoUploading] = useState(false)
  const [logoDragging, setLogoDragging] = useState(false)
  const [loading, setLoading] = useState(true)
  const [loadError, setLoadError] = useState('')
  const [refreshKey, setRefreshKey] = useState(0)
  const [campusValidationAttempted, setCampusValidationAttempted] = useState(false)
  useEffect(() => {
    let active = true
    void Promise.all([admissionsApi.currentInstitution(), admissionsApi.campuses()])
      .then(([institution, campusRows]) => {
        if (!active) return
        const serverValue = {
          name: institution.name,
          shortName: institution.shortName ?? institution.code,
          location: institution.location ?? '',
          email: institution.email ?? '',
          phone: institution.phone ?? '',
          address: institution.address ?? '',
          timezone: institution.timezone,
          locale: institution.locale ?? '',
          currency: institution.currency,
          campuses: campusRows.map((campus) => ({
            id: campus.id,
            code: campus.code,
            name: campus.name,
            location: campus.location ?? '',
            active: campus.active,
          })),
        }
        setInstitutionId(institution.id)
        setLogoDataUrl(institution.logoDataUrl ?? null)
        setCachedInstitutionBranding(institution)
        setDraft(serverValue)
        setSavedValue(serverValue)
        setLoadError('')
      })
      .catch((error: unknown) => {
        if (!active) return
        const message = error instanceof Error ? error.message : 'Institution settings could not be loaded.'
        setLoadError(message)
        toast.error(message)
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [refreshKey, setDraft, setSavedValue])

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
      if (!value.campuses.length) return 'Add at least one campus.'
      for (const [index, campus] of value.campuses.entries()) {
        const label = campus.name.trim() || `campus ${index + 1}`
        if (!campus.name.trim()) return `Enter a name for campus ${index + 1}.`
        if (!campus.location.trim()) return `Enter a location for ${label}.`
        if (!campus.code.trim()) return `Enter a campus code for ${label}.`
      }
      if (!value.campuses.some((campus) => campus.active)) return 'At least one campus must remain active.'
      return null
    }
    setCampusValidationAttempted(true)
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
      await save(async (value) => {
        const institution = await admissionsApi.updateInstitution(institutionId, {
          name: value.name.trim(),
          shortName: value.shortName.trim(),
          location: value.location.trim(),
          email: value.email.trim(),
          phone: value.phone.trim(),
          address: value.address.trim(),
          locale: value.locale,
          timezone: value.timezone,
          currency: value.currency,
        })
        const campuses: typeof value.campuses = []
        for (const campus of value.campuses) {
          const payload = {
            code: campus.code.trim().toUpperCase(),
            name: campus.name.trim(),
            location: campus.location.trim(),
            active: campus.active,
          }
          let savedCampus: ApiCampus
          if (/^[0-9a-f]{8}-[0-9a-f-]{27,}$/i.test(campus.id)) {
            savedCampus = await admissionsApi.updateCampus(campus.id, payload)
          } else {
            savedCampus = await admissionsApi.createCampus(payload)
          }
          campuses.push({
            id: savedCampus.id,
            code: savedCampus.code,
            name: savedCampus.name,
            location: savedCampus.location ?? '',
            active: savedCampus.active,
          })
        }
        return {
          ...value,
          name: institution.name,
          shortName: institution.shortName ?? institution.code,
          location: institution.location ?? '',
          email: institution.email ?? '',
          phone: institution.phone ?? '',
          address: institution.address ?? '',
          timezone: institution.timezone,
          locale: institution.locale ?? '',
          currency: institution.currency,
          campuses,
        }
      })
      toast.success('Institution settings and campuses saved.')
      setCampusValidationAttempted(false)
    } catch (error) {
      toast.error(error instanceof Error ? error.message : 'Institution settings could not be saved.')
    }
  })()

  const handleLogoFile = async (file: File | null | undefined) => {
    if (!file) return
    if (!['image/png', 'image/jpeg', 'image/jpg'].includes(file.type.toLowerCase())) {
      toast.error('Please upload a PNG or JPEG logo image.')
      return
    }
    if (file.size > 2 * 1024 * 1024) {
      toast.error('Logo image must be 2 MB or smaller.')
      return
    }
    setLogoUploading(true)
    try {
      const res = await admissionsApi.uploadInstitutionLogo(file)
      setLogoDataUrl(res.logoDataUrl)
      setCachedInstitutionBranding({ name: draft.name, shortName: draft.shortName, location: draft.location, email: draft.email, phone: draft.phone, address: draft.address, logoDataUrl: res.logoDataUrl })
      toast.success('Institution logo uploaded.')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Logo upload failed.')
    } finally {
      setLogoUploading(false)
    }
  }

  const removeLogo = async () => {
    setLogoUploading(true)
    try {
      await admissionsApi.removeInstitutionLogo()
      setLogoDataUrl(null)
      setCachedInstitutionBranding({ name: draft.name, shortName: draft.shortName, location: draft.location, email: draft.email, phone: draft.phone, address: draft.address, logoDataUrl: null })
      toast.success('Institution logo removed.')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not remove logo.')
    } finally {
      setLogoUploading(false)
    }
  }

  return <SettingsPanel eyebrow="Institution profile" description="Maintain institution identity and contact details from the institution database. Unsaved changes remain in memory until saved.">
    {loading ? <div role="status" aria-busy="true"><Skeleton className="skeleton-form-line" /></div> : loadError ? <div className="settings-form-message settings-form-error" role="alert">
      <p>{loadError}</p><Button type="button" variant="outline" onClick={() => { setLoadError(''); setLoading(true); setRefreshKey((key) => key + 1) }}>Retry loading institution details</Button>
    </div> : <>
    <div className="identity-block">
      {logoDataUrl
        ? <img src={logoDataUrl} alt={`${draft.name} logo`} className="identity-logo-image" />
        : <div className="identity-logo">{draft.shortName.slice(0, 1) || 'I'}</div>}
      <div><strong>{draft.name}</strong><span>{draft.location}</span><small>{draft.address}</small></div>
    </div>
    <div
      className={`logo-upload-dropzone${logoDragging ? ' is-dragging' : ''}`}
      onDragOver={(e) => { e.preventDefault(); setLogoDragging(true) }}
      onDragLeave={() => setLogoDragging(false)}
      onDrop={(e) => { e.preventDefault(); setLogoDragging(false); void handleLogoFile(e.dataTransfer.files?.[0]) }}
    >
      <div className="logo-upload-preview">
        {logoDataUrl
          ? <img src={logoDataUrl} alt="Current institution logo" />
          : <span>{draft.shortName.slice(0, 2).toUpperCase() || 'LOGO'}</span>}
      </div>
      <div className="logo-upload-copy">
        <strong>Institution official logo</strong>
        <small>Drag &amp; drop a PNG or JPEG image (max 2 MB), or choose a file. Included automatically in exported PDFs and reports.</small>
      </div>
      <div className="logo-upload-actions">
        <label className="ui-button ui-button-outline ui-button-sm" style={{ cursor: logoUploading ? 'wait' : 'pointer' }}>
          {logoUploading ? 'Uploading…' : logoDataUrl ? 'Replace logo' : 'Upload logo'}
          <input type="file" accept="image/png,image/jpeg" hidden disabled={logoUploading} onChange={(e) => { void handleLogoFile(e.target.files?.[0]); e.target.value = '' }} />
        </label>
        {logoDataUrl && <Button type="button" size="sm" variant="ghost" disabled={logoUploading} onClick={() => void removeLogo()}>Remove</Button>}
      </div>
    </div>
    <div className="identity-fields">
      <label>Institution name<input value={draft.name} onChange={(event) => update('name', event.target.value)} /></label>
      <label>Short name<input value={draft.shortName} onChange={(event) => update('shortName', event.target.value)} /></label>
      <label>Institution location<input value={draft.location} onChange={(event) => update('location', event.target.value)} /></label>
      <label>Contact email<input type="email" value={draft.email} onChange={(event) => update('email', event.target.value)} /></label>
      <label>Phone number<PhoneNumberInput value={draft.phone} onChange={(value) => update('phone', value)} /></label>
      <label>Postal address<input value={draft.address} onChange={(event) => update('address', event.target.value)} /></label>
      <label>Timezone<select value={draft.timezone} onChange={(event) => update('timezone', event.target.value)}><option>Africa/Kampala</option><option>Africa/Nairobi</option><option>UTC</option></select></label>
      <label>Locale<select value={draft.locale} onChange={(event) => update('locale', event.target.value)}><option value="en-UG">English (Uganda)</option><option value="en-KE">English (Kenya)</option><option value="en-GB">English (United Kingdom)</option></select></label>
      <label>Currency<select value={draft.currency} onChange={(event) => update('currency', event.target.value)}><option value="UGX">UGX · Ugandan Shilling</option><option value="KES">KES · Kenyan Shilling</option><option value="USD">USD · US Dollar</option></select></label>
    </div>
    <div className="settings-section"><div className="settings-section-heading"><div><h3>Campuses</h3><p>Each campus needs its own code, name, and location. Institution location above does not replace campus locations.</p></div><Button variant="outline" size="sm" onClick={addCampus}>Add campus</Button></div>
      <div className="settings-campus-list">{draft.campuses.map((campus, index) => {
        const missingCode = campusValidationAttempted && !campus.code.trim()
        const missingName = campusValidationAttempted && !campus.name.trim()
        const missingLocation = campusValidationAttempted && !campus.location.trim()
        return <div className="settings-campus-row" key={campus.id}>
          <label>Campus code (required)<input aria-invalid={missingCode} aria-describedby={missingCode ? `campus-${campus.id}-code-error` : undefined} value={campus.code} onChange={(event) => updateCampus(campus.id, 'code', event.target.value)} maxLength={24} required />
            {missingCode && <small id={`campus-${campus.id}-code-error`} className="settings-campus-field-error" role="alert">Enter a code for campus {index + 1}.</small>}
          </label>
          <label>Campus name (required)<input aria-invalid={missingName} aria-describedby={missingName ? `campus-${campus.id}-name-error` : undefined} value={campus.name} onChange={(event) => updateCampus(campus.id, 'name', event.target.value)} required />
            {missingName && <small id={`campus-${campus.id}-name-error`} className="settings-campus-field-error" role="alert">Enter a name for campus {index + 1}.</small>}
          </label>
          <label>Campus location (required)<input aria-invalid={missingLocation} aria-describedby={missingLocation ? `campus-${campus.id}-location-error` : undefined} value={campus.location} onChange={(event) => updateCampus(campus.id, 'location', event.target.value)} required />
            {missingLocation && <small id={`campus-${campus.id}-location-error`} className="settings-campus-field-error" role="alert">Enter a location for {campus.name.trim() || `campus ${index + 1}`}.</small>}
          </label>
          <label className="settings-inline-toggle"><input type="checkbox" checked={campus.active} onChange={(event) => updateCampus(campus.id, 'active', event.target.checked)} /> Active</label>
        </div>
      })}</div>
    </div>
    <div className="settings-info-grid">
      <div><span>Campuses</span><strong>{draft.campuses.length}</strong></div>
    </div>
    <SettingsActions isDirty={isDirty} saveState={saveState} saveError={saveError} onSave={saveIdentity} onDiscard={discard}
      saveLabel="Save institution details" savedMessage="Institution details and campus records saved to TIMS." />
    </>}
  </SettingsPanel>
}

function AppearanceSettings() {
  const { colors, setColors, mode, setMode } = useAppContext()
  const [draft, setDraft] = useState<{ colors: ThemeColors; mode: ThemeMode }>({ colors, mode })
  const [savedValue, setSavedValue] = useState(draft)
  const [personalMode, setPersonalMode] = useState<ThemeMode | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [loadError, setLoadError] = useState(false)
  const [refreshKey, setRefreshKey] = useState(0)
  const isDirty = JSON.stringify(draft) !== JSON.stringify(savedValue)
  useEffect(() => {
    let active = true
    void Promise.all([admissionsApi.institutionAppearance(), admissionsApi.accountPreferences()]).then(([appearance, preferences]) => {
      if (!active) return
      const value = { colors: appearanceColors(appearance), mode: appearance.mode }
      setDraft(value)
      setSavedValue(value)
      setPersonalMode(preferences.themeMode)
      setColors(value.colors)
      setMode(preferences.themeMode ?? value.mode)
      setLoadError(false)
    }).catch((failure: unknown) => {
      if (active) {
        const message = failure instanceof Error ? failure.message : 'Appearance settings could not be loaded.'
        setError(message)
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
      setSavedValue(saved)
      setDraft(saved)
      setColors(saved.colors)
      setMode(personalMode ?? saved.mode)
      toast.success('Institution appearance saved.')
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Institution appearance could not be saved.')
      setLoadError(false)
    } finally {
      setSaving(false)
    }
  }
  const discard = () => { setDraft(savedValue); setError('') }

  const clearPersonalModeOverride = async () => {
    setError('')
    try {
      const preferences = await admissionsApi.updateAccountPreferences({ themeMode: null })
      setPersonalMode(preferences.themeMode)
      setMode(preferences.themeMode ?? savedValue.mode)
      toast.success('Personal theme preference cleared; using the institution default.')
    } catch (failure) {
      const message = failure instanceof Error ? failure.message : 'Personal theme preference could not be cleared.'
      setError(message)
      toast.error(message)
    }
  }

  return <SettingsPanel eyebrow="Interface system" description="Institution color tokens and default mode are saved to the database. Your personal light/dark preference is saved to your account.">
    <div className="settings-theme-preview" aria-label="Current theme preview"><span className="theme-preview-primary" style={{ background: draft.colors.primary }} /><span className="theme-preview-secondary" style={{ background: draft.colors.secondary }} /><div><strong>Workspace preview (unsaved preview until saved)</strong><small>Buttons, links, status accents, and KPI tones follow these tokens.</small></div>{personalMode !== null && <Button type="button" size="sm" variant="ghost" onClick={() => void clearPersonalModeOverride()} disabled={loading || saving}>Reset personal theme</Button>}</div>
    {loading ? <div role="status" aria-busy="true"><Skeleton className="skeleton-form-line" /><Skeleton className="skeleton-form-line" /></div> : loadError ? <div className="settings-actions"><Button type="button" variant="outline" onClick={() => { setError(''); setLoading(true); setRefreshKey((key) => key + 1) }}>Retry loading appearance</Button></div> : <>
      <div className="settings-section"><div className="settings-section-heading"><div><h3>Color tokens</h3><p>Customize semantic colors without changing component code.</p></div><Badge tone="info">Admin only</Badge></div>
        <div className="color-grid">{(Object.keys(draft.colors) as Array<keyof ThemeColors>).map((key) => <label className="color-field" key={key}><span><i className="color-swatch" style={{ background: draft.colors[key] }} />{key[0].toUpperCase() + key.slice(1)}</span><div className="color-input-wrap"><input type="color" value={draft.colors[key]} onChange={(event) => updateColor(key, event.target.value)} aria-label={`${key} color`} /><input value={draft.colors[key]} onChange={(event) => updateColor(key, event.target.value)} aria-label={`${key} hex value`} /></div></label>)}</div>
      </div>
      <div className="settings-section"><div className="settings-section-heading"><div><h3>Institution default mode</h3><p>Choose the default viewing mode for accounts without a personal preference.</p></div></div>
        <div className="mode-options"><button type="button" className={`mode-option ${draft.mode === 'light' ? 'selected' : ''}`} onClick={() => setDraft((current) => ({ ...current, mode: 'light' }))}><Sun size={18} /><span><strong>Light mode</strong><small>Bright and print-friendly</small></span>{draft.mode === 'light' && <span className="mode-selected" />}</button><button type="button" className={`mode-option ${draft.mode === 'dark' ? 'selected' : ''}`} onClick={() => setDraft((current) => ({ ...current, mode: 'dark' }))}><Moon size={18} /><span><strong>Dark mode</strong><small>Reduced glare for late sessions</small></span>{draft.mode === 'dark' && <span className="mode-selected" />}</button></div>
      </div>
    </>}
    {error && <div className="settings-form-message settings-form-error" role="alert">{error}</div>}
    <div className="settings-actions"><Button variant="ghost" onClick={discard} disabled={!isDirty || saving || loading || loadError}>Discard changes</Button><Button variant="outline" onClick={() => setDraft({ colors: defaultColors, mode: 'light' })} disabled={loading || saving || loadError}>Reset to default</Button><Button onClick={() => void saveAppearance()} loading={saving} disabled={loading || loadError || saving || !isDirty}>{saving ? 'Saving' : 'Save appearance'}</Button></div>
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

  return <SettingsPanel eyebrow="Academic configuration" scope="server" description="Review institution academic periods. Calendar changes are managed by the live academic calendar workflow.">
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

  return <SettingsPanel eyebrow="Workspace preferences" scope="readonly" description="Review live notification preferences and templates configured in TIMS.">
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
  return <SettingsPanel eyebrow="Access governance" scope="server" description="Configure account verification, multi-factor sign-in, and password policy alongside deployment-managed policy guidance.">
    <AccountMfaSettings />
    <PasswordPolicySettingsCard />
    <div className="settings-footnote"><ShieldCheck size={15} /><span>Account MFA actions above use the TIMS identity API. Password policy fields are server-persisted tenant settings.</span></div>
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

  return <SettingsPanel eyebrow="Platform configuration" scope="readonly" description="Review defaults backed by live institution and academic records. Disconnected preview toggles have been removed.">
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

  return <SettingsPanel eyebrow="Platform connectivity" scope="readonly" description="Integration status is read from the server. Endpoint changes and credentials are managed in protected deployment configuration.">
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

  return <SettingsPanel eyebrow="Data protection" scope="readonly" description="Review server-reported backup configuration. Backup execution and restore drills are managed outside this settings page.">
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

  return <SettingsPanel eyebrow="Access governance" scope="readonly" description="Review server-managed role templates and permission grants. Make changes in the protected roles workspace.">
    <ToolbarSearch className="settings-role-search" value={query} onChange={setQuery} placeholder="Search server role templates" ariaLabel="Search role templates" />
    {loading ? <div role="status" aria-busy="true"><Skeleton className="skeleton-form-line" /></div> :
      error ? <ErrorState title="Role templates unavailable" description={error} onRetry={retry} /> :
        visibleRoles.length ? <div className="settings-live-list">{visibleRoles.map((roleTemplate) => <div className="settings-live-row" key={roleTemplate.name}>
          <div><strong>{roleTemplate.displayName}</strong><small>{roleTemplate.description} · {roleTemplate.permissionCodes.length} permissions</small></div>
          <Badge tone={roleTemplate.systemRole ? 'info' : 'neutral'}>{roleTemplate.systemRole ? 'System role' : 'Custom role'}</Badge>
        </div>)}</div> : <EmptyNotice>No matching role templates.</EmptyNotice>}
    <div className="settings-actions"><Link className="ui-button" to="/users"><UsersRound size={14} />Manage users and roles</Link></div>
  </SettingsPanel>
}