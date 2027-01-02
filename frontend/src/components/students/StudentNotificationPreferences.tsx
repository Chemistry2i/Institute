import { useEffect, useState } from 'react'
import { Bell, Mail } from 'lucide-react'
import { admissionsApi, type ApiNotificationPreferences } from '../../admissions-api'
import { Button, Card, Skeleton, TableEmptyRow } from '../shared/ui'

export function StudentNotificationPreferencesPage() {
  const [preferences, setPreferences] = useState<ApiNotificationPreferences | null>(null)
  const [emailEnabled, setEmailEnabled] = useState<boolean | null>(null)
  const [smsEnabled, setSmsEnabled] = useState<boolean | null>(null)
  const [categories, setCategories] = useState<ApiNotificationPreferences['categories']>([])
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [loadError, setLoadError] = useState('')
  const [saveError, setSaveError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    setLoading(true)
    setLoadError('')
    void admissionsApi.notificationPreferences()
      .then((response) => {
        if (!active) return
        setPreferences(response)
        setEmailEnabled(response.emailEnabled)
        setSmsEnabled(response.smsEnabled)
        setCategories(response.categories)
      })
      .catch((error: unknown) => {
        if (active) setLoadError(error instanceof Error ? error.message : 'Notification preferences could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const save = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (emailEnabled === null || smsEnabled === null || saving) return
    setSaving(true)
    setSaveError('')
    try {
      const updated = await admissionsApi.updateNotificationPreferences({ emailEnabled, smsEnabled, categories })
      setPreferences(updated)
      setEmailEnabled(updated.emailEnabled)
      setSmsEnabled(updated.smsEnabled)
      setCategories(updated.categories)
    } catch (error) {
      setSaveError(error instanceof Error ? error.message : 'Notification preferences could not be saved.')
    } finally {
      setSaving(false)
    }
  }

  const isDirty = emailEnabled !== null && smsEnabled !== null
    && (emailEnabled !== preferences?.emailEnabled
      || smsEnabled !== preferences?.smsEnabled
      || JSON.stringify(categories) !== JSON.stringify(preferences?.categories))

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading notification preferences">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (loadError || !preferences || emailEnabled === null) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><Bell size={24} /></div>
      <h2>Notification preferences unavailable</h2>
      <p>{loadError || 'Your preference record could not be loaded.'}</p>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
    </Card>
  }

  const updatedDate = preferences.updatedAt ? new Date(preferences.updatedAt) : null
  const updatedLabel = updatedDate && !Number.isNaN(updatedDate.getTime())
    ? new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(updatedDate)
    : null

  return <Card className="settings-card">
    <div className="settings-card-heading">
      <div>      <div className="eyebrow">My account</div><h2>Notification preferences</h2>
        <p>Choose which channels and notification categories may reach your account. In-app notices remain available in your inbox.</p>
      </div>
      <span className="settings-preview-mark"><Mail size={18} /></span>
    </div>
    <form onSubmit={(event) => void save(event)}>
      <div className="settings-toggle-list">
        <label className="settings-toggle-row">
          <span><strong>Allow email notifications</strong>
            <small>Disable to stop all institutional email notifications.</small>
          </span>
          <input type="checkbox" checked={emailEnabled} disabled={saving}
            onChange={(event) => setEmailEnabled(event.target.checked)} />
        </label>
        <label className="settings-toggle-row">
          <span><strong>Allow SMS notifications</strong>
            <small>SMS is off until you opt in. Staff must have a valid mobile number for delivery.</small>
          </span>
          <input type="checkbox" checked={smsEnabled ?? false} disabled={saving}
            onChange={(event) => setSmsEnabled(event.target.checked)} />
        </label>
      </div>
      <div className="table-responsive">
        <table className="data-table">
          <thead><tr><th>Category</th><th>Email</th><th>SMS</th></tr></thead>
          <tbody>{categories.length ? categories.map((preference) => <tr key={preference.category}>
            <td>{preference.category.replace(/_/g, ' ').toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase())}</td>
            <td><input type="checkbox" aria-label={`${preference.category} email notifications`} checked={preference.emailEnabled}
              disabled={saving || !emailEnabled} onChange={(event) => setCategories((current) => current.map((row) =>
                row.category === preference.category ? { ...row, emailEnabled: event.target.checked } : row))} /></td>
            <td><input type="checkbox" aria-label={`${preference.category} SMS notifications`} checked={preference.smsEnabled}
              disabled={saving || !smsEnabled} onChange={(event) => setCategories((current) => current.map((row) =>
                row.category === preference.category ? { ...row, smsEnabled: event.target.checked } : row))} /></td>
          </tr>) : <TableEmptyRow colSpan={3} message="No notification categories are available." />}</tbody>
        </table>
      </div>
      {updatedLabel && <p>Last updated {updatedLabel}</p>}
      {saveError && <div className="settings-form-message settings-form-error" role="alert">{saveError}</div>}
      <div className="settings-actions">
        <Button type="submit" loading={saving} disabled={!isDirty || saving}>
          {saving ? 'Saving' : 'Save preference'}
        </Button>
      </div>
    </form>
  </Card>
}
