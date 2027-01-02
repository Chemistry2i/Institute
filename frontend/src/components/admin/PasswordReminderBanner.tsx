import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { KeyRound, X } from 'lucide-react'
import type { ApiCurrentUser } from '../../admissions-api'
import { Button } from '../shared/ui'

const DISMISS_KEY = 'tims-pw-reminder-dismissed'

export function PasswordReminderBanner({ user }: { user: ApiCurrentUser | null }) {
  const navigate = useNavigate()
  const [dismissed, setDismissed] = useState(false)

  useEffect(() => {
    try {
      setDismissed(sessionStorage.getItem(DISMISS_KEY) === '1')
    } catch {
      setDismissed(false)
    }
  }, [])

  if (!user || dismissed) return null
  const urgent = Boolean(user.mustChangePassword)
  const soon = Boolean(user.passwordExpiringSoon)
  if (!urgent && !soon) return null

  const days = user.passwordDaysRemaining
  const message = urgent
    ? 'Please update your password to keep your account protected.'
    : typeof days === 'number'
      ? `Your password is due for a routine update in ${days} day${days === 1 ? '' : 's'}.`
      : 'Your password is due for a routine update soon.'

  const dismiss = () => {
    setDismissed(true)
    try {
      sessionStorage.setItem(DISMISS_KEY, '1')
    } catch {
      // Ignore storage errors in private browsing mode.
    }
  }

  return (
    <div
      role="status"
      aria-live="polite"
      style={{
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        gap: 12,
        padding: '10px 16px',
        margin: '0 0 12px',
        borderRadius: 8,
        border: `1px solid ${urgent ? '#f59e0b' : 'var(--border)'}`,
        background: urgent ? '#fffbeb' : 'var(--surface, #f8fafc)',
        color: urgent ? '#92400e' : 'var(--ink, #1e293b)',
        fontSize: 13.5,
        flexWrap: 'wrap',
      }}
    >
      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
        <KeyRound size={16} aria-hidden="true" />
        <span>{message}</span>
      </div>
      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
        <Button type="button" size="sm" variant="outline" onClick={() => navigate('/profile')}>
          Update password
        </Button>
        <button
          type="button"
          aria-label="Dismiss password reminder"
          onClick={dismiss}
          style={{
            background: 'transparent',
            border: 'none',
            color: 'inherit',
            cursor: 'pointer',
            padding: 4,
            display: 'inline-flex',
            alignItems: 'center',
          }}
        >
          <X size={16} />
        </button>
      </div>
    </div>
  )
}
