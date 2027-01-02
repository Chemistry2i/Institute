import { FileEdit, Trash2 } from 'lucide-react'
import { Button, Card } from '../../shared/ui'

export const APPLICANT_DRAFT_STORAGE_KEY = 'tims-applicant-draft-v1'

export type SavedApplicantDraft = {
  savedAt: string
  intake?: string
  programmeName?: string
  step?: number
  payload: Record<string, unknown>
}

export function loadSavedApplicantDraft(): SavedApplicantDraft | null {
  try {
    const raw = localStorage.getItem(APPLICANT_DRAFT_STORAGE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as SavedApplicantDraft
    if (!parsed || typeof parsed !== 'object' || !parsed.savedAt) return null
    return parsed
  } catch {
    return null
  }
}

export function clearSavedApplicantDraft() {
  try {
    localStorage.removeItem(APPLICANT_DRAFT_STORAGE_KEY)
  } catch {
    // Ignore storage quota or privacy-mode errors.
  }
}

export function ApplicantDraftBanner({
  draft,
  onResume,
  onDiscard,
}: {
  draft: SavedApplicantDraft
  onResume: () => void
  onDiscard: () => void
}) {
  return (
    <Card
      role="region"
      aria-label="Saved application draft"
      style={{
        display: 'flex',
        justifyContent: 'space-between',
        alignItems: 'center',
        gap: 12,
        flexWrap: 'wrap',
        padding: '12px 16px',
        borderLeft: '4px solid var(--primary, #1d4ed8)',
      }}
    >
      <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
        <FileEdit size={18} style={{ color: 'var(--primary, #1d4ed8)', flexShrink: 0 }} />
        <div>
          <strong style={{ fontSize: 13.5 }}>You have an unfinished application draft</strong>
          <div style={{ fontSize: 12, color: 'var(--text-muted, #64748b)' }}>
            {[
              draft.programmeName,
              draft.intake,
              `Saved ${new Date(draft.savedAt).toLocaleString()}`,
            ].filter(Boolean).join(' · ')}
          </div>
        </div>
      </div>
      <div style={{ display: 'flex', gap: 8 }}>
        <Button type="button" size="sm" onClick={onResume}>Resume draft</Button>
        <Button type="button" size="sm" variant="ghost" onClick={onDiscard}>
          <Trash2 size={14} /> Discard
        </Button>
      </div>
    </Card>
  )
}
