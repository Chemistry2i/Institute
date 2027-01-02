import { useEffect, useId, useRef, type ReactNode } from 'react'
import { ArrowLeft, ChevronLeft, ClipboardList, X } from 'lucide-react'
import { motion } from 'framer-motion'

// Shared modal shell + accessibility hook used across workspaces.
// The former browser-local preview ModuleWorkspace component was removed:
// all routed workspaces are server-backed (see LiveOperationalModule).

export function ModalShell({ title, description, children, onClose, footer, className = '', icon, eyebrow = 'TIMS workspace', variant = 'modal' }: { title: string; description: string; children: ReactNode; onClose: () => void; footer: ReactNode; className?: string; icon?: ReactNode; eyebrow?: string; variant?: 'modal' | 'drawer' }) {
  const dialogRef = useRef<HTMLDivElement>(null)
  const titleId = useId()
  const descriptionId = useId()
  useModalAccessibility(dialogRef, onClose)
  const isDrawer = variant === 'drawer'
  return <motion.div className={`modal-backdrop${isDrawer ? ' drawer-backdrop' : ''}`} role="presentation" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={{ duration: 0.16 }} onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
    <motion.div
      ref={dialogRef}
      tabIndex={-1}
      className={`${isDrawer ? 'workflow-drawer' : 'workflow-modal'} ${className}`.trim()}
      role="dialog"
      aria-modal="true"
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
        <button className="modal-close" onClick={onClose} aria-label="Close dialog"><X size={18} /></button>
      </div>
      <div className="workflow-modal-body">{children}</div>
      <div className="workflow-modal-foot">{footer}</div>
    </motion.div>
  </motion.div>
}

export function useModalAccessibility<T extends HTMLElement>(dialogRef: { current: T | null }, onClose: () => void) {
  const closeRef = useRef(onClose)
  useEffect(() => { closeRef.current = onClose }, [onClose])
  useEffect(() => {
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
  }, [dialogRef])
}

export function SlideOver({ title, description, children, onClose, footer, className = '', icon, width = 480 }: { title: string; description: string; children: ReactNode; onClose: () => void; footer: ReactNode; className?: string; icon?: ReactNode; width?: number }) {
  const dialogRef = useRef<HTMLDivElement>(null)
  const titleId = useId()
  const descriptionId = useId()
  useModalAccessibility(dialogRef, onClose)
  return <motion.div className="slideover-backdrop" role="presentation" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={{ duration: 0.16 }} onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}><motion.div ref={dialogRef} tabIndex={-1} className={`slideover-panel ${className}`.trim()} role="dialog" aria-modal="true" aria-labelledby={titleId} aria-describedby={descriptionId} style={{ width }} initial={{ x: '100%' }} animate={{ x: 0 }} exit={{ x: '100%' }} transition={{ duration: 0.25, ease: 'easeOut' }}><div className="slideover-head"><span className="slideover-head-icon" aria-hidden="true">{icon ?? <ClipboardList size={20} />}</span><div className="slideover-head-copy"><div className="eyebrow">TIMS workspace</div><h2 id={titleId}>{title}</h2><p id={descriptionId} className="modal-header-description-sr-only">{description}</p></div><button className="slideover-close" onClick={onClose} aria-label="Close drawer"><X size={18} /></button></div><div className="slideover-body">{children}</div><div className="slideover-foot">{footer}</div></motion.div></motion.div>
}
