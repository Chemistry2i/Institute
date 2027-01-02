import { useEffect, useState, type FormEvent } from 'react'
import {
  CheckCircle2,
  Circle,
  Copy,
  Eye,
  EyeOff,
  KeyRound,
  LogOut,
  Moon,
  RefreshCw,
  ShieldCheck,
  Sun,
  UserRound,
} from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiCurrentUser, type MfaStatus } from '../../admissions-api'
import { useAppContext } from '../../app-context'
import { maskDatabaseId } from '../../lib/formatters'
import { roles } from '../../data'
import { confirmAction } from '../../lib/alerts'
import { Badge, Button, Card, Skeleton } from '../shared/ui'

type ProfileTab = 'overview' | 'security' | 'password' | 'preferences'
type SessionRow = { id: string; issuedAt: string; expiresAt: string; revokedAt: string | null; active: boolean }

function formatRoleLabel(roleName: string) {
  return roleName
    .split(/[_\s]+/)
    .filter(Boolean)
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1).toLowerCase())
    .join(' ')
}

export function UserProfilePage({ user, error }: { user: ApiCurrentUser | null; error: string }) {
  const { role, setRole, mode, setMode } = useAppContext()
  const [tab, setTab] = useState<ProfileTab>('overview')
  const [mfa, setMfa] = useState<MfaStatus | null>(null)
  const [mfaLoading, setMfaLoading] = useState(false)
  const [sessions, setSessions] = useState<SessionRow[]>([])
  const [sessionsLoading, setSessionsLoading] = useState(false)
  const [revokingId, setRevokingId] = useState<string | null>(null)
  const [revokingAll, setRevokingAll] = useState(false)

  // Password change state
  const [currentPassword, setCurrentPassword] = useState('')
  const [newPassword, setNewPassword] = useState('')
  const [confirmPassword, setConfirmPassword] = useState('')
  const [showPasswords, setShowPasswords] = useState(false)
  const [savingPassword, setSavingPassword] = useState(false)
  const [savingTheme, setSavingTheme] = useState(false)

  useEffect(() => {
    if (!user) return
    let active = true
    setMfaLoading(true)
    void admissionsApi
      .mfaStatus()
      .then((status) => {
        if (active) setMfa(status)
      })
      .catch(() => {
        if (active) setMfa(null)
      })
      .finally(() => {
        if (active) setMfaLoading(false)
      })
    return () => { active = false }
  }, [user?.id])

  const loadSessions = () => {
    if (!user) return
    setSessionsLoading(true)
    void admissionsApi
      .mySessions()
      .then((rows) => setSessions(rows))
      .catch(() => setSessions([]))
      .finally(() => setSessionsLoading(false))
  }

  useEffect(() => {
    if (tab === 'security' && user) loadSessions()
  }, [tab, user?.id])

  const revokeSession = async (sessionId: string) => {
    setRevokingId(sessionId)
    try {
      await admissionsApi.revokeMySession(sessionId)
      toast.success('Session revoked.')
      loadSessions()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not revoke session.')
    } finally {
      setRevokingId(null)
    }
  }

  const revokeAll = async () => {
    const ok = await confirmAction({
      title: 'Sign out of all active sessions?',
      text: 'This will revoke every active session on your account, including this device.',
      confirmText: 'Revoke all sessions',
      tone: 'danger',
    })
    if (!ok) return
    setRevokingAll(true)
    try {
      const res = await admissionsApi.revokeAllMySessions()
      toast.success(res.message)
      loadSessions()
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not revoke sessions.')
    } finally {
      setRevokingAll(false)
    }
  }

  if (!user) {
    return (
      <Card className="profile-page-card" aria-busy={!error}>
        {error ? (
          <div role="alert">
            <h2>Profile unavailable</h2>
            <p>{error}</p>
          </div>
        ) : (
          <div className="profile-page-skeleton" role="status" aria-label="Loading your profile">
            <Skeleton className="skeleton-profile-avatar" />
            <div>
              <Skeleton className="skeleton-profile-heading" />
              <Skeleton className="skeleton-profile-line" />
            </div>
          </div>
        )}
      </Card>
    )
  }

  const initials = `${user.firstName[0] ?? ''}${user.lastName[0] ?? ''}`.toUpperCase() || 'U'
  const switchableRoles = roles.filter((item) =>
    user.roles.includes(item.name.toUpperCase().replace(/[ /]+/g, '_')),
  )

  const checks = [
    { label: 'At least 12 characters', ok: newPassword.length >= 12 },
    { label: 'One uppercase letter (A–Z)', ok: /[A-Z]/.test(newPassword) },
    { label: 'One lowercase letter (a–z)', ok: /[a-z]/.test(newPassword) },
    { label: 'One number (0–9)', ok: /\d/.test(newPassword) },
    { label: 'One special character (!@#$…)', ok: /[^A-Za-z0-9\s]/.test(newPassword) },
    { label: 'Matches confirmation', ok: newPassword.length > 0 && newPassword === confirmPassword },
  ]
  const passwordValid = checks.every((c) => c.ok) && currentPassword.length > 0

  const copyText = async (value: string, label: string) => {
    try {
      await navigator.clipboard.writeText(value)
      toast.success(`${label} copied.`)
    } catch {
      toast.error(`Could not copy ${label.toLowerCase()}.`)
    }
  }

  const handleChangePassword = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!passwordValid || savingPassword) return
    setSavingPassword(true)
    try {
      const response = await admissionsApi.changeMyPassword(currentPassword, newPassword)
      toast.success(response.message || 'Password updated.')
      setCurrentPassword('')
      setNewPassword('')
      setConfirmPassword('')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not update your password.')
    } finally {
      setSavingPassword(false)
    }
  }

  const changeTheme = async (next: 'light' | 'dark') => {
    setMode(next)
    setSavingTheme(true)
    try {
      await admissionsApi.updateAccountPreferences({ themeMode: next })
      toast.success(`Switched to ${next} mode.`)
    } catch {
      toast.error('Theme changed locally, but could not be saved to your account.')
    } finally {
      setSavingTheme(false)
    }
  }

  return (
    <div className="module-workspace" style={{ maxWidth: 920 }}>
      <Card style={{ padding: '22px 24px', display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 16, flexWrap: 'wrap' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
          <span className="profile-page-avatar" style={{ flexShrink: 0 }}>{initials}</span>
          <div>
            <h2 style={{ margin: 0, fontSize: 20 }}>{user.firstName} {user.lastName}</h2>
            <p style={{ margin: '3px 0 6px', fontSize: 13.5, color: 'var(--text-muted, #64748b)' }}>{user.email}</p>
            <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
              {user.roles.map((r) => (
                <Badge key={r} tone={role && r === role.toUpperCase().replace(/[ /]+/g, '_') ? 'success' : 'neutral'}>
                  {formatRoleLabel(r)}
                </Badge>
              ))}
            </div>
          </div>
        </div>
        {mfa && (
          <Badge tone={mfa.emailMfaEnabled || mfa.totpMfaEnabled ? 'success' : 'warning'}>
            <ShieldCheck size={13} style={{ marginRight: 4, verticalAlign: 'middle' }} />
            {mfa.emailMfaEnabled || mfa.totpMfaEnabled ? 'Two-step verification on' : 'Two-step verification off'}
          </Badge>
        )}
      </Card>

      <div role="tablist" aria-label="Profile sections" style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        {([
          ['overview', 'Account & Roles', UserRound],
          ['security', 'Sign-in Security', ShieldCheck],
          ['password', 'Change Password', KeyRound],
          ['preferences', 'Preferences', mode === 'dark' ? Moon : Sun],
        ] as const).map(([key, label, Icon]) => (
          <Button
            key={key}
            type="button"
            size="sm"
            role="tab"
            aria-selected={tab === key}
            variant={tab === key ? 'primary' : 'outline'}
            onClick={() => setTab(key)}
          >
            <Icon size={14} /> {label}
          </Button>
        ))}
      </div>

      {tab === 'overview' && (
        <Card className="live-table-card" style={{ padding: 20 }}>
          <h3 style={{ margin: '0 0 14px' }}>Account details</h3>
          <dl className="profile-page-details" style={{ margin: 0 }}>
            <div>
              <dt>Full name</dt>
              <dd>{user.firstName} {user.lastName}</dd>
            </div>
            <div>
              <dt>Email address</dt>
              <dd style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                {user.email}
                <Button type="button" size="sm" variant="ghost" onClick={() => void copyText(user.email, 'Email')}>
                  <Copy size={13} />
                </Button>
              </dd>
            </div>
            <div>
              <dt>Account ID</dt>
              <dd style={{ display: 'flex', alignItems: 'center', gap: 8, fontFamily: 'monospace', fontSize: 13 }}>
                {maskDatabaseId(user.id)}
                <Button type="button" size="sm" variant="ghost" onClick={() => void copyText(user.id, 'Account ID')}>
                  <Copy size={13} />
                </Button>
              </dd>
            </div>
            <div>
              <dt>Institution ID</dt>
              <dd style={{ fontFamily: 'monospace', fontSize: 13 }}>{maskDatabaseId(user.institutionId ?? 'Not assigned')}</dd>
            </div>
          </dl>

          {switchableRoles.length > 1 && (
            <div style={{ marginTop: 20, paddingTop: 16, borderTop: '1px solid var(--border)' }}>
              <h4 style={{ margin: '0 0 6px', fontSize: 14 }}>Active role view</h4>
              <p style={{ margin: '0 0 10px', fontSize: 12.5, color: 'var(--text-muted, #64748b)' }}>
                Switch between your assigned roles without signing out.
              </p>
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                {switchableRoles.map((candidate) => (
                  <Button
                    key={candidate.name}
                    type="button"
                    size="sm"
                    variant={role === candidate.name ? 'primary' : 'outline'}
                    onClick={() => {
                      setRole(candidate.name)
                      toast.success(`Switched active role to ${candidate.name}.`)
                    }}
                  >
                    {role === candidate.name ? '✓ ' : ''}{candidate.name}
                  </Button>
                ))}
              </div>
            </div>
          )}
        </Card>
      )}

      {tab === 'security' && (
        <Card className="live-table-card" style={{ padding: 20, display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div>
            <h3 style={{ margin: 0 }}>Two-step verification</h3>
            <p style={{ margin: '4px 0 0', fontSize: 13, color: 'var(--text-muted, #64748b)' }}>
              Adding a second sign-in step helps keep your account protected even if your password is compromised.
            </p>
          </div>
          {mfaLoading ? <Skeleton className="skeleton-profile-line" /> : mfa ? (
            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 12 }}>
              <Card style={{ padding: 14 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                  <strong>Email verification</strong>
                  <Badge tone={mfa.emailVerified ? 'success' : 'warning'}>{mfa.emailVerified ? 'Verified' : 'Pending'}</Badge>
                </div>
                <small style={{ color: 'var(--text-muted, #64748b)' }}>
                  Email sign-in codes: {mfa.emailMfaEnabled ? 'Enabled' : 'Disabled'}
                </small>
              </Card>
              <Card style={{ padding: 14 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                  <strong>Authenticator app</strong>
                  <Badge tone={mfa.totpMfaEnabled ? 'success' : 'neutral'}>{mfa.totpMfaEnabled ? 'Enabled' : 'Off'}</Badge>
                </div>
                <small style={{ color: 'var(--text-muted, #64748b)' }}>
                  Use an authenticator app for 6-digit codes.
                </small>
              </Card>
            </div>
          ) : (
            <p style={{ margin: 0, fontSize: 13, color: 'var(--text-muted, #64748b)' }}>
              Security status could not be loaded right now. Try refreshing the page.
            </p>
          )}

          <div style={{ marginTop: 8, paddingTop: 16, borderTop: '1px solid var(--border)', display: 'flex', flexDirection: 'column', gap: 12 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
              <div>
                <h4 style={{ margin: 0, fontSize: 15 }}>Active sessions</h4>
                <small style={{ color: 'var(--text-muted, #64748b)' }}>Review recent sign-ins and revoke any session you don’t recognize.</small>
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <Button type="button" size="sm" variant="outline" onClick={loadSessions} disabled={sessionsLoading}>
                  <RefreshCw size={13} /> Refresh
                </Button>
                {sessions.some((s) => s.active) && (
                  <Button type="button" size="sm" variant="outline" loading={revokingAll} onClick={() => void revokeAll()}>
                    <LogOut size={13} /> Sign out everywhere
                  </Button>
                )}
              </div>
            </div>

            {sessionsLoading ? <Skeleton className="skeleton-profile-line" /> : sessions.length === 0 ? (
              <p style={{ margin: 0, fontSize: 13, color: 'var(--text-muted, #64748b)' }}>No session history found.</p>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                {sessions.slice(0, 10).map((s) => (
                  <div key={s.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, padding: '10px 12px', borderRadius: 8, border: '1px solid var(--border)', flexWrap: 'wrap' }}>
                    <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <Badge tone={s.active ? 'success' : 'neutral'}>{s.active ? 'Active' : s.revokedAt ? 'Revoked' : 'Expired'}</Badge>
                        <small style={{ fontFamily: 'monospace', color: 'var(--text-muted, #64748b)' }}>{maskDatabaseId(s.id)}</small>
                      </div>
                      <small style={{ color: 'var(--text-muted, #64748b)' }}>
                        Signed in {new Date(s.issuedAt).toLocaleString()} · Expires {new Date(s.expiresAt).toLocaleString()}
                      </small>
                    </div>
                    {s.active && (
                      <Button type="button" size="sm" variant="ghost" loading={revokingId === s.id} onClick={() => void revokeSession(s.id)}>
                        Revoke
                      </Button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        </Card>
      )}

      {tab === 'password' && (
        <Card className="live-table-card" style={{ padding: 20 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14, flexWrap: 'wrap', gap: 8 }}>
            <div>
              <h3 style={{ margin: 0 }}>Change password</h3>
              <p style={{ margin: '4px 0 0', fontSize: 13, color: 'var(--text-muted, #64748b)' }}>
                Choose a strong password you have not used before.
              </p>
            </div>
            <Button type="button" size="sm" variant="ghost" onClick={() => setShowPasswords((v) => !v)}>
              {showPasswords ? <><EyeOff size={14} /> Hide</> : <><Eye size={14} /> Show</>}
            </Button>
          </div>

          <form className="modal-form-grid" onSubmit={(e) => void handleChangePassword(e)}>
            <label className="modal-form-wide">
              Current password
              <input
                type={showPasswords ? 'text' : 'password'}
                autoComplete="current-password"
                value={currentPassword}
                onChange={(e) => setCurrentPassword(e.target.value)}
                required
                disabled={savingPassword}
              />
            </label>
            <label>
              New password
              <input
                type={showPasswords ? 'text' : 'password'}
                autoComplete="new-password"
                value={newPassword}
                onChange={(e) => setNewPassword(e.target.value)}
                required
                minLength={12}
                maxLength={128}
                disabled={savingPassword}
              />
            </label>
            <label>
              Confirm new password
              <input
                type={showPasswords ? 'text' : 'password'}
                autoComplete="new-password"
                value={confirmPassword}
                onChange={(e) => setConfirmPassword(e.target.value)}
                required
                minLength={12}
                maxLength={128}
                disabled={savingPassword}
              />
            </label>

            <div className="modal-form-wide" style={{ padding: 12, borderRadius: 8, border: '1px solid var(--border)', display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(210px, 1fr))', gap: 6 }}>
              {checks.map((check) => (
                <div key={check.label} style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12.5, color: check.ok ? 'var(--success, #15803d)' : 'var(--text-muted, #64748b)' }}>
                  {check.ok ? <CheckCircle2 size={14} /> : <Circle size={14} />}
                  <span>{check.label}</span>
                </div>
              ))}
            </div>

            <div className="modal-form-wide">
              <Button type="submit" loading={savingPassword} disabled={!passwordValid || savingPassword}>
                <KeyRound size={14} /> Update password
              </Button>
            </div>
          </form>
        </Card>
      )}

      {tab === 'preferences' && (
        <Card className="live-table-card" style={{ padding: 20, display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div>
            <h3 style={{ margin: 0 }}>Appearance</h3>
            <p style={{ margin: '4px 0 0', fontSize: 13, color: 'var(--text-muted, #64748b)' }}>
              Pick the display theme that works best for you.
            </p>
          </div>
          <div style={{ display: 'flex', gap: 10, flexWrap: 'wrap' }}>
            <Button type="button" variant={mode === 'light' ? 'primary' : 'outline'} disabled={savingTheme} onClick={() => void changeTheme('light')}>
              <Sun size={15} /> Light mode
            </Button>
            <Button type="button" variant={mode === 'dark' ? 'primary' : 'outline'} disabled={savingTheme} onClick={() => void changeTheme('dark')}>
              <Moon size={15} /> Dark mode
            </Button>
          </div>
        </Card>
      )}
    </div>
  )
}
