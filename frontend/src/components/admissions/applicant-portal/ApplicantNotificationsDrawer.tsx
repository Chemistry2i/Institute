import { Bell, ExternalLink } from 'lucide-react'
import type { ApiApplication } from '../../../admissions-api'
import { Badge, Button, EmptyNotice } from '../../shared/ui'
import { ModalShell } from '../../shared/ModuleWorkspace'

export function ApplicantNotificationsDrawer({
  applications,
  stageLabels,
  onClose,
  onOpenApplication,
}: {
  applications: ApiApplication[]
  stageLabels: Record<string, string>
  onClose: () => void
  onOpenApplication: (reference: string) => void
}) {
  const feed = applications
    .flatMap((application) =>
      application.history.map((entry, index) => ({
        id: `${application.id}-${entry.occurredAt}-${index}`,
        reference: application.reference,
        programme: application.programmeChoices[0]?.name ?? application.intake,
        stage: entry.stage,
        message: entry.message,
        occurredAt: entry.occurredAt,
      })),
    )
    .sort((a, b) => new Date(b.occurredAt).getTime() - new Date(a.occurredAt).getTime())
    .slice(0, 40)

  return (
    <ModalShell
      variant="drawer"
      className="staff-details-drawer"
      title="Application updates"
      description="Recent notifications, payment confirmations, screening updates, and offer alerts."
      icon={<Bell size={20} />}
      onClose={onClose}
      footer={<Button type="button" variant="ghost" onClick={onClose}>Close</Button>}
    >
      {feed.length === 0 ? (
        <EmptyNotice>You have no application updates yet.</EmptyNotice>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {feed.map((item) => (
            <div
              key={item.id}
              style={{
                display: 'flex',
                flexDirection: 'column',
                gap: 6,
                padding: '12px 14px',
                borderRadius: 10,
                border: '1px solid var(--border)',
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                  <strong style={{ fontSize: 12.5 }}>{item.reference}</strong>
                  <Badge tone="neutral">{stageLabels[item.stage] ?? item.stage.replace(/_/g, ' ')}</Badge>
                </div>
                <small style={{ color: 'var(--text-muted, #64748b)' }}>{new Date(item.occurredAt).toLocaleString()}</small>
              </div>
              <p style={{ margin: 0, fontSize: 13 }}>{item.message}</p>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <small style={{ color: 'var(--text-muted, #64748b)' }}>{item.programme}</small>
                <Button type="button" size="sm" variant="ghost" onClick={() => { onClose(); onOpenApplication(item.reference) }}>
                  Open <ExternalLink size={12} />
                </Button>
              </div>
            </div>
          ))}
        </div>
      )}
    </ModalShell>
  )
}
