import { useEffect, useState, type FormEvent } from 'react'
import { Save, ShieldCheck } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi } from '../../admissions-api'
import { Button, Card, Skeleton } from '../shared/ui'

type Policy = {
  rotationEnabled: boolean
  privilegedMaxAgeDays: number
  warnDaysBeforeExpiry: number
  maxFailedAttempts: number
  lockoutMinutes: number
}

export function PasswordPolicySettingsCard() {
  const [policy, setPolicy] = useState<Policy | null>(null)
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    let active = true
    setLoading(true)
    void admissionsApi
      .getPasswordPolicy()
      .then((data) => {
        if (active) setPolicy(data)
      })
      .catch(() => {
        if (active) setPolicy(null)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => { active = false }
  }, [])

  const save = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!policy || saving) return
    setSaving(true)
    try {
      const updated = await admissionsApi.updatePasswordPolicy(policy)
      setPolicy(updated)
      toast.success('Password policy updated.')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not update password policy.')
    } finally {
      setSaving(false)
    }
  }

  return (
    <Card className="live-table-card" style={{ padding: 20 }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4 }}>
        <ShieldCheck size={18} />
        <h3 style={{ margin: 0 }}>Password &amp; lockout policy</h3>
      </div>
      <p style={{ margin: '0 0 16px', fontSize: 13, color: 'var(--text-muted, #64748b)' }}>
        Password expiry reminders apply only to privileged staff roles. Students and alumni stay exempt unless flagged manually.
      </p>
      {loading ? (
        <Skeleton className="skeleton-profile-line" />
      ) : !policy ? (
        <p style={{ margin: 0, fontSize: 13, color: 'var(--text-muted, #64748b)' }}>
          Policy settings could not be loaded. Ensure you have administrator access.
        </p>
      ) : (
        <form className="modal-form-grid" onSubmit={(e) => void save(e)}>
          <label className="settings-inline-toggle modal-form-wide">
            <input
              type="checkbox"
              checked={policy.rotationEnabled}
              onChange={(e) => setPolicy({ ...policy, rotationEnabled: e.target.checked })}
            />
            Enable password expiry reminders for privileged roles
          </label>
          <label>
            Max password age (days)
            <input
              type="number"
              min={7}
              max={365}
              value={policy.privilegedMaxAgeDays}
              onChange={(e) => setPolicy({ ...policy, privilegedMaxAgeDays: Number(e.target.value) })}
              required
            />
          </label>
          <label>
            Warn before expiry (days)
            <input
              type="number"
              min={1}
              max={60}
              value={policy.warnDaysBeforeExpiry}
              onChange={(e) => setPolicy({ ...policy, warnDaysBeforeExpiry: Number(e.target.value) })}
              required
            />
          </label>
          <label>
            Failed login attempts before lockout
            <input
              type="number"
              min={3}
              max={20}
              value={policy.maxFailedAttempts}
              onChange={(e) => setPolicy({ ...policy, maxFailedAttempts: Number(e.target.value) })}
              required
            />
          </label>
          <label>
            Lockout duration (minutes)
            <input
              type="number"
              min={1}
              max={1440}
              value={policy.lockoutMinutes}
              onChange={(e) => setPolicy({ ...policy, lockoutMinutes: Number(e.target.value) })}
              required
            />
          </label>
          <div className="modal-form-wide">
            <Button type="submit" loading={saving}>
              <Save size={14} /> Save policy
            </Button>
          </div>
        </form>
      )}
    </Card>
  )
}
