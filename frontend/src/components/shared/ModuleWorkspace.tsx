import { createContext, useContext, useEffect, useId, useRef, useState, type ReactNode } from 'react'
import { ArrowLeft, ChevronLeft, ClipboardList, Maximize2, Minimize2, X } from 'lucide-react'
import { motion } from 'framer-motion'

// Shared modal shell + accessibility hook used across workspaces.
// The former browser-local preview ModuleWorkspace component was removed:
// all routed workspaces are server-backed (see LiveOperationalModule).

export type ModalImportProgress = {
  percentage: number
  label: string
  detail?: string
  fileName?: string
}

const ModalImportProgressContext = createContext<((progress: ModalImportProgress | null) => void) | null>(null)

export function useModalImportProgress(progress: ModalImportProgress | null) {
  const reportProgress = useContext(ModalImportProgressContext)
  useEffect(() => {
    reportProgress?.(progress)
  }, [reportProgress, progress])
}

export function ModalShell({ title, description, children, onClose, footer, className = '', icon, eyebrow = 'TIMS workspace', variant = 'modal' }: { title: string; description: string; children: ReactNode; onClose: () => void; footer: ReactNode; className?: string; icon?: ReactNode; eyebrow?: string; variant?: 'modal' | 'drawer' }) {
  const dialogRef = useRef<HTMLDivElement>(null)
  const restoreButtonRef = useRef<HTMLButtonElement>(null)
  const titleId = useId()
  const descriptionId = useId()
  const [importProgress, setImportProgress] = useState<ModalImportProgress | null>(null)
  const [minimized, setMinimized] = useState(false)
  const hasImportProgress = Boolean(importProgress)
  useModalAccessibility(dialogRef, onClose, !minimized)
  useEffect(() => {
    if (minimized && hasImportProgress) restoreButtonRef.current?.focus()
    else if (minimized) setMinimized(false)
  }, [hasImportProgress, minimized])
  const isDrawer = variant === 'drawer'
  const progressPercentage = Math.max(0, Math.min(100, Math.round(importProgress?.percentage ?? 0)))
  return <ModalImportProgressContext.Provider value={setImportProgress}>
    <motion.div
      className={`modal-backdrop${isDrawer ? ' drawer-backdrop' : ''}`}
      role="presentation"
      aria-hidden={minimized}
      style={minimized ? { display: 'none' } : undefined}
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      transition={{ duration: 0.16 }}
      onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}
    >
      <motion.div
        ref={dialogRef}
        tabIndex={-1}
        className={`${isDrawer ? 'workflow-drawer' : 'workflow-modal'} ${className}`.trim()}
        role="dialog"
        aria-modal={!minimized}
        aria-labelledby={titleId}
        aria-describedby={descriptionId}
        initial={isDrawer ? { opacity: 0, x: 40 } : { opacity: 0, y: 12, scale: 0.98 }}
        animate={isDrawer ? { opacity: 1, x: 0 } : { opacity: 1, y: 0, scale: 1 }}
        exit={isDrawer ? { opacity: 0, x: 40 } : { opacity: 0, y: 8, scale: 0.98 }}
        transition={{ duration: 0.2, ease: 'easeOut' }}
      >
        <div className="workflow-modal-head">
          <span className="workflow-modal-head-icon" aria-hidden="true">{icon ?? <ClipboardList size={20} />}</span>
          <div className="workflow-modal-head-copy">
            <div className="eyebrow">{eyebrow}</div>
            <h2 id={titleId}>{title}</h2>
            <p id={descriptionId} className="workflow-modal-subtitle">{description}</p>
          </div>
          {importProgress && <button type="button" className="modal-minimize" onClick={() => setMinimized(true)} aria-label="Minimize import and continue in background" title="Continue in background"><Minimize2 size={17} /></button>}
          <button className="modal-close" onClick={onClose} aria-label="Close dialog"><X size={18} /></button>
        </div>
        <div className="workflow-modal-body">{children}</div>
        <div className="workflow-modal-foot">{footer}</div>
      </motion.div>
    </motion.div>
    {minimized && importProgress && <aside className="import-background-progress" role="status" aria-live="polite">
      <div className="import-background-progress-heading">
        <div><span className="eyebrow">Import running in background</span><strong>{title}</strong></div>
        <button ref={restoreButtonRef} type="button" onClick={() => setMinimized(false)} aria-label="Restore import dialog" title="Restore"><Maximize2 size={17} /></button>
      </div>
      {importProgress.fileName && <small>{importProgress.fileName}</small>}
      <div className="import-progress-heading"><span>{importProgress.label}</span><strong>{progressPercentage}%</strong></div>
      <div className="import-progress-track" role="progressbar" aria-label={importProgress.label}
        aria-valuemin={0} aria-valuemax={100} aria-valuenow={progressPercentage}>
        <span className={progressPercentage === 0 ? 'is-indeterminate' : undefined}
          style={{ width: progressPercentage === 0 ? '36%' : `${progressPercentage}%` }} />
      </div>
      {importProgress.detail && <small>{importProgress.detail}</small>}
    </aside>}
  </ModalImportProgressContext.Provider>
}

export function useModalAccessibility<T extends HTMLElement>(dialogRef: { current: T | null }, onClose: () => void, enabled = true) {
  const closeRef = useRef(onClose)
  useEffect(() => { closeRef.current = onClose }, [onClose])
  useEffect(() => {
    if (!enabled) return
    const dialog = dialogRef.current
    if (!dialog) return
    const previousFocus = document.activeElement instanceof HTMLElement ? document.activeElement : null
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    const firstFocusable = dialog.querySelector<HTMLElement>(
      '[autofocus], input:not([disabled]), select:not([disabled]), textarea:not([disabled]), button:not(.modal-close):not([disabled]), a[href], button:not([disabled]), [tabindex]:not([tabindex="-1"])',
    )
    ;(firstFocusable ?? dialog).focus()
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        event.preventDefault()
        closeRef.current()
        return
      }
      if (event.key !== 'Tab') return
      const focusable = Array.from(dialog.querySelectorAll<HTMLElement>('button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), a[href], [tabindex]:not([tabindex="-1"])'))
        .filter((element) => element.offsetWidth > 0 || element.offsetHeight > 0)
      if (!focusable.length) {
        event.preventDefault()
        dialog.focus()
      } else if (event.shiftKey && document.activeElement === focusable[0]) {
        event.preventDefault()
        focusable[focusable.length - 1].focus()
      } else if (!event.shiftKey && document.activeElement === focusable[focusable.length - 1]) {
        event.preventDefault()
        focusable[0].focus()
      }
    }
    dialog.addEventListener('keydown', handleKeyDown)
    return () => {
      dialog.removeEventListener('keydown', handleKeyDown)
      document.body.style.overflow = previousOverflow
      if (previousFocus?.isConnected) previousFocus.focus()
    }
  }, [dialogRef, enabled])
}

export function SlideOver({ title, description, children, onClose, footer, className = '', icon, width = 480 }: { title: string; description: string; children: ReactNode; onClose: () => void; footer: ReactNode; className?: string; icon?: ReactNode; width?: number }) {
  const dialogRef = useRef<HTMLDivElement>(null)
  const titleId = useId()
  const descriptionId = useId()
  useModalAccessibility(dialogRef, onClose)
  return <motion.div className="slideover-backdrop" role="presentation" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={{ duration: 0.16 }} onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}><motion.div ref={dialogRef} tabIndex={-1} className={`slideover-panel ${className}`.trim()} role="dialog" aria-modal="true" aria-labelledby={titleId} aria-describedby={descriptionId} style={{ width }} initial={{ x: '100%' }} animate={{ x: 0 }} exit={{ x: '100%' }} transition={{ duration: 0.25, ease: 'easeOut' }}><div className="slideover-head"><span className="slideover-head-icon" aria-hidden="true">{icon ?? <ClipboardList size={20} />}</span><div className="slideover-head-copy"><div className="eyebrow">TIMS workspace</div><h2 id={titleId}>{title}</h2><p id={descriptionId} className="modal-header-description-sr-only">{description}</p></div><button className="slideover-close" onClick={onClose} aria-label="Close drawer"><X size={18} /></button></div><div className="slideover-body">{children}</div><div className="slideover-foot">{footer}</div></motion.div></motion.div>
}
