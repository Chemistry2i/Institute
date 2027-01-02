import { useEffect, useState } from 'react'
import { Bell, Check, Mail, MessageSquare, RefreshCw } from 'lucide-react'
import toast from 'react-hot-toast'
import { admissionsApi, type ApiNotification } from '../../admissions-api'
import { Badge, Button, Card, EmptyState, Skeleton } from '../shared/ui'

function formatTime(value: string) {
  return new Date(value).toLocaleString()
}

export function NotificationInboxPage() {
  const [notifications, setNotifications] = useState<ApiNotification[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [reloadKey, setReloadKey] = useState(0)
  const [busyId, setBusyId] = useState('')

  useEffect(() => {
    let active = true
    setLoading(true)
    setError('')
    void admissionsApi.myNotifications()
      .then((items) => { if (active) setNotifications(items) })
      .catch((failure: unknown) => {
        if (active) setError(failure instanceof Error ? failure.message : 'Your notification inbox could not be loaded.')
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [reloadKey])

  const markRead = async (item: ApiNotification) => {
    setBusyId(item.id)
    try {
      const updated = await admissionsApi.setNotificationRead(item.id, !item.readAt)
      setNotifications((current) => current.map((row) => row.id === item.id ? updated : row))
    } catch (failure) {
      toast.error(failure instanceof Error ? failure.message : 'Notification status could not be updated.')
    } finally {
      setBusyId('')
    }
  }

  if (loading) {
    return <Card className="settings-card" role="status" aria-label="Loading notifications">
      <Skeleton className="skeleton-profile-heading" />
      <Skeleton className="skeleton-profile-line" />
      <Skeleton className="skeleton-profile-line" />
    </Card>
  }

  if (error) {
    return <Card className="permission-empty" role="alert">
      <div className="permission-empty-icon"><Bell size={24} /></div>
      <h2>Inbox unavailable</h2>
      <p>{error}</p>
      <Button type="button" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>Retry</Button>
    </Card>
  }

  const unreadCount = notifications.filter((notification) => !notification.readAt).length
  return <Card className="module-table-card">
    <div className="card-header notification-inbox-header">
      <div><h2>My notifications</h2>
        <p>{unreadCount} unread · Only notifications addressed to your account are shown.</p>
      </div>
      <Button type="button" size="sm" variant="outline" onClick={() => setReloadKey((key) => key + 1)}>
        <RefreshCw size={14} /> Refresh
      </Button>
    </div>
    {notifications.length ? <div className="notification-inbox-list">
      {notifications.map((notification) => <article className={`notification-inbox-item ${notification.readAt ? '' : 'notification-inbox-unread'}`} key={notification.id}>
        <div className="notification-inbox-icon" aria-hidden="true"><Bell size={17} /></div>
        <div className="notification-inbox-copy">
          <div className="notification-inbox-title"><strong>{notification.subject}</strong>
            {!notification.readAt && <Badge tone="warning">Unread</Badge>}
          </div>
          <p>{notification.body}</p>
          <div className="notification-inbox-meta">
            <span>{notification.category.replace(/_/g, ' ')}</span>
            <span>{formatTime(notification.createdAt)}</span>
            {notification.deliveries.map((delivery) => <span key={delivery.id}>
              {delivery.channel === 'EMAIL' ? <Mail size={12} /> : <MessageSquare size={12} />}
              {delivery.channel.toLowerCase()} · {delivery.status.toLowerCase()}
            </span>)}
          </div>
        </div>
        <Button type="button" size="sm" variant="outline" disabled={busyId === notification.id}
          onClick={() => void markRead(notification)}>
          {notification.readAt ? <><RefreshCw size={13} /> Mark unread</> : <><Check size={13} /> Mark read</>}
        </Button>
      </article>)}
    </div> : <EmptyState title="Your inbox is empty" description="Institutional in-app notices addressed to your account will appear here." />}
  </Card>
}
