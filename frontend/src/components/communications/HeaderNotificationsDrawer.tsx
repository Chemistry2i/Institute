import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Bell, Check, ExternalLink, RefreshCw } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiNotification } from '../../admissions-api'
import { Badge, Button, EmptyNotice, Skeleton } from '../shared/ui'
import { ModalShell } from '../shared/ModuleWorkspace'

export function HeaderNotificationsDrawer({
  onClose,
  onCountChanged,
}: {
  onClose: () => void
  onCountChanged?: (unread: number) => void
}) {
  const navigate = useNavigate()
  const [items, setItems] = useState<ApiNotification[]>([])
  const [loading, setLoading] = useState(true)
  const [markingId, setMarkingId] = useState<string | null>(null)

  const syncUnread = (rows: ApiNotification[]) => {
    onCountChanged?.(rows.filter((r) => !r.readAt).length)
  }

  const load = () => {
    setLoading(true)
    void admissionsApi
      .myNotifications()
      .then((rows) => {
        const list = Array.isArray(rows) ? rows : []
        setItems(list)
        syncUnread(list)
      })
      .catch(() => setItems([]))
      .finally(() => setLoading(false))
  }

  useEffect(() => {
    load()
  }, [])

  const markRead = async (id: string) => {
    setMarkingId(id)
    try {
      const updated = await admissionsApi.setNotificationRead(id, true)
      setItems((prev) => {
        const next = prev.map((row) => (row.id === id ? updated : row))
        syncUnread(next)
        return next
      })
    } catch (err) {
      toast.error(err instanceof Error ? err.message : 'Could not mark notification as read.')
    } finally {
      setMarkingId(null)
    }
  }

  const unreadCount = items.filter((r) => !r.readAt).length

  return (
    <ModalShell
      variant="drawer"
      className="staff-details-drawer"
      title="Notifications"
      description={unreadCount > 0 ? `${unreadCount} unread notification${unreadCount === 1 ? '' : 's'}.` : 'All caught up.'}
      icon={<Bell size={20} />}
      onClose={onClose}
      footer={
        <>
          <Button type="button" variant="ghost" onClick={onClose}>Close</Button>
          <Button type="button" onClick={() => { onClose(); navigate('/notifications/inbox') }}>
            <ExternalLink size={14} /> Open full inbox
          </Button>
        </>
      }
    >
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        <div style={{ display: 'flex', justifyContent: 'flex-end' }}>
          <Button type="button" size="sm" variant="outline" onClick={load} disabled={loading}>
            <RefreshCw size={13} /> Refresh
          </Button>
        </div>
        {loading ? (
          <Skeleton className="skeleton-profile-line" />
        ) : items.length === 0 ? (
          <EmptyNotice>You’re all caught up — no notifications right now.</EmptyNotice>
        ) : (
          items.slice(0, 20).map((item) => {
            const isUnread = !item.readAt
            return (
              <div
                key={item.id}
                style={{
                  padding: '10px 12px',
                  borderRadius: 8,
                  border: '1px solid var(--border)',
                  background: isUnread ? 'var(--surface-muted, #f8fafc)' : 'transparent',
                  display: 'flex',
                  flexDirection: 'column',
                  gap: 4,
                }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                  <strong style={{ fontSize: 13 }}>{item.subject}</strong>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                    {isUnread && <Badge tone="info">New</Badge>}
                    {isUnread && (
                      <Button
                        type="button"
                        size="sm"
                        variant="ghost"
                        loading={markingId === item.id}
                        aria-label="Mark as read"
                        onClick={() => void markRead(item.id)}
                      >
                        <Check size={13} />
                      </Button>
                    )}
                  </div>
                </div>
                {item.body && (
                  <p style={{ margin: 0, fontSize: 12.5, color: 'var(--text-muted, #64748b)' }}>
                    {item.body}
                  </p>
                )}
                <small style={{ color: 'var(--text-muted, #64748b)' }}>
                  {item.category} · {new Date(item.createdAt).toLocaleString()}
                </small>
              </div>
            )
          })
        )}
      </div>
    </ModalShell>
  )
}
