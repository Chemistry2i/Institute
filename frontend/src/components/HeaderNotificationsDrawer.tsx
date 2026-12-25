import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Bell, ExternalLink, RefreshCw } from 'lucide-react'
import { admissionsApi } from '../admissions-api'
import { Badge, Button, EmptyNotice, Skeleton } from './ui'
import { ModalShell } from './ModuleWorkspace'

type InboxItem = {
  id: string
  subject?: string
  title?: string
  body?: string
  message?: string
  read?: boolean
  createdAt?: string
}

export function HeaderNotificationsDrawer({ onClose }: { onClose: () => void }) {
  const navigate = useNavigate()
  const [items, setItems] = useState<InboxItem[]>([])
  const [loading, setLoading] = useState(true)

  const load = () => {
    setLoading(true)
    void admissionsApi
      .notificationInbox()
      .then((rows) => setItems(Array.isArray(rows) ? rows : []))
      .catch(() => setItems([]))
      .finally(() => setLoading(false))
  }

  useEffect(() => {
    load()
  }, [])

  return (
    <ModalShell
      variant="drawer"
      className="staff-details-drawer"
      title="Notifications"
      description="Recent alerts, approvals, and system updates."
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
          items.slice(0, 20).map((item) => (
            <div
              key={item.id}
              style={{
                padding: '10px 12px',
                borderRadius: 8,
                border: '1px solid var(--border)',
                display: 'flex',
                flexDirection: 'column',
                gap: 4,
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                <strong style={{ fontSize: 13 }}>{item.subject ?? item.title ?? 'Notification'}</strong>
                {item.read === false && <Badge tone="info">New</Badge>}
              </div>
              {(item.body ?? item.message) && (
                <p style={{ margin: 0, fontSize: 12.5, color: 'var(--text-muted, #64748b)' }}>
                  {item.body ?? item.message}
                </p>
              )}
              {item.createdAt && (
                <small style={{ color: 'var(--text-muted, #64748b)' }}>
                  {new Date(item.createdAt).toLocaleString()}
                </small>
              )}
            </div>
          ))
        )}
      </div>
    </ModalShell>
  )
}
