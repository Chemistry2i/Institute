import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { UserRound } from 'lucide-react'
import { useAppContext } from '../../app-context'
import { admissionsApi, type ApiStudentProfile } from '../../admissions-api'
import { Button, Card, Skeleton } from '../shared/ui'
import { PhoneNumberInput } from '../shared/PhoneNumberInput'

type StudentProfileDraft = {
  phone: string
  address: string
  nextOfKinName: string
  nextOfKinRelationship: string
  nextOfKinPhone: string
  nextOfKinEmail: string
}

function profileDraft(profile: ApiStudentProfile): StudentProfileDraft {
  return {
    phone: profile.phone ?? '',
    address: profile.address ?? '',
    nextOfKinName: profile.nextOfKinName ?? '',
    nextOfKinRelationship: profile.nextOfKinRelationship ?? '',
    nextOfKinPhone: profile.nextOfKinPhone ?? '',
    nextOfKinEmail: profile.nextOfKinEmail ?? '',
  }
}

function nullableValue(value: string) {
  return value.trim() || null
}

export function StudentSelfProfilePage() {
  const { can } = useAppContext()
  const canRead = can('student:self:profile:read')
  const canWrite = can('student:self:profile:write')
  const [profile, setProfile] = useState<ApiStudentProfile | null>(null)
  const [draft, setDraft] = useState<StudentProfileDraft | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [loadError, setLoadError] = useState('')
  const [saveError, setSaveError] = useState('')
  const [saved, setSaved] = useState(false)
  const [reloadKey, setReloadKey] = useState(0)

  useEffect(() => {
    let active = true
    if (!canRead) {
      setLoading(false)
      return () => { active = false }
    }

    setLoading(true)
    setLoadError('')
    void admissionsApi.myStudentProfile()
      .then((response) => {
        if (!active) return
        setProfile(response)
        setDraft(profileDraft(response))
      })
      .catch((error: unknown) => {
        if (active) setLoadError(error instanceof Error ? error.message : 'Your student profile could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [canRead, reloadKey])

  const update = (key: keyof StudentProfileDraft, value: string) => {
    setDraft((current) => current ? { ...current, [key]: value } : current)
    setSaved(false)
    setSaveError('')
  }

  const save = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!draft || !profile || !canWrite || saving) return
    setSaving(true)
    setSaveError('')
    setSaved(false)
    try {
      const updated = await admissionsApi.updateMyStudentProfile({
        phone: nullableValue(draft.phone),
        dateOfBirth: profile.dateOfBirth,
        gender: profile.gender,
        address: nullableValue(draft.address),
        nextOfKinName: nullableValue(draft.nextOfKinName),
        nextOfKinRelationship: nullableValue(draft.nextOfKinRelationship),
        nextOfKinPhone: nullableValue(draft.nextOfKinPhone),
        nextOfKinEmail: nullableValue(draft.nextOfKinEmail),
      })
      setProfile(updated)
      setDraft(profileDraft(updated))
      setSaved(true)
    } catch (error) {
      setSaveError(error instanceof Error ? error.message : 'Your profile could not be saved.')
    } finally {
      setSaving(false)
    }
  }

  const isDirty = Boolean(profile && draft && JSON.stringify(draft) !== JSON.stringify(profileDraft(profile)))

  if (!canRead) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><UserRound size={24} /></div>
      <h2>Permission required</h2>
      <p>Your current role cannot read this student profile.</p>
    </Card>
  }

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading student profile">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (loadError || !profile || !draft) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><UserRound size={24} /></div>
      <h2>Student profile unavailable</h2>
      <p>{loadError || 'Your linked student profile could not be loaded.'}</p>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
    </Card>
  }

  return <Card className="settings-card">
    <div className="settings-card-heading">
      <div><div className="eyebrow">My student account</div><h2>Profile and contact details</h2>
        <p>Update your contact and next-of-kin information. Identity details remain read-only.</p>
      </div>
      <span className="settings-preview-mark"><UserRound size={18} /></span>
    </div>
    <section className="settings-section">
      <div className="settings-section-heading"><h3>Identity details</h3><Link className="ui-button ui-button-outline" to="/student/requests">Request official name/identity change</Link></div>
      <dl className="profile-page-details">
        <div><dt>Student number</dt><dd>{profile.studentNumber}</dd></div>
        <div><dt>Name</dt><dd>{profile.firstName} {profile.lastName}</dd></div>
        <div><dt>Institutional email</dt><dd>{profile.email}</dd></div>
        <div><dt>Date of birth</dt><dd>{profile.dateOfBirth ?? 'Not recorded'}</dd></div>
        <div><dt>Gender</dt><dd>{profile.gender ?? 'Not recorded'}</dd></div>
      </dl>
    </section>
    <form onSubmit={(event) => void save(event)}>
      <section className="settings-section">
        <div className="settings-section-heading"><h3>Contact details</h3></div>
        <div className="identity-fields">
          <label>Phone number<PhoneNumberInput value={draft.phone} disabled={!canWrite || saving}
            onChange={(value) => update('phone', value)} /></label>
          <label>Postal address<input maxLength={300} value={draft.address} disabled={!canWrite || saving}
            onChange={(event) => update('address', event.target.value)} /></label>
        </div>
      </section>
      <section className="settings-section">
        <div className="settings-section-heading"><h3>Next of kin</h3></div>
        <div className="identity-fields">
          <label>Full name<input maxLength={250} value={draft.nextOfKinName} disabled={!canWrite || saving}
            onChange={(event) => update('nextOfKinName', event.target.value)} /></label>
          <label>Relationship<input maxLength={40} value={draft.nextOfKinRelationship} disabled={!canWrite || saving}
            onChange={(event) => update('nextOfKinRelationship', event.target.value)} /></label>
          <label>Phone number<PhoneNumberInput value={draft.nextOfKinPhone} disabled={!canWrite || saving}
            onChange={(value) => update('nextOfKinPhone', value)} /></label>
          <label>Email address<input type="email" maxLength={180} value={draft.nextOfKinEmail} disabled={!canWrite || saving}
            onChange={(event) => update('nextOfKinEmail', event.target.value)} /></label>
        </div>
      </section>
      {saveError && <div className="settings-form-message settings-form-error" role="alert">{saveError}</div>}
      {saved && <div className="settings-form-message settings-form-success" role="status">Your profile was saved.</div>}
      {!canWrite && <p className="settings-muted-copy">Your profile is read-only for this role.</p>}
      {canWrite && <div className="settings-actions">
        <Button type="button" variant="ghost" disabled={!isDirty || saving}
          onClick={() => { setDraft(profileDraft(profile)); setSaveError(''); setSaved(false) }}>Discard changes</Button>
        <Button type="submit" loading={saving} disabled={!isDirty || saving}>
          {saving ? 'Saving' : 'Save profile'}
        </Button>
      </div>}
    </form>
  </Card>
}
